# DOME-12: [API] Federation Manager configures the publication connection with DOME
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to connect the data space to DOME with the credentials DOME gave us,  
**so that** the data space AI services can be published in DOME.

Traces to: DOME-R14, DOME-R15, DOME-R23, BP-DOME.08, AD-06, AD-08, AD-09, I5, I7, I10, putPublicationConnection

### How

PUT /domeBridge/v1/onboarding/publicationConnection with the name of the secret that holds the DOME machine credential (AD-08) and If-Match. When the environment of the onboarding declares a token endpoint, the Bridge checks the credentials with a token request; otherwise it connects without a check (O5). It loads the DOME publication schema (schema type DOME_PUBLICATION) into the Schema Manager. Allowed in states APPROVED and CONNECTED: in CONNECTED a new secret reference replaces the old one (DOME-R14).

### Notes

- *Step 1, Q1:* decided 21 Dec 2026 (D1): mapping in the Bridge with the DOME publication schema; the alternative is raised to DG Connect before KOPRIVNICA.
- *Step 1, Q4:* the credential lives in the secret store of the agent.

Priority: P2

Independent test: with an onboarding in state APPROVED and a DOME stub that accepts the credential, PUT /domeBridge/v1/onboarding/publicationConnection answers 200 with state CONNECTED.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R14, DOME-R15, putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**And** the secret dome-credentials holds a credential that DOME accepts  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match  
**Then** I receive 200 OK with state CONNECTED and a publicationSchemaVersion  
**And** the Schema Manager holds a schema of type DOME_PUBLICATION of that version

**AC2 (main)**  
Traces to: DOME-R14, putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**And** the environment of the onboarding declares a token endpoint  
**And** the secret dome-credentials holds a credential that DOME refuses  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match  
**Then** I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:credentialsRefused  
**And** the onboarding still has state APPROVED

**AC3 (main)**  
Traces to: DOME-R15, putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**And** the Schema Manager cannot provide the DOME publication schema  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match  
**Then** I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded  
**And** the onboarding still has state APPROVED

**AC4 (corner)**  
Traces to: putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC5 (corner)**  
Traces to: DOME-R14, Q4, AD-08, putPublicationConnection  
**Given** the secret dome-credentials holds the value s3cr3t-value  
**When** the publication connection is configured with credentialsSecretRef dome-credentials  
**Then** neither the answer, nor GET /domeBridge/v1/onboarding, nor the technical log contains s3cr3t-value

**AC6 (corner)**  
Traces to: DOME-R23, putPublicationConnection  
**Given** I am authenticated without the Federation Manager role  
**And** the onboarding has state APPROVED  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match  
**Then** I receive 403 Forbidden

**AC7 (main)**  
Traces to: DOME-R14, putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** the secret dome-credentials-2 holds a credential that DOME accepts  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials-2 and the current If-Match  
**Then** I receive 200 OK with state CONNECTED  
**And** a later publication request uses the credential of dome-credentials-2 and not the earlier one

**AC8 (corner)**  
Traces to: DOME-R23, putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**And** the secret dome-credentials holds a credential that DOME accepts  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match  
**Then** I receive 200 OK  
**And** the structured log holds one audit entry with my user, the time, the action putPublicationConnection and the result success

**AC9 (corner)**  
Traces to: DOME-R14, putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**And** no secret named missing-secret exists  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef missing-secret and the current If-Match  
**Then** I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:unknownSecretReference  
**And** the onboarding still has state APPROVED

**AC10 (corner)**  
Traces to: I10, putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**And** the environment of the onboarding declares a token endpoint  
**And** the DOME token endpoint does not answer  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match  
**Then** I receive 503 Service Unavailable with problem type urn:problem-type:simpl:domeBridge:domeUnavailable  
**And** the onboarding still has state APPROVED

**AC11 (corner)**  
Traces to: I10, DOME-R11, putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**And** the environment of the onboarding declares a token endpoint  
**And** the DOME token endpoint answers 500  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match  
**Then** I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:domeError  
**And** the onboarding still has state APPROVED

**AC12 (corner)**  
Traces to: I10, putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**And** the environment of the onboarding declares no token endpoint  
**And** the secret dome-credentials exists  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match  
**Then** I receive 200 OK with state CONNECTED  
**And** no token request reaches DOME

**AC13 (corner)**  
Traces to: putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the data space has no onboarding  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and If-Match "1"  
**Then** I receive 404 Not Found

**AC14 (corner)**  
Traces to: DOME-R14, putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED with the secret dome-credentials  
**And** the environment of the onboarding declares a token endpoint  
**And** the secret dome-credentials-2 holds a credential that DOME refuses  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials-2 and the current If-Match  
**Then** I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:credentialsRefused  
**And** a later publication request uses the credential of dome-credentials

**AC15 (corner)**  
Traces to: putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with an empty body and the current If-Match  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names credentialsSecretRef

**AC16 (corner)**  
Traces to: putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED and version 2  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and If-Match "1"  
**Then** I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch  
**And** the onboarding still has state APPROVED

**AC17 (corner)**  
Traces to: putPublicationConnection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**When** I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials without If-Match  
**Then** I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired  
**And** the onboarding still has state APPROVED
