"""Voice-over for the demo video: a small text-to-speech process the recorder keeps open.

Runs in the Kokoro venv (Kokoro-82M, open weights, runs locally, nothing leaves the machine):
    $KOKORO_PY demo/tts.py <cache dir>
Reads one JSON line per request ({"text": ...}) on stdin, answers one JSON line ({"path": ..., "secs": ...}) on stdout.
Lines are cached by voice, speed and text, so a re-recording renders only new lines.
Voice and speed: DEMO_VOICE_NAME (default af_heart), DEMO_VOICE_SPEED (default 1.0).
"""
import hashlib
import json
import os
import re
import sys

import numpy as np
import soundfile as sf
from kokoro import KPipeline

RATE = 24000
# Spoken forms of names the model would read wrongly.
SAY = [
    (r"\bSimpl-Open\b", "Simple Open"),
    (r"\bSimpl\b", "Simple"),
    (r"\bR4\.1\b", "release 4.1"),
    (r"\bUI\b", "U.I."),
    (r"\bUIs\b", "U.I.s"),
    (r"\bEDC\b", "E.D.C."),
    (r"\bIAA\b", "I.A.A."),
    (r"\bPDF\b", "P.D.F."),
]


def spoken(text):
    t = text
    for pat, rep in SAY:
        t = re.sub(pat, rep, t)
    # words in capitals (STOPPED, COMPLETED) are read as words, not letter by letter
    t = re.sub(r"\b[A-Z]{5,}\b", lambda m: m.group().lower(), t)
    return t


def main():
    cache = sys.argv[1]
    os.makedirs(cache, exist_ok=True)
    voice = os.environ.get("DEMO_VOICE_NAME", "af_heart")
    speed = float(os.environ.get("DEMO_VOICE_SPEED", "1.0"))
    pipe = KPipeline(lang_code=voice[0], repo_id="hexgrad/Kokoro-82M")
    print(json.dumps({"ready": True}), flush=True)
    for line in sys.stdin:
        text = spoken(json.loads(line)["text"])
        key = hashlib.sha1(("%s|%s|%s" % (voice, speed, text)).encode()).hexdigest()[:16]
        path = os.path.join(cache, key + ".wav")
        if not os.path.exists(path):
            parts = [np.asarray(a, dtype=np.float32) for _, _, a in pipe(text, voice=voice, speed=speed)]
            sf.write(path, np.concatenate(parts) if parts else np.zeros(RATE // 10, dtype=np.float32), RATE)
        print(json.dumps({"path": path, "secs": sf.info(path).duration, "text": text}), flush=True)


if __name__ == "__main__":
    main()
