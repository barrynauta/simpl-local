# Coverage of the offboarding-be suite

Counts are produced from the tags of `features/*.feature`. A scenario outline counts once; its examples run as separate scenarios (309 in the dry run).

## Live criteria and their scenarios

Live criteria: 209 (OFFB-1 to OFFB-12, OFFB-25, OFFB-26 and the UI stories OFFB-18, 19, 20 and 27, without the retired ones). Covered by a scenario: 208. The UI criteria (`@ui`) run in the browser since step 60 (`./run.sh ui`); see 'UI scenarios (step 60)' below.

| Criterion | Scenarios |
|---|---|
| OFFB-1/AC1 | offb01_offboard_completed.feature: an ACTIVE provider and consumer whose checks pass is offboarded with result COMPLETED |
| OFFB-1/AC2 | offb01_offboard_completed.feature: after a COMPLETED attempt the Identity Provider shows the participant OFFBOARDED and its credentials REVOKED |
| OFFB-1/AC3 | offb01_offboard_completed.feature: the mark, the suspensions, the revocations and the final status come in the specified order |
| OFFB-1/AC5 | offb01_offboard_completed.feature: only VALID and SUSPENDED credentials are revoked; EXPIRED and REVOKED ones keep their status |
| OFFB-1/AC6 | offb01_offboard_completed.feature: a participant that never held a credential is offboarded without any revocation |
| OFFB-1/AC7 | offb01_offboard_completed.feature: each neighbour call carries the token the specs give it |
| OFFB-1/AC8 | offb01_offboard_completed.feature: the Location header is the path of the attempt and reading it gives the same attempt |
| OFFB-2/AC1 | offb02_access.feature: a token with IATTR_M in the realm roles is not refused with 401 or 403 |
| OFFB-2/AC2 | offb02_access.feature: a user without IATTR_M gets 403 and nothing is called |
| OFFB-2/AC3 | offb02_access.feature: a call without a token is answered 401 by the service itself and nothing is checked |
| OFFB-2/AC4 | offb02_access.feature: an invalid token is answered 401 and nothing is checked |
| OFFB-2/AC6 | offb02_access.feature: a call without a token is answered 401 by the service itself and nothing is checked |
| OFFB-2/AC7 | offb02_access.feature: without IATTR_M the role check comes before the participant id checks |
| OFFB-2/AC8 | offb02_access.feature: a refused call raises the refused-call counter for its operation and status |
| OFFB-3/AC1 | offb03_refusals.feature: an unknown participant gives 404 and no check is run |
| OFFB-3/AC2 | offb03_refusals.feature: an OFFBOARDED participant gives 409 invalidState and nothing else is called |
| OFFB-3/AC3 | offb03_refusals.feature: the governance authority itself cannot be offboarded |
| OFFB-3/AC4 | offb03_refusals.feature: a participant id that is not a UUID gives 400 and the Identity Provider is not called |
| OFFB-3/AC5 | offb03_refusals.feature: an Accept header without JSON gives 406 and nothing changes |
| OFFB-3/AC6 | offb03_refusals.feature: the Identity Provider cannot be reached on the participant read: 503 and nothing changes |
| OFFB-3/AC7 | offb03_refusals.feature: the store is unavailable: an ACTIVE participant gets 503 and nothing is touched<br>offb03_refusals.feature: the store is unavailable: an OFFBOARDING participant gets 503, and a repeat once the store is back completes |
| OFFB-3/AC8 | offb03_refusals.feature: every refusal is a D4 problem without internals |
| OFFB-3/AC9 | offb03_refusals.feature: the mark fails and reading back shows ACTIVE: 503, nothing changed, no attempt recorded |
| OFFB-3/AC11 | offb03_refusals.feature: the mark times out but the Identity Provider made the change: the attempt goes on |
| OFFB-3/AC12 | offb03_refusals.feature: a JSON body without reason gives 400<br>offb03_refusals.feature: a missing, too short, too long or blank reason gives 400 and nothing is called<br>offb03_refusals.feature: a reason of exactly 20 or 2000 characters is accepted |
| OFFB-3/AC13 | offb03_refusals.feature: a body not sent as application/json gives 415 and nothing is called |
| OFFB-3/AC14 | offb03_refusals.feature: a body above 16 KiB gives 413 and nothing is called |
| OFFB-3/AC15 | offb03_refusals.feature: the mark fails and reading back fails, but P is OFFBOARDING: the recovery job closes the entry as recovered<br>offb03_refusals.feature: the mark fails and reading back fails: 503, and the recovery job closes the start entry as void |
| OFFB-3/AC16 | offb03_refusals.feature: an undeclared method gives 405 with Allow and nothing is recorded |
| OFFB-4/AC1 | offb04_concurrency.feature: a second call while an attempt runs gets 409 resourceInUse and the running attempt ends on its own |
| OFFB-4/AC2 | offb04_concurrency.feature: two calls at the same moment on two instances: one runs, the other gets 409 |
| OFFB-4/AC3 | offb04_concurrency.feature: an earlier STOPPED or INTERRUPTED attempt does not block a new one |
| OFFB-4/AC4 | offb04_concurrency.feature: an earlier attempt that answered 503 does not block a new one<br>offb04_concurrency.feature: the instance that held the lock crashed and the lock has expired: a new call is not refused |
| OFFB-4/AC5 | offb04_concurrency.feature: an attempt running for P does not block an attempt for Q |
| OFFB-4/AC6 | offb04_concurrency.feature: the instance that holds the lock crashed less than 120 seconds ago: 409 resourceInUse |
| OFFB-4/AC7 | offb04_concurrency.feature: a revocation that never answers ends the attempt INTERRUPTED within 60 seconds and releases the lock |
| OFFB-4/AC10 | offb04_concurrency.feature: an OFFBOARDED participant with a lock still held gets invalidState, not resourceInUse |
| OFFB-5/AC1 | offb05_contract_check.feature: zero agreements and negotiations pass the contract check |
| OFFB-5/AC2 | offb05_contract_check.feature: active agreements and negotiations fail the check with their sum and stop the attempt |
| OFFB-5/AC3 | offb05_contract_check.feature: a negotiation in progress counts as active |
| OFFB-5/AC4 | offb05_contract_check.feature: an agent whose latest credential is not VALID is not asked, so the check is NOT_POSSIBLE<br>offb05_contract_check.feature: without the unasked agent the counts of all agents add up |
| OFFB-5/AC5 | offb05_contract_check.feature: a consumer only gets the contract check on every agent |
| OFFB-5/AC6 | offb05_contract_check.feature: no agent and no credential in any status: NOT_APPLICABLE, read with one exchanged token |
| OFFB-5/AC7 | offb05_contract_check.feature: no agent but a credential in some status: NOT_POSSIBLE and STOPPED |
| OFFB-5/AC8 | offb05_contract_check.feature: the agent call carries no operator token |
| OFFB-5/AC9 | offb05_contract_check.feature: the attempt holds only the outcome and the count of the contract check |
| OFFB-5/AC10 | offb05_contract_check.feature: the only agent is SUSPENDED: no call, NOT_POSSIBLE, STOPPED, P stays ACTIVE |
| OFFB-5/AC11 | offb05_contract_check.feature: every agent REVOKED or EXPIRED: NOT_POSSIBLE, never PASSED |
| OFFB-5/AC12 | offb05_contract_check.feature: the contract check comes before the suspension |
| OFFB-5/AC13 | offb05_contract_check.feature: 21 agents: the first 20 in list order are asked, the 21st is not, and the check is NOT_POSSIBLE |
| OFFB-6/AC1 | offb06_resource_check.feature: a provider with 0 active resource descriptions passes the check |
| OFFB-6/AC2 | offb06_resource_check.feature: a provider with 3 active resource descriptions fails the check and the attempt stops |
| OFFB-6/AC3 | offb06_resource_check.feature: a consumer only is not checked at the Catalogue |
| OFFB-6/AC4 | offb06_resource_check.feature: a provider and consumer gets both checks |
| OFFB-6/AC5 | offb06_resource_check.feature: the identity attributes decide the roles; unknown or no attributes count as both |
| OFFB-6/AC6 | offb06_resource_check.feature: the Catalogue path carries the Identity Provider id of P and a service token |
| OFFB-6/AC7 | offb06_resource_check.feature: a provider without agent and credential: the Catalogue is not called and both checks are NOT_APPLICABLE |
| OFFB-7/AC1 | offb07_check_failures.feature: a Contract Manager that never answers makes the check NOT_POSSIBLE |
| OFFB-7/AC2 | offb07_check_failures.feature: a Catalogue that answers 503 on every try makes the check NOT_POSSIBLE |
| OFFB-7/AC3 | offb07_check_failures.feature: one agent with an agreement and one unreachable agent: NOT_POSSIBLE without a count |
| OFFB-7/AC5 | offb07_check_failures.feature: after 5 failed calls the breaker of the agent is open and the agent is not called |
| OFFB-7/AC6 | offb07_check_failures.feature: a 500 answer is not retried and makes the check NOT_POSSIBLE<br>offb07_check_failures.feature: a 502, 503 or 504 on every try is retried twice, after 1 and 2 seconds |
| OFFB-7/AC7 | offb07_check_failures.feature: a 200 answer that does not match ActiveContractSummary makes the check NOT_POSSIBLE<br>offb07_check_failures.feature: a 401, 403 or another 4xx is not retried and makes the check NOT_POSSIBLE |
| OFFB-7/AC8 | offb07_check_failures.feature: a timeout followed by an answer on the first retry passes the check |
| OFFB-7/AC9 | offb07_check_failures.feature: a 401, 403 or another 4xx is not retried and makes the check NOT_POSSIBLE<br>offb07_check_failures.feature: a 500 answer is not retried and makes the check NOT_POSSIBLE<br>offb07_check_failures.feature: a 502, 503 or 504 on every try is retried twice, after 1 and 2 seconds<br>offb07_check_failures.feature: a timeout followed by an answer on the first retry passes the check |
| OFFB-7/AC10 | offb07_check_failures.feature: two agents and the Catalogue that never answer are called in parallel and the answer comes within 60 seconds |
| OFFB-7/AC11 | offb07_check_failures.feature: a Catalogue 409 invalidState is NOT_POSSIBLE, never PASSED |
| OFFB-7/AC13 | offb07_check_failures.feature: an agent that presents the certificate of another participant is not trusted |
| OFFB-8/AC1 | offb08_stopped.feature: active contracts stop the attempt, nothing is changed and no e-mail is written |
| OFFB-8/AC2 | offb08_stopped.feature: active contracts stop the attempt, nothing is changed and no e-mail is written |
| OFFB-8/AC3 | offb08_stopped.feature: active contracts stop the attempt, nothing is changed and no e-mail is written |
| OFFB-8/AC4 | offb08_stopped.feature: both checks fail and both counts are shown |
| OFFB-8/AC5 | offb08_stopped.feature: NOT_POSSIBLE next to PASSED stops the attempt |
| OFFB-8/AC6 | offb08_stopped.feature: the stopped attempt reads back with the same outcomes |
| OFFB-8/AC7 | offb08_stopped.feature: after a stop and the end of the contracts, a new attempt runs every check again and completes |
| OFFB-8/AC8 | offb08_stopped.feature: a consumer only with a failed contract check |
| OFFB-8/AC9 | offb08_stopped.feature: activeCount is present exactly for FAILED checks |
| OFFB-9/AC1 | offb09_interrupted.feature: one failed revocation: every credential is tried, the attempt is INTERRUPTED and P stays OFFBOARDING |
| OFFB-9/AC2 | offb09_interrupted.feature: the repeat after an interruption skips the checks, revokes what is left and completes |
| OFFB-9/AC3 | offb09_interrupted.feature: an OFFBOARDING participant whose credentials are all REVOKED or EXPIRED completes without a revocation |
| OFFB-9/AC4 | offb09_interrupted.feature: the final status change fails: INTERRUPTED and recorded, not a 500 |
| OFFB-9/AC5 | offb09_interrupted.feature: the Identity Provider refuses OFFBOARDED with 409: INTERRUPTED, and a repeat completes |
| OFFB-9/AC6 | offb09_interrupted.feature: a credential found REVOKED just before its revocation is skipped and not counted |
| OFFB-9/AC7 | offb09_interrupted.feature: the repeat after an interruption skips the checks, revokes what is left and completes |
| OFFB-9/AC8 | offb09_interrupted.feature: every revocation fails: both credentials are SUSPENDED while P waits for the repeat |
| OFFB-9/AC9 | offb09_interrupted.feature: a credential still VALID after a failed suspension is suspended, read and revoked in the repeat |
| OFFB-9/AC10 | offb09_interrupted.feature: 150 VALID credentials are read in pages of 100, suspended and revoked |
| OFFB-9/AC11 | offb09_interrupted.feature: the service stops after OFFBOARDED and before the end entry: the recovery job records COMPLETED and releases the e-mail<br>offb09_interrupted.feature: the service stops while P is OFFBOARDING: the recovery job records INTERRUPTED and no e-mail |
| OFFB-9/AC12 | offb09_interrupted.feature: an OFFBOARDING participant without a passed attempt runs the checks and stops |
| OFFB-9/AC13 | offb09_interrupted.feature: revocations refused with 401 or 403 interrupt the attempt and are counted<br>offb09_interrupted.feature: the same refusal on the read of P gives 503 and nothing changes |
| OFFB-10/AC1 | offb10_accounts.feature: the recorded accounts are disabled with the service token; an unrecorded account of the same organisation stays enabled |
| OFFB-10/AC2 | offb10_accounts.feature: every account is disabled before P is set to OFFBOARDED |
| OFFB-10/AC3 | offb10_accounts.feature: one failed account update interrupts the attempt and a repeat disables the rest |
| OFFB-10/AC4 | offb10_accounts.feature: one failed account update interrupts the attempt and a repeat disables the rest |
| OFFB-10/AC5 | offb10_accounts.feature: Onboarding cannot give the recorded ids: INTERRUPTED and no account update |
| OFFB-10/AC6 | offb10_accounts.feature: no recorded account: no Users and Roles call and the attempt completes |
| OFFB-10/AC7 | offb10_accounts.feature: accounts are never matched by organisation name |
| OFFB-10/AC8 | offb10_accounts.feature: an already disabled account is read, not updated and not listed |
| OFFB-10/AC9 | offb10_accounts.feature: the accounts are disabled, not deleted |
| OFFB-10/AC10 | offb10_accounts.feature: a recorded id that Users and Roles no longer knows counts as done |
| OFFB-10/AC11 | offb10_accounts.feature: the account keeps its roles, names and e-mail |
| OFFB-11/AC1 | offb11_attempt_record.feature: a COMPLETED attempt reads back with every member, the reason and the operator |
| OFFB-11/AC2 | offb08_stopped.feature: the stopped attempt reads back with the same outcomes<br>offb11_attempt_record.feature: a STOPPED attempt shows every check and the count of each FAILED check |
| OFFB-11/AC3 | offb11_attempt_record.feature: an INTERRUPTED attempt reads back with the counts of its answer |
| OFFB-11/AC4 | offb03_refusals.feature: the Identity Provider cannot be reached on the participant read: 503 and nothing changes<br>offb11_attempt_record.feature: a refused call leaves no attempt record and one log line with the correlation id<br>offb11_attempt_record.feature: the log line of a refusal with a valid token carries the caller's user id |
| OFFB-11/AC5 | offb11_attempt_record.feature: reading an attempt without IATTR_M gives 403 |
| OFFB-11/AC6 | offb11_attempt_record.feature: an attempt read under another participant gives 404<br>offb11_attempt_record.feature: an unknown attempt id gives 404 |
| OFFB-11/AC7 | offb11_attempt_record.feature: reading an attempt without a token gives 401 |
| OFFB-11/AC8 | offb11_attempt_record.feature: an id that is not a UUID gives 400 |
| OFFB-11/AC9 | offb11_attempt_record.feature: an Accept header without JSON gives 406 |
| OFFB-11/AC10 | offb11_attempt_record.feature: the store is unavailable: reading an attempt gives 503 |
| OFFB-11/AC12 | offb11_attempt_record.feature: a read gives the same values later, also after a later attempt |
| OFFB-11/AC13 | offb11_attempt_record.feature: a COMPLETED attempt reads back with every member, the reason and the operator |
| OFFB-11/AC14 | offb11_attempt_record.feature: neither the log line nor the record hold the e-mail address or a token |
| OFFB-11/AC15 | offb11_attempt_record.feature: the database role of the service cannot update or delete attempt entries<br>offb11_attempt_record.feature: the log line holds the attempt record as a nested object |
| OFFB-11/AC16 | offb11_attempt_record.feature: a running attempt is not found, and found once it has ended |
| OFFB-11/AC17 | offb03_refusals.feature: every refusal is a D4 problem without internals |
| OFFB-11/AC18 | offb11_attempt_record.feature: the store is lost before the end entry: 503, then the recovery job records COMPLETED and releases one e-mail |
| OFFB-12/AC1 | offb12_notification.feature: one plain EmailNotification is published for a COMPLETED attempt |
| OFFB-12/AC2 | offb12_notification.feature: once the message is on the topic the attempt reads notification SENT |
| OFFB-12/AC3 | offb08_stopped.feature: active contracts stop the attempt, nothing is changed and no e-mail is written<br>offb12_notification.feature: STOPPED and INTERRUPTED attempts write no e-mail<br>offb12_notification.feature: a COMPLETED attempt without applicantEmail is NO_ADDRESS and writes no e-mail |
| OFFB-12/AC4 | offb12_notification.feature: Kafka is down: the attempt completes, notification stays QUEUED, and is SENT within 30 seconds after Kafka is back |
| OFFB-12/AC5 | offb12_notification.feature: an INTERRUPTED attempt followed by a COMPLETED repeat gives one e-mail, from the repeat |
| OFFB-12/AC6 | offb12_notification.feature: a restart before the relay published still gives the e-mail, every copy with the same attempt id |
| OFFB-12/AC7 | offb03_refusals.feature: an OFFBOARDED participant gives 409 invalidState and nothing else is called |
| OFFB-12/AC8 | none: A check of the AsyncAPI artefact in the build gate (D155), not behaviour. |
| OFFB-12/AC9 | offb12_notification.feature: one plain EmailNotification is published for a COMPLETED attempt |
| OFFB-12/AC10 | offb12_notification.feature: the notice is rendered with the stack values and the local date of the governance authority |
| OFFB-12/AC12 | offb12_notification.feature: line breaks in the organization do not reach the subject or the message |
| OFFB-18/AC1 | offb18_ui_start.feature: the Off-board action is offered in the list for an ACTIVE participant that is not the authority |
| OFFB-18/AC2 | offb18_ui_start.feature: the Off-board action is offered on the detail page |
| OFFB-18/AC3 | offb18_ui_start.feature: choosing Off-board opens the confirmation dialog without a call |
| OFFB-18/AC4 | offb18_ui_start.feature: confirming with a reason sends one off-boarding call |
| OFFB-18/AC5 | offb18_ui_start.feature: cancelling the dialog makes no call |
| OFFB-18/AC6 | offb18_ui_start.feature: the Off-board action is not offered when not allowed |
| OFFB-18/AC7 | offb18_ui_start.feature: an OFFBOARDING participant offers the repeat action |
| OFFB-18/AC8 | offb18_ui_start.feature: the running state is shown until the answer or 75 seconds |
| OFFB-18/AC9 | offb18_ui_start.feature: an invalid reason disables the confirm button |
| OFFB-18/AC10 | offb18_ui_start.feature: a running off-boarding cannot be cancelled by leaving |
| OFFB-18/AC11 | offb18_ui_start.feature: keyboard focus follows the dialog |
| OFFB-19/AC1 | offb19_ui_result.feature: a COMPLETED answer |
| OFFB-19/AC2 | offb19_ui_result.feature: a STOPPED answer with a FAILED contract check |
| OFFB-19/AC3 | offb19_ui_result.feature: a NOT_POSSIBLE check is shown as not performed |
| OFFB-19/AC4 | offb19_ui_result.feature: two FAILED checks are shown together |
| OFFB-19/AC5 | offb19_ui_result.feature: an INTERRUPTED answer |
| OFFB-19/AC6 | offb19_ui_result.feature: the repeat asks for confirmation first |
| OFFB-19/AC7 | offb19_ui_result.feature: a NOT_APPLICABLE check is not shown as failed |
| OFFB-19/AC8 | offb19_ui_result.feature: 409 invalidState |
| OFFB-19/AC9 | offb19_ui_result.feature: 409 resourceInUse |
| OFFB-19/AC10 | offb19_ui_result.feature: 403, 404, 500 and 503 |
| OFFB-19/AC11 | offb19_ui_result.feature: the list shows the current status after an attempt |
| OFFB-19/AC12 | offb19_ui_result.feature: COMPLETED with NO_ADDRESS |
| OFFB-19/AC13 | offb19_ui_result.feature: 401 authenticationRequired |
| OFFB-19/AC14 | offb19_ui_result.feature: 400, 406 and unknown answers |
| OFFB-19/AC15 | offb19_ui_result.feature: no answer within 75 seconds |
| OFFB-19/AC16 | offb19_ui_result.feature: 409 invalidState text matches what was read |
| OFFB-19/AC17 | offb19_ui_result.feature: an error with P OFFBOARDING offers the repeat |
| OFFB-19/AC18 | offb19_ui_result.feature: the STOPPED advice matches the outcomes |
| OFFB-20/AC1 | offb20_ui_list.feature: a status column |
| OFFB-20/AC2 | offb20_ui_list.feature: the detail page shows the status |
| OFFB-20/AC3 | offb20_ui_list.feature: an OFFBOARDED participant is listed |
| OFFB-20/AC4 | offb20_ui_list.feature: filter on Offboarded |
| OFFB-20/AC5 | offb20_ui_list.feature: OFFBOARDING is not shown as final |
| OFFB-20/AC6 | offb20_ui_list.feature: clearing the filter |
| OFFB-20/AC7 | offb20_ui_list.feature: filter on two statuses |
| OFFB-20/AC8 | offb20_ui_list.feature: actions while OFFBOARDING |
| OFFB-20/AC9 | offb20_ui_list.feature: actions when OFFBOARDED |
| OFFB-20/AC10 | offb20_ui_list.feature: the filter and the page are kept in the page address |
| OFFB-20/AC11 | offb20_ui_list.feature: an unknown status in the page address is dropped |
| OFFB-25/AC1 | offb25_forced_request.feature: a forced request is recorded PENDING with the stopped attempt, the reason and an expiry after 3 working days |
| OFFB-25/AC2 | offb25_forced_request.feature: a body without reason gives 400 and no request is recorded<br>offb25_forced_request.feature: an invalid reason gives 400 and no request is recorded |
| OFFB-25/AC3 | offb25_forced_request.feature: a latest attempt with a FAILED check is never overridden<br>offb25_forced_request.feature: a participant without any attempt cannot be forced |
| OFFB-25/AC4 | offb25_forced_request.feature: an OFFBOARDING or OFFBOARDED participant cannot be forced<br>offb25_forced_request.feature: the governance authority cannot be forced |
| OFFB-25/AC5 | offb25_forced_request.feature: a request while an attempt runs gives 409 resourceInUse<br>offb25_forced_request.feature: a second request while one is PENDING gives 409 resourceInUse |
| OFFB-25/AC6 | offb25_forced_request.feature: a PENDING request is listed for states=PENDING<br>offb25_forced_request.feature: after the short expiry the request is EXPIRED, no longer PENDING, and cannot be confirmed |
| OFFB-25/AC7 | offb25_forced_request.feature: a CONFIRMED request cannot be cancelled<br>offb25_forced_request.feature: an EXPIRED request cannot be cancelled<br>offb25_forced_request.feature: the requester or another operator cancels a PENDING request; a second cancellation gives 409 |
| OFFB-25/AC8 | offb25_forced_request.feature: without IATTR_M a creation gives 403 and no request is recorded<br>offb25_forced_request.feature: without IATTR_M the creation, the list and the cancellation give 403 and nothing changes<br>offb25_forced_request.feature: without a token the creation, the list and the cancellation give 401 and nothing changes |
| OFFB-25/AC9 | offb25_forced_request.feature: a body not sent as application/json gives 415 |
| OFFB-25/AC10 | offb25_forced_request.feature: an unknown participant gives 404 after the participant read |
| OFFB-25/AC11 | offb25_forced_request.feature: an Accept header without JSON gives 406 and no request is recorded |
| OFFB-25/AC13 | offb25_forced_request.feature: the Identity Provider cannot be reached: the creation gives 503 and no request is recorded |
| OFFB-25/AC14 | offb25_forced_request.feature: the list of an unknown participant gives 404, never an empty list |
| OFFB-25/AC15 | offb25_forced_request.feature: the list with an Accept header without JSON gives 406 |
| OFFB-25/AC17 | offb25_forced_request.feature: the list while the Identity Provider cannot be reached gives 503 |
| OFFB-25/AC18 | offb25_forced_request.feature: cancelling a request of an unknown participant gives 404<br>offb25_forced_request.feature: cancelling an unknown request gives 404 |
| OFFB-25/AC19 | offb25_forced_request.feature: cancelling with an Accept header without JSON gives 406 and the request stays PENDING |
| OFFB-25/AC21 | offb25_forced_request.feature: cancelling while the Identity Provider cannot be reached gives 503 and the request stays PENDING |
| OFFB-25/AC22 | offb25_forced_request.feature: a request on Saturday counts from Monday 00:00 local time |
| OFFB-25/AC23 | offb25_forced_request.feature: the local time of day is kept across the end of summer time |
| OFFB-26/AC1 | offb26_forced_confirm.feature: a second operator confirms and the participant is offboarded with result FORCED |
| OFFB-26/AC2 | offb26_forced_confirm.feature: the requester cannot confirm their own request |
| OFFB-26/AC3 | offb26_forced_confirm.feature: a check that now finds something active stops the forced attempt and the request is used up |
| OFFB-26/AC4 | offb25_forced_request.feature: after the short expiry the request is EXPIRED, no longer PENDING, and cannot be confirmed<br>offb26_forced_confirm.feature: a CANCELLED request cannot be confirmed<br>offb26_forced_confirm.feature: a CONFIRMED request cannot be confirmed again |
| OFFB-26/AC5 | offb26_forced_confirm.feature: the forced off-boarding changes P in the same order as a COMPLETED attempt and sends one e-mail |
| OFFB-26/AC6 | offb26_forced_confirm.feature: a failed revocation interrupts the forced attempt; an ordinary repeat completes without checks |
| OFFB-26/AC7 | offb26_forced_confirm.feature: a participant set to OFFBOARDING or OFFBOARDED in the meantime gives 409 invalidState |
| OFFB-26/AC8 | offb26_forced_confirm.feature: a running attempt gives 409 resourceInUse and the request stays PENDING |
| OFFB-26/AC9 | offb26_forced_confirm.feature: without IATTR_M the confirmation gives 403 and nothing runs<br>offb26_forced_confirm.feature: without a token the confirmation gives 401 and nothing runs |
| OFFB-26/AC10 | offb26_forced_confirm.feature: a request id that is not a UUID gives 400 and nothing runs |
| OFFB-26/AC11 | offb26_forced_confirm.feature: an unknown request id gives 404 and nothing runs |
| OFFB-26/AC12 | offb26_forced_confirm.feature: an Accept header without JSON gives 406, nothing runs and the request stays PENDING |
| OFFB-26/AC14 | offb26_forced_confirm.feature: the requester confirming a CANCELLED request gets invalidState, not sameOperator |
| OFFB-27/AC1 | offb27_ui_forced.feature: the stopped result offers Request forced off-boarding |
| OFFB-27/AC2 | offb27_ui_forced.feature: the request dialog |
| OFFB-27/AC3 | offb27_ui_forced.feature: the detail page shows a pending request |
| OFFB-27/AC4 | offb27_ui_forced.feature: the review dialog for another operator |
| OFFB-27/AC5 | offb27_ui_forced.feature: the review dialog for the requester |
| OFFB-27/AC6 | offb27_ui_forced.feature: the FORCED result |
| OFFB-27/AC7 | offb27_ui_forced.feature: 409 answers to confirm or cancel |

