Feature: HTTP contract shared by every operation (D120, D142, D143, D153)

  Background:
    Given I am "operator1"

  @D153 @negative
  Scenario: no token on an unknown path gives 401 first
    Given I am not authenticated
    When I call GET "/v1/participants/3f1e0c52-8a6b-4d39-9f0e-0d2b8f5a7c11/nothing-here"
    Then the answer is 401 with problem type "authenticationRequired"

  @D153 @negative
  Scenario: without IATTR_M an undeclared method gives 403 before 405
    Given I am "notary1"
    And participant P is ACTIVE
    When I call DELETE "/v1/participants/{P}/offboardings"
    Then the answer is 403 with problem type "accessDenied"

  @D153 @D142 @negative
  Scenario: an unknown path gives 404 in the D4 form
    When I call GET "/v1/participants/3f1e0c52-8a6b-4d39-9f0e-0d2b8f5a7c11/nothing-here"
    Then the answer is 404 in the D4 problem form

  @D153 @D142 @negative
  Scenario: an undeclared method with a body of another type gives 405 before 415
    Given participant P is ACTIVE
    When I call PUT "/v1/participants/{P}/offboardings" with the content type "text/plain" and the body
      """
      reason
      """
    Then the answer is 405 with problem type "methodNotAllowed"
    And the Allow header lists "POST"

  @D153 @D120 @negative
  Scenario: a large body of another type gives 415 before 413
    Given participant P is ACTIVE
    When I off-board P with a body of 20000 bytes sent as "text/plain"
    Then the answer is 415 with problem type "unsupportedMediaType"
    And the Offboarding service made no call for P

  @D153 @negative
  Scenario: a large JSON body for a malformed participant id gives 413 before 400
    When I call POST "/v1/participants/not-a-uuid/offboardings" with a JSON body of 17000 bytes
    Then the answer is 413 with problem type "payloadTooLarge"

  @D153 @D120 @negative
  Scenario: a body of another type for a malformed participant id gives 415 before 400
    When I call POST "/v1/participants/not-a-uuid/offboardings" with the content type "application/xml" and the body
      """
      <reason>Participant asked to leave, case GA-2026-114.</reason>
      """
    Then the answer is 415 with problem type "unsupportedMediaType"

  @D120 @negative
  Scenario: a request without body and without content type gives 400 naming the missing reason
    Given participant P is ACTIVE
    When I off-board P with no body and no content type
    Then the answer is 400 with problem type "invalidInput"
    And the problem detail mentions "reason"
    And the Offboarding service made no call for P

  @D120 @negative
  Scenario: a JSON request without body gives 400
    Given participant P is ACTIVE
    When I off-board P with no body
    Then the answer is 400 with problem type "invalidInput"
    And the Offboarding service made no call for P

  @D120 @negative
  Scenario Outline: a JSON body that is not valid JSON or fails the schema gives 400
    Given participant P is ACTIVE
    When I off-board P with the JSON body
      """
      <body>
      """
    Then the answer is 400 with problem type "invalidInput"
    And the Offboarding service made no call for P

    Examples:
      | body                                                       |
      | {"reason": "Participant asked to leave, case GA-2026-114." |
      | {"reason": 12345678901234567890123}                        |
      | ["Participant asked to leave, case GA-2026-114."]          |

  @D120 @negative
  Scenario: the JSON body null gives 400
    Given participant P is ACTIVE
    When I off-board P with the JSON body null
    Then the answer is 400 with problem type "invalidInput"

  @D120 @negative
  Scenario: a multipart type without boundary gives 415, never 500
    Given participant P is ACTIVE
    When I off-board P with the content type "multipart/form-data" and the body
      """
      reason=Participant asked to leave, case GA-2026-114.
      """
    Then the answer is 415 with problem type "unsupportedMediaType"

  @D142 @D153 @negative
  Scenario Outline: every undeclared method on a declared path gives 405 with the declared methods in Allow
    Given participant P is ACTIVE
    When I call <method> "<path>"
    Then the answer is 405 with problem type "methodNotAllowed"
    And the Allow header lists "<allow>"

    Examples:
      | method   | path                                                                                         | allow     |
      | GET      | /v1/participants/{P}/offboardings                                                            | POST      |
      | TRACE    | /v1/participants/{P}/offboardings                                                            | POST      |
      | PROPFIND | /v1/participants/{P}/offboardings                                                            | POST      |
      | QUERY    | /v1/participants/{P}/offboardings                                                            | POST      |
      | DELETE   | /v1/participants/{P}/offboardings/3f1e0c52-8a6b-4d39-9f0e-0d2b8f5a7c11                       | GET       |
      | DELETE   | /v1/participants/{P}/forcedOffboardingRequests                                               | GET, POST |
      | GET      | /v1/participants/{P}/forcedOffboardingRequests/3f1e0c52-8a6b-4d39-9f0e-0d2b8f5a7c11/confirmation | POST   |
      | PUT      | /v1/participants/{P}/forcedOffboardingRequests/3f1e0c52-8a6b-4d39-9f0e-0d2b8f5a7c11/cancellation | POST   |

  @D143
  Scenario: an undeclared query parameter is ignored
    Given participant P is ACTIVE
    When I call GET "/v1/participants/{P}/forcedOffboardingRequests?colour=blue"
    Then the answer is 200

  @D143 @negative
  Scenario Outline: a malformed query string or a wrong value of a declared parameter gives 400, never 500
    Given participant P is ACTIVE
    When I call GET "/v1/participants/{P}/forcedOffboardingRequests" with the raw query "<query>"
    Then the answer is 400 with problem type "invalidInput"

    Examples:
      | query            |
      | states=%zz       |
      | states=%C3%28    |
      | =PENDING         |
      | states=SOMETHING |
