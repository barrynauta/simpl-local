Feature: Expiry of inactive onboarding requests
  The expiry job rejects requests that stay IN_PROGRESS longer than their expiration
  timeframe (SIMPL-6248, D7, D12, E6). The test stack sets
  ONBOARDING_EXPIRY_HOUR_LENGTH=PT1S, so one HOUR lasts one second and one DAY 24
  seconds, and the job runs every 2 seconds.

  @AC_SIMPL-6248_AC1 @AC_SIMPL-6248_AC2 @AC_SIMPL-6248_AC3 @D12 @D7
  Scenario: A request IN_PROGRESS beyond its timeframe is rejected as closed due to inactivity (D12)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the expiration timeframe 3 "HOUR"
    And "applicant1" has created an onboarding request for "CONSUMER"
    When 10 seconds have passed
    Then the onboarding request status becomes "REJECTED"
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "rejectionCause" is "Closed due to inactivity"

  @AC_SIMPL-6248_AC1 @D12
  Scenario: A request IN_PROGRESS within its timeframe does not expire (D12)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the expiration timeframe 1 "DAY"
    And "applicant1" has created an onboarding request for "CONSUMER"
    Then the onboarding request status stays "IN_PROGRESS" for 8 seconds

  @AC_SIMPL-6248_AC1 @D12
  Scenario: Only requests IN_PROGRESS expire; a request IN_REVIEW does not (D12)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request in status "IN_REVIEW"
    And the NOTARY sets the expiration timeframe of the onboarding request to 2 "HOUR"
    Then the onboarding request status stays "IN_REVIEW" for 8 seconds

  @AC_SIMPL-6248_AC1 @D12
  Scenario: The timeframe counts from the last state change (SIMPL-6248/AC1)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the expiration timeframe 6 "HOUR"
    And "applicant1" has an onboarding request in status "IN_REVIEW"
    And 7 seconds have passed
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/requestRevision"
    Then the response status is 200
    And the onboarding request status stays "IN_PROGRESS" for 3 seconds
    And the onboarding request status becomes "REJECTED"

  @D12
  Scenario: Uploads and comments do not restart the expiry clock (D12)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the expiration timeframe 8 "HOUR"
    And "applicant1" has created an onboarding request for "CONSUMER"
    And 6 seconds have passed
    When "applicant1" uploads a valid file to the document "Document A"
    Then the response status is 200
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Still here {RID}"}
      """
    Then the response status is 200
    And the onboarding request status becomes "REJECTED" within 6 seconds

  @AC_SIMPL-22405_AC1 @D12
  Scenario: A timeframe the NOTARY sets on the request replaces the template default (D12)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has created an onboarding request for "CONSUMER"
    And the NOTARY sets the expiration timeframe of the onboarding request to 2 "HOUR"
    When 6 seconds have passed
    Then the onboarding request status becomes "REJECTED"

  @AC_SIMPL-19833_AC6 @D12 @D20 @D71
  Scenario: The applicant gets an e-mail when its request expires (D12, D20)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the expiration timeframe 2 "HOUR"
    And "applicant1" has created an onboarding request for "CONSUMER"
    When the onboarding request status becomes "REJECTED"
    Then the applicant "applicant1" receives an e-mail about the onboarding request that contains "Rejected"
    And the e-mail body contains "Closed due to inactivity"
