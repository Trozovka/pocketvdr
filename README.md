# PocketVDR Free

**Your own record of the voyage, always running.** Switch it on when you join the ship and forget it. Your
Android phone records the ship's position, speed, heading and the time, with no internet and no SIM, for as
long as you are on board.

**Why it matters.** After an incident the first question is where the ship was, and when. If the ship's VDR
data was not saved in time, or the VDR was not working, you still have your own track with exact times. You
can mark the moment of an incident with one tap, and open the track in OpenCPN or Google Earth.

Made by **John Winsome Munar**, Master Mariner ([github.com/Trozovka](https://github.com/Trozovka)).

Keywords: voyage data recorder, VDR, track log, GPS logger, GPX, NMEA, offline, Android, ship, seafarers, incident record, OpenCPN.

---

## For seafarers

### Screenshots

| Idle | Recording | Review |
|---|---|---|
| ![Idle](gumroad-assets/01_free_main_idle.png) | ![Logging](gumroad-assets/02_free_main_logging.png) | ![Review](gumroad-assets/04_free_review.png) |

### How to use it

1. **When you join the ship:** tap **I HAVE JOINED THE SHIP: START RECORDING**. Allow Location (choose
   Precise) and Notifications, and allow the battery exemption so Android does not stop the app.
2. **Forget it.** Lock the phone and use it as usual. If the phone is switched off and on, recording starts
   again by itself.
3. **If something happens:** tap **MARK AN INCIDENT NOW**. The exact time and position are saved. You can add
   a short note.
4. **To see the track:** tap **SEND THE TRACK TO OPENCPN OR GOOGLE EARTH** and choose the last 12 hours,
   24 hours or 2 days.
5. **When you sign off:** tap **I am leaving the ship: stop recording**. It stops and clears the phone. Tap
   **Save a copy first** if you may need the record later.

### What it does

- Saves position, UTC time, speed, heading and satellites used, every 30 seconds (5 to 120 seconds in
  Settings).
- Uses no mobile data. Recording needs no internet at all.
- Three ways to send the track: **Open in OpenCPN** (GPX file), **Open in Google Earth** (KML file),
  **Position list for Excel** (CSV file).
- **Recorded days:** one line for each day. Send a day, delete a day, or delete all.
- **Keep** (in Settings): all days, or the last 30 days, 7 days or 24 hours. Older days delete themselves.
- First 30 days: every day can be sent. After that, recording stays unlimited; the free version sends the
  last 24 hours. Pro sends any day and the whole record.
- No account, no ads.

### Install (no building needed)

Google Play: in closed testing, not yet open to the public. Until then, install the APK:

1. Download it from **[GitHub Releases](https://github.com/Trozovka/pocketvdr-free/releases)** or
   **[Gumroad](https://trozovka.gumroad.com/l/pocketvdr-free)** (free).
2. Open it on the phone. Android asks you to allow installs from this source the first time. That is normal
   for apps installed outside Google Play.
3. Open the app and follow "How to use it" above.

### Pro version

**PocketVDR Pro** sends any recorded day and the whole record, not only the last 24 hours.
Price and download: **[trozovka.gumroad.com/l/pocketvdr-pro](https://trozovka.gumroad.com/l/pocketvdr-pro)**.
The Pro source is private. This repo has the full source of the free version under the MIT license.

### The principles

1. **Set and forget.** One button when you join the ship, one when you sign off.
2. **Your own record.** On your phone, independent of the ship's equipment.
3. **No internet, ever.** Nothing is sent anywhere.
4. **It carries on by itself** after the phone is switched off and on.
5. **Open it in tools you already have:** OpenCPN, Google Earth, Excel.
6. **Mark the moment** of an incident with one tap.
7. **You decide what is kept:** delete a day, delete everything, or let old days delete themselves.
8. **Honest about what it is:** this phone's GPS track and times. A personal record, not a type-approved VDR.

---

## For developers

### Technical details

- Location from `FusedLocationProviderClient` with a `LocationManager` fallback, plus a live `GnssStatus`
  satellite count.
- Android foreground service with a partial wake lock; survives Doze once the battery-optimization exemption is granted.
- The 30-day trial is tracked locally (no account). The free manifest has no `INTERNET` permission.

### Why no map tiles

The review "map" is a plain Compose Canvas plot of the raw lat/lon points, not a basemap. A tile map
(e.g. osmdroid's online tiles) needs the network, and this project only lets the network matter for licensing,
once. So the review screen stays fully offline, at the cost of no coastlines under the track.

### Build from source

Requires JDK 17 and the Android SDK (the Gradle wrapper handles the rest).

```
git clone --recurse-submodules https://github.com/Trozovka/pocketvdr-free.git
cd pocketvdr-free
echo "sdk.dir=/path/to/your/android-sdk" > local.properties
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Tech stack

- Kotlin + Jetpack Compose, MVVM.
- Gradle multi-module: `:core` (logging service, SQLite via Room, GPX/NMEA export, entitlement logic, all UI;
  shared with Pro) + `:app` (thin Free launcher). Internal package names still say `lite`; they are kept so
  existing installs keep updating.
- The foreground-service/wake-lock/battery-exemption pattern and the Gumroad licence pattern come from
  [trozovka-android-toolkit](https://github.com/Trozovka/trozovka-android-toolkit) as a git submodule, shared with
  [GPS Server for OpenCPN](https://github.com/Trozovka/gps-server-for-opencpn-free).
- minSdk 26, target latest stable Android API.
- Not a fork. The closest existing app (BasicAirData/GPSLogger) is GPL-3.0, which would force the private Pro
  source open, and does not have the incident/voyage/export model, so this was built from scratch.

## License

MIT -- see [LICENSE](LICENSE) for the full text.

Copyright (c) 2026 John Winsome Munar. Original Author: John Winsome Munar. All derivative works must retain the
[NOTICE](NOTICE) file's attribution. Not a fork of, or derived from, any other project's source.

<sub>Note: A personal record. Not a type-approved VDR or S-VDR under SOLAS.</sub>
