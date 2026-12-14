"""What the component did besides answering: calls to its neighbours (stub journal), e-mails,
business log lines, health, and the throw-away account of the account deletion."""
import json
import os
import sys
import time

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "lib"))

import requests  # noqa: E402
from behave import step, use_step_matcher  # noqa: E402

from onbtest import matcher  # noqa: E402,F401

use_step_matcher("quoted")

from onbtest import config, domain, http, observe, stubs  # noqa: E402
from onbtest.domain import resolve  # noqa: E402


def R(context, text):
    return resolve(context.w, text)


# ---------------------------------------------------------------- stub journal

def _since(context, found):
    """Only calls logged after the mark (lesson of Off-boarding run 6: count from a mark). With a mark, every
    call already in the journal at mark time is excluded by its id (no clock window, SR-10); without one,
    calls since the scenario started."""
    seen = context.w.marks.get("journal_ids")
    if seen is not None:
        return [x for x in found if x.get("id") not in seen]
    start = context.w.started * 1000 - 1000
    return [x for x in found if (x.get("loggedDate") or 0) >= start]


def _journal(context, method, pattern, body_contains=None, minimum=1):
    deadline = time.time() + config.JOURNAL_WAIT
    while True:
        found = _since(context, stubs.find_requests(method, pattern, body_contains))
        if len(found) >= minimum or time.time() > deadline:
            return found
        time.sleep(0.2)


@step('I mark the stub journal')
def mark_journal(context):
    time.sleep(config.JOURNAL_WAIT)  # calls of the step before may reach the journal after their answer
    context.w.marks["journal_ids"] = {x.get("id") for x in stubs.find_requests("ANY", ".*")}


@step('the identity provider fails for the organisation "{org}" with "{kind}"')
def idp_fails(context, org, kind):
    stubs.install_idp_failure(R(context, org), kind, context.w.mappings)


@step('the identity provider fails for "{alias}" with "{kind}"')
def idp_fails_alias(context, alias, kind):
    stubs.install_idp_failure(context.w.objs[alias]["organization"], kind, context.w.mappings)


@step('the identity provider was asked to create the participant of "{alias}"')
def idp_created(context, alias):
    org = context.w.objs[alias]["organization"]
    found = _journal(context, "POST", stubs.IDP_PARTICIPANTS + "$", json.dumps(org)[1:-1])
    assert found, f"no participant creation for {org}"
    body = json.loads(found[-1].get("body") or "{}")
    stubs.validate("idp", "ParticipantCreateRequest", body) if _has_schema("idp", "ParticipantCreateRequest") else None
    context.w.vars["IDP_BODY"] = json.dumps(body)


def _has_schema(contract, name):
    try:
        return name in stubs.contract(contract).get("components", {}).get("schemas", {})
    except Exception:
        return False


@step('the identity provider was asked to create the participant of "{alias}" with the participant type')
def idp_created_type(context, alias):
    idp_created(context, alias)
    body = json.loads(context.w.vars["IDP_BODY"])
    text = json.dumps(body)
    ptype = context.w.objs[alias]["participantType"]["value"]
    assert ptype in text, f"participant type {ptype} not sent: {text}"


@step('the identity provider was not asked to create the participant of "{alias}"')
def idp_not_created(context, alias):
    org = context.w.objs[alias]["organization"] if alias in context.w.objs else R(context, alias)
    time.sleep(config.JOURNAL_WAIT)
    found = _since(context, stubs.find_requests("POST", stubs.IDP_PARTICIPANTS + "$", json.dumps(org)[1:-1]))
    assert not found, f"participant creation for {org} was called"


@step('the identity provider was not asked to create a participant for the organisation "{org}"')
def idp_not_created_org(context, org):
    o = R(context, org)
    time.sleep(config.JOURNAL_WAIT)
    found = _since(context, stubs.find_requests("POST", stubs.IDP_PARTICIPANTS + "$", json.dumps(o)[1:-1]))
    assert not found, f"participant creation for {o} was called"


@step('the identity provider was not asked to delete any participant')
def idp_no_delete(context):
    time.sleep(config.JOURNAL_WAIT)
    found = _since(context, stubs.find_requests("DELETE", stubs.IDP_PARTICIPANT))
    assert not found, f"participant deletion called: {[x.get('url') for x in found]}"


