"""Existence check, offer creation and receipt, decisions, validation, signing, storage, timeouts."""
import json
import threading
import time
import uuid

from behave import given, then, use_step_matcher, when

import flows
import sf
from ops import assert_problem, operation, perform

use_step_matcher("re")


def resolve(context, value):
    """Turns a placeholder of a scenario table into the value to send."""
    k = context.k
    special = {
        "<129 chars>": "a" * 129, "<256 chars>": "n" * 256, "<257 chars>": "n" * 257,
        "<257 char participant>": "did:web:" + "p" * 249,
        "<256 char participant>": ("did:web:" + uuid.uuid4().hex + ".example" + "p" * 256)[:256],
        "<dotted participant>": f"did:web:{uuid.uuid4().hex[:8]}.participant.example.org%3A8443",
        "<uppercase hash>": k.hash.upper() if k else None,
        "<wrong hash>": sf.sha256_hex("something else"),
        "<md5 hash>": "8743b52063cd84097a65d1633f5c74f5",
        "<1 MiB>": "<p>" + "a" * (1024 * 1024 - 7) + "</p>",
        "<over 1 MiB>": "<p>" + "a" * (1024 * 1024 - 6) + "</p>",
    }
    return special.get(value, value)


def altered(context, body, field, value):
    body = dict(body)
    if value == "<missing>":
        body.pop(field, None)
    else:
        body[field] = resolve(context, value)
        if field == "humanReadable":
            body["hash"] = sf.sha256_hex(body[field])
    return body


# ---------------------------------------------------------------- givens

@given(r"a new negotiation on the (?P<side>Provider|Consumer) side")
def step_new(context, side):
    context.k = flows.Contract(side.upper())


@given(r"a (?P<side>Provider|Consumer)-side usage contract in establishment status (?P<status>[A-Z]+)")
def step_established(context, side, status):
    context.k = flows.established(side.upper(), status)


@given(r"another (?P<side>Provider|Consumer)-side usage contract in establishment status (?P<status>[A-Z]+)")
def step_another(context, side, status):
    context.memo["first"] = flows.established(side.upper(), status)


@given(r"a second negotiation for the same Consumer and resource on the Provider side")
def step_second(context):
    first = context.memo.get("first") or context.k
    context.memo["first"] = first
    k = flows.Contract("PROVIDER")
    k.asset, k.consumer = first.asset, first.consumer
    k.html = sf.html_for(k.asset)
    k.hash = sf.sha256_hex(k.html)
    context.k = k


# ---------------------------------------------------------------- existence check

@when(r"the connector runs the existence check")
def step_search(context):
    context.r = flows.search(context.k)


@when(r"the connector runs the existence check with (?P<field>\w+) set to (?P<value>.+)")
def step_search_altered(context, field, value):
    context.r = flows.search(context.k, altered(context, context.k.search_body(), field, value))


@when(r"the connector runs the existence check with the optional filter providerId")
def step_search_filter(context):
    context.r = flows.search(context.k, dict(context.k.search_body(), providerId=context.k.provider))


@when(r"the connector runs the existence check on the negotiation id (?P<cnid>.+)")
def step_search_path(context, cnid):
    cnid = {"<129 chars>": "a" * 129}.get(cnid, cnid)
    context.r = sf.cm("POST", f"/agreements/{cnid}/search", key="connector", json=context.k.search_body())


@when(r"the operation (?P<name>[a-z-]+) is called with the negotiation id (?P<cnid>bad_id|<129 chars>)")
def step_bad_id(context, name, cnid):
    context.k = flows.Contract("PROVIDER")
    context.k.cnid = "a" * 129 if cnid == "<129 chars>" else cnid
    perform(context, operation(context, name)[4], name)


@then(r"the existence check reports (?P<found>no )?active usage contract(?P<exists> found)?")
def step_search_result(context, found, exists):
    sf.expect(context.r, 200, "existence check")
    body = context.r.json()
    assert body.get("activeContractFound") is (found is None), body


@then(r"the existence check names the active usage contract")
def step_search_names(context):
    first = context.memo["first"]
    body = context.r.json()
    assert body.get("contractAgreementId") == first.caid, body
    assert body.get("contractDefinitionId") == first.cdid, body


@then(r"the connector is told that (?P<none>no )?active usage contract was found")
def step_search_notified(context, none):
    sf.poll(lambda: sf.notifications(context.k.cnid, "EXISTENCE_CHECK_COMPLETED"), 10)
    found = sf.notifications(context.k.cnid, "EXISTENCE_CHECK_COMPLETED")
    assert found, f"no EXISTENCE_CHECK_COMPLETED for {context.k.cnid}"
    body = found[0]
    assert body.get("contractNegotiationId") == context.k.cnid and sf.is_utc_datetime(body.get("occurredAt")), body
    payload = body.get("payload") or {}
    assert payload.get("activeContractFound") is (none is None), body
    if none is None:
        assert payload.get("contractAgreementId") == context.memo["first"].caid, body


@given(r"a new negotiation on the Provider side for (?P<what>another Consumer and the same resource|the same Consumer and another resource)")
def step_neighbouring(context, what):
    first = context.memo["first"]
    k = flows.Contract("PROVIDER")
    if what.startswith("another Consumer"):
        k.asset, k.consumer = first.asset, f"did:web:{uuid.uuid4().hex[:12]}.other.test"
    else:
        k.asset, k.consumer = sf.new_id("asset"), first.consumer
    context.k = k


@when(r"the connector runs the existence check on the first usage contract's own negotiation")
def step_search_own(context):
    context.k = context.memo["first"]
    context.r = flows.search(context.k)


@when(r"the connector runs the existence check with all three filters of the active usage contract")
def step_search_all_filters(context):
    first = context.memo["first"]
    context.r = flows.search(context.k, dict(context.k.search_body(), providerId=first.provider,
                                             contractAgreementId=first.caid, contractDefinitionId=first.cdid))


