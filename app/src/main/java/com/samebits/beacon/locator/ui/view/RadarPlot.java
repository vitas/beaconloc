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

package com.samebits.beacon.locator.ui.view;

import com.samebits.beacon.locator.model.DetectedBeacon;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Where beacons go on the radar. Their distance is measured, but Bluetooth does not tell their
 * direction. So each beacon gets a direction of its own, which only keeps it apart from the others.
 */
public class RadarPlot {

    /** Where the proximity zones Immediate, Near and Far end, in metres. */
    public static final double[] RINGS = {0.5, 3, 15};

    private static final double RANGE = RINGS[RINGS.length - 1];
    /** Turning by this much for each new beacon spreads any number of them evenly. */
    private static final float GOLDEN_ANGLE = 137.5f;
    /** Starts where the first eight stay clear of straight down, where the rings are labelled. */
    private static final float FIRST_ANGLE = -126;

    private static final long FADE_AFTER = 5_000;
    private static final long FORGET_AFTER = 30_000;

    private final Map<String, Float> mAngles = new HashMap<>();
    private final Map<String, Blip> mBlips = new HashMap<>();

    /** A beacon on the radar. */
    public static class Blip {
        public final String id;
        /** In degrees, clockwise from the right. */
        public final float angle;
        public DetectedBeacon beacon;
        /** Not heard for a while. */
        public boolean faded;
        private long mLastHeard;

        private Blip(String id, float angle) {
            this.id = id;
            this.angle = angle;
        }
    }

    /**
     * How far from the centre a beacon is drawn, from 0 to 1 for the edge. The scale is stretched
     * near the centre, where otherwise the most interesting beacons would share a small spot.
     */
    public static float scale(double distance) {
        if (Double.isNaN(distance) || distance <= 0) {
            return 0;
        }
        return (float) Math.min(1, Math.cbrt(distance / RANGE));
    }

    /** Call it for every scan result, also for an empty one, so that quiet beacons can fade. */
    public void update(Collection<DetectedBeacon> heard, long now) {
        for (DetectedBeacon beacon : heard) {
            Blip blip = mBlips.get(beacon.getId());
            if (blip == null) {
                blip = new Blip(beacon.getId(), angleOf(beacon.getId()));
                mBlips.put(beacon.getId(), blip);
            }
            blip.beacon = beacon;
            blip.mLastHeard = now;
        }
        for (Iterator<Blip> i = mBlips.values().iterator(); i.hasNext(); ) {
            Blip blip = i.next();
            blip.faded = now - blip.mLastHeard > FADE_AFTER;
            if (now - blip.mLastHeard > FORGET_AFTER) {
                i.remove();
            }
        }
    }

    private float angleOf(String beaconId) {
        Float angle = mAngles.get(beaconId);
        if (angle == null) {
            angle = (FIRST_ANGLE + GOLDEN_ANGLE * mAngles.size()) % 360;
            mAngles.put(beaconId, angle);
        }
        return angle;
    }

    /** The farthest beacon comes first, so that the nearest one is drawn on top. */
    public List<Blip> getBlips() {
        List<Blip> sorted = new ArrayList<>(mBlips.values());
        Collections.sort(sorted, (one, other) ->
                Double.compare(other.beacon.getDistance(), one.beacon.getDistance()));
        return sorted;
    }

    public void clear() {
        mBlips.clear();
        mAngles.clear();
    }
}
