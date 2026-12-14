Feature: REG-018 A user who logged in with eIDAS is seen as an eIDAS user in the UI

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 5 suite (verbatim, Background steps written into the scenario), see ../REGRESSIONS.md.

  # from run 5 ui_applicant_requests.feature (run 4: Q6b, idp mapper on the UI client, fixed by hand in run4-fix)
  @regression @REG-018 @ui @AC_SIMPL-20243_AC1 @AC_SIMPL-20243_AC2 @D24 @D68
  Scenario: An eIDAS user sees the eIDAS document and an enabled "Retrieve My eIDAS Data" button
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the UI runs with the eIDAS feature enabled
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And "eidas1" has an onboarding request "R1"
    And "eidas1" is logged in to the onboarding UI through eIDAS
    When "eidas1" opens the detail page of "R1"
    Then the document list shows the document "eIDAS Document"
    And the button "Retrieve My eIDAS Data" is enabled
