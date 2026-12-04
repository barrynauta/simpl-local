Feature: Cross-cutting rules of the onboarding API
  Authentication, roles, the error format, the order of checks, headers, content
  negotiation, unknown properties and the management port (D4, D5, D26, D30, D31,
  D36, D55, D56, D62).

  @D26 @D5 @D4 @OWASP-08 @BLG-err-problem @negative
  Scenario Outline: Every operation needs a token, also the public reference data (D26)
    When an anonymous client sends <method> "<path>"
    Then the response is a problem "authenticationRequired" with status 401

    Examples:
      | method | path                                                       |
      | GET    | /v1/participantTypes                                       |
      | GET    | /v1/info/version                                           |
      | GET    | /v1/onboardingRequests                                     |
      | GET    | /v1/onboardingRequests/{UUID}                              |
      | PATCH  | /v1/onboardingRequests/{UUID}                              |
      | POST   | /v1/onboardingRequests/{UUID}/submit                       |
      | POST   | /v1/onboardingRequests/{UUID}/approve                      |
      | POST   | /v1/onboardingRequests/{UUID}/reject                       |
      | POST   | /v1/onboardingRequests/{UUID}/requestRevision              |
      | POST   | /v1/onboardingRequests/{UUID}/comments                     |
      | GET    | /v1/onboardingProcedureTemplates                           |
      | POST   | /v1/onboardingProcedureTemplates                           |
      | GET    | /v1/mimeTypes                                              |
      | GET    | /v1/eidasAttributes                                        |
      | GET    | /v1/onboardingStatus                                       |
      | GET    | /tier1/v2/user                                             |
      | DELETE | /tier1/v2/user                                             |

  @D26 @D5 @AC_SIMPL-21602_AC7 @AC_SIMPL-22686_AC5 @OWASP-08 @negative
  Scenario: Creating an onboarding request without a token answers 401
    When an anonymous client sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "authenticationRequired" with status 401

  @D5 @D26 @E2 @OWASP-08 @negative @E1
  Scenario Outline: A token that fails its checks answers 401 (D5 step 1)
    When a client sends GET "/v1/onboardingRequests" with a <kind> token
    Then the response is a problem "authenticationRequired" with status 401

    Examples:
      | kind      |
      | tampered  |
      | malformed |
      | unsigned  |

  @D26 @D5 @OWASP-02 @negative
  Scenario Outline: A caller without one of the operation's roles gets 403 accessDenied
    When "<user>" sends <method> "<path>"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       | method | path                                                                 |
      | other1     | GET    | /v1/onboardingRequests                                               |
      | manager1   | GET    | /v1/onboardingRequests                                               |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/approve                                |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/evaluateFaultRules                     |
      | notary1    | POST   | /v1/onboardingRequests/{UUID}/submit                                 |
      | applicant1 | GET    | /v1/onboardingRequests/{UUID}/identityAttributes                     |
      | applicant1 | GET    | /v1/mimeTypes                                                        |
      | notary1    | GET    | /v1/mimeTypes/supported                                              |
      | notary1    | GET    | /v1/eidasAttributes                                                  |
      | applicant1 | GET    | /v1/onboardingProcedureTemplates/{UUID}                              |
      | notary1    | GET    | /v1/onboardingProcedureTemplates                                     |
      | notary1    | GET    | /tier1/v2/user                                                       |
      | other1     | GET    | /v1/onboardingStatus                                                 |
      | applicant1 | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules              |

  @D26 @OWASP-02
  Scenario Outline: GET /onboardingStatus is open to APPLICANT, NOTARY and T2IAA_M (D26, D28)
    When "<user>" sends GET "/v1/onboardingStatus"
    Then the response status is 200
    And the response list "$" holds exactly the values "IN_PROGRESS,EVALUATING,IN_REVIEW,APPROVED,REJECTED" of "value"

    Examples:
      | user       |
      | applicant1 |
      | notary1    |
      | manager1   |

  @D28
  Scenario: The five status labels are fixed (D28)
    When "notary1" sends GET "/v1/onboardingStatus"
    Then the response list "$" contains an item with "label" equal to "In progress"
    And the response list "$" contains an item with "label" equal to "Evaluating"
    And the response list "$" contains an item with "label" equal to "In review"
    And the response list "$" contains an item with "label" equal to "Approved"
    And the response list "$" contains an item with "label" equal to "Rejected"

  @D33 @D26
  Scenario: The participant types are a fixed set of four with fixed labels (D33)
    When "applicant1" sends GET "/v1/participantTypes"
    Then the response status is 200
    And the response body is a list of 4 items
    And the response list "$" contains an item with "label" equal to "Consumer"
    And the response list "$" contains an item with "label" equal to "Data Provider"
    And the response list "$" contains an item with "label" equal to "Infrastructure Provider"
    And the response list "$" contains an item with "label" equal to "Application Provider"

  @D36 @D26 @BLG-api-version @E5
  Scenario: The application version is served to an authenticated caller (D36)
    When "applicant1" sends GET "/v1/info/version"
    Then the response status is 200
    And the response field "build.version" is present

  @D26 @D62 @BLG-meth-http @negative
  Scenario Outline: The two operations that are not built answer 404 on their method (D26, D62)
    When "<user>" sends <method> "<path>"
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | user       | method | path                               |
      | notary1    | PATCH  | /v1/onboardingStatus/{UUID}        |
      | applicant1 | GET    | /v1/user/onboardingData            |

  @D62 @D26 @BLG-meth-http @negative
  Scenario Outline: Other methods on the paths that are not built answer 405 (D62)
    When "<user>" sends <method> "<path>"
    Then the response is a problem "methodNotAllowed" with status 405

    Examples:
      | user       | method | path                               |
      | notary1    | GET    | /v1/onboardingStatus/{UUID}        |
      | applicant1 | POST   | /v1/user/onboardingData            |

  @D62 @BLG-meth-http @negative
  Scenario Outline: A method the contract does not declare answers 405 with an Allow header (D62)
    When "<user>" sends <method> "<path>"
    Then the response is a problem "methodNotAllowed" with status 405
    And the response header "Allow" lists the methods "<allowed>"

    Examples:
      | user       | method | path                                   | allowed            |
      | notary1    | PUT    | /v1/onboardingRequests/{UUID}/approve  | POST               |
      | applicant1 | DELETE | /v1/participantTypes                   | GET                |
      | manager1   | PATCH  | /v1/mimeTypes/{UUID}                   | GET, PUT, DELETE   |

  @D26 @OWA-API8 @OWASP-06
  Scenario Outline: Every response carries nosniff and no-store (D26)
    When "<user>" sends GET "<path>"
    Then the response carries the security headers

    Examples:
      | user       | path                          |
      | applicant1 | /v1/participantTypes          |
      | applicant1 | /v1/onboardingRequests/{UUID} |
      | notary1    | /v1/onboardingRequests        |

  @D26 @D4 @OWA-API8 @negative
  Scenario: An error response also carries the security headers (D26)
    When an anonymous client sends GET "/v1/onboardingRequests"
    Then the response carries the security headers

  @D4 @D5 @BLG-err-problem @BLG-prb-type @BLG-err-sanit @negative
  Scenario: A path id that is not a UUID answers 400 invalidInput in the problem format (D4, D5 step 6)
    When "notary1" sends GET "/v1/onboardingRequests/not-a-uuid"
    Then the response is a problem "invalidInput" with status 400

  @D4 @D5 @BLG-err-problem @negative
  Scenario: An unknown request id answers 404 resourceNotFound (D5 step 7)
    When "notary1" sends GET "/v1/onboardingRequests/{UNKNOWN}"
    Then the response is a problem "resourceNotFound" with status 404

  @D5 @D4 @BLG-err-sanit @OWASP-04 @negative
  Scenario: A body that is not JSON answers 400 invalidInput without leaking internals (D5 step 6)
    When "manager1" sends POST "/v1/mimeTypes" with the raw body "{not json" as "application/json"
    Then the response is a problem "invalidInput" with status 400

  @D5 @D4 @negative
  Scenario: A body without Content-Type application/json answers 415 (D5 step 4)
    When "manager1" sends POST "/v1/mimeTypes" with the raw body "value=text/x-{RID}" as "text/plain"
    Then the response is a problem "unsupportedMediaType" with status 415

  @D5 @D4 @BLG-cnt-negot @negative
  Scenario: An Accept header that allows no JSON answers 406 (D5 step 5)
    When "applicant1" sends GET "/v1/participantTypes" with the header "Accept" set to "text/html"
    Then the response is a problem "notAcceptable" with status 406

  @D5 @BLG-cnt-negot
  Scenario: An absent or wildcard Accept header is fine (D5 step 5)
    When "applicant1" sends GET "/v1/participantTypes" with the header "Accept" set to "*/*"
    Then the response status is 200
    And the response media type is "application/json"

  @D5 @Q3 @NFR-04 @negative
  Scenario: A body above 15 MiB answers 413 before validation (D5 step 3, Q3)
    When "manager1" sends POST "/v1/mimeTypes" with a body of 15728700 bytes
    Then the response is a problem "payloadTooLarge" with status 413

  @D5 @negative
  Scenario: The role check comes before the body check (D5 order 403 before 400)
    When "applicant1" sends POST "/v1/mimeTypes" with the raw body "{not json" as "application/json"
    Then the response is a problem "accessDenied" with status 403

  @D5 @negative
  Scenario: The authentication check comes before the role check (D5 order 401 before 403)
    When an anonymous client sends POST "/v1/mimeTypes" with body:
      """
      {"value": "text/x-{RID}", "description": "x"}
      """
    Then the response is a problem "authenticationRequired" with status 401

  @D31 @BLG-req-valid @OWA-API3 @negative
  Scenario: An unknown property in a body answers 400 invalidInput (D31)
    When "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"value": "text/x-{RID}", "description": "Unknown property test", "colour": "red"}
      """
    Then the response is a problem "invalidInput" with status 400

  @D31 @BLG-oas-rdonly @OWA-API3
  Scenario: A readOnly property in a body is ignored (D31)
    When "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"id": "{UUID}", "value": "text/x-ro-{RID}", "description": "Read-only test"}
      """
    Then the response status is 201
    And the value of the response field "id" is kept as "mime"
    When "manager1" sends GET "/v1/mimeTypes/{VAR:mime}"
    Then the response status is 200
    And the response field "value" is "text/x-ro-{RID}"
    When "manager1" sends DELETE "/v1/mimeTypes/{VAR:mime}"
    Then the response status is 204

  @D30 @BLG-trace-w3c
  Scenario: The traceparent header is accepted and not echoed (D30)
    When "applicant1" sends GET "/v1/participantTypes" with the header "traceparent" set to "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"
    Then the response status is 200
    And the response header "traceparent" is absent

  @D30 @NFR-07 @BLG-hlth-res @E5
  Scenario Outline: Liveness and readiness are served on the management port (D30)
    When a client calls the management endpoint "<path>"
    Then the response status is 200

    Examples:
      | path                |
      | /health/liveness    |
      | /health/readiness   |

  @D56 @Q8 @NFR-08
  Scenario: Metrics are served in Prometheus text format on the management port (D56, Q8)
    When "applicant1" sends GET "/v1/participantTypes"
    And a client calls the management endpoint "/metrics"
    Then the response status is 200
    And the response body is in Prometheus text format
    And the metrics hold a series labelled with the route "/v1/participantTypes"
    And the metrics hold a job metric

  @D16 @BLG-col-paging @NFR-04 @negative
  Scenario Outline: A page size outside 1 to 100 answers 400 (D16)
    When "notary1" sends GET "/v1/onboardingRequests?size=<size>"
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | size |
      | 0    |
      | 101  |

  @D16 @BLG-col-paging
  Scenario: The default page size is 10 and the maximum is 100 (D16)
    When "notary1" sends GET "/v1/onboardingRequests"
    Then the response status is 200
    And the response field "content" has at most 10 items
    And the response field "page.size" is the number 10
    When "notary1" sends GET "/v1/onboardingRequests?size=100"
    Then the response status is 200
    And the response field "page.size" is the number 100

  @D64 @BLG-col-paging
  Scenario: A page past the last one answers 200 with empty content and the real totals (D64)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends GET "/v1/onboardingRequests?page=500&size=100"
    Then the response status is 200
    And the response field "content" has 0 items
    And the response field "page.totalElements" is present
