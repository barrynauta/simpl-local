"""Steps for validation, lifecycle, lists, notifications, documents and statistics."""
import hashlib
import io
import json
import re
import threading
import time
import uuid
import zipfile

from behave import given, when, then, use_step_matcher

import factory as f
import kafka_tail
from common_steps import ACTOR, ACTORS, RFC3339_Z, special, table_rows

use_step_matcher("re")


def user(actor):
    return ACTORS[actor]


# ------------------------------------------------------------ establishment
@when('the existence check runs')
def existence(context):
    context.response = f.search(context.r)


@when('the Provider creates the usage contract offer')
def create_offer(context):
    context.response = f.create(context.r)


@when('the Consumer side receives the usage contract offer')
def offer_arrives(context):
    context.response = f.receive_offer(context.r)


@when('the Consumer side receives an offer without "([^"]+)"')
def offer_without(context, names):
    body = f.offer_body(context.r)
    for name in names.split(","):
        body.pop(name.strip())
    context.response = f.receive_offer(context.r, body)


@when(ACTOR + ' decides "(ACCEPTED|REJECTED)" on the offer')
def ui_decide(context, actor, decision):
    context.response = f.decide(context.r, decision, user(actor))


@then('the Contract UI backend shows the offer with status "([A-Z]+)"')
def ui_status(context, status):
    body = f.expect(f.ui("GET", f"/contractOffers/{context.r.cn}"), 200).json()
    assert body["status"] == status, body


@then(r'within (\d+) seconds the Contract UI backend shows the offer with status "([A-Z]+)"')
def ui_status_within(context, seconds, status):
    def check():
        r = f.ui("GET", f"/contractOffers/{context.r.cn}")
        return r.status_code == 200 and r.json().get("status") == status
    assert f.poll(check, int(seconds)), f.ui("GET", f"/contractOffers/{context.r.cn}").text


@then('the Contract UI backend has no offer for the negotiation')
def ui_none(context):
    f.expect(f.ui("GET", f"/contractOffers/{context.r.cn}"), 404, "no offer stored")


@then('the offer list of the Contract UI backend shows the negotiation with status "([A-Z]+)"')
def ui_listed(context, status):
    # newest offers may be anywhere in the list: walk the pages
    page, found = 0, None
    while found is None:
        body = f.expect(f.ui("GET", "/contractOffers", params={"page": page, "size": 100}), 200).json()
        found = next((i for i in body["items"] if i.get("contractNegotiationId") == context.r.cn), None)
        page += 1
        if found is None and page * 100 >= body["totalItems"]:
            break
    assert found and found["status"] == status, found


@when(r'(\d+) seconds pass')
def wait(context, seconds):
    time.sleep(int(seconds))


@when('the usage contract status "([A-Z_]+)" is sent by the connector')
def send_status(context, status):
    context.response = f.patch_status(context.r, status)


@when('the Provider signing is requested')
def issue(context):
    context.response = f.issue(context.r, json=f.create_body(context.r))


@when('the Provider signing is requested without a body')
def issue_empty(context):
    context.response = f.issue(context.r)


@when('the Provider signing is requested for an unknown agreement')
def issue_unknown(context):
    context.r.agr = str(uuid.uuid4())
    context.response = f.issue(context.r)


# ------------------------------------------------------------ validation
@when('the (Consumer|Provider)-signed credential is submitted')
def submit(context, by):
    context.response = f.validate(context.r, by.lower())


@when('the (Consumer|Provider)-signed credential is submitted with defect "([^"]+)"')
def submit_defect(context, by, defect):
    context.response = f.validate(context.r, by.lower(), defect)


@when('the Provider-signed credential of a "(provider|federated)" issuer is submitted with defect "([^"]+)"')
def submit_issuer(context, who, defect):
    context.response = f.validate(context.r, "provider", defect, f.ISSUERS[who])


@when('the same credential is submitted again')
def resubmit(context):
    context.response = f.verify(context.r, context.r.extra["vc"])


@when('the (Consumer|Provider)-signed credential is submitted with correlation id')
def submit_correlated(context, by):
    context.memo["correlation"] = "corr-" + context.r.uid
    vc = f.credential(context.r, by.lower())
    context.r.extra["vc"] = vc
    context.response = f.verify(context.r, vc, {"X-Correlation-Id": context.memo["correlation"]})


