@ui
Feature: The applicant creates an onboarding request (UI)
  The creation form asks only organisation name, organisation contact email and participant
  type (D14, SIMPL-23302, SIMPL-31308); it only creates the request (IN_PROGRESS) and then shows
  its detail page; submitting is a separate button there (D9).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"

  @AC_SIMPL-261_AC1 @AC_SIMPL-22684_AC7 @AC_SIMPL-23302_AC1 @D14 @D33
  Scenario: The creation form shows the required fields, clearly labelled
    Given applicant1 is logged in to the onboarding UI
    When the user opens the request creation page
    Then the page shows the field "Organisation name" as required
    And the page shows the field "Organization contact email" as required
    And the page shows the field "Participant type" as required
    And the page does not show the field "First name"
    And the page does not show the field "Last name"
    And the page does not show the field "Email"

  @AC_SIMPL-31308_AC1 @D14
  Scenario: The organisation contact email field explains its purpose
    Given applicant1 is logged in to the onboarding UI
    When the user opens the page "/onboarding/application/create-onboarding-request"
    Then the page shows the field "Organization contact email" as required
    And the label of the field "Organization contact email" has the tooltip "This email will be used to contact your organisation once onboarded, and can differ from your own account email."

  @AC_SIMPL-22684_AC9 @negative
  Scenario: The submit button is disabled while the creation form is empty
    Given applicant1 is logged in to the onboarding UI
    When the user opens the request creation page
    Then the page shows the button "Submit" disabled

  @AC_SIMPL-31308_AC2 @D14
  Scenario: The submit button becomes enabled once every mandatory field holds a valid value
    Given applicant1 is logged in to the onboarding UI
    And the user opens the request creation page
    When the user fills the field "Organisation name" with "Org {RID} UI"
    And the user fills the field "Organization contact email" with "contact-{RID}@example.org"
    And the user selects "Consumer" in the field "Participant type"
    Then the page shows the button "Submit" enabled

  @AC_SIMPL-31308_AC2 @D14 @negative
  Scenario: An invalid contact email keeps the submit button disabled
    Given applicant1 is logged in to the onboarding UI
    And the user opens the request creation page
    When the user fills the field "Organisation name" with "Org {RID} UI"
    And the user fills the field "Organization contact email" with "not-an-email"
    And the user selects "Consumer" in the field "Participant type"
    Then the page shows the button "Submit" disabled

  @AC_SIMPL-261_AC2 @AC_SIMPL-261_AC3 @AC_SIMPL-261_AC4 @AC_SIMPL-22684_AC8 @AC_SIMPL-21608_AC7 @AC_SIMPL-22676_AC6 @AC_SIMPL-23302_AC2 @AC_SIMPL-5698_AC2 @D9 @D14 @D28
  Scenario: Creating a request stores it in progress and shows its detail page
    Given applicant1 is logged in to the onboarding UI
    And the user opens the request creation page
    When the user fills the field "Organisation name" with "Org {RID} UI"
    And the user fills the field "Organization contact email" with "contact-{RID}@example.org"
    And the user selects "Consumer" in the field "Participant type"
    And the user clicks the button "Submit"
    Then the UI called the operation "createOnboardingRequest"
    And the detail page of the newly created request is shown
    And the page shows the text "Org {RID} UI"
    And the page shows the text "In progress"
    And the page shows the text "Consumer"
    And the page shows the button "Submit" disabled

  @AC_SIMPL-23302_AC2 @D14
  Scenario: The applicant's name and e-mail are taken from the session
    Given applicant1 is logged in to the onboarding UI
    And the user opens the request creation page
    And the user fills the field "Organisation name" with "Org {RID} UI"
    And the user fills the field "Organization contact email" with "contact-{RID}@example.org"
    And the user selects "Consumer" in the field "Participant type"
    When the user clicks the button "Submit"
    Then the detail page of the newly created request is shown
    And the page shows the text "applicant1"

  @AC_SIMPL-5698_AC1 @D14 @D21
  Scenario: The detail page of a new request shows the documents of the template of the chosen participant type
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the document "Statutes" in the document list
    And the page shows the document "Statutes" with its expected MIME type "application/pdf"

  @AC_SIMPL-5698_AC3 @AC_SIMPL-6284_AC2 @D9 @negative
  Scenario: A request without all mandatory documents cannot be submitted
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the button "Submit" disabled

  @AC_SIMPL-5698_AC4 @D9
  Scenario: Submitting a request with all mandatory documents confirms the submission
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user clicks the button "Submit"
    And the user confirms the dialog
    Then the page shows a success message
    And the page shows the text "In review"

  @AC_SIMPL-5698_AC5 @AC_SIMPL-24286_AC1 @D14 @D21 @negative
  Scenario: Without any onboarding procedure template the creation form is not shown
    Given no onboarding procedure template exists for "CONSUMER"
    And no onboarding procedure template exists for "DATA_PROVIDER"
    And no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And applicant1 is logged in to the onboarding UI
    When the user opens the request creation page
    Then the page shows the text "The onboarding application has not been configured yet. Please try again later"
    And the page does not show the field "Organisation name"
    And the page does not show the button "Submit"

  @AC_SIMPL-24286_AC2 @AC_SIMPL-5698_AC5 @D14 @D21 @D33
  Scenario: Only participant types with an onboarding procedure template are offered
    Given no onboarding procedure template exists for "DATA_PROVIDER"
    And no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And applicant1 is logged in to the onboarding UI
    When the user opens the request creation page
    Then the UI called the operation "getOnboardingTemplates"
    And the field "Participant type" offers exactly the options "Consumer"

  # SIMPL-24286/AC1 is about no template being defined (scenario above); this one keeps the
  # same rule when the template list cannot be read: no form, no creation (review SR-45).
  @D14 @D21 @negative
  Scenario: A failure loading the templates halts the creation
    Given applicant1 is logged in to the onboarding UI
    And the UI's call to "getOnboardingTemplates" fails
    When the user opens the request creation page
    Then the page shows an error message
    And the page does not show the button "Submit"

  @AC_SIMPL-24286_AC2 @D14 @D74
  Scenario: The request is created with the participant type value only
    # SIMPL-24286/AC3 (create by template id) is retired by D74; D14 keys by participantType.value.
    Given applicant1 is logged in to the onboarding UI
    And the user opens the request creation page
    And the user fills the field "Organisation name" with "Org {RID} UI"
    And the user fills the field "Organization contact email" with "contact-{RID}@example.org"
    And the user selects "Consumer" in the field "Participant type"
    When the user clicks the button "Submit"
    Then the UI called the operation "createOnboardingRequest"
    And the detail page of the newly created request is shown

  @AC_SIMPL-24271_AC1 @D2 @D26
  Scenario: The creation form is not prefilled and the organisation name is typed by the applicant
    Given eidas1 is logged in to the onboarding UI
    When the user opens the request creation page
    Then the UI did not call the operation "getUserOnboardingData"
    And the page shows the field "Organisation name" with the value ""

  @AC_SIMPL-261_AC2 @D15 @negative
  Scenario: A second request with the same organisation name is refused with a message
    Given applicant1 has an onboarding request "R1" with organisation "Org {RID} Same"
    And applicant1 is logged in to the onboarding UI
    And the user opens the request creation page
    When the user fills the field "Organisation name" with "org {RID} same"
    And the user fills the field "Organization contact email" with "contact-{RID}@example.org"
    And the user selects "Consumer" in the field "Participant type"
    And the user clicks the button "Submit"
    Then the page shows the text "It is not possible to create multiple onboarding requests with the same organisation name"
