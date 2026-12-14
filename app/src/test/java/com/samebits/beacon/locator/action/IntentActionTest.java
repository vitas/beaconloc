package com.samebits.beacon.locator.action;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.content.Intent;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.model.ActionBeacon;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

/**
 * Regression tests for GitHub issue #12: broadcast intent is sent without parameters,
 * so receivers (Automagic, MacroDroid, Tasker intent events...) cannot tell beacons apart.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class IntentActionTest {

    private static final String ACTION = "com.example.home.BEACON";

    private final Application app = ApplicationProvider.getApplicationContext();

    private Intent lastBroadcast() {
        List<Intent> intents = shadowOf(app).getBroadcastIntents();
        assertFalse("No broadcast was sent", intents.isEmpty());
        return intents.get(intents.size() - 1);
    }

    @Test
    public void broadcast_containsBeaconAndEventExtras() {
        ActionBeacon actionBeacon = new ActionBeacon(
                "2f234454-cf6d-4a0f-adf2-f4911ba9ffa6;1;2;FF:FF:FF:FF:FF:FF", "Front door");
        actionBeacon.setEventType(ActionBeacon.EventType.EVENT_LEAVES_REGION);
        actionBeacon.setActionType(ActionBeacon.ActionType.ACTION_INTENT_ACTION);
        actionBeacon.setActionParam(ACTION);

        IAction action = ActionExecutor.actionBuilder(actionBeacon);
        action.execute(app);

        Intent intent = lastBroadcast();
        assertEquals(ACTION, intent.getAction());
        assertEquals("2f234454-cf6d-4a0f-adf2-f4911ba9ffa6;1;2;FF:FF:FF:FF:FF:FF",
                intent.getStringExtra(IntentAction.EXTRA_BEACON_ID));
        assertEquals("Front door", intent.getStringExtra(IntentAction.EXTRA_BEACON_NAME));
        assertEquals("2f234454-cf6d-4a0f-adf2-f4911ba9ffa6", intent.getStringExtra(IntentAction.EXTRA_UUID));
        assertEquals("1", intent.getStringExtra(IntentAction.EXTRA_MAJOR));
        assertEquals("2", intent.getStringExtra(IntentAction.EXTRA_MINOR));
        assertEquals("leave", intent.getStringExtra(IntentAction.EXTRA_EVENT));
    }

    @Test
    public void broadcast_withoutBeaconContext_stillSendsPlainIntent() {
        new IntentAction(ACTION, null).execute(app);

        Intent intent = lastBroadcast();
        assertEquals(ACTION, intent.getAction());
        assertTrue(intent.getExtras() == null || !intent.hasExtra(IntentAction.EXTRA_BEACON_ID));
    }
}
