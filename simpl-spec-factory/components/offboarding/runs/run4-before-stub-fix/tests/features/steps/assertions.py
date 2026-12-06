"""Then-steps: responses, recorded attempts, journals of the neighbours."""
import json
import re
import time

from behave import given, when, then

from harness import api, config, contracts, tokens, world as W
from harness.ctxlib import resolve, part, attempt, store_attempt, send, publish_all, mark, current_token


# ------------------------------------------------------------------------------------------ responses
@then("the response status is {code:d}")
def step_status(ctx, code):
    assert ctx.resp.status_code == code, "expected %s, got %s: %s" % (code, ctx.resp.status_code, ctx.resp.text[:300])


@then("the response is a problem {code:d} of type \"{ptype:q}\"")
def step_problem(ctx, code, ptype):
    api.check_problem(ctx.resp, code, ptype)


@then("the response is a problem {code:d} in the problem form")
def step_problem_form(ctx, code):
    api.check_problem(ctx.resp, code)


@then('the response header "{name:q}" is present')
def step_header_present(ctx, name):
    assert name in ctx.resp.headers, "header %s missing; headers: %s" % (name, dict(ctx.resp.headers))


@then('the response header "{name:q}" matches "{regex:q}"')
def step_header_match(ctx, name, regex):
    v = ctx.resp.headers.get(name)
    assert v is not None and re.search(regex, v), "header %s is %r, expected to match %r" % (name, v, regex)


@then('the response header "{name:q}" lists the methods "{methods:q}"')
def step_allow(ctx, name, methods):
    v = ctx.resp.headers.get(name, "")
    have = {m.strip().upper() for m in v.split(",") if m.strip()}
    want = {m.strip() for m in methods.split(",")}
    assert want <= have, "header %s is %r, missing %s" % (name, v, sorted(want - have))


@then("the response header \"{name:q}\" is a path without scheme and host ending with the attempt id")
def step_location_attempt(ctx, name):
    v = ctx.resp.headers.get(name)
    b = ctx.resp.json()
    p = ctx.parts["P"]
    assert v == "/v1/participants/%s/offboardings/%s" % (p.pid, b["id"]), "Location is %r" % v


@then("the Location header of the forced request is a path ending with its id")
def step_location_forced(ctx):
    v = ctx.resp.headers.get("Location")
    b = ctx.resp.json()
    assert v == "/v1/participants/%s/forcedOffboardingRequests/%s" % (b["participantId"], b["id"]), "Location is %r" % v


@then("the response carries a correlation id header")
def step_corr(ctx):
    v = ctx.resp.headers.get("X-Correlation-Id")
    assert v and re.match(r"^[A-Za-z0-9-]{1,64}$", v), "X-Correlation-Id is %r" % v


@then('the response header "X-Correlation-Id" equals "{value:q}"')
def step_corr_eq(ctx, value):
    assert ctx.resp.headers.get("X-Correlation-Id") == resolve(ctx, value), "X-Correlation-Id is %r" % ctx.resp.headers.get("X-Correlation-Id")


@then("the response header \"X-Correlation-Id\" is a generated UUID")
def step_corr_uuid(ctx):
    v = ctx.resp.headers.get("X-Correlation-Id")
    assert v and api.UUID_RE.match(v), "X-Correlation-Id is %r" % v


# ------------------------------------------------------------------------------------------ attempts
@then("the attempt has result {result:w}")
def step_result(ctx, result):
    a = attempt(ctx)
    assert a["result"] == result, "result is %s, expected %s; body %s" % (a["result"], result, json.dumps(a)[:500])


@then("the attempt participant is {name:w} with status {status:w}")
def step_part_status(ctx, name, status):
    a = attempt(ctx)
    assert a["participant"]["id"] == part(ctx, name).pid
    assert a["participant"]["status"] == status, "participant.status is %s, expected %s" % (a["participant"]["status"], status)


