package com.samebits.beacon.locator.ui.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.samebits.beacon.locator.model.DetectedBeacon;
import com.samebits.beacon.locator.model.IManagedBeacon;
import com.samebits.beacon.locator.testutil.TestApp;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RadarPlotTest {

    private static final long NOW = 1_000_000;

    private final RadarPlot plot = new RadarPlot();

    @Test
    public void scale_growsWithTheDistanceUpToTheEdge() {
        assertEquals(0, RadarPlot.scale(0), 0);
        assertTrue(RadarPlot.scale(0.5) < RadarPlot.scale(3));
        assertTrue(RadarPlot.scale(3) < RadarPlot.scale(15));
        assertEquals(1, RadarPlot.scale(15), 0.0001);
        assertEquals("Farther beacons stay on the edge", 1, RadarPlot.scale(80), 0);
    }

    @Test
    public void scale_putsAnUnknownDistanceInTheCentre() {
        // The library reports -1 when it has no signal strength to go by.
        assertEquals(0, RadarPlot.scale(-1), 0);
        assertEquals(0, RadarPlot.scale(Double.NaN), 0);
    }

    @Test
    public void scale_leavesRoomForEveryZone() {
        float immediate = RadarPlot.scale(RadarPlot.RINGS[0]);
        float near = RadarPlot.scale(RadarPlot.RINGS[1]) - immediate;
        float far = 1 - near - immediate;

        for (float zone : new float[]{immediate, near, far}) {
            assertTrue("A zone gets only " + zone + " of the radius", zone > 0.25f);
        }
    }

    @Test
    public void rings_areWhereTheProximityNamesChange() {
        assertEquals(IManagedBeacon.ProximityType.IMMEDIATE, proximity(RadarPlot.RINGS[0]));
        assertEquals(IManagedBeacon.ProximityType.NEAR, proximity(RadarPlot.RINGS[0] + 0.01));
        assertEquals(IManagedBeacon.ProximityType.NEAR, proximity(RadarPlot.RINGS[1]));
        assertEquals(IManagedBeacon.ProximityType.FAR, proximity(RadarPlot.RINGS[1] + 0.01));
    }

    @Test
    public void beacon_keepsItsDirection() {
        plot.update(heard(beacon(1, 2)), NOW);
        float first = blip(1).angle;

        plot.update(heard(beacon(1, 4), beacon(2, 1), beacon(3, 9)), NOW + 1000);
        assertEquals(first, blip(1).angle, 0);

        plot.update(heard(beacon(2, 1)), NOW + 60_000);
        plot.update(heard(beacon(1, 2)), NOW + 61_000);
        assertEquals("It came back after a while", first, blip(1).angle, 0);
    }

    @Test
    public void beacons_areSpreadAround() {
        List<DetectedBeacon> beacons = new ArrayList<>();
        for (int minor = 1; minor <= 8; minor++) {
            beacons.add(beacon(minor, 2));
        }
        plot.update(beacons, NOW);

        List<RadarPlot.Blip> blips = plot.getBlips();
        assertEquals(8, blips.size());
        for (RadarPlot.Blip one : blips) {
            for (RadarPlot.Blip other : blips) {
                float apart = Math.abs(one.angle - other.angle) % 360;
                assertTrue("Only " + apart + " degrees apart",
                        one == other || Math.min(apart, 360 - apart) > 30);
            }
            assertTrue("On top of the ring distances", Math.abs(one.angle - 90) > 20);
        }
    }

    @Test
    public void beacon_moves() {
        plot.update(heard(beacon(1, 2)), NOW);
        plot.update(heard(beacon(1, 6)), NOW + 1000);

        assertEquals(1, plot.getBlips().size());
        assertEquals(6, blip(1).beacon.getDistance(), 0.05);
    }

    @Test
    public void quietBeacon_fadesAndThenDisappears() {
        plot.update(heard(beacon(1, 2), beacon(2, 2)), NOW);
        assertFalse(blip(1).faded);

        plot.update(heard(beacon(2, 2)), NOW + 4_000);
        assertFalse(blip(1).faded);

        plot.update(heard(beacon(2, 2)), NOW + 6_000);
        assertTrue(blip(1).faded);
        assertFalse(blip(2).faded);

        plot.update(heard(beacon(2, 2)), NOW + 31_000);
        assertEquals(1, plot.getBlips().size());
    }

    @Test
    public void nearestBeacon_comesLastSoThatItIsDrawnOnTop() {
        plot.update(heard(beacon(1, 2), beacon(2, 9), beacon(3, 0.4)), NOW);

        List<Double> distances = new ArrayList<>();
        for (RadarPlot.Blip blip : plot.getBlips()) {
            distances.add((double) Math.round(blip.beacon.getDistance() * 10) / 10);
        }
        assertEquals(Arrays.asList(9.0, 2.0, 0.4), distances);
    }

    @Test
    public void clear_removesEverything() {
        plot.update(heard(beacon(1, 2)), NOW);
        assertEquals(1, plot.getBlips().size());

        plot.clear();

        assertEquals(Collections.emptyList(), plot.getBlips());
    }

    private static IManagedBeacon.ProximityType proximity(double distance) {
        return com.samebits.beacon.locator.util.BeaconUtil.getProximity(distance);
    }

    private static List<DetectedBeacon> heard(DetectedBeacon... beacons) {
        return Arrays.asList(beacons);
    }

    private static DetectedBeacon beacon(int minor, double distance) {
        return new DetectedBeacon(TestApp.iBeacon("Beacon " + minor, minor, distance));
    }

    private RadarPlot.Blip blip(int minor) {
        for (RadarPlot.Blip blip : plot.getBlips()) {
            if (blip.beacon.getMinor().equals(String.valueOf(minor))) {
                return blip;
            }
        }
        throw new AssertionError("No beacon " + minor);
    }
}
