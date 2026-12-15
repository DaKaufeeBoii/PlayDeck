"""
Universal Mobile Controller - High-Speed PC Companion Receiver
Supports Windows (ViGEmBus XInput & DualShock 4), Cemuhook DSU 6-Axis Motion/Touch Server
(for Cemu Wii U, Dolphin Wii/GameCube, Switch, and 3DS emulators), and cross-platform telemetry.
Receives low-latency input over Wi-Fi (UDP) or Wired USB (ADB TCP tunnel).
"""

import argparse
import math
import socket
import struct
import threading
import time
import zlib

# Try to import vgamepad for Windows virtual controller emulation
try:
    import vgamepad as vg
    VGAMEPAD_AVAILABLE = True
except ImportError:
    VGAMEPAD_AVAILABLE = False

MAGIC_HEADER = b"UCTL"
PROTOCOL_VERSION = 1

# Button Bitmask constants (must match ControllerButtons.kt)
BTN_DPAD_UP       = 1 << 0
BTN_DPAD_DOWN     = 1 << 1
BTN_DPAD_LEFT     = 1 << 2
BTN_DPAD_RIGHT    = 1 << 3
BTN_START         = 1 << 4  # Start / Menu / Plus / Options
BTN_BACK          = 1 << 5  # Back / View / Minus / Share
BTN_THUMB_L       = 1 << 6  # L3 / LS
BTN_THUMB_R       = 1 << 7  # R3 / RS
BTN_SHOULDER_L    = 1 << 8  # LB / L1 / L
BTN_SHOULDER_R    = 1 << 9  # RB / R1 / R
BTN_A             = 1 << 10 # South: Xbox A / PS Cross / Nintendo B
BTN_B             = 1 << 11 # East:  Xbox B / PS Circle / Nintendo A
BTN_X             = 1 << 12 # West:  Xbox X / PS Square / Nintendo Y
BTN_Y             = 1 << 13 # North: Xbox Y / PS Triangle / Nintendo X
BTN_GUIDE         = 1 << 14 # Xbox Guide / PS / Home
BTN_TOUCH_CLICK   = 1 << 15 # Touchpad click / Capture
BTN_TRIGGER_L_DIG = 1 << 16 # LT / L2 / ZL click
BTN_TRIGGER_R_DIG = 1 << 17 # RT / R2 / ZR click

# Profile IDs (must match ControllerProfile.kt)
PROFILE_UNIVERSAL    = 0
PROFILE_XBOX         = 1
PROFILE_SWITCH       = 2
PROFILE_PLAYSTATION  = 3
PROFILE_WII_U        = 4
PROFILE_WII          = 5
PROFILE_GAMECUBE     = 6
PROFILE_N64          = 7
PROFILE_SNES         = 8
PROFILE_NINTENDO_3DS = 9

PROFILE_NAMES = {
    PROFILE_UNIVERSAL: "Universal Pro",
    PROFILE_XBOX: "Xbox Series X|S",
    PROFILE_SWITCH: "Nintendo Switch 2 / Pro",
    PROFILE_PLAYSTATION: "PlayStation DualSense",
    PROFILE_WII_U: "Nintendo Wii U GamePad",
    PROFILE_WII: "Wii Remote + Nunchuk",
    PROFILE_GAMECUBE: "Nintendo GameCube",
    PROFILE_N64: "Nintendo 64",
    PROFILE_SNES: "Super Nintendo (SNES)",
    PROFILE_NINTENDO_3DS: "Nintendo 3DS / DS",
}

NINTENDO_DIAMOND_PROFILES = {
    PROFILE_SWITCH,
    PROFILE_WII_U,
    PROFILE_SNES,
    PROFILE_NINTENDO_3DS,
}


