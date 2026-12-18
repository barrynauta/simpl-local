# Business process review (step 22b): contract-management

Step 22b, 18 Dec 2026. Reads the BP07 and BP10 process files, the step 12 inventory and links, the 22a checks ([bp-checks.md](./bp-checks.md)), the findings of 20b (`F-`), 21b (`P-`) and 23b (`D-`), and the step 30 decisions (`D1` to `D36`, `E`, `Q`). It judges the process as a flow: order, parties, hand-overs and failure paths. Findings are in [bp-findings.json](./bp-findings.json). Earlier findings are referred to, not repeated.

## Summary

| Severity | Count |
|---|---|
| blocker | 3 |
| major | 11 |
| minor | 5 |
| **total** | **19** |

The main path of BP07 is well decided at each end of every call: the decisions give clear states, operations and commit points for both services. The gaps sit between the parties: what travels from one Contract Manager to the other, who carries it, and what the other side does when something fails.

The 5 findings with most impact:

1. **B-001 (blocker)**: no party produces the human-readable terms and their hash. The Provider sends ids only; the Consumer receives `{humanReadable, hash}`; the Provider never checks the terms it countersigns.
2. **B-002 (blocker)**: the Consumer-signed usage contract offer has no carrier to the Provider's `PUT /verifications`. `/signed/{id}/true` has no body; the stories that described this are not in the set.
3. **B-003 (blocker)**: the Provider side is `ACTIVE` before the Consumer validates, and stays `ACTIVE` if the Consumer rejects. The process says no contract exists in that case.
4. **B-004 (major)**: a `FAILED` validation leaves both sides `FINALIZING` with nobody told and no timeout.
5. **B-010 (major)**: an inbound lifecycle message can suspend or terminate a usage contract without a check that the sender is the counter-party of that contract.

## Blockers and their questions

| Id | Step | Question for the process owner |
|---|---|---|
| B-001 | BP07.04 to BP07.05, BP07.08 | Which party and component produce the human-readable terms and their hash, how do they reach the Consumer-side `POST /contractOffers`, and should the Provider check `offerHash` in BP07.08? |
| B-002 | BP7.5.2 to BP07.08 | How does the Consumer's signed usage contract offer reach the Provider-side `PUT /verifications`: in the `/signed` call, a connector notification, or a read on the Consumer side? |
| B-003 | BP07.10 to BP07.12 | Is the usage contract active for the Provider before the Consumer has confirmed? If the Consumer rejects, what happens to the Provider-side usage contract? |

The decisions win over the process (source hierarchy), so for B-003 the build follows D6 and D18 until the owner answers. For B-001 and B-002 no decision covers the hand-over, so two builders would choose different carriers.

## Flow table

Parties: C = Consumer, P = Provider. CM = Contract Manager, UI = Contract UI backend. States are `establishmentStatus` / `lifecycleStatus` of D5 on the side named.

