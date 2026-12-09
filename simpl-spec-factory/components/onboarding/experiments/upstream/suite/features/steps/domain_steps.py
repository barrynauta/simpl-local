"""Domain steps: templates, rules, requests in a given state, reads that prove what was
stored, the stubs of decision E6, e-mail (D20) and the business log (D29)."""
import json
import time

from behave import step

import _types  # noqa: F401
from obtest.stepsupport import R, who
from obtest import auth, config, domain, logs, mail, stubs
from obtest.http import call, expect
from obtest.resolve import get_path


def spec_of(context):
    return json.loads(R(context, context.text)) if context.text else None


# ---- users -----------------------------------------------------------------------------

@step('a new user "{alias:Q}" without a Simpl role')
def new_user(context, alias):
    """A throw-away realm user (Keycloak admin API). Falls back to newuser1 or newuser2 while
    they still hold no role; otherwise the scenario is skipped."""
    try:
        name = auth.create_user("nr", context.rid)
        context.cleanup_users.append(name)
    except auth.AuthUnavailable as exc:
        name = None
        for cand in ("newuser1", "newuser2"):
            if cand in context.users.values():
                continue
            roles = auth.roles_of(cand)
            if not {"APPLICANT", "NOTARY", "T2IAA_M", "SD_PUBLISHER"} & set(roles):
                name = cand
                break
        if not name:
            # D3: anyone may register on the Keycloak registration page; such a user holds no
            # Simpl role. The account stays in the realm (no admin access to remove it).
            try:
                import uuid as _uuid
                from obtest import ui
                name = ui.self_register(f"nr-{context.rid}-{_uuid.uuid4().hex[:4]}",
                                        "Pw-" + _uuid.uuid4().hex[:12] + "-Aa1!")
            except Exception as exc2:  # noqa: BLE001
                context.scenario.skip(f"no user without a Simpl role is left, Keycloak admin is "
                                      f"unavailable ({exc}) and self-registration failed ({exc2})")
                return
    context.users[alias] = name


@step('a new user "{alias:Q}" with the role "{role:Q}"')
def new_user_role(context, alias, role):
    try:
        name = auth.create_user("nu", context.rid, roles=[role])
    except auth.AuthUnavailable as exc:
        context.scenario.skip(f"Keycloak admin is unavailable: {exc}")
        return
    context.cleanup_users.append(name)
    context.users[alias] = name


@step('I save the token claim "{claim:Q}" of {user:U} as "{name:Q}"')
def save_claim(context, claim, user, name):
    context.vars[name] = get_path(auth.user_claims(who(context, user)), claim)


@step('the token of {user:U} holds the role "{role:Q}"')
def token_has_role(context, user, role):
    auth.forget(who(context, user))
    assert role in auth.roles_of(who(context, user)), f"roles {auth.roles_of(who(context, user))}"


@step('{user:U} can no longer log in')
def cannot_login(context, user):
    deadline = time.time() + 90
    while time.time() < deadline:
        if not auth.user_exists(who(context, user)):
            return
        time.sleep(2)
    raise AssertionError(f"{user} can still log in")


@step('{user:U} can still log in')
def can_login(context, user):
    assert auth.user_exists(who(context, user)), f"{user} cannot log in"


# ---- reference data --------------------------------------------------------------------

@step('I save the id of participant type "{value:Q}" as "{name:Q}"')
def save_pt(context, value, name):
    context.vars[name] = domain.participant_type(context, value)["id"]


@step('I save the managed MIME type "{value:Q}" as "{name:Q}"')
def save_mime(context, value, name):
    context.vars[name] = domain.mime(context, value)


@step('I save identity attribute code number {n:d} as "{name:Q}"')
def save_ia(context, n, name):
    context.vars[name] = domain.identity_attribute_codes(context)[n - 1]


@step('I save the eIDAS attribute "{friendly:Q}" as "{name:Q}"')
def save_eidas(context, friendly, name):
    context.vars[name] = domain.eidas_attribute(context, friendly)


@step('a MIME type "{name:Q}" with value "{value:Q}" created by the test')
def test_mime(context, name, value):
    resp = expect(call(context, "POST", "/v1/mimeTypes", domain.MANAGER,
                       body={"value": R(context, value), "description": f"test {context.rid}"},
                       record=False), 201)
    context.vars[name] = resp.json()
    context.cleanup_mime_types.append(resp.json()["id"])


