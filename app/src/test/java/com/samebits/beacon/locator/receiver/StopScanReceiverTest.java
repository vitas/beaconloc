package com.samebits.beacon.locator.receiver;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.util.Constants;
import com.samebits.beacon.locator.util.PreferencesUtil;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class StopScanReceiverTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        PreferencesUtil.clear(context);
    }

    @Test
    public void onReceive_stopAction_disablesBackgroundScanPreference() {
        assertTrue(PreferencesUtil.isBackgroundScan(context));

        StopScanReceiver receiver = new StopScanReceiver();
        Intent intent = new Intent(Constants.ACTION_STOP_FOREGROUND_SCAN);
        receiver.onReceive(context, intent);

        assertFalse(PreferencesUtil.isBackgroundScan(context));
    }
}
