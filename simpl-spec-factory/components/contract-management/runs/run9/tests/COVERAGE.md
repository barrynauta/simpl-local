# Coverage

Scenario names are written as `file: scenario`. UI criteria are checked at the API a UI would call (D1), so no scenario is tagged `@ui`. There are no browser steps and no `@a11y` scenario: there is no page to open. `./run.sh ui` writes an empty report. Accessibility (WCAG 2.1 AA) is not checked in this run.

Partly covered in general: every "traceable in logs" or "the error is logged" clause (D27, E7) is not observable over HTTP and is not checked. Scenarios cover the other clauses.

## Acceptance criteria

| Criterion | Scenarios or reason |
|---|---|
| SIMPL-19824/AC1 | existence_check: No active usage contract exists; existence_check: A repeated existence check leaves the record as it is; existence_check: A usage contract that is not active does not count; existence_check: A failing connector notification is retried and undoes nothing; existence_check: The correlation id and the trace context reach the connector |
| SIMPL-19824/AC2 | existence_check: An active usage contract exists |
| SIMPL-19824/AC3 | existence_check: A required field is missing; existence_check: A field is invalid or unknown; existence_check: The body is not valid JSON |
| SIMPL-19824/AC4 | existence_check: The API key is missing or invalid |
| SIMPL-19824/AC5 | existence_check: A method the path does not allow |
| SIMPL-19824/AC6 | existence_check: The store is down |
| SIMPL-19829/AC1 | offer_creation: Successful creation; offer_creation: Creation moves an INITIATED record to CREATED; offer_creation: Terms inside the allow list are accepted; offer_creation: humanReadable of exactly 1 MiB |
| SIMPL-19829/AC2 | offer_creation: A required field is missing; offer_creation: A field has an invalid value or is unknown; offer_creation: Terms outside the allow list are refused; offer_creation: humanReadable over 1 MiB; offer_creation: A path parameter is invalid; offer_creation: The agreement id already belongs to a usage contract; and 1 more |
| SIMPL-19829/AC3 | offer_creation: The API key is missing or invalid |
| SIMPL-19829/AC4 | offer_creation: An unsupported method |
| SIMPL-19829/AC5 | offer_creation: An unsupported or missing Content-Type |
| SIMPL-19829/AC6 | offer_creation: The store is down |
| SIMPL-19927/AC1 | consumer_validation: A valid usage contract is finalised and stored; consumer_validation: The Consumer side serves the signed usage contract |
| SIMPL-19927/AC2 | consumer_validation: The wallet fails when the Consumer side stores. No alternative location is asked for (D19). |
| SIMPL-19927/AC3 | consumer_validation: The wallet fails when the Consumer side stores. No alternative location is asked for (D19). |
| SIMPL-19927/AC4 | consumer_validation: The wallet fails when the Consumer side stores. No alternative location is asked for (D19). |
| SIMPL-19933/AC1 | provider_validation: A valid offer is accepted, signed and waits for the Consumer; provider_validation: A validity period inside the clock skew is accepted; provider_validation: A second usage contract for the same Consumer and resource is refused |
| SIMPL-19933/AC2 | provider_validation: A business check fails |
| SIMPL-19933/AC3 | provider_validation: A business check fails; provider_validation: The first failing check in the decided order gives the reason; provider_validation: A claim that differs from the Provider's record is never signed |
| SIMPL-19933/AC4 | provider_validation: A business check fails; provider_validation: The first failing check in the decided order gives the reason |
| SIMPL-19933/AC5 | provider_validation: A business check fails |
| SIMPL-19933/AC6 | provider_validation: A business check fails |
| SIMPL-19933/AC7 | provider_validation: The same credential is submitted again after success; provider_validation: A replay after a rejection is refused; provider_validation: A submission while a validation is running is refused |
| SIMPL-19933/AC8 | provider_validation: A technical error gives FAILED and the caller may submit again; provider_validation: An indeterminate signature is a technical failure |
| SIMPL-19933/AC9 | Not testable from outside. Create requires every field the check needs (D12, D38), and a record without an offer answers 409 (D16). No API call can remove stored data. |
| SIMPL-19933/AC10 | provider_validation: A valid offer is accepted, signed and waits for the Consumer; provider_validation: The body is not a verifiable credential; provider_validation: A verification before the offer was created |
| SIMPL-19934/AC1 | provider_signing: The Consumer confirmation makes the Provider side active; provider_signing: The signing is retried 3 times and issue can sign later; provider_validation: A valid offer is accepted, signed and waits for the Consumer; provider_validation: The Provider signs only its own claims |
| SIMPL-19934/AC2 | provider_signing: Failed signing keeps FINALIZING and issue reports the error; provider_signing: A wallet failure names the storage problem; provider_signing: The signing is retried 3 times and issue can sign later |
| SIMPL-19938/AC1.2 | provider_signing: The signed usage contract is stored and retrievable; provider_signing: The file is restricted to authorised callers; provider_signing: No file before the usage contract is signed |
| SIMPL-19938/AC2.2 | provider_signing: A wallet failure names the storage problem |
| SIMPL-19938/AC3.2 | provider_signing: A wallet failure names the storage problem |
| SIMPL-19938/AC4.2 | provider_signing: A wallet failure names the storage problem |
| SIMPL-21924/AC1 | Out of scope (D1): Catalogue UI and connector. |
| SIMPL-21924/AC2 | offer_receipt: The offer arrives and a Pending usage contract exists; offer_receipt: The UI backend answers with the front end page |
| SIMPL-21924/AC3 | Out of scope (D1): access policies are checked outside this component. |
| SIMPL-21924/AC4 | Out of scope (D1): Catalogue UI. The existence check itself is SIMPL-19824/AC2. |
| SIMPL-21928/AC1 | decision: The Contract Manager signs after the accept |
| SIMPL-21928/AC2 | decision: The Contract Manager signs after the accept; decision: A technical error leaves the offer open and the user can try again; decision: A second accept or a reject while the first accept runs |
| SIMPL-21928/AC3 | decision: A wrong or missing API key cannot accept; decision: A user without the right cannot decide; decision: A user without a valid token cannot decide |
| SIMPL-21928/AC4 | decision: A technical error leaves the offer open and the user can try again; decision: A wallet failure on accept names the storage problem |
| SIMPL-21948/AC1 | consumer_validation: A valid usage contract is finalised and stored |
| SIMPL-21948/AC2 | consumer_validation: A business check fails |
| SIMPL-21948/AC3 | consumer_validation: A business check fails |
| SIMPL-21948/AC4 | consumer_validation: A business check fails |
| SIMPL-21948/AC5 | consumer_validation: A business check fails |
| SIMPL-21948/AC6 | consumer_validation: A business check fails |
| SIMPL-21948/AC7 | consumer_validation: The same signed usage contract arrives twice |
| SIMPL-21948/AC8 | consumer_validation: A technical error gives FAILED and a resubmission succeeds |
| SIMPL-21948/AC9 | Not testable from outside, as for SIMPL-19933/AC9: the Consumer side cannot be FINALIZING without its stored data. |
| SIMPL-21948/AC10 | consumer_validation: A valid usage contract is finalised and stored |
| SIMPL-21966/AC1 | notification: A rejected validation notifies the Consumer; notification: Success and technical failure do not notify |
| SIMPL-21966/AC2 | notification: A rejected validation notifies the Consumer |
| SIMPL-21966/AC3 | notification: The Consumer has no known email; notification: The participant directory fails |
| SIMPL-21966/AC4 | notification: A rejected validation notifies the Consumer. Only the published message is checked; the INFO log line is not. |
| SIMPL-21966/AC5 | `@wip` only (notification: The broker refuses the notification): the broker cannot be made to fail over HTTP, and the required outcome is a log line. |
| SIMPL-21966/AC6 | Design constraint, checked by review, not by a test (D1). |
| SIMPL-28846/AC1 | documents: A supported document is stored and described; documents: An invalid document is rejected; documents: A document of exactly 10 MiB is accepted; documents: Uploading needs CONTRACT_WRITE; documents: A JSON upload is not accepted |
| SIMPL-28846/AC2 | documents: A supported document is stored and described |
| SIMPL-28846/AC3 | documents: An invalid document is rejected; documents: A document over 10 MiB is rejected |
| SIMPL-28846/AC4 | documents: Storing the metadata fails. Store-down run only; an object storage failure alone cannot be caused over HTTP. |
| SIMPL-28846/AC5 | documents: Storing the metadata fails. Store-down run only; an object storage failure alone cannot be caused over HTTP. |
| SIMPL-28846/AC6 | documents: The same content uploaded twice gives two documents |
| SIMPL-30959/AC1 | overview: The overview carries the decided columns; overview: Establishing and Provider-side usage contracts are listed; overview: A single filter finds the usage contract; overview: Filters are combined with AND; overview: The list is paged and sorted by the last change; overview: An invalid query is refused; and 2 more |
| SIMPL-30959/AC2 | overview: No matching usage contract gives an empty table |
| SIMPL-30959/AC3 | overview: A caller without the right cannot open the overview |
| SIMPL-30960/AC1 | offer_receipt: The UI backend offer has the decided fields; overview: The details carry the data and the human readable version; overview: The details need a role; overview: Details of an unknown usage contract |
| SIMPL-31047/AC1 | consent: The details show the assertion and offer the update; consent: Consent Management is down |
| SIMPL-31047/AC2 | consent: The details show the assertion and offer the update |
| SIMPL-31047/AC3 | consent: A change in the consent manager shows on the next read |
| SIMPL-31047/AC4 | consent: No assertion, no update action |
| SIMPL-31053/AC1 | lifecycle: An active usage contract offers the revocation request |
| SIMPL-31053/AC2 | lifecycle: A usage contract that is not Active and Empty does not offer the revocation request |
| SIMPL-31053/AC3 | lifecycle: Requesting a revocation; lifecycle: A reason at the limit is accepted and returned as given |
| SIMPL-31053/AC4 | lifecycle: A missing or invalid reason changes nothing |
| SIMPL-31053/AC5 | lifecycle: The counter-party sees the revocation request |
| SIMPL-31053/AC6 | lifecycle: A technical failure changes nothing and a repeat converges |
| SIMPL-31053/AC7 | lifecycle: Without CONTRACT_WRITE no action is possible; lifecycle: A reader sees no actions |
| SIMPL-31076/AC1 | lifecycle: A pending revocation offers the response |
| SIMPL-31076/AC2 | lifecycle: Accepting a revocation request |
| SIMPL-31076/AC3 | lifecycle: Rejecting a revocation request |
| SIMPL-31076/AC4 | lifecycle: The requester sees the response |
| SIMPL-31076/AC5 | lifecycle: The requester sees the response |
| SIMPL-31076/AC6 | lifecycle: A rejection without a reason |
| SIMPL-31076/AC7 | lifecycle: No response outside Pending revocation |
| SIMPL-31076/AC8 | lifecycle: A response that fails technically changes nothing |
| SIMPL-31076/AC9 | lifecycle: Without the role no response |
| SIMPL-31115/AC1 | lifecycle: An active Provider-side usage contract offers suspension |
| SIMPL-31115/AC2 | lifecycle: Suspending |
| SIMPL-31115/AC3 | lifecycle: The Consumer sees the suspension |
| SIMPL-31115/AC4 | lifecycle: Suspending without a reason |
| SIMPL-31115/AC5 | lifecycle: Suspension is not offered |
| SIMPL-31115/AC6 | lifecycle: A suspension that fails technically |
| SIMPL-31115/AC7 | lifecycle: Without the role no suspension |
| SIMPL-31116/AC1 | lifecycle: A suspended Consumer-side usage contract offers the reactivation request |
| SIMPL-31116/AC2 | lifecycle: Requesting reactivation |
| SIMPL-31116/AC3 | lifecycle: The Provider sees the reactivation request |
| SIMPL-31116/AC4 | lifecycle: Requesting reactivation without a reason |
| SIMPL-31116/AC5 | lifecycle: A reactivation request is not offered |
| SIMPL-31116/AC6 | lifecycle: A reactivation request that fails technically |
| SIMPL-31116/AC7 | lifecycle: Without the role no reactivation request |
| SIMPL-31117/AC1 | lifecycle: A suspended Provider-side usage contract offers reactivation |
| SIMPL-31117/AC2 | lifecycle: Reactivating |
| SIMPL-31117/AC3 | lifecycle: The Consumer sees the reactivation |
| SIMPL-31117/AC4 | lifecycle: Reactivation is not offered |
| SIMPL-31117/AC5 | lifecycle: A reactivation that fails technically |
| SIMPL-31117/AC6 | lifecycle: Without the role no reactivation |
| SIMPL-31118/AC1 | lifecycle: Termination is offered for an agreed usage contract |
| SIMPL-31118/AC2 | lifecycle: Terminating closes any open request |
| SIMPL-31118/AC3 | lifecycle: The Consumer sees the termination |
| SIMPL-31118/AC4 | lifecycle: Terminating without a reason |
| SIMPL-31118/AC5 | lifecycle: Termination is not offered |
| SIMPL-31118/AC6 | lifecycle: A termination that fails technically |
| SIMPL-31118/AC7 | lifecycle: Without the role no termination |
| SIMPL-32505/AC1 | decision: The details of a pending offer offer the decision |
| SIMPL-32505/AC2 | decision: The user rejects through the UI backend; decision: The user accepts through the UI backend |
| SIMPL-32505/AC3 | decision: A decided or ended usage contract cannot be accepted |
| SIMPL-32505/AC4 | decision: A technical error leaves the offer open and the user can try again; decision: A wallet failure on accept names the storage problem |
| SIMPL-34633/AC1 | statistics: The five establishment statuses are counted |
| SIMPL-34633/AC2 | statistics: A missing or invalid key |
| SIMPL-34633/AC3 | statistics: A valid key without the statistics scope |
| SIMPL-34633/AC4 | statistics: The store is down |
| SIMPL-35660/AC1 | decision: The Contract Manager signs after the accept |
| SIMPL-35660/AC2 | decision: A wrong or missing API key cannot accept |
| SIMPL-35660/AC3 | decision: The Consumer rejects the offer; decision: A failed reject records nothing |
| SIMPL-35692/AC1 | offer_timeout: A pending offer older than the timeout is terminated; offer_timeout: A failed rejection keeps the offer and the next run retries |
| SIMPL-35692/AC2 | offer_timeout: A recent offer is not terminated |
| SIMPL-35692/AC3 | offer_timeout: An accepted offer is never timed out |
| SIMPL-35692/AC4 | offer_timeout: A pending offer older than the timeout is terminated |
| SIMPL-35994/AC1 | Out of scope (D1): Catalogue UI, connector, Tier 2 gateway. |
| SIMPL-35994/AC2 | Out of scope (D1): Catalogue UI, connector, Tier 2 gateway. |
| SIMPL-35994/AC3 | consumer_validation: A valid usage contract is finalised and stored |
| SIMPL-35994/AC4 | consumer_validation: A business check fails |
| SIMPL-35994/AC5 | consumer_validation: A business check fails |
| SIMPL-35994/AC6 | consumer_validation: A business check fails |
| SIMPL-35994/AC7 | consumer_validation: A business check fails |
| SIMPL-35994/AC8 | consumer_validation: A business check fails |
| SIMPL-35994/AC9 | consumer_validation: The same signed usage contract arrives twice |
| SIMPL-35994/AC10 | consumer_validation: A technical error gives FAILED and a resubmission succeeds |
| SIMPL-35994/AC11 | Same case as SIMPL-21948/AC9: not testable from outside. |
| SIMPL-35994/AC12 | consumer_validation: A valid usage contract is finalised and stored |
| SIMPL-35994/AC13 | Out of scope (D1): trust removal at the Tier 2 gateway. |

