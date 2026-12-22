# Pulse4Pro — Galaxy Buds4 Pro Companion for Android

An aesthetic, obsidian-themed native Android companion app for the **Samsung Galaxy Buds4 Pro** (`SM-R640`), built with **Kotlin**, **Jetpack Compose**, **Material 3**, real **Bluetooth SPP/RFCOMM** protocol framing, and a true **9-band Studio DSP Equalizer**.

## Download APK

- **Direct download:** [Pulse4Pro-v1.1.0.apk](https://github.com/fxkundan/Pulse4Pro/raw/main/releases/Pulse4Pro-v1.1.0.apk) (`1.3 MB`, Android 8.0+, signed v2)
- **File page:** [`releases/Pulse4Pro-v1.1.0.apk`](releases/Pulse4Pro-v1.1.0.apk)
- **SHA-256:** `5af302e024d1183a3bb3646d457b997db4b40a1317851581300723b74f60ace2`

## Features

- **Home Cockpit**
  - Stylized metallic blade Buds4 Pro visual with animated acoustic pulse rings and **Left / Case / Right** battery & charging status.
  - 4-way **Noise Control** switcher (`Off` · `ANC` · `Adaptive` · `Ambient`) with depth/pass-through sliders (`0–4`) and **Extra High Ambient**.
  - One-tap toggles for **360 Spatial Audio**, **Head Tracking**, **Voice Detect 2.0**, and **Blade Touch Lock**.
- **Studio 9-Band Equalizer**
  - Interactive draggable Bézier curve across `63, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz` (`-12 dB` to `+12 dB`) with smooth Catmull-Rom interpolation.
  - Switch cleanly between **9-Band Studio DSP** (`DynamicsProcessing` + limiter with fallback to `Equalizer` / `BassBoost` / `Virtualizer`) and **On-Buds Hardware EQ** (SPP `0x86`, keeping phone DSP flat so curves never stack).
  - 8 curated presets (*Buds4 Endgame*, *Harman 2026*, *Sub-Bass Punch*, *Vocal Clarity*, *Acoustic Warmth*, *Midnight Lo-Fi*, *Footsteps*, *Flat*), **custom preset saving**, **A/B Bypass**, **Sub-Bass Punch**, **Spatial Width**, **L/R Stereo Balance**, and **Auto-Headroom Limiter**.
- **Blade Controls & Fit Test**
  - Configure independent Left/Right **Pinch & Hold** actions, customizable noise cycle modes, **Blade Swipe Volume**, **Head Gestures**, **Siren Detect**, **Sidetone**, and **Voice Detect return timer** (`5s / 10s / 15s`).
  - Animated **Ear-Tip Fit Test** (`SPP 0x9D / 0x9E`).
- **Audio Lab & System Integration**
  - **Find My Earbuds** radar with independent **L / R mute** buttons.
  - **Quick Scene Profiles** (*Commute*, *Deep Focus*, *Gym Energy*, *Cinema 360*, *Midnight Chill*).
  - **Per-Ear Balance Check** generating clean sine tones (`250 Hz – 8 kHz`) per ear.
  - **Live SPP Protocol Console** displaying `FD ... DD` CRC-16/XMODEM hex frames.
  - **Android Quick Settings Tile** to cycle noise modes from the notification shade.
  - Includes **Studio Demo Mode** out of the box when no Buds4 Pro are paired/connected.

## Project Structure

```
app/src/main/java/com/pulse4pro/buds/
├── audio/       # EqMath, DynamicsProcessing 9-band AudioDspEngine, TestTonePlayer
├── data/        # PreferencesRepository (SharedPreferences + JSON persistence)
├── model/       # BudsUiState, NoiseControlMode, EqPresets, SceneProfile
├── protocol/    # Crc16 (XMODEM), BudsProtocol (FD..DD frame parser/encoder), BudsSppClient
├── service/     # NoiseControlTileService (Android Quick Settings Tile)
└── ui/          # Theme, BudsViewModel, EqCurveEditor, Home/EQ/Controls/Lab screens
```

## Build & Test

Requires **JDK 17+** and **Android SDK 35** (`build-tools 35.0.0`). Set `sdk.dir` in `local.properties` or via `ANDROID_HOME`.

```bash
gradle testDebugUnitTest assembleDebug
```

Install the built debug APK on a connected Android device:

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Notes

- **Single RFCOMM owner:** Only one app can hold the Galaxy Buds settings channel (`2e73a4ad-332d-41fc-90e2-16bef06523f2`) at a time. Close Samsung's official Galaxy Buds app before connecting live.
- **Ecosystem features:** Proprietary Samsung features such as **24-bit/96 kHz SSC-UHQ** and system-level head tracking depend on One UI / device hardware; global audio session `0` DSP access varies by OEM Android build.
- **Protocol reference:** RFCOMM framing (`0xFD .. 0xDD`), CRC-16/XMODEM (`poly 0x1021`), and command IDs follow the open-source [GalaxyBudsClient](https://github.com/timschneeb/GalaxyBudsClient) and community protocol documentation.
