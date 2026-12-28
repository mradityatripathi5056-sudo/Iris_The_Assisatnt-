#!/usr/bin/env python3
"""
Gabbar Laptop Agent
Phone + laptop dono se Windows laptop control karne wala local agent.
Sirf Python standard library use karta hai - koi pip install nahi chahiye.
"""
import base64
import csv
import ctypes
import io
import json
import os
import platform
import re
import secrets
import shutil
import socket
import string
import subprocess
import sys
import tempfile
import threading
import time
import urllib.parse
import urllib.request
import webbrowser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

APP_NAME = "Gabbar Laptop Agent"
VERSION = "2.0.0"
BASE_DIR = Path(__file__).resolve().parent
CONFIG_PATH = BASE_DIR / "config.json"
LOG_PATH = BASE_DIR / "gabbar.log"
IS_WINDOWS = os.name == "nt"
PENDING = {}
PENDING_LOCK = threading.Lock()

# pythonw se chale to console nahi hota, log file me likho
try:
    if sys.stdout is None or sys.stderr is None:
        _log = open(LOG_PATH, "a", encoding="utf-8", buffering=1)
        sys.stdout = _log
        sys.stderr = _log
except Exception:
    pass


def load_config():
    cfg = {"port": 8765, "token": "", "gemini_api_key": "", "gemini_model": "gemini-2.5-flash",
           "screen_reader": True, "screen_read_seconds": 4, "wake_word": "gabbar",
           "code_words": {}}
    if CONFIG_PATH.exists():
        try:
            cfg.update(json.loads(CONFIG_PATH.read_text(encoding="utf-8")))
        except Exception:
            pass
    if not cfg.get("token"):
        alphabet = string.ascii_uppercase + string.digits
        cfg["token"] = "".join(secrets.choice(alphabet) for _ in range(12))
        save_config(cfg)
    return cfg


def save_config(cfg):
    CONFIG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")


CONFIG = load_config()
PORT = int(CONFIG.get("port", 8765))
TOKEN = str(CONFIG.get("token", ""))

IMPORTANT_ACTIONS = {
    "shutdown", "restart", "sleep", "hibernate", "close_app", "kill_process",
    "delete_path", "install_app", "run_command", "empty_recycle_bin",
}
IMPORTANT_COMMAND_RE = re.compile(
    r"(format\s+[a-z]:|remove-item.*-recurse|rm\s+-rf|del\s+/[sq]|rd\s+/s|"
    r"reg\s+delete|bcdedit|diskpart|shutdown|restart-computer|stop-computer|"
    r"clear-recyclebin|net\s+user|takeown|icacls.*grant)",
    re.I,
)

APPS = {
    "chrome": "chrome", "google chrome": "chrome", "edge": "msedge",
    "microsoft edge": "msedge", "firefox": "firefox", "notepad": "notepad",
    "calculator": "calc", "calc": "calc", "paint": "mspaint",
    "explorer": "explorer", "file explorer": "explorer", "files": "explorer",
    "settings": "ms-settings:", "control panel": "control", "cmd": "cmd",
    "command prompt": "cmd", "powershell": "powershell", "terminal": "wt",
    "windows terminal": "wt", "task manager": "taskmgr", "word": "winword",
    "excel": "excel", "powerpoint": "powerpnt", "vs code": "code",
    "vscode": "code", "visual studio code": "code", "spotify": "spotify",
    "whatsapp": "whatsapp:", "telegram": "telegram", "vlc": "vlc",
    "camera": "microsoft.windows.camera:", "photos": "ms-photos:",
    "store": "ms-windows-store:", "microsoft store": "ms-windows-store:",
    "snipping tool": "snippingtool", "wordpad": "write", "clock": "ms-clock:",
    "calendar": "outlookcal:", "mail": "outlookmail:", "teams": "msteams",
    "zoom": "zoom", "discord": "discord", "obs": "obs64",
}
PROCESS_NAMES = {
    "chrome": "chrome.exe", "edge": "msedge.exe", "firefox": "firefox.exe",
    "notepad": "notepad.exe", "word": "WINWORD.EXE", "excel": "EXCEL.EXE",
    "powerpoint": "POWERPNT.EXE", "vs code": "Code.exe", "vscode": "Code.exe",
    "spotify": "Spotify.exe", "vlc": "vlc.exe", "discord": "Discord.exe",
    "telegram": "Telegram.exe", "whatsapp": "WhatsApp.exe", "zoom": "Zoom.exe",
    "teams": "ms-teams.exe", "obs": "obs64.exe",
}
FOLDERS = {
    "desktop": Path.home() / "Desktop",
    "downloads": Path.home() / "Downloads",
    "download": Path.home() / "Downloads",
    "documents": Path.home() / "Documents",
    "document": Path.home() / "Documents",
    "pictures": Path.home() / "Pictures",
    "photos folder": Path.home() / "Pictures",
    "music": Path.home() / "Music",
    "videos": Path.home() / "Videos",
    "home": Path.home(),
    "c drive": Path("C:/"), "d drive": Path("D:/"), "e drive": Path("E:/"),
}
VK = {
    "enter": 0x0D, "tab": 0x09, "esc": 0x1B, "escape": 0x1B, "space": 0x20,
    "backspace": 0x08, "delete": 0x2E, "home": 0x24, "end": 0x23,
    "pageup": 0x21, "pagedown": 0x22, "up": 0x26, "down": 0x28,
    "left": 0x25, "right": 0x27, "ctrl": 0x11, "control": 0x11,
    "alt": 0x12, "shift": 0x10, "win": 0x5B, "windows": 0x5B,
    "f1": 0x70, "f2": 0x71, "f3": 0x72, "f4": 0x73, "f5": 0x74, "f6": 0x75,
    "f7": 0x76, "f8": 0x77, "f9": 0x78, "f10": 0x79, "f11": 0x7A, "f12": 0x7B,
    "volumeup": 0xAF, "volumedown": 0xAE, "volumemute": 0xAD,
    "playpause": 0xB3, "nexttrack": 0xB0, "prevtrack": 0xB1, "stopmedia": 0xB2,
    "`": 0xC0, "/": 0xBF, "=": 0xBB, "-": 0xBD, "+": 0xBB, ".": 0xBE, ",": 0xBC,
}


def ps(script, timeout=30):
    """PowerShell chalao, output wapas do."""
    if not IS_WINDOWS:
        return False, "Ye action sirf Windows laptop par chalega."
    try:
        r = subprocess.run(
            ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", script],
            capture_output=True, text=True, timeout=timeout,
            creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0),
        )
        out = (r.stdout or "").strip()
        err = (r.stderr or "").strip()
        return r.returncode == 0, out or err
    except subprocess.TimeoutExpired:
        return False, "Command time par khatm nahi hua (timeout)."
    except Exception as e:
        return False, str(e)


def ps_quote(text):
    return "'" + str(text).replace("'", "''") + "'"


def press_vk(code):
    if not IS_WINDOWS:
        return False
    ctypes.windll.user32.keybd_event(code, 0, 0, 0)
    time.sleep(0.03)
    ctypes.windll.user32.keybd_event(code, 0, 2, 0)
    return True


def press_combo(keys):
    if not IS_WINDOWS:
        return False, "Sirf Windows par chalega."
    codes = []
    for k in keys:
        k = k.strip().lower()
        if k in VK:
            codes.append(VK[k])
        elif len(k) == 1:
            codes.append(ord(k.upper()))
        else:
            return False, f"Key samajh nahi aayi: {k}"
    u32 = ctypes.windll.user32
    for c in codes:
        u32.keybd_event(c, 0, 0, 0)
        time.sleep(0.03)
    for c in reversed(codes):
        u32.keybd_event(c, 0, 2, 0)
    return True, "Key dab gayi: " + "+".join(keys)


def mouse_click(button="left", double=False):
    if not IS_WINDOWS:
        return False, "Sirf Windows par chalega."
    u32 = ctypes.windll.user32
    down, up = (0x0002, 0x0004) if button == "left" else (0x0008, 0x0010)
    for _ in range(2 if double else 1):
        u32.mouse_event(down, 0, 0, 0, 0)
        time.sleep(0.04)
        u32.mouse_event(up, 0, 0, 0, 0)
        time.sleep(0.08)
    return True, "Click ho gaya."


def mouse_move(dx=0, dy=0, x=None, y=None):
    if not IS_WINDOWS:
        return False, "Sirf Windows par chalega."
    u32 = ctypes.windll.user32
    if x is not None and y is not None:
        u32.SetCursorPos(int(x), int(y))
    else:
        class POINT(ctypes.Structure):
            _fields_ = [("x", ctypes.c_long), ("y", ctypes.c_long)]
        pt = POINT()
        u32.GetCursorPos(ctypes.byref(pt))
        u32.SetCursorPos(pt.x + int(dx), pt.y + int(dy))
    return True, "Mouse move ho gaya."


def screen_size():
    if IS_WINDOWS:
        u32 = ctypes.windll.user32
        return u32.GetSystemMetrics(0), u32.GetSystemMetrics(1)
    return 1920, 1080


def take_screenshot():
    if not IS_WINDOWS:
        return None, "Screenshot sirf Windows laptop par milega."
    path = Path(tempfile.gettempdir()) / "gabbar_screen.png"
    script = (
        "Add-Type -AssemblyName System.Windows.Forms,System.Drawing; "
        "$b=[System.Windows.Forms.SystemInformation]::VirtualScreen; "
        "$bmp=New-Object System.Drawing.Bitmap $b.Width,$b.Height; "
        "$g=[System.Drawing.Graphics]::FromImage($bmp); "
        "$g.CopyFromScreen($b.Left,$b.Top,0,0,$bmp.Size); "
        f"$bmp.Save({ps_quote(str(path))},[System.Drawing.Imaging.ImageFormat]::Png); "
        "$g.Dispose(); $bmp.Dispose()"
    )
    ok, msg = ps(script, timeout=20)
    if not ok or not path.exists():
        return None, msg or "Screenshot nahi ban paya."
    return path.read_bytes(), "Screenshot ready hai."