@when('the (Consumer|Provider)-signed credential with an invalid signature is submitted with correlation id')
def submit_bad_correlated(context, by):
    context.memo["correlation"] = "corr-" + context.r.uid
    vc = f.defective_credential(context.r, by.lower(), "invalid-signature")
    context.r.extra["vc"] = vc
    context.response = f.verify(context.r, vc, {"X-Correlation-Id": context.memo["correlation"]})


@when('a credential without "([^"]+)" is submitted')
def submit_without(context, name):
    vc = f.credential(context.r, "consumer")
    del vc[name]
    context.response = f.verify(context.r, vc)


@when('a credential with an additional unknown member is submitted')
def submit_extra(context):
    vc = f.credential(context.r, "consumer")
    vc["somethingElse"] = {"a": 1}
    context.response = f.verify(context.r, vc)


@then('the validation is accepted')
def accepted_validation(context):
    f.expect(context.response, 200, "verification")
    body = context.response.json()
    assert body.get("contractNegotiationId") == context.r.cn and body.get("status") == "INITIATED", body
    assert "result" not in body and "validation" not in body, body


@then('the validation result becomes "(SUCCESS|FAILED|REJECTED)"')
def result_becomes(context, result):
    body = f.wait_validation(context.r, result, 12)
    assert RFC3339_Z.match(str(body["validation"].get("validatedAt"))), body
    if result == "SUCCESS":
        assert "rejectionReason" not in body["validation"], body


@then('the rejection reason is "([A-Z_]+)"')
def reason_is(context, reason):
    body = f.read(context.r)
    assert body["validation"]["rejectionReason"] == reason, body


@then('the validation detail is "([^"]+)"')
def validation_detail(context, detail):
    body = f.read(context.r)
    assert body["validation"].get("detail") == detail, body


@then('the wallet holds the (Provider|Consumer|received Provider)-signed credential of this negotiation')
def wallet_holds(context, which):
    def check():
        found = f.find_calls("wallet", r"/credentials$", context.r.cn)
        if which == "received Provider":
            return [c for c in found if context.r.extra["vc"]["id"] in c["raw"]]
        return found
    assert f.poll(check, 10), "wallet has no record for " + context.r.cn


@then('the expiration date equals the end of the signed usage contract')
def expiration(context):
    body = f.read(context.r)
    assert body.get("expirationDate", "")[:19] == context.r.extra["vc"]["validUntil"][:19], body


# ------------------------------------------------------------ files
@then('the agreement file holds the Provider credential')
def agreement_file(context):
    r = f.expect(f.cm("GET", f"/agreements/{context.r.agr}/file"), 200)
    assert r.headers["Content-Type"].startswith("application/json"), r.headers
    vc = r.json()
    assert vc["credentialSubject"]["contractNegotiationId"] == context.r.cn, vc
    assert vc["credentialSubject"]["contractAgreementId"] == context.r.agr, vc
    assert vc.get("proof"), vc
    context.memo["file"] = r.content


@then('the agreement file is served as text when text is asked for')
def agreement_file_text(context):
    r = f.expect(f.cm("GET", f"/agreements/{context.r.agr}/file", headers={"Accept": "text/plain"}), 200)
    assert r.headers["Content-Type"].startswith("text/plain"), r.headers
    assert r.content == context.memo["file"], r.text


# ------------------------------------------------------------ lifecycle
@when(ACTOR + ' performs the action "([A-Z_]+)" with reason "([^"]*)"')
def act(context, actor, name, reason):
    context.response = f.action(context.r, name, special(context, reason), user(actor))


@when(ACTOR + ' performs the action "([A-Z_]+)" without a reason')
def act_no_reason(context, actor, name):
    context.response = f.action(context.r, name, None, user(actor))


@when('the counter-party sends "([A-Z_]+)"')
def message(context, name):
    context.response = f.inbound(context.r, name)


@when('the counter-party sends "([A-Z_]+)" as message "([^"]+)"')
def message_named(context, name, label):
    ids = context.memo.setdefault("messages", {})
    body = ids.get(label) or f.message_body(context.r, name)
    ids[label] = body
    context.response = f.cm("POST", f"/usageContracts/{context.r.cn}/lifecycleMessages", json=body)


