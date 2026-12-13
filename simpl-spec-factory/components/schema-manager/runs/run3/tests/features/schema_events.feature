Feature: Schema events to webhook subscribers
  SchemaPublished and SchemaRevoked are POSTed to every matching subscription before the
  API answers (D24), for both schema types. Delivery is tried up to 3 times; failures never
  change the API answer; a subscription is deleted after 10 failures (D24, D43).

  @D24 @D7 @D13 @serial
  Scenario: Creating a published resource description schema sends SchemaPublished
    Given no resource description schema of resource type "Data" is published
    And endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 201
    And endpoint "Hook" received 1 "SchemaPublished" event for "A"
    And endpoint "Hook" received 0 "SchemaRevoked" events for "A"
    And the "SchemaPublished" event for "A" at endpoint "Hook" has the schema event payload with status "PUBLISHED" and version "1"

  @D24 @D7 @serial
  Scenario: Creating a schema that is stored as revoked sends SchemaRevoked
    Given a published resource description schema "Old" of resource type "Application"
    And endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    When I create the resource description schema "New" of resource type "Application"
    Then the response status is 201
    And endpoint "Hook" received 1 "SchemaRevoked" event for "New"
    And endpoint "Hook" received 0 "SchemaPublished" events for "New"
    And the "SchemaRevoked" event for "New" at endpoint "Hook" has the schema event payload with status "REVOKED" and version "1"

  @D24 @D11 @serial
  Scenario: A new version of a published schema sends SchemaPublished
    Given a published resource description schema "A" of resource type "Data"
    And endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    When I add a version to "A" with changelog "Second version"
    Then the response status is 201
    And endpoint "Hook" received 1 "SchemaPublished" event for "A"
    And the "SchemaPublished" event for "A" at endpoint "Hook" has the schema event payload with status "PUBLISHED" and version "2"
    And endpoint "Hook" received 0 "SchemaRevoked" events for "A"

  # D24 names SchemaRevoked for POST versions on a REVOKED schema; D12 and D24's first
  # sentence (stored and PUBLISHED) name SchemaPublished. Which one is open (COVERAGE Q6),
  # so only "an event is sent" and the status change are asserted.
  @D24 @D12 @serial
  Scenario: A new version that re-publishes a revoked schema sends a schema event
    Given a revoked resource description schema "A" of resource type "Data"
    And endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    When I add a version to "A"
    Then the response status is 201
    And "A" has status "PUBLISHED"
    And endpoint "Hook" received at least one "SchemaPublished" or "SchemaRevoked" event for "A"

  @D24 @D12 @serial
  Scenario: A new version of a schema that stays revoked sends SchemaRevoked
    Given a resource description schema "A" of resource type "Infrastructure" stored as revoked
    And endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    When I add a version to "A"
    Then the response status is 201
    And endpoint "Hook" received 1 "SchemaRevoked" event for "A"
    And endpoint "Hook" received 0 "SchemaPublished" events for "A"
    And the "SchemaRevoked" event for "A" at endpoint "Hook" has the schema event payload with status "REVOKED" and version "2"

  @D24 @D13 @serial
  Scenario: Revoking a published schema sends SchemaRevoked
    Given a published resource description schema "A" of resource type "Data"
    And "A" has 2 versions
    And endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    When I revoke "A"
    Then the response status is 200
    And endpoint "Hook" received 1 "SchemaRevoked" event for "A"
    And the "SchemaRevoked" event for "A" at endpoint "Hook" has the schema event payload with status "REVOKED" and version "2"

  @D10 @D24 @negative
  Scenario: Revoking a schema that is already revoked sends no event
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    When I revoke "A"
    Then the response status is 409
    And endpoint "Hook" received no event for "A"

  @D24 @D8 @serial
  Scenario: Federated search schemas raise events too
    Given no federated search schema is published
    And endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    When I create the federated search schema "S"
    Then the response status is 201
    And endpoint "Hook" received 1 "SchemaPublished" event for "S"
    And the "SchemaPublished" event for "S" at endpoint "Hook" has the schema event payload with status "PUBLISHED" and version "1"
    When I revoke "S"
    Then the response status is 200
    And endpoint "Hook" received 1 "SchemaRevoked" event for "S"

  @D24 @D22 @negative
  Scenario: A rejected create sends no event
    Given endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    When I create the resource description schema "A" of resource type "Data" from file "syntax-error.ttl"
    Then the response status is 400
    And endpoint "Hook" received no event for "A"

  @D24 @D26 @negative
  Scenario: A forbidden revoke sends no event
    Given a published resource description schema "A" of resource type "Data"
    And endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    And I am "ga-viewer"
    When I revoke "A"
    Then the response status is 403
    And endpoint "Hook" received no event for "A"

  @D24 @D29 @serial
  Scenario: A subscriber gets only the event types it subscribed to
    Given a published resource description schema "A" of resource type "Data"
    And endpoint "OnlyPublished" is subscribed to "SchemaPublished"
    When I add a version to "A"
    Then the response status is 201
    And endpoint "OnlyPublished" received 1 "SchemaPublished" event for "A"
    When I revoke "A"
    Then the response status is 200
    And endpoint "OnlyPublished" received 0 "SchemaRevoked" events for "A"

  @D24 @D29
  Scenario: A deleted subscription receives no more events
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    And I am "ga-admin"
    When I delete the subscription of endpoint "Hook"
    And I add a version to "A"
    Then the response status is 201
    And endpoint "Hook" received no event for "A"

  @D24 @D43 @serial
  Scenario: A failing subscriber gets 3 attempts and the API answer does not change
    Given a published resource description schema "A" of resource type "Data"
    And endpoint "Down" answers 500
    And endpoint "Down" is subscribed to "SchemaPublished,SchemaRevoked"
    When I add a version to "A"
    Then the response status is 201
    And endpoint "Down" received 3 delivery attempts for "A"
    And the list item of "A" has version "2"

  @D24 @D43 @serial
  Scenario: Delivery stops at the first success
    Given a published resource description schema "A" of resource type "Data"
    And endpoint "Flaky" answers 500 to the first 1 calls
    And endpoint "Flaky" is subscribed to "SchemaPublished,SchemaRevoked"
    When I add a version to "A"
    Then the response status is 201
    And endpoint "Flaky" received 2 delivery attempts for "A"

  @D24 @D43 @slow @serial
  Scenario: A subscriber that does not answer within the read timeout does not change the API answer
    Given a published resource description schema "A" of resource type "Data"
    And endpoint "Slow" waits 35 seconds before it answers
    And endpoint "Slow" is subscribed to "SchemaRevoked"
    When I revoke "A"
    Then the response status is 200
    And "A" has status "REVOKED"
    And endpoint "Slow" received 3 delivery attempts for "A"

  @D24 @D43 @slow @serial
  Scenario: A subscription is deleted after 10 failed deliveries
    Given a resource description schema "A" of resource type "Data" stored as revoked
    And endpoint "Down" answers 500
    And endpoint "Down" is subscribed to "SchemaRevoked"
    When I add 10 versions to "A" one after another
    Then the response status is 201
    And the subscription of endpoint "Down" is not listed