@step('the MIME type with id "{mid:Q}" is removed after the scenario')
def cleanup_mime(context, mid):
    context.cleanup_mime_types.append(R(context, mid))


@step('the template with id "{tid:Q}" is removed after the scenario')
def cleanup_template(context, tid):
    context.cleanup_templates.append(R(context, tid))


@step('the request with id "{rid:Q}" is removed after the scenario')
def cleanup_request(context, rid):
    context.cleanup_requests.append(R(context, rid))


@step('no onboarding procedure template exists for "{pt:Q}"')
def no_template(context, pt):
    domain.purge_participant_type(context, pt)


# ---- templates and rules ---------------------------------------------------------------

@step('a fresh onboarding procedure template "{name:Q}" for "{pt:Q}"')
def fresh_template(context, name, pt):
    domain.create_template(context, name, pt)


@step('a fresh onboarding procedure template "{name:Q}" for "{pt:Q}" with')
def fresh_template_spec(context, name, pt):
    domain.create_template(context, name, pt, spec_of(context))


@step('the template "{tmpl:Q}" has a rule "{name:Q}"')
def template_rule(context, tmpl, name):
    domain.add_rule(context, tmpl, spec_of(context), save_as=name)


@step('I save the template body for "{pt:Q}" as "{name:Q}"')
def save_template_body(context, pt, name):
    domain.purge_participant_type(context, pt)
    context.vars[name] = domain.template_body(context, pt, None)


@step('I save the template body for "{pt:Q}" with this spec as "{name:Q}"')
def save_template_body_spec(context, pt, name):
    domain.purge_participant_type(context, pt)
    context.vars[name] = domain.template_body(context, pt, spec_of(context))


@step('I save the rule body for template "{tmpl:Q}" as "{name:Q}"')
def save_rule_body(context, tmpl, name):
    context.vars[name] = domain.rule_body(context, tmpl, spec_of(context))


@step('I reload the template "{tmpl:Q}"')
def reload_template(context, tmpl):
    domain.refresh_template(context, tmpl)


@step('the validation service answers "{outcome:Q}" for "{suffix:Q}"')
def validation_answers(context, outcome, suffix):
    domain.stub_validation(context, suffix, outcome)


@step('the validation service answers "{outcome:Q}" for "{suffix:Q}" after {ms:d} ms')
def validation_answers_slow(context, outcome, suffix, ms):
    domain.stub_validation(context, suffix, outcome, delay_ms=ms)


@step('the validation service answers status {code:d} for "{suffix:Q}"')
def validation_status(context, code, suffix):
    domain.stub_validation(context, suffix, status=code, body={"error": "stub"})


@step('the validation service answers an invalid body for "{suffix:Q}"')
def validation_invalid(context, suffix):
    domain.stub_validation(context, suffix, body="this is not json")


# ---- requests --------------------------------------------------------------------------

@step('{user:U} has an onboarding request "{name:Q}"')
def has_request(context, user, name):
    domain.create_request(context, who(context, user), name)


@step('{user:U} has an onboarding request "{name:Q}" for "{pt:Q}"')
def has_request_pt(context, user, name, pt):
    domain.create_request(context, who(context, user), name, pt_value=pt)


@step('{user:U} has an onboarding request "{name:Q}" with organisation "{org:Q}"')
def has_request_org(context, user, name, org):
    domain.create_request(context, who(context, user), name, organization=R(context, org))


@step('{user:U} has an onboarding request "{name:Q}" in status "{status:Q}"')
def has_request_status(context, user, name, status):
    domain.bring_to(context, who(context, user), name, status)


@step('{user:U} has uploaded the document "{doc:Q}" of "{name:Q}"')
def has_uploaded(context, user, doc, name):
    expect(domain.upload(context, who(context, user), name, R(context, doc)), 200)
    domain.get_request(context, name)


@step('{user:U} has uploaded all mandatory documents of "{name:Q}"')
def has_uploaded_all(context, user, name):
    domain.upload_all_mandatory(context, who(context, user), name)


@step('{user:U} has submitted "{name:Q}"')
def has_submitted(context, user, name):
    expect(domain.submit(context, who(context, user), name), 200)


@step('{user:U} uploads the document "{doc:Q}" of "{name:Q}"')
def uploads(context, user, doc, name):
    domain.upload(context, who(context, user), name, R(context, doc), record=True)


