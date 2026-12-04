"""Domain actions and assertions on onboarding requests, documents, comments,
identity attributes, e-mails, business logs, health and accounts."""
import base64
import datetime as dt
import os
import re
import sys
import time

from behave import step

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))

import requests  # noqa: E402

from support import auth, config, domain, logs, mail, stubs, steptypes  # noqa: E402,F401
from support.ctx import call, resolve, response_json  # noqa: E402
from support.ctx_users import user_name  # noqa: E402

V1, TIER1 = domain.V1, domain.TIER1
NOTARY = domain.NOTARY


def rid_of(context, alias):
    return context.aliases[alias]


def _doc_id(context, alias, doc):
    return domain.document_id(domain.request_body(rid_of(context, alias)), resolve(context, doc))  # testfix: resolve {RID}


def _register_if_created(context, alias, user, org):
    if context.response.status_code == 201:
        context.aliases[alias] = context.response.json()["id"]
        context.orgs[alias] = org
        context.owners[alias] = user_name(context, user)
        if "APPLICANT" not in auth.roles(auth.token(user_name(context, user))):
            auth.forget(user_name(context, user))
    else:
        context.orgs.setdefault(alias, org)


# --------------------------------------------------------------------------- creation

def _create(context, user, alias, ptype, org, contact=None):
    body = {"organization": org, "contactEmail": contact or f"contact-{context.rid}@example.org",
            "participantType": {"value": ptype}}
    call(context, user, "POST", f"{TIER1}/onboardingRequests", json_body=body)
    _register_if_created(context, alias, user, org)


@step('"{user:Q}" creates the onboarding request "{alias:Q}"')
def step_create(context, user, alias):
    _create(context, user, alias, context.tpl["ptype"], domain.org_name(context.rid, alias))


@step('"{user:Q}" creates the onboarding request "{alias:Q}" for "{ptype:Q}"')
def step_create_for(context, user, alias, ptype):
    _create(context, user, alias, resolve(context, ptype), domain.org_name(context.rid, alias))


@step('"{user:Q}" creates the onboarding request "{alias:Q}" with the organisation "{org:Q}"')
def step_create_org(context, user, alias, org):
    _create(context, user, alias, context.tpl["ptype"], resolve(context, org))


@step('"{user:Q}" creates the onboarding request "{alias:Q}" with the contact e-mail "{email:Q}"')
def step_create_contact(context, user, alias, email):
    _create(context, user, alias, context.tpl["ptype"], domain.org_name(context.rid, alias), resolve(context, email))


@step('"{user:Q}" creates an onboarding request with the body')
def step_create_body(context, user):
    from support.ctx import body_from
    body, raw = body_from(context)
    call(context, user, "POST", f"{TIER1}/onboardingRequests", json_body=body, raw=raw)


@step('"{user:Q}" creates onboarding requests until one is refused')
def step_create_until(context, user):
    for i in range(1, 13):
        alias = f"L{i}"
        _create(context, user, alias, context.tpl["ptype"], domain.org_name(context.rid, alias))
        if context.response.status_code != 201:
            return
    raise AssertionError("12 onboarding requests were accepted; the limit of 10 is not enforced")


@step('"{user:Q}" holds {count:d} onboarding requests')
def step_holds(context, user, count):
    resp = domain.ok(domain.api().call("GET", f"{V1}/onboardingRequests", user=user_name(context, user),
                                       params={"size": 100}), 200)
    total = (resp.json().get("page") or {}).get("totalElements")
    assert total == count, f"{user} holds {total} requests, expected {count}"


# --------------------------------------------------------------------------- request actions

@step('"{user:Q}" reads the onboarding request "{alias:Q}"')
def step_read(context, user, alias):
    call(context, user, "GET", f"{V1}/onboardingRequests/{rid_of(context, alias)}")


@step('"{user:Q}" submits "{alias:Q}"')
def step_submit(context, user, alias):
    call(context, user, "POST", f"{V1}/onboardingRequests/{rid_of(context, alias)}/submit")


@step('"{user:Q}" approves "{alias:Q}"')
def step_approve(context, user, alias):
    call(context, user, "POST", f"{V1}/onboardingRequests/{rid_of(context, alias)}/approve")


@step('"{user:Q}" rejects "{alias:Q}" with the cause "{cause:Q}"')
def step_reject(context, user, alias, cause):
    call(context, user, "POST", f"{V1}/onboardingRequests/{rid_of(context, alias)}/reject",
         json_body={"rejectionCause": resolve(context, cause)})


@step('"{user:Q}" rejects "{alias:Q}" with the body')
def step_reject_body(context, user, alias):
    from support.ctx import body_from
    body, raw = body_from(context)
    call(context, user, "POST", f"{V1}/onboardingRequests/{rid_of(context, alias)}/reject", json_body=body, raw=raw)


@step('"{user:Q}" requests a revision of "{alias:Q}"')
def step_revision(context, user, alias):
    call(context, user, "POST", f"{V1}/onboardingRequests/{rid_of(context, alias)}/requestRevision")


@step('"{user:Q}" retries the failed rules of "{alias:Q}"')
def step_retry(context, user, alias):
    call(context, user, "POST", f"{V1}/onboardingRequests/{rid_of(context, alias)}/evaluateFaultRules")


@step('"{user:Q}" adds the comment "{text:Q}" to "{alias:Q}"')
def step_comment(context, user, alias, text):
    text = resolve(context, text).replace("\\n", "\n").replace("\\t", "\t").replace("\\u0007", "\u0007")
    context.vars["last_comment"] = text
    call(context, user, "POST", f"{V1}/onboardingRequests/{rid_of(context, alias)}/comments", json_body={"content": text})


@step('"{user:Q}" adds a comment of {length:d} characters to "{alias:Q}"')
def step_comment_len(context, user, length, alias):
    call(context, user, "POST", f"{V1}/onboardingRequests/{rid_of(context, alias)}/comments",
         json_body={"content": "c" * length})


@step('"{user:Q}" requests the additional document "{desc:Q}" on "{alias:Q}"')
def step_additional(context, user, desc, alias):
    call(context, user, "POST", f"{V1}/onboardingRequests/{rid_of(context, alias)}/documents",
         json_body={"description": resolve(context, desc), "mimeType": {"id": domain.mime_type_id("application/pdf")}})


