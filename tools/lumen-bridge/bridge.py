#!/usr/bin/env python3
"""Lumen Bridge: kleiner HTTP-Dienst auf dem Pi Zero 2 W.

Schaltet den TV über HDMI-CEC (Mini-HDMI-Kabel vom Pi zum TV) ein/aus und meldet den Status.
Nutzt cec-ctl (v4l-utils) direkt auf /dev/cec0: Der Pi meldet sich einmal als Abspielgerät an
und bleibt angemeldet. So schickt er beim Einschalten nur „Image View On“ und meldet sich danach
nicht wieder ab – manche TVs (z. B. TCL) gehen sonst gleich wieder in Standby.
Erreichbar nur aus dem Tailscale-Netz (100.64.0.0/10) und vom Pi selbst.

  GET /tv/on       TV einschalten (antwortet sofort, Befehl läuft im Hintergrund)
  GET /tv/standby  TV in Standby
  GET /tv/status   {"power": "on" | "standby" | "unknown", ...}
  GET /tv/last     Ausgabe des letzten Befehls (zur Fehlersuche)
  GET /health      {"ok": true, "subnet": "...", "cec": "..."}
"""
import ipaddress
import json
import re
import subprocess
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

PORT = 8099
DEV = "/dev/cec0"
ALLOWED = [ipaddress.ip_network("100.64.0.0/10"), ipaddress.ip_network("127.0.0.0/8")]
LOCK = threading.Lock()
LAST = {"cmd": "", "time": 0, "rc": None, "out": ""}


def run(args, timeout=8):
    try:
        r = subprocess.run(["cec-ctl", "-d", DEV] + args, capture_output=True, text=True, timeout=timeout)
        return r.returncode, (r.stdout + r.stderr).strip()
    except subprocess.TimeoutExpired:
        return -1, "timeout"
    except FileNotFoundError:
        return -2, "cec-ctl fehlt (sudo apt install v4l-utils)"


def ensure_registered():
    """Als Abspielgerät anmelden, falls noch keine logische Adresse vergeben ist."""
    rc, out = run([])
    m = re.search(r"Logical Address Mask\s*:\s*0x([0-9a-fA-F]+)", out)
    if m and int(m.group(1), 16):
        return out
    rc, out = run(["--playback", "--osd-name", "Lumen Bridge"])
    return out


def do(name, args):
    with LOCK:
        reg = ensure_registered()
        rc, out = run(args)
        LAST.update(cmd=name, time=int(time.time()), rc=rc, out=(reg[-400:] + "\n---\n" + out[-1500:]))
        return rc, out


def power():
    rc, out = do("status", ["--to", "0", "--give-device-power-status"])
    low = out.lower()
    if "pwr-state: on" in low:
        return "on"
    if "standby" in low:
        return "standby"
    return "unknown"


def phys_addr():
    rc, out = run([], timeout=4)
    m = re.search(r"Physical Address\s*:\s*([0-9a-f.]+)", out)
    return m.group(1) if m and m.group(1) != "f.f.f.f" else ""


def wake():
    """TV wecken. Viele TVs (TCL) hören im tiefen Standby nicht auf direkte Befehle, wachen aber
    auf, wenn sich ein Gerät als aktive Quelle meldet (Rundruf). Danach zeigt der TV den Eingang
    des Pi; Home Assistant schaltet per ADB zurück auf den Startbildschirm."""
    with LOCK:
        reg = ensure_registered()
        log = []
        for i in range(3):
            rc, out = run(["--to", "0", "--image-view-on"])
            log.append(out[-300:])
            if "Not Acknowledged" not in out and rc == 0:
                break
            time.sleep(1)
        pa = phys_addr()
        if pa:
            rc, out = run(["--to", "15", "--active-source", "phys-addr=" + pa])
            log.append(out[-300:])
        LAST.update(cmd="on", time=int(time.time()), rc=rc, out=(reg[-300:] + "\n---\n" + "\n---\n".join(log)))


def background(name, args):
    threading.Thread(target=do, args=(name, args), daemon=True).start()


def subnet():
    out = subprocess.run(["ip", "-4", "route"], capture_output=True, text=True).stdout
    for line in out.splitlines():
        if "proto kernel" in line and "wlan0" in line:
            return line.split()[0]
    return ""


class Handler(BaseHTTPRequestHandler):
    def _send(self, code, data):
        body = json.dumps(data).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        ip = ipaddress.ip_address(self.client_address[0])
        if not any(ip in n for n in ALLOWED):
            return self._send(403, {"error": "forbidden"})
        try:
            if self.path == "/tv/on":
                threading.Thread(target=wake, daemon=True).start()
                return self._send(200, {"ok": True, "queued": "on"})
            if self.path == "/tv/standby":
                background("standby", ["--to", "0", "--standby"])
                return self._send(200, {"ok": True, "queued": "standby"})
            if self.path == "/tv/status":
                return self._send(200, {"power": power()})
            if self.path == "/tv/last":
                return self._send(200, LAST)
            if self.path == "/health":
                rc, out = run([], timeout=4)
                return self._send(200, {"ok": True, "subnet": subnet(), "cec": out[-300:]})
        except Exception as e:  # noqa: BLE001
            return self._send(500, {"error": str(e)})
        self._send(404, {"error": "not found"})

    def log_message(self, *args):
        pass


if __name__ == "__main__":
    threading.Thread(target=lambda: do("start", []), daemon=True).start()
    ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