## Decisions

| Decision | Scenarios or reason |
|---|---|
| D1 | consumer_validation: A valid usage contract is finalised and stored; lifecycle: The Consumer sees the suspension; offer_receipt: The offer arrives and a Pending usage contract exists |
| D2 | offer_creation: Successful creation |
| D3 | decision: The Contract Manager wins over the UI backend copy; offer_receipt: The offer arrives and a Pending usage contract exists |
| D4 | offer_creation: Successful creation |
| D5 | decision: The Consumer rejects the offer; lifecycle: Terminating closes any open request; offer_receipt: The offer arrives and a Pending usage contract exists; offer_timeout: A pending offer older than the timeout is terminated; overview: The overview carries the decided columns; overview: Establishing and Provider-side usage contracts are listed |
| D6 | existence_check: A repeated existence check leaves the record as it is; offer_creation: Creation moves an INITIATED record to CREATED; offer_creation: The record is past CREATED or terminated; provider_signing: The Consumer confirmation makes the Provider side active; provider_signing: A confirmation before the Provider signed; provider_signing: The connector terminates an open establishment; and 2 more |
| D7 | lifecycle: An active usage contract offers the revocation request; lifecycle: A usage contract that is not Active and Empty does not offer the revocation request; lifecycle: Requesting a revocation; lifecycle: The counter-party sees the revocation request; lifecycle: A pending revocation offers the response; lifecycle: Accepting a revocation request; and 20 more |
| D8 | decision: The Contract Manager signs after the accept; decision: The Consumer rejects the offer; decision: An unknown decision |
| D9 | offer_receipt: The UI backend offer has the decided fields; overview: The UI backend list is paged |
| D10 | consumer_validation: A valid usage contract is finalised and stored; decision: The Contract Manager signs after the accept; provider_signing: The signed usage contract is stored and retrievable |
| D11 | existence_check: No active usage contract exists; existence_check: A repeated existence check leaves the record as it is; existence_check: An active usage contract exists; existence_check: A usage contract that is not active does not count; existence_check: A required field is missing; existence_check: A field is invalid or unknown; and 1 more |
| D12 | offer_creation: Successful creation; offer_creation: Creation moves an INITIATED record to CREATED; offer_creation: A required field is missing; offer_creation: A field has an invalid value or is unknown; offer_creation: A path parameter is invalid; offer_creation: The agreement id already belongs to a usage contract; and 4 more |
| D13 | consumer_validation: A valid usage contract is finalised and stored; consumer_validation: A business check fails; decision: The Contract Manager signs after the accept; establishment_timeout: An establishment that does not progress is terminated; existence_check: No active usage contract exists; existence_check: An active usage contract exists; and 6 more |
| D14 | decision: The Contract Manager signs after the accept; decision: The Consumer rejects the offer; decision: The user rejects through the UI backend; decision: The details of a pending offer offer the decision; decision: The user accepts through the UI backend; decision: A decided or ended usage contract cannot be accepted; and 8 more |
| D15 | offer_timeout: A pending offer older than the timeout is terminated; offer_timeout: A recent offer is not terminated; offer_timeout: An accepted offer is never timed out; offer_timeout: A failed rejection keeps the offer and the next run retries |
| D16 | consumer_validation: A valid usage contract is finalised and stored; consumer_validation: A business check fails; consumer_validation: The same signed usage contract arrives twice; consumer_validation: A technical error gives FAILED and a resubmission succeeds; consumer_validation: The wallet fails when the Consumer side stores; consumer_validation: A signed usage contract before the Consumer accepted; and 10 more |
| D17 | consumer_validation: A valid usage contract is finalised and stored; consumer_validation: A business check fails; offer_creation: A field has an invalid value or is unknown; offer_receipt: A wrong hash or a forbidden status is refused by the Contract Manager; offer_receipt: The UI backend refuses a wrong hash or forbidden HTML; provider_validation: A validity period inside the clock skew is accepted; and 3 more |
| D18 | provider_signing: Failed signing keeps FINALIZING and issue reports the error; provider_signing: The signing is retried 3 times and issue can sign later; provider_signing: Issue on a record that is not ready; provider_signing: Issue with an invalid body; provider_signing: Issue for an unknown agreement; provider_validation: A valid offer is accepted, signed and waits for the Consumer |
| D19 | consumer_validation: The Consumer side serves the signed usage contract; consumer_validation: The wallet fails when the Consumer side stores; decision: A technical error leaves the offer open and the user can try again; decision: A wallet failure on accept names the storage problem; decision: An open circuit breaker answers "unavailable" and changes nothing; provider_signing: The signed usage contract is stored and retrievable; and 4 more |
| D20 | notification: A rejected validation notifies the Consumer; notification: The Consumer has no known email; notification: Success and technical failure do not notify; notification: The participant directory fails; notification: The broker refuses the notification; notification: A rejection on the Consumer side does not notify; notification: A refused duplicate does not notify again |
| D21 | consent: The details show the assertion and offer the update; decision: The details of a pending offer offer the decision; decision: A decided or ended usage contract cannot be accepted; lifecycle: An active usage contract offers the revocation request; lifecycle: A usage contract that is not Active and Empty does not offer the revocation request; lifecycle: A reader sees no actions; and 16 more |
| D22 | lifecycle: Requesting a revocation; lifecycle: A missing or invalid reason changes nothing; lifecycle: The counter-party sees the revocation request; lifecycle: A technical failure changes nothing and a repeat converges; lifecycle: Accepting a revocation request; lifecycle: Rejecting a revocation request; and 22 more |
| D23 | consent: The details show the assertion and offer the update; consent: A change in the consent manager shows on the next read; consent: No assertion, no update action; consent: Consent Management is down; consent: The Consumer side never shows the consent assertion |
| D24 | statistics: The five establishment statuses are counted; statistics: A missing or invalid key; statistics: A valid key without the statistics scope; statistics: The store is down |
| D25 | documents: A supported document is stored and described; documents: The same content uploaded twice gives two documents; documents: An invalid document is rejected; documents: A document over 10 MiB is rejected; documents: A document of exactly 10 MiB is accepted; documents: Uploading needs CONTRACT_WRITE; and 1 more |
| D26 | decision: A wrong or missing API key cannot accept; decision: A user without the right cannot decide; decision: A user without a valid token cannot decide; documents: Uploading needs CONTRACT_WRITE; existence_check: The API key is missing or invalid; lifecycle: Without CONTRACT_WRITE no action is possible; and 19 more |
| D27 | decision: An unknown decision; existence_check: A required field is missing; existence_check: The API key is missing or invalid; existence_check: The store is down; offer_creation: A required field is missing; offer_creation: The agreement id already belongs to a usage contract; and 3 more |
| D28 | Replaced by D60. |
| D29 | documents: A JSON upload is not accepted; offer_creation: An unsupported or missing Content-Type; offer_receipt: The UI backend refuses another Content-Type; security_errors: Another Accept type is refused; security_errors: Allowed Accept types |
| D30 | lifecycle: A missing or invalid reason changes nothing; lifecycle: A reason at the limit is accepted and returned as given; offer_creation: Terms outside the allow list are refused; offer_creation: Terms inside the allow list are accepted; offer_receipt: The Contract Manager refuses forbidden HTML; offer_receipt: The UI backend refuses a wrong hash or forbidden HTML; and 1 more; offer_creation: A name that is too long or has a control character |
| D31 | documents: An invalid document is rejected; documents: A document over 10 MiB is rejected; documents: A document of exactly 10 MiB is accepted; lifecycle: A missing or invalid reason changes nothing; lifecycle: A reason at the limit is accepted and returned as given; offer_creation: A field has an invalid value or is unknown; and 9 more |
| D32 | consent: Consent Management is down; decision: A technical error leaves the offer open and the user can try again; decision: An open circuit breaker answers "unavailable" and changes nothing; existence_check: A failing connector notification is retried and undoes nothing; provider_signing: Failed signing keeps FINALIZING and issue reports the error; provider_signing: The signing is retried 3 times and issue can sign later; and 1 more |
| D33 | decision: A technical error leaves the offer open and the user can try again; decision: A wallet failure on accept names the storage problem; decision: A failed reject records nothing; documents: Storing the metadata fails; lifecycle: A technical failure changes nothing and a repeat converges; lifecycle: A response that fails technically changes nothing; and 2 more |
| D34 | CDM ownership; nothing observable. |
| D35 | Terminology; scenarios use the glossary. |
| D36 | decision: An unknown offer; existence_check: A field is invalid or unknown; lifecycle: An invalid action request; offer_creation: A field has an invalid value or is unknown; offer_receipt: The UI backend offer has the decided fields; offer_receipt: A wrong hash or a forbidden status is refused by the Contract Manager; and 14 more |
| D37 | decision: The retired update operation answers 405 |
| D38 | offer_creation: Successful creation; offer_creation: A required field is missing; offer_creation: A field has an invalid value or is unknown; offer_creation: Terms outside the allow list are refused; provider_validation: A business check fails |
| D39 | decision: The Contract Manager signs after the accept |
| D40 | consumer_validation: A valid usage contract is finalised and stored; provider_signing: The Consumer confirmation makes the Provider side active; provider_signing: A confirmation before the Provider signed; provider_signing: The Consumer side does not finalise by status update; provider_signing: The signing is retried 3 times and issue can sign later; provider_validation: A valid offer is accepted, signed and waits for the Consumer; provider_signing: A confirmation while the Provider signing has not succeeded |
| D41 | consumer_validation: A technical error gives FAILED and a resubmission succeeds; consumer_validation: The wallet fails when the Consumer side stores; establishment_timeout: An establishment that does not progress is terminated; establishment_timeout: A finalised usage contract is not timed out; provider_signing: The connector terminates an open establishment; provider_signing: The signing is retried 3 times and issue can sign later; and 1 more |
| D42 | decision: A second accept or a reject while the first accept runs. The 60 s marker age is not tested.; decision: A second accept or a reject while the first accept runs |
| D43 | lifecycle: Requesting a revocation; lifecycle: A technical failure changes nothing and a repeat converges; lifecycle: A repeated messageId changes nothing; lifecycle: The same action on a later record version has a new messageId |
| D44 | lifecycle: Requesting a revocation; lifecycle: The counter-party sees the revocation request; lifecycle: The requester sees the response; lifecycle: The Consumer sees the suspension; lifecycle: The Provider sees the reactivation request; lifecycle: The Consumer sees the reactivation; and 4 more |
| D45 | Scope statement (no billing-triggered suspension). There is no trigger to call. |
| D46 | overview: Billing reads the active Provider-side usage contracts; overview: Billing reads suspended but not ended or pending usage contracts; overview: Billing does not read Consumer-side usage contracts; overview: An invalid agreements search; overview: An unknown body field in the agreements search; provider_signing: The agreement data carries the lifecycle status; overview: The agreements search is paged, sorted and filtered |
| D47 | provider_validation: A second usage contract for the same Consumer and resource is refused |
| D48 | offer_receipt: Only the connector key delivers offers |
| D49 | Versioning: info.version is in the OpenAPI file, not in the API. All calls use /v1. |
| D50 | offer_receipt: Only the connector key delivers offers; security_errors: An API key reaches only its caller's operations; statistics: A valid key without the statistics scope |
| D51 | notification: A rejected validation notifies the Consumer. The asyncapi.yaml file itself is not checked. |
| D52 | security_errors: Health needs no credentials and shows no details; security_errors: Health shows that the store is down; security_errors: No CORS headers |
| D53 | provider_signing: The signing is retried 3 times and issue can sign later; provider_signing: Issue on a record that is not ready; provider_signing: Issue with an invalid body; provider_signing: A valid issue body does not change what is signed |
| D54 | consumer_validation: The Consumer side serves the signed usage contract; decision: The user rejects through the UI backend; decision: The user accepts through the UI backend; provider_signing: The signed usage contract is stored and retrievable |
| D55 | offer_receipt: The UI backend offer has the decided fields; overview: The details carry the data and the human readable version; provider_signing: The agreement data carries the lifecycle status; statistics: The five establishment statuses are counted; lifecycle: A time with another offset is accepted |
| D56 | offer_receipt: The UI backend answers with the front end page |
| D57 | decision: The retired update operation answers 405; offer_creation: A path parameter is invalid; overview: Billing reads the active Provider-side usage contracts; provider_signing: The signed usage contract is stored and retrievable; security_errors: Another Accept type is refused |
| E1 | security_errors: Health needs no credentials and shows no details |
| E2 | decision: A user without a valid token cannot decide; overview: A caller without the right cannot open the overview; security_errors: An expired token is refused |
| E3 | offer_receipt: The UI backend accepts only the Contract Manager key on offer creation (the key allow list is D50) |
| E4 | documents: A supported document is stored and described; notification: A rejected validation notifies the Consumer |
| E5 | consumer_validation: A valid usage contract is finalised and stored; offer_timeout: A pending offer older than the timeout is terminated; offer_timeout: A recent offer is not terminated; provider_validation: A validity period inside the clock skew is accepted |
| E6 | consent: The details show the assertion and offer the update |
| E7 | existence_check: The correlation id and the trace context reach the connector; security_errors: The correlation id is echoed, also in problems; security_errors: A correlation id is generated when none is sent |
| E8 | Reuse record; nothing observable. |
| E9 | establishment_timeout: An establishment that does not progress is terminated; offer_receipt: The UI backend answers with the front end page |
| D58 | Replaced by D61. |
| D59 | decision: An open circuit breaker answers "unavailable" and changes nothing; existence_check: A failing connector notification is retried and undoes nothing. That a 4xx never opens the breaker is not tested: no stub mode answers 4xx. |
| D60 | existence_check: A method the path does not allow; offer_creation: An unsupported method; security_errors: The first problem in the decided order is answered; security_errors: An unknown path |
| D61 | existence_check: The body is not valid JSON; offer_creation: An unsupported or missing Content-Type; offer_receipt: The UI backend refuses another Content-Type; security_errors: Unreadable input never gives a server error |
| D62 | decision: A technical error leaves the offer open and the user can try again; lifecycle: A technical failure changes nothing and a repeat converges |
| D63 | decision: The retired update operation answers 405; security_errors: An unknown path |
| D64 | decision: An open circuit breaker answers "unavailable" and changes nothing; existence_check: A failing connector notification is retried and undoes nothing; provider_signing: Failed signing keeps FINALIZING and issue reports the error; decision: Failing notifications do not open the breaker of requests |
| D65 | lifecycle: Requesting a revocation. The refusal to start without the key is not testable over HTTP. |
| D66 | provider_validation: The Provider signs only its own claims; provider_validation: A claim that differs from the Provider's record is never signed |
| D67 | existence_check: A field is invalid or unknown; offer_creation: Successful creation |

