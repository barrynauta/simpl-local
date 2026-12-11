<!--
key: SIMPL-32398
type: Epic
summary: A Consumer makes a decision about a usage contract offer and informs the Provider
status: In Progress
priority: Low
epic_name: A Consumer makes a decision about a usage contract offer and informs the Provider
requirement_type: [Functional]
business_process: [7_Consumers_establish_a_Contract_with_a_Provider]
parents: [SIMPL-32396]
children: [SIMPL-32505]
created: 2026-09-02
updated: 2026-12-04
-->

# SIMPL-32398 - A Consumer makes a decision about a usage contract offer and informs the Provider

> **Trace:** [BP07 · SIMPL-10770](../../../README.md) (L0) › [SIMPL-16702](../../README.md) (L1) › [SIMPL-32396](../README.md) (L2) › SIMPL-32398 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **7_Consumers_establish_a_Contract_with_a_Provider**
>
> Epic Name: **A Consumer makes a decision about a usage contract offer and informs the Provider**

<!-- field: description -->
## Description

**Storycard**

| | |
| --- | --- |
| **As a** | Consumer |
| **I want** | to make a decision about a usage contract offer and inform the Provider about the decision |
| **so that** | I can proceed with or end the contract negotiation process in full transparency with the Provider |

**Acceptance criteria**

| | |
| --- | --- |
| **Given** | I am authenticated as Consumer |
| **and** | I have received a usage contract offer from a Provider |
| **When** | I decide to reject or accept the usage contract offer |
| **Then** | the Provider is informed of the decision |
| **and** | the decision is stored for the Consumer and Provider for traceability purposes |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32396 - A Consumer accepts or rejects a usage contract offer](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-32505 - A Consumer accepts a usage contract offer via UI](Story-SIMPL-32505/README.md) (Story)

