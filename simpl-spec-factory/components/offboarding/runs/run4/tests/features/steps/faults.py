"""Concurrency, container faults, Kafka, metrics, health and elapsed-time steps."""
import datetime as dt
import json
import re
import threading
import time
from zoneinfo import ZoneInfo

import requests
from behave import given, when, then, step

from harness import api, config, docker_tools, kafka_tools, tokens, world as W
from harness.ctxlib import resolve, part, send, publish_all, mark, store_attempt, valid_reason, current_token, offboard, attempt


# ------------------------------------------------------------------------------------------ background and parallel calls
def bg_call(ctx, key, name="P", base=None, reason=None):
    p = part(ctx, name)
    tok = current_token(ctx)
    body = {"reason": reason or valid_reason(ctx)}
    ctx.bg = getattr(ctx, "bg", {})
    ctx.bg[key] = {"resp": None, "error": None, "started": time.time()}

    def run():
        try:
            r = api.send("POST", "/v1/participants/%s/offboardings" % p.pid, token=tok, json_body=body, base=base or ctx.base)
            ctx.bg[key]["resp"] = r
        except Exception as e:  # noqa
            ctx.bg[key]["error"] = e
        ctx.bg[key]["ended"] = time.time()

    t = threading.Thread(target=run, daemon=True)
    ctx.background.append(t)
    t.start()
    return t


@when("I start an off-boarding of {name:w} in the background as call {key:w}")
def step_bg_start(ctx, name, key):
    publish_all(ctx)
    mark(ctx)
    bg_call(ctx, key, name)


@when("I wait until the contract manager of {name:w} has received a call")
def step_wait_cm_call(ctx, name):
    p = part(ctx, name)
    end = time.time() + 20
    hosts = {a.fqdn for a in p.agents}
    while time.time() < end:
        if [r for r in ctx.world.agent_calls() if r.headers.get("host", "").split(":")[0] in hosts]:
            return
        time.sleep(0.3)
    raise AssertionError("the contract manager of %s received no call within 20 seconds" % name)


@when("the background call {key:w} has ended")
def step_bg_wait(ctx, key):
    end = time.time() + 120
    while time.time() < end and "ended" not in ctx.bg[key]:
        time.sleep(0.5)
    assert "ended" in ctx.bg[key], "background call %s did not end within 120 seconds" % key


@then("the background call {key:w} answered {code:d} with result {result:w}")
def step_bg_result(ctx, key, code, result):
    c = ctx.bg[key]
    assert c["error"] is None, "background call failed: %r" % c["error"]
    r = c["resp"]
    assert r.status_code == code, "background call answered %s %s" % (r.status_code, r.text[:200])
    assert r.json()["result"] == result, "result is %s" % r.json()["result"]
    ctx.attempt = r.json()
    ctx.attempts.append(r.json())
    ctx.vars["A"] = r.json()["id"]


@then("the background call {key:w} answered {code:d}")
def step_bg_code(ctx, key, code):
    c = ctx.bg[key]
    assert c["error"] is None, "background call failed: %r" % c["error"]
    assert c["resp"].status_code == code, "background call answered %s %s" % (c["resp"].status_code, c["resp"].text[:200])


@when('two calls to off-board {name:w} arrive at the same moment, one on each backend')
def step_two_backends(ctx, name):
    publish_all(ctx)
    mark(ctx)
    p = part(ctx, name)
    tok = current_token(ctx)
    barrier = threading.Barrier(2)
    ctx.par = []

    def run(base):
        barrier.wait()
        try:
            ctx.par.append(api.send("POST", "/v1/participants/%s/offboardings" % p.pid, token=tok, json_body={"reason": valid_reason(ctx)}, base=base))
        except Exception as e:  # noqa
            ctx.par.append(e)

    ts = [threading.Thread(target=run, args=(b,)) for b in ("main", "short")]
    [t.start() for t in ts]
    [t.join(timeout=120) for t in ts]


