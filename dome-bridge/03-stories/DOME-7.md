# DOME-7: [API] Consumer search includes the DOME Marketplace as a search scope
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Consumer,  
**I want** to add the DOME Marketplace to the scopes of my search,  
**so that** I find DOME offerings together with the resources of my data space.

Traces to: DOME-R05, DOME-R06, DOME-R07, DOME-R08, DOME-R10, DOME-R27, BP-DOME.03, BP-DOME.04, BP-DOME.05, AD-04, I4, getSearchScopes, quickSearch, advancedSearch

### How

Query Mapper Adapter contract (catalogue team, I4): its search scopes operation lists DOME only when the Bridge says discovery is enabled (read from the Bridge, kept at most 60 seconds; not offered while the Bridge is down); search takes a scope parameter; the answer has the data space results and a DOME block with offerings, total, unsupportedCriteria page and size, and status OK, DEGRADED (DOME failed, or the Bridge says discovery is not enabled) or ERROR (AD-04). The optional parameters domePage and domeSize page the DOME list and are passed to searchDome (step 2, V24). On 409 discoveryNotEnabled the adapter returns the data space results with status DEGRADED and drops the scope status it keeps (V25). In advanced search only equality criteria become filters; a criterion with another operator is dropped and named in unsupportedCriteria (V26). The adapter waits at most 11 seconds for the Bridge; on a timeout or a Bridge fault the status is ERROR. Additions to the contract: openapi/query-mapper-adapter-delta-v1.yaml. DOME offerings skip the Policy Filter (DOME-R08). The quality filter and the quality rating apply to data space results only (DOME-R27).

### Notes

- *Step 1, Q7:* two lists, not interleaved.
- *Step 3, C1:* the problem types of the Query Mapper Adapter are proposals until the catalogue team confirms them.

Priority: P1

Independent test: with discovery enabled and stubs for the catalogue and the Bridge, a search with scopes DATA_SPACE and DOME answers 200 with both lists.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R05, I4, getSearchScopes  
**Given** discovery is enabled for the data space  
**And** I am an authenticated Consumer  
**When** I request the search scopes  
**Then** I receive 200 OK  
**And** the scopes contain DOME

**AC2 (main)**  
Traces to: DOME-R05, I4, getSearchScopes  
**Given** no discovery configuration exists  
**And** I am an authenticated Consumer  
**When** I request the search scopes  
**Then** I receive 200 OK  
**And** the scopes do not contain DOME

**AC3 (main)**  
Traces to: DOME-R06, DOME-R07, AD-04  
**Given** discovery is enabled  
**And** the data space catalogue holds the resource Weather data  
**And** DOME holds the offering Translation AI  
**When** I search with scopes DATA_SPACE and DOME  
**Then** I receive 200 OK with Weather data in the data space results  
**And** Translation AI in the DOME offerings with origin DOME  
**And** the DOME status is OK

**AC4 (main)**  
Traces to: DOME-R05  
**Given** discovery is enabled  
**When** I search with scope DATA_SPACE only  
**Then** I receive 200 OK with the data space results  
**And** no search call reaches the Bridge

**AC5 (main)**  
Traces to: DOME-R10, AD-04  
**Given** discovery is enabled  
**And** the Bridge answers 503  
**When** I search with scopes DATA_SPACE and DOME  
**Then** I receive 200 OK with the data space results  
**And** an empty DOME offerings list with DOME status DEGRADED

**AC6 (corner)**  
Traces to: DOME-R05  
**Given** I am an authenticated Consumer  
**When** I search with scope FOO  
**Then** I receive 400 Bad Request with problem type urn:problem-type:simpl:catalogue:unknownScope

**AC7 (corner)**  
Traces to: DOME-R05  
**Given** no discovery configuration exists  
**When** I search with scopes DATA_SPACE and DOME  
**Then** I receive 400 Bad Request with problem type urn:problem-type:simpl:catalogue:scopeNotAvailable  
**And** no search call reaches the Bridge

**AC8 (corner)**  
Traces to: DOME-R08  
**Given** a data space policy hides resources of the provider Acme from me  
**And** DOME holds the offering Acme Vision from the provider Acme  
**When** I search with scopes DATA_SPACE and DOME  
**Then** Acme Vision is in the DOME offerings

