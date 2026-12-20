# HANDOFF.md — Project State & Continuation Guide

**Last Updated:** 2026-12-20  
**Project:** MacroAlerts (`com.alertslider.macro`)  
**Repository:** `https://github.com/shivang-sharma-dev/alert-slider`

---

## 1. Current Git & Release State
- **Active Local Branch:** `staging` (`6d89806`)
- **Remote Branches:** `stable` (default, `c3e973c`), `staging` (`6d89806`) — both synced after PR #4.
- **Latest Release:** [`v0.1.0-beta.1`](https://github.com/shivang-sharma-dev/alert-slider/releases/tag/v0.1.0-beta.1) (`Pre-release`), built from `stable` with signed R8-minified APK (`MacroAlerts-v0.1.0-beta.1.apk`, signed by `~/.android/macroalerts-release.jks`).
- **PR History:**
  - PR #1 (`feat/...` -> `main`/`stable`): Core phase A & Macro Mode ringer restore fixes.
  - PR #2 (`feat/ui-revamp` -> `main`/`stable`): Early iOS monochrome UI revamp (`1f9a47d`).
  - PR #3 (`feat/studio-hardware-ui` -> `staging`, `91a25e3`): Studio Hardware Dark UI, Action-Button Carousel, horizontal titanium rail, 2×3 Studio Action Sheet, Roborazzi offline screenshot suite.
  - PR #4 (`staging` -> `stable`, `c3e973c`): Rebranded to **MacroAlerts** (`0.1.0-beta.1`), added external release signing & `.github/workflows/ci.yml`.
- **CI Workflow:** `.github/workflows/ci.yml` runs UI isolation grep, `:core-model:test`, `testDebugUnitTest`, `:ui-interface:verifyRoborazziDebug`, and `:app:assembleDebug` on pushes/PRs to `staging` and `stable`.

---

## 2. Module & File Map

| Module | Key Files & Purpose |
| :--- | :--- |
| `:app` | `AlertSliderApplication.kt`, `MainActivity.kt` (`SystemBarStyle.dark`), `di/AppContainer.kt`, `AndroidManifest.xml`, `res/values/strings.xml` (`MacroAlerts`), `res/values/themes.xml` (`Theme.Material.NoActionBar`), `proguard-rules.pro` |
| `:core-model` | `SliderModels.kt` (`SliderPosition`, `SliderAction`, `SlotConfig`, `SliderConfiguration`, `AudioRecordingItem`, `DiagnosticStatus`, `RecordingState`, `EngineLiveState`), `Contracts.kt` (all repository/engine/diagnostics interfaces), `SliderConfigSerializationTest.kt` |
| `:core-data` | `DataStoreSliderConfigRepository.kt`, `MediaStoreRecordingsRepository.kt` |
| `:core-shizuku` | `ShizukuBridge.kt`, `ShizukuUserService.kt` (UID 2000 AIDL service for `ILauncherApps.startShortcut`, `am start`, `dumpsys shortcut`, privileged shell commands), `IShizukuUserService.aidl`, `ShortcutDumpParser.kt` & unit tests |
| `:core-engine` | `AlertSliderService.kt` (persistent `ForegroundService`, observes `Settings.Global.alert_slider_mode` + `RINGER_MODE_CHANGED` fallback), `RingerModeRestorer.kt` (Macro Mode restore + debounce/dedupe + unit tests), `ActionDispatcher.kt` (Voice Rec, System Toggles, App/Shortcut/DeepLink + wake/deferred unlock), `AudioRecordingController.kt`, `AndroidDiagnosticsProvider.kt`, `AndroidEngineController.kt`, `BootCompletedReceiver.kt` |
| `:ui-design-system` | `Theme.kt` (`DarkStudioColors`, `StudioTheme`, `AlertSliderTheme` locked dark), `components/SliderHardwareVisual.kt` (`HorizontalHardwareRail`), `components/FloatingPillNavBar.kt` (frosted `haze` pill bar), `components/CommonComponents.kt` (`StudioSpotlightHeroIcon`, `StudioStatusPill`, `StudioChoiceChip`, `StudioSwitch`, `RecordingActiveBanner`) |
| `:ui-interface` | `contract/AlertSliderUiDependencies.kt`, `navigation/AlertSliderNavHost.kt`, `screens/home/HomeDashboardScreen.kt` (Action-Button `HorizontalPager` carousel), `screens/slot/SlotConfigBottomSheet.kt` (2×3 Studio Icon-Badge grid), `screens/recordings/RecordingsScreen.kt`, `screens/setup/ShizukuSetupScreen.kt`, `screens/picker/AppShortcutPickerScreen.kt`, `src/test/.../AlertSliderScreensScreenshotTest.kt` (Roborazzi goldens in `src/test/screenshots/`) |

---

## 3. Verification Status & Hardware Testing Progress

### Verified Automated Checks (Local)
- UI Isolation Check (`grep` on `ui-design-system` and `ui-interface`): **Clean (0 violations)**
- Unit Tests & Build: `:core-model:test`, `testDebugUnitTest`, `:ui-interface:verifyRoborazziDebug`, `:app:assembleRelease`, `:app:assembleDebug` → **PASS** (`v0.1.0-beta.1`).

### On-Device Verification Checklist (OnePlus Nord 4 5G `CPH2661`, OxygenOS 16)
Functionality testing was paused midway through the 7-part beta plan to finish the UI revamp and GitHub Release setup:

- [x] **#1 Permissions & Shizuku Auto-Grant (`ShizukuSetupScreen`):** Verified working on device (UID 2000 permission, Mic/Notifications, Overlay WIU exemption, DND Policy, Write Settings, Doze whitelist).
- [x] **#2 Position Sync & Macro Mode (`RingerModeRestorer` + `AlertSliderService`):** Verified working via `Settings.Global.alert_slider_mode` ContentObserver without ringer feedback loops.
- [x] **#3 System Toggles (`ActionDispatcher.handleSystemToggle`):** `Flashlight`, `DND`, `Wi-Fi`, `Bluetooth`, and `Auto-Rotation` all toggle cleanly on entering the assigned slider slot.
- [ ] **#4 Voice Recording & Recordings Tab (NEXT UP):** Re-verify **Hold in Position** (slide in -> record -> slide out -> save), **Toggle** mode, elapsed timer notification + Stop action, and in-app playback/share/delete in `RecordingsScreen` on the new `MacroAlerts` build (`v0.1.0-beta.1`).
- [ ] **#5 App Launch & Deep Link (`LaunchApp` / `LaunchDeepLink`):** Verify launches with **screen ON** and **screen OFF** (both immediate wake if `wakeScreenForLaunch = true` and deferred launch on `ACTION_USER_PRESENT` unlock).
- [ ] **#6 App Shortcuts via Shizuku (`LaunchShortcut` + `AppShortcutPickerScreen`):** Verify shortcut list parsing (`dumpsys shortcut` via `ShortcutDumpParser`) and direct execution (`ILauncherApps.startShortcut` / fallback) across real apps (e.g., WhatsApp, Camera, Spotify).
- [ ] **#7 Studio UI Hardware Feel & Beta Release (`v0.1.0-beta.2` or `v1.0.0`):** Validate `HorizontalHardwareRail` drag/tap feel, `HorizontalPager` swipes, APK install via GitHub Release `v0.1.0-beta.1`, then cut next release.

---

## 4. Important Setup & Operational Gotchas
1. **Signing Update Note for Phone:** `v0.1.0-beta.1` is the first build signed with `~/.android/macroalerts-release.jks`. Any older debug-signed APK on the phone must be uninstalled once before installing `v0.1.0-beta.1`; all future signed releases update in-place cleanly.
2. **Screenshots Stash in Repo:** Notice `ui-interface/src/test/screenshots/` currently contains `*_dark.png` (actively verified by Roborazzi) alongside leftover `*_light.png` files from before the Dark-only lock; cleanup of unused `*_light.png` can be done on the next cleanup branch if desired.
3. **ADB / Wireless Debugging:** User uses either USB-C ADB (`adb install -r ...`), wireless ADB (dynamic port), **Blip** for transferring `.apk` files, or direct **GitHub Releases** downloads.
4. **Developer Options on OnePlus:** On OxygenOS 16, remind the user to keep **Disable permission monitoring** enabled and Shizuku running via Wireless Debugging if Shizuku disconnects after reboot.

---

## 5. Ready-to-Use Handoff Prompt for a New AI Assistant
Paste this when starting a fresh session in another assistant:

> Read `AGENTS.md`, `HANDOFF.md`, and `README.md` in `/Users/shivangsharma/Projects/personal/alert-slider`. We are currently on branch `staging` right after releasing `v0.1.0-beta.1` ("MacroAlerts") on `stable`. Let's resume our step-by-step on-device verification checklist starting at **#4 Voice Recording & Recordings Tab**, keeping all UI changes isolated inside `:ui-design-system` / `:ui-interface`, verifying changes with `./gradlew :ui-interface:recordRoborazziDebug`, and following the `feat/* -> staging -> stable` PR & GitHub Release workflow.
