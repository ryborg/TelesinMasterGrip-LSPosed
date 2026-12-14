# Telesin Master Grip Bridge

An Xposed module that bridges the **Telesin Master Grip** into a universal hardware input controller on Android—without requiring the ReefColor companion app or floating touch-simulation overlays.

![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white) ![Xposed API 93+](https://img.shields.io/badge/Xposed-API_93%2B-ff69b4?style=for-the-badge) ![License GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge)

## Requirements

- Rooted Android 8.0+ device
- An Xposed framework manager such as **LSPosed**
- **Key Mapper** (or any input remapper that listens to hardware `KeyEvent`s)

## Installation

1. Pair your **Telesin Master Grip** in Android's Bluetooth settings.
2. Grab the latest `TelesinBridge-v1.0.apk` from [GitHub Releases](https://github.com/ryborg/TelesinMasterGrip-LSPosed/releases) and install it.
3. Enable **Telesin Master Grip Bridge** in **LSPosed Manager** and scope it to **System Framework (`android`)**.
4. Perform a **Soft Reboot** from LSPosed Manager.
5. Open **Key Mapper**, enable its Accessibility Service, tap **Record Trigger**, and press each button or turn the dial on the grip to map your camera shortcuts.

## How It Works

Out of the box, the Telesin Master Grip pairs as a basic Bluetooth HID pointer designed to tap fixed screen coordinates. When connected to the ReefColor app, it switches into a proprietary BLE GATT mode (`0000fff0`) that emits binary packets (`55 [CMD] [DATA1] [DATA2] CC`) for every hardware control.

The module hooks `com.android.server.SystemServer` inside `system_server` to:

1. Automatically connect to the paired **Telesin Master Grip** over BLE GATT when it powers on.
2. Enable notifications on `0000fff1` and maintain the `300 ms` `AA 2B 00 00 CC` keep-alive heartbeat on `0000fff2`.
3. Inject native hardware `KeyEvent`s (`KeyCharacterMap.BUILT_IN_KEYBOARD`, `deviceId = 0`) with Linux scan codes into `InputManagerService`.

## Keycode Mapping

| Grip Control | BLE Command (`55 [CMD]...CC`) | Android Keycode | Linux Scan Code | Behavior |
| :--- | :--- | :--- | :--- | :--- |
| **Dial Clockwise** | `0x00` | `131` (`KEYCODE_F1`) | `59` | Tap per tick |
| **Dial Counter-Clockwise** | `0x01` | `132` (`KEYCODE_F2`) | `60` | Tap per tick |
| **Shutter Half-Press** | `0x2E` / `0x2F` (Down), `0x21` (Up) | `133` (`KEYCODE_F3`) | `61` | Hold & Release |
| **Shutter Full-Press** | `0x04` (Down), `0x03` (Up) | `134` (`KEYCODE_F4`) | `62` | Hold & Release |
| **Single-Shot Trigger** | `0x02` | `135` (`KEYCODE_F5`) | `63` | Tap |
| **Zoom In** | `0x10`/`0x13` (Step), `0x14`/`0x1A` (Hold) | `136` (`KEYCODE_F6`) | `64` | Tap or Hold until `0x11`/`0x16` |
| **Zoom Out** | `0x15`/`0x18` (Step), `0x19`/`0x1B` (Hold) | `137` (`KEYCODE_F7`) | `65` | Tap or Hold until `0x11`/`0x16` |
| **Camera Switch (Front/Rear)** | `0x20` | `138` (`KEYCODE_F8`) | `66` | Tap |
| **Video Pause / Resume** | `0x29` | `139` (`KEYCODE_F9`) | `67` | Tap |
| **Video Screenshot** | `0x2A` | `140` (`KEYCODE_F10`) | `68` | Tap |
| **Mode / System Button** | `0x05`–`0x08` | `141` (`KEYCODE_F11`) | `87` | Tap |
| **Fill-Light / Flash Controls** | `0x22`–`0x27`, `0x41` | `142` (`KEYCODE_F12`) | `88` | Tap |

## Building from Source

```bash
git clone https://github.com/ryborg/TelesinMasterGrip-LSPosed.git
cd TelesinMasterGrip-LSPosed
./scripts/build-apk.sh
```

## License

This project is licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE) for details.
