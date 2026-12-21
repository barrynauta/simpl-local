Feature: Health, metrics, correlation and CORS
  Both services answer health without credentials and without details (D52), send no CORS headers,
  pass the correlation id and the trace context on (E7, Q7) and expose metrics (Q7).

  @Q7
  Scenario: Metrics are exposed in the Prometheus format
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "search" for "A" as "connector"
    Then the metrics are exposed in the Prometheus format

  @D52 @E1 @NFR-07 @MACH-08
  Scenario Outline: Health is public and shows only status and groups
    When I read the health of "<svc>" without credentials
    Then the response status is 200
    And the response header "Content-Type" starts with "application/vnd.spring-boot.actuator.v3+json"
    And the health response shows only the status and the groups
    And the response field "status" equals "UP"

    Examples:
      | svc |
      | cm  |
      | ui  |

  @D52 @OWA-API8
  Scenario Outline: A request with an origin gets no CORS headers
    When I send a preflight request with an origin to the service "<svc>"
    Then the response carries no CORS headers

    Examples:
      | svc |
      | cm  |
      | ui  |

  @D52 @OWA-API8
  Scenario Outline: A normal call with an origin gets no CORS headers
    Given the next request has the header "Origin" set to "http://evil.test"
    When I send "GET <path>" to the service "<svc>" as "reader"
    Then the response carries no CORS headers

    Examples:
      | svc | path            |
      | cm  | /usageContracts |
      | ui  | /contractOffers |

  @E7 @Q7
  Scenario: A correlation id sent by the caller is returned and put in the problem body
    Given the next request has the header "X-Correlation-Id" set to "corr-{run}-1"
    When I send "GET /usageContracts" to the service "cm" as "noAuth"
    Then the response is a problem with status 401 and type "unauthorized"
    And the response header "X-Correlation-Id" equals "corr-{run}-1"
    And the response field "correlationId" equals "corr-{run}-1"

  @E7 @Q7
  Scenario Outline: A correlation id is generated when the caller sends none
    When I send "GET <path>" to the service "<svc>" as "noAuth"
    Then the response status is 401
    And the response field "correlationId" matches "^[A-Za-z0-9-]{1,64}$"
    And the response has the header "X-Correlation-Id"

    Examples:
      | svc | path            |
      | cm  | /usageContracts |
      | ui  | /contractOffers |

  @E7 @Q7
  Scenario: The correlation id is passed on to the connector
    Given an unused "PROVIDER" usage contract "A"
    And the next request has the header "X-Correlation-Id" set to "corr-{run}-2"
    When I call the operation "search" for "A" as "connector"
    Then the response status is 200
    And the response header "X-Correlation-Id" equals "corr-{run}-2"
    And the outgoing call for "A" to the "connector" stub carries the correlation id "corr-{run}-2"

  @Q7
  Scenario: The trace context is passed on to the connector
    Given an unused "PROVIDER" usage contract "A"
    And the next request has the header "traceparent" set to "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"
    When I call the operation "search" for "A" as "connector"
    Then the response status is 200
    And the outgoing call for "A" to the "connector" stub carries the trace id "4bf92f3577b34da6a3ce929d0e0e4736"
