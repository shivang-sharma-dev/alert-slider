# HANDOFF.md — Project State & Continuation Guide

**Last Updated:** 2026-12-25  
**Project:** MacroAlerts (`com.alertslider.macro`)  
**Repository:** `https://github.com/shivang-sharma-dev/macro-alerts`

---

## 1. Current Git & Release State
- **Active Branch:** `feat/snap-key-ui` (from `staging`): full UI revamp in the OxygenOS Snap Key style, onboarding, Deep Link and Test removed. Needs an on-phone check, then a PR into `staging`.
- **Remote Branches:** `stable` (default, `c3e973c`), `staging` (`6d89806`) — both synced after PR #4.
- **Latest Release:** [`v0.1.0-beta.1`](https://github.com/shivang-sharma-dev/macro-alerts/releases/tag/v0.1.0-beta.1) (`Pre-release`), built from `stable` with signed R8-minified APK (`MacroAlerts-v0.1.0-beta.1.apk`, signed by `~/.android/macroalerts-release.jks`).
- **PR History:**
  - PR #1 (`feat/...` -> `main`/`stable`): Core phase A & Macro Mode ringer restore fixes.
  - PR #2 (`feat/ui-revamp` -> `main`/`stable`): Early iOS monochrome UI revamp (`1f9a47d`).
  - PR #3 (`feat/studio-hardware-ui` -> `staging`, `91a25e3`): Studio Hardware Dark UI, Action-Button Carousel, horizontal titanium rail, 2×3 Studio Action Sheet, Roborazzi offline screenshot suite.
  - PR #4 (`staging` -> `stable`, `c3e973c`): Rebranded to **MacroAlerts** (`0.1.0-beta.1`), added external release signing & `.github/workflows/ci.yml`.
- **CI Workflow:** `.github/workflows/ci.yml` runs two parallel jobs, "Unit tests and build" (with the UI isolation grep) and "UI tests and screenshots" (uploads the image differences when it fails), on pushes/PRs to `staging` and `stable`.

---

## 2. Module & File Map

| Module | Key Files & Purpose |
| :--- | :--- |
| `:app` | `AlertSliderApplication.kt`, `MainActivity.kt` (`SystemBarStyle.dark`), `di/AppContainer.kt`, `AndroidManifest.xml`, `res/values/strings.xml` (`MacroAlerts`), `res/values/themes.xml` (`Theme.Material.NoActionBar`), `proguard-rules.pro` |
| `:core-model` | `SliderModels.kt` (`SliderPosition`, `SliderAction`, `SlotConfig`, `SliderConfiguration`, `AudioRecordingItem`, `DiagnosticStatus`, `RecordingState`, `EngineLiveState`), `Contracts.kt` (all repository/engine/diagnostics interfaces), `SliderConfigCodec.kt`, `SliderConfigCodecTest.kt` |
| `:core-data` | `DataStoreSliderConfigRepository.kt`, `MediaStoreRecordingsRepository.kt` |
| `:core-shizuku` | `ShizukuBridge.kt`, `ShizukuUserService.kt` (UID 2000 AIDL service for `ILauncherApps.startShortcut`, `dumpsys shortcut`, privileged shell commands), `IShizukuUserService.aidl`, `ShortcutDumpParser.kt` & unit tests |
| `:core-engine` | `AlertSliderService.kt` (persistent `ForegroundService`, observes `Settings.Global.alert_slider_mode` + `RINGER_MODE_CHANGED` fallback), `SliderPositionTracker.kt` (slider readings to position changes + unit tests), `ActionDispatcher.kt` (Voice Rec, System Toggles, App/Shortcut + wake/deferred unlock), `AudioRecordingController.kt`, `AndroidDiagnosticsProvider.kt`, `AndroidEngineController.kt`, `BootCompletedReceiver.kt` |
| `:ui-design-system` | `Theme.kt` (`MacroColors`, `AlertSliderTheme`, `MacroBackground`), `components/ActionRing.kt` (glowing ring), `ActionItem.kt` (icon, title and ring colours per action), `ActionIconRow.kt`, `PositionSwitch.kt`, `Controls.kt` (glass button, round buttons, cards, notice bar, switches), `AppIcon.kt` |
| `:ui-interface` | `contract/AlertSliderUiDependencies.kt`, `navigation/AlertSliderNavHost.kt`, `screens/home/` (`HomeScreen.kt`, `SlotEditorState.kt`), `screens/onboarding/OnboardingScreen.kt`, `screens/setup/` (`SetupScreen.kt`, `PermissionList.kt`), `screens/picker/AppShortcutPickerScreen.kt`, `screens/recordings/RecordingsScreen.kt`, Roborazzi tests with goldens in `src/test/screenshots/` |

---

## 3. Verification Status & Hardware Testing Progress

### Verified Automated Checks (Local)
- UI Isolation Check (`grep` on `ui-design-system` and `ui-interface`): **Clean (0 violations)**
- Unit Tests & Build: `:core-model:test`, `testDebugUnitTest`, `:ui-interface:verifyRoborazziDebug`, `:app:assembleRelease`, `:app:assembleDebug` → **PASS** (`v0.1.0-beta.1`).

### On-Device Verification Checklist (OnePlus Nord 4 5G `CPH2661`, OxygenOS 16)
Functionality testing was paused midway through the 7-part beta plan to finish the UI revamp and GitHub Release setup:

- [x] **#1 Permissions & Shizuku Auto-Grant (`ShizukuSetupScreen`):** Verified working on device (UID 2000 permission, Mic/Notifications, Overlay WIU exemption, DND Policy, Write Settings, Doze whitelist).
- [x] **#2 Position Sync (`SliderPositionTracker` + `AlertSliderService`):** Verified working via `Settings.Global.alert_slider_mode` ContentObserver. Macro Mode (ringer restore) has since been removed.
- [x] **#3 System Toggles (`ActionDispatcher.handleSystemToggle`):** `Flashlight`, `DND`, `Wi-Fi`, `Bluetooth`, and `Auto-Rotation` all toggle cleanly on entering the assigned slider slot.
- [x] **#4 Voice Recording & Recordings Tab:** Verified by Shiva on the old UI; recheck on the new one: **Hold in Position** (slide in -> record -> slide out -> save), **Toggle** mode, elapsed timer notification + Stop action, and in-app playback/share/delete in `RecordingsScreen` on the new `MacroAlerts` build (`v0.1.0-beta.1`).
- [ ] **#5 App Launch (`LaunchApp`):** Verify launches with **screen ON** and **screen OFF** (both immediate wake if `wakeScreenForLaunch = true` and deferred launch on `ACTION_USER_PRESENT` unlock).
- [ ] **#6 App Shortcuts via Shizuku (`LaunchShortcut` + `AppShortcutPickerScreen`):** Verify shortcut list parsing (`dumpsys shortcut` via `ShortcutDumpParser`) and direct execution (`ILauncherApps.startShortcut` / fallback) across real apps (e.g., WhatsApp, Camera, Spotify).
- [ ] **#7 Snap Key UI on the phone:** Validate ring animation smoothness, icon row and ring swipes, slider sync, Set / In use, onboarding, and updating over the beta, then cut the next release.

---

## 4. Important Setup & Operational Gotchas
1. **Signing Update Note for Phone:** `v0.1.0-beta.1` is the first build signed with `~/.android/macroalerts-release.jks`. Any older debug-signed APK on the phone must be uninstalled once before installing `v0.1.0-beta.1`; all future signed releases update in-place cleanly.
2. **Known issue:** app shortcut lists can be empty on OxygenOS 16, because it writes "Not disabled" in the disabled-reason field that `ShortcutDumpParser` reads. This is tracked as separate work.
3. **ADB / Wireless Debugging:** User uses either USB-C ADB (`adb install -r ...`), wireless ADB (dynamic port), **Blip** for transferring `.apk` files, or direct **GitHub Releases** downloads.
4. **Developer Options on OnePlus:** On OxygenOS 16, remind the user to keep **Disable permission monitoring** enabled and Shizuku running via Wireless Debugging if Shizuku disconnects after reboot.

---

## 5. Ready-to-Use Handoff Prompt for a New AI Assistant
Paste this when starting a fresh session in another assistant:

> Read `AGENTS.md`, `HANDOFF.md`, and `README.md` in `/Users/shivangsharma/Projects/personal/alert-slider`. The Snap Key style revamp is on `feat/snap-key-ui`. Continue with the on-phone check (#7), then the open checklist items, keeping UI changes inside `:ui-design-system` / `:ui-interface`, verifying with `./gradlew :ui-interface:recordRoborazziDebug`, and following the `feat/* -> staging -> stable` PR and GitHub Release workflow.
