# Coverage

Generated from the feature tags. UI scenarios (ui_participants, regression_003) have browser steps (step 60).

## Acceptance criteria (built stories)

| Criterion | Scenarios, or why none |
|---|---|
| OFFB-1/AC1 | 01_completed: every check passes: 201 COMPLETED with exact counts, a Location and the same record on read |
| OFFB-1/AC2 | 01_completed: the order of the calls: mark, all suspensions, all revocations, OFFBOARDED last |
| OFFB-1/AC3 | 01_completed: the order of the calls: mark, all suspensions, all revocations, OFFBOARDED last |
| OFFB-1/AC4 | Retired (D102, D117, D118 scope). |
| OFFB-1/AC5 | 01_completed: EXPIRED and REVOKED credentials are left alone |
| OFFB-1/AC6 | 01_completed: a participant that never held a credential is off-boarded with nothing to revoke |
| OFFB-1/AC7 | 01_completed: every outgoing call carries the token its interface asks for |
| OFFB-1/AC8 | 01_completed: every check passes: 201 COMPLETED with exact counts, a Location and the same record on read |
| OFFB-2/AC1 | 02_authorization: a caller with IATTR_M is not refused |
| OFFB-2/AC2 | 02_authorization: a caller without IATTR_M gets 403 and nothing is called |
| OFFB-2/AC3 | 02_authorization: without a token the service answers 401 itself |
| OFFB-2/AC4 | 02_authorization: a bad token gets 401 and nothing is called<br>02_authorization: an expired token is refused two seconds after its expiry |
| OFFB-2/AC5 | Retired, replaced by D154. |
| OFFB-2/AC6 | 02_authorization: without a token the service answers 401 itself |
| OFFB-2/AC7 | 02_authorization: the role check comes before the path id and the participant read |
| OFFB-2/AC8 | 02_authorization: a refused call raises the refused-call counter of its operation and status |
| OFFB-3/AC1 | 03_refusals: an unknown participant answers 404 |
| OFFB-3/AC2 | 03_refusals: an OFFBOARDED participant answers 409 and nothing else is called |
| OFFB-3/AC3 | 03_refusals: the governance authority cannot be off-boarded |
| OFFB-3/AC4 | 03_refusals: a participant id that is not a UUID answers 400 and the Identity Provider is not called |
| OFFB-3/AC5 | 03_refusals: an Accept header without JSON answers 406 and changes nothing |
| OFFB-3/AC6 | 03_refusals: the Identity Provider cannot be reached: 503 and one log line |
| OFFB-3/AC7 | 31_store_down: the start entry cannot be written: 503 and nothing changes |
| OFFB-3/AC8 | 03_refusals: an unknown participant answers 404<br>03_refusals: an OFFBOARDED participant answers 409 and nothing else is called<br>03_refusals: the Identity Provider cannot be reached: 503 and one log line<br>03_refusals: a missing or invalid reason answers 400 and nothing is read or changed |
| OFFB-3/AC9 | 03_refusals: setting OFFBOARDING answers 503 and P still reads ACTIVE: 503, nothing recorded |
| OFFB-3/AC10 | Retired: recorded as not verifiable black box (D118). |
| OFFB-3/AC11 | 03_refusals: the mark times out but was made: the service reads it back and goes on |
| OFFB-3/AC12 | 03_refusals: a missing or invalid reason answers 400 and nothing is read or changed<br>03_refusals: a reason at the bounds is accepted |
| OFFB-3/AC13 | 03_refusals: a body that is not application/json answers 415 |
| OFFB-3/AC14 | 03_refusals: a body above 16 KiB answers 413 |
| OFFB-3/AC15 | 03_refusals: the mark fails and reading back fails: 503<br>regression_002: the mark fails and reading back fails: 503, and the recovery job closes the start entry as void |
| OFFB-3/AC16 | 03_refusals: a method a path does not declare answers 405 with Allow |
| OFFB-4/AC1 | 04_lock: a second attempt while one runs gets 409, another participant is not blocked |
| OFFB-4/AC2 | 04_lock: two calls at the same moment on two instances: one runs, the other gets 409 |
| OFFB-4/AC3 | 04_lock: after a STOPPED attempt a new attempt runs |
| OFFB-4/AC4 | 04_lock: after a 503 the lock is free again<br>04_lock: a lock left by a killed instance holds until it expires, then is free |
| OFFB-4/AC5 | 04_lock: a second attempt while one runs gets 409, another participant is not blocked |
| OFFB-4/AC6 | 04_lock: a lock left by a killed instance holds until it expires, then is free |
| OFFB-4/AC7 | 04_lock: a revocation that never answers ends the attempt INTERRUPTED within 60 seconds |
| OFFB-4/AC8 | Retired: recorded as not verifiable black box (D118). |
| OFFB-4/AC9 | Retired: recorded as not verifiable black box (D118). |
| OFFB-4/AC10 | 04_lock: an OFFBOARDED participant with a held lock answers invalidState |
| OFFB-5/AC1 | 05_contract_check: one agent with nothing active passes |
| OFFB-5/AC2 | 05_contract_check: active agreements and negotiations are counted |
| OFFB-5/AC3 | 05_contract_check: active agreements and negotiations are counted |
| OFFB-5/AC4 | 05_contract_check: a recorded agent that is not asked makes the check NOT_POSSIBLE<br>05_contract_check: without the unasked agent the counts of all agents are added |
| OFFB-5/AC5 | 05_contract_check: a consumer only still gets the contract check on every agent |
| OFFB-5/AC6 | 05_contract_check: no agent and no credential in any status: NOT_APPLICABLE after reading every status |
| OFFB-5/AC7 | 05_contract_check: a credential but no recorded agent: NOT_POSSIBLE |
| OFFB-5/AC8 | 05_contract_check: the agent gets no Tier 1 token |
| OFFB-5/AC9 | 05_contract_check: the record keeps only the outcome and the count |
| OFFB-5/AC10 | 05_contract_check: an agent suspended before the off-boarding stops it |
| OFFB-5/AC11 | 05_contract_check: every agent revoked or expired: no one to ask |
| OFFB-5/AC12 | 05_contract_check: the agent is asked before any suspension |
| OFFB-5/AC13 | 05_contract_check: with 21 agents only the first 20 are asked |
| OFFB-6/AC1 | 06_catalogue_check: a provider with no active resource description passes |
| OFFB-6/AC2 | 06_catalogue_check: a provider with three active resource descriptions is stopped |
| OFFB-6/AC3 | 06_catalogue_check: a consumer only is not asked about resource descriptions |
| OFFB-6/AC4 | 06_catalogue_check: a participant with both roles gets both checks |
| OFFB-6/AC5 | 06_catalogue_check: a consumer only is not asked about resource descriptions<br>06_catalogue_check: a participant with both roles gets both checks |
| OFFB-6/AC6 | 06_catalogue_check: a provider with no active resource description passes |
| OFFB-6/AC7 | 06_catalogue_check: a provider that never held a credential: both checks NOT_APPLICABLE |
| OFFB-7/AC1 | 07_not_possible: an agent that times out three times: NOT_POSSIBLE after two retries |
| OFFB-7/AC2 | 07_not_possible: a Catalogue that keeps answering 503: NOT_POSSIBLE |
| OFFB-7/AC3 | 07_not_possible: one agent with contracts and one that cannot be reached: no count |
| OFFB-7/AC4 | Retired: recorded as not verifiable black box (D118). |
| OFFB-7/AC5 | 07_not_possible: after five failed calls in a row the breaker is open and the agent is not called<br>07_not_possible: 404 answers do not count for the breaker<br>07_not_possible: a successful call resets the breaker count |
| OFFB-7/AC6 | 07_not_possible: an answer that is not retried makes the check NOT_POSSIBLE<br>07_not_possible: 502, 503 and 504 are retried twice, after 1 and 2 seconds |
| OFFB-7/AC7 | 07_not_possible: a 200 whose body breaks the schema is NOT_POSSIBLE |
| OFFB-7/AC8 | 07_not_possible: a timeout followed by a good answer passes |
| OFFB-7/AC9 | 07_not_possible: an agent that times out three times: NOT_POSSIBLE after two retries<br>07_not_possible: an answer that is not retried makes the check NOT_POSSIBLE<br>07_not_possible: 502, 503 and 504 are retried twice, after 1 and 2 seconds |
| OFFB-7/AC10 | 07_not_possible: nobody answers: checks end after 30 seconds, all called in parallel |
| OFFB-7/AC11 | 07_not_possible: the Catalogue cannot map the participant (409): NOT_POSSIBLE |
| OFFB-7/AC12 | Retired: recorded as not verifiable black box (D118). |
| OFFB-7/AC13 | 07_not_possible: a certificate that matches only a revoked or earlier suspended credential is not believed<br>07_not_possible: an agent that presents a certificate that is not one of P's is not believed |
| OFFB-7/AC14 | Retired: recorded as not verifiable black box (D118). |
| OFFB-8/AC1 | 08_stopped: the Catalogue is asked although the contract check fails |
| OFFB-8/AC2 | 08_stopped: a stopped attempt has no effect anywhere |
| OFFB-8/AC3 | 08_stopped: the Catalogue is asked although the contract check fails |
| OFFB-8/AC4 | 08_stopped: both checks fail and both counts are shown |
| OFFB-8/AC5 | 08_stopped: one check NOT_POSSIBLE, the other PASSED: STOPPED |
| OFFB-8/AC6 | 08_stopped: a stopped attempt can be read at its Location |
| OFFB-8/AC7 | 08_stopped: after the participant cleaned up, every check runs again and it completes |
| OFFB-8/AC8 | 08_stopped: a consumer with a failed contract check |
| OFFB-8/AC9 | 08_stopped: one check NOT_POSSIBLE, the other PASSED: STOPPED<br>08_stopped: a consumer with a failed contract check |
| OFFB-9/AC1 | 09_interrupted: one revocation fails: INTERRUPTED with exact counts, accounts and OFFBOARDED skipped |
| OFFB-9/AC2 | 09_interrupted: the repeat by another operator skips the checks and is a new attempt<br>regression_001: the repeat after an interruption skips the checks, revokes what is left and completes |
| OFFB-9/AC3 | 09_interrupted: a repeat with nothing left to revoke only finishes |
| OFFB-9/AC4 | 09_interrupted: OFFBOARDED refused with 503: INTERRUPTED, recorded, never 500 |
| OFFB-9/AC5 | 09_interrupted: the Identity Provider refuses OFFBOARDED with 409: INTERRUPTED, a repeat completes |
| OFFB-9/AC6 | 09_interrupted: a credential found REVOKED just before its revocation is skipped and not counted |
| OFFB-9/AC7 | 09_interrupted: the repeat by another operator skips the checks and is a new attempt<br>regression_001: the repeat after an interruption skips the checks, revokes what is left and completes |
| OFFB-9/AC8 | 09_interrupted: suspended but never revoked: P cannot use its credentials while it waits |
| OFFB-9/AC9 | 09_interrupted: a repeat suspends a credential that stayed VALID before revoking it |
| OFFB-9/AC10 | 09_interrupted: 150 VALID credentials are read in pages of 100 and all revoked |
| OFFB-9/AC11 | 09_interrupted: stopped after OFFBOARDED and before the end entry: the recovery job records COMPLETED<br>regression_002: the service stops while P is OFFBOARDING: the recovery job records INTERRUPTED and no e-mail<br>regression_005: open attempts whose status cannot be read do not hold back the recovery of a newer attempt |
| OFFB-9/AC12 | 09_interrupted: OFFBOARDING set another way: the checks run and a failed check stops |
| OFFB-9/AC13 | 09_interrupted: the revocations are refused after the mark: INTERRUPTED<br>09_interrupted: the same refusal on the read of P before the mark gives 503 |
| OFFB-10/AC1 | 10_accounts: exactly the recorded accounts are read, written back with enabled false, before OFFBOARDED |
| OFFB-10/AC2 | 10_accounts: exactly the recorded accounts are read, written back with enabled false, before OFFBOARDED |
| OFFB-10/AC3 | 10_accounts: one account update fails: INTERRUPTED, and the repeat disables the rest |
| OFFB-10/AC4 | 10_accounts: one account update fails: INTERRUPTED, and the repeat disables the rest |
| OFFB-10/AC5 | 10_accounts: Onboarding cannot be read: INTERRUPTED and no account update |
| OFFB-10/AC6 | 10_accounts: no recorded account: no call to Users and Roles |
| OFFB-10/AC7 | 10_accounts: accounts are never matched by organisation name |
| OFFB-10/AC8 | 10_accounts: an already disabled account gets no update and is not listed |
| OFFB-10/AC9 | 10_accounts: exactly the recorded accounts are read, written back with enabled false, before OFFBOARDED |
| OFFB-10/AC10 | 10_accounts: an account that Users and Roles no longer knows counts as done |
| OFFB-10/AC11 | 10_accounts: exactly the recorded accounts are read, written back with enabled false, before OFFBOARDED |
| OFFB-11/AC1 | 11_record: a completed attempt read back holds every member |
| OFFB-11/AC2 | 11_record: a stopped attempt shows each outcome and the count |
| OFFB-11/AC3 | 11_record: an interrupted attempt reads back with the counts it answered |
| OFFB-11/AC4 | 11_record: a refused call creates no record and one log line<br>11_record: a call without a token creates no record and one log line without a user |
| OFFB-11/AC5 | 11_record: reading an attempt needs IATTR_M |
| OFFB-11/AC6 | 11_record: an unknown attempt id, or the attempt of another participant, is 404 |
| OFFB-11/AC7 | 11_record: reading without a token is 401 |
| OFFB-11/AC8 | 11_record: a path id that is not a UUID is 400 |
| OFFB-11/AC9 | 11_record: an Accept header without JSON is 406 |
| OFFB-11/AC10 | 31_store_down: reading an attempt with the store down is 503 |
| OFFB-11/AC11 | Retired: recorded as not verifiable black box (D118). |
| OFFB-11/AC12 | 11_record: a record never changes, also after a later attempt<br>regression_001: a read gives the same values later, also after a later attempt |
| OFFB-11/AC13 | 11_record: a completed attempt read back holds every member |
| OFFB-11/AC14 | 11_record: neither log lines nor the record hold the e-mail address or a token |
| OFFB-11/AC15 | 11_record: the log line holds the record as nested fields and the database refuses changes |
| OFFB-11/AC16 | 11_record: an attempt that is still running is not returned |
| OFFB-11/AC17 | 11_record: an unknown attempt id, or the attempt of another participant, is 404<br>11_record: reading without a token is 401<br>11_record: a path id that is not a UUID is 400<br>11_record: an Accept header without JSON is 406<br>31_store_down: reading an attempt with the store down is 503 |
| OFFB-11/AC18 | 11_record: the store is lost after the changes: 503, and later the record and one e-mail<br>regression_006: the store is lost after the changes: 503, and the recovery job writes the record later |
| OFFB-12/AC1 | 12_email: one plain EmailNotification with the rendered texts, then SENT |
| OFFB-12/AC2 | 12_email: one plain EmailNotification with the rendered texts, then SENT |
| OFFB-12/AC3 | 12_email: no address: completed with NO_ADDRESS and no message<br>12_email: STOPPED and INTERRUPTED send nothing |
| OFFB-12/AC4 | 12_email: Kafka down: the off-boarding completes and the message follows |
| OFFB-12/AC5 | 12_email: an interrupted attempt and its repeat send one message, from the repeat |
| OFFB-12/AC6 | 12_email: the service restarts before the relay published |
| OFFB-12/AC7 | 12_email: a refused repeat writes no new message |
| OFFB-12/AC8 | A build gate check, not an API behaviour (D155). |
| OFFB-12/AC9 | 12_email: one plain EmailNotification with the rendered texts, then SENT |
| OFFB-12/AC10 | 12_email: the date is written in the time zone of the governance authority |
| OFFB-12/AC11 | Retired: recorded as not verifiable black box (D118). |
| OFFB-12/AC12 | 12_email: line breaks in the organisation name reach neither subject nor body |
| OFFB-18/AC1 | ui_participants: the list offers Off-board for an Active participant |
| OFFB-18/AC2 | ui_participants: the detail page offers Off-board |
| OFFB-18/AC3 | ui_participants: the confirmation dialog, cancel and confirm |
| OFFB-18/AC4 | ui_participants: the confirmation dialog, cancel and confirm |
| OFFB-18/AC5 | ui_participants: the confirmation dialog, cancel and confirm |
| OFFB-18/AC6 | ui_participants: the Off-board action is not offered |
| OFFB-18/AC7 | ui_participants: an Offboarding participant offers the repeat |
| OFFB-18/AC8 | ui_participants: while the off-boarding runs |
| OFFB-18/AC9 | ui_participants: the reason rules in the confirmation dialog |
| OFFB-18/AC10 | ui_participants: while the off-boarding runs |
| OFFB-18/AC11 | ui_participants: while the off-boarding runs |
| OFFB-19/AC1 | ui_participants: the completed result |
| OFFB-19/AC2 | ui_participants: the stopped result |
| OFFB-19/AC3 | ui_participants: the stopped result |
| OFFB-19/AC4 | ui_participants: the stopped result |
| OFFB-19/AC5 | ui_participants: the interrupted result and the repeat |
| OFFB-19/AC6 | ui_participants: the interrupted result and the repeat |
| OFFB-19/AC7 | ui_participants: the stopped result |
| OFFB-19/AC8 | ui_participants: error answers |
| OFFB-19/AC9 | ui_participants: error answers |
| OFFB-19/AC10 | ui_participants: error answers<br>ui_participants: participant not found: the error, and P leaves the list<br>ui_participants: an error with P read again as Offboarding offers the repeat |
| OFFB-19/AC11 | ui_participants: the list shows the current status after an attempt |
| OFFB-19/AC12 | ui_participants: the completed result |
| OFFB-19/AC13 | ui_participants: ended session, unknown answers and no answer<br>ui_participants: the session has ended |
| OFFB-19/AC14 | ui_participants: ended session, unknown answers and no answer |
| OFFB-19/AC15 | ui_participants: ended session, unknown answers and no answer |
| OFFB-19/AC16 | ui_participants: error answers |
| OFFB-19/AC17 | ui_participants: an error with P read again as Offboarding offers the repeat |
| OFFB-19/AC18 | ui_participants: the stopped result |
| OFFB-20/AC1 | ui_participants: the status is shown to every reader |
| OFFB-20/AC2 | ui_participants: the status is shown to every reader |
| OFFB-20/AC3 | ui_participants: the status is shown to every reader |
| OFFB-20/AC4 | ui_participants: filtering on status |
| OFFB-20/AC5 | ui_participants: the Off-board action is not offered<br>ui_participants: a NOTARY sees no credential actions<br>ui_participants: an Offboarding participant offers the repeat |
| OFFB-20/AC6 | ui_participants: filtering on status |
| OFFB-20/AC7 | ui_participants: filtering on status |
| OFFB-20/AC8 | ui_participants: the credential actions follow the status |
| OFFB-20/AC9 | ui_participants: the credential actions follow the status |
| OFFB-20/AC10 | ui_participants: the filter and page live in the page address |
| OFFB-20/AC11 | ui_participants: the filter and page live in the page address |
| OFFB-25/AC1 | 25_forced_request: the request is PENDING, based on the stopped attempt, and changes nothing |
| OFFB-25/AC2 | 25_forced_request: an invalid reason records no request |
| OFFB-25/AC3 | 25_forced_request: an older NOT_POSSIBLE attempt does not count once the latest attempt FAILED<br>25_forced_request: a FAILED check can never be forced<br>25_forced_request: without an attempt there is nothing to force |
| OFFB-25/AC4 | 25_forced_request: a participant that is not ACTIVE, or is the authority, cannot be forced |
| OFFB-25/AC5 | 25_forced_request: a second request while one is pending<br>25_forced_request: a request while an attempt runs |
| OFFB-25/AC6 | 25_forced_request: an unconfirmed request expires and cannot be confirmed |
| OFFB-25/AC7 | 25_forced_request: any operator may cancel a pending request, only once<br>25_forced_request: a confirmed request cannot be cancelled<br>25_forced_request: an expired request cannot be cancelled |
| OFFB-25/AC8 | 25_forced_request: the forced operations need IATTR_M and a token |
| OFFB-25/AC9 | 25_forced_request: a creation body that is not application/json is 415 |
| OFFB-25/AC10 | 25_forced_request: an unknown participant is 404 on creation and on the list |
| OFFB-25/AC11 | 25_forced_request: an Accept header without JSON is 406 on creation and list |
| OFFB-25/AC12 | Retired: recorded as not verifiable black box (D118). |
| OFFB-25/AC13 | 25_forced_request: the Identity Provider down: 503 on creation and list, nothing recorded |
| OFFB-25/AC14 | 25_forced_request: an unknown participant is 404 on creation and on the list |
| OFFB-25/AC15 | 25_forced_request: an Accept header without JSON is 406 on creation and list |
| OFFB-25/AC16 | Retired: recorded as not verifiable black box (D118). |
| OFFB-25/AC17 | 25_forced_request: the Identity Provider down: 503 on creation and list, nothing recorded |
| OFFB-25/AC18 | 25_forced_request: cancelling an unknown request or participant is 404<br>25_forced_request: the request of another participant cannot be cancelled under P |
| OFFB-25/AC19 | 25_forced_request: an Accept header without JSON on a cancellation is 406 and changes nothing |
| OFFB-25/AC20 | Retired: recorded as not verifiable black box (D118). |
| OFFB-25/AC21 | 25_forced_request: the Identity Provider down on a cancellation is 503 and changes nothing |
| OFFB-25/AC22 | 25_forced_request: a Saturday request counts from Monday 00:00 |
| OFFB-25/AC23 | 25_forced_request: the local time of day is kept across the end of summer time |
| OFFB-26/AC1 | 26_forced_confirm: the confirmation runs the flow and answers FORCED<br>26_forced_confirm: checks that pass at confirmation still give FORCED |
| OFFB-26/AC2 | 26_forced_confirm: the requester cannot confirm |
| OFFB-26/AC3 | 26_forced_confirm: a check that now finds something active stops the confirmation |
| OFFB-26/AC4 | 26_forced_confirm: a request that is not PENDING is invalidState, also to its requester |
| OFFB-26/AC5 | 26_forced_confirm: the confirmation runs the flow and answers FORCED |
| OFFB-26/AC6 | 26_forced_confirm: an interrupted forced attempt is finished by an ordinary repeat |
| OFFB-26/AC7 | 26_forced_confirm: P changed by another attempt in the meantime |
| OFFB-26/AC8 | 26_forced_confirm: a confirmation while an attempt runs |
| OFFB-26/AC9 | 26_forced_confirm: a confirmation needs IATTR_M and a token |
| OFFB-26/AC10 | 26_forced_confirm: a request id that is not a UUID is 400 |
| OFFB-26/AC11 | 26_forced_confirm: an unknown request id is 404<br>26_forced_confirm: the request of another participant cannot be confirmed under P |
| OFFB-26/AC12 | 26_forced_confirm: an Accept header without JSON is 406 and R stays PENDING |
| OFFB-26/AC13 | Retired: recorded as not verifiable black box (D118). |
| OFFB-26/AC14 | 26_forced_confirm: a request that is not PENDING is invalidState, also to its requester |
| OFFB-27/AC1 | ui_participants: requesting a forced off-boarding from a stopped result |
| OFFB-27/AC2 | ui_participants: requesting a forced off-boarding from a stopped result |
| OFFB-27/AC3 | ui_participants: a second operator reviews and confirms |
| OFFB-27/AC4 | ui_participants: a second operator reviews and confirms<br>ui_participants: the second operator cancels or closes the review |
| OFFB-27/AC5 | ui_participants: the requester cannot confirm |
| OFFB-27/AC6 | ui_participants: a second operator reviews and confirms |
| OFFB-27/AC7 | ui_participants: conflicts on confirm or cancel |

