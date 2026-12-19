"""Lifecycle actions, overview and details, consent, statistics, documents, and the store-down backend."""
import time
import uuid

from behave import given, then, use_step_matcher, when

import flows
import sf

use_step_matcher("re")


# ---------------------------------------------------------------- lifecycle

@given(r"a usage contract on the (?P<side>Provider|Consumer) side in lifecycle state (?P<state>[A-Z_]+)")
def step_state(context, side, state):
    context.k = flows.lifecycle(side.upper(), state)


@given(r"another usage contract on the Provider side in lifecycle state (?P<state>[A-Z_]+)")
def step_other_state(context, state):
    context.memo["first"] = flows.lifecycle("PROVIDER", state)


@given(r"an active usage contract on the (?P<side>Provider|Consumer) side")
def step_active(context, side):
    context.k = flows.lifecycle(side.upper(), "ACTIVE")


@when(r"the (?P<user>user|cm-reader|cm-norole) performs (?P<name>[A-Z_]+)")
def step_action(context, user, name):
    context.memo["sent_mark"] = len(lifecycle_messages(context))
    context.memo["before"] = flows.read(context.k)
    context.r = flows.action(context.k, name, user="cm-writer" if user == "user" else user)


@when(r"the user performs (?P<name>[A-Z_]+) without a reason")
def step_action_no_reason(context, name):
    context.memo["sent_mark"] = len(lifecycle_messages(context))
    context.memo["before"] = flows.read(context.k)
    context.r = flows.action(context.k, name, reason=None)


@when(r"the user performs (?P<name>[A-Z_]+) with the reason (?P<kind>.+)")
def step_action_reason(context, name, kind):
    context.memo["sent_mark"] = len(lifecycle_messages(context))
    reason = {"<blank>": "   ", "<empty>": "", "<1000 chars>": "r" * 1000, "<1001 chars>": "r" * 1001,
              "<control character>": "bad\u0007reason", "<two lines>": "line one\nline two",
              "<markup>": "<script>alert(1)</script> & \"quotes\""}.get(kind, kind)
    context.memo["reason"] = reason
    context.memo["before"] = flows.read(context.k)
    context.r = flows.action(context.k, name, reason=reason)


@when(r"the user sends an action with (?P<field>\w+) set to (?P<value>\S+)")
def step_action_field(context, field, value):
    context.memo["sent_mark"] = len(lifecycle_messages(context))
    context.memo["before"] = flows.read(context.k)
    body = {"action": "SUSPEND", "reason": "r", field: value}
    context.r = sf.cm("POST", f"/usageContracts/{context.k.cnid}/actions", user="cm-writer", json=body)


@when(r"the user performs an action on an unknown usage contract")
def step_action_unknown(context):
    context.r = flows.action(flows.Contract("PROVIDER"), "SUSPEND")


@then(r"the answer is the usage contract with lifecycle status (?P<life>[A-Z]+) and process status (?P<proc>[A-Z_]+)")
def step_answer_state(context, life, proc):
    sf.expect(context.r, 200, "lifecycle")
    body = context.r.json()
    assert body.get("contractNegotiationId") == context.k.cnid, body
    assert (body.get("lifecycleStatus"), body.get("processStatus")) == (life, proc), body


@then(r"the usage contract is unchanged")
def step_unchanged(context):
    time.sleep(1)
    after = flows.read(context.k)
    before = context.memo["before"]
    for f in ("lifecycleStatus", "processStatus", "establishmentStatus", "lastUpdatedDate", "lastRequest"):
        assert after.get(f) == before.get(f), f"{f} changed: {before.get(f)} -> {after.get(f)}"


def lifecycle_messages(context):
    return sf.calls("counterparty", "POST", rf"/usageContracts/{context.k.cnid}/lifecycleMessages$")


@then(r"the counter-party received the action (?P<name>[A-Z_]+)")
def step_forwarded(context, name):
    sf.poll(lambda: any(c["body"].get("action") == name for c in lifecycle_messages(context)), 3)
    found = [c for c in lifecycle_messages(context) if c["body"].get("action") == name]
    assert found, f"counter-party did not receive {name}: {lifecycle_messages(context)}"
    body = found[-1]["body"]
    uuid.UUID(body["messageId"])
    assert body.get("senderId") == sf.SELF_ID, body
    assert sf.is_utc_datetime(body.get("occurredAt")), body
    if name not in ("ACCEPT_REVOCATION", "REACTIVATE"):
        assert body.get("reason") == f"Reason for {name}", body


