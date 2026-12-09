import base64
import json
import random
import re
import string
import time
import uuid

B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
RUN_ID = uuid.uuid4().hex[:8]


def new_uuid():
    return str(uuid.uuid4())


def new_cred_id():
    return "z" + "".join(random.choice(B58) for _ in range(47))


def now_iso():
    return time.strftime("%Y-%m-%dT%H:%M:%S.000Z", time.gmtime())


def jwt_claims(token):
    try:
        part = token.split(".")[1]
        part += "=" * (-len(part) % 4)
        return json.loads(base64.urlsafe_b64decode(part))
    except Exception:
        return {}


def bearer_claims(auth_header):
    if not auth_header or not auth_header.lower().startswith("bearer "):
        return None
    return jwt_claims(auth_header[7:])


def scopes_of(claims):
    s = (claims or {}).get("scope", "")
    return set(s.split()) if isinstance(s, str) else set(s)


PLACEHOLDER = re.compile(r"\{([A-Za-z][A-Za-z0-9_]*)\}")


def resolve(ctx, text):
    """Every step parameter that may hold a placeholder such as {P} or {RID} goes through here."""
    if not isinstance(text, str):
        return text

    def sub(m):
        name = m.group(1)
        v = ctx.vars.get(name)
        return str(v) if v is not None else m.group(0)

    return PLACEHOLDER.sub(sub, text)