| Step | Party (component) | Input | Output | Hand-over | Failure outcome | State before, after | Findings |
|---|---|---|---|---|---|---|---|
| BP07.01 / 7.1.1 Request offer | C user (Catalogue UI, consumption adapter `POST /contracts`, connector) | resource selection | negotiation started | connector to connector, outside this component (D1) | Catalogue UI messages (out of scope, D1) | C: no record, no record | B-014 |
| BP07.02 / 7.2.1 Verify access policy | P (connector) | Consumer self-description | allowed or refused | connector; `create` trusts it (D12) | outcome 'Access policy restriction', shown by the Catalogue UI | P: no record | none |
| BP07.03 / 7.2.2 Verify existing contract | P CM `POST /agreements/{id}/search` (called by connector) | consumerId, assetId | `activeContractFound` in the 200 | 200 body plus `EXISTENCE_CHECK_COMPLETED` (D11, D13) | found: TERMINATED plus notification | P: none, INITIATED or TERMINATED | B-013 |
| BP07.04 / 7.3.1 Create offer | P CM `POST .../create` (called by connector) | four ids | 201 CREATED | `OFFER_CREATED` with ids only (D13) | 400, 409, no change | P: none or INITIATED, CREATED / PENDING | B-001, B-013 |
| BP7.3.2 Provide offer | open: connector, unnamed caller of C CM `POST /contractOffers` | open: who supplies `humanReadable` and `hash` | C record and UI copy | C CM calls UI first (D12, D33) | UI failure: 500, nothing stored | C: none, CREATED / PENDING, offer CREATED | **B-001** |
| BP07.05 / 7.4.1 Review | C user (UI `GET /contractOffers...`) | offer | decision | none | timeout after P7D: reject (D15) | unchanged | B-015 |
| BP7.4.2 Reject or timeout | C user or UI scheduler, then C CM `PATCH .../reject` | decision | `/signed/{id}/false` | connector call without body (D13) | CM error: copy stays CREATED, retried (D15) | C: CREATED, TERMINATED / TERMINATED; P: CREATED, open | **B-006**, B-008 |
| BP07.06 / 7.5.1 Sign (C) | C user, then C CM `PATCH .../accept`: VC Issuer, Signer | stored offer | Consumer usage contract VC | synchronous chain (D14) | 500, nothing recorded; orphan VC (D33) | C: CREATED, CREATED until all steps succeed | B-008 |
| BP07.07 / 7.5.2 Store and provide (C) | C CM: wallet, connector | Consumer VC | wallet entry; `/signed/{id}/true` | `/signed` has no body; VC carrier to P open | 500, nothing recorded | C: CREATED, FINALIZING / PENDING | **B-002**, B-008 |
| BP07.08 / 7.6.1 Validate (P) | P CM `PUT /verifications` (caller open) | Consumer VC | result SUCCESS, REJECTED, FAILED | REJECTED: `NEGOTIATION_TERMINATED` and e-mail (D16, D20) | FAILED: nothing sent, record stays open | P: CREATED, FINALIZING; REJECTED: TERMINATED | **B-001**, **B-002**, B-004 |
| BP07.09 / 7.7.1 Sign (P) | P CM: VC Issuer, Signer (automatic, D18) | Consumer credentialSubject plus contractAgreementId | Provider usage contract VC | none until stored | stays FINALIZING, ERROR log; retry via `.../issue` with no caller | P: FINALIZING, FINALIZING | B-005 |
| BP07.10 / 7.7.2 Store (P) | P CM: wallet | Provider VC | wallet entry | none | as BP07.09 (D19) | P: FINALIZING, FINALIZED / ACTIVE | **B-003**, B-005 |
| BP07.11 / 7.7.3 Notify C | P CM, connector | Provider VC | `USAGE_CONTRACT_SIGNED` with VC | notification, retried 3 times (D13, D32) | logged; local state kept | P: FINALIZED / ACTIVE | none (BA-003 covered) |
| BP07.12 / 7.8.1 Confirm (C) | C CM `PUT /verifications` (caller: connector, assumed) | Provider VC | result; wallet entry (D10 c) | none back to P on SUCCESS; REJECTED: `NEGOTIATION_TERMINATED` | FAILED: stays FINALIZING; REJECTED: C TERMINATED, P stays ACTIVE | C: FINALIZING, FINALIZED / ACTIVE or TERMINATED | **B-003**, B-004, B-007, B-014 |
| Lifecycle (BP11, not published) | P or C user, CM `POST /usageContracts/{id}/actions` | action, reason | both sides changed (D7) | `lifecycleMessages` to counter-party first (D22) | 500, no local change; counter-party may have changed | ACTIVE / SUSPENDED / REVOKED / TERMINATED (D7) | B-009, B-010, B-011 |
| BP10.01 to BP10.05 Billing | P (billing, not this component?) | usage contract reference | billing data | not decided | not decided | needs ACTIVE | B-012 |

Order against the decided states (step 2 of the brief):

- **States ahead of the process**: Provider ACTIVE at BP07.10, before BP07.12 (B-003).
- **Steps with no state**: BP07.01 and BP07.02 on the Consumer side (B-014); BP07.12 SUCCESS has no message back (B-007).
- **States no step reaches**: Provider-side TERMINATED after a Consumer rejection or timeout (B-006); TERMINATED after a FAILED validation or a failed Provider signing (B-004, B-005).
- **Process material out of order**: the dynamic view signs Provider first (B-016).

## 22a triage in numbers

| 22a check | Findings | Out of scope | Covered under another name | Real gap |
|---|---|---|---|---|
| BP-01 no criterion | 2 | 0 | 1: BA-003 (D13 `USAGE_CONTRACT_SIGNED`, D16; connector leg not in this component) | 1: BA-001 (B-001) |
| BP-02 no operation | 2 | 0 | 2: BA-002, BA-004 (D16 `PUT /verifications`; missing link, B-018) | 0 |
| BP-03 story not in the process | 13 | 3 in other processes: BA-007 (BP05B), BA-008 (after establishment, Consent Management), BA-015 (BP12D) (B-019) | 4 placed in BP07: BA-005 (after BP07.12, D10 c), BA-006 (BP07.08 failure path, D20), BA-016 (BP07.05 timeout, D15), BA-017 (BP07.12, tests only, D1) (B-015) | 6 in the unpublished BP11: BA-009 to BA-014 (B-011) |
| BP-04 unknown id | 0 | | | |

In total: 17 findings from 22a; 3 belong to other processes, 7 are covered under another name or placed in BP07, and 7 are real gaps (BA-001 and the six lifecycle stories). One gap 22a does not report: BP10 has no criterion and no decision at all (B-012).

## Assumptions

- The connector carries messages between the two Contract Managers, as D13 assumes; where no decision names the caller of an inbound operation, the hand-over is counted as open.
- Stories listed in `specs/README.md` as not included (in review or retired) are used only as evidence that a hand-over was once described, never as requirements.
