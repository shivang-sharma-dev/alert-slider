# Development

## Modular Architecture

UI code is **strictly isolated** in `:ui-design-system` and `:ui-interface`—neither module can import Shizuku, `AudioManager`, `MediaRecorder`, or service internals—making UI redesigns safe and independent of the hardware engine.

```mermaid
flowchart TD
    app[":app (Manifest, MainActivity, AppContainer)"]
    ui[":ui-interface (Ring Home, Onboarding, Picker, Recordings, Setup)"]
    ds[":ui-design-system (Dark Theme, Action Ring, Icon Row, Position Switch)"]
    engine[":core-engine (AlertSliderService, SliderPositionTracker, AudioRecorder, Dispatcher)"]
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
├── core-engine/         # AlertSliderService, SliderPositionTracker, AudioRecordingController, ActionDispatcher
├── ui-design-system/    # Dark colours, glowing action ring, icon row, position switch, controls
└── ui-interface/        # Ring home, onboarding, picker, recordings, setup + Roborazzi tests
```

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