def local_ips():
    ips = []
    try:
        for info in socket.getaddrinfo(socket.gethostname(), None, socket.AF_INET):
            ip = info[4][0]
            if ip not in ips and not ip.startswith("127."):
                ips.append(ip)
    except Exception:
        pass
    # Tailscale IP (100.x) pehle dikhao - kahin se bhi chalega
    ips.sort(key=lambda ip: (0 if ip.startswith("100.") else 1, ip))
    return ips


def system_status(include_token=False):
    total, used, free = shutil.disk_usage(str(Path.home()))
    data = {
        "app": APP_NAME, "version": VERSION, "computer": socket.gethostname(),
        "os": f"{platform.system()} {platform.release()}",
        "time": time.strftime("%d %b %Y, %I:%M %p"),
        "disk_free_gb": round(free / 1e9, 1), "disk_total_gb": round(total / 1e9, 1),
        "screen": screen_size(), "ai_connected": bool(CONFIG.get("gemini_api_key")),
        "screen_reader": bool(CONFIG.get("screen_reader", True)),
        "screen_window": SCREEN_STATE.get("window", ""),
        "screen_updated": SCREEN_STATE.get("updated_at", ""),
        "screen_elements": len(SCREEN_STATE.get("elements", [])),
        "phone_urls": [f"http://{ip}:{PORT}" for ip in local_ips()],
    }
    if IS_WINDOWS:
        ok, out = ps(
            "$b=Get-CimInstance Win32_Battery -ErrorAction SilentlyContinue | Select-Object -First 1; "
            "if($b){ \"$($b.EstimatedChargeRemaining)|$($b.BatteryStatus)\" } else { 'NA' }",
            timeout=10,
        )
        if ok and "|" in out:
            pct, st = out.split("|", 1)
            data["battery"] = f"{pct}% ({'charging' if st.strip() == '2' else 'battery par'})"
    if include_token:
        data["pairing_token"] = TOKEN
    return data


def search_files(query, limit=20):
    query_l = query.lower()
    roots = [Path.home() / d for d in ("Desktop", "Documents", "Downloads", "Pictures", "Videos", "Music")]
    found = []
    deadline = time.time() + 12
    for root in roots:
        if not root.exists():
            continue
        for dirpath, dirnames, filenames in os.walk(root):
            dirnames[:] = [d for d in dirnames if not d.startswith(".")][:60]
            for name in filenames + dirnames:
                if query_l in name.lower():
                    found.append(str(Path(dirpath) / name))
                    if len(found) >= limit:
                        return found
            if time.time() > deadline:
                return found
    return found


def list_processes():
    if not IS_WINDOWS:
        return []
    ok, out = ps("Get-Process | Sort-Object CPU -Descending | Select-Object -First 25 Name,Id,CPU | ConvertTo-Csv -NoTypeInformation", timeout=15)
    if not ok:
        return []
    rows = list(csv.DictReader(io.StringIO(out)))
    return [f"{r.get('Name','')} (PID {r.get('Id','')})" for r in rows]


# ---------------------------------------------------------------------------
# Hamesha screen reading: Windows UI Automation + Windows OCR (koi API nahi)
# ---------------------------------------------------------------------------
SCREEN_STATE = {
    "enabled": True, "updated_at": "", "window": "", "elements": [],
    "ocr_text": "", "ocr_words": [], "error": "",
}
SCREEN_LOCK = threading.Lock()

DEFAULT_CODE_WORDS = {
    "gabbar click": "click karo",
    "gabbar dabao": "click karo",
    "gabbar enter": "enter dabao",
    "gabbar save": "save karo",
    "gabbar copy": "copy karo",
    "gabbar paste": "paste karo",
    "gabbar screenshot": "screenshot lo",
    "gabbar lock": "laptop lock karo",
    "gabbar screen padho": "screen padho",
}


def all_code_words():
    words = dict(DEFAULT_CODE_WORDS)
    custom = CONFIG.get("code_words") or {}
    if isinstance(custom, dict):
        words.update({str(k).lower().strip(): str(v) for k, v in custom.items()})
    return words


def read_ui_elements():
    """Saamne wali window ke buttons/fields/menu Windows se padho (bina API)."""
    if not IS_WINDOWS:
        return "", [], "Sirf Windows laptop par screen reading chalegi."
    script = r"""
Add-Type -AssemblyName UIAutomationClient, UIAutomationTypes
Add-Type @"
using System;
using System.Runtime.InteropServices;
public class GabbarWin {
  [DllImport("user32.dll")] public static extern IntPtr GetForegroundWindow();
}
"@
$hwnd = [GabbarWin]::GetForegroundWindow()
$root = [System.Windows.Automation.AutomationElement]::FromHandle($hwnd)
if (-not $root) { '{"window":"","elements":[]}'; exit }
$types = @('Button','Edit','Hyperlink','MenuItem','TabItem','CheckBox','RadioButton','ComboBox','ListItem','TreeItem','Text','Document')
$cond = New-Object System.Windows.Automation.PropertyCondition([System.Windows.Automation.AutomationElement]::IsOffscreenProperty, $false)
$found = $root.FindAll([System.Windows.Automation.TreeScope]::Descendants, $cond)
$items = @()
foreach ($el in $found) {
  if ($items.Count -ge 250) { break }
  try {
    $name = $el.Current.Name
    $type = $el.Current.ControlType.ProgrammaticName -replace 'ControlType\.',''
    $r = $el.Current.BoundingRectangle
    if ($name -and $types -contains $type -and $r.Width -gt 2 -and $r.Height -gt 2) {
      $items += [PSCustomObject]@{name=$name; type=$type; x=[int]$r.X; y=[int]$r.Y; w=[int]$r.Width; h=[int]$r.Height}
    }
  } catch {}
}
[PSCustomObject]@{window=$root.Current.Name; elements=$items} | ConvertTo-Json -Depth 4 -Compress
"""
    ok, out = ps(script, timeout=25)
    if not ok:
        return "", [], out
    try:
        data = json.loads(out)
        elements = data.get("elements") or []
        if isinstance(elements, dict):
            elements = [elements]
        return data.get("window", ""), elements, ""
    except Exception:
        return "", [], "Screen elements samajh nahi aaye."


def read_screen_ocr():
    """Windows ki apni OCR se screen ka text padho (bina API, bina install)."""
    if not IS_WINDOWS:
        return "", [], "Sirf Windows laptop par chalega."
    data, msg = take_screenshot()
    if data is None:
        return "", [], msg
    path = Path(tempfile.gettempdir()) / "gabbar_screen.png"
    script = r"""
$path = '__PATH__'
[Windows.Media.Ocr.OcrEngine, Windows.Foundation, ContentType = WindowsRuntime] | Out-Null
[Windows.Storage.StorageFile, Windows.Storage, ContentType = WindowsRuntime] | Out-Null
[Windows.Graphics.Imaging.BitmapDecoder, Windows.Graphics.Imaging, ContentType = WindowsRuntime] | Out-Null
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
  $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
  $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($task, $type) {
  $m = $asTaskGeneric.MakeGenericMethod($type)
  $net = $m.Invoke($null, @($task)); $net.Wait(-1) | Out-Null; $net.Result
}
$file = Await ([Windows.Storage.StorageFile]::GetFileFromPathAsync($path)) ([Windows.Storage.StorageFile])
$stream = Await ($file.OpenAsync([Windows.Storage.FileAccessMode]::Read)) ([Windows.Storage.Streams.IRandomAccessStream])
$decoder = Await ([Windows.Graphics.Imaging.BitmapDecoder]::CreateAsync($stream)) ([Windows.Graphics.Imaging.BitmapDecoder])
$bitmap = Await ($decoder.GetSoftwareBitmapAsync()) ([Windows.Graphics.Imaging.SoftwareBitmap])
$engine = [Windows.Media.Ocr.OcrEngine]::TryCreateFromUserProfileLanguages()
if (-not $engine) { '{"text":"","words":[]}'; exit }
$result = Await ($engine.RecognizeAsync($bitmap)) ([Windows.Media.Ocr.OcrResult])
$words = @()
foreach ($line in $result.Lines) {
  foreach ($w in $line.Words) {
    $words += [PSCustomObject]@{text=$w.Text; x=[int]$w.BoundingRect.X; y=[int]$w.BoundingRect.Y;
                               w=[int]$w.BoundingRect.Width; h=[int]$w.BoundingRect.Height}
  }
}
[PSCustomObject]@{text=$result.Text; words=$words} | ConvertTo-Json -Depth 4 -Compress
""".replace("__PATH__", str(path).replace("'", "''"))
    ok, out = ps(script, timeout=40)
    if not ok:
        return "", [], out
    try:
        data = json.loads(out)
        words = data.get("words") or []
        if isinstance(words, dict):
            words = [words]
        return data.get("text", ""), words, ""
    except Exception:
        return "", [], "OCR text samajh nahi aaya."


def refresh_screen_state(with_ocr=True):
    window, elements, err = read_ui_elements()
    ocr_text, ocr_words = "", []
    if with_ocr:
        ocr_text, ocr_words, ocr_err = read_screen_ocr()
        err = err or ocr_err
    with SCREEN_LOCK:
        SCREEN_STATE.update({
            "enabled": bool(CONFIG.get("screen_reader", True)),
            "updated_at": time.strftime("%I:%M:%S %p"),
            "window": window, "elements": elements,
            "ocr_text": ocr_text, "ocr_words": ocr_words, "error": err,
        })
    return dict(SCREEN_STATE)


def screen_reader_loop():
    """Background me hamesha screen padhte raho."""
    cycle = 0
    while True:
        try:
            if CONFIG.get("screen_reader", True) and IS_WINDOWS:
                cycle += 1
                refresh_screen_state(with_ocr=(cycle % 2 == 1))
        except Exception:
            pass
        time.sleep(max(2, int(CONFIG.get("screen_read_seconds", 4))))


def screen_summary(state=None):
    state = state or dict(SCREEN_STATE)
    buttons = [e["name"] for e in state.get("elements", [])
               if e.get("type") in ("Button", "Hyperlink", "MenuItem", "TabItem")][:25]
    fields = [e["name"] for e in state.get("elements", [])
              if e.get("type") in ("Edit", "ComboBox")][:10]
    lines = [f"Screen par abhi: {state.get('window') or 'koi window nahi'} "
             f"(last read {state.get('updated_at') or 'abhi nahi'})"]
    if buttons:
        lines.append("Click karne layak: " + ", ".join(dict.fromkeys(buttons)))
    if fields:
        lines.append("Likhne ki jagah: " + ", ".join(dict.fromkeys(fields)))
    if state.get("ocr_text"):
        lines.append("Screen ka text:\n" + state["ocr_text"][:1200])
    if state.get("error") and not buttons:
        lines.append("Note: " + state["error"])
    return "\n".join(lines)


