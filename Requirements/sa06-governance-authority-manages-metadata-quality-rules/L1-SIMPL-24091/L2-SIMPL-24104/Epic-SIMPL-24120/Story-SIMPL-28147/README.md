<!--
key: SIMPL-28147
type: Story
summary: Governance Authority notify all Participants about effective metadata quality and governance profile changes via Notification Service
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24120]
created: 2026-05-28
updated: 2026-12-01
-->

# SIMPL-28147 - Governance Authority notify all Participants about effective metadata quality and governance profile changes via Notification Service

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24091](../../../README.md) (L1) › [SIMPL-24104](../../README.md) (L2) › [SIMPL-24120](../README.md) (Epic) › SIMPL-28147 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** Simpl-Open to automatically notify all active Participants after metadata quality or governance-rule changes become effective, using the existing Notification Service,

**so that** all stakeholders are informed about changes that can affect quality calculations and classifications.

##### Context & Constraint:

- The Notification Service is implemented as an Apprise-based HTTP endpoint backed by an SMTP relay (Mailpit).
- This component therefore acts as the orchestration layer: it resolves the recipient list via the IAA APIs and issues a dedicated HTTP call per recipient to the Notification Service.
- notification service openAPI \[https://code.europa.eu/simpl/simpl-open/administration/notification-and-messaging/notification/notification-service/-/blob/main/docs/openapi/apprise-api-v1.5.0.yaml?ref_type=heads\]

##### Technical Details:

###### APIs Involved

| Step | API | Endpoint | Purpose | API Definition |
| --- | --- | --- | --- | --- |
| 1 | IAA Identity Provider (Tier 1) | GET /participants | Retrieve the list of all active Participants in the data space | \[https://code.europa.eu/simpl/simpl-open/development/iaa/identity-provider/-/blob/main/openapi/identityprovider-tier1-v2.yaml?ref_type=heads\] |
| 2 | Authentication Provider | GET tier1/v2/participant/{participantId} | Returns the `contactEmail` of the Participant | \[https://code.europa.eu/simpl/simpl-open/development/iaa/authentication_provider/-/blob/main/openapi/authenticationprovider-tier1-v2.yaml?ref_type=heads\] \[REDACTED\]  |
| 3 | Notification Service | POST /notify/ | Dispatch the email notification to the resolved recipient | - |

###### Orchestration Flow — GA to All Active Participants

1. A profile-change event is emitted after a new effective Metadata Quality Profile version is published.
2. Simpl-Open calls `GET /participants` (IAA Identity Provider) to obtain the list of all active Participants.
3. For each Participant, Simpl-Open calls GET `tier1/v2/participant/participantId` (Authentication Provider, Tier 1) to resolve the contactEmail.
4. Simpl-Open constructs the Apprise notification request and calls `POST /notify/` with a mailto URL targeting the resolved email.

```bash
curl -X POST http://localhost:8080/notify/ \
  -d "urls=mailto://${smtpuser}:${smtppass}@mailpit-common01-smtp.common01.svc.cluster.local:587/${toEmail}?from=[REDACTED]&mode=insecure" \
  -d "title=Notice: Metadata Quality Profile Updated (v1.2.0)" \
  -d "body=Dear Participant, a new Metadata Quality Profile version (v1.2.0) has become effective. Change type: update. Effective: 2026-07-30T14:55:00Z. Please review the impact on your quality calculations."
```

-
  - `toEmail` is resolved per Participant from *GET tier1/v2/participant/participantId*\
  (Authentication Provider)
  - `smtpuser` / `smtppass` are injected from the Notification Service deployment configuration

1. Failures per recipient are logged with participant ID and profile version; the loop continues for remaining recipients.

#### Acceptance Criteria

##### AC1

**When** a new Metadata Quality Profile version is published

**Then** Simpl-Open calls GET /participants to obtain the active Participant list

**And** Simpl-Open resolves each contactEmail via GET tier1/v2/participant/participantId (Authentication Provider, Tier 1),

**And** Simpl-Open issues a POST /notify/ call per recipient through the Notification Service.

**And** Simpl-Open uses channel=email for each of the notification requests

**And** the payload of the notification requests includes recipient, subject, message body, profile version, change timestamp, and change action type

##### AC2

**When** a Metadata Quality Profile version is deleted

**Then** Simpl-Open calls GET /participants to obtain the active Participant list

**And** Simpl-Open resolves each contactEmail via GET tier1/v2/participant/participantId (Authentication Provider, Tier 1),

**And** Simpl-Open issues a POST /notify/ call per recipient through the Notification Service.

**And** Simpl-Open uses channel=email for each of the notification requests

**And** the payload of the notification requests includes recipient, subject, message body, profile version, change timestamp, and change action type

##### AC3

**When** the notification publication to the Notification Service fails for a participant

**Then** Simpl-Open logs a non-sensitive error with correlation metadata for investigation

**And** the loop continues orchestrating notifications for remaining Participants without aborting.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24120 - The Governance Authority notifies all Participants about detailed metadata quality and governance changes](../README.md) (Epic)