@when('a participant that is not the counter-party sends "([A-Z_]+)"')
def message_stranger(context, name):
    context.response = f.inbound(context.r, name, sender="did:web:stranger-" + context.r.uid)


def lifecycle_calls(context):
    return f.find_calls("counterparty", rf"/usageContracts/{re.escape(context.r.cn)}/lifecycleMessages$")


@then('the counter-party has received "([A-Z_]+)" with reason "([^"]*)"')
def forwarded(context, name, reason):
    found = f.poll(lambda: [c for c in lifecycle_calls(context) if c["body"].get("action") == name], 2)
    assert found, f"{name} not forwarded"
    body = found[-1]["body"]
    uuid.UUID(body["messageId"])
    assert RFC3339_Z.match(str(body.get("occurredAt"))), body
    assert body.get("senderId") == f.PARTICIPANT_ID, body
    assert found[-1]["headers"].get("x-api-key"), found[-1]["headers"]
    if reason:
        assert body.get("reason") == special(context, reason), body


@then('the counter-party has received no "([A-Z_]+)"')
def not_forwarded(context, name):
    time.sleep(2)
    found = [c for c in lifecycle_calls(context) if c["body"].get("action") == name]
    assert not found, found


@then('the counter-party received "([A-Z_]+)" twice with the same version 5 message id')
def same_message(context, name):
    found = f.poll(lambda: len([c for c in lifecycle_calls(context) if c["body"].get("action") == name]) >= 2, 2)
    assert found, lifecycle_calls(context)
    ids = [c["body"]["messageId"] for c in lifecycle_calls(context) if c["body"].get("action") == name]
    assert len(set(ids)) == 1 and uuid.UUID(ids[0]).version == 5, ids


# ------------------------------------------------------------ overview
def listing(context, params, actor="writer"):
    context.response = f.cm("GET", "/usageContracts", actor, params=params)


@when(ACTOR + ' lists usage contracts with')
def list_with(context, actor):
    listing(context, {k: special(context, v) for k, v in table_rows(context.table)}, user(actor))


@when(ACTOR + ' lists usage contracts filtered on "([^"]+)" with value "([^"]*)"')
def list_one(context, actor, name, value):
    listing(context, {name: special(context, value)}, user(actor))


@then('the list holds exactly this negotiation')
def only_this(context):
    body = f.expect(context.response, 200).json()
    assert [i["contractNegotiationId"] for i in body["items"]] == [context.r.cn], body
    assert body["totalItems"] == 1, body


@then('the list is empty')
def empty(context):
    body = f.expect(context.response, 200).json()
    assert body["items"] == [] and body["totalItems"] == 0, body
    assert body["page"] == 0 and body["size"] == 20, body


@then('the only list item shows')
def item_shows(context):
    body = f.expect(context.response, 200).json()
    assert len(body["items"]) == 1, body
    for name, value in table_rows(context.table):
        actual = f.field(body["items"][0], name)
        if value == "<absent>":
            assert actual is None, body
        elif value == "<date>":
            assert isinstance(actual, str) and RFC3339_Z.match(actual), f"{name}={actual}: {body}"
        else:
            assert str(actual) == special(context, value), f"{name}={actual}: {body}"


@then(r'the list has page (\d+) of size (\d+) with at most that many items')
def paged(context, page, size):
    body = f.expect(context.response, 200).json()
    assert (body["page"], body["size"]) == (int(page), int(size)), body
    assert len(body["items"]) <= int(size) and body["totalItems"] >= len(body["items"]), body


@then('the list is sorted by last update, newest first')
def sorted_desc(context):
    body = f.expect(context.response, 200).json()
    dates = [i["lastUpdatedDate"][:23].rstrip("Z") for i in body["items"]]
    norm = [d[:19] + "." + d[20:].ljust(3, "0") for d in dates]
    assert norm == sorted(norm, reverse=True), dates


@when('the writer asks the Contract UI backend for offers with "([^"]*)"')
def ui_query(context, query):
    context.response = f.ui("GET", "/contractOffers?" + query)


