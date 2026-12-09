"""The one resolve() helper (build profile lesson of run 1): every step parameter that may
hold a placeholder passes through it before it is sent or compared.

Placeholders:
  {RID}                 the scenario's unique run id (8 lower-case hex characters)
  {name}                a saved value (string, number or object rendered as JSON)
  {name.a.b}            a field of a saved object; list indexes allowed: {R1.documents.0.id}
  {uuid}                a new random UUID on each use
  {repeat:x:N}          the text x repeated N times (for length limits)
  {now}, {now+3600s}, {now-1d}   ISO 8601 UTC instants relative to now
"""
import datetime as _dt
import json
import re
import uuid

_PH = re.compile(r"\{([A-Za-z_][A-Za-z0-9_]*(?:[.:+\-][^{}\s\"]*)?)\}")


def get_path(obj, path):
    cur = obj
    for part in path.split("."):
        if part == "":
            continue
        if isinstance(cur, list):
            cur = cur[int(part)]
        elif isinstance(cur, dict):
            if part not in cur:
                raise KeyError(f"no field '{part}' in {json.dumps(cur)[:300]}")
            cur = cur[part]
        else:
            raise KeyError(f"cannot read '{part}' of {cur!r}")
    return cur


def _instant(expr):
    now = _dt.datetime.now(_dt.timezone.utc).replace(microsecond=0)
    m = re.fullmatch(r"now(?:([+-])(\d+)([smhd]))?", expr)
    if not m:
        return None
    if m.group(1):
        n = int(m.group(2)) * {"s": 1, "m": 60, "h": 3600, "d": 86400}[m.group(3)]
        now = now + _dt.timedelta(seconds=n if m.group(1) == "+" else -n)
    return now.strftime("%Y-%m-%dT%H:%M:%SZ")


def _lookup(ctx_vars, key):
    if key == "uuid":
        return str(uuid.uuid4())
    if key.startswith("repeat:"):
        text = key[len("repeat:"):key.rindex(":")]
        return text * int(key[key.rindex(":") + 1:])
    inst = _instant(key)
    if inst:
        return inst
    head, _, rest = key.partition(".")
    if head not in ctx_vars:
        raise KeyError(f"unknown placeholder {{{key}}}")
    val = ctx_vars[head]
    return get_path(val, rest) if rest else val


def resolve(ctx_vars, text):
    """Replaces every placeholder in text. Unknown placeholders fail loudly."""
    if text is None:
        return None
    if not isinstance(text, str):
        return text

    def sub(m):
        val = _lookup(ctx_vars, m.group(1))
        if isinstance(val, (dict, list)):
            return json.dumps(val)
        if isinstance(val, bool):
            return "true" if val else "false"
        return str(val)

    # repeat until stable, so a saved value may itself hold {RID}
    for _ in range(3):
        new = _PH.sub(sub, text)
        if new == text:
            break
        text = new
    return text


def resolve_json(ctx_vars, text):
    return json.loads(resolve(ctx_vars, text))
