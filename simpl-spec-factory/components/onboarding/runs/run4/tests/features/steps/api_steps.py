"""All API step definitions of the suite (one shared library). Regular expression matcher; every pattern is
anchored. Every parameter passes through resolve() before use."""
import base64
import json
import re
import time

from behave import given, then, when, use_step_matcher

use_step_matcher("re")

from lib import config as C
from lib import domain as D
from lib import stubs
from lib.api import Failure, NO_BODY, call, claims, get_path, jbody, missing, ok, resolve, resolve_json, token

USER = r"(applicant1|applicant2|newuser1|newuser2|eidas1|notary1|manager1|both1|other1|anonymous)"
METHOD = r"(GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS|TRACE)"
TARGETS = {"store-down": "store-down", "eidas-off": "eidas-off", "management": "management-port"}


# ================================================================ helpers

def action(pattern):
    """An action step, usable as When and as Given (a scenario often reaches its starting state through the same
    calls it tests)."""
    def deco(func):
        given(pattern)(func)
        when(pattern)(func)
        return func
    return deco


def R(context, text):
    return resolve(context, text)


def send(context, user, method, path, body=NO_BODY, **kw):
    r = call(user, method, R(context, path), body, **kw)
    context.response = r
    return r


def body_of(context):
    r = context.response
    if r is None:
        raise Failure("no response yet")
    return jbody(r)


def field(context, path):
    value = body_of(context)
    if path not in (".", ""):
        value = get_path(value, R(context, path))
    return value


def as_list(context, path):
    value = field(context, path)
    if missing(value):
        raise Failure(f"no list at {path}: {context.response.text[:400]}")
    if isinstance(value, dict) and "content" in value:
        value = value["content"]
    if not isinstance(value, list):
        raise Failure(f"{path} is not a list: {str(value)[:300]}")
    return value


def table_rows(context):
    return [{h: R(context, row[h]) for h in context.table.headings} for row in context.table]


def doc_slot(alias, slot):
    return f"{{{alias}.{slot}}}"


def request_url(context, alias, suffix=""):
    if alias not in context.vars:
        raise Failure(f"no request {alias} in this scenario")
    return f"/v1/onboardingRequests/{context.vars[alias]}{suffix}"


def all_requests(user, params=None):
    out, page = [], 0
    while page < 50:
        p = dict(params or {})
        p.update({"page": page, "size": 100})
        r = ok(call(user, "GET", "/v1/onboardingRequests", params=p))
        body = jbody(r)
        content = body.get("content", []) if isinstance(body, dict) else body
        out += content
        meta = body.get("page", {}) if isinstance(body, dict) else {}
        if not content or page + 1 >= int(meta.get("totalPages", 1) or 1):
            return out
        page += 1
    return out


def user_email(user):
    c = claims(token(user))
    return (c.get("email") or "").lower()


# ================================================================ setup: templates, rules, MIME types

@given(r"the flow template is prepared")
def flow_plain(context):
    D.prepare_flow_template(context)


@given(r"the flow template is prepared with rules:")
def flow_rules(context):
    D.prepare_flow_template(context, rules=table_rows(context))


@given(r"the flow template is prepared without application instructions")
def flow_no_instructions(context):
    D.prepare_flow_template(context, instructions=None)


@given(r'the flow template is prepared with application instructions "(.*)"')
def flow_instructions(context, text):
    D.prepare_flow_template(context, instructions=R(context, text))


@given(r"the flow template is prepared with documents (A|A and B|B) mandatory")
def flow_mandatory(context, which):
    D.prepare_flow_template(context, mandatory=tuple(which.replace(" and ", "")))


@given(r"the flow template is prepared with expiration timeframe (\d+) (HOUR|DAY|YEAR)")
def flow_timeframe(context, n, unit):
    D.prepare_flow_template(context, timeframe=(int(n), unit))


@given(r"the flow template is prepared with (\d+) identity attributes?")
def flow_identity(context, n):
    codes = stubs.identity_attribute_codes()
    if len(codes) < int(n):
        raise Failure(f"the stub offers only {len(codes)} identity attribute codes")
    for i, c in enumerate(codes):
        context.vars[f"IA{i + 1}"] = c
    D.prepare_flow_template(context, identity_codes=codes[:int(n)])


@given(r"the identity attribute codes are known")
def identity_known(context):
    for i, c in enumerate(stubs.identity_attribute_codes()):
        context.vars[f"IA{i + 1}"] = c


@given(r"a scratch template exists")
def scratch(context):
    D.scratch_template(context)


@given(r"a scratch template with an eIDAS document template exists")
def scratch_eidas(context):
    D.scratch_template(context, with_eidas=True)


@given(r"no scratch template exists")
def no_scratch(context):
    D.delete_scratch_template()


@given(r"the scratch template has rules:")
def scratch_rules(context):
    bodies = [D.rule_body(context, spec, template_var="STPL") for spec in table_rows(context)]
    saved = jbody(ok(call(D.MANAGER, "PUT", f"/v1/onboardingProcedureTemplates/{context.vars['STPL']}/validationRules",
                          {"content": bodies})))
    for rr in saved.get("content", []):
        context.vars["RULE." + rr.get("name", "").replace(f" {context.rid}", "")] = rr.get("id")


@given(r'the rule body "(\w+)" is built from:')
def rule_body_var(context, name):
    """Builds a validation rule body for the scratch template from a one-row table and keeps it as JSON."""
    spec = table_rows(context)[0]
    context.vars[name] = json.dumps(D.rule_body(context, spec, template_var="STPL"))


@given(r'a credential id is known as "(\w+)"')
def credential_id(context, var):
    import hashlib
    context.vars[var] = D.base58(hashlib.sha384(context.rid.encode()).digest())


@given(r'the e-mail of ' + USER + r' is known as "(\w+)"')
def email_known(context, user, var):
    mail = user_email(user)
    if not mail:
        raise Failure(f"the token of {user} has no email claim")
    context.vars[var] = mail
    context.vars[var + ".UPPER"] = mail.upper()


@given(r'the participant type (\w+) is known as "(\w+)"')
def ptype_known(context, value, var):
    context.vars[var] = D.participant_type_id(value)


@given(r'the MIME type "(.*)" is known as "(\w+)"')
def mime_known(context, value, var):
    context.vars[var] = D.mime_id(R(context, value))


