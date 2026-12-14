Feature: eIDAS documents on a request: fetch, read, and the evaluation of eIDAS rules
  The applicant who logged in with eIDAS (eidas1, token claim idp=eidas) fetches the eIDAS document into
  the request's document of type EIDAS (SIMPL-20249). Only in IN_PROGRESS (D10). Reading is allowed in every
  status; before any fetch it answers an empty 200, and on a document that is not EIDAS it answers 400
  (D53 as settled). eIDAS rules: IS_PRESENT and CONTAINS (case-sensitive, first value of a multi-valued
  attribute); a rule whose request has no fetched document ends REJECTED (D24 as settled).
  The eIDAS stub of the build gives eidas1 its attributes; a probe learns them so rules can pass or fail on
  purpose.

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eID", "description": "eIDAS identity document", "mandatory": false,
                                 "mimeType": "application/json", "type": "EIDAS"}]}
      """

  # ------------------------------------------------------------------ fetch (SIMPL-20249)

  @AC_SIMPL-20249_AC1 @D10 @D18
  Scenario: The applicant logged in with eIDAS fetches the eIDAS document into the request
    Given "eidas1" has an onboarding request "R1"
    When "eidas1" sends POST "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response status is 204
    And the document "eID" of "R1" has content
    When "eidas1" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response status is 200
    And the response list "" is not empty

  @AC_SIMPL-20249_AC2 @D10 @D4 @negative
  Scenario: An applicant who did not log in with eIDAS cannot fetch the eIDAS document
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response is a problem "authenticationMethodNotAllowed" with status 409
    And the problem title is "Only users authenticated via eIDAS can upload this document"
    And the document "eID" of "R1" has no content

  @AC_SIMPL-20249_AC3 @D5 @D4 @negative
  Scenario: Fetching into a document that is not of type EIDAS answers 400
    Given "eidas1" has an onboarding request "R1"
    When "eidas1" sends POST "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}/eidasAttributes"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem title is "This operation is allowed only on a document of type eIDAS"
    And the document "Statutes" of "R1" has no content

  @AC_SIMPL-20249_AC4 @D26 @E2 @OWASP-02 @negative
  Scenario Outline: <user> without the APPLICANT role cannot fetch eIDAS documents
    Given "eidas1" has an onboarding request "R1"
    When "<user>" sends POST "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}/eidasAttributes"
    Then the gateway refuses the call with status 403

    Examples:
      | user     |
      | notary1  |
      | manager1 |
      | other1   |

  @AC_SIMPL-20249_AC5 @D26 @E2 @negative
  Scenario: A call without a token cannot fetch eIDAS documents
    Given "eidas1" has an onboarding request "R1"
    When a caller without a token sends POST "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}/eidasAttributes" on the applicant prefix
    Then the gateway refuses the call with status 401

  @D10 @negative
  Scenario: Fetching the eIDAS document outside IN_PROGRESS answers 409
    Given "eidas1" has an onboarding request "R1" in status "IN_REVIEW"
    When "eidas1" sends POST "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the document "eID" of "R1" has no content

  @D6 @negative
  Scenario: An applicant cannot fetch into a request of another applicant
    Given "applicant1" has an onboarding request "R1"
    When "eidas1" sends POST "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response is a problem "resourceNotFound" with status 404
    And the document "eID" of "R1" has no content

  # ------------------------------------------------------------------ read (SIMPL-20596)

  @AC_SIMPL-20596_AC1 @AC_SIMPL-20596_AC2 @D10
  Scenario Outline: <user> reads the eIDAS attributes after the fetch: names and values
    Given "eidas1" has an onboarding request "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID" of "R1"
    When "<user>" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response status is 200
    And the response list "" is not empty
    And every item of the response list "" has the field "friendlyName"
    And every item of the response list "" has the field "value"

    Examples:
      | user    |
      | eidas1  |
      | notary1 |

  @AC_SIMPL-20596_AC3 @AC_SIMPL-20596_AC4 @D53
  Scenario Outline: <user> reads the eIDAS attributes before any fetch: an empty list (D53)
    Given "eidas1" has an onboarding request "R1"
    When "<user>" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response status is 200
    And the response list "" is empty

    Examples:
      | user    |
      | eidas1  |
      | notary1 |

  @AC_SIMPL-20596_AC5 @D6 @negative
  Scenario: An applicant reading the eIDAS document of another applicant's request gets 404
    Given "eidas1" has an onboarding request "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID" of "R1"
    When "applicant2" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-20596_AC6 @D53 @negative
  Scenario Outline: <user> reading eIDAS attributes of a document that is not EIDAS gets 400
    Given "eidas1" has an onboarding request "R1"
    When "<user>" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}/eidasAttributes"
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "eIDAS attributes are available only on documents of type eIDAS"

    Examples:
      | user    |
      | eidas1  |
      | notary1 |

  @AC_SIMPL-20596_AC7 @D26 @E2 @negative
  Scenario Outline: <user> without APPLICANT or NOTARY cannot read eIDAS attributes
    Given "eidas1" has an onboarding request "R1"
    When "<user>" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the gateway refuses the call with status 403

    Examples:
      | user     |
      | manager1 |
      | other1   |

  @AC_SIMPL-20596_AC8 @D26 @E2 @negative
  Scenario: A call without a token cannot read eIDAS attributes
    Given "eidas1" has an onboarding request "R1"
    When a caller without a token sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the gateway refuses the call with status 401

  @D10
  Scenario: Reading the eIDAS attributes is allowed after the request left IN_PROGRESS
    Given "eidas1" has an onboarding request "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID" of "R1"
    And "eidas1" has uploaded all mandatory documents of "R1"
    And "eidas1" has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response status is 200
    And the response list "" is not empty

  # ------------------------------------------------------------------ eIDAS rules (SIMPL-20623, D24)

  @AC_SIMPL-20623_AC1 @D24 @D8
  Scenario: IS_PRESENT on an attribute the eIDAS document has: the rule is SUCCESS
    Given the eIDAS attributes that the eIDAS stub gives "eidas1" are saved as "EID"
    And the template has a rule "E"
      """
      {"type": "eidas", "document": "eID", "eidasAttribute": "{EID.presentName}", "condition": "IS_PRESENT",
       "required": false}
      """
    And "eidas1" has an onboarding request "R1"
    And "eidas1" has uploaded all mandatory documents of "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID" of "R1"
    When "eidas1" submits "R1"
    Then the response status is 200
    And the rule "E" of "R1" reaches the execution status "SUCCESS"
    And the request "R1" reaches status "IN_REVIEW"

  @AC_SIMPL-20623_AC2 @D24 @D8
  Scenario: IS_PRESENT on an attribute the eIDAS document lacks: the rule is REJECTED
    Given the eIDAS attributes that the eIDAS stub gives "eidas1" are saved as "EID"
    And the template has a rule "E"
      """
      {"type": "eidas", "document": "eID", "eidasAttribute": "{EID.absentName}", "condition": "IS_PRESENT",
       "required": false}
      """
    And "eidas1" has an onboarding request "R1"
    And "eidas1" has uploaded all mandatory documents of "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID" of "R1"
    When "eidas1" submits "R1"
    Then the response status is 200
    And the rule "E" of "R1" reaches the execution status "REJECTED"
    And the request "R1" reaches status "IN_REVIEW"

  @AC_SIMPL-20623_AC3 @D24 @D8
  Scenario: CONTAINS with a part of the attribute's value: the rule is SUCCESS
    Given the eIDAS attributes that the eIDAS stub gives "eidas1" are saved as "EID"
    And the template has a rule "E"
      """
      {"type": "eidas", "document": "eID", "eidasAttribute": "{EID.presentName}", "condition": "CONTAINS",
       "value": "{EID.presentPart}", "required": false}
      """
    And "eidas1" has an onboarding request "R1"
    And "eidas1" has uploaded all mandatory documents of "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID" of "R1"
    When "eidas1" submits "R1"
    Then the response status is 200
    And the rule "E" of "R1" reaches the execution status "SUCCESS"

  @AC_SIMPL-20623_AC4 @D24 @D8
  Scenario: CONTAINS with a value the attribute does not contain: the rule is REJECTED, and a required one returns the request
    Given the eIDAS attributes that the eIDAS stub gives "eidas1" are saved as "EID"
    And the template has a rule "E"
      """
      {"type": "eidas", "document": "eID", "eidasAttribute": "{EID.presentName}", "condition": "CONTAINS",
       "value": "QX{RID}QX", "required": true}
      """
    And "eidas1" has an onboarding request "R1"
    And "eidas1" has uploaded all mandatory documents of "R1"
    And "eidas1" has fetched the eIDAS attributes into the document "eID" of "R1"
    When "eidas1" submits "R1"
    Then the response status is 200
    And the rule "E" of "R1" reaches the execution status "REJECTED"
    And the request "R1" reaches status "IN_PROGRESS"

  @D24 @D8
  Scenario: An eIDAS rule on a request without a fetched eIDAS document ends REJECTED with a remark
    Given the eIDAS attributes that the eIDAS stub gives "eidas1" are saved as "EID"
    And the template has a rule "E"
      """
      {"type": "eidas", "document": "eID", "eidasAttribute": "{EID.presentName}", "condition": "IS_PRESENT",
       "required": false}
      """
    And "eidas1" has an onboarding request "R1"
    And "eidas1" has uploaded all mandatory documents of "R1"
    When "eidas1" submits "R1"
    Then the response status is 200
    And the rule "E" of "R1" reaches the execution status "REJECTED"
    And the rule execution "E" of "R1" has a remark
