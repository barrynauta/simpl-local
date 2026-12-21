"""One shared step library for the whole suite."""
import hashlib
import io
import json
import re
import time
import uuid
import zipfile

from behave import step

from lib import client, flows, kafka_util, ops, stubs, util
from lib import config as C
from lib import vc as vcmod

PROBLEM_PREFIX = "urn:problem-type:simpl:"


# ------------------------------------------------------------------ helpers

def resolve(ctx, s):
    """Every step parameter that may hold a placeholder passes through here."""
    if not isinstance(s, str):
        return s

    def rep(m):
        key = m.group(1)
        if key == "run":
            return util.RUN_ID
        if key == "PARTICIPANT_ID":
            return C.PARTICIPANT_ID
        if key == "COUNTERPARTY_ID":
            return C.COUNTERPARTY_ID
        if key == "uuid":
            return str(uuid.uuid4())
        if key == "now":
            return util.iso_in(0)
        mm = re.match(r"^(long|longid):(\d+)$", key)
        if mm:
            return ("a" if mm.group(1) == "longid" else "x") * int(mm.group(2))
        mm = re.match(r"^in:(-?\d+)$", key)
        if mm:
            return util.iso_in(int(mm.group(1)))
        mm = re.match(r"^([A-Za-z0-9_]+)\.([A-Za-z]+)$", key)
        if mm and mm.group(1) in ctx.recs:
            return str(ctx.recs[mm.group(1)][mm.group(2)])
        mm = re.match(r"^vc:([A-Za-z0-9_]+)$", key)
        if mm and mm.group(1) in ctx.vcs:
            return ctx.vcs[mm.group(1)]["id"]
        return m.group(0)

    return re.sub(r"\{([^{}]+)\}", rep, s)


def rec(ctx, name):
    if name not in ctx.recs:
        raise AssertionError("no usage contract named %r in this scenario" % name)
    return ctx.recs[name]


def fresh_mods():
    return {"headers": {}, "add": {}, "drop": [], "set": {}, "query": None, "pad": None,
            "content_type": None, "accept": None}


def perform(ctx, svc, method, path, caller, body=None, files=None, data=None, timeout=None):
    m = ctx.mods
    headers = dict(m["headers"])
    if m["content_type"]:
        headers["Content-Type"] = m["content_type"]
    if m["accept"]:
        headers["Accept"] = m["accept"]
    if isinstance(body, dict):
        body = dict(body)
        body.update(m["add"])
        body.update(m["set"])
        for k in m["drop"]:
            body.pop(k, None)
        if m["pad"]:
            body["padding"] = "x" * m["pad"]
    elif body is None and m["pad"]:
        body = {"padding": "x" * m["pad"]}
    if m["query"]:
        path = path + ("&" if "?" in path else "?") + m["query"]
    ctx.mods = fresh_mods()
    kw = {"headers": headers, "files": files, "data": data}
    if timeout:
        kw["timeout"] = timeout
    t0 = time.time()
    ctx.resp = client.request(svc, method, path, caller, json_body=body, **kw)
    ctx.elapsed = time.time() - t0
    ctx.last_caller = caller
    return ctx.resp


def jbody(ctx):
    r = ctx.resp
    assert r is not None, "no response yet"
    try:
        return r.json()
    except ValueError:
        raise AssertionError("response is not JSON (status %s): %s" % (r.status_code, r.text[:300]))


def same(actual, expected):
    if isinstance(actual, bool):
        return str(actual).lower() == str(expected).lower()
    if actual is None:
        return str(expected) in ("null", "None")
    return str(actual) == str(expected)


def stub_register_restore(ctx, stub):
    def undo():
        stubs.set_mode(stub, "OK")
    ctx.cleanups.append(undo)


def split_csv(s):
    return [x.strip() for x in s.split(",") if x.strip()]


def get_field(obj, path):
    found, val = util.lookup(obj, path)
    return found, val


def uc_get(ctx, name, caller="writer"):
    r = flows.get_uc(rec(ctx, name)["neg"], caller)
    ctx.resp = r
    return r


# ------------------------------------------------------------------ given: records

@step('a Provider-side usage contract "{name}" in state "{state}"')
def g_provider(ctx, name, state):
    ctx.recs[name] = flows.build_contract("PROVIDER", state)


@step('a Consumer-side usage contract "{name}" in state "{state}"')
def g_consumer(ctx, name, state):
    ctx.recs[name] = flows.build_contract("CONSUMER", state)


@step('an unused "{side}" usage contract "{name}"')
def g_unused(ctx, side, name):
    ctx.recs[name] = flows.new_rec(side)


@step('a second Provider-side contract "{name}" sharing consumer and resource with "{other}" in state "{state}"')
def g_second(ctx, name, other, state):
    o = rec(ctx, other)
    r = flows.new_rec("PROVIDER", cons=o["cons"], asset=o["asset"], prov=o["prov"])
    if state == "CREATED":
        flows.p_created(r)
    elif state == "INITIATED":
        flows.p_initiated(r)
    elif state == "SIGNED":
        flows.p_created(r)
        flows.p_signed(r)
    elif state != "UNUSED":
        raise ValueError(state)
    ctx.recs[name] = r


@step('a Provider-side usage contract "{name}" created with display names')
def g_named(ctx, name):
    r = flows.new_rec("PROVIDER")
    r["names"] = {"resourceName": "Resource %s" % util.RUN_ID, "providerName": "Provider %s" % util.RUN_ID,
                  "consumerName": "Consumer %s" % util.RUN_ID}
    flows.p_created(r, **r["names"])
    ctx.recs[name] = r


@step('a named Provider-side contract "{name}" with provider name "{pname}" and resource name "{rname}" in state '
       '"{state}"')
def g_named2(ctx, name, pname, rname, state):
    r = flows.new_rec("PROVIDER")
    pn, rn = resolve(ctx, pname), resolve(ctx, rname)
    names = {"providerName": pn, "resourceName": rn}
    r["names"] = names
    if state == "INITIATED":
        flows.p_initiated(r)
    else:
        flows.p_created(r, **names)
    ctx.recs[name] = r


@step('a Consumer-side usage contract "{name}" received with provider name "{pname}" and resource name "{rname}"')
def g_named3(ctx, name, pname, rname):
    r = flows.new_rec("CONSUMER")
    names = {"providerName": resolve(ctx, pname), "resourceName": resolve(ctx, rname)}
    r["names"] = names
    flows.c_received(r, **names)
    ctx.recs[name] = r


@step('a Consumer-side usage contract "{name}" received without optional fields')
def g_bare_consumer(ctx, name):
    r = flows.new_rec("CONSUMER")
    body = {"humanReadable": r["html"], "hash": r["hash"]}
    flows.expect(client.request("cm", "POST", "/contractOffers/" + r["neg"], "connector", json_body=body), 200,
                 "receive offer")
    ctx.recs[name] = r


# ------------------------------------------------------------------ given: stubs and neighbours

@step('the "{stub}" stub answers in mode "{mode}"')
def g_mode(ctx, stub, mode):
    stubs.set_mode(stub, mode)
    stub_register_restore(ctx, stub)
    ctx.breaker_wait = True


@step('the participant directory knows the email "{email}" for the consumer of "{name}"')
def g_participant(ctx, email, name):
    stubs.set_participant(rec(ctx, name)["cons"], resolve(ctx, email))


@step('Consent Management holds the assertion "{aid}" with status "{status}" for "{name}"')
def g_consent(ctx, aid, status, name):
    stubs.set_consent(rec(ctx, name)["neg"], resolve(ctx, aid), status)


@step('Consent Management changes the assertion "{aid}" to "{status}" for "{name}"')
def w_consent(ctx, aid, status, name):
    stubs.set_consent(rec(ctx, name)["neg"], resolve(ctx, aid), status)


@step('a signed usage contract offer "{vcname}" for "{name}"')
def g_vc_offer(ctx, vcname, name):
    ctx.vcs[vcname] = vcmod.consumer_vc(rec(ctx, name))


@step('a signed usage contract "{vcname}" for "{name}"')
def g_vc_contract(ctx, vcname, name):
    ctx.vcs[vcname] = vcmod.provider_vc(rec(ctx, name))


