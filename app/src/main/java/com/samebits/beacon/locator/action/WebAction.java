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
import android.net.Uri;

import com.samebits.beacon.locator.BeaconLocatorApp;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.NotificationAction;
import com.samebits.beacon.locator.util.NotificationBuilder;
import com.samebits.beacon.locator.util.PermissionUtils;

/**
 * Created by vitas on 03/01/16.
 */
public class WebAction extends NoneAction {

    private static final int NOTIFICATION_ID_WEB = 2001;

    public WebAction(String param, NotificationAction notification) {
        super(param, notification);
    }

    @Override
    public String execute(Context context) {
        try {
            if (param == null || param.trim().isEmpty()) {
                return context.getString(R.string.action_urlaction_error);
            }
            Uri uri = Uri.parse(param.trim());
            Intent newIntent = new Intent(Intent.ACTION_VIEW, uri);
            newIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            if (isAppInForeground(context)) {
                try {
                    context.startActivity(newIntent);
                } catch (Exception e) {
                    postFallbackNotification(context, newIntent, uri.toString());
                }
            } else {
                postFallbackNotification(context, newIntent, uri.toString());
            }
        } catch (Exception e) {
            return context.getString(R.string.action_urlaction_error);
        }
        return super.execute(context);
    }

    private boolean isAppInForeground(Context context) {
        Context appContext = context.getApplicationContext();
        return appContext instanceof BeaconLocatorApp
                && ((BeaconLocatorApp) appContext).isAppInForeground();
    }

    private void postFallbackNotification(Context context, Intent targetIntent, String urlLabel) {
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID_WEB,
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
        builder.setMessage(context.getString(R.string.notification_tap_to_open_url, urlLabel));
        builder.show(NOTIFICATION_ID_WEB);
    }

    @Override
    public boolean isParamRequired() {
        return true;
    }

    @Override
    public String toString() {
        return "WebAction, url: " + param;
    }
}