## Quality targets (NFR-13)

| Target | Checked by |
|---|---|
| Q1 response time | `load/locustfile.py`: GET usage contract, offer, agreement; both list operations (size 20, after seeding 10,000 records); POST search, create, offer receipt; PUT verifications; PATCH accept. The stub latency of 50 ms is the stack's setting, not set by the load test. |
| Q2 throughput | Same load test: 20 requests per second, 70/30 mix, 10 minutes, error rate. The limit of 1 CPU and 1 GiB is the deployment's setting. |
| Q3 limits | documents: A document over 10 MiB is rejected; documents: A document of exactly 10 MiB is accepted; lifecycle: A reason at the limit is accepted and returned as given; offer_creation: humanReadable over 1 MiB; offer_creation: humanReadable of exactly 1 MiB; overview: An invalid query is refused; and 1 more |
| Q4 availability, recovery, backup | Not in this suite. The restore test is step 70. Availability over a month and graceful shutdown cannot be measured here. |
| Q5 design load and scaling | Load test (10,000 stored, 50 users, 20 requests per second). Horizontal scaling and the one-replica scheduler lock are not tested: the stack has one replica. |
| Q6 maintainability | Not black box. Measured by build tools. |
| Q7 observability | Partly: existence_check: The correlation id and the trace context reach the connector (correlation id and traceparent on connector calls). Prometheus metrics are not checked: no decision says how /actuator/prometheus is secured. |

