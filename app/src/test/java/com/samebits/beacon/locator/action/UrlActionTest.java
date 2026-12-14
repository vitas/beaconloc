package com.samebits.beacon.locator.action;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.pm.ApplicationInfo;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Regression tests for GitHub issue #27: action type "open url" not working.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class UrlActionTest {

    private final Context context = ApplicationProvider.getApplicationContext();

    @Test
    public void manifest_allowsCleartextHttpForLocalHomeAutomationUrls() {
        int flags = context.getApplicationInfo().flags;
        assertTrue("usesCleartextTraffic must be enabled so http:// URL actions work on Android 9+",
                (flags & ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC) != 0);
    }

    @Test
    public void urlWithoutHttpScheme_returnsErrorInsteadOfSilentlyDoingNothing() {
        String result = new UrlAction("192.168.1.10/json.htm?type=command", null).execute(context);
        assertEquals(context.getString(R.string.action_urlaction_error), result);
    }

    @Test
    public void unsupportedScheme_returnsError() {
        String result = new UrlAction("ftp://example.com/file", null).execute(context);
        assertEquals(context.getString(R.string.action_urlaction_error), result);
    }
}
