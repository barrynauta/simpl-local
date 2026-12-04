@ui
Feature: Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request
  UI criteria of SIMPL-8228. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-8228_AC1 @D17
  Scenario: SIMPL-8228 AC1 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attribu
    # GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default
    # identity attributes have been defined for the onboarding template WHEN I navigate to
    # the Recap tab of a newly created onboarding request associated with the template
    # THEN I should see an overview of the default attributes for the Onboarding Request
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the identity attributes "{CODE:6}"
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Recap"
    Then the page shows "{CODE:6}"

  @ui @AC_SIMPL-8228_AC2 @D17
  Scenario: SIMPL-8228 AC2 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attribu
    # Decision override (D17): identity attributes can be edited only while the request is 'In review'.
    # GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default
    # identity attributes have been defined for the onboarding template WHEN I navigate to
    # the Identity Attributes tab of an onboarding request associated with the template
    # THEN I should be able to click the "Add Attribute" button and see a pop-up window
    # that shows the list of the data space identity attributes that are not currently
    # assigned to the onboarding request
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the identity attributes "{CODE:6}"
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Identity Attributes"
    And the user clicks "Add Attribute"
    Then the dialog shows "{CODE:7}"
    And the dialog does not show "{CODE:6}"

  @ui @AC_SIMPL-8228_AC3 @D17
  Scenario: SIMPL-8228 AC3 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attribu
    # Decision override (D17): identity attributes can be edited only while the request is 'In review'.
    # GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default
    # identity attributes have been defined for the onboarding template WHEN I navigate to
    # the Identity Attributes tab of an onboarding request associated with the template
    # AND click the "Add Attribute" button THEN I can select a new attribute and add it to
    # the onboarding request
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the identity attributes "{CODE:6}"
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Identity Attributes"
    And the user clicks "Add Attribute"
    And the user picks "{CODE:7}" in the dialog
    And the user clicks "Add" in the dialog
    Then the page shows "{CODE:7}"

  @ui @AC_SIMPL-8228_AC4 @D17
  Scenario: SIMPL-8228 AC4 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attribu
    # Decision override (D17): identity attributes can be edited only while the request is 'In review'.
    # GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default
    # identity attributes have been defined for the onboarding template WHEN I add a new
    # identity attribute to the onboarding request via pop-up window AND click on the SAVE
    # button THEN the new attribute list is saved along the onboarding request
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the identity attributes "{CODE:6}"
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Identity Attributes"
    And the user clicks "Add Attribute"
    And the user picks "{CODE:7}" in the dialog
    And the user clicks "Add" in the dialog
    And the user clicks "Save"
    Then the onboarding request "R" has the identity attribute "{CODE:7}"
    And the onboarding request "R" has the identity attribute "{CODE:6}"

  @ui @AC_SIMPL-8228_AC5 @D17
  Scenario: SIMPL-8228 AC5 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default identity attribu
    # Decision override (D17): identity attributes can be edited only while the request is 'In review'.
    # GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND some default
    # identity attributes have been defined for the onboarding template WHEN I click the
    # "trash" icon of an identity attribute AND click on the SAVE button THEN the identity
    # attribute is deleted from the onboarding request
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the identity attributes "{CODE:6}"
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Identity Attributes"
    And the user clicks the trash icon of "{CODE:6}"
    And the user clicks "Save"
    Then the onboarding request "R" does not have the identity attribute "{CODE:6}"

  @ui @AC_SIMPL-8228_AC6 @D17
  Scenario: SIMPL-8228 AC6 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND the onboarding request is IN
    # Decision override (D17): approval without identity attributes is refused (400 preconditionNotMet); the status stays 'In review'. No 'onboard anyway' pop-up.
    # GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND the onboarding
    # request is IN REVIEW AND neither default identity attributes nor custom ones are
    # associated to the onboarding request WHEN I try to approve the onboarding request
    # THEN I should see a pop-up message warning me that the participant will be onboarded
    # without identity attributes.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has no identity attribute
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Approve"
    And the user tries to confirm the dialog
    Then the onboarding request status stays "IN_REVIEW" for 3 seconds
    And the page shows the request status "In review"

  @ui @AC_SIMPL-8228_AC7 @D17
  Scenario: SIMPL-8228 AC7 GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND the onboarding request is IN
    # GIVEN I am logged in as Tier2 authorization operator (NOTARY) AND the onboarding
    # request is IN REVIEW AND some selected identity attributes have been disabled from
    # the data space WHEN I try to approve the onboarding request THEN I should see a
    # pop-up message warning me that "Attributes X, Y, Z are no longer valid for this data
    # space. Do you wish to continue without these attributes"?
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the identity attributes "{CODE:6},{CODE:7}"
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the Security Attributes Provider no longer lists the identity attribute "{CODE:7}"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Approve"
    Then the dialog shows text matching "{CODE:7}.{0,40}no longer valid for this data space"
