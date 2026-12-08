<!--
key: SIMPL-28667
type: Story
summary: "[Backend][Implementation] Deployment Script Types Management"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Infrastructure Management]
release: [Minor Release Q3-2026]
parents: [SIMPL-24071]
created: 2026-06-09
updated: 2026-12-01
-->

# SIMPL-28667 - [Backend][Implementation] Deployment Script Types Management

> **Trace:** [BP09B · SIMPL-10773](../../../../README.md) (L0) › [SIMPL-25305](../../../README.md) (L1) › [SIMPL-25306](../../README.md) (L2) › [SIMPL-24071](../README.md) (Epic) › SIMPL-28667 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As an** Infrastructure Provider

**I want** to manage the available deployment script types via a dedicated API

**So that** I can register, inspect, and deactivate different deployment script types related to my deployment scripts

**Acceptance Criteria – Positive Scenarios**

**AC1 - Successfully retrieve all active deployment script types**

**Given** the database contains valid deployment script type records

**When** I as an authenticated Provider with management permissions, send a "GET" request to "/scripts/types"

**Then** the response status code should be 200

**And** the response body should contain a list of all script types

**And** each item in the list must include the "id", "name", "description", and "active" fields

**AC2 - Successfully create a new deployment script type**

**Given** a valid request payload containing a "name" and a "description"

**When** I as an authenticated Provider with management permissions, send a "POST" request to "/scripts/types" with the payload

**Then** the response status code should be 201

**And**  the response body should return the newly created script type object with name and description

**And** the object must also include a system-generated "id"

**AC3 - Successfully retrieve a specific deployment script type by ID**

**Given** a deployment script type exists in the database with an ID of "1234"

**When** I as an authenticated Provider with management permissions, send a "GET" request to "/scripts/types/1234"

**Then** the response status code should be 200

**And** the response body should contain the detailed object for "1234"

**AC4 - Successfully delete an existing deployment script type**

**Given** a deployment script type exists in the database with an ID of "1234"

**And** the deployment script type is active

**When** I send a "DELETE" request to "/scripts/types/1234"

**Then** the response status code should be 204

**And** the deployment script type with ID "1234" is disabled

**Acceptance Criteria – Negative Scenarios**

**AC5 - Fail to retrieve a deployment script type that does not exist**

**Given** no deployment script type exists in the database with an ID of "1234"

**When** I as an authenticated Provider with management permissions, send a "GET" request to "/scripts/types/1234"

**Then** the response status code should be 404

**And** the response body should contain a structured error message indicating the resource was not found

**AC6 - Unauthenticated Access calling a deployment script type endpoint**

**Given** a request for calling a deployment script type endpoint is sent by an unauthenticated user, without a valid authentication token

**When** the API receives the request

**Then** the system must return 401 HTTP Unauthorised/token is missing or invalid response

**AC7 - Unauthorized Access calling a deployment script type endpoint**

**Given** a request for calling a deployment script type endpoint is sent by an authenticated user without management permissions

**When** the API receives the request

**Then** the system must return 403 HTTP message.

Open API document:

\[https://code.europa.eu/simpl/simpl-open/development/infrastructure/infrastructure-be/-/blob/develop/openapi/infrastructure-provisioning-api.yaml\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24071 - A Consumer deploys the application](../README.md) (Epic)

