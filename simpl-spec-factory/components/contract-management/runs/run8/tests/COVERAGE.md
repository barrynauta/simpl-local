# Coverage

Built from the feature tags. Scenario names are grouped by feature file. A Scenario Outline counts once.

## Acceptance criteria

| Criterion | Scenarios, or why none |
|---|---|
| SIMPL-19824/AC1 | *existence_check*: No active usage contract exists; An ended usage contract does not count as active; A repeated check leaves an existing record as it is; The optional providerId filter is accepted; Participant ids with dots and up to 256 characters are accepted; An active contract of another Consumer or another resource does not count; An unfinished usage contract does not count as active; A finalized usage contract does not count against its own negotiation; A filter that does not match the active contract excludes it |
| SIMPL-19824/AC2 | *existence_check*: A finalized usage contract exists for the Consumer and resource; A suspended usage contract still counts as active; The three optional filters that match the active contract find it |
| SIMPL-19824/AC3 | *existence_check*: Missing or invalid parameters are refused and nothing is stored; An invalid negotiation id in the path is refused |
| SIMPL-19824/AC4 | *existence_check*: No or a wrong API key gives 401 |
| SIMPL-19824/AC5 | *existence_check*: A method that is not allowed gives 405 |
| SIMPL-19824/AC6 | *existence_check*: A backend without its store answers 500 to the existence check (@store-down) |
| SIMPL-19829/AC1 | *offer_creation*: Successful creation and hand-over to the connector; Creation after the existence check moves the record to CREATED; Optional fields can be left out and are then absent; A human-readable version of exactly 1 MiB is accepted; Allowed elements and attributes are accepted; A failing connector notification is retried three times and undoes nothing |
| SIMPL-19829/AC2 | *offer_creation*: Invalid content is refused and nothing is stored; HTML outside the allow list is refused, not cleaned; An agreement id that is not a UUID is refused; An agreement id already in use gives 409 |
| SIMPL-19829/AC3 | *offer_creation*: No or a wrong API key gives 401 and creates nothing |
| SIMPL-19829/AC4 | *offer_creation*: An unsupported method gives 405 and creates nothing |
| SIMPL-19829/AC5 | *offer_creation*: An unsupported or missing Content-Type gives 415 and creates nothing |
| SIMPL-19829/AC6 | *offer_creation*: A backend without its store answers 500 to create (@store-down) |
| SIMPL-19927/AC1 | *validation_consumer*: A valid signed usage contract is stored and finalized |
| SIMPL-19927/AC2 | *validation_consumer*: A wallet failure after validation can be retried |
| SIMPL-19927/AC3 | *validation_consumer*: A wallet failure after validation can be retried |
| SIMPL-19927/AC4 | *validation_consumer*: A wallet failure after validation can be retried |
| SIMPL-19933/AC1 | *validation_provider*: Validation is asynchronous and successful; Acceptable variants pass; A credential with further top-level members stays open and passes |
| SIMPL-19933/AC2 | *validation_provider*: A failed business check rejects the offer and ends the negotiation |
| SIMPL-19933/AC3 | *validation_provider*: A payload that differs from the stored offer is not signed |
| SIMPL-19933/AC4 | *validation_provider*: A failed business check rejects the offer and ends the negotiation |
| SIMPL-19933/AC5 | *validation_provider*: A failed business check rejects the offer and ends the negotiation |
| SIMPL-19933/AC6 | *validation_provider*: A failed business check rejects the offer and ends the negotiation; A body that is not a credential is refused at once; A JSON array instead of a credential is refused |
| SIMPL-19933/AC7 | *validation_provider*: A repeated submission after a final result gives 409 and changes nothing; A submission while the validation is running gives 409 |
| SIMPL-19933/AC8 | *validation_provider*: A technical error gives FAILED and the credential can be sent again; An indeterminate signature gives FAILED |
| SIMPL-19933/AC9 | None. Provider side: the stored data of a created offer is complete by construction (D12 makes the four ids mandatory), so no HTTP call can leave it missing. The Consumer-side case is the @wip scenario of SIMPL-21948 AC9 and SIMPL-35994 AC11. |
| SIMPL-19933/AC10 | *validation_provider*: Validation is asynchronous and successful |
| SIMPL-19934/AC1 | *provider_signing*: The Provider signs automatically after a successful validation; The Consumer confirmation finalizes the Provider side; Issue is refused when the record is not ready; Issue signs a record whose automatic signing failed |
| SIMPL-19934/AC2 | *provider_signing*: A signing service error answers 500 with an error reference; A failing automatic signing is tried four times |
| SIMPL-19938/AC1.2 | *provider_signing*: The Provider signs automatically after a successful validation; The signed usage contract is retrievable as soon as it is signed; There is no file before the Provider signed; Access to the file needs the connector's key |
| SIMPL-19938/AC2.2 | *provider_signing*: A wallet failure names the storage problem |
| SIMPL-19938/AC3.2 | *provider_signing*: A wallet failure names the storage problem |
| SIMPL-19938/AC4.2 | *provider_signing*: A wallet failure names the storage problem |
| SIMPL-21924/AC1 | None. Catalogue UI button, outside this component (D1). |
| SIMPL-21924/AC2 | *offer_receipt*: The Consumer side holds a pending usage contract once the offer arrives |
| SIMPL-21924/AC3 | None. Catalogue UI and connector check access policies (D1). |
| SIMPL-21924/AC4 | None. Catalogue UI error message (D1). The existence check behind it is tested under SIMPL-19824 AC2. |
| SIMPL-21928/AC1 | *consumer_decision*: Accepting through the UI backend signs the offer |
| SIMPL-21928/AC2 | *consumer_decision*: Accepting through the UI backend signs the offer |
| SIMPL-21928/AC3 | *consumer_decision*: A missing or wrong API key cannot sign; A user without CONTRACT_WRITE cannot decide |
| SIMPL-21928/AC4 | *consumer_decision*: A failing neighbour leaves the offer pending and the user can try again; A wallet failure at accept names the cause |
| SIMPL-21948/AC1 | *validation_consumer*: A valid signed usage contract is stored and finalized |
| SIMPL-21948/AC2 | *validation_consumer*: A failed business check rejects the signed usage contract |
| SIMPL-21948/AC3 | *validation_consumer*: A failed business check rejects the signed usage contract |
| SIMPL-21948/AC4 | *validation_consumer*: A failed business check rejects the signed usage contract |
| SIMPL-21948/AC5 | *validation_consumer*: A failed business check rejects the signed usage contract |
| SIMPL-21948/AC6 | *validation_consumer*: A failed business check rejects the signed usage contract |
| SIMPL-21948/AC7 | *validation_consumer*: The same signed usage contract is refused the second time |
| SIMPL-21948/AC8 | *validation_consumer*: A technical error gives FAILED and the credential can be sent again |
| SIMPL-21948/AC9 | *validation_consumer*: Missing stored contract data rejects the validation (@wip)<br>Only a @wip scenario: see question 1. |
| SIMPL-21948/AC10 | *validation_consumer*: A valid signed usage contract is stored and finalized |
| SIMPL-21966/AC1 | *notification*: A rejected validation publishes one email notification; Success and technical errors send no email; A duplicate submission sends no second email |
| SIMPL-21966/AC2 | *notification*: A rejected validation publishes one email notification |
| SIMPL-21966/AC3 | *notification*: An unknown recipient means nothing is published; A failing participant directory means nothing is published |
| SIMPL-21966/AC4 | *notification*: A rejected validation publishes one email notification |
| SIMPL-21966/AC5 | None. A failing Kafka broker cannot be provoked over HTTP: the profile has no control for the broker. See question 3. |
| SIMPL-21966/AC6 | None. Design constraint checked by review (D1, D20). |
| SIMPL-28846/AC1 | *documents*: A supported document is stored and its metadata returned; A document of exactly 10 MiB is accepted; An invalid document is rejected |
| SIMPL-28846/AC2 | *documents*: A supported document is stored and its metadata returned |
| SIMPL-28846/AC3 | *documents*: An invalid document is rejected; A form without a file part is rejected; A JSON body is not accepted by the upload |
| SIMPL-28846/AC4 | None. Metadata generation cannot be made to fail from outside. The store-down upload scenario covers the failing metadata store (AC5). |
| SIMPL-28846/AC5 | *documents*: A failing store gives an error and no metadata (@store-down) |
| SIMPL-28846/AC6 | *documents*: The same content again gives a new document; Other content under the same file name does not overwrite |
| SIMPL-30959/AC1 | *consumer_decision*: The overview shows Pending with process status Accepted<br>*overview*: The overview filters with AND logic; A reader sees the overview row with its columns; The overview is paged and sorted by last change |
| SIMPL-30959/AC2 | *overview*: No match gives an empty table |
| SIMPL-30959/AC3 | *overview*: Without a role the overview and details are closed |
| SIMPL-30960/AC1 | *consumer_decision*: A pending offer offers accept and reject to a writer only<br>*overview*: The details show identifiers, names, statuses and the human-readable version; The details of a Provider-side usage contract |
| SIMPL-31047/AC1 | *consent*: A linked consent assertion is shown with its update action |
| SIMPL-31047/AC2 | *consent*: A linked consent assertion is shown with its update action |
| SIMPL-31047/AC3 | *consent*: A change in the consent manager shows on the next read |
| SIMPL-31047/AC4 | *consent*: Without a consent assertion there is no update action |
| SIMPL-31053/AC1 | *lifecycle_revocation*: An active usage contract offers the revocation request |
| SIMPL-31053/AC2 | *lifecycle_revocation*: A usage contract that is not active cannot get a revocation request |
| SIMPL-31053/AC3 | *lifecycle_revocation*: A revocation request is sent to the counter-party and recorded |
| SIMPL-31053/AC4 | *lifecycle_revocation*: A revocation request without a reason changes nothing |
| SIMPL-31053/AC5 | *lifecycle_revocation*: The counter-party sees Pending revocation |
| SIMPL-31053/AC6 | *lifecycle_revocation*: A counter-party that does not confirm means nothing changes |
| SIMPL-31053/AC7 | *lifecycle_revocation*: Without CONTRACT_WRITE no revocation can be requested |
| SIMPL-31076/AC1 | *lifecycle_revocation*: A pending revocation offers the two answers |
| SIMPL-31076/AC2 | *lifecycle_revocation*: Accepting a revocation request revokes the usage contract |
| SIMPL-31076/AC3 | *lifecycle_revocation*: Rejecting a revocation request with a reason keeps the usage contract active |
| SIMPL-31076/AC4 | *lifecycle_revocation*: The requester sees the answer |
| SIMPL-31076/AC5 | *lifecycle_revocation*: The requester sees the answer |
| SIMPL-31076/AC6 | *lifecycle_revocation*: Rejecting without a reason changes nothing |
| SIMPL-31076/AC7 | *lifecycle_revocation*: Without a pending revocation there is nothing to answer |
| SIMPL-31076/AC8 | *lifecycle_revocation*: A technical failure of the answer changes nothing |
| SIMPL-31076/AC9 | *lifecycle_revocation*: Without CONTRACT_WRITE a revocation cannot be answered |
| SIMPL-31115/AC1 | *lifecycle_suspension*: An active Provider-side usage contract offers suspension |
| SIMPL-31115/AC2 | *lifecycle_suspension*: The Provider suspends with a reason |
| SIMPL-31115/AC3 | *lifecycle_suspension*: The Consumer sees the suspension and cannot consume |
| SIMPL-31115/AC4 | *lifecycle_suspension*: Suspension without a reason changes nothing |
| SIMPL-31115/AC5 | *lifecycle_suspension*: Suspension is refused outside Active without process status, and for a Consumer |
| SIMPL-31115/AC6 | *lifecycle_suspension*: A technical failure of the suspension changes nothing |
| SIMPL-31115/AC7 | *lifecycle_suspension*: Without CONTRACT_WRITE there is no suspension |
| SIMPL-31116/AC1 | *lifecycle_suspension*: A suspended Consumer-side usage contract offers the reactivation request |
| SIMPL-31116/AC2 | *lifecycle_suspension*: The Consumer requests the reactivation |
| SIMPL-31116/AC3 | *lifecycle_suspension*: The Provider sees Pending reactivation |
| SIMPL-31116/AC4 | *lifecycle_suspension*: A reactivation request without a reason changes nothing |
| SIMPL-31116/AC5 | *lifecycle_suspension*: A reactivation request is refused when not suspended, open already, or from a Provider |
| SIMPL-31116/AC6 | *lifecycle_suspension*: A technical failure of the reactivation request changes nothing |
| SIMPL-31116/AC7 | *lifecycle_suspension*: Without CONTRACT_WRITE there is no reactivation request |
| SIMPL-31117/AC1 | *lifecycle_suspension*: A suspended Provider-side usage contract offers reactivation |
| SIMPL-31117/AC2 | *lifecycle_suspension*: The Provider reactivates without a reason |
| SIMPL-31117/AC3 | *lifecycle_suspension*: The Consumer sees the reactivation |
| SIMPL-31117/AC4 | *lifecycle_suspension*: Reactivation is refused when not suspended, or from a Consumer |
| SIMPL-31117/AC5 | *lifecycle_suspension*: A technical failure of the reactivation changes nothing |
| SIMPL-31117/AC6 | *lifecycle_suspension*: Without CONTRACT_WRITE there is no reactivation |
| SIMPL-31118/AC1 | *lifecycle_termination*: The Provider terminates and open requests are closed |
| SIMPL-31118/AC2 | *lifecycle_termination*: The Provider terminates and open requests are closed |
| SIMPL-31118/AC3 | *lifecycle_termination*: The Consumer sees the termination and cannot consume; A termination from the Provider closes the Consumer's open request |
| SIMPL-31118/AC4 | *lifecycle_termination*: Termination without a reason changes nothing |
| SIMPL-31118/AC5 | *lifecycle_termination*: Revoked or terminated usage contracts, and Consumers, cannot terminate; A pending usage contract cannot be terminated |
| SIMPL-31118/AC6 | *lifecycle_termination*: A technical failure of the termination changes nothing |
| SIMPL-31118/AC7 | *lifecycle_termination*: Without CONTRACT_WRITE there is no termination |
| SIMPL-32505/AC1 | *consumer_decision*: A pending offer offers accept and reject to a writer only |
| SIMPL-32505/AC2 | *consumer_decision*: Accepting through the UI backend signs the offer; The overview shows Pending with process status Accepted |
| SIMPL-32505/AC3 | *consumer_decision*: A usage contract that is not a pending offer cannot be accepted; An offer that was already decided cannot be decided again |
| SIMPL-32505/AC4 | *consumer_decision*: A failing neighbour leaves the offer pending and the user can try again |
| SIMPL-34633/AC1 | *statistics*: The five establishment statuses are always listed; A new usage contract is counted |
| SIMPL-34633/AC2 | *statistics*: A missing or invalid key gives 401 |
| SIMPL-34633/AC3 | *statistics*: A key without the statistics scope gives 403 |
| SIMPL-34633/AC4 | *statistics*: A store failure gives 500 (@store-down) |
| SIMPL-35660/AC1 | *consumer_decision*: Accepting through the UI backend signs the offer; Accept on the Contract Manager answers 200 |
| SIMPL-35660/AC2 | *consumer_decision*: A missing or wrong API key cannot sign |
| SIMPL-35660/AC3 | *consumer_decision*: Rejecting on the Contract Manager does not sign; Rejecting through the UI backend ends the negotiation |
| SIMPL-35692/AC1 | *offer_timeout*: A pending offer older than the timeout is terminated and stays visible; A failed termination keeps the copy CREATED and the next run tries again |
| SIMPL-35692/AC2 | *offer_timeout*: A recent offer is not terminated |
| SIMPL-35692/AC3 | *offer_timeout*: An accepted offer is never timed out |
| SIMPL-35692/AC4 | *offer_timeout*: A pending offer older than the timeout is terminated and stays visible |
| SIMPL-35994/AC1 | None. Catalogue UI and connector (D1). |
| SIMPL-35994/AC2 | None. Catalogue UI and connector (D1). |
| SIMPL-35994/AC3 | *validation_consumer*: A valid signed usage contract is stored and finalized |
| SIMPL-35994/AC4 | *validation_consumer*: A failed business check rejects the signed usage contract |
| SIMPL-35994/AC5 | *validation_consumer*: A failed business check rejects the signed usage contract |
| SIMPL-35994/AC6 | *validation_consumer*: A failed business check rejects the signed usage contract |
| SIMPL-35994/AC7 | *validation_consumer*: A failed business check rejects the signed usage contract |
| SIMPL-35994/AC8 | *validation_consumer*: A failed business check rejects the signed usage contract |
| SIMPL-35994/AC9 | *validation_consumer*: The same signed usage contract is refused the second time |
| SIMPL-35994/AC10 | *validation_consumer*: A technical error gives FAILED and the credential can be sent again |
| SIMPL-35994/AC11 | *validation_consumer*: Missing stored contract data rejects the validation (@wip)<br>Only a @wip scenario: see question 1. |
| SIMPL-35994/AC12 | *validation_consumer*: A valid signed usage contract is stored and finalized |
| SIMPL-35994/AC13 | None. Tier 2 gateway trust removal (D1). |