Criteria of stories OFFB-13 to 17, 21 to 24 and 28 to 31 get no scenario: stubbed or not built (D102, D117).

Partly covered:

- OFFB-12/AC12: only the line-break half. The over-255 half is retired (D151).
- OFFB-3/AC9: "getOffboarding answers 404 for its id" is not tested. A 503 answer gives no attempt id. The log check stands in.
- OFFB-11/AC15: nested log record and database grants are tested. Audit retention (D123) is not.
- OFFB-12/AC6 and OFFB-9/AC11: the timing of the restart is approximate. A black box cannot stop the service between two store writes exactly.
- UI criteria: automated in step 60 (see 'UI steps' below).

## Decisions

| Decision | Scenarios, or why none |
|---|---|
| D101 | Source order for reading the specs. No behaviour. |
| D102 | Build scope. Applied to the criteria list. |
| D103 | 01_completed: the order of the calls: mark, all suspensions, all revocations, OFFBOARDED last<br>01_completed: every outgoing call carries the token its interface asks for<br>03_refusals: a missing or invalid reason answers 400 and nothing is read or changed<br>03_refusals: a property the contract does not declare is refused<br>08_stopped: a stopped attempt has no effect anywhere |
| D104 | Overridden by D119. |
| D105 | 01_completed: every outgoing call carries the token its interface asks for<br>10_accounts: exactly the recorded accounts are read, written back with enabled false, before OFFBOARDED<br>10_accounts: Onboarding cannot be read: INTERRUPTED and no account update<br>10_accounts: no recorded account: no call to Users and Roles |
| D106 | 06_catalogue_check: a provider with no active resource description passes<br>07_not_possible: the Catalogue cannot map the participant (409): NOT_POSSIBLE |
| D107 | How the Contract Manager reads negotiations. Inside a neighbour. |
| D108 | 07_not_possible: an answer that is not retried makes the check NOT_POSSIBLE |
| D109 | 05_contract_check: active agreements and negotiations are counted |
| D110 | Counting rule of the Contract Manager. Inside a neighbour. |
| D111 | ui_participants: the list offers Off-board for an Active participant<br>ui_participants: the detail page offers Off-board<br>ui_participants: a NOTARY sees no credential actions |
| D112 | 25_forced_request: the request is PENDING, based on the stopped attempt, and changes nothing<br>25_forced_request: an unconfirmed request expires and cannot be confirmed<br>25_forced_request: a Saturday request counts from Monday 00:00<br>25_forced_request: the local time of day is kept across the end of summer time |
| D113 | 02_authorization: a refused call raises the refused-call counter of its operation and status |
| D114 | Names of the data model. Not visible beyond the contract schemas, which every answer is checked against. |
| D115 | Glossary terms. |
| E101 | 02_authorization: a caller with IATTR_M is not refused |
| E102 | Stub set-up. Used by the whole suite. |
| E103 | Overridden by E112. |
| E104 | 11_record: the log line holds the record as nested fields and the database refuses changes |
| E105 | 12_email: one plain EmailNotification with the rendered texts, then SENT |
| E106 | 30_cross_cutting: liveness and readiness |
| E107 | 25_forced_request: an unconfirmed request expires and cannot be confirmed |
| E108 | 12_email: Kafka down: the off-boarding completes and the message follows<br>12_email: the service restarts before the relay published |
| E109 | regression_003: the participant list SC1 has no WCAG 2.1 AA violation<br>ui_participants: the list offers Off-board for an Active participant |
| E110 | Reuse choices of the build. Not black box. |
| Q101 | Load test, see quality targets. |
| Q102 | Load test, see quality targets. |
| Q103 | 07_not_possible: nobody answers: checks end after 30 seconds, all called in parallel |
| Q104 | 11_record: the store is lost after the changes: 503, and later the record and one e-mail<br>regression_006: the store is lost after the changes: 503, and the recovery job writes the record later<br>zz_restore: an attempt survives dump, drop and restore |
| Q105 | Load test, see quality targets. |
| Q106 | Coverage of the build's own tests (step 70a). |
| Q107 | 09_interrupted: stopped after OFFBOARDED and before the end entry: the recovery job records COMPLETED<br>12_email: the service restarts before the relay published<br>30_cross_cutting: the service shuts down within 20 seconds and leaves nothing half written<br>regression_002: the service stops while P is OFFBOARDING: the recovery job records INTERRUPTED and no e-mail<br>regression_005: open attempts whose status cannot be read do not hold back the recovery of a newer attempt |
| Q108 | 30_cross_cutting: an incoming traceparent is continued on outgoing calls and in the log |
| D116 | ui_participants: the Off-board action is not offered<br>ui_participants: ended session, unknown answers and no answer |
| D117 | Scope. Applied to the criteria list. |
| D118 | Scope. Applied to the criteria list. |
| D119 | 07_not_possible: a certificate that matches only a revoked or earlier suspended credential is not believed<br>07_not_possible: an agent that presents a certificate that is not one of P's is not believed |
| E111 | 02_authorization: a bad token gets 401 and nothing is called<br>02_authorization: an expired token is refused two seconds after its expiry |
| E112 | Stack set-up. The harness takes one host per participant from the pool. |
| E113 | ui_participants: error answers<br>ui_participants: participant not found: the error, and P leaves the list<br>ui_participants: an error with P read again as Offboarding offers the repeat |
| D120 | 03_refusals: a body that is not application/json answers 415<br>03_refusals: a request with no body at all answers 400<br>03_refusals: a body above 16 KiB answers 413<br>25_forced_request: a creation with no body at all is 400<br>25_forced_request: a creation body that is not application/json is 415<br>regression_004: a list read with Content-Type multipart/form-data and no boundary answers 400 in the problem form |
| D121 | 03_refusals: an Accept header without JSON answers 406 and changes nothing<br>26_forced_confirm: the requester cannot confirm<br>26_forced_confirm: an Accept header without JSON is 406 and R stays PENDING |
| E114 | 02_authorization: IATTR_M held only as a client role of offboarding-be is accepted |
| E115 | 11_record: the store is lost after the changes: 503, and later the record and one e-mail<br>regression_006: the store is lost after the changes: 503, and the recovery job writes the record later |
| E116 | 09_interrupted: a credential found REVOKED just before its revocation is skipped and not counted |
| E117 | 12_email: the date is written in the time zone of the governance authority<br>25_forced_request: a passed expiresAt shows EXPIRED at once<br>25_forced_request: a Saturday request counts from Monday 00:00<br>25_forced_request: the local time of day is kept across the end of summer time |
| D122 | 02_authorization: an expired token is refused two seconds after its expiry |
| D123 | 11_record: the log line holds the record as nested fields and the database refuses changes |
| E118 | Network setting of the stack. |
| D124 | Documents and rules of the build (reviewed in 70c). |
| D125 | 30_cross_cutting: the service shuts down within 20 seconds and leaves nothing half written<br>zz_restore: an attempt survives dump, drop and restore |
| D126 | 07_not_possible: an agent that times out three times: NOT_POSSIBLE after two retries<br>07_not_possible: after five failed calls in a row the breaker is open and the agent is not called<br>07_not_possible: 404 answers do not count for the breaker<br>07_not_possible: a successful call resets the breaker count |
| D127 | 11_record: a refused call creates no record and one log line<br>11_record: a call without a token creates no record and one log line without a user<br>12_email: one plain EmailNotification with the rendered texts, then SENT<br>30_cross_cutting: the correlation id is returned, or generated when the given one is not usable<br>30_cross_cutting: the correlation id and traceparent reach every neighbour and agent |
| D128 | Image findings (Trivy gate). |
| D129 | regression_003: the participant list SC1 has no WCAG 2.1 AA violation<br>ui_participants: while the off-boarding runs<br>ui_participants: ended session, unknown answers and no answer<br>ui_participants: the session has ended<br>ui_participants: the credential actions follow the status<br>ui_participants: the filter and page live in the page address<br>ui_participants: a second operator reviews and confirms<br>ui_participants: the second operator cancels or closes the review |
| D130 | 01_completed: the order of the calls: mark, all suspensions, all revocations, OFFBOARDED last<br>09_interrupted: suspended but never revoked: P cannot use its credentials while it waits |
| D131 | 25_forced_request: the Identity Provider down: 503 on creation and list, nothing recorded<br>25_forced_request: the Identity Provider down on a cancellation is 503 and changes nothing |
| D132 | 04_lock: a second attempt while one runs gets 409, another participant is not blocked<br>04_lock: two calls at the same moment on two instances: one runs, the other gets 409<br>04_lock: a lock left by a killed instance holds until it expires, then is free<br>04_lock: an OFFBOARDED participant with a held lock answers invalidState<br>25_forced_request: a second request while one is pending<br>25_forced_request: a request while an attempt runs<br>26_forced_confirm: a confirmation while an attempt runs |
| D133 | 03_refusals: the Identity Provider cannot be reached: 503 and one log line<br>03_refusals: setting OFFBOARDING answers 503 and P still reads ACTIVE: 503, nothing recorded<br>03_refusals: the mark times out but was made: the service reads it back and goes on<br>03_refusals: the mark fails and reading back fails: 503<br>09_interrupted: one revocation fails: INTERRUPTED with exact counts, accounts and OFFBOARDED skipped<br>09_interrupted: OFFBOARDED refused with 503: INTERRUPTED, recorded, never 500<br>09_interrupted: a neighbour write that fails once with 503 is retried and the attempt completes<br>09_interrupted: each retried neighbour call that fails once with 503 still completes |
| D134 | 03_refusals: the mark fails and reading back fails: 503<br>regression_002: the mark fails and reading back fails: 503, and the recovery job closes the start entry as void |
| D135 | 05_contract_check: the agent certificate may match any VALID agent credential of the participant<br>07_not_possible: a certificate that matches only a revoked or earlier suspended credential is not believed<br>07_not_possible: an agent that presents a certificate that is not one of P's is not believed |
| D136 | 09_interrupted: a credential found REVOKED just before its revocation is skipped and not counted<br>09_interrupted: a failed read of a credential before its revocation counts as failed |
| D137 | 01_completed: every check passes: 201 COMPLETED with exact counts, a Location and the same record on read<br>25_forced_request: the request is PENDING, based on the stopped attempt, and changes nothing |
| D138 | 12_email: line breaks in the organisation name reach neither subject nor body |
| D139 | 12_email: one plain EmailNotification with the rendered texts, then SENT<br>30_cross_cutting: the correlation id and traceparent reach every neighbour and agent<br>30_cross_cutting: an incoming traceparent is continued on outgoing calls and in the log<br>30_cross_cutting: metrics per operation, attempts and jobs |
| D140 | 12_email: one plain EmailNotification with the rendered texts, then SENT |
| D141 | Data model documents. |
| D142 | 03_refusals: a method a path does not declare answers 405 with Allow |
| D143 | 30_cross_cutting: malformed query strings and wrong values are 400, never 500<br>30_cross_cutting: an unknown query parameter is ignored |
| E119 | Proxy setting of the stack. |
| E120 | 12_email: the date is written in the time zone of the governance authority |
| E121 | 12_email: one plain EmailNotification with the rendered texts, then SENT<br>12_email: the date is written in the time zone of the governance authority |
| D144 | 02_authorization: a refused call raises the refused-call counter of its operation and status<br>30_cross_cutting: metrics per operation, attempts and jobs |
| D145 | 05_contract_check: with 21 agents only the first 20 are asked |
| D146 | 25_forced_request: an unconfirmed request expires and cannot be confirmed<br>25_forced_request: a passed expiresAt shows EXPIRED at once<br>25_forced_request: an expired request cannot be cancelled |
| D147 | 07_not_possible: after five failed calls in a row the breaker is open and the agent is not called<br>07_not_possible: 404 answers do not count for the breaker<br>07_not_possible: a successful call resets the breaker count |
| D148 | 03_refusals: an OFFBOARDED participant answers 409 and nothing else is called<br>04_lock: an OFFBOARDED participant with a held lock answers invalidState |
| D149 | 01_completed: the order of the calls: mark, all suspensions, all revocations, OFFBOARDED last<br>09_interrupted: 150 VALID credentials are read in pages of 100 and all revoked |
| D150 | 01_completed: every outgoing call carries the token its interface asks for<br>05_contract_check: no agent and no credential in any status: NOT_APPLICABLE after reading every status |
| D151 | 12_email: line breaks in the organisation name reach neither subject nor body |
| D152 | 01_completed: a participant that never held a credential is off-boarded with nothing to revoke<br>05_contract_check: no agent and no credential in any status: NOT_APPLICABLE after reading every status<br>06_catalogue_check: a consumer only is not asked about resource descriptions<br>06_catalogue_check: a provider that never held a credential: both checks NOT_APPLICABLE<br>08_stopped: the Catalogue is asked although the contract check fails<br>26_forced_confirm: the confirmation runs the flow and answers FORCED |
| D153 | 02_authorization: the role check comes before the path id and the participant read<br>03_refusals: a participant id that is not a UUID answers 400 and the Identity Provider is not called<br>03_refusals: a method a path does not declare answers 405 with Allow<br>03_refusals: the order of 401, 403, 404, 405 and 415<br>11_record: a path id that is not a UUID is 400<br>30_cross_cutting: a path that does not exist is 404 in the problem form |
| D154 | 02_authorization: IATTR_M held only as a client role of offboarding-be is accepted<br>02_authorization: IATTR_M held only as a client role of another client gets 403 (@wip) |
| D155 | 11_record: an attempt that is still running is not returned |
| D156 | 01_completed: every check passes: 201 COMPLETED with exact counts, a Location and the same record on read<br>11_record: a completed attempt read back holds every member<br>26_forced_confirm: the confirmation runs the flow and answers FORCED<br>regression_001: the confirmation answer equals the attempt as read |
| D157 | Availability, RTO, RPO targets. Restore is tested (zz_restore); the rest needs operation over time. |
| D158 | Which platform rules apply. Review, not API. |
| D159 | 01_completed: every check passes: 201 COMPLETED with exact counts, a Location and the same record on read<br>11_record: a completed attempt read back holds every member |
| D160 | Technology stack. Review, not API. |
| E122 | zz_restore: an attempt survives dump, drop and restore |
| E123 | 03_refusals: the mark fails and reading back fails: 503<br>04_lock: a lock left by a killed instance holds until it expires, then is free<br>09_interrupted: stopped after OFFBOARDED and before the end entry: the recovery job records COMPLETED<br>regression_002: the mark fails and reading back fails: 503, and the recovery job closes the start entry as void<br>regression_002: the service stops while P is OFFBOARDING: the recovery job records INTERRUPTED and no e-mail |
| E124 | regression_001: the repeat after an interruption skips the checks, revokes what is left and completes |
| D161 | regression_004: a list read with Content-Type multipart/form-data and no boundary. |
| E125 | Database of the build's own tests. |