@then("the attempt check {check:w} has outcome {outcome:w}")
def step_check(ctx, check, outcome):
    a = attempt(ctx)
    got = [c for c in a["checks"] if c["check"] == check]
    assert len(got) == 1, "checks %s do not hold exactly one %s" % (a["checks"], check)
    assert got[0]["outcome"] == outcome, "%s outcome is %s, expected %s" % (check, got[0]["outcome"], outcome)
    assert "activeCount" not in got[0], "%s must have no activeCount with outcome %s" % (check, outcome)


@then("the attempt check {check:w} has outcome FAILED with activeCount {n:d}")
def step_check_failed(ctx, check, n):
    a = attempt(ctx)
    got = [c for c in a["checks"] if c["check"] == check]
    assert len(got) == 1 and got[0]["outcome"] == "FAILED" and got[0].get("activeCount") == n, "checks are %s" % a["checks"]


@then("the attempt holds both checks")
def step_both_checks(ctx):
    a = attempt(ctx)
    assert sorted(c["check"] for c in a["checks"]) == ["ACTIVE_CONTRACTS", "ACTIVE_RESOURCE_DESCRIPTIONS"], a["checks"]


@then("the attempt has an empty checks list")
def step_no_checks(ctx):
    assert attempt(ctx)["checks"] == [], ctx.attempt["checks"]


@then('the attempt member "{name:q}" is {value:js}')
def step_member(ctx, name, value):
    a = attempt(ctx)
    want = json.loads(value)
    assert a.get(name) == want, "%s is %r, expected %r" % (name, a.get(name), want)


@then('the attempt member "{name:q}" is one of "{values:q}"')
def step_member_one_of(ctx, name, values):
    a = attempt(ctx)
    assert a.get(name) in values.split(","), "%s is %r, expected one of %s" % (name, a.get(name), values)


@then('the attempt member "{name:q}" is absent')
def step_member_absent(ctx, name):
    assert name not in attempt(ctx), "%s is present: %r" % (name, ctx.attempt.get(name))


@then('the attempt member "{name:q}" is present')
def step_member_present(ctx, name):
    assert name in attempt(ctx), "%s is missing from %s" % (name, sorted(ctx.attempt))


@then('the attempt reason is "{reason:q}"')
def step_reason(ctx, reason):
    assert attempt(ctx)["reason"] == resolve(ctx, reason)


@then('the attempt was requested by "{user:q}"')
def step_requested_by(ctx, user):
    assert attempt(ctx)["requestedBy"] == tokens.subject(user), "requestedBy is %r" % ctx.attempt["requestedBy"]


@then("the attempt disabled the Tier 1 users {numbers:q} of {name:w}")
def step_disabled_ids(ctx, numbers, name):
    p = part(ctx, name)
    want = [p.tier1[int(n) - 1]["id"] for n in numbers.split(",") if n.strip()]
    got = attempt(ctx)["disabledUserIds"]
    assert sorted(got) == sorted(want), "disabledUserIds %s, expected %s" % (got, want)
    assert attempt(ctx)["disabledAccounts"] == len(want)


@then("the attempt holds the forced request {key:w} with requester \"{o1:q}\" and confirmer \"{o2:q}\"")
def step_forced_summary(ctx, key, o1, o2):
    fr = attempt(ctx).get("forcedRequest")
    assert fr, "forcedRequest missing"
    assert fr["id"] == ctx.vars[key] and fr["requestedBy"] == tokens.subject(o1) and fr["confirmedBy"] == tokens.subject(o2), fr
    assert fr["reason"] == ctx.attempt["reason"]


@then("reading the attempt again at its Location answers 200 with the same body")
def step_reread(ctx):
    a = attempt(ctx)
    loc = ctx.resp.headers.get("Location")
    assert loc, "no Location header"
    r = api.send("GET", loc, token=current_token(ctx), base=ctx.base)
    assert r.status_code == 200, "GET %s answered %s %s" % (loc, r.status_code, r.text[:200])
    b = r.json()
    for k in ("id", "participant", "result", "checks", "revokedCredentials", "failedRevocations", "disabledAccounts", "disabledUserIds", "failedAccounts", "reason", "requestedBy", "requestedAt", "finishedAt"):
        assert b[k] == a[k], "member %s differs on re-read: %r vs %r" % (k, b[k], a[k])