@step('the credential "{vcname}" is modified as "{spec}"')
def g_vc_modify(ctx, vcname, spec):
    vc = ctx.vcs[vcname]
    spec = resolve(ctx, spec)

    def val(v):
        return int(v[1:]) if v.startswith("#") else v

    if spec.startswith("drop.subject."):
        vc["credentialSubject"].pop(spec[len("drop.subject."):], None)
    elif spec.startswith("drop."):
        vc.pop(spec[len("drop."):], None)
    elif spec.startswith("subject."):
        f, v = spec[len("subject."):].split("=", 1)
        vc["credentialSubject"][f] = val(v)
    elif spec.startswith("issuer="):
        vc["issuer"] = spec.split("=", 1)[1]
    elif spec.startswith("validFrom=") or spec.startswith("validUntil="):
        k, v = spec.split("=", 1)
        vc[k] = util.iso_in(int(v))
    elif spec.startswith("type="):
        vc["type"] = spec.split("=", 1)[1]
    elif spec.startswith("raw."):
        k, v = spec[len("raw."):].split("=", 1)
        vc[k] = val(v)
    else:
        raise ValueError("unknown credential change " + spec)


@step('the Signer Service answers "{result}" for the credential "{vcname}"')
def g_signer(ctx, result, vcname):
    stubs.set_validation_result(ctx.vcs[vcname]["id"], result)


@step('the VC Issuer reports the credential "{vcname}" as "{status}"')
def g_issuer_status(ctx, status, vcname):
    stubs.set_credential_status(ctx.vcs[vcname]["id"], status)


# ------------------------------------------------------------------ request modifiers

@step('the next request has the header "{hname}" set to "{value}"')
def m_header(ctx, hname, value):
    ctx.mods["headers"][hname] = None if value == "<absent>" else resolve(ctx, value)


@step('the next request has the content type "{ct}"')
def m_ct(ctx, ct):
    ctx.mods["content_type"] = ct


@step('the next request accepts "{accept}"')
def m_accept(ctx, accept):
    ctx.mods["accept"] = accept


@step('the next request adds the body field "{field}" with the value "{value}"')
def m_add(ctx, field, value):
    ctx.mods["add"][field] = resolve(ctx, value)


@step('the next request sets the body field "{field}" to the JSON value {value}')
def m_set(ctx, field, value):
    ctx.mods["set"][field] = json.loads(resolve(ctx, value))


@step('the next request drops the body field "{field}"')
def m_drop(ctx, field):
    ctx.mods["drop"].append(field)


@step('the next request has the query "{query}"')
def m_query(ctx, query):
    ctx.mods["query"] = resolve(ctx, query)


@step('the next request body is padded with {n:d} bytes')
def m_pad(ctx, n):
    ctx.mods["pad"] = n


# ------------------------------------------------------------------ when: requests

@step('I call the operation "{op}" for "{name}" as "{caller}"')
def w_op(ctx, op, name, caller):
    r = rec(ctx, name)
    svc, method, path, _ = ops.target(op, r)
    perform(ctx, svc, method, path, caller, body=ops.body_for(op, r))


@step('on the store-down instance I call the operation "{op}" for "{name}" as "{caller}"')
def w_op_down(ctx, op, name, caller):
    r = rec(ctx, name)
    svc, method, path, _ = ops.target(op, r)
    perform(ctx, "down", method, path, caller, body=ops.body_for(op, r))


@step('I call with the method "{method}" the operation "{op}" for "{name}" as "{caller}"')
def w_op_method(ctx, op, name, method, caller):
    r = rec(ctx, name)
    svc, _, path, _ = ops.target(op, r)
    perform(ctx, svc, method, path, caller)


@step('I send "{method} {path}" to the service "{svc}" as "{caller}"')
def w_send(ctx, method, path, svc, caller):
    body = json.loads(resolve(ctx, ctx.text)) if ctx.text else None
    perform(ctx, svc, method, resolve(ctx, path), caller, body=body)


@step('"{caller}" submits the credential "{vcname}" for "{name}"')
def w_submit_vc(ctx, caller, vcname, name):
    perform(ctx, "cm", "PUT", "/verifications/" + rec(ctx, name)["neg"], caller, body=ctx.vcs[vcname])


@step('"{caller}" submits the JSON body {body} for "{name}" as a verification')
def w_submit_body(ctx, caller, body, name):
    perform(ctx, "cm", "PUT", "/verifications/" + rec(ctx, name)["neg"], caller, body=json.loads(resolve(ctx, body)))


@step('"{caller}" submits the raw verification text "{raw}" for "{name}"')
def w_submit_raw(ctx, caller, raw, name):
    perform(ctx, "cm", "PUT", "/verifications/" + rec(ctx, name)["neg"], caller, data=resolve(ctx, raw))


@step('the connector submits a valid signed usage contract offer for "{name}"')
def w_submit_valid(ctx, name):
    r = rec(ctx, name)
    perform(ctx, "cm", "PUT", "/verifications/" + r["neg"], "connector", body=vcmod.consumer_vc(r))


@step('the connector submits a valid signed usage contract for "{name}"')
def w_submit_valid_c(ctx, name):
    r = rec(ctx, name)
    perform(ctx, "cm", "PUT", "/verifications/" + r["neg"], "connector", body=vcmod.provider_vc(r))


@step('"{caller}" sets the offer "{name}" to "{op}" at the UI backend')
def w_ui_decide(ctx, caller, name, op):
    perform(ctx, "ui", "PATCH", "/contractOffers/%s/%s" % (rec(ctx, name)["neg"], op), caller)


@step('"{caller}" sets the offer "{name}" to "{op}" at the Contract Manager')
def w_cm_decide(ctx, caller, name, op):
    perform(ctx, "cm", "PATCH", "/contractOffers/%s/%s" % (rec(ctx, name)["neg"], op), caller)


@step('the connector sets the status of "{name}" to "{status}"')
def w_status(ctx, name, status):
    r = rec(ctx, name)
    perform(ctx, "cm", "PATCH", "/agreements/%s/definitions/%s/status" % (r["agr"], r["defn"]), "connector",
            body={"status": status})


@step('the connector issues the signed usage contract for "{name}"')
def w_issue(ctx, name):
    r = rec(ctx, name)
    perform(ctx, "cm", "POST", "/credentials/agreements/%s/definitions/%s/issue" % (r["agr"], r["defn"]),
            "connector")


@step('the connector reads the agreement of "{name}"')
def w_get_agreement(ctx, name):
    perform(ctx, "cm", "GET", "/agreements/" + rec(ctx, name)["agr"], "connector")


@step('the connector reads the file of "{name}"')
def w_get_file(ctx, name):
    perform(ctx, "cm", "GET", "/agreements/%s/file" % rec(ctx, name)["agr"], "connector")


@step('the connector runs the existence check for "{name}"')
def w_search(ctx, name):
    ctx.resp = flows.p_search(rec(ctx, name))


@step('the connector runs the existence check of "{name}" copying consumer and resource from "{other}"')
def w_search_other(ctx, name, other):
    o = rec(ctx, other)
    r = rec(ctx, name)
    r["cons"], r["asset"] = o["cons"], o["asset"]
    ctx.resp = flows.p_search(r)


@step('the connector creates the usage contract offer for "{name}"')
def w_create(ctx, name):
    perform(ctx, "cm", "POST", "/credentials/agreements/%s/definitions/%s/create" % (rec(ctx, name)["agr"],
                                                                                  rec(ctx, name)["defn"]),
            "connector", body=flows.create_body(rec(ctx, name)))


@step('the connector delivers the usage contract offer for "{name}"')
def w_deliver(ctx, name):
    r = rec(ctx, name)
    perform(ctx, "cm", "POST", "/contractOffers/" + r["neg"], "connector", body=flows.offer_body(r))


@step('"{caller}" performs the action "{act}" with the reason "{reason}" on "{name}"')
def w_action(ctx, caller, act, reason, name):
    r = rec(ctx, name)
    body = {"action": act}
    if reason == "<empty>":
        body["reason"] = ""
    elif reason == "<blank>":
        body["reason"] = "   "
    elif reason != "<none>":
        body["reason"] = resolve(ctx, reason)
    perform(ctx, "cm", "POST", "/usageContracts/%s/actions" % r["neg"], caller, body=body)


