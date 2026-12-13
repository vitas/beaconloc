/*
 *
 *  Copyright (c) 2016 SameBits UG. All rights reserved.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package com.samebits.beacon.locator.action;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import androidx.annotation.Nullable;

import com.samebits.beacon.locator.BeaconLocatorApp;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.NotificationAction;
import com.samebits.beacon.locator.util.NotificationBuilder;
import com.samebits.beacon.locator.util.PermissionUtils;

import java.util.List;

/**
 * Created by vitas on 03/01/16.
 */
public class StartAppAction extends NoneAction {

    private static final int NOTIFICATION_ID_START_APP = 2002;

    public StartAppAction(String param, NotificationAction notification) {
        super(param, notification);
    }

    @Override
    public String execute(Context context) {
        try {
            if (param == null || param.trim().isEmpty()) {
                return context.getString(R.string.action_start_application_error);
            }
            Intent launchIntent = resolveLaunchIntent(context, param.trim());
            if (launchIntent == null) {
                return context.getString(R.string.action_start_application_error);
            }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            if (isAppInForeground(context)) {
                try {
                    context.startActivity(launchIntent);
                } catch (Exception e) {
                    postFallbackNotification(context, launchIntent, param.trim());
                }
            } else {
                postFallbackNotification(context, launchIntent, param.trim());
            }
        } catch (Exception e) {
            return context.getString(R.string.action_start_application_error);
        }
        return super.execute(context);
    }

    private boolean isAppInForeground(Context context) {
        Context appContext = context.getApplicationContext();
        return appContext instanceof BeaconLocatorApp
                && ((BeaconLocatorApp) appContext).isAppInForeground();
    }

    private void postFallbackNotification(Context context, Intent targetIntent, String appLabel) {
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID_START_APP,
                targetIntent,
                PermissionUtils.pendingIntentImmutableFlags(PendingIntent.FLAG_UPDATE_CURRENT)
        );
        NotificationBuilder builder = new NotificationBuilder(context);
        builder.createNotification(
                context.getString(R.string.action_alarm_text_title),
                notification != null ? notification.getRingtone() : null,
                notification != null && notification.isVibrate(),
                pendingIntent
        );
        builder.setMessage(context.getString(R.string.notification_tap_to_open_app, appLabel));
        builder.show(NOTIFICATION_ID_START_APP);
    }

    @Override
    public boolean isParamRequired() {
        return true;
    }

    @Override
    public String toString() {
        return "StartAppAction, app_package: " + param;
    }

    @Nullable
    private Intent resolveLaunchIntent(Context context, String packageName) {
        final PackageManager manager = context.getPackageManager();
        Intent directLaunch = manager.getLaunchIntentForPackage(packageName);
        if (directLaunch != null) {
            directLaunch.addCategory(Intent.CATEGORY_LAUNCHER);
            return directLaunch;
        }

        final Intent appLauncherIntent = new Intent(Intent.ACTION_MAIN);
        appLauncherIntent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> resolveInfos = manager.queryIntentActivities(appLauncherIntent, 0);
        if (resolveInfos != null && !resolveInfos.isEmpty()) {
            for (ResolveInfo rInfo : resolveInfos) {
                if (rInfo.activityInfo == null) {
                    continue;
                }
                String className = rInfo.activityInfo.name.trim();
                String targetPackageName = rInfo.activityInfo.packageName.trim();
                if (packageName.equals(targetPackageName)) {
                    Intent intent = new Intent();
                    intent.setClassName(targetPackageName, className);
                    return intent;
                }
            }
        }
        return null;
    }
}
