#!/usr/bin/env python3
"""Check every body the stubs answer with against the contract of the neighbour it stands for.

Runs without any system: python fixtures/validate_stubs.py. Exit code 1 when a body does not fit.
"""
import copy
import os
import sys
import uuid

import jsonschema
import yaml

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(HERE))
from lib import stubdata  # noqa: E402


def adapt(node):
    """OpenAPI 3.0 to JSON Schema: nullable, and writeOnly members are not required in answers."""
    if isinstance(node, list):
        return [adapt(n) for n in node]
    if not isinstance(node, dict):
        return node
    out = {k: adapt(v) for k, v in node.items()}
    if out.pop("nullable", False) is True and isinstance(out.get("type"), str):
        out["type"] = [out["type"], "null"]
    props = out.get("properties")
    if isinstance(props, dict) and isinstance(out.get("required"), list):
        write_only = {k for k, v in props.items() if isinstance(v, dict) and v.get("writeOnly")}
        out["required"] = [r for r in out["required"] if r not in write_only] or None
        if out["required"] is None:
            del out["required"]
    return out


def load(name):
    with open(os.path.join(HERE, "contracts", name)) as f:
        return adapt(yaml.safe_load(f))


def errors(doc, schema_name, body):
    schema = {"$ref": f"#/components/schemas/{schema_name}", "components": copy.deepcopy(doc["components"])}
    validator = jsonschema.Draft4Validator(schema, format_checker=jsonschema.FormatChecker())
    return [f"{'/'.join(str(p) for p in e.absolute_path) or '(root)'}: {e.message[:300]}"
            for e in validator.iter_errors(body)]


def cases():
    idp = load("idp-tier1-changes-openapi.yaml")
    published = load("idp-tier1-published-openapi.yaml")
    users = load("usersroles-published-openapi.yaml")
    catalogue = load("catalogue-openapi.yaml")
    contracts = load("contractmanager-openapi.yaml")
    pid, uid = str(uuid.uuid4()), str(uuid.uuid4())
    cid = "z" + "2" * 46
    for status in ("ACTIVE", "OFFBOARDING", "OFFBOARDED"):
        for email, roles, authority in (("a@acme.example", ["CONSUMER"], False),
                                        (None, ["PROVIDER", "CONSUMER"], True),
                                        (None, ["PROVIDER"], False)):
            agents = [stubdata.agent_entry(cid, s, "agent-01.example")
                      for s in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED")]
            yield (f"participant {status} {roles}", idp, "ParticipantResponse",
                   stubdata.participant(pid, "ACME", status, roles, agents, email, authority))
        yield (f"participant status {status}", idp, "ParticipantStatusResponse",
               stubdata.participant_status(pid, status))
    creds = []
    for status in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED"):
        body = stubdata.credential(cid, status, pid, "ACME")
        creds.append(body)
        yield (f"credential {status}", published, "CredentialDetailResponse", body)
    yield ("credential page", published, "CredentialsPagedResponse", stubdata.credential_page(creds, 0, 100, 4))
    yield ("empty credential page", published, "CredentialsPagedResponse", stubdata.credential_page([], 0, 100, 0))
    for enabled in (True, False):
        yield (f"user enabled={enabled}", users, "User", stubdata.user(uid, "U1", enabled, ["R1", "R2"]))
    for a, n in ((0, 0), (1, 2)):
        yield (f"contract summary {a}/{n}", contracts, "ActiveContractSummary", stubdata.contract_summary(a, n))
    for active in (0, 3):
        yield (f"catalogue summary {active}", catalogue, "ActiveResourceDescriptionSummary",
               stubdata.catalogue_summary(pid, active))
    for status in (400, 401, 403, 404, 409, 500, 502, 503, 504):
        for api, doc in (("identityProvider", idp), ("catalogue", catalogue), ("contractManager", contracts)):
            yield (f"{api} problem {status}", doc, "Problem", stubdata.problem(api, status))
    for status in (404, 500, 503):
        yield (f"usersroles problem {status}", users, "Problem", stubdata.problem("usersAndRoles", status))
        yield (f"identity provider plain problem {status}", idp, "Problem",
               {"type": "about:blank", "title": "error", "status": status})
    # Onboarding has no OpenAPI file; its answer is fixed by D105 (ARCHITECTURE.md section 6)
    onboarding = {"components": {"schemas": {"Tier1Users": {
        "type": "object", "required": ["participantId", "userIds", "recordedBy"], "additionalProperties": False,
        "properties": {"participantId": {"type": "string", "format": "uuid"},
                       "userIds": {"type": "array", "items": {"type": "string"}},
                       "recordedBy": {"type": "string", "enum": ["ONBOARDING", "BACKFILL"]}}}}}}
    for ids in ([], [uid]):
        yield (f"tier1 users {len(ids)}", onboarding, "Tier1Users", stubdata.tier1_users(pid, ids))


def main():
    failed = count = 0
    for label, doc, name, body in cases():
        count += 1
        found = errors(doc, name, body)
        if found:
            failed += 1
            print(f"FAIL {label} against {name}: {found[:4]}")
    print(f"{count} stub bodies checked, {failed} do not fit their contract")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
