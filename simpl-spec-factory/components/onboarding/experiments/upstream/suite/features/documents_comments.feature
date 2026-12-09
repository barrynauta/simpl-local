@area-documents
Feature: Comments on an onboarding request
  The applicant (owner) comments while the request is IN_PROGRESS and the NOTARY while it is
  IN_REVIEW (D10). Comments are plain text (D25), the author is the commenter's username (D77)
  and the list shows the newest comment first.

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"

  @AC_SIMPL-5152_AC1 @AC_SIMPL-5152_AC2 @D1 @D10
  Scenario: The applicant adds a comment to its request in progress
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "Applicant comment {RID}"}
      """
    Then the response status is 200
    And the request "R1" field "comments.0.content" is "Applicant comment {RID}"

  @AC_SIMPL-5152_AC1 @AC_SIMPL-5152_AC2 @D10
  Scenario: The NOTARY adds a comment to a request in review
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "Notary comment {RID}"}
      """
    Then the response status is 200
    When applicant1 sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response status is 200
    And the response list "comments" has an item with "content" equal to "Notary comment {RID}"

  @AC_SIMPL-5152_AC6 @D77
  Scenario: A new comment carries the author's username, its content and the current time, newest first
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "first {RID}"}
      """
    Then the response status is 200
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "second {RID}"}
      """
    Then the response status is 200
    And the request "R1" field "comments.0.content" is "second {RID}"
    And the request "R1" field "comments.1.content" is "first {RID}"
    And the request "R1" field "comments.0.author" is "applicant1"
    And the comment number 0 of "R1" was created within 120 seconds of now

  @D77 @D31 @OWA-API3
  Scenario: The author is the NOTARY's username and an author sent in the body is ignored
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "author check {RID}", "author": "somebody-else"}
      """
    Then the response status is 200
    And the request "R1" field "comments.0.author" is "notary1"

  @AC_SIMPL-5152_AC3 @D26 @D5 @OWASP-02 @negative
  Scenario Outline: A user without the APPLICANT or NOTARY role cannot add a comment
    Given applicant1 has an onboarding request "R1"
    When <user> sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "not allowed {RID}"}
      """
    Then the response is a problem "accessDenied" with status 403
    And the request "R1" holds 0 comments

    Examples:
      | user     |
      | other1   |
      | manager1 |

  # D5 step 1 and D26 decide this case: no token answers 401 before the role check (review SR-45)
  @AC_SIMPL-5152_AC3 @D5 @D26 @OWASP-08 @negative
  Scenario: A call without a token cannot add a comment
    Given applicant1 has an onboarding request "R1"
    When an anonymous caller sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "anonymous {RID}"}
      """
    Then the response is a problem "authenticationRequired" with status 401
    And the request "R1" holds 0 comments

  @AC_SIMPL-5152_AC4 @D5 @negative
  Scenario: A comment on an unknown request answers 404
    Given the value "UNKNOWN" is a random UUID
    When notary1 sends POST "/v1/onboardingRequests/{UNKNOWN}/comments" with body
      """
      {"content": "nobody home {RID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-5152_AC4 @D5 @negative
  Scenario: A comment on a request id that is not a UUID answers 400
    When notary1 sends POST "/v1/onboardingRequests/not-a-uuid/comments" with body
      """
      {"content": "bad id {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-5152_AC5 @D16 @NFR-04 @negative
  Scenario Outline: An empty or missing comment is refused and nothing is stored
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 0 comments

    Examples:
      | body              |
      | {"content": ""}   |
      | {"content": null} |
      | {}                |

  @AC_SIMPL-5152_AC5 @negative
  Scenario: A null comment body is refused
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with a JSON null body
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 0 comments

  @AC_SIMPL-5152_AC7 @D6 @OWASP-02 @negative
  Scenario: An applicant cannot comment on another applicant's request
    Given applicant2 has an onboarding request "R2"
    When applicant1 sends POST "/v1/onboardingRequests/{R2.id}/comments" with body
      """
      {"content": "intruder {RID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404
    And the request "R2" holds 0 comments

  @D16 @Q3 @NFR-04
  Scenario: A comment of 5000 characters is accepted
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "{repeat:c:5000}"}
      """
    Then the response status is 200
    And the request "R1" holds 1 comments

  @D16 @Q3 @NFR-04 @negative
  Scenario: A comment of 5001 characters is refused
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "{repeat:c:5001}"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 0 comments

  @D25
  Scenario: Newlines, tabs and markup are kept as plain text
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "line one\nline\ttwo <b>bold</b> <script>x</script> {RID}"}
      """
    Then the response status is 200
    When applicant1 sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response field "comments.0.content" equals JSON "line one\nline\ttwo <b>bold</b> <script>x</script> {RID}"

  @D25 @negative
  Scenario Outline: A comment with a control character other than newline and tab is refused
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "bad <char> {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 0 comments

    Examples:
      | char   |
      | \u0007 |
      | \u0000 |
      | \u001b |
      | \r     |

  @D31 @negative
  Scenario: A comment body with an unknown property is refused
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "extra {RID}", "colour": "red"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 0 comments

  @D10 @D7 @negative
  Scenario Outline: The applicant cannot comment outside IN_PROGRESS
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "late comment {RID}"}
      """
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the request "R1" holds 0 comments

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @D10 @D7 @negative
  Scenario Outline: The NOTARY cannot comment outside IN_REVIEW
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "notary late comment {RID}"}
      """
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the request "R1" holds 0 comments

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D61
  Scenario: Concurrent comments on one request all succeed
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends 6 concurrent comment or document calls POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "concurrent #N# {RID}"}
      """
    Then every concurrent comment or document call answered 200
    And the request "R1" holds 6 comments
