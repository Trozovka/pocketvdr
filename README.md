# PocketVDR

**Your own record of the voyage, always running.** Switch it on when you join the ship and forget it. Your
Android phone records the ship's position, speed, heading and the time, with no internet and no SIM, for as
long as you are on board.

**Why it matters.** After an incident the first question is where the ship was, and when. You then have your own track with exact times, beside the ship's own records. You
can mark the moment of an incident with one tap, and open the track in OpenCPN or Google Earth.

**Free. Nothing to buy, no internet, no SIM.** Open source (GPLv3). No limit on recording, and every
recorded day can be sent. The app has no internet permission.

**Best on a spare phone.** An old Android phone (Android 8 or newer) is enough. Install PocketVDR, under 2 MB, press Start, and leave the phone on a charger near a bridge window, where your company's rules allow. Keep it clear of the magnetic compass and out of direct sun.

It then keeps your own record of position, speed, heading and time, beside the ship's own records. You need such a record on the day you least expect it. A second record is better than none.

It also runs on your everyday phone. GPS running all day uses battery, so a spare phone on a charger is the better place for it.

A personal record. Not a type-approved VDR.


Made by **John Winsome Munar**, Master Mariner ([captainmunar.com](https://captainmunar.com) · [GitHub](https://github.com/Trozovka)).

Keywords: voyage data recorder, VDR, track log, GPS logger, GPX, NMEA, offline, Android, ship, seafarers, incident record, OpenCPN, open source, GPLv3.

---

## A small download, made for ship internet

The whole app is **1.8 MB** (under 2 MB). Many phone apps are far bigger, which uses a good part of a data allowance at sea. This one can be installed and updated even on a slow link, opens at once, and suits an older or cheaper phone.

It is small because it is written for Android itself, so the phone already has everything it needs. It carries no advertising and no tracking code, and it needs no account.

## How it is made

Every change is recorded here on GitHub. Automated tests run before a version goes out. Each release is signed, and the direct download comes with a checksum so you can confirm the file is the one I published. The source code is here for anyone to read.

## For seafarers

### Screenshots

| Idle | Recording | Review |
|---|---|---|
| ![Idle](screenshots/01_main_idle.png) | ![Logging](screenshots/02_main_logging.png) | ![Review](screenshots/04_review.png) |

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
- Uses no mobile data. Recording needs no internet at all.
- Three ways to send the track: **Save as .gpx for OpenCPN**, **Save as .kml for Google Earth**,
  **Save as .csv for Excel**.
- **Recorded days** (in Settings): one line for each day. Send a day, delete a day, or delete all.
- **Keep** (in Settings): all days, or the last 30 days, 7 days or 24 hours. Older days delete themselves.
- No account, no ads, nothing to buy.
- With the screen off the phone collects positions by itself and hands them over in batches, so it can
  sleep in between.

### Get the app

- **Google Play:** the app is in closed testing now and opens to everyone when Google approves it. The link will be put here and on [captainmunar.com](https://captainmunar.com).
- **Direct download, for phones without Google Play:** the APK is on
  **[GitHub Releases](https://github.com/Trozovka/pocketvdr/releases)**, also reached from
  [captainmunar.com](https://captainmunar.com). Android asks you to allow installs from this source the first
  time. That is normal for a download outside Google Play. Both downloads are the same free app.

Open the app and follow "How to use it" above.

Questions or a fault to report: hello@captainmunar.com.

### The principles

1. **Set and forget.** One button when you join the ship, one when you sign off.
2. **Your own record.** On your phone, independent of the ship's equipment.
3. **No internet for recording, ever.** The track is not sent anywhere unless you send it yourself.
4. **It carries on by itself** after the phone is switched off and on.
5. **Open it in tools you already have:** OpenCPN, Google Earth, Excel.
6. **Mark the moment** of an incident with one tap.
7. **You decide what is kept:** delete a day, delete everything, or let old days delete themselves.
8. **Honest about what it is:** this phone's GPS track and times. A personal record, not a type-approved VDR.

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
