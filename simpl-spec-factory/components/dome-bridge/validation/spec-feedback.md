# Spec feedback: DOME Marketplace Bridge

Step 29 of SAIL, assembled on 22 Dec 2026 by `spec-factory/pipeline/build_feedback.py` (engine 65ac08a). For the owners of the stories, the API definitions, the CDMs and the business process. Every point cites the ids it is about and the question that needs an answer; the full evidence is in the linked files.

**What this is.** An automated reading of the published specifications, as a builder would read them, before anything is built. A finding says where two careful readers would build different things, or where a builder would have to guess. It is not a judgement on the people who wrote the specs: most points are normal for specifications written by several teams over time.

## In short

- **Input:** 16 stories with 217 live acceptance criteria, 24 API operations, 12 business process requirements, and the CDMs of each API.
- **Findings:** 0: **0 to decide before building**, 0 to confirm, 0 small.
- **Mechanical checks:** 10 hits on the acceptance criteria and 3 on the API and CDM names; the agents triaged them, and the real ones are part of the findings above.
- **Coverage:** 217 of 217 criteria link to no operation and no process requirement; 24 of 24 operations and 12 of 12 process requirements have no criterion.

## Decide first

The blockers. A builder or tester cannot proceed on these without a decision, and two builders would decide differently.

## To confirm

The majors: the build can proceed on a sensible default, but the default should be confirmed.

| Id | Theme | Where | Finding | Question |
|---|---|---|---|---|

The 0 minor findings (wording, numbering, duplicates) are in [`ac-findings.json`](./ac-findings.json) and [`domain-findings.json`](./domain-findings.json).

## Coverage

From the links between criteria, operations and process requirements (step 12b, [`../inventory/inventory-review.md`](../inventory/inventory-review.md)). A gap is not always wrong, but each one is a place where the specs do not say how the parts connect.

- Operations with no criterion (24): `dome-bridge:GET /domeEnvironments`, `dome-bridge:GET /discoveryConfiguration`, `dome-bridge:PUT /discoveryConfiguration`, `dome-bridge:DELETE /discoveryConfiguration`, `dome-bridge:POST /searches`, `dome-bridge:GET /searchScope`, `dome-bridge:GET /onboarding`, `dome-bridge:POST /onboarding`, `dome-bridge:POST /onboarding/correction`, `dome-bridge:POST /onboarding/withdrawal`, `dome-bridge:POST /onboarding/decision`, `dome-bridge:PUT /onboarding/publicationConnection`, `dome-bridge:PATCH /onboarding/profile`, `dome-bridge:POST /onboarding/profileDecision`, `dome-bridge:POST /onboarding/deactivation`, `dome-bridge:POST /offerings`, `dome-bridge:GET /offerings/{aiServiceId}`, `dome-bridge:PUT /offerings/{aiServiceId}`, `dome-bridge:DELETE /offerings/{aiServiceId}`, `query-mapper-adapter:GET /searchScopes`, `query-mapper-adapter:GET /selfDescriptions`, `query-mapper-adapter:POST /selfDescriptions/advancedSearch`, `schema-manager:GET /schemas`, `schema-manager:POST /schemas`
- Process requirements with no criterion (12): `BP-DOME.01`, `BP-DOME.02`, `BP-DOME.03`, `BP-DOME.04`, `BP-DOME.05`, `BP-DOME.06`, `BP-DOME.07`, `BP-DOME.08`, `BP-DOME.09`, `BP-DOME.10`, `BP-DOME.11`, `BP-DOME.12`
- Criteria with no operation and no process requirement: 217, listed in the review.

## The data models (CDMs)

| API | CDM | Register status | Approved | Branch |
|---|---|---|---|---|

See [`cdm/README.md`](../../../cdm/README.md) for the state of the CDM register as a whole.

## How this was made

| Step | What | File |
|---|---|---|
| 12 | every story, criterion, operation and process requirement with a stable id, and the links between them | [`../inventory/`](../inventory/inventory.md) |
| 20a, 20b | the acceptance criteria: structure and wording (script), then completeness, testability, ambiguity, consistency and correctness (agent) | [`ac-checks.md`](./ac-checks.md), [`ac-review.md`](./ac-review.md) |
| 21a, 21b | the API definitions against the API, security and OWASP rules, and the coverage between operations and stories | [`api-checks.md`](./api-checks.md), [`api-review.md`](./api-review.md) |
| 22a, 22b | the business process as a flow: coverage, order against the decided states, hand-overs between parties, failure paths | [`bp-checks.md`](./bp-checks.md), [`bp-review.md`](./bp-review.md) |
| 23a, 23b | the domain language: API against CDM against the stories, by the `DDD-` and CDM rules; the draft glossary | [`domain-checks.md`](./domain-checks.md), [`domain-review.md`](./domain-review.md) |

The agents worked only from the published specs and each other's output, not from code or earlier builds. Their findings were not checked one by one by a person; treat each as a well-argued question, not a verdict.

