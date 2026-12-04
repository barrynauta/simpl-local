Feature: Conventions that hold for every operation
  Authentication, roles, the order of checks, the error format, media types,
  security headers, CORS, reference data and the operations that are not built.

  # ------------------------------------------------------------------ 401

  @D26 @D5 @D4 @negative @OWT-A07 @OWASP-02 @BLG-err-problem @API-37 @SEC-05
  @AC_SIMPL-20251_AC5 @AC_SIMPL-20596_AC8 @AC_SIMPL-20637_AC3 @AC_SIMPL-20249_AC5 @AC_SIMPL-22405_AC13
  @AC_SIMPL-31514_AC6 @AC_SIMPL-31515_AC7 @AC_SIMPL-23296_AC2 @AC_SIMPL-22686_AC5 @AC_SIMPL-21602_AC7
  Scenario Outline: Every operation without a token answers 401 authenticationRequired: <method> <path>
    When an anonymous caller sends <method> "<path>"
    Then the response is a problem "authenticationRequired" with status 401
    And the response carries the security headers

    Examples:
      | method | path                                                                       |
      | GET    | /v1/info/version                                                           |
      | GET    | /v1/participantTypes                                                       |
      | GET    | /v1/onboardingStatus                                                       |
      | GET    | /v1/onboardingProcedureTemplates                                           |
      | POST   | /v1/onboardingProcedureTemplates                                           |
      | GET    | /v1/onboardingProcedureTemplates/{UUID}                                    |
      | PUT    | /v1/onboardingProcedureTemplates/{UUID}                                    |
      | DELETE | /v1/onboardingProcedureTemplates/{UUID}                                    |
      | GET    | /v1/onboardingProcedureTemplates/{UUID}/identityAttributes                 |
      | PUT    | /v1/onboardingProcedureTemplates/{UUID}/identityAttributes                 |
      | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules                    |
      | PUT    | /v1/onboardingProcedureTemplates/{UUID}/validationRules                    |
      | POST   | /v1/onboardingProcedureTemplates/{UUID}/validationRules                    |
      | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules/{UUID}             |
      | PUT    | /v1/onboardingProcedureTemplates/{UUID}/validationRules/{UUID}             |
      | DELETE | /v1/onboardingProcedureTemplates/{UUID}/validationRules/{UUID}             |
      | GET    | /v1/mimeTypes                                                              |
      | POST   | /v1/mimeTypes                                                              |
      | GET    | /v1/mimeTypes/supported                                                    |
      | GET    | /v1/mimeTypes/{UUID}                                                       |
      | PUT    | /v1/mimeTypes/{UUID}                                                       |
      | DELETE | /v1/mimeTypes/{UUID}                                                       |
      | GET    | /v1/eidasAttributes                                                        |
      | GET    | /v1/onboardingRequests                                                     |
      | GET    | /v1/onboardingRequests/{UUID}                                              |
      | PATCH  | /v1/onboardingRequests/{UUID}                                              |
      | DELETE | /v1/onboardingRequests/{UUID}                                              |
      | POST   | /v1/onboardingRequests/{UUID}/submit                                       |
      | POST   | /v1/onboardingRequests/{UUID}/approve                                      |
      | POST   | /v1/onboardingRequests/{UUID}/reject                                       |
      | POST   | /v1/onboardingRequests/{UUID}/requestRevision                              |
      | POST   | /v1/onboardingRequests/{UUID}/evaluateFaultRules                           |
      | POST   | /v1/onboardingRequests/{UUID}/comments                                     |
      | POST   | /v1/onboardingRequests/{UUID}/documents                                    |
      | PATCH  | /v1/onboardingRequests/{UUID}/documents                                    |
      | GET    | /v1/onboardingRequests/{UUID}/documents/{UUID}                             |
      | DELETE | /v1/onboardingRequests/{UUID}/documents/{UUID}                             |
      | GET    | /v1/onboardingRequests/{UUID}/documents/{UUID}/eidasAttributes             |
      | POST   | /v1/onboardingRequests/{UUID}/documents/{UUID}/eidasAttributes             |
      | GET    | /v1/onboardingRequests/{UUID}/identityAttributes                           |
      | PUT    | /v1/onboardingRequests/{UUID}/identityAttributes                           |
      | POST   | /tier1/v2/onboardingRequests                                               |
      | GET    | /tier1/v2/user                                                             |
      | DELETE | /tier1/v2/user                                                             |

  @D26 @D5 @negative @OWT-A07 @OWT-A02 @OWASP-02 @SEC-05
  Scenario Outline: A token that fails validation answers 401: <kind> token
    When a caller with a <kind> token sends GET "/v1/onboardingRequests"
    Then the response is a problem "authenticationRequired" with status 401

    Examples:
      | kind        |
      | tampered    |
      | unsigned    |
      | foreign key |
      | expired     |
      | garbage     |

  # ------------------------------------------------------------------ 403

  @D26 @D6 @D5 @negative @OWA-API3 @OWT-A05 @OWASP-02 @BLG-err-problem
  @AC_SIMPL-5115_AC6 @AC_SIMPL-6364_AC6 @AC_SIMPL-8499_AC7 @AC_SIMPL-10510_AC6 @AC_SIMPL-20251_AC4
  @AC_SIMPL-7928_AC5 @AC_SIMPL-20637_AC2 @AC_SIMPL-5114_AC6
  Scenario Outline: Template, rule, mime type and eIDAS catalogue operations deny "<user>": <method> <path>
    When "<user>" sends <method> "<path>"
    Then the response is a problem "accessDenied" with status 403

    Examples: a user with no onboarding role
      | user   | method | path                                                           |
      | other1 | GET    | /v1/onboardingProcedureTemplates                               |
      | other1 | POST   | /v1/onboardingProcedureTemplates                               |
      | other1 | GET    | /v1/onboardingProcedureTemplates/{UUID}                        |
      | other1 | PUT    | /v1/onboardingProcedureTemplates/{UUID}                        |
      | other1 | DELETE | /v1/onboardingProcedureTemplates/{UUID}                        |
      | other1 | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules        |
      | other1 | POST   | /v1/onboardingProcedureTemplates/{UUID}/validationRules        |
      | other1 | PUT    | /v1/onboardingProcedureTemplates/{UUID}/validationRules        |
      | other1 | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules/{UUID} |
      | other1 | PUT    | /v1/onboardingProcedureTemplates/{UUID}/validationRules/{UUID} |
      | other1 | DELETE | /v1/onboardingProcedureTemplates/{UUID}/validationRules/{UUID} |
      | other1 | PUT    | /v1/onboardingProcedureTemplates/{UUID}/identityAttributes     |
      | other1 | GET    | /v1/mimeTypes                                                  |
      | other1 | POST   | /v1/mimeTypes                                                  |
      | other1 | GET    | /v1/mimeTypes/{UUID}                                           |
      | other1 | PUT    | /v1/mimeTypes/{UUID}                                           |
      | other1 | DELETE | /v1/mimeTypes/{UUID}                                           |
      | other1 | GET    | /v1/eidasAttributes                                            |

    Examples: the APPLICANT may only list templates (D6)
      | user       | method | path                                                           |
      | applicant1 | POST   | /v1/onboardingProcedureTemplates                               |
      | applicant1 | GET    | /v1/onboardingProcedureTemplates/{UUID}                        |
      | applicant1 | PUT    | /v1/onboardingProcedureTemplates/{UUID}                        |
      | applicant1 | DELETE | /v1/onboardingProcedureTemplates/{UUID}                        |
      | applicant1 | GET    | /v1/onboardingProcedureTemplates/{UUID}/identityAttributes     |
      | applicant1 | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules        |
      | applicant1 | POST   | /v1/onboardingProcedureTemplates/{UUID}/validationRules        |
      | applicant1 | GET    | /v1/mimeTypes                                                  |
      | applicant1 | GET    | /v1/mimeTypes/supported                                        |
      | applicant1 | GET    | /v1/eidasAttributes                                            |

    Examples: the NOTARY does not manage templates, rules or the eIDAS catalogue
      | user    | method | path                                                    |
      | notary1 | POST   | /v1/onboardingProcedureTemplates                        |
      | notary1 | PUT    | /v1/onboardingProcedureTemplates/{UUID}                 |
      | notary1 | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules |
      | notary1 | GET    | /v1/eidasAttributes                                     |
      | notary1 | PUT    | /v1/mimeTypes/{UUID}                                    |
      | notary1 | DELETE | /v1/mimeTypes/{UUID}                                    |
      | notary1 | GET    | /v1/mimeTypes/supported                                 |

  @D26 @negative @OWA-API3 @OWA-API8
  Scenario: Creating a mime type is for T2IAA_M only, the NOTARY is denied
    When "notary1" sends POST "/v1/mimeTypes" with the body
      """
      {"value": "application/x-bt-{RID}", "description": "denied"}
      """
    Then the response is a problem "accessDenied" with status 403

  @D26 @D6 @D5 @negative @OWA-API3 @OWT-A05
  @AC_SIMPL-5236_AC7 @AC_SIMPL-22405_AC14 @AC_SIMPL-31514_AC5 @AC_SIMPL-31515_AC6 @AC_SIMPL-20596_AC7
  @AC_SIMPL-20249_AC4 @AC_SIMPL-5504_AC2 @AC_SIMPL-5505_AC3 @AC_SIMPL-6270_AC3 @AC_SIMPL-5152_AC3
  @AC_SIMPL-7929_AC6
  Scenario Outline: Onboarding request operations deny "<user>": <method> <path>
    When "<user>" sends <method> "<path>"
    Then the response is a problem "accessDenied" with status 403

    Examples: a user with no onboarding role
      | user   | method | path                                                           |
      | other1 | GET    | /v1/onboardingRequests                                         |
      | other1 | GET    | /v1/onboardingRequests/{UUID}                                  |
      | other1 | PATCH  | /v1/onboardingRequests/{UUID}                                  |
      | other1 | DELETE | /v1/onboardingRequests/{UUID}                                  |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/submit                           |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/approve                          |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/reject                           |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/requestRevision                  |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/evaluateFaultRules               |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/comments                         |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/documents                        |
      | other1 | PATCH  | /v1/onboardingRequests/{UUID}/documents                        |
      | other1 | GET    | /v1/onboardingRequests/{UUID}/documents/{UUID}                 |
      | other1 | DELETE | /v1/onboardingRequests/{UUID}/documents/{UUID}                 |
      | other1 | GET    | /v1/onboardingRequests/{UUID}/documents/{UUID}/eidasAttributes |
      | other1 | POST   | /v1/onboardingRequests/{UUID}/documents/{UUID}/eidasAttributes |
      | other1 | GET    | /v1/onboardingRequests/{UUID}/identityAttributes               |
      | other1 | PUT    | /v1/onboardingRequests/{UUID}/identityAttributes               |
      | other1 | GET    | /v1/onboardingStatus                                           |
      | other1 | GET    | /tier1/v2/user                                                 |
      | other1 | DELETE | /tier1/v2/user                                                 |
      | manager1 | GET  | /v1/onboardingRequests                                         |

    Examples: the APPLICANT does not review
      | user       | method | path                                             |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/approve            |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/reject             |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/requestRevision    |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/evaluateFaultRules |
      | applicant1 | POST   | /v1/onboardingRequests/{UUID}/documents          |
      | applicant1 | GET    | /v1/onboardingRequests/{UUID}/identityAttributes |
      | applicant1 | PUT    | /v1/onboardingRequests/{UUID}/identityAttributes |

    Examples: the NOTARY does not act for the applicant
      | user    | method | path                                                           |
      | notary1 | POST   | /v1/onboardingRequests/{UUID}/submit                           |
      | notary1 | PATCH  | /v1/onboardingRequests/{UUID}/documents                        |
      | notary1 | DELETE | /v1/onboardingRequests/{UUID}/documents/{UUID}                 |
      | notary1 | POST   | /v1/onboardingRequests/{UUID}/documents/{UUID}/eidasAttributes |
      | notary1 | DELETE | /tier1/v2/user                                                 |

  @D26 @D28 @OWA-API3
  Scenario Outline: GET /onboardingStatus is open to APPLICANT, NOTARY and T2IAA_M: <user>
    When "<user>" sends GET "/v1/onboardingStatus"
    Then the response status is 200

    Examples:
      | user       |
      | applicant1 |
      | notary1    |
      | manager1   |

  @D5 @D26 @negative @OWA-API3
  Scenario: The role check answers before the body is looked at
    When "other1" sends POST "/v1/mimeTypes" with the content type "text/plain" and the body
      """
      not json
      """
    Then the response is a problem "accessDenied" with status 403

  @D5 @D26 @negative
  Scenario: The token check answers before the role check
    When an anonymous caller sends DELETE "/v1/mimeTypes/{UUID}"
    Then the response is a problem "authenticationRequired" with status 401

  # ------------------------------------------------------------------ 413, 415, 406, 400 order

  @D5 @Q3 @negative @NFR-04 @API-46
  Scenario: A body above 15 MiB answers 413 before any validation
    When "manager1" sends POST "/v1/mimeTypes" with a body of 16 MiB
    Then the response is a problem "payloadTooLarge" with status 413

  @D5 @negative @API-46
  Scenario: A body without Content-Type application/json answers 415
    When "manager1" sends POST "/v1/mimeTypes" with the content type "text/plain" and the body
      """
      {"value": "application/x-bt-{RID}", "description": "wrong media type"}
      """
    Then the response is a problem "unsupportedMediaType" with status 415

  @D5 @negative @API-46
  Scenario: 415 answers before 400 when the body is also invalid
    When "manager1" sends POST "/v1/mimeTypes" with the content type "application/xml" and the body
      """
      <mimeType/>
      """
    Then the response is a problem "unsupportedMediaType" with status 415

  @D5 @negative @API-46
  Scenario: An Accept header that allows neither JSON nor problem JSON answers 406
    When "notary1" sends GET "/v1/participantTypes" with the Accept header "text/html"
    Then the response is a problem "notAcceptable" with status 406

  @D5
  Scenario Outline: An absent, wildcard or JSON Accept header is fine: <accept>
    When "notary1" sends GET "/v1/participantTypes" with the Accept header "<accept>"
    Then the response status is 200
    And the response media type is "application/json"

    Examples:
      | accept                 |
      | */*                    |
      | application/json       |
      | application/*          |

  @D5 @negative @BLG-req-valid @OWA-API8 @API-12
  Scenario Outline: A path id that is not a UUID answers 400 invalidInput: <method> <path>
    When "<user>" sends <method> "<path>"
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | user     | method | path                                                       |
      | notary1  | GET    | /v1/onboardingRequests/not-a-uuid                          |
      | notary1  | POST   | /v1/onboardingRequests/12345/approve                       |
      | manager1 | GET    | /v1/onboardingProcedureTemplates/not-a-uuid                |
      | manager1 | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules/x |
      | manager1 | GET    | /v1/mimeTypes/not-a-uuid                                   |

  @D5 @negative @BLG-req-valid @BLG-col-paging
  Scenario Outline: A malformed query parameter answers 400: <query>
    When "notary1" sends GET "/v1/onboardingRequests" with the query "<query>"
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | query           |
      | page=-1         |
      | page=abc        |
      | size=0          |
      | size=101        |
      | size=ten        |
      | status=FINISHED |

  @D5 @D31 @negative @BLG-req-valid @OWA-API8
  Scenario: A body that is not JSON answers 400 invalidInput
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      {"value": "application/x-bt-{RID}",
      """
    Then the response is a problem "invalidInput" with status 400

  @D5 @negative
  Scenario: 400 for a bad path id answers before 404
    When "notary1" sends DELETE "/v1/onboardingRequests/zzz"
    Then the response is a problem "invalidInput" with status 400

  @D5 @negative @API-37
  Scenario: An unknown id answers 404 resourceNotFound
    When "notary1" sends GET "/v1/onboardingRequests/{UUID}"
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ error format and headers

  @D4 @negative @BLG-err-problem @BLG-err-sanit @OWT-A10 @OWASP-08 @API-36 @CODE-26
  Scenario: Every error is a problem document with exactly five members and no internals
    When "notary1" sends GET "/v1/onboardingRequests/{UUID}"
    Then the response is a problem "resourceNotFound" with status 404
    And the response media type is "application/problem+json"
    And the response carries the security headers

  @D4 @negative @BLG-err-sanit @OWT-A10
  Scenario: Two errors carry different instance identifiers
    When "notary1" sends GET "/v1/onboardingRequests/{UUID}"
    And I save the response field "instance" as "first"
    And "notary1" sends GET "/v1/onboardingRequests/{UUID}"
    Then the response field "instance" differs from the saved "first"

  @D26 @OWT-A05 @API-44
  Scenario Outline: Success responses carry the security headers: <path>
    When "<user>" sends GET "<path>"
    Then the response status is 200
    And the response carries the security headers

    Examples:
      | user       | path                             |
      | notary1    | /v1/participantTypes             |
      | applicant1 | /v1/onboardingRequests           |
      | manager1   | /v1/onboardingProcedureTemplates |
      | notary1    | /v1/info/version                 |

  @D26 @negative @OWT-A05
  Scenario: CORS allows no origin by default
    When a browser on "https://evil.example.org" sends a CORS preflight for GET "/v1/onboardingRequests"
    Then the response header "Access-Control-Allow-Origin" is absent

  @D30 @BLG-trace-w3c @MSV-07
  Scenario: The traceparent header is read but not echoed
    When "manager1" sends POST "/v1/mimeTypes" with the traceparent "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01" and the body
      """
      {"value": "application/x-bt-trace-{RID}", "description": "trace check"}
      """
    Then the response status is 201
    And the response header "traceparent" is absent

  # ------------------------------------------------------------------ reference data

  @D26 @D36
  Scenario: The version endpoint answers its published body to any authenticated user
    When "other1" sends GET "/v1/info/version"
    Then the response status is 200
    And the response field "build.version" is present
    And the response field "git.commit.id" is present

  @D33 @D26
  Scenario: Four participant types with fixed labels, readable by any authenticated user
    When "other1" sends GET "/v1/participantTypes"
    Then the response status is 200
    And the response body is a list with 4 items
    And the response body is a list where every item has the fields "id, label, value"
    And the response field "[0].id" is present

  @D33
  Scenario Outline: Participant type <value> has the label "<label>"
    When "notary1" sends GET "/v1/participantTypes"
    Then the list item with "value" "<value>" has "label" "<label>"

    Examples:
      | value                   | label                   |
      | CONSUMER                | Consumer                |
      | DATA_PROVIDER           | Data Provider           |
      | INFRASTRUCTURE_PROVIDER | Infrastructure Provider |
      | APPLICATION_PROVIDER    | Application Provider    |

  @D28 @D7
  Scenario Outline: Status <value> has the label "<label>"
    When "notary1" sends GET "/v1/onboardingStatus"
    Then the response body is a list with 5 items
    And the list item with "value" "<value>" has "label" "<label>"

    Examples:
      | value       | label       |
      | IN_PROGRESS | In progress |
      | EVALUATING  | Evaluating  |
      | IN_REVIEW   | In review   |
      | APPROVED    | Approved    |
      | REJECTED    | Rejected    |

  @D28 @D26 @D36 @negative
  Scenario: Setting a status label is not built
    When "manager1" sends GET "/v1/onboardingStatus"
    And I save the response field "[0].id" as "status_id"
    And "manager1" sends PATCH "/v1/onboardingStatus/{VAR:status_id}" with the body
      """
      {"label": "Renamed"}
      """
    Then the response is a problem with status 404 and one of the types "resourceNotFound"

  @D26 @D36 @negative @AC_SIMPL-24271_AC1
  Scenario: The prefill operation GET /user/onboardingData is not built
    When "applicant1" sends GET "/v1/user/onboardingData"
    Then the response is a problem with status 404 and one of the types "resourceNotFound"

  @D36 @negative
  Scenario: No older API version is served
    When "notary1" sends GET "/tier1/v1/user"
    Then the response status is 404

  @D16 @negative @BLG-col-paging
  Scenario Outline: The mime type list refuses a page size of <size>
    When "manager1" sends GET "/v1/mimeTypes" with the query "size=<size>"
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | size |
      | 0    |
      | 101  |