## Quality targets

| Target | Scenario or load task, or why none |
|---|---|
| Q101 response time, error rate, 1000 attempts, stubs 100 ms | load: tasks offboardParticipant, getOffboarding, createForcedOffboardingRequest, confirmForcedOffboardingRequest, cancelForcedOffboardingRequest, listForcedOffboardingRequests; load/setup.py seeds 1000 attempts |
| Q102 5 req/s for 10 min, 1 off-boarding/s | load: all tasks (users Offboard, Forced, Read) |
| Q103 limits (16 KiB, reason 20 to 2000, 20 agents, 30 s checks) | 03_refusals (AC12, AC14), 05_contract_check (AC13), 07_not_possible (AC10) |
| Q104 availability, RTO, RPO, restore | 11_record AC18, regression_006, zz_restore. 99.5 % availability: not measurable in a test run |
| Q105 design load and scaling (NFR-12) | load test at the stated load; OFFB-4/AC2 runs two instances. Scaling out is not measured |
| Q106 maintainability (NFR-09) | none: coverage of the build's own tests, checked in 70a |
| Q107 shutdown 20 s, recovery | 30_cross_cutting (SIGTERM), 09_interrupted AC11, regression_002, regression_005, 04_lock AC6 |
| Q108 observability (NFR-08) | 30_cross_cutting (correlation id, traceparent, health, metrics) |
| NFR-13 | this table |

