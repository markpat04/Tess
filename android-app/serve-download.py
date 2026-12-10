"""Serve the signed APK to a phone on the same local network for two hours."""
from argparse import ArgumentParser
from datetime import datetime, timedelta, timezone
from hashlib import sha256
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
import json
import secrets
import shutil
import threading

parser = ArgumentParser()
parser.add_argument("--host", required=True, help="This computer's Wi-Fi IPv4 address")
parser.add_argument("--port", type=int, default=8732)
args = parser.parse_args()
directory = Path(__file__).resolve().parent / "dist"
apk = directory / "Family-Slip-1.0.0-S22.apk"
if not apk.is_file():
    raise SystemExit("Build the signed APK first.")
token = secrets.token_urlsafe(16)
url = f"http://{args.host}:{args.port}/{token}/"
digest = sha256(apk.read_bytes()).hexdigest()
expires = datetime.now(timezone.utc) + timedelta(hours=2)
info = {"url": url, "expires_utc": expires.isoformat(), "sha256": digest}
(directory / "download-info.json").write_text(json.dumps(info, indent=2), encoding="utf-8")
font_directory = Path(__file__).resolve().parent / "app/src/main/res/font"
page = f"""<!doctype html><html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Install Family Slip</title>
<style>
@font-face{{font-family:Blinker;src:url(font.ttf)}}
@font-face{{font-family:Instrument;src:url(serif.ttf)}}
body{{font:18px/1.55 Blinker;background:#17191b;color:#fff;margin:28px;max-width:620px}}
h1{{font:44px/1.1 Instrument}}a.download{{display:block;background:#d4f55b;color:#111;padding:16px;text-align:center;border-radius:18px;text-decoration:none}}
small{{word-break:break-all;color:#aaa}}
</style>
<h1>Family Slip 1.0.0</h1>
<p>Samsung Galaxy S22 · Android 12 or newer · English UI</p>
<a class="download" href="apk">Download APK · {apk.stat().st_size / 1024 / 1024:.1f} MB</a>
<ol><li>Open the downloaded APK and allow installation from the app used to open it.</li>
<li>Launch Family Slip. Tap Allow Gallery and choose your MAKE album.</li>
<li>Review the first slip and identify your own account ending. Automatic confirmation is available in Settings.</li></ol>
<p>OpenThai 2.0 and the four original fonts are bundled. The app runs on your phone’s CPU and stores encrypted data locally.</p>
<p>If One UI blocks installation, review Auto Blocker in Settings → Security and privacy. If Android developer verification blocks a direct install, use the system’s available installation flow or the prepared USB installer on your computer.</p>
<small>SHA-256 {digest}</small></html>""".encode("utf-8")



class DownloadHandler(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path == f"/{token}/":
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(page)))
            self.end_headers()
            self.wfile.write(page)
        elif self.path in (f"/{token}/font.ttf", f"/{token}/serif.ttf"):
            name = "blinker_semibold.ttf" if self.path.endswith("/font.ttf") else "instrument_serif.ttf"
            data = (font_directory / name).read_bytes()
            self.send_response(200)
            self.send_header("Content-Type", "font/ttf")
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)
        elif self.path == f"/{token}/apk":
            self.send_response(200)
            self.send_header("Content-Type", "application/vnd.android.package-archive")
            self.send_header("Content-Length", str(apk.stat().st_size))
            self.send_header("Content-Disposition", 'attachment; filename="Family-Slip-1.0.0-S22.apk"')
            self.end_headers()
            with apk.open("rb") as source:
                shutil.copyfileobj(source, self.wfile)
        else:
            self.send_error(404)


server = ThreadingHTTPServer((args.host, args.port), DownloadHandler)
timer = threading.Timer(7200, server.shutdown)
timer.daemon = True
timer.start()
print(url, flush=True)
try:
    server.serve_forever()
finally:
    timer.cancel()
    server.server_close()
