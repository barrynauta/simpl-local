# Decisions: Offboarding (step 30)

Written on 5 Dec 2026 in the main session, not by a 30a agent (RUN-JOURNAL.md, step 30). The off-boarding specs already carry their own approved decisions; this file **references them and does not restate them** (D101). It adds only what a one-component factory build needs: the scope (D102), how tests observe stubs (D103), the gaps the steps 20 to 23 found for the build, provisional defaults for the six open owner points, the environment (E) and the quality targets (Q). Full text of each decision in `decisions.json`; the tables give the topic and status. Terms: `glossary.md`.

Ids start at 101 (D101, E101, Q101) so they cannot be read as ids the specs already use: E1 is the e-mail screen of step 5, Q1 to Q10 are the step 1 questions, and D4, D5 and D26 are decisions of the Onboarding API that AD-15 cites. The verification script needs the letters D, E and Q.

## Source hierarchy (D101)

1. These decisions.
2. The approved decisions in the specs, referenced, not restated:

| Set | Where in `specs/` | Status |
|---|---|---|
| AD-01 to AD-25 | architecture/ARCHITECTURE.md section 8 | approved 4 Dec 2026 (AD-24, AD-25 with V1 to V6) |
| F1 to F6, V1 to V6 | architecture/QUESTIONS.md | approved 4 Dec 2026 (F3 changed to 3 working days) |
| O1, O2, O6, O7 | architecture/QUESTIONS.md, 'Assumed answers of the IAA owners' | assumed 5 Dec 2026, to be checked with the IAA owners before go-live |
| Validation decisions 1 to 11, majors M and minors m | questions/validation-DECISIONS.md, questions/validation-VERIFIED.md | taken 4 Dec 2026 |
| S1 to S12 | questions/step3-QUESTIONS.md | answered 4 Dec 2026 |
| C3 to C28 | questions/step4-QUESTIONS.md | accepted 4 Dec 2026 |
| U2 to U20 | ux/QUESTIONS.md | accepted 4 Dec 2026 |
| A1 to A23 | cited in ARCHITECTURE.md | approved with step 2 |

3. The acceptance criteria (`stories/`) for behaviour.
4. `api/offboarding-be/offboarding-v1.yaml`, the four changes files and `asyncapi/offboarding-v1.yaml` for the wire format. They are already the decided contract: no decision here makes them stricter or wider, so there is no contract change list and the fuzz known-list starts empty.
5. ARCHITECTURE.md sections 3 and 6 for states and mechanisms.
6. `ux/` for the UI; `texts.json` keys are the wording.
7. The business process for the order of steps.

Findings already settled in the validation of steps 1 to 5 are cited in the findings, not decided again.

## Sources and scope

| Id | Topic | Status | Closes |
|---|---|---|---|
| D101 | Source hierarchy; the decisions of steps 1 to 5 stand as written | follows the specs | F-010 |
| D102 | Scope of the build: what is built, what is a stub | provisional | F-001, P-003 |
| D103 | A neighbour's state is observed through the stub's request journal | provisional | F-002 |

## Outbound calls to participant agents

| Id | Topic | Status | Closes |
|---|---|---|---|
| D104 | credentialId of an agent's server certificate | provisional | P-001 |

## Neighbour contracts

| Id | Topic | Status | Closes |
|---|---|---|---|
| D105 | Onboarding getParticipantTier1Users: the answer the stub gives | follows the specs | P-002 |

## Open owner points (provisional)

| Id | Topic | Status | Closes |
|---|---|---|---|
| D106 | O3: the Catalogue counts by issuer | provisional | F-012 |
| D107 | O4: negotiations are read through the EDC Connector Adapter | provisional | F-013 |
| D108 | O5: an agent without the active contract check | provisional | F-014 |
| D109 | C1: an active negotiation is any state other than FINALIZED or TERMINATED | provisional | F-007 |
| D110 | C2: an expired agreement is not counted | provisional | F-011 |
| D111 | U1: participant list layout as the design assumes | provisional | F-006 |

