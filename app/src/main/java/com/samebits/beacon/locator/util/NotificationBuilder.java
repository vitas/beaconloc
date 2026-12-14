/*
 *
 *  Copyright (c) 2015 SameBits UG. All rights reserved.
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

package com.samebits.beacon.locator.util;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationCompat.Builder;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.samebits.beacon.locator.R;


/**
 * Created by vitas on 24/10/15.
 */
public class NotificationBuilder {

    private Context mContext;
    private Builder mBuilder;
    private long[] mVibrate_pattern = new long[]{500, 500};
    private NotificationManagerCompat mNotificationManager;
    NotificationChannel mNotificationChannel;
    /**
     * Legacy single channel. Android 8+ ignores vibration changes on an existing channel,
     * so a single channel made it impossible to switch vibration off (issue #21).
     */
    static final String LEGACY_NOTIFICATION_CHANNEL_ID = "beacon_locator_channel_01";
    public static final String NOTIFICATION_CHANNEL_VIBRATE_ID = "beacon_locator_channel_vibrate";
    public static final String NOTIFICATION_CHANNEL_SILENT_ID = "beacon_locator_channel_silent";
    String NOTIFICATION_CHANNEL_SERVICE_ID = "beacon_locator_channel_service";


    public NotificationBuilder(Context mContext) {
        this.mContext = mContext.getApplicationContext();
    }

    /**
     * Creation of notification on operations completed
     */
    public NotificationBuilder createNotification(String title, String ringtone, boolean vibrate, PendingIntent notifyIntent) {

        NotificationManager notificationManager = (NotificationManager) mContext.getSystemService(Context.NOTIFICATION_SERVICE);

        final String channelId = vibrate ? NOTIFICATION_CHANNEL_VIBRATE_ID : NOTIFICATION_CHANNEL_SILENT_ID;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && notificationManager != null) {

            notificationManager.deleteNotificationChannel(LEGACY_NOTIFICATION_CHANNEL_ID);

            mNotificationChannel = new NotificationChannel(channelId,
                    mContext.getString(vibrate
                            ? R.string.notification_channel_vibrate
                            : R.string.notification_channel_silent),
                    NotificationManager.IMPORTANCE_HIGH);

            // Configure the notification channel.
            mNotificationChannel.setDescription(mContext.getString(R.string.notification_channel_description));
            mNotificationChannel.enableLights(true);

            if (vibrate) {
                mNotificationChannel.setVibrationPattern(mVibrate_pattern);
                mNotificationChannel.enableVibration(true);
            } else {
                mNotificationChannel.setVibrationPattern(null);
                mNotificationChannel.enableVibration(false);
            }

            mNotificationChannel.setLightColor(Color.YELLOW);
            mNotificationChannel.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
            mNotificationChannel.setSound(null, null);

           /* if (ringtone != null) {
                AudioAttributes att = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                mNotificationChannel.setSound(Uri.parse(ringtone), att);
            } else {
                mNotificationChannel.setSound(null, null);
            }
            */
            notificationManager.createNotificationChannel(mNotificationChannel);
        }

        mBuilder = new NotificationCompat.Builder(mContext, channelId);

        mBuilder.setAutoCancel(true)
                .setDefaults(vibrate?(Notification.DEFAULT_LIGHTS | Notification.DEFAULT_VIBRATE):Notification.DEFAULT_LIGHTS)
                .setSmallIcon(getNotificationSmallIcon())
                .setContentTitle(title)
                .setColor(ContextCompat.getColor(mContext, R.color.hn_orange));

        setRingtone(ringtone);

        if (notifyIntent != null) {
            mBuilder.setContentIntent(notifyIntent);
        }

        setLargeIcon(getNotificationLargeIcon());

