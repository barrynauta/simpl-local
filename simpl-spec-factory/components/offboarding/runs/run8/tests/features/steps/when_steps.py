"""The calls a scenario makes and the faults it injects."""
import base64
import http.client
import os
import re
import threading
import time
import urllib.parse
import uuid

import requests
from behave import step, when, use_step_matcher

from lib import api, config, infra, world
from support import (agent_calls, background, call, change, ensure, forced_path, join, names, off_board,
                     off_path, part, patches, poll, remember, resolve, status_puts, REASON)
from given_steps import create_forced

use_step_matcher("re")

P = r"(?P<p>[PQ])"


def bad_token(context, fault):
    user = context.me
    if fault == "has a bad signature":
        head, body, sig = api.fetch_token(user).split(".")
        raw = bytearray(base64.urlsafe_b64decode(sig + "=" * (-len(sig) % 4)))
        raw[0] ^= 0xFF
        return "%s.%s.%s" % (head, body, base64.urlsafe_b64encode(bytes(raw)).decode().rstrip("="))
    if fault == "has another issuer":
        return api.fetch_token(user, url=config.OTHER_ISSUER_TOKEN_URL)
    assert fault == "has another audience", fault
    return api.fetch_token(user, client=config.OTHER_AUD_CLIENT)


def options(context, rest):
    """The words after 'off-board P' (or 'request a forced off-boarding of P') as call arguments."""
    kw = {}
    rest = rest.strip()
    if rest in ("", "again"):
        return kw
    m = re.fullmatch(r'with reason "(.*)"', rest)
    if m:
        return {"reason": m.group(1)}
    m = re.fullmatch(r"with a reason of (\d+) characters", rest)
    if m:
        return {"reason": "x" * int(m.group(1))}
    if rest == "without a token":
        return {"user": None}
    if rest == "with no body":
        return {"raw": None, "body": None}
    m = re.fullmatch(r"with a body of (\d+) bytes", rest)
    if m:
        return {"raw": '{"reason": "%s"}' % ("x" * (int(m.group(1)) - 14)),
                "headers": {"Content-Type": "application/json"}}
    m = re.fullmatch(r'with the content type "(.*)"', rest)
    if m:
        return {"raw": '{"reason": "%s"}' % REASON, "headers": {"Content-Type": m.group(1)}}
    m = re.fullmatch(r'with the header "(.*)" set to "(.*)"', rest)
    if m:
        return {"headers": {m.group(1): m.group(2)}}
    m = re.fullmatch(r"with the body (.+)", rest)
    if m:
        body = m.group(1)
        if body == "REASON_2001":
            body = '{"reason": "%s"}' % ("x" * 2001)
        return {"raw": body.encode(), "headers": {"Content-Type": "application/json"}}
    m = re.fullmatch(r"with a token that (.+)", rest)
    if m and m.group(1) == "expired 2 seconds ago":
        token = api.fetch_token(context.me, client=config.SHORT_TOKEN_CLIENT)
        time.sleep(max(0, api.claims(token)["exp"] + 2.2 - time.time()))
        return {"bearer": token}
    if m:
        return {"bearer": bad_token(context, m.group(1))}
    raise AssertionError("unknown way to call: %r" % rest)


@step(r'(?:I off-board|"(?P<who>[\w-]+)" off-boards) ' + P
      + r"(?P<rest>(?! on both| \d+ times| in the background| without answering).*)")
def do_off_board(context, who, p, rest):
    kw = options(context, rest)
    if who:
        kw["user"] = who
    off_board(context, part(context, p), **kw)


@when(r"I off-board " + P + r" (?P<n>\d+) times")
def off_board_times(context, p, n):
    for _ in range(int(n)):
        assert off_board(context, part(context, p)).status_code == 201, context.resp.text


@when(r"I off-board " + P + r" on both instances at the same moment")
def both(context, p):
    x = part(context, p)
    ensure(context)
    token = api.token(context.me)
    results = []

    def run(base):
        results.append(api.call("POST", off_path(x), bearer=token, body={"reason": REASON}, base=base))

    threads = [threading.Thread(target=run, args=(b,)) for b in (config.API, config.SHORT)]
    for t in threads:
        t.start()
    for t in threads:
        t.join(120)
    context.both = results