## Decisions

| Decision | Topic | Scenarios, or why none |
|---|---|---|
| D1 | Scope of the build | *consumer_decision*: A pending offer offers accept and reject to a writer only<br>*lifecycle_suspension*: The Consumer sees the suspension and cannot consume<br>*offer_receipt*: The Consumer side holds a pending usage contract once the offer arrives |
| D2 | The usage contract: aggregate, identity and parts | *existence_check*: No active usage contract exists; An invalid negotiation id in the path is refused; The negotiation id pattern holds on the other paths too |
| D3 | Ownership of concepts between the two services and the neighbours | *consumer_decision*: A failing neighbour leaves the offer pending and the user can try again; A refusal by the Contract Manager leaves the copy CREATED and is passed on; A presentation unknown to the Contract Manager answers 404 and stays CREATED<br>*offer_timeout*: A failed termination keeps the copy CREATED and the next run tries again |
| D4 | Connector language stays at the connector-facing operations | *overview*: The details show identifiers, names, statuses and the human-readable version |
| D5 | Status model: one name per attribute and per state | *offer_receipt*: The Consumer side holds a pending usage contract once the offer arrives<br>*offer_timeout*: A pending offer older than the timeout is terminated and stays visible<br>*overview*: The overview filters with AND logic<br>*validation_provider*: Acceptable variants pass |
| D6 | Establishment transitions | *existence_check*: A finalized usage contract exists for the Consumer and resource<br>*offer_creation*: Creation after the existence check moves the record to CREATED; A negotiation that ended or is past CREATED gives 409<br>*provider_signing*: The Consumer confirmation finalizes the Provider side; The connector can terminate an unfinished establishment; The connector can terminate a Consumer-side usage contract that is finalizing; A status change that the state forbids gives 409; An establishment that does not progress is terminated; The connector can terminate a Consumer-side offer that is CREATED; Confirming a finalized Consumer-side usage contract changes nothing<br>*validation_consumer*: A failed business check rejects the signed usage contract<br>*validation_provider*: A failed business check rejects the offer and ends the negotiation |
| D7 | Lifecycle transitions after the agreement | *consumer_decision*: A usage contract that is not a pending offer cannot be accepted<br>*lifecycle_revocation*: An active usage contract offers the revocation request; A usage contract that is not active cannot get a revocation request; A revocation request is sent to the counter-party and recorded; The counter-party sees Pending revocation; A pending revocation offers the two answers; Accepting a revocation request revokes the usage contract; Rejecting a revocation request with a reason keeps the usage contract active; The requester sees the answer; Without a pending revocation there is nothing to answer<br>*lifecycle_suspension*: An active Provider-side usage contract offers suspension; The Provider suspends with a reason; The Consumer sees the suspension and cannot consume; Suspension is refused outside Active without process status, and for a Consumer; A suspended Consumer-side usage contract offers the reactivation request; The Consumer requests the reactivation; The Provider sees Pending reactivation; A reactivation request is refused when not suspended, open already, or from a Provider; A suspended Provider-side usage contract offers reactivation; The Provider reactivates without a reason; The Consumer sees the reactivation; Reactivation is refused when not suspended, or from a Consumer<br>*lifecycle_termination*: The Provider terminates and open requests are closed; The Consumer sees the termination and cannot consume; Revoked or terminated usage contracts, and Consumers, cannot terminate; A pending usage contract cannot be terminated; An inbound message that the state does not allow gives 409; A sender whose role may not take the action is refused; A termination from the Provider closes the Consumer's open request |
| D8 | Offer decision names | *consumer_decision*: Accepting through the UI backend signs the offer; Accept on the Contract Manager answers 200 |
| D9 | Usage contract offer: names and fields on the wire | *overview*: The details show identifiers, names, statuses and the human-readable version |
| D10 | Signed artefacts and when each side stores what | *consumer_decision*: Accepting through the UI backend signs the offer<br>*provider_signing*: The Provider signs automatically after a successful validation<br>*validation_consumer*: A valid signed usage contract is stored and finalized |
| D11 | Existence check (POST /agreements/{contractNegotiationId}/search) | *existence_check*: No active usage contract exists; A finalized usage contract exists for the Consumer and resource; A suspended usage contract still counts as active; An ended usage contract does not count as active; A repeated check leaves an existing record as it is; The optional providerId filter is accepted; Participant ids with dots and up to 256 characters are accepted; Missing or invalid parameters are refused and nothing is stored; An active contract of another Consumer or another resource does not count; An unfinished usage contract does not count as active; A finalized usage contract does not count against its own negotiation; The three optional filters that match the active contract find it; A filter that does not match the active contract excludes it<br>*provider_signing*: Billing finds only active Provider-side usage contracts<br>*validation_provider*: A suspended usage contract for the same Consumer and resource also blocks signing |
| D12 | Creating the usage contract offer and receiving it on the Consumer side | *offer_creation*: Successful creation and hand-over to the connector; Creation after the existence check moves the record to CREATED; Optional fields can be left out and are then absent; Invalid content is refused and nothing is stored; An agreement id already in use gives 409; A negotiation that ended or is past CREATED gives 409; A second creation for a CREATED record gives 409<br>*offer_receipt*: The Consumer side holds a pending usage contract once the offer arrives; A second delivery for the same negotiation gives 409; An offer with a bad hash or forbidden content is refused and stored nowhere; The UI backend stores a presentation and answers the offer URL; A second presentation for the same negotiation gives 409 |
| D13 | Calls to the connector | *consumer_decision*: Rejecting on the Contract Manager does not sign<br>*existence_check*: No active usage contract exists; A finalized usage contract exists for the Consumer and resource<br>*offer_creation*: Successful creation and hand-over to the connector; A failing connector notification is retried three times and undoes nothing<br>*provider_signing*: The Provider signs automatically after a successful validation<br>*validation_provider*: A failed business check rejects the offer and ends the negotiation |
| D14 | Consumer accepts or rejects the offer, and Consumer signing | *consumer_decision*: Accepting through the UI backend signs the offer; Accept on the Contract Manager answers 200; Rejecting on the Contract Manager does not sign; Rejecting through the UI backend ends the negotiation; A usage contract that is not a pending offer cannot be accepted; An offer that was already decided cannot be decided again; The Contract Manager cannot accept a Provider-side usage contract; Unknown offers give 404; A failing neighbour leaves the offer pending and the user can try again; A refusal by the Contract Manager leaves the copy CREATED and is passed on; A presentation unknown to the Contract Manager answers 404 and stays CREATED |
| D15 | Offer timeout scheduler | *offer_timeout*: A pending offer older than the timeout is terminated and stays visible; A recent offer is not terminated; An accepted offer is never timed out; A failed termination keeps the copy CREATED and the next run tries again |
| D16 | Validation: trigger, result values and read-back | *notification*: A duplicate submission sends no second email<br>*validation_consumer*: A valid signed usage contract is stored and finalized; A failed business check rejects the signed usage contract; The same signed usage contract is refused the second time; A technical error gives FAILED and the credential can be sent again<br>*validation_provider*: Validation is asynchronous and successful; A failed business check rejects the offer and ends the negotiation; A repeated submission after a final result gives 409 and changes nothing; A submission while the validation is running gives 409; A technical error gives FAILED and the credential can be sent again; A body that is not a credential is refused at once; A JSON array instead of a credential is refused; A submission for an unknown negotiation gives 404; A record in the wrong state gives 409; A second usage contract for the same Consumer and resource is refused before signing; A credential with further top-level members stays open and passes |
| D17 | Credential, proof, trust, hash and validity formats | *offer_creation*: Invalid content is refused and nothing is stored<br>*offer_receipt*: An offer with a bad hash or forbidden content is refused and stored nowhere<br>*validation_consumer*: A failed business check rejects the signed usage contract; Missing stored contract data rejects the validation (@wip); Credential dates with another offset are accepted and returned in UTC<br>*validation_provider*: Acceptable variants pass; A failed business check rejects the offer and ends the negotiation; A payload that differs from the stored offer is not signed; An indeterminate signature gives FAILED |
| D18 | Provider signing (SIMPL-19934) | *provider_signing*: The Provider signs automatically after a successful validation; Issue is refused when the record is not ready; Issue for an unknown agreement or with an invalid body; Issue signs a record whose automatic signing failed; A signing service error answers 500 with an error reference |
| D19 | Wallet storage: oracle and failures | *consumer_decision*: A wallet failure at accept names the cause<br>*provider_signing*: The signed usage contract is retrievable as soon as it is signed; There is no file before the Provider signed; Access to the file needs the connector's key; A wallet failure names the storage problem<br>*validation_consumer*: A valid signed usage contract is stored and finalized; A wallet failure after validation can be retried |
| D20 | Notification after a failed validation (SIMPL-21966) | *notification*: A rejected validation publishes one email notification; An unknown recipient means nothing is published; A failing participant directory means nothing is published; Success and technical errors send no email; A duplicate submission sends no second email |
| D21 | Overview and details of usage contracts | *consent*: A linked consent assertion is shown with its update action; A Consumer-side usage contract shows no consent assertion<br>*consumer_decision*: A pending offer offers accept and reject to a writer only; The overview shows Pending with process status Accepted; Rejecting through the UI backend ends the negotiation; Unknown offers give 404<br>*lifecycle_revocation*: An active usage contract offers the revocation request; A usage contract that is not active cannot get a revocation request; A pending revocation offers the two answers<br>*lifecycle_suspension*: An active Provider-side usage contract offers suspension; A suspended Consumer-side usage contract offers the reactivation request; A suspended Provider-side usage contract offers reactivation<br>*offer_creation*: Optional fields can be left out and are then absent<br>*overview*: The overview filters with AND logic; A reader sees the overview row with its columns; The overview is paged and sorted by last change; No match gives an empty table; Invalid list parameters are refused; The details show identifiers, names, statuses and the human-readable version; The details of a Provider-side usage contract; Details of an unknown usage contract give 404 |
| D22 | Lifecycle actions and the counter-party channel | *lifecycle_revocation*: A revocation request is sent to the counter-party and recorded; A revocation request without a reason changes nothing; The counter-party sees Pending revocation; A counter-party that does not confirm means nothing changes; Accepting a revocation request revokes the usage contract; Rejecting a revocation request with a reason keeps the usage contract active; The requester sees the answer; Rejecting without a reason changes nothing; A technical failure of the answer changes nothing<br>*lifecycle_suspension*: The Provider suspends with a reason; The Consumer sees the suspension and cannot consume; Suspension without a reason changes nothing; A technical failure of the suspension changes nothing; The Consumer requests the reactivation; The Provider sees Pending reactivation; A reactivation request without a reason changes nothing; A technical failure of the reactivation request changes nothing; The Provider reactivates without a reason; The Consumer sees the reactivation; A technical failure of the reactivation changes nothing<br>*lifecycle_termination*: The Provider terminates and open requests are closed; The Consumer sees the termination and cannot consume; Termination without a reason changes nothing; A technical failure of the termination changes nothing; Unknown fields and values of an action are refused; An action on an unknown usage contract gives 404; A repeated action converges with the same messageId; A repeated inbound message changes nothing; An inbound message that the state does not allow gives 409; A message with a missing field is refused; A message for an unknown negotiation gives 404; The same action on a newer record version has a new messageId; A reason from the counter-party is limited like a user's reason; A termination from the Provider closes the Consumer's open request; A lifecycle message with another offset is accepted<br>*provider_signing*: The agreement data carries the status, lifecycle status and UTC dates |
| D23 | Contract consent assertion (SIMPL-31047) | *consent*: A linked consent assertion is shown with its update action; A change in the consent manager shows on the next read; Without a consent assertion there is no update action; Consent Management down only degrades the details; A Consumer-side usage contract shows no consent assertion |
| D24 | Usage contract statistics (SIMPL-34633) | *statistics*: The five establishment statuses are always listed; A new usage contract is counted; A missing or invalid key gives 401; A key without the statistics scope gives 403; A store failure gives 500 (@store-down) |
| D25 | Contract Clause document upload (SIMPL-28846) | *documents*: A supported document is stored and its metadata returned; A document of exactly 10 MiB is accepted; The same content again gives a new document; Other content under the same file name does not overwrite; An invalid document is rejected; A form without a file part is rejected; A JSON body is not accepted by the upload; Uploading needs CONTRACT_WRITE; A failing store gives an error and no metadata (@store-down) |
| D26 | Authentication, roles and whose usage contracts a user reaches | *consumer_decision*: A missing or wrong API key cannot sign; A user without CONTRACT_WRITE cannot decide<br>*documents*: Uploading needs CONTRACT_WRITE<br>*existence_check*: No or a wrong API key gives 401<br>*lifecycle_revocation*: Without CONTRACT_WRITE no revocation can be requested; Without CONTRACT_WRITE a revocation cannot be answered<br>*lifecycle_suspension*: Without CONTRACT_WRITE there is no suspension; Without CONTRACT_WRITE there is no reactivation request; Without CONTRACT_WRITE there is no reactivation<br>*lifecycle_termination*: Without CONTRACT_WRITE there is no termination<br>*offer_creation*: No or a wrong API key gives 401 and creates nothing<br>*overview*: A reader sees the overview row with its columns; Without a role the overview and details are closed<br>*provider_signing*: Access to the file needs the connector's key<br>*security_and_errors*: Every operation needs credentials; The wrong kind of credential gives 401; An expired token gives 401; A user without the role gets 403; A reader may read; API key header names are case-insensitive<br>*statistics*: A missing or invalid key gives 401 |
| D27 | One error format and one status code per situation | *documents*: A failing store gives an error and no metadata (@store-down)<br>*existence_check*: Missing or invalid parameters are refused and nothing is stored; No or a wrong API key gives 401; A method that is not allowed gives 405; A backend without its store answers 500 to the existence check (@store-down)<br>*lifecycle_revocation*: A counter-party that does not confirm means nothing changes<br>*lifecycle_termination*: An action on an unknown usage contract gives 404<br>*offer_creation*: An agreement id already in use gives 409; A backend without its store answers 500 to create (@store-down)<br>*provider_signing*: Unknown and invalid agreement ids; A signing service error answers 500 with an error reference<br>*security_and_errors*: Every operation needs credentials; Unreadable and unknown input gives 400; A problem repeats the generated correlation id; Every operation that needs the store answers 500 without it (@store-down)<br>*statistics*: A store failure gives 500 (@store-down)<br>*validation_provider*: A submission for an unknown negotiation gives 404 |
| D28 | Order of checks | None. Replaced by D60. |
| D29 | Media types | *documents*: A JSON body is not accepted by the upload<br>*offer_creation*: An unsupported or missing Content-Type gives 415 and creates nothing<br>*security_and_errors*: An unacceptable Accept header gives 406; A wrong or missing Content-Type gives 415 |
| D30 | Content from the other party | *lifecycle_termination*: A reason is plain text and stored as given; A reason from the counter-party is limited like a user's reason<br>*offer_creation*: Invalid content is refused and nothing is stored; HTML outside the allow list is refused, not cleaned; Allowed elements and attributes are accepted<br>*offer_receipt*: An offer with a bad hash or forbidden content is refused and stored nowhere; The UI backend refuses a bad presentation and stores nothing |
| D31 | Limits | *documents*: A document of exactly 10 MiB is accepted; An invalid document is rejected<br>*lifecycle_revocation*: A revocation request without a reason changes nothing<br>*lifecycle_termination*: Reasons outside the limits are refused; A reason is plain text and stored as given; A reason from the counter-party is limited like a user's reason<br>*offer_creation*: A human-readable version of exactly 1 MiB is accepted; Invalid content is refused and nothing is stored; A second creation for a CREATED record gives 409<br>*offer_receipt*: A second delivery for the same negotiation gives 409; A second presentation for the same negotiation gives 409<br>*overview*: Invalid list parameters are refused; The offer list is paged; Invalid offer list parameters are refused<br>*provider_signing*: The billing search refuses bad input; Billing pages the results<br>*security_and_errors*: A JSON body over 2 MiB gives 413 |
| D32 | Behaviour when a dependency is slow or down | *consent*: Consent Management down only degrades the details<br>*consumer_decision*: A failing neighbour leaves the offer pending and the user can try again<br>*offer_creation*: A failing connector notification is retried three times and undoes nothing<br>*provider_signing*: A failing automatic signing is tried four times<br>*validation_provider*: A technical error gives FAILED and the credential can be sent again |
| D33 | Commit points of the multi-step flows | *consumer_decision*: A failing neighbour leaves the offer pending and the user can try again; A wallet failure at accept names the cause<br>*documents*: A failing store gives an error and no metadata (@store-down)<br>*lifecycle_revocation*: A counter-party that does not confirm means nothing changes; A technical failure of the answer changes nothing<br>*lifecycle_suspension*: A technical failure of the suspension changes nothing; A technical failure of the reactivation request changes nothing; A technical failure of the reactivation changes nothing<br>*lifecycle_termination*: A technical failure of the termination changes nothing<br>*offer_timeout*: A failed termination keeps the copy CREATED and the next run tries again<br>*provider_signing*: A signing service error answers 500 with an error reference |
| D34 | Concepts without a CDM class, and the CDM status | None. Modelling and CDM note; no behaviour of its own. |
| D35 | Terms for parties, neighbours and objects | None. Naming in code, documents and logs; checked by review. |
| D36 | Changes to the published contracts | *existence_check*: Missing or invalid parameters are refused and nothing is stored; An invalid negotiation id in the path is refused; The negotiation id pattern holds on the other paths too<br>*lifecycle_termination*: Unknown fields and values of an action are refused<br>*offer_creation*: An agreement id that is not a UUID is refused<br>*offer_receipt*: An offer with a bad hash or forbidden content is refused and stored nowhere; The UI backend refuses a bad presentation and stores nothing<br>*overview*: Invalid list parameters are refused; The offer list is paged; Invalid offer list parameters are refused<br>*provider_signing*: Unknown and invalid agreement ids; A status outside the enum and an unknown agreement<br>*security_and_errors*: Unreadable and unknown input gives 400; A JSON body over 2 MiB gives 413<br>*validation_provider*: A credential with further top-level members stays open and passes |
| D37 | PUT /contractOffers/{contractNegotiationId}/update is retired | *security_and_errors*: The retired update operation answers 405 to every authenticated caller |
| D38 | Who produces the human-readable terms and their hash | *offer_creation*: Successful creation and hand-over to the connector; A human-readable version of exactly 1 MiB is accepted; Invalid content is refused and nothing is stored; HTML outside the allow list is refused, not cleaned; Allowed elements and attributes are accepted<br>*validation_provider*: A payload that differs from the stored offer is not signed |
| D39 | How the Consumer's signed usage contract offer reaches the Provider | *consumer_decision*: Accepting through the UI backend signs the offer |
| D40 | The Provider side becomes active only after the Consumer confirms | *provider_signing*: The Provider signs automatically after a successful validation; The Consumer confirmation finalizes the Provider side; The signed usage contract is retrievable as soon as it is signed; The connector can terminate an unfinished establishment; The connector can terminate a Consumer-side usage contract that is finalizing; A status change that the state forbids gives 409; Issue is refused when the record is not ready; Issue signs a record whose automatic signing failed; The connector can terminate a Consumer-side offer that is CREATED; Confirming a finalized Consumer-side usage contract changes nothing<br>*validation_consumer*: A valid signed usage contract is stored and finalized |
| D41 | Establishment that does not progress: failed validation, failed signing, silent rejection | *provider_signing*: The connector can terminate a Consumer-side usage contract that is finalizing; A failing automatic signing is tried four times; An establishment that does not progress is terminated<br>*validation_consumer*: A technical error gives FAILED and the credential can be sent again; A wallet failure after validation can be retried<br>*validation_provider*: A technical error gives FAILED and the credential can be sent again |
| D42 | A running accept and a reject or timeout of the same offer | *consumer_decision*: A second decision while an accept is running gives 409 |
| D43 | Lifecycle actions: the two parties converge after a partial failure | *lifecycle_termination*: A repeated action converges with the same messageId; The same action on a newer record version has a new messageId |
| D44 | Inbound lifecycle messages: who may send them | *lifecycle_revocation*: A revocation request is sent to the counter-party and recorded<br>*lifecycle_termination*: A sender that is not the counter-party is refused; A sender whose role may not take the action is refused; A message with a missing field is refused |
| D45 | Lifecycle after the agreement: process scope for this release | *lifecycle_suspension*: The Provider suspends with a reason |
| D46 | Billing (BP10) and POST /agreements/search | *provider_signing*: Billing finds only active Provider-side usage contracts; Billing does not see Consumer-side or unfinished usage contracts; The billing search refuses bad input; Billing filters are exact and combined with AND; Billing pages the results |
| D47 | Parallel negotiations for the same Consumer and resource | *validation_provider*: A second usage contract for the same Consumer and resource is refused before signing; A suspended usage contract for the same Consumer and resource also blocks signing |
| D48 | The Consumer's original request | *offer_receipt*: The Consumer side holds a pending usage contract once the offer arrives |
| D49 | Versioning of the changed contracts | None. info.version of the OpenAPI files is a repository artefact, not served. The kept /v1 base path is used by every scenario. |
| D50 | API keys limited to their caller's operations | *consumer_decision*: A missing or wrong API key cannot sign<br>*provider_signing*: Access to the file needs the connector's key<br>*security_and_errors*: An API key reaches only its caller's operations<br>*statistics*: A key without the statistics scope gives 403 |
| D51 | AsyncAPI for the notification message, and the Kafka events of flow.puml | *notification*: A rejected validation publishes one email notification |
| D52 | Health without credentials and without details; no CORS | *security_and_errors*: Health needs no credentials and shows no details; No CORS headers are sent |
| D53 | Body of POST .../issue | *provider_signing*: Issue is refused when the record is not ready; Issue for an unknown agreement or with an invalid body; Issue signs a record whose automatic signing failed |
| D54 | JSON object bodies and a JSON media type | *consumer_decision*: Accepting through the UI backend signs the offer; Rejecting through the UI backend ends the negotiation<br>*provider_signing*: The signed usage contract is retrievable as soon as it is signed |
| D55 | Date and time fields | *lifecycle_termination*: A lifecycle message with another offset is accepted<br>*provider_signing*: The agreement data carries the status, lifecycle status and UTC dates<br>*statistics*: The five establishment statuses are always listed<br>*validation_consumer*: Credential dates with another offset are accepted and returned in UTC |
| D56 | offerUrl of the UI backend | *offer_receipt*: The UI backend stores a presentation and answers the offer URL |
| D57 | Changes to the published contracts, added after steps 21 and 22 | *offer_receipt*: The UI backend stores a presentation and answers the offer URL<br>*overview*: The offer list is paged<br>*provider_signing*: The Consumer confirmation finalizes the Provider side; The agreement data carries the status, lifecycle status and UTC dates; Billing finds only active Provider-side usage contracts<br>*security_and_errors*: The retired update operation answers 405 to every authenticated caller |
| E1 | Services, ports and base paths | *security_and_errors*: Health needs no credentials and shows no details |
| E2 | Identity provider (reuse: Keycloak) | *security_and_errors*: An expired token gives 401 |
| E3 | API keys | *security_and_errors*: The wrong kind of credential gives 401; An API key reaches only its caller's operations<br>*statistics*: A key without the statistics scope gives 403 |
| E4 | Stores and broker (reuse) | *documents*: A supported document is stored and its metadata returned<br>*notification*: A rejected validation publishes one email notification |
| E5 | Short times and fixed values for black-box tests | *offer_timeout*: A pending offer older than the timeout is terminated and stays visible; A failed termination keeps the copy CREATED and the next run tries again |
| E6 | Stubs for external services (all keep state) | None. Describes the stubs; every scenario uses them. |
| E7 | Correlation id and logs | *notification*: A rejected validation publishes one email notification<br>*security_and_errors*: A problem repeats the generated correlation id; Correlation id and trace context reach the connector |
| E8 | Reuse record | None. Reuse record; checked by review. |
| E9 | Environment values added after steps 21 and 22 | *lifecycle_revocation*: A revocation request is sent to the counter-party and recorded<br>*offer_receipt*: The UI backend stores a presentation and answers the offer URL |
| D58 | A request body without a Content-Type header | None. Replaced by D61. |
| D59 | What the circuit breaker counts as a failure | *consumer_decision*: An open circuit breaker refuses without calling and closes again; Refusals with 4xx never open a circuit breaker; An open background breaker does not block calls inside a request |
| D60 | Order of checks aligned with the extended API rule API-X01 | *existence_check*: A method that is not allowed gives 405<br>*offer_creation*: An unsupported method gives 405 and creates nothing<br>*security_and_errors*: An unacceptable Accept header gives 406; The first problem in the order of checks is answered; A method the path does not declare gives 405 |
| D61 | A request body without a Content-Type header, or not valid JSON (replaces D58) | *offer_creation*: An unsupported or missing Content-Type gives 415 and creates nothing<br>*security_and_errors*: A wrong or missing Content-Type gives 415; Unreadable and unknown input gives 400 |
| D62 | Circuit breaker open time in the test profile is shorter than the offer timeout | *consumer_decision*: An open circuit breaker refuses without calling and closes again |
| D63 | A path without any live operation answers 405, not 403 | *security_and_errors*: A method the path does not declare gives 405; The retired update operation answers 405 to every authenticated caller |
| D64 | Circuit breaker: blocked tries, the answer while open, separate breakers (applies API-X05) | *consumer_decision*: An open circuit breaker refuses without calling and closes again; Refusals with 4xx never open a circuit breaker; An open background breaker does not block calls inside a request<br>*offer_creation*: A failing connector notification is retried three times and undoes nothing<br>*provider_signing*: A failing automatic signing is tried four times |
| D65 | Credential on the counter-party channel (applies SEC-X01, SIMPL-S01) | *lifecycle_revocation*: A revocation request is sent to the counter-party and recorded |
| D66 | What the Provider signs (applies SEC-X02, SIMPL-S02) | *provider_signing*: The Provider signs automatically after a successful validation<br>*validation_provider*: A payload that differs from the stored offer is not signed |
| D67 | Participant ids with dots in id patterns (applies SIMPL-S03) | *existence_check*: Participant ids with dots and up to 256 characters are accepted; Missing or invalid parameters are refused and nothing is stored |

