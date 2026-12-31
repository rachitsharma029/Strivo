package com.stride.stepcounter;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.OutcomeReceiver;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class HealthConnectHelper {
    public static final String PERM_READ_STEPS = "android.permission.health.READ_STEPS";
    public static final String PERM_WRITE_STEPS = "android.permission.health.WRITE_STEPS";
    public static final String PERM_WRITE_CALORIES = "android.permission.health.WRITE_ACTIVE_CALORIES_BURNED";
    private static final String HC_PACKAGE = "com.google.android.apps.healthdata";

    public interface Callback {
        void onResult(boolean ok, String message, long value);
    }

    public static boolean checkPerm(Context context, String perm) {
        return context.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean isSupported(Context context) {
        if (Build.VERSION.SDK_INT >= 34) return true;
        try {
            context.getPackageManager().getPackageInfo(HC_PACKAGE, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean hasStepPermissions(Context context) {
        return checkPerm(context, PERM_READ_STEPS) && checkPerm(context, PERM_WRITE_STEPS);
    }

    public static boolean hasCaloriePermission(Context context) {
        return checkPerm(context, PERM_WRITE_CALORIES);
    }

    public static void requestPermissions(Activity activity, int requestCode) {
        activity.requestPermissions(new String[]{PERM_READ_STEPS, PERM_WRITE_STEPS, PERM_WRITE_CALORIES}, requestCode);
    }

    public static boolean openSettings(Activity activity) {
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                Intent intent = new Intent("android.health.connect.action.MANAGE_HEALTH_PERMISSIONS");
                intent.putExtra(Intent.EXTRA_PACKAGE_NAME, activity.getPackageName());
                activity.startActivity(intent);
                return true;
            }
            Intent launch = activity.getPackageManager().getLaunchIntentForPackage(HC_PACKAGE);
            if (launch != null) {
                activity.startActivity(launch);
                return true;
            }
            Intent store = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + HC_PACKAGE));
            activity.startActivity(store);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void syncToday(Context context, String dateKey, long steps, int kcal, boolean syncCalories, Callback cb) {
        if (Build.VERSION.SDK_INT < 34) {
            cb.onResult(false, "AOSP Health Connect sync requires Android 14+.", 0);
            return;
        }
        if (!checkPerm(context, PERM_WRITE_STEPS)) {
            cb.onResult(false, "Grant Health Connect permission first.", 0);
            return;
        }
        if (steps <= 0) {
            cb.onResult(false, "No steps recorded for today yet.", 0);
            return;
        }
        HealthConnectApi34.sync(context, dateKey, steps, kcal, syncCalories && checkPerm(context, PERM_WRITE_CALORIES), cb);
    }

    public static void readTodaySteps(Context context, Callback cb) {
        if (Build.VERSION.SDK_INT < 34) {
            cb.onResult(false, "AOSP Health Connect sync requires Android 14+.", 0);
            return;
        }
        if (!checkPerm(context, PERM_READ_STEPS)) {
            cb.onResult(false, "Grant Health Connect read permission first.", 0);
            return;
        }
        HealthConnectApi34.readTodaySteps(context, cb);
    }

    private static final class HealthConnectApi34 {
        static void sync(Context context, String dateKey, long steps, int kcal, boolean writeCalories, Callback cb) {
            try {
                android.health.connect.HealthConnectManager hcm =
                        (android.health.connect.HealthConnectManager) context.getSystemService("healthconnect");
                if (hcm == null) {
                    cb.onResult(false, "Health Connect service unavailable.", 0);
                    return;
                }
                LocalDate date = LocalDate.parse(dateKey);
                ZoneId zone = ZoneId.systemDefault();
                Instant start = date.atStartOfDay(zone).toInstant();
                Instant now = Instant.now();
                Instant end = now.isAfter(start.plusSeconds(60)) ? now : start.plusSeconds(60);
                ZoneOffset offset = zone.getRules().getOffset(start);

                android.health.connect.datatypes.DataOrigin origin =
                        new android.health.connect.datatypes.DataOrigin.Builder()
                                .setPackageName(context.getPackageName())
                                .build();

                android.health.connect.datatypes.Metadata stepMeta =
                        new android.health.connect.datatypes.Metadata.Builder()
                                .setDataOrigin(origin)
                                .setClientRecordId("stride_daily_" + dateKey)
                                .setClientRecordVersion(System.currentTimeMillis())
                                .setRecordingMethod(android.health.connect.datatypes.Metadata.RECORDING_METHOD_AUTOMATICALLY_RECORDED)
                                .build();

                List<android.health.connect.datatypes.Record> records = new ArrayList<>();
                records.add(new android.health.connect.datatypes.StepsRecord.Builder(stepMeta, start, end, steps)
                        .setStartZoneOffset(offset)
                        .setEndZoneOffset(offset)
                        .build());

                if (writeCalories && kcal > 0) {
                    android.health.connect.datatypes.Metadata calMeta =
                            new android.health.connect.datatypes.Metadata.Builder()
                                    .setDataOrigin(origin)
                                    .setClientRecordId("stride_cal_" + dateKey)
                                    .setClientRecordVersion(System.currentTimeMillis())
                                    .setRecordingMethod(android.health.connect.datatypes.Metadata.RECORDING_METHOD_AUTOMATICALLY_RECORDED)
                                    .build();
                    android.health.connect.datatypes.units.Energy energy =
                            android.health.connect.datatypes.units.Energy.fromCalories(kcal * 1000.0);
                    records.add(new android.health.connect.datatypes.ActiveCaloriesBurnedRecord.Builder(calMeta, start, end, energy)
                            .setStartZoneOffset(offset)
                            .setEndZoneOffset(offset)
                            .build());
                }

                hcm.insertRecords(
                        records,
                        Executors.newSingleThreadExecutor(),
                        new OutcomeReceiver<android.health.connect.InsertRecordsResponse, android.health.connect.HealthConnectException>() {
                            @Override
                            public void onResult(android.health.connect.InsertRecordsResponse result) {
                                String msg = writeCalories
                                        ? "Synced " + steps + " steps & " + kcal + " kcal"
                                        : "Synced " + steps + " steps to Health Connect";
                                cb.onResult(true, msg, steps);
                            }

                            @Override
                            public void onError(android.health.connect.HealthConnectException error) {
                                cb.onResult(false, "Sync failed: " + error.getMessage(), 0);
                            }
                        }
                );
            } catch (Exception e) {
                cb.onResult(false, "Health Connect error: " + e.getMessage(), 0);
            }
        }

        static void readTodaySteps(Context context, Callback cb) {
            try {
                android.health.connect.HealthConnectManager hcm =
                        (android.health.connect.HealthConnectManager) context.getSystemService("healthconnect");
                if (hcm == null) {
                    cb.onResult(false, "Health Connect service unavailable.", 0);
                    return;
                }
                ZoneId zone = ZoneId.systemDefault();
                Instant start = LocalDate.now(zone).atStartOfDay(zone).toInstant();
                Instant end = Instant.now();
                if (!end.isAfter(start)) end = start.plusSeconds(1);

                android.health.connect.TimeInstantRangeFilter filter =
                        new android.health.connect.TimeInstantRangeFilter.Builder()
                                .setStartTime(start)
                                .setEndTime(end)
                                .build();

                android.health.connect.AggregateRecordsRequest<Long> request =
                        new android.health.connect.AggregateRecordsRequest.Builder<Long>(filter)
                                .addAggregationType(android.health.connect.datatypes.StepsRecord.STEPS_COUNT_TOTAL)
                                .build();

                hcm.aggregate(
                        request,
                        Executors.newSingleThreadExecutor(),
                        new OutcomeReceiver<android.health.connect.AggregateRecordsResponse<Long>, android.health.connect.HealthConnectException>() {
                            @Override
                            public void onResult(android.health.connect.AggregateRecordsResponse<Long> result) {
                                Long total = result.get(android.health.connect.datatypes.StepsRecord.STEPS_COUNT_TOTAL);
                                long count = total != null ? total : 0L;
                                cb.onResult(true, "Read " + count + " steps from Health Connect", count);
                            }

                            @Override
                            public void onError(android.health.connect.HealthConnectException error) {
                                cb.onResult(false, "Read failed: " + error.getMessage(), 0);
                            }
                        }
                );
            } catch (Exception e) {
                cb.onResult(false, "Health Connect error: " + e.getMessage(), 0);
            }
        }
    }
}