@step('the counter-party sends the action "{act}" with the reason "{reason}" for "{name}"')
def w_inbound(ctx, act, reason, name):
    r = rec(ctx, name)
    ctx.resp = flows.inbound(r, act, None if reason == "<none>" else resolve(ctx, reason))


@step('a message from "{sender}" brings the action "{act}" with the reason "{reason}" for "{name}"')
def w_inbound_sender(ctx, sender, act, reason, name):
    r = rec(ctx, name)
    ctx.resp = flows.inbound(r, act, None if reason == "<none>" else resolve(ctx, reason),
                             sender=resolve(ctx, sender))


@step('the counter-party sends the action "{act}" for "{name}" with the message id "{mid}"')
def w_inbound_mid(ctx, act, name, mid):
    r = rec(ctx, name)
    ctx.last_message_id = resolve(ctx, mid)
    ctx.resp = flows.inbound(r, act, "again", message_id=ctx.last_message_id)


@step('"{caller}" lists usage contracts with the query "{query}"')
def w_list(ctx, caller, query):
    path = "/usageContracts" + ("?" + resolve(ctx, query) if query not in ("", "<none>") else "")
    perform(ctx, "cm", "GET", path, caller)


@step('"{caller}" lists UI backend offers with the query "{query}"')
def w_ui_list(ctx, caller, query):
    path = "/contractOffers" + ("?" + resolve(ctx, query) if query not in ("", "<none>") else "")
    perform(ctx, "ui", "GET", path, caller)


@step('"{caller}" reads the usage contract "{name}"')
def w_read(ctx, caller, name):
    uc_get(ctx, name, caller)


@step('"{caller}" reads the UI backend offer "{name}"')
def w_ui_read(ctx, caller, name):
    perform(ctx, "ui", "GET", "/contractOffers/" + rec(ctx, name)["neg"], caller)


@step('"{caller}" reads the contract statistics')
def w_stats(ctx, caller):
    perform(ctx, "cm", "GET", "/reporting/contractStatistics", caller)


@step('the connector searches the active agreements with the body {body} and the query "{query}"')
def w_agreements_search(ctx, body, query):
    path = "/agreements/search" + ("?" + resolve(ctx, query) if query not in ("", "<none>") else "")
    perform(ctx, "cm", "POST", path, "connector", body=json.loads(resolve(ctx, body)))


@step('I wait {n:d} seconds')
def w_wait(ctx, n):
    time.sleep(n)


@step('I read the health of "{svc}" without credentials')
def w_health(ctx, svc):
    url = C.HEALTH_URL if svc == "cm" else C.UI_BACKEND_HEALTH_URL
    ctx.resp = client.request("cm", "GET", "", "noAuth", raw_url=url)


@step('I send a preflight request with an origin to the service "{svc}"')
def w_preflight(ctx, svc):
    ctx.resp = client.request(svc, "OPTIONS", "/usageContracts" if svc == "cm" else "/contractOffers", "noAuth",
                              headers={"Origin": "http://evil.test",
                                       "Access-Control-Request-Method": "GET"})


# --- documents

def _docx_bytes():
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w") as z:
        z.writestr("[Content_Types].xml",
                   '<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/'
                   '2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-'
                   'package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/>'
                   '<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-'
                   'officedocument.wordprocessingml.document.main+xml"/></Types>')
        z.writestr("_rels/.rels",
                   '<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/'
                   'package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/'
                   'officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>')
        z.writestr("word/document.xml",
                   '<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/'
                   'wordprocessingml/2006/main"><w:body><w:p><w:r><w:t>Clause %s</w:t></w:r></w:p></w:body>'
                   '</w:document>' % util.RUN_ID)
    return buf.getvalue()


def file_bytes(kind):
    tag = ("%s-%s" % (util.RUN_ID, uuid.uuid4().hex[:6])).encode()
    if kind == "pdf":
        return (b"%PDF-1.4\n1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n2 0 obj\n<< /Type /Pages /Kids [3 0 R] "
                b"/Count 1 >>\nendobj\n3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 200 200] >>\nendobj\n"
                b"trailer\n<< /Root 1 0 R >>\n% " + tag + b"\n%%EOF\n")
    if kind == "txt":
        return b"Contract clause text " + tag + b"\n"
    if kind == "docx":
        return _docx_bytes()
    if kind == "png":
        return (b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR\x00\x00\x00\x01\x00\x00\x00\x01\x08\x06\x00\x00\x00\x1f\x15"
                b"\xc4\x89\x00\x00\x00\rIDATx\x9cc\xf8\xff\xff?\x00\x05\xfe\x02\xfe\xa7\x9a\xe0\xc4\x00\x00\x00\x00"
                b"IEND\xaeB`\x82")
    if kind == "empty":
        return b""
    m = re.match(r"^text:(\d+)$", kind)
    if m:
        return b"a" * int(m.group(1))
    raise ValueError(kind)


@step('"{caller}" uploads the file "{filename}" declared as "{ctype}" with the content "{kind}"')
def w_upload(ctx, caller, filename, ctype, kind):
    data = file_bytes(kind)
    ctx.upload_bytes = data
    ctx.upload_name = resolve(ctx, filename)
    files = {"file": (ctx.upload_name, data, ctype)}
    perform(ctx, "cm", "POST", "/contractClauseDocuments", caller, files=files)


@step('"{caller}" uploads a multipart request without the part "file"')
def w_upload_nofile(ctx, caller):
    perform(ctx, "cm", "POST", "/contractClauseDocuments", caller,
            files={"other": ("other.txt", b"hello", "text/plain")})


@step('"{caller}" uploads the document "{filename}" with the content "{kind}" twice')
def w_upload_twice(ctx, caller, filename, kind):
    data = file_bytes(kind)
    ctx.uploads = []
    for _ in range(2):
        r = client.request("cm", "POST", "/contractClauseDocuments", caller,
                           files={"file": (filename, data, "text/plain" if kind == "txt" else "application/pdf")})
        ctx.uploads.append(r)
    ctx.upload_bytes = data
    ctx.resp = ctx.uploads[-1]


# ------------------------------------------------------------------ then: generic response checks

@step('the response status is {code:d}')
def t_status(ctx, code):
    r = ctx.resp
    assert r.status_code == code, "expected %s, got %s: %s" % (code, r.status_code, r.text[:600])


@step('the response status is one of "{codes}"')
def t_status_one(ctx, codes):
    r = ctx.resp
    allowed = [int(c) for c in split_csv(codes)]
    assert r.status_code in allowed, "expected one of %s, got %s: %s" % (allowed, r.status_code, r.text[:600])


@step('the response is a problem with status {code:d} and type "{ptype}"')
def t_problem(ctx, code, ptype):
    r = ctx.resp
    assert r.status_code == code, "expected %s, got %s: %s" % (code, r.status_code, r.text[:600])
    ct = r.headers.get("Content-Type", "")
    assert ct.startswith("application/problem+json"), "problem content type was %r" % ct
    b = jbody(ctx)
    assert b.get("type") == PROBLEM_PREFIX + ptype, "problem type was %r" % b.get("type")
    assert b.get("status") == code, "problem status field was %r" % b.get("status")
    for f in ("title", "detail", "instance", "correlationId"):
        assert b.get(f), "problem lacks %s: %s" % (f, b)
    if code == 401:
        assert b["detail"] == "Missing or invalid credentials", "401 detail was %r" % b["detail"]


@step('the problem names the invalid field "{field}"')
def t_problem_field(ctx, field):
    b = jbody(ctx)
    errs = b.get("errors")
    assert isinstance(errs, list) and errs, "400 problem has no errors list: %s" % b
    fields = [str(e.get("field")) for e in errs if isinstance(e, dict)]
    assert any(field == f or f.endswith("." + field) or f.endswith("/" + field) for f in fields), \
        "no error names %r, got %s" % (field, fields)
    for e in errs:
        assert e.get("message"), "error without message: %s" % e


@step('the problem detail is "{text}"')
def t_problem_detail(ctx, text):
    b = jbody(ctx)
    assert b.get("detail") == resolve(ctx, text), "detail was %r" % b.get("detail")