## Quality targets (NFR-13)

| Target | Check, or why none |
|---|---|
| Q1 | Load test (`./run.sh load`): p95 per operation against the Q1 targets, after seeding 10,000 usage contracts, 50 users. |
| Q2 | Load test: 20 requests per second, 70 % reads, 10 minutes, error rate below 1 %. The 1 CPU and 1 GiB per replica is a setting of the stack, not of the test. |
| Q3 | Limit scenarios tagged @Q3: *documents*: A document of exactly 10 MiB is accepted; An invalid document is rejected<br>*lifecycle_termination*: Reasons outside the limits are refused<br>*offer_creation*: A human-readable version of exactly 1 MiB is accepted; Invalid content is refused and nothing is stored<br>*overview*: Invalid list parameters are refused; Invalid offer list parameters are refused<br>*provider_signing*: The billing search refuses bad input<br>*security_and_errors*: A JSON body over 2 MiB gives 413<br>Container and pool bounds are checked by review. |
| Q4 | Not measured by this suite. Availability is an operations figure. The restore test is done in step 70. Graceful shutdown needs the container to be stopped, which the HTTP-only suite does not do. |
| Q5 | Load test uses the design load. Horizontal scaling and the one-replica scheduler need several replicas; the profile starts one. Not measured. |
| Q6 | Not black-box testable (coverage, mutation score, static analysis). Checked in the build. |
| Q7 | *security_and_errors*: Correlation id and trace context reach the connector; Request metrics are exposed for Prometheus<br>Trace context is checked on a connector notification only. |

