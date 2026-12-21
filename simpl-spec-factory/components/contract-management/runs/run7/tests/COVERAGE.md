# Coverage

## Acceptance criteria

| Criterion | Scenarios, or why none |
|---|---|
| SIMPL-19824/AC1 | existence_check: No active usage contract is found and establishment continues<br>existence_check: An active usage contract counts only for the same Consumer and the same resource<br>existence_check: An optional filter that does not match leaves the active usage contract out<br>existence_check: A usage contract that is not active does not count<br>(+4 more) |
| SIMPL-19824/AC2 | existence_check: An active usage contract for the same Consumer and resource stops the establishment |
| SIMPL-19824/AC3 | existence_check: A missing or invalid parameter gives 400 and stores nothing<br>existence_check: An invalid contract negotiation id in the path gives 400<br>existence_check: A body that cannot be read is refused and nothing is stored |
| SIMPL-19824/AC4 | existence_check: A missing or wrong API key gives 401 and stores nothing |
| SIMPL-19824/AC5 | existence_check: A method that the path does not allow gives 405 |
| SIMPL-19824/AC6 | store_down: A system error gives 500 with a safe problem body |
| SIMPL-19829/AC1 | offer_creation: A valid request creates the offer and sends it to the connector<br>offer_creation: The optional fields may be left out |
| SIMPL-19829/AC2 | offer_creation: A missing or invalid field gives 400 and creates no offer<br>offer_creation: A missing contract negotiation id gives 400<br>offer_creation: Terms with content outside the allow list are refused<br>offer_creation: An invalid contract definition id in the path gives 400 |
| SIMPL-19829/AC3 | offer_creation: A missing or wrong API key creates no offer |
| SIMPL-19829/AC4 | offer_creation: An unsupported method gives 405 |
| SIMPL-19829/AC5 | offer_creation: An unsupported or missing Content-Type gives 415 |
| SIMPL-19829/AC6 | store_down: A system error gives 500 with a safe problem body |
| SIMPL-19927/AC1 | consumer_validation: A valid signed usage contract is validated, stored and confirmed |
| SIMPL-19927/AC2 | consumer_validation: A wallet failure after validation gives the storage message |
| SIMPL-19927/AC3 | consumer_validation: A wallet failure after validation gives the storage message |
| SIMPL-19927/AC4 | consumer_validation: A wallet failure after validation gives the storage message |
| SIMPL-19933/AC1 | provider_validation: A valid signed offer is validated asynchronously and the result is persisted<br>provider_validation: A validity period within the clock skew or without an end passes |
| SIMPL-19933/AC2 | provider_validation: A failing business check rejects the offer |
| SIMPL-19933/AC3 | provider_validation: A failing business check rejects the offer |
| SIMPL-19933/AC4 | provider_validation: A failing business check rejects the offer |
| SIMPL-19933/AC5 | provider_validation: A failing business check rejects the offer |
| SIMPL-19933/AC6 | provider_validation: A failing business check rejects the offer<br>provider_validation: A body without a required member gives 400 and changes nothing |
| SIMPL-19933/AC7 | provider_validation: The same signed offer received again is refused and changes nothing |
| SIMPL-19933/AC8 | provider_validation: A technical error gives FAILED and the offer can be submitted again<br>provider_validation: A Signer Service that cannot decide gives FAILED |
| SIMPL-19933/AC9 | provider_validation: Missing contract offer data rejects the offer (@wip) |
| SIMPL-19933/AC10 | provider_validation: A valid signed offer is validated asynchronously and the result is persisted |
| SIMPL-19934/AC1 | provider_signing: A successful validation makes the Provider sign automatically<br>provider_signing: The Consumer confirmation makes the Provider side active<br>provider_signing: The signing operation refuses a usage contract that is signed already |
| SIMPL-19934/AC2 | provider_signing: A system error during signing gives 500 and signing can be repeated |
| SIMPL-19938/AC1.2 | provider_signing: The signed usage contract is stored in the wallet and retrievable<br>provider_signing: The stored usage contract needs an API key<br>provider_signing: There is no file before the usage contract is signed |
| SIMPL-19938/AC2.2 | provider_signing: A wallet failure at the Provider gives the storage message |
| SIMPL-19938/AC3.2 | provider_signing: A wallet failure at the Provider gives the storage message |
| SIMPL-19938/AC4.2 | provider_signing: A wallet failure at the Provider gives the storage message |
| SIMPL-21924/AC1 | none: Catalogue UI, not this component (D1) |
| SIMPL-21924/AC2 | consumer_offer: The Consumer side holds a pending usage contract once the offer arrives |
| SIMPL-21924/AC3 | none: Catalogue UI and connector access policies (D1) |
| SIMPL-21924/AC4 | none: Catalogue UI message (D1); the backend check behind it is SIMPL-19824/AC2 |
| SIMPL-21928/AC1 | accept_reject: Accept on the Contract Manager signs on the Consumer side |
| SIMPL-21928/AC2 | accept_reject: Accept on the Contract Manager signs on the Consumer side |
| SIMPL-21928/AC3 | accept_reject: The Contract Manager refuses the decision without a valid key<br>accept_reject: A user who may not sign is refused and nothing is signed |
| SIMPL-21928/AC4 | accept_reject: A technical error leaves the offer pending and the user can try again |
| SIMPL-21948/AC1 | consumer_validation: A valid signed usage contract is validated, stored and confirmed |
| SIMPL-21948/AC2 | consumer_validation: A failing business check rejects the signed usage contract |
| SIMPL-21948/AC3 | consumer_validation: A failing business check rejects the signed usage contract |
| SIMPL-21948/AC4 | consumer_validation: A failing business check rejects the signed usage contract |
| SIMPL-21948/AC5 | consumer_validation: A failing business check rejects the signed usage contract |
| SIMPL-21948/AC6 | consumer_validation: A failing business check rejects the signed usage contract |
| SIMPL-21948/AC7 | consumer_validation: The same signed usage contract received again is refused |
| SIMPL-21948/AC8 | consumer_validation: A technical error gives FAILED and the contract can be submitted again |
| SIMPL-21948/AC9 | consumer_validation: Missing data on the Consumer side rejects the signed usage contract |
| SIMPL-21948/AC10 | consumer_validation: A valid signed usage contract is validated, stored and confirmed |
| SIMPL-21966/AC1 | notification: A rejected validation publishes an email notification for the Consumer<br>notification: A payload mismatch also notifies, and only once |
| SIMPL-21966/AC2 | notification: A rejected validation publishes an email notification for the Consumer |
| SIMPL-21966/AC3 | notification: Without an email address nothing is published<br>notification: A failing participant directory publishes nothing and keeps the result |
| SIMPL-21966/AC4 | notification: A rejected validation publishes an email notification for the Consumer |
| SIMPL-21966/AC5 | notification: A failed hand-over to the broker is logged and does not change the result (@wip) |
| SIMPL-21966/AC6 | none: design constraint, checked by review (D1, D20) |
| SIMPL-28846/AC1 | upload: A valid document is stored and its metadata returned<br>upload: A document of exactly 10 MiB is accepted |
| SIMPL-28846/AC2 | upload: A valid document is stored and its metadata returned |
| SIMPL-28846/AC3 | upload: An invalid document is rejected with a clear error<br>upload: An upload without a file part gives 400 |
| SIMPL-28846/AC4 | store_down: A system error gives 500 with a safe problem body |
| SIMPL-28846/AC5 | upload: A storage failure is reported and nothing is returned (@wip) |
| SIMPL-28846/AC6 | upload: The same content uploaded again is a new document |
| SIMPL-30959/AC1 | overview: The overview shows each usage contract with the listed fields<br>overview: A usage contract that is still being established is listed<br>overview: Each filter finds the usage contract<br>overview: The name filters are contains and ignore case on their own<br>(+4 more) |
| SIMPL-30959/AC2 | overview: A filter without a match gives an empty overview |
| SIMPL-30959/AC3 | overview: A user without the role cannot read the overview |
| SIMPL-30960/AC1 | accept_reject: A pending offer can be accepted or rejected from the details<br>consumer_offer: The offer of the Contract UI backend has the schema field names<br>overview: The details show the selected usage contract and lead back to the overview<br>overview: Unknown details give 404 |
| SIMPL-31047/AC1 | consent: The status is shown and the user gets the address of the consent manager |
| SIMPL-31047/AC2 | consent: The status is shown and the user gets the address of the consent manager |
| SIMPL-31047/AC3 | consent: A change in the consent manager shows on the next read |
| SIMPL-31047/AC4 | consent: Without a consent assertion there is nothing to update |
| SIMPL-31053/AC1 | lifecycle_revocation: An active usage contract can be asked to be revoked |
| SIMPL-31053/AC2 | lifecycle_revocation: Revocation is not offered for a usage contract that is not active |
| SIMPL-31053/AC3 | lifecycle_revocation: A revocation request with a reason is recorded and forwarded |
| SIMPL-31053/AC4 | lifecycle_revocation: A missing or invalid reason changes nothing |
| SIMPL-31053/AC5 | lifecycle_revocation: The counter-party sees a pending revocation |
| SIMPL-31053/AC6 | lifecycle_revocation: A technical failure shows an error and changes nothing |
| SIMPL-31053/AC7 | lifecycle_revocation: A user without the right role cannot act |
| SIMPL-31076/AC1 | lifecycle_revocation: A pending revocation can be answered |
| SIMPL-31076/AC2 | lifecycle_revocation: Accepting a revocation revokes and tells the counter-party |
| SIMPL-31076/AC3 | lifecycle_revocation: Rejecting a revocation keeps the usage contract active |
| SIMPL-31076/AC4 | lifecycle_revocation: The requester sees the answer of the counter-party |
| SIMPL-31076/AC5 | lifecycle_revocation: The requester sees the answer of the counter-party |
| SIMPL-31076/AC6 | lifecycle_revocation: A rejection without a reason changes nothing |
| SIMPL-31076/AC7 | lifecycle_revocation: There is nothing to answer unless a revocation is pending |
| SIMPL-31076/AC8 | lifecycle_revocation: A technical failure shows an error and changes nothing |
| SIMPL-31076/AC9 | lifecycle_revocation: A user without the right role cannot act |
| SIMPL-31115/AC1 | lifecycle_suspension: The Provider suspends an active usage contract with a reason |
| SIMPL-31115/AC2 | lifecycle_suspension: The Provider suspends an active usage contract with a reason |
| SIMPL-31115/AC3 | lifecycle_suspension: The Consumer sees the suspension and consumption is not allowed |
| SIMPL-31115/AC4 | lifecycle_suspension: An action without a reason changes nothing |
| SIMPL-31115/AC5 | lifecycle_suspension: Suspension is not possible unless the usage contract is active with nothing open |
| SIMPL-31115/AC6 | lifecycle_suspension: A technical failure changes nothing |
| SIMPL-31115/AC7 | lifecycle_suspension: A user without the right role cannot act |
| SIMPL-31116/AC1 | lifecycle_suspension: The Consumer requests the reactivation of a suspended usage contract |
| SIMPL-31116/AC2 | lifecycle_suspension: The Consumer requests the reactivation of a suspended usage contract |
| SIMPL-31116/AC3 | lifecycle_suspension: The Provider sees the reactivation request |
| SIMPL-31116/AC4 | lifecycle_suspension: An action without a reason changes nothing |
| SIMPL-31116/AC5 | lifecycle_suspension: Reactivation can only be requested for a suspended usage contract |
| SIMPL-31116/AC6 | lifecycle_suspension: A technical failure changes nothing |
| SIMPL-31116/AC7 | lifecycle_suspension: A user without the right role cannot act |
| SIMPL-31117/AC1 | lifecycle_suspension: The Provider reactivates a suspended usage contract |
| SIMPL-31117/AC2 | lifecycle_suspension: The Provider reactivates a suspended usage contract |
| SIMPL-31117/AC3 | lifecycle_suspension: The Consumer sees the reactivation |
| SIMPL-31117/AC4 | lifecycle_suspension: Reactivation is not possible unless the usage contract is suspended |
| SIMPL-31117/AC5 | lifecycle_suspension: A technical failure changes nothing |
| SIMPL-31117/AC6 | lifecycle_suspension: A user without the right role cannot act |
| SIMPL-31118/AC1 | lifecycle_suspension: The Provider terminates an agreed usage contract with a reason |
| SIMPL-31118/AC2 | lifecycle_suspension: The Provider terminates an agreed usage contract with a reason |
| SIMPL-31118/AC3 | lifecycle_suspension: The Consumer sees the termination and consumption is not allowed |
| SIMPL-31118/AC4 | lifecycle_suspension: An action without a reason changes nothing |
| SIMPL-31118/AC5 | lifecycle_suspension: A pending, revoked or terminated usage contract cannot be terminated |
| SIMPL-31118/AC6 | lifecycle_suspension: A technical failure changes nothing |
| SIMPL-31118/AC7 | lifecycle_suspension: A user without the right role cannot act |
| SIMPL-32505/AC1 | accept_reject: A pending offer can be accepted or rejected from the details |
| SIMPL-32505/AC2 | accept_reject: Accept through the Contract UI backend shows Accepted while Pending |
| SIMPL-32505/AC3 | accept_reject: No accept is offered once the offer is decided or the usage contract is agreed |
| SIMPL-32505/AC4 | accept_reject: A technical error leaves the offer pending and the user can try again |
| SIMPL-34633/AC1 | statistics: The counts are grouped by the five establishment statuses<br>statistics: A finalised usage contract is counted as FINALIZED |
| SIMPL-34633/AC2 | statistics: A missing or invalid key gives 401 |
| SIMPL-34633/AC3 | statistics: A valid key without the statistics scope gives 403 |
| SIMPL-34633/AC4 | store_down: A system error gives 500 with a safe problem body |
| SIMPL-35660/AC1 | accept_reject: Accept on the Contract Manager signs on the Consumer side<br>accept_reject: Accept through the Contract UI backend shows Accepted while Pending |
| SIMPL-35660/AC2 | accept_reject: The Contract Manager refuses the decision without a valid key |
| SIMPL-35660/AC3 | accept_reject: Reject signs nothing and tells the connector<br>accept_reject: Reject through the Contract UI backend shows Rejected |
| SIMPL-35692/AC1 | offer_timeout: A pending offer older than the timeout is terminated and shown as Terminated |
| SIMPL-35692/AC2 | offer_timeout: A recent offer is not terminated by a scheduler run |
| SIMPL-35692/AC3 | offer_timeout: An accepted offer older than the timeout is not changed |
| SIMPL-35692/AC4 | offer_timeout: A pending offer older than the timeout is terminated and shown as Terminated |
| SIMPL-35994/AC1 | none: Catalogue UI and connector (D1) |
| SIMPL-35994/AC2 | none: Catalogue UI and connector (D1) |
| SIMPL-35994/AC3 | consumer_validation: A valid signed usage contract is validated, stored and confirmed |
| SIMPL-35994/AC4 | consumer_validation: A failing business check rejects the signed usage contract |
| SIMPL-35994/AC5 | consumer_validation: A failing business check rejects the signed usage contract |
| SIMPL-35994/AC6 | consumer_validation: A failing business check rejects the signed usage contract |
| SIMPL-35994/AC7 | consumer_validation: A failing business check rejects the signed usage contract |
| SIMPL-35994/AC8 | consumer_validation: A failing business check rejects the signed usage contract |
| SIMPL-35994/AC9 | consumer_validation: The same signed usage contract received again is refused |
| SIMPL-35994/AC10 | consumer_validation: A technical error gives FAILED and the contract can be submitted again |
| SIMPL-35994/AC11 | consumer_validation: Missing data on the Consumer side rejects the signed usage contract |
| SIMPL-35994/AC12 | consumer_validation: A valid signed usage contract is validated, stored and confirmed |
| SIMPL-35994/AC13 | none: gateway 502 and trust removal (D1) |

