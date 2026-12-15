# Universal Mobile Controller - PC Companion Server

This high-speed companion receiver translates wireless (Wi-Fi UDP) and wired (USB ADB) signals from your Android phone into native virtual controllers and 6-axis motion telemetry on your PC.

## Features
- **Virtual Xbox 360 / Xbox Series X|S Gamepad**: Works with PC games, Steam, Game Pass, **Cemu (Wii U)**, **Dolphin (GameCube / Wii)**, **Ryujinx (Switch)**, **RMG / Project64 (N64)**, **Snes9x**, and **Azahar / melonDS**.
- **Virtual Sony DualShock 4 Gamepad**: Works with PlayStation games, Remote Play, Steam Input, and emulators.
- **Built-in Cemuhook DSU Motion & Touch Server (`127.0.0.1:26760`)**: Streams 6-axis gyroscope, accelerometer, and center touch screen coordinates natively to **Cemu** (Wii U GamePad gyro & touch), **Dolphin** (Wii MotionPlus), **Switch**, and **3DS** emulators!
- **Ultra-Low Latency**: Polling rates up to 500Hz–1000Hz (1–2ms latency).
- **Bi-Directional Haptics / Force Feedback**: Receives rumble effects from games and sends vibration pulses back to your phone over both Wi-Fi UDP and Wired USB.

---

## Quick Start (Windows)

### 1. Prerequisites
Install the [ViGEmBus driver](https://github.com/nefarius/ViGEmBus/releases) (if not already installed).

### 2. Install Requirements
```bash
pip install -r requirements.txt
```

### 3. Run the Companion Server
**For Xbox / XInput + DSU Motion mode (default, ideal for Cemu, Dolphin & PC games):**
```bash
python companion_server.py --mode xbox
```

**For PlayStation DualShock 4 + DSU Motion mode:**
```bash
python companion_server.py --mode ps
```

**Optional flags:**
- `--nintendo-positional`: Map Nintendo diamond buttons by physical position rather than button labels.
- `--dsu-port 26760`: Override the Cemuhook DSU motion server port (`--no-dsu` to disable).

---

## Wii U (Cemu) & Dolphin Motion Setup
1. Start `python companion_server.py --mode xbox` (it automatically starts the DSU server on `127.0.0.1:26760`).
2. In **Cemu** -> `Options` -> `Input settings`:
   - Select **Wii U GamePad** -> API: **XInput** (or **SDLController**) for buttons/sticks.
   - Open `Options` -> `GamePad motion source` -> **DSU1** (`127.0.0.1:26760`) to enable 6-axis gyro aiming & shrines!
3. In **Dolphin** -> `Controllers` -> `Alternate Input Sources` -> Check **Enable DSU Client** (`127.0.0.1:26760`) for Wii MotionPlus / IR aiming!

---

## High-Performance Wired USB Mode
1. Connect your phone via USB cable and ensure USB Debugging is enabled.
2. In your terminal, run:
```bash
adb reverse tcp:8080 tcp:8080
```
3. In the Android app, tap **USB Wired Mode** -> **Connect**.
