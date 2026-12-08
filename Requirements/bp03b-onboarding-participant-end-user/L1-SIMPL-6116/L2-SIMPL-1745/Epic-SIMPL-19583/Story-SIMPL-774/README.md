<!--
key: SIMPL-774
type: Story
summary: API for assign Identity Attributes to Roles
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-19583]
created: 2024-06-06
updated: 2026-12-01
-->

# SIMPL-774 - API for assign Identity Attributes to Roles

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19583](../README.md) (Epic) › SIMPL-774 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant

**I want to**

via an API, assign to a local role (existing in Authentication provider) one or more Identity Attributes (Identity Attribute - SIMPL - Confluence (t-systems.net))

**So that**

 I can provide users with specific roles access to functionality/components requiring these identity attributes

**Acceptance Criteria:**

1. **Given that I am a dataspace participant user with the T1UAR_M role, when I send a request to assign one or more Identity Attributes to a role via the API, the API should successfully assign the Identity Attributes to the role.**
2. **Given that I am a dataspace participant user with the T1UAR_M role, when I send a request to assign an Identity Attribute to a role that already has the same Identity Attribute assigned via the API, the API should return a success response with status code 200 -an error with status code 400 (Bad Request) indicating that the Identity Attribute is already assigned to the role.-**{-}\*`*`{-}
3. **Given that I am a dataspace participant user with the T1UAR_M role, when I send a request to assign an Identity Attribute to a non-existent role via the API, the API should return an error with status code 400 (Bad Request) indicating that the role does not exist.**
4. **Given that I am a dataspace participant user with the T1UAR_M role, when I send a request to assign one or more Identity Attributes to a role via the API, and one of the Identity Attributes in the request payload is not assignable to roles, then the API should return an error with status code 400 (Bad Request) indicating that the Identity Attribute is not assignable to roles.**
5. **Given that I am a dataspace participant user without the T1UAR_M role, when I send a request to assign an Identity Attribute to a role via the API, the API should return an error with status code 401 (Unauthorized) indicating that I do not have the necessary permissions to perform the action.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles](../README.md) (Epic)

