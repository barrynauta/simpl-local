"""Reads Provider e-mails from the mail stub (Mailpit HTTP API /api/v1, D41 and build.yaml).
The mailbox is shared, so e-mails are matched to a scenario by the unique schema name in
their body."""
import time

import requests

from . import config


def _get(path, **params):
    resp = requests.get(config.MAIL_API_URL + path, params=params, timeout=30)
    resp.raise_for_status()
    return resp.json()


def _summaries():
    """Recent message summaries, newest first (search endpoint, then the plain list)."""
    data = _get("/messages", limit=500)
    return data.get("messages") or []


def _full(message_id):
    return _get(f"/message/{message_id}")


def _recipients(full):
    out = []
    for key in ("To", "Cc", "Bcc"):
        for r in full.get(key) or []:
            addr = (r or {}).get("Address")
            if addr:
                out.append(addr.lower())
    return out


_full_cache = {}


def messages_for(schema_name, subject=None):
    """All e-mails whose text mentions schema_name (and, if given, with this exact subject)."""
    found = []
    try:
        summaries = _get("/search", query=schema_name, limit=200).get("messages") or []
    except requests.RequestException:
        summaries = []
    if not summaries:
        summaries = _summaries()
    for s in summaries:
        if subject is not None and (s.get("Subject") or "").strip() != subject:
            continue
        mid = s.get("ID")
        if mid not in _full_cache:
            _full_cache[mid] = _full(mid)
        full = _full_cache[mid]
        text = (full.get("Text") or "") + "\n" + (full.get("HTML") or "")
        if schema_name in text or schema_name in (full.get("Subject") or ""):
            found.append({
                "id": mid,
                "subject": (full.get("Subject") or "").strip(),
                "text": full.get("Text") or "",
                "recipients": _recipients(full),
                "created": s.get("Created") or full.get("Date") or "",
            })
    return found


def wait_for(schema_name, subject, timeout=None):
    deadline = time.time() + (timeout if timeout is not None else config.MAIL_WAIT_SECONDS)
    while True:
        msgs = messages_for(schema_name, subject)
        if msgs or time.time() >= deadline:
            return msgs
        time.sleep(1.0)


def quiet(schema_name, subject=None, seconds=None):
    """Waits the quiet period, then returns what arrived (expected: nothing)."""
    time.sleep(seconds if seconds is not None else config.MAIL_QUIET_SECONDS)
    return messages_for(schema_name, subject)
