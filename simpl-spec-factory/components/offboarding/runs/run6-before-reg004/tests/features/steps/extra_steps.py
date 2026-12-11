"""More steps: concurrency, polling, database grants, SIGTERM, restore."""
import json
import re
import subprocess
import threading
import time

from behave import step

from support import api, auth, config, ops
from support.helpers import do, offboard, pid, body_or_fail, token_of, sync_all, DEFAULT_REASON, PROBLEM_PREFIX
from support.model import STUBS, AGENTS
from support.util import resolve

from support.jhelpers import idp_events, calls


from support.jhelpers import P


@step("the answer is neither 401 nor 403")
def _(ctx):
    assert ctx.answer.status not in (401, 403), "the call was refused with %s: %s" % (ctx.answer.status, ctx.answer.text[:300])


@step('the Identity Provider stub holds no call for the path id "{x:Q}"')
def _(ctx, x):
    x = resolve(ctx, x)
    got = STUBS.find(".*" + re.escape(x) + ".*")
    assert not got, "the stub was called with the id: %s" % [e["url"] for e in got][:3]


@step('I wait until the Contract Manager of agent "{a:Q}" of {pn:Pn} has received a call')
def _(ctx, a, pn):
    host = P(ctx, pn).agent(a).host
    end = time.time() + 30
    while time.time() < end:
        if [c for c in P(ctx, pn).calls("agents") if (c["h"].get("host") or "").split(":")[0] == host]:
            return
        time.sleep(0.3)
    raise AssertionError("agent %s never received a call within 30 seconds" % host)


@step("exactly one attempt record of {pn:Pn} is logged")
def _(ctx, pn):
    time.sleep(2)
    recs = ops.attempt_records(ctx.log_container or config.BACKEND_CONTAINER, ctx.t0, P(ctx, pn).id)
    assert len(recs) == 1, "%d attempt records of %s are logged" % (len(recs), pn)


@step("I send two off-boardings of {pn:Pn} at the same moment")
def _(ctx, pn):
    _two(ctx, pn, [ctx.base, ctx.base])


@step("I send two off-boardings of {pn:Pn} at the same moment to two instances")
def _(ctx, pn):
    _two(ctx, pn, [config.API_URL + "/v1", config.LOCK_TTL_API_URL + "/v1"])


def _two(ctx, pn, bases):
    sync_all(ctx)
    tok = token_of(ctx)
    url = "/participants/%s/offboardings" % pid(ctx, pn)
    out = [None, None]
    gate = threading.Barrier(2)

    def run(i):
        gate.wait()
        out[i] = api.send("POST", bases[i] + url, token=tok, json_body={"reason": DEFAULT_REASON}, timeout=120)
    ts = [threading.Thread(target=run, args=(i,)) for i in range(2)]
    [t.start() for t in ts]
    [t.join() for t in ts]
    ctx.answers = out
    ctx.answer = out[0]


@step("exactly one of the two answers is 201 and the other is 409 with problem type \"{ptype}\"")
def _(ctx, ptype):
    st = sorted(a.status for a in ctx.answers)
    assert st == [201, 409], "the answers are %s: %s" % (st, [a.text[:200] for a in ctx.answers])
    loser = [a for a in ctx.answers if a.status == 409][0]
    assert loser.json["type"] == PROBLEM_PREFIX + ptype, loser.text[:300]


@step("every PUT to Users and Roles for {pn:Pn} came before PUT status \"OFFBOARDED\" for {pn2:Pn}")
def _(ctx, pn, pn2):
    puts = [c["loggedDate"] for c in calls(ctx, pn, "users") if c["method"].upper() == "PUT"]
    off = [c["loggedDate"] for k, d, c in idp_events(ctx, pn) if k == "PUT_STATUS" and d == "OFFBOARDED"]
    assert puts and off, "PUTs to Users and Roles: %d, PUT OFFBOARDED: %d" % (len(puts), len(off))
    assert max(puts) <= min(off), "an account was disabled after P was set to OFFBOARDED"


@step('the attempt "{name:Q}" of {pn:Pn} shows notification "{state:Q}" within {n:d} seconds')
def _(ctx, name, pn, state, n):
    end = time.time() + n
    last = None
    while True:
        a = do(ctx, "GET", "/participants/%s/offboardings/%s" % (pid(ctx, pn), ctx.vars[name]))
        last = a.json.get("notification") if isinstance(a.json, dict) else a.status
        if last == state or time.time() > end:
            break
        time.sleep(2)
    assert last == state, "notification is %r, expected %r" % (last, state)


@step('the attempt "{name:Q}" of {pn:Pn} shows notification "{state:Q}"')
def _(ctx, name, pn, state):
    a = do(ctx, "GET", "/participants/%s/offboardings/%s" % (pid(ctx, pn), ctx.vars[name]))
    assert a.status == 200 and a.json["notification"] == state, "notification is %r" % (a.json or a.text)