# ------------------------------------------------------------ billing
def billing(context, body, params=None):
    context.response = f.cm("POST", "/agreements/search", json=body, params=params)


@when('billing searches agreements of this negotiation by "([^"]+)"')
def billing_by(context, names):
    values = {"contractDefinitionId": context.r.definition, "assetId": context.r.asset,
              "providerId": context.r.provider, "consumerId": context.r.consumer}
    billing(context, {n.strip(): values[n.strip()] for n in names.split(",")})


@when('billing searches all agreements with "([^"]*)"')
def billing_all(context, query):
    params = dict(p.split("=") for p in query.split("&") if p)
    billing(context, {}, params)


@then('billing finds exactly this agreement')
def billing_found(context):
    body = f.expect(context.response, 200).json()
    assert [i["contractAgreementId"] for i in body["items"]] == [context.r.agr], body
    assert body["items"][0]["consumerId"] == context.r.consumer, body
    assert (body["page"], body["size"], body["totalItems"]) == (0, 20, 1), body


@then('billing finds nothing')
def billing_nothing(context):
    body = f.expect(context.response, 200).json()
    assert body["items"] == [] and body["totalItems"] == 0, body


@then('the agreements are sorted by agreement id')
def billing_sorted(context):
    ids = [i["contractAgreementId"] for i in f.expect(context.response, 200).json()["items"]]
    assert ids == sorted(ids), ids


# ------------------------------------------------------------ consent
@given('a contract consent assertion with status "([A-Z]+)" for this usage contract')
@when('the contract consent assertion is changed to "([A-Z]+)" in Consent Management')
def consent(context, status):
    context.memo.setdefault("assertion", "consent-" + context.r.uid)
    f.set_consent(context.r.cn, context.memo["assertion"], status)


@then('the details show the consent assertion with status "([A-Z]+)"')
def consent_shown(context, status):
    body = f.read(context.r)
    item = body.get("consentAssertion")
    assert item and item["status"] == status, body
    assert item["consentAssertionId"] == context.memo["assertion"], body
    assert item["manageUrl"].endswith("/consentAssertions/" + context.memo["assertion"]), body


@then('the details show no consent assertion')
def consent_absent(context):
    body = f.read(context.r)
    assert "consentAssertion" not in body, body
    assert "UPDATE_CONSENT" not in body.get("availableActions", []), body


# ------------------------------------------------------------ notifications (Kafka)
@given('the notification topic is watched')
def watch(context):
    context.memo["offsets"] = kafka_tail.mark()


@given('the participant directory knows the Consumer email address')
def participant(context):
    f.set_participant(context.r.consumer, context.r.email)


def emails(context, seconds):
    cn, email = context.r.cn, context.r.email
    return kafka_tail.read_since(context.memo["offsets"],
                                 lambda m: cn in m["raw"] or email in m["raw"], seconds)


@then('an email notification with reason "([A-Z_]+)" is published for the Consumer')
def email_published(context, reason):
    found = emails(context, 12)
    assert found, "no notification for " + context.r.cn
    assert len(found) == 1, found
    data, headers = found[0]["value"], found[0]["headers"]
    assert data["channel"] == "EMAIL" and data["to"] == [context.r.email] and data["cc"] == [], data
    assert data["subject"] == "Usage contract offer could not be validated", data
    assert data["message"] == (
        f"The signed usage contract offer for contract negotiation {context.r.cn} could not be "
        f"validated by the Provider. Reason: {reason}. The contract establishment cannot continue "
        "with this signed offer."), data
    context.memo["email_headers"] = headers


@then('the notification is a CloudEvent in binary mode')
def cloudevent(context):
    h = context.memo["email_headers"]
    assert h.get("ce_specversion") in ("1.0", "1.0.2"), h
    assert h.get("ce_source") == "contract-manager", h
    assert h.get("ce_type") == "eu.simpl.contract.notification.email.v1", h
    assert uuid.UUID(h.get("ce_id")).version == 7, h
    assert re.match(r"^\d{4}-\d\d-\d\dT", h.get("ce_time", "")), h
    content = h.get("content-type") or h.get("ce_datacontenttype") or ""
    assert content.startswith("application/json"), h