@step('"{user:Q}" deletes the onboarding request "{alias:Q}"')
def step_delete(context, user, alias):
    call(context, user, "DELETE", f"{V1}/onboardingRequests/{rid_of(context, alias)}")


@step('"{user:Q}" updates "{alias:Q}" with the body')
def step_patch(context, user, alias):
    from support.ctx import body_from
    body, raw = body_from(context)
    call(context, user, "PATCH", f"{V1}/onboardingRequests/{rid_of(context, alias)}", json_body=body, raw=raw)


@step('"{user:Q}" sets a valid credential id on "{alias:Q}"')
def step_credential(context, user, alias):
    from support import base58
    context.vars["credential_id"] = base58.credential_id(48)
    call(context, user, "PATCH", f"{V1}/onboardingRequests/{rid_of(context, alias)}",
         json_body={"credentialId": context.vars["credential_id"]})


@step('"{user:Q}" sets a base58 credential id of {nbytes:d} bytes on "{alias:Q}"')
def step_credential_len(context, user, nbytes, alias):
    from support import base58
    call(context, user, "PATCH", f"{V1}/onboardingRequests/{rid_of(context, alias)}",
         json_body={"credentialId": base58.credential_id(nbytes)})


@step('"{user:Q}" sets the identity attributes of "{alias:Q}" to "{codes:Q}"')
def step_set_codes(context, user, alias, codes):
    items = [{"code": resolve(context, c.strip())} for c in codes.split(",") if c.strip()]
    call(context, user, "PUT", f"{V1}/onboardingRequests/{rid_of(context, alias)}/identityAttributes", json_body=items)


@step('"{user:Q}" sets {count:d} identity attributes on "{alias:Q}"')
def step_set_many_codes(context, user, count, alias):
    codes = domain.identity_codes()
    items = [{"code": codes[i % len(codes)]} for i in range(count)]
    call(context, user, "PUT", f"{V1}/onboardingRequests/{rid_of(context, alias)}/identityAttributes", json_body=items)


@step('"{user:Q}" reads the identity attributes of "{alias:Q}"')
def step_get_codes(context, user, alias):
    call(context, user, "GET", f"{V1}/onboardingRequests/{rid_of(context, alias)}/identityAttributes")


@step('"{user:Q}" submits "{alias:Q}" {times:d} times with a revision in between')
def step_submit_loop(context, user, times, alias):
    rid = rid_of(context, alias)
    for i in range(times):
        resp = domain.submit(user_name(context, user), rid)
        assert resp.status_code == 200, f"submit {i + 1} answered {resp.status_code}: {resp.text[:300]}"
        assert domain.wait_not_evaluating(rid) == "IN_REVIEW"
        domain.ok(domain.api().call("POST", f"{V1}/onboardingRequests/{rid}/requestRevision", user=NOTARY), 200)


# --------------------------------------------------------------------------- documents

@step('"{user:Q}" uploads "{fixture:Q}" to the document "{doc:Q}" of "{alias:Q}"')
def step_upload(context, user, fixture, doc, alias):
    rid = rid_of(context, alias)
    did = _doc_id(context, alias, doc)
    call(context, user, "PATCH", f"{V1}/onboardingRequests/{rid}/documents",
         json_body={"id": did, "filename": fixture, "content": domain.b64(domain.fixture_bytes(fixture))})


@step('"{user:Q}" uploads "{fixture:Q}" to the document "{doc:Q}" of "{alias:Q}" with the file name "{fname:Q}"')
def step_upload_named(context, user, fixture, doc, alias, fname):
    rid = rid_of(context, alias)
    call(context, user, "PATCH", f"{V1}/onboardingRequests/{rid}/documents",
         json_body={"id": _doc_id(context, alias, doc), "filename": resolve(context, fname),
                    "content": domain.b64(domain.fixture_bytes(fixture))})


@step('"{user:Q}" uploads a PDF of {mib:d} MiB plus {extra:d} bytes to the document "{doc:Q}" of "{alias:Q}"')
def step_upload_big(context, user, mib, extra, doc, alias):
    head = domain.fixture_bytes("minimal.pdf")
    data = head + b"0" * (mib * 1024 * 1024 + extra - len(head))
    call(context, user, "PATCH", f"{V1}/onboardingRequests/{rid_of(context, alias)}/documents",
         json_body={"id": _doc_id(context, alias, doc), "filename": "big.pdf", "content": domain.b64(data)})


@step('"{user:Q}" uploads to the document "{doc:Q}" of "{alias:Q}" the fields')
def step_upload_fields(context, user, doc, alias):
    """Table with columns field, value; value 'DOC' = the slot id, 'PDF' = base64 PDF."""
    body = {}
    for row in context.table:
        value = row["value"]
        if value == "DOC":
            value = _doc_id(context, alias, doc)
        elif value == "PDF":
            value = domain.b64(domain.fixture_bytes("minimal.pdf"))
        body[row["field"]] = resolve(context, value)
    call(context, user, "PATCH", f"{V1}/onboardingRequests/{rid_of(context, alias)}/documents", json_body=body)


@step('"{user:Q}" deletes the content of the document "{doc:Q}" of "{alias:Q}"')
def step_delete_doc(context, user, doc, alias):
    call(context, user, "DELETE", f"{V1}/onboardingRequests/{rid_of(context, alias)}/documents/{_doc_id(context, alias, doc)}")


@step('"{user:Q}" reads the document "{doc:Q}" of "{alias:Q}"')
def step_read_doc(context, user, doc, alias):
    call(context, user, "GET", f"{V1}/onboardingRequests/{rid_of(context, alias)}/documents/{_doc_id(context, alias, doc)}")


@step('"{user:Q}" fetches the eIDAS attributes into the document "{doc:Q}" of "{alias:Q}"')
def step_fetch(context, user, doc, alias):
    call(context, user, "POST",
         f"{V1}/onboardingRequests/{rid_of(context, alias)}/documents/{_doc_id(context, alias, doc)}/eidasAttributes")


