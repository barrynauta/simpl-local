# Notification Service: full spec factory run, journal

Started 2 Dec 2026. Operator: Barry Nauta. Engine: ~/src/spec-factory (pinned in project.yaml).

Purpose: a full run (steps 10 to 70) on a component the factory has not touched, to see which findings are specific to this component and which hold for spec-driven development on Simpl in general. Every step is recorded on its own, with the same metrics, so the steps can be compared and reported.

## Metrics recorded per step

| Metric | What |
|---|---|
| Life-cycle step | Which of the eight steps (1 Requirements to 8 Documentation) and which governance dimension (contracting, sovereignty, security, research, project management) the factory step touches |
| Input | What goes in, and its size (files, lines, items) |
| Information class | Public, internal (PA, CU) or sensitive (SNC, personal data); where the information travels (local, online model) |
| AI role | None, script, or agent; what the AI does |
| Model used | Model and version actually used |
| Model class needed | The smallest model class that would do: none, small local, mid-size, strongest coding model; and whether a public (any) or restricted (EU-managed) model is required for this information class |
| Cost | API calls (agent turns), tokens in, out and cached, cost in USD as reported, wall time |
| Human time | Operator minutes, and every intervention |
| Output | Counts: findings by severity, decisions, tests by type (unit, integration, functional API, UI, security, fuzzing, load), passed and failed |
| Generic or specific | Per finding or result: specific to the Notification Service, or a pattern that holds for Simpl spec-driven development in general (compared with the four components already run) |
| Noise | Anything that would differ on a rerun with the same input |

## Question log

Every question to Barry, why it was asked, and the answer.

| # | Date | Step | Question | Why asked | Answer |
|---|---|---|---|---|---|
| Q1 | 2 Dec | before 10 | Scope: build on the AsyncAPI only, AsyncAPI plus the BP notification needs, or the full notification capability? | The AsyncAPI (one email message on Kafka) and about 40 BP files that say 'the system notifies' describe very different components; picking one myself would decide the experiment | "The AsyncAPI should no longer be there, please validate!!! I am looking into the Sync version". Validated: see 'Validation of Q1' below |
| Q2 | 2 Dec | 10 | How to get the Jira stories: Barry gives keys, search Jira and Barry confirms, or no stories? | The collector needs JIRA_PAT, not set in this session; reading the jira-watch token setup was blocked, and going around that is not acceptable | Search Jira, Barry confirms the list |
| Q3 | 2 Dec | all | Models for the run: as VM run 13, a second family for the tests, or the smallest model per step? | The model choice changes cost and comparability; Barry asked to record the model class per step | Same as VM run 13: Claude agents, local Mistral Small for story conversion; model class needed per step recorded as analysis |
| Q4 | 2 Dec | 30 | Who approves decisions, and a spending cap? | Earlier runs had Barry approve; a handover run would have Eddie and Ovidiu; VM runs 6 to 13 cost about 400 USD | "No additional spending at the moment, use local and claude models, no API calls": Claude Code (subscription) and local models only; no paid API. Reported USD figures are notional (what the same tokens would cost on the API) |
| Q5 | 2 Dec | 40-70 | What do steps 40 to 70 build: rebuild the /notify contract, tests only against Apprise, or another component? | The current service is a deployed third-party product (Apprise); building it from spec is a different experiment than for the four earlier components | Barry asked back: "What do you mean 'there is no simpl code'?" Clarified below (Q5 clarification); question asked again |
| Q6 | 2 Dec | 10 | How to pass the Jira token without it appearing in chat? | Search Jira (Q2) needs a token; it must not pass through the conversation | A file Barry creates: ~/.config/spec-factory/jira_pat (chmod 600), read by the scripts only |
| Q7 | 2 Dec | before 10 | The Notification Service is Apprise plus configuration: full run here, or switch to Onboarding? | Little logic to build or test; the run would test configuring a product, not spec-to-code | Both: start with Onboarding (steps 10 to 30, stop moment after 30, then 40 to 70 if buildable); the Notification Service becomes a short side report on the reuse pattern (steps 20 to 23 on README and chart, configuration check) |

