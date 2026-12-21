Feature: Contract consent assertion on the details of a Provider-side usage contract
  SIMPL-31047 and decision D23: the status is read live from Consent Management on every read.

  @AC_SIMPL-31047_AC1 @AC_SIMPL-31047_AC2 @D23
  Scenario: A usage contract with a consent assertion offers the action to update it
    Given a Provider-side usage contract "A" in state "CREATED"
    And Consent Management holds the assertion "assert-{run}-1" with status "ACTIVE" for "A"
    When "writer" reads the usage contract "A"
    Then the response status is 200
    And the response field "consentAssertion.consentAssertionId" equals "assert-{run}-1"
    And the response field "consentAssertion.status" equals "ACTIVE"
    And the response field "consentAssertion.manageUrl" equals "http://stubs:8080/consent-ui/consentAssertions/assert-{run}-1"
    And the response field "availableActions" contains "UPDATE_CONSENT"
    And the Consent Management stub was asked for the usage contract "A"

  @AC_SIMPL-31047_AC1 @D23 @D26
  Scenario: A user with the read role does not get the update action
    Given a Provider-side usage contract "A" in state "CREATED"
    And Consent Management holds the assertion "assert-{run}-2" with status "ACTIVE" for "A"
    When "reader" reads the usage contract "A"
    Then the response field "consentAssertion.status" equals "ACTIVE"
    And the response field "availableActions" does not contain "UPDATE_CONSENT"

  @AC_SIMPL-31047_AC3 @D23
  Scenario: A change in the consent manager shows on the next read
    Given a Provider-side usage contract "A" in state "CREATED"
    And Consent Management holds the assertion "assert-{run}-3" with status "ACTIVE" for "A"
    When "writer" reads the usage contract "A"
    Then the response field "consentAssertion.status" equals "ACTIVE"
    When Consent Management changes the assertion "assert-{run}-3" to "WITHDRAWN" for "A"
    And "writer" reads the usage contract "A"
    Then the response field "consentAssertion.status" equals "WITHDRAWN"
    And the response field "consentAssertion.consentAssertionId" equals "assert-{run}-3"

  @AC_SIMPL-31047_AC4 @D23
  Scenario: Without a consent assertion there is no update action
    Given a Provider-side usage contract "A" in state "CREATED"
    When "writer" reads the usage contract "A"
    Then the response status is 200
    And the response field "consentAssertion" is absent
    And the response field "availableActions" does not contain "UPDATE_CONSENT"

  @D23
  Scenario: The consent assertion is shown in the details only, not in the list
    Given a Provider-side usage contract "A" in state "CREATED"
    And Consent Management holds the assertion "assert-{run}-4" with status "ACTIVE" for "A"
    When "writer" lists usage contracts with the query "contractNegotiationId={A.neg}"
    Then the response field "items.0.consentAssertion" is absent

  @D23
  Scenario: A Consumer-side usage contract carries no consent assertion
    Given a Consumer-side usage contract "A" in state "CREATED"
    And Consent Management holds the assertion "assert-{run}-5" with status "ACTIVE" for "A"
    When "writer" reads the usage contract "A"
    Then the response field "consentAssertion" is absent
    And the response field "availableActions" does not contain "UPDATE_CONSENT"

  @D23 @D32 @ARCH-35 @negative @serial
  Scenario Outline: Consent Management down degrades the details and does not fail them
    Given a Provider-side usage contract "A" in state "CREATED"
    And Consent Management holds the assertion "assert-{run}-6" with status "ACTIVE" for "A"
    And the "consent" stub answers in mode "<mode>"
    When "writer" reads the usage contract "A"
    Then the response status is 200
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "consentAssertion" is absent
    And the response field "availableActions" does not contain "UPDATE_CONSENT"

    Examples:
      | mode        |
      | FAIL_500    |
      | UNAVAILABLE |
      | TIMEOUT     |
