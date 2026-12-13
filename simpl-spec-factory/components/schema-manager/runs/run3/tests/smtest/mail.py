"""Read the Provider e-mails (D25) the stack sent.

Two sources, chosen by environment:
- default: Mailpit HTTP API at MAIL_API_URL (build profile, 'mail' entry);
- APPRISE_JOURNAL_URL set: the recorder of an Apprise stub (D41) that answers a JSON list
  of {"recipient", "title", "body"} (stubs/stub_server.py serves this at /__journal/apprise).

Schema names are unique per scenario, so a message belongs to a scenario when its subject
or body names the schema.
"""
import time

import requests

from . import config


def _mailpit_messages(text):
    r = requests.get(f"{config.MAIL_API_URL}/search", params={"query": f'"{text}"', "limit": 500}, timeout=30)
    r.raise_for_status()
    out = []
    for m in r.json().get("messages") or []:
        full = requests.get(f"{config.MAIL_API_URL}/message/{m['ID']}", timeout=30)
        full.raise_for_status()
        fj = full.json()
        body = fj.get("Text") or fj.get("HTML") or ""
        to = [a.get("Address") for a in (fj.get("To") or m.get("To") or [])]
        out.append({"subject": fj.get("Subject") or m.get("Subject") or "", "body": body,
                    "recipients": to, "created": m.get("Created") or fj.get("Date") or ""})
    return [m for m in out if text in m["body"] or text in m["subject"]]


def _apprise_messages(text):
    r = requests.get(config.APPRISE_JOURNAL_URL, timeout=30)
    r.raise_for_status()
    out = []
    for i, call in enumerate(r.json()):
        body = str(call.get("body") or "")
        subject = str(call.get("title") or "")
        rec = call.get("recipient") or call.get("urls") or call.get("to") or ""
        recipients = rec if isinstance(rec, list) else [rec]
        out.append({"subject": subject, "body": body, "recipients": recipients, "created": str(i).zfill(8)})
    return [m for m in out if text in m["body"] or text in m["subject"]]


def messages_about(text):
    if config.APPRISE_JOURNAL_URL:
        return _apprise_messages(text)
    return _mailpit_messages(text)


def wait_for(text, subject, timeout=None):
    """Poll until at least one message with this exact subject names the text."""
    deadline = time.time() + (timeout or config.MAIL_WAIT_SECONDS)
    found = []
    while time.time() < deadline:
        found = [m for m in messages_about(text) if m["subject"].strip() == subject]
        if found:
            time.sleep(1.0)  # let the other recipients' copies arrive
            return [m for m in messages_about(text) if m["subject"].strip() == subject]
        time.sleep(1.0)
    return found


def settle_and_read(text):
    """For 'no e-mail' checks: wait the negative window, then read."""
    time.sleep(config.MAIL_NEGATIVE_WAIT_SECONDS)
    return messages_about(text)