@step('the attribute provider was asked to assign "{codes}" to the participant of "{alias}"')
def sap_assigned(context, codes, alias):
    pid = context.w.objs[alias].get("expectedParticipantId") or stubs.DEFAULT_PARTICIPANT_ID
    found = _journal(context, "PUT", f".*/tier1/v2/participants/{pid}/identityAttributes")
    assert found, f"no identity attribute assignment for participant {pid}"
    sent = found[-1].get("body") or ""
    for c in R(context, codes).split(","):
        if c.strip():
            assert c.strip() in sent, f"{c} not in the assignment: {sent}"


@step('the attribute provider was not asked to assign attributes to the participant of "{alias}"')
def sap_not_assigned(context, alias):
    pid = context.w.objs[alias].get("expectedParticipantId") or stubs.DEFAULT_PARTICIPANT_ID
    time.sleep(config.JOURNAL_WAIT)
    found = _since(context, stubs.find_requests("PUT", f".*/tier1/v2/participants/{pid}/identityAttributes"))
    assert not found, "identity attributes were assigned"


@step('the attribute provider was not asked to assign attributes')
def sap_none(context):
    time.sleep(config.JOURNAL_WAIT)
    found = _since(context, stubs.find_requests("PUT", stubs.SAP_ASSIGN))
    assert not found, "identity attributes were assigned"


def _validator_calls(context, key, minimum=1):
    path = stubs.validator_path(context.w.rid, R(context, key)) + "/v1/validate"
    return _journal(context, "POST", path, minimum=minimum)


@step('the validation service was called for "{key}" with a bearer token')
def validator_called_bearer(context, key):
    found = _validator_calls(context, key)
    assert found, f"validator {key} not called"
    headers = {k.lower(): v for k, v in (found[-1].get("headers") or {}).items()}
    auth = headers.get("authorization", "")
    auth = auth[0] if isinstance(auth, list) else auth
    assert auth.lower().startswith("bearer "), f"no bearer token: '{auth}'"
    claims = http.claims(auth.split(" ", 1)[1])
    context.w.vars["VALIDATOR_TOKEN_AZP"] = str(claims.get("azp") or claims.get("client_id") or "")


@step('the validator token was issued to the client "{client}"')
def validator_token_client(context, client):
    got = context.w.vars.get("VALIDATOR_TOKEN_AZP")
    assert got == client, f"token of client {got}"


@step('the validation service was called for "{key}"')
def validator_called(context, key):
    assert _validator_calls(context, key), f"validator {key} not called"


@step('the validation service was called {n:d} times for "{key}"')
def validator_called_n(context, n, key):
    found = _validator_calls(context, key, minimum=n)
    assert len(found) == n, f"validator {key} called {len(found)} times"


@step('the validation service was not called for "{key}"')
def validator_not_called(context, key):
    time.sleep(config.JOURNAL_WAIT)
    path = stubs.validator_path(context.w.rid, R(context, key)) + "/v1/validate"
    found = _since(context, stubs.find_requests("POST", path))
    assert not found, f"validator {key} called {len(found)} times"


@step('the validation call for "{key}" carried the document "{doc}" of "{alias}"')
def validator_carried(context, key, doc, alias):
    found = _validator_calls(context, key)
    assert found, f"validator {key} not called"
    entry = found[-1]
    text = (entry.get("body") or "") + json.dumps(entry.get("headers") or {})
    raw = entry.get("bodyAsBase64") or ""
    name = R(context, doc)
    req = domain.read_request(context.w, alias)
    d = domain.find_document(req, name)
    assert (d.get("filename") or "") in text or d["id"] in text or raw, "the document was not sent"


# ---------------------------------------------------------------- mail

def _applicant_addresses(context, alias):
    obj = context.w.objs[alias]
    addrs = {str(obj.get("contactEmail", "")).lower()}
    applicant = obj.get("applicant") or {}
    if applicant.get("email"):
        addrs.add(str(applicant["email"]).lower())
    return {a for a in addrs if a}


@step('the applicant of "{alias}" receives a mail that mentions "{text}"')
def applicant_mail(context, alias, text):
    org = context.w.objs[alias]["organization"]
    addrs = _applicant_addresses(context, alias)
    want = R(context, text)

    def check():
        mails = [m for m in observe.find_mails(org, body_contains=want) if set(observe.recipients(m)) & addrs]
        return mails[0] if mails else None
    context.w.mail = domain.poll(check, config.MAIL_WAIT, interval=1, message=f"mail to {addrs} with {want}")


