"""Actions: calls to the Offboarding API, direct reads of the stubbed neighbours, faults (E108, D118)."""
import json
import time

import requests
from behave import step, when, use_step_matcher

from offb import auth, config as C, infra
from offb import support as U
from offb.wiremock import PROBE_HEADER

use_step_matcher("parse")


def _p(ctx, name):
    return U.participant(ctx, name)


# ------------------------------------------------------------------------------------------- off-board
@when("I off-board {p:w}")
def offboard(ctx, p):
    U.offboard(ctx, _p(ctx, p))


@when('I off-board {p:w} with reason "{reason}"')
def offboard_reason(ctx, p, reason):
    U.offboard(ctx, _p(ctx, p), reason=U.resolve(ctx, reason))


@when("I off-board {p:w} with a reason of {n:d} characters")
def offboard_len(ctx, p, n):
    U.offboard(ctx, _p(ctx, p), reason=("Case GA-2026-114 " * 200)[:n] if n >= 1 else "")


@when("I off-board {p:w} with a reason of {n:d} spaces")
def offboard_spaces(ctx, p, n):
    U.offboard(ctx, _p(ctx, p), reason=" " * n)


@when("I off-board {p:w} with the JSON body")
def offboard_json_text(ctx, p):
    U.ensure_published(ctx)
    part = _p(ctx, p)
    U.call(ctx, "POST", f"/v1/participants/{part.pid}/offboardings", raw=U.resolve(ctx, ctx.text),
           ctype="application/json")


@when('I off-board {p:w} with the content type "{ctype}" and the body')
def offboard_ctype(ctx, p, ctype):
    U.ensure_published(ctx)
    part = _p(ctx, p)
    U.call(ctx, "POST", f"/v1/participants/{part.pid}/offboardings", raw=U.resolve(ctx, ctx.text), ctype=ctype)


@when("I off-board {p:w} with no body")
def offboard_nobody(ctx, p):
    U.ensure_published(ctx)
    U.call(ctx, "POST", f"/v1/participants/{_p(ctx, p).pid}/offboardings", ctype="application/json")


@when("I off-board {p:w} with no body and no content type")
def offboard_nobody_noctype(ctx, p):
    U.ensure_published(ctx)
    U.call(ctx, "POST", f"/v1/participants/{_p(ctx, p).pid}/offboardings")


@when("I off-board {p:w} with a JSON body of {n:d} bytes")
def offboard_big(ctx, p, n):
    U.ensure_published(ctx)
    filler = "x" * max(0, n - len('{"reason":""}'))
    raw = json.dumps({"reason": filler})
    assert len(raw.encode()) >= n
    U.call(ctx, "POST", f"/v1/participants/{_p(ctx, p).pid}/offboardings", raw=raw, ctype="application/json")


@when('I off-board {p:w} with a body of {n:d} bytes sent as "{ctype}"')
def offboard_big_ctype(ctx, p, n, ctype):
    U.ensure_published(ctx)
    U.call(ctx, "POST", f"/v1/participants/{_p(ctx, p).pid}/offboardings", raw="r" * n, ctype=ctype)


@when('I off-board {p:w} with the JSON body null')
def offboard_null(ctx, p):
    U.ensure_published(ctx)
    U.call(ctx, "POST", f"/v1/participants/{_p(ctx, p).pid}/offboardings", raw="null", ctype="application/json")


@when('I off-board {p:w} with the Accept header "{accept}"')
def offboard_accept(ctx, p, accept):
    U.offboard(ctx, _p(ctx, p), accept=accept)


@when('I off-board the participant id "{pid}"')
def offboard_raw_id(ctx, pid):
    U.ensure_published(ctx)
    U.call(ctx, "POST", f"/v1/participants/{U.resolve(ctx, pid)}/offboardings", body={"reason": U.DEFAULT_REASON})


@when('"{user}" off-boards {p:w}')
def user_offboards(ctx, user, p):
    U.offboard(ctx, _p(ctx, p), user=user)


@when("I off-board {p:w} again")
def offboard_again(ctx, p):
    U.offboard(ctx, _p(ctx, p))


