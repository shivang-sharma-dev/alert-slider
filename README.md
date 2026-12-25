<div align="center">

<img src="docs/app-icon.png" alt="MacroAlerts Icon" width="112" />

# MacroAlerts

**Turn your OnePlus / Oppo 3-position Alert Slider into a hardware macro trigger — without root.**

[![Platform](https://img.shields.io/badge/Android-12%20--%2017%20(API%2031%2B)-30D158?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.20-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Dark%20UI-0A0A0C?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Shizuku](https://img.shields.io/badge/Shizuku-13.1.5%20(No%20Root)-2E8BFF?style=flat-square)](https://shizuku.rikka.app/)

[Releases](https://github.com/shivang-sharma-dev/macro-alerts/releases) • [Screenshots](#screenshots) • [Features](#features) • [Supported Devices](#supported-devices) • [Setup Guide](#device-setup-oxygenos-16--coloros-17) • [Architecture](#modular-architecture) • [Build](#build--test)

</div>

---

## Screenshots

<table align="center">
  <tr>
    <td align="center"><img src="ui-interface/src/test/screenshots/onboarding_1_welcome.png" alt="Welcome screen of the first-launch guide with a multicolour ring" width="240" /><br /><sub><b>First-launch guide</b></sub></td>
    <td align="center"><img src="ui-interface/src/test/screenshots/home_voice.png" alt="Main screen with a red ring and Voice Recording set for the Top position" width="240" /><br /><sub><b>Pick an action for each position</b></sub></td>
    <td align="center"><img src="ui-interface/src/test/screenshots/setup.png" alt="Setup screen with the on switch, Shizuku status and permissions" width="240" /><br /><sub><b>Setup and permissions</b></sub></td>
  </tr>
</table>

---

## Why MacroAlerts?

The physical 3-position **Alert Slider** (`Top` / `Middle` / `Bottom`) is one of the best hardware controls on OnePlus and Oppo phones—yet stock software locks it strictly to Silent, Vibrate, and Ring.

**MacroAlerts** unlocks all three positions for instant real-world actions—even when the screen is off—while letting **Macro Mode** restore your previous ringer mode automatically so you never miss calls by accident.

---

## Features

| Category | What It Does | Highlights |
| :--- | :--- | :--- |
| **Voice Recording** | Capture instant AAC `.m4a` voice notes | **Hold in Position** (slide away to stop & save) or **Toggle** mode + live notification timer & Apple Voice Memos-style player |
| **App & Shortcut Launch** | Open any app or direct app shortcut | Powered by **Shizuku** (`ILauncherApps` + `dumpsys shortcut`)—no launcher replacement needed, bypasses Android 16/17 BAL restrictions |
| **System Toggles** | Flip system hardware states in one flick | **Flashlight**, **Wi-Fi**, **Bluetooth**, **Do Not Disturb (DND)**, and **Auto-Rotation** |
| **Macro Mode** | Keep your normal Ring/Vibrate/Silent profile | Observes `Settings.Global.alert_slider_mode` (`1`/`2`/`3`) on OxygenOS 16 with a `90ms` restore guard + debounced `RINGER_MODE_CHANGED` fallback |
| **Screen-Off Aware** | Works reliably from your pocket | Recordings & Toggles fire immediately while locked; App/Shortcut launches wake the screen or queue until unlock (`ACTION_USER_PRESENT`) |
| **Snap Key style UI** | One glowing ring per slider position | Swipe the icon row to preview an action, tap **Set** to save it. The screen follows the physical slider, and a short first-launch guide covers Shizuku and permissions |

---

## Supported Devices

Works on **OnePlus** and **Oppo** phones running **Android 12+ (`minSdk 31`)** with a physical 3-position Alert Slider:

| Brand | Supported Series & Models | Notes |
| :--- | :--- | :--- |
| **OnePlus (Numbered)** | **13, 13R**, **12, 12R**, **11, 11R**, **10 Pro**, **9 / 9 Pro / 9R / 9RT**, **8 / 8 Pro / 8T**, **7 / 7 Pro / 7T / 7T Pro** *(Android 12+)* | 10R & 10T omit the slider; 13T switched to the push-button Plus Key |
| **OnePlus (Nord)** | **Nord 4** *(primary test device)*, **Nord 3**, **Nord 2 / 2T**, **Nord** | Nord CE models have no slider; Nord 5 uses the Plus Key |
| **OnePlus (Ace CN)** | **Ace 3 / 3 Pro / 3V**, **Ace 2 / 2 Pro / 2V** | Ace (1), Ace Pro, and Ace 5 series omit the 3-way slider |
| **OnePlus (Foldable)** | **OnePlus Open** | Full 3-position slider support |
| **Oppo** | **Find N5**, **Find N3 / N3 Flip**, **Find X8 / X8 Pro** | Uses ColorOS OPlus ringer/slider framework |

> [!NOTE]
> Verified directly on **OnePlus Nord 4 5G (`CPH2661`, OxygenOS 16 / Android 16)**. If you test on another OnePlus/Oppo model or ColorOS build and notice different `alert_slider_mode` behavior, please open a [GitHub Issue](https://github.com/shivang-sharma-dev/macro-alerts/issues) with your device model and OS version.

---

## Device Setup (OxygenOS 16 & ColorOS 17)

1. Install and start **[Shizuku](https://shizuku.rikka.app/)** via **Wireless Debugging**.
2. Install the app APK and follow the first-launch guide:
   - Allow MacroAlerts in Shizuku, then tap **Allow all** to grant every permission (Microphone, Notifications, `BLUETOOTH_CONNECT`, `SYSTEM_ALERT_WINDOW` WIU exemption, `WRITE_SETTINGS`, DND policy access, and Doze whitelist).
   - Turn MacroAlerts on. The switch and the guide are also in **Setup**.

<details>
<summary><strong>OxygenOS 16 / ColorOS 17 Background Hardening Tips (Recommended)</strong></summary>

OxygenOS 16 and ColorOS 17 use aggressive background process management (`com.oplus.athena`). To keep your slider listener and Shizuku alive indefinitely:
1. Open **App Info → Battery usage** for **both** *MacroAlerts* and *Shizuku*, and enable **Allow background activity** + **Auto-launch**.
2. In **Developer Options**, enable **Disable ADB authorization timeout** (and **Disable permission monitoring** / **Disable system optimization** if present on your build).
3. Lock **MacroAlerts** in Recent Tasks if idle listeners are still reclaimed.

</details>

---

## Modular Architecture

UI code is **strictly isolated** in `:ui-design-system` and `:ui-interface`—neither module can import Shizuku, `AudioManager`, `MediaRecorder`, or service internals—making UI redesigns safe and independent of the hardware engine.

```mermaid
flowchart TD
    app[":app (Manifest, MainActivity, AppContainer)"]
    ui[":ui-interface (Ring Home, Onboarding, Picker, Recordings, Setup)"]
    ds[":ui-design-system (Dark Theme, Action Ring, Icon Row, Position Switch)"]
    engine[":core-engine (AlertSliderService, RingerModeRestorer, AudioRecorder, Dispatcher)"]
    shizuku[":core-shizuku (ShizukuBridge, AIDL UserService UID 2000, ShortcutDumpParser)"]
    data[":core-data (DataStore ConfigRepo, MediaStore RecordingsRepo)"]
    model[":core-model (Pure Kotlin Domain Models & Contracts)"]

    app --> ui & engine & data & shizuku
    ui --> ds & model
    ds --> model
    engine --> model & data & shizuku
    data --> model
    shizuku --> model
```

```text
macro-alerts/
├── app/                 # Thin Android shell: AndroidManifest, AppContainer DI, MainActivity
├── core-model/          # Pure Kotlin domain models, serialization, and repository/engine contracts
├── core-data/           # DataStore configuration persistence & scoped MediaStore recordings repo
├── core-shizuku/        # Shizuku bridge, AIDL UserService (UID 2000), shortcut parser & toggles
├── core-engine/         # AlertSliderService, RingerModeRestorer, AudioRecordingController, ActionDispatcher
├── ui-design-system/    # Dark colours, glowing action ring, icon row, position switch, controls
└── ui-interface/        # Ring home, onboarding, picker, recordings, setup + Roborazzi tests
```

---

## Build & Test

### Prerequisites
- **JDK 17** (or JDK 21)
- **Android SDK Platform 36** & **Build-Tools 35.0.0 / 36.0.0**
- `local.properties` pointing to your Android SDK (e.g. `sdk.dir=/opt/homebrew/share/android-commandlinetools`)

### Commands
```bash
# Run unit tests & offline Roborazzi screenshot checks
./gradlew :core-model:test testDebugUnitTest :ui-interface:verifyRoborazziDebug

# Download latest APK from GitHub Releases, or build locally:
./gradlew :app:assembleRelease   # signed release APK (when signing properties are present)
./gradlew :app:assembleDebug     # debug APK

# Install onto connected device via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Testing & Bug Reports

Testing on a different OnePlus or Oppo model? Please share feedback on [GitHub Issues](https://github.com/shivang-sharma-dev/macro-alerts/issues) with:
- **Device model & OxygenOS / ColorOS / Android version**
- **Shizuku status & version**
- **Steps to reproduce** (and whether the issue occurs with screen ON or screen OFF)
