package com.stride.stepcounter;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.RemoteViews;

public class StrideWidgetProvider extends AppWidgetProvider {
    static final String PREFS_NAME = "stride_prefs";
    static final String KEY_WIDGET_STEPS = "widget_today_steps";
    static final String KEY_WIDGET_GOAL = "widget_today_goal";
    static final String KEY_WIDGET_DIST = "widget_today_dist";
    static final String KEY_WIDGET_CAL = "widget_today_cal";
    static final String KEY_WIDGET_DUR = "widget_today_dur";
    static final String KEY_WIDGET_ACCENT = "widget_accent_hex";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int widgetId : appWidgetIds) {
            updateWidget(context, appWidgetManager, widgetId);
        }
        StrideWideWidgetProvider.updateAll(context);
        StrideRingWidgetProvider.updateAll(context);
        StridePillWidgetProvider.updateAll(context);
        StrideStreakWidgetProvider.updateAll(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager, int appWidgetId, Bundle newOptions) {
        updateWidget(context, appWidgetManager, appWidgetId);
    }

    public static void updateAllWidgets(Context context, int steps, int goal) {
        double km = (steps * 0.76) / 1000.0;
        String distText = String.format(java.util.Locale.getDefault(), "%.2f km", km);
        int cal = (int) Math.round(km * 70.0 * 0.57);
        int dur = Math.round(steps / 100f);
        updateAllWidgets(context, steps, goal, distText, cal, dur);
    }

    public static void updateAllWidgets(Context context, int steps, int goal, String distText, int cal, int dur) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putInt(KEY_WIDGET_STEPS, Math.max(0, steps))
                .putInt(KEY_WIDGET_GOAL, Math.max(100, goal))
                .putString(KEY_WIDGET_DIST, distText != null ? distText : "0.00 km")
                .putInt(KEY_WIDGET_CAL, Math.max(0, cal))
                .putInt(KEY_WIDGET_DUR, Math.max(0, dur))
                .apply();

        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, StrideWidgetProvider.class));
        for (int id : ids) {
            updateWidget(context, manager, id);
        }
        StrideWideWidgetProvider.updateAll(context);
        StrideRingWidgetProvider.updateAll(context);
        StridePillWidgetProvider.updateAll(context);
        StrideStreakWidgetProvider.updateAll(context);
    }

    private static void updateWidget(Context context, AppWidgetManager manager, int widgetId) {
        Bundle opts = manager.getAppWidgetOptions(widgetId);
        int wDp = opts != null ? opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 164) : 164;
        int hDp = opts != null ? opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 164) : 164;
        if (opts != null && opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) > 0) {
            int minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 164);
            hDp = Math.max(minH, Math.min(hDp, Math.round(wDp * 1.15f)));
        }

        Bitmap bmp = WidgetRenderer.renderSquare(context, wDp, hDp);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_stride);
        views.setImageViewBitmap(R.id.widget_image, bmp);

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setOnClickPendingIntent(R.id.widget_root, pi);

        manager.updateAppWidget(widgetId, views);
    }
}