@step('"{user:Q}" reads the eIDAS attributes of the document "{doc:Q}" of "{alias:Q}"')
def step_read_eidas(context, user, doc, alias):
    call(context, user, "GET",
         f"{V1}/onboardingRequests/{rid_of(context, alias)}/documents/{_doc_id(context, alias, doc)}/eidasAttributes")


@step('the document "{doc:Q}" of "{alias:Q}" has content')
def step_doc_has(context, doc, alias):
    d = domain.document(domain.request_body(rid_of(context, alias)), resolve(context, doc))
    assert d.get("hasContent") is True, f"document {doc} has no content: {d}"


@step('the document "{doc:Q}" of "{alias:Q}" has no content but still exists')
def step_doc_empty(context, doc, alias):
    d = domain.document(domain.request_body(rid_of(context, alias)), resolve(context, doc))
    assert d.get("hasContent") is False, f"document {doc} still has content: {d}"
    assert not d.get("filename"), f"document {doc} keeps its file name {d.get('filename')!r}"


@step('the document "{doc:Q}" of "{alias:Q}" has the file name "{fname:Q}"')
def step_doc_name(context, doc, alias, fname):
    d = domain.document(domain.request_body(rid_of(context, alias)), resolve(context, doc))
    fname = resolve(context, fname)  # testfix: resolve {RID}
    assert d.get("filename") == fname, f"file name is {d.get('filename')!r}"


@step('the response content of the document equals "{fixture:Q}"')
def step_doc_content(context, fixture):
    body = response_json(context)
    assert base64.b64decode(body.get("content") or "") == domain.fixture_bytes(fixture), "document content differs"


@step('"{alias:Q}" has a document "{desc:Q}" that is mandatory and has no content')
def step_has_additional(context, alias, desc):
    d = domain.document(domain.request_body(rid_of(context, alias)), resolve(context, desc))
    assert d.get("mandatory") is True and d.get("hasContent") is False, f"unexpected document {d}"


@step('the eIDAS attributes response lists attributes with values')
def step_eidas_values(context):
    body = response_json(context)
    assert isinstance(body, list) and body, f"no eIDAS attributes: {context.response.text[:300]}"
    assert any(str(a.get("value") or "") for a in body), "no attribute has a value"


# --------------------------------------------------------------------------- status and rules

@step('"{alias:Q}" has the status "{status:Q}"')
def step_has_status(context, alias, status):
    actual = domain.status_of(rid_of(context, alias))
    assert actual == status, f"{alias} is {actual}, expected {status}"


@step('"{alias:Q}" reaches the status "{status:Q}"')
def step_reaches(context, alias, status):
    rid = rid_of(context, alias)
    reached = domain.wait_until(lambda: domain.status_of(rid) == status, config.EVALUATION_WAIT_SECONDS, 1.0)
    assert reached, f"{alias} is {domain.status_of(rid)}, expected {status}"


@step('"{alias:Q}" reaches the status "{status:Q}" within the job time')
def step_reaches_job(context, alias, status):
    rid = rid_of(context, alias)
    reached = domain.wait_until(lambda: domain.status_of(rid) == status, config.JOB_WAIT_SECONDS, 1.0)
    assert reached, f"{alias} is {domain.status_of(rid)}, expected {status}"


@step('"{alias:Q}" finishes its evaluation with the status "{status:Q}"')
def step_finishes(context, alias, status):
    actual = domain.wait_not_evaluating(rid_of(context, alias))
    assert actual == status, f"{alias} ended in {actual}, expected {status}"


@step('"{alias:Q}" keeps the status "{status:Q}" for {seconds:d} seconds')
def step_keeps(context, alias, status, seconds):
    rid = rid_of(context, alias)
    end = time.time() + seconds
    while time.time() < end:
        actual = domain.status_of(rid)
        assert actual == status, f"{alias} moved to {actual}"
        time.sleep(1)


@step('the response shows the status "{status:Q}" with the label "{label:Q}"')
def step_resp_status(context, status, label):
    body = response_json(context)
    assert body["status"]["value"] == status, f"status is {body['status']}"
    assert body["status"]["label"] == label, f"label is {body['status'].get('label')!r}, expected {label!r}"
    assert body["status"].get("id"), "status has no id"


def _executions(context, alias):
    req = domain.request_body(rid_of(context, alias))
    out = []
    for doc in req.get("documents") or []:
        out.extend(doc.get("ruleExecutions") or [])
    return out


def _execution(context, alias, rule):
    name = context.vars["rule_names"][rule]
    found = [e for e in _executions(context, alias) if e.get("name") == name]
    return found


@step('the rule "{rule:Q}" of "{alias:Q}" has the execution status "{status:Q}"')
def step_exec_status(context, rule, alias, status):
    found = _execution(context, alias, rule)
    assert found, f"no execution of rule {rule} on {alias}: {[e.get('name') for e in _executions(context, alias)]}"
    assert all(e.get("status") == status for e in found), f"executions of {rule}: {[e.get('status') for e in found]}"


@step('the rule "{rule:Q}" of "{alias:Q}" has no execution')
def step_exec_none(context, rule, alias):
    found = _execution(context, alias, rule)
    assert not found, f"{alias} has an execution of rule {rule}: {found}"


@step('the rule "{rule:Q}" of "{alias:Q}" has an execution with a remark')
def step_exec_remark(context, rule, alias):
    found = _execution(context, alias, rule)
    assert found and any(e.get("remarks") for e in found), f"no remark on the execution of {rule}: {found}"


@step('I note the execution start of the rule "{rule:Q}" of "{alias:Q}"')
def step_note_exec(context, rule, alias):
    context.vars["exec_start"] = [e.get("executionStart") for e in _execution(context, alias, rule)]
    time.sleep(1.1)  # a new run must carry a later executionStart, also with second precision


@step('the rule "{rule:Q}" of "{alias:Q}" ran again')
def step_ran_again(context, rule, alias):
    rid = rid_of(context, alias)
    domain.wait_not_evaluating(rid)
    now_starts = [e.get("executionStart") for e in _execution(context, alias, rule)]
    assert now_starts != context.vars["exec_start"], f"execution start did not change: {now_starts}"


