"""The operations of both services, with a valid request for each (used by the cross-cutting scenarios)."""
import uuid

from . import flows
from . import util
from . import vc as vcmod

# name: (service, method, path template, default caller, has_body)
OPS = {
    "search": ("cm", "POST", "/agreements/{neg}/search", "connector", True),
    "agreementsSearch": ("cm", "POST", "/agreements/search", "connector", True),
    "create": ("cm", "POST", "/credentials/agreements/{agr}/definitions/{defn}/create", "connector", True),
    "issue": ("cm", "POST", "/credentials/agreements/{agr}/definitions/{defn}/issue", "connector", True),
    "status": ("cm", "PATCH", "/agreements/{agr}/definitions/{defn}/status", "connector", True),
    "getAgreement": ("cm", "GET", "/agreements/{agr}", "connector", False),
    "getFile": ("cm", "GET", "/agreements/{agr}/file", "connector", False),
    "verifications": ("cm", "PUT", "/verifications/{neg}", "connector", True),
    "offerReceipt": ("cm", "POST", "/contractOffers/{neg}", "connector", True),
    "cmDecide": ("cm", "PATCH", "/contractOffers/{neg}/accept", "uiBackend", False),
    "lifecycleMessage": ("cm", "POST", "/usageContracts/{neg}/lifecycleMessages", "connector", True),
    "statistics": ("cm", "GET", "/reporting/contractStatistics", "monitoring", False),
    "usageList": ("cm", "GET", "/usageContracts", "reader", False),
    "usageGet": ("cm", "GET", "/usageContracts/{neg}", "reader", False),
    "actions": ("cm", "POST", "/usageContracts/{neg}/actions", "writer", True),
    "uiOfferPost": ("ui", "POST", "/contractOffers/{neg}", "uiKey", True),
    "uiList": ("ui", "GET", "/contractOffers", "reader", False),
    "uiGet": ("ui", "GET", "/contractOffers/{neg}", "reader", False),
    "uiDecide": ("ui", "PATCH", "/contractOffers/{neg}/ACCEPTED", "writer", False),
}

# operations that answer 404 for an unknown object (after 403 in the order of decision D28)
NOT_FOUND_OPS = ["issue", "status", "getAgreement", "getFile", "verifications", "cmDecide", "lifecycleMessage",
                 "usageGet", "actions", "uiGet", "uiDecide"]
# operations with a JSON request body that refuse unknown fields (not the credential, D36)
STRICT_BODY_OPS = ["search", "agreementsSearch", "create", "status", "offerReceipt", "lifecycleMessage",
                   "actions", "uiOfferPost"]
BODY_OPS = [k for k, v in OPS.items() if v[4]]
CALLER_FOR_403 = {  # a caller that is authenticated but not allowed for the operation
    "search": "plain", "agreementsSearch": "plain", "create": "plain", "issue": "plain", "status": "plain",
    "getAgreement": "plain", "getFile": "plain", "verifications": "plain", "offerReceipt": "uiBackend",
    "cmDecide": "connector", "lifecycleMessage": "uiBackend", "statistics": "connector",
}
USER_OPS = ["usageList", "usageGet", "actions", "uiList", "uiGet", "uiDecide"]
KEY_OPS = [o for o in OPS if o not in USER_OPS]


def body_for(op, rec):
    if op == "search":
        return {"consumerId": rec["cons"], "assetId": rec["asset"]}
    if op == "agreementsSearch":
        return {"providerId": rec["prov"]}
    if op in ("create", "issue"):
        return flows.create_body(rec)
    if op == "status":
        return {"status": "TERMINATED"}
    if op == "verifications":
        return vcmod.consumer_vc(rec)
    if op == "offerReceipt":
        return flows.offer_body(rec)
    if op == "lifecycleMessage":
        return {"messageId": str(uuid.uuid4()), "action": "SUSPEND", "reason": "x", "occurredAt": util.iso_in(0),
                "senderId": rec["prov"]}
    if op == "actions":
        return {"action": "SUSPEND", "reason": "x"}
    if op == "uiOfferPost":
        return {"humanReadable": rec["html"], "hash": rec["hash"]}
    return None


def target(op, rec):
    svc, method, tmpl, caller, has_body = OPS[op]
    path = tmpl.format(neg=rec["neg"], agr=rec["agr"], defn=rec["defn"])
    return svc, method, path, caller
