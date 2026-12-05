"""Then steps on the calls the Offboarding service sent to its neighbours (stub journals, decision D103)."""
import time

from behave import step, then

from lib import config, tokens
from lib import harness as h


def _scopes(token):
    c = tokens.claims(token or "")
    return set((c.get("scope") or "").split()), c


def _cid(call):
    return call.path.rsplit("/", 1)[-1]


# ---- Identity Provider ---------------------------------------------------------------------------------------------
@then("the Identity Provider received the status change {status:w} for {p:w}")
def got_status_change(context, status, p):
    puts = [c for c in h.status_puts(context, p) if (c.json() or {}).get("status") == status]
    assert puts, f"no PUT status {status} for {p}: {h.status_puts(context, p)}"


@then("the Identity Provider received no status change for {p:w}")
def no_status_change(context, p):
    assert not h.status_puts(context, p), h.status_puts(context, p)


@then("the Identity Provider received no status change {status:w} for {p:w}")
def no_status_change_to(context, status, p):
    puts = [c for c in h.status_puts(context, p) if (c.json() or {}).get("status") == status]
    assert not puts, puts


@then("the Identity Provider was not called for {p:w}")
def idp_not_called(context, p):
    calls = h.idp_calls(context, p)
    assert not calls, calls


@then("no credential of {p:w} was changed")
def no_credential_change(context, p):
    patches = h.credential_patches(context, p)
    assert not patches, patches


@then("{n:d} credentials of {p:w} were set to {target:w}")
def n_set_to(context, n, p, target):
    cids = {_cid(c) for c in h.credential_patches(context, p, target)}
    assert len(cids) == n, f"{len(cids)} credentials set to {target}: {cids}"


@then("credential {n:d} of {p:w} was set to {target:w}")
def cred_set_to(context, n, p, target):
    cid = context.participants[p].all_credential_ids()[n - 1]
    assert any(_cid(c) == cid for c in h.credential_patches(context, p, target)), f"{cid} not set to {target}"


@then("credential {n:d} of {p:w} was not set to {target:w}")
def cred_not_set_to(context, n, p, target):
    cid = context.participants[p].all_credential_ids()[n - 1]
    assert not any(_cid(c) == cid for c in h.credential_patches(context, p, target)), f"{cid} set to {target}"


@then("only the VALID and SUSPENDED credentials of {p:w} were revoked")
def only_valid_suspended_revoked(context, p):
    spec = context.participants[p]
    want = set(spec.credentials["VALID"]) | set(spec.credentials["SUSPENDED"])
    got = {_cid(c) for c in h.credential_patches(context, p, "REVOKED")}
    assert got == want, f"revoked {got}, expected {want}"


@then("every VALID credential of {p:w} was set to SUSPENDED before the first revocation")
def suspend_before_revoke(context, p):
    spec = context.participants[p]
    sus = h.credential_patches(context, p, "SUSPENDED")
    rev = h.credential_patches(context, p, "REVOKED")
    assert {_cid(c) for c in sus} >= set(spec.credentials["VALID"]), f"suspended {[_cid(c) for c in sus]}"
    if rev:
        assert max(c.logged for c in sus) <= min(c.logged for c in rev), "a revocation came before a suspension"


@then("the status change OFFBOARDING for {p:w} came before the first change of a credential")
def offboarding_first(context, p):
    puts = [c for c in h.status_puts(context, p) if (c.json() or {}).get("status") == "OFFBOARDING"]
    patches = h.credential_patches(context, p)
    assert puts, "no OFFBOARDING"
    if patches:
        assert puts[0].logged <= min(c.logged for c in patches)


@then("the status change OFFBOARDED for {p:w} came after every revocation and every account update")
def offboarded_last(context, p):
    puts = [c for c in h.status_puts(context, p) if (c.json() or {}).get("status") == "OFFBOARDED"]
    assert puts, "no OFFBOARDED"
    others = h.credential_patches(context, p) + [c for c in h.usersroles_calls(context) if c.method == "PUT"]
    if others:
        assert puts[0].logged >= max(c.logged for c in others)


