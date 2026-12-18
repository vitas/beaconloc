/*
 *
 *  Copyright (c) 2015 SameBits UG. All rights reserved.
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

package com.samebits.beacon.locator.ui.activity;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.TextAppearanceSpan;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;
import androidx.core.os.BundleCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.samebits.beacon.locator.BeaconLocatorApp;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.action.ActionExecutor;
import com.samebits.beacon.locator.action.IAction;
import com.samebits.beacon.locator.model.ActionBeacon;
import com.samebits.beacon.locator.model.NotificationAction;
import com.samebits.beacon.locator.model.TrackedBeacon;
import com.samebits.beacon.locator.util.Constants;
import com.samebits.beacon.locator.util.EdgeToEdgeHelper;
import com.samebits.beacon.locator.viewModel.BeaconViewModel;

/** The page where an action is set up: when it runs, what it does, and how it notifies. */
public class BeaconActionActivity extends AppCompatActivity {

    /** In the order of the values of {@link ActionBeacon.EventType}. */
    private static final int[] EVENT_BUTTONS =
            {R.id.editor_event_enters, R.id.editor_event_leaves, R.id.editor_event_near};

    private ActionBeacon mAction;

    private CompoundButton mEnabled;
    private TextView mName;
    private RadioGroup mEvent;
    private TextInputLayout mParamLayout;
    private TextView mParam;
    private View mTest;
    private CompoundButton mNotify;
    private View mNotifyOptions;
    private TextView mMessage;
    private TextView mSoundName;
    private CompoundButton mVibrate;

