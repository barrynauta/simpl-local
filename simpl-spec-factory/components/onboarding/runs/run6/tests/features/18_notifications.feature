@notifications
Feature: E-mail notifications (D20)

  Mails go through Apprise to Mailpit. The NOTARY gets "<organisation> - Onboarding Request Ready for Review"
  on every move to IN_REVIEW; the applicant gets a mail on APPROVED, REJECTED (with the cause), revision
  requested and returned for correction. The body carries the organisation and the status label (D28).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-19832_AC1 @D20
  Scenario: The notaries are told when a submitted request is ready for review
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then every notary receives a mail with the subject "{ORG:R1} - Onboarding Request Ready for Review"
    And the mail mentions "{ORG:R1}"

  @AC_SIMPL-19832_AC1 @D20 @D8
  Scenario: The notaries are told after a rule evaluation ends in IN_REVIEW
    Given the validation service answers "SUCCESS" for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v"}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And every notary receives a mail with the subject "{ORG:R1} - Onboarding Request Ready for Review"

  @D20
  Scenario: Every move to IN_REVIEW sends the notaries a new mail
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has requested a revision of "R1"
    When "applicant1" submits "R1"
    Then the notaries receive 2 mails with the subject "{ORG:R1} - Onboarding Request Ready for Review"

  @AC_SIMPL-19833_AC1 @D20 @D28
  Scenario: The applicant is told when the NOTARY approves the request
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" has approved "R1"
    Then the applicant of "R1" receives a mail that mentions "APPROVED"
    And the mail mentions "{ORG:R1}"

  @AC_SIMPL-19833_AC2 @D20 @D8
  Scenario: The applicant is told when the request is approved automatically
    Given the template has a presence check rule "P1" on "Statutes" that is required and for approval
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "APPROVED"
    And the applicant of "R1" receives a mail that mentions "APPROVED"
    And the mail mentions "{ORG:R1}"

  @AC_SIMPL-19833_AC3 @D20
  Scenario: The applicant is told when the NOTARY rejects the request, with the cause
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/reject" with the body
      """
      {"rejectionCause": "Statutes unsigned {RID}"}
      """
    Then the applicant of "R1" receives a mail that mentions "REJECTED"
    And the mail mentions "{ORG:R1}"
    And the mail mentions "Statutes unsigned {RID}"

  @AC_SIMPL-19833_AC4 @D20 @D28
  Scenario: The applicant is told when the NOTARY requests a revision
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" has requested a revision of "R1"
    Then the applicant of "R1" receives a mail that mentions "IN PROGRESS"
    And the mail mentions "{ORG:R1}"

  @AC_SIMPL-19833_AC5 @D20 @D7
  Scenario: The applicant is told when the request is returned for correction
    Given the validation service answers "REJECTED" for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_PROGRESS"
    And the applicant of "R1" receives a mail that mentions "IN PROGRESS"
    And the mail mentions "{ORG:R1}"

  @AC_SIMPL-19833_AC6 @D20 @D12
  Scenario: The applicant is told when the request expires
    Given "applicant1" has an onboarding request "R1"
    And "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 0}
      """
    When the request "R1" reaches status "REJECTED" within the expiry wait
    Then the applicant of "R1" receives a mail that mentions "{ORG:R1}"

  @D20 @OWA-API3
  Scenario: Mails carry no document content
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" has approved "R1"
    Then the applicant of "R1" receives a mail that mentions "APPROVED"
    And the mail does not mention "JVBERi0"
