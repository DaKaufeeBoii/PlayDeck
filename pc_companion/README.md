# PlayDeck PC — Desktop Receiver & Gamepad Checker

A native Windows desktop app inspired by Remote Gamepad, built for **PlayDeck**.

## Features
- **One-Tap Wi-Fi Auto-Discovery**: Phone scans Wi-Fi (`UDP 27961`) and finds your PC automatically—no manual IP typing.
- **QR Code Pairing Card**: Displays your PC's local IP, port, and QR pairing URI.
- **Live Gamepad Tester & Diagnostics**: Real-time controller visualizer showing every button press, stick X/Y axes, analog trigger percentages, polling rate (`Hz`), and a **Test Phone Rumble** button.
- **System & Driver Health Check**: Checks **ViGEmBus** driver, **`vgamepad`** Python package, Wi-Fi discovery port, and **ADB** status with one-click install/fix buttons.
- **Zero-Driver Keyboard Fallback**: Works immediately via keyboard mapping even before `ViGEmBus` is installed.
- **Wired USB (1ms)**: Supports `adb reverse tcp:8080 tcp:8080` directly from the UI.

## Quick Start
Double-click `PlayDeck_PC.bat` or run:
```bash
python playdeck_pc.py
```