@when(r"the connector runs the existence check filtered on another (?P<field>providerId|contractDefinitionId)")
def step_search_other_filter(context, field):
    context.r = flows.search(context.k, dict(context.k.search_body(), **{field: sf.new_id("other")}))


# ---------------------------------------------------------------- create

@when(r"the connector creates the usage contract offer")
def step_create(context):
    context.r = flows.create(context.k)


@when(r"the connector creates the usage contract offer with (?P<field>\w+) set to (?P<value>.+)")
def step_create_altered(context, field, value):
    context.r = flows.create(context.k, altered(context, context.k.create_body(), field, value))


@when(r"the connector creates the usage contract offer without the optional fields")
def step_create_minimal(context):
    body = context.k.create_body()
    for f in ("contractOfferId", "resourceName", "providerName", "consumerName"):
        body.pop(f)
    context.r = flows.create(context.k, body)


@when(r"the connector creates the usage contract offer with the agreement id of the first one")
def step_create_same_agreement(context):
    context.k.caid = context.memo["first"].caid
    context.r = flows.create(context.k)


@when(r"the connector creates the usage contract offer under a new agreement id")
def step_create_new_agreement(context):
    context.k.caid = str(uuid.uuid4())
    context.r = flows.create(context.k)


@when(r"the connector creates a usage contract offer with agreement id (?P<caid>\S+)")
def step_create_bad_path(context, caid):
    context.k.caid = caid
    context.r = flows.create(context.k)


@then(r"the creation is acknowledged with status CREATED")
def step_created(context):
    sf.expect(context.r, 201, "create")
    body = context.r.json()
    assert body == {"contractAgreementId": context.k.caid, "contractDefinitionId": context.k.cdid,
                    "status": "CREATED"}, body


@then(r"the connector receives the machine-readable usage contract offer")
def step_offer_created(context):
    k = context.k
    sf.poll(lambda: sf.notifications(k.cnid, "OFFER_CREATED"), 10)
    found = sf.notifications(k.cnid, "OFFER_CREATED")
    assert found, "no OFFER_CREATED notification"
    payload = found[0].get("payload") or {}
    wanted = k.create_body()
    for f in ("contractNegotiationId", "contractOfferId", "assetId", "providerId", "consumerId",
              "humanReadable", "hash"):
        assert payload.get(f) == wanted[f], f"{f}: {payload}"
    assert payload.get("contractAgreementId") == k.caid and payload.get("contractDefinitionId") == k.cdid, payload
    assert sf.is_utc_datetime(payload.get("createdDate")), payload


@then(r"no usage contract was stored for the resource name")
def step_nothing_by_name(context):
    assert flows.stored_count(resourceName=context.k.resource_name) == 0


@then(r"no usage contract is listed for this negotiation")
def step_nothing_by_id(context):
    assert flows.stored_count(contractNegotiationId=context.k.cnid) == 0


# ---------------------------------------------------------------- offer receipt and UI backend

@when(r"the connector delivers the usage contract offer to the Consumer side")
def step_receive(context):
    context.r = flows.receive_offer(context.k)


@when(r"the connector delivers the usage contract offer with (?P<field>\w+) set to (?P<value>.+)")
def step_receive_altered(context, field, value):
    context.r = flows.receive_offer(context.k, altered(context, context.k.offer_body(), field, value))


@then(r"the delivery is acknowledged as initiated")
def step_receive_ok(context):
    sf.expect(context.r, 200, "offer receipt")
    assert context.r.json() == {"contractNegotiationId": context.k.cnid, "status": "INITIATED"}, context.r.text


@when(r"the Contract Manager's key creates the offer presentation on the UI backend")
def step_ui_create(context):
    k = context.k
    context.r = sf.ui("POST", f"/contractOffers/{k.cnid}", key="contract-manager",
                      json={"humanReadable": k.html, "hash": k.hash})


@when(r"the offer presentation is created with (?P<field>\w+) set to (?P<value>.+)")
def step_ui_create_altered(context, field, value):
    k = context.k
    context.r = sf.ui("POST", f"/contractOffers/{k.cnid}", key="contract-manager",
                      json=altered(context, {"humanReadable": k.html, "hash": k.hash}, field, value))


@then(r"the presentation is created with the front end offer URL")
def step_ui_created(context):
    sf.expect(context.r, 201, "presentation")
    assert context.r.json() == {"offerUrl": f"{sf.FRONTEND_URL}/contractOffers/{context.k.cnid}"}, context.r.text


def ui_offer(context, user="cm-writer"):
    return sf.ui("GET", f"/contractOffers/{context.k.cnid}", user=user)


@then(r"the (?P<user>cm-writer|cm-reader) reads the offer on the UI backend with status (?P<status>[A-Z]+)")
def step_ui_read(context, user, status):
    sf.poll(lambda: ui_offer(context, user).json().get("status") == status, 10)
    r = sf.expect(ui_offer(context, user), 200, "offer")
    body = r.json()
    k = context.k
    assert body.get("status") == status, body
    assert body.get("contractNegotiationId") == k.cnid, body
    assert body.get("humanReadable") == k.html and body.get("hash") == k.hash, body
    assert sf.is_utc_datetime(body.get("createdDate")) and sf.is_utc_datetime(body.get("lastUpdatedDate")), body
    for retired in ("contractData", "humanReadableData", "hashData"):
        assert retired not in body, body


@then(r"the UI backend has no offer for this negotiation")
def step_ui_none(context):
    assert_problem(ui_offer(context), 404)


def list_offers(cnid):
    # no decision fixes the order of the list, so walk it a second time before giving up
    return walk_offers(cnid) or walk_offers(cnid)


