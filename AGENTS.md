# AGENTS.md — Instructions for AI Coding Assistants

This file defines mandatory conventions, architecture boundaries, build commands, and workflows for **MacroAlerts** (`com.alertslider.macro`).

---

## 1. Project Overview
- **App Name:** MacroAlerts (formerly *Alert Slider Macro*; `applicationId` remains `com.alertslider.macro`)
- **Purpose:** Rebinds the physical 3-position **Alert Slider** (`Top` / `Middle` / `Bottom`) on OnePlus and Oppo phones running **OxygenOS 16 / ColorOS 17 (Android 12–17, `minSdk 31`, `targetSdk 36`)** to hardware macros without root, powered by **Shizuku** (UID 2000).
- **Primary Test Device:** OnePlus Nord 4 5G (`CPH2661`, OxygenOS 16 / Android 16).

---

## 2. Hard Architecture Boundaries (Do Not Break)
- **Strict UI Isolation:** `:ui-design-system` and `:ui-interface` MUST **never** import anything from `:core-engine`, `:core-shizuku`, or `:core-data`.
  - All UI dependencies cross through interfaces in `:core-model` (`Contracts.kt`) and `:ui-interface`'s `AlertSliderUiDependencies` / `PlatformUiActions`.
  - CI enforces this with:
    ```bash
    grep -rn "macro\.\(engine\|shizuku\|data\)" ui-design-system ui-interface
    ```
    (must return zero matches).
- **UI style (Snap Key, always dark):**
  - The look follows the OxygenOS "Snap Key" settings screen: near-black background, one glowing pill ring, a swipeable icon row and a glass Set button. Colours live in `MacroColors` (`ui-design-system/.../Theme.kt`); each action's icon and ring colours live in `ActionItem`.
  - The app is dark only. Keep `SystemBarStyle.dark(...)` in `app/.../MainActivity.kt` and `Theme.Material.NoActionBar` with black `windowBackground` in `app/src/main/res/values/themes.xml`.
  - Main screen (`HomeScreen.kt`): swiping only previews; nothing is saved until Set. Unsaved changes live in `SlotEditorState` and are dropped when the position changes. There is no bottom tab bar.
- **Saved settings:** read and write slots only through `SliderConfigCodec` (`:core-model`). It decodes each slot on its own, so removing or renaming a `SliderAction` resets only the slots that used it.

---

## 3. Git Branching & Release Workflow
- **`stable`:** Default release branch on GitHub (`origin/HEAD -> origin/stable`). Never push half-tested work directly here.
- **`staging`:** Active integration branch.
  1. Always create new feature/fix branches (`feat/...`, `fix/...`) **from `staging`**.
  2. Open a Pull Request into **`staging`**, verify CI / tests / Roborazzi, merge, and delete the feature branch.
  3. When ready for a release, open a PR **`staging -> stable`**, merge, tag `vX.Y.Z` (or `vX.Y.Z-beta.N`), and attach the signed release APK to **GitHub Releases**.

---

## 4. Environment & Build Commands

On the owner's Apple Silicon Mac:
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
```

> **Note for sandboxed agents:** Gradle daemon/native platform libs, `git` lock creation, `adb`, and `gh` require unsandboxed execution on this Mac.

```bash
# 1. Verify UI isolation + unit tests + offline screenshots + release & debug builds
./gradlew :core-model:test testDebugUnitTest :ui-interface:verifyRoborazziDebug :app:assembleRelease :app:assembleDebug

# 2. Whenever UI screens or components change, regenerate the offline screenshots:
./gradlew :ui-interface:recordRoborazziDebug
```

### Release Signing (Never Commit Secrets)
- Release signing config in `app/build.gradle.kts` reads from environment variables (`RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`) or `${user.home}/.android/macroalerts-signing.properties`.
- **NEVER** commit `.jks`, `.keystore`, or `*signing*.properties` files into git.
- If a signing file is not present (e.g., on GitHub Actions PR CI), `app/build.gradle.kts` skips `signingConfig` on `release` so `:app:assembleDebug` and verification tasks still pass cleanly.

---

## 5. Offline Screenshot Testing (Roborazzi)
- Configured in `ui-interface/build.gradle.kts` (`roborazzi 1.56.0` + `robolectric 4.18.1`, Kotlin `2.1.20` compatible — do **not** bump Roborazzi to `1.64+` without bumping Kotlin first because newer Roborazzi artifacts emit Kotlin `2.3.0` metadata).
- Test suite: `ui-interface/src/test/kotlin/com/alertslider/macro/ui/AlertSliderScreensScreenshotTest.kt`.
- Includes `home_staysDarkOnLightSystem` (`PHONE_SYSTEM_LIGHT` qualifier verified against `home_voice.png`) to guarantee Light system settings never leak Light Mode into the app.
- **After any UI edit:** run `:ui-interface:recordRoborazziDebug` and visually inspect every regenerated PNG under `ui-interface/src/test/screenshots/` before committing.
