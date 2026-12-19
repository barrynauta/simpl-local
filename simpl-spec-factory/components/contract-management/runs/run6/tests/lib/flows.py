"""Set-up flows: they drive the real API to reach the state a scenario's GIVEN names."""
import uuid

from . import client
from . import config as C
from . import stubs
from . import util
from . import vc as vcmod


def expect(resp, code, what=""):
    codes = code if isinstance(code, (list, tuple, set)) else [code]
    if resp.status_code not in codes:
        raise AssertionError("%s: expected %s, got %s: %s" % (what or resp.request.url, codes,
                                                            resp.status_code, resp.text[:500]))
    return resp


def new_rec(side="PROVIDER", label=None, **over):
    n = util.next_n()
    asset = over.get("asset") or util.uid("asset")
    html = over.get("html") or util.html_for(asset)
    rec = {
        "side": side,
        "neg": over.get("neg") or util.uid("neg"),
        "agr": over.get("agr") or str(uuid.uuid4()),
        "defn": over.get("defn") or util.uid("def"),
        "asset": asset,
        # dotless ids: the id pattern of decision D12 has no dot (see COVERAGE.md, open point 1)
        "prov": over.get("prov") or util.uid("prov"),
        "cons": over.get("cons") or util.uid("cons"),
        "html": html,
        "hash": util.sha256_hex(html),
        "n": n,
    }
    rec.update({k: v for k, v in over.items() if k not in rec})
    return rec


def create_body(rec, **extra):
    b = {
        "contractNegotiationId": rec["neg"],
        "assetId": rec["asset"],
        "providerId": rec["prov"],
        "consumerId": rec["cons"],
        "humanReadable": rec["html"],
        "hash": rec["hash"],
    }
    b.update(extra)
    return b


def offer_body(rec, **extra):
    b = {
        "humanReadable": rec["html"],
        "hash": rec["hash"],
        "assetId": rec["asset"],
        "providerId": rec["prov"],
        "consumerId": rec["cons"],
        "contractAgreementId": rec["agr"],
    }
    b.update(extra)
    return b


# ---------------------------------------------------------------- reads

def get_uc(neg, caller="writer"):
    return client.request("cm", "GET", "/usageContracts/" + neg, caller)


def uc(neg, caller="writer"):
    r = expect(get_uc(neg, caller), 200, "GET usage contract")
    return r.json()


def wait_uc(neg, predicate, desc, timeout=None):
    def fn():
        r = get_uc(neg)
        if r.status_code != 200:
            return None
        body = r.json()
        return body if predicate(body) else None
    return util.poll(fn, timeout=timeout, desc="%s on %s" % (desc, neg))


def wait_validation(neg, result, timeout=None):
    return wait_uc(neg, lambda b: (b.get("validation") or {}).get("result") == result,
                   "validation.result " + result, timeout)


def wait_field(neg, field, value, timeout=None):
    return wait_uc(neg, lambda b: b.get(field) == value, "%s=%s" % (field, value), timeout)


# ---------------------------------------------------------------- provider side

def p_search(rec, **extra):
    body = {"consumerId": rec["cons"], "assetId": rec["asset"]}
    body.update(extra)
    return client.request("cm", "POST", "/agreements/%s/search" % rec["neg"], "connector", json_body=body)


def p_create(rec, **extra):
    path = "/credentials/agreements/%s/definitions/%s/create" % (rec["agr"], rec["defn"])
    return client.request("cm", "POST", path, "connector", json_body=create_body(rec, **extra))


def p_created(rec, **extra):
    expect(p_create(rec, **extra), 201, "create")
    return rec


def p_initiated(rec):
    # The optional ids of D11 are sent, so the INITIATED record can be reached by agreement id (D6, D40).
    expect(p_search(rec, contractAgreementId=rec["agr"], contractDefinitionId=rec["defn"]), 200, "search")
    return rec


def p_put_vc(rec, vc):
    return client.request("cm", "PUT", "/verifications/" + rec["neg"], "connector", json_body=vc)


def p_signed(rec, vc=None, **vckw):
    """Created -> validated -> signed by the Provider (FINALIZING, providerSignatureDate set)."""
    vc = vc or vcmod.consumer_vc(rec, **vckw)
    expect(p_put_vc(rec, vc), 200, "PUT verifications")
    wait_uc(rec["neg"], lambda b: b.get("providerSignatureDate"), "providerSignatureDate", timeout=20)
    return rec


def p_confirm(rec):
    path = "/agreements/%s/definitions/%s/status" % (rec["agr"], rec["defn"])
    return client.request("cm", "PATCH", path, "connector", json_body={"status": "FINALIZED"})


def p_active(rec):
    p_created(rec)
    p_signed(rec)
    expect(p_confirm(rec), 200, "PATCH status FINALIZED")
    wait_field(rec["neg"], "lifecycleStatus", "ACTIVE")
    return rec


# ---------------------------------------------------------------- consumer side

def c_receive_req(rec, **extra):
    return client.request("cm", "POST", "/contractOffers/" + rec["neg"], "connector",
                          json_body=offer_body(rec, **extra))


def c_received(rec, **extra):
    expect(c_receive_req(rec, **extra), 200, "receive offer")
    return rec