class DsuServer:
    """
    Cemuhook DSU (DualShock UDP) v1001 Motion & Touch Server.
    Lets Cemu (Wii U), Dolphin (Wii/GC), Citra/Azahar (3DS), and Switch emulators
    read 6-axis gyro, accelerometer, and center touch screen directly on UDP 26760.
    """

    PROTOCOL_VERSION = 1001
    MSG_TYPE_VERSION = 0x100000
    MSG_TYPE_PORTS = 0x100001
    MSG_TYPE_DATA = 0x100002
    SERVER_ID = 0x5543544C  # 'UCTL'
    MAC_ADDR = b"\x55\x43\x54\x4C\x00\x01"

    def __init__(self, port: int = 26760):
        self.port = port
        self.sock = None
        self.subscribers = {}  # addr -> expiry_monotonic_sec
        self.lock = threading.Lock()
        self.packet_counter = 0

    def start(self):
        self.sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        self.sock.bind(("127.0.0.1", self.port))
        print(f" [DSU Motion Server] Cemuhook UDP listening on 127.0.0.1:{self.port} (Cemu / Dolphin / Switch / 3DS)")
        thread = threading.Thread(target=self._recv_loop, daemon=True)
        thread.start()

    @staticmethod
    def _build_packet(msg_type: int, payload: bytes) -> bytes:
        body = struct.pack("<I", msg_type) + payload
        header_no_crc = struct.pack("<4sHHII", b"DSUS", DsuServer.PROTOCOL_VERSION, len(body), 0, DsuServer.SERVER_ID)
        packet = bytearray(header_no_crc + body)
        crc = zlib.crc32(packet) & 0xFFFFFFFF
        struct.pack_into("<I", packet, 8, crc)
        return bytes(packet)

    def _recv_loop(self):
        while True:
            try:
                data, addr = self.sock.recvfrom(1024)
                if len(data) < 20 or data[:4] != b"DSUC":
                    continue
                msg_type = struct.unpack_from("<I", data, 16)[0]

                if msg_type == self.MSG_TYPE_VERSION:
                    resp = self._build_packet(self.MSG_TYPE_VERSION, struct.pack("<HH", self.PROTOCOL_VERSION, 0))
                    self.sock.sendto(resp, addr)

                elif msg_type == self.MSG_TYPE_PORTS and len(data) >= 24:
                    count = min(struct.unpack_from("<i", data, 20)[0], 4)
                    for i in range(max(0, count)):
                        if 24 + i >= len(data):
                            break
                        slot = data[24 + i]
                        if slot == 0:
                            payload = struct.pack("<BBBB6sBB", 0, 2, 2, 2, self.MAC_ADDR, 0x05, 0)
                        else:
                            payload = struct.pack("<BBBB6sBB", slot, 0, 0, 0, b"\x00" * 6, 0, 0)
                        self.sock.sendto(self._build_packet(self.MSG_TYPE_PORTS, payload), addr)

                elif msg_type == self.MSG_TYPE_DATA:
                    with self.lock:
                        self.subscribers[addr] = time.monotonic() + 5.0
            except Exception:
                pass

    def publish_state(self, profile, buttons, lx, ly, rx, ry, lt, rt, tx, ty, tflags, gx, gy, gz, ax, ay, az):
        if not self.sock:
            return
        now = time.monotonic()
        with self.lock:
            stale = [a for a, exp in self.subscribers.items() if exp < now]
            for a in stale:
                del self.subscribers[a]
            targets = list(self.subscribers.keys())

        if not targets:
            return

        self.packet_counter = (self.packet_counter + 1) & 0xFFFFFFFF
        timestamp_us = int(now * 1_000_000)

        # Map face buttons consistently to DS4 bit positions for DSU consumers
        swap = profile in NINTENDO_DIAMOND_PROFILES
        south = bool(buttons & (BTN_B if swap else BTN_A))
        east = bool(buttons & (BTN_A if swap else BTN_B))
        west = bool(buttons & (BTN_Y if swap else BTN_X))
        north = bool(buttons & (BTN_X if swap else BTN_Y))

        b1 = 0
        if buttons & BTN_BACK:       b1 |= 1 << 0
        if buttons & BTN_THUMB_L:    b1 |= 1 << 1
        if buttons & BTN_THUMB_R:    b1 |= 1 << 2
        if buttons & BTN_START:      b1 |= 1 << 3
        if buttons & BTN_DPAD_UP:    b1 |= 1 << 4
        if buttons & BTN_DPAD_RIGHT: b1 |= 1 << 5
        if buttons & BTN_DPAD_DOWN:  b1 |= 1 << 6
        if buttons & BTN_DPAD_LEFT:  b1 |= 1 << 7

        b2 = 0
        if (buttons & BTN_TRIGGER_L_DIG) or lt > 127: b2 |= 1 << 0
        if (buttons & BTN_TRIGGER_R_DIG) or rt > 127: b2 |= 1 << 1
        if buttons & BTN_SHOULDER_L: b2 |= 1 << 2
        if buttons & BTN_SHOULDER_R: b2 |= 1 << 3
        if north: b2 |= 1 << 4
        if east:  b2 |= 1 << 5
        if south: b2 |= 1 << 6
        if west:  b2 |= 1 << 7

        ps_btn = 1 if (buttons & BTN_GUIDE) else 0
        touch_btn = 1 if (buttons & BTN_TOUCH_CLICK) or (tflags & 0x02) else 0

        dsu_lx = max(0, min(255, int((lx + 32768) / 257)))
        dsu_ly = max(0, min(255, int((32767 - ly) / 257)))
        dsu_rx = max(0, min(255, int((rx + 32768) / 257)))
        dsu_ry = max(0, min(255, int((32767 - ry) / 257)))

        touch_active = 1 if (tflags & 0x01) else 0
        touch_x_px = max(0, min(1919, int((tx / 32767.0) * 1919.0))) if touch_active else 0
        touch_y_px = max(0, min(941, int((ty / 32767.0) * 941.0))) if touch_active else 0

        # Android sensor scales: gyro was rad/s * 1000, accel was m/s^2 * 100
        rad_to_deg = 180.0 / math.pi
        gyro_pitch = (gx / 1000.0) * rad_to_deg
        gyro_yaw = (gz / 1000.0) * rad_to_deg
        gyro_roll = (gy / 1000.0) * rad_to_deg

        accel_x_g = (ax / 100.0) / 9.80665
        accel_y_g = (ay / 100.0) / 9.80665
        accel_z_g = (az / 100.0) / 9.80665

        payload = struct.pack(
            "<BBBB6sBBIBBBBBBBB12BBBHHBBHHQffffff",
            0, 2, 2, 2, self.MAC_ADDR, 0x05, 1,
            self.packet_counter,
            b1, b2, ps_btn, touch_btn,
            dsu_lx, dsu_ly, dsu_rx, dsu_ry,
            255 if (buttons & BTN_DPAD_LEFT) else 0,
            255 if (buttons & BTN_DPAD_DOWN) else 0,
            255 if (buttons & BTN_DPAD_RIGHT) else 0,
            255 if (buttons & BTN_DPAD_UP) else 0,
            255 if west else 0,
            255 if south else 0,
            255 if east else 0,
            255 if north else 0,
            255 if (buttons & BTN_SHOULDER_R) else 0,
            255 if (buttons & BTN_SHOULDER_L) else 0,
            rt,
            lt,
            touch_active, 0, touch_x_px, touch_y_px,
            0, 0, 0, 0,
            timestamp_us,
            accel_x_g, accel_y_g, accel_z_g,
            gyro_pitch, gyro_yaw, gyro_roll,
        )
        pkt = self._build_packet(self.MSG_TYPE_DATA, payload)
        for addr in targets:
            try:
                self.sock.sendto(pkt, addr)
            except Exception:
                pass