def gemini_locate_on_screen(target):
    """Sirf tab, jab UI/OCR se button na mile aur Gemini key lagi ho."""
    key = CONFIG.get("gemini_api_key", "").strip()
    if not key:
        return None
    data, _ = take_screenshot()
    if data is None:
        return None
    model = CONFIG.get("gemini_model", "gemini-2.5-flash")
    prompt = (f"Find the UI element named or meaning '{target}' in this screenshot. "
              "Reply JSON only: {\"found\":true,\"x_pct\":50,\"y_pct\":50} "
              "with center coordinates as percent of width/height, or {\"found\":false}.")
    body = json.dumps({"contents": [{"parts": [
        {"text": prompt},
        {"inline_data": {"mime_type": "image/png",
                         "data": base64.b64encode(data).decode()}},
    ]}]}).encode()
    req = urllib.request.Request(
        f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent",
        data=body, headers={"Content-Type": "application/json", "x-goog-api-key": key})
    try:
        with urllib.request.urlopen(req, timeout=45) as r:
            resp = json.loads(r.read().decode())
        text = resp["candidates"][0]["content"]["parts"][0]["text"]
        text = re.sub(r"^```(?:json)?|```$", "", text.strip(), flags=re.M).strip()
        found = json.loads(text)
        if found.get("found"):
            return float(found["x_pct"]), float(found["y_pct"])
    except Exception:
        pass
    return None