@when("I read the attempt {key:w} of {name:w}")
def step_read_attempt(ctx, key, name):
    p = part(ctx, name)
    send(ctx, "GET", "/v1/participants/%s/offboardings/%s" % (p.pid, ctx.vars[key]))
    store_attempt(ctx, ctx.resp)


@when("I read the attempt {key:w} of {name:w} again")
def step_read_attempt_again(ctx, key, name):
    step_read_attempt(ctx, key, name)


@then("the attempt read now has the same members as the first answer except the notification")
def step_same_members(ctx):
    first = ctx.attempts[0]
    now = ctx.resp.json()
    for k in first:
        if k == "notification":
            continue
        assert now.get(k) == first[k], "member %s changed: %r -> %r" % (k, first[k], now.get(k))


@then("the attempt notification becomes SENT within {s:d} seconds")
def step_sent(ctx, s):
    p = ctx.parts["P"]
    end = time.time() + s
    last = None
    while time.time() < end:
        r = api.send("GET", "/v1/participants/%s/offboardings/%s" % (p.pid, ctx.attempt["id"]), token=current_token(ctx), base=ctx.base)
        last = r.json().get("notification") if r.status_code == 200 else r.status_code
        if last == "SENT":
            return
        time.sleep(1)
    raise AssertionError("notification is %r after %s seconds, expected SENT" % (last, s))


@then("the attempt has the interruption reason ANOTHER_ATTEMPT_COMPLETED")
def step_interruption(ctx):
    assert attempt(ctx).get("interruptionReason") == "ANOTHER_ATTEMPT_COMPLETED"


# ------------------------------------------------------------------------------------------ identity provider journal
def idp(ctx, name="P"):
    return ctx.world.idp_events(part(ctx, name))


def token_of(req):
    h = req.headers.get("authorization", "")
    return h[7:] if h.lower().startswith("bearer ") else None


@then("the Identity Provider received no call about {name:w}")
def step_idp_none(ctx, name):
    ev = idp(ctx, name)
    assert not ev, "expected no Identity Provider call about %s, journal holds %s" % (name, [(e["kind"], e["arg"]) for e in ev])


@then("the Identity Provider received no change for {name:w}")
def step_idp_no_write(ctx, name):
    ev = [e for e in idp(ctx, name) if e["kind"] in ("put_status", "patch")]
    assert not ev, "journal holds changes: %s" % [(e["kind"], e["arg"], e["cred"]) for e in ev]


@then("the participant {name:w} has status {status:w} in the Identity Provider")
def step_idp_status(ctx, name, status):
    got = ctx.world.participant_status(part(ctx, name))
    assert got == status, "the Identity Provider stub holds status %s for %s, expected %s; calls: %s" % (
        got, name, status, [(e["kind"], e["arg"]) for e in idp(ctx, name)])


@then("credential {n:d} of {name:w} has status {status:w} in the Identity Provider")
def step_cred_status(ctx, n, name, status):
    got = ctx.world.credential_statuses(part(ctx, name))[n - 1]
    assert got == status, "credential %d of %s is %s in the stub, expected %s" % (n, name, got, status)


@then("every credential of {name:w} that was VALID or SUSPENDED is REVOKED in the Identity Provider")
def step_all_revoked(ctx, name):
    p = part(ctx, name)
    cur = ctx.world.credential_statuses(p)
    for c, s in zip(p.creds, cur):
        if c["status"] in ("VALID", "SUSPENDED"):
            assert s == "REVOKED", "credential %s is %s, expected REVOKED" % (c["id"], s)
        else:
            assert s == c["status"], "credential %s changed from %s to %s" % (c["id"], c["status"], s)


