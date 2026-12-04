Feature: Comments on an onboarding request
  POST /v1/onboardingRequests/{id}/comments (SIMPL-5152, D10, D16, D25, D6). The
  APPLICANT comments only in IN_PROGRESS, the NOTARY only in IN_REVIEW (D10).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  @AC_SIMPL-5152_AC1 @AC_SIMPL-5152_AC2 @D10
  Scenario: The APPLICANT comments on its own request IN_PROGRESS
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Question from the applicant {RID}"}
      """
    Then the response status is 200
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response list "comments" contains an item with "content" equal to "Question from the applicant {RID}"

  @AC_SIMPL-5152_AC1 @AC_SIMPL-5152_AC2 @D10
  Scenario: The NOTARY comments on a request IN_REVIEW
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Remark from the notary {RID}"}
      """
    Then the response status is 200
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response list "comments" contains an item with "content" equal to "Remark from the notary {RID}"

  @AC_SIMPL-5152_AC6 @D10
  Scenario: A comment carries the author, a timestamp and the content, newest first
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has added the comment "First {RID}"
    And 1 seconds have passed
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Second {RID}"}
      """
    Then the response status is 200
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "comments[0].content" is "Second {RID}"
    And the response field "comments[1].content" is "First {RID}"
    And the response field "comments[0].author" is "{USERNAME:applicant1}"
    And the response field "comments[0].creationTimestamp" is present
    And the response list "comments" is sorted by "creationTimestamp" descending

  @AC_SIMPL-5152_AC3 @D26 @OWASP-02 @negative
  Scenario Outline: A user without NOTARY or APPLICANT cannot comment
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "<user>" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Not allowed {RID}"}
      """
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user     |
      | manager1 |
      | other1   |

  @AC_SIMPL-5152_AC4 @D5 @negative
  Scenario: Commenting on an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UNKNOWN}/comments" with body:
      """
      {"content": "Nowhere {RID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-5152_AC4 @D5 @negative
  Scenario: Commenting on a request id that is not a UUID answers 400
    When "notary1" sends POST "/v1/onboardingRequests/abc/comments" with body:
      """
      {"content": "Nowhere {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-5152_AC5 @D16 @D25 @negative
  Scenario Outline: An empty, null or too long comment answers 400 and is not stored
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "comments" has 0 items

    Examples:
      | body                          |
      | {"content": ""}               |
      | {"content": null}             |
      | {}                            |
      | {"content": "{LONG:5001}"}    |

  @AC_SIMPL-5152_AC5 @D5 @negative
  Scenario: A JSON null body for a comment answers 400
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with a JSON null body
    Then the response is a problem "invalidInput" with status 400

  @D16
  Scenario: A comment of exactly 5000 characters is accepted (D16)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "{LONG:5000}"}
      """
    Then the response status is 200

  @D25 @OWASP-04 @negative
  Scenario Outline: Control characters other than newline and tab answer 400 (D25)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Bad <char> {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | char   |
      | \u0000 |
      | \u0007 |
      | \u001b |
      | \u007f |

  @D25
  Scenario: Newlines, tabs and markup are kept as plain text (D25)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Line one\n\tLine two <b>bold</b> {RID}"}
      """
    Then the response status is 200
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "comments[0].content" contains "Line two <b>bold</b> {RID}"

  @AC_SIMPL-5152_AC7 @D6 @OWASP-02 @negative
  Scenario: An APPLICANT cannot comment on another applicant's request (D6 replaces 403)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant2" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Intruder {RID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "comments" has 0 items

  @D10 @D7 @negative
  Scenario Outline: The APPLICANT comments only while the request is IN_PROGRESS (D10)
    Given "applicant1" has an onboarding request in status "<status>"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Late {RID}"}
      """
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"

    Examples:
      | status     |
      | EVALUATING |
      | IN_REVIEW  |
      | APPROVED   |
      | REJECTED   |

  @D10 @D7 @negative
  Scenario Outline: The NOTARY comments only while the request is IN_REVIEW (D10)
    Given "applicant1" has an onboarding request in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Out of turn {RID}"}
      """
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"

    Examples:
      | status      |
      | EVALUATING  |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D31 @OWA-API3
  Scenario: A client cannot set the author of a comment (D31)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Spoof {RID}", "author": "notary1"}
      """
    Then the response status is 200
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "comments[0].author" is "{USERNAME:applicant1}"

  @D61
  Scenario: Comments added at the same time all succeed (D61)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" adds 8 comments to the onboarding request at the same time
    Then every one of the parallel calls answered 200
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "comments" has 8 items