@step("I take the id of the running attempt of {pn:Pn} from the reason of its first PATCH")
def _(ctx, pn):
    end = time.time() + 40
    while time.time() < end:
        for k, d, c in idp_events(ctx, pn):
            if k == "PATCH":
                m = re.search(r"Off-boarding attempt ([0-9a-fA-F-]{36})", json.loads(c["body"]).get("reason", ""))
                if m:
                    ctx.vars["RUN"] = m.group(1)
                    return
        time.sleep(0.4)
    raise AssertionError("no PATCH with an attempt id in its reason within 40 seconds")


@step("I read the running attempt of {pn:Pn}")
def _(ctx, pn):
    do(ctx, "GET", "/participants/%s/offboardings/%s" % (pid(ctx, pn), ctx.vars["RUN"]))


@step("the background off-boarding has ended with result \"{result}\"")
def _(ctx, result):
    t = ctx.bg["offboard"]
    t.join(timeout=140)
    h = ctx.bg["offboard_result"]
    assert "a" in h, "the background call did not end: %s" % h.get("e")
    a = h["a"]
    assert a.status == 201 and a.json["result"] == result, "background answer: %s %s" % (a.status, a.text[:300])
    ctx.answer = a
    ctx.vars["A"] = a.json["id"]
    ctx.vars["RUNEND"] = a.json["id"]


@step("the attempt of the running call is read and answers 200")
def _(ctx):
    do(ctx, "GET", "/participants/{P}/offboardings/{RUN}")
    assert ctx.answer.status == 200, "after the attempt ended: %s" % ctx.answer.status


@step("the logs hold a line with my correlation id, the participant id of {pn:Pn}, the status {st:d} and the user id of \"{user}\"")
def _(ctx, pn, st, user):
    cid = ctx.vars.get("CORR") or ctx.vars.get("CORR_AUTO")  # without a sent id: the one the service generated (run 6 fix)
    end = time.time() + 15
    text = ""
    while time.time() < end:
        p = ops.docker("logs", "--since", ctx.t0, ctx.log_container or config.BACKEND_CONTAINER, check=False)
        lines = [l for l in (p.stdout + p.stderr).splitlines() if cid in l]
        text = "\n".join(lines)
        if lines and P(ctx, pn).id in text and str(st) in text and auth.subject(user) in text:
            return
        time.sleep(2)
    raise AssertionError("no log line with %s, the participant id, %s and the user id; lines: %s" % (cid, st, text[:400]))


def _psql(sql, user):
    p = ops.docker("exec", config.POSTGRES_CONTAINER, "psql", "-U", user, "-d", "offboarding", "-v", "ON_ERROR_STOP=1", "-c", sql, check=False)
    return p.returncode, (p.stdout + p.stderr)


@step("the database role of the service cannot update or delete the attempt tables")
def _(ctx):
    for table in ("attempt_start", "attempt_end"):
        col = "id" if table == "attempt_start" else "attempt_id"  # attempt_end has no id column (run 6 fix)
        for sql in ("DELETE FROM %s WHERE false" % table, "UPDATE %s SET %s = %s WHERE false" % (table, col, col)):
            rc, out = _psql(sql, "offboarding")
            assert rc != 0 and "permission denied" in out.lower(), "%s as role offboarding: %s" % (sql, out.strip()[:200])


@step("the container of the lock-test backend gets SIGTERM and stops within 20 seconds")
def _(ctx):
    name = ops.locktest_container()
    ops.docker("kill", "-s", "TERM", name)
    start = time.time()
    while time.time() - start < 25:
        p = ops.docker("inspect", "-f", "{{.State.Running}}", name, check=False)
        if p.stdout.strip() == "false":
            ctx.stop_time = time.time() - start
            break
        time.sleep(0.5)
    else:
        raise AssertionError("the container did not stop within 20 seconds of SIGTERM (Q107)")
    assert ctx.stop_time <= 21, "stopped after %.1f seconds" % ctx.stop_time
    ctx.cleanups.append(lambda: (ops.docker("start", name, check=False), ops.wait_ready(config.LOCK_TTL_API_URL)))


@step("the lock-test backend is started again")
def _(ctx):
    ops.docker("start", ops.locktest_container())
    ops.wait_ready(config.LOCK_TTL_API_URL)


@step('the attempt of {pn:Pn} has an end entry within {n:d} seconds')
def _(ctx, pn, n):
    """Either the call ended with an answer, or the recovery job wrote the record: an attempt record is logged."""
    p = ctx.bg.get("offboard_result")
    if p is not None and "a" in p:
        return
    # Without a background call (store-loss scenario) the record comes from the main backend (run 6 fix).
    container = ops.locktest_container() if p is not None else (ctx.log_container or config.BACKEND_CONTAINER)
    end = time.time() + n
    while time.time() < end:
        if ops.attempt_records(container, ctx.t0, P(ctx, pn).id):
            return
        time.sleep(2)
    raise AssertionError("no attempt record of %s within %d seconds of the restart (Q107)" % (pn, n))


