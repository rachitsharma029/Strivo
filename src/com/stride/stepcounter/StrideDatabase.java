package com.stride.stepcounter;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

public class StrideDatabase extends SQLiteOpenHelper {
    private static final String DB_NAME = "stride.db";
    private static final int DB_VERSION = 1;
    private static final String PREFS_NAME = "stride_prefs";
    private static final String KEY_APP_STATE = "app_state_json";
    private static final String KV_APP_STATE = "app_state_json";

    private static StrideDatabase instance;
    private final Context appContext;

    public static synchronized StrideDatabase getInstance(Context context) {
        if (instance == null) {
            instance = new StrideDatabase(context.getApplicationContext());
        }
        return instance;
    }

    private StrideDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        this.appContext = context;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS kv_store ("
                + "key TEXT PRIMARY KEY, "
                + "value TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS daily_steps ("
                + "date_key TEXT PRIMARY KEY, "
                + "steps INTEGER NOT NULL DEFAULT 0, "
                + "hourly_json TEXT, "
                + "goal_celebrated INTEGER NOT NULL DEFAULT 0, "
                + "updated_at INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE IF NOT EXISTS activity_logs ("
                + "id TEXT PRIMARY KEY, "
                + "date_key TEXT NOT NULL, "
                + "ts INTEGER NOT NULL, "
                + "delta INTEGER NOT NULL, "
                + "label TEXT)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_logs_date ON activity_logs(date_key, ts DESC)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }

    public synchronized String loadStateJson() {
        SQLiteDatabase db = getReadableDatabase();
        String json = readKv(db, KV_APP_STATE);
        if (json == null || json.isEmpty()) {
            SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String legacy = prefs.getString(KEY_APP_STATE, "");
            if (legacy != null && !legacy.isEmpty()) {
                saveStateJson(legacy);
                return legacy;
            }
            return "";
        }
        return json;
    }

    public synchronized void saveStateJson(String json) {
        if (json == null) return;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            writeKv(db, KV_APP_STATE, json);
            syncNormalizedTables(db, json);
            db.setTransactionSuccessful();
        } catch (Exception ignored) {
        } finally {
            db.endTransaction();
        }
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_APP_STATE, json)
                .apply();
    }

    private void syncNormalizedTables(SQLiteDatabase db, String json) {
        try {
            JSONObject root = new JSONObject(json);
            JSONObject days = root.optJSONObject("days");
            db.delete("daily_steps", null, null);
            db.delete("activity_logs", null, null);
            if (days == null) return;

            long now = System.currentTimeMillis();
            Iterator<String> keys = days.keys();
            while (keys.hasNext()) {
                String dateKey = keys.next();
                JSONObject day = days.optJSONObject(dateKey);
                if (day == null) continue;

                ContentValues dv = new ContentValues();
                dv.put("date_key", dateKey);
                dv.put("steps", Math.max(0, day.optInt("steps", 0)));
                JSONArray hourly = day.optJSONArray("hourly");
                dv.put("hourly_json", hourly != null ? hourly.toString() : "[]");
                dv.put("goal_celebrated", day.optBoolean("goalCelebrated", false) ? 1 : 0);
                dv.put("updated_at", now);
                db.insertWithOnConflict("daily_steps", null, dv, SQLiteDatabase.CONFLICT_REPLACE);

                JSONArray logs = day.optJSONArray("logs");
                if (logs != null) {
                    int limit = Math.min(logs.length(), 80);
                    for (int i = 0; i < limit; i++) {
                        JSONObject l = logs.optJSONObject(i);
                        if (l == null) continue;
                        ContentValues lv = new ContentValues();
                        lv.put("id", l.optString("id", "log_" + dateKey + "_" + i));
                        lv.put("date_key", dateKey);
                        lv.put("ts", l.optLong("ts", now));
                        lv.put("delta", l.optInt("delta", 0));
                        lv.put("label", l.optString("label", "Walk"));
                        db.insertWithOnConflict("activity_logs", null, lv, SQLiteDatabase.CONFLICT_REPLACE);
                    }
                }
            }
        } catch (JSONException ignored) {
        }
    }

    public synchronized int[] addBackgroundSteps(int delta, boolean isRun, String label) {
        if (delta <= 0) return new int[]{getTodaySteps(), getConfiguredGoal()};
        Calendar cal = Calendar.getInstance();
        String todayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        long now = cal.getTimeInMillis();

        String raw = loadStateJson();
        try {
            JSONObject root = (raw != null && !raw.isEmpty()) ? new JSONObject(raw) : new JSONObject();
            JSONObject days = root.optJSONObject("days");
            if (days == null) {
                days = new JSONObject();
                root.put("days", days);
            }
            JSONObject day = days.optJSONObject(todayKey);
            if (day == null) {
                day = new JSONObject();
                day.put("steps", 0);
                day.put("walkSteps", 0);
                day.put("runSteps", 0);
                JSONArray emptyHourly = new JSONArray();
                for (int i = 0; i < 24; i++) emptyHourly.put(0);
                day.put("hourly", emptyHourly);
                day.put("logs", new JSONArray());
                day.put("goalCelebrated", false);
                days.put(todayKey, day);
            }

            int nextSteps = Math.max(0, day.optInt("steps", 0) + delta);
            day.put("steps", nextSteps);
            if (isRun) {
                day.put("runSteps", Math.max(0, day.optInt("runSteps", 0) + delta));
            } else {
                day.put("walkSteps", Math.max(0, day.optInt("walkSteps", 0) + delta));
            }

            JSONArray hourly = day.optJSONArray("hourly");
            if (hourly == null || hourly.length() != 24) {
                hourly = new JSONArray();
                for (int i = 0; i < 24; i++) hourly.put(0);
                day.put("hourly", hourly);
            }
            hourly.put(hour, Math.max(0, hourly.optInt(hour, 0) + delta));

            JSONArray logs = day.optJSONArray("logs");
            if (logs == null) {
                logs = new JSONArray();
                day.put("logs", logs);
            }
            String bgId = (isRun ? "run_" : "bg_") + todayKey + "_" + hour;
            JSONObject existing = null;
            for (int i = 0; i < Math.min(logs.length(), 10); i++) {
                JSONObject item = logs.optJSONObject(i);
                if (item != null && bgId.equals(item.optString("id"))) {
                    existing = item;
                    break;
                }
            }
            if (existing != null) {
                existing.put("delta", existing.optInt("delta", 0) + delta);
                existing.put("ts", now);
            } else {
                JSONObject entry = new JSONObject();
                entry.put("id", bgId);
                entry.put("ts", now);
                entry.put("delta", delta);
                entry.put("label", label != null ? label : (isRun ? "Run" : "Walk"));
                JSONArray updated = new JSONArray();
                updated.put(entry);
                for (int i = 0; i < Math.min(logs.length(), 59); i++) {
                    updated.put(logs.opt(i));
                }
                day.put("logs", updated);
            }

            saveStateJson(root.toString());
            return new int[]{nextSteps, getConfiguredGoal(root)};
        } catch (JSONException ignored) {
            return new int[]{getTodaySteps(), getConfiguredGoal()};
        }
    }

    public synchronized int getTodaySteps() {
        String todayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT steps FROM daily_steps WHERE date_key = ?", new String[]{todayKey});
        try {
            if (c.moveToFirst()) return c.getInt(0);
        } finally {
            c.close();
        }
        return 0;
    }

    public synchronized int getConfiguredGoal() {
        String raw = loadStateJson();
        if (raw == null || raw.isEmpty()) return 10000;
        try {
            return getConfiguredGoal(new JSONObject(raw));
        } catch (JSONException e) {
            return 10000;
        }
    }

    private int getConfiguredGoal(JSONObject root) {
        JSONObject settings = root.optJSONObject("settings");
        if (settings == null) return 10000;
        return Math.max(100, Math.min(100000, settings.optInt("goal", 10000)));
    }

    public synchronized int getDayCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM daily_steps", null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public synchronized long getDbSizeBytes() {
        File dbFile = appContext.getDatabasePath(DB_NAME);
        return (dbFile != null && dbFile.exists()) ? dbFile.length() : 0L;
    }

    private String readKv(SQLiteDatabase db, String key) {
        Cursor c = db.rawQuery("SELECT value FROM kv_store WHERE key = ?", new String[]{key});
        try {
            return c.moveToFirst() ? c.getString(0) : null;
        } finally {
            c.close();
        }
    }

    private void writeKv(SQLiteDatabase db, String key, String value) {
        ContentValues cv = new ContentValues();
        cv.put("key", key);
        cv.put("value", value);
        db.insertWithOnConflict("kv_store", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