def walk_offers(cnid):
    page = 0
    while True:
        r = sf.expect(sf.ui("GET", "/contractOffers", user="cm-writer", params={"page": page, "size": 100}),
                      200, "offer list")
        body = r.json()
        assert set(body) >= {"items", "page", "size", "totalItems"}, body
        for item in body["items"]:
            if item.get("contractNegotiationId") == cnid:
                return item
        page += 1
        if page * 100 >= body["totalItems"]:
            return None


@then(r"the offer list shows the offer with status (?P<status>[A-Z]+)")
def step_ui_listed(context, status):
    item = list_offers(context.k.cnid)
    assert item, f"offer {context.k.cnid} is not listed"
    assert item.get("status") == status, item


@when(r"the offer list is read with (?P<name>page|size|surprise) (?P<value>\S+)")
def step_ui_list_params(context, name, value):
    context.r = sf.ui("GET", "/contractOffers", user="cm-writer", params={name: value})


@then(r"the offer list answers a page of at most (?P<size>\d+) offers")
def step_ui_page(context, size):
    sf.expect(context.r, 200)
    body = context.r.json()
    assert body["size"] == int(size) and body["page"] == 0 and len(body["items"]) <= int(size), body


@when(r"the user reads an unknown offer")
def step_ui_unknown(context):
    context.r = sf.ui("GET", f"/contractOffers/{sf.new_id('neg')}", user="cm-writer")


@when(r"the user (?P<decision>accepts|rejects) an unknown offer")
def step_ui_unknown_decide(context, decision):
    value = "ACCEPTED" if decision == "accepts" else "REJECTED"
    context.r = sf.ui("PATCH", f"/contractOffers/{sf.new_id('neg')}/{value}", user="cm-writer")


# ---------------------------------------------------------------- decisions

@when(r"the (?P<user>user|cm-reader|cm-norole) (?P<decision>accepts|rejects) the offer")
def step_decide(context, user, decision):
    context.r = flows.decide(context.k, "ACCEPTED" if decision == "accepts" else "REJECTED",
                             "cm-writer" if user == "user" else user)


@when(r"the UI backend sends (?P<op>accept|reject) to the Contract Manager")
def step_cm_decide(context, op):
    context.r = sf.cm("PATCH", f"/contractOffers/{context.k.cnid}/{op}", key="ui-backend")


@when(r"(?P<op>accept|reject) is sent to the Contract Manager with the key (?P<key>[a-z-]+)")
def step_cm_decide_key(context, op, key):
    context.r = sf.cm("PATCH", f"/contractOffers/{context.k.cnid}/{op}", key=None if key == "none" else key)


@when(r"the UI backend sends (?P<op>accept|reject) for an unknown negotiation")
def step_cm_decide_unknown(context, op):
    context.r = sf.cm("PATCH", f"/contractOffers/{sf.new_id('neg')}/{op}", key="ui-backend")


@then(r"the Contract Manager acknowledges the decision as initiated")
def step_cm_ack(context):
    sf.expect(context.r, 200, "decision")
    assert context.r.json() == {"contractNegotiationId": context.k.cnid, "status": "INITIATED"}, context.r.text


@then(r"the Contract Manager acknowledges the rejection")
def step_cm_reject_ack(context):
    sf.expect(context.r, 200, "reject")
    body = context.r.json()
    assert body.get("contractNegotiationId") == context.k.cnid, body
    assert body.get("status", "INITIATED") == "INITIATED", body


@then(r"the UI backend answers the decision (?P<status>ACCEPTED|REJECTED)")
def step_ui_decided(context, status):
    sf.expect(context.r, 200, "decision")
    assert context.r.json() == {"contractNegotiationId": context.k.cnid, "status": status}, context.r.text


@then(r"the Consumer signing used the VC Issuer, the Signer Service and the wallet")
def step_signing_used(context):
    cnid = context.k.cnid
    assert sf.wait_calls("vc-issuer", method="POST", path=r"/credentials$", containing=cnid), "no VC issued"
    assert sf.wait_calls("signer", method="POST", path=r"/signatures$", containing=cnid), "nothing signed"
    stored = sf.stored_in_wallet(cnid)
    assert stored, "nothing stored in the wallet"
    subject = stored[0]["credentialSubject"]
    for f, v in context.k.subject().items():
        assert subject.get(f) == v, f"credentialSubject.{f}: {subject}"
    assert stored[0].get("proof"), stored[0]
    context.memo["consumer_vc"] = stored[0]


@then(r"the connector received /signed/(?P<value>true|false) for this negotiation")
def step_signed(context, value):
    sf.poll(lambda: value in sf.signed_calls(context.k.cnid), 10)
    got = sf.signed_calls(context.k.cnid)
    assert got and set(got) == {value}, f"/signed calls: {got}"


@then(r"the connector received no /signed call for this negotiation")
def step_no_signed(context):
    time.sleep(2)
    assert not sf.signed_calls(context.k.cnid), sf.signed_calls(context.k.cnid)


@then(r"nothing was issued or stored for this negotiation")
def step_not_signed(context):
    time.sleep(2)
    assert not sf.calls("vc-issuer", "POST", r"/credentials$", context.k.cnid), "a VC was issued"
    assert not sf.stored_in_wallet(context.k.cnid), "a VC was stored"


@then(r"the signed usage contract offer is sent to the connector")
def step_offer_signed(context):
    k = context.k
    sf.poll(lambda: sf.notifications(k.cnid, "USAGE_CONTRACT_OFFER_SIGNED"), 10)
    found = sf.notifications(k.cnid, "USAGE_CONTRACT_OFFER_SIGNED")
    assert found, "no USAGE_CONTRACT_OFFER_SIGNED notification"
    vcs = sf.credentials_in(found[0].get("payload", {}).get("credential"))
    assert vcs, found[0]
    for f, v in k.subject().items():
        assert vcs[0]["credentialSubject"].get(f) == v, vcs[0]