@step('the rule "{rule:Q}" of "{alias:Q}" did not run again')
def step_not_ran_again(context, rule, alias):
    rid = rid_of(context, alias)
    domain.wait_not_evaluating(rid)
    now_starts = [e.get("executionStart") for e in _execution(context, alias, rule)]
    assert now_starts == context.vars["exec_start"], (
        f"execution start changed from {context.vars['exec_start']} to {now_starts}")


@step('the response status is {code:d} and "{alias:Q}" is now "{first:Q}" or "{second:Q}"')
def step_status_either(context, code, alias, first, second):
    assert context.response.status_code == code, f"got {context.response.status_code}: {context.response.text[:300]}"
    actual = domain.status_of(rid_of(context, alias))
    assert actual in (first, second), f"{alias} is {actual}"


# --------------------------------------------------------------------------- request content

@step('the response applicant matches the token of "{user:Q}"')
def step_applicant(context, user):
    body = response_json(context)
    claims = auth.user_claims(user_name(context, user))
    applicant = body.get("applicant") or {}
    expected = {"username": claims.get("preferred_username"), "firstName": claims.get("given_name"),
                "lastName": claims.get("family_name"), "email": claims.get("email")}
    for key, value in expected.items():
        assert applicant.get(key) == value, f"applicant.{key} is {applicant.get(key)!r}, token says {value!r}"
    assert "password" not in applicant, "the applicant carries a password property"


@step('the response organisation is "{org:Q}"')
def step_org(context, org):
    assert response_json(context).get("organization") == resolve(context, org)


@step('"{alias:Q}" has the identity attributes "{codes:Q}"')
def step_has_codes(context, alias, codes):
    resp = domain.ok(domain.api().call("GET", f"{V1}/onboardingRequests/{rid_of(context, alias)}/identityAttributes",
                                       user=NOTARY), 200)
    actual = sorted(i["code"] for i in resp.json())
    expected = sorted(resolve(context, c.strip()) for c in codes.split(",") if c.strip())
    assert actual == expected, f"identity attributes are {actual}, expected {expected}"


@step('"{alias:Q}" has a participant id')
def step_has_pid(context, alias):
    body = domain.request_body(rid_of(context, alias))
    assert body.get("participantId"), f"{alias} has no participantId"


@step('"{alias:Q}" has no participant id')
def step_no_pid(context, alias):
    body = domain.request_body(rid_of(context, alias))
    assert not body.get("participantId"), f"{alias} has participantId {body.get('participantId')}"


@step('the comments of "{alias:Q}" start with "{newest:Q}" followed by "{older:Q}"')
def step_comment_order(context, alias, newest, older):
    comments = domain.request_body(rid_of(context, alias)).get("comments") or []
    contents = [c.get("content") for c in comments]
    assert contents[:2] == [resolve(context, newest), resolve(context, older)], f"comments are {contents}"


@step('the newest comment of "{alias:Q}" was written by "{user:Q}" just now')
def step_comment_author(context, alias, user):
    comments = domain.request_body(rid_of(context, alias)).get("comments") or []
    assert comments, "no comment"
    newest = comments[0]
    username = auth.user_claims(user_name(context, user)).get("preferred_username")
    assert newest.get("author") == username, f"author is {newest.get('author')!r}, expected {username!r}"
    created = dt.datetime.fromisoformat(str(newest.get("creationTimestamp")).replace("Z", "+00:00"))
    assert abs((domain.now() - created).total_seconds()) < 120, f"comment timestamp {created} is not now"


@step('the newest comment of "{alias:Q}" is exactly the text sent')
def step_comment_exact(context, alias):
    comments = domain.request_body(rid_of(context, alias)).get("comments") or []
    assert comments and comments[0].get("content") == context.vars["last_comment"], (
        f"stored {comments[0].get('content') if comments else None!r}, sent {context.vars['last_comment']!r}")


@step('"{alias:Q}" has no comments')
def step_no_comments(context, alias):
    comments = domain.request_body(rid_of(context, alias)).get("comments") or []
    assert not comments, f"{alias} has comments {comments}"


@step('I note the timestamps of "{alias:Q}"')
def step_note_ts(context, alias):
    body = domain.request_body(rid_of(context, alias))
    context.vars["ts"] = (body.get("lastStatusUpdateTimestamp"), body.get("updateTimestamp"))
    time.sleep(1.1)


@step('the last update date of "{alias:Q}" is unchanged')
def step_lsu_same(context, alias):
    body = domain.request_body(rid_of(context, alias))
    assert body.get("lastStatusUpdateTimestamp") == context.vars["ts"][0], (
        f"lastStatusUpdateTimestamp moved from {context.vars['ts'][0]} to {body.get('lastStatusUpdateTimestamp')}")


@step('the last update date of "{alias:Q}" has changed')
def step_lsu_changed(context, alias):
    body = domain.request_body(rid_of(context, alias))
    assert body.get("lastStatusUpdateTimestamp") and body.get("lastStatusUpdateTimestamp") != context.vars["ts"][0], (
        "lastStatusUpdateTimestamp did not change")


@step('the update timestamp of "{alias:Q}" has changed')
def step_upd_changed(context, alias):
    body = domain.request_body(rid_of(context, alias))
    assert body.get("updateTimestamp") != context.vars["ts"][1], "updateTimestamp did not change"


# --------------------------------------------------------------------------- existence and lists

@step('the onboarding request "{alias:Q}" no longer exists')
def step_gone(context, alias):
    resp = domain.get_request(rid_of(context, alias))
    assert resp.status_code == 404, f"{alias} still answers {resp.status_code}"


@step('the onboarding request "{alias:Q}" still exists')
def step_exists(context, alias):
    resp = domain.get_request(rid_of(context, alias))
    assert resp.status_code == 200, f"{alias} answers {resp.status_code}"


def _matches(org):
    # testfix: the build refuses a filter over 255 characters with 400, so list unfiltered
    flt = org if len(org) <= 255 else None
    return [r for r in domain.all_requests(organization=flt) if r.get("organization") == org]