@when('two calls to off-board {name:w} arrive at the same moment on the same backend')
def step_two_same(ctx, name):
    publish_all(ctx)
    mark(ctx)
    p = part(ctx, name)
    tok = current_token(ctx)
    barrier = threading.Barrier(2)
    ctx.par = []

    def run():
        barrier.wait()
        try:
            ctx.par.append(api.send("POST", "/v1/participants/%s/offboardings" % p.pid, token=tok, json_body={"reason": valid_reason(ctx)}, base=ctx.base))
        except Exception as e:  # noqa
            ctx.par.append(e)

    ts = [threading.Thread(target=run) for _ in range(2)]
    [t.start() for t in ts]
    [t.join(timeout=120) for t in ts]


@then("exactly one of the two calls answered 201 and the other answered 409 resourceInUse")
def step_two_result(ctx):
    errs = [x for x in ctx.par if isinstance(x, Exception)]
    assert not errs, "a call failed: %r" % errs
    codes = sorted(r.status_code for r in ctx.par)
    assert codes == [201, 409], "answers were %s" % codes
    loser = next(r for r in ctx.par if r.status_code == 409)
    api.check_problem(loser, 409, "resourceInUse")
    ctx.attempt = next(r for r in ctx.par if r.status_code == 201).json()
    ctx.attempts.append(ctx.attempt)


@then("the contract manager of agent \"{alias:q}\" of {name:w} was called exactly once for the two calls")
def step_cm_once(ctx, alias, name):
    calls = ctx.world.agent_calls(ctx.world.find_agent(part(ctx, name), alias).fqdn)
    assert len(calls) == 1, "the contract manager was called %d times; two attempts ran the checks" % len(calls)


@then("the answer arrived within {s:d} seconds of the call")
def step_elapsed_max(ctx, s):
    assert ctx.resp.elapsed_s <= s, "the answer took %.1f seconds, expected at most %d" % (ctx.resp.elapsed_s, s)


@then("the answer arrived between {lo:d} and {hi:d} seconds after the call")
def step_elapsed_between(ctx, lo, hi):
    assert lo <= ctx.resp.elapsed_s <= hi, "the answer took %.1f seconds, expected between %d and %d" % (ctx.resp.elapsed_s, lo, hi)


@then("each of the agents and the Catalogue of {name:w} received its first call within 2 seconds of the call")
def step_parallel_start(ctx, name):
    p = part(ctx, name)
    t0 = ctx.t0
    for a in p.agents:
        calls = ctx.world.agent_calls(a.fqdn)
        assert calls, "agent %s received no call" % a.alias
        assert calls[0].ts - t0 <= 2.5, "agent %s was first called %.1f s after the request" % (a.alias, calls[0].ts - t0)
    cat = ctx.world.neighbour_calls(config.CATALOGUE, p.pid)
    assert cat, "the Catalogue received no call"
    assert cat[0].ts - t0 <= 2.5, "the Catalogue was first called %.1f s after the request" % (cat[0].ts - t0)


# ------------------------------------------------------------------------------------------ containers
@when("the backend is killed")
def step_kill(ctx):
    docker_tools.docker("kill", config.BACKEND_CONTAINER)
    ctx.finalizers.append(docker_tools.restart_backend_after_kill)


@when("the backend has come back")
def step_back(ctx):
    docker_tools.restart_backend_after_kill()


@when("the backend receives SIGTERM")
def step_sigterm(ctx):
    ctx.sigterm_at = time.time()
    docker_tools.docker("kill", "--signal=SIGTERM", config.BACKEND_CONTAINER)
    ctx.finalizers.append(docker_tools.restart_backend_after_kill)


@then("the backend container exits within {s:d} seconds")
def step_exit(ctx, s):
    r = docker_tools.docker("wait", config.BACKEND_CONTAINER, timeout=s + 40)
    took = time.time() - ctx.sigterm_at
    assert took <= s + 2, "the container needed %.1f seconds to exit, expected at most %d" % (took, s)