def click_named(target):
    """Naam wala button/cheez screen par dhundh kar click karo."""
    target = target.strip().strip('"').strip()
    if not target:
        return mouse_click()
    state = refresh_screen_state(with_ocr=True)
    t = target.lower()
    candidates = []
    for e in state.get("elements", []):
        name = str(e.get("name", "")).lower()
        if name == t:
            candidates.append((0, e))
        elif t in name or name in t:
            candidates.append((1, e))
    if candidates:
        candidates.sort(key=lambda c: c[0])
        e = candidates[0][1]
        mouse_move(x=e["x"] + e["w"] // 2, y=e["y"] + e["h"] // 2)
        time.sleep(0.12)
        mouse_click()
        return True, f"'{e['name']}' par click kar diya. 🖱️"
    # OCR shabdon me dhundho (kai shabd wala naam bhi)
    words = state.get("ocr_words", [])
    target_words = t.split()
    for i, w in enumerate(words):
        joined = " ".join(str(x.get("text", "")).lower() for x in words[i:i + len(target_words)])
        if joined == t or t in str(w.get("text", "")).lower():
            cx = w["x"] + w["w"] // 2
            cy = w["y"] + w["h"] // 2
            mouse_move(x=cx, y=cy)
            time.sleep(0.12)
            mouse_click()
            return True, f"Screen par '{target}' dhundh kar click kar diya. 🖱️"
    located = gemini_locate_on_screen(target)
    if located:
        w, h = screen_size()
        mouse_move(x=located[0] / 100 * w, y=located[1] / 100 * h)
        time.sleep(0.12)
        mouse_click()
        return True, f"AI vision se '{target}' dhundh kar click kar diya. 🖱️"
    visible = [e["name"] for e in state.get("elements", [])
               if e.get("type") in ("Button", "Hyperlink", "MenuItem")][:15]
    hint = (" Screen par ye dikh raha hai: " + ", ".join(dict.fromkeys(visible))) if visible else ""
    return False, f"'{target}' screen par nahi mila bhai.{hint}"


# ---------------------------------------------------------------------------
# Har badi app ki skill (playbook) - bina API, local shortcuts se
# ---------------------------------------------------------------------------
def _k(keys):
    return ("press_key", keys, {})


def _a(action, value=""):
    return (action, value, {})


APP_SKILLS = {
    "chrome": {"name": "Google Chrome / Edge browser", "tasks": {
        "naya tab": [_k("ctrl+t")], "new tab": [_k("ctrl+t")],
        "tab band": [_k("ctrl+w")], "close tab": [_k("ctrl+w")],
        "incognito": [_k("ctrl+shift+n")], "private window": [_k("ctrl+shift+n")],
        "history": [_k("ctrl+h")], "downloads": [_k("ctrl+j")],
        "bookmark": [_k("ctrl+d")], "address bar": [_k("ctrl+l")],
        "page me dhundo": [_k("ctrl+f")], "find": [_k("ctrl+f")],
        "zoom bada": [_k("ctrl++")], "zoom chhota": [_k("ctrl+-")],
        "fullscreen": [_k("f11")], "band tab wapas": [_k("ctrl+shift+t")],
        "agle tab": [_k("ctrl+tab")], "pichla tab": [_k("ctrl+shift+tab")],
    }},
    "youtube": {"name": "YouTube", "tasks": {
        "fullscreen": [_k("f")], "captions": [_k("c")], "subtitle": [_k("c")],
        "aage badhao": [_k("right")], "peeche karo": [_k("left")],
        "play pause": [_k("space")], "mute": [_k("m")],
        "theatre": [_k("t")], "mini player": [_k("i")],
    }},
    "gmail": {"name": "Gmail", "tasks": {
        "naya mail": [_k("c")], "compose": [_k("c")],
        "search": [_k("/")], "inbox": [_k("g"), _k("i")],
        "bhejo": [_k("ctrl+enter")], "send": [_k("ctrl+enter")],
    }},
    "whatsapp": {"name": "WhatsApp", "tasks": {
        "naya chat": [_k("ctrl+n")], "search": [_k("ctrl+f")],
        "bhejo": [_k("enter")], "send": [_k("enter")],
    }},
    "telegram": {"name": "Telegram", "tasks": {
        "search": [_k("ctrl+f")], "bhejo": [_k("enter")], "send": [_k("enter")],
        "saved messages": [_k("ctrl+0")],
    }},
    "vs code": {"name": "VS Code", "tasks": {
        "terminal": [_k("ctrl+`")], "file dhundo": [_k("ctrl+p")],
        "command palette": [_k("ctrl+shift+p")], "format": [_k("shift+alt+f")],
        "save": [_k("ctrl+s")], "sab save": [_k("ctrl+k"), _k("s")],
        "find": [_k("ctrl+f")], "replace": [_k("ctrl+h")],
        "comment": [_k("ctrl+/")], "sidebar": [_k("ctrl+b")],
        "run": [_k("ctrl+f5")], "debug": [_k("f5")],
    }},
    "word": {"name": "Microsoft Word", "tasks": {
        "bold": [_k("ctrl+b")], "italic": [_k("ctrl+i")],
        "underline": [_k("ctrl+u")], "save": [_k("ctrl+s")],
        "print": [_k("ctrl+p")], "naya document": [_k("ctrl+n")],
        "find": [_k("ctrl+f")], "replace": [_k("ctrl+h")],
        "center": [_k("ctrl+e")], "heading": [_k("ctrl+alt+1")],
    }},
    "excel": {"name": "Microsoft Excel", "tasks": {
        "save": [_k("ctrl+s")], "bold": [_k("ctrl+b")],
        "nayi sheet": [_k("shift+f11")], "autosum": [_k("alt+=")],
        "find": [_k("ctrl+f")], "print": [_k("ctrl+p")],
        "filter": [_k("ctrl+shift+l")], "table": [_k("ctrl+t")],
    }},
    "powerpoint": {"name": "PowerPoint", "tasks": {
        "nayi slide": [_k("ctrl+m")], "slideshow": [_k("f5")],
        "save": [_k("ctrl+s")], "bold": [_k("ctrl+b")],
    }},
    "explorer": {"name": "File Explorer", "tasks": {
        "naya folder": [_k("ctrl+shift+n")], "rename": [_k("f2")],
        "delete": [_k("delete")], "search": [_k("ctrl+f")],
        "address bar": [_k("ctrl+l")], "nayi window": [_k("ctrl+n")],
        "properties": [_k("alt+enter")],
    }},
    "spotify": {"name": "Spotify", "tasks": {
        "play pause": [_k("space")], "next": [_a("media", "next")],
        "search": [_k("ctrl+l")], "like": [_k("alt+shift+b")],
    }},
    "vlc": {"name": "VLC Player", "tasks": {
        "play pause": [_k("space")], "fullscreen": [_k("f")],
        "aage": [_k("right")], "peeche": [_k("left")],
        "subtitle": [_k("v")], "snapshot": [_k("shift+s")],
    }},
    "zoom": {"name": "Zoom / Teams meeting", "tasks": {
        "mute": [_k("alt+a")], "camera": [_k("alt+v")],
        "screen share": [_k("alt+s")], "chat": [_k("alt+h")],
    }},
    "discord": {"name": "Discord", "tasks": {
        "search": [_k("ctrl+k")], "mute": [_k("ctrl+shift+m")],
        "bhejo": [_k("enter")],
    }},
    "tradingview": {"name": "TradingView", "tasks": {
        "symbol dhundo": [_k("ctrl+k")], "fullscreen": [_k("alt+enter")],
        "screenshot": [_k("ctrl+alt+s")], "alert": [_k("alt+a")],
    }},
    "mt5": {"name": "MetaTrader 5", "tasks": {
        "naya order": [_k("f9")], "market watch": [_k("ctrl+m")],
        "terminal": [_k("ctrl+t")], "navigator": [_k("ctrl+n")],
        "fullscreen": [_k("f11")],
    }},
    "notepad": {"name": "Notepad", "tasks": {
        "save": [_k("ctrl+s")], "naya": [_k("ctrl+n")],
        "find": [_k("ctrl+f")], "time date": [_k("f5")],
    }},
    "paint": {"name": "Paint", "tasks": {
        "save": [_k("ctrl+s")], "undo": [_k("ctrl+z")],
        "resize": [_k("ctrl+w")], "paste": [_k("ctrl+v")],
    }},
    "settings": {"name": "Windows Settings", "tasks": {
        "wifi": [_a("open_settings_page", "wifi")],
        "bluetooth": [_a("open_settings_page", "bluetooth")],
        "update": [_a("open_settings_page", "update")],
        "display": [_a("open_settings_page", "display")],
        "sound": [_a("open_settings_page", "sound")],
    }},
    "instagram": {"name": "Instagram (web)", "tasks": {
        "search": [_a("open_url", "https://www.instagram.com/explore/")],
        "home": [_a("open_url", "https://www.instagram.com/")],
        "reels": [_a("open_url", "https://www.instagram.com/reels/")],
        "messages": [_a("open_url", "https://www.instagram.com/direct/inbox/")],
    }},
}

SKILL_ALIASES = {"edge": "chrome", "browser": "chrome", "vscode": "vs code",
                 "visual studio code": "vs code", "files": "explorer",
                 "file explorer": "explorer", "teams": "zoom",
                 "metatrader": "mt5", "meta trader": "mt5"}


def skills_catalog():
    return [{"app": v["name"], "key": k, "tasks": sorted(v["tasks"])}
            for k, v in APP_SKILLS.items()]


def parse_app_skill(t):
    """'chrome me naya tab kholo' jaisi baat ko app skill se chalao."""
    for alias, key in sorted(SKILL_ALIASES.items(), key=lambda x: -len(x[0])):
        if alias in t:
            t_app, app_key = alias, key
            break
    else:
        t_app = app_key = None
        for key in sorted(APP_SKILLS, key=len, reverse=True):
            if key in t:
                t_app = app_key = key
                break
    if not app_key:
        return None
    tasks = APP_SKILLS[app_key]["tasks"]
    for phrase in sorted(tasks, key=len, reverse=True):
        if phrase in t:
            actions = list(tasks[phrase])
            # App saamne lao, phir task karo (agar sirf task bola hai tab bhi)
            if app_key in APPS:
                actions = [("open_app", app_key, {}), ("wait", "1.2", {})] + actions
            return actions
    return None


def execute_action(action, value="", extra=None):
    """Ek action chalao. Return: (ok, message)"""
    extra = extra or {}
    value = "" if value is None else str(value)
    a = action.strip().lower()

    if a == "status":
        s = system_status()
        msg = (f"{s['computer']} | {s['os']} | {s['time']} | "
               f"Disk free {s['disk_free_gb']} GB / {s['disk_total_gb']} GB")
        if s.get("battery"):
            msg += f" | Battery {s['battery']}"
        return True, msg

    if a == "lock":
        if IS_WINDOWS:
            ctypes.windll.user32.LockWorkStation()
            return True, "Laptop lock ho gaya. 🔒"
        return False, "Sirf Windows par chalega."

    if a == "wake":
        # Screen jaga do (lock screen aa sakti hai, PIN laptop par hi lagega)
        press_vk(VK["shift"])
        mouse_move(dx=1, dy=0)
        mouse_move(dx=-1, dy=0)
        return True, "Screen jaga di. Agar lock screen hai to PIN/password laptop par ya Windows Hello se khulega - Windows secure screen ko agent bypass nahi kar sakta."

    if a in ("shutdown", "restart", "sleep", "hibernate"):
        cmds = {
            "shutdown": "shutdown /s /t 5",
            "restart": "shutdown /r /t 5",
            "sleep": "rundll32.exe powrprof.dll,SetSuspendState 0,1,0",
            "hibernate": "shutdown /h",
        }
        ok, msg = ps(cmds[a], timeout=15)
        names = {"shutdown": "Band", "restart": "Restart", "sleep": "Sleep", "hibernate": "Hibernate"}
        return ok, f"Laptop {names[a]} ho raha hai." if ok else msg

    if a == "open_app":
        key = value.strip().lower()
        target = APPS.get(key, value.strip())
        if not target:
            return False, "Kaunsi app kholun?"
        if target.endswith(":"):
            ok, msg = ps(f"Start-Process {ps_quote(target)}", timeout=15)
        else:
            ok, msg = ps(f"Start-Process {ps_quote(target)} -ErrorAction Stop", timeout=15)
            if not ok:
                # Start Menu search se kholne ki koshish
                ok, msg = ps(
                    f"$a=Get-StartApps | Where-Object {{ $_.Name -like {ps_quote('*' + value.strip() + '*')} }} | Select-Object -First 1; "
                    "if($a){ Start-Process ('shell:AppsFolder\\' + $a.AppID) } else { throw 'App nahi mili' }",
                    timeout=20,
                )
        return ok, f"{value} khul gaya." if ok else f"{value} nahi khula: {msg}"

    if a == "close_app":
        proc = PROCESS_NAMES.get(value.strip().lower(), value.strip())
        if not proc.lower().endswith(".exe"):
            proc += ".exe"
        ok, msg = ps(f"Stop-Process -Name {ps_quote(proc[:-4])} -Force -ErrorAction Stop", timeout=15)
        return ok, f"{value} band ho gaya." if ok else f"{value} band nahi hua (shayad chal hi nahi raha)."

    if a == "open_url":
        url = value.strip()
        if not re.match(r"^https?://", url):
            url = "https://" + url
        if IS_WINDOWS:
            ok, msg = ps(f"Start-Process {ps_quote(url)}", timeout=15)
            return ok, f"Website khul gayi: {url}" if ok else msg
        webbrowser.open(url)
        return True, f"Website khul gayi: {url}"

    if a == "web_search":
        q = urllib.parse.quote_plus(value)
        return execute_action("open_url", f"https://www.google.com/search?q={q}")

    if a == "youtube_search":
        q = urllib.parse.quote_plus(value)
        return execute_action("open_url", f"https://www.youtube.com/results?search_query={q}")

    if a == "open_folder":
        path = FOLDERS.get(value.strip().lower())
        if path is None:
            p = Path(os.path.expandvars(value.strip())).expanduser()
            path = p if p.exists() else None
        if path is None:
            return False, f"Folder nahi mila: {value}"
        ok, msg = ps(f"Start-Process explorer.exe -ArgumentList {ps_quote(str(path))}", timeout=15)
        return ok, f"{path} khul gaya." if ok else msg

    if a == "open_path":
        p = Path(os.path.expandvars(value.strip())).expanduser()
        if not p.exists():
            return False, f"File/folder nahi mila: {value}"
        ok, msg = ps(f"Start-Process {ps_quote(str(p))}", timeout=15)
        return ok, f"{p.name} khul gaya." if ok else msg

    if a == "search_files":
        found = search_files(value)
        if not found:
            return True, f"'{value}' naam ki koi file Desktop/Documents/Downloads me nahi mili."
        return True, "Mil gayi:\n" + "\n".join(found[:15])

    if a == "list_folder":
        path = FOLDERS.get(value.strip().lower(), Path.home() / "Downloads")
        if not path.exists():
            return False, f"Folder nahi hai: {path}"
        items = sorted(path.iterdir(), key=lambda p: p.stat().st_mtime, reverse=True)[:30]
        lines = [("📁 " if p.is_dir() else "📄 ") + p.name for p in items]
        return True, f"{path} me latest:\n" + ("\n".join(lines) or "(khaali hai)")

    if a == "type_text":
        if not value:
            return False, "Kya likhun?"
        # Clipboard se paste - Hindi/emoji sab sahi jata hai
        ok, msg = ps(f"Set-Clipboard -Value {ps_quote(value)}", timeout=10)
        if not ok:
            return False, msg
        time.sleep(0.15)
        return press_combo(["ctrl", "v"])[0], f"Likh diya: {value[:80]}"

    if a == "press_key":
        v = value.strip().lower()
        if v.endswith("++"):
            keys = v[:-2].split("+") + ["+"]
        else:
            keys = re.split(r"[+\s]+", v)
        return press_combo([k for k in keys if k])

    if a == "click":
        return mouse_click("right" if value == "right" else "left", double=(value == "double"))

    if a == "click_at":
        w, h = screen_size()
        x = float(extra.get("x_pct", 50)) / 100 * w
        y = float(extra.get("y_pct", 50)) / 100 * h
        mouse_move(x=x, y=y)
        time.sleep(0.1)
        return mouse_click("right" if extra.get("button") == "right" else "left",
                           double=bool(extra.get("double")))

    if a == "mouse_move":
        return mouse_move(dx=float(extra.get("dx", 0)), dy=float(extra.get("dy", 0)))

    if a == "scroll":
        if not IS_WINDOWS:
            return False, "Sirf Windows par chalega."
        amount = int(float(extra.get("amount", -360)))
        ctypes.windll.user32.mouse_event(0x0800, 0, 0, amount, 0)
        return True, "Scroll ho gaya."

    if a == "volume":
        v = value.strip().lower()
        if v in ("up", "badhao", "tez"):
            for _ in range(5):
                press_vk(VK["volumeup"])
            return True, "Volume badha diya. 🔊"
        if v in ("down", "kam", "ghatao"):
            for _ in range(5):
                press_vk(VK["volumedown"])
            return True, "Volume kam kar diya. 🔉"
        if v in ("mute", "band", "chup"):
            press_vk(VK["volumemute"])
            return True, "Mute/unmute ho gaya. 🔇"
        m = re.search(r"(\d{1,3})", v)
        if m:
            pct = max(0, min(100, int(m.group(1))))
            # Pehle 0, phir percent ke hisaab se up (har step ~2%)
            for _ in range(50):
                press_vk(VK["volumedown"])
            for _ in range(pct // 2):
                press_vk(VK["volumeup"])
            return True, f"Volume lagbhag {pct}% kar diya."
        return False, "Volume kitna karun? Jaise: volume 50"

    if a == "media":
        mapping = {"play": "playpause", "pause": "playpause", "next": "nexttrack",
                   "prev": "prevtrack", "previous": "prevtrack", "stop": "stopmedia"}
        key = mapping.get(value.strip().lower(), "playpause")
        press_vk(VK[key])
        return True, f"Media: {value} ho gaya. 🎵"

    if a == "brightness":
        m = re.search(r"(\d{1,3})", value)
        if not m:
            return False, "Brightness kitni? Jaise: brightness 70"
        pct = max(0, min(100, int(m.group(1))))
        ok, msg = ps(
            f"(Get-WmiObject -Namespace root/WMI -Class WmiMonitorBrightnessMethods).WmiSetBrightness(1,{pct})",
            timeout=15,
        )
        return ok, f"Brightness {pct}% kar di." if ok else "Brightness is laptop par is tareeke se nahi badli."

    if a == "screenshot":
        data, msg = take_screenshot()
        if data is None:
            return False, msg
        saved = Path.home() / "Pictures" / f"Gabbar_Screenshot_{time.strftime('%Y%m%d_%H%M%S')}.png"
        try:
            saved.parent.mkdir(parents=True, exist_ok=True)
            saved.write_bytes(data)
            return True, f"Screenshot le liya aur Pictures me save kar diya: {saved.name} 📸 Upar live screen me bhi dikh raha hai."
        except Exception:
            return True, "Screenshot le liya, upar live screen me dikh raha hai. 📸"

    if a == "clipboard_get":
        ok, out = ps("Get-Clipboard -Raw", timeout=10)
        return ok, f"Clipboard me hai:\n{out[:1000]}" if ok and out else "Clipboard khaali hai."

    if a == "clipboard_set":
        ok, msg = ps(f"Set-Clipboard -Value {ps_quote(value)}", timeout=10)
        return ok, "Copy kar diya clipboard me." if ok else msg

    if a == "speak":
        ok, msg = ps(
            "Add-Type -AssemblyName System.Speech; "
            "$s=New-Object System.Speech.Synthesis.SpeechSynthesizer; "
            f"$s.Speak({ps_quote(value)})",
            timeout=60,
        )
        return ok, f"Laptop bol diya: {value[:80]}" if ok else msg

    if a == "create_folder":
        path = Path.home() / "Desktop" / re.sub(r'[<>:"/\\|?*]', "", value).strip()
        path.mkdir(parents=True, exist_ok=True)
        return True, f"Desktop par folder ban gaya: {path.name}"

    if a == "create_note":
        name = f"Gabbar_Note_{time.strftime('%Y%m%d_%H%M%S')}.txt"
        path = Path.home() / "Desktop" / name
        path.write_text(value, encoding="utf-8")
        ps(f"Start-Process notepad.exe -ArgumentList {ps_quote(str(path))}", timeout=15)
        return True, f"Note ban gaya Desktop par: {name}"

    if a == "delete_path":
        p = Path(os.path.expandvars(value.strip())).expanduser()
        if not p.exists():
            return False, f"File nahi mili: {value}"
        # Permanent delete nahi - Recycle Bin me bhejo, wapas aa sakti hai
        ok, msg = ps(
            "Add-Type -AssemblyName Microsoft.VisualBasic; "
            f"[Microsoft.VisualBasic.FileIO.FileSystem]::DeleteFile({ps_quote(str(p))},'OnlyErrorDialogs','SendToRecycleBin')",
            timeout=20,
        )
        return ok, f"{p.name} Recycle Bin me bhej di (wapas aa sakti hai)." if ok else msg

    if a == "empty_recycle_bin":
        ok, msg = ps("Clear-RecycleBin -Force -ErrorAction SilentlyContinue", timeout=30)
        return True, "Recycle Bin khaali kar diya."

    if a == "download_url":
        url = value.strip()
        name = Path(urllib.parse.urlparse(url).path).name or "gabbar_download"
        dest = Path.home() / "Downloads" / name
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "GabbarAgent/1.0"})
            with urllib.request.urlopen(req, timeout=60) as r, open(dest, "wb") as f:
                shutil.copyfileobj(r, f)
            return True, f"Download ho gaya: Downloads\\{name}"
        except Exception as e:
            return False, f"Download fail: {e}"

    if a == "install_app":
        ok, msg = ps(
            f"winget install --accept-source-agreements --accept-package-agreements {ps_quote(value)}",
            timeout=600,
        )
        return ok, (f"{value} install ho gaya." if ok else f"Install me dikkat: {msg[:500]}")

    if a == "processes":
        procs = list_processes()
        return True, "Chal rahe main programs:\n" + "\n".join(procs) if procs else "List nahi mili."

    if a == "run_command":
        if IMPORTANT_COMMAND_RE.search(value):
            return False, "Ye command khatarnak lag rahi hai, isliye roki gayi. Sach me chalana hai to laptop par khud chalao."
        ok, out = ps(value, timeout=60)
        return ok, (out[:3000] if out else "Command chal gaya, koi output nahi aaya.")

    if a == "open_settings_page":
        pages = {
            "wifi": "ms-settings:network-wifi", "bluetooth": "ms-settings:bluetooth",
            "display": "ms-settings:display", "sound": "ms-settings:sound",
            "update": "ms-settings:windowsupdate", "apps": "ms-settings:appsfeatures",
            "battery": "ms-settings:batterysaver", "privacy": "ms-settings:privacy",
        }
        target = pages.get(value.strip().lower(), "ms-settings:")
        ok, msg = ps(f"Start-Process {ps_quote(target)}", timeout=15)
        return ok, f"{value} settings khul gayi." if ok else msg

    if a == "wait":
        try:
            time.sleep(min(10, float(value or 1)))
        except Exception:
            time.sleep(1)
        return True, "Ruk gaya thoda."

    if a == "screen_read":
        state = refresh_screen_state(with_ocr=True) if IS_WINDOWS else dict(SCREEN_STATE)
        return True, screen_summary(state)

    if a == "click_named":
        return click_named(value)

    if a == "skills_list":
        lines = [f"{c['app']}: {', '.join(c['tasks'])}" for c in skills_catalog()]
        return True, "Meri app skills:\n" + "\n".join(lines)

    return False, f"Ye action nahi samjha: {action}"