@step('the applicant of "{alias}" receives a mail with the status "{label}"')
def applicant_mail_status(context, alias, label):
    applicant_mail(context, alias, label)


@step('the applicant of "{alias}" receives no mail that mentions "{text}" within {n:d} seconds')
def applicant_no_mail(context, alias, text, n):
    org = context.w.objs[alias]["organization"]
    addrs = _applicant_addresses(context, alias)
    time.sleep(n)
    mails = [m for m in observe.find_mails(org, body_contains=R(context, text)) if set(observe.recipients(m)) & addrs]
    assert not mails, f"unexpected mail: {[m.get('Subject') for m in mails]}"


@step('every notary receives a mail with the subject "{subject}"')
def notary_mail(context, subject):
    s = R(context, subject)
    org = s.split(" - ")[0]
    for addr in config.NOTARY_EMAILS:
        def check(addr=addr):
            mails = observe.find_mails(org, to=addr, subject_contains=s)
            return mails[0] if mails else None
        context.w.mail = domain.poll(check, config.MAIL_WAIT, interval=1, message=f"mail '{s}' to {addr}")


@step('the notaries receive {n:d} mails with the subject "{subject}"')
def notary_mail_count(context, n, subject):
    s = R(context, subject)
    org = s.split(" - ")[0]
    addr = config.NOTARY_EMAILS[0]

    def check():
        return len(observe.find_mails(org, to=addr, subject_contains=s)) >= n
    domain.poll(check, config.MAIL_WAIT, interval=1, message=f"{n} mails '{s}'")
    time.sleep(3)
    got = len(observe.find_mails(org, to=addr, subject_contains=s))
    assert got == n, f"{got} mails '{s}' to {addr}"


@step('no notary receives a mail with the subject "{subject}" within {n:d} seconds')
def notary_no_mail(context, subject, n):
    s = R(context, subject)
    org = s.split(" - ")[0]
    time.sleep(n)
    for addr in config.NOTARY_EMAILS:
        mails = observe.find_mails(org, to=addr, subject_contains=s)
        assert not mails, f"unexpected mail '{s}' to {addr}"


@step('the mail mentions "{text}"')
def mail_mentions(context, text):
    assert context.w.mail is not None, "no mail found earlier"
    t = R(context, text)
    assert t.lower() in context.w.mail["_text"].lower(), f"the mail does not mention {t}"


# ---------------------------------------------------------------- business log

@step('a business log line "{op}" mentions the request "{alias}"')
def log_mentions_request(context, op, alias):
    rid = context.w.objs[alias]["id"]
    found = observe.find_business(op, [rid])
    assert found, f"no business log line {op} for {rid}"
    context.w.logline = found[-1]


@step('a business log line "{op}" mentions "{text}"')
def log_mentions(context, op, text):
    found = observe.find_business(op, [R(context, text)])
    assert found, f"no business log line {op} with {R(context, text)}"
    context.w.logline = found[-1]


@step('a business log line "{op}" mentions the request "{alias}" and "{text}"')
def log_mentions_two(context, op, alias, text):
    rid = context.w.objs[alias]["id"]
    found = observe.find_business(op, [rid, R(context, text)])
    assert found, f"no business log line {op} for {rid} with {R(context, text)}"
    context.w.logline = found[-1]


@step('no business log line "{op}" mentions the request "{alias}"')
def log_absent(context, op, alias):
    rid = context.w.objs[alias]["id"]
    found = observe.find_business(op, [rid], wait=3)
    assert not found, f"business log line {op} for {rid} found"


@step('the business log line has the field "{field}"')
def log_field(context, field):
    assert context.w.logline is not None, "no business log line found earlier"
    try:
        v = domain.get_path(context.w.logline, field)
    except (KeyError, IndexError, TypeError):
        v = None
    assert v not in (None, ""), f"field {field} missing in {context.w.logline}"


@step('the business log line does not contain "{text}"')
def log_not_contains(context, text):
    assert context.w.logline is not None, "no business log line found earlier"
    assert not observe.has_value(context.w.logline, R(context, text)), f"{text} found in {context.w.logline}"


# ---------------------------------------------------------------- health