# --------------------------------------------------------------------------------------- concurrency
@when("I start the off-boarding of {p:w} in the background")
def offboard_bg(ctx, p):
    part = _p(ctx, p)
    U.ensure_published(ctx)
    box = U.background(ctx, U.call, ctx, "POST", f"/v1/participants/{part.pid}/offboardings",
                       body={"reason": U.DEFAULT_REASON}, user=ctx.user, store=False)
    box["started"] = time.time()
    ctx.notes[f"bg:{p}"] = box


@when("I start the off-boarding of {p:w} in the background on the {backend} backend")
def offboard_bg_backend(ctx, p, backend):
    part = _p(ctx, p)
    U.ensure_published(ctx)
    base = getattr(C, U.BACKENDS[backend])
    box = U.background(ctx, U.call, ctx, "POST", f"/v1/participants/{part.pid}/offboardings",
                       body={"reason": U.DEFAULT_REASON}, user=ctx.user, store=False, base=base)
    box["started"] = time.time()
    ctx.notes[f"bg:{p}"] = box


@when('I wait until agent "{alias}" of {p:w} has been called')
def wait_agent_called(ctx, alias, p):
    part = _p(ctx, p)
    deadline = time.time() + 40
    while time.time() < deadline:
        evs = [e for e in U.events(ctx, part) if e.kind == "AGENT" and e.detail["agent"] == alias]
        if evs:
            return
        time.sleep(0.3)
    raise AssertionError(f"agent {alias} of {p} was not called within 40 s")


@when("I wait until the Identity Provider has received PUT status {status:w} for {p:w}")
def wait_put(ctx, status, p):
    part = _p(ctx, p)
    deadline = time.time() + 60
    while time.time() < deadline:
        if [e for e in U.events(ctx, part) if e.kind == "PUT_STATUS" and e.detail["status"] == status]:
            return
        time.sleep(0.3)
    raise AssertionError(f"PUT status {status} for {p} not received within 60 s: {U.J.describe(U.events(ctx, part))}")


@when("I wait until a credential of {p:w} has been revoked")
def wait_revoked(ctx, p):
    part = _p(ctx, p)
    deadline = time.time() + 60
    while time.time() < deadline:
        if [e for e in U.events(ctx, part) if e.kind == "PATCH" and e.detail["status"] == "REVOKED"]:
            return
        time.sleep(0.3)
    raise AssertionError(f"no revocation of {p} within 60 s")


@when("I wait until a Tier 1 account of {p:w} is being updated")
def wait_account(ctx, p):
    part = _p(ctx, p)
    deadline = time.time() + 60
    while time.time() < deadline:
        if [e for e in U.events(ctx, part) if e.kind == "UR_PUT"]:
            return
        time.sleep(0.3)
    raise AssertionError(f"no account update of {p} within 60 s")


@when("two off-boardings of {p:w} arrive at the same moment on the two instances")
def two_at_once(ctx, p):
    part = _p(ctx, p)
    U.ensure_published(ctx)
    import threading
    barrier = threading.Barrier(2)
    results = {}

    def go(key, base):
        barrier.wait()
        results[key] = U.call(ctx, "POST", f"/v1/participants/{part.pid}/offboardings",
                              body={"reason": U.DEFAULT_REASON}, user="operator1", base=base, store=False)
    t1 = threading.Thread(target=go, args=("main", C.API_URL))
    t2 = threading.Thread(target=go, args=("second", C.SHORT_EXPIRY_API_URL))
    t1.start(), t2.start()
    t1.join(120), t2.join(120)
    ctx.notes["pair"] = results


@when("I wait {s:d} seconds")
def wait_s(ctx, s):
    time.sleep(s)


# ------------------------------------------------------------------------------------------- reads
@when("I read the attempt from the Location header")
def read_location(ctx):
    loc = ctx.resp.headers.get("Location")
    assert loc, "the answer has no Location header"
    ctx.notes["read-of"] = ctx.body
    if loc.startswith("http"):
        resp = requests.get(loc, headers={"Authorization": f"Bearer {U.token_for(ctx)}",
                                          "Accept": "application/json"}, timeout=30)
        ctx.resp, ctx.body = resp, (resp.json() if resp.content else None)
    else:
        U.call(ctx, "GET", loc)