@then(r"the counter-party received nothing new")
def step_nothing_new(context):
    time.sleep(2)
    new = lifecycle_messages(context)[context.memo["sent_mark"]:]
    assert not new, f"a refused action was forwarded: {[c['body'] for c in new]}"


@then(r"the counter-party received no action (?P<name>[A-Z_]+)")
def step_not_forwarded(context, name):
    time.sleep(2)
    assert not [c for c in lifecycle_messages(context) if c["body"].get("action") == name]


@then(r"the call to the counter-party used its own key and no inbound key")
def step_own_key(context):
    found = lifecycle_messages(context)
    assert found, "no lifecycle message"
    inbound = {v for k, v in sf.KEYS.items() if k != "wrong"}
    for c in sf.journal("counterparty"):
        sent = set(c["headers"].values())
        assert not inbound & {str(s) for s in sent}, f"an inbound key was sent: {c['headers']}"
    assert found[-1]["headers"].get("x-api-key") == sf.COUNTERPARTY_KEY, found[-1]["headers"]


@then(r"both attempts carried the same version 5 messageId")
def step_same_id(context):
    ids = [c["body"]["messageId"] for c in lifecycle_messages(context) if c["body"].get("action") == "SUSPEND"]
    assert len(ids) == 2, f"expected two SUSPEND messages: {ids}"
    assert ids[0] == ids[1] and uuid.UUID(ids[0]).version == 5, ids


@then(r"the two SUSPEND messages carry different version 5 messageIds")
def step_different_ids(context):
    sf.poll(lambda: len([c for c in lifecycle_messages(context) if c["body"].get("action") == "SUSPEND"]) >= 2, 3)
    ids = [c["body"]["messageId"] for c in lifecycle_messages(context) if c["body"].get("action") == "SUSPEND"]
    assert len(ids) == 2, f"expected two SUSPEND messages: {ids}"
    assert ids[0] != ids[1] and all(uuid.UUID(i).version == 5 for i in ids), ids


@when(r"the counter-party sends (?P<name>[A-Z_]+)")
def step_message(context, name):
    context.memo["before"] = flows.read(context.k)
    context.memo["message_id"] = str(uuid.uuid4())
    context.memo["message_name"] = name
    context.r = flows.message(context.k, name, message_id=context.memo["message_id"])


@when(r"the counter-party sends (?P<name>[A-Z_]+) with the reason (?P<kind><1001 chars>|<control character>)")
def step_message_reason(context, name, kind):
    reason = {"<1001 chars>": "r" * 1001, "<control character>": "bad\u0007reason"}[kind]
    context.memo["before"] = flows.read(context.k)
    context.r = flows.message(context.k, name, reason=reason)


@when(r"the counter-party sends (?P<name>[A-Z_]+) dated with a \+02:00 offset")
def step_message_offset(context, name):
    context.r = sf.cm("POST", f"/usageContracts/{context.k.cnid}/lifecycleMessages", key="connector",
                      json={"messageId": str(uuid.uuid4()), "action": name, "reason": "r",
                            "occurredAt": sf.iso_offset(0), "senderId": context.k.counterparty})


@when(r"the counter-party sends the same message again")
def step_message_again(context):
    context.memo["before"] = flows.read(context.k)
    context.r = flows.message(context.k, context.memo["message_name"], message_id=context.memo["message_id"])


@when(r"a participant that is not the counter-party sends (?P<name>[A-Z_]+)")
def step_message_stranger(context, name):
    context.memo["before"] = flows.read(context.k)
    context.r = flows.message(context.k, name, sender=f"did:web:{uuid.uuid4().hex[:8]}.stranger.test")


@when(r"a lifecycle message arrives without (?P<field>\w+)")
def step_message_missing(context, field):
    context.memo["before"] = flows.read(context.k)
    body = {"messageId": str(uuid.uuid4()), "action": "SUSPEND", "reason": "r", "occurredAt": sf.iso(),
            "senderId": context.k.counterparty}
    body.pop(field)
    context.r = sf.cm("POST", f"/usageContracts/{context.k.cnid}/lifecycleMessages", key="connector", json=body)