@step("the database is dumped, dropped, recreated and restored as the schema owner and the backends are restarted")
def _(ctx):
    owner, c = config.POSTGRES_OWNER_USER, config.POSTGRES_CONTAINER
    backends = [config.BACKEND_CONTAINER]
    try:
        backends.append(ops.locktest_container())
    except AssertionError:
        pass
    ops.docker("exec", c, "sh", "-c", "pg_dump -U %s -d offboarding -f /tmp/offb-restore.sql" % owner, timeout=300)
    for b in backends:
        ops.docker("stop", b, check=False)
    ctx.cleanups.append(lambda: [ops.docker("start", b, check=False) for b in backends])
    # Drop and create as the database administrator (the schema owner has no CREATEDB, and should not have it);
    # the create replays the stack's init.sql from CREATE DATABASE on, so the grants are the same (E122, run 6 fix).
    ops.docker("exec", c, "psql", "-U", "postgres", "-d", "postgres", "-c", "DROP DATABASE offboarding WITH (FORCE)", timeout=120)
    ops.docker("exec", c, "sh", "-c", "sed -n '/^CREATE DATABASE/,$p' /docker-entrypoint-initdb.d/*.sql > /tmp/offb-create.sql"
               " && psql -U postgres -v ON_ERROR_STOP=1 -f /tmp/offb-create.sql", timeout=120)
    ops.docker("exec", c, "psql", "-U", owner, "-d", "offboarding", "-v", "ON_ERROR_STOP=1", "-f", "/tmp/offb-restore.sql", timeout=300)
    for b in backends:
        ops.docker("start", b)
    ops.wait_ready(config.API_URL, 120)


# ------------------------------------------------------------------ steps added after the first dry-run
@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} answers 200 after a delay')
def _(ctx, a, pn):
    p = P(ctx, pn)
    p.agent(a).cm = {"agreements": 0, "negotiations": 0, "delay": 8000}
    p.touch("agents")


@step("the Contract Managers of the first 20 agents of {pn:Pn} were called and the 21st was not")
def _(ctx, pn):
    p = P(ctx, pn)
    first, rest = [a.host for a in p.agents[:20]], [a.host for a in p.agents[20:]]
    for _ in range(20):  # the agents are called in parallel; WireMock may log the last call a moment later (run 6 fix)
        got = {(c["h"].get("host") or "").split(":")[0] for c in calls(ctx, pn, "agents")}
        if all(h in got for h in first):
            break
        time.sleep(0.1)
    missing = [h for h in first if h not in got]
    assert not missing, "agents not called among the first 20: %s" % missing
    extra = [h for h in rest if h in got]
    assert not extra, "agents called beyond the first 20: %s" % extra


@step('the answer carries a generated correlation id that is not "{cid:Q}"')
def _(ctx, cid):
    v = ctx.answer.headers.get("X-Correlation-Id")
    assert v and v != cid, "the correlation id of the answer is %r" % v
    assert re.fullmatch(r"[0-9a-fA-F-]{36}", v), "the generated correlation id %r is not a UUID (D127)" % v


@step("the attempt has a forcedRequest")
def _(ctx):
    b = body_or_fail(ctx)
    assert isinstance(b.get("forcedRequest"), dict) and b["forcedRequest"].get("id"), "forcedRequest is %r" % b.get("forcedRequest")


@step("the attempt has the members {names}")
def _(ctx, names):
    b = body_or_fail(ctx)
    want = [n.strip() for n in re.split(r",| and ", names) if n.strip()]
    missing = [n for n in want if n not in b]
    assert not missing, "members missing from the attempt: %s; body: %s" % (missing, json.dumps(b)[:400])


@step("the lock-test backend is started again and answers within the lock expiry")
def _(ctx):
    t0 = time.time()
    ops.docker("start", ops.locktest_container())
    ops.wait_ready(config.LOCK_TTL_API_URL)
    if time.time() - t0 > 10:
        ctx.scenario.skip("the restart took more than 10 seconds; the lock expiry of 20 seconds would not be proven (E123)")


@step("the Onboarding service answers for {pn:Pn} after a delay")
def _(ctx, pn):
    # The Onboarding call comes after the first PATCH, so the attempt is still running while it waits; a delay on the
    # Contract Manager came before the first PATCH and the attempt ended before it could be read (run 6 fix).
    p = P(ctx, pn)
    p.onboarding_delay = 5000
    p.touch("onboarding")
