package com.strivo.stepcounter;

import android.Manifest;
import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;

public class StepCounterService extends Service implements SensorEventListener {
    public static final String ACTION_STEPS_UPDATED = "com.strivo.stepcounter.STEPS_UPDATED";
    public static final String EXTRA_DELTA = "delta";
    public static final String EXTRA_IS_RUN = "is_run";
    public static final String EXTRA_TOTAL = "total";

    private static final String PREFS_NAME = "strivo_prefs";
    private static final String KEY_LAST_HW_COUNTER = "last_hw_counter";
    private static final String KEY_LAST_HW_COUNTER_DATE = "last_hw_counter_date";
    private static final String KEY_LAST_HW_COUNTER_TS = "last_hw_counter_ts";
    private static final String KEY_BG_ENABLED = "bg_service_enabled";
    private static final String KEY_CAL_ACCUM = "step_cal_accum";

    // Guard against double-counting between Service and Activity
    public static final Object HW_COUNTER_LOCK = new Object();

    private SensorManager sensorManager;
    private Sensor stepCounterSensor;
    private Sensor accelerometerSensor;
    private SharedPreferences prefs;
    private StrideDatabase db;

    // Gravity-removed dynamic acceleration step detector with rhythm confirmation
    private float gravityMag = 9.81f;
    private float dynamicSmooth = 0f;
    private boolean accelAbove = false;
    private long lastAccelStepTime = 0L;
    private int pendingConfirmSteps = 0;
    private long lastStepEventMs = 0L;

    public static volatile boolean isRunning = false;

    public static int applyCalibration(SharedPreferences prefs, StridePrefs sp, int rawDelta) {
        if (rawDelta <= 0) return 0;
        int pct = sp.getStepCalibrationPct(); // -15 .. +15
        if (pct == 0) return rawDelta;
        float prevAccum = prefs.getFloat(KEY_CAL_ACCUM, 0f);
        float exact = rawDelta * (1f + pct / 100f) + prevAccum;
        int calibrated = Math.max(0, (int) Math.floor(exact));
        prefs.edit().putFloat(KEY_CAL_ACCUM, exact - calibrated).apply();
        return calibrated;
    }

    public static void start(Context context) {
        if (Build.VERSION.SDK_INT >= 29
                && context.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Intent intent = new Intent(context, StepCounterService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Exception ignored) {
        }
    }

    public static void stop(Context context) {
        try {
            context.stopService(new Intent(context, StepCounterService.class));
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        db = StrideDatabase.getInstance(this);
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationHelper.ensureChannels(this);
        StridePrefs sp = new StridePrefs(this);
        int today = db.getTodaySteps();
        int goal = sp.getGoal();
        Notification notif = NotificationHelper.buildOngoing(this, today, goal, "detailed",
                sp.formatDistance(today), sp.calcCalories(today));

        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NotificationHelper.ID_LIVE, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH);
            } else {
                startForeground(NotificationHelper.ID_LIVE, notif);
            }
        } catch (Exception e) {
            stopSelf();
            return START_NOT_STICKY;
        }

