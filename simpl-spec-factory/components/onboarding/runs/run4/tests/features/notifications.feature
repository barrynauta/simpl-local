Feature: E-mail notifications on status changes
  E-mails go through the notification service (Apprise) to Mailpit (D20). Every move to IN_REVIEW mails each user
  with the NOTARY role, subject '<organisation> - Onboarding Request Ready for Review'. The applicant (account e-mail
  of the applicant snapshot) is mailed on APPROVED, REJECTED (with the cause), revision requested and returned for
  correction. Binding body parts: organisation name, new status label (D28), rejection cause. Values are HTML-escaped.

  @AC_SIMPL-19832_AC1 @D20
  Scenario: Every NOTARY user is told when a request is ready for review
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_REVIEW
    And notary1 receives an e-mail about request "R1" whose subject contains "Org R1 {RID} - Onboarding Request Ready for Review"
    And the e-mail contains "Org R1 {RID}"
    And the e-mail contains "IN REVIEW"
    And both1 receives an e-mail about request "R1" whose subject contains "Org R1 {RID} - Onboarding Request Ready for Review"

  @D20
  Scenario: The NOTARY is told again when a corrected request comes back to review
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    And notary1 requests a revision of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_REVIEW
    And notary1 receives an e-mail about request "R1" whose subject contains "Ready for Review"

  @AC_SIMPL-19833_AC1 @D20 @D28
  Scenario: The applicant is told when the NOTARY approves the request
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 approves request "R1"
    Then the response status is 200
    And the applicant receives an e-mail about request "R1" whose body contains "APPROVED"

  @AC_SIMPL-19833_AC2 @D20 @D8
  Scenario: The applicant is told when the request is approved automatically
    Given the flow template is prepared with rules:
      | name | type                   | document | validator | forApproval |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | success   | true        |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status APPROVED
    And the applicant receives an e-mail about request "R1" whose body contains "APPROVED"

  @AC_SIMPL-19833_AC3 @D20
  Scenario: The applicant is told when the NOTARY rejects the request, with the cause
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 rejects request "R1" with cause "Statutes unreadable {RID}"
    Then the response status is 200
    And the applicant receives an e-mail about request "R1" whose body contains "REJECTED"
    And the e-mail contains "Statutes unreadable {RID}"

  @AC_SIMPL-19833_AC4 @D20
  Scenario: The applicant is told when the NOTARY asks for a revision
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 requests a revision of request "R1"
    Then the response status is 200
    And the applicant receives an e-mail about request "R1" whose body contains "IN PROGRESS"

  @AC_SIMPL-19833_AC5 @D20 @D8
  Scenario: The applicant is told when the evaluation returns the request for correction
    Given the flow template is prepared with rules:
      | name | type                   | document | validator | required |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | rejected  | true     |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_PROGRESS
    And the applicant receives an e-mail about request "R1" whose body contains "IN PROGRESS"

  @D20 @BLG-err-sanit
  Scenario: Values inserted in the e-mail are HTML-escaped
    Given applicant1 has an onboarding request "R1" for organisation "<i>Esc</i> & Co {RID}"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When notary1 rejects request "R1" with cause "<script>alert(1)</script> {RID}"
    Then the response status is 200
    And the applicant receives an e-mail about request "R1"
    And the e-mail HTML shows "<script>alert(1)</script>" escaped
    And the e-mail HTML shows "<i>Esc</i>" escaped

  @D20
  Scenario: The applicant gets no e-mail when the request is only submitted
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_REVIEW
    And no e-mail about request "R1" reaches the applicant