def _free_supported_mime():
    supported = jbody(ok(call(D.MANAGER, "GET", "/v1/mimeTypes/supported")))
    values = [x if isinstance(x, str) else (x.get("value") or x.get("mimeType") or "") for x in supported]
    managed = {m.get("value") for m in D.all_mime_types()}
    reserved = set(D.DOC_MIME.values()) | set(D.FILE_MIME.values())
    free = [v for v in values if v and v not in managed and v not in reserved]
    if not free:
        raise Failure("every supported MIME type is managed already; no free value for the MIME type scenarios")
    return sorted(free)[0]


@given(r'a free supported MIME type is known as "(\w+)"')
def free_mime(context, var):
    context.vars[var] = _free_supported_mime()


@given(r'a free supported MIME type is created for this scenario as "(\w+)" with value "(\w+)"')
def free_mime_created(context, var, value_var):
    value = _free_supported_mime()
    body = jbody(ok(call(D.MANAGER, "POST", "/v1/mimeTypes", {"value": value, "description": f"Test {context.rid}"}), 201))
    context.vars[var] = body["id"]
    context.vars[value_var] = value
    context.cleanup.append(("mime", body["id"]))


@then(r'the MIME type "(.*)" is removed after the scenario')
def mime_cleanup(context, mid):
    context.cleanup.append(("mime", R(context, mid)))


@given(r'the flow template id is known as "(\w+)"')
def tpl_known(context, var):
    if not context.flow_ready:
        D.prepare_flow_template(context)
    context.vars[var] = context.vars["TPL"]


@given(r'the status (\w+) is known as "(\w+)"')
def status_known(context, value, var):
    for s in jbody(ok(call(D.MANAGER, "GET", "/v1/onboardingStatus"))):
        if s.get("value") == value:
            context.vars[var] = s["id"]
            context.vars[var + ".LABEL"] = s.get("label")
            context.cleanup.append(("label", (s["id"], s.get("label"))))
            return
    raise Failure(f"status {value} not in GET /onboardingStatus")


D28_LABELS = {"IN_PROGRESS": "IN PROGRESS", "EVALUATING": "EVALUATING", "IN_REVIEW": "IN REVIEW",
              "APPROVED": "APPROVED", "REJECTED": "REJECTED"}


@given(r"the status labels are reset to the labels of D28")
def labels_reset(context):
    """Repairs labels left behind by an earlier run whose clean-up failed (setLabel takes the label as query)."""
    for s in jbody(ok(call(D.MANAGER, "GET", "/v1/onboardingStatus"))):
        want = D28_LABELS.get(s.get("value"))
        if want and s.get("label") != want:
            ok(call(D.MANAGER, "PATCH", f"/v1/onboardingStatus/{s['id']}", params={"label": want}), 204, 200)


# ================================================================ setup: stubs

@given(r'the validator of rule "(.*)" answers (success|rejected-without-errors|rejected|fault|bad-gateway|slow-success|slow-fault|timeout)')
def validator(context, rule, answer):
    stubs.set_validator(context, R(context, rule), answer)


@action(r'the validator of rule "(.*)" now answers (success|rejected-without-errors|rejected|fault|bad-gateway|slow-success|slow-fault|timeout)')
def validator_now(context, rule, answer):
    stubs.set_validator(context, R(context, rule), answer)


@given(r'the Identity Provider fails participant creation for request "(\w+)" (unreachable|with status (\d+))')
def idp_fail(context, alias, how, status):
    stubs.fail_participant_creation(context, context.vars[alias + ".ORG"], "unreachable" if how == "unreachable" else status)


# ================================================================ setup: requests

@given(r'' + USER + r' has an onboarding request "(\w+)"')
def has_request(context, user, alias):
    D.create_request(context, user, alias)


@given(r'' + USER + r' has an onboarding request "(\w+)" for organisation "(.*)"')
def has_request_org(context, user, alias, org):
    D.create_request(context, user, alias, organization=R(context, org))


@given(r'' + USER + r' has an onboarding request "(\w+)" in status (IN_PROGRESS|IN_REVIEW|APPROVED|REJECTED)')
def has_request_status(context, user, alias, status):
    D.bring_to(context, user, alias, status)


@given(r'' + USER + r' has uploaded "(.*)" to document (\w+) of request "(\w+)"')
def has_uploaded(context, user, filename, slot, alias):
    ok(D.upload(context, user, alias, slot, filename))


@given(r'' + USER + r' has submitted request "(\w+)"')
def has_submitted(context, user, alias):
    ok(call(user, "POST", request_url(context, alias, "/submit")))
    D.mark_submitted(context, alias)


@given(r'request "(\w+)" has been submitted and is (IN_REVIEW|IN_PROGRESS|APPROVED)')
def submitted_and(context, alias, status):
    ok(call(context.owners[alias], "POST", request_url(context, alias, "/submit")))
    D.mark_submitted(context, alias)
    D.wait_status(context, alias, (status,))


@given(r'' + USER + r' has fetched the eIDAS attributes for request "(\w+)"')
def has_fetched(context, user, alias):
    ok(call(user, "POST", request_url(context, alias, f"/documents/{context.vars[alias + '.E']}/eidasAttributes")), 204, 200)


@given(r'' + USER + r' has added the comment "(.*)" to request "(\w+)"')
def has_comment(context, user, text, alias):
    ok(call(user, "POST", request_url(context, alias, "/comments"), {"content": R(context, text)}), 200, 201)


@given(r'' + USER + r' has requested an additional document "(\w+)" on request "(\w+)"')
def has_requested_doc(context, user, slot, alias):
    before = {d["id"] for d in D.get_request(context, alias).get("documents", [])}
    body = {"description": f"Additional document {slot} {context.rid}", "mimeType": {"id": D.mime_id("application/pdf")}}
    ok(call(user, "POST", request_url(context, alias, "/documents"), body), 200, 201)
    after = D.get_request(context, alias).get("documents", [])
    new = [d for d in after if d["id"] not in before]
    if len(new) != 1:
        raise Failure(f"expected one new document slot, found {len(new)}")
    context.vars[f"{alias}.{slot}"] = new[0]["id"]


@given(r'the expiration timeframe of request "(\w+)" is set to (\d+) (HOUR|DAY|YEAR)')
def set_timeframe(context, alias, n, unit):
    ok(call(D.NOTARY, "PATCH", request_url(context, alias),
            {"expirationTimeframe": int(n), "expirationTimeframeTimeUnit": unit}))


@given(r"the known eIDAS attribute value has letters")
def eidas_letters(context):
    """A case check needs a substring that changes when its case is swapped."""
    if not context.vars.get("EIDAS.PART_OTHER_CASE"):
        raise Failure(f"no eIDAS attribute value of eidas1 has letters: {context.vars.get('EIDAS.VALUE')!r}")


