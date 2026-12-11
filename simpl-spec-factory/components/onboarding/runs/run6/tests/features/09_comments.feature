@comments
Feature: Comments on an onboarding request

  POST /v1/onboardingRequests/{id}/comments with {content}. Applicant (owner) comments in IN_PROGRESS,
  NOTARY in IN_REVIEW; any other status answers 409 'Operation not permitted' (D10).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-5152_AC1 @AC_SIMPL-5152_AC2 @D10 @D77
  Scenario: The applicant adds a comment to their request in progress
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the body
      """
      {"content": "Applicant comment {RID}"}
      """
    Then the response status is 200
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response list "comments" has an item with "content" "Applicant comment {RID}" and "author" "applicant1"

  @AC_SIMPL-5152_AC1 @AC_SIMPL-5152_AC6 @D10 @D77
  Scenario: The NOTARY adds a comment to a request in review; author, timestamp and order are set
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has added the comment "First {RID}" to "R1"
    And 1 seconds have passed
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the body
      """
      {"content": "Second {RID}"}
      """
    Then the response status is 200
    When "applicant1" sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response field "comments[0].content" is "Second {RID}"
    And the response field "comments[0].author" is "notary1"
    And the response field "comments[0].creationTimestamp" is present
    And the response field "comments[1].content" is "First {RID}"
    And the response list "comments" is sorted by "creationTimestamp" descending

  @AC_SIMPL-5152_AC4 @D5 @negative
  Scenario: A comment on an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/comments" with the body
      """
      {"content": "Lost {RID}"}
      """
    Then the response is a problem "notFound" with status 404

  @AC_SIMPL-5152_AC5 @D5 @negative
  Scenario Outline: A comment with <case> answers 400 saying the comment is required
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the body
      """
      <body>
      """
    Then the response is a problem "badRequest" with status 400
    And the response body mentions "content"
    And the request "R1" field "comments" is "[]"

    Examples:
      | case            | body                |
      | an empty text   | {"content": ""}     |
      | a null text     | {"content": null}   |
      | no text         | {}                  |

  @D5 @negative @OWA-API3
  Scenario: A comment longer than 5000 characters answers 400
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the body
      """
      {"content": "{STR:5001:c}"}
      """
    Then the response is a problem "badRequest" with status 400

  @D10 @negative
  Scenario Outline: The applicant cannot comment in status <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the body
      """
      {"content": "Too late {RID}"}
      """
    Then the response is a problem "conflict" with status 409
    And the problem title or detail contains "Operation not permitted"

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @D10 @negative
  Scenario Outline: The NOTARY cannot comment in status <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the body
      """
      {"content": "Not now {RID}"}
      """
    Then the response is a problem "conflict" with status 409
    And the problem title or detail contains "Operation not permitted"

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D10 @D25 @OWA-API8
  Scenario: Markup in a comment is stored and returned as text
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the body
      """
      {"content": "<script>alert(1)</script> {RID}"}
      """
    Then the response status is 200
    And the request "R1" field "comments[0].content" is "<script>alert(1)</script> {RID}"

  @D25
  Scenario: A comment keeps its newlines and tabs
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the body
      """
      {"content": "Line one {RID}\nLine two\tindented"}
      """
    Then the response status is 200
    And the request "R1" field "comments[0].content" contains "Line two"

  @D25
  Scenario: A comment with a control character is stored as sent (D25 amended: nothing refused)
    Given "applicant1" has an onboarding request "R1"
    And the body saved as "B" is
      """
      {"content": "Bell \u0007 {RID}"}
      """
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the saved body "B"
    Then the response status is 200
    And the request "R1" field "comments[0].content" is the field "content" of the saved body "B"
