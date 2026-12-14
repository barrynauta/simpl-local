Feature: Authentication, roles, the order of checks and the error format
  Cross-cutting rules of every operation: the Tier 1 gateway checks the token and the role per method
  and path (E2, D26 as amended: routes-authority 3.0.5 decides), the backend answers in
  application/problem+json (D4 as settled) and checks in the order of D5.

  # ------------------------------------------------------------------ no token, bad tokens (D26, E2)

  @D26 @E2 @D5 @ARCH-32 @OWASP-02 @OWASP-08 @negative
  Scenario Outline: A call without a token to <method> <path> answers 401
    When a caller without a token sends <method> "<path>"
    Then the gateway refuses the call with status 401

    Examples:
      | method | path                                                                                  |
      | POST   | /tier1/v2/onboardingRequests                                                          |
      | GET    | /tier1/v2/user                                                                        |
      | GET    | /v1/onboardingRequests                                                                |
      | GET    | /v1/onboardingRequests/{UUID}                                                         |
      | PATCH  | /v1/onboardingRequests/{UUID}                                                         |
      | POST   | /v1/onboardingRequests/{UUID}/submit                                                  |
      | POST   | /v1/onboardingRequests/{UUID}/approve                                                 |
      | POST   | /v1/onboardingRequests/{UUID}/reject                                                  |
      | POST   | /v1/onboardingRequests/{UUID}/requestRevision                                         |
      | POST   | /v1/onboardingRequests/{UUID}/evaluateFaultRules                                      |
      | POST   | /v1/onboardingRequests/{UUID}/comments                                                |
      | POST   | /v1/onboardingRequests/{UUID}/documents                                               |
      | PATCH  | /v1/onboardingRequests/{UUID}/documents                                               |
      | GET    | /v1/onboardingRequests/{UUID}/documents/{UUID}                                        |
      | DELETE | /v1/onboardingRequests/{UUID}/documents/{UUID}                                        |
      | GET    | /v1/onboardingRequests/{UUID}/documents/{UUID}/eidasAttributes                        |
      | POST   | /v1/onboardingRequests/{UUID}/documents/{UUID}/eidasAttributes                        |
      | GET    | /v1/onboardingRequests/{UUID}/identityAttributes                                      |
      | PUT    | /v1/onboardingRequests/{UUID}/identityAttributes                                      |
      | GET    | /v1/onboardingProcedureTemplates                                                      |
      | POST   | /v1/onboardingProcedureTemplates                                                      |
      | GET    | /v1/onboardingProcedureTemplates/{UUID}                                               |
      | PUT    | /v1/onboardingProcedureTemplates/{UUID}                                               |
      | DELETE | /v1/onboardingProcedureTemplates/{UUID}                                               |
      | GET    | /v1/onboardingProcedureTemplates/{UUID}/identityAttributes                            |
      | PUT    | /v1/onboardingProcedureTemplates/{UUID}/identityAttributes                            |
      | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules                               |
      | POST   | /v1/onboardingProcedureTemplates/{UUID}/validationRules                               |
      | PUT    | /v1/onboardingProcedureTemplates/{UUID}/validationRules                               |
      | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules/{UUID}                        |
      | PUT    | /v1/onboardingProcedureTemplates/{UUID}/validationRules/{UUID}                        |
      | DELETE | /v1/onboardingProcedureTemplates/{UUID}/validationRules/{UUID}                        |
      | GET    | /v1/mimeTypes                                                                         |
      | POST   | /v1/mimeTypes                                                                         |
      | GET    | /v1/mimeTypes/supported                                                               |
      | GET    | /v1/mimeTypes/{UUID}                                                                  |
      | PUT    | /v1/mimeTypes/{UUID}                                                                  |
      | DELETE | /v1/mimeTypes/{UUID}                                                                  |
      | GET    | /v1/eidasAttributes                                                                   |
      | GET    | /v1/onboardingStatus                                                                  |
      | PATCH  | /v1/onboardingStatus/{UUID}?label=x                                                   |
      | GET    | /v1/user/onboardingData                                                               |

  @D26 @E2 @ARCH-32 @negative
  Scenario: A call without a token to DELETE /tier1/v2/user on the applicant prefix answers 401
    When a caller without a token sends DELETE "/tier1/v2/user" on the applicant prefix
    Then the gateway refuses the call with status 401

  @D26 @E2 @ARCH-32 @negative
  Scenario: A call without a token to DELETE /v1/onboardingRequests/{id} answers 401
    When a caller without a token sends DELETE "/v1/onboardingRequests/{UUID}"
    Then the gateway refuses the call with status 401

  @D26 @E2 @OWASP-08 @negative
  Scenario Outline: A token with a signature no realm key made answers 401 (<user>)
    When "<user>" sends GET "/v1/onboardingRequests" with a forged token
    Then the gateway refuses the call with status 401

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @D26 @E2 @OWASP-08 @negative
  Scenario: A token without a signature (alg none) answers 401
    When "notary1" sends GET "/v1/onboardingRequests" with an unsigned token
    Then the gateway refuses the call with status 401

  @D26 @E2 @negative
  Scenario: A management token on the applicant prefix is not accepted
    # The gateway takes applicant tokens (realm onboarding) only on /onboardingApplicantApi and management
    # tokens (realm authority) on /onboardingManagementApi (iaa-slice README).
    When "notary1" sends GET "/v1/onboardingRequests" on the applicant prefix
    Then the response status is not 200

  # ------------------------------------------------------------------ public operations (D26 as amended)

  @D26 @D33 @E2
  Scenario: The participant types are public through the gateway
    When a caller without a token sends GET "/v1/participantTypes"
    Then the response status is 200
    And the response list "" holds exactly the values "CONSUMER, DATA_PROVIDER, INFRASTRUCTURE_PROVIDER, APPLICATION_PROVIDER" in the field "value"

  # ------------------------------------------------------------------ roles per method and path (D26 as amended, E2)

  @D26 @D6 @E2 @OWASP-02 @SEC-05 @negative
  Scenario Outline: <user> without the role of <method> <path> gets 403
    When "<user>" sends <method> "<path>"
    Then the gateway refuses the call with status 403

    Examples: a user without any Onboarding role (other1)
      | user   | method | path                                                           |
      | other1 | GET    | /v1/onboardingRequests                                         |
      | other1 | GET    | /v1/onboardingRequests/{UUID}                                  |
      | other1 | PATCH  | /v1/onboardingRequests/{UUID}                                  |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/approve                          |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/reject                           |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/requestRevision                  |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/comments                         |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/documents                        |
      | other1 | GET    | /v1/onboardingRequests/{UUID}/identityAttributes               |
      | other1 | GET    | /v1/onboardingProcedureTemplates                               |
      | other1 | POST   | /v1/onboardingProcedureTemplates                               |
      | other1 | GET    | /v1/onboardingProcedureTemplates/{UUID}                        |
      | other1 | PUT    | /v1/onboardingProcedureTemplates/{UUID}                        |
      | other1 | DELETE | /v1/onboardingProcedureTemplates/{UUID}                        |
      | other1 | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules        |
      | other1 | GET    | /v1/mimeTypes                                                  |
      | other1 | POST   | /v1/mimeTypes                                                  |
      | other1 | GET    | /v1/eidasAttributes                                            |
      | other1 | GET    | /v1/onboardingStatus                                           |
      | other1 | POST   | /tier1/v2/onboardingRequests                                   |

    Examples: the template manager outside its operations (manager1)
      | user     | method | path                                             |
      | manager1 | GET    | /v1/onboardingRequests                           |
      | manager1 | GET    | /v1/onboardingRequests/{UUID}                    |
      | manager1 | POST   | /v1/onboardingRequests/{UUID}/approve            |
      | manager1 | POST   | /v1/onboardingRequests/{UUID}/reject             |
      | manager1 | GET    | /v1/onboardingStatus                             |
      | manager1 | POST   | /tier1/v2/onboardingRequests                     |

    Examples: the NOTARY outside its operations (notary1)
      | user    | method | path                                                    |
      | notary1 | POST   | /v1/onboardingProcedureTemplates                        |
      | notary1 | GET    | /v1/onboardingProcedureTemplates/{UUID}                 |
      | notary1 | DELETE | /v1/onboardingProcedureTemplates/{UUID}                 |
      | notary1 | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules |
      | notary1 | PUT    | /v1/mimeTypes/{UUID}                                    |
      | notary1 | DELETE | /v1/mimeTypes/{UUID}                                    |
      | notary1 | GET    | /v1/mimeTypes/supported                                 |
      | notary1 | GET    | /v1/eidasAttributes                                     |
      | notary1 | POST   | /v1/onboardingRequests/{UUID}/submit                    |
      | notary1 | PATCH  | /v1/onboardingRequests/{UUID}/documents                 |

    Examples: the applicant outside its operations (applicant1)
      | user       | method | path                                                    |
      | applicant1 | POST   | /v1/onboardingProcedureTemplates                        |
      | applicant1 | GET    | /v1/onboardingProcedureTemplates/{UUID}                 |
      | applicant1 | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules |
      | applicant1 | GET    | /v1/mimeTypes                                           |
      | applicant1 | GET    | /v1/eidasAttributes                                     |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/approve                   |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/reject                    |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/requestRevision           |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/evaluateFaultRules        |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/documents                 |
      | applicant1 | GET    | /v1/onboardingRequests/{UUID}/identityAttributes        |
      | applicant1 | PUT    | /v1/onboardingRequests/{UUID}/identityAttributes        |

  @D26 @D13 @E2 @negative
  Scenario Outline: DELETE of a request by <user>, who has neither APPLICANT nor NOTARY, answers 403 from the backend
    # No gateway route in 3.0.5, so the backend answers (D26 as amended, CORRECTIONS).
    Given "applicant1" has an onboarding request "R1" in status "REJECTED"
    When "<user>" sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 403
    And the request "R1" still exists

    Examples:
      | user     |
      | manager1 |
      | other1   |

  @D26 @E2
  Scenario: The NOTARY may create a MIME type (route table 3.0.5 wins over D26's T2IAA_M only)
    Given a free supported MIME value is saved as "M"
    When "notary1" sends POST "/v1/mimeTypes" with the body
      """
      {"value": "{M.value}", "description": "Created by the NOTARY {RID}"}
      """
    Then the response status is 201

  @D26 @E2 @D28
  Scenario: The template manager may not read the status list (route table 3.0.5: APPLICANT and NOTARY)
    When "manager1" sends GET "/v1/onboardingStatus"
    Then the gateway refuses the call with status 403

  @D26 @E2
  Scenario: A user with both NOTARY and T2IAA_M reaches both sides
    When "both1" sends GET "/v1/onboardingRequests"
    Then the response status is 200
    When "both1" sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200

  # ------------------------------------------------------------------ order of checks (D5)

  @D5 @negative
  Scenario: No token is checked before the body: 401, not 400
    When a caller without a token sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"not": "a template"}
      """
    Then the gateway refuses the call with status 401

  @D5 @negative
  Scenario: The role is checked before the body: 403, not 400
    When "applicant1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"not": "a template"}
      """
    Then the gateway refuses the call with status 403

  @D5 @D7 @negative
  Scenario: The body is checked before the existence of the request: 400, not 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/reject" with the body
      """
      {}
      """
    Then the response is a problem "invalidInput" with status 400

  @D5 @negative
  Scenario Outline: A path id that is not a UUID answers 400 (<method> <path>)
    When "notary1" sends <method> "<path>"
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | method | path                                          |
      | GET    | /v1/onboardingRequests/not-a-uuid             |
      | POST   | /v1/onboardingRequests/not-a-uuid/approve     |
      | POST   | /v1/onboardingRequests/not-a-uuid/requestRevision |

  @D5 @D6 @negative
  Scenario Outline: An unknown request id answers 404 for the NOTARY (<method> <path>)
    When "notary1" sends <method> "<path>"
    Then the response is a problem "resourceNotFound" with status 404
    And the response reveals no internals

    Examples:
      | method | path                                               |
      | GET    | /v1/onboardingRequests/{UUID}                      |
      | POST   | /v1/onboardingRequests/{UUID}/approve              |
      | POST   | /v1/onboardingRequests/{UUID}/requestRevision      |
      | POST   | /v1/onboardingRequests/{UUID}/evaluateFaultRules   |
      | GET    | /v1/onboardingRequests/{UUID}/identityAttributes   |
      | DELETE | /v1/onboardingRequests/{UUID}                      |

  @D5 @D7 @D9 @D10 @negative
  Scenario: The status is checked before the content: submit of a request in review with a missing document
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has requested an additional document "Bank statement {RID}" on "R1"
    When "applicant1" submits "R1"
    Then the response is a problem "operationNotPermitted" with status 400
    And the problem detail contains "Operation not permitted"

  # ------------------------------------------------------------------ error format (D4) and HTTP rules

  @D4 @API-44 @API-46 @API-47 @negative
  Scenario: A body that is not JSON answers a 400 problem that reveals no internals
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the body and the content type "application/json"
      """
      {"content": "broken
      """
    Then the response is a problem "invalidInput" with status 400
    And the response field "detail" is present
    And the response reveals no internals

  @D4 @API-46 @API-47 @negative
  Scenario: A 404 problem carries type, title, status and detail
    When "notary1" sends GET "/v1/onboardingRequests/{UUID}"
    Then the response is a problem "resourceNotFound" with status 404
    And the response field "title" is present
    And the response field "detail" is present
    And the response field "status" is "404"

  @D5 @API-38 @API-36 @negative
  Scenario: A body with an unsupported content type answers 415
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the raw body "plain comment {RID}" and the content type "text/plain"
    Then the response status is 415
    When "applicant1" reads "R1"
    Then the response list "comments" has no item with "content" "plain comment {RID}"

  @D5 @D62 @API-37 @negative
  Scenario: An Accept header the API cannot satisfy answers 406
    When "notary1" sends GET "/v1/onboardingRequests" with the header "Accept" set to "application/xml"
    Then the response status is 406

  @D62 @API-12 @negative
  Scenario: A method the contract does not declare for a path answers 405 with an Allow header
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R1"
    When "notary1" sends PUT "/v1/onboardingRequests/{R1.id}"
    Then the response status is 405
    And the response header "Allow" is present

  @D26
  Scenario: Responses carry X-Content-Type-Options nosniff and Cache-Control no-store
    When "notary1" sends GET "/v1/onboardingRequests"
    Then the response status is 200
    And the response header "X-Content-Type-Options" contains "nosniff"
    And the response header "Cache-Control" contains "no-store"

  @D30 @API-75
  Scenario: A call with traceparent and tracestate headers works as without them
    When "notary1" sends GET "/v1/onboardingRequests" with the header "traceparent" set to "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01"
    Then the response status is 200
    When "notary1" sends GET "/v1/onboardingRequests" with the header "tracestate" set to "simpl=t61rcWkgMzE"
    Then the response status is 200
