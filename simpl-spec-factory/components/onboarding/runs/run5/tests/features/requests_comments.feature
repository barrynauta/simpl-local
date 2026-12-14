Feature: Comments on an onboarding request
  POST /v1/onboardingRequests/{id}/comments (SIMPL-5152; D1 maps the legacy PATCH path). The applicant (owner)
  comments only in IN_PROGRESS, the NOTARY only in IN_REVIEW; any other status answers 409 'Operation not
  permitted' (D10). The author is the commenter's preferred_username (D77). Comments are listed newest first.

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  @AC_SIMPL-5152_AC1 @AC_SIMPL-5152_AC2 @AC_SIMPL-5152_AC6 @D10 @D77
  Scenario: The applicant adds a comment to its request in progress
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" adds the comment "Question from the applicant {RID}" to "R1"
    Then the response status is 200
    When "applicant1" reads "R1"
    Then the response list "comments" has 1 item
    And the response field "comments[0].content" is "Question from the applicant {RID}"
    And the response field "comments[0].author" is "applicant1"
    And the response field "comments[0].creationTimestamp" is a timestamp within 120 seconds of now
    When "notary1" reads "R1"
    Then the response list "comments" has an item with "content" "Question from the applicant {RID}"

  @AC_SIMPL-5152_AC1 @AC_SIMPL-5152_AC2 @AC_SIMPL-5152_AC6 @D10 @D77
  Scenario: The NOTARY adds a comment to a request in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" adds the comment "Remark from the notary {RID}" to "R1"
    Then the response status is 200
    When "applicant1" reads "R1"
    Then the response list "comments" has an item with "content" "Remark from the notary {RID}"
    And the response field "comments[0].author" is "notary1"
    And the response field "comments[0].creationTimestamp" is a timestamp within 120 seconds of now

  @AC_SIMPL-5152_AC6 @D77
  Scenario: Comments are listed newest first
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has added the comment "First {RID}" to "R1"
    And 1 second has passed
    And "applicant1" has added the comment "Second {RID}" to "R1"
    When "applicant1" reads "R1"
    Then the response list "comments" has 2 items
    And the response field "comments[0].content" is "Second {RID}"
    And the response field "comments[1].content" is "First {RID}"
    And the response list "comments" is sorted by "creationTimestamp" descending

  @D25
  Scenario: A comment is stored as plain text, as sent
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the body
      """
      {"content": "<b>bold</b> & {RID}"}
      """
    Then the response status is 200
    When "applicant1" reads "R1"
    Then the response field "comments[0].content" is "<b>bold</b> & {RID}"

  @AC_SIMPL-5152_AC3 @D26 @SEC-05 @negative
  Scenario Outline: <user>, who may not comment, gets 403 and no comment is stored
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "<user>" adds the comment "Not allowed {RID}" to "R1"
    Then the gateway refuses the call with status 403
    When "notary1" reads "R1"
    Then the response list "comments" has no item with "content" "Not allowed {RID}"

    Examples:
      | user     |
      | other1   |
      | manager1 |

  @AC_SIMPL-5152_AC4 @D5 @negative
  Scenario Outline: A comment on an unknown request answers 404 (<user>)
    When "<user>" sends POST "/v1/onboardingRequests/{UUID}/comments" with the body
      """
      {"content": "To nowhere {RID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @AC_SIMPL-5152_AC5 @OWT-A05 @negative
  Scenario Outline: An empty or missing comment (<body>) answers 400 and nothing is stored
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    When "applicant1" reads "R1"
    Then the response list "comments" is empty

    Examples:
      | body               |
      | {"content": ""}    |
      | {"content": null}  |
      | {}                 |

  @AC_SIMPL-5152_AC5 @negative
  Scenario: A JSON null body answers 400 and nothing is stored
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1.id}/comments" with the JSON null body
    Then the response is a problem "invalidInput" with status 400
    When "applicant1" reads "R1"
    Then the response list "comments" is empty

  @AC_SIMPL-5152_AC7 @D6 @OWASP-02 @negative
  Scenario: The applicant comments on someone else's request and gets 404
    # SIMPL-5152/AC7 says 403; D6 replaces it with 404 so that existence is never revealed.
    Given "applicant2" has an onboarding request "R1"
    When "applicant1" adds the comment "Intruder {RID}" to "R1"
    Then the response is a problem "resourceNotFound" with status 404
    When "notary1" reads "R1"
    Then the response list "comments" has no item with "content" "Intruder {RID}"

  @D10 @negative
  Scenario Outline: The applicant cannot comment while the request is <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" adds the comment "Too late {RID}" to "R1"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    When "notary1" reads "R1"
    Then the response list "comments" has no item with "content" "Too late {RID}"

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @D10 @negative
  Scenario Outline: The NOTARY cannot comment while the request is <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" adds the comment "Wrong time {RID}" to "R1"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    When "notary1" reads "R1"
    Then the response list "comments" has no item with "content" "Wrong time {RID}"

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |
