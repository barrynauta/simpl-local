<!--
key: SIMPL-22679
type: Story
summary: Provider calculates a hash of the human-readable usage contract using Contract Manager
status: Ready for DG Acceptance
priority: Medium
impact_on: Technical
to_integrate: "Yes"
parents: [SIMPL-16199]
created: 2025-12-30
updated: 2026-12-01
-->

# SIMPL-22679 - Provider calculates a hash of the human-readable usage contract using Contract Manager

> **Trace:** [BP07 · SIMPL-10770](../../../../README.md) (L0) › [SIMPL-16697](../../../README.md) (L1) › [SIMPL-16695](../../README.md) (L2) › [SIMPL-16199](../README.md) (Epic) › SIMPL-22679 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Technical** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Why:**

To cryptographically link the human-readable usage contract offer with its machine-readable representation, so that both forms can be proven to describe the same contract content throughout the negotiation and signing process.

**What:**

**As** a Provider

**I want** the Contract Manager to calculate a cryptographic hash of the human-readable contract

**so** that the exact version reviewed by the Consumer can be verified later.

**Acceptance Criteria:**

**AC1 - Successful hash calculation**

- **Given** that a human-readable usage contract offer has been successfully generated
- **When** the Contract Manager initiates the hash calculation process for the human-readable contract content as the next step in the offer creation flow
- **Then** the system computes a cryptographic hash over the canonical form of the human-readable contract
- **And** the calculated hash is persisted in the DB and linked to the corresponding contractNegotiationId.
- **And** the hash is embedded in the humanReadable.renderHash field of the Usage Contract Offer

**AC2 - Hash verification access**

- **Given** that a human-readable usage contract offer has been successfully generated
- **When** an authorized party (Provider or Consumer) needs to verify the hash
- **Then** the hash is made available to the Consumer for verification by placing it in the humanReadable.renderHash field of the Usage Contract Offer

**AC3 - Calculation failure**

- **Given** that a human-readable usage contract offer has been successfully generated
- **When** the Contract Manager attempts to calculate the hash
- **And** the system-level error occurs
- **Then** \*\* the error is logged with sufficient technical detail (e.g. timestamp, error type, error message, etc.)
- **And** the contract negotiation process does not proceed to the delivery step
- **And** the Contract Manager sends an error message to the dedicated Provider Connector endpoint for further forwarding of the message to the Consumer

**Technical Info**:

- The hash calculation is triggered automatically after successful generation of human-readable contract content as an internal step within the Contract Manager service. It is not exposed as a standalone API endpoint or UI action.
- Hash algorithm: SHA-256
- Input for hashing: human-readable contract content.
- Hash purpose: cryptographic linkage between human-readable and machine-readable contract

**Security & Compliance**:

- Error messages must not reveal sensitive internal system information

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16199 - Provider creates the usage contract offer](../README.md) (Epic)