## Assumptions and open questions

1. D132 says any status other than ACTIVE gives 409 on off-boarding. OFFB-9 repeats on OFFBOARDING. Read as: 409 for OFFBOARDED only (D148).
2. D154 says a client role of another client gets 403. The stack has no such test user. That scenario is @wip. Please add the user or confirm it is not tested.
3. build.yaml names run6 containers, compose_project is offb-factory-run8. A named container is used only if it belongs to the project; else it is looked up there.
4. E122 names init.sql but not its path. The restore scenario looks under /docker-entrypoint-initdb.d (or POSTGRES_INIT_SQL) and stops before the drop if it finds no CREATE DATABASE.
5. The database grant check assumes tables attempt_start and attempt_end and the application role offboarding (build.yaml notes).
6. D136 names failedCredentials. The contract has no such member. The test reads failedRevocations.
7. D123 audit retention (10 years) cannot be tested.
8. Log checks assume one JSON object per line, with the attempt record nested under "offboarding" and the correlation id, participant id, status and user id in refusal lines.
9. The stubs keep state with WireMock scenarios set by the suite. A stack extension for state (E124) is not relied on.
10. The refused-call counter is read with labels operation, status and reason (D113, D144).
11. No step has run against a live stack. Only the dry run, the schema checks of the stub answers and a load of the Locust file were run.
12. D127 gives each job run its own correlation id. So the correlationId on the e-mail message is only checked to be there.
13. OFFB-4/AC6: the 409 is read from the main backend right after the kill (the lock is then younger than both TTLs); the restart may take longer than the 20 s TTL. The call after expiry goes to the restarted lock-test backend.