@given(r"the eIDAS attributes of eidas1 are known")
def eidas_probe(context):
    """Learns, through the API, which eIDAS attributes the eIDAS document of eidas1 carries: a probe request of
    eidas1 fetches its document and reads it back. Sets EIDAS.PRESENT (id), EIDAS.VALUE, EIDAS.PART (a substring
    of the value), EIDAS.NOT_PART (a string not in the value), EIDAS.ABSENT (an attribute id of the same person
    type that the document does not carry) and EIDAS.PERSON."""
    if not context.flow_ready:
        D.prepare_flow_template(context)
    probe = D.create_request(context, "eidas1", "PROBE")
    ok(call("eidas1", "POST", request_url(context, "PROBE", f"/documents/{context.vars['PROBE.E']}/eidasAttributes")),
       204, 200)
    attrs = jbody(ok(call("eidas1", "GET", request_url(context, "PROBE", f"/documents/{context.vars['PROBE.E']}/eidasAttributes"))))
    with_value = [a for a in attrs if a.get("id") and len(str(a.get("value") or "")) >= 2]
    if not with_value:
        raise Failure(f"the eIDAS document of eidas1 has no attribute with a value: {attrs}")
    lettered = [x for x in with_value if any(ch.isalpha() for ch in str(x["value"])[1:])]
    a = (lettered or with_value)[0]
    v = str(a["value"])
    context.vars.update({"EIDAS.PRESENT": a["id"], "EIDAS.VALUE": v, "EIDAS.PART": v[1:],
                         "EIDAS.NOT_PART": "zz-" + context.rid, "EIDAS.PERSON": a.get("personType") or "NATURAL_PERSON",
                         "EIDAS.PART_OTHER_CASE": v[1:].swapcase() if v[1:].swapcase() != v[1:] else ""})
    present = {x.get("id") for x in attrs}
    catalogue = jbody(ok(call(D.MANAGER, "GET", "/v1/eidasAttributes")))
    absent = [x for x in catalogue if x.get("id") not in present and x.get("personType") == context.vars["EIDAS.PERSON"]]
    if not absent:
        raise Failure("every catalogue attribute of the person type is present in the eIDAS document")
    context.vars["EIDAS.ABSENT"] = absent[0]["id"]
    return probe


@given(r'(?:applicant1|applicant2) has a pending role request in Users and Roles')
def pending_role(context):
    context.scenario.skip(reason="no Users and Roles stub in the build profile; see COVERAGE.md")


@given(r'the component fails internally (.+)')
def internal_failure(context, what):
    context.scenario.skip(reason="no test control forces an internal failure (E6); see COVERAGE.md")


# ================================================================ actions

@action(r'' + USER + r' sends ' + METHOD + r' "([^"]*)"')
def send_plain(context, user, method, path):
    send(context, user, method, path)


@action(r'' + USER + r' sends ' + METHOD + r' "([^"]*)" with body:')
def send_body(context, user, method, path):
    send(context, user, method, path, resolve_json(context, context.text))


@action(r'' + USER + r' sends ' + METHOD + r' "([^"]*)" with the raw body:')
def send_raw(context, user, method, path):
    send(context, user, method, path, raw=R(context, context.text), content_type="application/json")


@action(r'' + USER + r' sends ' + METHOD + r' "([^"]*)" with content type "([^"]*)" and body:')
def send_ct(context, user, method, path, ctype):
    send(context, user, method, path, raw=R(context, context.text), content_type=ctype)


@action(r'' + USER + r' sends ' + METHOD + r' "([^"]*)" with header "([^"]*)" set to "([^"]*)"')
def send_header(context, user, method, path, name, value):
    send(context, user, method, path, headers={name: R(context, value)})


@action(r'' + USER + r' sends ' + METHOD + r' "([^"]*)" accepting "([^"]*)"')
def send_accept(context, user, method, path, accept):
    send(context, user, method, path, accept=accept)


@action(r'' + USER + r' sends ' + METHOD + r' "([^"]*)" to the (store-down|eidas-off|management) backend')
def send_target(context, user, method, path, target):
    send(context, user, method, path, target=TARGETS[target])


@action(r'' + USER + r' sends ' + METHOD + r' "([^"]*)" to the (store-down|eidas-off|management) backend with body:')
def send_target_body(context, user, method, path, target):
    send(context, user, method, path, resolve_json(context, context.text), target=TARGETS[target])


@action(r'' + USER + r' sends ' + METHOD + r' "([^"]*)" with query:')
def send_query(context, user, method, path):
    params = [(row["name"], R(context, row["value"])) for row in context.table]
    send(context, user, method, path, params=params)


@action(r'' + USER + r' creates an onboarding request "(\w+)"(?: for organisation "(.*)")?')
def create(context, user, alias, org):
    if not context.flow_ready:
        D.prepare_flow_template(context)
    org = R(context, org) if org else f"Org {alias} {context.rid}"
    body = {"organization": org, "contactEmail": f"contact-{alias.lower()}-{context.rid}@example.org",
            "onboardingProcedureTemplate": {"id": context.vars["TPL"]}}
    r = send(context, user, "POST", "/tier1/v2/onboardingRequests", body)
    if r.status_code == 201:
        D.remember_request(context, alias, r.json(), user, org)


@action(r'' + USER + r' uploads "(.*)" to document (\w+) of request "(\w+)"')
def upload(context, user, filename, slot, alias):
    context.response = D.upload(context, user, alias, slot, filename)


MIB = 1024 * 1024


@action(r'' + USER + r' uploads a generated PDF of (10 MiB plus 1 byte|10 MiB|0 bytes) to document (\w+) of request "(\w+)"')
def upload_sized(context, user, size, slot, alias):
    """D11: decoded size 1 byte to 10 MiB, 413 above. The content starts with the PDF signature so only the size
    decides; 0 bytes is sent as an empty base64 string."""
    n = {"10 MiB plus 1 byte": 10 * MIB + 1, "10 MiB": 10 * MIB, "0 bytes": 0}[size]
    head = f"%PDF-1.4\n% {context.rid}\n".encode()
    data = b"" if n == 0 else (head + b"0" * max(0, n - len(head)))[:n]
    body = {"id": context.vars[f"{alias}.{slot}"], "filename": f"sized-{context.rid}.pdf",
            "content": base64.b64encode(data).decode()}
    context.last_upload = data
    send(context, user, "PATCH", request_url(context, alias, "/documents"), body)


@action(r'' + USER + r' uploads "(.*)" to document (\w+) of request "(\w+)" with the file name "(.*)"')
def upload_named(context, user, filename, slot, alias, name):
    data = D.document_bytes(filename, context.rid)
    body = {"id": context.vars[f"{alias}.{slot}"], "filename": R(context, name), "content": base64.b64encode(data).decode()}
    context.last_upload = data
    send(context, user, "PATCH", request_url(context, alias, "/documents"), body)


