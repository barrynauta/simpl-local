@ui
Feature: Public start page, login, registration and landing of the applicant (UI)
  The public start page (D66) is the only entry point; registration is the Keycloak
  registration page (D3); after login an APPLICANT lands by the number of requests (D67).

  @AC_SIMPL-256_AC1 @AC_SIMPL-22684_AC1 @AC_SIMPL-23304_AC1 @D66 @D2
  Scenario: A visitor without a session sees the public start page with one entry button
    When a visitor without a session opens the page "/"
    Then the page shows the text "onboarding"
    And the page shows the button "Access the onboarding portal" enabled

  @AC_SIMPL-23304_AC1 @D66 @D68 @eidas-off
  Scenario: The entry button is shown also when the eIDAS feature is disabled
    When a visitor without a session opens the page "/"
    Then the page shows the button "Access the onboarding portal" enabled

  @AC_SIMPL-22684_AC2 @AC_SIMPL-259_AC1 @AC_SIMPL-260_AC1 @D66 @D3
  Scenario: The entry button leads to the Keycloak login page with registration
    Given a visitor without a session opens the page "/"
    When the user clicks the button "Access the onboarding portal"
    Then the Keycloak login page is shown
    And the Keycloak login page offers a link to register and a link to log in with an external identity provider when one is configured

  @AC_SIMPL-259_AC2 @AC_SIMPL-259_AC3 @D3 @negative
  Scenario: A login with invalid credentials is rejected
    Given a visitor without a session opens the page "/"
    And the user clicks the button "Access the onboarding portal"
    When the user logs in on the Keycloak page as applicant1 with a wrong password
    Then the Keycloak page shows a login error
    And the Keycloak login page is shown

  @AC_SIMPL-22684_AC3 @D3
  Scenario: Registering without an external identity provider shows the Keycloak registration form
    Given a visitor without a session opens the page "/"
    And the user clicks the button "Access the onboarding portal"
    When the user clicks the link "Register"
    Then the Keycloak registration page is shown with the fields "username, first name, last name, email, password"

  @AC_SIMPL-22684_AC4 @D3 @wip
  Scenario: The registration form asks to accept the terms and conditions when Keycloak enables them
    # Terms and conditions are a Keycloak realm setting outside this build (D3); the test
    # realm of E1 does not enable them, so this cannot run against the test stack.
    Given a visitor without a session opens the page "/"
    And the user clicks the button "Access the onboarding portal"
    When the user clicks the link "Register"
    Then the page shows the text "terms and conditions"

  @AC_SIMPL-22684_AC5 @AC_SIMPL-23302_AC1 @D3 @D67
  Scenario: After registration a new user lands on the request creation form
    Given a visitor without a session opens the page "/"
    And the user clicks the button "Access the onboarding portal"
    And the user clicks the link "Register"
    When the user registers the new account "fresh" on the Keycloak registration page
    Then the page "/onboarding/application/create-onboarding-request" is shown
    And the page shows the field "Organisation name"
    And the page shows the field "Participant type"
    And the page does not show the field "First name"
    And the page does not show the field "Last name"
    And the page does not show the field "Email"

  @AC_SIMPL-22684_AC6 @D67
  Scenario: After logging out and in again a user without a request lands on the creation form
    Given a new user "fresh" without a Simpl role
    And the user logs in on the Keycloak page as fresh
    And the user logs out of the onboarding UI
    And a visitor without a session opens the page "/"
    And the user clicks the button "Access the onboarding portal"
    When the user logs in on the Keycloak page as fresh
    Then the page "/onboarding/application/create-onboarding-request" is shown

  @AC_SIMPL-260_AC2 @AC_SIMPL-260_AC3 @AC_SIMPL-21608_AC4 @D67
  Scenario: An applicant with exactly one request lands on its detail page
    Given a new user "solo" with the role "APPLICANT"
    And solo has an onboarding request "R1"
    And a visitor without a session opens the page "/"
    And the user clicks the button "Access the onboarding portal"
    When the user logs in on the Keycloak page as solo
    Then the detail page of the request "R1" is shown

  @AC_SIMPL-22676_AC2 @D67 @D34
  Scenario: An applicant with more than one request lands on the request list
    Given a new user "multi" with the role "APPLICANT"
    And multi has an onboarding request "R1"
    And multi has an onboarding request "R2"
    And a visitor without a session opens the page "/"
    And the user clicks the button "Access the onboarding portal"
    When the user logs in on the Keycloak page as multi
    Then the page "/onboarding/application/onboarding-requests" is shown
    And the page shows the button "Create new onboarding request" enabled
    And the table lists the request "R1"
    And the table lists the request "R2"
    And the table is paginated
    And the page shows a table with the columns "Request Status, Organisation Name, Participant Type, Request Date, Last update date, Actions"
    And the table can be filtered by "Request Status, Organisation name"
    And the table can be sorted by "Organisation Name, Request Date, Last update date"

  @AC_SIMPL-22676_AC1 @D67
  Scenario: An applicant without a request lands on the creation form and the list explains how to start
    # D67 decides the landing (creation form); the list page keeps the AC's empty message.
    Given a new user "empty" with the role "APPLICANT"
    And a visitor without a session opens the page "/"
    And the user clicks the button "Access the onboarding portal"
    And the user logs in on the Keycloak page as empty
    And the page "/onboarding/application/create-onboarding-request" is shown
    When the user opens the request list page
    Then the page shows the text "There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info."
    And the page shows the button "Create new onboarding request" enabled

  @AC_SIMPL-22676_AC4 @D2
  Scenario: The legacy additional request page redirects to the request list
    Given applicant1 is logged in to the onboarding UI
    When the user opens the page "/onboarding/application/additional-request"
    Then the page "/onboarding/application/onboarding-requests" is shown

  @AC_SIMPL-23304_AC2 @D66
  Scenario: The legacy request page asks a visitor without a session to log in
    When a visitor without a session opens the page "/onboarding/application/request"
    Then the Keycloak login page is shown

  @AC_SIMPL-23304_AC3 @D67
  Scenario: The legacy request page redirects an applicant with a request to its details
    Given a new user "solo" with the role "APPLICANT"
    And solo has an onboarding request "R1"
    And solo is logged in to the onboarding UI
    When the user opens the page "/onboarding/application/request"
    Then the detail page of the request "R1" is shown

  @AC_SIMPL-23304_AC4 @D67
  Scenario: The legacy request page redirects an applicant without a request to the creation form
    Given a new user "empty" with the role "APPLICANT"
    And empty is logged in to the onboarding UI
    When the user opens the page "/onboarding/application/request"
    Then the page "/onboarding/application/create-onboarding-request" is shown

  @AC_SIMPL-21608_AC3 @D67 @D14 @D74 @E1
  Scenario: After an eIDAS login a user without a request lands on the creation form
    # D74 keeps AC3 live; its form fields are read as D14 decides (name and e-mail come from the token).
    # eidas1 is the E1 user whose token carries authProvider EIDAS (review SR-45).
    # The creation form needs a configured template (SIMPL-24286/AC1); added in step 60, the
    # scenario relied on a template left by another scenario.
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And eidas1 holds 0 onboarding requests in total
    When eidas1 is logged in to the onboarding UI
    Then the page "/onboarding/application/create-onboarding-request" is shown
    And the page shows the field "Organisation name"
    And the page shows the field "Organization contact email"
    And the page shows the field "Participant type"
    And the page does not show the field "First name"
    And the page does not show the field "Last name"

  @AC_SIMPL-21608_AC4 @D67
  Scenario: An eIDAS user with one request lands on its detail page
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And eidas1 has an onboarding request "R1"
    # eidas1 is shared: it must hold exactly this one request (review SR-32)
    And eidas1 holds 1 onboarding requests in total
    When eidas1 is logged in to the onboarding UI
    Then the detail page of the request "R1" is shown