## UI steps (step 60)

`./run.sh ui` runs every `@ui` scenario (Playwright, Chromium) into `reports/ui.json`. No scenario is `@manual`.
Elements are found by the texts of `specs/ux/texts.json`, the routes of E109, the dialog role of P8 and the
Keycloak login form. Results come from the real service. Error answers that a black box cannot provoke are given
at the browser on the published paths. The participant list is a stubbed `listParticipants` per filter and page.
Accessibility (`@a11y`, axe WCAG 2.1 AA plus `label-content-name-mismatch`): SC1, SC2 and dialog D1.

Assumptions:

1. "Renew" has no text key. The button is found by the word "Renew" (OFFB-20 AC8, AC9).
2. The filter is found by `participants.filter.status.aria`. A native select, options or checkboxes are accepted.
3. A dialog that the service answers is found by role `dialog` (P8). Buttons are found by their visible text.
4. A participant has an agent only where the real service runs the contract check.
5. "Session has ended" (401) also clears the Keycloak cookies.

Differences between the running stack and the specs (found in step 60, not changed in the suite):

1. The agents stub does not answer the fixture `GET /test-fixtures/agent-credential-id/{host}` (E112, D119).
   Every scenario that needs a real agent check fails at set-up.
2. The service asks agents for `/v1/activeContractSummary`. D108 and the contract say `/contract/v1/...`
   (ARCHITECTURE.md I10 says `/v1/...`: the specs disagree with each other).
3. The agents stub answers 0 agreements and 0 negotiations for every host. E112 says only `agent-default.example`
   does; every other host must answer 404 when no answer is set (D108).

For step 60 only, the steps were also run with a throwaway shim outside the suite (credential ids read from the
served certificates, stubs on the `/v1` path, 404 for silent hosts): 52 of 52 passed. This is not a suite result.