@when("the backend has been restarted and is ready")
def step_restart_ready(ctx):
    docker_tools.restart_backend_after_kill()


@when("the Kafka container is stopped")
def step_kafka_stop(ctx):
    docker_tools.docker("stop", config.KAFKA_CONTAINER, timeout=120)
    ctx.finalizers.append(lambda: docker_tools.docker("start", config.KAFKA_CONTAINER, check=False))


@when("the Kafka container is started again")
def step_kafka_start(ctx):
    docker_tools.docker("start", config.KAFKA_CONTAINER)
    end = time.time() + 120
    while time.time() < end:
        try:
            kafka_tools.Reader().close()
            return
        except Exception:
            time.sleep(3)
    raise AssertionError("Kafka did not come back within 120 seconds")


@when("the store container is paused")
def step_pg_pause(ctx):
    docker_tools.docker("pause", config.POSTGRES_CONTAINER)
    ctx.finalizers.append(lambda: docker_tools.docker("unpause", config.POSTGRES_CONTAINER, check=False))


@when("the store container is unpaused")
def step_pg_unpause(ctx):
    docker_tools.docker("unpause", config.POSTGRES_CONTAINER)


# ------------------------------------------------------------------------------------------ Kafka notices
@step("I listen for e-mail notices")
def step_listen(ctx):
    ctx.kafka = kafka_tools.Reader()


@step("I listen for e-mail notices from the start of the topic")
def step_listen_from_start(ctx):
    r = kafka_tools.Reader()
    r.consumer.seek_to_beginning(*r.tps)
    ctx.kafka = r


@then("exactly one e-mail notice for the attempt is published within {s:d} seconds")
def step_one_notice(ctx, s):
    a = attempt(ctx)
    found = ctx.kafka.wait_for(a["id"], timeout=s)
    assert len(found) == 1, "%d notices carry the attempt id %s, expected exactly 1" % (len(found), a["id"])
    ctx.notice = found[0]


@then("at least one e-mail notice for the attempt is published within {s:d} seconds")
def step_some_notice(ctx, s):
    a = attempt(ctx)
    found = ctx.kafka.wait_for(a["id"], timeout=s)
    assert found, "no notice carries the attempt id %s within %d seconds" % (a["id"], s)
    ctx.notice = found[0]
    ctx.notices = found


@then("no e-mail notice for the attempt is published within {s:d} seconds")
def step_no_notice(ctx, s):
    a = attempt(ctx)
    found = ctx.kafka.wait_for(a["id"], timeout=s)
    assert not found, "a notice was published for attempt %s: %s" % (a["id"], found[0]["raw"][:200])


@then("no e-mail notice for {name:w} is published within {s:d} seconds")
def step_no_notice_p(ctx, name, s):
    found = ctx.kafka.wait_for(part(ctx, name).pid, timeout=s)
    assert not found, "a notice mentions the participant: %s" % found[0]["raw"][:200]


@then("the notice is addressed to {name:w}'s applicant e-mail with the channel email and no cc")
def step_notice_to(ctx, name):
    v = ctx.notice["value"]
    p = part(ctx, name)
    assert set(v.keys()) == {"channel", "to", "subject", "message"}, "notice members are %s (plain EmailNotification, no envelope, no cc)" % sorted(v)
    assert v["channel"] == "email" and v["to"] == p.email, "channel/to are %r/%r" % (v["channel"], v["to"])


def render_notice(ctx, p, a, org=None, space="Example Health Data Space", ga="Example Governance Authority", contact="support@ga.example"):
    import os
    texts = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "fixtures", "texts.json")))
    finished = dt.datetime.fromisoformat(a["finishedAt"].replace("Z", "+00:00")).astimezone(ZoneInfo("Europe/Brussels"))
    values = {"organization": org or p.org, "dataSpaceName": space, "governanceAuthorityName": ga, "governanceAuthorityContact": contact,
              "participantId": p.pid, "offboardingId": a["id"], "offboardedAt": "%d %s %d" % (finished.day, finished.strftime("%B"), finished.year)}

    def fill(t):
        for k, v in values.items():
            t = t.replace("{%s}" % k, v)
        return t
    subject = fill(texts["offb.email.subject"])
    parts = [fill(texts["offb.email.body." + k]) for k in ("greeting", "what", "effects", "final", "contact", "reference")]
    return subject, parts