@when(r"a second (?P<op>accept|reject) arrives while the first accept is still running")
def step_concurrent(context, op):
    context.broken.add("vc-issuer")
    sf.set_mode("vc-issuer", "TIMEOUT")
    first = {}
    thread = threading.Thread(target=lambda: first.update(r=sf.cm(
        "PATCH", f"/contractOffers/{context.k.cnid}/accept", key="ui-backend")))
    thread.start()
    time.sleep(1.5)
    context.r = sf.cm("PATCH", f"/contractOffers/{context.k.cnid}/{op}", key="ui-backend")
    thread.join(timeout=40)
    context.memo["first_response"] = first.get("r")


@then(r"the first accept failed with a 500 problem")
def step_first_failed(context):
    assert_problem(context.memo["first_response"], 500)


@when(r"accept is tried (?P<times>\d+) times while the wallet is unavailable")
def step_trip(context, times):
    context.broken.add("wallet")
    sf.set_mode("wallet", "UNAVAILABLE")
    for _ in range(int(times)):
        r = sf.cm("PATCH", f"/contractOffers/{context.k.cnid}/accept", key="ui-backend")
        assert_problem(r, 500)


@when(r"the wallet answers again and accept is tried at once")
def step_at_once(context):
    sf.set_mode("wallet", "OK")
    context.memo["wallet_calls"] = len(sf.calls("wallet", "POST", r"/credentials$", context.k.cnid))
    context.r = sf.cm("PATCH", f"/contractOffers/{context.k.cnid}/accept", key="ui-backend")


@then(r"the open breaker refuses without calling the wallet")
def step_breaker_open(context):
    body = assert_problem(context.r, 500)
    assert "Secure storage location unavailable" in body["detail"], body
    time.sleep(2)
    assert len(sf.calls("wallet", "POST", r"/credentials$", context.k.cnid)) == context.memo["wallet_calls"]


@then(r"the problem detail says (?P<message>Secure storage location (?:unavailable|is full|is corrupted))")
def step_wallet_detail(context, message):
    body = assert_problem(context.r, 500)
    assert message in body["detail"], body


@given(r"the offer was already accepted directly on the Contract Manager")
def step_accepted_directly(context):
    sf.expect(sf.cm("PATCH", f"/contractOffers/{context.k.cnid}/accept", key="ui-backend"), 200, "accept")


@given(r"an offer presentation that only the UI backend knows")
def step_ui_only(context):
    k = context.k = flows.Contract("CONSUMER")
    sf.expect(sf.ui("POST", f"/contractOffers/{k.cnid}", key="contract-manager",
                    json={"humanReadable": k.html, "hash": k.hash}), 201, "presentation")


@when(r"the user is refused with 409 (?P<times>\d+) times")
def step_refused_many(context, times):
    for _ in range(int(times)):
        assert_problem(flows.decide(context.k, "ACCEPTED"), 409)


@when(r"a new offer is delivered and accepted at once")
def step_new_accept(context):
    context.k = flows.consumer_offered(flows.Contract("CONSUMER"))
    context.r = flows.decide(context.k, "ACCEPTED")


@when(r"failing connector notifications open the background breaker and the connector then recovers")
def step_open_background(context):
    context.broken.add("connector")
    sf.set_mode("connector", "FAIL_500")
    for _ in range(6):
        flows.provider_created(flows.Contract("PROVIDER"))
    time.sleep(2.5)  # first tries and the first retries: more than ten failed background calls
    sf.set_mode("connector", "OK")


# ---------------------------------------------------------------- reading the usage contract

@then(r"the usage contract reads (?P<field>\w+) (?P<value>[A-Z_]+)")
def step_reads(context, field, value):
    flows.wait_field(context.k, field, value)


@then(r"the usage contract keeps (?P<field>\w+) (?P<value>[A-Z_]+)")
def step_keeps(context, field, value):
    time.sleep(2)
    body = flows.read(context.k)
    assert body.get(field) == value, body


@then(r"the usage contract has lifecycle status (?P<life>[A-Z]+) and process status (?P<proc>[A-Z_]+)")
def step_life(context, life, proc):
    sf.poll(lambda: flows.read(context.k).get("lifecycleStatus") == life, 10)
    body = flows.read(context.k)
    assert (body.get("lifecycleStatus"), body.get("processStatus")) == (life, proc), body


@then(r"the usage contract reads contractAgreementId of the offer")
def step_reads_agreement(context):
    assert flows.read(context.k).get("contractAgreementId") == context.k.caid


@then(r"the usage contract has no (?P<field>\w+)")
def step_has_no(context, field):
    body = flows.read(context.k)
    assert field not in body, body


@then(r"the usage contract has a (?P<field>\w+Date) in UTC")
def step_has_date(context, field):
    body = flows.read(context.k)
    assert sf.is_utc_datetime(body.get(field)), body


# ---------------------------------------------------------------- validation