@step(r"I start the off-boarding of " + P + r" in the background(?P<lock> on the lock-test backend)?")
def start_background(context, p, lock):
    x = part(context, p)
    if lock:
        context.base = config.LOCK
    base = context.base
    ensure(context)
    token = api.token(context.me)
    background(context, lambda: api.call("POST", off_path(x), bearer=token, body={"reason": REASON}, base=base))
    if lock:
        context.base = config.API


@step(r"the background call has answered")
def background_done(context):
    join(context)


@step(r'I wait until the agent "(?P<a>\w+)" of ' + P + r" has been called")
def wait_agent(context, a, p):
    assert poll(lambda: agent_calls(context, part(context, p), a), 20), "agent %s was not called" % a


@step(r"I wait until the Identity Provider has received PUT status (?P<target>\w+) for " + P)
def wait_put(context, target, p):
    assert poll(lambda: status_puts(context, part(context, p), target), 40), "no PUT status " + target


@step(r'I wait until the Identity Provider has received PATCH "(?P<status>\w+)" for ' + P)
def wait_patch(context, status, p):
    assert poll(lambda: patches(context, part(context, p), status), 40), "no PATCH " + status


@step(r"I wait (?P<seconds>\d+) seconds")
def wait(context, seconds):
    time.sleep(int(seconds))


@step(r"I look only at the calls from now on")
def mark(context):
    from lib import wire
    # changes made so far are taken over first, because the journal marks move
    for x in context.parts.values():
        change(context, x)
    ensure(context)
    time.sleep(0.05)
    context.mark_stubs = wire.stubs.mark()
    context.mark_agents = wire.agents.mark()


@step(r'I note the answer as "(?P<name>\w+)"')
def note(context, name):
    body = context.resp.json()
    owner = next(n for n, x in context.parts.items() if x.id == body["participant"]["id"])
    context.notes[name] = (owner, body)


@step(r'(?:I read|"(?P<who>[\w-]+)" reads) the attempt "(?P<name>\w+)" of ' + P)
def read_attempt(context, who, name, p):
    x = part(context, p)
    path = "%s/%s" % (off_path(x), context.notes[name][1]["id"])
    kw = {"user": who} if who else {}
    call(context, "GET", path, **kw)
    if context.resp.status_code == 200:
        from lib import contracts
        contracts.check_attempt(context.resp.json())


@step(r"I read the running attempt of " + P)
def read_running(context, p):
    x = part(context, p)
    reason = patches(context, x, "REVOKED") or patches(context, x)
    assert reason, "no PATCH seen, so the running attempt id is not known"
    m = re.search(r"Off-boarding attempt ([0-9a-fA-F-]{36})", reason[0]["body"])
    assert m, "PATCH reason does not name the attempt: %s" % reason[0]["body"]
    call(context, "GET", "%s/%s" % (off_path(x), m.group(1)))


@step(r'I send "(?P<method>\w+)" to "(?P<path>[^"]+)"(?P<rest>.*)')
def send(context, method, path, rest):
    rest = rest.strip()
    path = resolve(context, path)
    ensure(context)
    if not rest:
        # confirmation and cancellation declare no request body
        bodyless = path.split("?")[0].endswith(("/confirmation", "/cancellation"))
        kw = {"body": {"reason": REASON}} if method in ("POST", "PUT", "PATCH") and not bodyless else {}
    elif rest == "with a valid reason":
        kw = {"body": {"reason": REASON}}
    elif rest == "without a token":
        kw = {"user": None}
    elif rest.startswith("with the header"):
        m = re.fullmatch(r'with the header "(.*)" set to "(.*)"', rest)
        kw = {"headers": {m.group(1): m.group(2)}}
    else:
        m = re.fullmatch(r"as text/plain with (no token|my token)", rest)
        assert m, "unknown request form %r" % rest
        kw = {"raw": "hello", "headers": {"Content-Type": "text/plain"}}
        if m.group(1) == "no token":
            kw["user"] = None
    call(context, method, path, **kw)