## Criteria without a scenario

| Criterion | Reason |
|---|---|
| OFFB-12/AC8 | A check of the AsyncAPI artefact in the build gate (D155), not behaviour. |
| OFFB-1/AC4 | Retired (struck in the specs: the gateway OCSP check lies outside this service). |
| OFFB-2/AC5 | Replaced by D154 (IATTR_M as a client role of offboarding-be is accepted); see the D154 scenarios. |
| OFFB-3/AC10 | D118: forced internal fault, service tests only (A35). |
| OFFB-4/AC8 | D118: not black-box testable. |
| OFFB-4/AC9 | D118: not black-box testable. |
| OFFB-11/AC11 | D118: forced internal fault (A35). |
| OFFB-12/AC11 | D118: start-up refusal, service tests only. |
| OFFB-25/AC12 | D118: forced internal fault (A35). |
| OFFB-25/AC16 | D118: forced internal fault (A35). |
| OFFB-25/AC20 | D118: forced internal fault (A35). |
| OFFB-26/AC13 | D118: forced internal fault (A35). |
| OFFB-7/AC4 | D118: host outside .example (A34). |
| OFFB-7/AC12 | D118: private address (A34). |
| OFFB-7/AC14 | D118: allowed suffix changed (A34). |
| OFFB-12/AC12 (over 255 characters) | D151: the 255 cut is defence in depth, not a suite case. The line-break half is covered. |