## Rules observed

Rule tags in the features: OWA-API1 to API5, API8, API10, API-X01 to X05, BLG-err-problem, BLG-err-sanit, BLG-hlth-res, NFR-04, NFR-07, SEC-X01, SEC-X02, SIMPL-S02, MSV-04, OWT-A07, OWASP-02, 04, 10.

## Regression scenarios

The input has no `regressions/` folder, so there is no REG id to cover.

## Assumptions of the test writer

- The stubs are part of the stack (E6). The suite uses only their control endpoints. E6 does not fix the shape of `GET /__calls` and `GET /wallet/credentials`. The suite accepts a list, or an object with `calls`, and headers as strings or lists.
- A stub records a call also when it is in a failing mode (needed for D43 and the retry counts).
- The signer stub adds a `proof`; the VC Issuer stub keeps the `credentialSubject` it is given.
- The participant directory, wallet and counter-party are asked with the paths of E6.
- A consent assertion that is not set is answered by the stub as "not found".
- After deliberate neighbour failures the suite waits 6 s (D62) and runs some successful flows, so that the breaker windows (D32, D64) do not fail later scenarios.
- "Unfinished" records older than 30 s end through D41. Scenarios set up what they need and use it at once.

## Contradictions in the decisions

1. **Provider-side payload mismatch.** D17 check 3 and D38 give REJECTED with PAYLOAD_INTEGRITY_MISMATCH. D66 gives FAILED with TECHNICAL_VALIDATION_ERROR for the five values. The scenario accepts either pair. It checks in both cases that nothing is signed and nothing is finalized. Under D66 such a case would also send no email (D20), against SIMPL-19933 AC3 which asks for a payload mismatch reason.
2. **E5 and D59 still say the breaker stays open 30 s.** D62 and the build profile say 5 s in the test profile. The suite uses 5 s.
3. **D28, D36 and D37** describe the old order of checks and a PUT `update` operation. D60, D63 and D37 are followed.
4. **D50 and D63**: a 403 for a key outside its operations is tested only for methods the path declares.