@when(r"I make a call that is refused with (?P<status>\d+) for " + P)
def refused(context, status, p):
    x = part(context, p)
    kw = {"400": {"body": {"reason": "short"}},
          "403": {"user": "notary1"},
          "406": {"headers": {"Accept": "application/xml"}},
          "413": {"raw": '{"reason": "%s"}' % ("x" * 20000), "headers": {"Content-Type": "application/json"}},
          "415": {"raw": "hello", "headers": {"Content-Type": "text/plain"}}}
    if status == "405":
        call(context, "DELETE", off_path(x))
        return
    if status in ("404", "409"):
        change(context, x)
        if status == "404":
            x.participant_read = world.response(404, world.problem(404))
        else:
            x.status = "OFFBOARDED"
    off_board(context, x, **kw.get(status, {}))


@step(r'I send the raw GET "(?P<path>[^"]+)"')
def send_raw(context, path):
    """The request line goes out as written: no client library re-encodes the query."""
    path = resolve(context, path)
    ensure(context)
    url = urllib.parse.urlsplit(context.base)
    connection = http.client.HTTPConnection(url.hostname, url.port, timeout=30)
    headers = {"Authorization": "Bearer " + api.token(context.me), "X-Correlation-Id": "t-" + str(uuid.uuid4())}
    connection.request("GET", url.path + path, headers=headers)
    answer = connection.getresponse()
    r = requests.Response()
    r.status_code = answer.status
    r.headers = requests.structures.CaseInsensitiveDict(dict(answer.getheaders()))
    r._content = answer.read()
    r.encoding = "utf-8"
    r.sent, r.user, r.seconds = headers, context.me, 0
    connection.close()
    context.resp = r
    context.calls.append(r)


# ---- forced off-boarding ----

@step(r'(?:I request|"(?P<who>[\w-]+)" requests) a forced off-boarding of ' + P + r"(?P<rest>.*)")
def request_forced(context, who, p, rest):
    kw = options(context, rest)
    user = kw.pop("user", who or "__me__")
    create_forced(context, part(context, p), user, **kw)


def forced_call(context, p, action, user, **kw):
    x = part(context, p)
    rid = context.forced.get(p) or str(uuid.uuid4())
    return call(context, "POST", forced_path(x, rid, action), user=user, **kw)


@step(r'(?:I cancel|"(?P<who>[\w-]+)" cancels) the forced request of ' + P + r"(?P<rest>(?! under the path).*)")
def cancel(context, who, p, rest):
    kw = options(context, rest)
    r = forced_call(context, p, "cancellation", who or "__me__", **kw)
    if r.status_code == 200:
        from lib import contracts
        contracts.check_forced(r.json())


@step(r'"(?P<who>[\w-]+)" confirms the forced request of ' + P + r"(?P<rest>(?! under the path).*)")
def confirm(context, who, p, rest):
    kw = options(context, rest)
    remember(context, part(context, p), forced_call(context, p, "confirmation", who, **kw))


@step(r'"(?P<who>[^"]+)" calls the (?P<op>creation|list|cancellation|confirmation) of ' + P)
def calls_operation(context, who, op, p):
    x = part(context, p)
    user = None if who == "no token" else who
    if op == "creation":
        create_forced(context, x, user)
    elif op == "list":
        call(context, "GET", forced_path(x), user=user)
    else:
        forced_call(context, p, op, user)


@step(r"I list the forced requests of " + P + r'(?: with states "(?P<states>[^"]+)")?')
def list_forced(context, p, states):
    query = "?" + "&".join("states=" + s for s in names(states)) if states else ""
    r = call(context, "GET", forced_path(part(context, p)) + query)
    if r.status_code == 200:
        from lib import contracts
        contracts.check_forced_list(r.json())


@step(r'"(?P<who>[\w-]+)" (?P<action>confirms|cancels) the forced request of ' + P + r" under the path of "
      + P.replace("<p>", "<q>"))
def other_path(context, who, action, p, q):
    kind = "confirmation" if action == "confirms" else "cancellation"
    call(context, "POST", forced_path(part(context, q), context.forced[p], kind), user=who)


# ---- faults ----