@action(r'' + USER + r' submits request "(\w+)"')
def submit(context, user, alias):
    send(context, user, "POST", request_url(context, alias, "/submit"))
    if context.response.status_code == 200:
        if not hasattr(context, "submitted"):
            context.submitted = {}
        context.submitted[alias] = time.time()


@action(r'' + USER + r' approves request "(\w+)"')
def approve(context, user, alias):
    send(context, user, "POST", request_url(context, alias, "/approve"))


@action(r'' + USER + r' rejects request "(\w+)" with cause "(.*)"')
def reject(context, user, alias, cause):
    send(context, user, "POST", request_url(context, alias, "/reject"), {"rejectionCause": R(context, cause)})


@action(r'' + USER + r' requests a revision of request "(\w+)"')
def revision(context, user, alias):
    send(context, user, "POST", request_url(context, alias, "/requestRevision"))


@action(r'' + USER + r' adds the comment "(.*)" to request "(\w+)"')
def comment(context, user, text, alias):
    send(context, user, "POST", request_url(context, alias, "/comments"), {"content": R(context, text)})


@action(r'' + USER + r' fetches the eIDAS attributes for document (\w+) of request "(\w+)"')
def fetch_eidas(context, user, slot, alias):
    send(context, user, "POST", request_url(context, alias, f"/documents/{context.vars[alias + '.' + slot]}/eidasAttributes"))


@action(r'' + USER + r' reads request "(\w+)"')
def read_request(context, user, alias):
    send(context, user, "GET", request_url(context, alias))


@action(r'' + USER + r' deletes request "(\w+)"')
def delete_request(context, user, alias):
    send(context, user, "DELETE", request_url(context, alias))


@action(r'' + USER + r' sends a comment of (\d+) characters to request "(\w+)"')
def long_comment(context, user, n, alias):
    send(context, user, "POST", request_url(context, alias, "/comments"), {"content": "c" * int(n)})


@action(r'' + USER + r' rejects request "(\w+)" with a cause of (\d+) characters')
def long_cause(context, user, alias, n):
    send(context, user, "POST", request_url(context, alias, "/reject"), {"rejectionCause": "r" * int(n)})


@action(r'' + USER + r' updates the flow template with application instructions of (\d+) characters')
def long_instructions(context, user, n):
    tpl = jbody(ok(call(D.MANAGER, "GET", f"/v1/onboardingProcedureTemplates/{context.vars['TPL']}")))
    docs = [{k: v for k, v in d.items() if k not in ("creationTimestamp", "updateTimestamp")}
            for d in tpl.get("documentTemplates", [])]
    body = D.template_body(D.C.FLOW_TYPE, docs, (tpl.get("expirationTimeframe", 30), tpl.get("expirationTimeframeTimeUnit", "DAY")),
                           "i" * int(n))
    send(context, user, "PUT", f"/v1/onboardingProcedureTemplates/{context.vars['TPL']}", body)


@action(r'I remember the response field "([^"]*)" as "([\w.]+)"')
@then(r'I remember the response field "([^"]*)" as "([\w.]+)"')
def remember(context, path, var):
    value = field(context, path)
    if missing(value):
        raise Failure(f"no field {path} in {context.response.text[:400]}")
    context.vars[var] = value


@action(r"(\d+) seconds pass")
def seconds_pass(context, n):
    time.sleep(int(n))


# ================================================================ checks: status, problem, headers

@then(r"the response status is (\d+)")
def status_is(context, code):
    r = context.response
    if r.status_code != int(code):
        raise Failure(f"{r.request.method} {r.request.url}: expected {code}, got {r.status_code}: {r.text[:600]}")


@then(r"the response status is one of ([\d, or]+)")
def status_one_of(context, codes):
    wanted = [int(c) for c in re.findall(r"\d+", codes)]
    r = context.response
    if r.status_code not in wanted:
        raise Failure(f"{r.request.method} {r.request.url}: expected one of {wanted}, got {r.status_code}: {r.text[:600]}")


@then(r'the response is a problem(?: of type "([^"]*)")?')
def is_problem(context, ptype):
    r = context.response
    ctype = r.headers.get("Content-Type", "")
    if "application/problem+json" not in ctype:
        raise Failure(f"content type {ctype!r}, expected application/problem+json: {r.text[:400]}")
    body = jbody(r)
    if body.get("status") not in (None, r.status_code):
        raise Failure(f"problem status {body.get('status')} differs from HTTP {r.status_code}")
    if ptype:
        expected = ptype if ":" in ptype else "urn:problem-type:simpl:" + ptype
        if body.get("type") != expected:
            raise Failure(f"problem type {body.get('type')!r}, expected {expected!r}")


@then(r"the response is a Simpl problem")
def is_simpl_problem(context):
    is_problem(context, None)
    t = str(body_of(context).get("type") or "")
    if not t.startswith("urn:problem-type:simpl:"):
        raise Failure(f"problem type {t!r} does not start with urn:problem-type:simpl:")


@then(r'the problem (detail|title) (is|contains) "(.*)"')
def problem_text(context, part, how, text):
    value = str(body_of(context).get(part) or "")
    text = R(context, text)
    if (how == "is" and value != text) or (how == "contains" and text.lower() not in value.lower()):
        raise Failure(f"problem {part} {value!r} does not {how} {text!r}")


@then(r'the problem mentions "(.*)"')
def problem_mentions(context, text):
    blob = context.response.text.lower()
    if R(context, text).lower() not in blob:
        raise Failure(f"the problem does not mention {text!r}: {context.response.text[:500]}")


_UUID = re.compile(r"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")


def _masked_problem(context):
    """type, title and detail of a problem, with every UUID masked: D6 forbids revealing existence, and a detail
    that names the requested id differs per id without revealing anything."""
    b = jbody(context.response) or {}
    return {k: _UUID.sub("<id>", str(b.get(k) or "")) for k in ("type", "title", "detail")}


@action(r'I remember the problem of the response as "(\w+)"')
@then(r'I remember the problem of the response as "(\w+)"')
def remember_problem(context, var):
    context.vars[var] = _masked_problem(context)


@then(r'the problem equals the remembered problem "(\w+)" with ids masked')
def same_problem(context, var):
    now, before = _masked_problem(context), context.vars[var]
    if now != before:
        raise Failure(f"the problems differ: {before} versus {now}")


