# PocketVDR

PocketVDR is a free Android app that keeps your own record of the voyage. It records the ship's position, speed, heading and the time, with no internet and no SIM, for as long as you are on board.

**Why it matters.** After an incident the first question is where the ship was, and when. You then have your own track with exact times, on your phone, independent of the ship's equipment and beside the ship's own records. You need such a record on the day you least expect it. A second record is better than none.

A personal record. Not a type-approved VDR.

Made by **John Winsome Munar**, Master Mariner ([captainmunar.com](https://captainmunar.com) · [GitHub](https://github.com/Trozovka)).

Keywords: voyage data recorder, VDR, track log, GPS logger, GPX, NMEA, offline, Android, ship, seafarers, incident record, OpenCPN, open source, GPLv3.

---

## For seafarers

### Get the app

- **Google Play:** [PocketVDR on Google Play](https://play.google.com/store/apps/details?id=com.trozovka.pocketvdr.play). Free.
- **Direct download, for phones without Google Play:** the APK is on
  **[GitHub Releases](https://github.com/Trozovka/pocketvdr/releases)**, also reached from
  [captainmunar.com](https://captainmunar.com). Android asks you to allow installs from this source the first
  time. That is normal for a download outside Google Play. Both downloads are the same free app.

**Best on a spare phone.** An old Android phone (Android 8 or newer) is enough. Leave it on a charger near a bridge window, where your company's rules allow. Keep it clear of the magnetic compass and out of direct sun. It also runs on your everyday phone, but GPS running all day uses battery.

Questions or a fault to report: hello@captainmunar.com.

### How to use it

1. **When you join the ship:** tap the round **Start** button. Allow Location (choose Precise) and
   Notifications, and allow the battery exemption so Android does not stop the app.
2. **Forget it.** Lock the phone and use it as usual. If the phone is switched off and on, recording starts
   again by itself.
3. **If something happens:** tap **MARK AN INCIDENT NOW**. The exact time and position are saved. You can add
   a short note.
4. **To see the track:** open Settings (the gear, top right), tap **Send the track to OpenCPN or Google
   Earth** and choose the last 12 hours, 24 hours or 2 days.
5. **To stop:** tap the round button again. The recorded days stay on the phone. Tap it once more to record
   again. To clear the phone, open Settings, **Recorded days**, **Delete all recorded days**.

### What it does

- Saves position, UTC time, speed, heading and satellites used, every 30 seconds (5 to 120 seconds in
  Settings).
- Uses no mobile data. Recording needs no internet at all, and the app has no internet permission. The
  track is not sent anywhere unless you send it yourself.
- Three ways to send the track: **Save as .gpx for OpenCPN**, **Save as .kml for Google Earth**,
  **Save as .csv for Excel**.
- **Recorded days** (in Settings): one line for each day. Send a day, delete a day, or delete all.
- **Keep** (in Settings): all days, or the last 30 days, 7 days or 24 hours. Older days delete themselves.
- No limit on recording, and every recorded day can be sent.
- Free and open source (GPLv3). No account, no ads, no tracking code, nothing to buy.
- With the screen off the phone collects positions by itself and hands them over in batches, so it can
  sleep in between.

### A small download, made for ship internet

The whole app is **1.7 MB** (under 2 MB). Many phone apps are far bigger, which uses a good part of a data allowance at sea. This one can be installed and updated even on a slow link, opens at once, and suits an older or cheaper phone. It is small because it is written for Android itself, so the phone already has everything it needs.

### How it is made

Every change is recorded here on GitHub. Automated tests run before a version goes out. Each release is signed, and the direct download comes with a checksum so you can confirm the file is the one I published. The source code is here for anyone to read.

---

## For developers

### Tech stack

- Kotlin + Jetpack Compose, MVVM.
- Three Gradle modules: `:core` (recording service, SQLite via Room, GPX/KML/CSV/NMEA export and all
  screens), `:play` (the Google Play build) and `:app` (the direct-download build). Internal package names
  still say `lite`; they are kept so existing installs keep updating.
- The foreground-service and battery-exemption pattern comes from
  [trozovka-android-toolkit](https://github.com/Trozovka/trozovka-android-toolkit) as a git submodule
  (module `:reliability`), shared with
  [GPS Server for OpenCPN](https://github.com/Trozovka/gps-server-for-opencpn).
- minSdk 26 (Android 8.0).

Not a fork: written from scratch.

### Technical details

- Location from `FusedLocationProviderClient` with a `LocationManager` fallback. While the app is on the
  screen positions arrive live, with a `GnssStatus` satellite count. Off the screen they arrive in batches.
- Android foreground service. No wake lock is held while recording; one is taken only for the few seconds a
  batch needs to reach the database. Survives Doze once the battery-optimization exemption is granted.
- Neither build has the `INTERNET` permission.

### Why no map

The app draws no chart. A tile map needs the network, and this app never uses the network. The track is
looked at in OpenCPN or Google Earth, which the seafarer already has.

### Build from source

Requires JDK 17 and the Android SDK (platforms 34 and 36; the Gradle wrapper handles the rest).

```
git clone --recurse-submodules https://github.com/Trozovka/pocketvdr.git
cd pocketvdr
echo "sdk.dir=/path/to/your/android-sdk" > local.properties
./gradlew test                 # run the unit tests
./gradlew :play:assembleDebug  # the Google Play build, play/build/outputs/apk/debug/
./gradlew :app:assembleDebug   # the direct-download build, app/build/outputs/apk/debug/
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Licence

GNU General Public License, version 3. See [LICENSE](LICENSE) for the full text.

```
Copyright (c) 2026 John Winsome Munar
```

In plain words: you may read, build, change and share this code. If you pass on or publish a changed version,
you must publish your source code under the same licence and keep the copyright notice above.

Versions released before 6 December 2026 were under the MIT licence, and those copies stay under it.

**Name and icon.** The licence covers the code. The name "PocketVDR" and the app icon are not part of it.
A changed version must use its own name and its own icon, so users can tell it from the original.

<sub>Note: A personal record. Not a type-approved VDR or S-VDR under SOLAS.</sub>