## Decisions and their scenarios

| Decision | Topic | Scenarios |
|---|---|---|
| D101 | Source hierarchy; the decisions of steps 1 to 5 stand as written | none: Source hierarchy for the writers; nothing to observe. |
| D102 | Scope of the build: what is built, what is a stub | none: Scope of the build (what is built, what is stubbed); the stubs follow it. |
| D103 | A neighbour's state is observed through the stub's request journal | offb01_offboard_completed.feature: the mark, the suspensions, the revocations and the final status come in the specified order |
| D104 | credentialId of an agent's server certificate | none: Replaced by D119. |
| D105 | Onboarding getParticipantTier1Users: the answer the stub gives | offb10_accounts.feature: the recorded accounts are disabled with the service token; an unrecorded account of the same organisation stays enabled |
| D106 | O3: the Catalogue counts by issuer | offb06_resource_check.feature: the Catalogue path carries the Identity Provider id of P and a service token |
| D107 | O4: negotiations are read through the EDC Connector Adapter | none: How a Contract Manager counts negotiations (EDC adapter) is inside the agent, not observable at this service; the stub reports the counts. |
| D108 | O5: an agent without the active contract check | offb07_check_failures.feature: an agent without the active contract check makes the check NOT_POSSIBLE |
| D109 | C1: an active negotiation is any state other than FINALIZED or TERMINATED | offb05_contract_check.feature: a negotiation in progress counts as active |
| D110 | C2: an expired agreement is not counted | none: Expired agreements are counted inside the Contract Manager; the stub reports the counts. |
| D111 | U1: participant list layout as the design assumes | offb20_ui_list.feature: a status column |
| D112 | 3 working days: Monday to Friday in the time zone of the governance authority agent | offb25_forced_request.feature: a forced request is recorded PENDING with the stopped attempt, the reason and an expiry after 3 working days<br>offb25_forced_request.feature: a request on Saturday counts from Monday 00:00 local time<br>offb25_forced_request.feature: the local time of day is kept across the end of summer time |
| D113 | Refused calls are counted for the alert | offb02_access.feature: a refused call raises the refused-call counter for its operation and status |
| D114 | The conceptual model of section 7 holds the domain names | none: Domain names of the data model; a design review item, not behaviour. |
| D115 | Glossary terms for the build | none: Glossary terms; documentation. |
| E101 | Identity provider: Keycloak, realm simpl, with token exchange | offb01_offboard_completed.feature: each neighbour call carries the token the specs give it |
| E102 | Stubs of the governance authority side: WireMock | offb01_offboard_completed.feature: the mark, the suspensions, the revocations and the final status come in the specified order |
| E103 | Participant agents: network, host names, certificates | none: the host list of E103 is replaced by E112, which the agent scenarios carry. |
| E104 | Store: PostgreSQL | offb11_attempt_record.feature: the database role of the service cannot update or delete attempt entries |
| E105 | Messaging: Kafka; the Notification Service is not run | offb12_notification.feature: one plain EmailNotification is published for a COMPLETED attempt |
| E106 | Ports and base paths | x_observability_operations.feature: the health endpoints answer on the management port |
| E107 | Configuration and test durations | offb04_concurrency.feature: a revocation that never answers ends the attempt INTERRUPTED within 60 seconds and releases the lock<br>offb07_check_failures.feature: a Contract Manager that never answers makes the check NOT_POSSIBLE<br>offb07_check_failures.feature: a timeout followed by an answer on the first retry passes the check<br>offb07_check_failures.feature: two agents and the Catalogue that never answer are called in parallel and the answer comes within 60 seconds<br>offb25_forced_request.feature: after the short expiry the request is EXPIRED, no longer PENDING, and cannot be confirmed<br>offb25_forced_request.feature: an EXPIRED request cannot be cancelled |
| E108 | Fault injection and test controls | offb12_notification.feature: Kafka is down: the attempt completes, notification stays QUEUED, and is SENT within 30 seconds after Kafka is back |
| E109 | UI: a standalone app in place of the Identity Provider frontend | offb18_ui_start.feature: a running off-boarding cannot be cancelled by leaving<br>offb18_ui_start.feature: an OFFBOARDING participant offers the repeat action<br>offb18_ui_start.feature: an invalid reason disables the confirm button<br>offb18_ui_start.feature: cancelling the dialog makes no call<br>offb18_ui_start.feature: choosing Off-board opens the confirmation dialog without a call<br>offb18_ui_start.feature: confirming with a reason sends one off-boarding call<br>offb18_ui_start.feature: keyboard focus follows the dialog<br>offb18_ui_start.feature: the Off-board action is not offered when not allowed<br>offb18_ui_start.feature: the Off-board action is offered in the list for an ACTIVE participant that is not the authority<br>offb18_ui_start.feature: the Off-board action is offered on the detail page<br>offb18_ui_start.feature: the running state is shown until the answer or 75 seconds<br>offb19_ui_result.feature: 400, 406 and unknown answers<br>offb19_ui_result.feature: 401 authenticationRequired<br>offb19_ui_result.feature: 403, 404, 500 and 503<br>offb19_ui_result.feature: 409 invalidState<br>offb19_ui_result.feature: 409 invalidState text matches what was read<br>offb19_ui_result.feature: 409 resourceInUse<br>offb19_ui_result.feature: COMPLETED with NO_ADDRESS<br>offb19_ui_result.feature: a COMPLETED answer<br>offb19_ui_result.feature: a NOT_APPLICABLE check is not shown as failed<br>offb19_ui_result.feature: a NOT_POSSIBLE check is shown as not performed<br>offb19_ui_result.feature: a STOPPED answer with a FAILED contract check<br>offb19_ui_result.feature: an INTERRUPTED answer<br>offb19_ui_result.feature: an error with P OFFBOARDING offers the repeat<br>offb19_ui_result.feature: no answer within 75 seconds<br>offb19_ui_result.feature: the STOPPED advice matches the outcomes<br>offb19_ui_result.feature: the list shows the current status after an attempt<br>offb19_ui_result.feature: the repeat asks for confirmation first<br>offb19_ui_result.feature: two FAILED checks are shown together<br>offb20_ui_list.feature: OFFBOARDING is not shown as final<br>offb20_ui_list.feature: a status column<br>offb20_ui_list.feature: actions when OFFBOARDED<br>offb20_ui_list.feature: actions while OFFBOARDING<br>offb20_ui_list.feature: an OFFBOARDED participant is listed<br>offb20_ui_list.feature: an unknown status in the page address is dropped<br>offb20_ui_list.feature: clearing the filter<br>offb20_ui_list.feature: filter on Offboarded<br>offb20_ui_list.feature: filter on two statuses<br>offb20_ui_list.feature: the detail page shows the status<br>offb20_ui_list.feature: the filter and the page are kept in the page address<br>offb27_ui_forced.feature: 409 answers to confirm or cancel<br>offb27_ui_forced.feature: the FORCED result<br>offb27_ui_forced.feature: the detail page shows a pending request<br>offb27_ui_forced.feature: the request dialog<br>offb27_ui_forced.feature: the review dialog for another operator<br>offb27_ui_forced.feature: the review dialog for the requester<br>offb27_ui_forced.feature: the stopped result offers Request forced off-boarding |
| E110 | Reuse choices for the remaining capabilities | none: Library reuse choices; not observable over HTTP. |
| Q101 | Response time (performance efficiency) | none: Response times: checked by the load test (load/locustfile.py), not by a scenario. |
| Q102 | Throughput | none: Throughput: checked by the load test (load/locustfile.py), not by a scenario. |
| Q103 | Limits and bounded resources (NFR-04, NFR-05) | offb03_refusals.feature: a body above 16 KiB gives 413 and nothing is called<br>offb03_refusals.feature: a missing, too short, too long or blank reason gives 400 and nothing is called<br>offb05_contract_check.feature: 21 agents: the first 20 in list order are asked, the 21st is not, and the check is NOT_POSSIBLE<br>offb07_check_failures.feature: two agents and the Catalogue that never answer are called in parallel and the answer comes within 60 seconds<br>offb09_interrupted.feature: 150 VALID credentials are read in pages of 100, suspended and revoked<br>offb25_forced_request.feature: a second request while one is PENDING gives 409 resourceInUse |
| Q104 | Availability, recovery and backup (NFR-06) | offb11_attempt_record.feature: the store is lost before the end entry: 503, then the recovery job records COMPLETED and releases one e-mail<br>x_observability_operations.feature: an attempt survives a dump, drop and restore of the database<br>x_observability_operations.feature: the health endpoints answer on the management port |
| Q105 | Design load and scaling (NFR-12) | none: Design load and horizontal scaling: needs a scaled deployment; the two-instance scenarios (OFFB-4/AC2) cover shared state only. |
| Q106 | Maintainability (NFR-09) | none: Maintainability: a code review item. |
| Q107 | Recoverability of jobs and shutdown (NFR-07) | offb09_interrupted.feature: the service stops after OFFBOARDED and before the end entry: the recovery job records COMPLETED and releases the e-mail<br>offb09_interrupted.feature: the service stops while P is OFFBOARDING: the recovery job records INTERRUPTED and no e-mail<br>offb12_notification.feature: a restart before the relay published still gives the e-mail, every copy with the same attempt id<br>x_observability_operations.feature: SIGTERM during an attempt: the container exits within 20 seconds and the attempt gets an end entry |
| Q108 | Observability (NFR-08) | offb11_attempt_record.feature: the log line holds the attempt record as a nested object<br>x_observability_operations.feature: a given traceparent is continued on the neighbour calls and the notice carries a traceparent<br>x_observability_operations.feature: a valid correlation id is returned, sent to the Identity Provider, put on the notice and in the logs<br>x_observability_operations.feature: the management port exposes the decided metrics |
| D116 | Answers to factory run 1 are in the specs and win over earlier decisions | none: Source hierarchy (answers of run 1 in the specs); nothing to observe. |
| D117 | Scope of run 2: the new story OFFB-31 and the new criteria of stubbed stories are not built | none: Scope of run 2 (OFFB-31 and stubbed stories not built); applied by choosing the live stories. |
| D118 | Criteria not verifiable black box (A34, A35) | none: Lists the 12 criteria that are not black-box testable; they are listed as not covered below. Its container controls are used throughout. |
| D119 | credentialId within the published 64 characters (O8 assumed) | offb05_contract_check.feature: zero agreements and negotiations pass the contract check |
| E111 | Test tokens: short lifespan, other audience, other issuer (O9) | offb02_access.feature: an invalid token is answered 401 and nothing is checked |
| E112 | Agent hosts: one per participant, own certificate, a default host (A33, A34, A41) | offb05_contract_check.feature: the agent call carries no operator token<br>offb05_contract_check.feature: zero agreements and negotiations pass the contract check<br>offb07_check_failures.feature: an agent that presents another VALID agent credential of the same participant is trusted<br>offb07_check_failures.feature: an agent that presents the certificate of another participant is not trusted |
| E113 | Identity Provider stub keeps the participant status (C32) | offb01_offboard_completed.feature: after a COMPLETED attempt the Identity Provider shows the participant OFFBOARDED and its credentials REVOKED |
| D120 | Body checks: 415 before 400, and no body is 400 | offb03_refusals.feature: a JSON body without reason gives 400<br>offb03_refusals.feature: a body not sent as application/json gives 415 and nothing is called<br>offb25_forced_request.feature: a body not sent as application/json gives 415<br>offb25_forced_request.feature: a body without reason gives 400 and no request is recorded<br>x_http_contract.feature: a JSON body that is not valid JSON or fails the schema gives 400<br>x_http_contract.feature: a JSON request without body gives 400<br>x_http_contract.feature: a body of another type for a malformed participant id gives 415 before 400<br>x_http_contract.feature: a large body of another type gives 415 before 413<br>x_http_contract.feature: a multipart type without boundary gives 415, never 500<br>x_http_contract.feature: a request without body and without content type gives 400 naming the missing reason<br>x_http_contract.feature: the JSON body null gives 400 |
| D121 | Reads allowed before the confirm, Accept and same-operator checks | offb03_refusals.feature: an Accept header without JSON gives 406 and nothing changes<br>offb26_forced_confirm.feature: an Accept header without JSON gives 406, nothing runs and the request stays PENDING<br>offb26_forced_confirm.feature: the requester cannot confirm their own request |
| E114 | Test user with IATTR_M as a client role only | offb02_access.feature: IATTR_M as a client role of offboarding-be is accepted |
| E115 | PostgreSQL container name in the build profile | x_observability_operations.feature: an attempt survives a dump, drop and restore of the database |
| E116 | Identity Provider stub keeps credential state | offb01_offboard_completed.feature: after a COMPLETED attempt the Identity Provider shows the participant OFFBOARDED and its credentials REVOKED<br>offb09_interrupted.feature: one failed revocation: every credential is tried, the attempt is INTERRUPTED and P stays OFFBOARDING |
| E117 | Test clock for the forced-request expiry | offb02_access.feature: the test clock does not drive token validation<br>offb12_notification.feature: the notice is rendered with the stack values and the local date of the governance authority<br>offb25_forced_request.feature: a request on Saturday counts from Monday 00:00 local time<br>offb25_forced_request.feature: the local time of day is kept across the end of summer time |
| D122 | No clock skew on token expiry | offb02_access.feature: an invalid token is answered 401 and nothing is checked |
| D123 | Audit retention through a separate purge role | offb11_attempt_record.feature: the database role of the service cannot update or delete attempt entries |
| E118 | Participants network range is configurable | none: Participants network range; stack configuration. |
| D124 | Stack-only build: rules in scope and documents to ship | none: Documents to ship and rules out of scope; a design review item. |
| D125 | Restore and shutdown are tested by the suite | x_observability_operations.feature: SIGTERM during an attempt: the container exits within 20 seconds and the attempt gets an end entry<br>x_observability_operations.feature: an attempt survives a dump, drop and restore of the database |
| D126 | What the per-agent circuit breaker counts | offb07_check_failures.feature: after 5 failed calls the breaker of the agent is open and the agent is not called |
| D127 | Correlation id end to end | x_observability_operations.feature: a valid correlation id is returned, sent to the Identity Provider, put on the notice and in the logs<br>x_observability_operations.feature: an invalid correlation id is replaced by a generated UUID<br>x_observability_operations.feature: without a correlation id the service generates one |
| D128 | Third-party test image findings | none: Findings on third-party test images; no behaviour of the service. |
| D129 | The UI counts in the build verdict | offb18_ui_start.feature: a running off-boarding cannot be cancelled by leaving<br>offb18_ui_start.feature: an OFFBOARDING participant offers the repeat action<br>offb18_ui_start.feature: an invalid reason disables the confirm button<br>offb18_ui_start.feature: cancelling the dialog makes no call<br>offb18_ui_start.feature: choosing Off-board opens the confirmation dialog without a call<br>offb18_ui_start.feature: confirming with a reason sends one off-boarding call<br>offb18_ui_start.feature: keyboard focus follows the dialog<br>offb18_ui_start.feature: the Off-board action is not offered when not allowed<br>offb18_ui_start.feature: the Off-board action is offered in the list for an ACTIVE participant that is not the authority<br>offb18_ui_start.feature: the Off-board action is offered on the detail page<br>offb18_ui_start.feature: the running state is shown until the answer or 75 seconds<br>offb19_ui_result.feature: 400, 406 and unknown answers<br>offb19_ui_result.feature: 401 authenticationRequired<br>offb19_ui_result.feature: 403, 404, 500 and 503<br>offb19_ui_result.feature: 409 invalidState<br>offb19_ui_result.feature: 409 invalidState text matches what was read<br>offb19_ui_result.feature: 409 resourceInUse<br>offb19_ui_result.feature: COMPLETED with NO_ADDRESS<br>offb19_ui_result.feature: a COMPLETED answer<br>offb19_ui_result.feature: a NOT_APPLICABLE check is not shown as failed<br>offb19_ui_result.feature: a NOT_POSSIBLE check is shown as not performed<br>offb19_ui_result.feature: a STOPPED answer with a FAILED contract check<br>offb19_ui_result.feature: an INTERRUPTED answer<br>offb19_ui_result.feature: an error with P OFFBOARDING offers the repeat<br>offb19_ui_result.feature: no answer within 75 seconds<br>offb19_ui_result.feature: the STOPPED advice matches the outcomes<br>offb19_ui_result.feature: the list shows the current status after an attempt<br>offb19_ui_result.feature: the repeat asks for confirmation first<br>offb19_ui_result.feature: two FAILED checks are shown together<br>offb20_ui_list.feature: OFFBOARDING is not shown as final<br>offb20_ui_list.feature: a status column<br>offb20_ui_list.feature: actions when OFFBOARDED<br>offb20_ui_list.feature: actions while OFFBOARDING<br>offb20_ui_list.feature: an OFFBOARDED participant is listed<br>offb20_ui_list.feature: an unknown status in the page address is dropped<br>offb20_ui_list.feature: clearing the filter<br>offb20_ui_list.feature: filter on Offboarded<br>offb20_ui_list.feature: filter on two statuses<br>offb20_ui_list.feature: the detail page shows the status<br>offb20_ui_list.feature: the filter and the page are kept in the page address<br>offb27_ui_forced.feature: 409 answers to confirm or cancel<br>offb27_ui_forced.feature: the FORCED result<br>offb27_ui_forced.feature: the detail page shows a pending request<br>offb27_ui_forced.feature: the request dialog<br>offb27_ui_forced.feature: the review dialog for another operator<br>offb27_ui_forced.feature: the review dialog for the requester<br>offb27_ui_forced.feature: the stopped result offers Request forced off-boarding |
| D130 | All suspensions before the first revocation | offb01_offboard_completed.feature: the mark, the suspensions, the revocations and the final status come in the specified order<br>offb09_interrupted.feature: every revocation fails: both credentials are SUSPENDED while P waits for the repeat<br>offb09_interrupted.feature: one failed revocation: every credential is tried, the attempt is INTERRUPTED and P stays OFFBOARDING<br>offb26_forced_confirm.feature: the forced off-boarding changes P in the same order as a COMPLETED attempt and sends one e-mail |
| D131 | The forced-request list needs the Identity Provider | offb25_forced_request.feature: the list while the Identity Provider cannot be reached gives 503 |
| D132 | Order of status and lock checks per operation | offb04_concurrency.feature: an OFFBOARDED participant with a lock still held gets invalidState, not resourceInUse |
| D133 | Retry for neighbour writes and reads | offb03_refusals.feature: the Identity Provider cannot be reached on the participant read: 503 and nothing changes<br>offb03_refusals.feature: the mark times out but the Identity Provider made the change: the attempt goes on<br>offb07_check_failures.feature: a 500 answer is not retried and makes the check NOT_POSSIBLE<br>offb07_check_failures.feature: a 502, 503 or 504 on every try is retried twice, after 1 and 2 seconds<br>offb07_check_failures.feature: a Catalogue that answers 503 on every try makes the check NOT_POSSIBLE<br>offb09_interrupted.feature: the final status change fails: INTERRUPTED and recorded, not a 500<br>offb10_accounts.feature: Onboarding cannot give the recorded ids: INTERRUPTED and no account update |
| D134 | How a failed read-back after the mark is set up | offb03_refusals.feature: the mark fails and reading back fails, but P is OFFBOARDING: the recovery job closes the entry as recovered<br>offb03_refusals.feature: the mark fails and reading back fails: 503, and the recovery job closes the start entry as void<br>offb03_refusals.feature: the mark fails and reading back shows ACTIVE: 503, nothing changed, no attempt recorded |
| D135 | Agent certificate matches any VALID agent credential of P | offb05_contract_check.feature: the agent call carries no operator token<br>offb07_check_failures.feature: an agent that presents another VALID agent credential of the same participant is trusted<br>offb07_check_failures.feature: an agent that presents the certificate of another participant is not trusted |
| D136 | Failed credential read before a revocation | offb09_interrupted.feature: a failed read of a credential before its revocation counts as a failed revocation |
| D137 | Location header is a path | offb01_offboard_completed.feature: the Location header is the path of the attempt and reading it gives the same attempt<br>offb08_stopped.feature: the stopped attempt reads back with the same outcomes<br>offb25_forced_request.feature: a forced request is recorded PENDING with the stopped attempt, the reason and an expiry after 3 working days<br>offb26_forced_confirm.feature: a second operator confirms and the participant is offboarded with result FORCED |
| D138 | Header injection: only line breaks are removed | offb12_notification.feature: line breaks in the organization do not reach the subject or the message |
| D139 | Trace context, log fields and metric names | offb11_attempt_record.feature: the log line holds the attempt record as a nested object<br>x_observability_operations.feature: a given traceparent is continued on the neighbour calls and the notice carries a traceparent<br>x_observability_operations.feature: the management port exposes the decided metrics |
| D140 | Every job runs under a lock; notices carry an event id | offb12_notification.feature: one plain EmailNotification is published for a COMPLETED attempt |
| D141 | Data models are delivered, never "not applicable" | none: Content of docs/data-model.md; a design review item. |
| D142 | 405 for every method a path does not declare | offb03_refusals.feature: an undeclared method gives 405 with Allow and nothing is recorded<br>x_http_contract.feature: an undeclared method with a body of another type gives 405 before 415<br>x_http_contract.feature: an unknown path gives 404 in the D4 form<br>x_http_contract.feature: every undeclared method on a declared path gives 405 with the declared methods in Allow |
| D143 | Unknown and malformed query parameters | x_http_contract.feature: a malformed query string or a wrong value of a declared parameter gives 400, never 500<br>x_http_contract.feature: an undeclared query parameter is ignored |
| E119 | Proxies re-resolve their upstreams | none: nginx re-resolves upstreams; stack configuration, exercised indirectly by the restart scenarios. |
| E120 | The test clock does not drive token validation | offb02_access.feature: the test clock does not drive token validation<br>offb25_forced_request.feature: a request on Saturday counts from Monday 00:00 local time<br>offb25_forced_request.feature: the local time of day is kept across the end of summer time |
| E121 | Notice configuration of the stack follows OFFB-12/AC10 | offb12_notification.feature: the notice is rendered with the stack values and the local date of the governance authority |
| D144 | One refused-call counter | offb02_access.feature: a refused call raises the refused-call counter for its operation and status<br>x_observability_operations.feature: a refusal raises the refused-call counter that carries the reason<br>x_observability_operations.feature: the management port exposes the decided metrics |
| D145 | Agent order for the 20-agent limit | offb05_contract_check.feature: 21 agents: the first 20 in list order are asked, the 21st is not, and the check is NOT_POSSIBLE |
| D146 | A passed expiresAt shows EXPIRED at once | offb25_forced_request.feature: a PENDING request is listed for states=PENDING<br>offb25_forced_request.feature: after the short expiry the request is EXPIRED, no longer PENDING, and cannot be confirmed |
| D147 | Breaker opens after 5 consecutive failures | offb07_check_failures.feature: after 5 failed calls the breaker of the agent is open and the agent is not called |
| D148 | An OFFBOARDED participant always answers 409 | offb03_refusals.feature: an OFFBOARDED participant gives 409 invalidState and nothing else is called<br>offb04_concurrency.feature: an OFFBOARDED participant with a lock still held gets invalidState, not resourceInUse |
| D149 | Credential lists: VALID once, then SUSPENDED | offb01_offboard_completed.feature: an ACTIVE provider and consumer whose checks pass is offboarded with result COMPLETED<br>offb01_offboard_completed.feature: the mark, the suspensions, the revocations and the final status come in the specified order<br>offb09_interrupted.feature: 150 VALID credentials are read in pages of 100, suspended and revoked |
| D150 | One exchanged token for all credential lists | offb01_offboard_completed.feature: each neighbour call carries the token the specs give it<br>offb05_contract_check.feature: no agent and no credential in any status: NOT_APPLICABLE, read with one exchanged token |
| D151 | The 255 cut is defence in depth, not a suite case | offb12_notification.feature: line breaks in the organization do not reach the subject or the message |
| D152 | Every check runs and shows its own outcome | offb01_offboard_completed.feature: an ACTIVE provider and consumer whose checks pass is offboarded with result COMPLETED<br>offb05_contract_check.feature: an agent whose latest credential is not VALID is not asked, so the check is NOT_POSSIBLE<br>offb06_resource_check.feature: a provider and consumer gets both checks<br>offb08_stopped.feature: active contracts stop the attempt, nothing is changed and no e-mail is written<br>offb08_stopped.feature: both checks fail and both counts are shown<br>offb26_forced_confirm.feature: a check that now finds something active stops the forced attempt and the request is used up |
| D153 | Order of 401, 403, 404, 405, 415 and 400 | offb02_access.feature: without IATTR_M the role check comes before the participant id checks<br>offb03_refusals.feature: a participant id that is not a UUID gives 400 and the Identity Provider is not called<br>offb03_refusals.feature: an undeclared method gives 405 with Allow and nothing is recorded<br>x_http_contract.feature: a body of another type for a malformed participant id gives 415 before 400<br>x_http_contract.feature: a large JSON body for a malformed participant id gives 413 before 400<br>x_http_contract.feature: a large body of another type gives 415 before 413<br>x_http_contract.feature: an undeclared method with a body of another type gives 405 before 415<br>x_http_contract.feature: an unknown path gives 404 in the D4 form<br>x_http_contract.feature: every undeclared method on a declared path gives 405 with the declared methods in Allow<br>x_http_contract.feature: no token on an unknown path gives 401 first<br>x_http_contract.feature: without IATTR_M an undeclared method gives 403 before 405 |
| D154 | E114 stands: IATTR_M as a client role of offboarding-be is accepted | offb02_access.feature: IATTR_M as a client role of another client is refused with 403<br>offb02_access.feature: IATTR_M as a client role of offboarding-be is accepted |
| D155 | Two criteria without a suite scenario | offb11_attempt_record.feature: a running attempt is not found, and found once it has ended |
| D156 | A confirmation answers the attempt as the schema declares | offb26_forced_confirm.feature: a second operator confirms and the participant is offboarded with result FORCED<br>offb26_forced_confirm.feature: the confirmation answer equals the attempt as read |
| D157 | Provisional availability, RTO and RPO | none: Availability, RTO and RPO figures; only the restore part is testable (D125 scenario). |
| D158 | More platform rules not applicable; CDM style | none: Platform rules not applicable and CDM style; documentation. |
| E122 | Backup and restore run as the schema owner | x_observability_operations.feature: an attempt survives a dump, drop and restore of the database |
| E123 | Restart time and lock scenarios | offb03_refusals.feature: the mark fails and reading back fails, but P is OFFBOARDING: the recovery job closes the entry as recovered<br>offb03_refusals.feature: the mark fails and reading back fails: 503, and the recovery job closes the start entry as void<br>offb04_concurrency.feature: the instance that held the lock crashed and the lock has expired: a new call is not refused<br>offb04_concurrency.feature: the instance that holds the lock crashed less than 120 seconds ago: 409 resourceInUse<br>offb04_concurrency.feature: two calls at the same moment on two instances: one runs, the other gets 409<br>offb09_interrupted.feature: the service stops after OFFBOARDED and before the end entry: the recovery job records COMPLETED and releases the e-mail<br>offb09_interrupted.feature: the service stops while P is OFFBOARDING: the recovery job records INTERRUPTED and no e-mail<br>offb11_attempt_record.feature: the store is lost before the end entry: 503, then the recovery job records COMPLETED and releases one e-mail<br>x_observability_operations.feature: the health endpoints answer on the management port |
| E124 | Stub credential state is per test participant | offb01_offboard_completed.feature: after a COMPLETED attempt the Identity Provider shows the participant OFFBOARDED and its credentials REVOKED<br>offb09_interrupted.feature: the repeat after an interruption skips the checks, revokes what is left and completes |

