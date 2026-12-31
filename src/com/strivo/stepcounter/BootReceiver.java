package com.strivo.stepcounter;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        SharedPreferences prefs = context.getSharedPreferences("strivo_prefs", Context.MODE_PRIVATE);
        // Reset hardware counter baseline since device just rebooted
        prefs.edit()
                .putLong("last_hw_counter", -1L)
                .remove("last_hw_counter_date")
                .remove("last_hw_counter_ts")
                .apply();
        if (prefs.getBoolean("bg_service_enabled", false)) {
            StepCounterService.start(context);
        }
    }
}
