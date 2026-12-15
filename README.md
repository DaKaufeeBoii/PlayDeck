# Universal Mobile Game Controller (PlayDeck)

Turn any Android smartphone into a console-grade, low-latency game controller with an immersive **Console Hub Launcher** and authentic per-console hardware layouts for **Wii U**, **Nintendo Switch 2 / Pro**, **GameCube**, **Wii Remote + Nunchuk**, **Nintendo 64**, **Nintendo 3DS / DS**, **Super Nintendo (SNES)**, **Xbox Series X|S**, **PlayStation DualSense**, and **Universal Pro Pad**.

---

## Highlights & Features

- **Immersive Console Hub & Boot Transition**:
  - Full-bleed dynamic console OS dashboard with category filtering (`All`, `Nintendo`, `Modern`, `Retro & Handheld`), custom vector controller artwork, live link status, and animated console launch splash.
- **10 Authentic Controller Profiles**:
  - **Nintendo Wii U GamePad**: Dual sticks, `B/A/Y/X`, `L/R/ZL/ZR`, always-ready **Center Wii U Touch LCD**, and 6-axis gyro + DSU motion support for **Cemu**.
  - **Nintendo Switch 2 / Pro**: Neon Blue & Neon Red edge rails, `B/A/Y/X`, `-`, `+`, `HOME`, and 6-axis gyro aiming.
  - **Nintendo GameCube**: Indigo hardware contour, octagonal-gated left stick, yellow **C-Stick**, asymmetric big green **A** / red **B** / silver **X & Y**, and **Z** bumper.
  - **Wii Remote + Nunchuk**: Left Nunchuk analog stick (`C`/`Z`), center **Wii IR Pointer Pad**, 4 ice-blue player LEDs, `A`, `B`, `1`, `2`, and D-Pad.
  - **Nintendo 64**: Classic 3-prong icon, octagonal-gated stick, **4 Yellow C-Buttons**, blue **A**, green **B**, red **START**, and **Z** trigger.
  - **Nintendo 3DS / DS**: Smooth Circle Pad, D-Pad, bottom interactive Touch Screen, `B/A/Y/X`, and `L/R/ZL/ZR`.
  - **Super Nintendo (SNES)**: Classic 4-color Super Famicom button diamond, cross D-Pad, `SELECT`, `START`, `L/R`.
  - **Xbox Series X|S**, **PlayStation DualSense**, & **Universal Pro Pad**.
- **Built-in Cemuhook DSU Motion & Touch Server (`127.0.0.1:26760`)**:
  - Stream 6-axis gyroscope, accelerometer, and center touch screen coordinates straight from `pc_companion/companion_server.py` into **Cemu (Wii U)**, **Dolphin (Wii / GameCube)**, **Ryujinx**, and **Azahar / Citra (3DS)**.
- **3 Connectivity Modes**:
  1. **Direct Driverless Bluetooth HID (`BluetoothHidDevice`)**
  2. **High-Speed Wi-Fi Wireless (UDP)**
  3. **Wired USB (ADB TCP Relay, 1ms)**

---

## Build & GitHub Actions

A GitHub Actions workflow is included at `.github/workflows/build-apk.yml` to run unit tests and build both Debug and Release APKs on push/PR/manual dispatch.

To build locally:
```bash
./gradlew test
./gradlew assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`.