@step('the problem detail reveals no internals')
def t_no_internals(ctx):
    text = ctx.resp.text
    for bad in ("Exception", "java.", "org.springframework", "at com.", "stubs:8080", "jdbc", "SELECT ", "postgres",
                "Caused by"):
        assert bad not in text, "problem body reveals %r: %s" % (bad, text[:400])


@step('the response field "{path}" equals "{value}"')
def t_eq(ctx, path, value):
    found, actual = get_field(jbody(ctx), path)
    assert found, "field %s missing in %s" % (path, ctx.resp.text[:400])
    assert same(actual, resolve(ctx, value)), "field %s was %r, expected %r" % (path, actual, resolve(ctx, value))


@step('the response field "{path}" is present')
def t_present(ctx, path):
    found, _ = get_field(jbody(ctx), path)
    assert found, "field %s missing in %s" % (path, ctx.resp.text[:400])


@step('the response field "{path}" is absent')
def t_absent(ctx, path):
    found, _ = get_field(jbody(ctx), path)
    assert not found, "field %s should be absent: %s" % (path, ctx.resp.text[:400])


@step('the response field "{path}" matches "{regex}"')
def t_regex(ctx, path, regex):
    found, actual = get_field(jbody(ctx), path)
    assert found, "field %s missing" % path
    assert re.search(regex, str(actual)), "field %s was %r, expected to match %s" % (path, actual, regex)


@step('the response field "{path}" is a UTC date-time')
def t_datetime(ctx, path):
    found, actual = get_field(jbody(ctx), path)
    assert found, "field %s missing in %s" % (path, ctx.resp.text[:400])
    assert isinstance(actual, str) and util.RFC3339_Z.match(actual), "field %s was %r, not RFC 3339 UTC with Z" % (
        path, actual)


@step('the response field "{path}" is a UUID')
def t_uuid(ctx, path):
    found, actual = get_field(jbody(ctx), path)
    assert found and util.UUID_RE.match(str(actual)), "field %s was %r" % (path, actual)


@step('the response field "{path}" contains "{value}"')
def t_contains(ctx, path, value):
    found, actual = get_field(jbody(ctx), path)
    assert found, "field %s missing" % path
    v = resolve(ctx, value)
    assert (v in actual) if isinstance(actual, (list, str)) else False, "field %s was %r, lacks %r" % (path, actual, v)


@step('the response field "{path}" does not contain "{value}"')
def t_not_contains(ctx, path, value):
    found, actual = get_field(jbody(ctx), path)
    v = resolve(ctx, value)
    assert not found or v not in actual, "field %s was %r, should lack %r" % (path, actual, v)


@step('the response field "{path}" has {n:d} items')
def t_count(ctx, path, n):
    found, actual = get_field(jbody(ctx), path)
    assert found and isinstance(actual, list), "field %s is not a list: %r" % (path, actual)
    assert len(actual) == n, "field %s has %d items, expected %d" % (path, len(actual), n)


@step('the response field "{path}" is at least {n:d}')
def t_atleast(ctx, path, n):
    found, actual = get_field(jbody(ctx), path)
    assert found and isinstance(actual, (int, float)) and actual >= n, "field %s was %r" % (path, actual)


@step('the response body has exactly the fields "{csv}"')
def t_exact_fields(ctx, csv):
    b = jbody(ctx)
    assert sorted(b.keys()) == sorted(split_csv(csv)), "fields were %s" % sorted(b.keys())


@step('the response body has no null values')
def t_no_null(ctx):
    assert not util.has_null(jbody(ctx)), "body contains null: %s" % ctx.resp.text[:500]


@step('the response header "{hname}" starts with "{prefix}"')
def t_header_prefix(ctx, hname, prefix):
    v = ctx.resp.headers.get(hname)
    assert v is not None and v.lower().startswith(prefix.lower()), "header %s was %r" % (hname, v)


@step('the response header "{hname}" equals "{value}"')
def t_header_eq(ctx, hname, value):
    v = ctx.resp.headers.get(hname)
    assert v == resolve(ctx, value), "header %s was %r" % (hname, v)


@step('the response has no header "{hname}"')
def t_no_header(ctx, hname):
    assert hname not in ctx.resp.headers, "header %s present: %r" % (hname, ctx.resp.headers.get(hname))


@step('the response text equals the uploaded bytes')
def t_text_bytes(ctx):
    assert ctx.resp.content == ctx.upload_bytes


@step('the health response shows only the status and the groups')
def t_health_shape(ctx):
    b = jbody(ctx)
    assert b.get("status") in ("UP", "DOWN"), b
    assert "components" not in b and "details" not in b, "health shows component details: %s" % b
    assert "liveness" in b.get("groups", []) and "readiness" in b.get("groups", []), b


@step('the response carries no CORS headers')
def t_no_cors(ctx):
    for h in ctx.resp.headers:
        assert not h.lower().startswith("access-control-allow"), "CORS header %s present" % h


@step('the metrics are exposed in the Prometheus format')
def t_metrics(ctx):
    for caller in ("noAuth", "monitoring", "connector"):
        r = client.request("cm", "GET", "", caller, raw_url=C.HEALTH_URL.rsplit("/health", 1)[0] +
                           "/actuator/prometheus")
        if r.status_code == 200:
            assert "http_server_requests" in r.text, "no request metrics in the Prometheus output"
            return
    raise AssertionError("/actuator/prometheus did not answer 200 (last status %s)" % r.status_code)


# ------------------------------------------------------------------ then: usage contract reads

@step('the usage contract "{name}" reads "{field}" as "{value}"')
def t_uc_reads(ctx, name, field, value):
    r = uc_get(ctx, name)
    assert r.status_code == 200, "GET usage contract: %s %s" % (r.status_code, r.text[:300])
    found, actual = get_field(r.json(), field)
    assert found, "field %s missing in %s" % (field, r.text[:500])
    assert same(actual, resolve(ctx, value)), "%s was %r, expected %r" % (field, actual, resolve(ctx, value))


@step('the usage contract "{name}" soon reads "{field}" as "{value}"')
def t_uc_soon(ctx, name, field, value):
    exp = resolve(ctx, value)
    n = rec(ctx, name)["neg"]
    last = {}

    def fn():
        r = flows.get_uc(n)
        if r.status_code != 200:
            return None
        last["body"] = r.json()
        found, actual = get_field(r.json(), field)
        return found and same(actual, exp)

    try:
        util.poll(fn, desc="%s=%s" % (field, exp))
    except AssertionError:
        raise AssertionError("%s never read %r; last body %s" % (field, exp, json.dumps(last.get("body"))[:600]))
    ctx.resp = flows.get_uc(n)


@step('the usage contract "{name}" has no field "{field}"')
def t_uc_nofield(ctx, name, field):
    r = uc_get(ctx, name)
    assert r.status_code == 200
    found, actual = get_field(r.json(), field)
    assert not found, "field %s should be absent, was %r" % (field, actual)


@step('the usage contract "{name}" has the field "{field}" as a UTC date-time')
def t_uc_dt(ctx, name, field):
    r = uc_get(ctx, name)
    found, actual = get_field(r.json(), field)
    assert found and util.RFC3339_Z.match(str(actual)), "%s was %r" % (field, actual)


@step('the usage contract "{name}" is not stored')
def t_not_stored(ctx, name):
    r = client.request("cm", "GET", "/usageContracts?contractNegotiationId=" + rec(ctx, name)["neg"], "writer")
    assert r.status_code == 200, r.text[:300]
    assert r.json()["items"] == [], "usage contract is stored: %s" % r.text[:300]


@step('the usage contract "{name}" is stored')
def t_stored(ctx, name):
    r = client.request("cm", "GET", "/usageContracts?contractNegotiationId=" + rec(ctx, name)["neg"], "writer")
    assert r.status_code == 200 and len(r.json()["items"]) == 1, r.text[:300]


@step('the available actions of "{name}" for "{caller}" include "{csv}"')
def t_actions_in(ctx, name, caller, csv):
    r = uc_get(ctx, name, caller)
    assert r.status_code == 200, r.text[:300]
    acts = r.json().get("availableActions", [])
    for a in split_csv(csv):
        assert a in acts, "%s missing in availableActions %s" % (a, acts)


