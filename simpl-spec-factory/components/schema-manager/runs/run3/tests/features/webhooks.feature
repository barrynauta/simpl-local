Feature: Webhook subscriptions
  Participants subscribe a target URL to schema events (D28, D29). Subscribing needs a
  valid token only; listing and deleting need GA_SCHEMA_ADMIN at Tier 1 (D28).

  @AC_SIMPL-19992_AC1 @AC_SIMPL-24175_AC1 @D28 @D29 @API-36
  Scenario: A participant subscribes to both event types
    Given I am "participant"
    When I subscribe endpoint "Hook" to "SchemaPublished,SchemaRevoked"
    Then the response status is 201
    And the response content type is "application/json"
    And the response field "webhookId" is a UUID
    And the response field "targetUrl" is "{RECEIVER:Hook}"
    And the subscription of endpoint "Hook" is listed

  @D29
  Scenario: The service does not call the target URL when the subscription is made
    Given I am "participant"
    When I subscribe endpoint "Hook" to "SchemaPublished"
    Then the response status is 201
    And endpoint "Hook" received no call

  @AC_SIMPL-19992_AC2 @D28 @D29
  Scenario: The schema admin lists the subscriptions
    Given endpoint "Hook" is subscribed to "SchemaRevoked"
    And I am "ga-admin"
    When I list the webhook subscriptions
    Then the response status is 200
    And the response lists the subscription of endpoint "Hook"

  @AC_SIMPL-19992_AC3 @D28 @D29
  Scenario: The schema admin deletes a subscription
    Given endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    And I am "ga-admin"
    When I delete the subscription of endpoint "Hook"
    Then the response status is 204
    And the subscription of endpoint "Hook" is not listed

  @AC_SIMPL-19992_AC5 @D29 @D47 @negative @API-46
  Scenario: Deleting a subscription that does not exist
    Given I am "ga-admin"
    When I delete the subscription with a random id
    Then the response is a problem with status 404
    And the problem type is "urn:problem-type:simpl:notFound"
    And the problem title is "Resource Not Found"

  @AC_SIMPL-19992_AC4 @D29 @negative @BLG-err-problem
  Scenario Outline: A target URL that is not an absolute http or https URL is rejected
    Given I am "participant"
    When I subscribe the target URL "<url>" to ["SchemaPublished"]
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

    Examples:
      | url              |
      | url              |
      | not-a-url        |
      | http://          |
      | ftp://invalid.com |

  @AC_SIMPL-19992_AC4 @D29 @negative @BLG-err-problem
  Scenario: A subscription without events is rejected
    Given I am "participant"
    When I subscribe the target URL "{RECEIVER:Hook}" without events
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

  @AC_SIMPL-19992_AC4 @D29 @negative @BLG-err-problem
  Scenario Outline: An empty or duplicated event list is rejected
    Given I am "participant"
    When I subscribe the target URL "{RECEIVER:Hook}" to <events>
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:simpl:badRequest"

    Examples:
      | events                                 |
      | []                                     |
      | ["SchemaPublished", "SchemaPublished"] |

  @AC_SIMPL-19992_AC4 @D29 @negative
  Scenario: An unknown event type is not acceptable
    Given I am "participant"
    When I subscribe the target URL "{RECEIVER:Hook}" to ["SchemaExploded"]
    Then the response is a problem with status 406
    And the problem type is "urn:problem-type:simpl:notAcceptable"
    And the problem detail is "'SchemaExploded' is not a valid event type. Valid event types are: SchemaPublished, SchemaRevoked"

  @D29 @negative @API-46
  Scenario: The same target URL with the same set of events is a conflict
    Given endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    And I am "participant"
    When I subscribe the target URL "{RECEIVER:Hook}" to ["SchemaRevoked", "SchemaPublished"]
    Then the response is a problem with status 409
    And the problem type is "urn:problem-type:simpl:conflict"

  @D29
  Scenario: The same target URL with another set of events is a new subscription
    Given endpoint "Hook" is subscribed to "SchemaPublished,SchemaRevoked"
    And I am "participant"
    When I subscribe endpoint "Hook" to "SchemaPublished"
    Then the response status is 201

  @D29
  Scenario: The webhook id is derived from the target URL and the events
    Given endpoint "Hook" is subscribed to "SchemaPublished"
    And I remember the subscription id of endpoint "Hook"
    And I am "ga-admin"
    When I delete the subscription of endpoint "Hook"
    Then the response status is 204
    Given I am "participant"
    When I subscribe endpoint "Hook" to "SchemaPublished"
    Then the response status is 201
    And the webhook id is the same as the first subscription of endpoint "Hook"

  @D29 @API-38 @negative
  Scenario: A subscription that is not JSON gets 415
    Given I am "participant"
    When I send POST "/webhooks" with content type "text/plain" and body "targetUrl=http://example.org"
    Then the response is a problem with status 415

  @AC_SIMPL-24175_AC3 @D28 @negative @OWASP-08
  Scenario: A subscription without authentication is not handled
    Given I send no token
    When I subscribe endpoint "Hook" to "SchemaPublished"
    Then the response status is 401
    And the subscription of endpoint "Hook" is not listed

  @AC_SIMPL-24175_AC2 @D28 @negative @OWASP-08
  Scenario Outline: A subscription without valid credentials is not handled
    Given <who>
    When I subscribe the target URL "{RECEIVER:Hook}" to ["SchemaPublished"]
    Then the response status is 401

    Examples:
      | who                      |
      | I send a malformed token |
      | I send a tampered token  |

  @D28 @negative @OWASP-02
  Scenario Outline: Listing the subscriptions needs the schema admin role
    Given I am "<user>"
    When I list the webhook subscriptions
    Then the response status is 403

    Examples:
      | user        |
      | participant |
      | ga-viewer   |

  @D28 @negative @OWASP-02
  Scenario: Deleting a subscription needs the schema admin role
    Given endpoint "Hook" is subscribed to "SchemaPublished"
    And I am "participant"
    When I delete the subscription of endpoint "Hook"
    Then the response status is 403
    And the subscription of endpoint "Hook" is listed

  @D28 @negative @OWASP-08
  Scenario: Listing the subscriptions without a token is refused
    Given I send no token
    When I list the webhook subscriptions
    Then the response status is 401

  @D28 @negative @OWASP-08
  Scenario: Deleting a subscription without a token is refused
    Given endpoint "Hook" is subscribed to "SchemaPublished"
    And I send no token
    When I delete the subscription of endpoint "Hook"
    Then the response status is 401
    And the subscription of endpoint "Hook" is listed
