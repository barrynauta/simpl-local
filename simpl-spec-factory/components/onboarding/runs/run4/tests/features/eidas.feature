Feature: eIDAS document and eIDAS rules
  An applicant logged in with eIDAS (eidas1, claim idp=eidas) fetches the eIDAS document from the Tier 1
  authentication provider into the EIDAS slot (SIMPL-20249, D10). Applicant and NOTARY read its attributes
  (SIMPL-20596, D53). eIDAS rules check IS_PRESENT and CONTAINS, case-sensitive (D24).

  @AC_SIMPL-20249_AC1 @D10 @D24
  Scenario: An applicant logged in with eIDAS fetches the eIDAS document into the request
    Given the flow template is prepared
    And eidas1 has an onboarding request "R1"
    When eidas1 fetches the eIDAS attributes for document E of request "R1"
    Then the response status is 204
    And document E of request "R1" has content
    When eidas1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.E}/eidasAttributes"
    Then the response status is 200
    And the response field "." has at least 1 item

  @AC_SIMPL-20249_AC2 @D10 @negative
  Scenario: An applicant not logged in with eIDAS cannot fetch the eIDAS document
    Given applicant1 has an onboarding request "R1"
    When applicant1 fetches the eIDAS attributes for document E of request "R1"
    Then the response status is 409
    And the problem title is "Only users authenticated via eIDAS can upload this document"
    And document E of request "R1" has no content

  @AC_SIMPL-20249_AC3 @D10 @negative
  Scenario: Fetching eIDAS attributes into a document that is not of type EIDAS is refused
    Given eidas1 has an onboarding request "R1"
    When eidas1 fetches the eIDAS attributes for document A of request "R1"
    Then the response status is 400
    And the problem title is "This operation is allowed only on a document of type eIDAS"
    And document A of request "R1" has no content

  @D10 @negative
  Scenario: The eIDAS document can be fetched only while the request is IN_PROGRESS
    Given eidas1 has an onboarding request "R1" in status IN_REVIEW
    When eidas1 fetches the eIDAS attributes for document E of request "R1"
    Then the response status is 409
    And the problem detail contains "Operation not permitted"

  @D10
  Scenario: Fetching the eIDAS document again overwrites it
    Given eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS attributes for request "R1"
    When eidas1 fetches the eIDAS attributes for document E of request "R1"
    Then the response status is 204
    When eidas1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.E}/eidasAttributes"
    Then the response status is 200

  @D6 @negative
  Scenario: An applicant cannot fetch eIDAS attributes into a foreign request
    Given applicant1 has an onboarding request "R1"
    When eidas1 fetches the eIDAS attributes for document E of request "R1"
    Then the response status is 404
    And document E of request "R1" has no content

  @AC_SIMPL-20596_AC1 @AC_SIMPL-20596_AC2 @D24
  Scenario: The applicant and the NOTARY read the attributes of the fetched eIDAS document
    Given eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS attributes for request "R1"
    When eidas1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.E}/eidasAttributes"
    Then the response status is 200
    And the response field "[0].friendlyName" is present
    And the response field "[0].value" is present
    When notary1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.E}/eidasAttributes"
    Then the response status is 200
    And the response field "[0].value" is present

  @AC_SIMPL-20596_AC3 @AC_SIMPL-20596_AC4 @D53
  Scenario: Before the eIDAS document is fetched the attribute list is empty
    # SIMPL-20596/AC3 and AC4 ask for 400; D53 as settled answers 200 with an empty list (as upstream).
    Given eidas1 has an onboarding request "R1"
    When eidas1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.E}/eidasAttributes"
    Then the response status is 200
    And the response field "." has 0 items
    When notary1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.E}/eidasAttributes"
    Then the response status is 200
    And the response field "." has 0 items

  @AC_SIMPL-20596_AC5 @D6 @negative
  Scenario: An applicant reading eIDAS attributes of a foreign request gets 404
    Given eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS attributes for request "R1"
    When applicant1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.E}/eidasAttributes"
    Then the response status is 404

  @AC_SIMPL-20596_AC6 @D53 @negative
  Scenario: Reading eIDAS attributes of a document that is not of type EIDAS is refused
    Given eidas1 has an onboarding request "R1"
    When eidas1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.A}/eidasAttributes"
    Then the response status is 400
    And the problem mentions "eIDAS attributes are available only on documents of type eIDAS"
    When notary1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.A}/eidasAttributes"
    Then the response status is 400

  @AC_SIMPL-20623_AC1 @D24 @D8
  Scenario: An IS_PRESENT rule on an attribute the document carries succeeds
    Given the eIDAS attributes of eidas1 are known
    And the flow template is prepared with rules:
      | name | type  | document | attribute       | condition  | personType     | required |
      | E1   | EIDAS | E        | {EIDAS.PRESENT} | IS_PRESENT | {EIDAS.PERSON} | false    |
    And eidas1 has an onboarding request "R1"
    And eidas1 has uploaded "sample.pdf" to document A of request "R1"
    And eidas1 has fetched the eIDAS attributes for request "R1"
    When eidas1 submits request "R1"
    Then the response status is 200
    And the rule execution of "E1" on request "R1" becomes SUCCESS

  @AC_SIMPL-20623_AC2 @D24
  Scenario: An IS_PRESENT rule on an attribute the document lacks is rejected
    Given the eIDAS attributes of eidas1 are known
    And the flow template is prepared with rules:
      | name | type  | document | attribute      | condition  | personType     | required |
      | E1   | EIDAS | E        | {EIDAS.ABSENT} | IS_PRESENT | {EIDAS.PERSON} | false    |
    And eidas1 has an onboarding request "R1"
    And eidas1 has uploaded "sample.pdf" to document A of request "R1"
    And eidas1 has fetched the eIDAS attributes for request "R1"
    When eidas1 submits request "R1"
    Then the response status is 200
    And the rule execution of "E1" on request "R1" becomes REJECTED

  @AC_SIMPL-20623_AC3 @D24
  Scenario: A CONTAINS rule whose value is part of the attribute value succeeds
    Given the eIDAS attributes of eidas1 are known
    And the flow template is prepared with rules:
      | name | type  | document | attribute       | condition | value        | personType     | required |
      | E1   | EIDAS | E        | {EIDAS.PRESENT} | CONTAINS  | {EIDAS.PART} | {EIDAS.PERSON} | false    |
    And eidas1 has an onboarding request "R1"
    And eidas1 has uploaded "sample.pdf" to document A of request "R1"
    And eidas1 has fetched the eIDAS attributes for request "R1"
    When eidas1 submits request "R1"
    Then the rule execution of "E1" on request "R1" becomes SUCCESS

  @AC_SIMPL-20623_AC4 @D24
  Scenario: A CONTAINS rule whose value is not part of the attribute value is rejected
    Given the eIDAS attributes of eidas1 are known
    And the flow template is prepared with rules:
      | name | type  | document | attribute       | condition | value            | personType     | required |
      | E1   | EIDAS | E        | {EIDAS.PRESENT} | CONTAINS  | {EIDAS.NOT_PART} | {EIDAS.PERSON} | false    |
    And eidas1 has an onboarding request "R1"
    And eidas1 has uploaded "sample.pdf" to document A of request "R1"
    And eidas1 has fetched the eIDAS attributes for request "R1"
    When eidas1 submits request "R1"
    Then the rule execution of "E1" on request "R1" becomes REJECTED

  @D24
  Scenario: CONTAINS is case-sensitive
    Given the eIDAS attributes of eidas1 are known
    And the known eIDAS attribute value has letters
    And the flow template is prepared with rules:
      | name | type  | document | attribute       | condition | value                    | personType     | required |
      | E1   | EIDAS | E        | {EIDAS.PRESENT} | CONTAINS  | {EIDAS.PART_OTHER_CASE}  | {EIDAS.PERSON} | false    |
    And eidas1 has an onboarding request "R1"
    And eidas1 has uploaded "sample.pdf" to document A of request "R1"
    And eidas1 has fetched the eIDAS attributes for request "R1"
    When eidas1 submits request "R1"
    Then the rule execution of "E1" on request "R1" becomes REJECTED

  @D24
  Scenario: An eIDAS rule on a request without a fetched eIDAS document is rejected with a remark
    Given the eIDAS attributes of eidas1 are known
    And the flow template is prepared with rules:
      | name | type  | document | attribute       | condition  | personType     | required |
      | E1   | EIDAS | E        | {EIDAS.PRESENT} | IS_PRESENT | {EIDAS.PERSON} | false    |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then the rule execution of "E1" on request "R1" becomes REJECTED
    And the rule execution of "E1" on request "R1" has a remark

  @AC_SIMPL-20623_AC5 @D24 @wip
  Scenario: An unexpected error during eIDAS evaluation ends the rule in FAULT
    # Not runnable: no test control makes the in-process eIDAS evaluation fail (E6). See COVERAGE.md.
    Given the component fails internally during eIDAS rule evaluation
    Then the rule execution of "E1" on request "R1" becomes FAULT
