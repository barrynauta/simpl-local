@crosscutting
Feature: Error format, order of checks, content negotiation, limits and unknown methods
  Decisions D4 (one problem format), D5 (the first failing check answers), D31 (unknown body
  properties), D36 (not-built operations), D62 (405), D16 and D64 (paging), Q3 (limits).

  # ---- order of checks (D5) ------------------------------------------------------------

  @D5 @D4 @D26 @negative
  Scenario: No token wins over an invalid path id
    When an anonymous caller sends GET "/v1/onboardingRequests/not-a-uuid"
    Then the response is a problem "authenticationRequired" with status 401

  @D5 @D4 @Q3 @NFR-04 @negative
  Scenario: No token wins over a body that is too large
    When an anonymous caller sends POST "/v1/mimeTypes" with a body of 16777216 bytes
    Then the response is a problem "authenticationRequired" with status 401

  @D5 @D4 @D26 @negative
  Scenario: A missing role wins over an invalid body
    When other1 sends POST "/v1/mimeTypes" with body
      """
      {"bogus-{RID}": true}
      """
    Then the response is a problem "accessDenied" with status 403

  @D5 @D4 @Q3 @NFR-04 @negative
  Scenario: A missing role wins over a body that is too large
    When other1 sends POST "/v1/mimeTypes" with a body of 16777216 bytes
    Then the response is a problem "accessDenied" with status 403

  @D5 @D4 @Q3 @NFR-04 @BLG-err-problem @negative
  Scenario: A body above 15 MiB answers 413
    When manager1 sends POST "/v1/mimeTypes" with a body of 16777216 bytes
    Then the response is a problem "payloadTooLarge" with status 413

  @D5 @D4 @API-38 @negative
  Scenario: A body without Content-Type application/json answers 415
    When manager1 sends POST "/v1/mimeTypes" with raw body "value=text/x-{RID}" and content type "text/plain"
    Then the response is a problem "unsupportedMediaType" with status 415

  @D5 @D4 @API-38 @API-37 @negative
  Scenario: 415 wins over 406
    When manager1 calls the operation POST "/v1/mimeTypes" with content type "text/plain", accept "text/html" and body
      """
      value=text/x-test
      """
    Then the response is a problem "unsupportedMediaType" with status 415

  @D5 @D4 @API-37 @negative
  Scenario: An Accept header that allows neither JSON nor problem JSON answers 406
    When notary1 sends GET "/v1/onboardingRequests" with header "Accept" set to "text/html"
    Then the response is a problem "notAcceptable" with status 406

  @D5 @D4 @API-37 @negative
  Scenario: 406 wins over an invalid body
    When manager1 calls the operation POST "/v1/mimeTypes" with content type "application/json", accept "image/png" and body
      """
      {"bogus-{RID}": true}
      """
    Then the response is a problem "notAcceptable" with status 406

  @D5 @API-37
  Scenario Outline: The Accept header "<accept>" is fine
    When notary1 sends GET "/v1/onboardingRequests" with header "Accept" set to "<accept>"
    Then the response status is 200

    Examples:
      | accept                   |
      | */*                      |
      | application/json         |
      | application/problem+json, application/json |

  @D5 @D4 @negative
  Scenario: A path id that is not a UUID answers 400 before the lookup
    When notary1 sends GET "/v1/onboardingRequests/not-a-uuid"
    Then the response is a problem "invalidInput" with status 400

  @D5 @D4 @negative
  Scenario: An unknown path id answers 404
    When notary1 sends GET "/v1/onboardingRequests/{uuid}"
    Then the response is a problem "resourceNotFound" with status 404

  @D5 @D4 @negative
  Scenario: A body that is not JSON answers 400
    When manager1 sends POST "/v1/mimeTypes" with raw body "{not json" and content type "application/json"
    Then the response is a problem "invalidInput" with status 400

  @D5 @D4 @negative
  Scenario: A malformed query parameter answers 400
    When notary1 sends GET "/v1/onboardingRequests?page=abc"
    Then the response is a problem "invalidInput" with status 400

  @D5 @D4 @D7 @negative
  Scenario: An invalid body wins over a wrong status
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      {"rejectionCause": ""}
      """
    Then the response is a problem "invalidInput" with status 400

  @D5 @D4 @D7 @negative
  Scenario: An unknown request id wins over a wrong status
    When notary1 sends POST "/v1/onboardingRequests/{uuid}/approve"
    Then the response is a problem "resourceNotFound" with status 404

  # ---- unknown and server-owned properties (D31) ---------------------------------------

  @D31 @D4 @BLG-req-valid @OWA-API3 @negative
  Scenario: An unknown property in the reject body answers 400 and nothing changes
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      {"rejectionCause": "Rejected {RID}", "bogus": 1}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" has status "IN_REVIEW"

  @D31 @D4 @OWA-API3 @negative
  Scenario: An unknown property in the comment body answers 400 and no comment is stored
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "Comment {RID}", "bogus": true}
      """
    Then the response is a problem "invalidInput" with status 400
    When applicant1 sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response field "comments" has 0 items

  @D31 @D77 @OWA-API3
  Scenario: Server-owned properties in the comment body are ignored
    Given applicant1 has an onboarding request "R1"
    And the value "SENT_ID" is a random UUID
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"id": "{SENT_ID}", "author": "someone-else", "content": "Comment {RID}",
       "creationTimestamp": "2000-01-01T00:00:00Z"}
      """
    Then the response status is 200
    When applicant1 sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response field "comments.0.content" is "Comment {RID}"
    And the response field "comments.0.author" is "applicant1"
    And the response field "comments.0.id" is not "{SENT_ID}"

  # Decided by D6 and D14 (no password property), not D18 (review SR-45)
  @D31 @D14 @D6 @OWA-API3 @negative
  Scenario: The applicant password is never returned
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response status is 200
    And the response field "applicant.password" is absent

  # ---- not-built operations and 405 (D36, D62) -----------------------------------------

  @D36 @D28 @D62 @negative
  Scenario: setLabel is not built
    When manager1 sends PATCH "/v1/onboardingStatus/{uuid}?label=X"
    Then the response is a problem "resourceNotFound" with status 404

  @D36 @D26 @D62 @negative
  Scenario: GET /user/onboardingData is not built
    When applicant1 sends GET "/v1/user/onboardingData"
    Then the response is a problem "resourceNotFound" with status 404

  @D62 @D4 @BLG-meth-http @negative
  Scenario Outline: A method the contract does not declare answers 405 on <path>
    When <user> sends <method> "<path>"
    Then the response is a problem "methodNotAllowed" with status 405
    And the response header "Allow" lists the methods "<allowed>"

    Examples:
      | user     | method | path                                       | allowed             |
      | manager1 | PUT    | /v1/participantTypes                       | GET                 |
      | manager1 | DELETE | /v1/onboardingStatus                       | GET                 |
      | notary1  | POST   | /v1/onboardingRequests/{uuid}              | GET, PATCH, DELETE  |
      | notary1  | DELETE | /v1/onboardingRequests                     | GET                 |
      | manager1 | PATCH  | /v1/mimeTypes/{uuid}                       | GET, PUT, DELETE    |
      | manager1 | DELETE | /v1/eidasAttributes                        | GET                 |
      | notary1  | GET    | /v1/onboardingRequests/{uuid}/approve      | POST                |
      | manager1 | PATCH  | /v1/onboardingProcedureTemplates           | GET, POST           |
      | other1   | POST   | /v1/info/version                           | GET                 |

  @D62 @D36 @negative
  Scenario Outline: Other methods on a not-built path answer 405
    When <user> sends <method> "<path>"
    Then the response is a problem "methodNotAllowed" with status 405

    Examples:
      | user       | method | path                         |
      | applicant1 | POST   | /v1/user/onboardingData      |
      | manager1   | GET    | /v1/onboardingStatus/{uuid}  |

  # ---- paging (D16, D64) ---------------------------------------------------------------

  @D16 @NFR-04 @BLG-col-paging @negative
  Scenario Outline: Page size <size> on <path> answers 400
    When <user> sends GET "<path>?size=<size>"
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | user     | path                   | size |
      | notary1  | /v1/onboardingRequests | 0    |
      | notary1  | /v1/onboardingRequests | 101  |
      | manager1 | /v1/mimeTypes          | 0    |
      | manager1 | /v1/mimeTypes          | 101  |

  @D16 @NFR-04 @BLG-col-paging
  Scenario Outline: Page size 100 on <path> is accepted and the default is 10
    When <user> sends GET "<path>?size=100"
    Then the response status is 200
    And the response field "page.size" is "100"
    When <user> sends GET "<path>"
    Then the response status is 200
    And the response field "page.size" is "10"
    And the response field "content" has at most 10 items

    Examples:
      | user     | path                   |
      | notary1  | /v1/onboardingRequests |
      | manager1 | /v1/mimeTypes          |

  @D64 @D16 @BLG-col-paging
  Scenario Outline: A page past the last one on <path> is an empty 200 with the real totals
    Given applicant1 has an onboarding request "R1"
    When <user> sends GET "<path>?page=100000&size=10"
    Then the response status is 200
    And the response field "content" has 0 items
    And the response field "page.totalElements" is present
    And the response field "page.totalPages" is present

    Examples:
      | user     | path                   |
      | notary1  | /v1/onboardingRequests |
      | manager1 | /v1/mimeTypes          |

  @D16 @D64 @BLG-col-paging
  Scenario: The totals of a page past the end are those of the first page
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends GET "/v1/onboardingRequests?page=0&size=10"
    And I save the response field "page.totalElements" as "TOTAL"
    And applicant1 sends GET "/v1/onboardingRequests?page=999&size=10"
    Then the response status is 200
    And the response field "content" has 0 items
    And the response field "page.totalElements" is "{TOTAL}"

  @D16 @negative
  Scenario: A negative page number answers 400
    When notary1 sends GET "/v1/onboardingRequests?page=-1"
    Then the response is a problem "invalidInput" with status 400

  # ---- reference lists (D28, D33) ------------------------------------------------------

  @D28 @DDD-04
  Scenario Outline: The status list holds <value> with the label '<label>'
    When manager1 sends GET "/v1/onboardingStatus"
    Then the response status is 200
    And the response list "" has an item with "value" equal to "<value>"
    And the response list "" has an item with "label" equal to "<label>"
    And every item of the response list "" has the field "id"

    Examples:
      | value       | label       |
      | IN_PROGRESS | In progress |
      | EVALUATING  | Evaluating  |
      | IN_REVIEW   | In review   |
      | APPROVED    | Approved    |
      | REJECTED    | Rejected    |

  @D28
  Scenario: The status ids are stable
    When manager1 sends GET "/v1/onboardingStatus"
    And I save the response as "FIRST"
    And notary1 sends GET "/v1/onboardingStatus"
    Then the response field "" equals JSON {FIRST}

  @D33 @DDD-04
  Scenario Outline: The participant type list holds <value> with the label '<label>'
    When applicant1 sends GET "/v1/participantTypes"
    Then the response status is 200
    And the response body is a list of 4 items
    And the response list "" has an item with "value" equal to "<value>"
    And the response list "" has an item with "label" equal to "<label>"

    Examples:
      | value                   | label                   |
      | CONSUMER                | Consumer                |
      | DATA_PROVIDER           | Data Provider           |
      | INFRASTRUCTURE_PROVIDER | Infrastructure Provider |
      | APPLICATION_PROVIDER    | Application Provider    |

  # ---- content type of bodies (API-36) -------------------------------------------------

  @D4 @API-36
  Scenario: Responses with a JSON body carry a JSON Content-Type
    When notary1 sends GET "/v1/onboardingRequests"
    Then the response status is 200
    And the response content type is "application/json"

  @D4 @API-36 @API-44 @BLG-err-sanit @negative
  Scenario: Client errors are 4xx problems that leak nothing
    When manager1 sends POST "/v1/mimeTypes" with raw body "[[[[" and content type "application/json"
    Then the response is a problem "invalidInput" with status 400
    And the response body does not contain "Exception"
    And the response body does not contain "Jackson"

  @D4 @BLG-err-problem @negative
  Scenario: Each problem has a new instance and the fixed title of its type
    When an anonymous caller sends GET "/v1/onboardingRequests"
    Then the response is a problem "authenticationRequired" with status 401
    And I save the response field "instance" as "I1"
    And I save the response field "title" as "T1"
    When an anonymous caller sends GET "/v1/mimeTypes"
    Then the response is a problem "authenticationRequired" with status 401
    And the response field "instance" is not "{I1}"
    And the response field "title" is "{T1}"