@step('the available actions of "{name}" for "{caller}" exclude "{csv}"')
def t_actions_out(ctx, name, caller, csv):
    r = uc_get(ctx, name, caller)
    assert r.status_code == 200, r.text[:300]
    acts = r.json().get("availableActions", [])
    for a in split_csv(csv):
        assert a not in acts, "%s present in availableActions %s" % (a, acts)


@step('the available actions of "{name}" for "{caller}" are empty')
def t_actions_empty(ctx, name, caller):
    r = uc_get(ctx, name, caller)
    assert r.status_code == 200, r.text[:300]
    assert r.json().get("availableActions", []) == [], r.json().get("availableActions")


@step('the list contains the usage contract "{name}"')
def t_list_has(ctx, name):
    neg = rec(ctx, name)["neg"]
    items = jbody(ctx)["items"]
    assert any(i.get("contractNegotiationId") == neg for i in items), "not in list: %s" % [
        i.get("contractNegotiationId") for i in items]


@step('the list does not contain the usage contract "{name}"')
def t_list_hasnt(ctx, name):
    neg = rec(ctx, name)["neg"]
    items = jbody(ctx)["items"]
    assert not any(i.get("contractNegotiationId") == neg for i in items), "unexpectedly in list"


@step('the list shows the usage contracts "{csv}" in this order')
def t_list_order(ctx, csv):
    expected = [rec(ctx, n)["neg"] for n in split_csv(csv)]
    got = [i["contractNegotiationId"] for i in jbody(ctx)["items"]]
    assert got == expected, "order was %s, expected %s" % (got, expected)


@step('the list item "{name}" has "{field}" equal to "{value}"')
def t_list_item(ctx, name, field, value):
    neg = rec(ctx, name)["neg"]
    for i in jbody(ctx)["items"]:
        if i.get("contractNegotiationId") == neg:
            found, actual = get_field(i, field)
            assert found and same(actual, resolve(ctx, value)), "%s was %r" % (field, actual)
            return
    raise AssertionError("usage contract not in the list")


@step('the UI backend offer "{name}" reads "{field}" as "{value}"')
def t_ui_reads(ctx, name, field, value):
    r = client.request("ui", "GET", "/contractOffers/" + rec(ctx, name)["neg"], "writer")
    ctx.resp = r
    assert r.status_code == 200, "%s %s" % (r.status_code, r.text[:300])
    found, actual = get_field(r.json(), field)
    assert found and same(actual, resolve(ctx, value)), "%s was %r" % (field, actual)


@step('the UI backend offer "{name}" soon reads "{field}" as "{value}" within {n:d} seconds')
def t_ui_soon(ctx, name, field, value, n):
    exp = resolve(ctx, value)
    neg = rec(ctx, name)["neg"]

    def fn():
        r = client.request("ui", "GET", "/contractOffers/" + neg, "writer")
        if r.status_code != 200:
            return None
        found, actual = get_field(r.json(), field)
        return found and same(actual, exp)

    util.poll(fn, timeout=n, interval=1.0, desc="UI offer %s=%s" % (field, exp))


@step('the UI backend offer "{name}" still reads "{field}" as "{value}" after {n:d} seconds')
def t_ui_still(ctx, name, field, value, n):
    time.sleep(n)
    t_ui_reads(ctx, name, field, value)


@step('the usage contract "{name}" soon reads "{field}" as "{value}" within {n:d} seconds')
def t_uc_soon_n(ctx, name, field, value, n):
    exp = resolve(ctx, value)
    neg = rec(ctx, name)["neg"]

    def fn():
        r = flows.get_uc(neg)
        if r.status_code != 200:
            return None
        found, actual = get_field(r.json(), field)
        return found and same(actual, exp)

    util.poll(fn, timeout=n, interval=1.0, desc="%s=%s" % (field, exp))


@step('the UI backend list shows "{name}" with the status "{status}"')
def t_ui_list_shows(ctx, name, status):
    neg = rec(ctx, name)["neg"]
    page = 0
    while page < 500:
        r = client.request("ui", "GET", "/contractOffers?page=%d&size=100" % page, "writer")
        assert r.status_code == 200, r.text[:300]
        b = r.json()
        for i in b["items"]:
            if i["contractNegotiationId"] == neg:
                assert i["status"] == status, "status was %r" % i["status"]
                return
        if (page + 1) * b["size"] >= b["totalItems"]:
            break
        page += 1
    raise AssertionError("offer not found in the UI backend list")


# ------------------------------------------------------------------ then: neighbours

def _poll_calls(fn, wait=5.0):
    """Journal entries may arrive a moment after the answer: poll up to `wait` seconds."""
    end = time.time() + wait
    while True:
        res = fn()
        if res:
            return res
        if time.time() >= end:
            return res
        time.sleep(0.3)


@step('the connector stub received the notification "{ntype}" for "{name}"')
def t_notif(ctx, ntype, name):
    neg = rec(ctx, name)["neg"]
    res = _poll_calls(lambda: stubs.notifications(neg, ntype), 8)
    assert res, "no %s notification for %s; got %s" % (ntype, neg, [e["type"] for e in stubs.notifications(neg)])
    ctx.last_notification = res[-1]


@step('the connector stub received the notification "{ntype}" for "{name}" within {n:d} seconds')
def t_notif_within(ctx, ntype, name, n):
    neg = rec(ctx, name)["neg"]
    res = _poll_calls(lambda: stubs.notifications(neg, ntype), n)
    assert res, "no %s notification for %s within %ss" % (ntype, neg, n)
    ctx.last_notification = res[-1]


@step('the connector stub received no notification "{ntype}" for "{name}"')
def t_no_notif(ctx, ntype, name):
    neg = rec(ctx, name)["neg"]
    time.sleep(2)
    res = stubs.notifications(neg, ntype)
    assert not res, "unexpected %s notification: %s" % (ntype, res[0]["body"])


@step('the connector stub received the notification "{ntype}" for "{name}" {n:d} times')
def t_notif_times(ctx, ntype, name, n):
    neg = rec(ctx, name)["neg"]
    time.sleep(2)
    res = stubs.notifications(neg, ntype)
    assert len(res) == n, "expected %d %s notifications, got %d" % (n, ntype, len(res))


@step('the connector stub received at least {n:d} attempts of the notification "{ntype}" for "{name}"')
def t_notif_attempts(ctx, n, ntype, name):
    neg = rec(ctx, name)["neg"]
    res = _poll_calls(lambda: len(stubs.notifications(neg, ntype)) >= n and stubs.notifications(neg, ntype), 14)
    assert res, "fewer than %d attempts of %s: %d" % (n, ntype, len(stubs.notifications(neg, ntype)))


@step('the notification payload field "{path}" equals "{value}"')
def t_notif_payload(ctx, path, value):
    found, actual = get_field(ctx.last_notification["payload"], path)
    assert found, "payload lacks %s: %s" % (path, ctx.last_notification["payload"])
    assert same(actual, resolve(ctx, value)), "payload %s was %r" % (path, actual)


@step('the notification payload field "{path}" is present')
def t_notif_payload_present(ctx, path):
    found, _ = get_field(ctx.last_notification["payload"] or {}, path)
    assert found, "payload lacks %s: %s" % (path, ctx.last_notification["payload"])


@step('the notification body field "{path}" equals "{value}"')
def t_notif_body(ctx, path, value):
    found, actual = get_field(ctx.last_notification["body"], path)
    assert found and same(actual, resolve(ctx, value)), "notification %s was %r" % (path, actual)


@step('the notification carries a UTC "occurredAt"')
def t_notif_time(ctx):
    v = ctx.last_notification["body"].get("occurredAt")
    assert isinstance(v, str) and util.RFC3339_Z.match(v), "occurredAt was %r" % v


@step('the connector stub received the "{value}" decision for "{name}"')
def t_signed(ctx, value, name):
    neg = rec(ctx, name)["neg"]
    res = _poll_calls(lambda: stubs.signed_calls(neg, value), 8)
    assert res, "no /signed/%s/%s call" % (neg, value)
    ctx.last_signed = res


