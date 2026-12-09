Feature: Expiry of stale onboarding requests
  Only requests IN_PROGRESS expire: when lastStatusUpdateTimestamp plus the request's timeframe has passed, the expiry
  job rejects the request with a cause (wording not fixed: D12 suggests 'Closed due to inactivity', upstream says
  'Request expired'), logs the change with actor SYSTEM and mails the applicant
  (D12, SIMPL-6248). The scenarios set the request timeframe to 0 through the NOTARY PATCH, so the request is expired
  at the next job run; the job interval comes from the build's test-only override (E6). EXPIRY_WAIT_SECONDS bounds
  the wait.

  @AC_SIMPL-6248_AC1 @AC_SIMPL-6248_AC2 @AC_SIMPL-6248_AC3 @D12 @E6
  Scenario: An expired request in progress is rejected for inactivity; a request in review is not touched
    Given applicant1 has an onboarding request "R1"
    And applicant1 has an onboarding request "R2" in status IN_REVIEW
    And the expiration timeframe of request "R2" is set to 0 HOUR
    And the expiration timeframe of request "R1" is set to 0 HOUR
    Then request "R1" reaches status REJECTED within the expiry wait
    And request "R1" field "rejectionCause" is present
    When notary1 reads request "R1"
    Then the response field "rejectionCause" is not empty
    And request "R2" has status IN_REVIEW

  @AC_SIMPL-6248_AC1 @D12
  Scenario: A request in progress with time left does not expire
    Given applicant1 has an onboarding request "R1"
    And applicant1 has an onboarding request "R2"
    And the expiration timeframe of request "R1" is set to 0 HOUR
    And the expiration timeframe of request "R2" is set to 1 YEAR
    Then request "R1" reaches status REJECTED within the expiry wait
    And request "R2" has status IN_PROGRESS

  @AC_SIMPL-19833_AC6 @D12 @D20
  Scenario: The applicant is told by e-mail when the request expires
    Given applicant1 has an onboarding request "R1"
    And the expiration timeframe of request "R1" is set to 0 HOUR
    Then request "R1" reaches status REJECTED within the expiry wait
    And the applicant receives an e-mail about request "R1"
    And the e-mail contains "Org R1 {RID}"

  @D12 @D29
  Scenario: The expiry is logged as a status change by the system
    Given applicant1 has an onboarding request "R1"
    And the expiration timeframe of request "R1" is set to 0 HOUR
    Then request "R1" reaches status REJECTED within the expiry wait
    And a business log "onboarding_request_status_change" is written for request "R1" from IN_PROGRESS to REJECTED
    And that business log names the actor SYSTEM

  @AC_SIMPL-6248_AC4 @AC_SIMPL-6248_AC5 @wip
  Scenario: The expiry job runs once in a cluster and logs an ERROR when it fails
    # Not runnable: needs two backend instances and a forced job failure; the build profile offers neither.
    Given the component fails internally during the expiry job
    Then a business log "expiry_failed" is written for request "R1"
