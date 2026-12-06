"""When steps: calls to the component."""
import threading
import time

from behave import when

from support import api, config, ctx
from support.ctx import P, do_call, resolve


@when('I off-board "{n:W}"')
def _(context, n):
    do_call(context, "POST", "/participants/%s/offboardings" % P(context, n).id, json_body={"reason": ctx.reason(context)})


@when('I off-board "{n:W}" with the reason "{text}"')
def _(context, n, text):
    do_call(context, "POST", "/participants/%s/offboardings" % P(context, n).id, json_body={"reason": resolve(context, text)})


@when('I off-board "{n:W}" with a reason of {k:d} characters')
def _(context, n, k):
    do_call(context, "POST", "/participants/%s/offboardings" % P(context, n).id, json_body={"reason": "r" * k})


@when('I off-board "{n:W}" with the body {body}')
def _(context, n, body):
    import json
    val = json.loads(resolve(context, body))
    if val is None:       # the literal null with Content-Type application/json, not "no body"
        context.req["raw"] = "null"
        context.req["ctype"] = "application/json"
    do_call(context, "POST", "/participants/%s/offboardings" % P(context, n).id, json_body=val)


@when('I off-board "{n:W}" again')
def _(context, n):
    do_call(context, "POST", "/participants/%s/offboardings" % P(context, n).id, json_body={"reason": ctx.reason(context) + " Repeat."})


@when('I off-board the participant id "{pid:W}"')
def _(context, pid):
    do_call(context, "POST", "/participants/%s/offboardings" % resolve(context, pid), json_body={"reason": ctx.reason(context)})


@when('I send "{method:W}" "{path}"')
def _(context, method, path):
    do_call(context, method, path)


@when('I send "{method:W}" "{path}" with a valid reason')
def _(context, method, path):
    do_call(context, method, path, json_body={"reason": ctx.reason(context)})


@when('I read the attempt of "{n:W}"')
def _(context, n):
    do_call(context, "GET", "/participants/%s/offboardings/%s" % (P(context, n).id, context.saved["ATTEMPT"]))


@when('I read the attempt "{aid}" of "{n:W}"')
def _(context, aid, n):
    do_call(context, "GET", "/participants/%s/offboardings/%s" % (P(context, n).id, resolve(context, aid)))


@when('I read the attempt at the Location header')
def _(context):
    loc = context.resp.headers.get("Location")
    assert loc, "the answer has no Location header"
    path = loc.split("/v1", 1)[1] if "/v1" in loc else loc
    context.saved["LOCATION"] = loc
    do_call(context, "GET", path)


@when('I request a forced off-boarding of "{n:W}"')
def _(context, n):
    do_call(context, "POST", "/participants/%s/forcedOffboardingRequests" % P(context, n).id,
            json_body={"reason": "Forced off-boarding, agent gone, test run %s." % context.rid})


@when('I request a forced off-boarding of "{n:W}" with the reason "{text}"')
def _(context, n, text):
    do_call(context, "POST", "/participants/%s/forcedOffboardingRequests" % P(context, n).id,
            json_body={"reason": resolve(context, text)})


@when('I request a forced off-boarding of "{n:W}" with a reason of {k:d} characters')
def _(context, n, k):
    do_call(context, "POST", "/participants/%s/forcedOffboardingRequests" % P(context, n).id, json_body={"reason": "r" * k})


@when('I request a forced off-boarding of "{n:W}" with the body {body}')
def _(context, n, body):
    import json
    do_call(context, "POST", "/participants/%s/forcedOffboardingRequests" % P(context, n).id,
            json_body=json.loads(resolve(context, body)))


@when('I list the forced requests of "{n:W}"')
def _(context, n):
    do_call(context, "GET", "/participants/%s/forcedOffboardingRequests" % P(context, n).id)


@when('I list the forced requests of "{n:W}" with states "{states}"')
def _(context, n, states):
    qs = "&".join("states=" + s for s in states.split(","))
    do_call(context, "GET", "/participants/%s/forcedOffboardingRequests?%s" % (P(context, n).id, qs))


@when('I confirm the forced request of "{n:W}"')
def _(context, n):
    do_call(context, "POST", "/participants/%s/forcedOffboardingRequests/%s/confirmation" % (P(context, n).id, context.saved["REQUEST"]))


