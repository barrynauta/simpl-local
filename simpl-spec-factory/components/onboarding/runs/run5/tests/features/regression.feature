Feature: Regressions (API): bugs found once stay a test
  Taken from input/regressions/features (REG-001 to REG-016). Only the wording is adapted to the
  step vocabulary of this suite: the standard template has the documents "Statutes" (mandatory) and
  "Annex" (optional) instead of "Main document" and "Extra document". The UI regressions are in
  regression_ui.feature. Backgrounds are written into each scenario.

  # REG-001, from run 1 03_validation_rules.feature
  @regression @REG-001 @D8
  Scenario: REG-001 The T2IAA_M replaces the whole rule list with a bulk PUT
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the template has a presence check rule "P1" on "Statutes" that is required and not for approval
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"content": [
        {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Bulk {RID}", "description": "d", "validSince": "{NOW:-1d}",
         "active": true, "required": false, "forApproval": false, "documentTemplate": {"id": "{DOCTPL:Annex}"}}]}
      """
    Then the response status is 200
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules"
    Then the response list "content" has an item with "name" "Bulk {RID}"
    And the response list "content" has no item with "id" "{RULE:P1}"

  # REG-001, from run 1 03_validation_rules.feature
  @regression @REG-001 @AC_SIMPL-24263_AC2 @D8
  Scenario: REG-001 A bulk PUT that leaves out a used rule deletes it, the request keeps its snapshot
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the template has a presence check rule "P1" on "Annex" that is required and not for approval
    And "applicant1" has created the onboarding request "R1"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"content": []}
      """
    Then the response status is 200
    And the template has no rule named "{P1.name}"
    And the rule "P1" of "R1" has the execution status "NOT_EXECUTED"

  # REG-002, from run 1 14_business_logs.feature
  @regression @REG-002 @D30 @D29 @BLG-trace-w3c @MSV-07
  Scenario: REG-002 The trace id of the traceparent header is written to the business log
    Given the "CONSUMER" onboarding procedure template has the standard content
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the traceparent "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01" and the body
      """
      {"organization": "bt-{RID}-traced", "contactEmail": "trace-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}}
      """
    And I save the response field "id" as "traced_id"
    Then the business log has a line "onboarding_request_created" for the saved request "traced_id" with the actor type "USER"
    And that business log line carries the trace id "4bf92f3577b34da6a3ce929d0e0e4736"

  # REG-003, from run 2 comments.feature
  @regression @REG-003 @AC_SIMPL-5152_AC6 @D10
  Scenario: REG-003 A comment carries the author, a timestamp and the content, newest first
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has added the comment "First {RID}"
    And 1 seconds have passed
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Second {RID}"}
      """
    Then the response status is 200
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "comments[0].content" is "Second {RID}"
    And the response field "comments[1].content" is "First {RID}"
    And the response field "comments[0].author" is "{USERNAME:applicant1}"
    And the response field "comments[0].creationTimestamp" is present
    And the response list "comments" is sorted by "creationTimestamp" descending

  # REG-004, from run 2 templates.feature (adapted: the APPLICATION_PROVIDER document "Statutes", type UPLOAD)
  @regression @REG-004 @AC_SIMPL-20532_AC5 @D21 @negative
  Scenario: REG-004 Changing the type of an existing document template answers 400 (D21)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Statutes}", "name": "Statutes", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}"
    Then the response list "documentTemplates" has an item with "type" "UPLOAD"
    And the response list "documentTemplates" has no item with "type" "EIDAS"

  # REG-011, from run 3 requests_update.feature
  # @D31 is dropped (8 Dec 2026); the criterion SIMPL-22405/AC4 itself still asks for 400 when no supported field is sent.
  @regression @REG-011 @AC_SIMPL-22405_AC4 @negative @requests @D12 @D18
  Scenario Outline: REG-011 The NOTARY sends none of the supported fields: 400 and nothing changes
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And applicant1 has an onboarding request "R1"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" field "expirationTimeframe" is "10"
    And the request "R1" field "organization" is "{R1.organization}"

    Examples:
      | body                                        |
      | {}                                          |
      | {"organization": "Org {RID} Renamed"}       |
      | {"status": {"value": "APPROVED"}}           |

  # REG-011, from run 3 requests_update.feature
  # @D31 is dropped (8 Dec 2026); the criterion SIMPL-22405/AC8 itself still asks for 400 when no supported field is sent.
  @regression @REG-011 @AC_SIMPL-22405_AC8 @negative @requests @D12 @D18
  Scenario: REG-011 The owner sends no supported field: 400
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And applicant1 has an onboarding request "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" field "expirationTimeframe" is "10"
