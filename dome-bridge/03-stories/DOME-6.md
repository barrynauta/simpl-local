# DOME-6: [API] Query Mapper Adapter searches the DOME Marketplace through the Bridge
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Query Mapper Adapter,  
**I want** to send a Consumer search to the DOME Marketplace and get the matching offerings back,  
**so that** DOME offerings can be returned with the data space results.

Traces to: DOME-R06, DOME-R08, DOME-R09, DOME-R10, DOME-R11, DOME-R22, DOME-R25, BP-DOME.04, AD-02, AD-05, I3, I8, searchDome

### How

POST /v1/searches with the Query Mapper Adapter service account. The Bridge queries TMF620 productOffering with the quick-search attributes and the filters of the DOME search schema. DOME limits from Q6: 5 seconds per call, 1 retry, circuit open for 30 seconds after 5 failures in a row.

### Notes

- *Step 1, Q6:* time limits are proposals until the architect approves them.
- *Step 1, Q12:* the properties shown are those of the DOME search schema.

Priority: P1

Independent test: with discovery enabled and a DOME stub holding the offering Translation AI, POST /v1/searches with text translation answers 200 with that offering and origin DOME.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R06, DOME-R07, searchDome  
**Given** discovery is enabled for sandbox  
**And** DOME holds the offering Translation AI  
**And** I call with the Query Mapper Adapter service account  
**When** I send POST /v1/searches with text translation  
**Then** I receive 200 OK  
**And** the offerings contain Translation AI with origin DOME and an href to the offering in DOME

**AC2 (main)**  
Traces to: DOME-R09, searchDome  
**Given** discovery is enabled with the default quick-search attributes  
**When** the Query Mapper Adapter sends POST /v1/searches with text translation  
**Then** the query the Bridge sends to DOME matches translation on name, description, category name and product specification name

**AC3 (main)**  
Traces to: DOME-R08, searchDome  
**Given** a search for translation returned the offering Translation AI  
**And** DOME has since removed Translation AI  
**When** the Query Mapper Adapter sends the same search again  
**Then** the answer does not contain Translation AI

**AC4 (main)**  
Traces to: DOME-R10, DOME-R25, AD-05, searchDome  
**Given** discovery is enabled  
**And** DOME does not answer within 5 seconds  
**When** the Query Mapper Adapter sends POST /v1/searches with text translation  
**Then** it receives 503 Service Unavailable with problem type urn:problem-type:dome-bridge:domeUnavailable within 12 seconds

**AC5 (main)**  
Traces to: DOME-R11, searchDome  
**Given** discovery is enabled  
**And** DOME answers 500 with a body that contains the text internal-detail  
**When** the Query Mapper Adapter sends POST /v1/searches with text translation  
**Then** it receives 502 Bad Gateway with problem type urn:problem-type:dome-bridge:domeError  
**And** the answer does not contain internal-detail  
**And** the technical log holds the DOME status with the correlation id of the request

**AC6 (corner)**  
Traces to: DOME-R25, AD-05, searchDome  
**Given** discovery is enabled  
**And** the last 5 calls to DOME failed  
**When** the Query Mapper Adapter sends POST /v1/searches with text translation  
**Then** it receives 503 Service Unavailable with problem type urn:problem-type:dome-bridge:domeUnavailable  
**And** no call reaches DOME

**AC7 (corner)**  
Traces to: DOME-R05, searchDome  
**Given** no discovery configuration exists  
**When** the Query Mapper Adapter sends POST /v1/searches with text translation  
**Then** it receives 409 Conflict with problem type urn:problem-type:dome-bridge:discoveryNotEnabled  
**And** no call reaches DOME

**AC8 (corner)**  
Traces to: DOME-R22, searchDome  
**Given** discovery is enabled  
**And** I call with a user token of a Federation Manager  
**When** I send POST /v1/searches with text translation  
**Then** I receive 403 Forbidden

**AC9 (corner)**  
Traces to: searchDome  
**Given** discovery is enabled  
**When** the Query Mapper Adapter sends POST /v1/searches with size 101  
**Then** it receives 400 Bad Request with a problem body whose invalidParams names size

**AC10 (corner)**  
Traces to: DOME-R04, searchDome  
**Given** discovery is enabled  
**And** the DOME search schema has no field colour  
**When** the Query Mapper Adapter sends POST /v1/searches with a filter on colour  
**Then** it receives 400 Bad Request with a problem body whose invalidParams names colour  
**And** no call reaches DOME

**AC11 (corner)**  
Traces to: DOME-R22, searchDome  
**Given** discovery is enabled  
**And** I send no bearer token  
**When** I send POST /v1/searches with text translation  
**Then** I receive 401 Unauthorized  
**And** no request reaches DOME