def tokens_of(events):
    out = []
    for e in events:
        out.append("%s:%s" % (e["kind"], e["arg"]) if e["arg"] else e["kind"])
    return out


@then("the Identity Provider calls about {name:w} contain, in this order")
def step_order(ctx, name):
    want = [row[0].strip() for row in ctx.table.rows] if False else [r["call"] for r in ctx.table]
    have = tokens_of(idp(ctx, name))
    i = 0
    for tok in have:
        if i < len(want) and tok == want[i]:
            i += 1
    assert i == len(want), "calls %s do not contain %s in this order" % (have, want)


@then("every suspension of {name:w} comes before the first revocation")
def step_susp_before_rev(ctx, name):
    ev = idp(ctx, name)
    patches = [e for e in ev if e["kind"] == "patch"]
    first_rev = next((i for i, e in enumerate(patches) if e["arg"] == "REVOKED"), None)
    assert first_rev is not None, "no revocation in %s" % tokens_of(ev)
    assert all(e["arg"] == "SUSPENDED" for e in patches[:first_rev]) and not any(e["arg"] == "SUSPENDED" for e in patches[first_rev:]), \
        "suspensions and revocations are interleaved: %s" % tokens_of(patches)


@then("the status OFFBOARDING of {name:w} is set before any credential change")
def step_mark_first(ctx, name):
    ev = [e for e in idp(ctx, name) if e["kind"] in ("put_status", "patch")]
    assert ev and ev[0]["kind"] == "put_status" and ev[0]["arg"] == "OFFBOARDING", "first change is %s" % tokens_of(ev)


@then("the status OFFBOARDED of {name:w} is set after every revocation")
def step_offboarded_last(ctx, name):
    ev = [e for e in idp(ctx, name) if e["kind"] in ("put_status", "patch")]
    idx = [i for i, e in enumerate(ev) if e["kind"] == "put_status" and e["arg"] == "OFFBOARDED"]
    assert idx, "no PUT OFFBOARDED in %s" % tokens_of(ev)
    assert all(e["kind"] != "patch" for e in ev[idx[0]:]), "a credential change follows OFFBOARDED: %s" % tokens_of(ev)


@then("the Identity Provider received revocations of {n:d} distinct credentials of {name:w}")
def step_distinct_rev(ctx, n, name):
    got = {e["cred"] for e in idp(ctx, name) if e["kind"] == "patch" and e["arg"] == "REVOKED"}
    assert len(got) == n, "revoked credentials in journal: %d, expected %d (%s)" % (len(got), n, tokens_of(idp(ctx, name)))


@then("the Identity Provider received suspensions of {n:d} distinct credentials of {name:w}")
def step_distinct_susp(ctx, n, name):
    got = {e["cred"] for e in idp(ctx, name) if e["kind"] == "patch" and e["arg"] == "SUSPENDED"}
    assert len(got) == n, "suspended credentials in journal: %d, expected %d (%s)" % (len(got), n, tokens_of(idp(ctx, name)))


@then("the Identity Provider received no revocation of credential {n:d} of {name:w}")
def step_no_rev_cred(ctx, n, name):
    p = part(ctx, name)
    cid = p.creds[n - 1]["id"]
    got = [e for e in idp(ctx, name) if e["kind"] == "patch" and e["cred"] == cid and e["arg"] == "REVOKED"]
    assert not got, "credential %d was revoked: %s" % (n, got)


@then("the Identity Provider received a revocation of credential {n:d} of {name:w}")
def step_rev_cred(ctx, n, name):
    p = part(ctx, name)
    cid = p.creds[n - 1]["id"]
    got = [e for e in idp(ctx, name) if e["kind"] == "patch" and e["cred"] == cid and e["arg"] == "REVOKED"]
    assert got, "credential %d was not revoked: %s" % (n, tokens_of(idp(ctx, name)))


