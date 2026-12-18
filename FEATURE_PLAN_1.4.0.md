# Beacon Locator 1.4.0: Feature Plan

**Base:** `master` (unified via Gradle `distribution` flavors: `play` = no FGS for Google Play, `full` = with FGS; 1.3.1 / versionCode 124, targetSdk 36, AltBeacon 2.21.2)
**Target:** 1.4.0 / versionCode 125
**Theme:** make the app a reliable trigger for home automation, and make it easy to see *why* an action did or didn't fire.

## Constraints

- **No foreground service in `play` flavor.** The `play` flavor strips `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION` and `foregroundServiceType="location"` (`BuildConfig.ALLOW_FOREGROUND_SERVICE == false`), using AltBeacon `ScanJob` instead. The `full` flavor keeps foreground service scanning for sideload/F-Droid builds. Short background intervals (#31, #35) stay out of scope for `play`.
- **No new dangerous permissions.** No `ACCESS_BACKGROUND_LOCATION`, no `SYSTEM_ALERT_WINDOW` (`ManifestComplianceTest` enforces this).
- **Backward-compatible data.** The DB schema (currently version 1, with no migrations so far) and preference keys must migrate cleanly (`PreferencesKeysCompatibilityTest`).
- Every change ships with Robolectric tests, written test-first.

---

## 1. Already done: bug fixes & flavor split (on `master`)

| Issue | Fix |
|---|---|
| #32 | AltBeacon is detected by its `0xbeac` type code |
| #21 | Separate vibrating and silent notification channels (Android 8+ ignores vibration changes on an existing channel) |
| #27 | Cleartext `http://` allowed for URL actions; invalid URLs show an error; URL trimming, null guards, timeouts, logging, and loopback HTTP tests added |
| #12 | Broadcast Intent carries the `beacon_id`, `beacon_name`, `uuid`, `major`, `minor` and `event` extras |
| — | Split `play` (no-FGS) and `full` (FGS) Gradle flavors so all future work happens on `master` |

---

## 2. Planned features

Priority: **P1** = must-have for 1.4.0, **P2** = include if time allows.
Effort: **S** ≤ ½ day, **M** ≈ 1–2 days, **L** ≥ 3 days.

### F1. Placeholders in action parameters (P1, S)

Let users put beacon data straight into URLs, intent names and Tasker task parameters:

```
http://192.168.1.10/api/presence?who={beacon_name}&event={event}&rssi={rssi}
```

Supported placeholders: `{beacon_id}`, `{beacon_name}`, `{uuid}`, `{major}`, `{minor}`, `{event}` (`enter`/`leave`/`near`), `{timestamp}` (ISO-8601).

- New `ActionPlaceholders.expand(String template, ActionBeacon beacon)` in `action/`.
- Values are URL-encoded when expanded inside a `UrlAction`/`WebAction` query.
- Applied in `ActionExecutor.actionBuilder(ActionBeacon)`, which already passes beacon context to actions (added for #12).
- A hint under the Action parameter field lists the available placeholders.

**Why:** the most-requested use case in the issue history is Domoticz / Home Assistant presence detection (#27, #31, #35). Today the user needs one URL action per beacon per event.

### F2. Tasker local variables (P1, S)

Pass the same values to Tasker as local variables (`%beacon_name`, `%beacon_event`, `%beacon_uuid`, `%beacon_major`, `%beacon_minor`), using `TaskerIntent.addLocalVariable()`.

- Change `TaskerAction` to receive the `ActionBeacon` the same way `IntentAction` does.
- Add a test that checks the variables in the `TaskerIntent` extras.

**Why:** with this, one Tasker task can handle every beacon (came up in #37).

### F3. HTTP request action: method and body (P2, M)

Extend the URL action with an optional method (`GET` / `POST` / `PUT`) and a body (placeholders supported, `Content-Type: application/json` by default).

- New `ActionType.ACTION_HTTP_REQUEST(9)`; the existing `ACTION_URL` stays as is.
- Store the method and body in the existing `action_param` column as JSON, so no schema change is needed.
- Works directly with Home Assistant webhooks (`POST /api/webhook/<id>`), Node-RED and IFTTT.

### F4. Action log (P1, M)

A new "Event log" screen, the fourth tab of the bottom navigation. It lists the last 200 events with time, beacon, event type, action type, result (OK / error message), and whether the action ran in the background or from Test.

- New `event_log` table. This is the app's first schema migration: `DATABASE_VERSION` goes from 1 to 2, `onUpgrade()` gets a real implementation (`CREATE TABLE IF NOT EXISTS`, no data loss), and a new upgrade test is added. Rows are trimmed on insert.
- `ActionExecutor.storeAndExecute()` writes a log entry, including failures that are currently only sent to `Log.d`.
- `UrlAction` reports the HTTP status or the exception message to the log asynchronously.
- Menu actions: Clear, and Share as text.

**Why:** most of the old bug reports (#14, #29, #30) were "actions don't fire", and neither the user nor the developer could tell what happened. A log makes these reports diagnosable.

### F5. Background scanning diagnostics (P1, S)

A "Background scanning status" card in Settings showing:

- Bluetooth on/off, location services on/off.
- Permissions granted: `BLUETOOTH_SCAN`, location, `POST_NOTIFICATIONS`.
- Battery optimization: exempt or not, with a button that opens the system screen (reuse `WhiteListUtils`).
- Time of the last background scan and the last region event (stored in prefs from `BeaconLocatorApp`).

**Why:** this covers the non-bug causes behind "background scan not working" (#14) without adding a foreground service.

### F6. Show a single beacon on the radar (P2, S)

Long-press a beacon in the Detected or Tracked list and choose "Show on radar". The radar then shows only that beacon in a larger size with its distance, and a chip lets you go back to all beacons.

- `ScanRadarFragment` gets an optional `ARG_BEACON_ID` filter.

**Why:** this was #33 (closed as not planned to keep the tracker clean). It's cheap, and helps to physically locate a beacon. If it's implemented, reopen #33 and link it.

### F7. Swipe to delete in Manage (P2, S)

Use `ItemTouchHelper` for swipe-to-delete on the Tracked beacons list, with an Undo snackbar. Keep the context menu as well.

**Why:** an alternative path for #28 (the long-press menu disappears on some devices).

### F8. Export / import beacons and actions (P2, M)

Export tracked beacons, their actions and notification settings to JSON through the Storage Access Framework (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`), with no storage permission. Import merges by `beacon_id`.

- Also add `android:dataExtractionRules` / `fullBackupContent` so the DB is included in the Android auto-backup and device transfer.

**Why:** moving to a new phone currently means setting up every beacon again.

---

## 3. Out of scope for 1.4.0

| Topic | Reason |
|---|---|
| Background scan intervals under a minute (#31, #35) | Not possible without a foreground service |
| Generic BLE, Tile, smartwatches (#34, #39) | Not beacons; rotating MAC addresses |
| Direction finding (#40) | No Android API for CTE / AoA |
| Transmitting as a beacon (#19) | Separate product |
| OpenBeacon (#7), CyanogenMod profiles (#5) | Defunct |

---

## 4. Milestones

```mermaid
flowchart LR
    A["M1: Bump version on master to 1.4.0 / 125"] --> B["M2: F1 placeholders + F2 Tasker vars"]
    B --> C["M3: F4 event log + F5 diagnostics"]
    C --> D["M4: P2 features as time allows (F3, F6, F7, F8)"]
    D --> E["M5: Release 1.4.0 (play + full)"]
```

| Milestone | Scope | Effort |
|---|---|---|
| M1 | Bump version on `master` to 1.4.0 / 125 (flavors and fixes already in place) | S |
| M2 | F1, F2 | ~1 day |
| M3 | F4, F5 | ~2–3 days |
| M4 | F3, F6, F7, F8, picked by priority | ~3–4 days |
| M5 | Release checklist (below) | ½ day |

## 5. Release checklist

- [ ] `./gradlew :app:testPlayDebugUnitTest :app:testFullDebugUnitTest :app:lintPlayDebug :app:lintFullDebug` is green, with no new lint errors
- [ ] DB migration from 1.3.1 (schema v1 to v2) covered by a new upgrade test: existing beacons and actions survive
- [ ] Manual check on at least one Android 14+ and one Android 10–12 device:
  - [ ] AltBeacon shows the correct type
  - [ ] A silent notification doesn't vibrate after a vibrating one has been shown
  - [ ] An `http://` URL action reaches a LAN host
  - [ ] Broadcast extras and placeholders arrive in Tasker / MacroDroid
  - [ ] Background enter/leave events appear in the event log
- [ ] README: document placeholders, broadcast extras and Tasker variables
- [ ] Play Store release notes (EN), with a mention of cleartext HTTP support for local automation
- [ ] Tag `1.4.0`
