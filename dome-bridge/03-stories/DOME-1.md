# DOME-1: [API] Federation Manager lists the declared DOME environments
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to see which DOME environments this deployment can connect to,  
**so that** I can choose one when I enable DOME discovery.

Traces to: DOME-R01, DOME-R23, BP-DOME.01, AD-09, I1, listDomeEnvironments

### How

GET /domeBridge/v1/domeEnvironments. The environments come from the deployment values of the Bridge sub-chart; the API cannot add them. The answer is an object with items (step 2, A22).

Priority: P1

Independent test: with the environment sandbox declared in the deployment values, GET /domeBridge/v1/domeEnvironments answers 200 with sandbox and its base URL.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R01, AD-09, listDomeEnvironments  
**Given** I am authenticated with the Federation Manager role  
**And** the deployment declares the DOME environment sandbox  
**When** I send GET /domeBridge/v1/domeEnvironments  
**Then** I receive 200 OK  
**And** items contains sandbox with its base URL

**AC2 (main)**  
Traces to: DOME-R23, listDomeEnvironments  
**Given** I am authenticated without the Federation Manager role  
**When** I send GET /domeBridge/v1/domeEnvironments  
**Then** I receive 403 Forbidden with a problem body

**AC3 (corner)**  
Traces to: DOME-R23, listDomeEnvironments  
**Given** I send no bearer token  
**When** I send GET /domeBridge/v1/domeEnvironments  
**Then** I receive 401 Unauthorized

**AC4 (corner)**  
Traces to: AD-09, listDomeEnvironments  
**Given** I am authenticated with the Federation Manager role  
**And** the deployment declares no DOME environment  
**When** I send GET /domeBridge/v1/domeEnvironments  
**Then** I receive 200 OK with an empty items list
