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
import android.content.Context;
import android.text.format.DateUtils;
import android.view.View;

import com.google.android.material.color.MaterialColors;
import com.samebits.beacon.locator.R;
import com.samebits.beacon.locator.model.IManagedBeacon;
import com.samebits.beacon.locator.util.BeaconUtil;

import java.util.Locale;

/**
 * Created by vitas on 19/10/15.
 */
public class BeaconViewModel extends BaseObservable {

    protected IManagedBeacon mManagedBeacon;
    private final Context mContext;

    public BeaconViewModel(@NonNull Context context, @NonNull IManagedBeacon managedBeacon) {
        this.mManagedBeacon = managedBeacon;
        this.mContext = context;
    }

    public String getRssi() {
        return mContext.getString(R.string.mv_value_dbm, mManagedBeacon.getRssi());
    }

    public String getTxPower() {
        return mContext.getString(R.string.mv_value_dbm, mManagedBeacon.getTxPower());
    }

    public String getId() {
        return mManagedBeacon.getId();
    }

    public String getDistance() {
        return mContext.getString(R.string.mv_value_metres,
                BeaconUtil.getRoundedDistanceString(mManagedBeacon.getDistance()));
    }

    public String getName() {
        return BeaconUtil.getDisplayName(mManagedBeacon);
    }

    public String getSeenSince() {
        return DateUtils.getRelativeTimeSpanString(mManagedBeacon.getTimeLastSeen(), System.currentTimeMillis(), 0L).toString();
    }

    private boolean isLostBeacon() {
        return ((System.currentTimeMillis() - mManagedBeacon.getTimeLastSeen()) / 1000L > 5L);
    }

    public String getBeaconType() {
        return mManagedBeacon.getBeaconType().getString();
    }

    public String getProximity() {
        if (isLostBeacon()) {
            return getSeenSince();
        }
        return mContext.getString(BeaconUtil.getProximityResourceId(BeaconUtil.getProximity(mManagedBeacon.getDistance())));
    }

    /** The distance stands out only while it is up to date. */
    public int getDistanceColor() {
        int color = isLostBeacon() ? com.google.android.material.R.attr.colorOnSurfaceVariant
                : androidx.appcompat.R.attr.colorPrimary;
        return MaterialColors.getColor(mContext, color, BeaconViewModel.class.getName());
    }

    /** For example "iBeacon, last seen 3 hours ago". */
    public String getTypeAndLastSeen() {
        long now = System.currentTimeMillis();
        long lastSeen = mManagedBeacon.getTimeLastSeen();
        String when;
        if (now - lastSeen < DateUtils.MINUTE_IN_MILLIS) {
            when = mContext.getString(R.string.mv_just_now);
        } else {
            when = DateUtils.getRelativeTimeSpanString(lastSeen, now, DateUtils.MINUTE_IN_MILLIS).toString();
            if (now - lastSeen < DateUtils.WEEK_IN_MILLIS) {
                // "Yesterday" is in the middle of a sentence here. Older times are dates: "Mar 5".
                when = when.substring(0, 1).toLowerCase(Locale.getDefault()) + when.substring(1);
            }
        }
        return mContext.getString(R.string.mv_type_and_last_seen, getBeaconType(), when);
    }

    /** What identifies the beacon, with one line for its long id and one for the short ones. */
    public String getIdentifiers() {
        String text = identifier(getNameUuid(), getUuid());
        if (visibilityMajor() == View.VISIBLE) {
            text += "\n" + identifier(getNameMajor(), getMajor());
        }
        if (visibilityMinor() == View.VISIBLE) {
            text += ", " + identifier(getNameMinor(), getMinor());
        }
        return text;
    }

    private String identifier(String name, String value) {
        return mContext.getString(R.string.mv_identifier, name, value);
    }

    public int visibilityMajor() {
        return (mManagedBeacon.isEddyStoneURL()) ? View.GONE : View.VISIBLE;
    }

    public int visibilityMinor() {
        return (mManagedBeacon.isEddyStoneURL() || mManagedBeacon.isEddyStoneUID()) ? View.GONE : View.VISIBLE;
    }

    public String getUuid() {
        if (mManagedBeacon.isEddyStoneURL()) {
            return mManagedBeacon.getEddystoneURL();
        }
        return mManagedBeacon.getUUID();
    }

    public String getMajor() {
        return mManagedBeacon.getMajor();
    }

    public String getMinor() {
        return mManagedBeacon.getMinor();
    }

    public String getNameUuid() {
        if (mManagedBeacon.isEddyStoneURL()) {
            return mContext.getString(R.string.mv_text_url);
        }
        if (mManagedBeacon.isEddyStoneUID()) {
            return mContext.getString(R.string.mv_text_namespace);
        }
        return mContext.getString(R.string.mv_text_uuid);
    }

    public String getNameMajor() {
        return mContext.getString(mManagedBeacon.isEddyStoneUID() ? R.string.mv_text_instance : R.string.mv_text_major);
    }

    public String getNameMinor() {
        return mContext.getString(R.string.mv_text_minor);
    }


    public View.OnClickListener onClickBeacon() {
        return new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clickBeacon();
            }
        };
    }

    protected void clickBeacon() {
        // do abstract?
    }
}