@when(r"a lifecycle message arrives for an unknown negotiation")
def step_message_unknown(context):
    context.r = flows.message(flows.Contract("CONSUMER"), "SUSPEND")


@then(r"the last request is (?P<name>[A-Z_]+) by (?P<by>SELF|COUNTERPARTY) with its reason")
def step_last_request(context, name, by):
    req = flows.read(context.k).get("lastRequest") or {}
    assert req.get("action") == name and req.get("requestedBy") == by, req
    assert req.get("reason") == (f"Reason for {name}" if by == "SELF" else f"Counter-party reason for {name}"), req
    assert sf.is_utc_datetime(req.get("requestedDate")), req


@then(r"the reason is read back unchanged")
def step_reason_back(context):
    assert flows.read(context.k)["lastRequest"]["reason"] == context.memo["reason"]


@then(r"the available actions for (?P<user>cm-writer|cm-reader) are (?P<actions>.+)")
def step_actions(context, user, actions):
    want = [] if actions == "none" else sorted(a.strip() for a in actions.split(","))
    body = sf.expect(flows.details(context.k, user), 200, "details").json()
    assert sorted(body.get("availableActions") or []) == want, f"availableActions: {body}"


@then(r"the agreement data of the connector shows lifecycle status (?P<life>[A-Z]+)")
def step_connector_life(context, life):
    r = sf.expect(sf.cm("GET", context.k.agreement_path(), key="connector"), 200, "agreement")
    assert r.json().get("lifecycleStatus") == life, r.text


# ---------------------------------------------------------------- overview and details

@when(r"(?P<user>cm-writer|cm-reader) reads the details")
def step_details(context, user):
    context.r = flows.details(context.k, user)


@when(r"the user reads the details of an unknown usage contract")
def step_details_unknown(context):
    context.r = flows.details(flows.Contract("CONSUMER"))


@then(r"the details show the (?P<side>Consumer|Provider)-side usage contract with all its identifiers and names")
def step_details_full(context, side):
    sf.expect(context.r, 200, "details")
    b, k = context.r.json(), context.k
    wanted = {"contractNegotiationId": k.cnid, "side": side.upper(), "contractAgreementId": k.caid,
              "resourceDescriptionId": k.asset, "resourceName": k.resource_name, "consumerId": k.consumer,
              "consumerName": k.consumer_name, "providerId": k.provider, "providerName": k.provider_name}
    for f, v in wanted.items():
        assert b.get(f) == v, f"{f}: {b}"
    assert b.get("lifecycleStatus") and b.get("processStatus") and b.get("establishmentStatus"), b
    assert sf.is_utc_datetime(b.get("createdDate")) and sf.is_utc_datetime(b.get("lastUpdatedDate")), b
    assert "assetId" not in b, b
    assert all(v is not None for v in b.values()), f"null values are sent: {b}"


def listing(user="cm-writer", **params):
    r = sf.expect(sf.cm("GET", "/usageContracts", user=user, params=params), 200, "list")
    body = r.json()
    assert set(body) >= {"items", "page", "size", "totalItems"}, body
    return body


@when(r"(?P<user>cm-writer|cm-reader) reads the overview filtered on (?P<filters>.+)")
def step_overview(context, user, filters):
    k = context.k
    values = {"contract negotiation id": ("contractNegotiationId", k.cnid),
              "resource name": ("resourceName", k.resource_name),
              "part of the resource name in upper case": ("resourceName", k.resource_name[4:].upper()),
              "provider name": ("providerName", k.provider_name),
              "part of the provider name in upper case": ("providerName", k.provider_name[4:].upper()),
              "lifecycle status PENDING": ("lifecycleStatus", "PENDING"),
              "lifecycle status ACTIVE": ("lifecycleStatus", "ACTIVE"),
              "process status NONE": ("processStatus", "NONE"),
              "process status ACCEPTED": ("processStatus", "ACCEPTED")}
    params = dict(values[f.strip()] for f in filters.split(","))
    context.memo["list"] = listing(user, **params)


