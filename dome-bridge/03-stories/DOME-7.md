# DOME-7: [API] Consumer search includes the DOME Marketplace as a search scope
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Consumer,  
**I want** to add the DOME Marketplace to the scopes of my search,  
**so that** I find DOME offerings together with the resources of my data space.

Traces to: DOME-R05, DOME-R06, DOME-R07, DOME-R08, DOME-R10, DOME-R27, BP-DOME.03, BP-DOME.04, BP-DOME.05, AD-04, I4

### How

Query Mapper Adapter contract (catalogue team, I4): its search scopes operation lists DOME only when discovery is enabled; search takes a scope parameter; the answer has the data space results and a DOME block with offerings, total and status OK or DEGRADED (AD-04). DOME offerings skip the Policy Filter (DOME-R08). The quality filter and the quality rating apply to data space results only (DOME-R27).

### Notes

- *Step 1, Q7:* two lists, not interleaved.
- *Step 3, C1:* the problem types of the Query Mapper Adapter are proposals until the catalogue team confirms them.

Priority: P1

Independent test: with discovery enabled and stubs for the catalogue and the Bridge, a search with scopes DATA_SPACE and DOME answers 200 with both lists.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R05, I4 (search scopes of the Query Mapper Adapter)  
**Given** discovery is enabled for the data space  
**And** I am an authenticated Consumer  
**When** I request the search scopes  
**Then** I receive 200 OK  
**And** the scopes contain DOME

**AC2 (main)**  
Traces to: DOME-R05, I4 (search scopes of the Query Mapper Adapter)  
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
**And** no call reaches the Bridge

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
**And** no call reaches the Bridge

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