@then("the Identity Provider received no revocation or suspension of an expired or revoked credential of {name:w}")
def step_no_touch_dead(ctx, name):
    p = part(ctx, name)
    dead = {c["id"] for c in p.creds if c["status"] in ("EXPIRED", "REVOKED")}
    got = [e for e in idp(ctx, name) if e["kind"] == "patch" and e["cred"] in dead]
    assert not got, "dead credentials were changed: %s" % got


@then("every credential change of {name:w} carries a reason naming the attempt")
def step_reason_in_patch(ctx, name):
    a = attempt(ctx)
    for e in idp(ctx, name):
        if e["kind"] != "patch":
            continue
        reason = (e["req"].json() or {}).get("reason", "")
        tail = "suspended after the Offboarding mark" if e["arg"] == "SUSPENDED" else "revoked"
        assert reason == "Off-boarding attempt %s: %s" % (a["id"], tail), "reason of %s is %r" % (e["arg"], reason)


@then("the credential lists of {name:w} were read for VALID and then SUSPENDED with page size 100")
def step_lists(ctx, name):
    lists = [e for e in idp(ctx, name) if e["kind"] == "list"]
    kinds = [e["arg"] for e in lists]
    assert "VALID" in kinds and "SUSPENDED" in kinds and kinds.index("VALID") < kinds.index("SUSPENDED"), "list calls: %s" % kinds
    for e in lists:
        assert e["req"].param("pageSize") == "100", "pageSize of %s is %r" % (e["arg"], e["req"].param("pageSize"))


@then("the credential list of {name:w} for VALID was read {n:d} times")
def step_list_pages(ctx, name, n):
    got = [e for e in idp(ctx, name) if e["kind"] == "list" and e["arg"] == "VALID"]
    assert len(got) == n, "VALID list read %d times, expected %d" % (len(got), n)


@then("the credential lists of {name:w} were read for all four statuses with the same token")
def step_lists_four(ctx, name):
    lists = [e for e in idp(ctx, name) if e["kind"] == "list"]
    kinds = {e["arg"] for e in lists}
    assert kinds >= {"VALID", "SUSPENDED", "REVOKED", "EXPIRED"}, "statuses read: %s" % sorted(kinds)
    toks = {token_of(e["req"]) for e in lists}
    assert len(toks) == 1 and None not in toks, "the lists were read with %d different tokens" % len(toks)


@then('the credential calls about {name:w} carry a token exchanged for "{user:q}" with audience "{aud:q}"')
def step_exchanged(ctx, name, user, aud):
    sub = tokens.subject(user)
    own = tokens.fetch(user)
    calls = [e for e in idp(ctx, name) if e["kind"] in ("list", "patch", "get_cred")]
    assert calls, "no credential calls in the journal"
    for e in calls:
        t = token_of(e["req"])
        assert t and t != own, "call %s carries the operator's own token or none" % e["kind"]
        c = tokens.decode(t)
        auds = c.get("aud")
        auds = auds if isinstance(auds, list) else [auds]
        assert c.get("sub") == sub, "%s: subject %r is not the operator" % (e["kind"], c.get("sub"))
        assert aud in auds, "%s: audience %r lacks %s" % (e["kind"], auds, aud)


@then('the status changes of {name:w} carry a service token with scope "{scope:q}" and not the operator token')
def step_service_scope(ctx, name, scope):
    own = tokens.fetch(ctx.user)
    calls = [e for e in idp(ctx, name) if e["kind"] == "put_status"]
    assert calls, "no status change in the journal"
    for e in calls:
        t = token_of(e["req"])
        assert t and t != own
        scopes = tokens.decode(t).get("scope", "").split()
        assert scope in scopes, "scopes of the token are %s" % scopes


@then('the first read of {name:w} carries a service token with scope "{scope:q}"')
def step_read_scope(ctx, name, scope):
    calls = [e for e in idp(ctx, name) if e["kind"] == "get_participant"]
    assert calls
    scopes = tokens.decode(token_of(calls[0]["req"])).get("scope", "").split()
    assert scope in scopes, "scopes are %s" % scopes


