@ui
Feature: Regressions (UI): bugs found once stay a test
  Taken from input/regressions/features (REG-003, REG-005 to REG-010, REG-012 to REG-016). Gherkin only:
  step 60 adds the browser steps. Wording adapted to this suite: "Statutes" is the mandatory document
  of the standard template, and placeholders follow lib/onb/resolve.py.

  # REG-003, from run 2 ui_SIMPL-4655.feature
  @regression @REG-003 @ui @AC_SIMPL-4655_AC4 @D10 @D25
  Scenario: REG-003 SIMPL-4655 AC4 The NOTARY's comment is shown with a timestamp and the username
    # Given that I am a dataspace governance authority user with NOTARY role, having
    # written a comment, I should be able to see the comment should be saved and displayed
    # in the onboarding request information page, with a timestamp and my username.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user writes the comment "Notary note {RID}"
    And the user sends the comment
    Then the comment "Notary note {RID}" is shown with a timestamp and the username "notary1"

  # REG-003, from run 2 ui_SIMPL-4690.feature
  @regression @REG-003 @ui @AC_SIMPL-4690_AC4 @D10 @D25
  Scenario: REG-003 SIMPL-4690 AC4 The applicant's comment is shown with a timestamp and the username
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, having written a comment, I should be able to see the comment saved and
    # displayed in the onboarding request summary page, with a timestamp and my username.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user writes the comment "Applicant <b>note</b> {RID}"
    And the user sends the comment
    Then the comment "Applicant <b>note</b> {RID}" is shown with a timestamp and the username "applicant1"

  # REG-005, from run 2 ui_SIMPL-8887.feature
  @regression @REG-005 @ui @AC_SIMPL-8887_AC1 @D21
  Scenario: REG-005 SIMPL-8887 AC1 The Document Name field of a new document template is mandatory
    # Given that I am logged in as Dataspace governance authority user with the Tier 2
    # authorization manager (T2IAA M) when navigating to the Documents tab of an
    # onboarding procedure template I want to create one or more document templates and
    # see a mandatory input field where I can insert a name for each template
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Documents"
    And the user clicks "Edit Documents"
    And the user clicks "Add Documents"
    And the user clicks "User Upload"
    Then the last "Document Name" field is required

  # REG-006, from run 2 ui_accessibility.feature
  @regression @REG-006 @ui @a11y @NFR-10 @D67 @D10
  Scenario: REG-006 The applicant's request detail has no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page has no WCAG 2.1 AA violations

  # REG-006, from run 2 ui_accessibility.feature
  @regression @REG-006 @ui @a11y @NFR-10 @D27 @D34
  Scenario: REG-006 The NOTARY request list has no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    Then the table shows a row with "{ORG:R}"
    And the page has no WCAG 2.1 AA violations

  # REG-006, from run 1 a11y/a11y.feature
  @regression @REG-006 @ui @a11y @NFR-10 @D27
  Scenario Outline: REG-006 The page "<page>" has no WCAG 2.1 AA violations
    Given "<user>" opens the page "<page>" of the UI
    Then an axe check for WCAG 2.1 AA reports no violations

    Examples:
      | page                           | user       |
      | NOTARY request detail          | notary1    |
      | onboarding procedure template  | manager1   |
      | validation rules               | manager1   |

  # REG-007, from run 3 ui_accessibility.feature
  @regression @REG-007 @ui @a11y @NFR-10 @D27
  Scenario: REG-007 The template manager's onboarding procedure template page meets WCAG 2.1 AA
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And manager1 is logged in to the dashboard
    When manager1 opens the template page for "CONSUMER"
    Then the dashboard shows the template management page
    And the page has no WCAG 2.1 AA violations

  # REG-008, from run 1 ui/SIMPL-8226.feature (the same check in the run 2 suite: AC2)
  @regression @REG-008 @ui @AC_SIMPL-8226_AC2 @D8
  Scenario: REG-008 SIMPL-8226 AC2 No Retry Failed Rules button when all rules ended without FAULT
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND all the rules have terminated with SUCCESS or FAULT
      """
    When the UI user does
      """
      I navigate to the Documents tab of an onboarding request
      """
    Then the UI shows
      """
      THEN I should NOT see the "Retry Failed Rules" button
      """

  # REG-008, from run 1 ui/SIMPL-8226.feature (the same check in the run 2 suite: AC3)
  @regression @REG-008 @ui @AC_SIMPL-8226_AC3 @D8
  Scenario: REG-008 SIMPL-8226 AC3 No Retry Failed Rules button when no rules are defined
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND there are no rules defined for the onboarding request documents
      """
    When the UI user does
      """
      I navigate to the Documents tab of an onboarding request
      """
    Then the UI shows
      """
      THEN I should NOT see the "Retry Failed Rules" button
      """

  # REG-009, from run 3 ui_governance_request_detail.feature
  @regression @REG-009 @AC_SIMPL-8226_AC1 @D7 @D8 @ui @ui-governance
  Scenario: REG-009 Retry Failed Rules sends a request with FAULT executions back to evaluation
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "C1"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "fault", "required": true}
      """
    And the validation service answers status 500 for "fault"
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    And applicant1 has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And the validation service answers "SUCCESS" for "fault" after 8000 ms
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Documents"
    When on the dashboard the user clicks "Retry Failed Rules"
    Then the dashboard shows the field "Status" with value "Evaluating"
    And the dashboard shows the rule "{C1.name}" as running

  # REG-010, from run 1 ui/SIMPL-271.feature (the same check in the run 2 suite: AC3)
  @regression @REG-010 @ui @AC_SIMPL-271_AC3 @D27
  Scenario: REG-010 SIMPL-271 AC3 A user without an administration role is denied access
    Given "other1" is signed in to the UI
    And the UI situation is
      """
      Given that I am authenticated successfully by my agent
      """
    When the UI user does
      """
      I attempt to access the administration dashboard of the Public Dataspace Onboarding Site again
      """
    Then the UI shows
      """
      I should be denied access and presented with an "access denied" message, indicating that I do not have the necessary permissions to access the dashboard.
      """

  # REG-012, from run 3 ui_applicant_create.feature
  # SIMPL-24286/AC1 is about no template being defined; this one keeps the same rule when the
  # template list cannot be read: no form, no creation (review SR-45).
  @regression @REG-012 @D14 @D21 @negative @ui
  Scenario: REG-012 A failure loading the templates halts the creation
    Given applicant1 is logged in to the onboarding UI
    And the UI's call to "getOnboardingTemplates" fails
    When the user opens the request creation page
    Then the page shows an error message
    And the page does not show the button "Submit"

  # REG-013, from run 3 ui_applicant_documents_comments.feature
  @regression @REG-013 @AC_SIMPL-13257_AC1 @D10 @D75 @ui
  Scenario: REG-013 While the request is in review the applicant is told the upload comes after the review
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{MIME:application/pdf}"}}
      """
    And the response status is 200
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the document "Bank statement {RID}" in the document list
    And the page shows the text "only after the review has completed"
    And the upload controls of the document "Bank statement {RID}" are disabled
    And the page shows the status label "In review" for the request "R1"

  # REG-014, from run 3 ui_governance_templates.feature
  @regression @REG-014 @AC_SIMPL-18911_AC1 @D21 @D5 @negative @ui @ui-governance
  Scenario: REG-014 A document template used by a rule cannot be deleted
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "P1"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "required": true}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Documents"
    When on the template page the user deletes the document template "Statutes" and saves
    Then the template page says that the document cannot be deleted because it is linked to one or more validation rules
    And the template page shows the document template "Statutes"

  # REG-015, from run 3 ui_governance_templates.feature
  @regression @REG-015 @AC_SIMPL-20516_AC2 @D24 @ui @ui-governance
  Scenario: REG-015 The eIDAS document form is prefilled
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Documents"
    And on the template page the user clicks "Edit Documents" and then "Add Documents"
    When on the template page the user picks "eIDAS document" in the Add Documents list
    Then the template page document form field "Document Name" holds "eIDAS Document"
    And the template page document form field "Document Description" holds "eIDAS Document. Upload your eID identity"
    And the template page document form toggle "Mandatory" is off
    And the template page document form field "Document Type" is read-only and holds "eIDAS document"

  # REG-016, from run 3 ui_governance_templates.feature
  # @D73 is dropped (8 Dec 2026); the scenario checks that the attribute is saved and shown, not a check against a catalogue.
  # Wording: the attribute code comes from the {IA:1} placeholder (code number 1 of the SAP catalogue stub).
  @regression @REG-016 @AC_SIMPL-8227_AC4 @D17 @ui @ui-governance
  Scenario: REG-016 Selected attributes are added and saved on the template
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": []}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Identity Attributes"
    And on the template page the user clicks "Edit Attributes"
    And on the template page the user clicks "Add Attribute"
    When on the template page the user selects "{IA:1}" in the pop-up and adds it
    And on the template page the user clicks "Save"
    Then the template page identity attribute list shows "{IA:1}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response list "" has an item with "code" equal to "{IA:1}"
