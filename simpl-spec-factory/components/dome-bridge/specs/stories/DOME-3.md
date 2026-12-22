# DOME-3: [API] Federation Manager views the DOME discovery configuration
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to see the current DOME discovery configuration and its version,  
**so that** I know what is configured before I change it.

Traces to: DOME-R02, DOME-R09, BP-DOME.02, I2, getDiscoveryConfiguration

### How

GET /domeBridge/v1/discoveryConfiguration. The version is in the ETag header. The quick-search attributes are read only and come from the deployment values (DOME-R09).

Priority: P1

Independent test: after enabling discovery once, GET /domeBridge/v1/discoveryConfiguration answers 200 with ETag "1".

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R02, DOME-R09, getDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** the discovery configuration for sandbox has version 3  
**And** the deployment sets no quick-search attributes  
**When** I send GET /domeBridge/v1/discoveryConfiguration  
**Then** I receive 200 OK with environment sandbox and version 3  
**And** the ETag header is "3"  
**And** quickSearchAttributes is name, description, category.name and productSpecification.name

**AC2 (main)**  
Traces to: DOME-R02, getDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** no discovery configuration exists  
**When** I send GET /domeBridge/v1/discoveryConfiguration  
**Then** I receive 404 Not Found

**AC3 (corner)**  
Traces to: DOME-R23, getDiscoveryConfiguration  
**Given** I send no bearer token  
**When** I send GET /domeBridge/v1/discoveryConfiguration  
**Then** I receive 401 Unauthorized

**AC4 (corner)**  
Traces to: DOME-R23, getDiscoveryConfiguration  
**Given** discovery is enabled with environment sandbox  
**And** I am authenticated without the Federation Manager role  
**When** I send GET /domeBridge/v1/discoveryConfiguration  
**Then** I receive 403 Forbidden with a problem body

**AC5 (corner)**  
Traces to: DOME-R09, getDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** discovery is enabled with environment sandbox  
**And** the deployment sets the quick-search attributes name and productSpecification.name  
**When** I send GET /domeBridge/v1/discoveryConfiguration  
**Then** I receive 200 OK  
**And** quickSearchAttributes is name and productSpecification.name and nothing else
