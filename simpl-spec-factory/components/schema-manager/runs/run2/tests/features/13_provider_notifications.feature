@mail
Feature: Provider notifications by e-mail (D25, D41)
  One e-mail per event to every Provider, for resource description schemas only, sent after the
  change is stored, never on a failed request. Subjects: 'SIMPL New Schema Published',
  'SIMPL New Schema Version Published', 'SIMPL Schema Revoked'. E-mails are matched to a scenario
  by the unique schema name in their text.

  @AC_SIMPL-14709_AC1 @AC_SIMPL-33694_AC1 @D25 @serial
  Scenario: Publishing a new resource description schema notifies the Providers
    Given no resource description schema of resource type "Data" is PUBLISHED
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 201
    And a Provider e-mail "SIMPL New Schema Published" is sent for "A"
    And the e-mail holds the lines "Name,Title,Version,Description,Resource Type" with the values of "A"

  @AC_SIMPL-14712_AC1 @AC_SIMPL-33694_AC2 @D25 @serial
  Scenario: Publishing a new version notifies the Providers with the changelog
    Given a resource description schema "A" of resource type "Application" that is PUBLISHED
    And I am "ga-admin"
    When I create a new version of "A"
    Then the response status is 201
    And a Provider e-mail "SIMPL New Schema Version Published" is sent for "A"
    And the e-mail holds the lines "Name,Title,Version,Description,Resource Type,Changelog,Event occurrence date,Follow-up actions" with the values of "A"

  @AC_SIMPL-14791_AC1 @AC_SIMPL-33694_AC3 @D25 @serial
  Scenario: Revoking a resource description schema notifies the Providers
    Given a resource description schema "A" of resource type "Infrastructure" that is PUBLISHED
    And I am "ga-admin"
    When I revoke "A"
    Then the response status is 200
    And a Provider e-mail "SIMPL Schema Revoked" is sent for "A"
    And the e-mail holds the lines "Name,Event occurrence date" with the values of "A"

  @D25 @D7 @serial
  Scenario: A schema stored as REVOKED gets the published e-mail followed by the revoked e-mail
    Given a resource description schema "Old" of resource type "Data" that is PUBLISHED
    And I am "ga-admin"
    When I create the resource description schema "New" of resource type "Data"
    Then the response status is 201
    And a Provider e-mail "SIMPL New Schema Published" is sent for "New"
    And a Provider e-mail "SIMPL Schema Revoked" is sent for "New"
    And the e-mail "SIMPL New Schema Published" for "New" is sent before the e-mail "SIMPL Schema Revoked"

  @D25 @D12 @serial
  Scenario: A new version of a revoked schema still gets the version e-mail
    Given a resource description schema "Old" of resource type "Application" that is PUBLISHED
    And a resource description schema "New" of resource type "Application"
    And I am "ga-admin"
    When I create a new version of "New"
    Then the response status is 201
    And a Provider e-mail "SIMPL New Schema Version Published" is sent for "New"

  @AC_SIMPL-14709_AC2 @AC_SIMPL-33694_AC4 @D25 @negative
  Scenario: A failed create sends no e-mail
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "syntax_error.ttl"
    Then the response status is 400
    And no Provider e-mail is sent for "A"

  @AC_SIMPL-14709_AC2 @AC_SIMPL-33694_AC4 @D25 @D4 @negative
  Scenario: A create rejected for an existing name sends no e-mail for the attempt
    Given a resource description schema "A" of resource type "Data"
    And a Provider e-mail "SIMPL New Schema Published" is sent for "A"
    And I am "ga-admin"
    When I create the schema "A" again
    Then the response status is 409
    And there is still only the e-mail "SIMPL New Schema Published" of the first create for "A"

  @AC_SIMPL-14712_AC2 @AC_SIMPL-33694_AC4 @D25 @negative
  Scenario: A failed new version sends no e-mail
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A" from the file "data_missing_edc_connector.ttl"
    Then the response status is 400
    And no Provider e-mail "SIMPL New Schema Version Published" is sent for "A"

  @AC_SIMPL-14712_AC3 @D25 @D27 @negative
  Scenario: A new version refused for a missing role sends no e-mail
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I create a new version of "A"
    Then the response status is 403
    And no Provider e-mail "SIMPL New Schema Version Published" is sent for "A"

  @AC_SIMPL-14791_AC2 @AC_SIMPL-33694_AC4 @D10 @D25 @negative @serial
  Scenario: A failed revoke sends no e-mail
    Given a resource description schema "A" of resource type "Data" that is REVOKED
    And a Provider e-mail "SIMPL Schema Revoked" is sent for "A"
    And I am "ga-admin"
    When I revoke "A"
    Then the response status is 409
    And there is still only the e-mail "SIMPL Schema Revoked" of the first revoke for "A"

  @AC_SIMPL-33694_AC5 @D25 @serial
  Scenario: Federated search schema changes send no Provider e-mail
    Given no federated search schema is PUBLISHED
    And I am "ga-admin"
    When I create the federated search schema "S"
    Then the response status is 201
    When I create a new version of "S"
    Then the response status is 201
    When I revoke "S"
    Then the response status is 200
    And no Provider e-mail is sent for "S"

  @AC_SIMPL-14709_AC1 @AC_SIMPL-14712_AC1 @AC_SIMPL-14791_AC1 @AC_SIMPL-33694_AC1 @AC_SIMPL-33694_AC2 @AC_SIMPL-33694_AC3 @D25 @D41 @provider-addresses @serial
  Scenario: Every Provider and no other participant gets the e-mail of each event
    # Needs PROVIDER_EMAILS and NON_PROVIDER_EMAILS from the participant stub data (D41);
    # skipped with a reason when they are not set.
    Given no resource description schema of resource type "Data" is PUBLISHED
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then a Provider e-mail "SIMPL New Schema Published" is sent for "A"
    And the e-mails go to every Provider and to no other participant
    When I create a new version of "A"
    Then a Provider e-mail "SIMPL New Schema Version Published" is sent for "A"
    And the e-mails go to every Provider and to no other participant
    When I revoke "A"
    Then a Provider e-mail "SIMPL Schema Revoked" is sent for "A"
    And the e-mails go to every Provider and to no other participant
