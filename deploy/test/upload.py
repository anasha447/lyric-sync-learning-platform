"""Uploads songs straight to the backend, because Traefik keeps /api/admin closed. Prints one line for each.

  upload.py <how many>   → status, seconds, Retry-After, song id
"""

import json
import sys
import time
import urllib.error
import urllib.request

# 8 seconds of silence: MP3 frames that hold only zeros
MP3 = (b"\xff\xfb\x90\xc0" + bytes(413)) * 307
FIELDS = {
    "lrcText": "[00:00.50]Am Brunnen vor dem Tore\n[00:04.00]Da steht ein Lindenbaum\n",
    "artistName": "Testchor", "cefrLevel": "A2", "licenseType": "own_recording", "licenseNote": "Silence.", "durationMs": "8000",
}


def part(name, value, file=""):
    return f'--limit\r\nContent-Disposition: form-data; name="{name}"{file}\r\n\r\n'.encode() + value + b"\r\n"


for n in range(int(sys.argv[1])):
    # every file is different, or the second upload would find the first one's audio
    audio = MP3 + str(time.time_ns()).encode()
    body = b"".join(part(k, v.encode()) for k, v in {**FIELDS, "title": f"Test {time.time_ns()}"}.items())
    body += part("audio", audio, '; filename="a.mp3"\r\nContent-Type: audio/mpeg') + b"--limit--\r\n"
    request = urllib.request.Request("http://backend:8080/api/admin/songs", body,
                                     {"Content-Type": "multipart/form-data; boundary=limit"})
    started = time.time()
    try:
        answer = urllib.request.urlopen(request, timeout=60)
    except urllib.error.HTTPError as error:
        answer = error
    text = answer.read()
    song = json.loads(text).get("id", "-") if answer.status == 201 else "-"
    print(answer.status, round(time.time() - started, 1), answer.headers.get("Retry-After", "-"), song, flush=True)
