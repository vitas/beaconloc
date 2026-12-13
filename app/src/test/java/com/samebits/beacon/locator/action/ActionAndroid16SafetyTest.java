package com.samebits.beacon.locator.action;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ResolveInfo;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.NotificationAction;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowApplication;
import org.robolectric.shadows.ShadowNotificationManager;
import org.robolectric.shadows.ShadowPackageManager;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ActionAndroid16SafetyTest {

    private Application app;
    private NotificationManager notificationManager;
    private ShadowNotificationManager shadowNotificationManager;

    @Before
    public void setUp() {
        app = ApplicationProvider.getApplicationContext();
        notificationManager = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        shadowNotificationManager = shadowOf(notificationManager);
        notificationManager.cancelAll();
        ShadowApplication shadowApp = shadowOf(app);
        shadowApp.grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
    }

    @Test
    public void webAction_whenInBackground_postsTapToOpenNotificationInsteadOfStartingActivity() {
        WebAction action = new WebAction("https://www.samebits.com", new NotificationAction());
        action.execute(app);

        List<Notification> notifications = shadowNotificationManager.getAllNotifications();
        assertFalse("Expected fallback notification when app is in background", notifications.isEmpty());
        Notification posted = notifications.get(0);
        assertNotNull(posted.contentIntent);
        Intent targetIntent = shadowOf(posted.contentIntent).getSavedIntent();
        assertEquals(Intent.ACTION_VIEW, targetIntent.getAction());
        assertEquals("https://www.samebits.com", targetIntent.getDataString());
    }

    @Test
    public void startAppAction_whenInBackground_postsTapToOpenNotificationForResolvedPackage() {
        ShadowPackageManager spm = shadowOf(app.getPackageManager());
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        ResolveInfo resolveInfo = new ResolveInfo();
        resolveInfo.activityInfo = new ActivityInfo();
        resolveInfo.activityInfo.packageName = "com.example.targetapp";
        resolveInfo.activityInfo.name = "com.example.targetapp.MainActivity";
        spm.addResolveInfoForIntent(launcherIntent, resolveInfo);

        StartAppAction action = new StartAppAction("com.example.targetapp", new NotificationAction());
        action.execute(app);

        List<Notification> notifications = shadowNotificationManager.getAllNotifications();
        assertFalse("Expected fallback notification for StartAppAction in background", notifications.isEmpty());
        Notification posted = notifications.get(0);
        assertNotNull(posted.contentIntent);
        Intent targetIntent = shadowOf(posted.contentIntent).getSavedIntent();
        assertEquals("com.example.targetapp", targetIntent.getComponent().getPackageName());
    }

    @Test
    public void silentOnAction_withoutNotificationPolicyAccess_returnsErrorWithoutThrowing() {
        shadowNotificationManager.setNotificationPolicyAccessGranted(false);
        SilentOnAction action = new SilentOnAction("", new NotificationAction());
        String result = action.execute(app);
        assertEquals(app.getString(R.string.action_silent_dnd_permission_required), result);
    }

    @Test
    public void silentOffAction_withoutNotificationPolicyAccess_returnsErrorWithoutThrowing() {
        shadowNotificationManager.setNotificationPolicyAccessGranted(false);
        SilentOffAction action = new SilentOffAction("", new NotificationAction());
        String result = action.execute(app);
        assertEquals(app.getString(R.string.action_silent_dnd_permission_required), result);
    }
}
