# DOME-5: [API] Federation Manager removes the DOME discovery configuration
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to stop DOME discovery for my data space,  
**so that** Consumers no longer search the DOME Marketplace.

Traces to: DOME-R02, DOME-R05, DOME-R23, BP-DOME.02, I2, I3, deleteDiscoveryConfiguration, searchDome

### How

DELETE /domeBridge/v1/discoveryConfiguration with If-Match set to the version read before.

Priority: P1

Independent test: with a configuration at version 5, DELETE with If-Match "5" answers 204 and GET then answers 404.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R02, deleteDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** the discovery configuration has version 5  
**When** I send DELETE /domeBridge/v1/discoveryConfiguration with If-Match "5"  
**Then** I receive 204 No Content  
**And** GET /domeBridge/v1/discoveryConfiguration answers 404 Not Found

**AC2 (main)**  
Traces to: DOME-R05, searchDome  
**Given** the discovery configuration was removed  
**And** the Query Mapper Adapter calls with its service account  
**When** it sends POST /domeBridge/v1/searches with text translation  
**Then** it receives 409 Conflict with problem type urn:problem-type:simpl:domeBridge:discoveryNotEnabled  
**And** no call reaches DOME

**AC3 (main)**  
Traces to: DOME-R02, deleteDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** the discovery configuration has version 5  
**When** I send DELETE /domeBridge/v1/discoveryConfiguration with If-Match "4"  
**Then** I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch  
**And** the configuration still exists

**AC4 (corner)**  
Traces to: DOME-R02, deleteDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** a discovery configuration exists  
**When** I send DELETE /domeBridge/v1/discoveryConfiguration without If-Match  
**Then** I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

**AC5 (corner)**  
Traces to: deleteDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** no discovery configuration exists  
**When** I send DELETE /domeBridge/v1/discoveryConfiguration with If-Match "1"  
**Then** I receive 404 Not Found

**AC6 (corner)**  
Traces to: DOME-R23, deleteDiscoveryConfiguration  
**Given** I am authenticated without the Federation Manager role  
**And** a discovery configuration exists  
**When** I send DELETE /domeBridge/v1/discoveryConfiguration with its current If-Match  
**Then** I receive 403 Forbidden  
**And** the configuration still exists

**AC7 (corner)**  
Traces to: DOME-R23, deleteDiscoveryConfiguration  
**Given** discovery is enabled with environment sandbox  
**And** I send no bearer token  
**When** I send DELETE /domeBridge/v1/discoveryConfiguration  
**Then** I receive 401 Unauthorized  
**And** the configuration still exists