@then("the credentials of {p:w} were listed with status VALID and then SUSPENDED, pageSize 100")
def listed_per_status(context, p):
    lists = [c for c in h.idp_calls(context, p) if c.method == "GET" and c.path.endswith("/credentials")]
    valid = [c for c in lists if c.query.get("status") == ["VALID"]]
    susp = [c for c in lists if c.query.get("status") == ["SUSPENDED"]]
    assert valid and susp, f"lists {lists}"
    assert valid[0].logged <= susp[0].logged, "SUSPENDED listed before VALID"
    for c in valid + susp:
        assert c.query.get("pageSize") == ["100"], f"pageSize {c.query.get('pageSize')}"
    changes = h.credential_patches(context, p)
    if changes:
        assert max(c.logged for c in valid + susp) <= min(c.logged for c in changes), \
            "a credential was changed before the last list call"


@then("the VALID credentials of {p:w} were read in {n:d} pages of at most 100")
def pages_read(context, p, n):
    lists = [c for c in h.idp_calls(context, p) if c.method == "GET" and c.path.endswith("/credentials")
             and c.query.get("status") == ["VALID"]]
    pages = {int((c.query.get("page") or ["0"])[0]) for c in lists}
    assert pages >= set(range(n)), f"pages read {sorted(pages)}"


@then("each change of a credential of {p:w} carries the reason of the attempt")
def patch_reasons(context, p):
    oid = h.body(context)["id"]
    for c in h.credential_patches(context, p):
        b = c.json()
        if b["status"] == "SUSPENDED":
            want = f"Off-boarding attempt {oid}: suspended after the Offboarding mark"
        else:
            want = f"Off-boarding attempt {oid}: revoked"
        assert b.get("reason") == want, f"reason {b.get('reason')!r}, expected {want!r}"


@then('the calls that list, suspend and revoke the credentials of {p:w} carry a token exchanged from the token of "{user}"')
def exchanged_token(context, p, user):
    own = tokens.get_token(h.user_name(user))
    sub = tokens.claims(own)["sub"]
    calls = [c for c in h.idp_calls(context, p) if "/credentials" in c.path]
    assert calls, "no credential calls"
    for c in calls:
        t = c.bearer()
        assert t and t != own, f"{c}: operator token forwarded"
        cl = tokens.claims(t)
        aud = cl.get("aud")
        auds = aud if isinstance(aud, list) else [aud]
        assert cl.get("sub") == sub, f"{c}: subject {cl.get('sub')} != {sub}"
        assert "identity-provider" in auds, f"{c}: audience {aud}"


@then('the {kind} calls for {p:w} carry a service token with scope "{scope}"')
def service_token(context, kind, p, scope):
    own = {tokens.get_token(u) for u in ("operator1", "operator2")}
    if kind == "status change":
        calls = h.status_puts(context, p)
    elif kind == "participant read":
        calls = [c for c in h.idp_calls(context, p) if c.method == "GET" and "/credentials" not in c.path]
    elif kind == "Catalogue":
        calls = h.catalogue_calls(context, p)
    elif kind == "Tier 1 account read":
        calls = h.onboarding_calls(context, p)
    elif kind == "account update":
        uids = set(context.participants[p].tier1 or [])
        calls = [c for c in h.usersroles_calls(context) if c.path.rsplit("/", 1)[-1] in uids]
    else:
        raise AssertionError("unknown kind " + kind)
    assert calls, f"no {kind} calls"
    for c in calls:
        t = c.bearer()
        assert t and t not in own, f"{c}: no service token"
        scopes, _ = _scopes(t)
        assert scope in scopes, f"{c}: scopes {scopes}"


# ---- Catalogue, Contract Manager -------------------------------------------------------------------------------------
@then("the Catalogue was called for {p:w}")
def catalogue_called(context, p):
    assert h.catalogue_calls(context, p), "Catalogue not called"


@then("the Catalogue was not called for {p:w}")
def catalogue_not_called(context, p):
    assert not h.catalogue_calls(context, p), h.catalogue_calls(context, p)


@then("the Catalogue call for {p:w} carries the Identity Provider id of {p2:w} in its path")
def catalogue_path(context, p, p2):
    for c in h.catalogue_calls(context, p):
        assert f"/participants/{h.pid(context, p2)}/activeResourceDescriptionSummary" in c.path, c.path


@then('the Contract Manager on "{host}" was called')
def agent_called(context, host):
    assert h.agent_calls(context, host), f"{host} not called"


@then('the Contract Manager on "{host}" was not called')
def agent_not_called(context, host):
    calls = h.agent_calls(context, host)
    assert not calls, calls


@then("no Contract Manager was called")
def no_agent_called(context):
    calls = h.agent_calls(context)
    assert not calls, calls


@then('the Contract Manager on "{host}" was called {n:d} times')
def agent_called_n(context, host, n):
    calls = h.agent_calls(context, host)
    assert len(calls) == n, f"{len(calls)} calls: {calls}"


@then('the Contract Manager on "{host}" was called at most {n:d} times')
def agent_called_max(context, host, n):
    calls = h.agent_calls(context, host)
    assert 1 <= len(calls) <= n, f"{len(calls)} calls"


@then('the retries to "{host}" came after waits of 1 and 2 seconds')
def retry_waits(context, host):
    calls = h.agent_calls(context, host)
    assert len(calls) == 3, f"{len(calls)} calls"
    # a call that times out ends 10 s after it started; the waits count from the end of the failed call
    gap1 = calls[1].logged - calls[0].logged
    gap2 = calls[2].logged - calls[1].logged
    timeout = getattr(context, "agent_timeout_s", 0)
    assert timeout + 0.8 <= gap1 <= timeout + 1 + 2.0, f"first wait {gap1 - timeout:.2f}s"
    assert timeout + 1.8 <= gap2 <= timeout + 2 + 2.0, f"second wait {gap2 - timeout:.2f}s"


@then('the calls to "{host}" carry no Authorization header')
def agent_no_auth(context, host):
    calls = h.agent_calls(context, host)
    assert calls, "no call"
    for c in calls:
        assert c.header("authorization") is None, f"Authorization sent to {host}"


@then('the Contract Manager on "{host}" was called before the first suspension of a credential of {p:w}')
def agent_before_suspension(context, host, p):
    calls = h.agent_calls(context, host)
    sus = h.credential_patches(context, p, "SUSPENDED")
    assert calls, "agent not called"
    assert sus, "no credential of P was set to SUSPENDED"
    assert max(c.logged for c in calls) <= min(c.logged for c in sus)


@then("each of {targets} received its first call within {n:d} seconds of my call")
def parallel_first_calls(context, targets, n):
    for t in [x.strip().strip('"') for x in targets.replace(" and ", ",").split(",") if x.strip()]:
        if t.startswith("the Catalogue for "):
            calls = h.catalogue_calls(context, t.split()[-1])
        else:
            calls = h.agent_calls(context, t)
        assert calls, f"{t} not called"
        delta = calls[0].logged - context.sent_at
        assert delta <= n, f"{t}: first call {delta:.1f}s after my call"


# ---- Onboarding, Users and Roles -----------------------------------------------------------------------------------------
@then("Onboarding was called for {p:w}")
def onboarding_called(context, p):
    assert h.onboarding_calls(context, p), "Onboarding not called"


@then("Onboarding was not called for {p:w}")
def onboarding_not_called(context, p):
    assert not h.onboarding_calls(context, p), h.onboarding_calls(context, p)


@then("Users and Roles was not called")
def usersroles_not_called(context):
    assert not h.usersroles_calls(context), h.usersroles_calls(context)


@then("Users and Roles received no update")
def usersroles_no_put(context):
    puts = [c for c in h.usersroles_calls(context) if c.method == "PUT"]
    assert not puts, puts


@then("Users and Roles received no search for users")
def no_search(context):
    searches = [c for c in h.usersroles_calls(context) if c.method == "GET" and c.path.rstrip("/").endswith("/users")]
    assert not searches, searches


@then("account {u:w} was read and updated with enabled false and every other member as read")
def account_updated(context, u):
    uid = context.users[u]
    gets = h.user_calls(context, uid, "GET")
    puts = h.user_calls(context, uid, "PUT")
    assert gets and puts, f"GET {gets} PUT {puts}"
    assert gets[0].logged <= puts[0].logged
    sent = puts[-1].json() or {}
    assert sent.get("enabled") is False, sent
    spec = next(s for s in context.participants.values() if uid in s.users)
    read = spec.user_body(uid)
    for m in ("username", "firstName", "lastName", "email", "roles"):
        assert sent.get(m) == read[m], f"{m}: sent {sent.get(m)!r}, read {read[m]!r}"


@then("account {u:w} received no update")
def account_not_updated(context, u):
    uid = context.users[u]
    assert not h.user_calls(context, uid, "PUT"), h.user_calls(context, uid, "PUT")


