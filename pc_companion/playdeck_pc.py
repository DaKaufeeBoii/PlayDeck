"""
PlayDeck PC — Desktop Receiver, Diagnostics & Live Gamepad Tester
Inspired by Remote Gamepad, customized for PlayDeck + Windows PCs.
"""

from __future__ import annotations

import importlib.util
import io
import os
import secrets
import shutil
import socket
import struct
import subprocess
import sys
import threading
import time
import tkinter as tk
from dataclasses import dataclass
from tkinter import messagebox
import webbrowser

try:
    from PIL import Image, ImageTk
    PIL_AVAILABLE = True
except ImportError:
    PIL_AVAILABLE = False

try:
    import segno
    SEGNO_AVAILABLE = True
except ImportError:
    SEGNO_AVAILABLE = False

try:
    import keyboard as kb_lib
    KEYBOARD_LIB_AVAILABLE = True
except ImportError:
    KEYBOARD_LIB_AVAILABLE = False

try:
    import vgamepad as vg
    VGAMEPAD_AVAILABLE = True
except Exception:
    vg = None
    VGAMEPAD_AVAILABLE = False

MAGIC_HEADER = b"UCTL"
UDP_PORT = 27960
DISCOVERY_PORT = 27961
USB_TCP_PORT = 8080

# Button bitmasks matching ControllerButtons.kt
BTN_DPAD_UP       = 1 << 0
BTN_DPAD_DOWN     = 1 << 1
BTN_DPAD_LEFT     = 1 << 2
BTN_DPAD_RIGHT    = 1 << 3
BTN_START         = 1 << 4
BTN_BACK          = 1 << 5
BTN_THUMB_L       = 1 << 6
BTN_THUMB_R       = 1 << 7
BTN_SHOULDER_L    = 1 << 8
BTN_SHOULDER_R    = 1 << 9
BTN_A             = 1 << 10
BTN_B             = 1 << 11
BTN_X             = 1 << 12
BTN_Y             = 1 << 13
BTN_GUIDE         = 1 << 14
BTN_TOUCH_CLICK   = 1 << 15
BTN_TRIGGER_L_DIG = 1 << 16
BTN_TRIGGER_R_DIG = 1 << 17

PROFILE_NAMES = {
    0: "Universal Pro",
    1: "Xbox Series X|S",
    2: "Switch 2 / Pro",
    3: "DualSense PS5",
}


def get_local_ips() -> list[str]:
    ips: list[str] = []
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))
        primary = s.getsockname()[0]
        s.close()
        if primary and not primary.startswith("127."):
            ips.append(primary)
    except Exception:
        pass
    try:
        for info in socket.getaddrinfo(socket.gethostname(), None, socket.AF_INET):
            ip = info[4][0]
            if ip and not ip.startswith("127.") and ip not in ips:
                ips.append(ip)
    except Exception:
        pass
    # Prefer standard LAN subnets (192.168.x, 10.x) over virtual adapters (172.16-31.x, 169.254.x)
    ips.sort(key=lambda x: (0 if x.startswith("192.168.") else 1 if x.startswith("10.") else 2))
    return ips or ["127.0.0.1"]


def is_vigembus_installed() -> bool:
    if sys.platform != "win32":
        return False
    driver_path = r"C:\Windows\System32\drivers\ViGEmBus.sys"
    if os.path.exists(driver_path):
        return True
    try:
        import winreg
        with winreg.OpenKey(winreg.HKEY_LOCAL_MACHINE, r"SYSTEM\CurrentControlSet\Services\ViGEmBus"):
            return True
    except OSError:
        return False


def is_vgamepad_package_present() -> bool:
    return VGAMEPAD_AVAILABLE or (importlib.util.find_spec("vgamepad") is not None)


@dataclass
class LiveState:
    connected: bool = False
    client_label: str = "Waiting for phone..."
    profile_id: int = 1
    buttons: int = 0
    lx: float = 0.0
    ly: float = 0.0
    rx: float = 0.0
    ry: float = 0.0
    lt: float = 0.0
    rt: float = 0.0
    tx: float = 0.0
    ty: float = 0.0
    touch_active: bool = False
    hz: float = 0.0
    total_packets: int = 0
    last_packet_time: float = 0.0


