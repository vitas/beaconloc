/*
 *
 *  Copyright (c) 2016 SameBits UG. All rights reserved.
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

package com.samebits.beacon.locator.action;

import android.content.Context;
import android.content.Intent;

import com.samebits.beacon.locator.model.ActionBeacon;
import com.samebits.beacon.locator.model.NotificationAction;

/**
 * Sends a broadcast with the user-defined action name. When the action is triggered by a
 * beacon event, beacon details are attached as extras so receivers (Automagic, MacroDroid,
 * Tasker intent events, ...) can tell beacons apart.
 */
public class IntentAction extends NoneAction {

    public static final String EXTRA_BEACON_ID = "beacon_id";
    public static final String EXTRA_BEACON_NAME = "beacon_name";
    public static final String EXTRA_UUID = "uuid";
    public static final String EXTRA_MAJOR = "major";
    public static final String EXTRA_MINOR = "minor";
    /** One of "enter", "leave", "near". */
    public static final String EXTRA_EVENT = "event";

    private ActionBeacon mActionBeacon;

    public IntentAction(String param, NotificationAction notification) {
        super(param, notification);
    }

    public IntentAction setActionBeacon(ActionBeacon actionBeacon) {
        this.mActionBeacon = actionBeacon;
        return this;
    }

    @Override
    public String execute(Context context) {
        if (isParamEmpty()) {
            return super.execute(context);
        }
        Intent newIntent = new Intent(param.trim());
        if (mActionBeacon != null) {
            putBeaconExtras(newIntent, mActionBeacon);
        }
        context.sendBroadcast(newIntent);
        return super.execute(context);
    }

    static void putBeaconExtras(Intent intent, ActionBeacon actionBeacon) {
        String beaconId = actionBeacon.getBeaconId();
        if (beaconId != null) {
            intent.putExtra(EXTRA_BEACON_ID, beaconId);
            String[] parts = beaconId.split(";");
            if (parts.length >= 3) {
                intent.putExtra(EXTRA_UUID, parts[0]);
                intent.putExtra(EXTRA_MAJOR, parts[1]);
                intent.putExtra(EXTRA_MINOR, parts[2]);
            }
        }
        if (actionBeacon.getName() != null) {
            intent.putExtra(EXTRA_BEACON_NAME, actionBeacon.getName());
        }
        if (actionBeacon.getEventType() != null) {
            intent.putExtra(EXTRA_EVENT, eventName(actionBeacon.getEventType()));
        }
    }

    static String eventName(ActionBeacon.EventType eventType) {
        switch (eventType) {
            case EVENT_LEAVES_REGION:
                return "leave";
            case EVENT_NEAR_YOU:
                return "near";
            case EVENT_ENTERS_REGION:
            default:
                return "enter";
        }
    }

    @Override
    public boolean isParamRequired() {
        return true;
    }

    @Override
    public String toString() {
        return "IntentAction, action: " + param;
    }
}