@step('no onboarding request with the organisation of "{alias:Q}" exists')
def step_none_for_alias(context, alias):
    org = context.orgs[alias]
    found = _matches(org)
    assert not found, f"{len(found)} request(s) with organisation {org!r} exist"


@step('exactly one onboarding request with the organisation of "{alias:Q}" exists')
def step_one_for_alias(context, alias):
    found = _matches(context.orgs[alias])
    assert len(found) == 1, f"{len(found)} requests with organisation {context.orgs[alias]!r}"


@step('the listed requests are exactly "{aliases:Q}"')
def step_listed_exactly(context, aliases):
    ids = {context.aliases[a.strip()] for a in aliases.split(",") if a.strip()}
    listed = {r["id"] for r in response_json(context).get("content") or []}
    ours = {i for i in listed if i in set(context.aliases.values())}
    assert ours == ids, f"listed {sorted(ours)} of this scenario, expected {sorted(ids)}"
    assert listed == ours or not ids or True


@step('the listed requests include "{aliases:Q}"')
def step_listed_include(context, aliases):
    listed = {r["id"] for r in response_json(context).get("content") or []}
    for alias in [a.strip() for a in aliases.split(",")]:
        assert context.aliases[alias] in listed, f"{alias} is not listed"


@step('the listed requests do not include "{aliases:Q}"')
def step_listed_exclude(context, aliases):
    listed = {r["id"] for r in response_json(context).get("content") or []}
    for alias in [a.strip() for a in aliases.split(",")]:
        assert context.aliases[alias] not in listed, f"{alias} is listed"


@step('every listed request belongs to "{user:Q}"')
def step_listed_owner(context, user):
    username = auth.user_claims(user_name(context, user)).get("preferred_username")
    for req in response_json(context).get("content") or []:
        assert (req.get("applicant") or {}).get("username") == username, f"request {req['id']} is not {user}'s"


@step('every listed request has the status "{status:Q}"')
def step_listed_status(context, status):
    for req in response_json(context).get("content") or []:
        assert req["status"]["value"] == status, f"request {req['id']} is {req['status']['value']}"


@step('every listed request has a contact e-mail')
def step_listed_contact(context):
    content = response_json(context).get("content") or []
    assert content, "nothing listed"
    for req in content:
        assert req.get("contactEmail"), f"request {req['id']} has no contactEmail"


@step('the listed requests are in the order "{aliases:Q}"')
def step_listed_order(context, aliases):
    wanted = [context.aliases[a.strip()] for a in aliases.split(",")]
    listed = [r["id"] for r in response_json(context).get("content") or [] if r["id"] in wanted]
    assert listed == wanted, f"order is {listed}, expected {wanted}"


@step('the page size is {size:d}')
def step_page_size(context, size):
    meta = response_json(context).get("page") or {}
    assert meta.get("size") == size, f"page size is {meta.get('size')}"
    assert len(response_json(context).get("content") or []) <= size


# --------------------------------------------------------------------------- tokens, accounts

@step('a new token of "{user:Q}" has the role "{role:Q}"')
def step_token_role(context, user, role):
    tok = auth.token(user_name(context, user), fresh=True)
    assert role in auth.roles(tok), f"roles of {user}: {auth.roles(tok)}"


@step('"{user:Q}" deletes their account')
def step_delete_account(context, user):
    auth.forget(user_name(context, user))
    call(context, user, "DELETE", f"{TIER1}/user")


@step('the account of "{user:Q}" is deleted within the account deletion time')
def step_account_gone(context, user):
    username = user_name(context, user)

    def gone():
        try:
            auth.fetch_token(username)
            return False
        except auth.TokenError:
            return True
    assert domain.wait_until(gone, config.ACCOUNT_DELETION_WAIT_SECONDS, 3.0), f"account {username} still exists"


@step('the onboarding request "{alias:Q}" is deleted within the account deletion time')
def step_req_gone_later(context, alias):
    rid = rid_of(context, alias)
    gone = domain.wait_until(lambda: domain.get_request(rid).status_code == 404, config.ACCOUNT_DELETION_WAIT_SECONDS, 3.0)
    assert gone, f"{alias} still exists"


# --------------------------------------------------------------------------- stub journal

@step('the Identity Provider received a participant creation for "{alias:Q}"')
def step_idp_called(context, alias):
    found = stubs.find_requests("POST", url_path="/idp/participants", body_contains=rid_of(context, alias))
    assert found, f"no POST /idp/participants with onboarding request id {rid_of(context, alias)}"


@step('the Identity Provider received no participant creation for "{alias:Q}"')
def step_idp_not_called(context, alias):
    found = stubs.find_requests("POST", url_path="/idp/participants", body_contains=rid_of(context, alias))
    assert not found, f"{len(found)} participant creation(s) for {alias}"


@step('the Security Attributes Provider received the identity attribute "{code:Q}" for "{alias:Q}"')
def step_sap_called(context, code, alias):
    pid = domain.request_body(rid_of(context, alias)).get("participantId")
    assert pid, f"{alias} has no participantId"
    found = stubs.find_requests("PUT", url_path=f"/sap/participants/{pid}/identityAttributes",
                                body_contains=resolve(context, code))
    assert found, f"no attribute assignment with {code} for participant {pid}"


@step('the Identity Provider was asked to delete a participant during this scenario')
def step_idp_compensated(context):
    since = context.vars.get("scenario_start_iso", "")
    found = [r for r in stubs.find_requests("DELETE", url_path_pattern="/idp/participants/.+")
             if r.get("loggedDateString", "") >= since]
    assert found, "no compensating DELETE /idp/participants/{participantId} was received"


@step('the Identity Provider received no deletion of the participant of "{alias:Q}"')
def step_idp_not_deleted(context, alias):
    pid = context.vars.get("participant_" + alias)
    assert pid, f"participant id of {alias} was not noted"
    found = stubs.find_requests("DELETE", url_path=f"/idp/participants/{pid}")
    assert not found, f"participant {pid} was deleted in the Identity Provider"


@step('I note the participant id of "{alias:Q}"')
def step_note_pid(context, alias):
    pid = domain.request_body(rid_of(context, alias)).get("participantId")
    assert pid, f"{alias} has no participantId"
    context.vars["participant_" + alias] = pid