@when('I confirm the forced request "{rid}" of "{n:W}"')
def _(context, rid, n):
    do_call(context, "POST", "/participants/%s/forcedOffboardingRequests/%s/confirmation" % (P(context, n).id, resolve(context, rid)))


@when('I cancel the forced request of "{n:W}"')
def _(context, n):
    do_call(context, "POST", "/participants/%s/forcedOffboardingRequests/%s/cancellation" % (P(context, n).id, context.saved["REQUEST"]))


@when('I cancel the forced request "{rid}" of "{n:W}"')
def _(context, rid, n):
    do_call(context, "POST", "/participants/%s/forcedOffboardingRequests/%s/cancellation" % (P(context, n).id, resolve(context, rid)))


@when('I wait {n:d} seconds')
def _(context, n):
    time.sleep(n)


@when('two operators off-board "{n:W}" at the same moment')
def _(context, n):
    _two(context, n, (context.base, context.base))


@when('two operators off-board "{n:W}" at the same moment on the two instances')
def _(context, n):
    _two(context, n, (config.API_URL, config.SHORT_EXPIRY_API_URL))


@when('I read the recorded attempt of "{n:W}" at the other instance')
def _(context, n):
    do_call(context, "GET", "/participants/%s/offboardings/%s" % (P(context, n).id, context.saved["ATTEMPT"]), base=config.SHORT_EXPIRY_API_URL)


def _two(context, n, bases):
    ctx.ensure_published(context)
    p = P(context, n)
    out = []
    barrier = threading.Barrier(2)

    def run(user, base):
        barrier.wait()
        out.append(api.call("POST", "/participants/%s/offboardings" % p.id, user=user, base=base,
                            json_body={"reason": ctx.reason(context) + " " + user}))
    ts = [threading.Thread(target=run, args=(u, b)) for u, b in zip(("operator1", "operator2"), bases)]
    [t.start() for t in ts]
    [t.join() for t in ts]
    context.pair = out
    context.resp = out[0]
    context.saved["ATTEMPT"] = next((o.json["id"] for o in out if o.status == 201), "")
    for o in out:
        if o.status == 201 and isinstance(o.json, dict) and "id" in o.json:
            context.attempts.append(o.json)
    for q in context.parts.values():
        from support import sim
        sim.sync(q)


@when('I start the off-boarding of "{n:W}" in the background')
def _(context, n):
    """For scenarios that act while a call is running (kill, stop, concurrent call)."""
    ctx.ensure_published(context)
    p = P(context, n)
    box = {}
    context.bg = box

    def run():
        try:
            box["resp"] = api.call("POST", "/participants/%s/offboardings" % p.id, user=context.caller.get("user", "operator1"),
                                   json_body={"reason": ctx.reason(context)}, base=context.base)
        except Exception as e:  # connection broken by a kill
            box["error"] = e
    t = threading.Thread(target=run, daemon=True)
    t.start()
    box["thread"] = t
    box["started"] = time.time()


@when('the background call has ended')
def _(context):
    context.bg["thread"].join(timeout=120)
    context.resp = context.bg.get("resp")


@when('I off-board "{n:W}" {k:d} times')
def _(context, n, k):
    for i in range(k):
        do_call(context, "POST", "/participants/%s/offboardings" % P(context, n).id, json_body={"reason": ctx.reason(context) + " Run %d." % i})
        assert context.resp.status == 201, "attempt %d answered %s: %s" % (i, context.resp.status, context.resp.text[:200])


@when('I read the running attempt of "{n:W}" from its credential reason')
def _(context, n):
    """The credential changes carry the attempt id in their reason, so a running attempt can be named before it ended."""
    import re
    from support import sim
    p = P(context, n)
    ids = set()
    for e in sim.idp_events(p, since=False):
        if e["kind"] == "PATCH" and e.get("reason"):
            m = re.search(r"Off-boarding attempt ([0-9a-fA-F-]{36})", e["reason"])
            if m:
                ids.add(m.group(1))
    assert len(ids) == 1, "the running attempt id cannot be found from the credential reasons: %s" % ids
    context.saved["RUNNING"] = ids.pop()
    do_call(context, "GET", "/participants/%s/offboardings/%s" % (p.id, context.saved["RUNNING"]))


@when('I wait until {n:d} seconds after the killed call started')
def _(context, n):
    time.sleep(max(0, context.bg["started"] + n - time.time()))
