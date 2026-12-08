<!--
key: SIMPL-29268
type: Story
summary: Create a Notification Service
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
components: [Observability]
parents: [SIMPL-20377]
created: 2026-06-26
updated: 2026-12-01
-->

# SIMPL-29268 - Create a Notification Service

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-20061](../../../README.md) (L1) › [SIMPL-2929](../../README.md) (L2) › [SIMPL-20377](../README.md) (Epic) › SIMPL-29268 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Simpl-Open application component,

**I want to** send notifications through a centralized Notification Service,

**So that** I do not need to implement notification provider-specific logic.

#### **Acceptance Criteria**

##### **AC1.1 - Invalid notification request****Given** I am an authorized Simpl-Open application component

**When** I submit an invalid notification request without the required message body

**Then** the Notification Service returns HTTP 400

**And** the response body contains:

```java
HTTP/1.1 400 Bad Request
Server: nginx
...
Set-Cookie: key=apprise; expires=Fri, 09 Jul 2027 07:27:37 GMT; Max-Age=31536000; Path=/
Set-Cookie: theme=light; expires=Fri, 09 Jul 2027 07:27:37 GMT; Max-Age=31536000; Path=/Payload lacks minimum requirements
```

**And** the failure is logged.

**AC1.2 – Notification accepted with no matching recipients**

**Given** I am an authorized Simpl-Open application component

**When** I submit a request to `/notify/{KEY}` for which no configuration exists

**Or** I submit a stateless request to `/notify/` that contains no valid notification URLs

**Then** the Notification Service returns HTTP 204 No Content.

**And** no response body is returned:

```java
HTTP/1.1 204 No Content
Server: nginx
...
Set-Cookie: key=apprise; expires=Fri, 09 Jul 2027 07:29:46 GMT; Max-Age=31536000; Path=/
Set-Cookie: theme=light; expires=Fri, 09 Jul 2027 07:29:46 GMT; Max-Age=31536000; Path=/
```

**And** the failure is logged.

**AC1.3 - Notification processing failure**

**Given** I am an authorized Simpl-Open application component

**And** the notification request is valid

**When** the Notification Service cannot process the notification because the configured SMTP provider cannot be reached or rejects the request

**Then** the Notification Service returns HTTP 424 Failed Dependency

**And** the response body contains:

```java
HTTP/1.1 424 Failed Dependency
Server: nginx
...
Set-Cookie: theme=light; expires=Fri, 09 Jul 2027 07:34:43 GMT; Max-Age=31536000; Path=/2026-07-09 07:34:43,575 [WARNING] apprise: Connection error while submitting email to "mailpit-common01-smtp.common01.svc.cluster.local"
```

**And** the failure is logged.

**AC1.4 - Recipient selection**

**Given** an authorized application component needs to send a notification

**When** it submits a notification request

**Then** it must use exactly one recipient mechanism:

- direct recipient email address(es)
- or predefined recipient destination(s) through configured Apprise tags

##### **AC2.1 - Email notification delivery****Given** the Notification Service is configured with a valid SMTP server

**When** I submit an email notification request

**Then** the Notification Service returns HTTP 200

**And** the response body indicates a successful request

**And** the notification is accepted for delivery by the configured SMTP server.

Example success indicator:

```java
HTTP/1.1 200 OK
Server: nginx
...
2026-07-09 07:36:29,430 [INFO] apprise: Loaded 1 entries from memory://
2026-07-09 07:36:30,227 [INFO] apprise: Sent Email to [REDACTED]
```

#### **Technical Info**

- Notification Service implementation: Apprise
- Deployment: Standalone Kubernetes deployment using Helm
- Communication: Synchronous REST API
- Initial notification provider: SMTP
- Credentials managed securely through Kubernetes Secrets
- Input: subject, message content, and either recipient email address(es) or a configured Apprise recipient tag.
- Recipient configuration: Predefined recipient destinations are configured centrally in the Apprise configuration, using Apprise tags.
- No participant lookup: the Notification Service does not resolve Participant IDs to email addresses.
- Output: request-level success or failure feedback.
- Notification Service response: The Notification Service exposes the standard Apprise `/notify/` API response as-is. It returns request-level success or failure feedback only. Per-recipient delivery status is not exposed through the REST API and must be checked in the Notification Service logs if needed.
- Apprise configuration: Recipient tags and SMTP targets are configured in the Notification Service Helm values file. [notification-service repository](https://code.europa.eu/simpl/simpl-open/administration/notification-and-messaging/notification/notification-service)
  - Using a configured tag:

```java
curl -X POST \
  -d "title=Apprise test" \
  -d "body=Hello from Apprise" \
  http://<notification-service>/notify/devops
```

-
  - Using direct recipient email address:

```java
curl -X POST \
  -d "urls=mailto://smtp:<password>@<smtp-host>:587/[REDACTED]?from=[REDACTED]&mode=insecure" \
  -d "title=Apprise test" \
  -d "body=Hello from Apprise" \
  http://<notification-service>/notify/
```

- OpenApi (Apprise): \[https://appriseit.com/api/reference/openapi\]
- SMTP unreachable: configure an invalid SMTP host or port, or temporarily stop the configured SMTP service.
- SMTP rejection: configure wrong credentials for the SMTP host.

#### **Security & Compliance**

- Authentication and authorization are enforced before accessing the Notification Service.
- Notification provider credentials are stored securely and are never hardcoded.
- Successful and failed notification requests are logged.
- Retry mechanisms, persistent delivery tracking and Dead Letter Queue functionality are out of scope for the initial version.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20377 - A Participant generates and sends alerts](../README.md) (Epic)

