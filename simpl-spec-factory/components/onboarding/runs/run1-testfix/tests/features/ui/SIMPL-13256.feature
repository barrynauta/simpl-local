@ui
Feature: SIMPL-13256 UI IMPROVEMENT Ensure notary understands finalization step to request applicant revision of an onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-13256_AC1 @D10
  Scenario: SIMPL-13256 AC1 GIVEN that I want to request an additional document to an onboarding request in the IN REV
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I want to request an additional document to an onboarding request in the IN REVIEW status
      """
    When the UI user does
      """
      the popup to add the request is shown
      """
    Then the UI shows
      """
      Then I should see a message stating that an explicit revision request must be triggered to allow the applicant to upload the document (e.g. "Make sure to click the "Request review" button to allow the applicant to upload this document.")
      """

  @ui @AC_SIMPL-13256_AC2 @D10
  Scenario: SIMPL-13256 AC2 GIVEN that I have added an additional document to an onboarding request in the IN REVIEW s
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I have added an additional document to an onboarding request in the IN REVIEW status
      """
    When the UI user does
      """
      the document request is shown in the list
      """
    Then the UI shows
      """
      Then I should see a message next to the document stating that an explicit revision request must be triggered to allow the applicant to upload the document (e.g. "Make sure to click the "Request review" button to allow the applicant to upload this document.")
      """

  @ui @AC_SIMPL-13256_AC3 @D10
  Scenario: SIMPL-13256 AC3 GIVEN that I have added an additional document to an onboarding request in a status which
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I have added an additional document to an onboarding request in a status which is different from IN REVIEW
      """
    When the UI user does
      """
      the document request is shown in the list
      """
    Then the UI shows
      """
      Then I should see a message next to the document stating that the applicant has not uploaded the document
      """
