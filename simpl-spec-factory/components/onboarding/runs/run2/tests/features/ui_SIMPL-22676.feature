@ui
Feature: [IMPROVEMENT] Applicant to manage multiple onboarding requests
  UI criteria of SIMPL-22676. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-22676_AC1 @D67 @D15
  Scenario: SIMPL-22676 AC1 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
    # Decision override (D67): the applicant lands by request count: no request -> the creation form, one -> its detail, more than one -> the list (not always the list).
    # GIVEN that I am a user wanting to create a new onboarding request on behalf of my
    # organisation And I have not created onboarding requests in the past When I click on
    # the Access Onboarding Portal in the Onboarding home page
    # (onboarding/application/info) And I login using my account Then I am redirected to
    # the onboarding request list page (/onboarding/application/onboarding-requests) And I
    # see a message stating "There are no onboarding requests currently available for this
    # profile. To start a request click the button below and fill in the required info."
    # And I see a button to create my first onboarding request
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser2" has no onboarding request
    And a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    And the user logs in on the Keycloak page as "newuser2"
    Then the user is back in the onboarding UI
    And the page shows the request creation form

  @ui @AC_SIMPL-22676_AC2 @D67 @D15
  Scenario: SIMPL-22676 AC2 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
    # Decision override (D67): with one request the applicant lands on its detail; the list only with more than one.
    # GIVEN that I am a user wanting to create a new onboarding request on behalf of my
    # organisation And I have created onboarding requests in the past When I click on the
    # Access Onboarding Portal in the Onboarding home page (onboarding/application/info)
    # And I login using my account Then I am redirected to the onboarding request list
    # page (/onboarding/application/onboarding-requests) And I see a button to create a
    # new onboarding request And I see the paginated list of my onboarding requests And
    # for each onboarding request, I see the columns Request Status, Organisation Name,
    # Participant Type, Request Date, Last change date, Actions And I can filter the list
    # by Request Status and Organisation name And I can sort by Organisation Name, Request
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has created an onboarding request "R1" for "CONSUMER"
    And "applicant1" has created an onboarding request "R2" for "CONSUMER"
    And a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    And the user logs in on the Keycloak page as "applicant1"
    Then the user is back in the onboarding UI
    And the page shows the list of onboarding requests with "R1"
    And the table shows a row with "{ORG:R2}"
    And the table shows the columns "Status, Organisation Name, Participant Type, Request Date, Last change date|Last update date, Actions"
    And the page shows the field "Status"
    And the page shows the field "Organisation name"
    And the page shows a control matching "new onboarding request|create"

  @ui @AC_SIMPL-22676_AC3 @D67 @D15
  Scenario: SIMPL-22676 AC3 GIVEN that I am logged in as an Applicant And I navigate to the list of my onboarding requests
    # GIVEN that I am logged in as an Applicant And I navigate to the list of my
    # onboarding requests When I click on the eye icon in the Actions column Then I am
    # redirected to the onboarding request details page
    # (/onboarding/application/onboarding-requests/(onboardingRequestId))
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has created an onboarding request "R1" for "CONSUMER"
    And "applicant1" has created an onboarding request "R2" for "CONSUMER"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R1" from the Actions column
    Then the page shows the detail of the onboarding request "R1"
    And the address is "/onboarding/application/onboarding-requests/{REQ:R1}"

  @ui @AC_SIMPL-22676_AC4 @D67 @D15
  Scenario: SIMPL-22676 AC4 GIVEN that I am logged in as an Applicant When I open the legacy page (/onboarding/application/
    # GIVEN that I am logged in as an Applicant When I open the legacy page
    # (/onboarding/application/additional-request) Then I am redirected to the onboarding
    # request list page (/onboarding/application/onboarding-requests)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has created an onboarding request "R1" for "CONSUMER"
    And "applicant1" has created an onboarding request "R2" for "CONSUMER"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the path "/onboarding/application/additional-request"
    Then the address is "/onboarding/application/onboarding-requests"
    And the page shows the list of onboarding requests with "R1"

  @ui @AC_SIMPL-22676_AC5 @D67 @D15
  Scenario: SIMPL-22676 AC5 GIVEN that I am logged in as applicant When I navigate to the onboarding request details page (
    # GIVEN that I am logged in as applicant When I navigate to the onboarding request
    # details page (/onboarding/application/onboarding-requests/(onboardingRequestId)) And
    # the onboarding request does not belong to me or does not exist Then I see a page
    # stating that the user does not have the permissions to see the page
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant2" has created an onboarding request "OTHER" for "CONSUMER"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the path "/onboarding/application/onboarding-requests/{REQ:OTHER}"
    Then the page shows text matching "permission|access denied|not allowed|not authori[sz]ed"
    And the page does not show "{ORG:OTHER}"

  @ui @AC_SIMPL-22676_AC6 @D67 @D15
  Scenario: SIMPL-22676 AC6 GIVEN that I am logged in as applicant When I create a new onboarding request Then I am redirec
    # GIVEN that I am logged in as applicant When I create a new onboarding request Then I
    # am redirected to the newly created onboarding request detailed page
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "UI Org {RID}"
    And the user fills "contact email" with "ui-{RID}@example.org"
    And the user selects "Consumer" in "Participant type"
    And the user clicks "Submit"
    Then the page shows the detail of the newest onboarding request of "applicant1"
