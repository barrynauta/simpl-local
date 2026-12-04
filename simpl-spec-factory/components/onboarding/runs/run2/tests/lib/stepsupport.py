"""Shared helpers of the step library: parameter types, the one resolve() helper for
placeholders, JSON paths and the problem check of decision D4."""
import json
import re
import uuid

import parse
from behave import register_type

from . import config, domain
from .client import TOKENS, SkipScenario, call


@parse.with_pattern(r'[^"]+')
def _q(text):
    return text


@parse.with_pattern(r'[^"]*')
def _qe(text):
    return text


@parse.with_pattern(r"GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS|TRACE")
def _method(text):
    return text


@parse.with_pattern(r"true|false")
def _bool(text):
    return text == "true"


register_type(Q=_q, QE=_qe, M=_method, B=_bool)


# ---------------------------------------------------------------- placeholders

PLACEHOLDER = re.compile(r"\{([A-Z][A-Z0-9_]*)(?::([^{}]*))?\}")


def current_alias(context):
    if context.req_alias:
        return context.req_alias
    raise AssertionError("no current onboarding request in this scenario")


def req_entry(context, alias=None):
    alias = alias or current_alias(context)
    if alias not in context.reqs:
        raise AssertionError("unknown onboarding request alias %r" % alias)
    return context.reqs[alias]


def resolve(context, text):
    """Replace every placeholder in a step parameter or body (build lesson of run 1:
    every parameter goes through this one helper, lookup keys included)."""
    if text is None:
        return None

    def repl(match):
        key, arg = match.group(1), match.group(2)
        if key == "RID":
            return context.rid
        if key == "UUID" or key == "UNKNOWN":
            return str(uuid.uuid4())
        if key == "REQ":
            return req_entry(context, arg)["id"]
        if key == "ORG":
            return req_entry(context, arg)["org"]
        if key == "DOC":
            alias, name = (arg.split("|", 1) if "|" in arg else (None, arg))
            req = domain.request_json(req_entry(context, alias)["id"])
            return domain.find_doc(req, resolve(context, name))["id"]
        if key == "TPL":
            tpl = domain.find_template(arg, base=None)
            if not tpl:
                raise AssertionError("no template for %s" % arg)
            return tpl["id"]
        if key == "TPLDOC":
            ptype, name = arg.split("|", 1)
            tpl = domain.get_template(domain.find_template(ptype)["id"])
            return domain.template_doc_id(tpl, name)
        if key == "PTID":
            return domain.participant_type(arg)["id"]
        if key == "MIME":
            return domain.ensure_mime(resolve(context, arg))
        if key == "CODE":
            return domain.sap_code(int(arg or 0))
        if key == "SUB":
            return TOKENS.claims(arg).get("sub", "")
        if key == "EMAIL":
            return TOKENS.claims(arg).get("email", "")
        if key == "EMAILLOCAL":
            return TOKENS.claims(arg).get("email", "").split("@")[0]
        if key == "UPPER":
            return (arg or "").upper()
        if key == "CLAIM":
            user, claim = arg.split("|", 1)
            value = TOKENS.claims(user).get(claim)
            if value is None:
                raise AssertionError("the token of %s has no claim %s" % (user, claim))
            return str(value)
        if key == "USERNAME":
            return TOKENS.claims(arg).get("preferred_username", arg)
        if key == "TRACE":
            context.vars.setdefault("trace", uuid.uuid4().hex)
            return context.vars["trace"]
        if key == "SPACES":
            return " " * int(arg or 1)
        if key == "LONG":
            return "x" * int(arg)
        if key == "VAR":
            if arg not in context.vars:
                raise AssertionError("no value stored under %r" % arg)
            return str(context.vars[arg])
        if key == "RULE":
            return context.vars["rule:" + arg]
        if key == "CRED":
            value = domain.credential_id(int(arg or 48))
            context.vars["cred"] = value
            return value
        if key == "PAST":
            return domain.iso(domain.now_utc() - domain.datetime.timedelta(days=int(arg or 1)))
        if key == "FUTURE":
            return domain.iso(domain.now_utc() + domain.datetime.timedelta(days=int(arg or 1)))
        if key == "VALIDATION":
            return "%s/%s-%s" % (config.VALIDATION_BASE, context.rid, re.sub(r"[^A-Za-z0-9_-]", "-", arg or "x"))
        return match.group(0)

    previous = None
    while previous != text:
        previous = text
        text = PLACEHOLDER.sub(repl, text)
    return text


def resolve_json(context, text):
    resolved = resolve(context, text)
    try:
        return json.loads(resolved)
    except ValueError as exc:
        raise AssertionError("step body is not JSON after resolving: %s\n%s" % (exc, resolved))