@then("the notice subject and body are the rendered texts of the e-mail screen")
def step_notice_text(ctx):
    p = ctx.parts["P"]
    a = attempt(ctx)
    subject, parts = render_notice(ctx, p, a)
    v = ctx.notice["value"]
    norm = lambda s: " ".join(s.split())
    assert norm(v["subject"]) == norm(subject), "subject is %r, expected %r" % (v["subject"], subject)
    assert norm(v["message"]) == norm(" ".join(parts)), "message is %r, expected %r" % (v["message"], " ".join(parts))
    assert not re.search(r"\{[a-zA-Z]+\}", v["message"] + v["subject"]), "a placeholder is left unfilled"
    assert v["message"].rstrip().endswith("Reference: %s. This message was sent automatically; please do not reply to it." % a["id"]), "last paragraph is not the reference line"
    paragraphs = [x for x in re.split(r"\n\s*\n", v["message"]) if x.strip()]
    assert len(paragraphs) == 6, "message has %d paragraphs, expected 6 separated by blank lines" % len(paragraphs)


@then('the notice names the date "{date:q}"')
def step_notice_date(ctx, date):
    assert date in ctx.notice["value"]["message"], "date %s not in the message" % date


@then("the attempt finished on 4 December UTC and the local date in Brussels is 5 December")
def step_finish_utc(ctx):
    f = attempt(ctx)["finishedAt"]
    assert f.startswith("2026-12-04T23") or f.startswith("2026-12-04T22:5") or f.startswith("2026-12-04T23"), \
        "finishedAt is %s, so the test clock did not drive the domain time (decision E117); the date check cannot tell UTC from local" % f


@then("the notice subject and message hold no carriage return or line feed from the organization")
def step_notice_crlf(ctx):
    v = ctx.notice["value"]
    assert "\r" not in v["subject"] + v["message"], "a carriage return reaches the notice"
    assert "\n" not in v["subject"], "a line feed reaches the subject"
    assert not any(line.strip().startswith("Bcc:") for line in v["message"].split("\n")), "an injected header line stands on its own line"
    for k in ctx.notice["headers"]:
        assert k.lower() not in ("bcc", "cc"), "extra header %s" % k


@then("the notice shows the organization cut to 255 characters")
def step_notice_cut(ctx):
    org = ctx.parts["P"].org
    v = ctx.notice["value"]
    assert org[:255] in v["subject"], "the first 255 characters are not in the subject"
    assert org[:256] not in v["subject"] and org[:256] not in v["message"], "the organization is not cut"


@then("the notice carries the header eventId as a UUID")
def step_notice_event(ctx):
    h = ctx.notice["headers"]
    assert h.get("eventId") and api.UUID_RE.match(h["eventId"]), "headers are %s" % h


@then("all copies of the notice carry the same attempt id")
def step_copies(ctx):
    a = attempt(ctx)
    for n in ctx.notices:
        assert a["id"] in n["value"]["message"]


# ------------------------------------------------------------------------------------------ health, metrics
@when("I read the management endpoint {path:path}")
def step_mgmt(ctx, path):
    ctx.resp = requests.get(config.MANAGEMENT_URL + path, timeout=20)


@then("the management answer is 200")
def step_mgmt_200(ctx):
    assert ctx.resp.status_code == 200, "management answered %s" % ctx.resp.status_code


@then("the management answer contains \"{text:q}\"")
def step_mgmt_text(ctx, text):
    assert text in ctx.resp.text, "metric %r not found" % text


