package com.samebits.beacon.locator.ui.activity;

import static com.samebits.beacon.locator.testutil.TestApp.idle;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcel;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AutoCompleteTextView;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputLayout;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.ActionBeacon;
import com.samebits.beacon.locator.model.ActionBeacon.ActionType;
import com.samebits.beacon.locator.model.ActionBeacon.EventType;
import com.samebits.beacon.locator.model.TrackedBeacon;
import com.samebits.beacon.locator.testutil.TestApp;
import com.samebits.beacon.locator.util.Constants;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.util.ReflectionHelpers;

/** The page where an action is set up. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp")
public class BeaconActionActivityTest {

    private static final String OLD_DEFAULT_MESSAGE = "Default Message (Replace with yours)";
    private static final String SILENT = "None (Silent)";
    private static final String[] ACTION_NAMES = {"None", "Call URL in background", "Broadcast intent",
            "Start application", "Silent sound profile", "Normal sound profile", "Get location", "Tasker",
            "Open web page"};

    private TrackedBeacon beacon;
    private ActivityController<BeaconActionActivity> controller;

    @Before
    public void setUp() {
        beacon = TestApp.store(TestApp.iBeacon("Front door", 101, 1.2));
    }

    @After
    public void tearDown() {
        controller.close();
    }

    // What was stored must not change by just looking at it

    @Test
    public void openingAndClosing_changesNothing() {
        for (ActionType type : ActionType.values()) {
            for (EventType event : EventType.values()) {
                ActionBeacon action = fullAction();
                action.setActionType(type);
                action.setEventType(event);

                open(action);
                ActionBeacon result = close();

                String what = type + " " + event;
                assertEquals(what, 42, result.getId());
                assertEquals(what, beacon.getId(), result.getBeaconId());
                assertEquals(what, "Welcome home", result.getName());
                assertEquals(what, event, result.getEventType());
                assertEquals(what, type, result.getActionType());
                assertEquals(what, "https://example.com", result.getActionParam());
                assertTrue(what, result.isEnabled());
                assertTrue(what, result.getNotification().isEnabled());
                assertEquals(what, "Hello", result.getNotification().getMessage());
                assertEquals(what, "content://ringtone/1", result.getNotification().getRingtone());
                assertTrue(what, result.getNotification().isVibrate());
                controller.close();
            }
        }
    }

    @Test
    public void newAction_staysOffAndDoesNothing() {
        open(new ActionBeacon(beacon.getId(), "New action"));

        ActionBeacon result = close();

        assertFalse(result.isEnabled());
        assertEquals(EventType.EVENT_ENTERS_REGION, result.getEventType());
        assertEquals(ActionType.ACTION_NONE, result.getActionType());
        assertEquals("", result.getActionParam());
        assertFalse(result.getNotification().isEnabled());
        assertFalse(result.getNotification().isVibrate());
        assertEquals("", result.getNotification().getRingtone());
    }

    // Editing

    @Test
    public void edits_areHandedBack() {
        open(new ActionBeacon(beacon.getId(), "New action"));

        this.<CompoundButton>view(R.id.editor_enabled).performClick();
        type(R.id.editor_name, "Lights on");
        view(R.id.editor_event_near).performClick();
        choose(ActionType.ACTION_URL);
        type(R.id.editor_param, "http://192.168.1.20/on");
        view(R.id.editor_notify).performClick();
        type(R.id.editor_message, "Lights are on");
        view(R.id.editor_vibrate).performClick();
        ActionBeacon result = close();

        assertTrue(result.isEnabled());
        assertEquals("Lights on", result.getName());
        assertEquals(EventType.EVENT_NEAR_YOU, result.getEventType());
        assertEquals(ActionType.ACTION_URL, result.getActionType());
        assertEquals("http://192.168.1.20/on", result.getActionParam());
        assertTrue(result.getNotification().isEnabled());
        assertEquals("Lights are on", result.getNotification().getMessage());
        assertTrue(result.getNotification().isVibrate());
    }

    @Test
    public void everyEvent_canBeChosen() {
        open(fullAction());
        view(R.id.editor_event_leaves).performClick();
        assertEquals(EventType.EVENT_LEAVES_REGION, close().getEventType());
        controller.close();

        ActionBeacon action = fullAction();
        action.setEventType(EventType.EVENT_LEAVES_REGION);
        open(action);
        view(R.id.editor_event_enters).performClick();
        assertEquals(EventType.EVENT_ENTERS_REGION, close().getEventType());
    }

    @Test
    public void everyActionType_canBeChosen() {
        for (ActionType type : ActionType.values()) {
            open(fullAction());
            choose(type);
            assertEquals(type, close().getActionType());
            controller.close();

            ActionBeacon action = fullAction();
            action.setActionType(type);
            open(action);
            assertEquals(ACTION_NAMES[type.getValue()], text(R.id.editor_type));
            controller.close();
        }
        open(fullAction());
    }

    @Test
    public void rotating_keepsEdits() {
        open(new ActionBeacon(beacon.getId(), "New action"));
        type(R.id.editor_name, "Lights on");
        view(R.id.editor_event_leaves).performClick();
        choose(ActionType.ACTION_TASKER);
        type(R.id.editor_param, "Lights");
        view(R.id.editor_notify).performClick();

        controller.recreate();
        idle();

        assertEquals("Tasker", text(R.id.editor_type));
        assertEquals("Every action is still on offer", ACTION_NAMES.length,
                this.<AutoCompleteTextView>view(R.id.editor_type).getAdapter().getCount());
        assertShown(R.id.editor_param_layout, true);
        assertShown(R.id.editor_notify_options, true);
        ActionBeacon result = close();
        assertEquals("Lights on", result.getName());
        assertEquals(EventType.EVENT_LEAVES_REGION, result.getEventType());
        assertEquals(ActionType.ACTION_TASKER, result.getActionType());
        assertEquals("Lights", result.getActionParam());
        assertTrue(result.getNotification().isEnabled());
    }

    /** Android may end the app behind the sound picker, and then starts the page from what it saved. */
    @Test
    public void startingAgainFromSavedState_keepsEdits() {
        open(new ActionBeacon(beacon.getId(), "New action"));
        type(R.id.editor_name, "Lights on");
        choose(ActionType.ACTION_TASKER);
        type(R.id.editor_param, "Lights");
        pickSound(Uri.parse("content://media/internal/audio/media/7"));
        Parcel saved = Parcel.obtain();
        Bundle state = new Bundle();
        controller.saveInstanceState(state);
        saved.writeBundle(state);
        controller.close();

        saved.setDataPosition(0);
        Intent intent = BeaconActionActivity.getStartIntent(TestApp.get())
                .putExtra(Constants.ARG_ACTION_BEACON, new ActionBeacon(beacon.getId(), "New action"));
        controller = Robolectric.buildActivity(BeaconActionActivity.class, intent)
                .setup(saved.readBundle(getClass().getClassLoader()));
        idle();

        assertEquals("Tasker", text(R.id.editor_type));
        ActionBeacon result = close();
        assertEquals("Lights on", result.getName());
        assertEquals(ActionType.ACTION_TASKER, result.getActionType());
        assertEquals("Lights", result.getActionParam());
        assertEquals("content://media/internal/audio/media/7", result.getNotification().getRingtone());
    }

    @Test
    public void upButton_savesLikeBack() {
        open(fullAction());
        type(R.id.editor_name, "Changed");

        ViewGroup toolbar = view(R.id.toolbar);
        for (int i = 0; i < toolbar.getChildCount(); i++) {
            if (toolbar.getChildAt(i) instanceof ImageButton) {
                toolbar.getChildAt(i).performClick();
            }
        }

        assertTrue(controller.get().isFinishing());
        assertEquals("Changed", result().getName());
    }

    // Name and message

    @Test
    public void emptyName_becomesTheDefaultName() {
        open(fullAction());
        type(R.id.editor_name, "  ");

        assertEquals("New action", close().getName());
    }

    @Test
    public void emptyMessage_becomesTheName() {
        open(fullAction());
        type(R.id.editor_message, "");

        assertEquals("Welcome home", close().getNotification().getMessage());
    }

    @Test
    public void messageTakenFromTheName_followsTheName() {
        ActionBeacon action = fullAction();
        action.getNotification().setMessage("Welcome home");
        open(action);
        assertEquals("", text(R.id.editor_message));

        type(R.id.editor_name, "Hello there");

        assertEquals("Hello there", close().getNotification().getMessage());
    }

    /** Earlier versions stored this text for everybody who did not write a message. */
    @Test
    public void oldPlaceholderMessage_countsAsEmpty() {
        ActionBeacon action = fullAction();
        action.getNotification().setMessage(OLD_DEFAULT_MESSAGE);
        open(action);

        assertEquals("", text(R.id.editor_message));
        assertEquals("Welcome home", close().getNotification().getMessage());
    }

    // What an action does

    @Test
    public void parameter_isAskedForOnlyWhenTheActionNeedsIt() {
        open(new ActionBeacon(beacon.getId(), "New action"));
        assertShown(R.id.editor_param_layout, false);

        assertParameter(ActionType.ACTION_URL, "Address");
        assertParameter(ActionType.ACTION_WEB, "Address");
        assertParameter(ActionType.ACTION_INTENT_ACTION, "Intent action");
        assertParameter(ActionType.ACTION_START_APP, "Package name");
        assertParameter(ActionType.ACTION_TASKER, "Task name");
        assertParameter(ActionType.ACTION_SET_SILENT_ON, null);
        assertParameter(ActionType.ACTION_SET_SILENT_OFF, null);
        assertParameter(ActionType.ACTION_GET_LOCATION, null);
        assertParameter(ActionType.ACTION_NONE, null);
    }

    @Test
    public void parameter_survivesTryingAnotherAction() {
        ActionBeacon action = fullAction();
        action.setActionType(ActionType.ACTION_URL);
        open(action);

        choose(ActionType.ACTION_NONE);
        choose(ActionType.ACTION_WEB);

        assertEquals("https://example.com", text(R.id.editor_param));
    }

    @Test
    public void test_runsTheActionTheWayItIsOnTheScreen() {
        open(new ActionBeacon(beacon.getId(), "New action"));
        type(R.id.editor_name, "Lights on");
        choose(ActionType.ACTION_INTENT_ACTION);
        type(R.id.editor_param, "com.example.LIGHTS");

        view(R.id.editor_test).performClick();
        idle();

        Intent sent = lastBroadcast("com.example.LIGHTS");
        assertNotNull(sent);
        assertEquals("Lights on", sent.getStringExtra("beacon_name"));
        assertEquals("Action started", snackbarText());
    }

    @Test
    public void test_withoutTheParameter_saysWhatIsMissing() {
        open(new ActionBeacon(beacon.getId(), "New action"));
        choose(ActionType.ACTION_INTENT_ACTION);

        view(R.id.editor_test).performClick();
        idle();
        assertEquals("Enter this first", paramError());

        type(R.id.editor_param, "com.example.LIGHTS");
        assertNull(paramError());
    }

    @Test
    public void test_thatFails_saysWhy() {
        open(new ActionBeacon(beacon.getId(), "New action"));
        choose(ActionType.ACTION_START_APP);
        type(R.id.editor_param, "com.example.missing");

        view(R.id.editor_test).performClick();
        idle();

        assertEquals("Can not start application, not exists", snackbarText());
    }

    @Test
    public void test_isOffWhileThereIsNothingToRun() {
        open(new ActionBeacon(beacon.getId(), "New action"));
        assertFalse(view(R.id.editor_test).isEnabled());

        view(R.id.editor_notify).performClick();
        assertTrue("A notification can be tested", view(R.id.editor_test).isEnabled());

        view(R.id.editor_notify).performClick();
        choose(ActionType.ACTION_GET_LOCATION);
        assertTrue(view(R.id.editor_test).isEnabled());
    }

    // Notification

    @Test
    public void notificationOptions_areThereOnlyWhenNotifying() {
        open(new ActionBeacon(beacon.getId(), "New action"));
        assertShown(R.id.editor_notify_options, false);

        view(R.id.editor_notify).performClick();
        assertShown(R.id.editor_notify_options, true);
    }

    @Test
    public void sound_isNoSoundUntilOneIsChosen() {
        ActionBeacon action = fullAction();
        action.getNotification().setRingtone("");
        open(action);
        assertEquals("No sound", text(R.id.editor_sound_name));
        controller.close();

        action.getNotification().setRingtone(SILENT);
        open(action);
        assertEquals("No sound", text(R.id.editor_sound_name));
    }

    @Test
    public void chosenSound_isHandedBack() {
        open(fullAction());

        pickSound(Uri.parse("content://media/internal/audio/media/7"));

        assertEquals("content://media/internal/audio/media/7", close().getNotification().getRingtone());
    }

    /** The notification code looks for this exact text, and older versions have stored it. */
    @Test
    public void chosenSilence_isStoredTheWayItAlwaysWas() {
        open(fullAction());

        pickSound(null);

        assertEquals("No sound", text(R.id.editor_sound_name));
        assertEquals(SILENT, close().getNotification().getRingtone());
    }

    // The beacon

    @Test
    public void page_saysWhichBeaconItIsAbout() {
        open(fullAction());

        assertEquals("Front door", text(R.id.editor_beacon_name));
        assertEquals("UUID e2c56db5-dffb-48d2-b060-d0f5a71096e0\nMajor 1, Minor 101",
                text(R.id.editor_beacon_identifiers));
    }

    @Test
    public void page_opensForEveryKindOfBeacon() {
        beacon = TestApp.store(TestApp.eddystoneUid());
        open(fullAction());
        assertEquals("Namespace 0xf7826da6bc5b71e0893e\nInstance 0x4b6f6b6f3031", text(R.id.editor_beacon_identifiers));
        controller.close();

        beacon = TestApp.store(TestApp.eddystoneUrl("https://example.com"));
        open(fullAction());
        assertEquals("URL https://example.com", text(R.id.editor_beacon_identifiers));
    }

    /** The beacon can be deleted from a second copy of the app while its action is open. */
    @Test
    public void page_opensWithoutItsBeacon() {
        ActionBeacon action = fullAction();
        action.setBeaconId("gone");

        open(action);

        assertEquals("", text(R.id.editor_beacon_identifiers));
        assertEquals("Welcome home", close().getName());
    }

    /** Before Android 9 a page gives the focus to something as soon as it opens. */
    @Test
    public void page_staysAtItsTopWhenItGetsTheFocus() {
        open(fullAction());

        assertTrue(controller.get().getWindow().getDecorView().restoreDefaultFocus());

        assertEquals(0, view(R.id.editor_page).getScrollY());
    }

    /** Android 8 and older put the cursor in the first field, which looks as if it waited for typing. */
    @Test
    public void opening_onAndroid8_putsNoCursorInTheName() {
        int sdk = Build.VERSION.SDK_INT;
        ReflectionHelpers.setStaticField(Build.VERSION.class, "SDK_INT", Build.VERSION_CODES.O_MR1);
        try {
            open(fullAction());
            // There an empty view can take the focus too. The first view made sets this, so it goes after.
            ReflectionHelpers.setStaticField(View.class, "sCanFocusZeroSized", true);
            View window = controller.get().getWindow().getDecorView();

            // What the window does there when it opens after a touch.
            enterTouchMode(window);
            window.requestFocus(View.FOCUS_FORWARD);

            View focused = window.findFocus();
            assertNotNull(focused);
            assertFalse(String.valueOf(focused), focused instanceof EditText);
            assertEquals(0, view(R.id.editor_page).getScrollY());
        } finally {
            ReflectionHelpers.setStaticField(Build.VERSION.class, "SDK_INT", sdk);
            ReflectionHelpers.setStaticField(View.class, "sCanFocusZeroSized", false);
        }
    }

    /** Robolectric's windows stay out of touch mode, where only text fields take the focus. */
    private static void enterTouchMode(View window) {
        ReflectionHelpers.callInstanceMethod(window.getParent(), "ensureTouchModeLocally",
                ReflectionHelpers.ClassParameter.from(boolean.class, true));
        assertTrue(window.isInTouchMode());
    }

    // Screen edges

    @Test
    public void keyboard_shrinksThePage() {
        open(fullAction());
        View root = view(R.id.editor_root);
        View page = view(R.id.editor_page);
        int bottom = page.getPaddingBottom();

        ViewCompat.dispatchApplyWindowInsets(root, insets(24, 48, 0));
        assertEquals(24, root.getPaddingTop());
        assertEquals(0, root.getPaddingBottom());
        assertEquals("The page ends above the navigation bar", bottom + 48, page.getPaddingBottom());

        ViewCompat.dispatchApplyWindowInsets(root, insets(24, 48, 600));
        assertEquals("The page ends above the keyboard", 600, root.getPaddingBottom());
        assertEquals(bottom, page.getPaddingBottom());
    }

    private static WindowInsetsCompat insets(int statusBar, int navigationBar, int keyboard) {
        return new WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusBar, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navigationBar))
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard))
                .build();
    }

    private ActionBeacon fullAction() {
        ActionBeacon action = new ActionBeacon(beacon.getId(), "Welcome home");
        action.setId(42);
        action.setEventType(EventType.EVENT_ENTERS_REGION);
        action.setActionType(ActionType.ACTION_WEB);
        action.setActionParam("https://example.com");
        action.setIsEnabled(true);
        action.getNotification().setIsEnabled(true);
        action.getNotification().setMessage("Hello");
        action.getNotification().setRingtone("content://ringtone/1");
        action.getNotification().setIsVibrate(true);
        return action;
    }

    private void open(ActionBeacon action) {
        Intent intent = BeaconActionActivity.getStartIntent(TestApp.get())
                .putExtra(Constants.ARG_ACTION_BEACON, action);
        controller = Robolectric.buildActivity(BeaconActionActivity.class, intent).setup();
        idle();
    }

    private ActionBeacon close() {
        controller.get().finish();
        return result();
    }

    private ActionBeacon result() {
        assertEquals(Activity.RESULT_OK, shadowOf(controller.get()).getResultCode());
        return shadowOf(controller.get()).getResultIntent().getParcelableExtra(Constants.ARG_ACTION_BEACON);
    }

    private <T extends View> T view(int id) {
        return controller.get().findViewById(id);
    }

    private String text(int id) {
        return this.<TextView>view(id).getText().toString();
    }

    private void type(int id, String text) {
        this.<TextView>view(id).setText(text);
    }

    private void choose(ActionType type) {
        AutoCompleteTextView menu = view(R.id.editor_type);
        int position = type.getValue();
        menu.getOnItemClickListener().onItemClick(null, null, position, position);
        idle();
    }

    private void assertParameter(ActionType type, String label) {
        choose(type);
        assertShown(R.id.editor_param_layout, label != null);
        if (label != null) {
            assertEquals(type.name(), label, String.valueOf(this.<TextInputLayout>view(R.id.editor_param_layout).getHint()));
        }
    }

    private void assertShown(int id, boolean shown) {
        assertEquals(shown ? View.VISIBLE : View.GONE, view(id).getVisibility());
    }

    private String paramError() {
        CharSequence error = this.<TextInputLayout>view(R.id.editor_param_layout).getError();
        return error == null ? null : error.toString();
    }

    private String snackbarText() {
        TextView text = view(com.google.android.material.R.id.snackbar_text);
        return text == null ? null : text.getText().toString();
    }

    private void pickSound(Uri sound) {
        view(R.id.editor_sound).performClick();
        ShadowActivity.IntentForResult picker = shadowOf(controller.get()).getNextStartedActivityForResult();
        assertEquals(RingtoneManager.ACTION_RINGTONE_PICKER, picker.intent.getAction());
        shadowOf(controller.get()).receiveResult(picker.intent, Activity.RESULT_OK,
                new Intent().putExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, sound));
        idle();
    }

    private static Intent lastBroadcast(String action) {
        for (Intent intent : shadowOf((Application) TestApp.get()).getBroadcastIntents()) {
            if (action.equals(intent.getAction())) {
                return intent;
            }
        }
        return null;
    }
}