## Forced off-boarding

| Id | Topic | Status | Closes |
|---|---|---|---|
| D112 | 3 working days: Monday to Friday in the time zone of the governance authority agent | provisional | B-001 |

## Security and monitoring

| Id | Topic | Status | Closes |
|---|---|---|---|
| D113 | Refused calls are counted for the alert | provisional | F-005 |

## Data model

| Id | Topic | Status | Closes |
|---|---|---|---|
| D114 | The conceptual model of section 7 holds the domain names | follows the specs | D-001 |
| D115 | Glossary terms for the build | follows the specs | D-002 |

## Environment

| Id | Topic | Status | Closes |
|---|---|---|---|
| E101 | Identity provider: Keycloak, realm simpl, with token exchange | provisional | P-005 |
| E102 | Stubs of the governance authority side: WireMock | provisional |  |
| E103 | Participant agents: network, host names, certificates | provisional |  |
| E104 | Store: PostgreSQL | provisional |  |
| E105 | Messaging: Kafka; the Notification Service is not run | provisional |  |
| E106 | Ports and base paths | provisional |  |
| E107 | Configuration and test durations | provisional | F-003 |
| E108 | Fault injection and test controls | provisional | F-004 |
| E109 | UI: a standalone app in place of the Identity Provider frontend | provisional |  |
| E110 | Reuse choices for the remaining capabilities | provisional |  |

## Quality targets

| Id | Topic | Status | Closes |
|---|---|---|---|
| Q101 | Response time (performance efficiency) | provisional |  |
| Q102 | Throughput | provisional |  |
| Q103 | Limits and bounded resources (NFR-04, NFR-05) | provisional |  |
| Q104 | Availability, recovery and backup (NFR-06) | provisional |  |
| Q105 | Design load and scaling (NFR-12) | provisional |  |
| Q106 | Maintainability (NFR-09) | provisional |  |
| Q107 | Recoverability of jobs and shutdown (NFR-07) | provisional |  |
| Q108 | Observability (NFR-08) | provisional |  |

## Open owner points taken as provisional decisions

| Owner point | Decision | Default taken | Who confirms |
|---|---|---|---|
| O3 | D106 | Catalogue counts by issuer; unmapped id gives 409 | Catalogue owners |
| O4 | D107 | Negotiations read through the EDC Connector Adapter | Contract-billing owners |
| O5 | D108 | Agent without the check: NOT_POSSIBLE (stub answers 404) | Contract-billing owners, agent chart teams |
| C1 | D109 | Active negotiation = not FINALIZED or TERMINATED; no state list invented | Contract owners |
| C2 | D110 | Expired agreement ends as TERMINATED, not counted | Contract owners |
| U1 | D111 | List layout as the design assumes; 'existing (assumed)' texts used | Identity Provider frontend owners |

All six touch only neighbours that run as stubs, except U1 (the UI layout). None changes the Offboarding service's own behaviour.

## Stories built and stubbed (D102)