## Source findings before step 10 (2 Dec 2026)

- Code and AsyncAPI spec: only in the obsolete tree, `simpl/simpl-open/development/contract-billing/notification-service` (project 1002, last commit 4ca51bf, 10 Sep 2026). `docs/asyncApi/asyncapi.yaml`, AsyncAPI 3.0.0, 55 lines: one Kafka channel `notifications`, one message `EmailNotification` (channel enum email, message, to, cc, subject), no required fields, no error or reply channel.
- Current tree `simpl/simpl-open/administration/notification-and-messaging`: only `notification-service-chart` (Helm) and gitlab profiles; no code repo is public there. `development/monitoring/notification-service` (project 1901, 25 Nov 2026) holds only a template README.
- BP03C (business-processes 027b831, 30 Nov 2026) links `administration/.../notification-service`, a repo that is not public.
- BP03A says notification integration is not in the current release.
- Notifications are mentioned in about 40 business-process files (BP02, BP03A, BP03C, BP05B, BP07, BP08, BP09A/B, BP10, BP12B/D, BP14, BP14B, SA01, SA06, SA08, SA09, SA11): a cross-cutting need, far wider than the one email message of the AsyncAPI.

## Validation of Q1 (2 Dec 2026)

Barry: the AsyncAPI should no longer be there. Checked on code.europa.eu:

- The current Notification Service is `simpl/simpl-open/administration/notification-and-messaging/notification/notification-service-chart` (project 1614, d7daa70, 26 Nov 2026). It deploys **Apprise** (`docker.io/caronc/apprise`, open source) through Helm, with SMTP settings from OpenBao and a NetworkPolicy per caller. No Simpl-written code.
- The contract is synchronous HTTP: `GET /status`, `POST /notify/` (stateless, the caller sends the Apprise URL with the recipient), `POST /notify/{key}`. Responses 200, 400, 403, 424; a NetworkPolicy refusal shows as a timeout. `/add`, `/del`, `/cfg`, `/get`, `/json/urls`, `/details` are blocked.
- API definition in the chart repo: `docs/openapi/apprise-api-v1.5.0.yaml` (664 lines, the upstream Apprise API, including the blocked endpoints). The integration contract is the chart README (248 lines).
- 7 Oct 2026: "Removed CANONICAL.md file as repo is migrated."
- **The AsyncAPI is still present** in three places: the obsolete `development/contract-billing/notification-service` repo (not archived), the `development/monitoring/notification-service` placeholder's lineage, and the KB architecture mirror (`simpl/architecture/repo/administration/.../notification-service`, which still says Kafka and AsyncAPI and points to the old repo). BP03C (027b831) links a repo path `administration/.../notification-service` that does not exist publicly; the chart repo is named `notification-service-chart`.

First observations (not yet findings; to be confirmed in steps 20 to 23):
- Every consuming application holds the SMTP username and password (inside `P_URL`) and sends them in each request body. The README example uses `mode=insecure`.
- The service has no authentication of its own; access control is the NetworkPolicy only.

## Q5 clarification (2 Dec 2026)

What the chart repo (project 1614) holds, file by file: CODEOWNERS, CHANGELOG, LICENSE, README (the integration contract), Chart.yaml, values.yaml, `templates/apprise.yaml`, the upstream Apprise OpenAPI, pipeline variables, renovate.json. Simpl wrote **configuration and glue, not application code**:
- an nginx override (ConfigMap) that returns 403 on `/add`, `/del`, `/cfg`, `/get`, `/json/urls`, `/details`;
- a shell init step that writes preconfigured Apprise targets (tags devops, servicedesk, security) from the SMTP secret; it runs with `runAsUser: 0` (root);
- the Deployment, Service and NetworkPolicy.
The service logic (receive a request, send mail) is the upstream Apprise image.
