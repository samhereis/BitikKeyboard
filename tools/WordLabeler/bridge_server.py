#!/usr/bin/env python3
"""Dev bridge for WordLabeler. Usage: bridge_server.py <decisions.json> <out_dir>   (auto-apply mode)
       bridge_server.py <folder>                      (serves GET /latest = newest *decisions*.json; for the app's "Fetch Latest" button; keeps running)
Serves one batch on GET /pending; WordLabeler applies it and POSTs /result (incl. full decisions.jsonl)."""
import json, sys, os, threading
from http.server import BaseHTTPRequestHandler, HTTPServer
import glob
folder = sys.argv[1] if os.path.isdir(sys.argv[1]) else None
if not folder:
    batch = json.load(open(sys.argv[1])); batch["id"] = os.path.basename(sys.argv[1]); out = sys.argv[2]
done = threading.Event()
class H(BaseHTTPRequestHandler):
    def log_message(self, *a): pass
    def do_GET(self):
        if folder:
            files = sorted(glob.glob(os.path.join(folder, "*decisions*.json")), key=os.path.getmtime)
            if self.path == "/latest" and files:
                b = open(files[-1], "rb").read(); self.send_response(200); self.send_header("Content-Length", str(len(b))); self.end_headers(); self.wfile.write(b)
            else: self.send_response(204); self.end_headers()
            return
        if self.path == "/pending" and not done.is_set():
            b = json.dumps(batch).encode(); self.send_response(200); self.send_header("Content-Length", str(len(b))); self.end_headers(); self.wfile.write(b)
        else: self.send_response(204); self.end_headers()
    def do_POST(self):
        if folder: self.send_response(200); self.end_headers(); return
        r = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        open(os.path.join(out, "bridge-export.jsonl"), "w").write(r.pop("log"))
        json.dump(r, open(os.path.join(out, "bridge-result.json"), "w"), indent=1)
        self.send_response(200); self.end_headers(); done.set()
s = HTTPServer(("127.0.0.1", 8765), H)
if not folder: threading.Thread(target=lambda: (done.wait(), s.shutdown()), daemon=True).start()
s.serve_forever()