@step('{user:U} uploads the document "{doc:Q}" of "{name:Q}" with the fixture "{fixture:Q}"')
def uploads_fixture(context, user, doc, name, fixture):
    import os
    with open(os.path.join(domain.FIXTURES, fixture), "rb") as fh:
        data = fh.read()
    domain.upload(context, who(context, user), name, R(context, doc), data=data, record=True)


@step('{user:U} uploads the document "{doc:Q}" of "{name:Q}" with {size:d} bytes of {kind:w} content')
def uploads_size(context, user, doc, name, size, kind):
    if kind == "pdf":
        data = b"%PDF-1.4\n" + b"0" * max(0, size - 9)
    else:
        data = b"T" * size
    domain.upload(context, who(context, user), name, R(context, doc), data=data, record=True)


@step('{user:U} submits "{name:Q}"')
def submits(context, user, name):
    domain.submit(context, who(context, user), name, record=True)


@step('I save the id of document "{doc:Q}" of "{name:Q}" as "{var:Q}"')
def save_doc_id(context, doc, name, var):
    req = domain.get_request(context, name)
    context.vars[var] = domain.find_document(req, R(context, doc))["id"]


@step('I reload the request "{name:Q}"')
def reload_request(context, name):
    domain.get_request(context, name)


@step('the request "{name:Q}" has status "{status:Q}"')
def request_status(context, name, status):
    req = domain.get_request(context, name)
    assert req["status"]["value"] == status, f"status {req['status']}, expected {status}"


@step('the request "{name:Q}" reaches status "{status:Q}"')
def request_reaches(context, name, status):
    domain.wait_status(context, name, status)


@step('the request "{name:Q}" reaches status "{status:Q}" within {seconds:d} seconds')
def request_reaches_within(context, name, status, seconds):
    domain.wait_status(context, name, status, timeout=seconds)


@step('the request "{name:Q}" stays in status "{status:Q}" for {seconds:d} seconds')
def request_stays(context, name, status, seconds):
    deadline = time.time() + seconds
    while time.time() < deadline:
        req = domain.get_request(context, name)
        assert req["status"]["value"] == status, f"status moved to {req['status']}"
        time.sleep(1)


@step('the request "{name:Q}" field "{path:Q}" is "{value:Q}"')
def request_field(context, name, path, value):
    req = domain.get_request(context, name)
    actual = get_path(req, R(context, path))
    if isinstance(actual, bool):
        actual = "true" if actual else "false"
    assert str(actual) == R(context, value), f"{path} = {actual!r}"


@step('the request "{name:Q}" field "{path:Q}" is absent')
def request_field_absent(context, name, path):
    req = domain.get_request(context, name)
    try:
        val = get_path(req, R(context, path))
    except (KeyError, IndexError):
        return
    # absent or null: no decision but D57 fixes omission over null (review SR-05)
    assert val is None, f"{path} present: {val!r}"


@step('the document "{doc:Q}" of "{name:Q}" has content')
def doc_has_content(context, doc, name):
    d = domain.find_document(domain.get_request(context, name), R(context, doc))
    assert d.get("hasContent") is True, f"hasContent = {d.get('hasContent')}"


@step('the document "{doc:Q}" of "{name:Q}" has no content')
def doc_no_content(context, doc, name):
    d = domain.find_document(domain.get_request(context, name), R(context, doc))
    assert d.get("hasContent") is False, f"hasContent = {d.get('hasContent')}"


@step('the rule executions of document "{doc:Q}" of "{name:Q}" are all "{status:Q}"')
def doc_execs(context, doc, name, status):
    d = domain.find_document(domain.get_request(context, name), R(context, doc))
    execs = d.get("ruleExecutions") or []
    assert execs, "the document has no rule executions"
    assert all(e["status"] == status for e in execs), [e["status"] for e in execs]


@step('the rule execution "{rule:Q}" of "{name:Q}" has status "{status:Q}"')
def rule_exec_status(context, rule, name, status):
    req = domain.get_request(context, name)
    found = [e for d in req.get("documents", []) for e in (d.get("ruleExecutions") or [])
             if e.get("name") == R(context, rule)]
    assert found, f"no rule execution named {rule}"
    assert all(e["status"] == status for e in found), [e["status"] for e in found]


