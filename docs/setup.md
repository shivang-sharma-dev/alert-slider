# Setup and supported devices

## Device Setup (OxygenOS 16 & ColorOS 17)

1. Install and start **Shizuku** (the official app or a fork you prefer) via **Wireless Debugging**.
2. Install the app APK and follow the first-launch guide:
   - Allow MacroAlerts in Shizuku, then tap **Allow all** to grant every permission (Microphone, Notifications, `BLUETOOTH_CONNECT`, `SYSTEM_ALERT_WINDOW` WIU exemption, `WRITE_SETTINGS`, DND policy access, and Doze whitelist).
   - Turn off **Normal Alert Slider** to use your macros. The switch is also in **Settings**.

<details>
<summary><strong>OxygenOS 16 / ColorOS 17 Background Hardening Tips (Recommended)</strong></summary>

OxygenOS 16 and ColorOS 17 use aggressive background process management (`com.oplus.athena`). To keep your slider listener and Shizuku alive indefinitely:
1. Open **App Info → Battery usage** for **both** *MacroAlerts* and *Shizuku*, and enable **Allow background activity** + **Auto-launch**.
2. In **Developer Options**, enable **Disable ADB authorization timeout** (and **Disable permission monitoring** / **Disable system optimization** if present on your build).
3. Lock **MacroAlerts** in Recent Tasks if idle listeners are still reclaimed.

</details>

## Normal Alert Slider or macros

The **Normal Alert Slider** switch in Settings decides what the slider does:

- **On:** it works like any Alert Slider, with Ring, Vibrate and Silent. Macros don't run.
- **Off:** it only runs your macros. The ringer and its Live Alert stay out of the way, and a position with no action does nothing.

While it's off, the phone doesn't say where the slider is, so MacroAlerts works it out from the slider's magnet with the compass sensor. If a reading is unclear, for example because the phone is turning quickly, it does nothing. A full slide from one end to the other sets it right again.

This has only been measured on the **OnePlus Nord 4**. On other phones, macros run but the ringer changes too.

Off needs Shizuku to be running. Without it, your macros still run but the ringer changes too. Start Shizuku again after every restart.

## How the positions work

- **Top** and **Bottom** run their action as soon as you slide there.
- **Middle** waits 1 second first, so sliding past it does nothing.

## Supported Devices

Only the **OnePlus Nord 4** has been tested so far. The other phones below have a 3-position Alert Slider and should work on **Android 12 or newer**, but nobody has confirmed them yet.

| Brand | Series & Models | Notes |
| :--- | :--- | :--- |
| **OnePlus (Numbered)** | **13, 13R**, **12, 12R**, **11, 11R**, **10 Pro**, **9 / 9 Pro / 9R / 9RT**, **8 / 8 Pro / 8T**, **7 / 7 Pro / 7T / 7T Pro** *(Android 12+)* | 10R & 10T omit the slider; 13T switched to the push-button Plus Key |
| **OnePlus (Nord)** | **Nord 4** *(primary test device)*, **Nord 3**, **Nord 2 / 2T**, **Nord** | Nord CE models have no slider; Nord 5 uses the Plus Key |
| **OnePlus (Ace CN)** | **Ace 3 / 3 Pro / 3V**, **Ace 2 / 2 Pro / 2V** | Ace (1), Ace Pro, and Ace 5 series omit the 3-way slider |
| **OnePlus (Foldable)** | **OnePlus Open** | Full 3-position slider support |
| **Oppo** | **Find N5**, **Find N3 / N3 Flip**, **Find X8 / X8 Pro** | Uses ColorOS OPlus ringer/slider framework |

> [!NOTE]
> Tested on the **OnePlus Nord 4 5G (`CPH2661`, OxygenOS 16 / Android 16)**. Tried another phone? [Open an issue](https://github.com/shivang-sharma-dev/macro-alerts/issues/new/choose) and say whether it works.
