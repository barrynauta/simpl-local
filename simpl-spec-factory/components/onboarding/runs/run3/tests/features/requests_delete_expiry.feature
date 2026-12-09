@requests @D13
Feature: Deleting onboarding requests, expiry and account deletion
  The applicant deletes its own request while it is IN_PROGRESS, EVALUATING or IN_REVIEW;
  the NOTARY deletes APPROVED and REJECTED requests and never touches the participant (D13).
  IN_PROGRESS requests expire after their timeframe (D12). In the test stack one HOUR of
  expiry lasts one second and the jobs run every two seconds (E6).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"

  # ---- NOTARY delete (SIMPL-31514) -----------------------------------------------------

  @AC_SIMPL-31514_AC1
  Scenario: The NOTARY deletes an approved request; the participant is not touched
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    And the stub journal is marked
    When notary1 sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And the response body is empty
    And the request "R1" no longer exists
    And the Identity Provider received no participant deletion
    And no onboarding request with organisation "{R1.organization}" exists

  @AC_SIMPL-31514_AC2
  Scenario: The NOTARY deletes a rejected request
    Given applicant1 has an onboarding request "R1" in status "REJECTED"
    When notary1 sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And the request "R1" no longer exists

  @AC_SIMPL-31514_AC3 @D5 @negative
  Scenario Outline: The NOTARY cannot delete a request that is not final
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When notary1 sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has status "<status>"

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @AC_SIMPL-31514_AC4 @negative
  Scenario: The NOTARY deleting an unknown request gets 404
    When notary1 sends DELETE "/v1/onboardingRequests/{uuid}"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-31514_AC5 @AC_SIMPL-31515_AC6 @D26 @OWASP-02 @negative
  Scenario Outline: A user with neither the NOTARY nor the APPLICANT role cannot delete
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When <user> sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response is a problem "accessDenied" with status 403
    And the request "R1" still exists

    Examples:
      | user     | status      |
      | other1   | APPROVED    |
      | manager1 | REJECTED    |
      | other1   | IN_PROGRESS |
      | manager1 | IN_REVIEW   |

  @AC_SIMPL-31514_AC6 @AC_SIMPL-31515_AC7 @D26 @OWASP-08 @negative
  Scenario: Deleting without a token answers 401
    Given applicant1 has an onboarding request "R1"
    When an anonymous caller sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response is a problem "authenticationRequired" with status 401
    And the request "R1" still exists

  # ---- applicant delete (SIMPL-31515) --------------------------------------------------

  @AC_SIMPL-31515_AC1
  Scenario Outline: The owner deletes a request that is not final; the account stays
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When applicant1 sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And the request "R1" no longer exists
    And applicant1 can still log in

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @AC_SIMPL-31515_AC1 @D13
  Scenario: The owner deletes a request while its rules are evaluating
    Given a fresh onboarding procedure template "TE" for "CONSUMER"
    And the template "TE" has a rule "SLOW"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "slow", "required": true}
      """
    And the validation service answers "SUCCESS" for "slow" after 8000 ms
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded the document "Statutes" of "R1"
    And applicant1 has submitted "R1"
    And the request "R1" has status "EVALUATING"
    When applicant1 sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And the request "R1" no longer exists
    And 10 seconds pass
    And the request "R1" no longer exists

  @AC_SIMPL-31515_AC2 @AC_SIMPL-31515_AC3 @D5 @negative
  Scenario Outline: The owner cannot delete a final request
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When applicant1 sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has status "<status>"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-31515_AC5 @D6 @negative
  Scenario: The owner deleting an unknown request gets 404
    When applicant1 sends DELETE "/v1/onboardingRequests/{uuid}"
    Then the response is a problem "resourceNotFound" with status 404

  @D13 @D5 @negative
  Scenario: Deleting with an id that is not a UUID answers 400
    When notary1 sends DELETE "/v1/onboardingRequests/not-a-uuid"
    Then the response is a problem "invalidInput" with status 400

  # ---- expiry (SIMPL-6248, D12) --------------------------------------------------------

  @AC_SIMPL-6248_AC1 @AC_SIMPL-6248_AC2 @AC_SIMPL-6248_AC3 @D12 @D20
  Scenario: An IN_PROGRESS request without a status change within its timeframe is rejected for inactivity
    Given a fresh onboarding procedure template "TX" for "CONSUMER" with
      """
      {"timeframe": [2, "HOUR"]}
      """
    And applicant1 has an onboarding request "R1"
    And the expiry job has had time to run for a timeframe of 2 HOUR
    Then the request "R1" reaches status "REJECTED" within 20 seconds
    And the request "R1" field "rejectionCause" is "Closed due to inactivity"
    And the request "R1" still exists
    And an e-mail to the applicant of "R1" arrives whose body contains "Closed due to inactivity"
    And the e-mail body contains "Rejected"

  @AC_SIMPL-6248_AC1 @D12 @D29
  Scenario: The expiry is logged as a status change by the system
    Given a fresh onboarding procedure template "TX" for "CONSUMER" with
      """
      {"timeframe": [1, "HOUR"]}
      """
    And applicant1 has an onboarding request "R1"
    When the request "R1" reaches status "REJECTED" within 20 seconds
    Then the business log has an event "onboarding_request_status_changed" for "R1" from "IN_PROGRESS" to "REJECTED"
    And the log event field "actorType" is "SYSTEM"
    And the log event has no field "actorUsername"

  @AC_SIMPL-6248_AC1 @D12
  Scenario: A request in review does not expire
    Given a fresh onboarding procedure template "TX" for "CONSUMER" with
      """
      {"timeframe": [1, "HOUR"]}
      """
    And applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    Then the request "R1" stays in status "IN_REVIEW" for 8 seconds

  @AC_SIMPL-6248_AC1 @D12
  Scenario: A request within its timeframe stays IN_PROGRESS
    Given a fresh onboarding procedure template "TX" for "CONSUMER" with
      """
      {"timeframe": [1, "DAY"]}
      """
    And applicant1 has an onboarding request "R1"
    Then the request "R1" stays in status "IN_PROGRESS" for 8 seconds

  @D12
  Scenario: The NOTARY shortens the timeframe and the request expires
    Given applicant1 has an onboarding request "R1"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"expirationTimeframe": 1, "expirationTimeframeTimeUnit": "HOUR"}
      """
    Then the response status is 200
    And the request "R1" reaches status "REJECTED" within 20 seconds
    And the request "R1" field "rejectionCause" is "Closed due to inactivity"

  @D12
  Scenario: A revision restarts the clock from the status change
    Given a fresh onboarding procedure template "TX" for "CONSUMER" with
      """
      {"timeframe": [1, "YEAR"]}
      """
    And applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"expirationTimeframe": 6, "expirationTimeframeTimeUnit": "HOUR"}
      """
    And the response status is 200
    # 6 HOUR = 6 s in the test stack; IN_REVIEW never expires, so 8 s pass without effect.
    And 8 seconds pass
    And the request "R1" has status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    Then the response status is 200
    And the request "R1" stays in status "IN_PROGRESS" for 3 seconds
    And the request "R1" reaches status "REJECTED" within 25 seconds
    And the request "R1" field "rejectionCause" is "Closed due to inactivity"

  # Several replicas are not part of the test stack, so a concurrent run of the job cannot
  # be provoked from outside.
  @wip @AC_SIMPL-6248_AC4 @AC_SIMPL-10115_AC3
  Scenario: The expiry and retention jobs never run twice at the same time
    Given applicant1 has an onboarding request "R1"

  # A failing job run cannot be caused through the API (the store is shared with the
  # running backend); the ERROR line is not observable without it.
  @wip @AC_SIMPL-6248_AC5 @AC_SIMPL-10115_AC4
  Scenario: A failed job run logs an ERROR line
    Given applicant1 has an onboarding request "R1"

  # ---- retention (SIMPL-10115, SIMPL-24269) --------------------------------------------
  # The retention period stays at its default P30D in the test stack (E6 shortens only the
  # expiry hour and the job intervals), so the deletion of old REJECTED requests and of the
  # applicant account by the retention job cannot be observed within a test run.

  @wip @AC_SIMPL-10115_AC1 @AC_SIMPL-10115_AC2 @D13
  Scenario: The retention job deletes REJECTED requests older than the retention period
    Given applicant1 has an onboarding request "R1" in status "REJECTED"
    Then the request "R1" disappears within 60 seconds

  @wip @AC_SIMPL-24269_AC1 @D13
  Scenario: The retention job keeps the account of an applicant with other requests
    Given a new user "keeper" without a Simpl role
    And keeper has an onboarding request "R1" in status "REJECTED"
    And keeper has an onboarding request "R2"
    Then the request "R1" disappears within 60 seconds
    And keeper can still log in

  @wip @AC_SIMPL-24269_AC2 @D13
  Scenario: The retention job deletes the account of an applicant with no other request
    Given a new user "leaver" without a Simpl role
    And leaver has an onboarding request "R1" in status "REJECTED"
    Then the request "R1" disappears within 60 seconds
    And leaver can no longer log in

  # ---- DELETE /user (D13, D58) ---------------------------------------------------------

  @D13 @D58
  Scenario: An applicant deletes its account: open requests go, decided ones stay, the account goes
    Given a new user "quitter" without a Simpl role
    And quitter has an onboarding request "R1"
    And quitter has an onboarding request "R2" in status "APPROVED"
    And the token of quitter holds the role "APPLICANT"
    And I save the token claim "sub" of quitter as "QSUB"
    When quitter sends DELETE "/tier1/v2/user"
    Then the response status is 204
    And the request "R1" disappears within 90 seconds
    And the request "R2" still exists
    And quitter can no longer log in
    # The event of this user, matched by deletedUserId (review SR-37). D58 does not say which
    # request id it carries when there are several, so only its presence is checked.
    And the business log has an event "applicant_account_deleted" whose field "deletedUserId" is "{QSUB}"
    And the log event field "actorType" is "SYSTEM"
    And the log event has the fields "onboardingRequestId"
    And the log event has no field "actorUsername"
    And the log event has no field "username"
    And the log event has no field "email"

  @D13 @D26 @negative
  Scenario: Deleting the account without a token answers 401
    When an anonymous caller sends DELETE "/tier1/v2/user"
    Then the response is a problem "authenticationRequired" with status 401

  @D13 @D26 @OWASP-02 @negative
  Scenario Outline: Only an APPLICANT may delete its account
    When <user> sends DELETE "/tier1/v2/user"
    Then the response is a problem "accessDenied" with status 403
    And <user> can still log in

    Examples:
      | user     |
      | notary1  |
      | manager1 |
      | other1   |