@step('the request "{name:Q}" no longer exists')
def request_gone(context, name):
    resp = call(context, "GET", f"/v1/onboardingRequests/{context.vars[name]['id']}", domain.NOTARY,
                record=False)
    assert resp.status_code == 404, f"GET answered {resp.status_code}"


@step('the request "{name:Q}" still exists')
def request_exists(context, name):
    resp = call(context, "GET", f"/v1/onboardingRequests/{context.vars[name]['id']}", domain.NOTARY,
                record=False)
    assert resp.status_code == 200, f"GET answered {resp.status_code}"


@step('no onboarding request with organisation "{org:Q}" exists')
def no_request_with_org(context, org):
    """'Nothing was stored', proven by the NOTARY's unfiltered list compared client-side."""
    org = R(context, org).strip().lower()
    for r in domain.all_requests(context):
        assert (r.get("organization") or "").strip().lower() != org, f"request {r['id']} was stored"


@step('{user:U} holds {n:d} onboarding requests in total')
def holds_n(context, user, n):
    resp = expect(call(context, "GET", "/v1/onboardingRequests", who(context, user),
                       params={"size": 100}, record=False), 200)
    assert resp.json()["page"]["totalElements"] == n, resp.json()["page"]


@step('no MIME type with value "{value:Q}" exists')
def no_mime(context, value):
    value = R(context, value).lower()
    assert not [m for m in domain.all_mime_types(context) if m["value"].lower() == value]


@step('the template list has no template for "{pt:Q}"')
def no_template_listed(context, pt):
    assert domain.find_template(context, pt) is None


@step('{user:U} creates the onboarding requests "{names:Q}"')
def create_many(context, user, names):
    for n in [x.strip() for x in names.split(",")]:
        domain.create_request(context, who(context, user), n)


@step('{user:U} creates {count:d} onboarding requests')
def create_count(context, user, count):
    for i in range(count):
        domain.create_request(context, who(context, user), f"N{i + 1}")


# ---- stubs (decision E6) ---------------------------------------------------------------

@step('the stub journal is marked')
def stub_mark(context):
    context.stub_since = time.time() - 1


@step('the Identity Provider answers status {code:d} to participant creation')
def idp_create_fails(context, code):
    stubs.stub_json(context, "POST", "/idp/participants", code, body={"error": "stub"})


@step('the Identity Provider does not answer participant creation within {seconds:d} seconds')
def idp_create_slow(context, seconds):
    stubs.stub_json(context, "POST", "/idp/participants", 201, body={"participantId": "00000000-0000-0000-0000-000000000000"},
                    delay_ms=seconds * 1000)


@step('the Identity Provider drops the connection on participant creation')
def idp_create_fault(context):
    stubs.stub_json(context, "POST", "/idp/participants", 500, fault="CONNECTION_RESET_BY_PEER")


@step('the Security Attributes Provider answers status {code:d} to attribute assignment')
def sap_assign_fails(context, code):
    stubs.stub_json(context, "PUT", "/sap/participants/", code, body={"error": "stub"}, url_is_prefix=True)


@step('the Users and Roles service reports a pending role request for {user:U}')
def pending_role(context, user):
    sub = auth.user_claims(who(context, user))["sub"]
    stubs.stub_json(context, "GET", "/usersroles/roleRequests", 200,
                    body=[{"id": "11111111-2222-3333-4444-555555555555", "userId": sub,
                           "status": "PENDING", "role": "APPLICANT"}], query={"userId": sub})


@step('the Users and Roles service answers status {code:d}')
def usersroles_fails(context, code):
    stubs.stub_json(context, "GET", "/usersroles/roleRequests", code, body={"error": "stub"})


@step('the Tier 1 authentication provider answers status {code:d} for {user:U}')
def t1auth_fails(context, code, user):
    sub = auth.user_claims(who(context, user))["sub"]
    stubs.stub_json(context, "GET", f"/t1auth/eidas/{sub}", code, body={"error": "stub"})


@step('the Tier 1 authentication provider answers an invalid document for {user:U}')
def t1auth_invalid(context, user):
    sub = auth.user_claims(who(context, user))["sub"]
    stubs.stub_json(context, "GET", f"/t1auth/eidas/{sub}", 200, body="[1, 2, 3")