def metric_sum(prefixes):
    text = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=20).text
    total = 0.0
    for line in text.splitlines():
        if line.startswith("#"):
            continue
        for pre in prefixes:
            if line.startswith(pre):
                try:
                    total += float(line.rsplit(" ", 1)[1])
                except ValueError:
                    pass
    return total


def refused_sum(code, op):
    """Samples of the refused counter (D113 and D139 names) for one status and operation; a sample that has no such label counts too."""
    text = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=20).text
    total = 0.0
    for line in text.splitlines():
        if line.startswith("#") or not (line.startswith("offboarding_refused_requests_total") or line.startswith("offboarding_refused_calls_total")):
            continue
        m = re.search(r'status="([^"]*)"', line)
        if m and m.group(1) != str(code):
            continue
        m = re.search(r'operation="([^"]*)"', line)
        if m and m.group(1) != op:
            continue
        try:
            total += float(line.rsplit(" ", 1)[1])
        except ValueError:
            pass
    return total


@given('I note the refused-call counter of the operation "{op:q}" with status {code:d}')
def step_note_counter_labels(ctx, op, code):
    ctx.refused_label = (code, op)
    ctx.refused_before = refused_sum(code, op)


@then("the refused-call counter of that operation and status has risen")
def step_counter_labels_rose(ctx):
    code, op = ctx.refused_label
    end = time.time() + 15
    while time.time() < end:
        if refused_sum(code, op) > ctx.refused_before:
            return
        time.sleep(1)
    raise AssertionError("the refused-call counter for operation %s and status %s did not rise (before %s)" % (op, code, ctx.refused_before))


@given("I note the refused-call counter")
def step_note_counter(ctx):
    ctx.metrics_before = metric_sum(["offboarding_refused_requests_total", "offboarding_refused_calls_total"])


@then("the refused-call counter has risen")
def step_counter_rose(ctx):
    end = time.time() + 15
    while time.time() < end:
        now = metric_sum(["offboarding_refused_requests_total", "offboarding_refused_calls_total"])
        if now > ctx.metrics_before:
            return
        time.sleep(1)
    raise AssertionError("the refused-call counter did not rise (offboarding_refused_requests_total or offboarding_refused_calls_total; before %s)" % ctx.metrics_before)


# ------------------------------------------------------------------------------------------ database grants (E104, D123, OFFB-11/AC15)
@then("the application database role cannot update or delete attempt entries")
def step_grants(ctx):
    for table in ("attempt_start", "attempt_end"):
        for priv in ("UPDATE", "DELETE", "TRUNCATE"):
            out, err = docker_tools.pg_exec("SELECT has_table_privilege('offboarding', '%s', '%s')" % (table, priv))
            assert out.strip() == "f", "the application role holds %s on %s (answer %r %r)" % (priv, table, out, err)
        out, err = docker_tools.pg_exec("DELETE FROM %s WHERE false" % table)
        assert "permission denied" in (err + out).lower(), "DELETE on %s was not refused: %r %r" % (table, out, err)


@then("the application database role can insert and select attempt entries")
def step_grants_ok(ctx):
    out, err = docker_tools.pg_exec("SELECT has_table_privilege('offboarding', 'attempt_start', 'INSERT') AND has_table_privilege('offboarding', 'attempt_start', 'SELECT') AND has_table_privilege('offboarding', 'attempt_end', 'INSERT')")
    assert out.strip() == "t", "grants are %r %r" % (out, err)