@then('the notification carries the correlation id of the submission')
def correlation_in_event(context):
    assert context.memo["email_headers"].get("ce_correlationid") == context.memo["correlation"], context.memo["email_headers"]


@then('the participant directory was asked for the Consumer')
def asked(context):
    assert f.poll(lambda: f.find_calls("participants", re.escape(context.r.consumer) + "$")
                  or f.find_calls("participants", "/participants/", context.r.consumer), 3)


@then('no email notification is published')
def no_email(context):
    found = emails(context, 5)
    assert not found, found


@then('no further email notification is published')
def one_email(context):
    time.sleep(3)
    assert len(emails(context, 1)) == 1, emails(context, 1)


# ------------------------------------------------------------ concurrency
@when('an accept is running while a slow VC Issuer holds it')
def slow_accept(context):
    context.changed_modes.add("vc-issuer")
    f.set_mode("vc-issuer", "TIMEOUT")
    box = {}
    thread = threading.Thread(target=lambda: box.update(r=f.cm(
        "PATCH", f"/contractOffers/{context.r.cn}/accept", "key:ui-backend")))
    thread.start()
    context.memo["thread"], context.memo["box"] = thread, box
    assert f.poll(lambda: f.find_calls("vc-issuer", r"/credentials$", context.r.cn), 4, 0.2), \
        "the accept never reached the VC Issuer"


@then('the running accept ends with status (500)')
def slow_done(context, status):
    context.memo["thread"].join(40)
    f.expect(context.memo["box"]["r"], int(status))


# ------------------------------------------------------------ documents
PDF = (b"%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n2 0 obj<</Type/Pages/Kids[]/Count 0>>endobj\n"
       b"trailer<</Root 1 0 R>>\n%%EOF\n")
DOCX_TYPE = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
PNG = b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR\x00\x00\x00\x01\x00\x00\x00\x01\x08\x06\x00\x00\x00\x1f\x15\xc4\x89"
MIB = 1024 * 1024


def docx():
    out = io.BytesIO()
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("[Content_Types].xml", '<?xml version="1.0"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>')
        z.writestr("_rels/.rels", '<?xml version="1.0"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>')
        z.writestr("word/document.xml", '<?xml version="1.0"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:t>Clause</w:t></w:r></w:p></w:body></w:document>')
    return out.getvalue()


