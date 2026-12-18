Beacon Locator
==============

An Android application to interact with beacons.  
Implemented in nice material design using Mvvv pattern + data binding and could be used as a reference application for
Altbeacon android library [github of altbeacon library](http://altbeacon.github.io/android-beacon-library/).

<a href="https://f-droid.org/packages/com.samebits.beacon.locator" target="_blank">
<img src="https://f-droid.org/badge/get-it-on.png" alt="Get it on F-Droid" height="100"/></a>
<a href="https://play.google.com/store/apps/details?id=com.samebits.beacon.locator" target="_blank">
<img src="https://play.google.com/intl/en_us/badges/images/generic/en-play-badge.png" alt="Get it on Google Play" height="100"/></a>

## What can this application do?

The application can scan and locate beacons (Eddystone, iBeacons or AltBeacons) and present detailed information 
about beacons properties.
The application allows you to define actions that will be triggered when a specified event occurs.

### Supported events

- Beacon enters a region
- Beacon leaves the region
- Beacon is near you
 
### For each event you can define an unlimited number of actions

- Open an application
- Open url
- Get Gps Location
- Broadcast intent action
- Set Normal / Silent mode
- Execute [tasker action] (http://tasker.dinglisch.net) 

For example, you may set a silent mode entering your bedroom...and set normal sound profile leaving it.

More features are coming soon in next release. 
Please, do hesitate to contact us if you have some ideas about new features or want to contribute.

## Screenshots

<img src="store/google-play/phone/1-scan.png" width="256" alt="Scan list: nearby beacons sorted by distance, each with its type, signal strength and identifiers">
<img src="store/google-play/phone/2-radar.png" width="256" alt="Radar: the beacons around you, each labelled with its name and distance, on rings at 0.5, 3 and 15 m">
<img src="store/google-play/phone/3-manage.png" width="256" alt="Manage: your beacons and their actions, such as turning on the hall light when you come home">
<img src="store/google-play/phone/4-edit-action.png" width="256" alt="Edit action: choose when it runs, what it does and which notification it shows, all on one page">
<img src="store/google-play/phone/5-radar-dark.png" width="256" alt="The radar in the dark theme, with five beacons labelled by name and distance">


## Build variants (`play` vs `full`)

Beacon Locator is built from a single codebase (`master`) in two Gradle product flavors under the `distribution` dimension:

| Variant | Target | Background scanning | Permissions |
|---|---|---|---|
| **`play`** | Google Play | System-scheduled (`AltBeacon ScanJob`), no persistent notification | No `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_LOCATION` |
| **`full`** | F-Droid / direct APK | Continuous foreground service with a persistent notification (faster detection) | Includes `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_LOCATION` |

**Why two variants?** Google Play restricts `FOREGROUND_SERVICE_LOCATION` for general-purpose apps. The `play` flavor removes foreground service permissions and `foregroundServiceType="location"` so the app complies with Play Store policy, while the `full` flavor keeps foreground service scanning for users who install via F-Droid or build from source.

### Building and testing

```bash
# Google Play build (no foreground service)
./gradlew :app:bundlePlayRelease
./gradlew :app:assemblePlayRelease

# Full build (with foreground service)
./gradlew :app:assembleFullRelease

# Run unit tests for both variants
./gradlew :app:testPlayDebugUnitTest :app:testFullDebugUnitTest
```

## Limitations

Android 5.0 (API 21) with Bluetooth 4.0 LE or newer is required.

## License

    Licensed under the Apache License, Version 2.0 (the "License");
    you may not use this file except in compliance with the License.
    You may obtain a copy of the License at

        http://www.apache.org/licenses/LICENSE-2.0

    Unless required by applicable law or agreed to in writing, software
    distributed under the License is distributed on an "AS IS" BASIS,
    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
    See the License for the specific language governing permissions and
    limitations under the License.