# ------------------------------------------------------------------------------------------ agents
def hosts_of(p):
    return {a.alias: a.fqdn for a in p.agents}


@then('the contract manager of agent "{alias:q}" of {name:w} was called {n:d} times')
def step_cm_called_n(ctx, alias, name, n):
    p = part(ctx, name)
    calls = ctx.world.agent_calls(ctx.world.find_agent(p, alias).fqdn)
    assert len(calls) == n, "agent %s (%s) was called %d times, expected %d" % (alias, hosts_of(p)[alias], len(calls), n)


@then('the contract manager of agent "{alias:q}" of {name:w} was called')
def step_cm_called(ctx, alias, name):
    p = part(ctx, name)
    calls = ctx.world.agent_calls(ctx.world.find_agent(p, alias).fqdn)
    assert calls, "agent %s (%s) was not called" % (alias, hosts_of(p)[alias])


@then('the contract manager of agent "{alias:q}" of {name:w} was not called')
def step_cm_not_called(ctx, alias, name):
    p = part(ctx, name)
    calls = ctx.world.agent_calls(ctx.world.find_agent(p, alias).fqdn)
    assert not calls, "agent %s (%s) was called %d times" % (alias, hosts_of(p)[alias], len(calls))


@then("no contract manager of {name:w} was called")
def step_no_cm(ctx, name):
    p = part(ctx, name)
    hosts = {a.fqdn for a in p.agents if a.fqdn}
    calls = [r for r in ctx.world.agent_calls() if r.headers.get("host", "").split(":")[0] in hosts]
    assert not calls, "contract managers were called: %s" % [(r.headers.get("host"), r.url) for r in calls]


@then('the call to agent "{alias:q}" of {name:w} asks for the path "{path:q}" and carries no Authorization header')
def step_cm_path(ctx, alias, name, path):
    p = part(ctx, name)
    calls = ctx.world.agent_calls(ctx.world.find_agent(p, alias).fqdn)
    assert calls, "agent not called"
    for r in calls:
        assert r.path == path, "path %s" % r.path
        assert "authorization" not in r.headers, "an Authorization header was sent to the agent"


@then("the agents of {name:w} were called exactly {n:d} times each, with waits of at least {w1:d} and {w2:d} seconds between the tries")
def step_retry_waits(ctx, name, n, w1, w2):
    p = part(ctx, name)
    a = p.agents[0]
    calls = sorted(ctx.world.agent_calls(a.fqdn), key=lambda r: r.ts)
    assert len(calls) == n, "agent called %d times, expected %d" % (len(calls), n)
    gaps = [calls[i + 1].ts - calls[i].ts for i in range(len(calls) - 1)]
    assert gaps[0] >= w1 - 0.3 and gaps[1] >= w2 - 0.3, "gaps between tries are %s seconds" % [round(g, 2) for g in gaps]


@then("the contract manager of the first {n:d} agents of {name:w} were called and the others were not")
def step_first_n(ctx, n, name):
    p = part(ctx, name)
    called = [bool(ctx.world.agent_calls(a.fqdn)) for a in p.agents]
    assert called[:n] == [True] * n and not any(called[n:]), "calls per agent in list order: %s" % called


@then("every contract manager call of {name:w} came before the first suspension of {name2:w}")
def step_cm_before_susp(ctx, name, name2):
    p = part(ctx, name)
    calls = ctx.world.agent_calls()
    hosts = {a.fqdn for a in p.agents}
    mine = [r for r in calls if r.headers.get("host", "").split(":")[0] in hosts]
    assert mine, "no contract manager call"
    susp = [e for e in idp(ctx, name2) if e["kind"] == "patch" and e["arg"] == "SUSPENDED"]
    assert susp, "no suspension in the journal"
    assert max(r.ts for r in mine) <= min(e["ts"] for e in susp), "a contract check call came after the first suspension"