def parse_command(text):
    """Hindi/English command ko actions me todo. Return list of (action, value, extra) ya None."""
    raw = text.strip()
    t = raw.lower().strip(" .!?")
    if not t:
        return []

    # Kai kaam ek saath: "chrome kholo aur volume badhao"
    parts = re.split(r"\s+(?:aur|phir|then|and)\s+|;", t)
    if len(parts) > 1:
        actions = []
        for part in parts:
            sub = parse_command(part)
            if sub:
                actions.extend(sub)
        if actions:
            return actions

    def one(action, value=""):
        return [(action, value, {})]

    if re.search(r"\b(lock|band kar do screen|screen lock)\b", t) and "unlock" not in t:
        return one("lock")
    if "unlock" in t or "lock kholo" in t or "screen kholo" in t or "jagao" in t or "wake" in t:
        return one("wake")
    if re.search(r"\b(shutdown|shut down|laptop band|band kar do laptop|power off)\b", t):
        return one("shutdown")
    if re.search(r"\b(restart|reboot)\b", t):
        return one("restart")
    if re.search(r"\b(sleep|sula do)\b", t):
        return one("sleep")
    if "hibernate" in t:
        return one("hibernate")
    if "screenshot" in t or "screen shot" in t or "photo lo screen" in t:
        return one("screenshot")
    if re.search(r"\b(battery|status|haal|kitni battery|storage)\b", t):
        return one("status")
    if "recycle bin khaali" in t or "empty recycle" in t:
        return one("empty_recycle_bin")
    if re.search(r"\b(process|kaun.*chal raha|programs list)\b", t):
        return one("processes")

    m = re.search(r"volume\s*(\d{1,3})", t)
    if m:
        return one("volume", m.group(1))
    if "volume" in t or "awaaz" in t or "awaz" in t:
        if any(w in t for w in ("badha", "tez", "up", "zyada")):
            return one("volume", "up")
        if any(w in t for w in ("kam", "ghata", "down", "dhire")):
            return one("volume", "down")
        if any(w in t for w in ("mute", "band", "chup")):
            return one("volume", "mute")
    if "mute" in t:
        return one("volume", "mute")
    if re.search(r"\b(brightness|roshni)\b", t):
        return one("brightness", t)
    if re.search(r"\b(play|pause|gaana band|gana band|music band)\b", t):
        return one("media", "play")
    if "next" in t and any(w in t for w in ("gaana", "gana", "song", "track")):
        return one("media", "next")
    if any(w in t for w in ("previous", "pichla gaana", "pichla gana")):
        return one("media", "prev")

    # Har app ki skill: "chrome me naya tab", "word me bold karo"
    skill_actions = parse_app_skill(t)
    if skill_actions:
        return skill_actions

    # YouTube / Google search
    m = re.search(r"youtube\s*(?:par|pe|mein|me)?\s*(?:search\s*(?:karo)?)?\s*(.+)", t)
    if m and m.group(1).strip() not in ("kholo", "chalao", "open"):
        query = re.sub(r"\s+(?:search\s*karo|search|chalao|kholo)$", "", m.group(1).strip())
        return one("youtube_search", query)
    m = re.search(r"(?:google\s*(?:par|pe)?\s*)?search\s*(?:karo)?\s+(.+)", t)
    if m:
        return one("web_search", m.group(1).strip())

    # Website
    m = re.search(r"(https?://\S+|www\.\S+|\S+\.(?:com|in|org|net|io|co)\b)", t)
    if m and any(w in t for w in ("kholo", "open", "chalao", "jao")):
        return one("open_url", m.group(1))
    if "youtube" in t and any(w in t for w in ("kholo", "open", "chalao")):
        return one("open_url", "https://www.youtube.com")
    if "gmail" in t and any(w in t for w in ("kholo", "open")):
        return one("open_url", "https://mail.google.com")
    if "whatsapp web" in t:
        return one("open_url", "https://web.whatsapp.com")

    # Settings pages
    for page in ("wifi", "bluetooth", "display", "sound", "update", "battery", "privacy"):
        if page in t and any(w in t for w in ("kholo", "open", "settings")):
            return one("open_settings_page", page)

    # Folder kholo / list
    for folder in sorted(FOLDERS, key=len, reverse=True):
        if folder in t:
            if any(w in t for w in ("list", "dikhao", "kya hai", "files")):
                return one("list_folder", folder)
            if any(w in t for w in ("kholo", "open", "chalao")):
                return one("open_folder", folder)

    # File dhundo
    m = re.search(r"(?:file\s*)?(?:dhundo|dhundho|find|search file)\s+(.+)", t)
    if m:
        return one("search_files", m.group(1).strip())

    # Likho / type karo (original case rakho)
    m = re.search(r"(?:likho|type karo|type)\s*[:\-]?\s*(.+)", raw, re.I)
    if m:
        return one("type_text", m.group(1).strip().strip('"'))
    # Bolo
    m = re.search(r"(?:bolo|speak)\s*[:\-]?\s*(.+)", raw, re.I)
    if m:
        return one("speak", m.group(1).strip())
    # Note / folder banao
    m = re.search(r"note\s*(?:banao|likho)\s*[:\-]?\s*(.+)", raw, re.I)
    if m:
        return one("create_note", m.group(1).strip())
    m = re.search(r"folder\s*banao\s+(.+)", t)
    if m:
        return one("create_folder", m.group(1).strip())
    # Download
    m = re.search(r"download\s*(?:karo)?\s+(https?://\S+)", raw, re.I)
    if m:
        return one("download_url", m.group(1))
    # Install
    m = re.search(r"install\s*(?:karo)?\s+(.+)", t)
    if m:
        return one("install_app", m.group(1).strip())
    # Command chalao
    m = re.search(r"(?:command|powershell)\s*(?:chalao|run)\s*[:\-]?\s*(.+)", raw, re.I)
    if m:
        return one("run_command", m.group(1).strip())
    # Clipboard
    if "clipboard" in t and any(w in t for w in ("dikhao", "kya", "batao")):
        return one("clipboard_get")
    if t in ("copy", "copy karo"):
        return one("press_key", "ctrl+c")
    if t in ("paste", "paste karo"):
        return one("press_key", "ctrl+v")
    if "select all" in t:
        return one("press_key", "ctrl+a")
    if re.search(r"\bsave\b", t):
        return one("press_key", "ctrl+s")
    if "undo" in t:
        return one("press_key", "ctrl+z")
    if "refresh" in t:
        return one("press_key", "f5")
    if "enter dabao" in t or t == "enter":
        return one("press_key", "enter")
    if "window band" in t or "close window" in t:
        return one("press_key", "alt+f4")
    if "minimize" in t:
        return one("press_key", "win+down")
    if "maximize" in t or "bada karo window" in t:
        return one("press_key", "win+up")
    if "desktop dikhao" in t or "show desktop" in t:
        return one("press_key", "win+d")
    m = re.search(r"(?:key\s*)?(ctrl|alt|shift|win)\s*\+\s*(\w+)", t)
    if m:
        return one("press_key", f"{m.group(1)}+{m.group(2)}")

    # Screen padho / kya dikh raha hai
    if any(p in t for p in ("screen padho", "screen par kya", "kya dikh raha",
                            "screen read", "kya hai screen")):
        return one("screen_read")
    if any(p in t for p in ("skills batao", "kya kya kar sakte", "app skills")):
        return one("skills_list")
    # Naam wala button click: "Submit button click karo" / "Login par click karo"
    m = re.search(r"(.+?)\s+(?:button\s+)?(?:par\s+|pe\s+)?click\s*(?:karo|kar do)?$", t)
    if m and m.group(1).strip() not in ("", "button", "gabbar"):
        return one("click_named", m.group(1).strip())
    if t in ("click", "click karo", "dabao", "button dabao", "button click karo"):
        return one("click", "left")
    # App band karo
    m = re.search(r"(.+?)\s+(?:band karo|band kar do|close karo|close kar do|close)\b", t)
    if m and m.group(1).strip() not in ("laptop", "screen", "window"):
        return one("close_app", m.group(1).strip())
    # App kholo
    m = re.search(r"(.+?)\s+(?:kholo|khol do|open karo|open kar do|chalao|start karo|open)\b", t)
    if m:
        return one("open_app", m.group(1).strip())
    m = re.search(r"(?:kholo|open|chalao|start)\s+(.+)", t)
    if m:
        return one("open_app", m.group(1).strip())
    # Sirf app ka naam bola
    if t in APPS:
        return one("open_app", t)
    return None