Struck criteria (5) are not requirements.

Notes: "logged" and "traceable in logs" parts of criteria cannot be seen from outside and are not checked.
UI criteria are checked as data plus availableActions (D1). "Request an alternative location" is not built (D19).
SIMPL-19933/AC9, SIMPL-21966/AC5 and SIMPL-28846/AC5 have only @wip scenarios (reasons below).

## Decisions

| Decision | Scenarios, or why none |
|---|---|
| D1 | consumer_offer: The Consumer side holds a pending usage contract once the offer arrives<br>consumer_validation: A valid signed usage contract is validated, stored and confirmed<br>consumer_validation: A failing business check rejects the signed usage contract |
| D2 | none: identity and parts: used by every scenario (contractNegotiationId as key, side field) |
| D3 | accept_reject: Reject through the Contract UI backend shows Rejected<br>accept_reject: When the Contract Manager decided already, the UI backend answers 409 and keeps its copy<br>offer_timeout: A failed rejection keeps the offer pending and a later run tries again |
| D4 | offer_creation: A valid request creates the offer and sends it to the connector |
| D5 | consumer_offer: The Consumer side holds a pending usage contract once the offer arrives<br>lifecycle_revocation: The counter-party sees a pending revocation<br>overview: The overview shows each usage contract with the listed fields |
| D6 | consumer_validation: On the Consumer side the status FINALIZED is only a confirmation<br>consumer_validation: The connector can terminate a Consumer side establishment<br>existence_check: An active usage contract for the same Consumer and resource stops the establishment<br>offer_creation: A usage contract that is terminated or past CREATED cannot get an offer<br>(+3 more) |
| D7 | lifecycle_messages: A message that the state does not allow gives 409<br>lifecycle_revocation: An active usage contract can be asked to be revoked<br>lifecycle_revocation: Revocation is not offered for a usage contract that is not active<br>lifecycle_revocation: A revocation request with a reason is recorded and forwarded<br>(+17 more) |
| D8 | accept_reject: Accept through the Contract UI backend shows Accepted while Pending<br>accept_reject: Reject signs nothing and tells the connector |
| D9 | consumer_offer: The offer of the Contract UI backend has the schema field names<br>consumer_offer: An invalid offer is refused and nothing is stored<br>offer_creation: A valid request creates the offer and sends it to the connector |
| D10 | accept_reject: Accept on the Contract Manager signs on the Consumer side<br>billing_reads: The agreement data carries the status, the lifecycle status and UTC dates<br>consumer_validation: A valid signed usage contract is validated, stored and confirmed<br>provider_signing: The signed usage contract is stored in the wallet and retrievable |
| D11 | billing_reads: The agreement search finds active Provider-side usage contracts<br>existence_check: No active usage contract is found and establishment continues<br>existence_check: An active usage contract for the same Consumer and resource stops the establishment<br>existence_check: An active usage contract counts only for the same Consumer and the same resource<br>(+7 more) |
| D12 | consumer_offer: The Consumer side holds a pending usage contract once the offer arrives<br>consumer_offer: The offer of the Contract UI backend has the schema field names<br>consumer_offer: A second offer for the same negotiation gives 409<br>consumer_offer: The Contract UI backend answers 201 with the front end page only<br>(+9 more) |
| D13 | accept_reject: Accept on the Contract Manager signs on the Consumer side<br>existence_check: No active usage contract is found and establishment continues<br>existence_check: An active usage contract for the same Consumer and resource stops the establishment<br>existence_check: A failing connector does not undo the check and the notification is retried<br>(+5 more) |
| D14 | accept_reject: Accept on the Contract Manager signs on the Consumer side<br>accept_reject: A pending offer can be accepted or rejected from the details<br>accept_reject: Accept through the Contract UI backend shows Accepted while Pending<br>accept_reject: Reject signs nothing and tells the connector<br>(+7 more) |
| D15 | offer_timeout: A pending offer older than the timeout is terminated and shown as Terminated<br>offer_timeout: A recent offer is not terminated by a scheduler run<br>offer_timeout: An accepted offer older than the timeout is not changed<br>offer_timeout: A failed rejection keeps the offer pending and a later run tries again |
| D16 | consumer_validation: A valid signed usage contract is validated, stored and confirmed<br>consumer_validation: A failing business check rejects the signed usage contract<br>consumer_validation: The same signed usage contract received again is refused<br>consumer_validation: A technical error gives FAILED and the contract can be submitted again<br>(+10 more) |
| D17 | consumer_validation: A valid signed usage contract is validated, stored and confirmed<br>consumer_validation: A failing business check rejects the signed usage contract<br>consumer_validation: Missing data on the Consumer side rejects the signed usage contract<br>provider_validation: A valid signed offer is validated asynchronously and the result is persisted<br>(+4 more) |
| D18 | provider_signing: A successful validation makes the Provider sign automatically<br>provider_signing: The signing operation refuses a usage contract that is signed already<br>provider_signing: The signing operation refuses a usage contract that is not validated<br>provider_signing: The signing operation gives 404 for an unknown agreement<br>(+2 more) |
| D19 | accept_reject: A wallet failure during accept names the problem and records nothing<br>consumer_validation: A valid signed usage contract is validated, stored and confirmed<br>consumer_validation: A wallet failure after validation gives the storage message<br>provider_signing: The signed usage contract is stored in the wallet and retrievable<br>(+3 more) |
| D20 | notification: A rejected validation publishes an email notification for the Consumer<br>notification: A payload mismatch also notifies, and only once<br>notification: Without an email address nothing is published<br>notification: A failing participant directory publishes nothing and keeps the result<br>(+4 more) |
| D21 | accept_reject: A pending offer can be accepted or rejected from the details<br>accept_reject: No accept is offered once the offer is decided or the usage contract is agreed<br>consent: A Consumer-side usage contract shows no consent assertion<br>lifecycle_revocation: An active usage contract can be asked to be revoked<br>(+15 more) |
| D22 | billing_reads: The agreement data carries the status, the lifecycle status and UTC dates<br>lifecycle_messages: A repeated message id changes nothing and answers 200<br>lifecycle_messages: A message that the state does not allow gives 409<br>lifecycle_messages: A message for an unknown negotiation gives 404<br>(+19 more) |
| D23 | consent: The status is shown and the user gets the address of the consent manager<br>consent: A change in the consent manager shows on the next read<br>consent: Without a consent assertion there is nothing to update<br>consent: The details are served when Consent Management is down<br>(+1 more) |
| D24 | statistics: The counts are grouped by the five establishment statuses<br>statistics: A finalised usage contract is counted as FINALIZED<br>statistics: A missing or invalid key gives 401<br>statistics: A valid key without the statistics scope gives 403 |
| D25 | upload: A valid document is stored and its metadata returned<br>upload: A document of exactly 10 MiB is accepted<br>upload: An invalid document is rejected with a clear error<br>upload: An upload without a file part gives 400<br>(+5 more) |
| D26 | accept_reject: The Contract Manager refuses the decision without a valid key<br>accept_reject: A user who may not sign is refused and nothing is signed<br>existence_check: A missing or wrong API key gives 401 and stores nothing<br>lifecycle_revocation: A user without the right role cannot act<br>(+13 more) |
| D27 | existence_check: A missing or invalid parameter gives 400 and stores nothing<br>existence_check: A missing or wrong API key gives 401 and stores nothing<br>existence_check: A method that the path does not allow gives 405<br>offer_creation: A missing or invalid field gives 400 and creates no offer<br>(+3 more) |
| D28 | none: replaced by D60 |
| D29 | offer_creation: An unsupported or missing Content-Type gives 415<br>security: An Accept header that cannot be served gives 406<br>security: A wrong Content-Type gives 415<br>upload: An upload that is not multipart gives 415 |
| D30 | consumer_offer: An invalid offer is refused and nothing is stored<br>consumer_offer: Content outside the allow list is refused, even with a matching hash<br>consumer_offer: All allowed elements and attributes are accepted and stored unchanged<br>consumer_offer: The Contract UI backend refuses a hash that does not match<br>(+4 more) |
| D31 | billing_reads: The second page of the agreement search holds the next agreement<br>billing_reads: The agreement search is paged and sorted<br>billing_reads: Invalid paging gives 400<br>consumer_offer: A second offer for the same negotiation gives 409<br>(+18 more) |
| D32 | accept_reject: A technical error leaves the offer pending and the user can try again<br>consent: The details are served when Consent Management is down<br>existence_check: A failing connector does not undo the check and the notification is retried<br>lifecycle_messages: A repeat after a failure sends the same message id and the parties converge<br>(+4 more) |
| D33 | accept_reject: A technical error leaves the offer pending and the user can try again<br>consumer_offer: When the Contract UI backend fails, nothing is stored and the answer is 500 (@wip)<br>lifecycle_revocation: A technical failure shows an error and changes nothing<br>offer_timeout: A failed rejection keeps the offer pending and a later run tries again<br>(+3 more) |
| D34 | none: CDM housekeeping, nothing to observe |
| D35 | none: terms only |
| D36 | billing_reads: An unknown agreement gives 404<br>billing_reads: An agreement id that is not a UUID gives 400<br>consumer_offer: An invalid offer is refused and nothing is stored<br>consumer_offer: The Contract UI backend refuses a hash that does not match<br>(+13 more) |
| D37 | security: The retired update operation answers 405 to every authenticated caller<br>security: The retired update operation without credentials gives 401 |
| D38 | offer_creation: A valid request creates the offer and sends it to the connector<br>offer_creation: A missing or invalid field gives 400 and creates no offer<br>offer_creation: Terms with content outside the allow list are refused<br>provider_validation: A failing business check rejects the offer |
| D39 | accept_reject: Accept on the Contract Manager signs on the Consumer side |
| D40 | consumer_validation: A valid signed usage contract is validated, stored and confirmed<br>consumer_validation: On the Consumer side the status FINALIZED is only a confirmation<br>consumer_validation: The connector can terminate a Consumer side establishment<br>provider_signing: A successful validation makes the Provider sign automatically<br>(+5 more) |
| D41 | consumer_validation: A technical error gives FAILED and the contract can be submitted again<br>consumer_validation: An establishment that does not progress is terminated<br>provider_signing: The connector terminates an establishment that has not finished<br>provider_signing: A system error during signing gives 500 and signing can be repeated<br>(+1 more) |
| D42 | accept_reject: A technical error leaves the offer pending and the user can try again<br>accept_reject: A second decision while an accept runs gives 409 |
| D43 | lifecycle_messages: A repeat after a failure sends the same message id and the parties converge |
| D44 | consumer_offer: The counter-party id of the test environment is accepted as consumer id (@wip)<br>lifecycle_messages: A repeated message id changes nothing and answers 200<br>lifecycle_messages: A sender that is not the counter-party is refused<br>lifecycle_messages: The sender role must be allowed to take the action<br>(+2 more) |
| D45 | none: scope statement; the lifecycle scenarios cover D7 and D22 |
| D46 | billing_reads: The agreement search finds active Provider-side usage contracts<br>billing_reads: Every filter of the agreement search must match<br>billing_reads: The second page of the agreement search holds the next agreement<br>billing_reads: The agreement search leaves out usage contracts that are not active<br>(+3 more) |
| D47 | provider_validation: A second usage contract for the same Consumer and resource is rejected before signing<br>provider_validation: A usage contract for another Consumer or another resource does not block<br>provider_validation: A signed but unconfirmed usage contract also blocks a second one |
| D48 | none: process reading; D50 scenarios cover who may deliver an offer |
| D49 | none: version number of the OpenAPI file; no operation serves it |
| D50 | security: An API key reaches only the operations of its caller<br>statistics: A valid key without the statistics scope gives 403 |
| D51 | notification: A rejected validation publishes an email notification for the Consumer |
| D52 | security: Health is public, shows no details and sends no CORS headers<br>security: No operation sends CORS headers |
| D53 | provider_signing: The signing operation refuses a usage contract that is not validated<br>provider_signing: An invalid body of the signing operation gives 400<br>provider_signing: A system error during signing gives 500 and signing can be repeated |
| D54 | accept_reject: Accept through the Contract UI backend shows Accepted while Pending<br>accept_reject: Reject signs nothing and tells the connector<br>accept_reject: Reject through the Contract UI backend shows Rejected<br>provider_signing: The signed usage contract is stored in the wallet and retrievable |
| D55 | billing_reads: The agreement data carries the status, the lifecycle status and UTC dates<br>consumer_offer: The offer of the Contract UI backend has the schema field names<br>lifecycle_messages: A date with another offset is accepted and answered in UTC<br>statistics: The counts are grouped by the five establishment statuses |
| D56 | consumer_offer: The Contract UI backend answers 201 with the front end page only |
| D57 | offer_creation: An invalid contract definition id in the path gives 400<br>provider_signing: The signing operation refuses a usage contract that is signed already<br>security: The retired update operation answers 405 to every authenticated caller |
| D58 | none: replaced by D61 |
| D59 | lifecycle_messages: A repeat after a failure sends the same message id and the parties converge |
| D60 | existence_check: A method that the path does not allow gives 405<br>offer_creation: An unsupported method gives 405<br>security: The first problem in the order of checks is answered<br>security: A method that is not declared is answered before the Accept header<br>(+3 more) |
| D61 | existence_check: A body that cannot be read is refused and nothing is stored<br>offer_creation: An unsupported or missing Content-Type gives 415<br>security: A wrong Content-Type gives 415 |
| D62 | lifecycle_messages: A repeat after a failure sends the same message id and the parties converge |
| D63 | security: An unknown path gives 404 to a caller with credentials and 401 without<br>security: The retired update operation answers 405 to every authenticated caller<br>security: The retired update operation without credentials gives 401 |
| E1 | security: Health is public, shows no details and sends no CORS headers |
| E2 | security: An expired token gives 401 |
| E3 | none: keys used everywhere; see the D50 scenarios |
| E4 | none: stores and broker: see the Kafka, upload and store-down scenarios |
| E5 | consumer_validation: A valid signed usage contract is validated, stored and confirmed<br>offer_timeout: A pending offer older than the timeout is terminated and shown as Terminated<br>offer_timeout: A recent offer is not terminated by a scheduler run<br>offer_timeout: An accepted offer older than the timeout is not changed<br>(+2 more) |
| E6 | none: the stubs are used by the suite, not tested |
| E7 | existence_check: The correlation id and the trace context reach the connector<br>notification: A rejected validation publishes an email notification for the Consumer<br>security: A given correlation id is returned in the header and in the problem<br>security: A missing or invalid correlation id is replaced |
| E8 | none: reuse record, nothing to observe |
| E9 | consumer_offer: The Contract UI backend answers 201 with the front end page only<br>consumer_offer: The counter-party id of the test environment is accepted as consumer id (@wip)<br>consumer_validation: An establishment that does not progress is terminated |

