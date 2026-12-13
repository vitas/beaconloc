package com.samebits.beacon.locator.ui.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.content.Intent;
import android.view.Menu;
import android.widget.PopupMenu;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class BaseActivityMenuTest {

    @Test
    public void mainMenu_includesPrivacyPolicyAndOmitsDonate() {
        PopupMenu popup = new PopupMenu(ApplicationProvider.getApplicationContext(), null);
        popup.getMenuInflater().inflate(R.menu.menu_main_navigation, popup.getMenu());
        Menu menu = popup.getMenu();

        assertNotNull("Privacy Policy menu item must exist", menu.findItem(R.id.action_privacy_policy));
        int donateId = ApplicationProvider.getApplicationContext().getResources()
                .getIdentifier("action_donate", "id", ApplicationProvider.getApplicationContext().getPackageName());
        if (donateId != 0) {
            assertNull("PayPal Donate menu item must be removed from Play menu", menu.findItem(donateId));
        }
    }

    @Test
    public void privacyPolicyIntent_pointsToCanonicalSameBitsUrl() {
        Intent intent = BaseActivity.createPrivacyPolicyIntent();
        assertEquals(Intent.ACTION_VIEW, intent.getAction());
        assertEquals("https://www.samebits.com/privacy/beacon-locator", intent.getDataString());
    }
}