@step('the Tier 1 authentication provider serves a tampered document for {user:U}')
def t1auth_tampered(context, user):
    """Takes the valid signed document the stub serves and changes one attribute value, so its
    signature no longer verifies (D69)."""
    sub = auth.user_claims(who(context, user))["sub"]
    resp = stubs.get_stub(f"/t1auth/eidas/{sub}")
    assert resp.status_code == 200, f"stub answered {resp.status_code}"
    text = resp.text
    doc = json.loads(text)

    def tamper(node):
        if isinstance(node, dict):
            for k, v in node.items():
                if k == "value" and isinstance(v, str) and v:
                    node[k] = v + "X"
                    return True
                if tamper(v):
                    return True
        elif isinstance(node, list):
            return any(tamper(x) for x in node)
        return False

    assert tamper(doc), "no string attribute value found to tamper with"
    stubs.stub_json(context, "GET", f"/t1auth/eidas/{sub}", 200, body=json.dumps(doc))


@step('the Identity Provider received {n:d} participant creation calls for "{name:Q}"')
def idp_calls(context, n, name):
    rid = context.vars[name]["id"]
    calls = [r for r in stubs.requests_to("/idp/participants", "POST", context.stub_since)
             if rid in (r.get("body") or "")]
    assert len(calls) == n, f"{len(calls)} participant creation calls for {rid}"


@step('the Identity Provider received at least {n:d} participant creation call for "{name:Q}"')
def idp_calls_min(context, n, name):
    rid = context.vars[name]["id"]
    calls = [r for r in stubs.requests_to("/idp/participants", "POST", context.stub_since)
             if rid in (r.get("body") or "")]
    assert len(calls) >= n, f"{len(calls)} participant creation calls for {rid}"


@step('the Identity Provider received a participant deletion')
def idp_deleted(context):
    calls = stubs.requests_to("/idp/participants/", "DELETE", context.stub_since)
    assert calls, "no participant deletion call"


@step('the Identity Provider received no participant deletion')
def idp_not_deleted(context):
    calls = stubs.requests_to("/idp/participants/", "DELETE", context.stub_since)
    assert not calls, f"{len(calls)} participant deletion calls"


@step('the Security Attributes Provider received the identity attributes of "{name:Q}"')
def sap_received(context, name):
    calls = stubs.requests_to("/sap/participants/", "PUT", context.stub_since)
    pid = domain.get_request(context, name).get("participantId")
    assert any(pid and pid in r.get("url", "") for r in calls), f"no attribute assignment for participant {pid}"


@step('the validation service received {n:d} calls for "{suffix:Q}"')
def validation_calls(context, n, suffix):
    calls = stubs.requests_to(f"/validation/{context.rid}/{suffix}", "POST")
    assert len(calls) == n, f"{len(calls)} calls"


@step('the validation service received a call for "{suffix:Q}" with the fields "{fields:Q}"')
def validation_payload(context, suffix, fields):
    calls = stubs.requests_to(f"/validation/{context.rid}/{suffix}", "POST")
    assert calls, "no call"
    body = json.loads(calls[-1].get("body") or "{}")
    for f in fields.split(","):
        assert f.strip() in body, f"payload lacks {f}: {list(body)}"


# ---- e-mail (D20, D71) -----------------------------------------------------------------

def _org(context, name):
    return context.vars[name]["organization"]


@step('an e-mail to the applicant of "{name:Q}" arrives whose body contains "{text:Q}"')
def mail_to_applicant(context, name, text):
    req = context.vars[name]
    to = (req.get("applicant") or {}).get("email", "").lower()
    org = _org(context, name)
    want = R(context, text)

    def ok(summary, full):
        return to in mail.addresses(full.get("To")) and want.lower() in mail.body_text(full).lower() \
            and org.lower() in mail.body_text(full).lower()

    msg = mail.wait_for(ok, f'to:"{to}"')
    assert msg, f"no e-mail to {to} about {org} containing {want!r}"
    context.mail = msg


@step('each NOTARY user receives an e-mail with subject "{subject:Q}"')
def mail_to_notaries(context, subject):
    subject = R(context, subject)
    for notary in ("notary1", "both1"):
        to = auth.user_claims(notary).get("email", "").lower()
        assert to, f"{notary} has no e-mail claim"
        msg = mail.wait_for(lambda s, f: to in mail.addresses(f.get("To")) and f.get("Subject") == subject,
                            f'subject:"{subject}"')
        assert msg, f"no e-mail '{subject}' to {notary} <{to}>"
        context.mail = msg


