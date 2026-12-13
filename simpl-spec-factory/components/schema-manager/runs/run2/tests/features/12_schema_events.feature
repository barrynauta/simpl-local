@webhook-delivery
Feature: Schema events delivered to subscribers (D24, D43)
  Delivery is synchronous: one POST per matching subscription after the change is stored and
  before the API answers. Up to 3 attempts; failures never change the API response; a
  subscription is deleted after 10 failures. Events cover RESOURCE and SEARCH schemas.

  @D24 @D13 @serial
  Scenario: Creating a published resource description schema sends SchemaPublished
    Given a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And no resource description schema of resource type "Data" is PUBLISHED
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 201
    And the receiver "R" gets the event "SchemaPublished" for "A"
    And the event is a schema event of "A" with the status "PUBLISHED" and the version "1"
    And the receiver "R" gets no event "SchemaRevoked" for "A"

  @D24 @D7 @D49 @serial
  Scenario: Creating a resource description schema that is stored as REVOKED sends SchemaRevoked
    Given a resource description schema "Old" of resource type "Application" that is PUBLISHED
    And a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And I am "ga-admin"
    When I create the resource description schema "New" of resource type "Application"
    Then the response status is 201
    And the receiver "R" gets the event "SchemaRevoked" for "New"
    And the event is a schema event of "New" with the status "REVOKED" and the version "1"
    And the receiver "R" gets no event "SchemaPublished" for "New"

  @D24 @D11 @serial
  Scenario: A new version of a published schema sends SchemaPublished with the new version
    Given a resource description schema "A" of resource type "Infrastructure" that is PUBLISHED
    And a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And I am "ga-admin"
    When I create a new version of "A"
    Then the response status is 201
    And the receiver "R" gets the event "SchemaPublished" for "A"
    And the event is a schema event of "A" with the status "PUBLISHED" and the version "2"

  @D24 @D12 @serial
  Scenario: A new version that publishes a revoked schema again sends SchemaPublished
    Given a resource description schema "A" of resource type "Data" that is REVOKED
    And no resource description schema of resource type "Data" is PUBLISHED
    And a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And I am "ga-admin"
    When I create a new version of "A"
    Then the response status is 201
    And the receiver "R" gets the event "SchemaPublished" for "A"
    And the event is a schema event of "A" with the status "PUBLISHED" and the version "2"

  @D24 @D12 @serial
  Scenario: A new version of a revoked schema that stays REVOKED sends SchemaRevoked
    Given a resource description schema "Old" of resource type "Data" that is PUBLISHED
    And a resource description schema "New" of resource type "Data"
    And a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And I am "ga-admin"
    When I create a new version of "New"
    Then the response status is 201
    And the receiver "R" gets the event "SchemaRevoked" for "New"
    And the event is a schema event of "New" with the status "REVOKED" and the version "2"
    And the receiver "R" gets no event "SchemaPublished" for "New"

  @D24 @D13 @serial
  Scenario: Revoking a schema sends SchemaRevoked
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And I am "ga-admin"
    When I revoke "A"
    Then the response status is 200
    And the receiver "R" gets the event "SchemaRevoked" for "A"
    And the event is a schema event of "A" with the status "REVOKED" and the version "1"

  @D10 @D24 @negative @serial
  Scenario: Revoking a schema that is already revoked sends no event
    Given a resource description schema "A" of resource type "Data" that is REVOKED
    And a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And I am "ga-admin"
    When I revoke "A"
    Then the response status is 409
    And the receiver "R" gets no event for "A"

  @D24 @D22 @negative
  Scenario: A rejected request sends no event
    Given a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data" from the file "syntax_error.ttl"
    Then the response status is 400
    And the receiver "R" gets no event for "A"

  @D24 @serial
  Scenario: Federated search schemas raise events too
    Given no federated search schema is PUBLISHED
    And a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And I am "ga-admin"
    When I create the federated search schema "S"
    Then the response status is 201
    And the receiver "R" gets the event "SchemaPublished" for "S"
    And the event is a schema event of "S" with the status "PUBLISHED" and the version "1"
    When I revoke "S"
    Then the response status is 200
    And the receiver "R" gets the event "SchemaRevoked" for "S"
    And the event is a schema event of "S" with the status "REVOKED" and the version "1"

  @D24 @D29 @serial
  Scenario: A subscription only gets the event types it subscribed to
    Given a webhook subscription "Pub" of the receiver "OnlyPublished" to the events "SchemaPublished"
    And a webhook subscription "Rev" of the receiver "OnlyRevoked" to the events "SchemaRevoked"
    And no resource description schema of resource type "Data" is PUBLISHED
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 201
    And the receiver "OnlyPublished" gets the event "SchemaPublished" for "A"
    And the receiver "OnlyRevoked" gets no event for "A"
    When I revoke "A"
    Then the receiver "OnlyRevoked" gets the event "SchemaRevoked" for "A"
    And the receiver "OnlyPublished" gets no event "SchemaRevoked" for "A"

  @D24 @D29
  Scenario: A deleted subscription gets no events
    Given a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And the subscription "Sub" has been deleted
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 201
    And the receiver "R" gets no event for "A"

  @D24 @D43 @serial
  Scenario: A subscriber that answers 500 gets 3 attempts and the API answer does not change
    Given a webhook receiver "R" that answers 500
    And a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And no resource description schema of resource type "Data" is PUBLISHED
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 201
    And the response field "schemaVersion" is "1"
    And the receiver "R" got 3 delivery attempts for "A"
    And "A" has the status "PUBLISHED"

  @D24 @D43 @slow @serial
  Scenario: A subscriber that does not answer within the read timeout gets 3 attempts and the API answer does not change
    Given a resource description schema "A" of resource type "Data" that is PUBLISHED
    And a webhook receiver "R" that waits 35 seconds before it answers
    And a webhook subscription "Sub" of the receiver "R" to the events "SchemaRevoked"
    And I am "ga-admin"
    When I revoke "A"
    Then the response status is 200
    And the response field "status" is "REVOKED"
    And the receiver "R" got 3 delivery attempts for "A"

  @D24 @D43 @slow
  Scenario: A subscription is deleted after 10 failed deliveries
    Given a webhook receiver "R" that answers 500
    And a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And a resource description schema "A" of resource type "Data"
    And "A" has 8 new versions
    Then the receiver "R" got 27 delivery attempts for "A"
    And the webhook subscriptions contain "Sub"
    When I create a new version of "A"
    Then the subscription "Sub" is gone within 10 seconds

  @D24 @D43 @slow
  Scenario: A successful delivery resets the failure count of a subscription
    Given a webhook receiver "R" that answers 500
    And a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And a resource description schema "A" of resource type "Data"
    And "A" has 8 new versions
    And a webhook receiver "R" that answers 200
    And "A" has a new version
    And a webhook receiver "R" that answers 500
    And "A" has 9 new versions
    Then the webhook subscriptions contain "Sub"