@then(r"the overview holds (?P<count>exactly this usage contract|nothing)")
def step_overview_holds(context, count):
    body = context.memo["list"]
    if count == "nothing":
        assert body["items"] == [] and body["totalItems"] == 0, body
    else:
        assert body["totalItems"] == 1 and len(body["items"]) == 1, body
        assert body["items"][0]["contractNegotiationId"] == context.k.cnid, body


@then(r"the overview row shows lifecycle status (?P<life>[A-Z]+) and process status (?P<proc>[A-Z_]+)")
def step_overview_row(context, life, proc):
    body = listing(contractNegotiationId=context.k.cnid)
    assert body["totalItems"] == 1, body
    row = body["items"][0]
    assert (row.get("lifecycleStatus"), row.get("processStatus")) == (life, proc), row
    for f, v in {"resourceDescriptionId": context.k.asset, "resourceName": context.k.resource_name,
                 "consumerName": context.k.consumer_name, "providerName": context.k.provider_name}.items():
        assert row.get(f) == v, f"{f}: {row}"
    assert "consentAssertion" not in row, row


@when(r"the overview is read for a resource name nobody has")
def step_overview_empty(context):
    context.memo["list"] = listing(resourceName=sf.new_id("nothing"))


@when(r"the overview is read with (?P<name>\w+) set to (?P<value>\S+)")
def step_overview_param(context, name, value):
    context.r = sf.cm("GET", "/usageContracts", user="cm-writer", params={name: value})


@given(r"three usage contracts share a resource name")
def step_three(context):
    name = sf.new_id("Shared")
    context.memo["shared"] = name
    context.memo["three"] = []
    for _ in range(3):
        k = flows.Contract("PROVIDER")
        k.resource_name = name
        flows.provider_created(k)
        context.memo["three"].append(k)
        time.sleep(1.1)


@then(r"the overview pages them newest change first")
def step_pages(context):
    name = context.memo["shared"]
    newest = [k.cnid for k in reversed(context.memo["three"])]
    first = listing(resourceName=name, size=2)
    second = listing(resourceName=name, size=2, page=1)
    default = listing(resourceName=name)
    assert (first["page"], first["size"], first["totalItems"]) == (0, 2, 3), first
    assert [i["contractNegotiationId"] for i in first["items"] + second["items"]] == newest, (first, second)
    assert default["size"] == 20 and default["page"] == 0, default
    assert listing(resourceName=name, size=100)["totalItems"] == 3


# ---------------------------------------------------------------- consent

@given(r"a contract consent assertion with status (?P<status>[A-Z]+) is linked to the usage contract")
@when(r"the consent assertion is changed to (?P<status>[A-Z]+) in the consent manager")
def step_consent(context, status):
    context.memo.setdefault("assertion", "ca-" + uuid.uuid4().hex[:12])
    sf.stub_post("/consent/__consentAssertions", {"contractNegotiationId": context.k.cnid,
                                                   "consentAssertionId": context.memo["assertion"],
                                                   "status": status})


@then(r"the details show the consent assertion with status (?P<status>[A-Z]+) and its manage URL")
def step_consent_shown(context, status):
    body = flows.read(context.k)
    ca = body.get("consentAssertion")
    assert ca, f"no consentAssertion: {body}"
    ident = context.memo["assertion"]
    assert ca.get("consentAssertionId") == ident and ca.get("status") == status, ca
    assert ca.get("manageUrl") == f"{sf.CONSENT_UI_URL}/consentAssertions/{ident}", ca


@then(r"the overview row has no consent assertion")
def step_consent_not_listed(context):
    row = listing(contractNegotiationId=context.k.cnid)["items"][0]
    assert "consentAssertion" not in row, row


# ---------------------------------------------------------------- statistics

ORDER = ["INITIATED", "CREATED", "FINALIZING", "FINALIZED", "TERMINATED"]


def statistics():
    r = sf.expect(sf.cm("GET", "/reporting/contractStatistics", key="monitoring"), 200, "statistics")
    body = r.json()
    assert set(body) == {"usageContractsByStatus", "generatedDate"}, body
    assert sf.is_utc_datetime(body["generatedDate"]), body
    rows = body["usageContractsByStatus"]
    assert [x["status"] for x in rows] == ORDER, rows
    assert all(isinstance(x["count"], int) and x["count"] >= 0 for x in rows), rows
    return {x["status"]: x["count"] for x in rows}


