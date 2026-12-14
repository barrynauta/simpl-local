Feature: REG-002 Business log: the trace id of the caller is written

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 1 suite (verbatim), see ../REGRESSIONS.md.
  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  # from run 1 14_business_logs.feature
  # Adapted: the body names the participant type by id as D14 (settled) requires.
  @regression @REG-002 @D30 @D29 @BLG-trace-w3c @MSV-07
  Scenario: The trace id of the traceparent header is written to the business log
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the traceparent "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01" and the body
      """
      {"organization": "bt-{RID}-traced", "contactEmail": "trace-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}", "value": "CONSUMER"}}
      """
    And I save the response field "id" as "traced_id"
    Then the business log has a line "onboarding_request_created" for the saved request "traced_id" with the actor type "USER"
    And that business log line carries the trace id "4bf92f3577b34da6a3ce929d0e0e4736"
