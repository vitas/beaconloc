package com.samebits.beacon.locator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.ui.activity.SettingsActivity;
import com.samebits.beacon.locator.util.Constants;
import com.samebits.beacon.locator.util.PreferencesUtil;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class PreferencesKeysCompatibilityTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        PreferencesUtil.clear(context);
    }

    @Test
    public void legacyPreferenceKeysReadDefaultsAndPersist() {
        assertEquals(Constants.DEFAULT_PROJECT_NAME, PreferencesUtil.getDefaultRegionName(context));
        assertEquals(Constants.SORT_DISTANCE_NEAREST_FIRST, PreferencesUtil.getScanBeaconSort(context));
        assertEquals(30000, PreferencesUtil.getManualScanTimeout(context));
        assertTrue(PreferencesUtil.isBackgroundScan(context));
        assertEquals(120000, PreferencesUtil.getBackgroundScanInterval(context));
        assertTrue(PreferencesUtil.isEddystoneLayoutUID(context));
        assertTrue(PreferencesUtil.isEddystoneLayoutURL(context));
        assertFalse(PreferencesUtil.isEddystoneLayoutTLM(context));
        assertEquals(2, PreferencesUtil.getSilentModeProfile(context));

        PreferencesUtil.setScanBeaconSort(context, Constants.SORT_DISTANCE_FAR_FIRST);
        assertEquals(Constants.SORT_DISTANCE_FAR_FIRST, PreferencesUtil.getScanBeaconSort(context));

        PreferencesUtil.setSilentModeProfile(context, 0);
        assertEquals(0, PreferencesUtil.getSilentModeProfile(context));
    }

    @Test
    public void settingsActivityLaunchesWithScanPreferenceFragment() {
        SettingsActivity activity = Robolectric.buildActivity(SettingsActivity.class)
                .create()
                .start()
                .resume()
                .get();
        assertNotNull(activity);
        assertNotNull(activity.getSupportFragmentManager().findFragmentById(android.R.id.content));
    }
}
