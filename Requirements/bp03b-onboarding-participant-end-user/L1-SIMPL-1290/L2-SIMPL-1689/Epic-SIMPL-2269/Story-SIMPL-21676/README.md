<!--
key: SIMPL-21676
type: Story
summary: "[API] [IMPROVEMENT] Default role is used in RBAC policies in the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2269]
created: 2025-12-02
updated: 2026-12-01
-->

# SIMPL-21676 - [API] [IMPROVEMENT] Default role is used in RBAC policies in the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-2269](../README.md) (Epic) › SIMPL-21676 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is part of a set of user stories related to an enhancement to the Users and Roles module which involves the default assignment of a generic SIMPL_USER role to any local end user of the Participant Agent.*

*This role is crucial for improving RBAC policies, enabling Simpl-Open to distinguish between local and federated end users. A local end user will always possess at least the default SIMPL_USER role, while a federated end user will not.*

*This distinction, enforced via RBAC policies, allows the system to restrict specific resources (APIs or UI pages) only to local end users. Federated end users will be denied access until they are formally onboarded and assigned at least the SIMPL_USER role.*

*Reference for terms Federated End User and Local End User: \[REDACTED\]*

*This User Story focuses on updating the Tier 1 Gateway configuration to designate the SIMPL_USER role as the minimum required role (or base role) for accessing unrestricted endpoints. Specifically, endpoints that currently lack explicit RBAC policies will now require the SIMPL_USER role as a base role of protection.*

*List of endpoints without RBAC*

*Authentication Provider API:*

*- /tier1/v2/echo - SIMPL-17650*

*- /tier1/v2/ping - SIMPL-17648*

*API Definition task: SIMPL-16820*

---

**As a**

Participant

**I want to**

ensure that API /tier1/v2/echo and /tier1/v2/ping require the default role SIMPL_USER

**So that**

I can protect these APIs appropriately

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user without the SIMPL_USER role\
    **WHEN** I send a GET /tier1/v2/echo API request \
    **THEN** I receive a 403 Forbidden response
2. **GIVEN** I am an authenticated user without the SIMPL_USER role\
    **WHEN** I send a GET /tier1/v2/ping API request \
    **THEN** I receive a 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2269 - Dataspace Participant - assigning roles to end users](../README.md) (Epic)