@when("I read the last attempt of {p:w}")
def read_last(ctx, p):
    a = U.last_attempt(ctx, p)
    ctx.notes["read-of"] = a
    U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/offboardings/{a['id']}")


@when('I read the attempt "{label}" of {p:w}')
def read_label(ctx, label, p):
    a = ctx.notes[label]
    ctx.notes["read-of"] = a
    U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/offboardings/{a['id']}")


@when("I read the last attempt of {p:w} under participant {q:w}")
def read_other(ctx, p, q):
    a = U.last_attempt(ctx, p)
    U.call(ctx, "GET", f"/v1/participants/{_p(ctx, q).pid}/offboardings/{a['id']}")


@when('I read the attempt id "{aid}" of {p:w}')
def read_attempt_id(ctx, aid, p):
    U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/offboardings/{U.resolve(ctx, aid)}")


@when('I read the last attempt of {p:w} with the Accept header "{accept}"')
def read_accept(ctx, p, accept):
    a = U.last_attempt(ctx, p)
    U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/offboardings/{a['id']}", accept=accept)


@when('I call {method:w} "{path}"')
def call_path(ctx, method, path):
    U.ensure_published(ctx)
    U.call(ctx, method, U.resolve(ctx, path))


@when('I call {method:w} "{path}" with the JSON body')
def call_path_body(ctx, method, path):
    U.ensure_published(ctx)
    U.call(ctx, method, U.resolve(ctx, path), raw=U.resolve(ctx, ctx.text), ctype="application/json")


@when('I call {method:w} "{path}" with the content type "{ctype}" and the body')
def call_path_ctype(ctx, method, path, ctype):
    U.ensure_published(ctx)
    U.call(ctx, method, U.resolve(ctx, path), raw=U.resolve(ctx, ctx.text), ctype=ctype)


@when('I call {method:w} "{path}" with the raw query "{query}"')
def call_raw_query(ctx, method, path, query):
    """Sends the query string byte for byte (requests would re-encode it)."""
    U.ensure_published(ctx)
    import http.client
    from urllib.parse import urlsplit
    base = urlsplit(ctx.backend)
    conn = http.client.HTTPConnection(base.hostname, base.port or 80, timeout=30)
    hdrs = {"Accept": "application/json"}
    tok = U.token_for(ctx)
    if tok:
        hdrs["Authorization"] = f"Bearer {tok}"
    conn.putrequest(method, U.resolve(ctx, path) + "?" + query, skip_accept_encoding=True)
    for k, v in hdrs.items():
        conn.putheader(k, v)
    conn.endheaders()
    r = conn.getresponse()
    data = r.read()

    class R:
        status_code = r.status
        headers = {k: v for k, v in r.getheaders()}
        content = data
        text = data.decode("utf-8", "replace")

        def json(self):
            return json.loads(self.text)
    resp = R()
    ctx.resp = resp
    try:
        ctx.body = resp.json()
    except ValueError:
        ctx.body = None


# ------------------------------------------------------------------------------------------- forced
def _fpath(ctx, p):
    return f"/v1/participants/{_p(ctx, p).pid}/forcedOffboardingRequests"


@when("I request a forced off-boarding of {p:w}")
def request_forced(ctx, p):
    U.ensure_published(ctx)
    resp = U.call(ctx, "POST", _fpath(ctx, p), body={"reason": U.FORCED_REASON})
    if resp.status_code == 201:
        ctx.notes[f"request:{p}"] = resp.json()
        ctx.notes["R"] = resp.json()


@when('"{user}" requests a forced off-boarding of {p:w}')
def user_requests_forced(ctx, user, p):
    ctx.user = user
    request_forced(ctx, p)


@when('I request a forced off-boarding of {p:w} with reason "{reason}"')
def request_forced_reason(ctx, p, reason):
    U.ensure_published(ctx)
    U.call(ctx, "POST", _fpath(ctx, p), body={"reason": U.resolve(ctx, reason)})


