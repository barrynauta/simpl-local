"""Steps of the request lifecycle features (requests_*.feature). Step texts carry the words
'request', 'applicant' or 'notary' so they cannot collide with other areas."""
import json
import time

from behave import step

import _types  # noqa: F401
from obtest import domain, stubs
from obtest.http import call, expect
from obtest.resolve import get_path
from obtest.stepsupport import R, who

# Properties of the published OnboardingRequest schema (decided copy): the response may not
# carry anything else, in particular no 'decided by' field (D35) and no password (D6, D14).
REQUEST_FIELDS = {"id", "participantId", "status", "applicant", "participantType", "onboardingTemplate",
                  "organization", "contactEmail", "documents", "comments", "identityAttributes",
                  "rejectionCause", "expirationTimeframe", "expirationTimeframeTimeUnit",
                  "creationTimestamp", "updateTimestamp", "lastStatusUpdateTimestamp", "credentialId"}
APPLICANT_FIELDS = {"username", "firstName", "lastName", "email"}


@step('{user:U} submits "{name:Q}" and the notary requests a revision {n:d} times')
def submit_revision_loop(context, user, name, n):
    rid = context.vars[name]["id"]
    for i in range(n):
        expect(domain.submit(context, who(context, user), name), 200)
        req = domain.wait_not_evaluating(context, rid)
        assert req["status"]["value"] == "IN_REVIEW", f"round {i + 1}: {req['status']}"
        expect(call(context, "POST", f"/v1/onboardingRequests/{rid}/requestRevision", domain.NOTARY,
                    record=False), 200)


@step('the expiration timeframe of template "{tmpl:Q}" is changed to {n:d} "{unit:Q}" after the requests exist')
def change_template_timeframe(context, tmpl, n, unit):
    t = domain.refresh_template(context, tmpl)
    body = {
        "participantType": {"id": t["participantType"]["id"]},
        "description": t.get("description") or "updated by test",
        "documentTemplates": [
            {k: v for k, v in {
                "id": d["id"], "name": d["name"], "description": d.get("description") or d["name"],
                "mandatory": d["mandatory"], "mimeType": {"id": d["mimeType"]["id"]},
                "type": d.get("type") or "UPLOAD"}.items()}
            for d in t.get("documentTemplates", [])],
        "identityAttributes": [{"code": a["code"]} for a in t.get("identityAttributes", [])],
        "expirationTimeframe": n,
        "expirationTimeframeTimeUnit": unit,
    }
    if t.get("applicationInstructions"):
        body["applicationInstructions"] = t["applicationInstructions"]
    expect(call(context, "PUT", f"/v1/onboardingProcedureTemplates/{t['id']}", domain.MANAGER, body=body,
                record=False), 200)


@step('the Identity Provider participant creation for request "{name:Q}" carried the request id as Idempotency-Key')
def idp_idempotency(context, name):
    rid = context.vars[name]["id"]
    calls = [r for r in stubs.requests_to("/idp/participants", "POST", context.stub_since)
             if rid in (r.get("body") or "")]
    assert calls, f"no participant creation call for request {rid}"
    for c in calls:
        headers = {k.lower(): v for k, v in (c.get("headers") or {}).items()}
        value = headers.get("idempotency-key")
        if isinstance(value, list):
            value = value[0]
        assert value == rid, f"Idempotency-Key = {value!r}, expected {rid}"


@step('the onboarding request in the response has only published request fields')
def only_published_fields(context):
    body = context.json
    extra = set(body) - REQUEST_FIELDS
    assert not extra, f"unpublished request fields: {sorted(extra)}"
    extra = set(body.get("applicant") or {}) - APPLICANT_FIELDS
    assert not extra, f"unpublished applicant fields: {sorted(extra)}"


@step('the request "{name:Q}" field "{path:Q}" differs from "{value:Q}"')
def request_field_differs(context, name, path, value):
    req = domain.get_request(context, name)
    actual = get_path(req, R(context, path))
    assert str(actual) != R(context, value), f"{path} is still {actual!r}"


@step('the request "{name:Q}" disappears within {seconds:d} seconds')
def request_disappears(context, name, seconds):
    rid = context.vars[name]["id"]
    deadline = time.time() + seconds
    while time.time() < deadline:
        resp = call(context, "GET", f"/v1/onboardingRequests/{rid}", domain.NOTARY, record=False)
        if resp.status_code == 404:
            return
        time.sleep(2)
    raise AssertionError(f"request {name} still exists after {seconds} s")


@step('the applicant fields of request "{name:Q}" match the token of {user:U}')
def applicant_matches_token(context, name, user):
    from obtest import auth
    claims = auth.user_claims(who(context, user))
    app = domain.get_request(context, name)["applicant"]
    expected = {"username": claims.get("preferred_username"), "firstName": claims.get("given_name"),
                "lastName": claims.get("family_name"), "email": claims.get("email")}
    for key, val in expected.items():
        if val is not None:
            assert app.get(key) == val, f"applicant.{key} = {app.get(key)!r}, token says {val!r}"
    assert "password" not in app, "applicant carries a password"


@step('the applicant request list of {user:U} filtered by organisation "{org:Q}" has {n:d} requests')
def applicant_list_count(context, user, org, n):
    resp = expect(call(context, "GET", "/v1/onboardingRequests", who(context, user),
                       params={"organization": R(context, org), "size": 100}, record=False), 200)
    total = resp.json()["page"]["totalElements"]
    assert total == n, f"{total} requests match {org!r}: {json.dumps(resp.json())[:400]}"


@step('the request "{name:Q}" has no value in the field "{path:Q}"')
def request_field_empty(context, name, path):
    req = domain.get_request(context, name)
    try:
        val = get_path(req, R(context, path))
    except (KeyError, IndexError):
        return
    assert val in (None, ""), f"{path} = {val!r}"


@step('WireMock mappings added by this scenario are removed for the notary retry')
def remove_scenario_mappings(context):
    for mid in context.cleanup_mappings:
        stubs.remove_mapping(mid)
    context.cleanup_mappings = []


@step('a list of {n:d} identity attributes is saved as "{name:Q}" for the notary request')
def many_identity_attributes(context, n, name):
    codes = domain.identity_attribute_codes(context)
    context.vars[name] = [{"code": codes[i % len(codes)]} for i in range(n)]


@step('the Identity Provider creates the participant "{pid:Q}" for the notary request')
def idp_creates_known_participant(context, pid):
    """Participant creation answers a known id, so a later deletion can be matched (review SR-38)."""
    stubs.stub_json(context, "POST", "/idp/participants", 201, body={"participantId": R(context, pid)})


@step('the Identity Provider received the deletion of participant "{pid:Q}" for the notary request')
def idp_deleted_known_participant(context, pid):
    want = R(context, pid)
    calls = stubs.requests_to(f"/idp/participants/{want}", "DELETE", context.stub_since)
    assert calls, f"no DELETE /idp/participants/{want}"


@step('I save the upper-case local part of the applicant e-mail of {user:U} as "{name:Q}"')
def save_upper_local_part(context, user, name):
    from obtest import auth
    email = auth.user_claims(who(context, user)).get("email") or ""
    assert "@" in email, f"{user} has no e-mail claim"
    context.vars[name] = email.split("@")[0].upper()