def build_credential(context, defect):
    """The credential of the other party, with the named defects."""
    k = context.k
    provider_side = k.side == "PROVIDER"
    issuer = sf.ISSUER_CONSUMER if provider_side else sf.ISSUER_PROVIDER
    subject = k.subject(provider_vc=not provider_side)
    kwargs = {}
    vc_id = f"urn:uuid:{uuid.uuid4()}"
    status = result = None
    offset, extra = False, {}
    for d in [x.strip() for x in defect.split(" and ")]:
        if d == "none":
            pass
        elif d == "federated issuer":
            issuer = sf.ISSUER_FEDERATED
        elif d == "an extra subject field":
            subject["extraClaim"] = "copied?"
        elif d.startswith("without "):
            subject.pop(d[8:])
        elif d.startswith("another "):
            subject[d[8:]] = sf.new_id("other")
        elif d == "a number as assetId":
            subject["assetId"] = 7
        elif d == "expired validity":
            kwargs.update(valid_from=-7200, valid_until=-600)
        elif d == "future validity":
            kwargs.update(valid_from=3600)
        elif d == "validity within the clock skew":
            kwargs.update(valid_from=30)
        elif d == "no validUntil":
            kwargs.update(valid_until=None)
        elif d == "dates with an offset":
            offset = True
        elif d == "extra top-level members":
            extra = {"credentialStatus": {"id": "https://status.example.test/1", "type": "StatusList2021Entry"},
                     "somethingUnknown": {"a": 1}}
        elif d == "untrusted issuer":
            issuer = sf.ISSUER_UNTRUSTED
        elif d in ("revoked status", "suspended status"):
            status = d.split()[0].upper()
        elif d == "invalid signature":
            result = "INVALID"
        elif d == "indeterminate signature":
            result = "INDETERMINATE"
        else:
            raise AssertionError(f"unknown defect {d}")
    vc = sf.credential(subject, issuer, vc_id=vc_id, **kwargs)
    if offset:
        vc.update(validFrom=sf.iso_offset(-3600), validUntil=sf.iso_offset(86400 * 30))
    vc.update(extra)
    if status:
        sf.stub_post("/vc-issuer/__credentialStatus", {"id": vc_id, "status": status})
    if result:
        sf.stub_post("/signer/__validationResult", {"credentialId": vc_id, "result": result})
    context.memo["vc"] = vc
    if provider_side:
        k.consumer_vc = vc
    else:
        k.provider_vc = vc
    return vc


@when(r"the connector submits the signed credential with (?P<defect>(?:(?! under a known).)+)")
def step_submit(context, defect):
    context.r = flows.verify(context.k, build_credential(context, defect))


@when(r"the connector submits the same signed credential again")
def step_resubmit(context):
    old = flows.read(context.k).get("validation") or {}
    context.r = flows.verify(context.k, context.memo["vc"])
    if context.r.status_code == 200:
        context.memo["old_validated_at"] = old.get("validatedAt")


@when(r"the connector submits a signed credential for an unknown negotiation")
def step_submit_unknown(context):
    k = flows.Contract("PROVIDER")
    context.r = flows.verify(k, sf.credential(k.subject(), sf.ISSUER_CONSUMER))


@when(r"the connector submits a credential without (?P<member>\S+)")
def step_submit_without(context, member):
    vc = build_credential(context, "none")
    del vc[member]
    context.r = flows.verify(context.k, vc)


@when(r"the connector submits a JSON array instead of a credential")
def step_submit_array(context):
    context.r = flows.verify(context.k, [build_credential(context, "none")])


@when(r"two submissions arrive while the first validation is still running")
def step_submit_running(context):
    context.broken.add("signer")
    sf.set_mode("signer", "TIMEOUT")
    vc = build_credential(context, "none")
    sf.expect(flows.verify(context.k, vc), 200, "first submission")
    context.r = flows.verify(context.k, vc)


@then(r"the submission is accepted without a validation result")
def step_accepted(context):
    sf.expect(context.r, 200, "verification")
    assert context.r.json() == {"contractNegotiationId": context.k.cnid, "status": "INITIATED"}, context.r.text


@then(r"the validation ends with result (?P<result>SUCCESS|REJECTED|FAILED)(?: and reason (?P<reason>[A-Z_]+))?")
def step_validation(context, result, reason):
    old = context.memo.pop("old_validated_at", None)
    if old:  # after a resubmission the earlier result may still be readable for a moment
        sf.poll(lambda: (flows.read(context.k).get("validation") or {}).get("validatedAt") not in (old, None), 10)
    v = flows.wait_validation(context.k)
    assert v["result"] == result, v
    assert not old or v.get("validatedAt") != old, f"no new validation after the resubmission: {v}"
    if reason:
        assert v.get("rejectionReason") == reason, v
    elif result == "SUCCESS":
        assert not v.get("rejectionReason"), v
    else:  # a REJECTED or FAILED result always carries a reason (D16, D21); the scenario does not name which
        assert v.get("rejectionReason"), v
    assert sf.is_utc_datetime(v.get("validatedAt")), v


@then(r"the validation does not succeed for a payload mismatch")
def step_mismatch(context):
    # D17 and D38 name REJECTED/PAYLOAD_INTEGRITY_MISMATCH, D66 names FAILED/TECHNICAL_VALIDATION_ERROR.
    # The two decisions disagree on the Provider side, so either pair passes (see COVERAGE.md).
    v = flows.wait_validation(context.k)
    assert (v["result"], v.get("rejectionReason")) in (
        ("REJECTED", "PAYLOAD_INTEGRITY_MISMATCH"), ("FAILED", "TECHNICAL_VALIDATION_ERROR")), v
    time.sleep(2)
    body = flows.read(context.k)
    assert body["establishmentStatus"] != "FINALIZED" and not body.get("providerSignatureDate"), body
    assert not sf.stored_in_wallet(context.k.cnid), "the Provider signed a mismatching offer"
    if v["result"] == "REJECTED":
        flows.wait_field(context.k, "establishmentStatus", "TERMINATED")
        step_terminated_note(context, "PAYLOAD_INTEGRITY_MISMATCH")
    else:
        assert body["establishmentStatus"] == "FINALIZING", body
        step_failed_note(context)


@then(r"the Provider does not sign")
def step_no_provider_signing(context):
    time.sleep(2)
    assert not flows.read(context.k).get("providerSignatureDate")
    assert not sf.calls("vc-issuer", "POST", r"/credentials$", context.k.cnid), "a Provider VC was issued"


@then(r"the connector is told that the negotiation is terminated with reason (?P<reason>[A-Z_]+)")
def step_terminated_note(context, reason):
    sf.poll(lambda: sf.notifications(context.k.cnid, "NEGOTIATION_TERMINATED"), 10)
    found = sf.notifications(context.k.cnid, "NEGOTIATION_TERMINATED")
    assert found, "no NEGOTIATION_TERMINATED"
    assert found[0].get("payload", {}).get("rejectionReason") == reason, found[0]