# ------------------------------------------------------------------------------------------ catalogue, onboarding, users
@then("the Catalogue was called for {name:w} with the participant id in the path and a service token with scope \"{scope:q}\"")
def step_cat_called(ctx, name, scope):
    p = part(ctx, name)
    calls = ctx.world.neighbour_calls(config.CATALOGUE, p.pid)
    assert calls, "the Catalogue was not called for %s" % p.pid
    for r in calls:
        assert r.path == "%s/participants/%s/activeResourceDescriptionSummary" % (config.CATALOGUE, p.pid), r.path
        t = r.headers.get("authorization", "")[7:]
        assert scope in tokens.decode(t).get("scope", "").split(), "scope of the Catalogue token lacks %s" % scope


@then("the Catalogue was called for {name:w}")
def step_cat_called_plain(ctx, name):
    assert ctx.world.neighbour_calls(config.CATALOGUE, part(ctx, name).pid), "the Catalogue was not called"


@then("the Catalogue was not called for {name:w}")
def step_cat_not_called(ctx, name):
    calls = ctx.world.neighbour_calls(config.CATALOGUE, part(ctx, name).pid)
    assert not calls, "the Catalogue was called: %s" % calls


@then("the Catalogue was called {n:d} times for {name:w}")
def step_cat_n(ctx, n, name):
    calls = ctx.world.neighbour_calls(config.CATALOGUE, part(ctx, name).pid)
    assert len(calls) == n, "the Catalogue was called %d times, expected %d" % (len(calls), n)


@then("Onboarding was not called for {name:w}")
def step_onb_not(ctx, name):
    assert not ctx.world.neighbour_calls(config.ONBOARDING, part(ctx, name).pid)


@then("Onboarding was read for {name:w} with a service token with scope \"{scope:q}\"")
def step_onb_scope(ctx, name, scope):
    calls = ctx.world.neighbour_calls(config.ONBOARDING, part(ctx, name).pid)
    assert calls, "Onboarding was not read"
    assert scope in tokens.decode(calls[0].headers.get("authorization", "")[7:]).get("scope", "").split()


def user_calls(ctx, name, n=None, method=None):
    p = part(ctx, name)
    ids = [u["id"] for u in p.tier1] + [u["id"] for u in getattr(p, "foreign", {}).values()]
    out = []
    for r in W.stubs.find(path_pattern=config.USERSROLES + "/.*"):
        if any(i in r.path for i in ids if n is None or i == p.tier1[n - 1]["id"]):
            if method is None or r.method == method:
                out.append(r)
    return out


@then("Users and Roles received no call for {name:w}")
def step_users_none(ctx, name):
    got = [r for r in W.stubs.find(path_pattern=config.USERSROLES + "/.*")]
    ids = [u["id"] for u in part(ctx, name).tier1]
    got = [r for r in got if any(i in r.path for i in ids)]
    assert not got, "Users and Roles was called: %s" % got


@then("Users and Roles received no update for Tier 1 user {n:d} of {name:w}")
def step_users_no_update(ctx, n, name):
    assert not user_calls(ctx, name, n, "PUT"), "user %d was updated" % n


@then("Users and Roles received an update for Tier 1 user {n:d} of {name:w}")
def step_users_update(ctx, n, name):
    assert user_calls(ctx, name, n, "PUT"), "user %d was not updated" % n


@then("Users and Roles received no search for users")
def step_users_no_search(ctx):
    for r in W.stubs.find(path_pattern=config.USERSROLES + "/.*"):
        assert re.match(r"^%s/users/[0-9a-f-]{36}$" % config.USERSROLES, r.path), "unexpected call %s" % r


