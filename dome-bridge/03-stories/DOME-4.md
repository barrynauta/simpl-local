# DOME-4: [API] Federation Manager changes the DOME environment of the discovery configuration
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to point DOME discovery to another declared DOME environment,  
**so that** the data space searches the DOME environment it needs.

Traces to: DOME-R02, DOME-R23, BP-DOME.02, AD-03, I2, putDiscoveryConfiguration

### How

PUT /domeBridge/v1/discoveryConfiguration with If-Match set to the version read before (ETag). A stale version gives 412, a missing If-Match gives 428.

### Notes

- *Step 2, A2:* If-Match with the version as ETag; to confirm against the sprint 6 contract.

Priority: P1

Independent test: with a configuration at version 2, PUT with environment production and If-Match "2" answers 200 with version 3.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R02, putDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** the discovery configuration for sandbox has version 2  
**And** the deployment declares the DOME environment production  
**When** I send PUT /domeBridge/v1/discoveryConfiguration with environment production and If-Match "2"  
**Then** I receive 200 OK with environment production and version 3  
**And** the ETag header is "3"  
**And** a later search goes to the base URL declared for production

**AC2 (main)**  
Traces to: DOME-R02, putDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** the discovery configuration has version 2  
**When** I send PUT /domeBridge/v1/discoveryConfiguration with environment production and If-Match "1"  
**Then** I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch  
**And** the configuration still has version 2 and its former environment

**AC3 (corner)**  
Traces to: DOME-R02, A2, putDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** a discovery configuration exists  
**When** I send PUT /domeBridge/v1/discoveryConfiguration without If-Match  
**Then** I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

**AC4 (corner)**  
Traces to: DOME-R02, putDiscoveryConfiguration  
**Given** two Federation Managers both read the configuration at version 2  
**When** both send PUT /domeBridge/v1/discoveryConfiguration with If-Match "2" at the same moment  
**Then** exactly one receives 200 OK and the other receives 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch
