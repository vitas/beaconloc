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
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;

import com.samebits.beacon.locator.R;

public class SettingsActivity extends AppCompatActivity {

    private boolean mSettingsChanged = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.samebits.beacon.locator.util.EdgeToEdgeHelper.enableAndApply(this, findViewById(android.R.id.content));
        setupActionBar();

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(android.R.id.content, new ScanPreferenceFragment())
                    .commit();
        }
    }

    public void markSettingsChanged() {
        mSettingsChanged = true;
        setResult(Activity.RESULT_OK, new Intent());
    }

    @Override
    public void finish() {
        if (mSettingsChanged) {
            setResult(Activity.RESULT_OK, new Intent());
        }
        super.finish();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void setupActionBar() {
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setTitle(R.string.title_activity_settings);
            // Flat, like the title bars of the other screens.
            actionBar.setElevation(0);
        }
    }

    public static class ScanPreferenceFragment extends PreferenceFragmentCompat
            implements SharedPreferences.OnSharedPreferenceChangeListener {

        private static final Preference.OnPreferenceChangeListener sBindPreferenceSummaryToValueListener =
                (preference, value) -> {
                    String stringValue = value != null ? value.toString() : "";
                    if (preference instanceof ListPreference) {
                        ListPreference listPreference = (ListPreference) preference;
                        int index = listPreference.findIndexOfValue(stringValue);
                        preference.setSummary(index >= 0 ? listPreference.getEntries()[index] : null);
                    } else {
                        preference.setSummary(stringValue);
                    }
                    return true;
                };

        private static void bindPreferenceSummaryToValue(@Nullable Preference preference) {
            if (preference == null) {
                return;
            }
            preference.setOnPreferenceChangeListener(sBindPreferenceSummaryToValueListener);
            sBindPreferenceSummaryToValueListener.onPreferenceChange(
                    preference,
                    PreferenceManager.getDefaultSharedPreferences(preference.getContext())
                            .getString(preference.getKey(), "")
            );
        }

        @Override
        public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
            setPreferencesFromResource(R.xml.pref_scan, rootKey);
            bindPreferenceSummaryToValue(findPreference("scan_default_region_text"));
            bindPreferenceSummaryToValue(findPreference("scan_manual_timeout_list"));
            bindPreferenceSummaryToValue(findPreference("scan_background_timeout_list"));
            bindPreferenceSummaryToValue(findPreference("scan_sorting_order_list"));
        }

        @Override
        public void onResume() {
            super.onResume();
            SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
            if (prefs != null) {
                prefs.registerOnSharedPreferenceChangeListener(this);
            }
        }

        @Override
        public void onPause() {
            SharedPreferences prefs = getPreferenceManager().getSharedPreferences();
            if (prefs != null) {
                prefs.unregisterOnSharedPreferenceChangeListener(this);
            }
            super.onPause();
        }

        @Override
        public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, @Nullable String key) {
            Activity activity = getActivity();
            if (activity instanceof SettingsActivity) {
                ((SettingsActivity) activity).markSettingsChanged();
            }
        }
    }
}