## Known gaps

- D65: the refusal to start with a wrong counterparty key configuration is not tested. The suite only calls a running stack over HTTP. It does not start the component with other settings.
- Documents (SIMPL-28846): "nothing stored" after a refused upload is not proven. No API lists documents, and the profile gives the suite no credentials for the object store. Check it in the build.

## Open questions

1. D17 check 1 (MISSING_CONTRACT_DATA): can a stored record lack data? The only way from outside is an offer delivered without the optional ids, and no decision says whether accept still works then. The scenario is @wip.
2. D12: "If the UI backend call fails, nothing is stored and the answer is 500." The suite cannot make the UI backend fail, so this has no scenario.
3. SIMPL-21966 AC5: the test profile needs a way to stop or break the Kafka broker to test a failed hand-over.
4. D12 and D13: the connector's offer payload and `rejectionReason` of a consumer rejection are not fixed. Not checked.
5. `/actuator/prometheus`: no decision says whether it needs credentials. The suite tries without, then with the monitoring key.
6. D27 logging rules and "traceable in backend logs" (SIMPL-19933, 21948) cannot be read over HTTP. They are not checked.

## UI and accessibility (step 60)

No front end in this run (decision D1, build profile `ui: none`). The suite has no `@ui` scenarios, so there are no browser steps. There are no pages, so there is no `@a11y` scenario and no axe check. `./run.sh ui` writes an empty `reports/ui.json` with that reason. UI criteria are API scenarios where this component covers them (see the criteria table above).
