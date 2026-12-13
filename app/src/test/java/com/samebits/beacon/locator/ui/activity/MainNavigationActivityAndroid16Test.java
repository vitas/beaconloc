package com.samebits.beacon.locator.ui.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Application;
import android.os.Looper;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.util.PermissionUtils;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MainNavigationActivityAndroid16Test {

    @Test
    public void predictiveBackDispatcher_closesOpenDrawerInsteadOfFinishingActivity() {
        Application app = ApplicationProvider.getApplicationContext();
        shadowOf(app).grantPermissions(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.POST_NOTIFICATIONS
        );

        MainNavigationActivity activity = Robolectric.buildActivity(MainNavigationActivity.class)
                .create()
                .start()
                .resume()
                .visible()
                .get();

        DrawerLayout drawer = activity.findViewById(R.id.drawer_layout);
        drawer.openDrawer(GravityCompat.START, false);
        drawer.layout(0, 0, 1080, 1920);
        shadowOf(Looper.getMainLooper()).idle();
        assertTrue("Precondition: drawer should be open", drawer.isDrawerOpen(GravityCompat.START));

        activity.getOnBackPressedDispatcher().onBackPressed();
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        drawer.computeScroll();
        shadowOf(Looper.getMainLooper()).idle();

        assertFalse("Back gesture should close open drawer", drawer.isDrawerOpen(GravityCompat.START));
        assertFalse("Activity must not finish when closing drawer", activity.isFinishing());
    }

    @Test
    public void missingScanPermissions_isEmptyWhenScanGrantedEvenIfPostNotificationsDenied() {
        Application app = ApplicationProvider.getApplicationContext();
        shadowOf(app).grantPermissions(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
        );
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS);

        assertEquals(0, PermissionUtils.missingScanPermissions(app).length);
    }
}
