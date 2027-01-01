# MiniMetro Wear

A standalone metronome for Wear OS watches built around silent wrist vibration, with optional speaker clicks when you want to hear the beat. Works on its own with no phone app, no ads, and no internet access.

- **Silent haptic mode:** Adjustable vibration strength (20% to 100%) and an optional heavier Beat 1 (`Longer`, `2× Tap`, or `Stronger`) so you can feel where the bar starts without looking at your wrist.
- **8 built-in click sounds:** *Digital Beep, Woodblock, Rimshot, Soft Tick, Mechanical, Cowbell, Hi-Hat,* and *Marimba*, with a volume slider and speaker boost so the watch is actually audible in a room.
- **Works with or without a rotating bezel:** Spin the bezel or crown while paused or playing, or use the `−`/`+` buttons, vertical drag on the BPM, the quick-jump picker (`÷2` / `×2`), or Tap Tempo.
- **Dark & Light themes:** Five colour palettes in dark (true black OLED) and light modes.

| Main Dial (Dark) | Main Dial (Light) | Playing Beat 1 | Touch BPM Picker | Output & Haptics | Settings (Light) |
| :---: | :---: | :---: | :---: | :---: | :---: |
| ![Main Dial Dark](previews/emu_01_main_idle_dark.png) | ![Main Dial Light](previews/emu_07_main_idle_light.png) | ![Playing Dark](previews/emu_02_main_playing_dark.png) | ![Touch BPM Picker](previews/emu_03_touch_bpm_picker.png) | ![Output and Haptics](previews/emu_04_haptics_output.png) | ![Settings Light](previews/emu_06_settings_light.png) |

---

## Using MiniMetro on Your Watch

### Changing Tempo (20–300 BPM)
- **Rotating bezel / crown:** Turn clockwise (`+1 BPM`) or counter-clockwise (`−1 BPM`). Works both while paused and while playing.
- **`−` / `+` buttons:** Tap for `±1 BPM`, or press and hold to jump in steps of 5.
- **Drag the BPM number:** Slide up or down directly on the center digits.
- **Quick-Jump Picker:** Tap the BPM number for `±5` / `±10` buttons, half/double-time (`÷2` / `×2`), a touch wheel, and quick jumps (`60, 90, 120, 140, 160`).
- **Tap Tempo:** Tap **`TAP`** at the bottom and tap out the beat on screen.

### Haptics, Main Beat & Speaker Clicks
Tap the top-left pill (**`VIB 80%`**, **`BOTH`**, or **`BEEP`**) to open **Output & Haptics**:
- **Mode:** Switch between **`SILENT`** (vibrate only), **`BOTH`** (vibrate + sound), and **`BEEP`** (sound only).
- **Vibrate strength (20%–100%):** Tap the 5 bars to adjust strength, then hit **`TEST`** to feel Beat 1 and Beat 2 on your wrist right away.
- **Longer Main Beat:** Turns on a distinct Beat 1 feel based on your time signature (automatically switches to even pulses in `1/4 Flat` mode):
  - **`Longer`:** longer vibration on Beat 1 (`70 / 95 / 125 ms`) vs. a short `35 ms` pulse on other beats, scaled down automatically at fast tempos so beats don't run into each other.
  - **`2× Tap`:** quick double-tap on Beat 1.
  - **`Stronger`:** same short pulse, higher amplitude.
- **Beep volume (20%–100%):** Controls the watch speaker level (with a `+10 dB` boost for tiny watch speakers) and plays a **`TEST`** click.
- **Sound packs:** Tap any of the 8 sounds to select it and hear a quick 2-beat preview.

### Time Signatures, Accents & Subdivisions
- **Time Signature (top center pill, e.g. `4/4`):** Pick from `2/4`, `3/4`, `4/4`, `5/4`, `6/8`, `7/8`, `9/8`, `12/8`, `1/4 Flat`, or any custom count from `1` to `16`. Tap individual beat bars to cycle **`Long` → `Med` → `Light` → `Mute`**.
- **Subdivisions & Swing (top right pill, e.g. `♩ 1×`):** Quarter (`♩ 1×`), Eighth (`♫ 2×`), Triplets (`3×`), Sixteenth (`♬ 4×`), Dotted 8th (`♪. D`), and Offbeat (`– ♪`), plus **Swing** (`50%`, `58%`, `66%`, `75%`). Subdivisions use a lighter `18 ms` tap so the main beat stays easy to track.

