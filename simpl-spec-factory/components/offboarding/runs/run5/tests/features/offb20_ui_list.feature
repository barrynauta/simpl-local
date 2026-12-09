@ui @OFFB-20 @D129 @E109
Feature: OFFB-20 [UI] The participant list shows the status of each participant

  # Gherkin only: step 60 adds the browser steps (features/steps/ui_steps.py holds placeholders).

  @AC_OFFB-20_AC1 @D111
  Scenario: a status column
    Given in the UI I am logged in with a role that may read the participant list
    When in the UI I view the participant list
    Then in the UI I see a status column with Active, Offboarding or Offboarded

  @AC_OFFB-20_AC2
  Scenario: the detail page shows the status
    Given in the UI I am logged in with a role that may read the participant list
    When in the UI I open the detail page of a participant
    Then in the UI I see its status

  @AC_OFFB-20_AC3
  Scenario: an OFFBOARDED participant is listed
    Given in the UI participant P has status OFFBOARDED
    When in the UI I view the participant list without a filter
    Then in the UI P is listed with status Offboarded

  @AC_OFFB-20_AC4
  Scenario: filter on Offboarded
    Given in the UI the list holds Active, Offboarding and Offboarded participants
    When in the UI I filter the list on status Offboarded
    Then in the UI only Offboarded participants are shown

  @AC_OFFB-20_AC5
  Scenario: OFFBOARDING is not shown as final
    Given in the UI participant P has status OFFBOARDING
    When in the UI a user with IATTR_M views the participant list
    Then in the UI P is shown with status Offboarding, not as final, with the repeat action
    And in the UI a NOTARY user sees the same status without the repeat action

  @AC_OFFB-20_AC6
  Scenario: clearing the filter
    Given in the UI the list is filtered on Offboarded
    When in the UI I clear the filter
    Then in the UI participants of every status are shown again

  @AC_OFFB-20_AC7
  Scenario: filter on two statuses
    Given in the UI the list holds Active, Offboarding and Offboarded participants
    When in the UI I filter on Active and Offboarding
    Then in the UI both statuses are shown and no Offboarded one

  @AC_OFFB-20_AC8
  Scenario: actions while OFFBOARDING
    Given in the UI I am logged in with role IATTR_M
    When in the UI I view participant P with status OFFBOARDING
    Then in the UI Revoke is available
    And in the UI Suspend, Re-activate and Renew are disabled with their reason readable on hover and on focus

  @AC_OFFB-20_AC9
  Scenario: actions when OFFBOARDED
    Given in the UI I am logged in with role IATTR_M
    When in the UI I view participant P with status OFFBOARDED
    Then in the UI Revoke, Suspend, Re-activate and Renew are disabled with the reason readable on hover and on focus

  @AC_OFFB-20_AC10
  Scenario: the filter and the page are kept in the page address
    Given in the UI the list is filtered on Offboarding and Offboarded and shows its second page
    When in the UI I open a detail page and go back, close the dialog or reload
    Then in the UI the list shows the same filter on its second page
    And in the UI the pager shows Page 2 of the number of pages
    And in the UI changing the filter shows the first page

  @AC_OFFB-20_AC11
  Scenario: an unknown status in the page address is dropped
    Given in the UI I open the list from a page address with statuses=SUSPENDED
    When in the UI the list is loaded
    Then in the UI the unknown status is dropped before the list is read
    And in the UI I see a note that the status was ignored
