Feature: E-mail notifications on status changes
  Every NOTARY gets an e-mail when a request reaches IN_REVIEW; the applicant gets an
  e-mail when its request is approved, rejected, revision requested or returned for
  correction (SIMPL-19832, SIMPL-19833, D20, D28, D71). Mails are read from the
  Mailpit sink; the body holds the organisation name and the status label, with
  inserted values HTML-escaped.

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  @AC_SIMPL-19832_AC1 @D20 @D71
  Scenario: Every NOTARY gets an e-mail when a request reaches IN_REVIEW (D20)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And every NOTARY receives an e-mail with the subject "{ORG} - Onboarding Request Ready for Review"
    And the e-mail body contains "{ORG}"
    And the e-mail body contains "In review"

  @AC_SIMPL-19832_AC1 @D20 @D8
  Scenario: Every NOTARY gets an e-mail when a request reaches IN_REVIEW after rule evaluation (D20)
    Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
    And the template for "DATA_PROVIDER" has an active presence check rule "present" on "Document A" with required true and auto approval false
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And every NOTARY receives an e-mail with the subject "{ORG} - Onboarding Request Ready for Review"

  @AC_SIMPL-19833_AC1 @D20 @D71
  Scenario: The applicant gets an e-mail when the NOTARY approves its request (D20)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response status is 200
    And the applicant "applicant1" receives an e-mail about the onboarding request that contains "Approved"

  @AC_SIMPL-19833_AC2 @D20 @D8
  Scenario: The applicant gets an e-mail when its request is approved automatically (D20)
    Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
    And the template for "DATA_PROVIDER" has an active presence check rule "auto" on "Document A" with required true and auto approval true
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "APPROVED"
    And the applicant "applicant1" receives an e-mail about the onboarding request that contains "Approved"

  @AC_SIMPL-19833_AC3 @D20
  Scenario: The applicant gets an e-mail with the cause when the NOTARY rejects its request (D20)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/reject" with body:
      """
      {"rejectionCause": "Missing statutes {RID}"}
      """
    Then the response status is 200
    And the applicant "applicant1" receives an e-mail about the onboarding request that contains "Rejected"
    And the e-mail body contains "Missing statutes {RID}"

  @AC_SIMPL-19833_AC4 @D20
  Scenario: The applicant gets an e-mail when the NOTARY requests a revision (D20)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/requestRevision"
    Then the response status is 200
    And the applicant "applicant1" receives an e-mail about the onboarding request that contains "In progress"

  @AC_SIMPL-19833_AC5 @D20 @D8
  Scenario: The applicant gets an e-mail when its request is returned for correction (D20)
    Given the onboarding procedure template for "DATA_PROVIDER" asks for the documents:
      | name       | mandatory |
      | Document A | true      |
      | Document B | false     |
    And the template for "DATA_PROVIDER" has an active presence check rule "needsB" on "Document B" with required true and auto approval false
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_PROGRESS"
    And the applicant "applicant1" receives an e-mail about the onboarding request that contains "In progress"

  @D20 @OWASP-04
  Scenario: Values inserted into an e-mail are HTML-escaped (D20)
    Given "applicant1" has created an onboarding request "markup" for "CONSUMER" with the organisation name "Org <b>bold</b> {RID}"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And every NOTARY receives an e-mail whose subject is "Org <b>bold</b> {RID} - Onboarding Request Ready for Review" as given or HTML-escaped
    And the e-mail does not contain the raw markup "<b>bold</b> {RID}"

  @D20 @D28
  Scenario: The applicant gets no e-mail for its own submit (D20 recipients)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the onboarding request status becomes "IN_REVIEW"
    And every NOTARY receives an e-mail with the subject "{ORG} - Onboarding Request Ready for Review"
    And the applicant "applicant1" receives no e-mail about the onboarding request
