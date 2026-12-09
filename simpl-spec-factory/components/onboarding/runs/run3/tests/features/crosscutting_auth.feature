@crosscutting
Feature: Authentication and roles on every operation
  Decision D26: every operation needs a valid Keycloak bearer token (401 otherwise), roles come
  from realm_access.roles, and the caller needs one of the operation's roles (403, D5 step 2).
  Paths use random UUIDs, so the id check (D5 steps 6 and 7) never answers first.

  @D26 @D33 @D36
  Scenario: Any authenticated user reads the participant types
    When other1 sends GET "/v1/participantTypes"
    Then the response status is 200
    And the response body is a list of 4 items

  @D26 @D36
  Scenario: Any authenticated user reads the version, which keeps its published body
    When other1 sends GET "/v1/info/version"
    Then the response status is 200
    And the response field "build.version" is present
    And the response field "build.artifact" is present
    And the response field "git.commit.id" is present

  @D26 @OWASP-08 @negative @wip
  Scenario: A client credentials token is not accepted
    # @wip: the test realm offers no confidential client whose secret the suite may use, so
    # no client credentials token can be obtained from outside.
    When an anonymous caller sends GET "/v1/onboardingRequests"
    Then the response status is 401

  @D26 @D27 @OWASP-02
  Scenario: A user with NOTARY and T2IAA_M reaches both the request list and the template list
    When both1 sends GET "/v1/onboardingRequests"
    Then the response status is 200
    When both1 sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200

  @D26 @OWA-API8 @negative
  Scenario: No CORS origin is allowed by default
    When notary1 sends GET "/v1/onboardingRequests" with header "Origin" set to "https://evil-{RID}.example"
    Then the response has no header "Access-Control-Allow-Origin"

  @D26 @D5 @D4 @OWASP-08 @OWASP-02 @ARCH-32 @BLG-err-problem @API-46 @API-47 @negative
  Scenario Outline: No token answers 401 on <method> <path>
    When an anonymous caller calls the operation <method> "<path>"
    Then the response is a problem "authenticationRequired" with status 401

    Examples:
      | method | path                                                                    |
      | GET    | /v1/info/version                                                        |
      | GET    | /v1/participantTypes                                                    |
      | GET    | /v1/onboardingStatus                                                    |
      | GET    | /v1/onboardingRequests                                                  |
      | GET    | /v1/onboardingRequests/{uuid}                                           |
      | PATCH  | /v1/onboardingRequests/{uuid}                                           |
      | DELETE | /v1/onboardingRequests/{uuid}                                           |
      | POST   | /v1/onboardingRequests/{uuid}/submit                                    |
      | POST   | /v1/onboardingRequests/{uuid}/requestRevision                           |
      | POST   | /v1/onboardingRequests/{uuid}/reject                                    |
      | POST   | /v1/onboardingRequests/{uuid}/approve                                   |
      | POST   | /v1/onboardingRequests/{uuid}/evaluateFaultRules                        |
      | POST   | /v1/onboardingRequests/{uuid}/comments                                  |
      | POST   | /v1/onboardingRequests/{uuid}/documents                                 |
      | PATCH  | /v1/onboardingRequests/{uuid}/documents                                 |
      | GET    | /v1/onboardingRequests/{uuid}/documents/{uuid}                          |
      | DELETE | /v1/onboardingRequests/{uuid}/documents/{uuid}                          |
      | GET    | /v1/onboardingRequests/{uuid}/documents/{uuid}/eidasAttributes          |
      | POST   | /v1/onboardingRequests/{uuid}/documents/{uuid}/eidasAttributes          |
      | GET    | /v1/onboardingRequests/{uuid}/identityAttributes                        |
      | PUT    | /v1/onboardingRequests/{uuid}/identityAttributes                        |
      | GET    | /v1/onboardingProcedureTemplates                                        |
      | POST   | /v1/onboardingProcedureTemplates                                        |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | DELETE | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}/identityAttributes              |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}/identityAttributes              |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}/validationRules                 |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}/validationRules                 |
      | POST   | /v1/onboardingProcedureTemplates/{uuid}/validationRules                 |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}/validationRules/{uuid}          |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}/validationRules/{uuid}          |
      | DELETE | /v1/onboardingProcedureTemplates/{uuid}/validationRules/{uuid}          |
      | GET    | /v1/mimeTypes                                                           |
      | POST   | /v1/mimeTypes                                                           |
      | GET    | /v1/mimeTypes/supported                                                 |
      | GET    | /v1/mimeTypes/{uuid}                                                    |
      | PUT    | /v1/mimeTypes/{uuid}                                                    |
      | DELETE | /v1/mimeTypes/{uuid}                                                    |
      | GET    | /v1/eidasAttributes                                                     |
      | POST   | /tier1/v2/onboardingRequests                                            |
      | GET    | /tier1/v2/user                                                          |
      | DELETE | /tier1/v2/user                                                          |

  @D26 @D5 @D4 @OWASP-02 @SEC-05 @negative
  Scenario Outline: A user with an unrelated role gets 403 on <method> <path>
    When other1 calls the operation <method> "<path>"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | method | path                                                                    |
      | GET    | /v1/onboardingStatus                                                    |
      | GET    | /v1/onboardingRequests                                                  |
      | GET    | /v1/onboardingRequests/{uuid}                                           |
      | PATCH  | /v1/onboardingRequests/{uuid}                                           |
      | DELETE | /v1/onboardingRequests/{uuid}                                           |
      | POST   | /v1/onboardingRequests/{uuid}/submit                                    |
      | POST   | /v1/onboardingRequests/{uuid}/requestRevision                           |
      | POST   | /v1/onboardingRequests/{uuid}/reject                                    |
      | POST   | /v1/onboardingRequests/{uuid}/approve                                   |
      | POST   | /v1/onboardingRequests/{uuid}/evaluateFaultRules                        |
      | POST   | /v1/onboardingRequests/{uuid}/comments                                  |
      | POST   | /v1/onboardingRequests/{uuid}/documents                                 |
      | PATCH  | /v1/onboardingRequests/{uuid}/documents                                 |
      | GET    | /v1/onboardingRequests/{uuid}/documents/{uuid}                          |
      | DELETE | /v1/onboardingRequests/{uuid}/documents/{uuid}                          |
      | GET    | /v1/onboardingRequests/{uuid}/documents/{uuid}/eidasAttributes          |
      | POST   | /v1/onboardingRequests/{uuid}/documents/{uuid}/eidasAttributes          |
      | GET    | /v1/onboardingRequests/{uuid}/identityAttributes                        |
      | PUT    | /v1/onboardingRequests/{uuid}/identityAttributes                        |
      | GET    | /v1/onboardingProcedureTemplates                                        |
      | POST   | /v1/onboardingProcedureTemplates                                        |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | DELETE | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}/identityAttributes              |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}/identityAttributes              |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}/validationRules                 |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}/validationRules                 |
      | POST   | /v1/onboardingProcedureTemplates/{uuid}/validationRules                 |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}/validationRules/{uuid}          |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}/validationRules/{uuid}          |
      | DELETE | /v1/onboardingProcedureTemplates/{uuid}/validationRules/{uuid}          |
      | GET    | /v1/mimeTypes                                                           |
      | POST   | /v1/mimeTypes                                                           |
      | GET    | /v1/mimeTypes/supported                                                 |
      | GET    | /v1/mimeTypes/{uuid}                                                    |
      | PUT    | /v1/mimeTypes/{uuid}                                                    |
      | DELETE | /v1/mimeTypes/{uuid}                                                    |
      | GET    | /v1/eidasAttributes                                                     |
      | POST   | /tier1/v2/onboardingRequests                                            |
      | GET    | /tier1/v2/user                                                          |
      | DELETE | /tier1/v2/user                                                          |

  @D26 @D6 @D5 @OWASP-02 @SEC-05 @negative
  Scenario Outline: An APPLICANT gets 403 on the governance operation <method> <path>
    When applicant1 calls the operation <method> "<path>"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | method | path                                                                    |
      | POST   | /v1/onboardingRequests/{uuid}/requestRevision                           |
      | POST   | /v1/onboardingRequests/{uuid}/reject                                    |
      | POST   | /v1/onboardingRequests/{uuid}/approve                                   |
      | POST   | /v1/onboardingRequests/{uuid}/evaluateFaultRules                        |
      | POST   | /v1/onboardingRequests/{uuid}/documents                                 |
      | GET    | /v1/onboardingRequests/{uuid}/identityAttributes                        |
      | PUT    | /v1/onboardingRequests/{uuid}/identityAttributes                        |
      | POST   | /v1/onboardingProcedureTemplates                                        |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | DELETE | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}/identityAttributes              |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}/identityAttributes              |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}/validationRules                 |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}/validationRules                 |
      | POST   | /v1/onboardingProcedureTemplates/{uuid}/validationRules                 |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}/validationRules/{uuid}          |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}/validationRules/{uuid}          |
      | DELETE | /v1/onboardingProcedureTemplates/{uuid}/validationRules/{uuid}          |
      | GET    | /v1/mimeTypes                                                           |
      | POST   | /v1/mimeTypes                                                           |
      | GET    | /v1/mimeTypes/supported                                                 |
      | GET    | /v1/mimeTypes/{uuid}                                                    |
      | PUT    | /v1/mimeTypes/{uuid}                                                    |
      | DELETE | /v1/mimeTypes/{uuid}                                                    |
      | GET    | /v1/eidasAttributes                                                     |

  @D26 @D14 @D5 @OWASP-02 @SEC-05 @negative
  Scenario Outline: A NOTARY gets 403 on the applicant or template operation <method> <path>
    When notary1 calls the operation <method> "<path>"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | method | path                                                                    |
      | POST   | /v1/onboardingRequests/{uuid}/submit                                    |
      | PATCH  | /v1/onboardingRequests/{uuid}/documents                                 |
      | DELETE | /v1/onboardingRequests/{uuid}/documents/{uuid}                          |
      | POST   | /v1/onboardingRequests/{uuid}/documents/{uuid}/eidasAttributes          |
      | GET    | /v1/onboardingProcedureTemplates                                        |
      | POST   | /v1/onboardingProcedureTemplates                                        |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | PUT    | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | DELETE | /v1/onboardingProcedureTemplates/{uuid}                                 |
      | GET    | /v1/onboardingProcedureTemplates/{uuid}/validationRules                 |
      | POST   | /v1/onboardingProcedureTemplates/{uuid}/validationRules                 |
      | POST   | /v1/mimeTypes                                                           |
      | PUT    | /v1/mimeTypes/{uuid}                                                    |
      | DELETE | /v1/mimeTypes/{uuid}                                                    |
      | GET    | /v1/mimeTypes/supported                                                 |
      | GET    | /v1/eidasAttributes                                                     |
      | POST   | /tier1/v2/onboardingRequests                                            |
      | GET    | /tier1/v2/user                                                          |
      | DELETE | /tier1/v2/user                                                          |

  @D26 @D5 @OWASP-02 @SEC-05 @negative
  Scenario Outline: A template manager gets 403 on the request operation <method> <path>
    When manager1 calls the operation <method> "<path>"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | method | path                                                                    |
      | GET    | /v1/onboardingRequests                                                  |
      | GET    | /v1/onboardingRequests/{uuid}                                           |
      | PATCH  | /v1/onboardingRequests/{uuid}                                           |
      | DELETE | /v1/onboardingRequests/{uuid}                                           |
      | POST   | /v1/onboardingRequests/{uuid}/submit                                    |
      | POST   | /v1/onboardingRequests/{uuid}/approve                                   |
      | POST   | /v1/onboardingRequests/{uuid}/reject                                    |
      | POST   | /v1/onboardingRequests/{uuid}/comments                                  |
      | GET    | /v1/onboardingRequests/{uuid}/documents/{uuid}                          |
      | PUT    | /v1/onboardingRequests/{uuid}/identityAttributes                        |
      | POST   | /tier1/v2/onboardingRequests                                            |
      | DELETE | /tier1/v2/user                                                          |

  @D26 @D28
  Scenario Outline: GET /onboardingStatus is open to <user>
    When <user> sends GET "/v1/onboardingStatus"
    Then the response status is 200
    And the response body is a list of 5 items

    Examples:
      | user       |
      | applicant1 |
      | notary1    |
      | manager1   |

  @D26 @D5 @OWASP-08 @negative
  Scenario Outline: A token that is <kind> answers 401
    When notary1 sends GET "/v1/onboardingRequests" with a token that is <kind>
    Then the response is a problem "authenticationRequired" with status 401

    Examples:
      | kind      |
      | tampered  |
      | unsigned  |
      | malformed |

  @D26 @OWASP-06
  Scenario Outline: Security headers on a <kind> response
    When <user> sends GET "<path>"
    Then the response status is <code>
    And the response header "X-Content-Type-Options" is "nosniff"
    And the response header "Cache-Control" contains "no-store"

    Examples:
      | kind      | user                | path                          | code |
      | success   | notary1             | /v1/onboardingRequests        | 200  |
      | 401       | an anonymous caller | /v1/onboardingRequests        | 401  |
      | 403       | other1              | /v1/onboardingRequests        | 403  |
      | 404       | notary1             | /v1/onboardingRequests/{uuid} | 404  |