## Quality targets

| Target | Checked by |
|---|---|
| Q101 response time | Load test `load/locustfile.py` under the Q101 conditions (every stub answers after 100 ms, 1,000 attempts seeded first, both recorded in the report): one task per operation; `reports/load.json` holds p50, p95, p99 and the error rate per operation and compares p95 with 3 s (offboardParticipant, confirmForcedOffboardingRequest), 300 ms (getOffboarding, listForcedOffboardingRequests) and 500 ms (createForcedOffboardingRequest, cancelForcedOffboardingRequest). |
| Q102 throughput | Load test: 5 users at 1 request per second for 10 minutes, about 1 off-boarding per second; total error rate in `reports/load.json` against 0.1 percent. |
| Q103 limits | Scenarios: 413 above 16 KiB (OFFB-3/AC14), reason 20 to 2000 (OFFB-3/AC12, OFFB-25/AC2), one pending request per participant (OFFB-25/AC5), 20 agents (OFFB-5/AC13), parallel calls and the 60 s answer limit (OFFB-7/AC10, OFFB-4/AC7). Pool size and container limits are not observable over HTTP. |
| Q104 availability, backup, restore | Scenarios: dump, drop and restore as the owner (D125), health endpoints. The 99.5 percent, RTO and RPO figures are not measurable in a suite run. |
| Q105 design load and scaling | None: needs a scaled deployment. The two-instance scenario of OFFB-4/AC2 checks shared locking only. |
| Q106 maintainability | None: a code review item. |
| Q107 recovery and shutdown | Scenarios: SIGTERM exit within 20 s with an end entry after restart (D125), recovery after a crash (OFFB-9/AC11, OFFB-11/AC18), relay after a restart (OFFB-12/AC6). |
| Q108 observability | Scenarios: correlation id (D127), traceparent (D139), metric names (D139, D144), the nested attempt record in the log (OFFB-11/AC15). |

