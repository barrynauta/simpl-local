"""Reaching the states a GIVEN names, through the API only (E5), and waiting for results."""
import time
import uuid

import config
import api
from api import call, etag

RUN = uuid.uuid4().hex[:8]
PROFILE = {"displayName": "Energy Data Space", "contactEmail": "support@energy-space.example"}
IN_WORK = ("PUBLISHING", "ALIGNING", "WITHDRAWING")


class World:
    """One per behave run."""
    dome = None
    schemas = None
    wm_dome = None
    wm_schemas = None
    tainted = False          # the current connection may use a changed secret


def expect(resp, status, what=""):
    assert resp.status == status, f"setup {what}: expected {status}, got {resp!r}"
    return resp


def wait_until(probe, timeout, what, interval=0.5):
    end = time.time() + timeout
    while True:
        value = probe()
        if value:
            return value
        assert time.time() < end, f"timed out after {timeout:.0f} s waiting for {what}"
        time.sleep(interval)


# -- secrets -----------------------------------------------------------------
def credential(name, **override):
    data = {"clientId": f"client-{name}-{RUN}", "clientSecret": f"s-{RUN}",
            "accessToken": f"static-{name}-{RUN}"}
    data.update(override)
    return data


def give_secret(world, name, **override):
    data = credential(name, **override)
    api.write_secret(name, data)
    world.dome.tokens[data["accessToken"]] = data["clientId"]
    return data


# -- discovery ---------------------------------------------------------------
def discovery():
    return call("GET", "/discoveryConfiguration")


def remove_discovery():
    r = discovery()
    if r.status == 200:
        expect(call("DELETE", "/discoveryConfiguration", if_match=r.headers.get("ETag")), 204, "remove discovery")
    else:
        expect(r, 404, "read discovery")


def enable_discovery(env="sandbox"):
    r = discovery()
    if r.status == 200 and r.json["environment"] == env:
        return r
    headers_match = r.headers.get("ETag") if r.status == 200 else None
    out = call("PUT", "/discoveryConfiguration", body={"environment": env}, if_match=headers_match)
    assert out.status in (200, 201), f"setup enable discovery: {out!r}"
    return out


def discovery_with_version(version, env="sandbox"):
    remove_discovery()
    r = expect(call("PUT", "/discoveryConfiguration", body={"environment": env}), 201, "create discovery")
    for _ in range(version - 1):
        r = expect(call("PUT", "/discoveryConfiguration", body={"environment": env},
                        if_match=r.headers.get("ETag")), 200, "update discovery")
    assert r.json["version"] == version, f"setup: wanted version {version}: {r!r}"


def environments():
    return {e["name"]: e for e in expect(call("GET", "/domeEnvironments"), 200, "list environments").json["items"]}


# -- onboarding --------------------------------------------------------------
def onboarding():
    r = call("GET", "/onboarding")
    assert r.status in (200, 404), f"setup read onboarding: {r!r}"
    return r


def state():
    r = onboarding()
    return r.json["state"] if r.status == 200 else None


def onb_etag():
    r = onboarding()
    return etag(r.json["version"]) if r.status == 200 else etag(1)


DOME = None  # the fake DOME, set by before_all


def deactivation_bound():
    """D22: one lease plus, per offering to withdraw, twice the delays plus one lease."""
    live = 0
    if DOME:
        with DOME.lock:
            live = len([o for k, o in DOME.offerings.items() if k not in DOME.seeded and DOME.sid_of(o)
                        and str(o.get("lifecycleStatus", "")).lower() != "retired"])
    return config.LEASE + max(2, live) * (2 * sum(config.RETRY_DELAYS) + config.LEASE) + config.SLACK


def wait_onboarding(states, timeout=None):
    def probe():
        r = onboarding()
        return r if r.status == 200 and r.json["state"] in states else None
    return wait_until(probe, timeout or deactivation_bound(), f"onboarding state {states}")


def deactivate():
    expect(call("POST", "/onboarding/deactivation", if_match=onb_etag()), 202, "deactivate")
    return wait_onboarding(("DEACTIVATED", "CONNECTED"))


def to_startable(world):
    """none, WITHDRAWN, REJECTED or DEACTIVATED, from which a request is allowed."""
    for _ in range(6):
        current = state()
        if current in (None, "WITHDRAWN", "REJECTED", "DEACTIVATED"):
            return
        if current in ("REQUESTED", "CLARIFICATION_REQUESTED"):
            expect(call("POST", "/onboarding/withdrawal", if_match=onb_etag()), 200, "withdraw request")
        elif current in ("APPROVED", "CONNECTED"):
            world.dome.faults = []
            world.dome.refuse_all = False
            if deactivate().json["state"] == "CONNECTED":
                time.sleep(2)
        else:
            wait_onboarding(("DEACTIVATED", "CONNECTED"))
    raise AssertionError(f"setup: cannot leave onboarding state {state()}")


def request_onboarding(env="sandbox"):
    return expect(call("POST", "/onboarding", body=dict(PROFILE, environment=env)), 201, "request onboarding")


def decide(decision):
    return expect(call("POST", "/onboarding/decision", body={"decision": decision}, if_match=onb_etag()),
                  200, f"decision {decision}")


def connect(world, secret="dome-credentials"):
    give_secret(world, secret)
    r = expect(call("PUT", "/onboarding/publicationConnection", body={"credentialsSecretRef": secret},
                    if_match=onb_etag()), 200, "connect")
    world.tainted = secret != "dome-credentials"
    return r


