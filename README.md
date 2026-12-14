# Telesin Master Grip — LSPosed BLE-to-KeyEvent Bridge

An LSPosed module that intercepts the Telesin Master Grip's proprietary BLE GATT notifications (`0000fff1`) inside `system_server`, maintains the `300 ms` `0x2B` keep-alive heartbeat (`0000fff2`), and translates every hardware button, dial tick, and zoom lever action into native Android `F1`–`F12` hardware key events (`BUILT_IN_KEYBOARD`).

This completely eliminates the need for the ReefColor companion app or floating touch-simulation overlays, allowing apps like **Key Mapper** to bind every physical control to Samsung Camera, Blackmagic Camera, or any system action.

## Keycode Mapping

| Grip Control | Raw BLE Packet (`55 [CMD]...CC`) | Injected Android Key | Behavior |
| :--- | :--- | :--- | :--- |
| **Dial Clockwise** | `0x00` | `F1` | Tap per tick |
| **Dial Counter-Clockwise** | `0x01` | `F2` | Tap per tick |
| **Shutter Half-Press** | `0x2E` / `0x2F` (Down), `0x21` (Up) | `F3` | Hold-capable |
| **Shutter Full-Press** | `0x04` (Down), `0x03` (Up) | `F4` | Hold-capable |
| **Single-Shot Trigger** | `0x02` | `F5` | Tap |
| **Zoom In** | `0x10`/`0x13` (Tap), `0x14`/`0x1A` (Hold) | `F6` | Tap or Hold until `0x11`/`0x16` |
| **Zoom Out** | `0x15`/`0x18` (Tap), `0x19`/`0x1B` (Hold) | `F7` | Tap or Hold until `0x11`/`0x16` |
| **Front/Rear Camera Switch** | `0x20` | `F8` | Tap |
| **Video Pause / Resume** | `0x29` | `F9` | Tap |
| **Video Screenshot** | `0x2A` | `F10` | Tap |
| **Mode / System Button** | `0x05`–`0x08` | `F11` | Tap |
| **Light / Flash Controls** | `0x22`–`0x27`, `0x41` | `F12` | Tap |

## Installation & Setup

1. Pair your **Telesin Master Grip** via standard Android Bluetooth settings.
2. Install `TelesinBridge.apk` (from `release/` or compiled via `./build.sh`).
3. Open **LSPosed Manager** → **Modules** → enable **Telesin Bridge** with **System Framework (`android`)** checked.
4. Perform a **Soft Reboot** in LSPosed Manager.
5. Open **Key Mapper** (with its Accessibility Service enabled), record triggers using the grip's buttons/dial, and map them to your camera controls.

## Building on Android (Termux)

```bash
./build.sh
```