## How the suite proves "nothing stored" and "no attempt recorded"

- Forced requests: through the list read (`listForcedOffboardingRequests`), never through a read of a rejected id.
- Attempts: the API has no list of attempts. The suite proves that no attempt was recorded by the absence of effects: no write in the stub journals (D103, D121), no EmailNotification, and no log line that holds an attempt record (member `offboarding`) for the participant in the logs of both backends (OFFB-11/AC15 puts every record in the log).
- Stub state that a criterion reads again (participant status, credential status, user accounts) lives in WireMock scenarios per participant (E113, E116, E124).

## UI scenarios (step 60)

`./run.sh ui` runs every `@ui` scenario in Chromium (Playwright for Python) against UI_URL and writes
`reports/ui.json`; axe results go to `reports/a11y/` and screenshots of failed scenarios to
`reports/ui-screenshots/`. Every scenario starts in a new browser context, without a stored session, and logs in
through Keycloak with the users of E101.

- Automated: all 47 UI criteria (OFFB-18 AC1 to AC11, OFFB-19 AC1 to AC18, OFFB-20 AC1 to AC11, OFFB-27 AC1 to
  AC7) and 5 `@a11y` scenarios (`x_ui_accessibility.feature`, NFR-10): SC1, SC2, D1.1, D1.5 and D2.3. `@manual`: none.