@when("I request a forced off-boarding of {p:w} with a reason of {n:d} characters")
def request_forced_len(ctx, p, n):
    U.ensure_published(ctx)
    U.call(ctx, "POST", _fpath(ctx, p), body={"reason": ("Case GA-2026-117 " * 200)[:n]})


@when("I request a forced off-boarding of {p:w} with a reason of {n:d} spaces")
def request_forced_spaces(ctx, p, n):
    U.ensure_published(ctx)
    U.call(ctx, "POST", _fpath(ctx, p), body={"reason": " " * n})


@when("I request a forced off-boarding of {p:w} with the JSON body")
def request_forced_json(ctx, p):
    U.ensure_published(ctx)
    U.call(ctx, "POST", _fpath(ctx, p), raw=U.resolve(ctx, ctx.text), ctype="application/json")


@when('I request a forced off-boarding of {p:w} with the content type "{ctype}" and the body')
def request_forced_ctype(ctx, p, ctype):
    U.ensure_published(ctx)
    U.call(ctx, "POST", _fpath(ctx, p), raw=U.resolve(ctx, ctx.text), ctype=ctype)


@when('I request a forced off-boarding of {p:w} with the Accept header "{accept}"')
def request_forced_accept(ctx, p, accept):
    U.ensure_published(ctx)
    U.call(ctx, "POST", _fpath(ctx, p), body={"reason": U.FORCED_REASON}, accept=accept)


@when("I list the forced requests of {p:w}")
def list_forced(ctx, p):
    U.ensure_published(ctx)
    U.call(ctx, "GET", _fpath(ctx, p))


@when('I list the forced requests of {p:w} with states "{states}"')
def list_forced_states(ctx, p, states):
    U.ensure_published(ctx)
    q = "&".join(f"states={s.strip()}" for s in states.split(","))
    U.call(ctx, "GET", _fpath(ctx, p) + "?" + q)


@when('I list the forced requests of {p:w} with the Accept header "{accept}"')
def list_forced_accept(ctx, p, accept):
    U.ensure_published(ctx)
    U.call(ctx, "GET", _fpath(ctx, p), accept=accept)


def _req_id(ctx, p):
    return ctx.notes[f"request:{p}"]["id"]


@when('"{user}" confirms the forced request of {p:w}')
def confirm(ctx, user, p):
    U.ensure_published(ctx)
    part = _p(ctx, p)
    resp = U.call(ctx, "POST", f"{_fpath(ctx, p)}/{_req_id(ctx, p)}/confirmation", user=user)
    U.record_attempt(ctx, part, resp)


@when('"{user}" confirms the forced request of {p:w} with the Accept header "{accept}"')
def confirm_accept(ctx, user, p, accept):
    U.ensure_published(ctx)
    U.call(ctx, "POST", f"{_fpath(ctx, p)}/{_req_id(ctx, p)}/confirmation", user=user, accept=accept)


@when('I confirm the forced request id "{rid}" of {p:w}')
def confirm_id(ctx, rid, p):
    U.ensure_published(ctx)
    U.call(ctx, "POST", f"{_fpath(ctx, p)}/{U.resolve(ctx, rid)}/confirmation")


@when('"{user}" cancels the forced request of {p:w}')
def cancel(ctx, user, p):
    U.ensure_published(ctx)
    U.call(ctx, "POST", f"{_fpath(ctx, p)}/{_req_id(ctx, p)}/cancellation", user=user)


@when('"{user}" cancels the forced request of {p:w} with the Accept header "{accept}"')
def cancel_accept(ctx, user, p, accept):
    U.ensure_published(ctx)
    U.call(ctx, "POST", f"{_fpath(ctx, p)}/{_req_id(ctx, p)}/cancellation", user=user, accept=accept)


@when('I cancel the forced request id "{rid}" of {p:w}')
def cancel_id(ctx, rid, p):
    U.ensure_published(ctx)
    U.call(ctx, "POST", f"{_fpath(ctx, p)}/{U.resolve(ctx, rid)}/cancellation")


