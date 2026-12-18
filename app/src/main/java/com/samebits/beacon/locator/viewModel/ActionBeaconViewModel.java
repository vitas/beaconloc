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

package com.samebits.beacon.locator.viewModel;

import androidx.databinding.BaseObservable;
import androidx.annotation.NonNull;
import android.text.TextUtils;
import android.view.View;
import android.widget.Checkable;

import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.ActionBeacon;
import com.samebits.beacon.locator.ui.fragment.TrackedBeaconsFragment;
import com.samebits.beacon.locator.util.BeaconUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by vitas on 19/10/15.
 */
public class ActionBeaconViewModel extends BaseObservable {

    protected ActionBeacon mActionBeacon;
    protected TrackedBeaconsFragment mFragment;

    public ActionBeaconViewModel(@NonNull TrackedBeaconsFragment fragment, @NonNull ActionBeacon actionBeacon) {
        this.mActionBeacon = actionBeacon;
        this.mFragment = fragment;
    }

    public String getName() {
        return mActionBeacon.getName();
    }

    public String getEventName() {
        return mFragment.getString(BeaconUtil.getEventTypeResourceId(mActionBeacon.getEventType()));
    }

    public String getActionNames() {
        switch (mActionBeacon.getActionType()) {
            case ACTION_WEB:
                return mFragment.getString(R.string.mv_action_type_open_web);
            case ACTION_URL:
                return mFragment.getString(R.string.mv_action_type_open_url);
            case ACTION_INTENT_ACTION:
                return mFragment.getString(R.string.mv_action_type_broadcast_intent);
            case ACTION_START_APP:
                return mFragment.getString(R.string.mv_action_type_start_app);
            case ACTION_GET_LOCATION:
                return mFragment.getString(R.string.mv_action_type_get_location);
            case ACTION_SET_SILENT_ON:
                return mFragment.getString(R.string.mv_action_type_set_silent_on);
            case ACTION_SET_SILENT_OFF:
                return mFragment.getString(R.string.mv_action_type_set_silent_off);
            case ACTION_TASKER:
                return mFragment.getString(R.string.mv_action_type_tasker);
        }
        return mFragment.getString(R.string.mv_action_type_none);
    }

    /** When the action runs and what it does, for example "Enters region: Open web page, Notification". */
    public String getSummary() {
        List<String> effects = new ArrayList<>();
        boolean notifies = mActionBeacon.getNotification().isEnabled();
        if (mActionBeacon.getActionType() != ActionBeacon.ActionType.ACTION_NONE || !notifies) {
            effects.add(getActionNames());
        }
        if (notifies) {
            effects.add(mFragment.getString(R.string.mv_action_notification));
        }
        return mFragment.getString(R.string.mv_action_summary, getEventName(), TextUtils.join(", ", effects));
    }

    public boolean isEnabled() {
        return mActionBeacon.isEnabled();
    }

    public View.OnClickListener onClickEdit() {
        return v -> mFragment.editBeaconAction(mActionBeacon);
    }

    public View.OnClickListener onClickDelete() {
        return v -> mFragment.removeBeaconAction(mActionBeacon);
    }

    /** The switch has already changed by itself, so it is not bound two-way. */
    public View.OnClickListener onClickEnable() {
        return v -> mFragment.enableBeaconAction(mActionBeacon, ((Checkable) v).isChecked());
    }
}