    private final ActivityResultLauncher<Intent> mSoundPicker =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri sound = IntentCompat.getParcelableExtra(result.getData(),
                            RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri.class);
                    mAction.getNotification().setRingtone(sound != null ? sound.toString()
                            : getString(R.string.pref_bn_none_notification_action_ringtone));
                    showSoundName();
                }
            });

    public static Intent getStartIntent(Context context) {
        return new Intent(context, BeaconActionActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_beacon_action);
        EdgeToEdgeHelper.applyFormInsets(findViewById(R.id.editor_root), findViewById(R.id.editor_page));
        ((MaterialToolbar) findViewById(R.id.toolbar)).setNavigationOnClickListener(v -> finish());
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            // There the page puts the cursor in its first field as soon as it opens.
            findViewById(R.id.editor_focus_catcher).setFocusableInTouchMode(true);
        }

        mEnabled = findViewById(R.id.editor_enabled);
        mName = findViewById(R.id.editor_name);
        mEvent = findViewById(R.id.editor_event);
        mParamLayout = findViewById(R.id.editor_param_layout);
        mParam = findViewById(R.id.editor_param);
        mTest = findViewById(R.id.editor_test);
        mNotify = findViewById(R.id.editor_notify);
        mNotifyOptions = findViewById(R.id.editor_notify_options);
        mMessage = findViewById(R.id.editor_message);
        mSoundName = findViewById(R.id.editor_sound_name);
        mVibrate = findViewById(R.id.editor_vibrate);

        mAction = savedInstanceState != null
                ? BundleCompat.getParcelable(savedInstanceState, Constants.ARG_ACTION_BEACON, ActionBeacon.class)
                : IntentCompat.getParcelableExtra(getIntent(), Constants.ARG_ACTION_BEACON, ActionBeacon.class);
        showAction();
        showBeacon();

        mNotify.setOnCheckedChangeListener((view, checked) -> updateViews());
        mTest.setOnClickListener(v -> tryAction());
        findViewById(R.id.editor_sound).setOnClickListener(v -> pickSound());
        mParam.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                mParamLayout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable text) {
            }
        });
    }

    private void showAction() {
        mEnabled.setChecked(mAction.isEnabled());
        mName.setText(mAction.getName());

        describeEvent(R.id.editor_event_enters, R.string.mv_event_type_enters_region, R.string.editor_event_enters);
        describeEvent(R.id.editor_event_leaves, R.string.mv_event_type_leaves_region, R.string.editor_event_leaves);
        describeEvent(R.id.editor_event_near, R.string.mv_event_type_near_you, R.string.editor_event_near);
        mEvent.check(EVENT_BUTTONS[mAction.getEventType().getValue()]);

        MaterialAutoCompleteTextView type = findViewById(R.id.editor_type);
        type.setText(getResources().getStringArray(R.array.action_types)[mAction.getActionType().getValue()], false);
        type.setOnItemClickListener((parent, view, position, id) -> {
            mAction.setActionType(ActionBeacon.ActionType.fromInt(position));
            mParamLayout.setError(null);
            updateViews();
        });
        mParam.setText(mAction.getActionParam());

        NotificationAction notification = mAction.getNotification();
        mNotify.setChecked(notification.isEnabled());
        mMessage.setText(isOwnMessage(notification.getMessage()) ? notification.getMessage() : "");
        mVibrate.setChecked(notification.isVibrate());
        showSoundName();

        updateViews();
    }

    private void describeEvent(int button, @StringRes int name, @StringRes int description) {
        SpannableStringBuilder text = new SpannableStringBuilder(getString(name)).append('\n');
        int start = text.length();
        text.append(getString(description));
        text.setSpan(new TextAppearanceSpan(this, R.style.EditorSupportingText),
                start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ((RadioButton) findViewById(button)).setText(text);
    }

    /** Without a message of its own, an action shows its name. Earlier versions stored a filler text. */
    private boolean isOwnMessage(String message) {
        return message != null && !message.equals(mAction.getName())
                && !message.equals(getString(R.string.pref_bn_default_notification_action_message));
    }

    private void showBeacon() {
        TrackedBeacon beacon = BeaconLocatorApp.from(this).getComponent().dataManager()
                .getBeacon(mAction.getBeaconId());
        if (beacon.getId() == null) {
            return; // It has been deleted in the meantime.
        }
        BeaconViewModel viewModel = new BeaconViewModel(this, beacon);
        ((TextView) findViewById(R.id.editor_beacon_name)).setText(viewModel.getName());
        ((TextView) findViewById(R.id.editor_beacon_identifiers)).setText(viewModel.getIdentifiers());
    }

    private void showSoundName() {
        String sound = mAction.getNotification().getRingtone();
        if (sound == null || sound.isEmpty()
                || sound.equals(getString(R.string.pref_bn_none_notification_action_ringtone))) {
            mSoundName.setText(R.string.editor_no_sound);
        } else {
            Ringtone ringtone = RingtoneManager.getRingtone(this, Uri.parse(sound));
            mSoundName.setText(ringtone != null ? ringtone.getTitle(this) : sound);
        }
    }

    /** Shows only what matters for the chosen action. */
    private void updateViews() {
        ActionBeacon.ActionType type = mAction.getActionType();
        boolean needsParam = ActionExecutor.actionBuilder(mAction).isParamRequired();
        mParamLayout.setVisibility(needsParam ? View.VISIBLE : View.GONE);
        if (needsParam) {
            mParamLayout.setHint(getParamName(type));
        }
        mNotifyOptions.setVisibility(mNotify.isChecked() ? View.VISIBLE : View.GONE);
        mTest.setEnabled(type != ActionBeacon.ActionType.ACTION_NONE || mNotify.isChecked());
    }

    @StringRes
    private static int getParamName(ActionBeacon.ActionType type) {
        switch (type) {
            case ACTION_INTENT_ACTION:
                return R.string.editor_param_intent;
            case ACTION_START_APP:
                return R.string.editor_param_package;
            case ACTION_TASKER:
                return R.string.editor_param_task;
            default:
                return R.string.editor_param_address;
        }
    }

    /** Takes over what is on the screen. */
    private void readAction() {
        String name = mName.getText().toString();
        mAction.setName(name.trim().isEmpty() ? getString(R.string.pref_bd_default_name) : name);
        mAction.setIsEnabled(mEnabled.isChecked());
        for (int event = 0; event < EVENT_BUTTONS.length; event++) {
            if (mEvent.getCheckedRadioButtonId() == EVENT_BUTTONS[event]) {
                mAction.setEventType(ActionBeacon.EventType.fromInt(event));
            }
        }
        mAction.setActionParam(mParam.getText().toString());

        NotificationAction notification = mAction.getNotification();
        String message = mMessage.getText().toString();
        notification.setIsEnabled(mNotify.isChecked());
        notification.setMessage(message.trim().isEmpty() ? mAction.getName() : message);
        notification.setIsVibrate(mVibrate.isChecked());
    }

    private void tryAction() {
        readAction();
        IAction action = ActionExecutor.actionBuilder(mAction);
        if (action.isParamRequired() && mAction.getActionParam().trim().isEmpty()) {
            mParamLayout.setError(getString(R.string.editor_param_missing));
            mParam.requestFocus();
            return;
        }
        String problem = BeaconLocatorApp.from(this).getComponent().actionExecutor().storeAndExecute(action);
        Snackbar.make(mTest, problem != null ? problem : getString(R.string.editor_test_started),
                Snackbar.LENGTH_LONG).show();
    }

    private void pickSound() {
        Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, getString(R.string.dialog_title_select_ringtone));
        String sound = mAction.getNotification().getRingtone();
        if (sound != null && !sound.isEmpty()
                && !sound.equals(getString(R.string.pref_bn_none_notification_action_ringtone))) {
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(sound));
        }
        mSoundPicker.launch(intent);
    }

    /** Keeps what no field on the page keeps by itself: the chosen action and the sound. */
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putParcelable(Constants.ARG_ACTION_BEACON, mAction);
    }

    /** Every way out of this page hands back the action, so leaving it saves. */
    @Override
    public void finish() {
        readAction();
        setResult(Activity.RESULT_OK, new Intent().putExtra(Constants.ARG_ACTION_BEACON, mAction));
        super.finish();
    }
}
