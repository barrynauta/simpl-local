"""Verifiable credentials for the validation scenarios (decision D17)."""
import copy
import uuid

from . import config as C
from . import util


def make_vc(subject, issuer, valid_from=None, valid_until="default", vc_id=None, proof=True, extra=None):
    vc = {
        "@context": ["https://www.w3.org/ns/credentials/v2"],
        "id": vc_id or "urn:uuid:" + str(uuid.uuid4()),
        "type": ["VerifiableCredential", "UsageContractCredential"],
        "issuer": issuer,
        "validFrom": valid_from or util.iso_in(-300),
        "credentialSubject": copy.deepcopy(subject),
    }
    if valid_until == "default":
        vc["validUntil"] = util.iso_in(86400)
    elif valid_until is not None:
        vc["validUntil"] = valid_until
    if proof:
        vc["proof"] = {
            "type": "DataIntegrityProof",
            "cryptosuite": "eddsa-jcs-2022",
            "created": util.iso_in(-200),
            "proofPurpose": "assertionMethod",
            "verificationMethod": issuer + "#key-1",
            "proofValue": "z3FXQjecWufY46yg5abdVZsXqLhxhueuSoZgNRgRyQz9mYx7",
        }
    if extra:
        vc.update(extra)
    return vc


def subject_of(rec, with_agreement=False, offer_hash=None):
    s = {
        "contractNegotiationId": rec["neg"],
        "assetId": rec["asset"],
        "providerId": rec["prov"],
        "consumerId": rec["cons"],
        "offerHash": offer_hash or rec["hash"],
    }
    if with_agreement:
        s["contractAgreementId"] = rec["agr"]
    return s


def consumer_vc(rec, issuer=None, **kw):
    """The Consumer's signed usage contract offer, as the Provider's connector submits it."""
    return make_vc(subject_of(rec), issuer or C.TRUSTED_CONSUMER_ISSUER, **kw)


def provider_vc(rec, issuer=None, **kw):
    """The Provider's signed usage contract, as the Consumer's connector submits it."""
    return make_vc(subject_of(rec, with_agreement=True), issuer or C.TRUSTED_PROVIDER_ISSUER, **kw)
