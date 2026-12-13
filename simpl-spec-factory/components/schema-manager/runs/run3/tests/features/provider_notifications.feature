Feature: Provider notifications by e-mail
  One e-mail per event to every Provider, for resource description schemas only, sent
  after the change is stored; never on a failed request (D25). The suite reads the mail
  sink of the stack (Mailpit, or the Apprise stub journal; see README).

  @AC_SIMPL-14709_AC1 @AC_SIMPL-33694_AC1 @D25 @serial
  Scenario: A new published resource description schema is announced to every Provider
    Given no resource description schema of resource type "Data" is published
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 201
    And a provider e-mail "SIMPL New Schema Published" names "A"
    And each recipient got exactly one e-mail "SIMPL New Schema Published" naming "A"
    And the provider e-mail "SIMPL New Schema Published" naming "A" went to exactly the Providers
    And the provider e-mail "SIMPL New Schema Published" naming "A" has the lines "Name, Title, Version, Description, Resource Type"
    And the provider e-mail "SIMPL New Schema Published" naming "A" contains the title
    And the provider e-mail "SIMPL New Schema Published" naming "A" contains the description
    And the provider e-mail "SIMPL New Schema Published" naming "A" contains the resource type
    And the provider e-mail "SIMPL New Schema Published" naming "A" contains the version "1"
    And the provider e-mails naming "A" have only the subjects "SIMPL New Schema Published"

  @D25 @D7 @serial
  Scenario: A new schema stored as revoked gets the published e-mail and then the revoked e-mail
    Given a published resource description schema "Old" of resource type "Application"
    When I create the resource description schema "New" of resource type "Application"
    Then the response status is 201
    And a provider e-mail "SIMPL New Schema Published" names "New"
    And a provider e-mail "SIMPL Schema Revoked" names "New"
    And the provider e-mail "SIMPL New Schema Published" naming "New" came before the provider e-mail "SIMPL Schema Revoked"

  @AC_SIMPL-14712_AC1 @AC_SIMPL-33694_AC2 @D25 @serial
  Scenario: A new version is announced with its changelog
    Given a published resource description schema "A" of resource type "Data"
    When I add a version to "A" with changelog "Tightened the language constraint"
    Then the response status is 201
    And a provider e-mail "SIMPL New Schema Version Published" names "A"
    And each recipient got exactly one e-mail "SIMPL New Schema Version Published" naming "A"
    And the provider e-mail "SIMPL New Schema Version Published" naming "A" went to exactly the Providers
    And the provider e-mail "SIMPL New Schema Version Published" naming "A" has the lines "Name, Title, Version, Description, Resource Type, Changelog, Event occurrence date, Follow-up actions"
    And the provider e-mail "SIMPL New Schema Version Published" naming "A" contains the changelog
    And the provider e-mail "SIMPL New Schema Version Published" naming "A" contains the version "2"

  @D25 @D12
  Scenario: A new version of a revoked schema still gets the version e-mail
    Given a resource description schema "A" of resource type "Infrastructure" stored as revoked
    When I add a version to "A"
    Then the response status is 201
    And a provider e-mail "SIMPL New Schema Version Published" names "A"

  @AC_SIMPL-14791_AC1 @AC_SIMPL-33694_AC3 @D25 @serial
  Scenario: A revoked schema is announced to every Provider
    Given a published resource description schema "A" of resource type "Data"
    When I revoke "A"
    Then the response status is 200
    And a provider e-mail "SIMPL Schema Revoked" names "A"
    And each recipient got exactly one e-mail "SIMPL Schema Revoked" naming "A"
    And the provider e-mail "SIMPL Schema Revoked" naming "A" went to exactly the Providers
    And the provider e-mail "SIMPL Schema Revoked" naming "A" has the lines "Name, Event occurrence date"

  @AC_SIMPL-14709_AC2 @AC_SIMPL-33694_AC4 @D25 @negative
  Scenario: A failed create sends no e-mail
    When I create the resource description schema "A" of resource type "Data" from file "resource-missing-link.ttl"
    Then the response status is 400
    And no provider e-mail names "A"

  @AC_SIMPL-14712_AC2 @AC_SIMPL-33694_AC4 @D25 @negative
  Scenario: A failed new version sends no version e-mail
    Given a resource description schema "A" of resource type "Data" stored as revoked
    When I add a version to "A" from file "syntax-error.ttl"
    Then the response status is 400
    And no provider e-mail "SIMPL New Schema Version Published" names "A"

  @AC_SIMPL-14791_AC2 @AC_SIMPL-33694_AC4 @D25 @D10 @negative
  Scenario: A revoke that fails because the schema is already revoked sends no e-mail
    Given a revoked resource description schema "A" of resource type "Data"
    And a provider e-mail "SIMPL Schema Revoked" names "A"
    When I revoke "A"
    Then the response status is 409
    And each recipient still has exactly one e-mail "SIMPL Schema Revoked" naming "A"

  @AC_SIMPL-14712_AC3 @D25 @D26 @negative
  Scenario: A new version without the schema admin role is forbidden and sends no e-mail
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And I am "ga-viewer"
    When I add a version to "A"
    Then the response status is 403
    And no provider e-mail "SIMPL New Schema Version Published" names "A"

  @AC_SIMPL-33694_AC4 @D25 @D26 @negative
  Scenario: A forbidden revoke sends no e-mail
    Given a published resource description schema "A" of resource type "Data"
    And I am "ga-norole"
    When I revoke "A"
    Then the response status is 403
    And no provider e-mail "SIMPL Schema Revoked" names "A"

  @AC_SIMPL-33694_AC5 @D25 @negative @serial
  Scenario: Federated search schema changes send no provider e-mail
    Given no federated search schema is published
    When I create the federated search schema "S"
    Then the response status is 201
    When I add a version to "S"
    Then the response status is 201
    When I revoke "S"
    Then the response status is 200
    And no provider e-mail names "S"
