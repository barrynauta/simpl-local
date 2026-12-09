"""Mailpit read API (decision E6, D20, D71)."""
import time

import requests

from . import config


def search(query):
    resp = requests.get(f"{config.MAIL_API_URL}/api/v1/search", params={"query": query, "limit": 200},
                        timeout=10)
    resp.raise_for_status()
    return resp.json().get("messages", [])


def message(msg_id):
    resp = requests.get(f"{config.MAIL_API_URL}/api/v1/message/{msg_id}", timeout=10)
    resp.raise_for_status()
    return resp.json()


def addresses(field):
    return [(a.get("Address") or "").lower() for a in (field or [])]


def wait_for(predicate, query, timeout=None):
    """Polls until a message matching predicate(summary, full) exists; returns the full message."""
    deadline = time.time() + (timeout or config.MAIL_WAIT_SECONDS)
    while True:
        for m in search(query):
            full = message(m["ID"])
            if predicate(m, full):
                return full
        if time.time() > deadline:
            return None
        time.sleep(1)


def body_text(full):
    return (full.get("Text") or "") + "\n" + (full.get("HTML") or "")
