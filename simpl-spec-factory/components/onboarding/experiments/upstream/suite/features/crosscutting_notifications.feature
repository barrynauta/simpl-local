@crosscutting
Feature: E-mail notifications on status changes
  Decisions D20 and D71: the component sends e-mails itself (through an outbox) after the status
  change. Binding parts: recipients, the subject pattern for the NOTARY e-mail, and that the body
  holds the organisation name, the new status label (D28) and, for REJECTED, the rejection cause.
  Inserted values are HTML-escaped.

  @AC_SIMPL-19832_AC1 @D20 @D71 @D28
  Scenario: Each NOTARY user is told when a submitted request reaches IN_REVIEW
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    Then each NOTARY user receives an e-mail with subject "{R1.organization} - Onboarding Request Ready for Review"
    And the e-mail body contains "{R1.organization}"
    And the e-mail body contains "In review"

  @AC_SIMPL-19832_AC1 @D20 @D71 @D8
  Scenario: Each NOTARY user is told when a request reaches IN_REVIEW after rule evaluation
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the validation service answers "SUCCESS" for "statutes"
    And the template "T" has a rule "RC"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "statutes",
       "required": true, "forApproval": false}
      """
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    And applicant1 has submitted "R1"
    When the request "R1" reaches status "IN_REVIEW"
    Then each NOTARY user receives an e-mail with subject "{R1.organization} - Onboarding Request Ready for Review"
    And the e-mail body contains "In review"

  @AC_SIMPL-19832_AC1 @D20 @D7
  Scenario: Each NOTARY user is told again after a resubmission
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    And the response status is 200
    When applicant1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_REVIEW"
    And each NOTARY user has received 2 e-mails with subject "{R1.organization} - Onboarding Request Ready for Review"

  @AC_SIMPL-19833_AC1 @D20 @D71 @D28
  Scenario: The applicant is told when the NOTARY approves
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response status is 200
    And an e-mail to the applicant of "R1" arrives whose body contains "Approved"
    And the e-mail to the applicant is not addressed to a NOTARY user

  @AC_SIMPL-19833_AC2 @D20 @D8 @D17
  Scenario: The applicant is told when the request is approved automatically
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "RP"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "required": true, "forApproval": true}
      """
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    When applicant1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "APPROVED"
    And an e-mail to the applicant of "R1" arrives whose body contains "Approved"

  @AC_SIMPL-19833_AC3 @D20 @D28 @D7
  Scenario: The applicant is told when the NOTARY rejects, with the cause
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      {"rejectionCause": "Statutes unsigned {RID}"}
      """
    Then the response status is 200
    And an e-mail to the applicant of "R1" arrives whose body contains "Rejected"
    And the e-mail body contains "Statutes unsigned {RID}"
    And the e-mail to the applicant is not addressed to a NOTARY user

  @AC_SIMPL-19833_AC4 @D20 @D7 @D28
  Scenario: The applicant is told when the NOTARY requests a revision
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    Then the response status is 200
    And an e-mail to the applicant of "R1" arrives whose body contains "In progress"

  @AC_SIMPL-19833_AC5 @D20 @D7 @D8 @D28
  Scenario: The applicant is told when the request is returned for correction
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [
        {"name": "Statutes", "mandatory": true, "mime": "application/pdf"},
        {"name": "Annex", "mandatory": false, "mime": "application/pdf"}]}
      """
    And the template "T" has a rule "RA"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Annex", "required": true, "forApproval": false}
      """
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded the document "Statutes" of "R1"
    When applicant1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_PROGRESS"
    And an e-mail to the applicant of "R1" arrives whose body contains "In progress"

  @AC_SIMPL-19833_AC6 @D20 @D12 @D28
  Scenario: The applicant is told when the request expires, as a rejection with the cause
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"timeframe": [1, "HOUR"]}
      """
    And applicant1 has an onboarding request "R1"
    When the request "R1" reaches status "REJECTED" within 30 seconds
    Then an e-mail to the applicant of "R1" arrives whose body contains "Rejected"
    And the e-mail body contains "Closed due to inactivity"

  @D20 @D25 @BLG-err-sanit @negative
  Scenario: Values inserted in an e-mail are HTML-escaped
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And applicant1 has an onboarding request "R1" with organisation "Org {RID} <i>x{RID}</i>"
    And applicant1 has uploaded all mandatory documents of "R1"
    When applicant1 submits "R1"
    # D20 escapes inserted values; the subject may carry them raw or escaped, escaping is
    # checked in the HTML part only (review SR-24)
    Then each NOTARY user receives an e-mail whose subject is "Org {RID} <i>x{RID}</i> - Onboarding Request Ready for Review" raw or HTML-escaped
    And the HTML part of the e-mail contains "&lt;i&gt;x{RID}&lt;/i&gt;" and not "<i>x{RID}</i>"

  @D20 @D7
  Scenario: No e-mail to the NOTARY users while a request is only created
    Given applicant1 has an onboarding request "R1"
    Then no e-mail with subject "{R1.organization} - Onboarding Request Ready for Review" is sent within 8 seconds