def ensure_state(world, target, env="sandbox", fresh=False, secret="dome-credentials"):
    r = onboarding()
    if not fresh and r.status == 200 and r.json["state"] == target and r.json["environment"] == env:
        clean = not r.json.get("deactivationFailure") \
            and (r.json.get("profileChange") or {}).get("state") != "PENDING" \
            and all((r.json.get("profile") or {}).get(k) == v for k, v in PROFILE.items())
        if target == "CONNECTED" and clean and not world.tainted:
            give_secret(world, secret)
            return
    if target == "DEACTIVATED":
        ensure_state(world, "CONNECTED", env=env)
        deactivate()
        assert state() == "DEACTIVATED", f"setup: deactivation failed, state {state()}"
        return
    to_startable(world)
    request_onboarding(env)
    if target == "REQUESTED":
        return
    if target == "CLARIFICATION_REQUESTED":
        decide("CLARIFICATION_REQUESTED")
    elif target == "WITHDRAWN":
        expect(call("POST", "/onboarding/withdrawal", if_match=onb_etag()), 200, "withdraw request")
    elif target == "REJECTED":
        decide("REJECTED")
    else:
        decide("APPROVED")
        if target == "CONNECTED":
            connect(world, secret)
    assert state() == target, f"setup: wanted {target}, onboarding is {state()}"


def pend_profile_change(name="Energy Data Space EU"):
    expect(call("PATCH", "/onboarding/profile", body={"displayName": name}, if_match=onb_etag()),
           200, "prepare profile change")


# -- offerings ---------------------------------------------------------------
def description(sid, version="1.0"):
    return {"name": f"AI Service {sid}", "description": f"Factory test service version {version}",
            "provider": "Acme"}


def publish(sid, version="1.0", desc=None):
    return call("POST", "/offerings", user="publisher",
                body={"aiServiceId": sid, "aiServiceVersion": version, "description": desc or description(sid, version)})


def align(sid, version="1.1", desc=None):
    return call("PUT", f"/offerings/{sid}", user="publisher",
                body={"aiServiceVersion": version, "description": desc or description(sid, version)})


def withdraw(sid):
    return call("DELETE", f"/offerings/{sid}", user="publisher")


def offering(sid):
    return call("GET", f"/offerings/{sid}", user="publisher")


def offering_state(sid):
    r = offering(sid)
    return r.json["state"] if r.status == 200 else None


def wait_offering(sid, states, timeout=None):
    states = (states,) if isinstance(states, str) else states

    def probe():
        r = offering(sid)
        return r if r.status == 200 and r.json["state"] in states else None
    try:
        return wait_until(probe, timeout or config.PUBLISH_BOUND, f"offering {sid} in {states}")
    except AssertionError as exc:
        raise AssertionError(f"{exc}; last read {offering(sid)!r}")


def settle(sid):
    if offering_state(sid) in IN_WORK:
        wait_offering(sid, ("PUBLISHED", "FAILED", "WITHDRAWN"), config.LOOKUP_BOUND)


def published(world, sid, version="1.0"):
    current = offering(sid)
    if current.status == 200 and current.json["state"] == "PUBLISHED" and current.json["aiServiceVersion"] == version:
        return current
    expect(publish(sid, version), 202, "publish")
    return wait_offering(sid, "PUBLISHED")


def await_call(world, mark, op, sid, timeout=20):
    wait_until(lambda: world.dome.journal.since(mark, op, sid), timeout, f"a {op} call to DOME for {sid}", 0.2)


HOLD = 3.5  # seconds, below the 5 second attempt time out


def make_record(world, sid, target, with_id=None, version="1.0"):
    """Puts the record of sid in the state the GIVEN names. Returns the holding fault, if any."""
    current = offering(sid)
    if current.status == 200 and current.json["state"] == target == "FAILED" \
            and bool(current.json.get("domeOfferingId")) == bool(with_id):
        return None
    if current.status == 200 and current.json["state"] == target == "WITHDRAWN":
        return None          # already there (e.g. after a deactivation): leave the onboarding as it is
    ensure_state(world, "CONNECTED")
    if target == "PUBLISHED":
        published(world, sid, version)
    elif target == "WITHDRAWN":
        published(world, sid, version)
        expect(withdraw(sid), 202, "withdraw")
        wait_offering(sid, "WITHDRAWN")
    elif target == "FAILED" and not with_id:
        world.dome.add("create", status=400, times=1, sid=sid)
        expect(publish(sid, version), 202, "publish")
        wait_offering(sid, "FAILED")
    elif target == "FAILED":
        published(world, sid, version)
        world.dome.add("change", status=400, times=1, sid=sid)
        expect(align(sid, version), 202, "align")
        wait_offering(sid, "FAILED")
    else:
        mark = world.dome.journal.mark()
        if target == "PUBLISHING":
            fault = world.dome.add("create", delay=HOLD, times=1, sid=sid)
            expect(publish(sid, version), 202, "publish")
            await_call(world, mark, "create", sid)
        elif target == "ALIGNING":
            published(world, sid, version)
            mark = world.dome.journal.mark()
            fault = world.dome.add("change", delay=HOLD, times=1, sid=sid)
            expect(align(sid, "1.1"), 202, "align")
            await_call(world, mark, "change", sid)
        else:
            published(world, sid, version)
            mark = world.dome.journal.mark()
            fault = world.dome.add("retire", delay=HOLD, times=1, sid=sid)
            expect(withdraw(sid), 202, "withdraw")
            await_call(world, mark, "retire", sid)
        assert offering_state(sid) == target, f"setup: {sid} is {offering_state(sid)}, wanted {target}"
        return fault
    return None
