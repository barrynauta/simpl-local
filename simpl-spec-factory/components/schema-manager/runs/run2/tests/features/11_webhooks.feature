Feature: Webhook subscriptions (POST /webhooks, GET /webhooks, DELETE /webhooks/{webhookId})
  Subscribe is open to any authenticated participant; list and delete need GA_SCHEMA_ADMIN (D28).
  targetUrl is checked for syntax only and never called at subscription time (D29).

  @AC_SIMPL-19992_AC1 @AC_SIMPL-24175_AC1 @D28 @D29 @API-12
  Scenario: A participant subscribes a valid endpoint to both events
    Given I am "participant"
    When I subscribe the receiver "R" to the events "SchemaPublished,SchemaRevoked" as "Sub"
    Then the response status is 201
    And the response Content-Type is "application/json"
    And the response is the subscription of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And the receiver "R" got no call at all

  @AC_SIMPL-19992_AC2 @D28 @D29
  Scenario: The schema admin lists the subscriptions
    Given a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished"
    And I am "ga-admin"
    When I list the webhook subscriptions
    Then the response status is 200
    And the response Content-Type is "application/json"
    And the webhook subscriptions contain "Sub"

  @AC_SIMPL-19992_AC3 @D28 @D29
  Scenario: The schema admin deletes a subscription
    Given a webhook subscription "Sub" of the receiver "R" to the events "SchemaRevoked"
    And I am "ga-admin"
    When I delete the webhook subscription "Sub"
    Then the response status is 204
    And the webhook subscriptions do not contain "Sub"

  @AC_SIMPL-19992_AC4 @D29 @negative
  Scenario Outline: A target URL that is not an absolute http or https URL is rejected (<url>)
    Given I am "participant"
    When I subscribe the target URL "<url>" to the events "SchemaPublished"
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"
    And no webhook subscription has the target URL "<url>"

    Examples:
      | url              |
      | url              |
      | not-a-url        |
      | http://          |
      | ftp://invalid.com |

  @AC_SIMPL-19992_AC4 @D29 @negative
  Scenario Outline: A subscription without events is rejected (<body>)
    Given I am "participant"
    When I subscribe with this body
      """
      <body>
      """
    Then the response is a problem with status 400 and type "urn:problem-type:simpl:badRequest"

    Examples:
      | body                                                               |
      | {"targetUrl": "{receiver}", "events": []}                          |
      | {"targetUrl": "{receiver}"}                                        |
      | {"targetUrl": "{receiver}", "events": ["SchemaPublished", "SchemaPublished"]} |

  @AC_SIMPL-19992_AC4 @D29 @negative
  Scenario: An unknown event type is rejected with 406
    Given I am "participant"
    When I subscribe with this body
      """
      {"targetUrl": "{receiver}", "events": ["SchemaExploded"]}
      """
    Then the response is a problem with status 406 and type "urn:problem-type:simpl:notAcceptable"
    And the problem detail is "'SchemaExploded' is not a valid event type. Valid event types are: SchemaPublished, SchemaRevoked"

  @AC_SIMPL-19992_AC5 @D29 @D47 @negative
  Scenario: Deleting a subscription that does not exist gives 404
    Given I am "ga-admin"
    When I delete a webhook subscription that does not exist
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"
    And the problem title is "Resource Not Found"

  @D29 @negative
  Scenario: Deleting a subscription twice gives 404 the second time
    Given a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished"
    And the subscription "Sub" has been deleted
    And I am "ga-admin"
    When I delete the webhook subscription "Sub"
    Then the response is a problem with status 404 and type "urn:problem-type:simpl:notFound"

  @D29 @negative
  Scenario: The same target URL with the same set of events is a conflict, whatever the order
    Given a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And I am "participant"
    When I subscribe the receiver "R" to the events "SchemaRevoked,SchemaPublished" as "Again"
    Then the response is a problem with status 409 and type "urn:problem-type:simpl:conflict"
    And the webhook subscriptions hold exactly one subscription of the receiver "R"

  @D29
  Scenario: The same target URL with another set of events is a new subscription
    Given a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished,SchemaRevoked"
    And I am "participant"
    When I subscribe the receiver "R" to the events "SchemaRevoked" as "Other"
    Then the response status is 201
    And the webhook subscriptions contain "Sub"
    And the webhook subscriptions contain "Other"

  @D29
  Scenario: The webhook id is derived from the target URL and the events
    Given a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished"
    And the subscription "Sub" has been deleted
    And I am "participant"
    When I subscribe the receiver "R" to the events "SchemaPublished" as "Again"
    Then the response status is 201
    And the response has the same webhookId as "Sub"

  @D29
  Scenario: The target URL is not called when subscribing
    Given I am "participant"
    When I subscribe the receiver "R" to the events "SchemaPublished" as "Sub"
    Then the response status is 201
    And the receiver "R" got no call at all

  @AC_SIMPL-24175_AC3 @D28 @OWASP-08 @negative
  Scenario: Subscribing without a token gets 401
    Given I send no token
    When I subscribe the receiver "R" to the events "SchemaPublished" as "Sub"
    Then the response status is 401
    And no webhook subscription has the target URL of the receiver "R"

  @AC_SIMPL-24175_AC2 @D28 @OWASP-08 @negative
  Scenario Outline: Subscribing with credentials that are not valid gets 401 (<caller>)
    Given <caller>
    When I subscribe the receiver "R" to the events "SchemaPublished" as "Sub"
    Then the response status is 401
    And no webhook subscription has the target URL of the receiver "R"

    Examples:
      | caller                                 |
      | I send a token with a broken signature |
      | I send a malformed token               |

  @D28 @OWASP-02 @SEC-05 @negative
  Scenario Outline: Listing subscriptions needs the schema admin role (<user>)
    Given I am "<user>"
    When I list the webhook subscriptions
    Then the response is a problem with status 403 and type "urn:problem-type:simpl:forbidden"

    Examples:
      | user        |
      | participant |
      | ga-viewer   |
      | ga-norole   |

  @D28 @OWASP-02 @SEC-05 @negative
  Scenario Outline: Deleting a subscription needs the schema admin role (<user>)
    Given a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished"
    And I am "<user>"
    When I delete the webhook subscription "Sub"
    Then the response is a problem with status 403 and type "urn:problem-type:simpl:forbidden"
    And the webhook subscriptions contain "Sub"

    Examples:
      | user        |
      | participant |
      | ga-viewer   |

  @D28 @OWASP-08 @negative
  Scenario: Listing and deleting subscriptions without a token gets 401
    Given a webhook subscription "Sub" of the receiver "R" to the events "SchemaPublished"
    And I send no token
    When I list the webhook subscriptions
    Then the response status is 401
    When I delete the webhook subscription "Sub"
    Then the response status is 401
    And the webhook subscriptions contain "Sub"

  @API-38 @negative @D44
  Scenario: A subscription body that is not JSON gets 415
    Given I am "participant"
    When I send "POST" to "/webhooks" with the content type "text/plain" and this body
      """
      targetUrl=https://example.org/hook
      """
    Then the response is a problem with status 415 and type "urn:problem-type:simpl:unsupportedMediaType"
