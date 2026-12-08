<!--
key: SIMPL-29022
type: Story
summary: "[API] - API to store Contract Clause document"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-16251]
created: 2026-06-22
updated: 2026-12-01
-->

# SIMPL-29022 - [API] - API to store Contract Clause document

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14736](../../README.md) (L2) › [SIMPL-16251](../README.md) (Epic) › SIMPL-29022 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Provider

**I want to** store a contract clause document

**so that** I can publish a resource description that informs potential Consumers about the contractual terms and obligations for the resource.

**Acceptance Criteria**

**AC1: A Provider stores a contract clause document – positive case**

**Given** I am authenticated as a Provider, with a role authorising contract clauses management

**When** I request to store a contract clause document

**And** I invoke POST /contractClauses/sourceDocument

**And** the body of the request contains

the documentName (string)

the sourceDocument

**Then** I receive a 201 Created response

**And** the contract clause document is stored and document hash is generated

**And** the body of the response contains

the documentId (UUID)

the documentHash (string)

the hashAlgorithm (string)

the documentName (string)

**AC2: A Provider stores a contract clause document – error case (authenticated)**

**Given** I am authenticated as a Provider, with a role authorising contract clauses management

**When** I request to store a contract clause document

**And** I invoke POST /contractClauses/sourceDocument

**And** the request cannot be properly fulfilled

**Then** an appropriate error response is returned (e.g. 400, 406, 415, 500)

**AC3: A Provider stores a contract clause document – unauthenticated case**

**Given** I am not authenticated

**When** I request to store a contract clause document

**And** I invoke POST /contractClauses/sourceDocument

**Then** the request is rejected with a 401 Unauthorized error

**AC4: A Provider stores a contract clause document – error case (authenticated with unauthorised role)**

**Given** I am authenticated as a Provider, without a role authorising contract clauses management

**When** I request to store a contract clause document

**And** I invoke POST /contractClauses/sourceDocument

**Then** the request is rejected with a 403 Forbidden

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16251 - A Provider adds contract clauses to a new Resource description via UI](../README.md) (Epic)

