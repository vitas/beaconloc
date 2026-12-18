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
import android.os.Bundle;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import com.google.android.material.snackbar.Snackbar;
import com.samebits.beacon.locator.BeaconLocatorApp;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.data.DataManager;
import com.samebits.beacon.locator.model.ActionBeacon;
import com.samebits.beacon.locator.model.IManagedBeacon;
import com.samebits.beacon.locator.model.TrackedBeacon;
import com.samebits.beacon.locator.ui.activity.BeaconActionActivity;
import com.samebits.beacon.locator.ui.activity.MainNavigationActivity;
import com.samebits.beacon.locator.ui.adapter.TrackedBeaconAdapter;
import com.samebits.beacon.locator.util.BeaconUtil;
import com.samebits.beacon.locator.util.Constants;


/**
 * Created by vitas on 9/11/15.
 */
public class TrackedBeaconsFragment extends BeaconFragment {

    private static final int UNDO_TIMEOUT = 7000;

    RecyclerView mListBeacons;
    EmptyView mEmptyView;
    private TrackedBeaconAdapter mBeaconsAdapter;
    private DataManager mDataManager;
    private Snackbar mUndoOffer;

    public static TrackedBeaconsFragment newInstance() {
        TrackedBeaconsFragment beaconsFragment = new TrackedBeaconsFragment();
        return beaconsFragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setRetainInstance(true);
        mDataManager = BeaconLocatorApp.from(getActivity()).getComponent().dataManager();
        mBeaconsAdapter = new TrackedBeaconAdapter(this, this::openMenu);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View fragmentView = inflater.inflate(R.layout.fragment_tracked_beacons, container, false);
        mListBeacons = fragmentView.findViewById(R.id.recycler_beacons);
        mEmptyView = new EmptyView(fragmentView.findViewById(R.id.empty_view));

        Button goToScan = fragmentView.findViewById(R.id.empty_action);
        goToScan.setText(R.string.action_go_to_scan);
        goToScan.setVisibility(View.VISIBLE);
        goToScan.setOnClickListener(v -> ((MainNavigationActivity) requireActivity()).openScan());

        mListBeacons.setLayoutManager(new LinearLayoutManager(getActivity()));
        mListBeacons.setAdapter(mBeaconsAdapter);

        return fragmentView;
    }

    @Override
    public void onStart() {
        super.onStart();
        loadBeacons();
    }

    @Override
    public void onStop() {
        endUndoOffer();
        super.onStop();
    }

    private void loadBeacons() {
        mBeaconsAdapter.setBeacons(mDataManager.getAllBeacons());
        if (mBeaconsAdapter.getItemCount() == 0) {
            mEmptyView.show(R.string.empty_manage_title, R.string.empty_manage_text);
        } else {
            mEmptyView.hide();
        }
    }

    /** Beacons or actions were added, changed or removed. */
    private void onBeaconsChanged() {
        loadBeacons();
        syncForegroundScanning();
    }

    public void scrollToBeacon(String beaconId) {
        mListBeacons.scrollToPosition(mBeaconsAdapter.getPosition(beaconId));
    }

    private void openMenu(IManagedBeacon beacon, View anchor) {
        showMenu(R.menu.menu_tracked_list, anchor, item -> {
            if (item.getItemId() == R.id.action_add) {
                newBeaconAction(beacon.getId());
                return true;
            }
            if (item.getItemId() == R.id.action_delete) {
                removeBeacon(beacon.getId());
                return true;
            }
            return false;
        });
    }

    public void removeBeacon(String beaconId) {
        TrackedBeacon beacon = mDataManager.getBeacon(beaconId);
        long rowId = mDataManager.getBeaconRowId(beaconId);
        if (mDataManager.deleteBeacon(beaconId, true)) {
            onBeaconsChanged();
            offerUndo(BeaconUtil.getDisplayName(beacon), () -> mDataManager.restoreBeacon(beacon, rowId));
        } else {
            //TODO error
        }
    }

    public void removeBeaconAction(ActionBeacon action) {
        if (mDataManager.deleteBeaconAction(action.getId())) {
            onBeaconsChanged();
            offerUndo(action.getName(), () -> mDataManager.createBeaconAction(action));
        } else {
            //TODO error
        }
    }

    private void offerUndo(String deletedName, Runnable restore) {
        mUndoOffer = Snackbar.make(requireActivity().findViewById(R.id.content_coordinator),
                        getString(R.string.message_deleted, deletedName), UNDO_TIMEOUT)
                .setAnchorView(requireActivity().findViewById(R.id.bottom_navigation))
                .setAction(R.string.action_undo, v -> {
                    restore.run();
                    onBeaconsChanged();
                });
        mUndoOffer.show();
    }

    private void endUndoOffer() {
        if (mUndoOffer != null) {
            mUndoOffer.dismiss();
            mUndoOffer = null;
        }
    }

    public void newBeaconAction(String beaconId) {
        // The new action could get the id of a deleted one, which then could not come back.
        endUndoOffer();

        String defName = getString(R.string.pref_bd_default_name);
        int actionCount = mDataManager.getBeacon(beaconId).getActions().size();

        if (actionCount > 0) {
            defName += " (" + actionCount + ")";
        }

        ActionBeacon newAction = new ActionBeacon(beaconId, defName);
        if (mDataManager.createBeaconAction(newAction)) {
            onBeaconsChanged();
            editBeaconAction(newAction);
        } else {
            //FIXME error
        }
    }

    public void editBeaconAction(ActionBeacon action) {
        Intent intent = BeaconActionActivity.getStartIntent(getActivity());
        intent.putExtra(Constants.ARG_ACTION_BEACON, action);
        startActivityForResult(intent, Constants.REQ_UPDATED_ACTION_BEACON);
    }

    public void enableBeaconAction(ActionBeacon action, boolean enable) {
        if (mDataManager.enableBeaconAction(action.getId(), enable)) {
            action.setIsEnabled(enable);
            syncForegroundScanning();
        } else {
            // Puts the switch back to what is stored.
            loadBeacons();
        }
    }

    private void syncForegroundScanning() {
        if (getActivity() != null) {
            BeaconLocatorApp.from(getActivity()).syncForegroundScanningState(true);
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode == Activity.RESULT_OK && requestCode == Constants.REQ_UPDATED_ACTION_BEACON) {
            if (data != null && data.hasExtra(Constants.ARG_ACTION_BEACON)) {
                ActionBeacon actionBeacon = data.getParcelableExtra(Constants.ARG_ACTION_BEACON);
                if (actionBeacon != null) {
                    //TODO check if isDirty, now we store always even no changes
                    if (mDataManager.updateBeaconAction(actionBeacon)) {
                        onBeaconsChanged();
                    } else {
                        //TODO error
                    }
                }
            }
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

}