@then(r"the response shows no internal details")
def no_internals(context):
    text = context.response.text
    for marker in ("Exception", "at java.", "at org.", "springframework", "SQL", "org.hibernate", "\tat ", "jdbc:"):
        if marker in text:
            raise Failure(f"response leaks internal detail {marker!r}: {text[:500]}")


@then(r'the response header "([^"]*)" (is|contains) "(.*)"')
def header_is(context, name, how, value):
    got = context.response.headers.get(name)
    value = R(context, value)
    if got is None or (how == "is" and got.strip().lower() != value.lower()) or (how == "contains" and value.lower() not in got.lower()):
        raise Failure(f"header {name} is {got!r}, expected it to {how} {value!r}")


@then(r'the response has no header "([^"]*)"')
def no_header(context, name):
    if name in context.response.headers:
        raise Failure(f"unexpected header {name}: {context.response.headers[name]}")


@then(r"the response body is empty")
def body_empty(context):
    if context.response.content.strip():
        raise Failure(f"expected an empty body, got {context.response.text[:300]}")


@then(r'the response content type is "([^"]*)"')
def content_type(context, ctype):
    got = context.response.headers.get("Content-Type", "")
    if ctype.lower() not in got.lower():
        raise Failure(f"content type {got!r}, expected {ctype!r}")


# ================================================================ checks: response fields

@then(r'the response field "([^"]*)" is "(.*)"')
def field_is(context, path, value):
    got = field(context, path)
    if missing(got) or str(got) != R(context, value):
        raise Failure(f"field {path} is {got if not missing(got) else 'absent'}, expected {R(context, value)!r}")


@then(r'the response field "([^"]*)" is (-?\d+)')
def field_num(context, path, value):
    got = field(context, path)
    if missing(got) or got != int(value):
        raise Failure(f"field {path} is {got if not missing(got) else 'absent'}, expected {value}")


@then(r'the response field "([^"]*)" is (true|false|null)')
def field_const(context, path, value):
    got = field(context, path)
    if missing(got) or got != {"true": True, "false": False, "null": None}[value]:
        raise Failure(f"field {path} is {got if not missing(got) else 'absent'}, expected {value}")


@then(r'if the status is (\d+), the response fields "([^"]*)" are absent or null')
def fields_absent_if(context, status, paths):
    """D6: server-owned properties are never written by a client."""
    if context.response.status_code != int(status):
        return
    for path in [p.strip() for p in paths.split(",") if p.strip()]:
        value = field(context, path)
        if not missing(value) and value is not None:
            raise Failure(f"server-owned field {path} was taken over from the body: {value!r}")


@then(r'the response field "([^"]*)" is (absent|present|not empty|empty)')
def field_presence(context, path, how):
    got = field(context, path)
    if how == "absent" and not (missing(got) or got is None):
        raise Failure(f"field {path} is present: {got}")
    if how == "present" and (missing(got) or got is None):
        raise Failure(f"field {path} is absent in {context.response.text[:400]}")
    if how == "not empty" and (missing(got) or got in (None, "", [], {})):
        raise Failure(f"field {path} is empty or absent")
    if how == "empty" and not (missing(got) or got in (None, "", [], {})):
        raise Failure(f"field {path} is not empty: {str(got)[:200]}")


@then(r'the response field "([^"]*)" is not "(.*)"')
def field_is_not(context, path, value):
    got = field(context, path)
    if missing(got) or str(got) == R(context, value):
        raise Failure(f"field {path} is {got if not missing(got) else 'absent'}, expected another value than {R(context, value)!r}")


@then(r'the response field "([^"]*)" (contains|does not contain) "(.*)"')
def field_contains(context, path, how, text):
    got = field(context, path)
    text = R(context, text)
    has = not missing(got) and text in (got if isinstance(got, str) else json.dumps(got))
    if has != (how == "contains"):
        raise Failure(f"field {path} = {got if not missing(got) else 'absent'} {how} {text!r} is false")


@then(r'the response field "([^"]*)" matches "(.*)"')
def field_matches(context, path, pattern):
    got = field(context, path)
    if missing(got) or not re.fullmatch(pattern, str(got)):
        raise Failure(f"field {path} = {got if not missing(got) else 'absent'} does not match {pattern}")


@then(r'the response field "([^"]*)" has (\d+) items?')
def field_count(context, path, n):
    if int(n) == 0 and missing(field(context, path)):
        return  # an absent array counts as empty
    items = as_list(context, path)
    if len(items) != int(n):
        raise Failure(f"{path} has {len(items)} items, expected {n}: {json.dumps(items)[:400]}")


@then(r'the response field "([^"]*)" has at least (\d+) items?')
def field_count_min(context, path, n):
    items = as_list(context, path)
    if len(items) < int(n):
        raise Failure(f"{path} has {len(items)} items, expected at least {n}")


@then(r'the list "([^"]*)" of the response (has an item|has no item) whose "([^"]*)" is "(.*)"')
def list_has(context, path, how, key, value):
    items = as_list(context, path)
    value = R(context, value)
    found = [i for i in items if not missing(get_path(i, key)) and str(get_path(i, key)) == value]
    if bool(found) != (how == "has an item"):
        raise Failure(f"{path}: {how} with {key} = {value!r} is false; items: {json.dumps(items)[:600]}")


@then(r'every item of the list "([^"]*)" of the response has "([^"]*)" (equal to|containing|equal ignoring case to) "(.*)"')
def list_every(context, path, key, how, value):
    items = as_list(context, path)
    value = R(context, value)
    for i in items:
        got = get_path(i, key)
        got = "" if missing(got) or got is None else str(got)
        okay = {"equal to": got == value, "containing": value.lower() in got.lower(),
                "equal ignoring case to": got.lower() == value.lower()}[how]
        if not okay:
            raise Failure(f"item with {key} = {got!r} is not {how} {value!r}")


@then(r'the list "([^"]*)" of the response is sorted by "([^"]*)" (ascending|descending)')
def list_sorted(context, path, key, order):
    from datetime import datetime

    def parsed(v):
        """Timestamps are compared as instants (fraction digits may differ), other values as strings."""
        try:
            return datetime.fromisoformat(str(v).replace("Z", "+00:00"))
        except ValueError:
            return str(v)
    values = [parsed(get_path(i, key)) for i in as_list(context, path)]
    if values != sorted(values, reverse=(order == "descending")):
        raise Failure(f"{key} values are not {order}: {values}")


@then(r'the response is the onboarding request "(\w+)"')
def is_request(context, alias):
    body = body_of(context)
    for k in ("id", "status", "organization", "documents", "participantType"):
        if k not in body:
            raise Failure(f"the response is not a full onboarding request (no {k}): {str(body)[:400]}")
    if body["id"] != context.vars[alias]:
        raise Failure(f"response is request {body['id']}, expected {alias}")