def ai_plan(text):
    """Gemini key ho to AI se action plan banao. Bina key ke None."""
    key = CONFIG.get("gemini_api_key", "").strip()
    if not key:
        return None
    model = CONFIG.get("gemini_model", "gemini-2.5-flash")
    prompt = (
        "You control a Windows laptop. Convert the user's Hindi/English request into JSON only, "
        "no markdown. Format: {\"reply\":\"short Hinglish reply\",\"actions\":[{\"action\":\"...\",\"value\":\"...\"}]}. "
        "Allowed actions: status, lock, wake, shutdown, restart, sleep, open_app, close_app, open_url, "
        "web_search, youtube_search, open_folder, search_files, list_folder, type_text, press_key, "
        "volume (up/down/mute/0-100), media (play/next/prev), brightness (0-100), screenshot, "
        "clipboard_get, speak, create_folder, create_note, download_url, install_app, processes, "
        "open_settings_page (wifi/bluetooth/display/sound/update). "
        "Use the fewest actions. If it is just a question you can answer, return actions=[] and answer in reply.\n"
        f"User: {text}"
    )
    body = json.dumps({"contents": [{"parts": [{"text": prompt}]}]}).encode()
    req = urllib.request.Request(
        f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent",
        data=body, headers={"Content-Type": "application/json", "x-goog-api-key": key},
    )
    try:
        with urllib.request.urlopen(req, timeout=45) as r:
            data = json.loads(r.read().decode())
        text_out = data["candidates"][0]["content"]["parts"][0]["text"]
        text_out = re.sub(r"^```(?:json)?|```$", "", text_out.strip(), flags=re.M).strip()
        plan = json.loads(text_out)
        actions = [(a.get("action", ""), a.get("value", ""), {}) for a in plan.get("actions", [])]
        return plan.get("reply", ""), actions
    except Exception as e:
        return f"AI se jawab nahi aaya ({e}). Basic commands chal rahe hain.", []


def run_actions(actions, confirmed=False):
    """Actions chalao; important ho aur confirm na ho to rok kar pending banao."""
    important = [a for a, _, _ in actions if a in IMPORTANT_ACTIONS]
    if important and not confirmed:
        pid = secrets.token_hex(6)
        with PENDING_LOCK:
            PENDING[pid] = actions
        names = {"shutdown": "laptop band", "restart": "laptop restart", "sleep": "laptop sleep",
                 "hibernate": "hibernate", "close_app": "app band (unsaved kaam ja sakta hai)",
                 "delete_path": "file delete", "install_app": "naya software install",
                 "run_command": "system command", "empty_recycle_bin": "Recycle Bin khaali"}
        what = ", ".join(names.get(a, a) for a in important)
        return {"ok": False, "needs_confirmation": True, "pending_id": pid,
                "reply": f"Ye important kaam hai: {what}. Pakka karun?"}
    replies, all_ok = [], True
    for action, value, extra in actions:
        ok, msg = execute_action(action, value, extra)
        all_ok = all_ok and ok
        replies.append(msg)
    return {"ok": all_ok, "reply": "\n".join(replies) or "Ho gaya."}


def handle_command(text):
    spoken = " " + re.sub(r"[^a-z0-9 ]", " ", text.lower()).strip() + " "
    spoken = re.sub(r"\s+", " ", spoken)
    # Code word bola gaya? Sabse lamba match pehle
    for phrase, command in sorted(all_code_words().items(), key=lambda kv: -len(kv[0])):
        if f" {phrase} " in spoken or spoken.strip() == phrase:
            rest = spoken.replace(phrase, " ", 1).strip()
            # Code word ke baad kuch aur bola ho to wahi command, warna code word ka kaam
            return handle_command(rest) if len(rest) > 2 else handle_command(command)
    # Wake word "Gabbar ..." hata kar asal command chalao
    wake = str(CONFIG.get("wake_word", "gabbar")).lower()
    if spoken.strip().startswith(wake + " "):
        text = spoken.strip()[len(wake):].strip()
    actions = parse_command(text)
    if actions:
        return run_actions(actions)
    plan = ai_plan(text)
    if plan is not None:
        reply, ai_actions = plan
        if not ai_actions:
            return {"ok": True, "reply": reply or "Samajh gaya."}
        result = run_actions(ai_actions)
        if reply and not result.get("needs_confirmation"):
            result["reply"] = reply + "\n" + result["reply"]
        return result
    return {"ok": False, "reply": (
        "Ye wala samajh nahi aaya bhai. Aise bolo:\n"
        "• Chrome kholo / YouTube par lofi search karo\n"
        "• Volume badhao / volume 50 / mute karo\n"
        "• Screenshot lo / laptop lock karo / battery batao\n"
        "• Downloads kholo / file dhundo report\n"
        "• Likho: tumhara text\n"
        "Poori AI samajh ke liye config.json me Gemini API key daal do (README me tareeka hai)."
    )}


