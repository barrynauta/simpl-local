<!--
key: SIMPL-5150
type: Story
summary: "[API] Verify secure connection to Dataspace Governance Authority - authority is down"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-462]
created: 2024-09-23
updated: 2026-12-01
-->

# SIMPL-5150 - [API] Verify secure connection to Dataspace Governance Authority - authority is down

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1687](../../README.md) (L2) › [SIMPL-462](../README.md) (Epic) › SIMPL-5150 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an onboarded participant without any specific role, navigating on the "/echo" service during a downtime of the Dataspace Governance Authority, when I use the API used by the "/echo" service

**I want to**

get an error response on the temporary unavailability of the Dataspace Governance Authority

**So that**

I'm aware of the issue on the Dataspace Governance Authority

**Acceptance Criteria:**

1. **Given that the Dataspace Governance Authority is down, and the user is navigating on the "/echo" service, when the user sends a request to the API used by the "/echo" service, then the response status code is 503 Service Unavailable.**
2. **Given that the Dataspace Governance Authority is down, and the user is navigating on the "/echo" service, when the user sends a request to the API used by the "/echo" service, then the response body includes an error message indicating that the Dataspace Governance Authority is currently unavailable.**
3. **Given that the Dataspace Governance Authority is not responding after an applicative timeout of 2 minutes, and the user is navigating on the "/echo" service, when the user sends a request to the API used by the "/echo" service, then the response status code is 504 Gateway Timeout.**
4. **Given that the connection to the Dataspace Governance Authority is refused, and the user is navigating on the "/echo" service, when the user sends a request to the API used by the "/echo" service, then the response status code is 502 Bad Gateway.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-462 - Tier2 credential status page](../README.md) (Epic)