## Regressions

The input set has no `regressions/` folder, so there are no `@REG-` scenarios.

## Open points and assumptions

- SIMPL-19934/AC1 says 200 "Finalized". D18 and D40 replace it with 201 FINALIZING on issue and FINALIZED only after the Consumer confirmation. The suite follows the decisions.
- D66 contradicts D16, D17 and D38: a claim that differs from the Provider's record gives FAILED with TECHNICAL_VALIDATION_ERROR (D66) or REJECTED with PAYLOAD_INTEGRITY_MISMATCH (the others). "provider_validation: A claim that differs from the Provider's record is never signed" accepts both until the owner decides.
- Uploaded documents: that the object is stored in MinIO, and that nothing is kept after a failure (D25, D33, SIMPL-28846 AC2, AC3, AC5), is not tested. The build profile gives no MinIO test credentials.
- Health: the status of each group is checked only where the answer carries it (D52 fixes no JSON shape).
- D60 says an unknown path gives 404. D63 says a path without a live operation gives 405. The suite reads D63 as about retired paths (PUT .../update, 405) and D60 as about unknown paths (/nothing/here, 404).
- D58 is marked replaced by D61, and E5 says 30 s breaker open time while D62 says 5 s. The suite follows D61 and D62.
- The stub journal format, the stubs' answers for unknown credential ids and the subject of the issued VC are assumptions (see README).
- `CONSENT_UI_URL` and `CONTRACT_UI_FRONTEND_URL` are not in `tests.environment`; defaults are used. Please add them to the build profile.
- The signed-VC notification payload is read either as the VC or as `{credential: VC}`; D13 fixes only the second notification (D39).
- The expired-token scenario waits 125 s, to allow a 60 s clock skew in token validation that no decision mentions.
- "Automatic signing retries are used up" expects 4 wallet store attempts within 22 s (D41, D64). The establishment timeout (30 s) leaves little room for the following issue call. A failure there may be timing, not a defect.