### Presets & Setlist (`LIST`)
- Tap **`LIST`** to open saved tempos. It starts with 8 presets (*Autumn Leaves*, *Take Five*, *Blue Danube Waltz*, *Slow Blues*, *Funk Groove*, *Balkan 7/8*, *Run Cadence*, etc.).
- **Load:** Tap a preset to apply its BPM, time signature, subdivision, and output settings.
- **Save your own:** Tap **`+ SAVE CURRENT`**, tap the name field to type or dictate a song name (or pick a quick label like *Warmup*, *Gig Song*, *Ballad*), and hit **`SAVE PRESET`**.
- **Edit or pin:** Tap **`✎`** on any preset to rename it, update it with the current tempo, delete it, or **Pin to Tile** (your top 2 pinned presets show up on the Wear OS Tile).

### Stage Lock, Screen-Off Playback & Stay Active
- **Stage Lock:** While playing, tap the **padlock** at top-right so accidental sleeve taps or bezel knocks don't change your tempo. Press and hold the padlock to unlock.
- **Screen-off beats:** Playback runs in a foreground service, so vibrations keep going accurately when you drop your wrist and the screen turns off.
- **Stay Active (Paused):** On by default in **`⚙` Settings**. When you pause and the screen dims, the app stays on a minimal black ambient screen (`BPM · PAUSED`) instead of kicking you back to your watch face. Press Back/Home whenever you want to close it.

### Practice Tools & Themes (`⚙`)
- **Themes:** Dark (black OLED), Light, or Auto (follows watch setting), with 5 colour palettes: *Monochrome Cobalt*, *Studio Swiss*, *Horology Brass*, *Botanical Sage*, and *Ink & Chalk*.
- **Mute-Bar Gap Trainer:** Plays *N* bars, then mutes *M* bars (`3p/1m`, `2p/2m`, `1p/1m`, `4p/2m`) to check your internal timing.
- **Auto-Tempo Ramp:** Steps up the tempo (`+1 / +2 / +5 BPM` every `4–8` bars) during practice runs.
- Also includes **Count-In (`Off / 1B / 2B`)**, **Beat 1 Edge Flash**, **Haptic-Audio Sync Offset (`±80 ms`)**, **Keep Screen On**, and **Auto-Stop (`15m / 30m / 60m / Off`)**.

### Watch Face Complication & Quick-Launch Tile
- **Complication (`MetroMini BPM`):** Long-press your watch face → **Customize** → **Complications** → pick any slot → scroll to **MetroMini** → **MetroMini BPM** (works in Short Text, Long Text, Icon, and Small Image slots).
- **Tile:** Swipe left from your watch face to **`+ Add tiles`** and select **MetroMini** to resume your last BPM or jump straight into your top 2 presets.

---

## Supported Wear OS Versions & Watches

Requires **Wear OS 3.0+** (`minSdk = 30`, `targetSdk = 35`).

| Wear OS Version | Android API | Status | Notes |
| :--- | :---: | :--- | :--- |
| **Wear OS 6 / 6.1** | API 36 | Tested on hardware | Tested on Samsung Galaxy Watch 6 Classic (`480×480`) |
| **Wear OS 5 / 5.1** | API 34–35 | Tested on emulators | Checked across `384×384`, `454×454`, `480×480`, and `360×360` |
| **Wear OS 4** | API 33 | Supported | Full `VibratorManager` amplitude control, Tiles, Complications |
| **Wear OS 3.0 / 3.5** | API 30–32 | Supported (min) | Uses legacy `Vibrator` fallback on API 30 |
| Wear OS 2.x / Tizen | API ≤ 29 | Not supported | Older platforms |

| Watch Family | Screen | Rotary Control | Haptics | Notes |
| :--- | :--- | :--- | :--- | :--- |
| **Samsung Galaxy Watch 4 / 6 / 8 Classic** | 40–47mm Round | Physical bezel + touch | LRA (1–255 amplitude) | Primary target |
| **Samsung Galaxy Watch 4 / 5 / 6 / 7 / FE / Ultra** | 40–47mm Round | Touch bezel + touch | LRA (1–255 amplitude) | Full support |
| **Google Pixel Watch 1 / 2 / 3 / 4** | 41mm & 45mm Round | Digital crown + touch | LRA (1–255 amplitude) | Full support |
| **OnePlus Watch 2 / 2R / 3** | 46mm Round | Crown + touch | LRA | Full support |
| **TicWatch Pro 5 / Atlas / E3, Xiaomi Watch 2, Fossil Gen 6** | Round | Crown / touch | LRA / ERM (auto fallback) | Supported |
| **Other Wear OS 3.0+ watches** | Round & Square (`≥ 180dp`) | Touch-first | Auto-detected via `hasAmplitudeControl()` | Compatible |

