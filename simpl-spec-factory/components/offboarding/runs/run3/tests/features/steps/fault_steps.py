"""Clock, Kafka, containers and the database (decisions E108, E115, E117, D118, D125)."""
import json
import re
import time

import requests
from behave import given, step, then, when

from support import api, auth, config, contracts, ctx, kafka, sim, wm
from support.ctx import P, resolve

TEXTS = json.load(open(__import__("os").path.join(__import__("os").path.dirname(__file__), "..", "..", "fixtures", "email-texts.json")))


# ----------------------------------------------------------------- test clock (E117)
@given('the service clock is set to "{instant}"')
def _(context, instant):
    r = requests.put(config.TEST_CLOCK_URL, json={"instant": instant}, timeout=30)
    assert r.status_code in (200, 204), "setting the test clock answered %s: %s" % (r.status_code, r.text[:200])

    def back():
        requests.delete(config.TEST_CLOCK_URL, timeout=30)
    context.cleanups.append(back)
    context.clock_instant = instant


# ----------------------------------------------------------------- Kafka
def _address(context, n):
    return P(context, n).email


@then('exactly one e-mail notice for "{n:W}" is published within {s:d} seconds')
def _(context, n, s):
    msgs = kafka.wait_for(_address(context, n), 1, timeout=s)
    assert msgs, "no e-mail notice was published to %s within %ss" % (_address(context, n), s)
    msgs = kafka.settle(_address(context, n), 8)
    assert len(msgs) == 1, "%d e-mail notices were published, expected 1" % len(msgs)
    context.mail = msgs[0]


@then('at least one e-mail notice for "{n:W}" is published within {s:d} seconds')
def _(context, n, s):
    msgs = kafka.wait_for(_address(context, n), 1, timeout=s)
    assert msgs, "no e-mail notice was published to %s within %ss" % (_address(context, n), s)
    context.mail = msgs[0]
    context.mails = msgs


@then('no e-mail notice for "{n:W}" is published')
def _(context, n):
    msgs = kafka.settle(_address(context, n), 8)
    assert not msgs, "e-mail notices were published: %s" % msgs[:1]


@then('every e-mail notice for "{n:W}" carries the attempt id in its last paragraph')
def _(context, n):
    aid = context.saved["ATTEMPT"]
    for m in kafka.messages_to(_address(context, n)):
        last = m["value"]["message"].strip().split("\n\n")[-1]
        assert aid in last, "the last paragraph has no attempt id: %s" % last


@then('the e-mail notice is plain, with the channel "email" and no cc')
def _(context):
    v = context.mail["value"]
    assert v["channel"] == "email"
    contracts.check("async", "EmailNotification", v, "published e-mail notice")
    assert "cc" not in v or v["cc"] in (None, []), "cc is set: %s" % v.get("cc")
    assert not any(k in v for k in ("specversion", "ce_id", "data", "source")), "the message has an envelope: %s" % sorted(v)
    assert set(v) <= {"channel", "message", "to", "cc", "subject"}, "unexpected members: %s" % sorted(v)
    assert all(isinstance(v[k], str) and v[k] for k in ("message", "to", "subject"))


@then('the e-mail notice carries the Kafka header correlationId')
def _(context):
    assert context.mail["headers"].get("correlationId"), "headers are %s" % context.mail["headers"]


def render(template, **kw):
    out = template
    for k, v in kw.items():
        out = out.replace("{%s}" % k, v)
    return out


@then('the e-mail notice for "{n:W}" is rendered from the texts with the date "{date}"')
def _(context, n, date):
    p = P(context, n)
    v = context.mail["value"]
    org = p.org
    kw = dict(organization=org, dataSpaceName=config.DATA_SPACE_NAME, governanceAuthorityName=config.AUTHORITY_NAME,
              governanceAuthorityContact=config.AUTHORITY_CONTACT, participantId=p.id, offboardedAt=date,
              offboardingId=context.saved["ATTEMPT"])
    subj = render(TEXTS["offb.email.subject"], **kw)
    assert v["subject"] == subj, "subject is %r, expected %r" % (v["subject"], subj)
    paras = [render(TEXTS["offb.email.body." + k], **kw) for k in ("greeting", "what", "effects", "final", "contact", "reference")]
    norm = lambda s: re.sub(r"\s+", " ", s).strip()
    assert norm(v["message"]) == norm(" ".join(paras)), "message is\n%s\nexpected\n%s" % (v["message"], "\n\n".join(paras))
    assert not re.search(r"\{[A-Za-z]+\}", v["message"] + v["subject"]), "a placeholder is left unfilled"
    last = v["message"].strip().split("\n\n")[-1]
    assert norm(last) == norm(paras[-1]), "the last paragraph is not the reference line"
    blank_separated = len([x for x in v["message"].split("\n\n") if x.strip()])
    assert blank_separated == len(paras), "paragraphs are separated by %d blank lines" % (blank_separated - 1)


@then('the e-mail notice holds no carriage return or line feed from the organization of "{n:W}"')
def _(context, n):
    v = context.mail["value"]
    assert "\r" not in v["subject"] and "\n" not in v["subject"], "subject has a line break"
    assert "Bcc:" not in v["subject"]
    assert "\r" not in v["message"], "message has a carriage return"
    # no line of the message may start with the injected header
    assert not any(l.startswith("Bcc:") for l in v["message"].splitlines()), "a header line was injected"


# ----------------------------------------------------------------- containers
def _stop(name):
    ctx.docker("stop", name, check=True, timeout=120)


def _start(name):
    ctx.docker("start", name, check=True)