@then(r"the statistics list the five establishment statuses with non-negative counts")
def step_statistics(context):
    statistics()


@then(r"one new usage contract raises the total by one and counts as INITIATED")
def step_statistics_count(context):
    before = statistics()
    flows.established("PROVIDER", "INITIATED")
    after = statistics()
    assert sum(after.values()) == sum(before.values()) + 1, (before, after)
    assert after["INITIATED"] >= 1, after


# ---------------------------------------------------------------- documents

def upload(context, content, media, name, user="cm-writer", part="file"):
    context.r = sf.cm("POST", "/contractClauseDocuments", user=user, files={part: (name, content, media)})
    return context.r


@when(r"the Provider uploads a (?P<kind>pdf|txt|docx) document")
def step_upload(context, kind):
    content = sf.document(kind, context.run_id)
    context.memo["upload"] = (content, sf.MEDIA[kind], f"clause-{context.run_id}.{kind}")
    upload(context, *context.memo["upload"])


@when(r"the Provider uploads the same document again")
def step_upload_again(context):
    context.memo["first_upload"] = context.r.json()
    upload(context, *context.memo["upload"])


@when(r"the Provider uploads another document with the same file name")
def step_upload_other(context):
    context.memo["first_upload"] = context.r.json()
    _, media, name = context.memo["upload"]
    content = sf.document("txt", context.run_id + " changed")
    context.memo["upload"] = (content, media, name)
    upload(context, content, media, name)


@then(r"the document metadata is returned for exactly the uploaded content")
def step_metadata(context):
    sf.expect(context.r, 201, "upload")
    content, media, name = context.memo["upload"]
    b = context.r.json()
    assert set(b) == {"documentId", "documentName", "mediaType", "hash", "hashAlgorithm", "documentReference"}, b
    uuid.UUID(b["documentId"])
    assert b["documentName"] == name and b["mediaType"] == media, b
    assert b["hash"] == sf.sha256_hex(content) and b["hashAlgorithm"] == "SHA-256", b
    assert b["documentReference"] == f"/contract/v1/contractClauseDocuments/{b['documentId']}", b
    assert context.run_id not in context.r.text.replace(name, ""), "the content is returned"


@then(r"it is a new document with its own id")
def step_new_document(context):
    sf.expect(context.r, 201, "upload")
    first, second = context.memo["first_upload"], context.r.json()
    assert first["documentId"] != second["documentId"], (first, second)
    assert first["documentReference"] != second["documentReference"], (first, second)


@when(r"the Provider uploads (?P<case>.+) as a contract clause document")
def step_upload_bad(context, case):
    mib10 = 10 * 1024 * 1024
    cases = {
        "a PNG image": (b"\x89PNG\r\n\x1a\n" + b"\0" * 64, "image/png", "a.png"),
        "text declared as PDF": (b"just some text\n", "application/pdf", "a.pdf"),
        "a PDF declared as text": (sf.document("pdf", context.run_id), "text/plain", "a.txt"),
        "a zip archive that is no document": (b"PK\x03\x04" + b"\0" * 64, "application/zip", "a.zip"),
        "an empty file": (b"", "text/plain", "empty.txt"),
        "a text file of 10 MiB and one byte": (b"a" * (mib10 + 1), "text/plain", "big.txt"),
        "a text file of exactly 10 MiB": (b"a" * mib10, "text/plain", "max.txt"),
    }
    content, media, name = cases[case]
    context.memo["upload"] = (content, media, name)
    upload(context, content, media, name)


@when(r"the Provider uploads a form without a file part")
def step_upload_no_part(context):
    upload(context, b"text", "text/plain", "a.txt", part="other")


@when(r"(?P<user>cm-reader|cm-norole) uploads a contract clause document")
def step_upload_role(context, user):
    upload(context, sf.document("txt", context.run_id), "text/plain", "a.txt", user=user)


# ---------------------------------------------------------------- store down

def down(method, path, **kwargs):
    return sf.call(method, sf.STORE_DOWN_API + path, **kwargs)


@when(r"the operation (?P<name>[a-z-]+) is called on the Contract Manager without its store")
def step_down(context, name):
    from ops import credentials_for, operation
    _, method, path, kwargs, caller = operation(context, name)
    context.r = down(method, path, **credentials_for(caller), **kwargs)
