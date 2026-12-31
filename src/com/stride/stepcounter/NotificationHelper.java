package com.stride.stepcounter;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import java.text.NumberFormat;
import java.util.Locale;

public class NotificationHelper {
    public static final String CHANNEL_LIVE = "stride_live_alerts_v2";
    public static final String CHANNEL_GOAL = "stride_goal_alerts";
    public static final int ID_LIVE = 2001;
    public static final int ID_GOAL = 2002;

    public static void ensureChannels(Context context) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        // Clean up old v1 channel so Phone Notification Settings stays neat
        try {
            nm.deleteNotificationChannel("stride_live_steps");
        } catch (Exception ignored) {
        }

        // IMPORTANCE_DEFAULT with NO sound & NO vibration allows Android 15/16 / ColorOS / OxygenOS /
        // Realme UI / One UI / OriginOS / HyperOS / MagicOS to promote cleanly into Live Alerts / Live Updates!
        NotificationChannel live = new NotificationChannel(
                CHANNEL_LIVE,
                "Live Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        live.setDescription("Live step counter with shoe icon on the left and today's steps on the right.");
        live.setSound(null, null);
        live.enableVibration(false);
        live.enableLights(false);
        live.setShowBadge(false);
        nm.createNotificationChannel(live);

        NotificationChannel goal = new NotificationChannel(
                CHANNEL_GOAL,
                "Goal & Milestone Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        goal.setDescription("Alerts when you reach your daily step goal.");
        nm.createNotificationChannel(goal);
    }

    public static boolean canNotify(Context context) {
        if (Build.VERSION.SDK_INT >= 33) {
            return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private static PendingIntent launchIntent(Context context) {
        Intent i = new Intent(context, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(
                context,
                0,
                i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    public static Notification buildOngoing(Context context, int steps, int goal, String style, String distText, int calories) {
        ensureChannels(context);
        StridePrefs sp = new StridePrefs(context);
        int accentCol = sp.getAccentColor();
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());
        int safeGoal = Math.max(100, goal);
        int pct = Math.max(0, Math.min(100, Math.round((steps * 100f) / safeGoal)));
        String stepsStr = nf.format(steps);
        String unit = steps == 1 ? " step" : " steps";
        String title = stepsStr + unit + " · " + pct + "%";
        String body = (distText != null && !distText.isEmpty())
                ? distText + " · " + nf.format(calories) + " kcal · Goal " + nf.format(safeGoal)
                : "Goal: " + nf.format(safeGoal) + " steps";

        // IMPORTANT: Pure standard native notification (NO custom RemoteViews!) so Android 16 /
        // ColorOS / OxygenOS / One UI / OriginOS / HyperOS / MagicOS promote it cleanly into
        // Live Alerts / Live Updates / Dynamic Island with NO duplicate app/shoe icon!
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL_LIVE)
                : new Notification.Builder(context);

        b.setSmallIcon(R.drawable.ic_shoe_notif)
                .setColor(accentCol)
                .setContentTitle(title)
                .setContentText(body)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(launchIntent(context));

        // Android 16 (API 36+) native Live Updates: ProgressStyle + setShortCriticalText
        boolean usedProgressStyle = false;
        if (Build.VERSION.SDK_INT >= 36) {
            try {
                Notification.ProgressStyle ps = new Notification.ProgressStyle()
                        .addProgressSegment(new Notification.ProgressStyle.Segment(100).setColor(accentCol))
                        .setProgress(pct)
                        .setStyledByProgress(true);
                b.setStyle(ps);
                b.setShortCriticalText(stepsStr);
                usedProgressStyle = true;
            } catch (Throwable ignored) {
            }
        }
        if (!usedProgressStyle) {
            b.setProgress(100, pct, false);
        }

        // Cross-OS Live Alerts / Promoted Ongoing / Samsung One UI Now Bar extras (harmless if ignored)
        Bundle extras = new Bundle();
        // Android 15/16, Pixel, ColorOS, OxygenOS, Realme UI & OEM Live Updates backports
        extras.putBoolean("android.requestPromotedOngoing", true);
        extras.putString("android.shortCriticalText", stepsStr);
        // Samsung One UI 7 / 8 Now Bar & Ongoing Activity pill
        extras.putInt("android.ongoingActivityNoti.style", 1);
        extras.putString("android.ongoingActivityNoti.primaryInfo", stepsStr);
        extras.putString("android.ongoingActivityNoti.secondaryInfo", pct + "% · " + nf.format(safeGoal));
        extras.putString("android.ongoingActivityNoti.nowbarPrimaryInfo", stepsStr);
        extras.putString("android.ongoingActivityNoti.nowbarSecondaryInfo", pct + "%");
        extras.putString("android.ongoingActivityNoti.chipExpandedText", stepsStr + unit);
        extras.putInt("android.ongoingActivityNoti.chipBgColor", accentCol);
        b.addExtras(extras);

        return b.build();
    }

    public static void updateOngoing(Context context, int steps, int goal, String style, String distText, int calories) {
        ensureChannels(context);
        if (!canNotify(context)) return;
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        nm.notify(ID_LIVE, buildOngoing(context, steps, goal, style, distText, calories));
    }

    public static void cancelOngoing(Context context) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(ID_LIVE);
    }

    public static void showGoalAlert(Context context, int goal) {
        ensureChannels(context);
        if (!canNotify(context)) return;
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());
        int accentCol = new StridePrefs(context).getAccentColor();

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL_GOAL)
                : new Notification.Builder(context);

        b.setSmallIcon(R.drawable.ic_shoe_notif)
                .setColor(accentCol)
                .setContentTitle("Daily Goal Reached!")
                .setContentText("Awesome work — you hit " + nf.format(goal) + " steps today.")
                .setAutoCancel(true)
                .setShowWhen(false)
                .setContentIntent(launchIntent(context));

        nm.notify(ID_GOAL, b.build());
    }
}
