"""Cross-cutting steps: any operation with a placeholder body, the management port (health
and metrics), and business log lookups by field."""
import json
import time

import _types  # noqa: F401
import requests
from behave import step

from obtest import auth, config, logs
from obtest.http import call
from obtest.stepsupport import R, who


def _default_body(method, path):
    if method.upper() not in ("POST", "PUT", "PATCH"):
        return None
    if path.rstrip("/").endswith("/identityAttributes"):
        return []
    return {}


@step('{user:U} calls the operation {method:w} "{path:Q}"')
def call_operation(context, user, method, path):
    """Calls an operation with an empty JSON body where it takes one (the check under test
    comes before body validation in the D5 order)."""
    p = R(context, path)
    body = _default_body(method, p)
    if body is None:
        call(context, method, p, who(context, user))
    else:
        call(context, method, p, who(context, user), body=body)


@step('{user:U} calls the operation {method:w} "{path:Q}" with content type "{ctype:Q}", accept "{accept:Q}" and body')
def call_operation_ct_accept(context, user, method, path, ctype, accept):
    call(context, method, R(context, path), who(context, user), raw=R(context, context.text or ""),
         content_type=None if ctype == "none" else ctype, headers={"Accept": R(context, accept)})


def _management(context, path):
    resp = requests.get(config.MANAGEMENT_URL + path, timeout=config.HTTP_TIMEOUT)
    context.response = resp
    try:
        context.json = resp.json() if resp.content else None
    except ValueError:
        context.json = None
    return resp


@step('I read the health endpoint "{path:Q}"')
def read_health(context, path):
    _management(context, R(context, path))


@step('I read the metrics endpoint')
def read_metrics(context):
    _management(context, "/metrics")


@step('the metrics are in Prometheus text format')
def metrics_prometheus(context):
    r = context.response
    assert r.status_code == 200, f"/metrics answered {r.status_code}"
    ctype = r.headers.get("Content-Type", "")
    assert ctype.startswith("text/plain") or "openmetrics" in ctype, f"Content-Type {ctype!r}"
    assert "# TYPE " in r.text and "# HELP " in r.text, r.text[:300]


@step('the metrics text has a metric whose name contains "{part:Q}"')
def metrics_has(context, part):
    names = {line.split("{")[0].split(" ")[0] for line in context.response.text.splitlines()
             if line and not line.startswith("#")}
    assert any(part in n for n in names), f"no metric name contains {part!r}"


@step('the business log has an event "{op:Q}" whose field "{key:Q}" is "{value:Q}"')
def log_event_field(context, op, key, value):
    want = R(context, value)
    deadline = time.time() + 30
    while True:
        try:
            evs = logs.business_events(context.api_base)
        except logs.LogsUnavailable as exc:
            context.scenario.skip(f"container stdout not readable: {exc}")
            context.log_event = None
            return
        found = [e for e in evs if e.get("businessOperation") == op and str(e.get(key)) == want]
        if found:
            context.log_event = found[-1]
            return
        if time.time() > deadline:
            raise AssertionError(f"no business log event {op} with {key} = {want!r}")
        time.sleep(2)


@step('no log line contains the access token of {user:U}')
def log_lacks_token(context, user):
    tok = auth.token(who(context, user))
    try:
        lines = logs.lines(context.api_base)
    except logs.LogsUnavailable as exc:
        context.scenario.skip(f"container stdout not readable: {exc}")
        return
    sig = tok.split(".")[2][:40]
    bad = [line for line in lines if sig in line or tok[:60] in line]
    assert not bad, f"{len(bad)} log lines contain the token of {user}"


@step('the trace id "{name:Q}" is a new W3C trace id')
def new_trace(context, name):
    import uuid
    context.vars[name] = uuid.uuid4().hex


@step('the response body of the operation is JSON text "{text:Q}"')
def body_json_text(context, text):
    assert json.loads(context.response.text) == json.loads(R(context, text))


@step('each NOTARY user has received {n:d} e-mails with subject "{subject:Q}"')
def notary_mail_count(context, n, subject):
    from obtest import mail
    subject = R(context, subject)
    for notary in ("notary1", "both1"):
        to = auth.user_claims(notary).get("email", "").lower()
        deadline = time.time() + config.MAIL_WAIT_SECONDS
        while True:
            got = [m for m in mail.search(f'subject:"{subject}"')
                   if m.get("Subject") == subject and to in mail.addresses(m.get("To"))]
            if len(got) >= n or time.time() > deadline:
                break
            time.sleep(1)
        assert len(got) == n, f"{notary} received {len(got)} e-mails '{subject}', expected {n}"


# ---- review fixes (SR-06, SR-22, SR-24, SR-25, SR-26, SR-50, SR-51, SR-53) -------------

def _business(context):
    try:
        return logs.business_events(context.api_base)
    except logs.LogsUnavailable as exc:
        context.scenario.skip(f"container stdout not readable: {exc}")
        return None