@given('Kafka is stopped')
def _(context):
    _stop(config.KAFKA_CONTAINER)
    context.cleanups.append(lambda: _start(config.KAFKA_CONTAINER))


@when('Kafka is started again')
def _(context):
    _start(config.KAFKA_CONTAINER)
    time.sleep(10)


@when('the backend is restarted')
def _(context):
    ctx.docker("restart", config.BACKEND_CONTAINER, check=True, timeout=180)
    ctx.wait_ready(config.API_URL)


@when('the backend is killed {s:d} seconds after the call started')
def _(context, s):
    time.sleep(max(0, context.bg["started"] + s - time.time()))
    ctx.docker("kill", config.BACKEND_CONTAINER, check=True)
    context.cleanups.append(lambda: (ctx.docker("start", config.BACKEND_CONTAINER), ctx.wait_ready(config.API_URL)))


@when('the backend is started again')
def _(context):
    ctx.docker("start", config.BACKEND_CONTAINER, check=True)
    ctx.wait_ready(config.API_URL)


@when('the database is stopped {s:d} seconds after the call started')
def _(context, s):
    time.sleep(max(0, context.bg["started"] + s - time.time()))
    _stop(config.POSTGRES_CONTAINER)
    context.cleanups.append(lambda: (ctx.docker("start", config.POSTGRES_CONTAINER), ctx.wait_ready(config.API_URL, 180)))


@when('the database is started again')
def _(context):
    _start(config.POSTGRES_CONTAINER)
    ctx.wait_ready(config.API_URL, 180)


@when('the backend receives SIGTERM {s:d} seconds after the call started')
def _(context, s):
    time.sleep(max(0, context.bg["started"] + s - time.time()))
    context.sigterm_at = time.time()
    ctx.docker("kill", "--signal=SIGTERM", config.BACKEND_CONTAINER, check=True)
    context.cleanups.append(lambda: (ctx.docker("start", config.BACKEND_CONTAINER), ctx.wait_ready(config.API_URL)))


@then('the backend container has exited within {s:d} seconds')
def _(context, s):
    end = context.sigterm_at + s + 2
    while time.time() < end:
        st = ctx.docker("inspect", "-f", "{{.State.Status}}", config.BACKEND_CONTAINER).stdout.strip()
        if st == "exited":
            return
        time.sleep(0.5)
    raise AssertionError("the backend container did not exit within %s seconds of SIGTERM" % s)


@step('the lock of "{n:W}" has expired and the recovery job has run')
def _(context, n):
    time.sleep(125 + 6)


@then('the attempt of "{n:W}" is found from its e-mail notice')
def _(context, n):
    msgs = kafka.wait_for(_address(context, n), 1, timeout=60)
    assert msgs, "no e-mail notice for %s" % n
    last = msgs[-1]["value"]["message"].strip().split("\n\n")[-1]
    m = re.search(r"Reference: ([0-9a-fA-F-]{36})", last)
    assert m, "no attempt id in %r" % last
    context.saved["ATTEMPT"] = m.group(1)


# database dump and restore (decision D125)
@when('the database is dumped, dropped, restored and the backend restarted')
def _(context):
    c = config.POSTGRES_CONTAINER
    ctx.docker("stop", config.BACKEND_CONTAINER, check=True, timeout=120)
    r = ctx.docker("exec", c, "sh", "-c", "pg_dump -U %s %s > /tmp/offb-test.dump" % (config.POSTGRES_USER, config.POSTGRES_DB), check=True, timeout=300)
    ctx.docker("exec", c, "psql", "-U", config.POSTGRES_USER, "-d", "postgres", "-c",
               "DROP DATABASE %s WITH (FORCE)" % config.POSTGRES_DB, check=True)
    ctx.docker("exec", c, "psql", "-U", config.POSTGRES_USER, "-d", "postgres", "-c",
               "CREATE DATABASE %s OWNER %s" % (config.POSTGRES_DB, config.POSTGRES_USER), check=True)
    ctx.docker("exec", c, "sh", "-c", "psql -U %s -d %s -f /tmp/offb-test.dump" % (config.POSTGRES_USER, config.POSTGRES_DB), check=True, timeout=300)
    ctx.docker("start", config.BACKEND_CONTAINER, check=True)
    ctx.wait_ready(config.API_URL, 180)


@then('the attempt read again has the same body as before')
def _(context):
    before = context.attempts[-1]
    r = api.call("GET", "/participants/%s/offboardings/%s" % (before["participant"]["id"], before["id"]), user="operator1")
    assert r.status == 200, "reading the attempt after the restore answered %s" % r.status
    after = r.json
    for k in set(before) | set(after):
        if k == "notification":
            continue
        assert before.get(k) == after.get(k), "member %s differs after the restore: %r vs %r" % (k, before.get(k), after.get(k))


@then('no second e-mail notice for "{n:W}" is published')
def _(context, n):
    msgs = kafka.settle(_address(context, n), 8)
    assert len(msgs) <= 1, "%d e-mail notices exist, a refused repeat must not add one" % len(msgs)


@then('the attempt of "{n:W}" shows the notification "{state:W}" within {s:d} seconds')
def _(context, n, state, s):
    p = P(context, n)
    end = time.time() + s
    seen = None
    while time.time() < end:
        r = api.call("GET", "/participants/%s/offboardings/%s" % (p.id, context.saved["ATTEMPT"]), user="operator1")
        seen = r.json.get("notification") if r.status == 200 and r.json else r.status
        if seen == state:
            return
        time.sleep(2)
    raise AssertionError("the notification is %s after %s seconds, expected %s" % (seen, s, state))


@then('the organization in the e-mail notice is cut to 255 characters')
def _(context):
    raise NotImplementedError