        prefs.edit().putBoolean(KEY_BG_ENABLED, true).apply();
        isRunning = true;
        registerSensor();
        return START_STICKY;
    }

    private void registerSensor() {
        if (sensorManager == null) return;
        sensorManager.unregisterListener(this);
        if (stepCounterSensor != null) {
            if (Build.VERSION.SDK_INT < 29
                    || checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED) {
                sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_NORMAL, 2_000_000);
                return;
            }
        }
        if (accelerometerSensor != null) {
            sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_GAME, 200_000);
        }
    }

    private float getDynamicThreshold() {
        StridePrefs sp = new StridePrefs(this);
        String level = sp.settings().optString("vehicleFilter", "high");
        if ("off".equals(level)) return 1.15f;
        if ("low".equals(level)) return 1.55f;
        if ("medium".equals(level)) return 2.10f;
        return 2.65f; // high filters vehicle vibration & hand bumps
    }

    public static long consumeHardwareDelta(SharedPreferences prefs, long totalSinceBoot, long now) {
        String today = StridePrefs.todayKey();
        synchronized (HW_COUNTER_LOCK) {
            long last = prefs.getLong(KEY_LAST_HW_COUNTER, -1L);
            String lastDate = prefs.getString(KEY_LAST_HW_COUNTER_DATE, "");
            long lastTs = prefs.getLong(KEY_LAST_HW_COUNTER_TS, 0L);

            // First run, reboot, or new calendar day: re-baseline silently so zero prior-day steps leak into today
            if (last < 0 || totalSinceBoot < last || !today.equals(lastDate)) {
                prefs.edit()
                        .putLong(KEY_LAST_HW_COUNTER, totalSinceBoot)
                        .putString(KEY_LAST_HW_COUNTER_DATE, today)
                        .putLong(KEY_LAST_HW_COUNTER_TS, now)
                        .commit();
                return 0L;
            }

            long delta = totalSinceBoot - last;
            if (delta <= 0) return 0L;

            // Realistic rate cap (human sprint ~3.7 steps/s; allow 4.2 steps/s, min burst 50, max single batch 1500)
            long elapsedMs = lastTs > 0 ? Math.max(1000L, now - lastTs) : 10000L;
            long maxRealistic = Math.min(1500L, Math.max(50L, Math.round((elapsedMs / 1000.0) * 4.2)));
            prefs.edit()
                    .putLong(KEY_LAST_HW_COUNTER, totalSinceBoot)
                    .putString(KEY_LAST_HW_COUNTER_DATE, today)
                    .putLong(KEY_LAST_HW_COUNTER_TS, now)
                    .commit();

            if (delta > maxRealistic) {
                return 0L;
            }
            return delta;
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null) return;
        long now = System.currentTimeMillis();

        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            long totalSinceBoot = (long) event.values[0];
            long delta = consumeHardwareDelta(prefs, totalSinceBoot, now);
            if (delta <= 0) return;
            boolean isRun = false;
            if (lastStepEventMs > 0) {
                long dt = Math.max(1L, now - lastStepEventMs);
                double spm = (delta * 60000.0) / dt;
                isRun = spm >= 142.0 && spm < 235.0;
            }
            lastStepEventMs = now;
            StridePrefs sp = new StridePrefs(this);
            int adjusted = applyCalibration(prefs, sp, (int) delta);
            if (adjusted > 0) {
                persistAndNotify(adjusted, isRun);
            }
        } else if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0], y = event.values[1], z = event.values[2];
            float mag = (float) Math.sqrt(x * x + y * y + z * z);
            // Slow low-pass gravity estimate; dynamic residual isolates vertical footfalls
            gravityMag = gravityMag * 0.92f + mag * 0.08f;
            float linear = mag - gravityMag;
            dynamicSmooth = dynamicSmooth * 0.65f + linear * 0.35f;

            float threshold = getDynamicThreshold();
            float valley = threshold * 0.35f;

            if (!accelAbove && dynamicSmooth >= threshold) {
                long dt = now - lastAccelStepTime;
                if (dt > 1400L) {
                    // Walking paused — reset rhythm confirmation buffer to reject isolated bumps
                    pendingConfirmSteps = 1;
                    lastAccelStepTime = now;
                    accelAbove = true;
                } else if (dt >= 300L) {
                    accelAbove = true;
                    boolean isRun = dt < 415L;
                    lastAccelStepTime = now;
                    if (pendingConfirmSteps < 3) {
                        pendingConfirmSteps++;
                        if (pendingConfirmSteps == 3) {
                            StridePrefs sp = new StridePrefs(this);
                            int adjusted = applyCalibration(prefs, sp, 3);
                            if (adjusted > 0) persistAndNotify(adjusted, isRun);
                        }
                    } else {
                        StridePrefs sp = new StridePrefs(this);
                        int adjusted = applyCalibration(prefs, sp, 1);
                        if (adjusted > 0) persistAndNotify(adjusted, isRun);
                    }
                }
            } else if (accelAbove && dynamicSmooth <= valley) {
                accelAbove = false;
            }
        }
    }

    private void persistAndNotify(int delta, boolean isRun) {
        int[] stats = db.addBackgroundSteps(delta, isRun, isRun ? "Run" : "Walk");
        int total = stats[0];
        int goal = stats[1];

        StrideWidgetProvider.updateAllWidgets(this, total, goal);
        StridePrefs sp = new StridePrefs(this);
        NotificationHelper.updateOngoing(this, total, goal, "detailed", sp.formatDistance(total), sp.calcCalories(total));

        Intent b = new Intent(ACTION_STEPS_UPDATED);
        b.setPackage(getPackageName());
        b.putExtra(EXTRA_DELTA, delta);
        b.putExtra(EXTRA_IS_RUN, isRun);
        b.putExtra(EXTRA_TOTAL, total);
        sendBroadcast(b);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        if (sensorManager != null) sensorManager.unregisterListener(this);
        prefs.edit().putBoolean(KEY_BG_ENABLED, false).apply();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
