/*
 * Copyright (C) 2026 The ExpressiveOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.android.systemui.power.batteryhealth;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * Re-applies "Limit to 80%" through vendor.expressiveos.health (Pixel 7/8) or
 * Google's battery HAL (Pixel 11) after boot (both HALs reset charging limits on reboot).
 */
public class ChargeLimitBootReceiver extends BroadcastReceiver {
    private static final String TAG = "ChargeLimitBootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        final String action = intent.getAction();
        if (!Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            return;
        }
        final PendingResult result = goAsync();
        final Context app = context.getApplicationContext();
        new Thread(() -> {
            try {
                GoogleBatteryHal.reapply(app);
            } catch (Throwable t) {
                Log.e(TAG, "Failed to reapply charge limit at boot", t);
            } finally {
                result.finish();
            }
        }, "EosChargeLimitBoot").start();
    }
}
