<!--
key: SIMPL-19934
type: Story
summary: Provider signs the received contract previously signed by the Consumer
status: DevTeam PBI is ready for Implementation check
priority: Medium
impact_on: Technical
to_integrate: "Yes"
components: [Contract Management]
parents: [SIMPL-16207]
created: 2025-10-24
updated: 2026-12-01
-->

# SIMPL-19934 - Provider signs the received contract previously signed by the Consumer

> **Trace:** [BP07 · SIMPL-10770](../../../../README.md) (L0) › [SIMPL-16718](../../../README.md) (L1) › [SIMPL-16716](../../README.md) (L2) › [SIMPL-16207](../README.md) (Epic) › SIMPL-19934 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Technical** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Why**: The Provider must issue the final signed version of the usage contract so that both parties have a cryptographically verifiable, mutually binding agreement.

**What**:

**As a** Provider,

**I want to** digitally countersign the usage contract that was first signed by the Consumer,

**So that** the finalized contract is signed by both parties and can be returned to the Consumer as a legally valid agreement.

**Acceptance Criteria**:

**AC1 - Successful case - Contract signature**

- **Given** I am a Provider
- **And** I validated the usage contract signed by the Consumer, triggering the Provider Contract Manager to automatically start the signing process via the backend API
- **When** the Provider Contract Manager starts the signing process with the backend API
- **Then** the Provider Contract Manager involves the VC issuer and the the Digital signature service to produce the final contract signed by both parties
- **And** the system returns HTTP 200 (OK) with status "Finalized"
- **And** the system marks the contract negotiation state as "Finalized".

**AC2 - System error handling**

- **Given** I am a Provider
- **And** I validated the usage contract signed by the Consumer, triggering the Provider Contract Manager to automatically start the signing process via the backend API
- **When** the Provider Contract Manager starts the signing process with the backend API
- **And** a system error occurs at any step (e.g., VC Issuer Service error, Digital Signature Service error)
- **Then** the error is logged with technical details
- **And** the system returns HTTP status 500 (Internal Server Error) with an error reference

**Technical Info**:

- The Provider signature is performed automatically by backend services (VC Issuer + Digital Signature Service). Human UI interaction is not required.
- The Contract Manager completes the following steps to achieve the signing process:
  - the Contract Manager requests the VC Issuer Service to create an unsigned Signature VC
  - the Contract Manager invokes the Digital Signature Service to sign the Signature VC
  - the Digital Signature Service signs the VC and returns the signed Signature VC to the Contract Manager
  - the Contract Manager produces the final contract signed by both parties
- HTTP Status Codes:
  -\
    {noformat}\
    500: Internal Server Error - system errors{noformat}

**Useful documentation:**

Execution report for related Spikes: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16207 - Provider signs the usage contract offer](../README.md) (Epic)

