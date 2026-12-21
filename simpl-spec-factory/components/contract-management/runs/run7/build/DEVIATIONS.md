# Deviations and spec gaps

Decisions win over specs. Where the brief and a decision disagree, the decision is followed and listed here. "New gap" marks something no decision covers; the choice made is stated so it can be confirmed or corrected.

## Deviations from the brief or the published specs (on purpose)

| # | What | Why |
|---|---|---|
| V1 | Store failures, including `TransactionException`, answer **500** (detail "The data store is not available..."), not 503. | D27 maps store errors to 500 and D24 confirms it; decisions win over the generic brief text. Health answers 503 when the store is down. |
| V2 | The published `PUT /contractOffers/{id}/update` is not built; it answers 405. | D37, D57. |
| V3 | Both services keep `/v1` with info.version 2.0.0 and no parallel old contract. | D49 (recorded deviation from MACH-05). |
| V4 | Contract Manager responses follow the decided shapes (paged lists, `{contractNegotiationId, status}` for PATCH, `{offerUrl}` for offer creation, VC JSON for the file). | D36, D46, D54, D56, D57. Published examples that contradict schemas are ignored (D57). |
| V5 | The Contract UI backend waits up to **30 s** for the Contract Manager (CM_READ_TIMEOUT), not the 5 s read timeout of D32. | The Contract Manager's accept makes five dependency calls with 5 s timeouts each (D42); a 5 s wait in the UI backend would time out on accepts the Contract Manager completes. All other outgoing calls use 5 s. New gap: D32 does not cover a call that itself fans out. |
| V6 | The Tier 1 gateway (Spring Cloud Gateway) is not part of the stack; each service checks tokens and keys itself. | The gateway is a platform component outside this build; the services keep their own checks either way (defence in depth). |
| V7 | Secrets come from environment variables (`.env` in the test stack), not OpenBao. | OpenBao is platform infrastructure; the services read the same variables that the platform injects from OpenBao. No secret is in the code or in `application.yaml`. |
| V8 | MinIO runs from `cgr.dev/chainguard/minio` (pinned digest). | `minio/minio` images are no longer published; this is the same MinIO server product. |
| V9 | `traceparent` is created and passed on by the services' own code, without Micrometer Tracing or an OpenTelemetry exporter. | Q7 asks only that trace context reaches every outgoing call; no trace backend is part of the build. |
| V10 | CloudEvents headers on the Kafka message are set by hand (binary mode), without the CloudEvents SDK. | Seven headers; an extra dependency was not worth it. Content matches D20 and D51. |

## New spec gaps found while building (choices made)

| # | Gap | Choice |
|---|---|---|
| G1 | D36 gives ids the pattern `^[A-Za-z0-9:-]{1,128}$`, but participant ids are DIDs such as `did:web:participant.counterparty.test` (E9, D44), which contain dots. | `providerId`, `consumerId` and `senderId` use `^[A-Za-z0-9:._%-]{1,128}$`. All other ids keep the D36 pattern. Found by the smoke test (first run answered 400). |
| G2 | The Consent Management answer format of `GET /consentAssertions?contractNegotiationId=` is not specified. | Accepted as a JSON array, an object with `items`, or a single object; the first element with `consentAssertionId` is used. |
| G3 | The Signer Service validation answer field is not named. | `result`, `status` or `validationResult` with VALID, INVALID, else INDETERMINATE (FAILED, TECHNICAL_VALIDATION_ERROR). |
| G4 | No authentication is decided for `/actuator/prometheus`. | Open like `/health` (D52), for the scraper on the internal network; it exposes no business data. |
| G5 | `occurredAt` of an inbound lifecycle message: required or not is not stated. | Optional; the receive time is used when absent. |
| G6 | One `contractAgreementId` exists on both sides of the same negotiation when both parties run on one Contract Manager. | Unique per `(contract_agreement_id, side)`; agreement lookups prefer the Provider row. |
| G7 | `documentReference` of an uploaded clause document points to a path with no GET operation (SIMPL-28846 leaves external retrieval undefined). | Returned as decided; retrieval is not built. |
| G8 | D36 lists 413 for bodies over 2 MiB but not for a request whose path Tomcat cannot decode (`%2F`, `%00`). | Answered with a 400 problem JSON (same format as every other error). |
| G9 | Q4 asks for a daily MinIO copy without naming the tool. | `ops/backup.sh` copies the MinIO volume with tar; bucket versioning is on. |
| G10 | No CORS policy is decided. | None configured: browsers reach the services through the platform gateway. |

## Not implemented or not verified

* Performance targets Q1 and Q2 (latency, 20 requests per second for 10 minutes) were not load tested.
* Backup scripts exist and the restore was tested once; they are not scheduled (the platform's job).
* Consumption refusal for a non-ACTIVE usage contract (D22, P-011) belongs to the consumption adapter, which this build does not contain.