@then(r"the response is a page(?: with (\d+) items?)?")
def is_page(context, n):
    body = body_of(context)
    if not isinstance(body, dict) or "content" not in body or "page" not in body:
        raise Failure(f"not a page response: {str(body)[:300]}")
    for k in ("size", "number", "totalElements", "totalPages"):
        if k not in body["page"]:
            raise Failure(f"page metadata lacks {k}")
    if n is not None and len(body["content"]) != int(n):
        raise Failure(f"page has {len(body['content'])} items, expected {n}")


# ================================================================ checks: requests through the API

@then(r'request "(\w+)" has status (IN_PROGRESS|EVALUATING|IN_REVIEW|APPROVED|REJECTED)')
def req_status(context, alias, status):
    got = D.status_of(context, alias)
    if got != status:
        raise Failure(f"request {alias} is {got}, expected {status}")


@then(r'request "(\w+)" reaches status (IN_PROGRESS|EVALUATING|IN_REVIEW|APPROVED|REJECTED)')
def req_reaches(context, alias, status):
    D.wait_status(context, alias, (status,))


@then(r'request "(\w+)" reaches status (IN_PROGRESS|IN_REVIEW|APPROVED|REJECTED) within the expiry wait')
def req_expires(context, alias, status):
    D.wait_status(context, alias, (status,), timeout=C.EXPIRY_WAIT)


@then(r'request "(\w+)" stays in status (IN_PROGRESS|EVALUATING|IN_REVIEW|APPROVED|REJECTED)')
def req_stays(context, alias, status):
    for _ in range(3):
        got = D.status_of(context, alias)
        if got != status:
            raise Failure(f"request {alias} moved to {got}, expected it to stay {status}")
        time.sleep(2)


@then(r'request "(\w+)" field "([^"]*)" is "(.*)"')
def req_field(context, alias, path, value):
    got = get_path(D.get_request(context, alias), R(context, path))
    if missing(got) or str(got) != R(context, value):
        raise Failure(f"request {alias} field {path} is {got if not missing(got) else 'absent'}, expected {R(context, value)!r}")


@then(r'request "(\w+)" field "([^"]*)" is (true|false|null|absent|present)')
def req_field_const(context, alias, path, value):
    got = get_path(D.get_request(context, alias), R(context, path))
    if value == "absent":
        okay = missing(got) or got is None
    elif value == "present":
        okay = not missing(got) and got is not None
    else:
        okay = not missing(got) and got == {"true": True, "false": False, "null": None}[value]
    if not okay:
        raise Failure(f"request {alias} field {path} is {got if not missing(got) else 'absent'}, expected {value}")


@then(r'document (\w+) of request "(\w+)" (has content|has no content)')
def doc_content(context, slot, alias, how):
    doc = D.find_document(D.get_request(context, alias), context.vars[f"{alias}.{slot}"])
    if doc is None:
        raise Failure(f"document {slot} is not on request {alias}")
    if bool(doc.get("hasContent")) != (how == "has content"):
        raise Failure(f"document {slot} hasContent is {doc.get('hasContent')}")


@then(r'document (\w+) of request "(\w+)" is mandatory')
def doc_mandatory(context, slot, alias):
    """D10: a slot the NOTARY requests is mandatory."""
    doc = D.find_document(D.get_request(context, alias), context.vars[f"{alias}.{slot}"])
    if doc is None:
        raise Failure(f"document {slot} is not on request {alias}")
    if doc.get("mandatory") is not True:
        raise Failure(f"document {slot} mandatory is {doc.get('mandatory')!r}")


@then(r'the rule execution of "(.*)" on request "(\w+)" (?:is|becomes) (NOT_EXECUTED|IN_PROGRESS|SUCCESS|REJECTED|FAULT)')
def rule_exec(context, rule, alias, status):
    rule = R(context, rule)
    deadline = time.time() + C.EVAL_WAIT
    seen = None
    while time.time() < deadline:
        execs = D.rule_executions(D.get_request(context, alias), f"{rule} {context.rid}")
        execs = execs or D.rule_executions(D.get_request(context, alias), rule)
        seen = [e.get("status") for e in execs]
        if execs and all(s == status for s in seen):
            return
        if status in ("NOT_EXECUTED", "IN_PROGRESS") and execs:
            break
        time.sleep(1)
    raise Failure(f"rule {rule} on {alias}: executions {seen}, expected {status}")


@then(r'request "(\w+)" has no execution of rule "(.*)"')
def no_rule_exec(context, alias, rule):
    execs = D.rule_executions(D.get_request(context, alias), f"{R(context, rule)} {context.rid}")
    if execs:
        raise Failure(f"request {alias} has executions of {rule}: {execs}")


@then(r'the rule execution of "(.*)" on request "(\w+)" has a remark')
def rule_remark(context, rule, alias):
    execs = D.rule_executions(D.get_request(context, alias), f"{R(context, rule)} {context.rid}")
    if not any(e.get("remarks") for e in execs):
        raise Failure(f"no remark on the executions of {rule}: {execs}")


@then(r'no onboarding request for organisation "(.*)" exists')
def nothing_stored(context, org):
    org = R(context, org)
    found = [x for x in all_requests(D.NOTARY, {"organization": org}) if (x.get("organization") or "") == org]
    if found:
        raise Failure(f"{len(found)} requests with organisation {org!r} exist")


@then(r'exactly (\d+) onboarding requests? for organisation "(.*)" exists?')
def count_stored(context, n, org):
    org = R(context, org)
    found = [x for x in all_requests(D.NOTARY, {"organization": org}) if (x.get("organization") or "").strip().lower() == org.strip().lower()]
    if len(found) != int(n):
        raise Failure(f"{len(found)} requests with organisation {org!r}, expected {n}")


@then(r'exactly (\d+) onboarding requests? for organisation "(.*)" with status (\w+) exists?')
def count_status(context, n, org, status):
    org = R(context, org)
    found = [x for x in all_requests(D.NOTARY, {"organization": org})
             if (x.get("organization") or "") == org and (x.get("status") or {}).get("value") == status]
    if len(found) != int(n):
        raise Failure(f"{len(found)} requests of {org!r} in {status}, expected {n}")


@then(r'the request list of ' + USER + r' (includes|does not include) request "(\w+)"')
def list_includes(context, user, how, alias):
    ids = {x.get("id") for x in all_requests(user, {"organization": context.vars[alias + ".ORG"]})}
    if (context.vars[alias] in ids) != (how == "includes"):
        raise Failure(f"the list of {user} {how} {alias} is false")


