Feature: eIDAS documents, attributes and rules
  An applicant logged in with eIDAS fetches the eIDAS document from the Tier 1 stub;
  its attributes are read and eIDAS rules evaluate them (SIMPL-20249, SIMPL-20519,
  SIMPL-20596, SIMPL-20623, SIMPL-20637, D10, D24, D53, D68). The template of
  INFRASTRUCTURE_PROVIDER carries the document template "eIDAS Document" of type EIDAS.

  Background:
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration

  # ------------------------------------------------------------------ fetch

  @AC_SIMPL-20249_AC1 @D10 @D24
  Scenario: An applicant logged in with eIDAS fetches the eIDAS document into its request
    Given "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    When "eidas1" sends POST "/v1/onboardingRequests/{REQ}/documents/{DOC:eIDAS Document}/eidasAttributes"
    Then the response status is 204
    And the document "eIDAS Document" has content

  @AC_SIMPL-20249_AC2 @D10 @negative
  Scenario: An applicant not logged in with eIDAS cannot fetch the eIDAS document (D10)
    Given "applicant1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/documents/{DOC:eIDAS Document}/eidasAttributes"
    Then the response is a problem "authenticationMethodNotAllowed" with status 409
    And the problem detail contains "Only users authenticated via eIDAS can upload this document"
    And the document "eIDAS Document" has no content

  @AC_SIMPL-20249_AC3 @D5 @negative
  Scenario: Fetching eIDAS attributes into a document that is not of type EIDAS answers 400 (D5 step 9)
    Given "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    When "eidas1" sends POST "/v1/onboardingRequests/{REQ}/documents/{DOC:Document A}/eidasAttributes"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "This operation is allowed only on a document of type eIDAS"

  @AC_SIMPL-20249_AC4 @D26 @OWASP-02 @negative
  Scenario Outline: Fetching without the APPLICANT role answers 403
    Given "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    When "<user>" sends POST "/v1/onboardingRequests/{REQ}/documents/{DOC:eIDAS Document}/eidasAttributes"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user     |
      | notary1  |
      | manager1 |

  @AC_SIMPL-20249_AC5 @D5 @negative
  Scenario: Fetching without a token answers 401
    When an anonymous client sends POST "/v1/onboardingRequests/{UUID}/documents/{UUID}/eidasAttributes"
    Then the response is a problem "authenticationRequired" with status 401

  @D10 @D7 @negative
  Scenario: Fetching is allowed only while the request is IN_PROGRESS (D10)
    Given "eidas1" has an onboarding request for "INFRASTRUCTURE_PROVIDER" in status "IN_REVIEW"
    When "eidas1" sends POST "/v1/onboardingRequests/{REQ}/documents/{DOC:eIDAS Document}/eidasAttributes"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"

  @D10 @D24
  Scenario: Fetching a second time overwrites the eIDAS document and resets its rule executions (D10)
    Given the template for "INFRASTRUCTURE_PROVIDER" has an active eIDAS rule "lacks" requiring an attribute that the eIDAS document lacks
    And "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    And "eidas1" has uploaded all mandatory documents
    And "eidas1" has submitted the onboarding request
    And the onboarding request status becomes "IN_PROGRESS"
    And the rule execution of "lacks" on the document "eIDAS Document" is "REJECTED"
    When "eidas1" sends POST "/v1/onboardingRequests/{REQ}/documents/{DOC:eIDAS Document}/eidasAttributes"
    Then the response status is 204
    And the document "eIDAS Document" has content
    And the rule execution of "lacks" on the document "eIDAS Document" is "NOT_EXECUTED"

  @D23 @OWA-API10 @negative
  Scenario: When the Tier 1 authentication provider is down, fetching answers 503 (D23)
    Given "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    And the Tier 1 authentication provider stub answers "GET /t1auth/eidas/.*" with status 503
    When "eidas1" sends POST "/v1/onboardingRequests/{REQ}/documents/{DOC:eIDAS Document}/eidasAttributes"
    Then the response is a problem "dependencyUnavailable" with status 503
    And the document "eIDAS Document" has no content

  # ------------------------------------------------------------------ read attributes

  @AC_SIMPL-20596_AC1 @D24
  Scenario: The applicant reads the eIDAS attributes after the fetch
    Given "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    When "eidas1" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:eIDAS Document}/eidasAttributes"
    Then the response status is 200
    And the response body is a list
    And every item of the response list "$" has the fields "id,value"

  @AC_SIMPL-20596_AC2 @D24
  Scenario: The NOTARY reads the eIDAS attributes of an applicant
    Given "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:eIDAS Document}/eidasAttributes"
    Then the response status is 200
    And every item of the response list "$" has the fields "id,value"

  @AC_SIMPL-20596_AC3 @AC_SIMPL-20596_AC4 @D53 @negative
  Scenario Outline: Reading eIDAS attributes before any fetch answers 400 preconditionNotMet (D53)
    Given "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    When "<user>" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:eIDAS Document}/eidasAttributes"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "eIDAS attributes are available only after the upload of an eIDAS document"

    Examples:
      | user    |
      | eidas1  |
      | notary1 |

  @AC_SIMPL-20596_AC5 @D6 @OWASP-02 @negative
  Scenario: An applicant reading eIDAS attributes of another applicant's request gets 404 (D6 replaces 403)
    Given "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:eIDAS Document}/eidasAttributes"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-20596_AC6 @D53 @negative
  Scenario Outline: Reading eIDAS attributes of a document that is not of type EIDAS answers 400 (D53)
    Given "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    When "<user>" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:Document A}/eidasAttributes"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "eIDAS attributes are available only on documents of type eIDAS"

    Examples:
      | user    |
      | eidas1  |
      | notary1 |

  @AC_SIMPL-20596_AC7 @D26 @OWASP-02 @negative
  Scenario: A role other than APPLICANT or NOTARY cannot read eIDAS attributes
    Given "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    When "manager1" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:eIDAS Document}/eidasAttributes"
    Then the response is a problem "accessDenied" with status 403

  @AC_SIMPL-20596_AC8 @D5 @negative
  Scenario: Reading eIDAS attributes without a token answers 401
    When an anonymous client sends GET "/v1/onboardingRequests/{UUID}/documents/{UUID}/eidasAttributes"
    Then the response is a problem "authenticationRequired" with status 401

  # ------------------------------------------------------------------ attribute catalogue

  @AC_SIMPL-20637_AC1 @D24
  Scenario: The T2IAA_M reads the catalogue of eIDAS attributes
    When "manager1" sends GET "/v1/eidasAttributes"
    Then the response status is 200
    And the response body is a list
    And every item of the response list "$" has the fields "id,uri,friendlyName,personType"

  @AC_SIMPL-20637_AC2 @D26 @OWASP-02 @negative
  Scenario Outline: Without T2IAA_M the eIDAS catalogue answers 403
    When "<user>" sends GET "/v1/eidasAttributes"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @AC_SIMPL-20637_AC3 @D5 @negative
  Scenario: The eIDAS catalogue without a token answers 401
    When an anonymous client sends GET "/v1/eidasAttributes"
    Then the response is a problem "authenticationRequired" with status 401

  @AC_SIMPL-20637_AC4 @D24 @D68 @eidas_off @negative
  Scenario: With the eIDAS feature off the catalogue answers 403 'eIDAS Login feature disabled'
    Given the calls go to the eIDAS-off backend
    When "manager1" sends GET "/v1/eidasAttributes"
    Then the response is a problem "featureDisabled" with status 403
    And the problem detail contains "eIDAS Login feature disabled"

  # ------------------------------------------------------------------ eIDAS document templates

  @AC_SIMPL-20519_AC1 @D21 @D24
  Scenario: The T2IAA_M creates a template with one eIDAS document template
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Eid {RID}", "description": "x", "mandatory": false, "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 201
    And the response field "documentTemplates[0].type" is "EIDAS"

  @AC_SIMPL-20519_AC2 @D21 @negative
  Scenario: Two eIDAS document templates in one template answer 409 (D21)
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Eid1 {RID}", "description": "x", "mandatory": false, "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"},
                             {"name": "Eid2 {RID}", "description": "x", "mandatory": false, "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "duplicateResource" with status 409
    And the problem detail contains "There can be only one document template of type eIDAS for each onboarding template"

  @AC_SIMPL-20519_AC3 @D21 @negative
  Scenario: Adding a second eIDAS document template on update answers 409 (D21)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents:
      | name        | mandatory | mime             | type  |
      | Eid {RID}   | false     | application/json | EIDAS |
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Eid {RID}}", "name": "Eid {RID}", "description": "x", "mandatory": false,
                              "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"},
                             {"name": "Eid2 {RID}", "description": "x", "mandatory": false, "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "duplicateResource" with status 409

  @AC_SIMPL-20519_AC4 @D24 @D68 @eidas_off @negative
  Scenario: With the eIDAS feature off an eIDAS document template on create answers 403 (D24)
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the calls go to the eIDAS-off backend
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Eid {RID}", "description": "x", "mandatory": false, "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "featureDisabled" with status 403
    And the problem detail contains "eIDAS Login feature disabled"

  @AC_SIMPL-20519_AC5 @D24 @D68 @eidas_off @negative
  Scenario: With the eIDAS feature off adding an eIDAS document template on update answers 403 (D24, D68)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the calls go to the eIDAS-off backend
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"},
                             {"name": "Eid {RID}", "description": "x", "mandatory": false, "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "featureDisabled" with status 403

  # ------------------------------------------------------------------ eIDAS rule evaluation

  @AC_SIMPL-20623_AC1 @D24 @D8
  Scenario: An IS_PRESENT eIDAS rule on an attribute the document has gives SUCCESS
    Given the template for "INFRASTRUCTURE_PROVIDER" has an active eIDAS rule "has" requiring an attribute that the eIDAS document has
    And "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    And "eidas1" has uploaded all mandatory documents
    When "eidas1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "has" on the document "eIDAS Document" is "SUCCESS"

  @AC_SIMPL-20623_AC2 @D24 @D8
  Scenario: An IS_PRESENT eIDAS rule on an attribute the document lacks gives REJECTED
    Given the template for "INFRASTRUCTURE_PROVIDER" has an active eIDAS rule "lacks" requiring an attribute that the eIDAS document lacks
    And "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    And "eidas1" has uploaded all mandatory documents
    When "eidas1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_PROGRESS"
    And the rule execution of "lacks" on the document "eIDAS Document" is "REJECTED"

  @AC_SIMPL-20623_AC3 @D24 @D8
  Scenario: A CONTAINS eIDAS rule whose value is part of the attribute gives SUCCESS (D24)
    Given the template for "INFRASTRUCTURE_PROVIDER" has an active eIDAS rule "contains" requiring that an attribute contains a part of its value
    And "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    And "eidas1" has uploaded all mandatory documents
    When "eidas1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "contains" on the document "eIDAS Document" is "SUCCESS"

  @AC_SIMPL-20623_AC4 @D24 @D8
  Scenario: A CONTAINS eIDAS rule whose value is not in the attribute gives REJECTED (D24)
    Given the template for "INFRASTRUCTURE_PROVIDER" has an active eIDAS rule "missing" requiring that an attribute contains a text it does not hold
    And "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    And "eidas1" has uploaded all mandatory documents
    When "eidas1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_PROGRESS"
    And the rule execution of "missing" on the document "eIDAS Document" is "REJECTED"

  @D24 @D8
  Scenario: An eIDAS rule on a request without a fetched eIDAS document ends REJECTED with a remark (D24)
    Given the template for "INFRASTRUCTURE_PROVIDER" has an active eIDAS rule "nodoc" requiring an attribute that the eIDAS document has
    And "applicant1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_PROGRESS"
    And the rule execution of "nodoc" on the document "eIDAS Document" is "REJECTED"
    And the rule execution of "nodoc" on the document "eIDAS Document" has a remark

  @AC_SIMPL-20623_AC5 @D69 @D8 @D17 @wip
  Scenario: An eIDAS document that fails the signature check gives FAULT and never auto-approval (D69)
    # Needs the tampered signed test document of D69 from the Tier 1 stub. build.yaml
    # says the stub serves it but names no way to select it, and the suite holds no
    # copy, so the mapping that serves it cannot be written here: @wip until the
    # stack documents the selector (for example a second eIDAS user or a header).
    # The rest of the setup is complete: an auto-approval eIDAS rule, the standard
    # template with one identity attribute, every mandatory document uploaded.
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And the template for "INFRASTRUCTURE_PROVIDER" has an active eIDAS rule "signed" with auto approval requiring an attribute that the eIDAS document has
    And "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document"
    And "eidas1" has uploaded all mandatory documents
    When "eidas1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response status is 200
    And the onboarding request status becomes "IN_REVIEW"
    And the rule execution of "signed" on the document "eIDAS Document" is "FAULT"
    And the onboarding request status stays "IN_REVIEW" for 5 seconds
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "participantId" is absent
    And the Identity Provider received no participant creation for the onboarding request
