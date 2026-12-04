"""Reads e-mails from the Mailpit API (decisions D20, E6)."""
import time

import requests

from . import config


def search(text):
    resp = requests.get(f"{config.MAIL_API_URL}/api/v1/search",
                        params={"query": f'"{text}"', "limit": 200}, timeout=10)
    resp.raise_for_status()
    return resp.json().get("messages", []) or []


def message(message_id):
    resp = requests.get(f"{config.MAIL_API_URL}/api/v1/message/{message_id}", timeout=10)
    resp.raise_for_status()
    return resp.json()


def addresses(summary):
    return [a.get("Address", "").lower() for a in (summary.get("To") or [])]


def to(text, recipient):
    return [m for m in search(text) if recipient.lower() in addresses(m)]


def wait_for(text, recipient, predicate=lambda m: True, timeout=None, settle=2.0):
    """Messages that mention `text`, go to `recipient` and satisfy `predicate`.
    Waits for the first one, then `settle` seconds more to catch duplicates."""
    deadline = time.time() + (timeout or config.MAIL_WAIT_SECONDS)
    found = []
    while time.time() < deadline:
        found = [m for m in to(text, recipient) if predicate(m)]
        if found:
            time.sleep(settle)
            return [m for m in to(text, recipient) if predicate(m)]
        time.sleep(1)
    return found


def full_text(summary):
    msg = message(summary["ID"])
    return (msg.get("Subject") or ""), (msg.get("Text") or ""), (msg.get("HTML") or "")
