"""Usage contracts in the state a scenario's GIVEN names, built only through the public API."""
import time
import uuid

import sf


class Contract:
    def __init__(self, side="PROVIDER"):
        self.side = side
        self.cnid = sf.new_id("neg")
        self.caid = str(uuid.uuid4())
        self.cdid = sf.new_id("def")
        self.asset = sf.new_id("asset")
        self.resource_name = sf.new_id("Resource")
        self.provider_name = sf.new_id("Provider")
        self.consumer_name = sf.new_id("Consumer")
        if side == "PROVIDER":
            self.provider, self.consumer = sf.SELF_ID, sf.OTHER_ID
        else:
            self.provider, self.consumer = sf.OTHER_ID, sf.SELF_ID
        self.html = sf.html_for(self.asset)
        self.hash = sf.sha256_hex(self.html)
        self.consumer_vc = None
        self.provider_vc = None

    @property
    def counterparty(self):
        return self.consumer if self.side == "PROVIDER" else self.provider

    # ---- request bodies
    def search_body(self):
        return {"consumerId": self.consumer, "assetId": self.asset}

    def create_body(self):
        return {"contractNegotiationId": self.cnid, "assetId": self.asset, "providerId": self.provider,
                "consumerId": self.consumer, "contractOfferId": "offer-" + self.cnid,
                "resourceName": self.resource_name, "providerName": self.provider_name,
                "consumerName": self.consumer_name, "humanReadable": self.html, "hash": self.hash}

    def offer_body(self):
        return {"humanReadable": self.html, "hash": self.hash, "assetId": self.asset,
                "providerId": self.provider, "consumerId": self.consumer, "contractAgreementId": self.caid,
                "resourceName": self.resource_name, "providerName": self.provider_name,
                "consumerName": self.consumer_name}

    def subject(self, provider_vc=False):
        s = {"contractNegotiationId": self.cnid, "assetId": self.asset, "providerId": self.provider,
             "consumerId": self.consumer, "offerHash": self.hash}
        if provider_vc:
            s["contractAgreementId"] = self.caid
        return s

    def agreement_path(self, suffix=""):
        return f"/agreements/{self.caid}{suffix}"

    def definition_path(self, verb):
        base = "/credentials/agreements" if verb in ("create", "issue") else "/agreements"
        return f"{base}/{self.caid}/definitions/{self.cdid}/{verb}"


# ---------------------------------------------------------------- operations

def search(k, body=None):
    return sf.cm("POST", f"/agreements/{k.cnid}/search", key="connector", json=body or k.search_body())


def create(k, body=None):
    return sf.cm("POST", k.definition_path("create"), key="connector", json=body or k.create_body())


def receive_offer(k, body=None):
    return sf.cm("POST", f"/contractOffers/{k.cnid}", key="connector", json=body or k.offer_body())


def verify(k, vc, **kw):
    return sf.cm("PUT", f"/verifications/{k.cnid}", key="connector", json=vc, **kw)


def issue(k, **kw):
    return sf.cm("POST", k.definition_path("issue"), key="connector", **kw)


def set_status(k, status):
    return sf.cm("PATCH", k.definition_path("status"), key="connector", json={"status": status})


def decide(k, decision, user="cm-writer"):
    return sf.ui("PATCH", f"/contractOffers/{k.cnid}/{decision}", user=user)


def details(k, user="cm-writer"):
    return sf.cm("GET", f"/usageContracts/{k.cnid}", user=user)


def read(k):
    return sf.expect(details(k), 200, "details").json()


def stored_count(**params):
    r = sf.expect(sf.cm("GET", "/usageContracts", user="cm-writer", params=params), 200, "list")
    return r.json()["totalItems"]


def action(k, name, reason="<default>", user="cm-writer"):
    body = {"action": name}
    if reason == "<default>":
        reason = None if name in ("ACCEPT_REVOCATION", "REACTIVATE") else f"Reason for {name}"
    if reason is not None:
        body["reason"] = reason
    return sf.cm("POST", f"/usageContracts/{k.cnid}/actions", user=user, json=body)


def message(k, name, reason="<default>", sender=None, message_id=None):
    body = {"messageId": message_id or str(uuid.uuid4()), "action": name,
            "occurredAt": sf.iso(), "senderId": sender or k.counterparty}
    if reason == "<default>":
        reason = None if name in ("ACCEPT_REVOCATION", "REACTIVATE") else f"Counter-party reason for {name}"
    if reason is not None:
        body["reason"] = reason
    return sf.cm("POST", f"/usageContracts/{k.cnid}/lifecycleMessages", key="connector", json=body)


def wait_validation(k, timeout=10):
    """The validation object once it has a final result."""
    def final():
        v = read(k).get("validation") or {}
        return v if v.get("result") in ("SUCCESS", "REJECTED", "FAILED") else None
    v = sf.poll(final, timeout)
    assert v, f"validation of {k.cnid} has no final result: {read(k)}"
    return v


def wait_field(k, field, value, timeout=10):
    sf.poll(lambda: read(k).get(field) == value, timeout)
    body = read(k)
    assert body.get(field) == value, f"{field} of {k.cnid} is {body.get(field)!r}, expected {value!r}: {body}"
    return body


# ---------------------------------------------------------------- states

def provider_created(k):
    sf.expect(create(k), 201, "create")
    return k


def consumer_vc_for(k, issuer=sf.ISSUER_CONSUMER):
    k.consumer_vc = sf.credential(k.subject(), issuer)
    return k.consumer_vc