@step('the business log has an event "{op:Q}" with the trace id "{name:Q}"')
def log_event_trace(context, op, name):
    """Matches this scenario's call through its traceparent (D30 writes the trace id in every
    log line), so an event of another scenario never counts."""
    want = R(context, "{" + name + "}").lower()
    deadline = time.time() + 30
    while True:
        evs = _business(context)
        if evs is None:
            context.log_event = None
            return
        found = [e for e in evs if e.get("businessOperation") == op and str(e.get("traceId", "")).lower() == want]
        if found:
            context.log_event = found[-1]
            return
        if time.time() > deadline:
            raise AssertionError(f"no business log event {op} with traceId {want}")
        time.sleep(2)


@step('I note the business log events of "{name:Q}"')
def note_events(context, name):
    evs = _business(context)
    rid = context.vars[name]["id"]
    context.noted_events = None if evs is None else len([e for e in evs if e.get("onboardingRequestId") == rid])


@step('no further business log event for "{name:Q}" is written within {seconds:d} seconds')
def no_further_events(context, name, seconds):
    if getattr(context, "noted_events", None) is None:
        return
    time.sleep(seconds)
    evs = _business(context)
    if evs is None:
        return
    rid = context.vars[name]["id"]
    now = len([e for e in evs if e.get("onboardingRequestId") == rid])
    assert now == context.noted_events, f"{now - context.noted_events} new business events for {name}"


@step('no business log event contains "{text:Q}"')
def no_business_event_contains(context, text):
    evs = _business(context)
    if evs is None:
        return
    t = R(context, text)
    bad = [e for e in evs if t in json.dumps(e)]
    assert not bad, f"{len(bad)} business events contain {t!r}: {bad[0]}"


@step('no business log event contains the access token of {user:U}')
def no_business_event_token(context, user):
    tok = auth.token(who(context, user))
    evs = _business(context)
    if evs is None:
        return
    sig = tok.split(".")[2][:40]
    bad = [e for e in evs if sig in json.dumps(e) or tok[:60] in json.dumps(e)]
    assert not bad, f"{len(bad)} business events contain the token of {user}"


@step('the participant creation call for "{name:Q}" carried the trace id "{trace:Q}"')
def idp_call_trace(context, name, trace):
    from obtest import stubs
    rid = context.vars[name]["id"]
    want = R(context, "{" + trace + "}").lower()
    calls = [r for r in stubs.requests_to("/idp/participants", "POST") if rid in (r.get("body") or "")]
    assert calls, f"no participant creation call for {rid}"
    headers = {k.lower(): v for k, v in (calls[-1].get("headers") or {}).items()}
    tp = headers.get("traceparent")
    tp = tp[0] if isinstance(tp, list) else tp
    assert tp and want in tp.lower(), f"traceparent {tp!r} does not carry {want}"


@step('each NOTARY user receives an e-mail whose subject is "{subject:Q}" raw or HTML-escaped')
def notary_mail_subject_either(context, subject):
    import html
    from obtest import mail
    raw = R(context, subject)
    accepted = {raw, html.escape(raw, quote=False), html.escape(raw)}
    for notary in ("notary1", "both1"):
        to = auth.user_claims(notary).get("email", "").lower()
        msg = mail.wait_for(lambda s, f: to in mail.addresses(f.get("To")) and f.get("Subject") in accepted,
                            f'to:"{to}"')
        assert msg, f"no e-mail with subject {raw!r} (raw or escaped) to {notary}"
        context.mail = msg


@step('the HTML part of the e-mail contains "{text:Q}" and not "{raw:Q}"')
def mail_html_escaped(context, text, raw):
    assert context.mail, "no e-mail selected"
    h = context.mail.get("HTML") or ""
    assert h, "the e-mail has no HTML part"
    assert R(context, text) in h, f"HTML part lacks {text!r}"
    assert R(context, raw) not in h, f"HTML part holds the raw {raw!r}"


@step('the e-mail to the applicant is not addressed to a NOTARY user')
def applicant_mail_not_to_notary(context):
    from obtest import mail
    assert context.mail, "no e-mail selected"
    rcpt = mail.addresses(context.mail.get("To")) + mail.addresses(context.mail.get("Cc")) + \
        mail.addresses(context.mail.get("Bcc"))
    for notary in ("notary1", "both1"):
        to = auth.user_claims(notary).get("email", "").lower()
        assert to not in rcpt, f"the applicant e-mail also went to {notary}"


@step('the metrics text has a duration metric with a per-operation label')
def metrics_duration(context):
    import re
    ok = False
    for line in context.response.text.splitlines():
        if not line or line.startswith("#"):
            continue
        name = line.split("{")[0].split(" ")[0]
        if ("duration" in name or "_seconds" in name) and re.search(r'\b(uri|operation|path)="', line):
            ok = True
            break
    assert ok, "no duration metric with a uri, operation or path label"
