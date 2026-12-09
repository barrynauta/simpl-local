Feature: Reference data: participant types, statuses, MIME types supported, eIDAS attributes, version

  @D33
  Scenario: The four participant types are offered with their labels
    When applicant1 sends GET "/v1/participantTypes"
    Then the response status is 200
    And the response field "." has 4 items
    And the list "." of the response has an item whose "value" is "CONSUMER"
    And the list "." of the response has an item whose "label" is "Consumer"
    And the list "." of the response has an item whose "label" is "Data Provider"
    And the list "." of the response has an item whose "label" is "Infrastructure Provider"
    And the list "." of the response has an item whose "label" is "Application Provider"
    And the list "." of the response has an item whose "value" is "DATA_PROVIDER"
    And the list "." of the response has an item whose "value" is "INFRASTRUCTURE_PROVIDER"
    And the list "." of the response has an item whose "value" is "APPLICATION_PROVIDER"

  @D28
  Scenario: The five statuses carry their fixed labels
    Given the status labels are reset to the labels of D28
    When notary1 sends GET "/v1/onboardingStatus"
    Then the response status is 200
    And the response field "." has 5 items
    And the list "." of the response has an item whose "label" is "IN PROGRESS"
    And the list "." of the response has an item whose "label" is "EVALUATING"
    And the list "." of the response has an item whose "label" is "IN REVIEW"
    And the list "." of the response has an item whose "label" is "APPROVED"
    And the list "." of the response has an item whose "label" is "REJECTED"
    When applicant1 sends GET "/v1/onboardingStatus"
    Then the response status is 200

  @D28 @D36
  Scenario: The T2IAA_M user changes a status label and the new label shows on requests
    Given the status APPROVED is known as "S"
    When manager1 sends PATCH "/v1/onboardingStatus/{S}?label=Approved-{RID}"
    Then the response status is 204
    When notary1 sends GET "/v1/onboardingStatus"
    Then the list "." of the response has an item whose "label" is "Approved-{RID}"

  @D28 @D26 @negative
  Scenario: Only the T2IAA_M user changes a status label
    Given the status REJECTED is known as "S"
    When notary1 sends PATCH "/v1/onboardingStatus/{S}?label=Hacked-{RID}"
    Then the response status is 403
    When notary1 sends GET "/v1/onboardingStatus"
    Then the list "." of the response has no item whose "label" is "Hacked-{RID}"

  @D36
  Scenario: The version endpoint keeps its published body
    When manager1 sends GET "/v1/info/version"
    Then the response status is 200
    And the response field "build.version" is present
    And the response field "build.artifact" is present

  @D63 @D36
  Scenario: The supported MIME types are listed for MIME type management
    When manager1 sends GET "/v1/mimeTypes/supported"
    Then the response status is 200
    And the response field "." has at least 1 item

  @AC_SIMPL-20637_AC1 @D24
  Scenario: The T2IAA_M user reads the eIDAS attribute catalogue
    When manager1 sends GET "/v1/eidasAttributes"
    Then the response status is 200
    And the response field "." has at least 1 item
    And the response field "[0].uri" is present
    And the response field "[0].friendlyName" is present
    And the response field "[0].humanReadableName" is present
    And the response field "[0].personType" matches "NATURAL_PERSON|LEGAL_PERSON"
    And the response field "[0].category" matches "MANDATORY_MDS|OPTIONAL_MDS|COMMON|SECTOR_SPECIFIC"

  @AC_SIMPL-20637_AC4 @D24 @D68 @eidas_off @negative
  Scenario: The eIDAS attribute catalogue is refused when the eIDAS feature is off
    When manager1 sends GET "/v1/eidasAttributes" to the eidas-off backend
    Then the response status is 403
    And the response is a Simpl problem
    And the problem detail contains "eIDAS Login feature disabled"

  @AC_SIMPL-20637_AC5 @D24 @wip
  Scenario: The deployment documentation names the eIDAS switch and its default
    # Documentation criterion: checked by the reviewer of the build documents, not over HTTP.
    Given in the UI, the deployment documentation of the onboarding backend is open
    Then in the UI, it names the property eidas.enabled and says the default is disabled
