package com.samebits.beacon.locator.util;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;

import com.samebits.beacon.locator.BeaconLocatorApp;

import org.altbeacon.beacon.logging.LogManager;

public class BackgroundSwitchWatcher implements Application.ActivityLifecycleCallbacks {
    @NonNull
    private static final String TAG = Constants.TAG;

    @NonNull
    private final Context mContext;

    private int activeActivityCount = 0;

    public BackgroundSwitchWatcher(Context context) {
        mContext = context.getApplicationContext();
        ((Application) mContext).registerActivityLifecycleCallbacks(this);
    }

    public boolean isAppInForeground() {
        return activeActivityCount > 0;
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle bundle) {
    }

    @Override
    public void onActivityStarted(Activity activity) {
        activeActivityCount++;
        LogManager.d(TAG, "activity started: %s active activities: %s", activity, activeActivityCount);

        if (activeActivityCount == 1) {
            BeaconLocatorApp.from(mContext).onAppForegrounded();
        }
    }

    @Override
    public void onActivityResumed(Activity activity) {
    }

    @Override
    public void onActivityPaused(Activity activity) {
    }

    @Override
    public void onActivityStopped(Activity activity) {
        activeActivityCount = Math.max(0, activeActivityCount - 1);
        LogManager.d(TAG, "activity stopped: %s active activities: %s", activity, activeActivityCount);
        if (activeActivityCount == 0) {
            BeaconLocatorApp.from(mContext).onAppBackgrounded();
        }
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle bundle) {
    }

    @Override
    public void onActivityDestroyed(Activity activity) {
    }
}
