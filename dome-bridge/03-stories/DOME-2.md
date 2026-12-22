# DOME-2: [API] Federation Manager enables DOME discovery for the data space
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to enable the DOME Marketplace as a search scope of my data space,  
**so that** Consumers can find DOME offerings with the normal Simpl-Open search.

Traces to: DOME-R01, DOME-R03, DOME-R04, DOME-R23, BP-DOME.01, AD-03, AD-09, I2, I7, putDiscoveryConfiguration

### How

PUT /domeBridge/v1/discoveryConfiguration without If-Match while no configuration exists. The Bridge loads the DOME search schema into the Schema Manager before it stores the configuration. One configuration per data space (AD-03).

### Notes

- *Step 1, Q8:* when the DOME search schema cannot be loaded, discovery is not enabled.
- *Step 1, Q9:* one active configuration per data space.

Priority: P1

Independent test: with sandbox declared and no configuration stored, PUT /domeBridge/v1/discoveryConfiguration with environment sandbox answers 201 and GET then answers 200 with environment sandbox.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R01, DOME-R04, putDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** no discovery configuration exists  
**And** the deployment declares the DOME environment sandbox  
**When** I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox  
**Then** I receive 201 Created with environment sandbox and version 1  
**And** the ETag header is "1"  
**And** the Schema Manager holds a schema of type DOME_SEARCH whose version equals searchSchemaVersion

**AC2 (main)**  
Traces to: DOME-R03, putDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** the data space has no onboarding into DOME and no DOME credentials  
**When** I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox  
**Then** I receive 201 Created with environment sandbox

**AC3 (main)**  
Traces to: DOME-R01, AD-09, putDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** no DOME environment named unknown-env is declared  
**When** I send PUT /domeBridge/v1/discoveryConfiguration with environment unknown-env  
**Then** I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:unknownEnvironment  
**And** no configuration is stored

**AC4 (main)**  
Traces to: DOME-R04, Q8, putDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** the Schema Manager cannot provide the DOME search schema  
**When** I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox  
**Then** I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded  
**And** no configuration is stored

**AC5 (corner)**  
Traces to: DOME-R23, putDiscoveryConfiguration  
**Given** I am authenticated without the Federation Manager role  
**When** I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox  
**Then** I receive 403 Forbidden  
**And** no configuration is stored

**AC6 (corner)**  
Traces to: putDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**When** I send PUT /domeBridge/v1/discoveryConfiguration with an empty body  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names environment

**AC7 (corner)**  
Traces to: DOME-R23, putDiscoveryConfiguration  
**Given** I send no bearer token  
**When** I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox  
**Then** I receive 401 Unauthorized  
**And** no configuration is stored

**AC8 (corner)**  
Traces to: DOME-R23, putDiscoveryConfiguration  
**Given** I am authenticated with the Federation Manager role  
**And** no discovery configuration exists  
**And** the deployment declares the DOME environment sandbox  
**When** I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox  
**Then** I receive 201 Created  
**And** the structured log holds one audit entry with my user, the time, the action putDiscoveryConfiguration and the result success

**AC9 (corner)**  
Traces to: DOME-R23, putDiscoveryConfiguration, deleteDiscoveryConfiguration, requestOnboarding, prepareOnboardingCorrection, withdrawOnboardingRequest, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, deactivateOnboarding, publishOffering, alignOffering, withdrawOffering  
**Given** the changing operations are putDiscoveryConfiguration, deleteDiscoveryConfiguration, requestOnboarding, prepareOnboardingCorrection, withdrawOnboardingRequest, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, deactivateOnboarding, publishOffering, alignOffering and withdrawOffering  
**And** each caller has the role the operation needs  
**When** each operation is called with a request that succeeds  
**Then** the structured log holds for each synchronous call one audit entry with the user or service account, the time, the operation as action and the result success  
**And** for each asynchronous call (deactivateOnboarding, publishOffering, alignOffering, withdrawOffering) one entry with the result accepted at the request and a second entry with the result success when the work ends

**AC10 (corner)**  
Traces to: DOME-R23, putDiscoveryConfiguration, deleteDiscoveryConfiguration, requestOnboarding, prepareOnboardingCorrection, withdrawOnboardingRequest, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, deactivateOnboarding, publishOffering, alignOffering, withdrawOffering  
**Given** the changing operations are those of the previous criterion  
**And** each caller has the role the operation needs  
**When** each operation is called with a request that fails  
**Then** the structured log holds for each synchronous call one audit entry with the user or service account, the time, the operation as action and the result failure  
**And** for each asynchronous call whose work fails one entry with the result accepted at the request and a second entry with the result failure when the work ends

**AC11 (corner)**  
Traces to: A22, putDiscoveryConfiguration, searchDome, requestOnboarding, prepareOnboardingCorrection, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, publishOffering, alignOffering  
**Given** the operations with a request body are putDiscoveryConfiguration, searchDome, requestOnboarding, prepareOnboardingCorrection, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, publishOffering and alignOffering  
**And** each caller has the role the operation needs  
**When** each operation is called with a request body larger than 1 MB  
**Then** each answers 413 with problem type urn:problem-type:simpl:domeBridge:payloadTooLarge

**AC12 (corner)**  
Traces to: A22, putDiscoveryConfiguration, searchDome, requestOnboarding, prepareOnboardingCorrection, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, publishOffering, alignOffering  
**Given** the operations with a request body are putDiscoveryConfiguration, searchDome, requestOnboarding, prepareOnboardingCorrection, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, publishOffering and alignOffering  
**And** each caller has the role the operation needs  
**When** each operation is called with a request body of media type text/plain  
**Then** each answers 415 with problem type urn:problem-type:simpl:domeBridge:unsupportedMediaType

**AC13 (corner)**  
Traces to: A22, listDomeEnvironments, getDiscoveryConfiguration, putDiscoveryConfiguration, deleteDiscoveryConfiguration, searchDome, getSearchScopeStatus, getOnboarding, requestOnboarding, prepareOnboardingCorrection, withdrawOnboardingRequest, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, deactivateOnboarding, publishOffering, getOffering, alignOffering, withdrawOffering  
**Given** the operations of the Bridge are listDomeEnvironments, getDiscoveryConfiguration, putDiscoveryConfiguration, deleteDiscoveryConfiguration, searchDome, getSearchScopeStatus, getOnboarding, requestOnboarding, prepareOnboardingCorrection, withdrawOnboardingRequest, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, deactivateOnboarding, publishOffering, getOffering, alignOffering and withdrawOffering  
**And** each caller has the role the operation needs  
**When** each operation is called with an Accept header of image/png  
**Then** each answers 406 with problem type urn:problem-type:simpl:domeBridge:notAcceptable
