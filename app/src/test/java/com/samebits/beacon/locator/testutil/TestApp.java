package com.samebits.beacon.locator.testutil;

import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.Application;
import android.content.pm.PackageManager;
import android.os.Looper;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.PopupWindow;

import androidx.test.core.app.ApplicationProvider;

import com.samebits.beacon.locator.BeaconLocatorApp;
import com.samebits.beacon.locator.data.DataManager;
import com.samebits.beacon.locator.model.ActionBeacon;
import com.samebits.beacon.locator.model.DetectedBeacon;
import com.samebits.beacon.locator.model.TrackedBeacon;

import org.altbeacon.beacon.Beacon;
import org.altbeacon.beacon.Identifier;
import org.altbeacon.beacon.utils.UrlBeaconUrlCompressor;

import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Shared set-up for tests that open the app's screens. */
public final class TestApp {

    public static final int IBEACON = 0x4c000215;

    private TestApp() {
    }

    public static BeaconLocatorApp get() {
        return ApplicationProvider.getApplicationContext();
    }

    public static DataManager data() {
        return get().getComponent().dataManager();
    }

    /** Grants the permissions and the Bluetooth LE feature that scanning needs. */
    public static void allowScanning() {
        shadowOf(get()).grantPermissions(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.POST_NOTIFICATIONS
        );
        shadowOf(get().getPackageManager())
                .setSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE, true);
    }

    public static void idle() {
        shadowOf(Looper.getMainLooper()).idle();
    }

    /** An iBeacon that reports the given distance in metres. */
    public static Beacon iBeacon(String name, int minor, double distance) {
        // The library works distances out from the signal, so the fake signal carries the distance.
        Beacon.setDistanceCalculator((txPower, rssi) -> -rssi / 10);
        Beacon beacon = new Beacon.Builder()
                .setId1("e2c56db5-dffb-48d2-b060-d0f5a71096e0")
                .setId2("1")
                .setId3(String.valueOf(minor))
                .setBeaconTypeCode(IBEACON)
                .setBluetoothAddress("AA:BB:CC:DD:EE:" + String.format("%02X", minor))
                .setBluetoothName(name)
                .setTxPower(-59)
                .setRssi((int) Math.round(-distance * 10))
                .build();
        return beacon;
    }

    public static TrackedBeacon trackedBeacon(String name, int minor) {
        DetectedBeacon detected = new DetectedBeacon(iBeacon(name, minor, 1.2));
        detected.setTimeLastSeen(System.currentTimeMillis());
        return new TrackedBeacon(detected);
    }

    /** An Eddystone-UID beacon: it has a namespace and an instance, but no major and minor. */
    public static Beacon eddystoneUid() {
        return new Beacon.Builder()
                .setId1("0xf7826da6bc5b71e0893e")
                .setId2("0x4b6f6b6f3031")
                .setBeaconTypeCode(DetectedBeacon.TYPE_EDDYSTONE_UID)
                .setBluetoothAddress("C4:BE:84:12:34:56")
                .setBluetoothName("Office")
                .setTxPower(-77)
                .setRssi(-42)
                .build();
    }

    /** An Eddystone-URL beacon: all it has is a web address. */
    public static Beacon eddystoneUrl(String url) {
        byte[] bytes;
        try {
            bytes = UrlBeaconUrlCompressor.compress(url);
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException(e);
        }
        return new Beacon.Builder()
                .setIdentifiers(Collections.singletonList(
                        Identifier.fromBytes(bytes, 0, bytes.length, false)))
                .setBeaconTypeCode(DetectedBeacon.TYPE_EDDYSTONE_URL)
                .setBluetoothAddress("C4:BE:84:65:43:21")
                .setBluetoothName("Poster")
                .setTxPower(-77)
                .setRssi(-42)
                .build();
    }

    /** Stores the beacon the way selecting it on the Scan screen does. */
    public static TrackedBeacon store(Beacon beacon) {
        DetectedBeacon detected = new DetectedBeacon(beacon);
        detected.setTimeLastSeen(System.currentTimeMillis());
        TrackedBeacon tracked = new TrackedBeacon(detected);
        data().createBeacon(tracked);
        return tracked;
    }

    public static ActionBeacon storeAction(TrackedBeacon beacon, String name,
            ActionBeacon.EventType event, ActionBeacon.ActionType type) {
        ActionBeacon action = new ActionBeacon(beacon.getId(), name);
        action.setEventType(event);
        action.setActionType(type);
        data().createBeaconAction(action);
        return action;
    }

    /** The titles in the popup menu that was opened last. */
    public static List<String> popupMenuTitles() {
        List<String> titles = new ArrayList<>();
        ListView list = popupMenuList();
        for (int i = 0; i < list.getCount(); i++) {
            titles.add(String.valueOf(((MenuItem) list.getItemAtPosition(i)).getTitle()));
        }
        return titles;
    }

    public static void choosePopupMenuItem(String title) {
        ListView list = popupMenuList();
        int position = popupMenuTitles().indexOf(title);
        list.performItemClick(list, position, list.getItemIdAtPosition(position));
        idle();
    }

    private static ListView popupMenuList() {
        idle();
        PopupWindow popup = shadowOf((Application) get()).getLatestPopupWindow();
        return find(popup.getContentView(), ListView.class);
    }

    private static <T extends View> T find(View view, Class<T> type) {
        if (type.isInstance(view)) {
            return type.cast(view);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                T found = find(group.getChildAt(i), type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
