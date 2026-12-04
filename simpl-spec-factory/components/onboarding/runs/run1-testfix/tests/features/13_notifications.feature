Feature: E-mail notifications
  The component sends e-mails itself (D20): every NOTARY on each move to IN_REVIEW,
  the applicant on APPROVED, REJECTED (with the cause), revision requested and
  returned for correction. Bodies carry the organisation name and the status label
  (D28); inserted values are HTML-escaped (D25).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-19832_AC1 @D20
  Scenario: Each NOTARY receives one e-mail when a request moves to IN_REVIEW
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    Then each notary receives exactly one e-mail with the subject "{ORG:R1} - Onboarding Request Ready for Review"
    And that e-mail mentions the organisation of "R1" and "In review"
    And "manager1" receives no e-mail with the subject "{ORG:R1} - Onboarding Request Ready for Review"
    And "other1" receives no e-mail with the subject "{ORG:R1} - Onboarding Request Ready for Review"

  @D20
  Scenario: A resubmission sends the NOTARY e-mail again
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And each notary receives exactly one e-mail with the subject "{ORG:R1} - Onboarding Request Ready for Review"
    And "notary1" requests a revision of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And each notary receives exactly 2 e-mails with the subject "{ORG:R1} - Onboarding Request Ready for Review"

  @AC_SIMPL-19833_AC1 @D20 @D28
  Scenario: The applicant is told when the NOTARY approves
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" approves "R1"
    Then the applicant of "R1" receives an e-mail about it that mentions "Approved"

  @AC_SIMPL-19833_AC2 @D20 @D8
  Scenario: The applicant is told about an automatic approval
    Given the template has a presence check rule "P1" on "Main document" that is required and for approval
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" reaches the status "APPROVED"
    And the applicant of "R1" receives an e-mail about it that mentions "Approved"

  @AC_SIMPL-19833_AC3 @D20
  Scenario: The applicant is told about a rejection, with the cause
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" rejects "R1" with the cause "Missing signature {RID}"
    Then the applicant of "R1" receives an e-mail about it that mentions "Rejected" and "Missing signature {RID}"

  @AC_SIMPL-19833_AC4 @D20
  Scenario: The applicant is told about a revision request
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" requests a revision of "R1"
    Then the applicant of "R1" receives an e-mail about it that mentions "In progress"

  @AC_SIMPL-19833_AC5 @D20 @D8
  Scenario: The applicant is told when a required rule returns the request for correction
    Given the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    When "applicant1" has the onboarding request "R1" that a required rule returned for correction
    Then the applicant of "R1" receives an e-mail about it that mentions "In progress"

  @AC_SIMPL-19833_AC6 @AC_SIMPL-6248_AC1 @AC_SIMPL-6248_AC2 @AC_SIMPL-6248_AC3 @D12 @D20
  Scenario: An inactive request expires to REJECTED and the applicant gets the rejection e-mail
    Given the template has the expiration timeframe 2 "HOUR"
    And "applicant1" has created the onboarding request "R1"
    Then "R1" reaches the status "REJECTED" within the job time
    When "notary1" reads the onboarding request "R1"
    Then the response field "rejectionCause" is "Closed due to inactivity"
    And the applicant of "R1" receives an e-mail about it that mentions "Rejected" and "Closed due to inactivity"

  @D12
  Scenario: Only requests in IN_PROGRESS expire
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" updates "R1" with the body
      """
      {"expirationTimeframe": 1, "expirationTimeframeTimeUnit": "HOUR"}
      """
    Then the response status is 200
    And "R1" keeps the status "IN_REVIEW" for 8 seconds

  @D12
  Scenario: A later template change does not touch the timeframe of an existing request
    Given "applicant1" has created the onboarding request "R1"
    And the template has the expiration timeframe 2 "HOUR"
    Then "R1" keeps the status "IN_PROGRESS" for 8 seconds

  @D20 @D25 @OWT-A03
  Scenario: Inserted values are HTML-escaped in the e-mail
    Given "applicant1" has created the onboarding request "R1" with the organisation "bt-{RID}-<b>Acme</b> & Co"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then each notary receives exactly one e-mail with the subject "bt-{RID}-<b>Acme</b> & Co - Onboarding Request Ready for Review"
    And that e-mail does not contain the raw markup "<b>Acme</b>"
    And that e-mail shows the organisation "bt-{RID}-<b>Acme</b> & Co" as sent