class KeyboardFallbackMapper:
    """Zero-driver keyboard mapper using python `keyboard` when ViGEmBus isn't installed."""

    def __init__(self):
        self.held_keys: set[str] = set()

    def update(self, state: LiveState):
        if not KEYBOARD_LIB_AVAILABLE:
            return
        desired: set[str] = set()
        if state.ly > 0.35 or (state.buttons & BTN_DPAD_UP):
            desired.add("w")
        if state.ly < -0.35 or (state.buttons & BTN_DPAD_DOWN):
            desired.add("s")
        if state.lx < -0.35 or (state.buttons & BTN_DPAD_LEFT):
            desired.add("a")
        if state.lx > 0.35 or (state.buttons & BTN_DPAD_RIGHT):
            desired.add("d")
        if state.ry > 0.35:
            desired.add("up")
        if state.ry < -0.35:
            desired.add("down")
        if state.rx < -0.35:
            desired.add("left")
        if state.rx > 0.35:
            desired.add("right")
        if state.buttons & BTN_A:
            desired.add("space")
        if state.buttons & BTN_B:
            desired.add("backspace")
        if state.buttons & BTN_X:
            desired.add("j")
        if state.buttons & BTN_Y:
            desired.add("k")
        if state.buttons & BTN_SHOULDER_L:
            desired.add("q")
        if state.buttons & BTN_SHOULDER_R:
            desired.add("e")
        if (state.buttons & BTN_TRIGGER_L_DIG) or state.lt > 0.5:
            desired.add("shift")
        if (state.buttons & BTN_TRIGGER_R_DIG) or state.rt > 0.5:
            desired.add("enter")
        if state.buttons & BTN_BACK:
            desired.add("tab")
        if state.buttons & BTN_START:
            desired.add("esc")

        for k in desired - self.held_keys:
            try:
                kb_lib.press(k)
            except Exception:
                pass
        for k in self.held_keys - desired:
            try:
                kb_lib.release(k)
            except Exception:
                pass
        self.held_keys = desired

    def release_all(self):
        if not KEYBOARD_LIB_AVAILABLE:
            return
        for k in list(self.held_keys):
            try:
                kb_lib.release(k)
            except Exception:
                pass
        self.held_keys.clear()