@when("I start the confirmation of the forced request of {p:w} by \"{user}\" in the background")
def confirm_bg(ctx, p, user):
    U.ensure_published(ctx)
    box = U.background(ctx, U.call, ctx, "POST", f"{_fpath(ctx, p)}/{_req_id(ctx, p)}/confirmation",
                       user=user, store=False)
    ctx.notes[f"bg:{p}"] = box


# -------------------------------------------------------------------------------- neighbours read back
@when("{p:w} is read at the Identity Provider")
def read_stub(ctx, p):
    part = _p(ctx, p)
    r = requests.get(f"{C.STUBS_URL}{C.IDP_BASE}/participants/{part.pid}", headers={PROBE_HEADER: "read"},
                     timeout=10)
    ctx.notes["idp-read"] = r


# ------------------------------------------------------------------------------------------- faults
@when("the backend is killed")
def kill_backend(ctx):
    infra.docker("kill", C.BACKEND_CONTAINER)
    ctx.stopped.append(C.BACKEND_CONTAINER)
    ctx.notes["killed-at"] = time.time()


@when("the lock-test backend is killed")
def kill_lock_backend(ctx):
    name = infra.lock_ttl_container()
    infra.docker("kill", name)
    ctx.stopped.append(name)
    ctx.notes["killed-at"] = time.time()
    ctx.notes["lock-container"] = name


@when("the lock-test backend is started again and answers")
def start_lock_backend(ctx):
    name = ctx.notes.get("lock-container") or infra.lock_ttl_container()
    infra.docker("start", name)
    _wait_api(C.LOCK_TTL_API_URL)


@when("the backend is started again and answers")
def start_backend(ctx):
    infra.docker("start", C.BACKEND_CONTAINER)
    infra.wait_http_ok(f"{C.MANAGEMENT_URL}/health/readiness", timeout=120, ok=lambda r: r.status_code == 200)


def _wait_api(base):
    tok = auth.token("operator1")
    infra.wait_http_ok(f"{base}/v1/participants/00000000-0000-4000-8000-000000000000/forcedOffboardingRequests",
                       timeout=120, headers={"Authorization": f"Bearer {tok}", "Accept": "application/json"},
                       ok=lambda r: r.status_code in (200, 404, 503))


@when("Kafka is stopped")
def stop_kafka(ctx):
    infra.docker("stop", C.KAFKA_CONTAINER)
    ctx.stopped.append(C.KAFKA_CONTAINER)


@when("Kafka is started again")
def start_kafka(ctx):
    infra.docker("start", C.KAFKA_CONTAINER)
    # SR-08: OFFB-12/AC4 counts from the moment Kafka is available, so wait until the broker answers
    from kafka import KafkaConsumer
    deadline = time.time() + 180
    while time.time() < deadline:
        try:
            c = KafkaConsumer(bootstrap_servers=C.KAFKA_BOOTSTRAP, api_version_auto_timeout_ms=5000)
            ok = C.KAFKA_TOPIC in c.topics()
            c.close()
            if ok:
                return
        except Exception:  # noqa: BLE001  broker still starting
            pass
        time.sleep(1)
    raise AssertionError("Kafka did not answer a metadata request within 180 s")


@when("the store is stopped")
def stop_store(ctx):
    infra.docker("stop", C.POSTGRES_CONTAINER)
    ctx.stopped.append(C.POSTGRES_CONTAINER)


@when("the store is started again")
def start_store(ctx):
    infra.docker("start", C.POSTGRES_CONTAINER)
    deadline = time.time() + 90
    while time.time() < deadline:
        if infra.docker("exec", C.POSTGRES_CONTAINER, "pg_isready", check=False).returncode == 0:
            return
        time.sleep(1)
    raise AssertionError("the store did not come back within 90 s")


@when("the backend gets SIGTERM")
def sigterm(ctx):
    ctx.notes["term-at"] = time.time()
    infra.docker("kill", "--signal", "TERM", C.BACKEND_CONTAINER)
    ctx.stopped.append(C.BACKEND_CONTAINER)


