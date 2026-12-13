package com.samebits.beacon.locator.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.samebits.beacon.locator.BeaconLocatorApp;
import com.samebits.beacon.locator.util.Constants;
import com.samebits.beacon.locator.util.PreferencesUtil;

public class StopScanReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Constants.ACTION_STOP_FOREGROUND_SCAN.equals(intent.getAction())) {
            return;
        }
        Log.d(Constants.TAG, "User tapped Stop foreground scan notification action");
        PreferencesUtil.setBackgroundScan(context, false);
        Context appContext = context.getApplicationContext();
        if (appContext instanceof BeaconLocatorApp) {
            ((BeaconLocatorApp) appContext).stopForegroundScanningAndDisable();
        }
    }
}