class ControllerBridge:
    def __init__(self, mode="xbox", nintendo_positional=False, dsu_server: DsuServer | None = None):
        self.mode = mode.lower()
        self.nintendo_positional = nintendo_positional
        self.dsu_server = dsu_server
        self.virtual_gamepad = None
        self.last_seq = 0
        self.packet_count = 0
        self.last_fps_time = time.time()
        self.client_addr = None
        self.udp_sock = None
        self.tcp_conn = None

        if VGAMEPAD_AVAILABLE:
            if self.mode in ("ps", "playstation", "ds4"):
                print("[Bridge] Creating Virtual Sony DualShock 4 Gamepad via ViGEmBus...")
                self.virtual_gamepad = vg.VDS4Gamepad()
                self.virtual_gamepad.register_notification(callback_function=self.on_ds4_notification)
            else:
                print("[Bridge] Creating Virtual Xbox 360 Gamepad via ViGEmBus...")
                self.virtual_gamepad = vg.VX360Gamepad()
                self.virtual_gamepad.register_notification(callback_function=self.on_xinput_notification)
            print("[Bridge] Virtual Gamepad initialized successfully!")
        else:
            print("[Bridge] [NOTE] 'vgamepad' not installed or not supported on this OS.")
            print("[Bridge] Running in MONITOR / TELEMETRY MODE.")
            print("[Bridge] (To enable real gamepad input in games on Windows, run: pip install vgamepad)")

    def _send_rumble(self, large_motor: int, small_motor: int):
        packet = b"URMB" + bytes([large_motor & 0xFF, small_motor & 0xFF])
        if self.udp_sock and self.client_addr:
            try:
                self.udp_sock.sendto(packet, self.client_addr)
            except Exception:
                pass
        if self.tcp_conn:
            try:
                self.tcp_conn.sendall(packet)
            except Exception:
                pass

    def on_xinput_notification(self, client, target, large_motor, small_motor, led_number, user_data):
        """Callback from ViGEmBus when game sends rumble vibration."""
        self._send_rumble(large_motor, small_motor)

    def on_ds4_notification(self, client, target, large_motor, small_motor, lightbar_color, user_data):
        """Callback from ViGEmBus for DS4 feedback."""
        self._send_rumble(large_motor, small_motor)

    def handle_packet(self, data: bytes, client_addr=None):
        if client_addr:
            self.client_addr = client_addr

        if len(data) < 41 or not data.startswith(MAGIC_HEADER):
            return

        try:
            unpacked = struct.unpack("<4sBBIIhhhhBBhhBhhhhhh", data[:41])
            (
                magic, version, profile, seq, buttons,
                lx, ly, rx, ry,
                lt, rt,
                tx, ty, tflags,
                gx, gy, gz,
                ax, ay, az
            ) = unpacked

            self.packet_count += 1
            now = time.time()
            if now - self.last_fps_time >= 1.0:
                fps = self.packet_count / (now - self.last_fps_time)
                self.packet_count = 0
                self.last_fps_time = now
                profile_name = PROFILE_NAMES.get(profile, f"Unknown ({profile})")
                print(f"[Telemetry] Profile: {profile_name} | Polling Rate: {fps:.1f} Hz | Seq: {seq}")

            if self.dsu_server:
                self.dsu_server.publish_state(
                    profile, buttons, lx, ly, rx, ry, lt, rt,
                    tx, ty, tflags, gx, gy, gz, ax, ay, az
                )

            if self.virtual_gamepad:
                self.update_virtual_gamepad(profile, buttons, lx, ly, rx, ry, lt, rt)

        except Exception as e:
            print(f"[Bridge Error] Failed to unpack packet: {e}")

    def _map_face_buttons(self, profile: int, buttons: int):
        swap = (profile in NINTENDO_DIAMOND_PROFILES) and (not self.nintendo_positional)
        if swap:
            a = bool(buttons & BTN_B)
            b = bool(buttons & BTN_A)
            x = bool(buttons & BTN_Y)
            y = bool(buttons & BTN_X)
        else:
            a = bool(buttons & BTN_A)
            b = bool(buttons & BTN_B)
            x = bool(buttons & BTN_X)
            y = bool(buttons & BTN_Y)
        return a, b, x, y

    def update_virtual_gamepad(self, profile, buttons, lx, ly, rx, ry, lt, rt):
        vg_pad = self.virtual_gamepad
        face_a, face_b, face_x, face_y = self._map_face_buttons(profile, buttons)

        # Normalize digital trigger fallback (e.g. N64 Z / Wii Z / Wii U ZL-ZR taps)
        eff_lt = 255 if (buttons & BTN_TRIGGER_L_DIG) and lt < 255 else lt
        eff_rt = 255 if (buttons & BTN_TRIGGER_R_DIG) and rt < 255 else rt

        if isinstance(vg_pad, vg.VX360Gamepad):
            xbuttons = 0
            if buttons & BTN_DPAD_UP:       xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_UP
            if buttons & BTN_DPAD_DOWN:     xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_DOWN
            if buttons & BTN_DPAD_LEFT:     xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_LEFT
            if buttons & BTN_DPAD_RIGHT:    xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_RIGHT
            if buttons & BTN_START:         xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_START
            if buttons & BTN_BACK:          xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_BACK
            if buttons & BTN_THUMB_L:       xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_LEFT_THUMB
            if buttons & BTN_THUMB_R:       xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_RIGHT_THUMB
            if buttons & BTN_SHOULDER_L:    xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_LEFT_SHOULDER
            if buttons & BTN_SHOULDER_R:    xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_RIGHT_SHOULDER
            if buttons & BTN_GUIDE:         xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_GUIDE

            if face_a: xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_A
            if face_b: xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_B
            if face_x: xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_X
            if face_y: xbuttons |= vg.XUSB_BUTTON.XUSB_GAMEPAD_Y

            vg_pad.report.wButtons = xbuttons
            vg_pad.report.bLeftTrigger = eff_lt
            vg_pad.report.bRightTrigger = eff_rt
            vg_pad.report.sThumbLX = lx
            vg_pad.report.sThumbLY = ly
            vg_pad.report.sThumbRX = rx
            vg_pad.report.sThumbRY = ry
            vg_pad.update()

        elif isinstance(vg_pad, vg.VDS4Gamepad):
            vg_pad.reset()

            ds4_buttons = 0
            if face_a: ds4_buttons |= vg.DS4_BUTTONS.DS4_BUTTON_CROSS
            if face_b: ds4_buttons |= vg.DS4_BUTTONS.DS4_BUTTON_CIRCLE
            if face_x: ds4_buttons |= vg.DS4_BUTTONS.DS4_BUTTON_SQUARE
            if face_y: ds4_buttons |= vg.DS4_BUTTONS.DS4_BUTTON_TRIANGLE
            if buttons & BTN_SHOULDER_L: ds4_buttons |= vg.DS4_BUTTONS.DS4_BUTTON_SHOULDER_LEFT
            if buttons & BTN_SHOULDER_R: ds4_buttons |= vg.DS4_BUTTONS.DS4_BUTTON_SHOULDER_RIGHT
            if buttons & BTN_THUMB_L:    ds4_buttons |= vg.DS4_BUTTONS.DS4_BUTTON_THUMB_LEFT
            if buttons & BTN_THUMB_R:    ds4_buttons |= vg.DS4_BUTTONS.DS4_BUTTON_THUMB_RIGHT
            if buttons & BTN_START:      ds4_buttons |= vg.DS4_BUTTONS.DS4_BUTTON_OPTIONS
            if buttons & BTN_BACK:       ds4_buttons |= vg.DS4_BUTTONS.DS4_BUTTON_SHARE

            special = 0
            if buttons & BTN_GUIDE: special |= vg.DS4_SPECIAL_BUTTONS.DS4_SPECIAL_BUTTON_PS
            if buttons & BTN_TOUCH_CLICK: special |= vg.DS4_SPECIAL_BUTTONS.DS4_SPECIAL_BUTTON_TOUCHPAD

            dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_NONE
            up = bool(buttons & BTN_DPAD_UP)
            down = bool(buttons & BTN_DPAD_DOWN)
            left = bool(buttons & BTN_DPAD_LEFT)
            right = bool(buttons & BTN_DPAD_RIGHT)
            if up and right: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_NORTHEAST
            elif up and left: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_NORTHWEST
            elif down and right: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_SOUTHEAST
            elif down and left: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_SOUTHWEST
            elif up: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_NORTH
            elif down: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_SOUTH
            elif left: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_WEST
            elif right: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_EAST

            ds4_lx = max(0, min(255, int((lx + 32768) / 257)))
            ds4_ly = max(0, min(255, int((32767 - ly) / 257)))
            ds4_rx = max(0, min(255, int((rx + 32768) / 257)))
            ds4_ry = max(0, min(255, int((32767 - ry) / 257)))

            vg_pad.directional_pad(direction=dpad)
            vg_pad.left_joystick(x_value=ds4_lx, y_value=ds4_ly)
            vg_pad.right_joystick(x_value=ds4_rx, y_value=ds4_ry)
            vg_pad.left_trigger(value=eff_lt)
            vg_pad.right_trigger(value=eff_rt)
            if ds4_buttons:
                vg_pad.press_button(button=ds4_buttons)
            if special:
                vg_pad.press_special_button(special_button=special)
            vg_pad.update()


