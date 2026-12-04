Feature: eIDAS documents and eIDAS rules
  An applicant who logged in with eIDAS fetches its eIDAS document from the Tier 1
  authentication provider into the template's EIDAS document slot (D10, D24);
  eIDAS rules check its attributes on submit (D8, D24).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the template also has an optional eIDAS document "eID document"

  @AC_SIMPL-20249_AC1 @D10 @D24 @E6
  Scenario: An eIDAS user fetches the eIDAS document into the EIDAS slot
    Given "eidas1" has created the onboarding request "R1"
    When "eidas1" fetches the eIDAS attributes into the document "eID document" of "R1"
    Then the response status is 204
    And the document "eID document" of "R1" has content

  @AC_SIMPL-20596_AC1 @AC_SIMPL-20596_AC2 @D24 @D10
  Scenario Outline: "<user>" reads the attribute names and values of the fetched document
    Given "eidas1" has created the onboarding request "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R1"
    When "<user>" reads the eIDAS attributes of the document "eID document" of "R1"
    Then the response status is 200
    And the eIDAS attributes response lists attributes with values

    Examples:
      | user    |
      | eidas1  |
      | notary1 |

  @AC_SIMPL-20249_AC2 @D10 @negative
  Scenario: A user who did not log in with eIDAS answers 409 authenticationMethodNotAllowed
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" fetches the eIDAS attributes into the document "eID document" of "R1"
    Then the response is a problem "authenticationMethodNotAllowed" with status 409
    And the problem detail contains "Only users authenticated via eIDAS can upload this document"
    And the document "eID document" of "R1" has no content but still exists

  @AC_SIMPL-20249_AC3 @D5 @negative
  Scenario: Fetching into a document that is not of type EIDAS answers 400 preconditionNotMet
    Given "eidas1" has created the onboarding request "R1"
    When "eidas1" fetches the eIDAS attributes into the document "Main document" of "R1"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "This operation is allowed only on a document of type eIDAS"
    And the document "Main document" of "R1" has no content but still exists

  @AC_SIMPL-20596_AC3 @AC_SIMPL-20596_AC4 @D24 @D5 @negative
  Scenario Outline: Reading attributes before any fetch answers 400 for <user>
    Given "eidas1" has created the onboarding request "R1"
    When "<user>" reads the eIDAS attributes of the document "eID document" of "R1"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "eIDAS attributes are available only after the upload of an eIDAS document"

    Examples:
      | user    |
      | eidas1  |
      | notary1 |

  @AC_SIMPL-20596_AC6 @D24 @D5 @negative
  Scenario: Reading eIDAS attributes of a document that is not of type EIDAS answers 400
    Given "eidas1" has created the onboarding request "R1"
    When "notary1" reads the eIDAS attributes of the document "Main document" of "R1"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "eIDAS attributes are available only on documents of type eIDAS"

  @AC_SIMPL-20596_AC5 @D6 @negative @OWA-API3
  Scenario: Reading the eIDAS attributes of another applicant's request answers 404
    Given "eidas1" has created the onboarding request "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R1"
    When "applicant2" reads the eIDAS attributes of the document "eID document" of "R1"
    Then the response is a problem "resourceNotFound" with status 404

  @D10 @negative
  Scenario: Fetching outside IN_PROGRESS answers 409
    Given "eidas1" has an onboarding request "R1" in status "IN_REVIEW"
    When "eidas1" fetches the eIDAS attributes into the document "eID document" of "R1"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"

  @D10 @D8
  Scenario: Fetching again overwrites the document and resets its rule executions
    Given "eidas1" has created the onboarding request "R0"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R0"
    And the template has an eIDAS rule "E1" checking that an attribute that was not fetched is present
    And "eidas1" has created the onboarding request "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R1"
    And "eidas1" has uploaded the mandatory documents of "R1"
    And "eidas1" submits "R1"
    And "R1" finishes its evaluation with the status "IN_PROGRESS"
    When "eidas1" fetches the eIDAS attributes into the document "eID document" of "R1"
    Then the response status is 204
    And the rule "E1" of "R1" has the execution status "NOT_EXECUTED"

  # ------------------------------------------------------------------ eIDAS rule evaluation

  @AC_SIMPL-20623_AC1 @AC_SIMPL-20623_AC3 @D24 @D8
  Scenario: IS_PRESENT on a fetched attribute is SUCCESS
    Given "eidas1" has created the onboarding request "R0"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R0"
    And the template has an eIDAS rule "E1" checking that a fetched attribute is present
    And "eidas1" has created the onboarding request "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R1"
    And "eidas1" has uploaded the mandatory documents of "R1"
    When "eidas1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "E1" of "R1" has the execution status "SUCCESS"

  @AC_SIMPL-20623_AC4 @D24 @D8
  Scenario: IS_PRESENT on an attribute the document does not have is REJECTED
    Given "eidas1" has created the onboarding request "R0"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R0"
    And the template has an eIDAS rule "E1" checking that an attribute that was not fetched is present
    And "eidas1" has created the onboarding request "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R1"
    And "eidas1" has uploaded the mandatory documents of "R1"
    When "eidas1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_PROGRESS"
    And the rule "E1" of "R1" has the execution status "REJECTED"

  @AC_SIMPL-20623_AC2 @AC_SIMPL-20623_AC5 @D24 @D8
  Scenario: CONTAINS with a part of the attribute value is SUCCESS
    Given "eidas1" has created the onboarding request "R0"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R0"
    And the template has an eIDAS rule "E1" checking that a fetched attribute contains part of its value
    And "eidas1" has created the onboarding request "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R1"
    And "eidas1" has uploaded the mandatory documents of "R1"
    When "eidas1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "E1" of "R1" has the execution status "SUCCESS"

  @D24 @D8
  Scenario Outline: CONTAINS that does not match is REJECTED: <case>
    Given "eidas1" has created the onboarding request "R0"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R0"
    And the template has an eIDAS rule "E1" checking that a fetched attribute contains <case>
    And "eidas1" has created the onboarding request "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R1"
    And "eidas1" has uploaded the mandatory documents of "R1"
    When "eidas1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_PROGRESS"
    And the rule "E1" of "R1" has the execution status "REJECTED"

    Examples:
      | case                               |
      | a value it does not have           |
      | its value in other letter case     |

  @D24 @D8
  Scenario: An eIDAS rule on a request without a fetched document is REJECTED with a remark, not FAULT
    Given "eidas1" has created the onboarding request "R0"
    And "eidas1" has fetched the eIDAS attributes into the document "eID document" of "R0"
    And the template has an eIDAS rule "E1" checking that a fetched attribute is present
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_PROGRESS"
    And the rule "E1" of "R1" has the execution status "REJECTED"
    And the rule "E1" of "R1" has an execution with a remark