def c_decide(rec, op="ACCEPTED", caller="writer"):
    return client.request("ui", "PATCH", "/contractOffers/%s/%s" % (rec["neg"], op), caller)


def c_accepted(rec):
    expect(c_decide(rec, "ACCEPTED"), 200, "accept")
    return rec


def c_put_vc(rec, vc):
    return client.request("cm", "PUT", "/verifications/" + rec["neg"], "connector", json_body=vc)


def c_active(rec):
    c_received(rec)
    c_accepted(rec)
    expect(c_put_vc(rec, vcmod.provider_vc(rec)), 200, "PUT verifications")
    wait_field(rec["neg"], "lifecycleStatus", "ACTIVE", timeout=20)
    return rec


# ---------------------------------------------------------------- lifecycle

def action(rec, name, reason=None, caller="writer"):
    body = {"action": name}
    if reason is not None:
        body["reason"] = reason
    return client.request("cm", "POST", "/usageContracts/%s/actions" % rec["neg"], caller, json_body=body)


def inbound(rec, name, reason=None, sender=None, message_id=None, caller="connector"):
    """A lifecycle message from the counter-party (decision D22, D44)."""
    cp = sender or (rec["cons"] if rec["side"] == "PROVIDER" else rec["prov"])
    body = {"messageId": message_id or str(uuid.uuid4()), "action": name, "occurredAt": util.iso_in(0),
            "senderId": cp}
    if reason is not None:
        body["reason"] = reason
    return client.request("cm", "POST", "/usageContracts/%s/lifecycleMessages" % rec["neg"], caller,
                          json_body=body)


def to_lifecycle(rec, state):
    """Bring an ACTIVE record to 'lifecycle/process' (decision D7 table)."""
    prov = rec["side"] == "PROVIDER"
    if state == "ACTIVE/NONE":
        return rec
    if state == "ACTIVE/REVOCATION_REQUESTED":
        expect(action(rec, "REQUEST_REVOCATION", "setup"), 200, "request revocation")
    elif state == "ACTIVE/REVOCATION_PENDING":
        expect(inbound(rec, "REQUEST_REVOCATION", "setup"), 200, "inbound revocation request")
    elif state == "SUSPENDED/NONE":
        if prov:
            expect(action(rec, "SUSPEND", "setup"), 200, "suspend")
        else:
            expect(inbound(rec, "SUSPEND", "setup"), 200, "inbound suspend")
    elif state == "SUSPENDED/REACTIVATION_PENDING":
        to_lifecycle(rec, "SUSPENDED/NONE")
        expect(inbound(rec, "REQUEST_REACTIVATION", "setup"), 200, "inbound reactivation request")
    elif state == "SUSPENDED/REACTIVATION_REQUESTED":
        to_lifecycle(rec, "SUSPENDED/NONE")
        expect(action(rec, "REQUEST_REACTIVATION", "setup"), 200, "request reactivation")
    elif state == "REVOKED/NONE":
        to_lifecycle(rec, "ACTIVE/REVOCATION_PENDING")
        expect(action(rec, "ACCEPT_REVOCATION"), 200, "accept revocation")
    elif state == "TERMINATED/NONE":
        if prov:
            expect(action(rec, "TERMINATE", "setup"), 200, "terminate")
        else:
            expect(inbound(rec, "TERMINATE", "setup"), 200, "inbound terminate")
    else:
        raise ValueError("unknown lifecycle state " + state)
    return rec


def build_contract(side, state):
    """A usage contract of the given side in the given state name (see steps)."""
    rec = new_rec(side)
    if state in ("ACTIVE/NONE", "ACTIVE/REVOCATION_REQUESTED", "ACTIVE/REVOCATION_PENDING",
                 "SUSPENDED/NONE", "SUSPENDED/REACTIVATION_PENDING", "SUSPENDED/REACTIVATION_REQUESTED",
                 "REVOKED/NONE", "TERMINATED/NONE"):
        (p_active if side == "PROVIDER" else c_active)(rec)
        return to_lifecycle(rec, state)
    if side == "PROVIDER":
        if state == "INITIATED":
            p_initiated(rec)
        elif state == "CREATED":
            p_created(rec)
        elif state == "FINALIZING":  # validated, not yet signed: validation still to come
            p_created(rec)
            expect(p_put_vc(rec, vcmod.consumer_vc(rec)), 200, "PUT verifications")
        elif state == "SIGNED":  # validated and signed by the Provider, Consumer confirmation pending
            p_created(rec)
            p_signed(rec)
        elif state == "TERMINATED":
            p_created(rec)
            terminate_establishment(rec)
        elif state == "FINALIZED":
            p_active(rec)
        else:
            raise ValueError(state)
    else:
        if state == "CREATED":
            c_received(rec)
        elif state == "FINALIZING":
            c_received(rec)
            c_accepted(rec)
        elif state == "TERMINATED":
            c_received(rec)
            expect(c_decide(rec, "REJECTED"), 200, "reject")
        else:
            raise ValueError(state)
    return rec


def terminate_establishment(rec):
    path = "/agreements/%s/definitions/%s/status" % (rec["agr"], rec["defn"])
    return expect(client.request("cm", "PATCH", path, "connector", json_body={"status": "TERMINATED"}), 200,
                  "PATCH status TERMINATED")