- Result of the run of 7 Dec 2026: 52 scenarios, 51 passed, 1 failed.
- Two scenarios wait for the UI's 75-second limit and are tagged `@slow` (OFFB-18/AC8, OFFB-19/AC15).

What the suite takes from where. Routes `/identity-provider/participants` and `.../{participantId}`, the proxied
paths `/v1/` and `/tier1/v2/` (E109); the address parameter `statuses=` (U9, D129); every visible text and
accessible name from `fixtures/ux-texts.json` (a copy of `specs/ux/texts.json`); the roles P8 names (dialog,
headings, the table with its columns). An action is found as a button or a link with its decided name. Nothing
else is taken from the build. Two texts are not in texts.json and come from the criteria: the button text
"Renew" (OFFB-20 AC8, AC9) and Keycloak's own login form.

How answers are controlled. The participant list is answered in the browser by the suite from the stub's
current record of each of the scenario's participants (so every scenario lists only its own, and a re-read shows
what the Identity Provider stub holds). Where a criterion is about how an answer is shown, the call of the
Offboarding service is held in the browser and released with a canned answer that is validated against
offboarding-v1.yaml; the stub is set first so the UI's re-read matches. Where a criterion is about the whole flow,
the real service answers: OFFB-18/AC4, OFFB-19/AC1 and AC11, OFFB-27/AC2 to AC6 (forced request created through
the API steps or the UI, confirmed and cancelled for real).

