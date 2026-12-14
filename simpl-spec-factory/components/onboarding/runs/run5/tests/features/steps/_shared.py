"""Shared helpers of the step modules (not a step module itself: it defines no steps)."""
import json
import os
import sys

_LIB = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "lib"))
if _LIB not in sys.path:
    sys.path.insert(0, _LIB)

import parse  # noqa: E402
from behave import register_type  # noqa: E402

from onb import config  # noqa: E402
from onb.resolve import get_path, resolve  # noqa: E402


@parse.with_pattern(r'"?[A-Za-z][A-Za-z0-9_-]*"?')
def _user(text):
    return text.strip('"')


@parse.with_pattern(r"GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS")
def _method(text):
    return text


@parse.with_pattern(r'[^"]*')
def _quoted(text):
    return text


try:
    register_type(U=_user, M=_method, Q=_quoted)
except Exception:  # registered twice when several modules import this one
    pass


def R(context, text):
    return resolve(context, text)


def body_from(context, text):
    """Docstring to JSON after resolving placeholders; empty text means no body."""
    text = R(context, text or "")
    if not text.strip():
        return None
    return json.loads(text)


def field(obj, path):
    return get_path(obj, path)


def as_text(value):
    if isinstance(value, bool):
        return "true" if value else "false"
    if value is None:
        return "null"
    if isinstance(value, (dict, list)):
        return json.dumps(value)
    return str(value)


def last(context):
    resp = getattr(context, "response", None)
    assert resp is not None, "no response yet in this scenario"
    return resp


def backend_base(name):
    name = name.lower()
    if name in ("store-down", "store down"):
        return config.STORE_DOWN_API_URL
    if name in ("eidas-off", "eidas off"):
        return config.EIDAS_OFF_API_URL
    if name in ("main", "management"):
        return config.MANAGEMENT_URL
    raise AssertionError(f"unknown backend {name}")