LOGO_SVG = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
<rect width="512" height="512" rx="110" fill="#0a0a0c"/>
<path d="M130 190 L105 70 L225 140 Z" fill="#16161c"/>
<path d="M382 190 L407 70 L287 140 Z" fill="#16161c"/>
<circle cx="256" cy="275" r="150" fill="#16161c"/>
<circle cx="200" cy="255" r="17" fill="#f5c518"/>
<circle cx="312" cy="255" r="17" fill="#f5c518"/>
<path d="M330 320 a95 95 0 1 1 -18 -62" fill="none" stroke="#ffffff" stroke-width="34" stroke-linecap="round"/>
<path d="M256 320 h82" stroke="#ffffff" stroke-width="34" stroke-linecap="round"/>
</svg>"""

UI_HTML = r"""<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
<title>Gabbar Laptop Agent</title>
<link rel="icon" href="/icon.svg"><link rel="manifest" href="/manifest.json">
<meta name="theme-color" content="#0a0a0c">
<style>
*{box-sizing:border-box}body{margin:0;font-family:system-ui,Segoe UI,Roboto,sans-serif;background:#0a0a0c;color:#f2f2f5}
header{display:flex;align-items:center;gap:12px;padding:14px 16px;background:#121218;position:sticky;top:0;z-index:5;border-bottom:1px solid #26262f}
header img{width:46px;height:46px;border-radius:12px}header h1{font-size:19px;margin:0}
header small{color:#9a9aa8}.dot{width:10px;height:10px;border-radius:50%;background:#2ecc71;margin-left:auto}
main{max-width:860px;margin:0 auto;padding:14px}
.card{background:#14141b;border:1px solid #26262f;border-radius:16px;padding:14px;margin-bottom:14px}
.card h2{font-size:15px;margin:0 0 10px;color:#f5c518}
#screen{width:100%;border-radius:10px;background:#000;min-height:160px;cursor:pointer}
.row{display:flex;gap:8px;flex-wrap:wrap}
button{background:#1e1e28;color:#fff;border:1px solid #33333f;border-radius:12px;padding:11px 13px;font-size:14px;cursor:pointer}
button:active{background:#f5c518;color:#000}
button.gold{background:#f5c518;color:#000;font-weight:700;border-color:#f5c518}
#chat{display:flex;flex-direction:column;gap:8px;max-height:46vh;overflow:auto;margin-bottom:10px}
.msg{padding:10px 13px;border-radius:14px;max-width:88%;white-space:pre-wrap;line-height:1.45;font-size:15px}
.me{align-self:flex-end;background:#f5c518;color:#000}
.gabbar{align-self:flex-start;background:#1e1e28}
#bar{display:flex;gap:8px;position:sticky;bottom:0;background:#0a0a0c;padding:10px 0}
#cmd{flex:1;background:#14141b;border:1px solid #33333f;color:#fff;border-radius:14px;padding:13px;font-size:16px}
#pad{height:130px;background:#101017;border:1px dashed #3a3a48;border-radius:12px;display:flex;align-items:center;justify-content:center;color:#9a9aa8;touch-action:none;user-select:none}
input[type=text]{width:100%;background:#101017;border:1px solid #33333f;color:#fff;border-radius:12px;padding:12px;font-size:16px}
small.hint{color:#9a9aa8;line-height:1.5}
</style></head><body>
<header><img src="/icon.svg" alt="Gabbar"><div><h1>Gabbar Laptop Agent</h1><small id="sub">Laptop se connected</small></div><div class="dot" id="dot"></div></header>
<main>
<div class="card" id="loginCard" style="display:none"><h2>Phone pairing</h2>
<p><small class="hint">Laptop par Gabbar kholo, wahan dikhne wala 12-character pairing code yahan daalo. Ek baar hi daalna hai.</small></p>
<input type="text" id="tokenIn" placeholder="Pairing code" autocomplete="off">
<div class="row" style="margin-top:10px"><button class="gold" onclick="saveToken()">Connect karo</button></div></div>

<div class="card"><h2>Live laptop screen (tap = click wahi jagah)</h2>
<img id="screen" alt="Laptop screen">
<div class="row" style="margin-top:10px">
<button onclick="refreshScreen()">Screen refresh</button>
<button onclick="toggleLive()" id="liveBtn">Live ON karo</button>
<button onclick="act('screenshot')">Screenshot save</button>
<button onclick="act('lock')">Lock 🔒</button>
<button onclick="act('wake')">Screen jagao</button>
</div></div>

<div class="card"><h2>Gabbar se bolo</h2>
<div id="chat"></div>
<div id="bar"><button onclick="mic()" id="micBtn">🎤</button>
<input id="cmd" placeholder="Jaise: Chrome kholo aur volume badhao" autocomplete="off">
<button class="gold" onclick="send()">Bhejo</button></div>
<small class="hint">Faltu confirmation nahi puchega. Sirf shutdown/restart/app band/install jaise important kaam par puchega.</small></div>


<div class="card"><h2>👁️ Hamesha screen reading</h2>
<p><small class="hint" id="screenInfo">Screen padh raha hai...</small></p>
<div class="row">
<button onclick="cmdText('screen padho')">Screen par kya hai?</button>
<button onclick="toggleReader()" id="readerBtn">Screen reading band karo</button>
<button onclick="toggleListen()" id="listenBtn">🎤 Hamesha suno ON karo</button>
</div>
<small class="hint">Hamesha suno ON karke bas bolo: "Gabbar, Submit button click karo", "Gabbar enter", "Gabbar, likho hello". Laptop par ye page khula rakho, mic ki permission ek baar do. Screen reading bina page ke bhi background me chalti hai.</small></div>

<div class="card"><h2>🗣️ Code words</h2>
<p><small class="hint" id="codeList"></small></p>
<input type="text" id="cwPhrase" placeholder="Code word, jaise: gabbar submit">
<input type="text" id="cwCommand" placeholder="Usse kya kare, jaise: Submit button click karo" style="margin-top:8px">
<div class="row" style="margin-top:10px"><button class="gold" onclick="addCodeWord()">Code word banao</button></div>
<small class="hint">Pehle se bane hain: Gabbar click, Gabbar enter, Gabbar save, Gabbar copy, Gabbar paste, Gabbar screenshot, Gabbar lock, Gabbar screen padho.</small></div>

<div class="card"><h2>🧠 Har app ki skill</h2>
<p><small class="hint" id="skillsList">Skills load ho rahi hain...</small></p>
<small class="hint">Aise bolo: "Chrome me naya tab kholo", "Word me bold karo", "VS Code me terminal kholo", "YouTube me fullscreen karo", "Explorer me naya folder banao".</small></div>

<div class="card"><h2>Quick control</h2><div class="row">
<button onclick="cmdText('chrome kholo')">Chrome</button>
<button onclick="cmdText('youtube kholo')">YouTube</button>
<button onclick="cmdText('downloads kholo')">Downloads</button>
<button onclick="cmdText('file explorer kholo')">Files</button>
<button onclick="cmdText('notepad kholo')">Notepad</button>
<button onclick="act('volume','down')">Volume −</button>
<button onclick="act('volume','up')">Volume +</button>
<button onclick="act('volume','mute')">Mute</button>
<button onclick="act('media','play')">Play/Pause</button>
<button onclick="act('media','next')">Next gaana</button>
<button onclick="act('press_key','ctrl+c')">Copy</button>
<button onclick="act('press_key','ctrl+v')">Paste</button>
<button onclick="act('press_key','enter')">Enter</button>
<button onclick="act('press_key','alt+f4')">Window band</button>
<button onclick="act('status')">Battery/Status</button>
<button onclick="cmdText('laptop band karo')">Shutdown</button>
<button onclick="cmdText('restart karo')">Restart</button>
<button onclick="cmdText('sleep karo')">Sleep</button>
</div></div>

<div class="card"><h2>Mouse touchpad</h2>
<div id="pad">Ungli ghumao = mouse chalega · Tap = click</div>
<div class="row" style="margin-top:10px">
<button onclick="act('click','left')">Left click</button>
<button onclick="act('click','double')">Double click</button>
<button onclick="act('click','right')">Right click</button>
<button onclick="scrollPage(-480)">Scroll upar</button>
<button onclick="scrollPage(480)">Scroll neeche</button>
</div></div>

<div class="card"><h2>Keyboard</h2>
<input type="text" id="typeIn" placeholder="Laptop par ye likho...">
<div class="row" style="margin-top:10px"><button class="gold" onclick="typeText()">Laptop par likho</button>
<button onclick="act('press_key','backspace')">Backspace</button></div></div>

<div class="card" id="pairCard" style="display:none"><h2>Phone se chalana hai?</h2>
<p id="pairInfo"><small class="hint"></small></p></div>
</main>
<script>
let token=localStorage.getItem('gabbarToken')||'';
let live=false,liveTimer=null,pendingId=null;
const chat=document.getElementById('chat');
function bubble(text,who){const d=document.createElement('div');d.className='msg '+who;d.textContent=text;chat.appendChild(d);chat.scrollTop=chat.scrollHeight;return d;}
async function api(path,body){
  const r=await fetch(path,{method:body?'POST':'GET',headers:{'Content-Type':'application/json','X-Gabbar-Token':token},body:body?JSON.stringify(body):undefined});
  if(r.status===401){document.getElementById('loginCard').style.display='block';throw new Error('Pairing code chahiye');}
  return r.json();
}
function showResult(res){
  if(res.needs_confirmation){pendingId=res.pending_id;
    const d=bubble(res.reply,'gabbar');
    const b=document.createElement('button');b.textContent='Haan, pakka karo';b.className='gold';b.style.marginTop='8px';
    b.onclick=async()=>{b.remove();showResult(await api('/api/confirm',{pending_id:pendingId}));};
    const c=document.createElement('button');c.textContent='Rehne do';c.style.margin='8px 0 0 8px';
    c.onclick=()=>{b.remove();c.remove();bubble('Theek hai, nahi kiya.','gabbar');};
    d.appendChild(document.createElement('br'));d.appendChild(b);d.appendChild(c);return;}
  bubble(res.reply||'Ho gaya.','gabbar');
}
async function cmdText(t){bubble(t,'me');try{showResult(await api('/api/command',{text:t}));}catch(e){bubble(e.message,'gabbar');}refreshScreen();}
async function send(){const i=document.getElementById('cmd');const t=i.value.trim();if(!t)return;i.value='';cmdText(t);}
document.getElementById('cmd').addEventListener('keydown',e=>{if(e.key==='Enter')send();});
async function act(action,value){try{showResult(await api('/api/action',{action:action,value:value||''}));}catch(e){bubble(e.message,'gabbar');}}
async function scrollPage(amount){try{await api('/api/action',{action:'scroll',extra:{amount:amount}});}catch(e){}}
async function typeText(){const i=document.getElementById('typeIn');if(!i.value)return;await act('type_text',i.value);i.value='';}
function refreshScreen(){const img=document.getElementById('screen');img.src='/api/screen?t='+Date.now()+'&token='+encodeURIComponent(token);}
function toggleLive(){live=!live;document.getElementById('liveBtn').textContent=live?'Live band karo':'Live ON karo';
  if(live){refreshScreen();liveTimer=setInterval(refreshScreen,2000);}else clearInterval(liveTimer);}
document.getElementById('screen').addEventListener('click',async e=>{
  const r=e.target.getBoundingClientRect();
  const x=(e.clientX-r.left)/r.width*100,y=(e.clientY-r.top)/r.height*100;
  try{await api('/api/action',{action:'click_at',extra:{x_pct:x,y_pct:y}});}catch(err){}
  setTimeout(refreshScreen,500);});
let lastX=null,lastY=null,moved=false;
const pad=document.getElementById('pad');
pad.addEventListener('pointerdown',e=>{lastX=e.clientX;lastY=e.clientY;moved=false;pad.setPointerCapture(e.pointerId);});
pad.addEventListener('pointermove',async e=>{if(lastX===null)return;
  const dx=(e.clientX-lastX)*2.2,dy=(e.clientY-lastY)*2.2;
  if(Math.abs(dx)+Math.abs(dy)>3)moved=true;lastX=e.clientX;lastY=e.clientY;
  try{await api('/api/action',{action:'mouse_move',extra:{dx:dx,dy:dy}});}catch(err){}});
pad.addEventListener('pointerup',async()=>{if(!moved)await act('click','left');lastX=null;});
function mic(){const SR=window.SpeechRecognition||window.webkitSpeechRecognition;
  if(!SR){bubble('Is browser me voice nahi hai, likh kar bolo.','gabbar');return;}
  const r=new SR();r.lang='hi-IN';r.onresult=e=>{document.getElementById('cmd').value=e.results[0][0].transcript;send();};r.start();
  document.getElementById('micBtn').textContent='🔴';r.onend=()=>document.getElementById('micBtn').textContent='🎤';}
function saveToken(){token=document.getElementById('tokenIn').value.trim().toUpperCase();
  localStorage.setItem('gabbarToken',token);document.getElementById('loginCard').style.display='none';init();}
async function init(){try{const s=await api('/api/status');
  document.getElementById('sub').textContent=s.computer+' · '+s.time+(s.battery?' · Battery '+s.battery:'');
  if(s.pairing_token){document.getElementById('pairCard').style.display='block';
    document.getElementById('pairInfo').innerHTML='<small class="hint">Phone aur laptop ek hi Wi-Fi par rakho, phone browser me kholo:<br><b>'+
    (s.phone_urls.join('<br>')||'Wi-Fi IP nahi mila')+'</b><br>Pairing code: <b>'+s.pairing_token+'</b><br>'+
    'Ghar ke bahar se chalana hai to dono par Tailscale lagao, phir 100. wala address use karo. Port forwarding kabhi mat karna.</small>';}
  refreshScreen();}catch(e){document.getElementById('dot').style.background='#e74c3c';}}

let listening=false,recognizer=null,readerOn=true;
async function loadScreenState(){try{const st=await api('/api/screen-state');
  readerOn=st.enabled;
  document.getElementById('readerBtn').textContent=readerOn?'Screen reading band karo':'Screen reading ON karo';
  document.getElementById('screenInfo').textContent=(st.enabled?'ON hai':'Band hai')+' · Window: '+(st.window||'-')+' · '+(st.elements?st.elements.length:0)+' cheezein dikh rahi hain · Last read: '+(st.updated_at||'-');
  const cw=st.code_words||{};
  document.getElementById('codeList').textContent=Object.keys(cw).map(k=>'"'+k+'" → '+cw[k]).join('  ·  ');
}catch(e){}}
async function loadSkills(){try{const d=await api('/api/skills');
  document.getElementById('skillsList').innerHTML=d.skills.map(x=>'<b>'+x.app+'</b>: '+x.tasks.join(', ')).join('<br>');
}catch(e){}}
async function toggleReader(){try{showResult(await api('/api/screen-reader',{enabled:!readerOn}));loadScreenState();}catch(e){}}
async function addCodeWord(){const ph=document.getElementById('cwPhrase').value.trim();
  const cm=document.getElementById('cwCommand').value.trim();if(!ph||!cm)return;
  try{showResult(await api('/api/codewords',{phrase:ph,command:cm}));
  document.getElementById('cwPhrase').value='';document.getElementById('cwCommand').value='';loadScreenState();}catch(e){}}
function toggleListen(){const SR=window.SpeechRecognition||window.webkitSpeechRecognition;
  if(!SR){bubble('Is browser me voice nahi hai. Chrome/Edge me kholo.','gabbar');return;}
  if(listening){listening=false;if(recognizer)recognizer.stop();
    document.getElementById('listenBtn').textContent='🎤 Hamesha suno ON karo';return;}
  listening=true;document.getElementById('listenBtn').textContent='🔴 Sun raha hoon... band karo';
  bubble('Sun raha hoon bhai. "Gabbar" bolke command do, ya seedha code word bolo.','gabbar');
  const start=()=>{if(!listening)return;recognizer=new SR();recognizer.lang='hi-IN';
    recognizer.continuous=true;recognizer.interimResults=false;
    recognizer.onresult=e=>{for(let i=e.resultIndex;i<e.results.length;i++){
      if(e.results[i].isFinal){const t=e.results[i][0].transcript.trim();
        if(t)cmdText(t);}}};
    recognizer.onend=()=>{if(listening)setTimeout(start,400);};
    recognizer.onerror=()=>{};
    try{recognizer.start();}catch(err){}};
  start();}
setInterval(loadScreenState,5000);

loadScreenState();loadSkills();
bubble('Bol bhai, laptop par kya karna hai? Chrome kholo, volume badhao, screenshot lo - bas bol do.','gabbar');
init();
</script></body></html>"""

MANIFEST = json.dumps({
    "name": APP_NAME, "short_name": "Gabbar", "start_url": "/",
    "display": "standalone", "background_color": "#0a0a0c",
    "theme_color": "#0a0a0c",
    "icons": [{"src": "/icon.svg", "sizes": "512x512", "type": "image/svg+xml"}],
})


class Handler(BaseHTTPRequestHandler):
    def log_message(self, fmt, *args):
        pass

    def is_local(self):
        return self.client_address[0] in ("127.0.0.1", "::1")

    def authorized(self, query=None):
        if self.is_local():
            return True
        token = self.headers.get("X-Gabbar-Token", "")
        if not token and query:
            token = (query.get("token") or [""])[0]
        return secrets.compare_digest(token.strip().upper(), TOKEN.upper())

    def send_bytes(self, data, content_type, status=200):
        if isinstance(data, str):
            data = data.encode()
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(data)

    def send_json(self, obj, status=200):
        self.send_bytes(json.dumps(obj, ensure_ascii=False), "application/json; charset=utf-8", status)

    def read_json(self):
        length = int(self.headers.get("Content-Length", 0) or 0)
        if length <= 0:
            return {}
        try:
            return json.loads(self.rfile.read(length).decode("utf-8"))
        except Exception:
            return {}

    def do_GET(self):
        parsed = urllib.parse.urlparse(self.path)
        query = urllib.parse.parse_qs(parsed.query)
        path = parsed.path
        if path in ("/", "/index.html"):
            return self.send_bytes(UI_HTML, "text/html; charset=utf-8")
        if path == "/icon.svg":
            return self.send_bytes(LOGO_SVG, "image/svg+xml")
        if path == "/manifest.json":
            return self.send_bytes(MANIFEST, "application/manifest+json")
        if not self.authorized(query):
            return self.send_json({"ok": False, "reply": "Pairing code galat hai."}, 401)
        if path == "/api/status":
            return self.send_json(system_status(include_token=self.is_local()))
        if path == "/api/screen-state":
            state = dict(SCREEN_STATE)
            state["summary"] = screen_summary(state)
            state["code_words"] = all_code_words()
            return self.send_json(state)
        if path == "/api/skills":
            return self.send_json({"skills": skills_catalog()})
        if path == "/api/screen":
            data, msg = take_screenshot()
            if data is None:
                return self.send_json({"ok": False, "reply": msg}, 500)
            return self.send_bytes(data, "image/png")
        return self.send_json({"ok": False, "reply": "Nahi mila."}, 404)

    def do_POST(self):
        parsed = urllib.parse.urlparse(self.path)
        if not self.authorized():
            return self.send_json({"ok": False, "reply": "Pairing code galat hai."}, 401)
        body = self.read_json()
        if parsed.path == "/api/command":
            return self.send_json(handle_command(str(body.get("text", ""))))
        if parsed.path == "/api/action":
            action = str(body.get("action", ""))
            return self.send_json(run_actions([(action, body.get("value", ""), body.get("extra") or {})]))
        if parsed.path == "/api/codewords":
            phrase = str(body.get("phrase", "")).lower().strip()
            command = str(body.get("command", "")).strip()
            if not phrase or not command:
                return self.send_json({"ok": False, "reply": "Code word aur uska kaam dono likho."})
            custom = CONFIG.get("code_words") or {}
            if command.lower() in ("delete", "hatao"):
                custom.pop(phrase, None)
                reply = f"Code word '{phrase}' hata diya."
            else:
                custom[phrase] = command
                reply = f"Code word ban gaya: '{phrase}' bologe to Gabbar karega - {command}"
            CONFIG["code_words"] = custom
            save_config(CONFIG)
            return self.send_json({"ok": True, "reply": reply, "code_words": all_code_words()})
        if parsed.path == "/api/screen-reader":
            CONFIG["screen_reader"] = bool(body.get("enabled", True))
            save_config(CONFIG)
            return self.send_json({"ok": True, "reply": "Screen reading " +
                                   ("ON ho gayi, hamesha padhta rahega." if CONFIG["screen_reader"] else "band kar di.")})
        if parsed.path == "/api/confirm":
            pid = str(body.get("pending_id", ""))
            with PENDING_LOCK:
                actions = PENDING.pop(pid, None)
            if not actions:
                return self.send_json({"ok": False, "reply": "Ye confirmation purana ho gaya, dobara bolo."})
            return self.send_json(run_actions(actions, confirmed=True))
        return self.send_json({"ok": False, "reply": "Nahi mila."}, 404)


def main():
    server = ThreadingHTTPServer(("0.0.0.0", PORT), Handler)
    print(f"{APP_NAME} v{VERSION} chal raha hai")
    print(f"Laptop par:  http://127.0.0.1:{PORT}")
    for url in system_status()["phone_urls"]:
        print(f"Phone par:   {url}   (pairing code: {TOKEN})")
    threading.Thread(target=screen_reader_loop, daemon=True).start()
    if "--open" in sys.argv and IS_WINDOWS:
        threading.Timer(1.0, lambda: webbrowser.open(f"http://127.0.0.1:{PORT}")).start()
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("Band ho gaya.")


if __name__ == "__main__":
    main()
