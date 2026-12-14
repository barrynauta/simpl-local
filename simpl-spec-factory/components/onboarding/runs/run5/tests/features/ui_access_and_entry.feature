@ui
Feature: UI access: public start page, login, registration and landing pages
  Gherkin only. Step 60 adds the browser steps.
  The public start page is the page at / (D66). Registration is the Keycloak registration page (D3).
  After login every applicant lands on the request list (D2, D67 as built). The administration pages
  are split by role: T2IAA_M reaches the template pages, NOTARY the request pages, a user with neither
  sees an 'Access denied' page (D27).

  # ------------------------------------------------------------------ public start page (D66)

  @ui @AC_SIMPL-256_AC1 @D66
  Scenario: A visitor sees a short text on onboarding on the public start page
    Given a visitor without a session
    When the visitor opens the public start page
    Then the page shows the title of the onboarding site
    And the page shows a short text about the onboarding procedure
    And the page shows the button "Access the onboarding portal"

  @ui @AC_SIMPL-22684_AC1 @AC_SIMPL-23304_AC1 @D66 @D68
  Scenario Outline: The start page shows "Access the onboarding portal" whether eIDAS is <eidas>
    Given the UI runs with the eIDAS feature <eidas>
    And a visitor without a session
    When the visitor opens the public start page
    Then the page shows the button "Access the onboarding portal"
    And the page does not show the button "Login with eIDAS"

    Examples:
      | eidas    |
      | enabled  |
      | disabled |

  @ui @AC_SIMPL-22684_AC2 @AC_SIMPL-246_AC1 @AC_SIMPL-255_AC1 @D66 @D3
  Scenario: The portal button leads to the Keycloak login page with registration and external providers
    Given the UI runs with the eIDAS feature enabled
    And a visitor without a session
    When the visitor opens the public start page
    And the visitor clicks the button "Access the onboarding portal"
    Then the Keycloak login page is shown
    And the Keycloak login page offers a link to register a new account
    And the Keycloak login page offers a link to log in with eIDAS

  @ui @AC_SIMPL-22684_AC3 @D3
  Scenario: The Keycloak registration form asks for username, first name, last name, e-mail and password
    Given a visitor without a session
    When the visitor opens the public start page
    And the visitor clicks the button "Access the onboarding portal"
    And the visitor clicks the link "Register" on the Keycloak login page
    Then the Keycloak registration form has the fields "username, first name, last name, email, password, password confirmation"

  @ui @AC_SIMPL-22684_AC4 @D3
  Scenario: With terms and conditions enabled in the realm, registration requires accepting them
    Given the onboarding realm requires terms and conditions with custom labels
    And a visitor without a session
    When the visitor opens the registration form from the public start page
    Then the Keycloak registration form shows the terms and conditions
    When the visitor fills the registration form for a new user "reg-{RID}" without accepting the terms
    Then the registration is refused by Keycloak
    And the realm setting for terms and conditions is restored after the scenario

  # ------------------------------------------------------------------ login, access denied (D26, D27)

  @ui @AC_SIMPL-259_AC1 @AC_SIMPL-260_AC1 @AC_SIMPL-271_AC1 @AC_SIMPL-272_AC1 @D27
  Scenario Outline: A visitor without a session who opens <page> is sent to the Keycloak login page
    Given a visitor without a session
    When the visitor opens <page>
    Then the Keycloak login page is shown

    Examples:
      | page                                |
      | the applicant request list          |
      | the administration request list     |
      | the administration template list    |

  @ui @AC_SIMPL-259_AC2 @AC_SIMPL-246_AC2 @AC_SIMPL-255_AC2 @negative
  Scenario: Wrong credentials on the Keycloak login page do not authenticate
    Given a visitor without a session
    When the visitor opens the applicant request list
    And the visitor logs in on the Keycloak login page as "applicant1" with the password "wrong-{RID}"
    Then the Keycloak login page shows an error about invalid credentials
    And the visitor is not logged in to the onboarding UI

  @ui @AC_SIMPL-260_AC2 @AC_SIMPL-260_AC3 @AC_SIMPL-246_AC2 @D2 @D67
  Scenario: An applicant with an account logs in and lands on the request list
    Given a visitor without a session
    When the visitor opens the applicant request list
    And the visitor logs in on the Keycloak login page as "applicant1"
    Then the browser shows the applicant request list

  @ui @AC_SIMPL-246_AC3 @D27
  Scenario: A template manager (T2IAA_M) logs in and reaches the onboarding procedure template pages
    Given a visitor without a session
    When the visitor opens the administration template list
    And the visitor logs in on the Keycloak login page as "manager1"
    Then the browser shows the administration template list
    When "manager1" opens the administration request list
    Then the page shows the text "Access denied"

  @ui @AC_SIMPL-255_AC3 @D27 @negative
  Scenario Outline: <user>, without the T2IAA_M role, is refused the template pages
    Given "<user>" is logged in to the onboarding UI
    When "<user>" opens the administration template list
    Then the page shows the text "Access denied"
    And the page does not show the template list

    Examples:
      | user    |
      | notary1 |
      | other1  |

  @ui @AC_SIMPL-271_AC2 @AC_SIMPL-271_AC3 @D27 @negative
  Scenario Outline: <user>, without the NOTARY role, is refused the request administration pages
    Given a visitor without a session
    When the visitor opens the administration request list
    And the visitor logs in on the Keycloak login page as "<user>"
    Then the page shows the text "Access denied"
    And the page does not show the request table

    Examples:
      | user     |
      | manager1 |
      | other1   |

  @ui @AC_SIMPL-272_AC2 @AC_SIMPL-272_AC3 @D27
  Scenario: A NOTARY logs in and reaches the request administration dashboard
    Given a visitor without a session
    When the visitor opens the administration request list
    And the visitor logs in on the Keycloak login page as "notary1"
    Then the browser shows the administration request list

  @ui @D27
  Scenario: A user with both NOTARY and T2IAA_M reaches both administration areas
    Given "both1" is logged in to the onboarding UI
    When "both1" opens the administration request list
    Then the browser shows the administration request list
    When "both1" opens the administration template list
    Then the browser shows the administration template list

  # ------------------------------------------------------------------ landing after login (D2, D67)

  @ui @AC_SIMPL-22676_AC1 @AC_SIMPL-22684_AC5 @AC_SIMPL-23302_AC1 @D2 @D67 @D3
  Scenario: A newly registered applicant lands on an empty request list with a create button
    Given a visitor without a session
    When the visitor registers in Keycloak from the public start page as a new user "reg-{RID}"
    Then the browser shows the applicant request list
    And the page shows the text "There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the required info."
    And the page shows the button to create an onboarding request
    And the account "reg-{RID}" is removed after the scenario

  @ui @AC_SIMPL-22684_AC6 @D2 @D67
  Scenario: A registered applicant who logs out and in again lands on the request list
    Given "newuser1" has no onboarding request
    And a visitor without a session
    When the visitor opens the public start page
    And the visitor clicks the button "Access the onboarding portal"
    And the visitor logs in on the Keycloak login page as "newuser1"
    Then the browser shows the applicant request list
    And the page shows the button to create an onboarding request

  @ui @AC_SIMPL-22676_AC2 @AC_SIMPL-21608_AC4 @D2 @D67 @D28 @D34
  Scenario: An applicant with requests lands on the paginated list of their requests
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R1" for the organisation "Org {RID} one"
    When the visitor logs in from the public start page as "applicant1"
    Then the browser shows the applicant request list
    And the page shows the button to create an onboarding request
    And the request table has the columns "Request Status, Organisation Name, Participant Type, Request Date, Last change date, Actions"
    And the request table has a row with the organisation "Org {RID} one" and the status label "In progress"
    And the request list can be filtered by "Request Status" and "Organisation name"
    And the request list can be sorted by "Organisation Name, Request Date, Last change date"

  @ui @AC_SIMPL-21608_AC3 @D14 @D68 @D2
  Scenario: An eIDAS user without a request lands on the list and opens a creation form without personal fields
    Given the UI runs with the eIDAS feature enabled
    And "eidas1" has no onboarding request
    When the visitor logs in from the public start page as "eidas1" through eIDAS
    Then the browser shows the applicant request list
    When "eidas1" clicks the button to create an onboarding request
    Then the creation form has the fields "organisation name, organisation contact email, participant type"
    And the creation form does not ask for first name, last name or e-mail

  # ------------------------------------------------------------------ legacy routes (D67, SIMPL-23304, SIMPL-22676)

  @ui @AC_SIMPL-23304_AC2
  Scenario: The legacy creation route sends a visitor without a session to the Keycloak login page
    Given a visitor without a session
    When the visitor opens the legacy page "/onboarding/application/request"
    Then the Keycloak login page is shown

  @ui @AC_SIMPL-23304_AC3 @AC_SIMPL-23304_AC4 @D67
  Scenario Outline: The legacy creation route sends a logged in applicant <who> to the creation page
    # D67 as built: the legacy URL application/request redirects to the creation page in both cases.
    # The criteria literally say 'details of my request' for AC3; see coverage/ui.md.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And <setup>
    And "<user>" is logged in to the onboarding UI
    When "<user>" opens the legacy page "/onboarding/application/request"
    Then the browser shows the onboarding request creation page

    Examples:
      | who                 | user       | setup                                           |
      | with a request      | applicant1 | "applicant1" has an onboarding request "R1"     |
      | without any request | newuser1   | "newuser1" has no onboarding request            |

  @ui @AC_SIMPL-22676_AC4
  Scenario: The legacy additional-request route sends the applicant to the request list
    Given "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the legacy page "/onboarding/application/additional-request"
    Then the browser shows the applicant request list
