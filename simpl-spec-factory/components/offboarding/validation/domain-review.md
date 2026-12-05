# Domain language review: offboarding (step 23b)

Proportionate review in the main session (RUN-JOURNAL.md). Names were aligned with the OpenAPI files in the validation (m5, VERIFIED.md). The draft glossary is `glossary.md`.

## Summary

2 findings: 1 major, 1 minor (`domain-findings.json`). Glossary: 15 terms, 12 agreed, 3 proposed (off-boarding attempt, Tier 1 account, GA operator), 0 open.

| Id | Severity | Rule | In short |
|---|---|---|---|
| D-001 | major | DDD-06 | No CDM yet; the conceptual model of section 7 holds the names |
| D-002 | minor | DDD-01 | attempt and Offboarding (schema): one concept, mapping in the glossary |

## Entities and boundaries

| Entity | Owner | In this build |
|---|---|---|
| Off-boarding attempt, check outcome, forced request, e-mail outbox entry | Offboarding service | built |
| Participant, status, agent, credential | Identity Provider | stub (read and changed through I3 to I6) |
| Tier 1 user ids | Onboarding | stub (I14) |
| Tier 1 user | Users and Roles | stub (I13) |
| Active resource descriptions | Catalogue | stub (I8) |
| Active contracts | Contract Manager on each agent | stub (I10) |

## 23a triage in numbers

4 findings, all DDD-06 (no CDM for each of the four APIs): real, one finding D-001.