@when("the test clock is set to {instant}")
def set_clock(ctx, instant):
    infra.set_clock(instant)
    ctx.clock_set = True


@when("the test clock is reset")
def reset_clock(ctx):
    infra.reset_clock()
    ctx.clock_set = False


@when("I note the refused-call counter for {op:w} and status {status:d}")
def note_counter(ctx, op, status):
    ctx.notes["counter"] = infra.metric_sum(infra.metrics(), "offboarding_refused_requests_total",
                                            operation=op, status=status)


@when("the database is dumped, dropped, recreated and restored as the schema owner")
def dump_restore(ctx):
    db, owner, cont = C.POSTGRES_DB, C.POSTGRES_OWNER_USER, C.POSTGRES_CONTAINER
    infra.docker("exec", cont, "pg_dump", "-U", owner, "-d", db, "-Fc", "-f", "/tmp/offb-suite.dump")
    drop = infra.docker("exec", cont, "psql", "-U", owner, "-d", "postgres", "-c",
                        f'DROP DATABASE "{db}" WITH (FORCE)', check=False)
    if drop.returncode == 0:
        infra.docker("exec", cont, "psql", "-U", owner, "-d", "postgres", "-c",
                     f'CREATE DATABASE "{db}" OWNER "{owner}"')
        infra.docker("exec", cont, "pg_restore", "-U", owner, "-d", db, "/tmp/offb-suite.dump")
    else:
        # the owner may not drop the database: restore over it with --clean (objects dropped and recreated)
        ctx.notes["restore-mode"] = "clean: " + drop.stderr.strip()[:200]
        infra.docker("exec", cont, "pg_restore", "-U", owner, "-d", db, "--clean", "--if-exists",
                     "/tmp/offb-suite.dump")
    infra.docker("restart", C.BACKEND_CONTAINER)
    ctx.stopped.append(C.BACKEND_CONTAINER)
    infra.wait_http_ok(f"{C.MANAGEMENT_URL}/health/readiness", timeout=120, ok=lambda r: r.status_code == 200)


# ------------------------------------------------------------------------------------------ added steps
@when("I off-board {p:w} {n:d} times")
def offboard_n(ctx, p, n):
    for _ in range(n):
        U.offboard(ctx, _p(ctx, p))


@when("I off-board {p:w} and note the time")
def offboard_timed(ctx, p):
    ctx.notes["timed"] = {"p": p, "started": time.time()}
    U.offboard(ctx, _p(ctx, p))


@when("I look only at the calls from now on")
def journal_mark(ctx):
    ctx.marks = {"stubs": ctx.stubs.mark(), "agents": ctx.agents.mark()}


@when("I read the attempt named in the EmailNotification for {p:w}")
def read_from_notice(ctx, p):
    import re as _re
    msg = (ctx.notes[f"notice:{p}"]["value"] or {}).get("message", "")
    m = _re.search(r"Reference: ([0-9a-fA-F-]{36})", msg)
    assert m, f"the EmailNotification for {p} names no attempt id"
    U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/offboardings/{m.group(1)}")


@when("I read the running attempt of {p:w}")
def read_running(ctx, p):
    """The attempt id of a running attempt is in the reason of its PATCH calls (OFFB-1/AC3)."""
    import re as _re
    ids = set()
    for e in U.events(ctx, _p(ctx, p)):
        if e.kind == "PATCH":
            m = _re.match(r"Off-boarding attempt ([0-9a-fA-F-]{36}):", e.detail.get("reason") or "")
            if m:
                ids.add(m.group(1))
    assert len(ids) == 1, f"running attempt ids found in the PATCH reasons: {ids}"
    aid = ids.pop()
    ctx.notes["running"] = aid
    U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/offboardings/{aid}")


@when('I call {method:w} "{path}" with a JSON body of {n:d} bytes')
def call_path_big(ctx, method, path, n):
    U.ensure_published(ctx)
    filler = "x" * max(0, n - len('{"reason":""}'))
    U.call(ctx, method, U.resolve(ctx, path), raw=json.dumps({"reason": filler}), ctype="application/json")
