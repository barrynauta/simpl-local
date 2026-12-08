<!--
key: SIMPL-29049
type: Story
summary: "[API] - API to retrieve Contract Clause document (xfsc-adv-search)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-16251]
created: 2026-06-23
updated: 2026-12-01
-->

# SIMPL-29049 - [API] - API to retrieve Contract Clause document (xfsc-adv-search)

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14736](../../README.md) (L2) › [SIMPL-16251](../README.md) (Epic) › SIMPL-29049 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Provider or Consumer

**I want to** retrieve a contract clause document

**so that** I can investigate the details of the contract clause when inspecting a resource description or usage contract

**Acceptance Criteria**

**AC1: A Provider or Consumer retrieves a contract clause document – positive case**

**Given** I am authenticated as a Provider or Consumer, with a role authorising the retrieval of contract clauses

**And** a contract clause document has been created in the past

**When** I request to retrieve a contract clause document for a specific documentId

**And** I invoke the GET /contractClauses/sourceDocument/{documentId} API

**Then** I receive a 200 Ok response

**And** the body of the response contains the requested document

**AC2: A Provider or Consumer retrieves a contract clause document – error case (documentId not found)**

**Given** I am authenticated as a Provider or Consumer, with a role authorising the retrieval of contract clauses

**When** I request to retrieve a contract clause document for a specific documentId

**And** the documentId does not exist

**And** I invoke the GET /contractClauses/sourceDocument/{documentId} API

**Then** the request is rejected with a 404 Not Found

**AC3: A Provider or Consumer retrieves a contract clause document – error case (authenticated)**

**Given** I am authenticated as a Provider or Consumer, with a role authorising the retrieval of contract clauses

**When** I request to retrieve a contract clause document for a specific documentId

**And** I invoke the GET /contractClauses/sourceDocument/{documentId} API

**And** the request cannot be properly fulfilled

**Then** an appropriate error response is returned (e.g. 400, 406, 415, 500)

**AC4: A Provider or Consumer retrieves a contract clause document – unauthenticated case**

**Given** I am not authenticated

**When** I request to retrieve a contract clause document for a specific documentId

**And** I invoke the GET /contractClauses/sourceDocument/{documentId} API

**Then** the request is rejected with a 401 Unauthorized error

**AC5: A Provider or Consumer retrieves a contract clause document – error case (authenticated with unauthorised role)**

**Given** I am authenticated as a Provider or Consumer, with a role authorising the retrieval of contract clauses

**When** I request to retrieve a contract clause document for a specific documentId

**And** I invoke the GET /contractClauses/sourceDocument/{documentId} API

**Then** the request is rejected with a 403 Forbidden

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16251 - A Provider adds contract clauses to a new Resource description via UI](../README.md) (Epic)

