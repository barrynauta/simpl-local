Feature: E-mails on status changes, the expiry job and the retention job
  Mails go through Apprise into Mailpit (D20 as settled). Every move to IN_REVIEW mails each NOTARY with the
  subject '<organisation> - Onboarding Request Ready for Review'. The applicant is mailed on APPROVED,
  REJECTED (with the cause, also by expiry), revision requested and the automatic return for correction.
  The body carries the organisation name and the status label (D28; compared ignoring case).
  The expiry job moves an IN_PROGRESS request whose timeframe has run out to REJECTED with a cause about
  inactivity, actor SYSTEM (D12 as amended: 0 expires at the next run of the job).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ the NOTARY's mail (SIMPL-19832)

  @AC_SIMPL-19832_AC1 @D20 @D28
  Scenario: A request submitted without rules reaches IN_REVIEW: every NOTARY gets the review mail
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" has the status "IN_REVIEW"
    And every NOTARY gets an e-mail with the subject "{ORG:R1} - Onboarding Request Ready for Review"
    And an e-mail to "notary1" about "R1" arrives that mentions "in review"

  @AC_SIMPL-19832_AC1 @D20 @D8
  Scenario: A request reaches IN_REVIEW after the rule evaluation: every NOTARY gets the review mail
    Given the validation service answers "SUCCESS" for "ok"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "ok", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And every NOTARY gets an e-mail with the subject "{ORG:R1} - Onboarding Request Ready for Review"

  @D20 @negative
  Scenario: A request returned for correction does not send the review mail to the NOTARY
    Given the validation service answers "REJECTED" for "rq"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "rq", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_PROGRESS"
    And no e-mail to "notary1" about "R1" with the subject "{ORG:R1} - Onboarding Request Ready for Review" arrives within 15 seconds

  # ------------------------------------------------------------------ the applicant's mail (SIMPL-19833)

  @AC_SIMPL-19833_AC1 @D20 @D28
  Scenario: The NOTARY approves: the applicant gets a mail with the organisation and the new status
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" approves "R1"
    Then the response status is 200
    And an e-mail to "applicant1" about "R1" arrives that mentions "approved"

  @AC_SIMPL-19833_AC2 @D20 @D8
  Scenario: The request is approved automatically: the applicant gets a mail with the new status
    Given the validation service answers "SUCCESS" for "ok"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "ok", "required": true, "forApproval": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "APPROVED"
    And an e-mail to "applicant1" about "R1" arrives that mentions "approved"

  @AC_SIMPL-19833_AC3 @D20 @D28
  Scenario: The NOTARY rejects: the applicant gets a mail with the new status and the cause
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" rejects "R1" with the cause "Missing signature {RID}"
    Then the response status is 200
    And an e-mail to "applicant1" about "R1" arrives that mentions "rejected" and "Missing signature {RID}"

  @AC_SIMPL-19833_AC4 @D20 @D28
  Scenario: The NOTARY requests a revision: the applicant gets a mail with the new status
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" requests a revision of "R1"
    Then the response status is 200
    And an e-mail to "applicant1" about "R1" arrives that mentions "in progress"

  @AC_SIMPL-19833_AC5 @D20 @D8 @D28
  Scenario: The request is returned for correction automatically: the applicant gets a mail with the new status
    Given the validation service answers "REJECTED" for "rq"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "rq", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_PROGRESS"
    And an e-mail to "applicant1" about "R1" arrives that mentions "in progress"

  # ------------------------------------------------------------------ expiry (SIMPL-6248, D12)

  @AC_SIMPL-6248_AC1 @AC_SIMPL-6248_AC2 @AC_SIMPL-6248_AC3 @AC_SIMPL-19833_AC6 @D12 @D20 @D29
  Scenario: An IN_PROGRESS request whose timeframe ran out is rejected for inactivity; a request in review is not
    Given "applicant1" has an onboarding request "R2" in status "IN_REVIEW"
    And "applicant1" has an onboarding request "R1"
    And "notary1" sends PATCH "/v1/onboardingRequests/{R2.id}" with the body
      """
      {"expirationTimeframe": 0, "expirationTimeframeTimeUnit": "HOUR"}
      """
    And the response status is 200
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 0, "expirationTimeframeTimeUnit": "HOUR"}
      """
    Then the response status is 200
    And the request "R1" reaches status "REJECTED" within the job wait
    And the request "R1" field "rejectionCause" contains "inactivity" ignoring case
    And the request "R2" has the status "IN_REVIEW"
    And the business log has a line "onboarding_request_status_change" for the request "R1" with the actor type "SYSTEM"
    And that business log line shows the move from "IN_PROGRESS" to "REJECTED"
    And an e-mail to "applicant1" about "R1" arrives that mentions "rejected" and "inactivity"

  @AC_SIMPL-6248_AC1 @D12
  Scenario: A request with time left is not expired by the job
    Given "applicant1" has an onboarding request "R2"
    And "applicant1" has an onboarding request "R1"
    And "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 0, "expirationTimeframeTimeUnit": "DAY"}
      """
    When the request "R1" reaches status "REJECTED" within the job wait
    Then the request "R2" has the status "IN_PROGRESS"

  @AC_SIMPL-6248_AC4 @AC_SIMPL-6248_AC5 @wip
  Scenario: Only one instance runs the expiry job at a time, and a failed run logs an ERROR line
    # wip: the stack runs one backend instance against the store, and a job failure cannot be provoked
    # through the API. Listed in COVERAGE.md.
    Given "applicant1" has an onboarding request "R1"
    Then the request "R1" has the status "IN_PROGRESS"

  # ------------------------------------------------------------------ retention (SIMPL-10115, SIMPL-24269, D13)

  @AC_SIMPL-10115_AC1 @AC_SIMPL-10115_AC2 @D13 @wip
  Scenario: A REJECTED request older than the retention period is deleted with its documents and comments
    # wip: the build profile has no short retention period (default 30 days, D13); only the job interval is
    # overridden (E6). Question listed in COVERAGE.md.
    Given "applicant1" has an onboarding request "R1" in status "REJECTED"
    Then the request "R1" no longer exists within the job wait
    And the business log has a line "onboarding_request_deleted" for the request "R1" with the actor type "SYSTEM"

  @AC_SIMPL-24269_AC1 @D13 @wip
  Scenario: The retention job keeps the applicant account while the applicant has another request
    # wip: no short retention period in the build profile. Listed in COVERAGE.md.
    Given the account of "newuser2" is restored after the scenario
    And "newuser2" has an onboarding request "R1" in status "REJECTED"
    And "newuser2" has an onboarding request "R2"
    Then the request "R1" no longer exists within the job wait
    And the token of "newuser2" can still be fetched
    And the request "R2" still exists

  @AC_SIMPL-24269_AC2 @AC_SIMPL-10115_AC2 @D13 @wip
  Scenario: The retention job deletes the applicant account when no other request is left
    # wip: no short retention period in the build profile. Listed in COVERAGE.md.
    Given the account of "newuser2" is restored after the scenario
    And "newuser2" has an onboarding request "R1" in status "REJECTED"
    Then the request "R1" no longer exists within the job wait
    And the token of "newuser2" can no longer be fetched within 60 seconds

  @AC_SIMPL-10115_AC3 @AC_SIMPL-10115_AC4 @D13 @wip
  Scenario: Only one instance runs the retention job at a time, and a failed run logs an ERROR line
    # wip: one backend instance; a job failure cannot be provoked through the API. Listed in COVERAGE.md.
    Given "applicant1" has an onboarding request "R1" in status "REJECTED"
    Then the request "R1" has the status "REJECTED"