@then("the updates of Tier 1 users of {name:w} carry the operator id of \"{user:q}\" in the header X-Simpl-Operator-Id and a service token with scope \"{scope:q}\"")
def step_user_update_headers(ctx, name, user, scope):
    calls = user_calls(ctx, name, None, "PUT") + user_calls(ctx, name, None, "GET")
    assert calls, "no call to Users and Roles"
    sub = tokens.subject(user)
    own = tokens.fetch(user)
    for r in calls:
        assert r.headers.get("x-simpl-operator-id") == sub, "X-Simpl-Operator-Id is %r" % r.headers.get("x-simpl-operator-id")
        t = r.headers.get("authorization", "")[7:]
        assert t and t != own and scope in tokens.decode(t).get("scope", "").split(), "token of %s lacks scope %s or is the operator's" % (r.method, scope)


@then("Tier 1 user {n:d} of {name:w} is {state:w} in Users and Roles")
def step_user_state(ctx, n, name, state):
    p = part(ctx, name)
    u = p.tier1[n - 1]
    got = ctx.world.scenario_state("usr-" + u["id"])
    disabled = got == "DISABLED"
    assert disabled == (state == "disabled"), "user %d: stub state %r, expected %s" % (n, got, state)


@then("the update of Tier 1 user {n:d} of {name:w} keeps its roles and names and sets enabled to false")
def step_user_body(ctx, n, name):
    p = part(ctx, name)
    u = p.tier1[n - 1]
    puts = user_calls(ctx, name, n, "PUT")
    assert puts, "no update"
    b = puts[-1].json()
    assert b["enabled"] is False
    for k_req, k in (("roles", "roles"), ("firstName", "firstName"), ("lastName", "lastName"), ("username", "username"), ("email", "email")):
        assert b[k_req] == u[k], "%s changed: %r vs %r" % (k, b[k_req], u[k])


@then("the attempt holds only check, outcome and activeCount per check")
def step_only_members(ctx):
    for c in attempt(ctx)["checks"]:
        assert set(c) <= {"check", "outcome", "activeCount"}, "check members are %s" % sorted(c)


@then("the Identity Provider received {n:d} reads of {name:w}")
def step_reads(ctx, n, name):
    got = [e for e in idp(ctx, name) if e["kind"] == "get_participant"]
    assert len(got) == n, "the participant was read %d times, expected %d (one call and two retries, D133)" % (len(got), n)


@then("the foreign account {uname:w} of {name:w} is still enabled")
def step_foreign_enabled(ctx, uname, name):
    u = part(ctx, name).foreign[uname]
    st = ctx.world.scenario_state("usr-" + u["id"])
    assert st in (None, "Started"), "the account %s is %s" % (uname, st)
    assert not [r for r in W.stubs.find(path_pattern=config.USERSROLES + "/.*") if u["id"] in r.path and r.method == "PUT"], "the account was updated"


@then("every update of a Tier 1 user of {name:w} comes before the status OFFBOARDED")
def step_users_before_offboarded(ctx, name):
    p = part(ctx, name)
    puts = user_calls(ctx, name, None, "PUT")
    assert puts, "no user was updated"
    off = [e for e in idp(ctx, name) if e["kind"] == "put_status" and e["arg"] == "OFFBOARDED"]
    assert off, "no OFFBOARDED status in the journal"
    assert max(r.ts for r in puts) <= off[0]["ts"], "a user update came after OFFBOARDED"


@then("Users and Roles received no call at all")
def step_users_no_call(ctx):
    got = W.stubs.find(path_pattern=config.USERSROLES + "/.*")
    assert not got, "Users and Roles was called: %s" % got


@then("Users and Roles received no deletion")
def step_users_no_delete(ctx):
    got = [r for r in W.stubs.find(path_pattern=config.USERSROLES + "/.*") if r.method == "DELETE"]
    assert not got, "a user was deleted: %s" % got


@then('the attempt disabled the Tier 1 users "{nums:q}" of {name:w}')
def step_disabled_users(ctx, nums, name):
    p = part(ctx, name)
    want = sorted(p.tier1[int(n) - 1]["id"] for n in nums.split(","))
    got = sorted(attempt(ctx).get("disabledUserIds") or [])
    assert got == want, "disabledUserIds is %s, expected %s" % (got, want)