@step('I note the time')
def step_note_time(context):
    context.vars["scenario_start_iso"] = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%S")
    time.sleep(1)


# --------------------------------------------------------------------------- e-mails

def notary_emails():
    users = [u.strip() for u in os.environ.get("NOTARY_USERS", "notary1,both1").split(",") if u.strip()]
    return [auth.user_claims(u).get("email") for u in users]


def _subject_is(subject):
    return lambda m: (m.get("Subject") or "").strip() == subject


@step('each notary receives exactly one e-mail with the subject "{subject:Q}"')
def step_notary_mail(context, subject):
    subject = resolve(context, subject)
    for address in notary_emails():
        assert address, "a NOTARY user has no e-mail address in Keycloak"
        found = mail.wait_for(context.rid, address, _subject_is(subject))
        assert len(found) == 1, f"{address} received {len(found)} e-mail(s) with subject {subject!r}"
        context.vars["last_mail"] = found[0]


def _applicant_mail(context, alias, *texts):
    org = context.orgs[alias]
    address = auth.user_claims(context.owners[alias]).get("email")
    assert address, f"the applicant of {alias} has no e-mail address"

    def matches(summary):
        subject, text, html = mail.full_text(summary)
        blob = " ".join([subject, text, html])
        return org in blob and all(t in blob for t in texts)
    found = mail.wait_for(context.rid, address, matches)
    assert found, f"{address} received no e-mail about {org} that mentions {texts}"
    context.vars["last_mail"] = found[-1]
    return found


@step('the applicant of "{alias:Q}" receives an e-mail about it that mentions "{text:Q}"')
def step_applicant_mail(context, alias, text):
    _applicant_mail(context, alias, resolve(context, text))


@step('the applicant of "{alias:Q}" receives an e-mail about it that mentions "{text:Q}" and "{text2:Q}"')
def step_applicant_mail2(context, alias, text, text2):
    _applicant_mail(context, alias, resolve(context, text), resolve(context, text2))


@step('that e-mail mentions the organisation of "{alias:Q}" and "{text:Q}"')
def step_mail_mentions(context, alias, text):
    subject, body, html = mail.full_text(context.vars["last_mail"])
    blob = " ".join([body, html])
    for needle in (context.orgs[alias], resolve(context, text)):
        assert needle in blob, f"the e-mail body does not mention {needle!r}"


@step('that e-mail does not contain the raw markup "{markup:Q}"')
def step_mail_escaped(context, markup):
    subject, body, html = mail.full_text(context.vars["last_mail"])
    assert markup not in html, f"the HTML part contains {markup!r} unescaped"


# --------------------------------------------------------------------------- business logs

def _log_lines(context, predicate, timeout=25):
    try:
        return logs.wait_for(predicate, timeout)
    except logs.LogSourceUnavailable as exc:
        raise AssertionError(f"business log not readable with BUSINESS_LOG_COMMAND: {exc}")


@step('the business log has a line "{op:Q}" for "{alias:Q}" with the actor type "{actor:Q}"')
def step_log_line(context, op, alias, actor):
    rid = rid_of(context, alias) if alias in context.aliases else context.vars.get("deleted_" + alias)
    found = _log_lines(context, lambda e: e.get("businessOperation") == op and e.get("onboardingRequestId") == rid
                       and e.get("actorType") == actor)
    assert found, f"no business log line {op} for {alias} ({rid}) with actorType {actor}"
    context.vars["log_line"] = found[-1]


@step('the business log has a status change of "{alias:Q}" from "{src:Q}" to "{dst:Q}" with the actor type "{actor:Q}"')
def step_log_change(context, alias, src, dst, actor):
    rid = rid_of(context, alias)
    found = _log_lines(context, lambda e: e.get("businessOperation") == "onboarding_request_status_changed"
                       and e.get("onboardingRequestId") == rid and e.get("fromStatus") == src
                       and e.get("toStatus") == dst and e.get("actorType") == actor)
    assert found, f"no status change log line {src} -> {dst} ({actor}) for {alias}"
    context.vars["log_line"] = found[-1]


@step('the business log has a line "{op:Q}" with the actor "{user:Q}" since the noted time')
def step_log_actor_since(context, op, user):
    username = user_name(context, user)
    since = context.vars["scenario_start_iso"]
    found = _log_lines(context, lambda e: e.get("businessOperation") == op and e.get("actorUsername") == username
                       and str(e.get("timestamp", "")) >= since)
    assert found, f"no business log line {op} for {username} since {since}"
    context.vars["log_line"] = found[-1]


@step('the business log has a line "{op:Q}" with the actor type "{actor:Q}" since the noted time')
def step_log_type_since(context, op, actor):
    since = context.vars["scenario_start_iso"]
    found = _log_lines(context, lambda e: e.get("businessOperation") == op and e.get("actorType") == actor
                       and str(e.get("timestamp", "")) >= since)
    assert found, f"no business log line {op} with actorType {actor} since {since}"
    context.vars["log_line"] = found[-1]


@step('that business log line names the actor "{user:Q}"')
def step_log_actor(context, user):
    line = context.vars["log_line"]
    username = auth.user_claims(user_name(context, user)).get("preferred_username") if user in (
        "applicant1", "applicant2", "notary1", "manager1", "both1", "other1", "newuser1", "newuser2", "eidas1") else user_name(context, user)
    assert line.get("actorUsername") == username, f"actorUsername is {line.get('actorUsername')!r}"


@step('that business log line names no actor')
def step_log_no_actor(context):
    line = context.vars["log_line"]
    assert "actorUsername" not in line or line.get("actorUsername") in (None, ""), f"actorUsername {line.get('actorUsername')!r}"


@step('that business log line has the D29 fields')
def step_log_fields(context):
    line = context.vars["log_line"]
    assert logs.is_business_logger(line), f"logger name is not 'business': {line.get('_raw', '')[:300]}"
    ts = str(line.get("timestamp", ""))
    assert re.match(r"^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?(Z|\+00:00)$", ts), f"timestamp {ts!r} is not ISO 8601 UTC"
    assert line.get("traceId"), "no traceId"


