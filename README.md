<h1 align="center">
  <img src="docs/app-icon.png" alt="MacroAlerts app icon" width="128" height="128"><br>
  MacroAlerts
</h1>

<p align="center">
  Give each position of your OnePlus or Oppo Alert Slider its own action. No root needed.
</p>

<p align="center">
  <a href="#install"><strong>Install</strong></a> ·
  <a href="docs/setup.md"><strong>Setup</strong></a> ·
  <a href="docs/setup.md#supported-devices"><strong>Devices</strong></a>
</p>

<p align="center">
  <a href="https://github.com/shivang-sharma-dev/macro-alerts/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="https://shieldcn.dev/badge/DOWNLOAD-APK.svg?variant=ghost&amp;font=geist-mono&amp;mode=dark&amp;logo=lu:CloudDownload&amp;valueColor=60A5FA" /><img alt="Download the APK" src="https://shieldcn.dev/badge/DOWNLOAD-APK.svg?variant=ghost&amp;font=geist-mono&amp;mode=light&amp;logo=lu:CloudDownload&amp;valueColor=2563EB" /></picture></a>
  <a href="https://github.com/shivang-sharma-dev/macro-alerts/actions/workflows/ci.yml"><picture><source media="(prefers-color-scheme: dark)" srcset="https://shieldcn.dev/github/ci/shivang-sharma-dev/macro-alerts.svg?variant=ghost&amp;font=geist-mono&amp;mode=dark&amp;workflow=ci.yml&amp;branch=staging&amp;label=BUILD&amp;logo=lu:Hammer&amp;valueColor=4ADE80" /><img alt="Build status" src="https://shieldcn.dev/github/ci/shivang-sharma-dev/macro-alerts.svg?variant=ghost&amp;font=geist-mono&amp;mode=light&amp;workflow=ci.yml&amp;branch=staging&amp;label=BUILD&amp;logo=lu:Hammer&amp;valueColor=16A34A" /></picture></a>
  <br>
  <picture><source media="(prefers-color-scheme: dark)" srcset="https://shieldcn.dev/badge/ANDROID-12%2B.svg?variant=ghost&amp;font=geist-mono&amp;mode=dark&amp;logo=android" /><img alt="Android 12 or later" src="https://shieldcn.dev/badge/ANDROID-12%2B.svg?variant=ghost&amp;font=geist-mono&amp;mode=light&amp;logo=android" /></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="https://shieldcn.dev/badge/KOTLIN-2.1.svg?variant=ghost&amp;font=geist-mono&amp;mode=dark&amp;logo=kotlin&amp;valueColor=A78BFA" /><img alt="Kotlin 2.1" src="https://shieldcn.dev/badge/KOTLIN-2.1.svg?variant=ghost&amp;font=geist-mono&amp;mode=light&amp;logo=kotlin&amp;valueColor=7C3AED" /></picture>
</p>

<p align="center">
  <img src="ui-interface/src/test/screenshots/onboarding_1_welcome.png" alt="Welcome screen of the first-launch guide" width="32%">
  <img src="ui-interface/src/test/screenshots/home_voice.png" alt="Main screen with Voice Recording set for the Top position" width="32%">
  <img src="ui-interface/src/test/screenshots/settings.png" alt="Settings screen with the Normal Alert Slider switch, Shizuku status and permissions" width="32%">
</p>

Record a voice note, open an app or shortcut, or switch the torch, Wi-Fi, Bluetooth, Do Not
Disturb or auto-rotate. One switch turns the normal Ring, Vibrate and Silent behaviour back on.

Built with Kotlin and Jetpack Compose. No root, no telemetry, no internet permission.

## Install

On a OnePlus or Oppo phone with an Alert Slider and Android 12 or newer:

1. Install and start [Shizuku](https://shizuku.rikka.app/). Turning off Ring, Vibrate and Silent needs it, and so do Wi-Fi, Bluetooth and app shortcuts.
2. Download the APK from [Releases](https://github.com/shivang-sharma-dev/macro-alerts/releases) and install it.
3. Open MacroAlerts and follow the guide.

**Actions stop working in the background?** [See the setup tips](docs/setup.md)

## Known issues

- The app shortcut list can be empty on OxygenOS 16. Opening whole apps isn't affected.

## Permissions

MacroAlerts has no internet permission and no tracking.

| Permission | Why it's needed |
| :--- | :--- |
| Microphone | Record voice notes. They are saved on your phone. |
| Notifications | Show the recording timer and that MacroAlerts is running |
| Display over other apps | Start recording while the app is closed |
| Do Not Disturb access | Switch Do Not Disturb on and off |
| Modify system settings | Switch auto-rotate without Shizuku |
| Bluetooth (Nearby devices) | Check whether Bluetooth is on |
| See installed apps | Let you pick an app or shortcut to open |
| Unrestricted battery | Stop the system closing the app |

With Shizuku, the app can also stop the slider changing the ringer, switch Wi-Fi and Bluetooth, open app shortcuts and grant these permissions for you.

## Support

MacroAlerts is in beta and has only been tested on the OnePlus Nord 4.
[Report a bug or suggest a feature](https://github.com/shivang-sharma-dev/macro-alerts/issues/new/choose).

## License

Copyright (C) 2026 Shivang Sharma. Licensed under the [GNU General Public License v3.0](LICENSE).