@step('the connector stub received no "{value}" decision for "{name}"')
def t_no_signed(ctx, value, name):
    neg = rec(ctx, name)["neg"]
    time.sleep(1.5)
    assert not stubs.signed_calls(neg, value), "unexpected /signed/%s/%s call" % (neg, value)


@step('the connector stub received the "{value}" decision for "{name}" exactly {n:d} times')
def t_signed_n(ctx, value, name, n):
    neg = rec(ctx, name)["neg"]
    time.sleep(1.5)
    got = len(stubs.signed_calls(neg, value))
    assert got == n, "expected %d /signed/%s calls, got %d" % (n, value, got)


@step('the "{decision}" decision call carries no body')
def t_signed_nobody(ctx, decision):
    for e in ctx.last_signed:
        b = e["call"]["body"]
        assert b in (None, "", {}), "the /signed call has a body: %r" % (b,)


@step('the "{stub}" stub received at least {n:d} calls with the path ending "{suffix}"')
def t_stub_atleast(ctx, stub, n, suffix):
    sfx = resolve(ctx, suffix)
    res = _poll_calls(lambda: len([c for c in stubs.calls(stub) if c["path"].endswith(sfx)]) >= n, 6)
    got = [c["path"] for c in stubs.calls(stub)]
    assert res, "expected at least %d calls ending %r at %s, journal: %s" % (n, sfx, stub, got[:10])


@step('the "{stub}" stub received exactly {n:d} calls with the path ending "{suffix}"')
def t_stub_exact(ctx, stub, n, suffix):
    sfx = resolve(ctx, suffix)
    time.sleep(1.5)
    got = [c for c in stubs.calls(stub) if c["path"].endswith(sfx)]
    assert len(got) == n, "expected %d calls ending %r at %s, got %d" % (n, sfx, stub, len(got))


@step('the "{stub}" stub received no calls')
def t_stub_none(ctx, stub):
    time.sleep(1.5)
    got = stubs.calls(stub)
    assert not got, "unexpected calls at %s: %s" % (stub, [c["path"] for c in got][:5])


@step('the "{stub}" stub received calls that mention "{name}"')
def t_stub_mentions(ctx, stub, name):
    neg = rec(ctx, name)["neg"]
    res = _poll_calls(lambda: [c for c in stubs.calls(stub) if neg in json.dumps(c["raw"], default=str)], 6)
    assert res, "no call at %s mentions %s" % (stub, neg)


@step('the participant directory was asked for the consumer of "{name}"')
def t_directory_asked(ctx, name):
    # D20: the lookup is GET /participants/{consumerId}; it carries the consumer id, not the negotiation id
    cons = rec(ctx, name)["cons"]
    res = _poll_calls(lambda: [c for c in stubs.calls("participants") if c["path"].endswith("/participants/" + cons)], 6)
    assert res, "the participant directory was not asked for %s" % cons


@step('the "{stub}" stub received exactly {n:d} calls for "{name}" with the path ending "{suffix}"')
def t_stub_exact_for(ctx, stub, n, suffix, name):
    # only the calls of this usage contract: background work of earlier scenarios may reach the same stub
    sfx, r = resolve(ctx, suffix), rec(ctx, name)
    time.sleep(1.5)
    keys = [r["neg"]] + [r[k] for k in ("agr",) if r.get(k)]
    got = [c for c in stubs.calls(stub) if c["path"].endswith(sfx)
           and any(k in json.dumps(c["raw"], default=str) for k in keys)]
    assert len(got) == n, "expected %d calls ending %r at %s for %s, got %d" % (n, sfx, stub, name, len(got))


@step('the Consent Management stub was asked for the usage contract "{name}"')
def t_consent_asked(ctx, name):
    neg = rec(ctx, name)["neg"]
    res = _poll_calls(lambda: [c for c in stubs.calls("consent") if neg in json.dumps(c["raw"], default=str)], 6)
    assert res, "Consent Management was not asked for %s" % neg
    assert any("CONTRACT" in json.dumps(c["raw"], default=str) for c in res), "type=CONTRACT missing"


@step('the counter-party stub received the lifecycle message "{act}" for "{name}"')
def t_cp_msg(ctx, act, name):
    neg = rec(ctx, name)["neg"]
    res = _poll_calls(lambda: [c for c in stubs.lifecycle_messages(neg) if isinstance(c["body"], dict)
                               and c["body"].get("action") == act], 6)
    assert res, "no %s lifecycle message for %s" % (act, neg)
    ctx.last_cp = res[-1]


@step('the lifecycle message has the sender "{sender}" and a UUID version {v:d} message id')
def t_cp_fields(ctx, sender, v):
    b = ctx.last_cp["body"]
    assert b.get("senderId") == resolve(ctx, sender), "senderId was %r" % b.get("senderId")
    mid = str(b.get("messageId"))
    assert util.UUID_RE.match(mid) and mid[14] == str(v), "messageId %r is not a UUID v%d" % (mid, v)
    assert isinstance(b.get("occurredAt"), str) and util.RFC3339_Z.match(b["occurredAt"]), b.get("occurredAt")
    assert ctx.last_cp["headers"].get("x-api-key"), "no API key on the counter-party call"


@step('the lifecycle message carries the reason "{reason}"')
def t_cp_reason(ctx, reason):
    assert ctx.last_cp["body"].get("reason") == resolve(ctx, reason), ctx.last_cp["body"]


@step('the counter-party stub received no lifecycle message for "{name}"')
def t_cp_none(ctx, name):
    neg = rec(ctx, name)["neg"]
    time.sleep(1.5)
    assert not stubs.lifecycle_messages(neg), "unexpected lifecycle message"


@step('every lifecycle message for "{name}" has the same message id')
def t_cp_same(ctx, name):
    neg = rec(ctx, name)["neg"]
    msgs = _poll_calls(lambda: stubs.lifecycle_messages(neg), 6)
    ids = {m["body"].get("messageId") for m in msgs if isinstance(m["body"], dict)}
    assert msgs and len(ids) == 1, "message ids were %s" % ids


@step('the outgoing call for "{name}" to the "{stub}" stub carries the correlation id "{cid}"')
def t_corr_out(ctx, name, stub, cid):
    neg = rec(ctx, name)["neg"]
    want = resolve(ctx, cid)
    res = _poll_calls(lambda: [c for c in stubs.calls(stub) if neg in c["path"] or neg in json.dumps(
        c["raw"], default=str)], 6)
    assert res, "no outgoing call found"
    assert any(c["headers"].get("x-correlation-id") == want for c in res), \
        "headers were %s" % [c["headers"] for c in res][:2]


@step('the outgoing call for "{name}" to the "{stub}" stub carries the trace id "{tid}"')
def t_trace_out(ctx, name, stub, tid):
    neg = rec(ctx, name)["neg"]
    want = resolve(ctx, tid)
    res = _poll_calls(lambda: [c for c in stubs.calls(stub) if neg in c["path"]], 6)
    assert res, "no outgoing call found"
    assert any(want in (c["headers"].get("traceparent") or "") for c in res), \
        "traceparent was %s" % [c["headers"].get("traceparent") for c in res]


@step('the credential sent to the connector for "{name}" is a JSON object with a proof')
def t_cred_in_notif(ctx, name):
    cred = ctx.last_notification["payload"].get("credential")
    assert isinstance(cred, dict) and cred.get("proof") and cred.get("issuer"), "credential was %r" % (cred,)
    ctx.sent_credential = cred


@step('the stored credential of "{name}" equals the credential sent to the connector')
def t_cred_equal(ctx, name):
    r = flows.expect(client.request("cm", "GET", "/agreements/%s/file" % rec(ctx, name)["agr"], "connector"), 200)
    assert r.json() == ctx.last_notification["payload"]["credential"], "file differs from the notified credential"


@step('the wallet stub holds the credential sent to the connector')
def t_wallet_holds(ctx):
    cid = ctx.sent_credential.get("id")
    res = _poll_calls(lambda: [c for c in stubs.calls("wallet") if cid and cid in json.dumps(c["raw"], default=str)], 6)
    assert res, "the wallet stub has no call with the credential id %r" % cid


