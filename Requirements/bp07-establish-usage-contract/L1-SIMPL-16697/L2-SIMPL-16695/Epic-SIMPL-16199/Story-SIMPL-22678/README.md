<!--
key: SIMPL-22678
type: Story
summary: Provider prepares a human-readable usage contract offer using Contract Manager
status: Ready for DG Acceptance
priority: Medium
impact_on: Technical
to_integrate: "Yes"
parents: [SIMPL-16199]
created: 2025-12-30
updated: 2026-12-01
-->

# SIMPL-22678 - Provider prepares a human-readable usage contract offer using Contract Manager

> **Trace:** [BP07 · SIMPL-10770](../../../../README.md) (L0) › [SIMPL-16697](../../../README.md) (L1) › [SIMPL-16695](../../README.md) (L2) › [SIMPL-16199](../README.md) (Epic) › SIMPL-22678 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Technical** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Why:**

To allow the Consumer to review and understand the usage contract offer in a format that is accessible to humans, while maintaining cryptographic linkage with the machine-readable representation.

**What:**

**As** a Provider

**I want** to generate a human-readable contract representation

**so that** it can be delivered to the Consumer for review before any signing occurs.

**Acceptance Criteria:**

**AC1 - Successful generation**

- **Given** that the Provider has already created a valid machine-readable usage contract offer
- **When** the Provider's Contract Manager initiates human-readable contract generation as the next step in the offer creation flow
- **Then** the output is produced in HTML format
- **And** the content is complete, meaning it contains all sections and fields of the resource description and related policies and contract clauses
- **And** no additional information beyond the machine-readable offer content and standard template structure is introduced

**AC2 - Generation failure**

- **Given** that the Provider has already created a valid machine-readable usage contract offer
- **When** the Contract Manager fails to generate the human-readable contract due to an internal error
- **Then** the system returns HTTP status code 500 (Internal Server Error), depending on the error type
- **And** the error is logged with sufficient diagnostic information (e.g. timestamp, error type, error message, etc.)
- **And** the contract establishment process is prevented from proceeding
- **And** no human-readable contract offer is created
- **And** the Contract Manager sends an error message to the dedicated Provider Connector endpoint for further forwarding of the message to the Consumer

**Technical Info**:

- Generation is triggered automatically as an internal step within "Usage contract offer creation" process. Not exposed as a standalone API endpoint or UI action.
- Human-readable formats supported: HTML
- Generation is deterministic: the same offer always produces identical human-readable content.
- The human-readable contract is generated internally by the Contract Manager based on the schema of the resource description and following contract data: Consumer name, Provider name, expiration date.

**----**

**Original (to be replaced by above)**

**Why:**

To allow the Consumer to review and understand the usage contract offer in a format that is accessible to humans, while maintaining cryptographic linkage with the machine-readable representation.

**What:**

**As** a Provider

**I want** to generate a human-readable contract representation

**so that** it can be delivered to the Consumer for review before any signing occurs.

**Acceptance Criteria:**

**AC1 - Successful generation**

- **Given** that the Provider has already created a valid machine-readable usage contract offer
- **When** the Provider's Contract Manager initiates human-readable contract generation as the next step in the offer creation flow
- **Then** the output is produced in HTML format
- **And** the content is complete, meaning it contains all sections and fields included in the Technical Info
- **And** no additional information beyond the machine-readable offer content and standard template structure is introduced

**AC2 - Generation failure**

- **Given** that the Provider has already created a valid machine-readable usage contract offer
- **When** the Contract Manager fails to generate the human-readable contract due to an internal error
- **Then** the system returns HTTP status code 500 (Internal Server Error), depending on the error type
- **And** the error is logged with sufficient diagnostic information (e.g. timestamp, error type, error message, etc.)
- **And** the contract establishment process is prevented from proceeding
- **And** no human-readable contract offer is created
- **And** the Contract Manager sends an error message to the dedicated Provider Connector endpoint for further forwarding of the message to the Consumer

**Technical Info**:

- Generation is triggered automatically as an internal step within "Create Usage Contract Offer" process. Not exposed as a standalone API endpoint or UI action
- Human-readable formats supported: HTML
- Generation is deterministic: the same offer always produces identical human-readable content.
- The human-readable contract is generated internally by the Contract Manager (no external rendering service required at this stage).
- HTTP Status Codes:\
  {noformat}\
  500: Internal Server Error - system errors{noformat}
- Human-readable version structure based on the Resource Description\
  \[REDACTED\] \*\*

**Content sections (mandatory):**

| Section | Fields | Source in Resource Description |
| --- | --- | --- |
| Header | Contract Negotiation ID, Generation date | contractNegotiationId (from negotiation context), issuanceDate |
| Provider | Provider name, Provider contact | credentialSubject.simpl:providerInformation.simpl:providedBy,  credentialSubject.simpl:providerInformation.simpl:contact,  |
| Resource | Resource ID, Name, Description, Offering type | credentialSubject.@id,  credentialSubject.simpl:generalServiceProperties.simpl:name,  credentialSubject.simpl:generalServiceProperties.simpl:description,  credentialSubject.simpl:generalServiceProperties.simpl:offeringType,    |
| Usage Policy | Permissions with human-readable action and constraint descriptions | credentialSubject.simpl:servicePolicy.simpl:usage-policy (ODRL JSON parsed and translated) |
| Access Policy | Access requirements with human-readable constraint descriptions | credentialSubject.simpl:servicePolicy.simpl:access-policy (ODRL JSON parsed and translated) |
| Pricing | Price, Currency,  | credentialSubject.simpl:offeringPrice.simpl:price,  credentialSubject.simpl:offeringPrice.simpl:currency,  |

- Canonicalization rules (for deterministic hashing):

| Aspect | Rule |
| --- | --- |
| Encoding | UTF-8 without BOM |
| Line endings | Normalized to LF |
| Whitespace | Insignificant whitespace normalized |
| Attribute ordering | HTML attributes sorted alphabetically within each element |

**Security & Compliance**:

- Error messages must not reveal sensitive internal system information

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16199 - Provider creates the usage contract offer](../README.md) (Epic)

