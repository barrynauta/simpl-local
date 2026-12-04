@ui
Feature: SIMPL-24271 UIIMPROVEMENT Avoid to prefill organisation name on onboarding creation page
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-24271_AC1 @D14 @manual
  Scenario: SIMPL-24271 AC1 DEPRECATES AC6 of SIMPL-21608
    # @manual: Only retires SIMPL-21608/AC6; no behaviour to observe.
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      (as the criterion states)
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      DEPRECATES AC6 of SIMPL-21608
      """