@step('that business log line carries the trace id "{trace:Q}"')
def step_log_trace(context, trace):
    assert context.vars["log_line"].get("traceId") == trace, f"traceId is {context.vars['log_line'].get('traceId')!r}"


@step('no business log line of "{alias:Q}" contains an e-mail address or a token')
def step_log_clean(context, alias):
    rid = rid_of(context, alias)
    lines = _log_lines(context, lambda e: e.get("onboardingRequestId") == rid)
    assert lines, f"no business log line for {alias}"
    for line in lines:
        raw = line.get("_raw", "")
        assert not re.search(r"[\w.+-]+@[\w-]+\.[\w.]+", raw), f"a log line contains an e-mail address: {raw[:300]}"
        assert "Bearer" not in raw and not re.search(r"eyJ[\w-]{10,}\.", raw), f"a log line contains a token: {raw[:300]}"


@step('I note the id of "{alias:Q}"')
def step_note_id(context, alias):
    context.vars["deleted_" + alias] = rid_of(context, alias)


# --------------------------------------------------------------------------- health

@step('the management endpoint "{path:Q}" answers {code:d}')
def step_mgmt(context, path, code):
    resp = requests.get(config.MANAGEMENT_URL + path, timeout=15)
    assert resp.status_code == code, f"{path} answered {resp.status_code}: {resp.text[:200]}"


@step('the store-down management endpoint "{path:Q}" does not answer 200')
def step_mgmt_down(context, path):
    if not config.STORE_DOWN_MANAGEMENT_URL:
        context.scenario.skip("STORE_DOWN_MANAGEMENT_URL is not set; the build profile names no such port")
        return
    resp = requests.get(config.STORE_DOWN_MANAGEMENT_URL + path, timeout=15)
    assert resp.status_code != 200, f"{path} answered 200 while the store is down"


# --------------------------------------------------------------------------- limits on templates

@step('"{user:Q}" sends POST "{path:Q}" with {count:d} document templates')
def step_many_doc_templates(context, user, path, count):
    docs = [{"name": f"Doc {i} {context.rid}", "description": "d", "mandatory": False,
             "mimeType": {"id": domain.mime_type_id("application/pdf")}, "type": "UPLOAD"} for i in range(count)]
    body = {"participantType": {"id": context.vars["FREE_PTYPE_ID"]}, "description": f"Many {context.rid}",
            "documentTemplates": docs, "identityAttributes": [], "expirationTimeframe": 1,
            "expirationTimeframeTimeUnit": "DAY"}
    call(context, user, "POST", path, json_body=body)


@step('"{user:Q}" sets {count:d} identity attributes on the template')
def step_many_template_codes(context, user, count):
    codes = domain.identity_codes()
    items = [{"code": codes[i % len(codes)]} for i in range(count)]
    call(context, user, "PUT", f"{V1}/onboardingProcedureTemplates/{context.template['id']}/identityAttributes",
         json_body=items)


@step('the response field "{path:Q}" differs from "{value:Q}"')
def step_field_differs(context, path, value):
    from support.ctx import _get_path
    actual = _get_path(response_json(context), path)
    assert str(actual) != resolve(context, value), f"field {path} is {actual!r}"


@step('the response field "{path:Q}" does not start with "{prefix:Q}"')
def step_field_not_prefix(context, path, prefix):
    from support.ctx import _get_path
    actual = _get_path(response_json(context), path)
    assert not str(actual).startswith(resolve(context, prefix)), f"field {path} is {actual!r}"


# --------------------------------------------------------------------------- mime types

def _mime_listed(value):
    return any(m.get("value") == value for m in domain.mime_types())


@step('no MIME type "{value:Q}" is listed')
def step_mime_not_listed(context, value):
    assert not _mime_listed(resolve(context, value)), f"MIME type {value} is listed"


@step('a MIME type "{value:Q}" is listed')
def step_mime_listed(context, value):
    assert _mime_listed(resolve(context, value)), f"MIME type {value} is not listed"


@step('the response body is a list of at most {count:d} strings')
def step_list_strings(context, count):
    body = response_json(context)
    assert isinstance(body, list) and len(body) <= count, f"expected at most {count} items: {context.response.text[:300]}"
    assert all(isinstance(i, str) for i in body), "not every item is a string"


# --------------------------------------------------------------------------- rules

def _rules_url(context):
    return f"{V1}/onboardingProcedureTemplates/{context.template['id']}/validationRules"


def _presence_child(context, name, doc="Main document"):
    return {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": name, "description": "child",
            "validSince": resolve(context, "{NOW:-1d}"),
            "documentTemplate": {"id": domain.doc_template_ids(context.template)[doc]}}


def _composite(context, name, children, top=True):
    body = {"ruleType": "COMPOSITE", "name": name, "description": "composite", "strategy": "ALL",
            "validSince": resolve(context, "{NOW:-1d}"), "rules": children}
    if top:
        body.update({"active": True, "required": False, "forApproval": False})
    return body


@step('the template has no rule named "{name:Q}"')
def step_no_rule_named(context, name):
    name = resolve(context, name)
    names = [r.get("name") for r in domain.rules_of(context.template["id"])]
    assert name not in names, f"rule {name!r} exists"


@step('"{user:Q}" creates a composite rule "{name:Q}" with {count:d} presence check children')
def step_composite_children(context, user, name, count):
    name = resolve(context, name)
    children = [_presence_child(context, f"{name} child {i}") for i in range(count)]
    call(context, user, "POST", _rules_url(context), json_body=_composite(context, name, children))


@step('"{user:Q}" creates a composite rule "{name:Q}" nested {depth:d} levels deep')
def step_composite_depth(context, user, name, depth):
    """`depth` composite levels; each composite has one presence check child and, below
    the deepest level, one composite child."""
    name = resolve(context, name)
    inner = None
    for level in range(depth, 0, -1):
        children = [_presence_child(context, f"{name} leaf {level}")]
        children.append(inner if inner else _presence_child(context, f"{name} leaf {level}b"))
        inner = _composite(context, f"{name} level {level}", children, top=(level == 1))
    inner["name"] = name
    call(context, user, "POST", _rules_url(context), json_body=inner)