@then(r"the connector is told that the validation failed technically")
def step_failed_note(context):
    sf.poll(lambda: sf.notifications(context.k.cnid, "VALIDATION_FAILED"), 10)
    found = sf.notifications(context.k.cnid, "VALIDATION_FAILED")
    assert found, "no VALIDATION_FAILED"
    payload = found[0].get("payload", {})
    assert payload.get("rejectionReason") == "TECHNICAL_VALIDATION_ERROR" and payload.get("detail"), found[0]


@then(r"the validation detail says (?P<message>.+)")
def step_validation_detail(context, message):
    v = flows.wait_validation(context.k)
    assert message in (v.get("detail") or ""), v


@then(r"the Consumer wallet holds the Provider's signed usage contract")
def step_wallet_provider_vc(context):
    want = context.k.provider_vc["id"]
    sf.poll(lambda: any(v.get("id") == want for v in sf.stored_in_wallet(context.k.cnid)), 10)
    stored = sf.stored_in_wallet(context.k.cnid)
    assert any(v.get("id") == want for v in stored), f"Provider VC {want} not stored: {stored}"


@then(r"the Consumer wallet does not hold the rejected credential")
def step_not_in_wallet(context):
    time.sleep(2)
    stored = sf.stored_in_wallet(context.k.cnid)
    assert all(v.get("id") != context.memo["vc"]["id"] for v in stored), "a rejected VC was stored"


@then(r"the Consumer confirmation is sent to the connector")
def step_confirmed_note(context):
    sf.poll(lambda: sf.notifications(context.k.cnid, "USAGE_CONTRACT_CONFIRMED"), 10)
    found = sf.notifications(context.k.cnid, "USAGE_CONTRACT_CONFIRMED")
    assert found, "no USAGE_CONTRACT_CONFIRMED"
    assert found[0].get("payload", {}).get("contractAgreementId") == context.k.caid, found[0]


@then(r"the expiration date is the validUntil of the Provider's credential")
def step_expiration(context):
    body = flows.read(context.k)
    value = body.get("expirationDate")
    assert sf.is_utc_datetime(value), body
    assert abs((sf.instant(value) - sf.instant(context.k.provider_vc["validUntil"])).total_seconds()) < 1, body


# ---------------------------------------------------------------- Provider signing, confirmation, file

@then(r"the Provider signs and stores the usage contract")
def step_provider_signs(context):
    k = context.k
    sf.poll(lambda: flows.read(k).get("providerSignatureDate"), 10)
    body = flows.read(k)
    assert sf.is_utc_datetime(body.get("providerSignatureDate")), body
    assert sf.wait_calls("vc-issuer", method="POST", path=r"/credentials$", containing=k.cnid)
    assert sf.wait_calls("signer", method="POST", path=r"/signatures$", containing=k.cnid)
    stored = sf.stored_in_wallet(k.cnid)
    assert stored and stored[-1].get("proof"), stored
    context.memo["provider_vc"] = stored[-1]


@then(r"the Provider's credential holds exactly the six fields of its own record")
def step_six_fields(context):
    subject = dict(context.memo["provider_vc"]["credentialSubject"])
    subject.pop("id", None)
    assert subject == context.k.subject(provider_vc=True), subject


@then(r"the signed usage contract is sent to the connector")
def step_signed_note(context):
    sf.poll(lambda: sf.notifications(context.k.cnid, "USAGE_CONTRACT_SIGNED"), 10)
    found = sf.notifications(context.k.cnid, "USAGE_CONTRACT_SIGNED")
    assert found, "no USAGE_CONTRACT_SIGNED"
    assert sf.credentials_in(found[0].get("payload")), found[0]


@when(r"the connector calls issue(?P<mode> without a body| with an invalid body| with a body)?")
def step_issue(context, mode):
    kwargs = {}
    if mode == " with a body":
        kwargs["json"] = dict(context.k.create_body(), assetId="ignored-asset")
        for f in ("humanReadable", "hash"):
            kwargs["json"][f] = context.k.create_body()[f]
    elif mode == " with an invalid body":
        kwargs["json"] = {"assetId": "has space"}
    context.r = flows.issue(context.k, **kwargs)


@when(r"the connector calls issue for an unknown agreement id")
def step_issue_unknown(context):
    context.r = flows.issue(flows.Contract("PROVIDER"))


@then(r"issue answers 201 with status FINALIZING")
def step_issue_ok(context):
    sf.expect(context.r, 201, "issue")
    assert context.r.json() == {"contractAgreementId": context.k.caid, "contractDefinitionId": context.k.cdid,
                                "status": "FINALIZING"}, context.r.text


@when(r"the connector sets the establishment status to (?P<status>\w+)")
def step_set_status(context, status):
    context.r = flows.set_status(context.k, status)


@when(r"the connector sets the status of an unknown agreement")
def step_set_status_unknown(context):
    context.r = flows.set_status(flows.Contract("PROVIDER"), "TERMINATED")


@then(r"the status answer is (?P<status>FINALIZED|TERMINATED)")
def step_status_answer(context, status):
    sf.expect(context.r, 200, "status")
    assert context.r.json() == {"contractAgreementId": context.k.caid, "contractDefinitionId": context.k.cdid,
                                "status": status}, context.r.text


@when(r"the connector reads the agreement")
def step_agreement(context):
    context.r = sf.cm("GET", context.k.agreement_path(), key="connector")


@when(r"the connector reads the agreement with id (?P<caid>\S+)")
def step_agreement_id(context, caid):
    caid = str(uuid.uuid4()) if caid == "<unknown>" else caid
    context.r = sf.cm("GET", f"/agreements/{caid}", key="connector")