def provider_signed(k):
    """Validated and signed by the Provider, not yet confirmed by the Consumer."""
    provider_created(k)
    sf.expect(verify(k, consumer_vc_for(k)), 200, "verification")
    v = wait_validation(k)
    assert v["result"] == "SUCCESS", f"setup: Provider validation gave {v}"
    sf.poll(lambda: read(k).get("providerSignatureDate"), 10)
    assert read(k).get("providerSignatureDate"), f"setup: the Provider did not sign: {read(k)}"
    return k


def provider_finalized(k):
    provider_signed(k)
    sf.expect(set_status(k, "FINALIZED"), 200, "confirmation")
    wait_field(k, "lifecycleStatus", "ACTIVE")
    return k


def consumer_offered(k):
    sf.expect(receive_offer(k), 200, "offer receipt")
    return k


def consumer_accepted(k):
    consumer_offered(k)
    sf.expect(decide(k, "ACCEPTED"), 200, "accept")
    return k


def provider_vc_for(k, issuer=sf.ISSUER_PROVIDER, **kw):
    k.provider_vc = sf.credential(k.subject(provider_vc=True), issuer, **kw)
    return k.provider_vc


def consumer_finalized(k):
    consumer_accepted(k)
    sf.expect(verify(k, provider_vc_for(k)), 200, "verification")
    wait_field(k, "establishmentStatus", "FINALIZED")
    return k


def established(side, status):
    k = Contract(side)
    if side == "PROVIDER":
        if status == "INITIATED":
            sf.expect(search(k), 200, "existence check")
        elif status == "CREATED":
            provider_created(k)
        elif status == "FINALIZING":
            provider_signed(k)
        elif status == "FINALIZED":
            provider_finalized(k)
        elif status == "TERMINATED":
            provider_created(k)
            sf.expect(set_status(k, "TERMINATED"), 200, "terminate")
        else:
            raise AssertionError(status)
    else:
        if status == "CREATED":
            consumer_offered(k)
        elif status == "FINALIZING":
            consumer_accepted(k)
        elif status == "FINALIZED":
            consumer_finalized(k)
        elif status == "TERMINATED":
            consumer_offered(k)
            sf.expect(decide(k, "REJECTED"), 200, "reject")
        else:
            raise AssertionError(status)
    return k


def lifecycle(side, state):
    """A usage contract of this side in a lifecycle state, reached the way D7 allows."""
    k = established(side, "FINALIZED")
    provider = side == "PROVIDER"

    def mine(name):
        sf.expect(action(k, name), 200, f"setup {name}")

    def theirs(name):
        sf.expect(message(k, name), 200, f"setup counter-party {name}")

    def suspend():
        mine("SUSPEND") if provider else theirs("SUSPEND")

    if state == "ACTIVE":
        pass
    elif state == "REVOCATION_REQUESTED":
        mine("REQUEST_REVOCATION")
    elif state == "REVOCATION_PENDING":
        theirs("REQUEST_REVOCATION")
    elif state == "SUSPENDED":
        suspend()
    elif state == "REACTIVATION_REQUESTED":
        assert not provider
        suspend()
        mine("REQUEST_REACTIVATION")
    elif state == "REACTIVATION_PENDING":
        assert provider
        suspend()
        theirs("REQUEST_REACTIVATION")
    elif state == "REVOKED":
        theirs("REQUEST_REVOCATION")
        mine("ACCEPT_REVOCATION")
    elif state == "TERMINATED":
        mine("TERMINATE") if provider else theirs("TERMINATE")
    else:
        raise AssertionError(state)
    return k


STATE = {
    "ACTIVE": ("ACTIVE", "NONE"),
    "REVOCATION_REQUESTED": ("ACTIVE", "REVOCATION_REQUESTED"),
    "REVOCATION_PENDING": ("ACTIVE", "REVOCATION_PENDING"),
    "SUSPENDED": ("SUSPENDED", "NONE"),
    "REACTIVATION_REQUESTED": ("SUSPENDED", "REACTIVATION_REQUESTED"),
    "REACTIVATION_PENDING": ("SUSPENDED", "REACTIVATION_PENDING"),
    "REVOKED": ("REVOKED", "NONE"),
    "TERMINATED": ("TERMINATED", "NONE"),
}


def clean_background_wallet():
    """Ten successful automatic signings fill the window of the wallet's background breaker (D64),
    so that the failures that follow cannot open it and delay the retries of D41."""
    for _ in range(10):
        provider_signed(Contract("PROVIDER"))


# ---------------------------------------------------------------- breaker healing

_heal_contract = None


def heal(stubs_broken):
    """After deliberate neighbour failures: wait out an open breaker (D62) and refill the
    breaker windows with successful calls, so that later scenarios are not affected."""
    global _heal_contract
    time.sleep(sf.BREAKER_OPEN + 1)
    if stubs_broken & {"vc-issuer", "signer", "wallet", "connector"}:
        for _ in range(6):
            k = Contract("CONSUMER")
            receive_offer(k)
            decide(k, "ACCEPTED")
    if "wallet" in stubs_broken:
        for _ in range(4):  # automatic Provider signings, for the background breaker of the wallet
            provider_signed(Contract("PROVIDER"))
    if "counterparty" in stubs_broken:
        if _heal_contract is None:
            _heal_contract = established("PROVIDER", "FINALIZED")
        for _ in range(3):
            action(_heal_contract, "SUSPEND")
            action(_heal_contract, "REACTIVATE")