## Quality targets (NFR-13)

| Target | Check |
|---|---|
| Q1 response time | load test: one task per operation, p95 against the targets in reports/load.json |
| Q2 throughput | load test: 50 users, 20 requests per second, 70/30, 10 minutes, error rate. The CPU and memory of a replica are the stack's job |
| Q3 limits | scenarios tagged @Q3 and @D31 (page size, reason, humanReadable, JSON body, upload). Container and pool limits: review |
| Q4 availability, backup | health scenarios only; restore test and graceful shutdown belong to step 70 |
| Q5 design load | load test with 10,000 stored usage contracts; scaling and the scheduler lock across replicas need two replicas (not in the stack) |
| Q6 maintainability | build metrics, not black box |
| Q7 observability | correlation id and traceparent scenarios (@Q7, @E7). Metrics at /actuator/prometheus: none, the decisions do not say where it is served or who may call it |

## @wip scenarios and questions

- SIMPL-19933/AC9: a Provider-side record always has all data (D12, D38). How can "missing contract offer data" be set up?
- SIMPL-21966/AC5: no environment setting makes the broker fail for one scenario; the log line is not visible.
- SIMPL-28846/AC5: no environment setting makes the object store fail.
- D12 "UI backend call fails": no setting makes the Contract UI backend fail.
- E9 against D11 and D12: the id did:web:participant.counterparty.test has dots, the id pattern has none. The suite uses ids without dots elsewhere.
- There is no regression register in the input, so there are no regression scenarios.
- SIMPL-31115/AC3 and 31118/AC3: "Start consumption" is not an action of this component; checked as lifecycleStatus (D22).