@step('the file response is the credential JSON with a proof')
def t_file_json(ctx):
    b = jbody(ctx)
    assert isinstance(b, dict) and b.get("proof") and b.get("credentialSubject"), b


# ------------------------------------------------------------------ then: Kafka (decision D20)

def _is_uuid7(s):
    return bool(util.UUID_RE.match(s)) and s[14] == "7" and s[19] in "89abAB"


@step('an email notification for "{name}" is published to "{email}" with the reason "{reason}"')
def t_email(ctx, name, email, reason):
    neg = rec(ctx, name)["neg"]
    msgs = kafka_util.find_messages(neg, timeout=12)
    assert msgs, "no message about %s on topic %s" % (neg, C.KAFKA_TOPIC)
    m = msgs[-1]
    h = m["headers"]
    assert _is_uuid7(h.get("ce_id", "")), "ce_id %r is not a UUID v7" % h.get("ce_id")
    assert h.get("ce_source") == "contract-manager", h.get("ce_source")
    assert h.get("ce_type") == "eu.simpl.contract.notification.email.v1", h.get("ce_type")
    assert h.get("ce_specversion") == "1.0", h.get("ce_specversion")
    assert h.get("ce_time"), "ce_time missing"
    assert h.get("ce_correlationid"), "ce_correlationid missing: %s" % h
    ctype = h.get("ce_datacontenttype") or h.get("content-type") or h.get("contentType") or ""
    assert ctype.startswith("application/json"), "content type was %r (headers %s)" % (ctype, h)
    d = m["value"]
    assert isinstance(d, dict), "data is not a JSON object: %r" % m["text"][:200]
    assert d.get("channel") == "EMAIL"
    assert d.get("to") == [resolve(ctx, email)], d.get("to")
    assert d.get("cc") == [], d.get("cc")
    assert d.get("subject") == "Usage contract offer could not be validated", d.get("subject")
    exp = ("The signed usage contract offer for contract negotiation %s could not be validated by the Provider. "
           "Reason: %s. The contract establishment cannot continue with this signed offer." % (neg, reason))
    assert d.get("message") == exp, "message was %r" % d.get("message")


@step('no email notification for "{name}" is published')
def t_no_email(ctx, name):
    # Limit: the check looks for about 10 s after the call. A producer that retries for up to 30 s (D20) and
    # publishes later is not seen.
    neg = rec(ctx, name)["neg"]
    time.sleep(4)
    msgs = kafka_util.find_messages(neg, timeout=6)
    assert not msgs, "unexpected message on the topic: %s" % msgs[0]["text"][:300]


@step('exactly {n:d} email notification for "{name}" is published')
def t_email_count(ctx, n, name):
    neg = rec(ctx, name)["neg"]
    time.sleep(2)
    msgs = kafka_util.find_messages(neg, timeout=6, min_count=n + 1)
    assert len(msgs) == n, "expected %d messages, got %d" % (n, len(msgs))


# ------------------------------------------------------------------ statistics

@step('I note the contract statistics')
def g_stats_before(ctx):
    r = flows.expect(client.request("cm", "GET", "/reporting/contractStatistics", "monitoring"), 200)
    ctx.stats_before = {e["status"]: e["count"] for e in r.json()["usageContractsByStatus"]}


@step('the statistic "{status}" changed by {n:d}')
def t_stats_delta(ctx, status, n):
    r = flows.expect(client.request("cm", "GET", "/reporting/contractStatistics", "monitoring"), 200)
    now = {e["status"]: e["count"] for e in r.json()["usageContractsByStatus"]}
    assert now[status] - ctx.stats_before[status] == n, "%s went from %s to %s, expected change %d" % (
        status, ctx.stats_before[status], now[status], n)


@step('the statistics list the five establishment statuses in order')
def t_stats_order(ctx):
    items = jbody(ctx)["usageContractsByStatus"]
    assert [i["status"] for i in items] == ["INITIATED", "CREATED", "FINALIZING", "FINALIZED", "TERMINATED"], items
    for i in items:
        assert isinstance(i["count"], int) and not isinstance(i["count"], bool) and i["count"] >= 0, i


# ------------------------------------------------------------------ documents

@step('the document metadata matches the uploaded file "{ctype}"')
def t_doc_meta(ctx, ctype):
    b = jbody(ctx)
    assert sorted(b.keys()) == sorted(["documentId", "documentName", "mediaType", "hash", "hashAlgorithm",
                                       "documentReference"]), sorted(b.keys())
    assert util.UUID_RE.match(b["documentId"])
    assert b["documentName"] == ctx.upload_name, b["documentName"]
    assert b["mediaType"] == ctype, b["mediaType"]
    assert b["hash"] == hashlib.sha256(ctx.upload_bytes).hexdigest(), "hash differs from the SHA-256 of the file"
    assert b["hashAlgorithm"] == "SHA-256"
    assert b["documentReference"] == "/contract/v1/contractClauseDocuments/" + b["documentId"], b["documentReference"]


@step('the two uploads have different document ids and the same hash')
def t_doc_twice(ctx):
    a, b = [r.json() for r in ctx.uploads]
    assert all(r.status_code == 201 for r in ctx.uploads), [r.text[:200] for r in ctx.uploads]
    assert a["documentId"] != b["documentId"], "the second upload reused the document id"
    assert a["hash"] == b["hash"]
    assert a["documentReference"] != b["documentReference"]


# ------------------------------------------------------------------ misc

@step('every response field named "{field}" in the items equals "{value}"')
def t_items_all(ctx, field, value):
    items = jbody(ctx)["items"]
    assert items, "no items"
    for i in items:
        found, actual = get_field(i, field)
        assert found and same(actual, resolve(ctx, value)), "item %s had %s=%r" % (i.get("contractNegotiationId"),
                                                                                  field, actual)


@step('the items are sorted by "{field}" {direction}')
def t_sorted(ctx, field, direction):
    vals = [i[field] for i in jbody(ctx)["items"]]
    assert vals == sorted(vals, reverse=(direction == "descending")), "not sorted %s: %s" % (direction, vals)


@step('the outgoing connector call for "{name}" was made within {n:d} seconds of the answer')
def t_noop(ctx, name, n):
    neg = rec(ctx, name)["neg"]
    assert _poll_calls(lambda: stubs.connector_events(neg), n)


@step('the response has the header "{hname}"')
def t_has_header(ctx, hname):
    assert ctx.resp.headers.get(hname), "header %s missing" % hname


# ------------------------------------------------------------------ extra request steps (distinct wording)

@step('I send the JSON body {body} with "{method} {path}" to the service "{svc}" as "{caller}"')
def w_send_json(ctx, body, method, path, svc, caller):
    perform(ctx, svc, method, resolve(ctx, path), caller, body=json.loads(resolve(ctx, body)))


@step('I send the raw text "{raw}" with "{method} {path}" to the service "{svc}" as "{caller}"')
def w_send_rawtext(ctx, raw, method, path, svc, caller):
    perform(ctx, svc, method, resolve(ctx, path), caller, data=resolve(ctx, raw))


@step('I hold an access token of "{user}" that has expired')
def g_expired(ctx, user):
    ctx.expired_token = client.token(user, fresh=True)
    time.sleep(66)  # access token lifespan is 60 seconds (decision E2)


@step('I send "{method} {path}" to the service "{svc}" with the expired token')
def w_expired(ctx, method, path, svc):
    ctx.resp = client.request(svc, method, path, "noAuth", headers={"Authorization": "Bearer " + ctx.expired_token})


@step('the human-readable version of "{name}" is "{html}"')
def g_html(ctx, name, html):
    r = rec(ctx, name)
    r["html"] = resolve(ctx, html)
    r["hash"] = util.sha256_hex(r["html"])


@step('the usage contract "{name}" uses the agreement id of "{other}"')
def g_same_agr(ctx, name, other):
    rec(ctx, name)["agr"] = rec(ctx, other)["agr"]


@step('the usage contract "{name}" has a new agreement id')
def g_new_agr(ctx, name):
    rec(ctx, name)["agr"] = str(uuid.uuid4())