def get_local_ip():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
    except Exception:
        ip = "127.0.0.1"
    finally:
        s.close()
    return ip


def run_udp_server(bridge, port=27960):
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    sock.bind(("0.0.0.0", port))
    bridge.udp_sock = sock
    local_ip = get_local_ip()
    print("\n========================================================")
    print(f" [Wi-Fi Wireless] UDP Server listening on port {port}")
    print(f" Enter this IP in your Android App: {local_ip}:{port}")
    print("========================================================\n")

    while True:
        try:
            data, addr = sock.recvfrom(1024)
            bridge.handle_packet(data, addr)
        except Exception as e:
            print(f"[UDP Error] {e}")


def run_tcp_server(bridge, port=8080):
    """TCP Server for Wired USB connection (via adb reverse tcp:8080 tcp:8080)."""
    server = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    server.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
    server.bind(("127.0.0.1", port))
    server.listen(1)
    print(f" [Wired USB] TCP Relay listening on 127.0.0.1:{port}")
    print(f" Run: 'adb reverse tcp:{port} tcp:{port}' on your PC")

    while True:
        try:
            conn, addr = server.accept()
            conn.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
            bridge.tcp_conn = conn
            print(f"[Wired USB] Phone connected over USB relay ({addr})")
            buf = bytearray()
            while True:
                chunk = conn.recv(1024)
                if not chunk:
                    break
                buf.extend(chunk)
                while len(buf) >= 41:
                    if buf[:4] == MAGIC_HEADER:
                        bridge.handle_packet(bytes(buf[:41]))
                        del buf[:41]
                    else:
                        idx = buf.find(MAGIC_HEADER)
                        if idx != -1:
                            del buf[:idx]
                        else:
                            del buf[:]
                            break
        except Exception as e:
            print(f"[TCP Connection Closed] {e}")
        finally:
            bridge.tcp_conn = None