@then("account {u:w} was not touched")
def account_untouched(context, u):
    uid = context.users[u]
    assert not h.user_calls(context, uid), h.user_calls(context, uid)


@then("Users and Roles received an update for accounts {aliases}")
def accounts_updated(context, aliases):
    for a in [x.strip() for x in aliases.replace(" and ", ",").split(",") if x.strip()]:
        assert h.user_calls(context, context.users[a], "PUT"), f"no update of {a}"


@then("no account was deleted")
def none_deleted(context):
    dels = [c for c in h.usersroles_calls(context) if c.method == "DELETE"]
    assert not dels, dels


# ---- whole neighbourhood ---------------------------------------------------------------------------------------------
@then("the Offboarding service made no call to the Identity Provider, the Catalogue, any Contract Manager or Users and Roles")
def no_calls_at_all(context):
    calls = [c for c in h.stub_calls(context) if c.path.startswith((config.IDP_PATH, config.CATALOGUE_PATH,
                                                                    config.USERSROLES_PATH, config.ONBOARDING_PATH))]
    assert not calls, calls
    assert not h.agent_calls(context), h.agent_calls(context)


@then("nothing was checked or changed for {p:w}")
def nothing_for(context, p):
    no_status_change(context, p)
    no_credential_change(context, p)
    catalogue_not_called(context, p)
    no_agent_called(context)
    onboarding_not_called(context, p)
    usersroles_no_put(context)


@then("no check was run and nothing was changed for {p:w}")
def nothing_checked_changed_no_onboarding(context, p):
    """As 'nothing was checked or changed', but a read of Onboarding is allowed (OFFB-25/AC1 forbids only changes
    and the contract and catalogue checks)."""
    no_status_change(context, p)
    no_credential_change(context, p)
    catalogue_not_called(context, p)
    no_agent_called(context)
    usersroles_no_put(context)


@then("the Catalogue was called {n:d} times for {p:w}")
def catalogue_called_n(context, n, p):
    calls = h.catalogue_calls(context, p)
    assert len(calls) == n, f"{len(calls)} Catalogue calls"


@then("account {u:w} was read")
def account_read(context, u):
    assert h.user_calls(context, context.users[u], "GET"), f"no GET of {u}"


@then("the Identity Provider received a read of {p:w} after the first status change OFFBOARDING and before the first change of a credential")
def read_back_after_put(context, p):
    puts = [c for c in h.status_puts(context, p) if (c.json() or {}).get("status") == "OFFBOARDING"]
    assert puts, "no PUT OFFBOARDING"
    first_put = puts[0].logged
    patches = h.credential_patches(context, p)
    limit = min(c.logged for c in patches) if patches else float("inf")
    pid = context.participants[p].id
    reads = [c for c in h.idp_calls(context, p) if c.method == "GET" and c.path.rstrip("/").endswith("/participants/" + pid)
             and first_put <= c.logged <= limit]
    assert reads, "no read of P between the PUT OFFBOARDING and the first credential change"


@then("every account update came after the last revocation of a credential of {p:w} and before the status change OFFBOARDED")
def accounts_between(context, p):
    rev = h.credential_patches(context, p, "REVOKED")
    acc = [c for c in h.usersroles_calls(context) if c.method == "PUT"]
    puts = [c for c in h.status_puts(context, p) if (c.json() or {}).get("status") == "OFFBOARDED"]
    assert rev and acc and puts, f"revocations {len(rev)}, account updates {len(acc)}, OFFBOARDED {len(puts)}"
    assert min(c.logged for c in acc) >= max(c.logged for c in rev), "an account update came before a revocation"
    assert max(c.logged for c in acc) <= puts[0].logged, "an account update came after OFFBOARDED"


@then("nothing was changed for {p:w}")
def nothing_changed_for(context, p):
    no_status_change(context, p)
    no_credential_change(context, p)
    usersroles_no_put(context)


@then("no check was run for {p:w}")
def no_check(context, p):
    catalogue_not_called(context, p)
    no_agent_called(context)


@step("I note the time")
def note_time(context):
    """From here on, the journal checks look only at calls made after this step."""
    context.started = time.time()


@then('the retries to "{host}" came after waits of 1 and 2 seconds, each failed call taking {t:d} seconds')
def retry_waits_timed(context, host, t):
    context.agent_timeout_s = t
    retry_waits(context, host)