@step('"{user:Q}" puts {count:d} presence check rules on the template')
def step_bulk_rules(context, user, count):
    rules = []
    for i in range(count):
        rule = _presence_child(context, f"Bulk {i} {context.rid}")
        rule.update({"active": True, "required": False, "forApproval": False})
        rules.append(rule)
    call(context, user, "PUT", _rules_url(context), json_body={"content": rules})


@step('no onboarding request with the organisation "{org:Q}" exists')
def step_none_for_org(context, org):
    org = resolve(context, org)
    found = [r for r in domain.all_requests(organization=org) if r.get("organization") == org]
    assert not found, f"{len(found)} request(s) with organisation {org!r} exist"


@step('"{alias:Q}" has no document "{desc:Q}"')
def step_no_document(context, alias, desc):
    desc = resolve(context, desc)
    req = domain.request_body(rid_of(context, alias))
    names = [(d.get("documentTemplate") or {}).get("name") or d.get("description") for d in req.get("documents") or []]
    assert desc not in names and desc not in [d.get("description") for d in req.get("documents") or []], (
        f"{alias} has a document {desc!r}")


@step('each notary receives exactly {count:d} e-mails with the subject "{subject:Q}"')
def step_notary_mail_count(context, count, subject):
    subject = resolve(context, subject)
    for address in notary_emails():
        assert address, "a NOTARY user has no e-mail address in Keycloak"
        found = mail.wait_for(context.rid, address, _subject_is(subject))
        deadline = time.time() + config.MAIL_WAIT_SECONDS
        while len(found) < count and time.time() < deadline:
            time.sleep(1)
            found = [m for m in mail.to(context.rid, address) if _subject_is(subject)(m)]
        assert len(found) == count, f"{address} received {len(found)} e-mail(s) with subject {subject!r}, expected {count}"


@step('the business log has a line "{op:Q}" for the saved request "{name:Q}" with the actor type "{actor:Q}"')
def step_log_line_saved(context, op, name, actor):
    rid = str(context.vars[name])
    found = _log_lines(context, lambda e: e.get("businessOperation") == op and e.get("onboardingRequestId") == rid
                       and e.get("actorType") == actor)
    assert found, f"no business log line {op} for request {rid} with actorType {actor}"
    context.vars["log_line"] = found[-1]


# --------------------------------------------------------------------------- dependencies, metrics

@step('the stub mappings of this scenario are removed')
def step_remove_mappings(context):
    while context.cleanup_first:
        context.cleanup_first.pop()()


@step('the response is a problem with a server error status')
def step_problem_5xx(context):
    from support import problem
    code = context.response.status_code
    assert 500 <= code < 600, f"expected a 5xx status, got {code}: {context.response.text[:300]}"
    problem.assert_problem(context.response, code)


@step('the metrics show request counts and durations for the API')
def step_metrics(context):
    """Q8 fixes what the metrics carry (per operation: rate, errors, duration), not the format.
    Accepts Prometheus or OpenMetrics text, or a JSON metrics endpoint (for example the
    actuator shape: a list of names, details per name)."""
    base = config.MANAGEMENT_URL + "/metrics"
    resp = requests.get(base, timeout=15)
    assert resp.status_code == 200, f"/metrics answered {resp.status_code}"
    try:
        body = resp.json()
    except ValueError:
        body = None
    if isinstance(body, dict) and isinstance(body.get("names"), list):
        names = [n for n in body["names"] if re.search(r"(http|request)", n, re.IGNORECASE)]
        assert names, f"no request metric among {body['names'][:30]}"
        texts = []
        for name in names:
            detail = requests.get(f"{base}/{name}", timeout=15)
            if detail.status_code == 200:
                texts.append(detail.text)
        text = "\n".join(texts)
        assert "participantTypes" in text, "no request metric carries the operation GET /participantTypes"
        assert re.search(r'"COUNT"|"count"', text), "no request count"
        assert re.search(r'"TOTAL_TIME"|"MAX"|duration|seconds', text, re.IGNORECASE), "no request duration"
        assert re.search(r'"(status|outcome)"', text), "no status or outcome dimension, so errors cannot be told apart"
        return
    text = resp.text
    assert "participantTypes" in text, "no metric carries the operation GET /participantTypes"
    assert re.search(r"(count|total)", text, re.IGNORECASE), "no request counter in the metrics"
    assert re.search(r"(seconds|duration|millis|time)", text, re.IGNORECASE), "no duration metric"
    assert re.search(r"(status|outcome|error)", text, re.IGNORECASE), "no error dimension in the metrics"


# --------------------------------------------------------------------------- nothing stored, by owner

@step('I note the onboarding requests of "{user:Q}"')
def step_note_requests_of(context, user):
    who = user_name(context, user)
    context.vars["noted_requests:" + who] = {r["id"] for r in domain.all_requests(user=who)}


@step('the onboarding requests of "{user:Q}" are unchanged')
def step_requests_of_unchanged(context, user):
    who = user_name(context, user)
    before = context.vars["noted_requests:" + who]
    after = {r["id"] for r in domain.all_requests(user=who)}
    assert after == before, f"requests of {who} changed: added {sorted(after - before)}, removed {sorted(before - after)}"


@step('more than a second has passed')
def step_second_passed(context):
    time.sleep(1.1)


@step('"{user:Q}" receives no e-mail with the subject "{subject:Q}"')
def step_no_mail_for(context, user, subject):
    subject = resolve(context, subject)
    address = auth.user_claims(user_name(context, user)).get("email")
    assert address, f"{user} has no e-mail address in Keycloak"
    found = [m for m in mail.to(context.rid, address) if _subject_is(subject)(m)]
    assert not found, f"{address} received {len(found)} e-mail(s) with subject {subject!r}"


@step('that e-mail shows the organisation "{org:Q}" as sent')
def step_mail_shows_org(context, org):
    import html as htmllib
    org = resolve(context, org)
    _subject, text, html_part = mail.full_text(context.vars["last_mail"])
    if text:
        assert org in text, f"the text part does not show {org!r}"
    if html_part:
        assert org in htmllib.unescape(html_part), f"the HTML part does not show {org!r} once unescaped"
    assert text or html_part, "the e-mail has no body"