@then(r"the agreement data shows status (?P<status>[A-Z]+) and lifecycle status (?P<life>[A-Z]+)")
def step_agreement_data(context, status, life):
    sf.expect(context.r, 200, "agreement")
    body = context.r.json()
    k = context.k
    assert body.get("status") == status and body.get("lifecycleStatus") == life, body
    wanted = {"contractAgreementId": k.caid, "contractDefinitionId": k.cdid, "contractNegotiationId": k.cnid,
              "assetId": k.asset, "providerId": k.provider, "consumerId": k.consumer}
    for f, v in wanted.items():
        assert body.get(f) == v, f"{f}: {body}"
    if status in ("FINALIZING", "FINALIZED"):
        assert sf.is_utc_datetime(body.get("providerSignatureDate")), body
    for f in ("consumerSignatureDate", "providerSignatureDate"):
        if f in body and body[f] is not None:
            assert sf.is_utc_datetime(body[f]), body


@when(r"the connector reads the agreement file(?: accepting (?P<accept>\S+))?")
def step_file(context, accept):
    context.r = sf.cm("GET", context.k.agreement_path("/file"), key="connector",
                      headers={"Accept": accept} if accept else {})


@then(r"the file is the Provider's usage contract VC as (?P<ctype>\S+)")
def step_file_vc(context, ctype):
    sf.expect(context.r, 200, "file")
    assert context.r.headers.get("Content-Type", "").startswith(ctype), context.r.headers.get("Content-Type")
    vc = json.loads(context.r.text)
    subject = vc.get("credentialSubject", {})
    for f, v in context.k.subject(provider_vc=True).items():
        assert subject.get(f) == v, vc
    assert vc.get("proof"), vc


@when(r"the existing usage contracts for billing are searched for this resource")
def step_billing(context):
    context.r = sf.cm("POST", "/agreements/search", key="connector", json={"assetId": context.k.asset})


@when(r"the billing search is called with (?P<kind>.+)")
def step_billing_bad(context, kind):
    params, body = {}, {}
    if kind.startswith("size ") or kind.startswith("page "):
        name, value = kind.split()
        params[name] = value
    elif kind == "an unknown field":
        body["surprise"] = "x"
    elif kind == "an unknown parameter":
        params["surprise"] = "x"
    context.r = sf.cm("POST", "/agreements/search", key="connector", params=params, json=body)


@then(r"the billing search lists (?P<count>\d+) usage contracts?")
def step_billing_count(context, count):
    sf.expect(context.r, 200, "billing search")
    body = context.r.json()
    assert body["totalItems"] == int(count) and len(body["items"]) == int(count), body
    assert body["page"] == 0 and body["size"] == 20, body
    if int(count) == 1:
        item = body["items"][0]
        assert item["contractAgreementId"] == context.k.caid and item["consumerId"] == context.k.consumer, body


@then(r"the billing search over everything is sorted by agreement id and paged")
def step_billing_sorted(context):
    r = sf.expect(sf.cm("POST", "/agreements/search", key="connector", params={"size": 2}, json={}), 200)
    body = r.json()
    ids = [i["contractAgreementId"] for i in body["items"]]
    assert body["size"] == 2 and len(ids) <= 2 and ids == sorted(ids), body


@when(r"the billing search filters on definition, Provider, Consumer and resource with (?P<wrong>nothing|[a-zA-Z]+) not matching")
def step_billing_filters(context, wrong):
    k = context.k
    body = {"contractDefinitionId": k.cdid, "providerId": k.provider, "consumerId": k.consumer, "assetId": k.asset}
    if wrong != "nothing":
        body[wrong] = sf.new_id("other")
    context.r = sf.cm("POST", "/agreements/search", key="connector", json=body)


@given(r"three active usage contracts share one contract definition")
def step_three_definition(context):
    definition = sf.new_id("def")
    context.memo["ids"] = []
    for _ in range(3):
        k = flows.Contract("PROVIDER")
        k.cdid = definition
        flows.provider_finalized(k)
        context.memo["ids"].append(k.caid)
    context.memo["definition"] = definition


@then(r"the billing search pages them in agreement id order")
def step_billing_pages(context):
    pages = []
    for page in (0, 1):
        r = sf.expect(sf.cm("POST", "/agreements/search", key="connector", params={"size": 2, "page": page},
                            json={"contractDefinitionId": context.memo["definition"]}), 200, "billing search")
        body = r.json()
        assert (body["page"], body["size"], body["totalItems"]) == (page, 2, 3), body
        pages.append([i["contractAgreementId"] for i in body["items"]])
    assert len(pages[0]) == 2 and pages[0] + pages[1] == sorted(context.memo["ids"]), pages


# ---------------------------------------------------------------- failing signing

@given(r"the background calls to the wallet are healthy")
def step_clean_wallet(context):
    flows.clean_background_wallet()


@given(r"a Provider-side usage contract whose automatic signing failed")
def step_signing_failed(context):
    flows.clean_background_wallet()
    context.k = flows.provider_created(flows.Contract("PROVIDER"))
    context.broken.add("wallet")
    sf.set_mode("wallet", "UNAVAILABLE")
    sf.expect(flows.verify(context.k, flows.consumer_vc_for(context.k)), 200, "verification")
    assert flows.wait_validation(context.k)["result"] == "SUCCESS"

    def tries():
        return len(sf.calls("wallet", "POST", r"/credentials$", context.k.cnid))

    # the first try and the three retries of D41 (1 s, 2 s, 4 s)
    sf.poll(lambda: tries() >= 4, 16)
    assert tries() >= 4, f"setup: only {tries()} signing tries seen, a late retry would disturb the scenario"
    time.sleep(1)
    sf.set_mode("wallet", "OK")
    body = flows.read(context.k)
    assert body["establishmentStatus"] != "TERMINATED", "setup: the establishment timeout ended the record"
    assert body["establishmentStatus"] == "FINALIZING" and not body.get("providerSignatureDate"), body


