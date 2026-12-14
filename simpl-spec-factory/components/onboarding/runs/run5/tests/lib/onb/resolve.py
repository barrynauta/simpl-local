"""The one resolve() helper: every step parameter that may hold a placeholder passes through it before it
is sent or compared (build profile lessons_from_run1), including names used only as lookup keys.

Placeholders (all in braces, first character a letter, so JSON bodies are left alone):
  {RID}                  run id of the scenario (unique, lower case)
  {UUID}                 a new random UUID at each occurrence
  {NOW} {NOW:-1d} {NOW:+2h} {NOW:+30m} {NOW:+10s}   UTC instant, ISO 8601 with Z
  {name.path}            a field of a saved object (context.saved), for example {R1.id}, {R1.documents[0].id}
  {REQ}                  id of the last onboarding request the scenario created
  {TEMPLATE}             id of the scenario's current onboarding procedure template
  {TPL:CONSUMER}         id of the template of a participant type
  {PTID:CONSUMER}        id of a participant type
  {MIME:application/pdf} id of a MIME type (created when missing)
  {DOC:R1|Statutes}      id of the document of request R1 whose document template is named Statutes
  {DOCTPL:Statutes}      id of a document template of the current template
  {TPLDOC:CONSUMER|Statutes}  id of a document template of the template of a participant type
  {RULE:P1}              id of a rule the scenario created as P1
  {USERNAME:applicant1}  the user name (preferred_username) of a test user
  {EMAIL:applicant1}     the e-mail of a test user
  {ORG:R1}               organisation name of request R1
  {CREDENTIAL_ID}        a valid credentialId: base58btc of 48 random bytes
  {B58:32}               base58btc of that many random bytes
  {STRING:256}           a string of that many characters ('x'); {STRING:256:a} with another character
  {IA:1}                 code of the n-th identity attribute of the Security Attributes Provider stub catalogue
  {STUB}                 base URL of the stubs as the backend sees them
  {VALIDATION:ok}        validationUri of the scenario's validation stub 'ok'
"""
import datetime as _dt
import os
import re
import uuid

_PATTERN = re.compile(r"\{([A-Za-z_][^{}\"\n]*)\}")
_B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"


def b58encode(data):
    n = int.from_bytes(data, "big")
    out = ""
    while n > 0:
        n, r = divmod(n, 58)
        out = _B58[r] + out
    pad = len(data) - len(data.lstrip(b"\x00"))
    return "1" * pad + out


def random_b58(nbytes):
    data = os.urandom(nbytes)
    while data[0] == 0:
        data = os.urandom(nbytes)
    return b58encode(data)


def now_iso(offset=""):
    t = _dt.datetime.now(_dt.timezone.utc).replace(microsecond=0)
    if offset:
        m = re.fullmatch(r"([+-])(\d+)([dhms])", offset)
        if not m:
            raise ValueError(f"bad NOW offset {offset}")
        n = int(m.group(2)) * (1 if m.group(1) == "+" else -1)
        unit = {"d": "days", "h": "hours", "m": "minutes", "s": "seconds"}[m.group(3)]
        t = t + _dt.timedelta(**{unit: n})
    return t.strftime("%Y-%m-%dT%H:%M:%SZ")


def get_path(obj, path):
    """Field by a dotted path with list indexes: 'documents[0].ruleExecutions[1].status'. '' is the object."""
    if path in ("", None):
        return obj
    cur = obj
    for part in re.findall(r"[^.\[\]]+|\[\d+\]", path):
        if part.startswith("["):
            idx = int(part[1:-1])
            if not isinstance(cur, list) or idx >= len(cur):
                raise KeyError(path)
            cur = cur[idx]
        else:
            if not isinstance(cur, dict) or part not in cur:
                raise KeyError(path)
            cur = cur[part]
    return cur


def _one(context, key):
    from . import domain, stubs  # late import, no cycle at load time
    saved = context.saved
    if key == "RID":
        return context.rid
    if key == "UUID":
        return str(uuid.uuid4())
    if key == "NOW" or key.startswith("NOW:"):
        return now_iso(key[4:] if ":" in key else "")
    if key == "REQ":
        return context.last_request_id
    if key == "TEMPLATE":
        return context.current_template["id"]
    if key == "CREDENTIAL_ID":
        return random_b58(48)
    if key == "STUB":
        from . import config
        return config.STUBS_INTERNAL_URL
    if ":" in key:
        kind, arg = key.split(":", 1)
        if kind == "TPL":
            return domain.template_id(context, arg)
        if kind == "PTID":
            return domain.participant_type_id(context, arg)
        if kind == "MIME":
            return domain.ensure_mime(context, arg)["id"]
        if kind == "DOC":
            req, name = arg.split("|", 1)
            return domain.document_id(context, req, name)
        if kind == "DOCTPL":
            return domain.doc_template_id(context.current_template, arg)
        if kind == "TPLDOC":
            ptype, name = arg.split("|", 1)
            return domain.doc_template_id(domain.get_template_by_type(context, ptype), name)
        if kind == "RULE":
            return saved["rule:" + arg]["id"]
        if kind == "USERNAME":
            return arg
        if kind == "EMAIL":
            from . import config
            return config.email_of(arg)
        if kind == "ORG":
            return saved[arg]["organization"]
        if kind == "B58":
            return random_b58(int(arg))
        if kind == "STRING":
            parts = arg.split(":")
            return (parts[1] if len(parts) > 1 else "x") * int(parts[0])
        if kind == "IA":
            return stubs.IDENTITY_ATTRIBUTE_CODES[int(arg) - 1]
        if kind == "VALIDATION":
            return stubs.validation_uri(context, arg)
        raise KeyError(f"unknown placeholder kind {kind}")
    name, _, path = key.partition(".")
    if name in saved:
        return get_path(saved[name], path)
    raise KeyError(f"unknown placeholder {{{key}}}")


def resolve(context, text):
    """Replace every placeholder; repeat so that a placeholder may build another."""
    if text is None:
        return None
    if not isinstance(text, str):
        return text
    for _ in range(5):
        new = _PATTERN.sub(lambda m: str(_one(context, m.group(1))), text)
        if new == text:
            return new
        text = new
    return text
