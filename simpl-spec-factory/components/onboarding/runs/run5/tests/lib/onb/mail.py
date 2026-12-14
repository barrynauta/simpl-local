"""Mailpit read API (build profile: mail through Apprise into Mailpit, read API at MAIL_API_URL)."""
import time

import requests

from . import config


def _get(path, **params):
    resp = requests.get(config.MAIL_API_URL + path, params=params or None, timeout=config.HTTP_TIMEOUT)
    resp.raise_for_status()
    return resp.json()


def _recipients(msg):
    out = []
    for key in ("To", "Cc", "Bcc"):
        for r in msg.get(key) or []:
            out.append((r.get("Address") or "").lower())
    return out


def messages(limit=500):
    return _get("/api/v1/messages", limit=limit).get("messages") or []


def body_of(msg_id):
    full = _get(f"/api/v1/message/{msg_id}")
    return (full.get("Subject") or "") + "\n" + (full.get("Text") or "") + "\n" + (full.get("HTML") or "")


def find(recipient=None, must_contain=(), subject=None, wait=None):
    """Messages to the recipient whose subject equals `subject` (when given) and whose subject or body
    contains every text of must_contain, ignoring case. Polls up to `wait` seconds."""
    wait = config.MAIL_WAIT if wait is None else wait
    deadline = time.time() + wait
    while True:
        hits = []
        for msg in messages():
            if recipient and recipient.lower() not in _recipients(msg):
                continue
            if subject is not None and (msg.get("Subject") or "").strip() != subject:
                continue
            text = None
            if must_contain:
                text = body_of(msg["ID"]).lower()
                if not all(m.lower() in text for m in must_contain):
                    continue
            hits.append(msg)
        if hits or time.time() >= deadline:
            return hits
        time.sleep(1.0)
