<!--
key: SIMPL-21835
type: Story
summary: API for Schema Managament Service Notification and Trigger Schema Update (Catalog)
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-12891]
created: 2025-12-05
updated: 2026-12-01
-->

# SIMPL-21835 - API for Schema Managament Service Notification and Trigger Schema Update (Catalog)

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11269](../../../README.md) (L1) › [SIMPL-11328](../../README.md) (L2) › [SIMPL-12891](../README.md) (Epic) › SIMPL-21835 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to receive a notification via an API when a schema is published or revoked, or a new schema version is created

**so that** I can have the latest and correct schema versions available in the catalogs to validate resource descriptions.

**Acceptance criteria:**

**Subscription registration**

Given I am a Governance Authority

And I have an endpoint for receiving schema notifications

When the endpoint is submitted via API for registration at the Schema Management Service

And the API validates the registration details

Then the subscription is registered at the Schema Management Service

Given I am a Governance Authority

And I have an endpoint for receiving schema notifications

When the endpoint registration request is submitted with invalid or unreachable details

Then the Governance Authority rejects the registration request

And I receive an error response explaining why the registration failed

**Notification reception and validation**

Given I am a Governance Authority subscribed to schema notifications from the Schema Management Service

When the Governance Authority publishes a new schema version

Then I receive a schema creation notification including references to the created schema

Given I am a a Governance Authority subscribed to schema notifications from the Schema Management Service

When the Governance Authority revokes a schema version

Then I receive a schema revocation notification including a references to the revoked schema

Given I am a a Governance Authority subscribed to schema notifications from the Schema Management Service

When I receive a schema notification with missing or invalid information

Then the notification is rejected

And I report a clear error message describing the error

API definition (API for Subscription Management of Publishing Events - creating a subscription): \[REDACTED\]

API definition (Schema Management Webhook Notification (Catalog)): \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12891 - Governance Authority - publishing a validated schema](../README.md) (Epic)

