@area-documents
Feature: eIDAS documents: fetch, attributes and rule evaluation
  The owner, logged in with eIDAS (eidas1, authProvider EIDAS), fetches the eIDAS document
  from the Tier 1 authentication provider into a document of type EIDAS (D10, D24). Its
  signature is verified with EU DSS; an unverified document gives FAULT (D69). Attributes are
  read by the owner and the NOTARY in every status (D10, D53).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [
         {"name": "eID",      "mandatory": true,  "mime": "application/json", "type": "EIDAS"},
         {"name": "Statutes", "mandatory": false, "mime": "application/pdf",  "type": "UPLOAD"}
       ]}
      """

  # ---- fetch (SIMPL-20249) -------------------------------------------------------------

  @AC_SIMPL-20249_AC1 @D10 @D24 @E6
  Scenario: An applicant logged in with eIDAS fetches the eIDAS document
    Given eidas1 has an onboarding request "R1"
    And I save the id of document "eID" of "R1" as "EID"
    And the stub journal is marked
    When eidas1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response status is 204
    And the Tier 1 authentication provider received an eIDAS document request for eidas1
    And the document "eID" of "R1" has content
    And the request "R1" has status "IN_PROGRESS"

  @AC_SIMPL-20249_AC2 @D10 @D4 @negative
  Scenario: An applicant not logged in with eIDAS cannot fetch the eIDAS document
    Given applicant1 has an onboarding request "R1"
    And I save the id of document "eID" of "R1" as "EID"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response is a problem "authenticationMethodNotAllowed" with status 409
    And the problem detail contains "Only users authenticated via eIDAS can upload this document"
    And the document "eID" of "R1" has no content

  @AC_SIMPL-20249_AC3 @D5 @D4 @negative
  Scenario: Fetching into a document that is not of type EIDAS is refused
    Given eidas1 has an onboarding request "R1"
    And I save the id of document "Statutes" of "R1" as "STAT"
    When eidas1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{STAT}/eidasAttributes"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "This operation is allowed only on a document of type eIDAS"
    And the document "Statutes" of "R1" has no content

  @AC_SIMPL-20249_AC4 @D26 @D5 @OWASP-02 @negative
  Scenario Outline: A user without the APPLICANT role cannot fetch an eIDAS document
    Given eidas1 has an onboarding request "R1"
    And I save the id of document "Statutes" of "R1" as "STAT"
    When <user> sends POST "/v1/onboardingRequests/{R1.id}/documents/{STAT}/eidasAttributes"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user     |
      | notary1  |
      | manager1 |
      | other1   |

  @AC_SIMPL-20249_AC5 @D26 @OWASP-08 @negative
  Scenario: A call without a token cannot fetch an eIDAS document
    Given eidas1 has an onboarding request "R1"
    And I save the id of document "Statutes" of "R1" as "STAT"
    When an anonymous caller sends POST "/v1/onboardingRequests/{R1.id}/documents/{STAT}/eidasAttributes"
    Then the response is a problem "authenticationRequired" with status 401

  @D6 @D5 @negative
  Scenario: Fetching on another applicant's request or an unknown document answers 404
    Given eidas1 has an onboarding request "R1"
    And I save the id of document "eID" of "R1" as "EID"
    And the value "NODOC" is a random UUID
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response is a problem "resourceNotFound" with status 404
    When eidas1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{NODOC}/eidasAttributes"
    Then the response is a problem "resourceNotFound" with status 404
    And the document "eID" of "R1" has no content

  @D10 @negative
  Scenario: The eIDAS document cannot be fetched outside IN_PROGRESS
    Given eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS document "eID" of "R1"
    And eidas1 has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And I save the id of document "eID" of "R1" as "EID"
    When eidas1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"

  @D18 @D23 @OWA-API10 @negative
  Scenario: An eIDAS document that is not valid JSON is not stored and the fetch answers 503
    Given eidas1 has an onboarding request "R1"
    And I save the id of document "eID" of "R1" as "EID"
    And the Tier 1 authentication provider answers an invalid document for eidas1
    When eidas1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response is a problem "dependencyUnavailable" with status 503
    And the document "eID" of "R1" has no content

  @D23 @ARCH-35 @negative
  Scenario: The Tier 1 authentication provider failing answers 503 and nothing is stored
    Given eidas1 has an onboarding request "R1"
    And I save the id of document "eID" of "R1" as "EID"
    And the Tier 1 authentication provider answers status 500 for eidas1
    When eidas1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response is a problem "dependencyUnavailable" with status 503
    And the document "eID" of "R1" has no content

  @D10 @D8
  Scenario: Fetching the eIDAS document again replaces it and resets its rule executions
    Given eidas1 learns the eIDAS attributes of its document "eID" through a probe request
    And the template "T" has a rule "E"
      """
      {"type": "EIDAS", "name": "eidas present {RID}", "document": "eID", "attribute": "{EA.friendlyName}",
       "personType": "{EA.personType}", "condition": "IS_PRESENT", "required": true, "forApproval": false}
      """
    And eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS document "eID" of "R1"
    And eidas1 has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And the rule execution "eidas present {RID}" of "R1" has status "SUCCESS"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    And the response status is 200
    And I save the id of document "eID" of "R1" as "EID"
    When eidas1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response status is 204
    And the document "eID" of "R1" has content
    And the rule executions of document "eID" of "R1" are all "NOT_EXECUTED"

  # ---- attributes (SIMPL-20596) --------------------------------------------------------

  @AC_SIMPL-20596_AC1 @AC_SIMPL-20596_AC2 @D10
  Scenario: The owner and the NOTARY read the attributes of the fetched eIDAS document
    Given eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS document "eID" of "R1"
    And I save the id of document "eID" of "R1" as "EID"
    When eidas1 sends GET "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response status is 200
    And the response field "." has at least 1 items
    And every item of the response list "." has the field "friendlyName"
    And every item of the response list "." has the field "value"
    When notary1 sends GET "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response status is 200
    And the response field "." has at least 1 items
    And every item of the response list "." has the field "value"

  @AC_SIMPL-20596_AC2 @D10
  Scenario: The NOTARY reads the eIDAS attributes of a request in review
    Given eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS document "eID" of "R1"
    And eidas1 has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And I save the id of document "eID" of "R1" as "EID"
    When notary1 sends GET "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response status is 200
    And every item of the response list "." has the field "value"

  @AC_SIMPL-20596_AC3 @AC_SIMPL-20596_AC4 @D53 @negative
  Scenario Outline: Attributes are not available before the eIDAS document is fetched
    Given eidas1 has an onboarding request "R1"
    And I save the id of document "eID" of "R1" as "EID"
    When <user> sends GET "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "eIDAS attributes are available only after the upload of an eIDAS document"

    Examples:
      | user    |
      | eidas1  |
      | notary1 |

  @AC_SIMPL-20596_AC5 @D6 @negative
  Scenario: Reading attributes of a document that is not in the applicant's request answers 404
    Given eidas1 has an onboarding request "R1"
    And applicant1 has an onboarding request "R2"
    And I save the id of document "eID" of "R2" as "OTHER"
    And the value "NODOC" is a random UUID
    When eidas1 sends GET "/v1/onboardingRequests/{R1.id}/documents/{NODOC}/eidasAttributes"
    Then the response is a problem "resourceNotFound" with status 404
    When eidas1 sends GET "/v1/onboardingRequests/{R2.id}/documents/{OTHER}/eidasAttributes"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-20596_AC6 @D53 @negative
  Scenario Outline: Attributes of a document that is not of type EIDAS are refused
    Given eidas1 has an onboarding request "R1"
    And I save the id of document "Statutes" of "R1" as "STAT"
    When <user> sends GET "/v1/onboardingRequests/{R1.id}/documents/{STAT}/eidasAttributes"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "eIDAS attributes are available only on documents of type eIDAS"

    Examples:
      | user    |
      | eidas1  |
      | notary1 |

  @AC_SIMPL-20596_AC7 @D26 @OWASP-02 @negative
  Scenario Outline: A role other than APPLICANT or NOTARY cannot read eIDAS attributes
    Given eidas1 has an onboarding request "R1"
    And I save the id of document "eID" of "R1" as "EID"
    When <user> sends GET "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user     |
      | manager1 |
      | other1   |

  @AC_SIMPL-20596_AC8 @D26 @OWASP-08 @negative
  Scenario: A call without a token cannot read eIDAS attributes
    Given eidas1 has an onboarding request "R1"
    And I save the id of document "eID" of "R1" as "EID"
    When an anonymous caller sends GET "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response is a problem "authenticationRequired" with status 401

  # ---- rule evaluation (SIMPL-20623) ---------------------------------------------------

  @AC_SIMPL-20623_AC1 @D24 @D8
  Scenario: IS_PRESENT on an attribute in the document succeeds
    Given eidas1 learns the eIDAS attributes of its document "eID" through a probe request
    And the template "T" has a rule "E"
      """
      {"type": "EIDAS", "name": "eidas present {RID}", "document": "eID", "attribute": "{EA.friendlyName}",
       "personType": "{EA.personType}", "condition": "IS_PRESENT", "required": true, "forApproval": false}
      """
    And eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS document "eID" of "R1"
    When eidas1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_REVIEW"
    And the rule execution "eidas present {RID}" of "R1" has status "SUCCESS"

  @AC_SIMPL-20623_AC2 @D24 @D8
  Scenario: IS_PRESENT on an attribute missing from the document is rejected
    Given eidas1 learns the eIDAS attributes of its document "eID" through a probe request
    And the probed eIDAS document provides "EA_ABSENT", else the scenario is skipped
    And the template "T" has a rule "E"
      """
      {"type": "EIDAS", "name": "eidas absent {RID}", "document": "eID", "attribute": "{EA_ABSENT.friendlyName}",
       "personType": "{EA_ABSENT.personType}", "condition": "IS_PRESENT", "required": true, "forApproval": false}
      """
    And eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS document "eID" of "R1"
    When eidas1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_PROGRESS"
    And the rule execution "eidas absent {RID}" of "R1" has status "REJECTED"

  @AC_SIMPL-20623_AC3 @D24 @D8
  Scenario: CONTAINS with a value the attribute contains succeeds
    Given eidas1 learns the eIDAS attributes of its document "eID" through a probe request
    And the template "T" has a rule "E"
      """
      {"type": "EIDAS", "name": "eidas contains {RID}", "document": "eID", "attribute": "{EA.friendlyName}",
       "personType": "{EA.personType}", "condition": "CONTAINS", "value": "{EAVAL}", "required": true, "forApproval": false}
      """
    And eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS document "eID" of "R1"
    When eidas1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_REVIEW"
    And the rule execution "eidas contains {RID}" of "R1" has status "SUCCESS"

  @AC_SIMPL-20623_AC4 @D24 @D8
  Scenario: CONTAINS with a value the attribute does not contain is rejected
    Given eidas1 learns the eIDAS attributes of its document "eID" through a probe request
    And the template "T" has a rule "E"
      """
      {"type": "EIDAS", "name": "eidas not contains {RID}", "document": "eID", "attribute": "{EA.friendlyName}",
       "personType": "{EA.personType}", "condition": "CONTAINS", "value": "{EAVAL_MISSING}", "required": true, "forApproval": false}
      """
    And eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS document "eID" of "R1"
    When eidas1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_PROGRESS"
    And the rule execution "eidas not contains {RID}" of "R1" has status "REJECTED"

  @AC_SIMPL-20623_AC4 @D24 @D8
  Scenario: CONTAINS is case-sensitive
    Given eidas1 learns the eIDAS attributes of its document "eID" through a probe request
    And the probed eIDAS document provides "EA_ALPHA,EA_ALPHAVAL_SWAPPED", else the scenario is skipped
    And the template "T" has a rule "E"
      """
      {"type": "EIDAS", "name": "eidas case {RID}", "document": "eID", "attribute": "{EA_ALPHA.friendlyName}",
       "personType": "{EA_ALPHA.personType}", "condition": "CONTAINS", "value": "{EA_ALPHAVAL_SWAPPED}", "required": true, "forApproval": false}
      """
    And eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS document "eID" of "R1"
    When eidas1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_PROGRESS"
    And the rule execution "eidas case {RID}" of "R1" has status "REJECTED"

  # The step tampers the valid document the stub serves (one attribute value changed). It is
  # replaced once the stub path of the build's own tampered document is fixed (review SR-19, Q6).
  @AC_SIMPL-20623_AC5 @D69 @D8 @D17
  Scenario: A tampered eIDAS document is stored, its rules give FAULT and it never leads to automatic approval
    Given eidas1 learns the eIDAS attributes of its document "eID" through a probe request
    And the template "T" has a rule "E"
      """
      {"type": "EIDAS", "name": "eidas tampered {RID}", "document": "eID", "attribute": "{EA.friendlyName}",
       "personType": "{EA.personType}", "condition": "IS_PRESENT", "required": true, "forApproval": true}
      """
    And the Tier 1 authentication provider serves a tampered document for eidas1
    And eidas1 has an onboarding request "R1"
    And I save the id of document "eID" of "R1" as "EID"
    When eidas1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    Then the response status is 204
    And the document "eID" of "R1" has content
    When eidas1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_REVIEW"
    And the rule execution "eidas tampered {RID}" of "R1" has status "FAULT"
    And the request "R1" stays in status "IN_REVIEW" for 5 seconds

  @D69 @D8 @D17
  Scenario: A verified eIDAS document with a passing auto-approval rule approves the request
    Given eidas1 learns the eIDAS attributes of its document "eID" through a probe request
    And the template "T" has a rule "E"
      """
      {"type": "EIDAS", "name": "eidas verified {RID}", "document": "eID", "attribute": "{EA.friendlyName}",
       "personType": "{EA.personType}", "condition": "IS_PRESENT", "required": true, "forApproval": true}
      """
    And eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS document "eID" of "R1"
    When eidas1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "APPROVED"
    And the rule execution "eidas verified {RID}" of "R1" has status "SUCCESS"

  @D24 @D8
  Scenario: An eIDAS rule on a request without a fetched eIDAS document is rejected with a remark
    Given a fresh onboarding procedure template "T2" for "CONSUMER" with
      """
      {"documents": [
         {"name": "eID", "mandatory": false, "mime": "application/json", "type": "EIDAS"}
       ]}
      """
    And I save the first eIDAS attribute of the catalogue as "ANY"
    And the template "T2" has a rule "E"
      """
      {"type": "EIDAS", "name": "eidas missing doc {RID}", "document": "eID", "attribute": "{ANY.friendlyName}",
       "personType": "{ANY.personType}", "condition": "IS_PRESENT", "required": true, "forApproval": false}
      """
    And eidas1 has an onboarding request "R1"
    When eidas1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_PROGRESS"
    And the rule execution "eidas missing doc {RID}" of "R1" has status "REJECTED"
    And the eIDAS rule execution "eidas missing doc {RID}" of "R1" has at least one remark

  # ---- eIDAS attribute catalogue (SIMPL-20637) -----------------------------------------

  @AC_SIMPL-20637_AC1 @D24
  Scenario: The template manager lists the eIDAS attributes
    When manager1 sends GET "/v1/eidasAttributes"
    Then the response status is 200
    And the response field "." has at least 1 items
    And every item of the response list "." has the field "uri"
    And every item of the response list "." has the field "friendlyName"
    And every item of the response list "." has the field "humanReadableName"
    And every item of the response list "." has the field "personType"
    And every item of the response list "." has the field "category"

  @AC_SIMPL-20637_AC2 @D6 @D26 @OWASP-02 @negative
  Scenario Outline: A user without the T2IAA_M role cannot list the eIDAS attributes
    When <user> sends GET "/v1/eidasAttributes"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       |
      | applicant1 |
      | notary1    |
      | other1     |

  @AC_SIMPL-20637_AC3 @D26 @OWASP-08 @negative
  Scenario: A call without a token cannot list the eIDAS attributes
    When an anonymous caller sends GET "/v1/eidasAttributes"
    Then the response is a problem "authenticationRequired" with status 401

  @AC_SIMPL-20637_AC4 @D68 @D24 @eidas-off @negative
  Scenario: With the eIDAS feature disabled the attribute list answers 403
    When manager1 sends GET "/v1/eidasAttributes"
    Then the response is a problem "featureDisabled" with status 403
    And the problem detail contains "eIDAS Login feature disabled"

  @AC_SIMPL-20637_AC5 @D68 @wip
  Scenario: The deployment documentation names the eIDAS switch and its default
    # Not testable through the API: it is a statement about the deployment documentation.
    Given the deployment documentation of the onboarding backend
    Then it names the property that enables the eIDAS login feature and says it is disabled by default
