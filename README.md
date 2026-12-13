# Alert Slider Macro (OnePlus Nord 4 5G / Ace 3V)

<img src="docs/app-icon.png" alt="Alert Slider Macro Icon" width="96" />

A native Android app (**Kotlin + Jetpack Compose + Material 3**) built for the **OnePlus Nord 4 5G / Ace 3V** running **OxygenOS 16 (Android 16)** and **ColorOS 17 (Android 17)** that lets you repurpose the physical 3-position **Alert Slider** (**Top / Middle / Bottom**) to trigger custom actions without root.

---

## Features

- **Per-Position Custom Actions (`Top`, `Middle`, `Bottom`)**
  - **Voice Recording**: Capture AAC `.m4a` audio to `Music/AlertSliderRecordings/` in either **Hold in Position** mode (slide away to stop & save) or **Toggle** mode (+ persistent notification **Stop & Save** button).
  - **Launch App / App Shortcut / Deep Link**: Open any installed app, custom URI (`tg://`, `upi://`, `https://`), or specific **App Shortcut** (queried and launched via Shizuku without replacing your OnePlus Launcher).
  - **System Toggles**: Flashlight, Wi-Fi, Bluetooth, Do Not Disturb (DND), and Auto-Rotation.
- **Macro Mode (Restore Ringer Mode)**: Optionally restore your previous Ring / Vibrate / Silent mode immediately after triggering an action using a debounced restore guard.
- **Screen-Off & Lock-Screen Handling**: Voice recordings and system toggles run immediately even with the screen off; App/Shortcut launches optionally wake the screen and queue until device unlock (`ACTION_USER_PRESENT`).
- **OxygenOS 16 & ColorOS 17 Resilient**:
  - Uses `specialUse` Foreground Service at idle/boot and dynamically elevates to `specialUse|microphone` only while recording.
  - Uses Shizuku (ADB UID 2000) to bypass Android 16/17 Background Activity Launch (BAL) restrictions and auto-grant `SYSTEM_ALERT_WINDOW`, DND policy access, and Doze whitelisting.

---

## Architecture & Isolated UI Folder Structure

All UI components, themes, screens, and navigation live in dedicated Gradle modules (**`:ui-design-system`** and **`:ui-interface`**) and only depend on **`:core-model`**. You can redesign screens, swap themes, and push UI updates without touching any Shizuku, service, or audio recording code.

```text
alert-slider/
├── app/                 # Thin Android shell: Manifest, AppContainer DI, MainActivity
├── core-model/          # Pure Kotlin domain models, serialization, and repository/engine contracts
├── core-data/           # DataStore configuration persistence & MediaStore recordings repository
├── core-shizuku/        # Shizuku bridge, AIDL UserService (UID 2000), shortcut dump parser & toggles
├── core-engine/         # AlertSliderService, RingerModeRestorer, AudioRecordingController, ActionDispatcher
├── ui-design-system/    # Material 3 theme, OnePlus-inspired palette, SliderHardwareVisual, shared cards
└── ui-interface/        # Screens (Dashboard, Slot Config, App/Shortcut Picker, Recordings, Setup) & NavHost
```

---

## Tech Stack

- **Language**: Kotlin 2.1.20
- **UI**: Jetpack Compose + Material 3 + Navigation Compose
- **Persistence**: Jetpack DataStore Preferences + `kotlinx.serialization`
- **Privileged Bridge**: [Shizuku API](https://shizuku.rikka.app/) (`dev.rikka.shizuku:api` & `provider` `13.1.5`) + AIDL `UserService`
- **SDK Targets**: `minSdk 31`, `compileSdk 36`, `targetSdk 36`

---

## Build & Test

### Prerequisites
- **JDK 17** (or JDK 21)
- **Android SDK Platform 36** & **Build-Tools 35.0.0 / 36.0.0**
- `local.properties` pointing to your Android SDK (e.g. `sdk.dir=/opt/homebrew/share/android-commandlinetools`)

### Commands
```bash
# Run unit tests
./gradlew :core-model:test testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug

# Install onto connected OnePlus Nord 4 5G / Ace 3V
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Device Setup (OxygenOS 16 / ColorOS 17)

1. Install and start **Shizuku** on your phone via **Wireless Debugging**.
2. Open **Alert Slider Macro → Setup** tab:
   - Tap **Authorize** to connect Shizuku.
   - Tap **Auto-Grant Permissions & Doze Whitelist via Shizuku** (grants Mic, Notifications, `SYSTEM_ALERT_WINDOW`, `WRITE_SETTINGS`, DND access, and Doze exemption).
3. In **App Info → Battery usage** (for both Alert Slider Macro and Shizuku), enable **Allow background activity** and **Auto-launch**.
4. In **Developer Options**, enable **Disable ADB authorization timeout** (and **Disable permission monitoring / system optimization** if available on your build) to prevent `com.oplus.athena` from killing Shizuku or background listeners.
5. Open the **Slider** tab, configure **Top / Middle / Bottom**, and toggle the master switch **ON**.
