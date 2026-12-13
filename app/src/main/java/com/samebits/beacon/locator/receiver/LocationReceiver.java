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

package com.samebits.beacon.locator.receiver;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.util.Constants;
import com.samebits.beacon.locator.util.NotificationBuilder;
import com.samebits.beacon.locator.util.PermissionUtils;

public class LocationReceiver extends BroadcastReceiver {

    private static final long MAX_AGE_TIME = 10000L;

    @SuppressLint("MissingPermission")
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!hasLocationPermission(context)) {
            Log.w(Constants.TAG, "No permissions to use GPS");
            return;
        }

        final LocationManager locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) {
            return;
        }

        Location bestLocation = findRecentLastKnownLocation(locationManager);
        if (bestLocation != null) {
            postLocationNotification(context, bestLocation);
            return;
        }

        String provider = resolveEnabledProvider(locationManager);
        if (provider == null) {
            Log.w(Constants.TAG, "No enabled location provider available");
            return;
        }

        final Context appContext = context.getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                locationManager.getCurrentLocation(
                        provider,
                        null,
                        ContextCompat.getMainExecutor(appContext),
                        location -> {
                            if (location != null) {
                                postLocationNotification(appContext, location);
                            }
                        }
                );
            } catch (Exception e) {
                Log.w(Constants.TAG, "Failed to request current location", e);
            }
        } else {
            try {
                locationManager.requestSingleUpdate(provider, new LocationListener() {
                    @Override
                    public void onLocationChanged(@NonNull Location location) {
                        postLocationNotification(appContext, location);
                    }

                    @Override
                    public void onStatusChanged(String p, int status, Bundle extras) {
                    }

                    @Override
                    public void onProviderEnabled(@NonNull String p) {
                    }

                    @Override
                    public void onProviderDisabled(@NonNull String p) {
                    }
                }, Looper.getMainLooper());
            } catch (Exception e) {
                Log.w(Constants.TAG, "Failed to request single location update", e);
            }
        }
    }

    private boolean hasLocationPermission(Context context) {
        return ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private Location findRecentLastKnownLocation(LocationManager locationManager) {
        Location bestLocation = null;
        final long now = System.currentTimeMillis();
        for (final String provider : locationManager.getAllProviders()) {
            if (provider == null) {
                continue;
            }
            try {
                final Location location = locationManager.getLastKnownLocation(provider);
                if (location != null
                        && (bestLocation == null || location.getTime() > bestLocation.getTime())
                        && location.getTime() > now - MAX_AGE_TIME) {
                    bestLocation = location;
                }
            } catch (SecurityException | IllegalArgumentException e) {
                Log.w(Constants.TAG, "Unable to read last known location from " + provider, e);
            }
        }
        return bestLocation;
    }

    private String resolveEnabledProvider(LocationManager locationManager) {
        if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            return LocationManager.GPS_PROVIDER;
        }
        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            return LocationManager.NETWORK_PROVIDER;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
            return LocationManager.FUSED_PROVIDER;
        }
        return null;
    }

    private void postLocationNotification(Context context, Location location) {
        final String position = location.getLatitude() + "," + location.getLongitude();
        final Uri uri = Uri.parse("geo:" + position + "?z=16&q=" + position);
        final Intent mapIntent = new Intent(Intent.ACTION_VIEW, uri);

        PendingIntent notificationIntent = PendingIntent.getActivity(
                context,
                0,
                mapIntent,
                PermissionUtils.pendingIntentImmutableFlags(PendingIntent.FLAG_UPDATE_CURRENT)
        );

        NotificationBuilder notificationBuilder = new NotificationBuilder(context);
        notificationBuilder.createNotification(
                context.getString(R.string.action_alarm_text_title),
                null,
                true,
                notificationIntent
        );
        notificationBuilder.setMessage(context.getString(R.string.notification_display_last_position));
        notificationBuilder.show(1);
    }
}