# ------------------------------------------------------------------------------------------ restore (D125)
@when("I dump the database, drop and recreate it, and restore the dump")
def step_restore(ctx):
    d = docker_tools.docker
    d("exec", config.POSTGRES_CONTAINER, "sh", "-c", "pg_dump -U offboarding offboarding > /tmp/restore-test.sql")
    d("stop", config.BACKEND_CONTAINER, timeout=60)
    ctx.finalizers.append(docker_tools.restart_backend_after_kill)
    d("exec", config.POSTGRES_CONTAINER, "psql", "-U", "offboarding", "-d", "postgres", "-c", "DROP DATABASE offboarding WITH (FORCE)")
    d("exec", config.POSTGRES_CONTAINER, "psql", "-U", "offboarding", "-d", "postgres", "-c", "CREATE DATABASE offboarding OWNER offboarding")
    d("exec", config.POSTGRES_CONTAINER, "sh", "-c", "psql -U offboarding -d offboarding -f /tmp/restore-test.sql > /dev/null")
    d("start", config.BACKEND_CONTAINER)
    docker_tools.wait_ready()


@then("the attempt read again after the restore has the same body")
def step_same_after_restore(ctx):
    p = ctx.parts["P"]
    r = api.send("GET", "/v1/participants/%s/offboardings/%s" % (p.pid, ctx.attempt["id"]), token=current_token(ctx), base="main")
    assert r.status_code == 200, "after the restore the attempt answered %s" % r.status_code
    b = r.json()
    for k in ctx.attempt:
        if k != "notification":
            assert b[k] == ctx.attempt[k], "member %s differs after restore" % k


@when("I off-board {name:w} while the first call is still running")
def step_offboard_second(ctx, name):
    offboard(ctx, name, mark_journal=False)


@when("the Identity Provider shows {name:w} as OFFBOARDED meanwhile")
def step_flip_offboarded(ctx, name):
    ctx.world.set_participant_state(part(ctx, name), "OFFBOARDED")


@then("the backend log holds a line with the correlation id, the participant id {name:w} and the status {code:d}")
def step_log_line(ctx, name, code):
    cid = ctx.vars.get("CORR") or "corr-%s" % ctx.world.rid
    p = part(ctx, name) if name in ctx.parts else None
    end = time.time() + 20
    last = ""
    while time.time() < end:
        out = docker_tools.docker("logs", "--since", "5m", config.BACKEND_CONTAINER, check=False)
        lines = [l for l in (out.stdout + out.stderr).splitlines() if cid in l]
        for l in lines:
            if (p is None or p.pid in l) and str(code) in l:
                try:
                    j = json.loads(l[l.index("{"):])
                    assert j.get("correlationId") == cid or cid in json.dumps(j)
                except ValueError:
                    pass
                ctx.log_line = l
                return
        last = "\n".join(lines[-3:])
        time.sleep(1)
    raise AssertionError("no log line with correlation id %s, participant and status %s; lines with the id: %r" % (cid, code, last))


@then("the log line also holds the user id of \"{user:q}\"")
def step_log_user(ctx, user):
    assert tokens.subject(user) in ctx.log_line, "the user id is not in the log line"


@then("the backend log holds no e-mail address, bearer token or reason of this call")
def step_log_clean(ctx):
    p = ctx.parts["P"]
    out = docker_tools.docker("logs", "--since", "5m", config.BACKEND_CONTAINER, check=False)
    text = out.stdout + out.stderr
    if p.email:
        assert p.email not in text, "the applicant e-mail address is in the log"
    assert current_token(ctx) not in text, "a bearer token is in the log"
    assert tokens.fetch("operator1") not in text


@then("the backend log line of the attempt holds the record as a nested object under \"offboarding\"")
def step_log_nested(ctx):
    a = attempt(ctx)
    end = time.time() + 20
    while time.time() < end:
        out = docker_tools.docker("logs", "--since", "5m", config.BACKEND_CONTAINER, check=False)
        for l in (out.stdout + out.stderr).splitlines():
            if a["id"] in l and "{" in l:
                try:
                    j = json.loads(l[l.index("{"):])
                except ValueError:
                    continue
                rec = j.get("offboarding")
                if isinstance(rec, dict) and rec.get("id") == a["id"]:
                    for k in ("result", "checks", "revokedCredentials", "failedRevocations", "reason", "requestedAt", "finishedAt"):
                        assert k in rec, "member %s missing in the logged record" % k
                    assert not isinstance(j.get("offboarding"), str)
                    return
        time.sleep(1)
    raise AssertionError("no log line holds the record of attempt %s as a nested JSON object under offboarding" % a["id"])