# ---------------------------------------------------------------- JSON paths

SEG = re.compile(r"([^.\[\]]+)|\[(\d+)\]")


def get_path(obj, path, missing=KeyError):
    if path in ("$", ""):
        return obj
    cur = obj
    for name, index in SEG.findall(path):
        if index:
            idx = int(index)
            if not isinstance(cur, list) or idx >= len(cur):
                if missing is KeyError:
                    raise KeyError(path)
                return missing
            cur = cur[idx]
        else:
            if isinstance(cur, list) and name.isdigit():
                idx = int(name)
                if idx >= len(cur):
                    if missing is KeyError:
                        raise KeyError(path)
                    return missing
                cur = cur[idx]
                continue
            if not isinstance(cur, dict) or name not in cur:
                if missing is KeyError:
                    raise KeyError(path)
                return missing
            cur = cur[name]
    return cur


ABSENT = object()


# ---------------------------------------------------------------- problems (D4)

PROBLEM_MEMBERS = {"type", "title", "status", "detail", "instance"}
UUID_URN = re.compile(r"^urn:uuid:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
LEAKS = ("Exception", "java.", "org.springframework", "org.hibernate", "\tat ", "SQLState", "select ", "SELECT ")


def check_problem(resp, ptype, status):
    assert resp.status == status, "expected status %s, got %r" % (status, resp)
    assert resp.content_type == "application/problem+json", \
        "expected media type application/problem+json, got %r (%r)" % (resp.content_type, resp)
    body = resp.json
    assert isinstance(body, dict), "problem body is not a JSON object: %r" % resp
    assert set(body.keys()) == PROBLEM_MEMBERS, "problem members must be exactly %s, got %s" % (
        sorted(PROBLEM_MEMBERS), sorted(body.keys()))
    assert body["type"] == config.PROBLEM_PREFIX + ptype, "problem type %r, expected %r" % (
        body["type"], config.PROBLEM_PREFIX + ptype)
    assert body["status"] == status, "problem status member %r" % body["status"]
    assert isinstance(body["title"], str) and body["title"].strip(), "problem title missing"
    assert isinstance(body["detail"], str), "problem detail missing"
    assert UUID_URN.match(str(body["instance"])), "problem instance %r is not urn:uuid:<uuid>" % body["instance"]
    for leak in LEAKS:
        assert leak not in body["detail"] and leak not in body["title"], "problem leaks %r: %r" % (leak, body)


def skip_on(context, exc):
    context.scenario.skip(str(exc))


def skippable(fn):
    def wrapper(context, *args, **kwargs):
        try:
            return fn(context, *args, **kwargs)
        except SkipScenario as exc:
            skip_on(context, exc)
    wrapper.__name__ = fn.__name__
    wrapper.__doc__ = fn.__doc__
    return wrapper


# ---------------------------------------------------------------- sending

CREATE_PATH = "/tier1/v2/onboardingRequests"


def _remember_created(context, user, body_sent):
    resp = context.resp
    if resp.method == "POST" and resp.url.endswith(CREATE_PATH) and resp.status == 201 and isinstance(resp.json, dict):
        alias = "created" if "created" not in context.reqs else "created%d" % len(context.reqs)
        org = resp.json.get("organization") or (body_sent or {}).get("organization")
        context.reqs[alias] = {"id": resp.json["id"], "owner": user, "org": org}
        context.req_alias = alias
        context.created.append((resp.json["id"], user))
        TOKENS.forget(user)


def send(context, user, method, path, body=None, raw=None, ctype=None, headers=None, no_token=False,
         token=None, null_body=False, params=None):
    """Send one API call; the user name, the path and header values go through resolve()."""
    user = resolve(context, user) if user else None
    path = resolve(context, path)
    if headers:
        headers = {k: resolve(context, v) for k, v in headers.items()}
    if null_body:
        ctype = "application/json-null"
        body = None
    context.resp = call(method, path, user=user, token=token, body=body, raw=raw, content_type=ctype,
                        headers=headers, base=context.base, params=params, no_token=no_token)
    _remember_created(context, user, body if isinstance(body, dict) else None)
    _remember_mime(context, method, path)
    return context.resp


def _remember_mime(context, method, path):
    """A MIME type a scenario creates is deleted after it, also when a step fails."""
    resp = context.resp
    if method == "POST" and path.rstrip("/").endswith("/v1/mimeTypes") and resp.status == 201 \
            and isinstance(resp.json, dict) and resp.json.get("id"):
        mime_id = resp.json["id"]
        context.cleanups.append(lambda: call("DELETE", "/v1/mimeTypes/" + mime_id, user=domain.MANAGER))
