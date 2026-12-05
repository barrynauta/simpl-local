# API review: offboarding (step 21b)

Proportionate review in the main session (RUN-JOURNAL.md). The five files were checked by the API, security and conformance reviewers of the validation (simpl-offboarding/validation/API.md, SEC.md, CF.md; fixed in rounds 1 and 2). This review looks for what the build still needs.

## Summary

5 findings: 1 blocker, 2 major, 2 minor (`api-findings.json`).

| Id | Severity | Rule | In short |
|---|---|---|---|
| P-001 | blocker | OWA-API8 | credentialId from a public key: function not given, published length does not fit sha384 |
| P-002 | major | COV-02 | Onboarding tier1Users has no OpenAPI; the stub needs one shape |
| P-005 | major | OWA-API2 | Realm, clients, scopes, token exchange and base path for the build |
| P-003 | minor | COV-02 | createParticipant and PUT /users/{userId}: published, reference files added |
| P-004 | minor | API-31 and others | 21a triage: 11 hits, 0 real |

## Blocker

P-001: AD-25 binds the agent's server certificate to the participant's credentials by public key hash. The function is not in the specs, and the published maxLength 64 does not fit a full sha384 in base58btc. Decided provisionally in D104, with an owner question to the Identity Provider owners.

## Coverage

Every one of the 22 operations has a criterion (step 12b). COV-02: 4 places, all real (P-002, P-003). Published contracts the build reuses unchanged (credential list and change, Users and Roles, the Notification Service message) were added to the input set as references (`specs/reference/published/`, iaa-common commit 0139dc2).

## 21a triage in numbers

12 findings in 30 places: 1 real gap (A-012, carried by P-002), 11 not a gap for the build (P-004), each already recorded in AD-15 or the validation.