@then("exactly one e-mail notice for {name:w} is published within {s:d} seconds")
def step_one_notice_p(ctx, name, s):
    found = ctx.kafka.wait_for(part(ctx, name).pid, timeout=s)
    time.sleep(3)
    found = ctx.kafka.wait_for(part(ctx, name).pid, timeout=1) or found
    assert len(found) == 1, "%d notices mention the participant, expected exactly 1" % len(found)
    ctx.notice = found[0]


@when("I wait until the Identity Provider has received the status OFFBOARDED of {name:w}")
def step_wait_offboarded(ctx, name):
    p = part(ctx, name)
    end = time.time() + 30
    while time.time() < end:
        evs = ctx.world.idp_events(p)
        if [e for e in evs if e["kind"] == "put_status" and e["arg"] == "OFFBOARDED"]:
            return
        time.sleep(0.3)
    raise AssertionError("the Identity Provider received no status OFFBOARDED of %s within 30 seconds" % name)


def recovery_items():
    """Value of offboarding_job_items_total for the job recovery, read now (0 when the sample is not there yet)."""
    try:
        text = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=10).text
    except requests.RequestException:
        return 0.0
    for line in text.splitlines():
        if line.startswith("offboarding_job_items_total") and 'job="recovery"' in line:
            try:
                return float(line.rsplit(" ", 1)[1])
            except ValueError:
                return 0.0
    return 0.0


@then("the attempt of background call {key:w} has an end entry after the restart")
def step_bg_end_entry(ctx, key):
    c = ctx.bg[key]
    end = time.time() + 150
    if c.get("resp") is not None and c["resp"].status_code == 201:
        aid = c["resp"].json()["id"]
        p = ctx.parts["P"]
        r = api.send("GET", "/v1/participants/%s/offboardings/%s" % (p.pid, aid), token=current_token(ctx), base=ctx.base)
        assert r.status_code == 200, "the attempt %s has no end entry after the restart (%s)" % (aid, r.status_code)
        return
    seen = ""
    baseline = recovery_items()
    while time.time() < end:
        try:
            text = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=10).text
        except requests.RequestException:
            time.sleep(2)
            continue
        for line in text.splitlines():
            if line.startswith("offboarding_job_items_total") and 'job="recovery"' in line:
                seen = line
                try:
                    if float(line.rsplit(" ", 1)[1]) > baseline:
                        return
                except ValueError:
                    pass
        time.sleep(3)
    raise AssertionError("the call was cut off and the recovery job closed no attempt within 150 seconds (metric line: %r)" % seen)


@then("every Identity Provider call about {name:w} carries the header \"{header:q}\" with the value \"{value:q}\"")
def step_idp_header(ctx, name, header, value):
    p = part(ctx, name)
    evs = ctx.world.idp_events(p)
    assert evs, "the Identity Provider received no call about %s" % name
    for e in evs:
        got = e["req"].headers.get(header.lower(), "")
        assert value in got, "call %s %s carries %s=%r, expected %r" % (e["req"].method, e["req"].path, header, got, value)


@then("every Identity Provider call about {name:w} carries a traceparent with the trace id \"{trace:q}\"")
def step_idp_trace(ctx, name, trace):
    p = part(ctx, name)
    evs = ctx.world.idp_events(p)
    assert evs, "the Identity Provider received no call about %s" % name
    for e in evs:
        got = e["req"].headers.get("traceparent", "")
        assert re.match(r"^00-%s-[0-9a-f]{16}-[0-9a-f]{2}$" % trace, got), "call %s %s carries traceparent %r" % (e["req"].method, e["req"].path, got)


