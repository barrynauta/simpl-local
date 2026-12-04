@ui
Feature: SIMPL-13257 UI IMPROVEMENT Ensure applicant understands new documents can be uploaded after notary revision request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-13257_AC1 @D10
  Scenario: SIMPL-13257 AC1 GIVEN the notary has requested an additional document on an onboarding request And the onb
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN the notary has requested an additional document on an onboarding request And the onboarding request is still in the IN REVIEW status
      """
    When the UI user does
      """
      I open the page showing the onboarding request containing the additional document request
      """
    Then the UI shows
      """
      Then I should see a message stating that I will be able to upload the document only after the review has completed
      """

  @ui @AC_SIMPL-13257_AC2 @D10
  Scenario: SIMPL-13257 AC2 GIVEN the notary has requested an additional document on an onboarding request And the onb
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN the notary has requested an additional document on an onboarding request And the onboarding request is in the IN PROGRESS status
      """
    When the UI user does
      """
      I open the page showing the onboarding request containing the additional document request
      """
    Then the UI shows
      """
      Then I will not see any message and will be able to upload the new document
      """
