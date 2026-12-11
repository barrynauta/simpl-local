@jobs
Feature: Background jobs: expiry of inactive requests and stuck evaluations

  The expiry job rejects IN_PROGRESS requests whose timeframe has passed since the last status change, with
  the cause "Closed due to inactivity" (D12). A timeframe of 0 expires at the next run of the job. The stack
  has a test-only job interval; EXPIRY_WAIT bounds the wait.

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-6248_AC1 @AC_SIMPL-6248_AC2 @AC_SIMPL-6248_AC3 @D12 @D7
  Scenario: An inactive request in progress is rejected for inactivity
    Given "applicant1" has an onboarding request "R1"
    And "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 0}
      """
    And the response status is 200
    Then the request "R1" reaches status "REJECTED" within the expiry wait
    And the request "R1" field "rejectionCause" is "Closed due to inactivity"

  @AC_SIMPL-6248_AC1 @D12
  Scenario: A request in review does not expire
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "applicant2" has an onboarding request "R2"
    And "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 0}
      """
    And "notary1" sends PATCH "/v1/onboardingRequests/{R2.id}" with the body
      """
      {"expirationTimeframe": 0}
      """
    When the request "R2" reaches status "REJECTED" within the expiry wait
    Then the request "R1" has status "IN_REVIEW"

  @AC_SIMPL-6248_AC1 @D12
  Scenario: A request within its timeframe does not expire
    Given "applicant1" has an onboarding request "R1"
    And "applicant2" has an onboarding request "R2"
    And "notary1" sends PATCH "/v1/onboardingRequests/{R2.id}" with the body
      """
      {"expirationTimeframe": 0}
      """
    When the request "R2" reaches status "REJECTED" within the expiry wait
    Then the request "R1" has status "IN_PROGRESS"

  @AC_SIMPL-12206_AC1 @AC_SIMPL-12206_AC2 @D7 @wip
  Scenario: A request stuck in EVALUATING is moved to IN_REVIEW and its unfinished executions to FAULT
    # Needs an evaluation timeout of seconds in the test stack; the build profile names none (COVERAGE.md).
    Given the validation service answers "SUCCESS" for "hang" after 600000 ms
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "hang"}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    When the evaluation timeout has passed
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "FAULT"
