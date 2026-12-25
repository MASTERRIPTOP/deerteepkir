"""Stands in for Telegram: writes down what the bot of the game says, and says one line of its own when told to."""
import http.server, json, os, time
LOG = "ev/telegram.log"; SAY = "/tmp/tg_say"; GROUP = -100500; n = [0]
class H(http.server.BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    def do_GET(self): self.do_POST()
    def do_POST(self):
        b = self.rfile.read(int(self.headers.get("Content-Length") or 0)); m = self.path.split("?")[0].rsplit("/", 1)[-1]; r = True
        if m == "getMe": r = {"id": 1, "is_bot": True, "first_name": "Monolith", "username": "monolith_test_bot"}
        elif m == "getUpdates":
            r = []; end = time.time() + 20
            while time.time() < end and not r:
                if os.path.exists(SAY):
                    t = open(SAY).read().strip(); os.remove(SAY); n[0] += 1
                    r = [{"update_id": n[0], "message": {"message_id": 9000 + n[0], "date": int(time.time()), "chat": {"id": GROUP, "type": "supergroup", "title": "Test"}, "from": {"id": 777, "is_bot": False, "first_name": "Vasya", "language_code": "ru"}, "text": t}}]
                else: time.sleep(.3)
        elif m == "getChat": r = {"id": GROUP, "type": "supergroup", "title": "Test"}
        elif m.startswith("send") or m.startswith("edit"): n[0] += 1; r = {"message_id": n[0], "date": int(time.time()), "chat": {"id": GROUP, "type": "supergroup", "title": "Test"}}
        if m != "getUpdates":
            with open(LOG, "a") as f: f.write(m + " " + b.decode("utf-8", "replace")[:600] + "\n")
        o = json.dumps({"ok": True, "result": r}).encode(); self.send_response(200); self.send_header("Content-Type", "application/json"); self.send_header("Content-Length", str(len(o))); self.end_headers(); self.wfile.write(o)
    def log_message(self, *a): pass
os.makedirs("ev", exist_ok=True); http.server.ThreadingHTTPServer(("127.0.0.1", 8088), H).serve_forever()
