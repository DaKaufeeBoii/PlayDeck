"""
PlayDeck PC v1.3.0.0 — Desktop Receiver, Diagnostics, Multi-Player & Live Gamepad Tester
"""

from __future__ import annotations

import ctypes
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
from dataclasses import dataclass, field
from tkinter import messagebox
import webbrowser

try:
    from PIL import Image, ImageDraw, ImageTk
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
    import pystray
    PYSTRAY_AVAILABLE = True
except ImportError:
    pystray = None
    PYSTRAY_AVAILABLE = False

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
MAX_PLAYERS = 4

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

KEYBOARD_PRESETS: dict[str, dict[str, str]] = {
    "Default WASD": {
        "a": "space", "b": "backspace", "x": "j", "y": "k",
        "lb": "q", "rb": "e", "lt": "shift", "rt": "enter",
        "back": "tab", "start": "esc",
    },
    "Action / Platformer": {
        "a": "z", "b": "x", "x": "c", "y": "v",
        "lb": "a", "rb": "s", "lt": "shift", "rt": "d",
        "back": "tab", "start": "esc",
    },
    "Visual Novel / Ace Attorney": {
        "a": "enter", "b": "backspace", "x": "space", "y": "tab",
        "lb": "q", "rb": "e", "lt": "shift", "rt": "ctrl",
        "back": "f1", "start": "esc",
    },
    "Menu / Browser": {
        "a": "enter", "b": "esc", "x": "space", "y": "f",
        "lb": "page up", "rb": "page down", "lt": "ctrl", "rt": "alt",
        "back": "backspace", "start": "tab",
    },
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
    ips.sort(key=lambda x: (0 if x.startswith("192.168.") else 1 if x.startswith("10.") else 2))
    return ips or ["127.0.0.1"]


def is_vigembus_installed() -> bool:
    if sys.platform != "win32":
        return False
    if os.path.exists(r"C:\Windows\System32\drivers\ViGEmBus.sys"):
        return True
    try:
        import winreg
        with winreg.OpenKey(winreg.HKEY_LOCAL_MACHINE, r"SYSTEM\CurrentControlSet\Services\ViGEmBus"):
            return True
    except OSError:
        return False


def is_vgamepad_package_present() -> bool:
    return VGAMEPAD_AVAILABLE or (importlib.util.find_spec("vgamepad") is not None)


def is_firewall_rule_present() -> bool:
    if sys.platform != "win32":
        return True
    try:
        res = subprocess.run(
            ["netsh", "advfirewall", "firewall", "show", "rule", "name=PlayDeck PC"],
            capture_output=True, text=True, creationflags=0x08000000
        )
        return res.returncode == 0
    except Exception:
        return False


def get_startup_command() -> str:
    if getattr(sys, "frozen", False):
        return f'"{sys.executable}"'
    pyw = os.path.join(os.path.dirname(sys.executable), "pythonw.exe")
    exe = pyw if os.path.exists(pyw) else sys.executable
    return f'"{exe}" "{os.path.abspath(__file__)}"'


def is_autostart_enabled() -> bool:
    if sys.platform != "win32":
        return False
    try:
        import winreg
        with winreg.OpenKey(winreg.HKEY_CURRENT_USER, r"Software\Microsoft\Windows\CurrentVersion\Run") as key:
            winreg.QueryValueEx(key, "PlayDeckPC")
            return True
    except OSError:
        return False


def set_autostart_enabled(enabled: bool) -> bool:
    if sys.platform != "win32":
        return False
    try:
        import winreg
        with winreg.OpenKey(
            winreg.HKEY_CURRENT_USER,
            r"Software\Microsoft\Windows\CurrentVersion\Run",
            0, winreg.KEY_SET_VALUE
        ) as key:
            if enabled:
                winreg.SetValueEx(key, "PlayDeckPC", 0, winreg.REG_SZ, get_startup_command())
            else:
                try:
                    winreg.DeleteValue(key, "PlayDeckPC")
                except FileNotFoundError:
                    pass
        return True
    except OSError:
        return False


@dataclass
class LiveState:
    connected: bool = False
    client_label: str = "Slot Empty"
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
    """Zero-driver keyboard mapper supporting customizable presets."""

    def __init__(self, preset_name: str = "Default WASD"):
        self.held_keys: set[str] = set()
        self.preset_name = preset_name

    def set_preset(self, preset_name: str):
        if preset_name in KEYBOARD_PRESETS:
            self.release_all()
            self.preset_name = preset_name

    def update(self, state: LiveState):
        if not KEYBOARD_LIB_AVAILABLE:
            return
        km = KEYBOARD_PRESETS.get(self.preset_name, KEYBOARD_PRESETS["Default WASD"])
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
            desired.add(km["a"])
        if state.buttons & BTN_B:
            desired.add(km["b"])
        if state.buttons & BTN_X:
            desired.add(km["x"])
        if state.buttons & BTN_Y:
            desired.add(km["y"])
        if state.buttons & BTN_SHOULDER_L:
            desired.add(km["lb"])
        if state.buttons & BTN_SHOULDER_R:
            desired.add(km["rb"])
        if (state.buttons & BTN_TRIGGER_L_DIG) or state.lt > 0.5:
            desired.add(km["lt"])
        if (state.buttons & BTN_TRIGGER_R_DIG) or state.rt > 0.5:
            desired.add(km["rt"])
        if state.buttons & BTN_BACK:
            desired.add(km["back"])
        if state.buttons & BTN_START:
            desired.add(km["start"])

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


@dataclass
class PlayerSlot:
    index: int
    client_key: str | None = None
    client_addr: tuple[str, int] | None = None
    state: LiveState = field(default_factory=LiveState)
    virtual_pad: object | None = None
    pkt_window_count: int = 0
    pkt_window_start: float = field(default_factory=time.monotonic)
    last_ack_time: float = 0.0


class PlayDeckBackend:
    """Multi-player UDP/USB receiver, PIN authenticator, auto-discovery & virtual gamepad bridge."""

    def __init__(self):
        self.slots = [PlayerSlot(index=i) for i in range(MAX_PLAYERS)]
        self.lock = threading.Lock()
        self.running = False
        self.mode = "xbox"  # xbox | ds4 | keyboard | monitor
        self.pad_error: str | None = None
        self.kb_mapper = KeyboardFallbackMapper()
        self.udp_sock: socket.socket | None = None
        self.disc_sock: socket.socket | None = None
        self.tcp_sock: socket.socket | None = None
        self.tcp_conn: socket.socket | None = None
        self.session_pin: str = self.regenerate_pin()
        self.require_pin: bool = True
        self.authorized_ips: set[str] = {"127.0.0.1"}
        self.on_player_connected_cb = None

    def regenerate_pin(self) -> str:
        self.session_pin = secrets.token_hex(3).upper()
        self.authorized_ips = {"127.0.0.1"}
        return self.session_pin

    def _create_pad_for_slot(self, slot: PlayerSlot):
        if self.mode in ("keyboard", "monitor") or not VGAMEPAD_AVAILABLE or not is_vigembus_installed():
            return None
        try:
            if self.mode == "ds4":
                pad = vg.VDS4Gamepad()
                pad.register_notification(
                    callback_function=lambda c, t, lm, sm, lb, ud, s=slot: self.send_rumble_slot(s, lm, sm)
                )
                return pad
            pad = vg.VX360Gamepad()
            pad.register_notification(
                callback_function=lambda c, t, lm, sm, ln, ud, s=slot: self.send_rumble_slot(s, lm, sm)
            )
            return pad
        except Exception as e:
            self.pad_error = str(e)
            return None

    def init_virtual_pad(self, mode: str) -> str:
        self.mode = mode
        self.kb_mapper.release_all()
        self.pad_error = None
        for slot in self.slots:
            slot.virtual_pad = None

        if mode in ("keyboard", "monitor"):
            return "Keyboard Fallback active (zero driver)" if mode == "keyboard" else "Tester Monitor active"
        if not VGAMEPAD_AVAILABLE:
            self.pad_error = "vgamepad package missing"
            return self.pad_error
        if not is_vigembus_installed():
            self.pad_error = "ViGEmBus driver missing"
            return self.pad_error

        # Pre-create Player 1 slot immediately; Players 2-4 lazily create when connected
        self.slots[0].virtual_pad = self._create_pad_for_slot(self.slots[0])
        if self.slots[0].virtual_pad is None:
            return f"Gamepad init error: {self.pad_error or 'unknown'}"
        return "Virtual DualShock 4 Active (4-Player Ready)" if mode == "ds4" else "Virtual Xbox 360 Active (4-Player Ready)"

    def send_rumble_slot(self, slot: PlayerSlot, large_motor: int, small_motor: int):
        pkt = b"URMB" + bytes([large_motor & 0xFF, small_motor & 0xFF])
        if slot.client_key == "usb" and self.tcp_conn:
            try:
                self.tcp_conn.sendall(pkt)
            except Exception:
                pass
        elif self.udp_sock and slot.client_addr:
            try:
                self.udp_sock.sendto(pkt, slot.client_addr)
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
                self._process_packet(data, f"Wi-Fi · {addr[0]}", client_key=addr[0], client_addr=addr)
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
                    conn, _ = srv.accept()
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
                            self._process_packet(buf[:41], "USB Wired · 127.0.0.1", client_key="usb")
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

    def _assign_slot(self, client_key: str) -> PlayerSlot | None:
        for slot in self.slots:
            if slot.client_key == client_key:
                return slot
        for slot in self.slots:
            if slot.client_key is None or not slot.state.connected:
                slot.client_key = client_key
                return slot
        return None

    def _check_idle(self):
        now = time.monotonic()
        with self.lock:
            for slot in self.slots:
                if slot.state.connected and (now - slot.state.last_packet_time > 2.5):
                    slot.state.connected = False
                    slot.state.hz = 0.0
                    slot.state.client_label = "Slot Empty"
                    slot.client_key = None
                    if slot.index == 0:
                        self.kb_mapper.release_all()

    def _process_packet(self, data: bytes, label: str, client_key: str = "wifi", client_addr=None):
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

        try:
            _, _, profile, seq, buttons, lx, ly, rx, ry, lt, rt, tx, ty, tflags, *_ = struct.unpack(
                "<4sBBIIhhhhBBhhBhhhhhh", data[:41]
            )
        except Exception:
            return

        now = time.monotonic()
        newly_connected = False
        with self.lock:
            slot = self._assign_slot(client_key)
            if slot is None:
                return
            if not slot.state.connected:
                newly_connected = True
            if client_addr:
                slot.client_addr = client_addr
                if now - slot.last_ack_time >= 0.25 and self.udp_sock:
                    slot.last_ack_time = now
                    try:
                        self.udp_sock.sendto(struct.pack("<4sI", b"UACK", seq), client_addr)
                    except Exception:
                        pass

            slot.pkt_window_count += 1
            elapsed = now - slot.pkt_window_start
            if elapsed >= 0.5:
                slot.state.hz = slot.pkt_window_count / elapsed
                slot.pkt_window_count = 0
                slot.pkt_window_start = now

            slot.state.connected = True
            slot.state.client_label = label
            slot.state.profile_id = profile
            slot.state.buttons = buttons
            slot.state.lx = max(-1.0, min(1.0, lx / 32767.0))
            slot.state.ly = max(-1.0, min(1.0, ly / 32767.0))
            slot.state.rx = max(-1.0, min(1.0, rx / 32767.0))
            slot.state.ry = max(-1.0, min(1.0, ry / 32767.0))
            slot.state.lt = 1.0 if (buttons & BTN_TRIGGER_L_DIG) else lt / 255.0
            slot.state.rt = 1.0 if (buttons & BTN_TRIGGER_R_DIG) else rt / 255.0
            slot.state.tx = tx / 32767.0
            slot.state.ty = ty / 32767.0
            slot.state.touch_active = bool(tflags & 1)
            slot.state.total_packets += 1
            slot.state.last_packet_time = now
            snap = LiveState(**vars(slot.state))

            if slot.virtual_pad is None and self.mode in ("xbox", "ds4"):
                slot.virtual_pad = self._create_pad_for_slot(slot)
            pad = slot.virtual_pad

        if newly_connected and self.on_player_connected_cb:
            self.on_player_connected_cb(slot.index + 1, label)

        if self.mode == "keyboard" and slot.index == 0:
            self.kb_mapper.update(snap)
        elif pad is not None:
            self._apply_vigem(pad, profile, buttons, lx, ly, rx, ry, lt, rt)

    def _apply_vigem(self, pad, profile, buttons, lx, ly, rx, ry, lt, rt):
        if profile == 2:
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
        self.title("PlayDeck PC v1.3.0.0 — Receiver, Multi-Player & Diagnostics")
        self.geometry("1060x700")
        self.minsize(960, 640)
        self.configure(bg=BG_DARK)

        self.backend = PlayDeckBackend()
        self.backend.on_player_connected_cb = self._on_player_connected
        self.backend.start()

        if VGAMEPAD_AVAILABLE and is_vigembus_installed():
            self.active_mode = tk.StringVar(value="xbox")
        elif KEYBOARD_LIB_AVAILABLE:
            self.active_mode = tk.StringVar(value="keyboard")
        else:
            self.active_mode = tk.StringVar(value="monitor")
        self.driver_status_text = self.backend.init_virtual_pad(self.active_mode.get())

        self.selected_slot = 0
        self.kb_preset_var = tk.StringVar(value="Default WASD")
        self.autostart_var = tk.BooleanVar(value=is_autostart_enabled())
        self.tray_icon = None
        self.qr_photo = None

        self._build_ui()
        self.refresh_diagnostics()
        self._tick()
        self.protocol("WM_DELETE_WINDOW", self._on_close)

    def _build_ui(self):
        header = tk.Frame(self, bg=BG_PANEL, height=58, highlightbackground=BORDER, highlightthickness=1)
        header.pack(fill="x", padx=14, pady=(12, 8))
        header.pack_propagate(False)

        tk.Label(
            header, text="PLAYDECK PC", fg=ACCENT_BRIGHT, bg=BG_PANEL,
            font=("Segoe UI", 14, "bold")
        ).pack(side="left", padx=(16, 8))
        tk.Label(
            header, text="v1.3.0.0 · 4-Player Receiver · QR Security · Live Tester",
            fg=MUTED, bg=BG_PANEL, font=("Segoe UI", 10)
        ).pack(side="left")

        if PYSTRAY_AVAILABLE and PIL_AVAILABLE:
            self._btn(header, "Minimize to Tray", self._hide_to_tray, bg="#372024").pack(side="right", padx=(0, 12))

        self.conn_badge = tk.Label(
            header, text="● 0/4 Players Connected", fg=AMBER, bg=BG_CARD,
            font=("Segoe UI", 10, "bold"), padx=12, pady=5
        )
        self.conn_badge.pack(side="right", padx=10)

        body = tk.Frame(self, bg=BG_DARK)
        body.pack(fill="both", expand=True, padx=14, pady=(0, 14))
        body.columnconfigure(0, weight=1, minsize=360)
        body.columnconfigure(1, weight=2, minsize=540)
        body.rowconfigure(0, weight=1)

        left_col = tk.Frame(body, bg=BG_DARK)
        left_col.grid(row=0, column=0, sticky="nsew", padx=(0, 10))
        right_col = tk.Frame(body, bg=BG_DARK)
        right_col.grid(row=0, column=1, sticky="nsew")

        # 1. Pairing + QR + PIN
        pair_card = self._make_card(left_col, "1. PAIR PHONE (QR / WI-FI / USB)")
        pair_card.pack(fill="x", pady=(0, 8))

        ips = get_local_ips()
        self.primary_ip = ips[0]
        self.require_pin_var = tk.BooleanVar(value=True)

        qr_row = tk.Frame(pair_card, bg=BG_CARD)
        qr_row.pack(fill="x", padx=12, pady=(2, 6))

        self.qr_label = tk.Label(qr_row, bg="#FFFFFF", width=112, height=112)
        self.qr_label.pack(side="left", padx=(0, 12))

        ip_info = tk.Frame(qr_row, bg=BG_CARD)
        ip_info.pack(side="left", fill="both", expand=True)
        tk.Label(ip_info, text="PC IP Address", fg=MUTED, bg=BG_CARD, font=("Segoe UI", 8)).pack(anchor="w")
        tk.Label(
            ip_info, text=f"{self.primary_ip}:{UDP_PORT}", fg=TEXT, bg=BG_CARD,
            font=("Consolas", 11, "bold")
        ).pack(anchor="w", pady=(0, 3))

        tk.Label(ip_info, text="Session Pair PIN (New Each Run)", fg=MUTED, bg=BG_CARD, font=("Segoe UI", 8)).pack(anchor="w")
        self.pin_lbl = tk.Label(
            ip_info, text=self.backend.session_pin, fg=ACCENT_BRIGHT, bg=BG_CARD,
            font=("Consolas", 15, "bold")
        )
        self.pin_lbl.pack(anchor="w", pady=(0, 2))

        tk.Checkbutton(
            ip_info, text="Require PIN for new phones", variable=self.require_pin_var,
            command=self._toggle_require_pin, fg="#D1D5DB", bg=BG_CARD,
            selectcolor=BG_DARK, activebackground=BG_CARD, activeforeground=TEXT,
            font=("Segoe UI", 8)
        ).pack(anchor="w")

        self._refresh_qr()

        btn_row = tk.Frame(pair_card, bg=BG_CARD)
        btn_row.pack(fill="x", padx=12, pady=(0, 8))
        self._btn(btn_row, "New PIN / QR", self._regen_pair_code, bg=ACCENT).pack(side="left", fill="x", expand=True, padx=(0, 5))
        self._btn(btn_row, "Copy IP+PIN", self._copy_ip, bg="#372024").pack(side="left", fill="x", expand=True, padx=(0, 5))
        self._btn(btn_row, "ADB USB", self._run_adb_reverse, bg="#372024").pack(side="left", fill="x", expand=True)

        # 2. Controller Emulation & Keyboard Preset
        mode_card = self._make_card(left_col, "2. CONTROLLER MODE & KEYMAP")
        mode_card.pack(fill="x", pady=(0, 8))

        modes = [
            ("Xbox 360 (XInput · Players 1–4)", "xbox"),
            ("PlayStation DualShock 4 (Players 1–4)", "ds4"),
            ("Keyboard Fallback (Zero Driver)", "keyboard"),
            ("Tester Monitor Only", "monitor"),
        ]
        for text, val in modes:
            tk.Radiobutton(
                mode_card, text=text, variable=self.active_mode, value=val,
                command=self._on_mode_change,
                fg=TEXT, bg=BG_CARD, selectcolor=BG_DARK,
                activebackground=BG_CARD, activeforeground=ACCENT_BRIGHT,
                font=("Segoe UI", 9, "bold")
            ).pack(anchor="w", padx=12, pady=1)

        preset_row = tk.Frame(mode_card, bg=BG_CARD)
        preset_row.pack(fill="x", padx=12, pady=(4, 2))
        tk.Label(preset_row, text="KB Preset:", fg=MUTED, bg=BG_CARD, font=("Segoe UI", 8)).pack(side="left")
        preset_menu = tk.OptionMenu(
            preset_row, self.kb_preset_var, *KEYBOARD_PRESETS.keys(),
            command=lambda p: self.backend.kb_mapper.set_preset(p)
        )
        preset_menu.configure(bg="#372024", fg=TEXT, highlightthickness=0, bd=0, font=("Segoe UI", 8, "bold"))
        preset_menu.pack(side="left", padx=8)

        self.mode_status_lbl = tk.Label(
            mode_card, text=self.driver_status_text, fg=AMBER, bg=BG_CARD,
            font=("Segoe UI", 8)
        )
        self.mode_status_lbl.pack(anchor="w", padx=14, pady=(2, 8))

        # 3. System Check & Firewall + Startup
        diag_card = self._make_card(left_col, "3. SYSTEM CHECK & STARTUP")
        diag_card.pack(fill="both", expand=True)

        self.diag_rows: dict[str, tk.Label] = {}
        for key, label in [
            ("vigem", "ViGEmBus Driver (XInput)"),
            ("vgamepad", "vgamepad Bridge"),
            ("firewall", "Windows Firewall (UDP 27960-1)"),
            ("wifi", "Wi-Fi Discovery (27961)"),
            ("adb", "ADB USB Tool"),
        ]:
            row = tk.Frame(diag_card, bg=BG_CARD)
            row.pack(fill="x", padx=12, pady=2)
            tk.Label(row, text=label, fg="#D1D5DB", bg=BG_CARD, font=("Segoe UI", 8)).pack(side="left")
            status_lbl = tk.Label(row, text="Checking...", fg=MUTED, bg=BG_CARD, font=("Segoe UI", 8, "bold"))
            status_lbl.pack(side="right")
            self.diag_rows[key] = status_lbl

        tk.Checkbutton(
            diag_card, text="Start PlayDeck PC automatically with Windows",
            variable=self.autostart_var, command=self._toggle_autostart,
            fg="#D1D5DB", bg=BG_CARD, selectcolor=BG_DARK,
            activebackground=BG_CARD, activeforeground=TEXT, font=("Segoe UI", 8)
        ).pack(anchor="w", padx=10, pady=(4, 2))

        fix_row = tk.Frame(diag_card, bg=BG_CARD)
        fix_row.pack(fill="x", padx=12, pady=(4, 8))
        self._btn(fix_row, "Install ViGEm", self._install_vigembus, bg=ACCENT).pack(side="left", fill="x", expand=True, padx=(0, 4))
        self._btn(fix_row, "Allow Firewall", self._add_firewall_rule, bg="#372024").pack(side="left", fill="x", expand=True, padx=(0, 4))
        self._btn(fix_row, "Re-Check", self.refresh_diagnostics, bg="#372024").pack(side="left")

        # --- RIGHT COLUMN: Multi-Player Slot Switcher & Live Gamepad Tester ---
        tester_card = self._make_card(right_col, "LIVE 4-PLAYER GAMEPAD TESTER & DIAGNOSTICS")
        tester_card.pack(fill="both", expand=True)

        slot_bar = tk.Frame(tester_card, bg=BG_CARD)
        slot_bar.pack(fill="x", padx=14, pady=(2, 4))
        self.slot_buttons: list[tk.Button] = []
        for idx in range(MAX_PLAYERS):
            b = tk.Button(
                slot_bar, text=f"P{idx+1}: Empty",
                command=lambda i=idx: self._select_slot(i),
                bg=ACCENT if idx == 0 else "#372024", fg=TEXT,
                relief="flat", bd=0, padx=8, pady=4, cursor="hand2",
                font=("Segoe UI", 8, "bold")
            )
            b.pack(side="left", fill="x", expand=True, padx=(0, 5 if idx < MAX_PLAYERS - 1 else 0))
            self.slot_buttons.append(b)

        top_stats = tk.Frame(tester_card, bg=BG_CARD)
        top_stats.pack(fill="x", padx=14, pady=(4, 4))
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
        tk.Label(card, text=title, fg=ACCENT_BRIGHT, bg=BG_CARD, font=("Segoe UI", 9, "bold")).pack(anchor="w", padx=12, pady=(8, 4))
        return card

    def _btn(self, parent, text: str, cmd, bg: str) -> tk.Button:
        return tk.Button(
            parent, text=text, command=cmd, bg=bg, fg=TEXT,
            activebackground=ACCENT_BRIGHT, activeforeground=TEXT,
            relief="flat", bd=0, padx=9, pady=5, cursor="hand2",
            font=("Segoe UI", 8, "bold")
        )

    def _select_slot(self, idx: int):
        self.selected_slot = idx

    def _render_qr(self, data: str):
        if SEGNO_AVAILABLE and PIL_AVAILABLE:
            qr = segno.make(data)
            buf = io.BytesIO()
            qr.save(buf, kind="png", scale=4, border=2)
            buf.seek(0)
            img = Image.open(buf).resize((112, 112), Image.Resampling.NEAREST)
            self.qr_photo = ImageTk.PhotoImage(img)
            self.qr_label.configure(image=self.qr_photo)
        else:
            self.qr_label.configure(text="QR\nReady", fg="#111111", font=("Segoe UI", 10, "bold"))

    def _refresh_qr(self):
        self._render_qr(f"playdeck://pair?ip={self.primary_ip}&port={UDP_PORT}&pin={self.backend.session_pin}")

    def _regen_pair_code(self):
        new_pin = self.backend.regenerate_pin()
        self.pin_lbl.configure(text=new_pin)
        self._refresh_qr()

    def _toggle_require_pin(self):
        self.backend.require_pin = self.require_pin_var.get()

    def _toggle_autostart(self):
        ok = set_autostart_enabled(self.autostart_var.get())
        if not ok:
            self.autostart_var.set(is_autostart_enabled())
            messagebox.showwarning("PlayDeck PC", "Could not update Windows Startup registry key.")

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
        fw_ok = is_firewall_rule_present()
        disc_ok = self.backend.disc_sock is not None
        adb_ok = shutil.which("adb") is not None

        self.diag_rows["vigem"].configure(text="INSTALLED" if vigem_ok else "MISSING", fg=GREEN if vigem_ok else ACCENT_BRIGHT)
        self.diag_rows["vgamepad"].configure(text="BUNDLED/OK" if vg_pkg_ok else "MISSING", fg=GREEN if vg_pkg_ok else AMBER)
        self.diag_rows["firewall"].configure(text="ALLOWED" if fw_ok else "NOT SET", fg=GREEN if fw_ok else AMBER)
        self.diag_rows["wifi"].configure(text=f"LISTENING ({self.primary_ip})" if disc_ok else "BLOCKED", fg=GREEN if disc_ok else ACCENT_BRIGHT)
        self.diag_rows["adb"].configure(text="READY" if adb_ok else "NOT IN PATH", fg=GREEN if adb_ok else MUTED)

    def _install_vigembus(self):
        if is_vigembus_installed():
            messagebox.showinfo("PlayDeck PC", "ViGEmBus is already installed!")
            return
        if shutil.which("winget"):
            subprocess.Popen(["cmd", "/c", "winget install -e --id Nefarius.ViGEmBus"], creationflags=0x10)
            messagebox.showinfo("PlayDeck PC", "Launched ViGEmBus installer via winget. Click Re-Check after install.")
        else:
            webbrowser.open("https://github.com/nefarius/ViGEmBus/releases/latest")

    def _add_firewall_rule(self):
        if sys.platform != "win32":
            return
        cmd = 'advfirewall firewall add rule name="PlayDeck PC" dir=in action=allow protocol=UDP localport=27960-27961'
        ctypes.windll.shell32.ShellExecuteW(None, "runas", "netsh", cmd, None, 1)
        self.after(2000, self.refresh_diagnostics)

    def _run_adb_reverse(self):
        adb = shutil.which("adb")
        if not adb:
            messagebox.showwarning("PlayDeck PC", "ADB not found in PATH. Use Wi-Fi pairing instead.")
            return
        res = subprocess.run([adb, "reverse", f"tcp:{USB_TCP_PORT}", f"tcp:{USB_TCP_PORT}"], capture_output=True, text=True)
        if res.returncode == 0:
            messagebox.showinfo("PlayDeck PC", f"USB tunnel active! tcp:{USB_TCP_PORT} forwarded.")
        else:
            messagebox.showerror("PlayDeck PC", f"ADB failed:\n{res.stderr or res.stdout}")

    def _test_rumble(self):
        slot = self.backend.slots[self.selected_slot]
        if not slot.state.connected:
            messagebox.showinfo("PlayDeck PC", f"Player {self.selected_slot + 1} is not connected!")
            return
        self.backend.send_rumble_slot(slot, 220, 180)
        self.after(300, lambda s=slot: self.backend.send_rumble_slot(s, 0, 0))

    def _on_player_connected(self, player_num: int, label: str):
        if self.tray_icon:
            try:
                self.tray_icon.notify(f"Player {player_num} connected ({label})", "PlayDeck PC")
            except Exception:
                pass

    def _build_tray_image(self):
        img = Image.new("RGB", (64, 64), BG_DARK)
        d = ImageDraw.Draw(img)
        d.rounded_rectangle([6, 14, 58, 50], radius=12, fill=ACCENT, outline="#FFFFFF", width=2)
        d.ellipse([15, 24, 27, 36], fill="#FFFFFF")
        d.ellipse([39, 24, 51, 36], fill="#FFFFFF")
        return img

    def _hide_to_tray(self):
        if not (PYSTRAY_AVAILABLE and PIL_AVAILABLE):
            return
        self.withdraw()
        if self.tray_icon is None:
            menu = pystray.Menu(
                pystray.MenuItem("Show PlayDeck PC", lambda: self.after(0, self._restore_from_tray), default=True),
                pystray.MenuItem("New PIN / QR", lambda: self.after(0, self._regen_pair_code)),
                pystray.MenuItem("Exit", lambda: self.after(0, self._on_close)),
            )
            self.tray_icon = pystray.Icon("PlayDeckPC", self._build_tray_image(), "PlayDeck PC", menu)
            threading.Thread(target=self.tray_icon.run, daemon=True).start()

    def _restore_from_tray(self):
        if self.tray_icon:
            try:
                self.tray_icon.stop()
            except Exception:
                pass
            self.tray_icon = None
        self.deiconify()
        self.lift()

    def _draw_gamepad(self, s: LiveState):
        c = self.canvas
        c.delete("all")
        w = max(c.winfo_width(), 400)
        h = max(c.winfo_height(), 280)
        cx, cy = w / 2, h / 2 + 10

        bw, bh = min(w * 0.82, 470), min(h * 0.72, 260)
        x0, y0, x1, y1 = cx - bw / 2, cy - bh / 2, cx + bw / 2, cy + bh / 2
        c.create_rectangle(x0, y0, x1, y1, fill="#1E1214", outline=ACCENT if s.connected else BORDER, width=2)

        for side, val, lbl in [(-1, s.lt, "LT"), (1, s.rt, "RT")]:
            bx = cx + side * (bw * 0.28)
            by = y0 - 24
            c.create_rectangle(bx - 42, by, bx + 42, by + 16, fill="#2A181B", outline=BORDER)
            if val > 0.02:
                c.create_rectangle(bx - 42, by, bx - 42 + int(84 * val), by + 16, fill=ACCENT_BRIGHT, outline="")
            c.create_text(bx, by + 8, text=f"{lbl} {int(val*100)}%", fill=TEXT, font=("Segoe UI", 8, "bold"))

        for mask, side, lbl in [(BTN_SHOULDER_L, -1, "LB"), (BTN_SHOULDER_R, 1, "RB")]:
            active = bool(s.buttons & mask)
            bx = cx + side * (bw * 0.28)
            by = y0 + 14
            c.create_rectangle(bx - 36, by - 10, bx + 36, by + 10, fill=ACCENT if active else "#2C1B1E", outline=BORDER)
            c.create_text(bx, by, text=lbl, fill=TEXT, font=("Segoe UI", 8, "bold"))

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

        for mask, ox, lbl in [(BTN_BACK, -42, "VIEW"), (BTN_GUIDE, 0, "HOME"), (BTN_START, 42, "MENU")]:
            act = bool(s.buttons & mask)
            c.create_oval(cx + ox - 14, cy - 42 - 14, cx + ox + 14, cy - 42 + 14, fill=ACCENT_BRIGHT if act else "#2C1B1E", outline=BORDER)
            c.create_text(cx + ox, cy - 42, text=lbl, fill=TEXT, font=("Segoe UI", 7, "bold"))

    def _tick(self):
        connected_count = 0
        snaps: list[LiveState] = []
        with self.backend.lock:
            for slot in self.backend.slots:
                st = LiveState(**vars(slot.state))
                snaps.append(st)
                if st.connected:
                    connected_count += 1

        if connected_count > 0:
            self.conn_badge.configure(text=f"● {connected_count}/4 Players Connected", fg=GREEN)
        else:
            self.conn_badge.configure(text="● 0/4 Players Connected", fg=AMBER)

        for idx, btn in enumerate(self.slot_buttons):
            st = snaps[idx]
            is_sel = idx == self.selected_slot
            tag = "Active" if st.connected else "Empty"
            btn.configure(
                text=f"P{idx+1}: {tag}",
                bg=ACCENT if is_sel else ("#14532D" if st.connected else "#372024")
            )

        snap = snaps[self.selected_slot]
        pname = PROFILE_NAMES.get(snap.profile_id, f"Profile {snap.profile_id}")
        self.profile_lbl.configure(text=f"Player {self.selected_slot + 1} · {pname} ({snap.client_label})")
        self.rate_lbl.configure(text=f"{snap.hz:.1f} Hz · {snap.total_packets} pkts")
        self.axes_lbl.configure(
            text=f"LX:{snap.lx:+.2f} LY:{snap.ly:+.2f} | RX:{snap.rx:+.2f} RY:{snap.ry:+.2f} | LT:{int(snap.lt*100)}% RT:{int(snap.rt*100)}%"
        )
        self._draw_gamepad(snap)
        self.after(33, self._tick)

    def _on_close(self):
        if self.tray_icon:
            try:
                self.tray_icon.stop()
            except Exception:
                pass
        self.backend.stop()
        self.destroy()


if __name__ == "__main__":
    app = PlayDeckDesktopApp()
    app.mainloop()
