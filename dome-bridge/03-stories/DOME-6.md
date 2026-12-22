# DOME-6: [API] Query Mapper Adapter searches the DOME Marketplace through the Bridge
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Query Mapper Adapter,  
**I want** to send a Consumer search to the DOME Marketplace and get the matching offerings back,  
**so that** DOME offerings can be returned with the data space results.

Traces to: DOME-R04, DOME-R05, DOME-R06, DOME-R07, DOME-R08, DOME-R09, DOME-R10, DOME-R11, DOME-R22, DOME-R25, DOME-R27, BP-DOME.03, BP-DOME.04, AD-02, AD-05, I3, I8, searchDome, getSearchScopeStatus

### How

POST /domeBridge/v1/searches with the Query Mapper Adapter service account. The Bridge queries TMF620 productOffering with the quick-search attributes and the filters of the DOME search schema (advanced search, DOME-R27). A criterion that is not a field of the DOME search schema is dropped and named in unsupportedCriteria; a 400 is for malformed requests only. GET /domeBridge/v1/searchScope tells the Query Mapper Adapter whether discovery is enabled. DOME limits from Q6: 5 seconds per call, 1 retry, circuit open for 30 seconds after 5 failures in a row.

### Notes

- *Step 1, Q6:* time limits are proposals until the architect approves them.
- *Step 1, Q12 and V4:* the properties shown are those of the DOME search schema, plus the origin, the link, the offering information and the provider contact points that DOME provides.

Priority: P1

Independent test: with discovery enabled and a DOME stub holding the offering Translation AI, POST /domeBridge/v1/searches with text translation answers 200 with that offering and origin DOME.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R06, DOME-R07, searchDome  
**Given** discovery is enabled for sandbox  
**And** DOME holds the offering Translation AI with the provider contact point support@translation-ai.example  
**And** I call with the Query Mapper Adapter service account  
**When** I send POST /domeBridge/v1/searches with text translation  
**Then** I receive 200 OK  
**And** the offerings contain Translation AI with origin DOME, its description and an href to the offering in DOME  
**And** that offering carries the provider contact point support@translation-ai.example

**AC2 (main)**  
Traces to: DOME-R09, searchDome  
**Given** discovery is enabled with the default quick-search attributes  
**When** the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation  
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
**When** the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation  
**Then** it receives 503 Service Unavailable with problem type urn:problem-type:simpl:domeBridge:domeUnavailable within 12 seconds

**AC5 (main)**  
Traces to: DOME-R11, searchDome  
**Given** discovery is enabled  
**And** DOME answers 500 with a body that contains the text internal-detail  
**When** the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation  
**Then** it receives 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:domeError  
**And** the answer does not contain internal-detail  
**And** the technical log holds the DOME status with the correlation id of the request

**AC6 (corner)**  
Traces to: DOME-R25, AD-05, searchDome  
**Given** discovery is enabled  
**And** the last 5 calls to DOME failed  
**When** the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation  
**Then** it receives 503 Service Unavailable with problem type urn:problem-type:simpl:domeBridge:domeUnavailable  
**And** no call reaches DOME

**AC7 (corner)**  
Traces to: DOME-R05, searchDome  
**Given** no discovery configuration exists  
**When** the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation  
**Then** it receives 409 Conflict with problem type urn:problem-type:simpl:domeBridge:discoveryNotEnabled  
**And** no call reaches DOME

**AC8 (corner)**  
Traces to: DOME-R22, searchDome  
**Given** discovery is enabled  
**And** I call with a user token of a Federation Manager  
**When** I send POST /domeBridge/v1/searches with text translation  
**Then** I receive 403 Forbidden

**AC9 (corner)**  
Traces to: searchDome  
**Given** discovery is enabled  
**When** the Query Mapper Adapter sends POST /domeBridge/v1/searches with size 101  
**Then** it receives 400 Bad Request with a problem body whose invalidParams names size

**AC10 (corner)**  
Traces to: DOME-R04, DOME-R27, searchDome  
**Given** discovery is enabled  
**And** the DOME search schema has no field colour  
**And** DOME holds the offering Translation AI  
**When** the Query Mapper Adapter sends POST /domeBridge/v1/searches with text translation and a filter on colour  
**Then** it receives 200 OK with Translation AI  
**And** unsupportedCriteria names colour  
**And** the query the Bridge sends to DOME has no filter on colour

**AC11 (corner)**  
Traces to: DOME-R22, searchDome  
**Given** discovery is enabled  
**And** I send no bearer token  
**When** I send POST /domeBridge/v1/searches with text translation  
**Then** I receive 401 Unauthorized  
**And** no request reaches DOME

**AC12 (main)**  
Traces to: DOME-R27, searchDome  
**Given** discovery is enabled  
**And** the DOME search schema has the field category  
**And** DOME holds the offering Translation AI in category AI and the offering Weather Feed in category Data  
**When** the Query Mapper Adapter sends POST /domeBridge/v1/searches with a filter category equal to AI  
**Then** I receive 200 OK  
**And** the offerings contain Translation AI  
**And** the offerings do not contain Weather Feed

**AC13 (main)**  
Traces to: DOME-R05, getSearchScopeStatus  
**Given** discovery is enabled  
**And** I call with the Query Mapper Adapter service account  
**When** I send GET /domeBridge/v1/searchScope  
**Then** I receive 200 OK with discoveryEnabled true

**AC14 (main)**  
Traces to: DOME-R05, getSearchScopeStatus  
**Given** no discovery configuration exists  
**And** I call with the Query Mapper Adapter service account  
**When** I send GET /domeBridge/v1/searchScope  
**Then** I receive 200 OK with discoveryEnabled false

**AC15 (corner)**  
Traces to: DOME-R22, getSearchScopeStatus  
**Given** I call with a user token of a Federation Manager  
**When** I send GET /domeBridge/v1/searchScope  
**Then** I receive 403 Forbidden
