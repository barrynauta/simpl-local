# Notification Service: side report on reusing a product as a component

2 December 2026. Part of the repeat run (see `RUN-JOURNAL.md`, questions Q1 to Q7). The Notification Service was the first pick for a full spec factory run; it turned out to have no Simpl application code, so it gets this short report instead. Read by Claude (claude-opus-5-5) from public sources only: the chart repository, its README and OpenAPI, the business processes and the old repository. No agent pipeline, no stories (Jira not searched for this component).

## What the component is

| Part | What | Written by |
|---|---|---|
| Service | Apprise 1.5.0 (`docker.io/caronc/apprise`), open source, an HTTP gateway that sends notifications to many services | Upstream |
| Deployment | Helm chart: Deployment (2 replicas), Service, NetworkPolicy | Simpl |
| Endpoint block | nginx override: 403 on `/add`, `/del`, `/cfg`, `/get`, `/json/urls`, `/details` | Simpl |
| Preconfigured targets | init container (curl image) writes Apprise configs for the tags devops, servicedesk and security from the SMTP secret | Simpl |
| Contract | the chart README (248 lines): how to call `POST /notify/`, who does what | Simpl |
| API definition | `docs/openapi/apprise-api-v1.5.0.yaml` (664 lines), the upstream API, blocked endpoints included | Upstream, copied |

Source: `simpl/simpl-open/administration/notification-and-messaging/notification/notification-service-chart`, commit d7daa70 (26 Nov 2026).

## Findings

Severity as in the spec factory: blocker, major, minor. "Generic" means the pattern holds beyond this component.

| # | Severity | Finding | Generic or specific |
|---|---|---|---|
| N1 | major | **The old version is still referenced.** The Kafka service with the AsyncAPI (`development/contract-billing/notification-service`, 15 Java files, last activity 6 Oct 2026) is not archived; BP03C links a repository path `administration/.../notification-service` that does not exist publicly (the repository is `notification-service-chart`); the KB architecture mirror still describes Kafka and AsyncAPI. A reader cannot tell which version is current. | Generic: migrated components leave their old tree and links behind |
| N2 | major | **The published API is not the deployed API.** The OpenAPI in the repository lists `/add`, `/del`, `/cfg`, `/get`, `/json/urls` and `/details`, which the deployment blocks with 403. A consumer or a test generated from the OpenAPI would expect them to work. The contract is the README, not the OpenAPI. | Generic for reused products: the upstream API definition is copied, the Simpl restrictions live elsewhere |
| N3 | major | **SMTP credentials travel with every call.** Each consuming component holds the SMTP user and password (inside `P_URL`) and sends them in the body of every `POST /notify/`. Every consumer is a place where the mail credentials can leak (logs, traces, error messages); the README asks consumers not to log them. A gateway that holds the credentials itself and takes only the recipient would remove this. | Specific to how Apprise is used here; the pattern (secrets pushed to every caller) is worth checking elsewhere |
| N4 | major | **No authentication of its own.** Access control is the Kubernetes NetworkPolicy only; a refused caller sees a timeout, not a 401 or 403. Any allowed pod can send any mail to anyone, and can use the preconfigured security and servicedesk targets through `POST /notify/{key}`. There is no record of which component sent what. | Generic question for shared services: network policy as the only control |
| N5 | minor | **Insecure defaults in values.** `smtp.mode: insecure` (no TLS to the SMTP server) and a Mailpit host are the chart defaults, and the README example uses `mode=insecure`. Fine for a test environment, risky if copied. | Specific |
| N6 | minor | **The init step runs as root** (`runAsUser: 0`) to write the target configs. | Specific |
| N7 | minor | The Apprise image is pinned by tag (1.5.0), the curl image by digest. A tag can move; a digest cannot. | Generic check for reused images |
| N8 | info | Good practice worth reusing: `APPRISE_CONFIG_LOCK`, `APPRISE_API_ONLY`, `APPRISE_ATTACH_SIZE=0` and an allowlist of services narrow the product to what Simpl needs, in the product itself as well as in nginx. | Generic: restrict a reused product in two layers |
| N9 | info | The NetworkPolicy allows onboarding-be, users-roles-be, identity-provider-be, the Schema Manager and the data provider's orchestration pods; BP03A says the notification integration is not in the current release. The deployment is ahead of the business process. | Specific; links to the Onboarding run |

## What this says about spec-driven development

- **For a reused product, the spec is the integration contract**, not an API to build. A factory run here would test the contract (README) and the restrictions (N2, N4, N5), not generate code. The REUSE rules of the factory already say "do not build what you reuse"; what is missing is a step that checks a reused product's contract against its deployment.
- **The upstream OpenAPI is not a Simpl spec.** Copying it into the repository makes it look like one (N2). A Simpl overlay (which endpoints, which fields, which errors) would make it checkable.
- **Many notification needs in the business processes have no contract.** About 40 BP files say "the system notifies"; the contract only knows "send this text to this address". Who sends which message on which event is not specified anywhere. That gap sits in the consuming components (Onboarding among them), not in this one.

## Model and cost

| Metric | Value |
|---|---|
| AI role | Reading and judging by one model in this conversation; no pipeline agents |
| Information class | Public only (code.europa.eu) |
| Model class needed | Mid-size model would do; the findings come from reading a README, a chart and one OpenAPI |
| Cost | Not separately measured (part of the conversation); about 15 GitLab API requests |