@then(r'request "(\w+)" no longer exists')
def gone(context, alias):
    r = call(D.NOTARY, "GET", request_url(context, alias))
    if r.status_code != 404:
        raise Failure(f"GET of deleted request {alias} answered {r.status_code}")
    if any(x.get("id") == context.vars[alias] for x in all_requests(D.NOTARY, {"organization": context.vars[alias + ".ORG"]})):
        raise Failure(f"deleted request {alias} is still listed")


@then(r'request "(\w+)" still exists')
def still_there(context, alias):
    ok(call(D.NOTARY, "GET", request_url(context, alias)))


@then(r'the comment "(.*)" on request "(\w+)" has author "(.*)"')
def comment_author(context, text, alias, author):
    text = R(context, text)
    for c in D.get_request(context, alias).get("comments", []):
        if c.get("content") == text:
            if c.get("author") != R(context, author):
                raise Failure(f"comment author is {c.get('author')!r}, expected {author!r}")
            return
    raise Failure(f"comment {text!r} not found on {alias}")


@then(r'request "(\w+)" (has|does not have) the comment "(.*)"')
def has_comment_check(context, alias, how, text):
    text = R(context, text)
    found = any(c.get("content") == text for c in D.get_request(context, alias).get("comments", []))
    if found != (how == "has"):
        raise Failure(f"request {alias} {how} comment {text!r} is false")


@then(r'the downloaded document equals the uploaded file')
def same_content(context):
    body = body_of(context)
    content = body.get("content")
    if content is None or base64.b64decode(content) != context.last_upload:
        raise Failure("the document content differs from the uploaded file")


# ================================================================ checks: validator calls

@then(r'the validator of rule "(.*)" was called with a client credentials token of onboarding-sa')
def validator_token(context, rule):
    calls = stubs.validator_calls(context, R(context, rule))
    if not calls:
        raise Failure(f"the validator of rule {rule} was not called")
    for c in calls:
        auth = (c.get("headers") or {}).get("Authorization") or ""
        auth = auth[0] if isinstance(auth, list) else auth
        if not auth.startswith("Bearer "):
            raise Failure(f"validator call without bearer token: {c.get('headers')}")
        cl = claims(auth[7:])
        client = cl.get("azp") or cl.get("client_id") or cl.get("clientId")
        if client != "onboarding-sa":
            raise Failure(f"validator token issued to {client!r}, expected onboarding-sa")


@then(r'the validator of rule "(.*)" was called (\d+) times?')
def validator_count(context, rule, n):
    calls = stubs.validator_calls(context, R(context, rule))
    if len(calls) != int(n):
        raise Failure(f"validator of {rule} was called {len(calls)} times, expected {n}")


@then(r'the validator of rule "(.*)" received the uploaded document')
def validator_body(context, rule):
    calls = stubs.validator_calls(context, R(context, rule))
    for c in calls:
        try:
            body = json.loads(c.get("body") or "{}")
        except ValueError:
            continue
        if body.get("documentContent") and base64.b64decode(body["documentContent"]) == context.last_upload \
                and body.get("documentName"):
            return
    raise Failure(f"no validator call of {rule} carried the uploaded document with documentName and documentContent")


@then(r'the Identity Provider received no deletion of participant "(.*)"')
def idp_no_delete(context, pid):
    pid = R(context, pid)
    found = stubs.admin("POST", "/requests/find", {"method": "DELETE", "urlPathPattern": f".*/participants/{pid}.*"})
    if found.get("requests"):
        raise Failure(f"the Identity Provider was asked to delete participant {pid}")


@then(r'the Identity Provider received a participant creation for request "(\w+)"')
def idp_created(context, alias):
    """D17: approval creates the participant at the Identity Provider (createParticipant, POST .../participants,
    ParticipantRequest with organization and contactEmail). Exactly one creation carries this organisation."""
    org = context.vars[alias + ".ORG"]
    found = stubs.admin("POST", "/requests/find", {
        "method": "POST", "urlPathPattern": ".*/participants",
        "bodyPatterns": [{"matchesJsonPath": {"expression": "$.organization", "equalTo": org}}]})
    n = len(found.get("requests", []))
    if n != 1:
        raise Failure(f"expected one participant creation for {org!r} at the Identity Provider, found {n}")


# ================================================================ checks: e-mails (Mailpit)

def _recipients(context, who, alias):
    """D20: the applicant is mailed at the e-mail of the applicant snapshot (the account e-mail), not the
    organisation contact e-mail."""
    if who == "the applicant":
        return [user_email(context.owners[alias])]
    return [user_email(who)]


def _mail_blob(m, subject=False):
    import html as _html
    parts = [m.get("Text") or "", m.get("HTML") or ""] + ([m.get("Subject") or ""] if subject else [])
    return _html.unescape("\n".join(parts))


def _wait_request_mail(context, who, alias, subject="", body=""):
    """Waits for an e-mail to the recipients of D20 that carries the run id. D20 binds the subject pattern only for
    the NOTARY e-mail; for the applicant the match is by recipient and body. The organisation name must appear in
    the body (D20 binding part)."""
    org = context.vars[alias + ".ORG"]
    subject, body = R(context, subject), R(context, body)
    rec = _recipients(context, who, alias)

    def match(m):
        to = [a.get("Address", "").lower() for a in m.get("To") or []]
        return any(r in to for r in rec) and subject.lower() in (m.get("Subject") or "").lower() \
            and body.lower() in _mail_blob(m).lower()
    context.mail = D.wait_mail(context.rid, None, match)
    if org.lower() not in _mail_blob(context.mail).lower():
        raise Failure(f"the e-mail body does not name the organisation {org}")


@then(r'(the applicant|notary1|both1) receives an e-mail about request "(\w+)"')
def mail_any(context, who, alias):
    _wait_request_mail(context, who, alias)


@then(r'(the applicant|notary1|both1) receives an e-mail about request "(\w+)" whose subject contains "(.*)"')
def mail_received(context, who, alias, subject):
    _wait_request_mail(context, who, alias, subject=subject)


@then(r'(the applicant|notary1|both1) receives an e-mail about request "(\w+)" whose body contains "(.*)"')
def mail_received_body(context, who, alias, body):
    _wait_request_mail(context, who, alias, body=body)


@then(r'the e-mail (contains|does not contain) "(.*)"')
def mail_contains(context, how, text):
    text = R(context, text)
    blob = (context.mail.get("Text") or "") + "\n" + (context.mail.get("HTML") or "") + "\n" + (context.mail.get("Subject") or "")
    if (text.lower() in blob.lower()) != (how == "contains"):
        raise Failure(f"the e-mail {how} {text!r} is false: {blob[:600]}")