---

## Installing on Your Watch

### Option 1: Install a Prebuilt APK (No Coding Needed)
Grab the latest `MiniMetro-Wear-v*.apk` from the [Releases page](https://github.com/wreckedbase/MiniMetro-Wear/releases).

1. On your watch, unlock Developer Options: **Settings → About watch → Software information → tap Software version 7 times**.
2. Go to **Settings → Developer options** and turn on **ADB debugging** and **Wireless debugging** (make sure your watch and phone/computer are on the same Wi-Fi).
3. Sideload the APK using either:
   - **An Android phone:** Install [Wear Installer 2](https://play.google.com/store/apps/details?id=org.freepoc.wearinstaller2) or [Bugjaeger](https://play.google.com/store/apps/details?id=eu.sisik.hackendebug) from Google Play, connect to your watch's Wi-Fi debugging IP/port, and send the downloaded `.apk`.
   - **A computer with `adb`:** Download [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools), pair once, then install:
     ```sh
     adb pair <WATCH_IP>:<PAIR_PORT> <6_DIGIT_CODE>
     adb connect <WATCH_IP>:<CONNECT_PORT>
     adb install -r MiniMetro-Wear-v1.0.0.apk
     ```

### Option 2: Build From Source

#### What you'll need
- **JDK 17:** e.g. [Eclipse Temurin JDK 17](https://adoptium.net/temurin/releases/?version=17) (`JAVA_HOME` set to JDK 17)
- **Android SDK:** either via [Android Studio](https://developer.android.com/studio) or the standalone [Android Command-Line Tools](https://developer.android.com/studio#command-line-tools-only), with `platforms;android-35`, `build-tools;35.0.0`, and [Platform-Tools](https://developer.android.com/tools/releases/platform-tools) installed (`ANDROID_HOME` set; no `local.properties` needed if `ANDROID_HOME` is exported)

#### Compile & test
```sh
git clone https://github.com/wreckedbase/MiniMetro-Wear.git
cd MiniMetro-Wear

# Run unit tests and build a debug APK
./gradlew testDebugUnitTest assembleDebug

# Optional: build a signed release APK / Play Store bundle
# (copy keystore.properties.example to keystore.properties with your own keystore first)
./gradlew assembleRelease bundleRelease
```

#### Push your local build to a watch over Wi-Fi
```sh
adb pair <WATCH_IP>:<PAIR_PORT> <6_DIGIT_CODE>
adb connect <WATCH_IP>:<CONNECT_PORT>
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Privacy & Permissions

MiniMetro doesn't request `INTERNET` access and doesn't collect analytics, crash reports, or usage data. Everything stays on your watch in local DataStore preferences.

Permissions used:
- `VIBRATE`: haptic metronome beats
- `WAKE_LOCK` & `FOREGROUND_SERVICE` (`mediaPlayback`): keeps beats running when the screen turns off
- `POST_NOTIFICATIONS`: shows the Wear OS Ongoing Activity chip while playing or in paused standby

---

## Contributing

The repo follows a **`dev → main`** flow:
- **`main`:** tagged releases only (`v1.0.0`, etc.).
- **`dev`:** integration branch for day-to-day work and PRs.

Fork the repo, branch off **`dev`** (`feat/*`, `fix/*`, `docs/*`), run `./gradlew testDebugUnitTest lintRelease`, and open a PR into **`dev`**. Details are in [CONTRIBUTING.md](CONTRIBUTING.md).

---

## Tests

- Unit tests (`MetronomeClock`, haptics, swing, gap/ramp trainers): [MetronomeEngineTest.kt](app/src/test/java/com/metromini/wear/MetronomeEngineTest.kt)
- On-device Wear OS Tile & Complication tests: [WearSurfaceVerificationTest.kt](app/src/androidTest/java/com/metromini/wear/WearSurfaceVerificationTest.kt)

---

## License

Licensed under the [MIT License](LICENSE).
