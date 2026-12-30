"""Plays the services outside our server for failures.sh:

  :80    Cloudflare's cache. Keeps an answer as long as "Cloudflare-CDN-Cache-Control" says, and shows an old one
         when we are down and "stale-if-error" allows it. Says in "Cf-Cache-Status" what it did.
  :9000  R2. Takes every file, until somebody asks for /silent: then it accepts connections and never answers.
  :9001  DeepL, which never answers.
"""

import http.client
import re
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

OURS = ("content-type", "etag", "cache-control", "retry-after")
copies = {}
r2_is_silent = threading.Event()


class Quiet(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, *_):
        pass

    def answer(self, status, body=b"", headers=()):
        self.send_response(status)
        for name, value in headers:
            self.send_header(name, value)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(body)


class Cloudflare(Quiet):
    def do_GET(self):
        now = time.time()
        copy = copies.get(self.path)
        if copy and now < copy["fresh_until"]:
            return self.show(copy, "HIT")
        try:
            traefik = http.client.HTTPConnection("traefik", timeout=15)
            traefik.request("GET", self.path, headers={"X-Forwarded-For": self.client_address[0]})
            reply = traefik.getresponse()
            new = {"status": reply.status, "body": reply.read(), "headers": [(k, v) for k, v in reply.getheaders() if k.lower() in OURS]}
            rules = reply.getheader("Cloudflare-CDN-Cache-Control", "")
        except OSError:
            new, rules = {"status": 502, "body": b"", "headers": []}, ""
        if new["status"] >= 500 and copy and now < copy["usable_until"]:
            return self.show(copy, "STALE")
        if seconds(rules, "max-age"):
            new["fresh_until"] = now + seconds(rules, "max-age")
            new["usable_until"] = new["fresh_until"] + seconds(rules, "stale-if-error")
            copies[self.path] = new
        self.show(new, "MISS")

    # as if a day had passed
    def do_DELETE(self):
        for copy in copies.values():
            copy["fresh_until"] = 0
        self.answer(204)

    def show(self, copy, status):
        self.answer(copy["status"], copy["body"], [*copy["headers"], ("Cf-Cache-Status", status)])


def seconds(rules, name):
    found = re.search(rf"\b{name}=(\d+)", rules)
    return int(found[1]) if found else 0


class R2(Quiet):
    def do_GET(self):
        if self.path == "/silent":
            r2_is_silent.set()
        self.answer(200)

    def do_HEAD(self):
        self.reply(404)

    def do_PUT(self):
        self.rfile.read(int(self.headers["Content-Length"]))
        self.reply(200)

    def reply(self, status):
        if r2_is_silent.is_set():
            time.sleep(600)
        self.answer(status, headers=[("ETag", '"x"')])


class DeepL(Quiet):
    def do_GET(self):
        time.sleep(600)

    do_POST = do_GET


for port, service in ((9000, R2), (9001, DeepL)):
    threading.Thread(target=ThreadingHTTPServer(("", port), service).serve_forever, daemon=True).start()
ThreadingHTTPServer(("", 80), Cloudflare).serve_forever()