@then(r'the e-mail names the creation date of request "(\w+)"')
def mail_date(context, alias):
    created = str(D.get_request(context, alias).get("creationTimestamp") or "")
    day = created[:10]
    blob = (context.mail.get("Text") or "") + (context.mail.get("HTML") or "")
    y, m, d = day.split("-") if day.count("-") == 2 else ("", "", "")
    candidates = [day, f"{d}/{m}/{y}", f"{d}.{m}.{y}", f"{d}-{m}-{y}", f"{m}/{d}/{y}"]
    if not day or not any(c in blob for c in candidates):
        raise Failure(f"the e-mail does not name the creation date {day}: {blob[:500]}")


@then(r'the e-mail links to request "(\w+)"')
def mail_link(context, alias):
    blob = (context.mail.get("Text") or "") + (context.mail.get("HTML") or "")
    if context.vars[alias] not in blob:
        raise Failure("the e-mail has no link with the request id")


@then(r'the e-mail HTML shows "(.*)" escaped')
def mail_escaped(context, text):
    text = R(context, text)
    import html as _html
    html = context.mail.get("HTML") or ""
    if not html:
        raise Failure("the e-mail has no HTML part, so the escaping of inserted values cannot be shown")
    if text in html:
        raise Failure(f"the e-mail HTML holds {text!r} unescaped")
    if _html.escape(text, quote=False) not in html and _html.escape(text) not in html:
        raise Failure(f"the e-mail HTML does not show {text!r} in escaped form")


@then(r'no e-mail about request "(\w+)" reaches (the applicant|notary1)')
def no_mail_any(context, alias, who):
    """Any e-mail to the recipient that carries the run id counts (subjects of applicant e-mails are free, D20)."""
    rec = _recipients(context, who, alias)
    time.sleep(min(C.MAIL_WAIT, 15))
    for m in D.mails(context.rid):
        to = [a.get("Address", "").lower() for a in m.get("To") or []]
        if any(r in to for r in rec):
            raise Failure(f"unexpected e-mail {m.get('Subject')!r}")


@then(r'no e-mail about request "(\w+)" whose subject contains "(.*)" reaches (the applicant|notary1)')
def no_mail(context, alias, subject, who):
    rec = _recipients(context, who, alias)
    time.sleep(min(C.MAIL_WAIT, 15))
    for m in D.mails(context.rid):
        to = [a.get("Address", "").lower() for a in m.get("To") or []]
        if R(context, subject).lower() in (m.get("Subject") or "").lower() and any(r in to for r in rec):
            raise Failure(f"unexpected e-mail {m.get('Subject')!r}")


# ================================================================ checks: business log (LOGS_CMD)

def _log_values(obj):
    """Every scalar value of a parsed log line, as strings (nested objects included)."""
    out = []
    if isinstance(obj, dict):
        for v in obj.values():
            out += _log_values(v)
    elif isinstance(obj, list):
        for v in obj:
            out += _log_values(v)
    elif obj is not None:
        out.append(str(obj))
    return out


@then(r'a business log "(\w+)" is written for request "(\w+)"')
def log_written(context, operation, alias):
    rid = context.vars[alias]

    def pred(obj, line):
        return operation in _log_values(obj)
    context.log = D.wait_log(rid, pred)


@then(r'a business log "(\w+)" is written for request "(\w+)" from (\w+) to (\w+)')
def log_change(context, operation, alias, before, after):
    """D29: the operation value matches exactly; old and new status are separate values, in any key order."""
    rid = context.vars[alias]

    def pred(obj, line):
        vals = _log_values(obj)
        return operation in vals and before in vals and after in vals
    context.log = D.wait_log(rid, pred)


@then(r'that business log (contains|does not contain) "(.*)"')
def log_contains(context, how, text):
    text = R(context, text)
    line = context.log[1]
    if (text.lower() in line.lower()) != (how == "contains"):
        raise Failure(f"the business log {how} {text!r} is false: {line[:600]}")


@then(r"that business log has a logger and a trace id")
def log_structure(context):
    obj = context.log[0]
    flat = json.dumps(obj).lower()
    if "logger" not in flat:
        raise Failure(f"no logger key: {flat[:300]}")
    if "trace" not in flat:
        raise Failure(f"no trace id: {flat[:300]}")


@then(r"that business log names the applicant account of (\w+)")
def log_applicant(context, user):
    sub = claims(token(user)).get("sub")
    line = context.log[1]
    if sub not in line and user not in line:
        raise Failure(f"the log names neither the account id {sub} nor the user {user}")


@then(r"that business log names the user (\w+)")
def log_user(context, user):
    """SIMPL-32181: 'the identifier of the user'. The Keycloak sub or the username are both accepted."""
    sub = claims(token(user)).get("sub")
    vals = _log_values(context.log[0])
    if sub not in vals and user not in vals:
        raise Failure(f"the log names neither the account id {sub} nor the user {user}: {context.log[1][:400]}")


@then(r"that business log contains the date part of \"(.*)\"")
def log_date(context, stamp):
    day = R(context, stamp)[:10]
    if len(day) != 10 or day not in context.log[1]:
        raise Failure(f"the creation date {day} is not in {context.log[1][:400]}")


@then(r"that business log names the actor (USER|SYSTEM)")
def log_actor(context, actor):
    """D29: actorType is USER or SYSTEM. A value must equal it; a key name such as actorUsername does not count."""
    if actor not in [v.upper() for v in _log_values(context.log[0])]:
        raise Failure(f"no value {actor} in {context.log[1][:400]}")


# ================================================================ health (management port, D30)

HEALTH_PATHS = ("/actuator/health/readiness", "/actuator/health", "/health/readiness", "/health")


@then(r"the (main|store-down) backend reports (ready|not ready)")
def health(context, which, state):
    import requests
    base = C.MANAGEMENT_URL if which == "main" else C.STORE_DOWN_API_URL
    seen = []
    for p in HEALTH_PATHS:
        try:
            r = requests.get(base + p, timeout=C.HTTP_TIMEOUT)
        except requests.RequestException as e:
            seen.append(f"{p}: {e.__class__.__name__}")
            continue
        seen.append(f"{p}: {r.status_code}")
        if r.status_code == 404:
            continue
        up = r.status_code == 200 and '"UP"' in r.text.upper().replace(" ", "")
        if up == (state == "ready"):
            return
        raise Failure(f"{which} backend health {p}: {r.status_code} {r.text[:200]}")
    raise Failure(f"no health endpoint answered: {seen}")