class PlayDeckBackend:
    """Handles UDP receiver, auto-discovery responder, USB TCP, and virtual gamepad output."""

    def __init__(self):
        self.state = LiveState()
        self.lock = threading.Lock()
        self.running = False
        self.mode = "xbox"  # xbox | ds4 | keyboard | monitor
        self.virtual_pad = None
        self.pad_error: str | None = None
        self.kb_mapper = KeyboardFallbackMapper()
        self.udp_sock: socket.socket | None = None
        self.disc_sock: socket.socket | None = None
        self.tcp_sock: socket.socket | None = None
        self.tcp_conn: socket.socket | None = None
        self.client_addr: tuple[str, int] | None = None
        self.session_pin: str = self.regenerate_pin()
        self.require_pin: bool = True
        self.authorized_ips: set[str] = {"127.0.0.1"}
        self._last_ack_time: float = 0.0
        self._pkt_window_count = 0
        self._pkt_window_start = time.monotonic()

    def regenerate_pin(self) -> str:
        self.session_pin = secrets.token_hex(3).upper()
        self.authorized_ips = {"127.0.0.1"}
        return self.session_pin

    def init_virtual_pad(self, mode: str) -> str:
        self.mode = mode
        self.kb_mapper.release_all()
        self.virtual_pad = None
        self.pad_error = None

        if mode in ("keyboard", "monitor"):
            return "Keyboard Fallback active (zero driver)" if mode == "keyboard" else "Tester Monitor active"

        if not VGAMEPAD_AVAILABLE:
            self.pad_error = "vgamepad package missing"
            return self.pad_error
        if not is_vigembus_installed():
            self.pad_error = "ViGEmBus driver missing"
            return self.pad_error

        try:
            if mode == "ds4":
                pad = vg.VDS4Gamepad()
                pad.register_notification(callback_function=self._on_ds4_rumble)
                self.virtual_pad = pad
                return "Virtual DualShock 4 Active"
            pad = vg.VX360Gamepad()
            pad.register_notification(callback_function=self._on_xbox_rumble)
            self.virtual_pad = pad
            return "Virtual Xbox 360 (XInput) Active"
        except Exception as e:
            self.pad_error = str(e)
            return f"Gamepad init error: {e}"

    def _on_xbox_rumble(self, client, target, large_motor, small_motor, led_number, user_data):
        self.send_rumble(large_motor, small_motor)

    def _on_ds4_rumble(self, client, target, large_motor, small_motor, lightbar_color, user_data):
        self.send_rumble(large_motor, small_motor)

    def send_rumble(self, large_motor: int, small_motor: int):
        pkt = b"URMB" + bytes([large_motor & 0xFF, small_motor & 0xFF])
        if self.udp_sock and self.client_addr:
            try:
                self.udp_sock.sendto(pkt, self.client_addr)
            except Exception:
                pass
        if self.tcp_conn:
            try:
                self.tcp_conn.sendall(pkt)
            except Exception:
                pass

    def start(self):
        self.running = True
        threading.Thread(target=self._udp_loop, daemon=True).start()
        threading.Thread(target=self._discovery_loop, daemon=True).start()
        threading.Thread(target=self._usb_tcp_loop, daemon=True).start()

    def stop(self):
        self.running = False
        self.kb_mapper.release_all()
        for s in (self.udp_sock, self.disc_sock, self.tcp_conn, self.tcp_sock):
            if s:
                try:
                    s.close()
                except Exception:
                    pass

    def _discovery_loop(self):
        try:
            sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            sock.bind(("0.0.0.0", DISCOVERY_PORT))
            sock.settimeout(1.0)
            self.disc_sock = sock
            hostname = socket.gethostname()
            while self.running:
                try:
                    data, addr = sock.recvfrom(512)
                    if data.strip() == b"PLAYDECK_DISCOVER":
                        ip = get_local_ips()[0]
                        reply = f"PLAYDECK_HOST|{hostname}|{ip}|{UDP_PORT}".encode("utf-8")
                        sock.sendto(reply, addr)
                    elif data.startswith(b"PLAYDECK_PAIR|"):
                        pin = data.decode("utf-8", errors="ignore").split("|", 1)[1].strip().upper()
                        if pin == self.session_pin:
                            self.authorized_ips.add(addr[0])
                            sock.sendto(b"PLAYDECK_PAIRED_OK", addr)
                        else:
                            sock.sendto(b"PLAYDECK_PAIRED_BAD_PIN", addr)
                except socket.timeout:
                    continue
                except Exception:
                    break
        except Exception:
            pass

    def _udp_loop(self):
        sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        sock.bind(("0.0.0.0", UDP_PORT))
        sock.settimeout(0.5)
        self.udp_sock = sock
        while self.running:
            try:
                data, addr = sock.recvfrom(512)
                self._process_packet(data, f"Wi-Fi · {addr[0]}", client_addr=addr)
            except socket.timeout:
                self._check_idle()
            except Exception:
                break

    def _usb_tcp_loop(self):
        try:
            srv = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
            srv.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            srv.bind(("127.0.0.1", USB_TCP_PORT))
            srv.listen(1)
            srv.settimeout(1.0)
            self.tcp_sock = srv
            while self.running:
                try:
                    conn, addr = srv.accept()
                except socket.timeout:
                    continue
                except Exception:
                    break
                self.tcp_conn = conn
                buf = b""
                while self.running:
                    try:
                        chunk = conn.recv(1024)
                        if not chunk:
                            break
                        buf += chunk
                        while len(buf) >= 41:
                            idx = buf.find(MAGIC_HEADER)
                            if idx < 0:
                                buf = b""
                                break
                            if idx > 0:
                                buf = buf[idx:]
                            if len(buf) < 41:
                                break
                            self._process_packet(buf[:41], "USB Wired · 127.0.0.1")
                            buf = buf[41:]
                    except Exception:
                        break
                try:
                    conn.close()
                except Exception:
                    pass
                self.tcp_conn = None
        except Exception:
            pass

    def _check_idle(self):
        with self.lock:
            if self.state.connected and (time.monotonic() - self.state.last_packet_time > 2.5):
                self.state.connected = False
                self.state.hz = 0.0
                self.state.client_label = "Waiting for phone..."
                self.kb_mapper.release_all()

    def _process_packet(self, data: bytes, label: str, client_addr=None):
        if data.startswith(b"PLAYDECK_PAIR|"):
            if client_addr and self.udp_sock:
                pin = data.decode("utf-8", errors="ignore").split("|", 1)[1].strip().upper()
                if pin == self.session_pin:
                    self.authorized_ips.add(client_addr[0])
                    self.udp_sock.sendto(b"PLAYDECK_PAIRED_OK", client_addr)
                else:
                    self.udp_sock.sendto(b"PLAYDECK_PAIRED_BAD_PIN", client_addr)
            return

        if len(data) < 41 or not data.startswith(MAGIC_HEADER):
            return
        if client_addr:
            if self.require_pin and client_addr[0] not in self.authorized_ips:
                return
            self.client_addr = client_addr
        try:
            _, _, profile, seq, buttons, lx, ly, rx, ry, lt, rt, tx, ty, tflags, *_ = struct.unpack(
                "<4sBBIIhhhhBBhhBhhhhhh", data[:41]
            )
        except Exception:
            return

        now = time.monotonic()
        if client_addr and self.udp_sock and (now - self._last_ack_time >= 0.25):
            self._last_ack_time = now
            try:
                self.udp_sock.sendto(struct.pack("<4sI", b"UACK", seq), client_addr)
            except Exception:
                pass

        now = time.monotonic()
        self._pkt_window_count += 1
        elapsed = now - self._pkt_window_start
        hz = self.state.hz
        if elapsed >= 0.5:
            hz = self._pkt_window_count / elapsed
            self._pkt_window_count = 0
            self._pkt_window_start = now

        with self.lock:
            self.state.connected = True
            self.state.client_label = label
            self.state.profile_id = profile
            self.state.buttons = buttons
            self.state.lx = max(-1.0, min(1.0, lx / 32767.0))
            self.state.ly = max(-1.0, min(1.0, ly / 32767.0))
            self.state.rx = max(-1.0, min(1.0, rx / 32767.0))
            self.state.ry = max(-1.0, min(1.0, ry / 32767.0))
            self.state.lt = 1.0 if (buttons & BTN_TRIGGER_L_DIG) else lt / 255.0
            self.state.rt = 1.0 if (buttons & BTN_TRIGGER_R_DIG) else rt / 255.0
            self.state.tx = tx / 32767.0
            self.state.ty = ty / 32767.0
            self.state.touch_active = bool(tflags & 1)
            self.state.hz = hz
            self.state.total_packets += 1
            self.state.last_packet_time = now
            snap = LiveState(**vars(self.state))

        if self.mode == "keyboard":
            self.kb_mapper.update(snap)
        elif self.virtual_pad is not None:
            self._apply_vigem(profile, buttons, lx, ly, rx, ry, lt, rt)

    def _apply_vigem(self, profile, buttons, lx, ly, rx, ry, lt, rt):
        pad = self.virtual_pad
        swap_nintendo = (profile == 2)
        if swap_nintendo:
            fa, fb, fx, fy = bool(buttons & BTN_B), bool(buttons & BTN_A), bool(buttons & BTN_Y), bool(buttons & BTN_X)
        else:
            fa, fb, fx, fy = bool(buttons & BTN_A), bool(buttons & BTN_B), bool(buttons & BTN_X), bool(buttons & BTN_Y)

        eff_lt = 255 if (buttons & BTN_TRIGGER_L_DIG) and lt < 255 else lt
        eff_rt = 255 if (buttons & BTN_TRIGGER_R_DIG) and rt < 255 else rt

        try:
            if isinstance(pad, vg.VX360Gamepad):
                xb = 0
                if buttons & BTN_DPAD_UP:    xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_UP
                if buttons & BTN_DPAD_DOWN:  xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_DOWN
                if buttons & BTN_DPAD_LEFT:  xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_LEFT
                if buttons & BTN_DPAD_RIGHT: xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_RIGHT
                if buttons & BTN_START:      xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_START
                if buttons & BTN_BACK:       xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_BACK
                if buttons & BTN_THUMB_L:    xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_LEFT_THUMB
                if buttons & BTN_THUMB_R:    xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_RIGHT_THUMB
                if buttons & BTN_SHOULDER_L: xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_LEFT_SHOULDER
                if buttons & BTN_SHOULDER_R: xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_RIGHT_SHOULDER
                if buttons & BTN_GUIDE:      xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_GUIDE
                if fa: xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_A
                if fb: xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_B
                if fx: xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_X
                if fy: xb |= vg.XUSB_BUTTON.XUSB_GAMEPAD_Y
                pad.report.wButtons = xb
                pad.left_trigger(value=eff_lt)
                pad.right_trigger(value=eff_rt)
                pad.left_joystick(x_value=lx, y_value=ly)
                pad.right_joystick(x_value=rx, y_value=ry)
                pad.update()
            elif isinstance(pad, vg.VDS4Gamepad):
                pad.reset()
                if fa: pad.press_button(vg.DS4_BUTTONS.DS4_BUTTON_CROSS)
                if fb: pad.press_button(vg.DS4_BUTTONS.DS4_BUTTON_CIRCLE)
                if fx: pad.press_button(vg.DS4_BUTTONS.DS4_BUTTON_SQUARE)
                if fy: pad.press_button(vg.DS4_BUTTONS.DS4_BUTTON_TRIANGLE)
                if buttons & BTN_SHOULDER_L: pad.press_button(vg.DS4_BUTTONS.DS4_BUTTON_SHOULDER_LEFT)
                if buttons & BTN_SHOULDER_R: pad.press_button(vg.DS4_BUTTONS.DS4_BUTTON_SHOULDER_RIGHT)
                if buttons & BTN_BACK:       pad.press_button(vg.DS4_BUTTONS.DS4_BUTTON_SHARE)
                if buttons & BTN_START:      pad.press_button(vg.DS4_BUTTONS.DS4_BUTTON_OPTIONS)
                if buttons & BTN_THUMB_L:    pad.press_button(vg.DS4_BUTTONS.DS4_BUTTON_THUMB_LEFT)
                if buttons & BTN_THUMB_R:    pad.press_button(vg.DS4_BUTTONS.DS4_BUTTON_THUMB_RIGHT)
                if buttons & BTN_GUIDE:      pad.press_special_button(vg.DS4_SPECIAL_BUTTONS.DS4_SPECIAL_BUTTON_PS)
                if buttons & BTN_TOUCH_CLICK: pad.press_special_button(vg.DS4_SPECIAL_BUTTONS.DS4_SPECIAL_BUTTON_TOUCHPAD)
                up = bool(buttons & BTN_DPAD_UP)
                down = bool(buttons & BTN_DPAD_DOWN)
                left = bool(buttons & BTN_DPAD_LEFT)
                right = bool(buttons & BTN_DPAD_RIGHT)
                dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_NONE
                if up and right: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_NORTHEAST
                elif right and down: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_SOUTHEAST
                elif down and left: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_SOUTHWEST
                elif left and up: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_NORTHWEST
                elif up: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_NORTH
                elif right: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_EAST
                elif down: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_SOUTH
                elif left: dpad = vg.DS4_DPAD_DIRECTIONS.DS4_BUTTON_DPAD_WEST
                pad.directional_pad(dpad)
                pad.left_trigger(value=eff_lt)
                pad.right_trigger(value=eff_rt)
                pad.left_joystick(x_value=lx, y_value=max(-32768, min(32767, -ly)))
                pad.right_joystick(x_value=rx, y_value=max(-32768, min(32767, -ry)))
                pad.update()
        except Exception:
            pass


