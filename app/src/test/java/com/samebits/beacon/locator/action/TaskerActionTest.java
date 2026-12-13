package com.samebits.beacon.locator.action;

import static org.junit.Assert.assertNotNull;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class TaskerActionTest {

    @Test
    public void registerCompletionReceiver_usesExportedFlagSafeOnApi34() {
        Context context = ApplicationProvider.getApplicationContext();
        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
            }
        };
        IntentFilter filter = new IntentFilter("net.dinglisch.android.tasker.ACTION_TASK_COMPLETE");

        TaskerAction.registerCompletionReceiver(context, receiver, filter);
        assertNotNull(receiver);
        context.unregisterReceiver(receiver);
    }
}
