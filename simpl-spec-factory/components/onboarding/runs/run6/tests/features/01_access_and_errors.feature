@access
Feature: Access control, error format and cross-cutting answers of the Onboarding API

  Roles come from the Tier 1 gateway route table (D26 amended) and the backend (D5, D6).
  Errors are problem+json with a simpl URN type (D4); 405 and 406 are Spring defaults (D62).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content
    And "applicant1" has an onboarding request "R1"

  @D5 @negative @OWA-API2
  Scenario Outline: A caller without a token is refused with 401 on <method> <path>
    When a caller without a token sends <method> "<path>"
    Then the response is an error with status 401

    @AC_SIMPL-20251_AC5
    Examples: validation rules
      | method | path                                                            |
      | GET    | /v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules     |
      | POST   | /v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules     |
      | PUT    | /v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{UUID} |

    @AC_SIMPL-20596_AC8
    Examples: eIDAS attributes of a document
      | method | path                                                                  |
      | GET    | /v1/onboardingRequests/{R1.id}/documents/{DOC:R1\|Statutes}/eidasAttributes |

    @AC_SIMPL-20637_AC3
    Examples: eIDAS attribute catalogue
      | method | path               |
      | GET    | /v1/eidasAttributes |

    @AC_SIMPL-22405_AC13
    Examples: request update
      | method | path                         |
      | PATCH  | /v1/onboardingRequests/{R1.id} |

    @AC_SIMPL-31514_AC6 @AC_SIMPL-31515_AC7
    Examples: request deletion
      | method | path                         |
      | DELETE | /v1/onboardingRequests/{R1.id} |

    Examples: other operations
      | method | path                                     |
      | GET    | /v1/onboardingRequests                   |
      | GET    | /v1/onboardingProcedureTemplates         |
      | GET    | /v1/mimeTypes                            |
      | POST   | /v1/onboardingRequests/{R1.id}/approve   |
      | POST   | /v1/onboardingRequests/{R1.id}/comments  |
      | GET    | /v1/onboardingStatus                     |

  @D5 @negative @AC_SIMPL-22686_AC5 @AC_SIMPL-21602_AC7 @AC_SIMPL-23296_AC2 @AC_SIMPL-20249_AC5
  Scenario Outline: A caller without a token is refused with 401 on the applicant API <method> <path>
    When a caller without a token sends <method> "<path>" to the applicant API
    Then the response is an error with status 401

    Examples:
      | method | path                                                                    |
      | POST   | /tier1/v2/onboardingRequests                                            |
      | GET    | /tier1/v2/user                                                          |
      | POST   | /v1/onboardingRequests/{R1.id}/documents/{DOC:R1\|Statutes}/eidasAttributes |

  @D5 @negative @OWA-API2
  Scenario: A forged token is refused with 401
    When a caller with a forged token sends GET "/v1/onboardingRequests"
    Then the response is an error with status 401

  @D26 @D5 @negative @OWA-API5
  Scenario Outline: A user without an onboarding role is refused <method> <path>
    When "other1" sends <method> "<path>" with the optional body
      """
      <body>
      """
    Then the response is an error with status 403

    @AC_SIMPL-5114_AC6
    Examples: templates
      | method | path                                         | body |
      | GET    | /v1/onboardingProcedureTemplates/{TEMPLATE}  | null |
      | PUT    | /v1/onboardingProcedureTemplates/{TEMPLATE}  | {}   |
      | DELETE | /v1/onboardingProcedureTemplates/{TEMPLATE}  | null |
      | POST   | /v1/onboardingProcedureTemplates             | {}   |

    @AC_SIMPL-5115_AC6
    Examples: MIME types
      | method | path                    | body |
      | GET    | /v1/mimeTypes           | null |
      | POST   | /v1/mimeTypes           | {}   |
      | PUT    | /v1/mimeTypes/{PDF.id}  | {}   |
      | DELETE | /v1/mimeTypes/{PDF.id}  | null |

    @AC_SIMPL-6364_AC6 @AC_SIMPL-8499_AC7 @AC_SIMPL-10510_AC6 @AC_SIMPL-20251_AC4
    Examples: validation rules
      | method | path                                                                | body |
      | GET    | /v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules         | null |
      | POST   | /v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules         | {}   |
      | PUT    | /v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{UUID}  | {}   |

    @AC_SIMPL-7928_AC5
    Examples: template identity attributes
      | method | path                                                           | body |
      | PUT    | /v1/onboardingProcedureTemplates/{TEMPLATE}/identityAttributes | []   |

    @AC_SIMPL-7929_AC6
    Examples: request identity attributes
      | method | path                                          | body |
      | PUT    | /v1/onboardingRequests/{R1.id}/identityAttributes | []   |

    @AC_SIMPL-5152_AC3
    Examples: comments
      | method | path                                  | body                 |
      | POST   | /v1/onboardingRequests/{R1.id}/comments | {"content": "x {RID}"} |

    @AC_SIMPL-5504_AC2
    Examples: approve
      | method | path                                 | body |
      | POST   | /v1/onboardingRequests/{R1.id}/approve | null |

    @AC_SIMPL-5505_AC3
    Examples: reject
      | method | path                                | body                       |
      | POST   | /v1/onboardingRequests/{R1.id}/reject | {"rejectionCause": "nope"} |

    @AC_SIMPL-6270_AC3
    Examples: revision
      | method | path                                         | body |
      | POST   | /v1/onboardingRequests/{R1.id}/requestRevision | null |

    @AC_SIMPL-22405_AC14
    Examples: update
      | method | path                         | body                        |
      | PATCH  | /v1/onboardingRequests/{R1.id} | {"expirationTimeframe": 5}  |

    @AC_SIMPL-31514_AC5 @AC_SIMPL-31515_AC6
    Examples: delete
      | method | path                         | body |
      | DELETE | /v1/onboardingRequests/{R1.id} | null |

    @AC_SIMPL-20637_AC2
    Examples: eIDAS catalogue
      | method | path               | body |
      | GET    | /v1/eidasAttributes | null |

    @AC_SIMPL-20596_AC7
    Examples: eIDAS attributes read
      | method | path                                                                  | body |
      | GET    | /v1/onboardingRequests/{R1.id}/documents/{DOC:R1\|Statutes}/eidasAttributes | null |

    @AC_SIMPL-20249_AC4
    Examples: eIDAS attributes fetch
      | method | path                                                                  | body |
      | POST   | /v1/onboardingRequests/{R1.id}/documents/{DOC:R1\|Statutes}/eidasAttributes | null |

    @AC_SIMPL-5236_AC7 @AC_SIMPL-22686_AC4 @AC_SIMPL-21602_AC6
    Examples: requests
      | method | path                          | body |
      | GET    | /v1/onboardingRequests        | null |
      | GET    | /v1/onboardingRequests/{R1.id} | null |
      | POST   | /tier1/v2/onboardingRequests  | {"organization": "Other {RID}", "contactEmail": "o-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}} |

  @D6 @negative @OWA-API5
  Scenario Outline: An applicant may only list templates; other template operations answer 403: <method> <path>
    When "applicant1" sends <method> "<path>" with the optional body
      """
      <body>
      """
    Then the response is an error with status 403

    Examples:
      | method | path                                                           | body |
      | GET    | /v1/onboardingProcedureTemplates/{TEMPLATE}                    | null |
      | POST   | /v1/onboardingProcedureTemplates                               | {}   |
      | GET    | /v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules    | null |
      | GET    | /v1/onboardingProcedureTemplates/{TEMPLATE}/identityAttributes | null |
      | GET    | /v1/mimeTypes                                                  | null |
      | GET    | /v1/eidasAttributes                                            | null |
      | PATCH  | /v1/onboardingStatus/{UUID}?label=x                            | null |

  @D6 @negative @OWA-API5
  Scenario Outline: A NOTARY cannot manage templates: <method> <path>
    When "notary1" sends <method> "<path>" with the optional body
      """
      <body>
      """
    Then the response is an error with status 403

    Examples:
      | method | path                                                        | body |
      | PUT    | /v1/onboardingProcedureTemplates/{TEMPLATE}                 | {}   |
      | POST   | /v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules | {}   |
      | PUT    | /v1/mimeTypes/{PDF.id}                                      | {}   |

  @D6 @negative @OWA-API1
  Scenario Outline: An applicant reaching a request that is not their own gets 404, as for an unknown id: <method> <path>
    When "applicant2" sends <method> "<path>" with the optional body
      """
      <body>
      """
    Then the response is a problem "notFound" with status 404
    And the response has no stack trace or internal detail

    @AC_SIMPL-5236_AC8
    Examples: read
      | method | path                           | body |
      | GET    | /v1/onboardingRequests/{R1.id} | null |

    @AC_SIMPL-5236_AC8 @AC_SIMPL-22405_AC11
    Examples: update
      | method | path                           | body                       |
      | PATCH  | /v1/onboardingRequests/{R1.id} | {"credentialId": "{CRED}"} |

    @AC_SIMPL-5152_AC7
    Examples: comment
      | method | path                                    | body                   |
      | POST   | /v1/onboardingRequests/{R1.id}/comments | {"content": "x {RID}"} |

    @AC_SIMPL-5193_AC10
    Examples: upload
      | method | path                                     | body |
      | PATCH  | /v1/onboardingRequests/{R1.id}/documents | {"id": "{DOC:R1\|Statutes}", "filename": "a.pdf", "content": "JVBERi0xLjQK"} |

    @AC_SIMPL-20596_AC5
    Examples: eIDAS attributes
      | method | path                                                                         | body |
      | GET    | /v1/onboardingRequests/{R1.id}/documents/{DOC:R1\|Statutes}/eidasAttributes | null |

    @AC_SIMPL-31515_AC4
    Examples: delete and submit
      | method | path                                  | body |
      | DELETE | /v1/onboardingRequests/{R1.id}        | null |
      | POST   | /v1/onboardingRequests/{R1.id}/submit | null |

  @D6 @negative @AC_SIMPL-22405_AC12 @AC_SIMPL-31515_AC5
  Scenario Outline: An applicant gets the same 404 for an unknown request id on <method>
    When "applicant2" sends <method> "/v1/onboardingRequests/{UUID}" with the optional body
      """
      <body>
      """
    Then the response is a problem "notFound" with status 404

    Examples:
      | method | body                       |
      | PATCH  | {"credentialId": "{CRED}"} |
      | DELETE | null                       |
      | GET    | null                       |

  @D6 @negative
  Scenario: The 404 for another applicant's request and for an unknown id carry the same detail
    When "applicant2" sends GET "/v1/onboardingRequests/{R1.id}"
    And I save the response field "detail" without ids as "D_OTHER"
    And "applicant2" sends GET "/v1/onboardingRequests/{UUID:unknown}"
    Then the response field "detail" without ids is the saved "D_OTHER"

  @D4 @D5 @negative @OWA-API8
  Scenario Outline: A path id that is not a UUID answers 400 on <method> <path>
    When "<user>" sends <method> "<path>" with the optional body
      """
      <body>
      """
    Then the response is a problem "badRequest" with status 400

    @AC_SIMPL-22405_AC5
    Examples: NOTARY update
      | user    | method | path                          | body                       |
      | notary1 | PATCH  | /v1/onboardingRequests/not-a-uuid | {"expirationTimeframe": 3} |

    @AC_SIMPL-22405_AC10
    Examples: applicant update
      | user       | method | path                          | body                       |
      | applicant1 | PATCH  | /v1/onboardingRequests/not-a-uuid | {"credentialId": "{CRED}"} |

    Examples: other operations
      | user     | method | path                                    | body |
      | notary1  | GET    | /v1/onboardingRequests/not-a-uuid        | null |
      | manager1 | GET    | /v1/mimeTypes/not-a-uuid                 | null |
      | manager1 | GET    | /v1/onboardingProcedureTemplates/not-a-uuid/validationRules | null |

  @D5 @negative @AC_SIMPL-22405_AC9
  Scenario: The NOTARY updating an unknown request gets 404
    When "notary1" sends PATCH "/v1/onboardingRequests/{UUID}" with the optional body
      """
      {"expirationTimeframe": 3}
      """
    Then the response is a problem "notFound" with status 404

  @D5 @negative @OWA-API8
  Scenario: A body that is not JSON answers 400
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the raw body "{not json" and the content type "application/json"
    Then the response is a problem "badRequest" with status 400

  @D5 @D62 @negative
  Scenario: A body sent with a content type other than JSON is refused with 415
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the raw body "content=x" and the content type "text/plain"
    Then the response is an error with status 415

  @D5 @D62 @negative
  Scenario: An Accept header that allows no JSON is refused with 406
    When "applicant1" sends GET "/v1/onboardingRequests/{R1.id}" with the header "Accept" set to "text/html"
    Then the response is an error with status 406

  @D62 @negative
  Scenario: A method the path does not have answers 405 (backend reached directly, the gateway has no route)
    When "manager1" sends PATCH "/v1/mimeTypes" to the main backend with the body
      """
      {}
      """
    Then the response is an error with status 405

  @D26 @OWA-API8
  Scenario Outline: Every answer carries nosniff and no-store: <user> <path>
    When "<user>" sends GET "<path>"
    Then the response header "X-Content-Type-Options" contains "nosniff"
    And the response header "Cache-Control" contains "no-store"

    Examples:
      | user       | path                                        |
      | applicant1 | /v1/onboardingRequests/{R1.id}              |
      | notary1    | /v1/onboardingRequests                      |
      | manager1   | /v1/onboardingProcedureTemplates/{TEMPLATE} |
      | notary1    | /v1/onboardingRequests/{UUID}               |

  @D33
  Scenario: The participant types are public and are the four of the glossary
    When a caller without a token sends GET "/v1/participantTypes"
    Then the response status is 200
    And the values of "value" in the response list "" are exactly "CONSUMER,DATA_PROVIDER,INFRASTRUCTURE_PROVIDER,APPLICATION_PROVIDER"
    And the item with "value" "DATA_PROVIDER" of the response list "" has "label" "Data Provider" ignoring case
    And the item with "value" "INFRASTRUCTURE_PROVIDER" of the response list "" has "label" "Infrastructure Provider" ignoring case
    And the item with "value" "APPLICATION_PROVIDER" of the response list "" has "label" "Application Provider" ignoring case
    And the item with "value" "CONSUMER" of the response list "" has "label" "Consumer" ignoring case

  @D64
  Scenario: A page past the last one answers 200 with an empty list and the real totals
    When "notary1" sends GET "/v1/onboardingRequests?page=9999&size=10"
    Then the response status is 200
    And the response list "content" is empty
    And the response field "page.totalElements" is present
    And the response field "page.totalPages" is present

  @D5 @negative
  Scenario: A malformed page parameter answers 400
    When "notary1" sends GET "/v1/onboardingRequests?page=abc"
    Then the response is a problem "badRequest" with status 400

  @D4 @negative @OWA-API8
  Scenario: A 404 problem names no class, stack or SQL
    When "notary1" sends GET "/v1/onboardingRequests/{UUID}"
    Then the response is a problem "notFound" with status 404
    And the response has no stack trace or internal detail