# --- UI Theme (Remote Gamepad / PlayDeck Dark Obsidian + Crimson) ---
BG_DARK = "#120A0B"
BG_PANEL = "#1B1012"
BG_CARD = "#261619"
BORDER = "#422429"
ACCENT = "#D92332"
ACCENT_BRIGHT = "#FF4554"
GREEN = "#22C55E"
AMBER = "#F59E0B"
TEXT = "#F8FAFC"
MUTED = "#9CA3AF"


class PlayDeckDesktopApp(tk.Tk):
    def __init__(self):
        super().__init__()
        self.title("PlayDeck PC — Controller Receiver & Diagnostics")
        self.geometry("1020x660")
        self.minsize(920, 600)
        self.configure(bg=BG_DARK)

        self.backend = PlayDeckBackend()
        self.backend.start()

        # Pick best available mode automatically
        if VGAMEPAD_AVAILABLE and is_vigembus_installed():
            self.active_mode = tk.StringVar(value="xbox")
        elif KEYBOARD_LIB_AVAILABLE:
            self.active_mode = tk.StringVar(value="keyboard")
        else:
            self.active_mode = tk.StringVar(value="monitor")
        self.driver_status_text = self.backend.init_virtual_pad(self.active_mode.get())

        self.qr_photo = None
        self._build_ui()
        self.refresh_diagnostics()
        self._tick()
        self.protocol("WM_DELETE_WINDOW", self._on_close)

    def _build_ui(self):
        # Top Header
        header = tk.Frame(self, bg=BG_PANEL, height=58, highlightbackground=BORDER, highlightthickness=1)
        header.pack(fill="x", padx=14, pady=(12, 8))
        header.pack_propagate(False)

        tk.Label(
            header, text="PLAYDECK PC", fg=ACCENT_BRIGHT, bg=BG_PANEL,
            font=("Segoe UI", 14, "bold")
        ).pack(side="left", padx=(16, 8))
        tk.Label(
            header, text="Wireless & USB Gamepad Receiver · Live Tester · System Check",
            fg=MUTED, bg=BG_PANEL, font=("Segoe UI", 10)
        ).pack(side="left")

        self.conn_badge = tk.Label(
            header, text="● Waiting for phone...", fg=AMBER, bg=BG_CARD,
            font=("Segoe UI", 10, "bold"), padx=12, pady=5
        )
        self.conn_badge.pack(side="right", padx=14)

        # Main 2-column grid
        body = tk.Frame(self, bg=BG_DARK)
        body.pack(fill="both", expand=True, padx=14, pady=(0, 14))
        body.columnconfigure(0, weight=1, minsize=340)
        body.columnconfigure(1, weight=2, minsize=520)
        body.rowconfigure(0, weight=1)

        left_col = tk.Frame(body, bg=BG_DARK)
        left_col.grid(row=0, column=0, sticky="nsew", padx=(0, 10))

        right_col = tk.Frame(body, bg=BG_DARK)
        right_col.grid(row=0, column=1, sticky="nsew")

        # --- LEFT COLUMN: Pairing + QR + Output Mode + System Checker ---
        pair_card = self._make_card(left_col, "1. PAIR PHONE (SAME WI-FI OR USB)")
        pair_card.pack(fill="x", pady=(0, 10))

        ips = get_local_ips()
        self.available_ips = ips
        self.selected_ip = tk.StringVar(value=ips[0])
        self.primary_ip = ips[0]
        self.require_pin_var = tk.BooleanVar(value=True)

        qr_row = tk.Frame(pair_card, bg=BG_CARD)
        qr_row.pack(fill="x", padx=12, pady=(4, 8))

        self.qr_label = tk.Label(qr_row, bg="#FFFFFF", width=116, height=116)
        self.qr_label.pack(side="left", padx=(0, 12))

        ip_info = tk.Frame(qr_row, bg=BG_CARD)
        ip_info.pack(side="left", fill="both", expand=True)
        tk.Label(ip_info, text="PC IP Address", fg=MUTED, bg=BG_CARD, font=("Segoe UI", 9)).pack(anchor="w")
        self.ip_lbl = tk.Label(
            ip_info, text=f"{self.primary_ip}:{UDP_PORT}", fg=TEXT, bg=BG_CARD,
            font=("Consolas", 11, "bold")
        )
        self.ip_lbl.pack(anchor="w", pady=(0, 4))

        tk.Label(ip_info, text="Session Pair PIN (New Each Run)", fg=MUTED, bg=BG_CARD, font=("Segoe UI", 8)).pack(anchor="w")
        self.pin_lbl = tk.Label(
            ip_info, text=self.backend.session_pin, fg=ACCENT_BRIGHT, bg=BG_CARD,
            font=("Consolas", 15, "bold")
        )
        self.pin_lbl.pack(anchor="w", pady=(0, 4))

        tk.Checkbutton(
            ip_info, text="Require PIN for new phones", variable=self.require_pin_var,
            command=self._toggle_require_pin, fg="#D1D5DB", bg=BG_CARD,
            selectcolor=BG_DARK, activebackground=BG_CARD, activeforeground=TEXT,
            font=("Segoe UI", 8)
        ).pack(anchor="w")

        self._refresh_qr()

        btn_row = tk.Frame(pair_card, bg=BG_CARD)
        btn_row.pack(fill="x", padx=12, pady=(0, 10))
        self._btn(btn_row, "New PIN / QR", self._regen_pair_code, bg=ACCENT).pack(side="left", fill="x", expand=True, padx=(0, 6))
        self._btn(btn_row, "Copy IP+PIN", self._copy_ip, bg="#372024").pack(side="left", fill="x", expand=True, padx=(0, 6))
        self._btn(btn_row, "ADB USB", self._run_adb_reverse, bg="#372024").pack(side="left", fill="x", expand=True)

        # Output Mode Card
        mode_card = self._make_card(left_col, "2. CONTROLLER EMULATION MODE")
        mode_card.pack(fill="x", pady=(0, 10))

        modes = [
            ("Xbox 360 (XInput · All PC Games)", "xbox"),
            ("PlayStation DualShock 4", "ds4"),
            ("Universal Keyboard (No Driver Needed)", "keyboard"),
            ("Tester Monitor Only", "monitor"),
        ]
        for text, val in modes:
            tk.Radiobutton(
                mode_card, text=text, variable=self.active_mode, value=val,
                command=self._on_mode_change,
                fg=TEXT, bg=BG_CARD, selectcolor=BG_DARK,
                activebackground=BG_CARD, activeforeground=ACCENT_BRIGHT,
                font=("Segoe UI", 9, "bold")
            ).pack(anchor="w", padx=12, pady=2)

        self.mode_status_lbl = tk.Label(
            mode_card, text=self.driver_status_text, fg=AMBER, bg=BG_CARD,
            font=("Segoe UI", 9)
        )
        self.mode_status_lbl.pack(anchor="w", padx=14, pady=(4, 10))

        # System & Driver Check Card
        diag_card = self._make_card(left_col, "3. GAMEPAD SYSTEM CHECK")
        diag_card.pack(fill="both", expand=True)

        self.diag_rows: dict[str, tk.Label] = {}
        for key, label in [
            ("vigem", "ViGEmBus Driver (XInput)"),
            ("vgamepad", "Python vgamepad Bridge"),
            ("wifi", "Wi-Fi Auto-Discovery (27961)"),
            ("adb", "ADB USB Tool"),
        ]:
            row = tk.Frame(diag_card, bg=BG_CARD)
            row.pack(fill="x", padx=12, pady=3)
            tk.Label(row, text=label, fg="#D1D5DB", bg=BG_CARD, font=("Segoe UI", 9)).pack(side="left")
            status_lbl = tk.Label(row, text="Checking...", fg=MUTED, bg=BG_CARD, font=("Segoe UI", 9, "bold"))
            status_lbl.pack(side="right")
            self.diag_rows[key] = status_lbl

        fix_row = tk.Frame(diag_card, bg=BG_CARD)
        fix_row.pack(fill="x", padx=12, pady=(8, 10))
        self._btn(fix_row, "Install ViGEmBus", self._install_vigembus, bg=ACCENT).pack(side="left", fill="x", expand=True, padx=(0, 6))
        self._btn(fix_row, "Install vgamepad", self._install_vgamepad, bg="#372024").pack(side="left", fill="x", expand=True, padx=(0, 6))
        self._btn(fix_row, "Re-Check", self.refresh_diagnostics, bg="#372024").pack(side="left")

        # --- RIGHT COLUMN: Live Gamepad Checker & Visualizer ---
        tester_card = self._make_card(right_col, "LIVE GAMEPAD TESTER & DIAGNOSTICS")
        tester_card.pack(fill="both", expand=True)

        top_stats = tk.Frame(tester_card, bg=BG_CARD)
        top_stats.pack(fill="x", padx=14, pady=(4, 6))
        self.profile_lbl = tk.Label(top_stats, text="Profile: —", fg=TEXT, bg=BG_CARD, font=("Segoe UI", 10, "bold"))
        self.profile_lbl.pack(side="left")
        self.rate_lbl = tk.Label(top_stats, text="0.0 Hz · 0 pkts", fg=MUTED, bg=BG_CARD, font=("Consolas", 10))
        self.rate_lbl.pack(side="right")

        self.canvas = tk.Canvas(tester_card, bg="#11090A", highlightthickness=1, highlightbackground=BORDER)
        self.canvas.pack(fill="both", expand=True, padx=14, pady=6)

        bottom_bar = tk.Frame(tester_card, bg=BG_CARD)
        bottom_bar.pack(fill="x", padx=14, pady=(4, 12))
        self.axes_lbl = tk.Label(
            bottom_bar,
            text="LX: 0.00  LY: 0.00  |  RX: 0.00  RY: 0.00  |  LT: 0%  RT: 0%",
            fg="#E5E7EB", bg=BG_CARD, font=("Consolas", 10)
        )
        self.axes_lbl.pack(side="left")
        self._btn(bottom_bar, "Test Phone Rumble", self._test_rumble, bg=ACCENT).pack(side="right")

    def _make_card(self, parent, title: str) -> tk.Frame:
        card = tk.Frame(parent, bg=BG_CARD, highlightbackground=BORDER, highlightthickness=1)
        tk.Label(
            card, text=title, fg=ACCENT_BRIGHT, bg=BG_CARD,
            font=("Segoe UI", 9, "bold")
        ).pack(anchor="w", padx=12, pady=(8, 4))
        return card

    def _btn(self, parent, text: str, cmd, bg: str) -> tk.Button:
        return tk.Button(
            parent, text=text, command=cmd, bg=bg, fg=TEXT,
            activebackground=ACCENT_BRIGHT, activeforeground=TEXT,
            relief="flat", bd=0, padx=10, pady=6, cursor="hand2",
            font=("Segoe UI", 9, "bold")
        )

    def _render_qr(self, data: str):
        if SEGNO_AVAILABLE and PIL_AVAILABLE:
            qr = segno.make(data)
            buf = io.BytesIO()
            qr.save(buf, kind="png", scale=4, border=2)
            buf.seek(0)
            img = Image.open(buf).resize((116, 116), Image.Resampling.NEAREST)
            self.qr_photo = ImageTk.PhotoImage(img)
            self.qr_label.configure(image=self.qr_photo)
        else:
            self.qr_label.configure(text="QR\nReady", fg="#111111", font=("Segoe UI", 10, "bold"))

    def _refresh_qr(self):
        uri = f"playdeck://pair?ip={self.primary_ip}&port={UDP_PORT}&pin={self.backend.session_pin}"
        self._render_qr(uri)

    def _regen_pair_code(self):
        new_pin = self.backend.regenerate_pin()
        self.pin_lbl.configure(text=new_pin)
        self._refresh_qr()

    def _toggle_require_pin(self):
        self.backend.require_pin = self.require_pin_var.get()

    def _copy_ip(self):
        self.clipboard_clear()
        self.clipboard_append(f"{self.primary_ip}:{UDP_PORT} | PIN: {self.backend.session_pin}")
        messagebox.showinfo("PlayDeck PC", f"Copied IP: {self.primary_ip}:{UDP_PORT} | PIN: {self.backend.session_pin}")

    def _on_mode_change(self):
        status = self.backend.init_virtual_pad(self.active_mode.get())
        self.mode_status_lbl.configure(
            text=status,
            fg=GREEN if ("Active" in status or "Fallback" in status) else AMBER
        )

    def refresh_diagnostics(self):
        vigem_ok = is_vigembus_installed()
        vg_pkg_ok = is_vgamepad_package_present()
        disc_ok = self.backend.disc_sock is not None
        adb_ok = shutil.which("adb") is not None

        self.diag_rows["vigem"].configure(
            text="INSTALLED" if vigem_ok else "MISSING",
            fg=GREEN if vigem_ok else ACCENT_BRIGHT
        )
        self.diag_rows["vgamepad"].configure(
            text="INSTALLED" if vg_pkg_ok else "MISSING",
            fg=GREEN if vg_pkg_ok else AMBER
        )
        self.diag_rows["wifi"].configure(
            text=f"LISTENING ({self.primary_ip})" if disc_ok else "BLOCKED",
            fg=GREEN if disc_ok else ACCENT_BRIGHT
        )
        self.diag_rows["adb"].configure(
            text="READY" if adb_ok else "NOT IN PATH",
            fg=GREEN if adb_ok else MUTED
        )

    def _install_vigembus(self):
        if is_vigembus_installed():
            messagebox.showinfo("PlayDeck PC", "ViGEmBus is already installed!")
            return
        if shutil.which("winget"):
            subprocess.Popen(["cmd", "/c", "winget install -e --id Nefarius.ViGEmBus"], creationflags=0x10)
            messagebox.showinfo("PlayDeck PC", "Launched ViGEmBus installer via winget. Re-check after install finishes.")
        else:
            webbrowser.open("https://github.com/nefarius/ViGEmBus/releases/latest")

    def _install_vgamepad(self):
        if VGAMEPAD_AVAILABLE:
            messagebox.showinfo("PlayDeck PC", "vgamepad is already bundled and ready!")
            return
        if getattr(sys, "frozen", False):
            messagebox.showwarning("PlayDeck PC", "vgamepad failed to load inside this executable.")
            return
        def worker():
            subprocess.run([sys.executable, "-m", "pip", "install", "vgamepad"], check=False)
            self.after(0, self.refresh_diagnostics)
        threading.Thread(target=worker, daemon=True).start()
        messagebox.showinfo("PlayDeck PC", "Installing `vgamepad` in the background. Click Re-Check in a few seconds.")

    def _run_adb_reverse(self):
        adb = shutil.which("adb")
        if not adb:
            messagebox.showwarning("PlayDeck PC", "ADB not found in PATH. Connect over Wi-Fi instead or install Android Platform-Tools.")
            return
        res = subprocess.run([adb, "reverse", f"tcp:{USB_TCP_PORT}", f"tcp:{USB_TCP_PORT}"], capture_output=True, text=True)
        if res.returncode == 0:
            messagebox.showinfo("PlayDeck PC", f"USB tunnel active! tcp:{USB_TCP_PORT} forwarded.")
        else:
            messagebox.showerror("PlayDeck PC", f"ADB failed:\n{res.stderr or res.stdout}")

    def _test_rumble(self):
        if not self.backend.state.connected:
            messagebox.showinfo("PlayDeck PC", "Connect your phone first to test phone vibration!")
            return
        self.backend.send_rumble(220, 180)
        self.after(300, lambda: self.backend.send_rumble(0, 0))

    def _draw_gamepad(self, s: LiveState):
        c = self.canvas
        c.delete("all")
        w = max(c.winfo_width(), 400)
        h = max(c.winfo_height(), 280)
        cx, cy = w / 2, h / 2 + 10

        # Controller silhouette box
        bw, bh = min(w * 0.82, 470), min(h * 0.72, 260)
        x0, y0, x1, y1 = cx - bw / 2, cy - bh / 2, cx + bw / 2, cy + bh / 2
        c.create_rectangle(x0, y0, x1, y1, fill="#1E1214", outline=ACCENT if s.connected else BORDER, width=2)

        # LT / RT Trigger Bars at top
        for side, val, lbl in [(-1, s.lt, "LT"), (1, s.rt, "RT")]:
            bx = cx + side * (bw * 0.28)
            by = y0 - 24
            c.create_rectangle(bx - 42, by, bx + 42, by + 16, fill="#2A181B", outline=BORDER)
            if val > 0.02:
                c.create_rectangle(bx - 42, by, bx - 42 + int(84 * val), by + 16, fill=ACCENT_BRIGHT, outline="")
            c.create_text(bx, by + 8, text=f"{lbl} {int(val*100)}%", fill=TEXT, font=("Segoe UI", 8, "bold"))

        # Bumpers LB / RB
        for mask, side, lbl in [(BTN_SHOULDER_L, -1, "LB"), (BTN_SHOULDER_R, 1, "RB")]:
            active = bool(s.buttons & mask)
            bx = cx + side * (bw * 0.28)
            by = y0 + 14
            c.create_rectangle(bx - 36, by - 10, bx + 36, by + 10, fill=ACCENT if active else "#2C1B1E", outline=BORDER)
            c.create_text(bx, by, text=lbl, fill=TEXT, font=("Segoe UI", 8, "bold"))

        # Left & Right Stick Wells
        def draw_stick(sx, sy, vx, vy, pressed, name):
            r = 38
            c.create_oval(sx - r, sy - r, sx + r, sy + r, fill="#120A0B", outline=ACCENT_BRIGHT if pressed else "#5B3238", width=2)
            c.create_line(sx - r, sy, sx + r, sy, fill="#331B1F")
            c.create_line(sx, sy - r, sx, sy + r, fill="#331B1F")
            dx, dy = sx + vx * (r - 10), sy - vy * (r - 10)
            c.create_oval(dx - 11, dy - 11, dx + 11, dy + 11, fill=ACCENT_BRIGHT if (abs(vx) > 0.05 or abs(vy) > 0.05 or pressed) else "#6B7280", outline=TEXT)
            c.create_text(sx, sy + r + 12, text=name, fill=MUTED, font=("Segoe UI", 8, "bold"))

        draw_stick(cx - bw * 0.28, cy - 10, s.lx, s.ly, bool(s.buttons & BTN_THUMB_L), "L STICK")
        draw_stick(cx + bw * 0.14, cy + 38, s.rx, s.ry, bool(s.buttons & BTN_THUMB_R), "R STICK")

        # D-Pad
        dx, dy = cx - bw * 0.14, cy + 38
        for mask, ox, oy, sym in [
            (BTN_DPAD_UP, 0, -20, "▲"),
            (BTN_DPAD_DOWN, 0, 20, "▼"),
            (BTN_DPAD_LEFT, -20, 0, "◀"),
            (BTN_DPAD_RIGHT, 20, 0, "▶"),
        ]:
            act = bool(s.buttons & mask)
            c.create_rectangle(dx + ox - 10, dy + oy - 10, dx + ox + 10, dy + oy + 10, fill=ACCENT_BRIGHT if act else "#2C1B1E", outline=BORDER)
            c.create_text(dx + ox, dy + oy, text=sym, fill=TEXT, font=("Segoe UI", 8))

        # Face Buttons (A / B / X / Y)
        fx, fy = cx + bw * 0.28, cy - 10
        for mask, ox, oy, lbl, col in [
            (BTN_A, 0, 24, "A", "#22C55E"),
            (BTN_B, 24, 0, "B", "#EF4444"),
            (BTN_X, -24, 0, "X", "#3B82F6"),
            (BTN_Y, 0, -24, "Y", "#FACC15"),
        ]:
            act = bool(s.buttons & mask)
            c.create_oval(fx + ox - 13, fy + oy - 13, fx + ox + 13, fy + oy + 13, fill=col if act else "#2A181B", outline=col, width=2)
            c.create_text(fx + ox, fy + oy, text=lbl, fill="#000000" if act else TEXT, font=("Segoe UI", 9, "bold"))

        # Center Back / Guide / Start
        for mask, ox, lbl in [(BTN_BACK, -42, "VIEW"), (BTN_GUIDE, 0, "HOME"), (BTN_START, 42, "MENU")]:
            act = bool(s.buttons & mask)
            c.create_oval(cx + ox - 14, cy - 42 - 14, cx + ox + 14, cy - 42 + 14, fill=ACCENT_BRIGHT if act else "#2C1B1E", outline=BORDER)
            c.create_text(cx + ox, cy - 42, text=lbl, fill=TEXT, font=("Segoe UI", 7, "bold"))

    def _tick(self):
        with self.backend.lock:
            snap = LiveState(**vars(self.backend.state))

        if snap.connected:
            self.conn_badge.configure(text=f"● {snap.client_label}", fg=GREEN)
        else:
            self.conn_badge.configure(text="● Waiting for phone...", fg=AMBER)

        pname = PROFILE_NAMES.get(snap.profile_id, f"Profile {snap.profile_id}")
        self.profile_lbl.configure(text=f"Active Phone Layout: {pname}")
        self.rate_lbl.configure(text=f"{snap.hz:.1f} Hz · {snap.total_packets} pkts")
        self.axes_lbl.configure(
            text=f"LX:{snap.lx:+.2f} LY:{snap.ly:+.2f} | RX:{snap.rx:+.2f} RY:{snap.ry:+.2f} | LT:{int(snap.lt*100)}% RT:{int(snap.rt*100)}%"
        )
        self._draw_gamepad(snap)
        self.after(33, self._tick)

    def _on_close(self):
        self.backend.stop()
        self.destroy()


if __name__ == "__main__":
    app = PlayDeckDesktopApp()
    app.mainloop()
