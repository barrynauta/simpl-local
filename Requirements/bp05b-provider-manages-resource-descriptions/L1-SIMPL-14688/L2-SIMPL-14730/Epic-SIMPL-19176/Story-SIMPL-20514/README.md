<!--
key: SIMPL-20514
type: Story
summary: API for Schema Managament Webhook Notification and Trigger Schema Update
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19176]
created: 2025-11-10
updated: 2026-12-01
-->

# SIMPL-20514 - API for Schema Managament Webhook Notification and Trigger Schema Update

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14730](../../README.md) (L2) › [SIMPL-19176](../README.md) (Epic) › SIMPL-20514 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Simpl-Open Participant

**I want** to receive a notification via an API (**exposed by schema-sync-adapter component**) when a new schema version is created or revoked and synchronise my local schema storage

**so that** I am having the latest and correct schema versions available to my applications and consistency and integrity with the resource descriptions is ensured.

**Acceptance criteria:**

**Subscription registration**

Given I am a participant (provider or consumer)

And I have an endpoint for receiving schema notifications

When the endpoint is submitted via API for registration at the Governance Authority

And the API validates the registration details

Then the subscription is registered at the Governance Authority

Given I am a participant (provider or consumer)

And I have an endpoint for receiving schema notifications

When the endpoint registration request is submitted with invalid or unreachable details

Then the Governance Authority rejects the registration request

And I receive an error response explaining why the registration failed

**Notification reception and validation**

Given I am a participant subscribed to schema notifications from the Governance Authority

When the Governance Authority publishes a new schema version

Then I receive a schema creation notification including references to the created schema

Given I am a participant subscribed to schema notifications from the Governance Authority

When the Governance Authority revokes a schema version

Then I receive a schema revocation notification including a references to the revoked schema

Given I am a participant subscribed to schema notifications from the Governance Authority

When I receive a schema notification with missing or invalid information

Then the notification is rejected

And I report a clear error message describing the error

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19176 - A Provider retrieves from the Governance Authority the schema of a published resource type](../README.md) (Epic)