@then(r"the signing is tried exactly (?P<times>\d+) times in the wallet")
def step_tries(context, times):
    k = context.k
    n = lambda: len(sf.calls("wallet", "POST", r"/credentials$", k.cnid))  # noqa: E731
    sf.poll(lambda: n() >= int(times), 28)
    time.sleep(6)
    assert n() == int(times), f"{n()} signing attempts"


@then(r"after the 4th try of (?P<kind>[A-Z_]+) the usage contract is still (?P<status>[A-Z]+)")
def step_after_fourth(context, kind, status):
    sf.poll(lambda: len(sf.notifications(context.k.cnid, kind)) >= 4, 28)
    assert len(sf.notifications(context.k.cnid, kind)) >= 4, "fewer than 4 tries"
    body = flows.read(context.k)
    assert body["establishmentStatus"] == status, body


@then(r"the connector notification (?P<kind>[A-Z_]+) is tried exactly (?P<times>\d+) times")
def step_note_tries(context, kind, times):
    n = lambda: len(sf.notifications(context.k.cnid, kind))  # noqa: E731
    sf.poll(lambda: n() >= int(times), 28)
    time.sleep(5)
    assert n() == int(times), f"{n()} attempts"


# ---------------------------------------------------------------- timeouts

@then(r"within (?P<seconds>\d+) seconds the offer is shown as TERMINATED")
def step_timed_out(context, seconds):
    sf.poll(lambda: ui_offer(context).json().get("status") == "TERMINATED", int(seconds), 1)
    assert ui_offer(context).json().get("status") == "TERMINATED", ui_offer(context).text


@when(r"usage contracts of every unfinished kind stay unchanged for the establishment timeout")
def step_stall(context):
    many = {
        "Provider INITIATED": flows.established("PROVIDER", "INITIATED"),
        "Provider CREATED": flows.established("PROVIDER", "CREATED"),
        "Provider FINALIZING": flows.established("PROVIDER", "FINALIZING"),
        "Consumer FINALIZING": flows.established("CONSUMER", "FINALIZING"),
        "Provider FINALIZED": flows.established("PROVIDER", "FINALIZED"),
    }
    context.memo["many"] = many
    time.sleep(3)
    for name, k in many.items():
        if name != "Provider FINALIZED":
            assert flows.read(k)["establishmentStatus"] != "TERMINATED", f"{name} terminated too early"
    time.sleep(sf.ESTABLISHMENT_TIMEOUT + 5)


@then(r"the unfinished ones are TERMINATED and the finalized one is not")
def step_stalled(context):
    for name, k in context.memo["many"].items():
        if name == "Provider FINALIZED":
            assert flows.read(k)["establishmentStatus"] == "FINALIZED", flows.read(k)
            continue
        flows.wait_field(k, "establishmentStatus", "TERMINATED", 15)
        assert flows.read(k)["lifecycleStatus"] == "TERMINATED", flows.read(k)
        sf.poll(lambda: sf.notifications(k.cnid, "NEGOTIATION_TERMINATED"), 10)
        notes = sf.notifications(k.cnid, "NEGOTIATION_TERMINATED")
        assert notes and notes[0]["payload"]["rejectionReason"] == "ESTABLISHMENT_TIMEOUT", (name, notes)


# ---------------------------------------------------------------- notification e-mail

@given(r"the participant directory knows the Consumer's email address")
def step_directory(context):
    k = context.k
    k.consumer = f"did:web:{uuid.uuid4().hex[:12]}.consumer.test"
    context.memo["email"] = f"contact-{uuid.uuid4().hex[:8]}@consumer.test"
    sf.stub_post("/participants/__participants", {"id": k.consumer, "email": context.memo["email"]})


@given(r"the participant directory does not know the Consumer")
def step_directory_unknown(context):
    context.k.consumer = f"did:web:{uuid.uuid4().hex[:12]}.nobody.test"


@given(r"the Provider has created the offer for this negotiation")
def step_provider_offer(context):
    flows.provider_created(context.k)


@when(r"the connector submits the signed credential with (?P<defect>.+) under a known correlation id")
def step_submit_cid(context, defect):
    context.memo["cid"] = "test-" + uuid.uuid4().hex
    context.r = flows.verify(context.k, build_credential(context, defect),
                             headers={"X-Correlation-Id": context.memo["cid"]})


@then(r"one email notification for the Consumer is published with reason (?P<reason>[A-Z_]+)")
def step_email(context, reason):
    cnid = context.k.cnid
    found = sf.kafka_messages(cnid, timeout=15, settle=2)
    assert len(found) == 1, f"{len(found)} notifications for {cnid}"
    msg = found[0]
    assert msg["value"] == {
        "channel": "EMAIL", "to": [context.memo["email"]], "cc": [],
        "subject": "Usage contract offer could not be validated",
        "message": f"The signed usage contract offer for contract negotiation {cnid} could not be validated by "
                   f"the Provider. Reason: {reason}. The contract establishment cannot continue with this "
                   f"signed offer."}, msg["value"]
    h = msg["headers"]
    assert h.get("ce_specversion") == "1.0" and h.get("ce_source") == "contract-manager", h
    assert h.get("ce_type") == "eu.simpl.contract.notification.email.v1", h
    assert uuid.UUID(h["ce_id"]).version == 7, h
    assert h.get("ce_time"), h
    assert "application/json" in (h.get("content-type") or ""), h
    assert h.get("ce_correlationid") == context.memo["cid"], h


@then(r"exactly one email notification stays published for this negotiation")
def step_one_email(context):
    time.sleep(4)
    found = sf.kafka_messages(context.k.cnid, timeout=10, settle=3)
    assert len(found) == 1, f"{len(found)} notifications"


@then(r"no email notification is published for this negotiation")
def step_no_email(context):
    time.sleep(4)
    assert not sf.kafka_messages(context.k.cnid, timeout=5)


@then(r"the participant directory was asked for the Consumer")
def step_directory_asked(context):
    assert sf.wait_calls("participants", method="GET", containing=context.k.consumer.split(":")[2])