def main():
    parser = argparse.ArgumentParser(description="Universal Mobile Controller - PC Companion")
    parser.add_argument("--mode", choices=["xbox", "ps"], default="xbox", help="Target virtual controller type")
    parser.add_argument("--udp-port", type=int, default=27960, help="Wi-Fi UDP port")
    parser.add_argument("--tcp-port", type=int, default=8080, help="Wired USB TCP port")
    parser.add_argument("--dsu-port", type=int, default=26760, help="Cemuhook DSU Motion/Touch port")
    parser.add_argument("--no-dsu", action="store_true", help="Disable Cemuhook DSU Motion/Touch UDP server")
    parser.add_argument(
        "--nintendo-positional",
        action="store_true",
        help="Map Nintendo face diamond positionally instead of matching A/B/X/Y labels",
    )
    args = parser.parse_args()

    dsu_server = None
    if not args.no_dsu:
        dsu_server = DsuServer(port=args.dsu_port)
        dsu_server.start()

    bridge = ControllerBridge(
        mode=args.mode,
        nintendo_positional=args.nintendo_positional,
        dsu_server=dsu_server,
    )

    t_udp = threading.Thread(target=run_udp_server, args=(bridge, args.udp_port), daemon=True)
    t_udp.start()

    t_tcp = threading.Thread(target=run_tcp_server, args=(bridge, args.tcp_port), daemon=True)
    t_tcp.start()

    try:
        while True:
            time.sleep(1)
    except KeyboardInterrupt:
        print("\n[Bridge] Stopping servers...")


if __name__ == "__main__":
    main()