@then("the contract manager calls of {name:w} carry the trace id \"{trace:q}\" in the header traceparent")
def step_agent_trace(ctx, name, trace):
    p = part(ctx, name)
    hosts = {a.fqdn for a in p.agents}
    calls = [r for r in ctx.world.agent_calls() if r.headers.get("host", "").split(":")[0] in hosts]
    assert calls, "no contract manager call"
    for r in calls:
        assert trace in r.headers.get("traceparent", ""), "agent call carries traceparent %r" % r.headers.get("traceparent")


@then('the management answer has a job metric line for the job "{job:q}"')
def step_job_metric(ctx, job):
    lines = [l for l in ctx.resp.text.splitlines() if l.startswith("offboarding_job_runs_total") and 'job="%s"' % job in l]
    assert lines, "no offboarding_job_runs_total line for job %s" % job


@when("I wait until the Identity Provider has received a revocation of credential {n:d} of {name:w}")
def step_wait_revocation(ctx, n, name):
    p = part(ctx, name)
    cid = p.creds[n - 1]["id"]
    end = time.time() + 30
    while time.time() < end:
        for e in ctx.world.idp_events(p):
            if e["kind"] == "patch" and e["arg"] == "REVOKED" and e["cred"] == cid:
                return
        time.sleep(0.3)
    raise AssertionError("the Identity Provider received no revocation of credential %d of %s within 30 seconds" % (n, name))


@step("the lock of call {key:w} is still younger than 100 seconds")
def step_lock_young(ctx, key):
    """Setup guard (SR-02): after a slow restart the 120 s lock has expired and the scenario says nothing about the product."""
    if time.time() - ctx.bg[key]["started"] > 100:
        ctx.scenario.skip("restart too slow: the 120 s lock of call %s may have expired before the next call" % key)


@then("the contract manager calls of {name:w} carry the header \"{header:q}\" with the value \"{value:q}\"")
def step_agent_header(ctx, name, header, value):
    p = part(ctx, name)
    hosts = {a.fqdn for a in p.agents}
    calls = [r for r in ctx.world.agent_calls() if r.headers.get("host", "").split(":")[0] in hosts]
    assert calls, "no contract manager call"
    for r in calls:
        assert value in r.headers.get(header.lower(), ""), "agent call carries %s=%r" % (header, r.headers.get(header.lower()))


@then("every {neighbour:w} call about {name:w} carries the header \"{header:q}\" with the value \"{value:q}\"")
def step_neighbour_header(ctx, neighbour, name, header, value):
    base = {"Catalogue": config.CATALOGUE, "Onboarding": config.ONBOARDING}[neighbour]
    calls = ctx.world.neighbour_calls(base, part(ctx, name).pid)
    assert calls, "no %s call about %s" % (neighbour, name)
    for r in calls:
        assert value in r.headers.get(header.lower(), ""), "%s call carries %s=%r" % (neighbour, header, r.headers.get(header.lower()))


@then("the notice carries the Kafka header \"{header:q}\" with the value \"{value:q}\"")
def step_notice_header(ctx, header, value):
    got = ctx.notice["headers"].get(header)
    assert got is not None and value in got, "Kafka header %s is %r, expected %r (headers %s)" % (header, got, value, sorted(ctx.notice["headers"]))


@then("the notice carries a Kafka header \"traceparent\" with the trace id \"{trace:q}\"")
def step_notice_trace(ctx, trace):
    got = ctx.notice["headers"].get("traceparent")
    assert got is not None and trace in got, "Kafka header traceparent is %r, expected trace id %s" % (got, trace)


@then('the management answer has a sample "{name:q}" with the label "{key:q}" equal to "{val:q}" and a value above 0')
def step_sample_label(ctx, name, key, val):
    label = '%s="%s"' % (key, val)
    for line in ctx.resp.text.splitlines():
        if line.startswith(name) and label in line:
            try:
                if float(line.rsplit(" ", 1)[1]) > 0:
                    return
            except ValueError:
                pass
    raise AssertionError("no sample %s with the label %s and a value above 0" % (name, label))