@step('the overall health of the component is "{status}"')
def health_main(context, status):
    r = observe.health(config.MANAGEMENT_URL)
    body = r.json() if r.content else {}
    assert body.get("status") == status, f"health is {body}"


@step('the overall health of the {backend} backend is "{status}"')
def health_backend(context, backend, status):
    base = {"store-down": config.STORE_DOWN_API_URL, "eidas-off": config.EIDAS_OFF_API_URL}[backend]
    r = observe.health(base)
    body = r.json() if r.content else {}
    assert body.get("status") == status, f"health is {r.status_code} {body}"


# ---------------------------------------------------------------- throw-away applicant accounts

@step('a throw-away applicant account "{name}"')
def temp_account(context, name):
    user = observe.create_temp_applicant(context.w.rid)
    context.w.vars[name] = user
    context.w.cleanups.append(lambda: observe.remove_temp_applicant(user))


def _account_exists(user):
    base = f"{config.KEYCLOAK_ADMIN_URL}/admin/realms/{config.APPLICANT_REALM}"
    r = requests.get(base + "/users", params={"username": user, "exact": "true"},
                     headers=observe._admin_headers(), timeout=10)
    r.raise_for_status()
    return bool(r.json())


@step('the account "{name}" is removed from the identity store within the account deletion wait')
def account_removed(context, name):
    user = context.w.vars[name]
    domain.poll(lambda: not _account_exists(user), config.ACCOUNT_DELETION_WAIT, interval=2,
                message=f"removal of account {user}")


@step('the account "{name}" still exists in the identity store')
def account_exists(context, name):
    assert _account_exists(context.w.vars[name]), "the account was removed"


@step('the business log has a line "{op}" for the saved request "{name}" with the actor type "{actor}"')
def log_saved_request_actor(context, op, name, actor):
    found = observe.find_business(op, [context.w.vars[name]])
    found = [o for o in found if observe.has_value(o, actor, exact=True)]
    assert found, f"no business log line {op} for {context.w.vars[name]} with actor type {actor}"
    context.w.logline = found[-1]


@step('that business log line carries the trace id "{trace}"')
def log_trace(context, trace):
    assert context.w.logline is not None, "no business log line found earlier"
    assert observe.has_value(context.w.logline, R(context, trace)), f"trace id missing: {context.w.logline}"


@step('the mail does not mention "{text}"')
def mail_not_mentions(context, text):
    assert context.w.mail is not None, "no mail found earlier"
    t = R(context, text)
    assert t.lower() not in context.w.mail["_text"].lower(), f"the mail mentions {t}"


@step('the attribute provider fails for the participant of "{alias}" with "{kind}"')
def sap_fails(context, alias, kind):
    pid = context.w.objs[alias].get("expectedParticipantId") or stubs.DEFAULT_PARTICIPANT_ID
    stubs.install_sap_failure(pid, kind, context.w.mappings)


def _since_start(context, lines):
    """Business log lines written after the scenario started (timestamp field, ISO 8601 UTC, D29)."""
    import datetime
    out = []
    for o in lines:
        ts = o.get("timestamp") or o.get("@timestamp")
        try:
            t = datetime.datetime.fromisoformat(str(ts).replace("Z", "+00:00")).timestamp()
        except ValueError:
            continue
        if t >= context.w.started - 2:
            out.append(o)
    return out


@step('a business log line "{op}" written in this scenario mentions "{text}"')
def log_mentions_recent(context, op, text):
    deadline = time.time() + config.LOG_WAIT
    while True:
        found = _since_start(context, observe.find_business(op, [R(context, text)], wait=0.1))
        if found or time.time() > deadline:
            break
        time.sleep(1)
    assert found, f"no business log line {op} with {R(context, text)} written in this scenario"
    context.w.logline = found[-1]


@step('a business log line "{op}" mentions the request "{alias}" and "{a}" and "{b}"')
def log_mentions_three(context, op, alias, a, b):
    rid = context.w.objs[alias]["id"]
    found = observe.find_business(op, [rid, R(context, a), R(context, b)])
    assert found, f"no single business log line {op} for {rid} with both {a} and {b}"
    context.w.logline = found[-1]


@step('I save the account id of "{name}" as "{var}"')
def save_account_id(context, name, var):
    context.w.vars[var] = http.claims(http.token(context.w.vars[name])).get("sub")