### Failures and their class

| Scenario | Class | What differs |
|---|---|---|
| x_ui_accessibility: the participant list SC1 has no WCAG 2.1 AA violation | build differs from the specs (NFR-10, P8 'Label in name', D129 build note of run 4) | axe `label-content-name-mismatch` (WCAG 2.5.3) on the status filter toggle: its visible text is not part of its accessible name. The dialogs D1.1, D1.5, D2.3 and the detail page SC2 have no violation. |

Test-writer bugs found and fixed during the run: the login helper did not wait for the app's script redirect
to Keycloak; the list put the scenario's participant on page 1 of the paged list (OFFB-20/AC10); the
Close-after-401 check missed a fast redirect through the Keycloak login (now read from the navigation log); the
dialog axe checks also scanned the list behind the modal (now scoped to the dialog, P8 names role=dialog).

## Questions

1. D154 (SR-17): no test user holds IATTR_M as a client role of another client, so "another client's client role gets 403" is `@wip`. A user such as `operator-otherclientrole` is needed in the realm.
2. D127 says the correlation id goes on every neighbour and agent call. E112 and A41 describe the agent call without it. The suite checks the Identity Provider calls only.
3. The build profile names no container for the backend on port 8484 (forced-request expiry and lock TTL). The suite finds it with `docker ps --filter publish=8484`; set `LOCK_TTL_CONTAINER` to override.
4. OFFB-3/AC15 names a 503 on the mark; D134 sets up a 500 on the mark and a failed read-back. The suite follows D134.
5. A running attempt has no id in any answer. OFFB-11/AC16 takes the id from the reason of its PATCH calls ("Off-boarding attempt {id}: ..."), which OFFB-1/AC3 fixes.
6. A start entry closed as void (OFFB-3/AC9, AC15) has no id the caller knows. The suite checks that no attempt record is logged and that the lock is released.
7. The stub user for "IATTR_M without T1UAR_M" is operator1 (E101); the profile does not say whether operator1 also lacks T1UAR_M. OFFB-1/AC7 assumes it does.
8. Lock expiry across backends: is the expiry stored when the lock is taken, or judged with each instance's own TTL? OFFB-4/AC4 now restarts the lock-test backend and repeats there, so it holds either way.
9. Correlation id and traceparent on the notice: the relay job publishes it, and D127 lets each job run use its own id. The suite checks only that the headers are present and well formed.
10. A forced request for the governance authority cannot be separated from the "no forceable attempt" rule, because the authority can never have a stopped attempt (OFFB-3/AC3).