**AC9 (corner)**  
Traces to: DOME-R27  
**Given** discovery is enabled  
**And** the data space catalogue holds the resource Weather data with quality rating 2 and the resource Soil data with quality rating 5  
**And** DOME holds the offering Translation AI  
**When** I search with scopes DATA_SPACE and DOME and the quality filter minimum rating 4  
**Then** the data space results contain Soil data  
**And** the data space results do not contain Weather data  
**And** the DOME offerings contain Translation AI

**AC10 (corner)**  
Traces to: DOME-R05, getSearchScopes  
**Given** discovery was enabled  
**And** the Bridge cannot be reached  
**And** no scope status is kept  
**When** I request the search scopes  
**Then** I receive 200 OK  
**And** the scopes do not contain DOME

**AC11 (corner)**  
Traces to: DOME-R05, getSearchScopes  
**Given** the adapter read that discovery is enabled  
**And** discovery was removed 61 seconds ago  
**When** I request the search scopes  
**Then** I receive 200 OK  
**And** the scopes do not contain DOME

**AC12 (corner)**  
Traces to: DOME-R10, DOME-R11, DOME-R25, quickSearch  
**Given** discovery is enabled  
**And** the Bridge does not answer within 11 seconds  
**When** I search with scopes DATA_SPACE and DOME  
**Then** I receive 200 OK with the data space results within 12 seconds  
**And** an empty DOME offerings list with DOME status ERROR

**AC13 (corner)**  
Traces to: DOME-R11, quickSearch  
**Given** discovery is enabled  
**And** the Bridge answers 500 with a body that contains the text internal-detail  
**When** I search with scopes DATA_SPACE and DOME  
**Then** I receive 200 OK with the data space results  
**And** an empty DOME offerings list with DOME status ERROR  
**And** the answer does not contain internal-detail

**AC14 (main)**  
Traces to: DOME-R27, advancedSearch  
**Given** discovery is enabled  
**And** the Bridge answers with unsupportedCriteria colour  
**When** I use advanced search with a criterion on colour and scopes DATA_SPACE and DOME  
**Then** I receive 200 OK  
**And** the DOME block names colour in unsupportedCriteria

**AC15 (corner)**  
Traces to: DOME-R10, DOME-R11, AD-04, quickSearch  
**Given** discovery is enabled  
**And** the Bridge answers 502 with problem type urn:problem-type:simpl:domeBridge:domeError  
**When** I search with scopes DATA_SPACE and DOME  
**Then** I receive 200 OK with the data space results  
**And** an empty DOME offerings list with DOME status DEGRADED

**AC16 (corner)**  
Traces to: DOME-R05, DOME-R10, quickSearch, getSearchScopes  
**Given** the adapter read that discovery is enabled  
**And** discovery was removed 10 seconds ago  
**And** the Bridge answers the search with 409 and problem type urn:problem-type:simpl:domeBridge:discoveryNotEnabled  
**When** I search with scopes DATA_SPACE and DOME  
**Then** I receive 200 OK with the data space results  
**And** an empty DOME offerings list with DOME status DEGRADED  
**And** a following request for the search scopes does not list DOME

**AC17 (main)**  
Traces to: DOME-R06, AD-04, quickSearch  
**Given** discovery is enabled  
**When** I search for translation with scopes DATA_SPACE and DOME  
**Then** the Bridge receives a search with text translation

**AC18 (main)**  
Traces to: DOME-R27, advancedSearch  
**Given** discovery is enabled  
**When** I use advanced search with the criterion category equals AI with scopes DATA_SPACE and DOME  
**Then** the Bridge receives a search with the filter category AI

**AC19 (corner)**  
Traces to: DOME-R27, advancedSearch  
**Given** discovery is enabled  
**When** I use advanced search with a criterion on category with an operator other than equality with scopes DATA_SPACE and DOME  
**Then** the Bridge receives a search without a filter on category  
**And** the DOME block names category in unsupportedCriteria

**AC20 (corner)**  
Traces to: DOME-R07, AD-04, quickSearch  
**Given** discovery is enabled  
**And** the Bridge holds 25 matching offerings  
**When** I search with scopes DATA_SPACE and DOME, domePage 1 and domeSize 20  
**Then** the Bridge receives a search with page 1 and size 20  
**And** the DOME block holds 5 offerings with page 1, size 20 and total 25