@step('the UI backend already holds a presentation for "{name}"')
def g_ui_has(ctx, name):
    r = rec(ctx, name)
    flows.expect(client.request("ui", "POST", "/contractOffers/" + r["neg"], "uiKey",
                                json_body={"humanReadable": r["html"], "hash": r["hash"]}), 201, "UI POST")


@step('the stub journals are cleared')
def g_clear_journals(ctx):
    stubs.reset_all()


@step('the response is not a server error')
def t_not_5xx(ctx):
    assert ctx.resp.status_code < 500, "server error %s: %s" % (ctx.resp.status_code, ctx.resp.text[:300])


@step('the usage contract "{name}" has the field "{field}" as a text')
def t_uc_text(ctx, name, field):
    r = uc_get(ctx, name)
    found, actual = get_field(r.json(), field)
    assert found and isinstance(actual, str), "%s was %r" % (field, actual)


@step('the usage contract "{name}" expires about {secs:d} seconds from now')
def t_uc_expires(ctx, name, secs):
    r = uc_get(ctx, name)
    found, actual = get_field(r.json(), "expirationDate")
    assert found, "expirationDate missing"
    delta = (util.parse_dt(actual) - util.now_utc()).total_seconds()
    assert abs(delta - secs) < 120, "expirationDate is %s seconds away, expected about %s" % (delta, secs)


@step('a "{side}" usage contract "{name}" in the state "{state}"')
def g_side_state(ctx, side, name, state):
    ctx.recs[name] = flows.build_contract(side, state)


@step('the list {verb} the usage contract "{name}"')
def t_list_verb(ctx, verb, name):
    neg = rec(ctx, name)["neg"]
    present = any(i.get("contractNegotiationId") == neg for i in jbody(ctx)["items"])
    if verb == "contains":
        assert present, "usage contract not in the list"
    elif verb == "does not contain":
        assert not present, "usage contract unexpectedly in the list"
    else:
        raise AssertionError("unknown verb " + verb)


@step('the usage contract "{name}" is unchanged in the state "{state}"')
def t_unchanged(ctx, name, state):
    life, proc = state.split("/")
    r = flows.get_uc(rec(ctx, name)["neg"])
    assert r.status_code == 200, r.text[:300]
    b = r.json()
    assert b.get("lifecycleStatus") == life and b.get("processStatus") == proc, \
        "state is %s/%s, expected %s" % (b.get("lifecycleStatus"), b.get("processStatus"), state)


@step('the connector reads the lifecycle status of "{name}" as "{value}"')
def t_agreement_life(ctx, name, value):
    r = client.request("cm", "GET", "/agreements/" + rec(ctx, name)["agr"], "connector")
    assert r.status_code == 200, r.text[:300]
    assert r.json().get("lifecycleStatus") == value, r.json()


@step('the counter-party repeats the last message for "{name}"')
def w_inbound_repeat(ctx, name):
    ctx.resp = flows.inbound(rec(ctx, name), "SUSPEND", "again", message_id=ctx.last_message_id)


@step('the usage contract "{name}" is made active')
def g_make_active(ctx, name):
    r = rec(ctx, name)
    flows.p_created(r)
    flows.p_signed(r)
    flows.expect(flows.p_confirm(r), 200)
    flows.wait_field(r["neg"], "lifecycleStatus", "ACTIVE")


@step('the agreement items are sorted by contractAgreementId ascending')
def t_agr_sorted(ctx):
    ids = [i["contractAgreementId"] for i in jbody(ctx)["items"]]
    assert ids == sorted(ids), "items are not sorted ascending: %s" % ids


@step('another Provider-side contract "{name}" of the provider of "{other}" in state "{state}"')
def g_same_provider(ctx, name, other, state):
    o = rec(ctx, other)
    r = flows.new_rec("PROVIDER", prov=o["prov"])
    if state == "ACTIVE":
        flows.p_active(r)
    elif state == "CREATED":
        flows.p_created(r)
    else:
        raise ValueError(state)
    ctx.recs[name] = r


@step('the response took less than {n:d} seconds')
def t_elapsed(ctx, n):
    assert ctx.elapsed < n, "the call took %.1f seconds" % ctx.elapsed


@step('the "{stub}" stub is set back to mode "{mode}"')
def w_mode_back(ctx, stub, mode):
    stubs.set_mode(stub, mode)


@step('the connector stub is asked to answer in mode "{mode}" until the scenario ends')
def g_connector_mode(ctx, mode):
    stubs.set_mode("connector", mode)
    stub_register_restore(ctx, "connector")


@step('"{caller}" performs the action "{act}" with the reason "{reason}" on "{name}" {n:d} times')
def w_action_many(ctx, caller, act, reason, name, n):
    r = rec(ctx, name)
    codes = []
    for _ in range(n):
        resp = client.request("cm", "POST", "/usageContracts/%s/actions" % r["neg"], caller,
                              json_body={"action": act, "reason": resolve(ctx, reason)})
        codes.append(resp.status_code)
    ctx.codes = codes


@step('every one of those calls answered {code:d}')
def t_all_codes(ctx, code):
    assert all(c == code for c in ctx.codes), "status codes were %s" % ctx.codes


@step('I note the number of calls to the "{stub}" stub')
def g_note_calls(ctx, stub):
    time.sleep(1.0)
    ctx.noted_calls = len(stubs.calls(stub))


@step('the "{stub}" stub received no further calls')
def t_no_further(ctx, stub):
    time.sleep(1.5)
    now = len(stubs.calls(stub))
    assert now == ctx.noted_calls, "the stub received %d further calls: the circuit breaker did not stay open" % (
        now - ctx.noted_calls)


@step('a decision "{op}" is started on "{name}" in the background')
def w_bg_decide(ctx, op, name):
    import threading
    r = rec(ctx, name)
    ctx.bg = {}

    def run():
        ctx.bg["resp"] = client.request("cm", "PATCH", "/contractOffers/%s/%s" % (r["neg"], op), "uiBackend")

    t = threading.Thread(target=run)
    t.start()
    ctx.bg_thread = t


@step('the background decision ended with status {code:d}')
def t_bg_status(ctx, code):
    ctx.bg_thread.join(timeout=40)
    resp = ctx.bg.get("resp")
    assert resp is not None and resp.status_code == code, "background status was %s" % (
        resp.status_code if resp is not None else None)


@step('the human-readable version of "{name}" is a table of {n:d} bytes')
def g_html_size(ctx, name, n):
    r = rec(ctx, name)
    r["html"] = "<p>" + "a" * (n - 7) + "</p>"
    r["hash"] = util.sha256_hex(r["html"])
    assert len(r["html"].encode()) == n


@step('the usage contract "{name}" has an asset id of {n:d} characters')
def g_long_asset(ctx, name, n):
    rec(ctx, name)["asset"] = "a" * n


@step('the Provider-side usage contract "{name}" created with a negotiation id of {n:d} characters')
def g_long_neg(ctx, name, n):
    # unique per run: a fixed id is found again by the rerun, already ended by the establishment timeout
    base = str(uuid.uuid4())
    r = flows.new_rec("PROVIDER", neg=(base + "n" * n)[:n])
    ctx.recs[name] = r


@step('on the store-down instance I upload a clause document as "{caller}"')
def w_upload_down(ctx, caller):
    data = file_bytes("txt")
    ctx.resp = client.request("down", "POST", "/contractClauseDocuments", caller,
                              files={"file": ("down-%s.txt" % util.RUN_ID, data, "text/plain")})


def _stat_change(ctx, status):
    r = flows.expect(client.request("cm", "GET", "/reporting/contractStatistics", "monitoring"), 200)
    now = {e["status"]: e["count"] for e in r.json()["usageContractsByStatus"]}
    return now[status] - ctx.stats_before[status]


@step('the statistic "{status}" changed by at least {n:d}')
def t_stats_at_least(ctx, status, n):
    # The schedulers may end older records at any time, so only the direction of the own change is checked.
    d = _stat_change(ctx, status)
    assert d >= n, "%s changed by %d, expected at least %d" % (status, d, n)


@step('the statistic "{status}" changed by at most {n:d}')
def t_stats_at_most(ctx, status, n):
    d = _stat_change(ctx, status)
    assert d <= n, "%s changed by %d, expected at most %d" % (status, d, n)
