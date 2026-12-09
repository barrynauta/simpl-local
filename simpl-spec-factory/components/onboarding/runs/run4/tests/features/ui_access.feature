@ui
Feature: UI public page, login, registration and landing routes
  Browser scenarios. The steps are Gherkin only until step 60 adds the browser steps. The UI is at UI_URL, the
  eIDAS-off UI at EIDAS_OFF_UI_URL. The public page has one button that starts the Keycloak login (D66).
  Registration is the Keycloak page (D3). After login an applicant lands on the request list; the legacy creation
  route leads to the creation page (D67 as built). Pages are split by role, with an access denied page (D27).

  @AC_SIMPL-246_AC1 @AC_SIMPL-255_AC1 @AC_SIMPL-22684_AC1 @AC_SIMPL-23304_AC1 @D66
  Scenario: The public page offers one button to the onboarding portal
    Given in the UI, I am a visitor without a session
    When in the UI, I open the public onboarding page
    Then in the UI, I see the title and a short text on onboarding
    And in the UI, I see the button "Access the onboarding portal"

  @AC_SIMPL-23304_AC1 @D66 @D68
  Scenario: The public page shows the same button when eIDAS is disabled
    Given in the UI, I am a visitor without a session on the eIDAS-off UI
    When in the UI, I open the public onboarding page
    Then in the UI, I see the button "Access the onboarding portal"

  @AC_SIMPL-256_AC1 @D66
  Scenario: The public page summarises the onboarding procedure and offers registration through the portal button
    Given in the UI, I am a visitor without a session
    When in the UI, I open the public onboarding page
    Then in the UI, I see a short text that summarises the onboarding procedure
    And in the UI, the button "Access the onboarding portal" leads to the Keycloak page where I can register

  @AC_SIMPL-22684_AC2 @AC_SIMPL-246_AC1 @AC_SIMPL-255_AC1 @D66 @D3
  Scenario: The portal button leads to the Keycloak login page with registration and the eIDAS link
    Given in the UI, I am a visitor without a session
    When in the UI, I click "Access the onboarding portal"
    Then in the UI, I am on the Keycloak login page of the onboarding realm
    And in the UI, the page lets me log in with an existing account or register a new one
    And in the UI, the page contains the link to authenticate with eIDAS

  @AC_SIMPL-22684_AC3 @D3
  Scenario: The Keycloak registration form asks username, names, e-mail and password
    Given in the UI, I am on the Keycloak login page of the onboarding realm
    When in the UI, I click "Register"
    Then in the UI, I see the fields username, first name, last name, email and password

  @AC_SIMPL-22684_AC4 @D3 @wip
  Scenario: The registration form shows the terms and conditions when the realm enables them
    Given in the UI, the terms and conditions are enabled in the onboarding realm with custom labels
    When in the UI, I click "Register" on the Keycloak login page
    Then in the UI, the registration form shows the terms and conditions
    And in the UI, I cannot register without accepting them

  @AC_SIMPL-22684_AC5 @AC_SIMPL-23302_AC1 @D67 @D3
  Scenario: A newly registered applicant lands on the request list with the creation button
    Given in the UI, I register a new account "ui{RID}" on the Keycloak registration form
    When in the UI, the registration is completed
    Then in the UI, I am on the onboarding request list page
    And in the UI, I see a button to create my first onboarding request

  @AC_SIMPL-22684_AC6 @D67
  Scenario: A registered applicant without requests logs in again and lands on the request list
    Given in the UI, I have registered a new account "ui{RID}" and logged out
    When in the UI, I log in with the new account
    Then in the UI, I am on the onboarding request list page

  @AC_SIMPL-259_AC1 @AC_SIMPL-260_AC1
  Scenario: A visitor opening a protected applicant page is sent to the Keycloak login page
    Given in the UI, I am a visitor without a session
    When in the UI, I open the onboarding request list page directly
    Then in the UI, I am on the Keycloak login page of the onboarding realm

  @AC_SIMPL-259_AC2 @negative
  Scenario: Invalid credentials are refused at the Keycloak login page
    Given in the UI, I am on the Keycloak login page of the onboarding realm
    When in the UI, I log in as "nobody{RID}" with password "wrong"
    Then in the UI, I see the Keycloak error for invalid credentials
    And in the UI, I am still not logged in to the onboarding site

  @AC_SIMPL-260_AC2 @AC_SIMPL-260_AC3 @D67
  Scenario: An applicant with valid credentials is logged in and reaches the request list
    Given in the UI, I am on the Keycloak login page of the onboarding realm
    When in the UI, I log in as applicant1
    Then in the UI, I am on the onboarding request list page
    When in the UI, I open the public onboarding page again
    And in the UI, I click "Access the onboarding portal"
    Then in the UI, I reach the onboarding request list page without a new login

  @AC_SIMPL-246_AC2 @AC_SIMPL-246_AC3 @D27
  Scenario: A T2IAA_M user logs in and reaches the template administration pages
    Given in the UI, I am on the Keycloak login page of the authority realm
    When in the UI, I log in as manager1
    Then in the UI, I see the onboarding procedure templates page

  @AC_SIMPL-255_AC2 @AC_SIMPL-255_AC3 @AC_SIMPL-271_AC1 @AC_SIMPL-271_AC2 @AC_SIMPL-271_AC3 @D27 @negative
  Scenario: An authority user with neither role is refused the administration pages
    Given in the UI, I am on the Keycloak login page of the authority realm
    When in the UI, I log in as other1
    Then in the UI, I see the access denied page
    And in the UI, I cannot open the onboarding request administration list
    And in the UI, I cannot open the onboarding procedure templates page

  @AC_SIMPL-272_AC1 @AC_SIMPL-272_AC2 @AC_SIMPL-272_AC3 @D27
  Scenario: A NOTARY logs in and reaches the request administration dashboard
    Given in the UI, I am a visitor without a session
    When in the UI, I open the administration dashboard
    Then in the UI, I am on the Keycloak login page of the authority realm
    When in the UI, I log in as notary1
    Then in the UI, I see the onboarding request administration list

  @AC_SIMPL-271_AC3 @D27 @negative
  Scenario: A T2IAA_M user without NOTARY role cannot reach the request administration pages
    Given in the UI, I am logged in as manager1
    When in the UI, I open the onboarding request administration list
    Then in the UI, I see the access denied page

  @AC_SIMPL-246_AC3 @D27 @negative
  Scenario: A NOTARY without T2IAA_M cannot reach the template pages
    Given in the UI, I am logged in as notary1
    When in the UI, I open the onboarding procedure templates page
    Then in the UI, I see the access denied page

  @D27
  Scenario: A user with both roles reaches both page groups
    Given in the UI, I am logged in as both1
    When in the UI, I open the onboarding procedure templates page
    Then in the UI, I see the onboarding procedure templates page
    When in the UI, I open the onboarding request administration list
    Then in the UI, I see the onboarding request administration list

  @AC_SIMPL-23304_AC2
  Scenario: The legacy creation route asks a visitor to log in
    Given in the UI, I am a visitor without a session
    When in the UI, I open "/onboarding/application/request"
    Then in the UI, I am on the Keycloak login page of the onboarding realm

  @AC_SIMPL-23304_AC3 @AC_SIMPL-23304_AC4 @D67
  Scenario: The legacy creation route leads a logged-in applicant to the creation page
    Given in the UI, I am logged in as applicant2
    When in the UI, I open "/onboarding/application/request"
    Then in the UI, I am on the new onboarding request creation page

  @AC_SIMPL-22676_AC4 @D67
  Scenario: The legacy additional request page leads to the request list
    Given in the UI, I am logged in as applicant1
    When in the UI, I open "/onboarding/application/additional-request"
    Then in the UI, I am on the onboarding request list page

  @AC_SIMPL-21608_AC3 @D67
  Scenario: An applicant logging in through eIDAS lands on the request list
    Given in the UI, I am on the Keycloak login page of the onboarding realm
    When in the UI, I log in through eIDAS as eidas1
    Then in the UI, I am on the onboarding request list page

  @AC_SIMPL-21608_AC4 @D67
  Scenario: An eIDAS applicant with an earlier request finds it after login
    Given eidas1 has an onboarding request "R1"
    When in the UI, I log in through eIDAS as eidas1
    Then in the UI, I am on the onboarding request list page
    And in the UI, the list shows request "R1"