def document(kind, uid):
    text = f"Contract clause {uid}\n".encode()
    return {"pdf": ("clause.pdf", PDF + b"%" + uid.encode(), "application/pdf"),
            "txt": ("clause.txt", text, "text/plain"),
            "docx": ("clause.docx", docx(), DOCX_TYPE),
            "png": ("image.png", PNG, "image/png"),
            "pdf-as-text": ("clause.txt", PDF, "text/plain"),
            "text-as-pdf": ("clause.pdf", text, "application/pdf"),
            "png-as-pdf": ("clause.pdf", PNG, "application/pdf"),
            "empty": ("empty.txt", b"", "text/plain"),
            "exactly-10MiB": ("big.txt", (b"clause " * (10 * MIB // 7 + 1))[:10 * MIB], "text/plain"),
            "over-10MiB": ("big.txt", (b"clause " * (10 * MIB // 7 + 2))[:10 * MIB + 1], "text/plain")}[kind]


@when(ACTOR + ' uploads a "([^"]+)" document')
def upload(context, actor, kind):
    part = document(kind, context.r.uid)
    context.memo["part"] = part
    context.response = f.cm("POST", "/contractClauseDocuments", user(actor), files={"file": part})


@when('the writer uploads without a file part')
def upload_no_part(context):
    context.response = f.cm("POST", "/contractClauseDocuments", "writer",
                            files={"other": ("a.txt", b"abc", "text/plain")})


@then('the document metadata matches the uploaded content')
def metadata(context):
    f.expect(context.response, 201)
    body = context.response.json()
    name, content, kind = context.memo["part"]
    assert set(body) == {"documentId", "documentName", "mediaType", "hash", "hashAlgorithm", "documentReference"}, body
    uuid.UUID(body["documentId"])
    assert body["documentName"] == name and body["mediaType"] == kind, body
    assert body["hash"] == hashlib.sha256(content).hexdigest(), body
    assert body["hashAlgorithm"] == "SHA-256", body
    assert body["documentReference"] == "/contract/v1/contractClauseDocuments/" + body["documentId"], body
    context.memo.setdefault("documents", []).append(body)


@then('the two uploads are different documents with the same hash')
def two_docs(context):
    a, b = context.memo["documents"][-2:]
    assert a["documentId"] != b["documentId"] and a["documentReference"] != b["documentReference"], (a, b)
    assert a["hash"] == b["hash"], (a, b)


@when('the writer tries to download the uploaded document')
def download(context):
    doc = context.memo["documents"][-1]["documentId"]
    context.response = f.cm("GET", "/contractClauseDocuments/" + doc, "writer")


# ------------------------------------------------------------ statistics
ORDER = ["INITIATED", "CREATED", "FINALIZING", "FINALIZED", "TERMINATED"]


def statistics():
    body = f.expect(f.cm("GET", "/reporting/contractStatistics", "key:monitoring"), 200).json()
    rows = body["usageContractsByStatus"]
    assert [x["status"] for x in rows] == ORDER, body
    assert all(isinstance(x["count"], int) and x["count"] >= 0 for x in rows), body
    assert RFC3339_Z.match(body["generatedDate"]), body
    return {x["status"]: x["count"] for x in rows}


@when('the statistics are read')
def stats_before(context):
    context.memo["stats"] = statistics()


@then(r'the statistics total has grown by (\d+)')
def total_grown(context, count):
    now = statistics()
    assert sum(now.values()) == sum(context.memo["stats"].values()) + int(count), (context.memo["stats"], now)


@then('the statistics count for "([A-Z]+)" has grown')
def grown(context, status):
    now = statistics()
    assert now[status] >= context.memo["stats"][status] + 1, (context.memo["stats"], now)


# ------------------------------------------------------------ platform
@when('health is asked from the (Contract Manager|Contract UI backend)')
def health(context, which):
    url = f.HEALTH_URL if which == "Contract Manager" else f.UI_HEALTH_URL
    context.response = f.request("GET", url, headers={"Origin": "http://elsewhere.test"})


@then('health is up without details')
def health_up(context):
    body = f.expect(context.response, 200).json()
    assert body["status"] == "UP", body
    def keys(value):
        if isinstance(value, dict):
            for key, item in value.items():
                yield key
                yield from keys(item)
        elif isinstance(value, list):
            for item in value:
                yield from keys(item)

    shown = {"details", "db", "diskSpace", "ssl"} & set(keys(body))
    assert not shown, f"health shows {shown}: {body}"
    groups = json.dumps({k: v for k, v in body.items() if k != "status"})
    assert "liveness" in groups and "readiness" in groups, body


@when('a browser of another origin reads the usage contracts')
def cross_origin(context):
    context.response = f.cm("GET", "/usageContracts", "writer", headers={"Origin": "http://elsewhere.test"})


@then('the connector call for this negotiation carries the correlation id "([^"]+)"')
def outgoing_correlation(context, value):
    value = f.fill(value, context.r)
    found = f.poll(lambda: f.find_calls("connector", re.escape(context.r.cn)), 10)
    assert found and all(c["headers"].get("x-correlation-id") == value for c in found), [c["headers"] for c in found or []]


@when('the existence check runs with correlation id "([^"]+)" and a trace context')
def traced(context, value):
    context.memo["trace"] = uuid.uuid4().hex
    context.response = f.cm("POST", f"/agreements/{context.r.cn}/search", json=f.search_body(context.r),
                            headers={"X-Correlation-Id": f.fill(value, context.r),
                                     "traceparent": f"00-{context.memo['trace']}-00f067aa0ba902b7-01"})


@then('the connector call for this negotiation carries the same trace')
def outgoing_trace(context):
    found = f.poll(lambda: f.find_calls("connector", re.escape(context.r.cn)), 10)
    assert found and context.memo["trace"] in str(found[0]["headers"].get("traceparent")), found


@then(r'the connector was tried at least (\d+) times with the notification')
def retried(context, count):
    def enough():
        return len(f.find_calls("connector", rf"/notifications/{re.escape(context.r.cn)}$")) >= int(count)
    assert f.poll(enough, 12), f.find_calls("connector", re.escape(context.r.cn))


# ------------------------------------------------------------ store down
@when(ACTOR + ' calls operation "([^"]+)" on the Contract Manager without its store')
def store_down(context, actor, op):
    method, service, path, builder, caller = f.OPERATIONS[op]
    kw = {}
    if builder:
        kw["json"] = builder(context.r)
    if op == "upload":
        kw["files"] = {"file": ("clause.txt", b"Contract clause\n", "text/plain")}
    context.response = f.request(method, f.STORE_DOWN_API_URL + f.fill(path, context.r),
                                 ACTORS[actor] or caller, **kw)


@then(r'the wallet was tried at least (\d+) times for this negotiation')
def wallet_tries(context, count):
    found = f.find_calls("wallet", r"/credentials$", context.r.cn)
    assert len(found) >= int(count), found


@when('the counter-party sends "([A-Z_]+)" dated with an offset')
def message_offset(context, name):
    body = f.message_body(context.r, name)
    body["occurredAt"] = body["occurredAt"].replace("Z", "+02:00")
    context.response = f.cm("POST", f"/usageContracts/{context.r.cn}/lifecycleMessages", json=body)


@then('the wallet has no record of the submitted credential')
def wallet_without(context):
    time.sleep(2)
    found = f.find_calls("wallet", r"/credentials$", context.r.extra["vc"]["id"])
    assert not found, found


@given('two offered usage contracts whose resource names share a tag')
def two_offers(context):
    tag = context.r.uid
    cns = []
    for letter in ("A", "B"):
        r = f.Record("CONSUMER")
        r.resource_name = f"Paging {tag} {letter}"
        f.expect(f.receive_offer(r), 200, "setup: receive offer")
        cns.append(r.cn)
    context.memo["tag"], context.memo["cns"] = f"Paging {tag}", sorted(cns)


@then('pages 0 and 1 of size 1 of the overview filtered on the tag hold one of the two each')
def two_pages(context):
    seen = []
    for page in (0, 1):
        body = f.expect(f.cm("GET", "/usageContracts", "writer",
                             params={"resourceName": context.memo["tag"], "page": page, "size": 1}), 200).json()
        assert (body["page"], body["size"], body["totalItems"], len(body["items"])) == (page, 1, 2, 1), body
        seen.append(body["items"][0]["contractNegotiationId"])
    assert sorted(seen) == context.memo["cns"], seen


@when('billing searches by the matching consumerId and a wrong "([A-Za-z]+)"')
def billing_wrong(context, name):
    billing(context, {"consumerId": context.r.consumer, name: "other-" + context.r.uid})


@given('two active Provider usage contracts of the same Consumer')
def two_active(context):
    first = f.provider_record("active")
    second = f.provider_record("active", {"consumer": first.consumer})
    context.r = first
    context.memo["agreements"] = sorted([first.agr, second.agr])


@then('pages 0 and 1 of size 1 of the agreement search hold one of the two each in order')
def billing_pages(context):
    seen = []
    for page in (0, 1):
        body = f.expect(f.cm("POST", "/agreements/search", json={"consumerId": context.r.consumer},
                             params={"page": page, "size": 1}), 200).json()
        assert (body["page"], body["size"], body["totalItems"], len(body["items"])) == (page, 1, 2, 1), body
        seen.append(body["items"][0]["contractAgreementId"])
    assert seen == context.memo["agreements"], seen


@then('the wallet record is the same credential as the agreement file')
def wallet_equals_file(context):
    vc = json.loads(context.memo["file"])

    def same(value):
        if isinstance(value, str) and value.lstrip().startswith("{"):
            try:
                value = json.loads(value)
            except ValueError:
                return False
        if isinstance(value, dict):
            if all(value.get(k) == vc.get(k) for k in ("id", "credentialSubject", "proof")):
                return True
            return any(same(v) for v in value.values())
        return isinstance(value, list) and any(same(v) for v in value)

    found = f.find_calls("wallet", r"/credentials$", context.r.cn)
    assert any(same(c["body"]) for c in found), (vc, [c["body"] for c in found])