| Built (live criteria) | Stubbed (criteria retired from this build's count by D102) |
|---|---|
| OFFB-1 to OFFB-12, OFFB-25, OFFB-26 (Offboarding service); OFFB-18, OFFB-19, OFFB-20, OFFB-27 (UI). OFFB-1/AC4 retired: it is the GA Tier 2 gateway. | OFFB-13 to OFFB-17 (Identity Provider), OFFB-21, OFFB-22 (Catalogue), OFFB-23, OFFB-24, OFFB-30 (Contract Manager), OFFB-28 (Onboarding), OFFB-29 (Users and Roles) |

Live criteria for verification: 322 less 123 = 199.

## Questions for the owners, by impact

1. Identity Provider owners: the exact function from public key to credentialId and its maximum length (D104). The build's binding check rests on it.
2. IAA owners: the assumed answers O1, O2, O6 and O7, before go-live (specs).
3. Contract owners and contract-billing owners: C1, C2, O4, O5 (D107 to D110).
4. Catalogue owners: O3 (D106).
5. Onboarding owners: write getParticipantTier1Users into the Onboarding OpenAPI (D105).
6. Governance authority: public holidays in the 3 working days (D112).
7. Identity Provider frontend owners: U1 (D111).
8. API owner: the body limit behind 413 (Q103).

## Added after run 1 (6 Dec 2026)

Written in the main session, as in run 1. The 20 owner questions of the run 1 report (section 6) and two changes of the input set are findings R-001 to R-022 in `validation/run-findings.json`. Their answers were accepted by the operator on 5 and 6 Dec 2026 and carried into the specs (input set of 6 Dec 2026, simpl-local 9c56a293), so most decisions only point to them. Earlier decisions are not rewritten: they carry `refined_by` or `overridden_by` and `later_change`.

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D116 | Answers to run 1 are in the specs | A24 to A42, C29 to C33, U21 to U24, O8, O9 join level (2) of D101 and win; the full list of what changes for the build is in decisions.json | follows the specs | R-001, R-003 to R-011, R-015 to R-019 |
| D117 | Scope of run 2 | D102 stays; OFFB-31 (connector work, like OFFB-30) and the new criteria of stubbed stories are not built (13 criteria retired) | provisional | R-022 |
| D118 | Not verifiable black box | No fault hook; tests may pause and restart containers; the 12 criteria the specs list (A34, A35) leave the live count and are covered by the service's own tests | follows the specs | R-014 |
| D119 | credentialId within 64 characters | 'z' + base58btc of the SHA-256 multihash of the DER SubjectPublicKeyInfo, at most 48 characters; replaces D104 | provisional | R-021 |
| E111 | Test tokens | clients with a 5-second token and another audience, a realm 'other' for another issuer (O9) | provisional | R-002 |
| E112 | Agent hosts | pool agent-01 to agent-60.example, one certificate each, one host per test participant, agent-default.example for smoke and load; replaces E103's host list | provisional | R-012, R-013 |
| E113 | Stateful Identity Provider stub | the stub keeps the status the service sets (C32) | provisional | R-020 |

Refined: D101, D102, D103, D108, D111, D112, E101, E102, E108, Q102, Q103, Q108. Overridden: D104 (by D119), E103 (by E112).

Live criteria for run 2: 210 of 358 (D102 retires 123, D117 13, D118 12).

Questions for the owners, new: O8 (credentialId function, D119), O9 (test realm, E111), and whether OFFB-31 gets a build of its own against the real stack (D117).

## Added after run 2 (6 Dec 2026)

The 15 owner questions of run 2 (report section 6) became R-023 to R-037. Each is closed by one new decision; refined decisions carry refined_by and later_change.

| Id | Topic | Status | Closes |
|---|---|---|---|
| D120 | Body checks: 415 before 400, and no body is 400 | provisional | R-023 |
| D121 | Reads allowed before the confirm, Accept and same-operator checks | provisional | R-024 |
| E114 | Test user with IATTR_M as a client role only | provisional | R-025 |
| E115 | PostgreSQL container name in the build profile | provisional | R-026 |
| E116 | Identity Provider stub keeps credential state | provisional | R-027 |
| E117 | Test clock for the forced-request expiry | provisional | R-028 |
| D122 | No clock skew on token expiry | provisional | R-029 |
| D123 | Audit retention through a separate purge role | provisional | R-030 |
| E118 | Participants network range is configurable | provisional | R-031 |
| D124 | Stack-only build: rules in scope and documents to ship | provisional | R-032 |
| D125 | Restore and shutdown are tested by the suite | provisional | R-033 |
| D126 | What the per-agent circuit breaker counts | provisional | R-034 |
| D127 | Correlation id end to end | provisional | R-035 |
| D128 | Third-party test image findings | provisional | R-036 |
| D129 | The UI counts in the build verdict | provisional | R-037 |

Questions for the owners: D121 (read before refusal) and D122 (zero clock skew), both approved by the operator on 6 Dec 2026.

## Added after run 3 (6 Dec 2026)

The 17 owner questions of run 3 (report section 6) became R-038 to R-054, each closed by one new decision.

| Id | Topic | Status | Closes |
|---|---|---|---|
| D130 | All suspensions before the first revocation | follows the specs | R-038 |
| D131 | The forced-request list needs the Identity Provider | provisional | R-039 |
| D132 | Order of status and lock checks per operation | follows the specs | R-040 |
| D133 | Retry for neighbour writes and reads | provisional | R-041 |
| D134 | How a failed read-back after the mark is set up | provisional | R-042 |
| D135 | Agent certificate matches any VALID agent credential of P | provisional | R-043 |
| D136 | Failed credential read before a revocation | provisional | R-044 |
| D137 | Location header is a path | provisional | R-045 |
| D138 | Header injection: only line breaks are removed | provisional | R-046 |
| D139 | Trace context, log fields and metric names | provisional | R-047 |
| D140 | Every job runs under a lock; notices carry an event id | provisional | R-048 |
| D141 | Data models are delivered, never "not applicable" | provisional | R-049 |
| D142 | 405 for every method a path does not declare | provisional | R-050 |
| D143 | Unknown and malformed query parameters | provisional | R-051 |
| E119 | Proxies re-resolve their upstreams | provisional | R-052 |
| E120 | The test clock does not drive token validation | provisional | R-053 |
| E121 | Notice configuration of the stack follows OFFB-12/AC10 | provisional | R-054 |

## Added after run 4 (6 Dec 2026)

The 17 owner questions of run 4 (report section 6) became R-055 to R-071, and the stub fault of the first pass R-072; each is closed by one new decision. D154 and D157 carried an owner question; the operator approved both as proposed on 7 Dec 2026.

| Id | Topic | Status | Closes |
|---|---|---|---|
| D144 | One refused-call counter | provisional | R-055 |
| D145 | Agent order for the 20-agent limit | follows the specs | R-056 |
| D146 | A passed expiresAt shows EXPIRED at once | provisional | R-057 |
| D147 | Breaker opens after 5 consecutive failures | provisional | R-058 |
| D148 | An OFFBOARDED participant always answers 409 | follows the specs | R-060 |
| D149 | Credential lists: VALID once, then SUSPENDED | follows the specs | R-061 |
| D150 | One exchanged token for all credential lists | follows the specs | R-062 |
| D151 | The 255 cut is defence in depth, not a suite case | provisional | R-063 |
| D152 | Every check runs and shows its own outcome | follows the specs | R-064 |
| D153 | Order of 401, 403, 404, 405, 415 and 400 | provisional | R-066 |
| D154 | E114 stands: IATTR_M as a client role of offboarding-be is accepted | approved 7 Dec 2026 | R-067 |
| D155 | Two criteria without a suite scenario | provisional | R-068 |
| D156 | A confirmation answers the attempt as the schema declares | provisional | R-069 |
| D157 | Availability, RTO and RPO | approved 7 Dec 2026 | R-070 |
| D158 | More platform rules not applicable; CDM style | provisional | R-071 |
| D159 | Timestamps have microsecond precision | approved 9 Dec 2026 | R-073 |
| D160 | The technology stack is the project's, from upstream participant management | approved 9 Dec 2026 | R-074 |
| D161 | Unreadable Content-Type on a request without a body: 400 invalidInput, never 500 | provisional | run 6 gap 2 |
| D162 | Run 8 stores with plain JDBC instead of Spring Data JPA (stack deviation, run 8 only) | approved 13 Dec 2026 | run 8 stack check |
| E122 | Backup and restore run as the schema owner; drop and create as the administrator | provisional | R-065 |
| E123 | Restart time and lock scenarios | provisional | R-059 |
| E124 | Stub credential state is per test participant | provisional | R-072 |
| E125 | A real PostgreSQL (zonky or Testcontainers) for the build's own store and job tests; no H2 | provisional | run 6 coverage gate |