        return this;

    }

    public NotificationBuilder createNotificationService(String title, PendingIntent notifyIntent) {
        return createNotificationService(title, notifyIntent, null);
    }

    public NotificationBuilder createNotificationService(String title, PendingIntent notifyIntent, PendingIntent stopIntent) {

        NotificationManager notificationManager = (NotificationManager) mContext.getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && notificationManager != null) {
            mNotificationChannel = new NotificationChannel(NOTIFICATION_CHANNEL_SERVICE_ID,
                    mContext.getString(R.string.text_scan_foreground_service), NotificationManager.IMPORTANCE_LOW);

            // Configure the notification channel.
            mNotificationChannel.setDescription(mContext.getString(R.string.pref_title_background_scan));
            mNotificationChannel.enableLights(false);
            mNotificationChannel.enableVibration(false);
            mNotificationChannel.setSound(null, null);
            mNotificationChannel.setLockscreenVisibility(Notification.VISIBILITY_SECRET);

            notificationManager.createNotificationChannel(mNotificationChannel);
        }

        mBuilder = new NotificationCompat.Builder(mContext, NOTIFICATION_CHANNEL_SERVICE_ID);

        mBuilder.setAutoCancel(false)
                .setOngoing(true)
                .setDefaults(0)
                .setSmallIcon(getNotificationSmallIcon())
                .setContentTitle(title)
                .setColor(ContextCompat.getColor(mContext, R.color.hn_orange));

        if (notifyIntent != null) {
            mBuilder.setContentIntent(notifyIntent);
        }

        if (stopIntent != null) {
            mBuilder.addAction(0, mContext.getString(R.string.action_stop_scan), stopIntent);
        }

        setLargeIcon(getNotificationLargeIcon());

        return this;

    }

    public Builder getBuilder() {
        return mBuilder;
    }


    public NotificationBuilder setLargeIcon(Bitmap largeIconBitmap) {
        mBuilder.setLargeIcon(largeIconBitmap);
        return this;
    }

    public NotificationBuilder setLargeIcon(int largeIconResource) {
        Bitmap largeIconBitmap = BitmapFactory.decodeResource(mContext.getResources(), largeIconResource);
        return setLargeIcon(largeIconBitmap);
    }

    public NotificationBuilder setRingtone(String ringtone) {
        // Ringtone options
        if (ringtone != null && ringtone.length() > 0) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                AudioAttributes att = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                //mNotificationChannel.setSound(Uri.parse(ringtone), att);

                // if not a silent sound, play
                if (!ringtone.equals(mContext.getString(R.string.pref_bn_none_notification_action_ringtone))) {
                    Ringtone r = RingtoneManager.getRingtone(mContext.getApplicationContext(), Uri.parse(ringtone));
                    try {
                        r.play();
                    } catch (Exception e) {

                    }
                }
            } else {
                mBuilder.setSound(Uri.parse(ringtone), AudioManager.STREAM_NOTIFICATION);
            }
        }

        return this;
    }

    public NotificationBuilder setVibration() {
        return setVibration(null);
    }


    public NotificationBuilder setVibration(long[] pattern) {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            if (pattern == null || pattern.length == 0) {
                mBuilder.setVibrate(mVibrate_pattern);
            } else {
                mBuilder.setVibrate(pattern);
            }
        }

        return this;
    }

    public NotificationBuilder setLedActive() {
        mBuilder.setLights(Color.BLUE, 1000, 1000);
        return this;
    }

    public NotificationBuilder setIcon(int icon) {
        mBuilder.setSmallIcon(icon);
        return this;
    }

    public NotificationBuilder setMessage(String message) {
        mBuilder.setContentText(message);
        return this;
    }

    public NotificationBuilder setTicker(String ticker) {
        this.mBuilder.setTicker(ticker);
        return this;
    }

    public NotificationBuilder setIndeterminate() {
        mBuilder.setProgress(0, 0, true);
        return this;
    }

    public NotificationBuilder setOngoing() {
        mBuilder.setOngoing(true);
        return this;
    }

    public NotificationBuilder show() {
        show(0);
        return this;
    }

    public NotificationBuilder show(long id) {
        if (!PermissionUtils.hasNotificationPermission(mContext)) {
            return this;
        }
        mNotificationManager = NotificationManagerCompat.from(mContext);

        Notification mNotification = mBuilder.build();
        if (mNotification.contentIntent == null) {
            // Creates a dummy PendingIntent
            mBuilder.setContentIntent(PendingIntent.getActivity(
                    mContext,
                    0,
                    new Intent(),
                    PermissionUtils.pendingIntentImmutableFlags(PendingIntent.FLAG_UPDATE_CURRENT)
            ));
        }

        try {
            mNotificationManager.notify((int) id, mBuilder.build());
        } catch (SecurityException ignored) {
            // Notification permission revoked concurrently.
        }
        return this;
    }

    public static int getNotificationSmallIcon() {
        boolean useWhiteIcon = (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP);
        return useWhiteIcon ? R.mipmap.ic_launcher : R.mipmap.ic_launcher;

    }

    public static int getNotificationLargeIcon() {
        boolean useWhiteIcon = (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP);
        //TODO
        return useWhiteIcon ? R.mipmap.ic_launcher : R.mipmap.ic_launcher;

    }

}
