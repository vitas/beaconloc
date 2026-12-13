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

package com.samebits.beacon.locator.ui.fragment;


import android.app.Activity;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.IntentCompat;
import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.util.Constants;

/**
 * Created by vitas on 20/12/15.
 */
public class BeaconNotificationPageFragment extends PageBeaconFragment {

    private String mNoneRintoneValue = "";

    private final ActivityResultLauncher<Intent> mRingtonePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri ringtoneUri = IntentCompat.getParcelableExtra(
                            result.getData(),
                            RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                            Uri.class
                    );
                    Log.d(Constants.TAG, "Selected Ringtone Uri: " + ringtoneUri);
                    if (ringtoneUri != null) {
                        setRingtonValue(ringtoneUri.toString());
                        mActionBeacon.getNotification().setRingtone(ringtoneUri.toString());
                    } else {
                        setRingtonValue(null);
                        mActionBeacon.getNotification().setRingtone(mNoneRintoneValue);
                    }
                }
            });

    public static BeaconNotificationPageFragment newInstance(int page) {
        return new BeaconNotificationPageFragment();
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        this.addPreferencesFromResource(R.xml.preferences_beacon_notification);
        mNoneRintoneValue = getResources().getString(R.string.pref_bn_none_notification_action_ringtone);
    }

    @Override
    protected void setData() {

        SwitchPreferenceCompat switch_enable = findPreference("bn_notification_action");
        if (switch_enable != null) {
            switch_enable.setChecked(mActionBeacon.getNotification().isEnabled());
            switch_enable.setOnPreferenceChangeListener((preference, newValue) -> {
                if (newValue instanceof Boolean) {
                    mActionBeacon.getNotification().setIsEnabled((Boolean) newValue);
                }
                return true;
            });
        }

        setRingtonValue(mActionBeacon.getNotification().getRingtone());
        setMessageText(mActionBeacon.getNotification().getMessage());

        EditTextPreference msg_name = findPreference("bn_notification_action_message");
        if (msg_name != null) {
            msg_name.setOnPreferenceChangeListener((preference, newValue) -> {
                if (newValue instanceof String) {
                    setMessageText((String) newValue);
                }
                return true;
            });
        }

        SwitchPreferenceCompat vibrate_enable = findPreference("bn_notification_action_vibrate");
        if (vibrate_enable != null) {
            vibrate_enable.setChecked(mActionBeacon.getNotification().isVibrate());
            vibrate_enable.setOnPreferenceChangeListener((preference, newValue) -> {
                if (newValue instanceof Boolean) {
                    mActionBeacon.getNotification().setIsVibrate((Boolean) newValue);
                }
                return true;
            });
        }
    }

    private void setMessageText(String newValue) {
        EditTextPreference msg_name = findPreference("bn_notification_action_message");
        if (msg_name == null) {
            return;
        }
        if (newValue != null && !newValue.isEmpty()) {
            msg_name.setSummary(newValue);
            mActionBeacon.getNotification().setMessage(newValue);
        } else {
            msg_name.setSummary(getString(R.string.pref_bn_default_notification_action_message));
            mActionBeacon.getNotification().setMessage(getString(R.string.pref_bn_default_notification_action_message));
        }
    }

    private void setRingtonValue(String value) {
        Preference ringtonePref = findPreference("bn_notification_action_ringtone");
        if (ringtonePref == null) {
            return;
        }
        if (value != null && !value.isEmpty()) {
            ringtonePref.setSummary(value);
        } else {
            ringtonePref.setSummary(mNoneRintoneValue);
        }
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if ("bn_notification_action_ringtone".equals(preference.getKey())) {
            Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION);
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true);
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, getString(R.string.dialog_title_select_ringtone));

            String currentRingtone = mActionBeacon.getNotification().getRingtone();
            if (currentRingtone != null && !currentRingtone.isEmpty() && !currentRingtone.equals(mNoneRintoneValue)) {
                intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(currentRingtone));
            }

            mRingtonePickerLauncher.launch(intent);
            return true;
        }
        return super.onPreferenceTreeClick(preference);
    }
}
