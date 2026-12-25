# Setup and supported devices

## Device Setup (OxygenOS 16 & ColorOS 17)

1. Install and start **Shizuku** (the official app or a fork you prefer) via **Wireless Debugging**.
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

## How the positions work

- **Top** and **Bottom** run their action as soon as you slide there.
- **Middle** waits 2 seconds first, so sliding past it does nothing.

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