@step('no e-mail with subject "{subject:Q}" is sent within {seconds:d} seconds')
def no_mail(context, subject, seconds):
    subject = R(context, subject)
    time.sleep(seconds)
    assert not [m for m in mail.search(f'subject:"{subject}"') if m.get("Subject") == subject]


@step('the e-mail body contains "{text:Q}"')
def mail_body(context, text):
    assert context.mail, "no e-mail selected"
    assert R(context, text).lower() in mail.body_text(context.mail).lower(), mail.body_text(context.mail)[:500]


@step('the e-mail body does not contain "{text:Q}"')
def mail_body_not(context, text):
    assert R(context, text) not in mail.body_text(context.mail)


# ---- business log (D29, D56, D58) ------------------------------------------------------

def _events(context, op, name=None, wait=15):
    deadline = time.time() + wait
    while True:
        try:
            evs = logs.business_events(context.api_base)
        except logs.LogsUnavailable as exc:
            context.scenario.skip(f"container stdout not readable: {exc}")
            return None
        rid = context.vars[name]["id"] if name else None
        found = [e for e in evs if e.get("businessOperation") == op
                 and (rid is None or e.get("onboardingRequestId") == rid)]
        if found or time.time() > deadline:
            return found
        time.sleep(1)


@step('the business log has an event "{op:Q}" for "{name:Q}"')
def log_event(context, op, name):
    found = _events(context, op, name)
    if found is None:
        return
    assert found, f"no business event {op} for {name}"
    context.log_event = found[-1]


@step('the business log has an event "{op:Q}"')
def log_event_any(context, op):
    found = _events(context, op)
    if found is None:
        return
    assert found, f"no business event {op}"
    context.log_event = found[-1]


@step('the business log has an event "{op:Q}" for "{name:Q}" from "{from_s:Q}" to "{to_s:Q}"')
def log_transition(context, op, name, from_s, to_s):
    found = _events(context, op, name)
    if found is None:
        return
    match = [e for e in found if e.get("fromStatus") == from_s and e.get("toStatus") == to_s]
    assert match, f"no {op} {from_s}->{to_s} for {name}: {found}"
    context.log_event = match[-1]


@step('the log event field "{key:Q}" is "{value:Q}"')
def log_field(context, key, value):
    if getattr(context, "log_event", None) is None:
        return
    assert str(context.log_event.get(key)) == R(context, value), f"{key} = {context.log_event.get(key)!r}"


@step('the log event has the fields "{keys:Q}"')
def log_fields(context, keys):
    if getattr(context, "log_event", None) is None:
        return
    for k in keys.split(","):
        assert k.strip() in context.log_event, f"log event lacks {k}: {context.log_event}"


@step('the log event has no field "{key:Q}"')
def log_no_field(context, key):
    if getattr(context, "log_event", None) is None:
        return
    assert key not in context.log_event, f"log event has {key}"


@step('no log line contains "{text:Q}"')
def log_lacks(context, text):
    try:
        all_lines = logs.lines(context.api_base)
    except logs.LogsUnavailable as exc:
        context.scenario.skip(f"container stdout not readable: {exc}")
        return
    t = R(context, text)
    bad = [line for line in all_lines if t in line]
    assert not bad, f"{len(bad)} log lines contain {t!r}: {bad[0][:300]}"


@step('each of the last 50 JSON log lines has the field "{key:Q}"')
def log_lines_have(context, key):
    try:
        js = logs.json_lines(context.api_base)
    except logs.LogsUnavailable as exc:
        context.scenario.skip(f"container stdout not readable: {exc}")
        return
    assert js, "no JSON log lines"
    missing = [j for j in js[-50:] if key not in j]
    assert not missing, f"{len(missing)} lines lack {key}: {missing[0]}"


# ---- waiting ---------------------------------------------------------------------------

@step('{seconds:d} seconds pass')
def wait(context, seconds):
    time.sleep(seconds)


@step('the expiry job has had time to run for a timeframe of {n:d} {unit:w}')
def wait_expiry(context, n, unit):
    hours = n * {"HOUR": 1, "DAY": 24, "YEAR": 8760}[unit.upper().rstrip("S")]
    time.sleep(hours * config.EXPIRY_HOUR_SECONDS + 2 * config.JOB_INTERVAL_SECONDS + 1)
