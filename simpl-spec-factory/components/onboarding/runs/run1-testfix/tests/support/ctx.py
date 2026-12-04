"""Context helpers shared by the step modules (placeholders, calls, JSON paths)."""
import datetime as dt
import json
import re
import uuid

from . import domain

PLACEHOLDER = re.compile(r"\{([A-Z][A-Z0-9_]*)(?::([^{}]*))?\}")


def resolve(context, text):
    """Replaces {NAME} and {NAME:arg} placeholders.

    {RID} run id; {R1} request id of alias R1; {ORG:R1} its organisation name;
    {DOC:R1:Main document} a document id; {TEMPLATE} current template id;
    {DOCTPL:Main document} a document template id of the current template;
    {UUID} a random UUID; {MIME:application/pdf} a managed mime type id;
    {PTYPE:CONSUMER} a participant type id; {CODE1}, {CODE2} identity codes;
    {RULE:P1} a rule id; {VAR:name} a saved value; {NOW:+1d} an ISO instant;
    {LONG:256} a string of that many letters; {EIDAS_ATTR} a catalogue eIDAS attribute id."""
    if text is None:
        return None

    def sub(match):
        name, arg = match.group(1), match.group(2)
        if name == "RID":
            return context.rid
        if name == "UUID":
            return str(uuid.uuid4())
        if name == "ORG":
            return context.orgs[arg]
        if name == "DOC":
            alias, doc = arg.split(":", 1)
            return domain.document_id(domain.request_body(context.aliases[alias]), doc)
        if name == "TEMPLATE":
            return context.vars["templates"][arg] if arg else context.template["id"]
        if name == "DOCTPL":
            return domain.doc_template_ids(context.template)[arg]
        if name == "MIME":
            return domain.mime_type_id(arg)
        if name == "PTYPE":
            return domain.participant_type_id(arg)
        if name.startswith("CODE") and name[4:].isdigit():
            return domain.identity_codes()[int(name[4:]) - 1]
        if name == "RULE":
            return context.vars["rules"][arg]
        if name == "VAR":
            return str(context.vars[arg])
        if name == "NOW":
            return domain.iso(domain.now() + _delta(arg or "+0d"))
        if name == "LONG":
            return "a" * int(arg)
        if name == "VALIDATION_URI":
            from . import config
            return f"{config.VALIDATION_URI_BASE}/{context.rid}/{arg}"
        if name in ("EMAIL", "EMAIL_UPPER"):
            from . import auth
            from .ctx_users import user_name
            email = auth.user_claims(user_name(context, arg)).get("email") or ""
            return email if name == "EMAIL" else email[1:-1].upper()
        if name == "CREDENTIAL_ID":
            from . import base58
            return base58.credential_id(48)
        if name == "SPACES":
            return " " * int(arg)
        if name == "EIDAS_ATTR":
            return domain.eidas_catalogue()[0]["id"]
        if name in context.aliases:
            return context.aliases[name]
        raise KeyError(f"unknown placeholder {match.group(0)}")
    # Inner placeholders first: "{DOCTPL:Name {RID}}" resolves {RID}, then the outer one.
    for _ in range(4):
        new = PLACEHOLDER.sub(sub, text)
        if new == text:
            break
        text = new
    return text


def _delta(spec):
    m = re.fullmatch(r"([+-])(\d+)([smhd])", spec)
    assert m, f"bad time offset {spec!r}"
    sign = 1 if m.group(1) == "+" else -1
    unit = {"s": "seconds", "m": "minutes", "h": "hours", "d": "days"}[m.group(3)]
    return sign * dt.timedelta(**{unit: int(m.group(2))})


def body_from(context):
    text = resolve(context, context.text)
    if text is not None and text.strip() == "null":
        return None, "null"  # testfix: send the JSON literal null, not an empty body
    try:
        return json.loads(text), None
    except ValueError:
        return None, text


def call(context, user, method, path, json_body=None, raw=None, token=None, headers=None,
         content_type="application/json", params=None):
    user = context.vars.get("users", {}).get(user, user)
    context.response = context.api.call(method, resolve(context, path), user=user, json=json_body, data=raw,
                                        token=token, headers=headers, content_type=content_type, params=params)
    return context.response


def user_arg(user):
    return None if user in ("nobody", "an anonymous caller") else user


def _get_path(body, path):
    cur = body
    for part in re.findall(r"[^.\[\]]+|\[\d+\]", path):
        if part.startswith("["):
            idx = int(part[1:-1])
            if not isinstance(cur, list) or idx >= len(cur):
                return _ABSENT
            cur = cur[idx]
        else:
            if not isinstance(cur, dict) or part not in cur:
                return _ABSENT
            cur = cur[part]
    return cur


class _Absent:
    def __repr__(self):
        return "<absent>"


_ABSENT = _Absent()


def response_json(context):
    try:
        return context.response.json()
    except ValueError:
        raise AssertionError(f"response is not JSON: {context.response.status_code} {context.response.text[:300]}")


