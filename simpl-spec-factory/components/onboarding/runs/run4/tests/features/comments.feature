Feature: Comments on an onboarding request
  The owner applicant comments while the request is IN_PROGRESS, the NOTARY while it is IN_REVIEW (D10). The author
  is the preferred_username of the caller (D77). Comments are plain text, stored as sent (D25).

  @AC_SIMPL-5152_AC1 @AC_SIMPL-5152_AC2 @AC_SIMPL-5152_AC6 @D77 @D10
  Scenario: The applicant adds a comment; it shows with author, content and time
    Given applicant1 has an onboarding request "R1"
    When applicant1 adds the comment "First comment {RID}" to request "R1"
    Then the response status is one of 200, 201
    And request "R1" has the comment "First comment {RID}"
    And the comment "First comment {RID}" on request "R1" has author "applicant1"
    When notary1 reads request "R1"
    Then the list "comments" of the response has an item whose "content" is "First comment {RID}"
    And the response field "comments[0].creationTimestamp" is present

  @AC_SIMPL-5152_AC6 @D77
  Scenario: The newest comment comes first
    Given applicant1 has an onboarding request "R1"
    And applicant1 has added the comment "older {RID}" to request "R1"
    When 1 seconds pass
    And applicant1 adds the comment "newer {RID}" to request "R1"
    And applicant1 reads request "R1"
    Then the response field "comments[0].content" is "newer {RID}"
    And the response field "comments[1].content" is "older {RID}"

  @AC_SIMPL-5152_AC1 @D77 @D10
  Scenario: The NOTARY comments on a request in review
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 adds the comment "Please clarify {RID}" to request "R1"
    Then the response status is one of 200, 201
    And the comment "Please clarify {RID}" on request "R1" has author "notary1"
    When applicant1 reads request "R1"
    Then the list "comments" of the response has an item whose "content" is "Please clarify {RID}"

  @AC_SIMPL-5152_AC4 @D5 @negative
  Scenario: A comment on an unknown or invalid request id answers 404 or 400
    When notary1 sends POST "/v1/onboardingRequests/{UNKNOWN}/comments" with body:
      """
      {"content": "lost {RID}"}
      """
    Then the response status is 404
    And the response is a problem of type "notFound"
    When notary1 sends POST "/v1/onboardingRequests/not-a-uuid/comments" with body:
      """
      {"content": "lost {RID}"}
      """
    Then the response status is one of 400, 404

  @AC_SIMPL-5152_AC5 @D4 @negative
  Scenario Outline: An empty or null comment is refused
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1}/comments" with body:
      """
      <body>
      """
    Then the response status is 400
    And the response is a problem of type "badRequest"
    When applicant1 reads request "R1"
    Then the response field "comments" has 0 items

    Examples:
      | body              |
      | {"content": ""}   |
      | {"content": null} |
      | {}                |
      | null              |

  @AC_SIMPL-5152_AC7 @D6 @OWASP-02 @negative
  Scenario: An applicant cannot comment on a foreign request
    Given applicant1 has an onboarding request "R1"
    When applicant2 adds the comment "foreign {RID}" to request "R1"
    Then the response status is 404
    And request "R1" does not have the comment "foreign {RID}"

  @D10 @negative
  Scenario Outline: The applicant comments only while the request is IN_PROGRESS
    Given applicant1 has an onboarding request "R1" in status <status>
    When applicant1 adds the comment "late {RID}" to request "R1"
    Then the response status is 409
    And the problem detail contains "Operation not permitted"
    And request "R1" does not have the comment "late {RID}"

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @D10 @negative
  Scenario Outline: The NOTARY comments only while the request is IN_REVIEW
    Given applicant1 has an onboarding request "R1" in status <status>
    When notary1 adds the comment "notary late {RID}" to request "R1"
    Then the response status is 409
    And the problem detail contains "Operation not permitted"
    And request "R1" does not have the comment "notary late {RID}"

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D25
  Scenario: A comment with markup is stored as plain text, exactly as sent
    Given applicant1 has an onboarding request "R1"
    When applicant1 adds the comment "<img src=x onerror=alert(1)> & {RID}" to request "R1"
    Then the response status is one of 200, 201
    And request "R1" has the comment "<img src=x onerror=alert(1)> & {RID}"

  @D36 @negative
  Scenario: A comment longer than 5000 characters is refused, 5000 is accepted
    # The 5000 limit is the maxLength of the published OpenAPI (D36: published contract), not a D25 rule.
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends a comment of 5001 characters to request "R1"
    Then the response status is 400
    When applicant1 sends a comment of 5000 characters to request "R1"
    Then the response status is one of 200, 201
