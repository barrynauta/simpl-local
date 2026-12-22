# DOME-9: [API] Schema Manager keeps the DOME search schema as its own schema type
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** the DOME search schema kept apart from the schemas of my data space,  
**so that** DOME search fields never mix with the resource descriptions of the data space.

Traces to: DOME-R04, BP-DOME.01, I7, getSchemaByType, loadSchema

### How

Schema Manager contract (schema team): a schema type DOME_SEARCH next to the data space schema types. The Bridge loads it into the Schema Manager (loadSchema) when discovery is enabled (DOME-2). It reads it (getSchemaByType) on start and when it is not in memory, and checks the version every 5 minutes. The schema lists its fields with name and type (step 2, V20). Additions to the contract: openapi/schema-manager-delta-v1.yaml. Status codes are proposals until the schema team confirms the contract (S2).

### Notes

- *Step 3, S2:* the Schema Manager operations for schema types are to be confirmed by the schema team.
- *Step 2, V20:* the criterion for a field DOME cannot take is dropped until the schema team answers S2.

Priority: P1

Independent test: after DOME-2, the Schema Manager answers a request for schema type DOME_SEARCH with one schema and its version.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R04  
**Given** discovery was enabled for sandbox  
**When** the Bridge requests the schema of type DOME_SEARCH  
**Then** the Schema Manager answers 200 OK with one schema and its version

**AC2 (main)**  
Traces to: DOME-R04  
**Given** discovery was enabled for sandbox  
**When** a Federation Manager lists the data space schemas  
**Then** the list does not contain the DOME_SEARCH schema

**AC3 (corner)**  
Traces to: DOME-R04  
**Given** the DOME_SEARCH schema version 1.0 is loaded  
**When** version 1.0 is loaded again  
**Then** the Schema Manager answers 200 OK  
**And** it still holds one DOME_SEARCH schema of version 1.0

**AC4 (corner)**  
Traces to: DOME-R04, I7  
**Given** discovery is enabled  
**And** a Bridge replica has just started  
**When** a search reaches that replica  
**Then** the replica searches with the DOME search schema it read from the Schema Manager

**AC5 (corner)**  
Traces to: DOME-R04, I7, getSchemaByType, searchDome  
**Given** the Bridge holds the DOME_SEARCH schema version 1.0  
**And** version 1.1, which adds the field language, was loaded in the Schema Manager 5 minutes ago  
**When** the Query Mapper Adapter sends POST /domeBridge/v1/searches with a filter language equal to en  
**Then** the query the Bridge sends to DOME has a filter on language