def _container_down(context, key, how):
    name = infra.container(key)
    infra.docker(how, name)
    context.cleanups.append(lambda: infra.docker("start", name, check=False))
    return name


@step(r"the lock-test backend is killed")
def kill_lock(context):
    _container_down(context, "locktest", "kill")


@step(r"the lock-test backend is started again and answers")
def start_lock(context):
    infra.docker("start", infra.container("locktest"))
    infra.ready(config.LOCK)


@step(r"the main backend is restarted")
def restart_main(context):
    infra.docker("restart", infra.container("backend"))
    infra.ready(config.API)


@step(r"the main backend is started again")
def start_main(context):
    infra.docker("start", infra.container("backend"))
    infra.ready(config.API)


@step(r"(?P<what>Kafka|the store) is stopped")
def stop_service(context, what):
    key = "kafka" if what == "Kafka" else "postgres"
    name = _container_down(context, key, "stop")
    context.stopped_services[key] = name


@step(r"(?P<what>Kafka|the store) is started again")
def start_service(context, what):
    key = "kafka" if what == "Kafka" else "postgres"
    infra.docker("start", context.stopped_services[key])
    wait_healthy(key, context.stopped_services[key])


def wait_healthy(key, name):
    def up():
        if key == "postgres":
            return infra.docker("exec", name, "pg_isready", "-U", "postgres", check=False).returncode == 0
        p = infra.docker("inspect", "-f",
                         "{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}",
                         name, check=False)
        return p.stdout.strip() in ("healthy", "running")

    assert poll(up, 90, 1), "%s did not come back" % name
    time.sleep(3)


@step(r"the database is dumped, dropped, created again and restored")
def dump_restore(context):
    name = infra.container("postgres")
    backends = [infra.container("backend"), infra.container("locktest")]

    def inside(*args, input_=None):
        return infra.docker("exec", "-i", name, *args, input_=input_)

    def query(sql):
        return inside("psql", "-U", "postgres", "-d", "offboarding", "-tAc", sql).stdout.strip()

    def attempts():
        schema = query("SELECT table_schema FROM information_schema.tables WHERE table_name='attempt_start'")
        assert schema, "no table attempt_start"
        return int(query('SELECT count(*) FROM "%s".attempt_start' % schema))

    # E122: the stack's init.sql, replayed from CREATE DATABASE on. POSTGRES_INIT_SQL names another path.
    path = os.environ.get("POSTGRES_INIT_SQL")
    find = 'f=$(find /docker-entrypoint-initdb.d -name init.sql); cat ${f:-/docker-entrypoint-initdb.d/*.sql}'
    init = inside("cat", path).stdout if path else inside("sh", "-c", find).stdout
    start = init.upper().find("CREATE DATABASE")
    assert start >= 0, "no CREATE DATABASE in the init script, so the database is not dropped"

    for backend in backends:
        context.cleanups.append(lambda b=backend: infra.docker("start", b, check=False))
        infra.docker("stop", backend)
    before = attempts()
    dump = inside("pg_dump", "-U", config.PG_OWNER, "-d", "offboarding").stdout
    assert "attempt" in dump, "the dump holds no attempt table"
    # the init script may already have created schemas the dump creates again
    lines = [line.replace("CREATE SCHEMA ", "CREATE SCHEMA IF NOT EXISTS ", 1) if line.startswith("CREATE SCHEMA ")
             else line for line in dump.split("\n")
             if not line.startswith(("ALTER SCHEMA ", "COMMENT ON SCHEMA ", "COMMENT ON EXTENSION "))]
    admin = ("psql", "-U", "postgres", "-d", "postgres", "-v", "ON_ERROR_STOP=1")
    inside(*admin, input_="DROP DATABASE offboarding WITH (FORCE);\n")
    inside(*admin, input_=init[start:])
    inside("psql", "-U", config.PG_OWNER, "-d", "offboarding", "-v", "ON_ERROR_STOP=1", input_="\n".join(lines))
    assert attempts() == before, "attempts before %d, after %d" % (before, attempts())
    for backend in backends:
        infra.docker("start", backend)
    infra.ready(config.API)
    infra.ready(config.LOCK)
