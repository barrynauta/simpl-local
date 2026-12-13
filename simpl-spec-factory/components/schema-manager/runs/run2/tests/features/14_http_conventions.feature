Feature: HTTP conventions of the API (rules of rules.json observable from outside)
  Content negotiation, Vary, media types and Problem Details as the OpenAPI lists them.

  @API-39 @API-36 @D44
  Scenario Outline: Successful reads carry Vary: Accept and a Content-Type (<path>)
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I send "GET" to "<path>"
    Then the response status is 200
    And the response has a Content-Type header
    And the response header "Vary" contains "Accept"

    Examples:
      | path                  |
      | /schemas              |
      | /schemas/[A]/versions |
      | /schemas/[A]/1        |

  @API-39 @API-36 @D44
  Scenario: A successful create carries Vary: Accept
    Given I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then the response status is 201
    And the response header "Vary" contains "Accept"

  @API-37 @negative @D44
  Scenario: The schema list with an Accept header the API cannot satisfy gets 406
    Given I am "ga-viewer"
    When I send "GET" to "/schemas" with the header "Accept" set to "application/xml"
    Then the response status is 406

  @API-37 @negative @D44
  Scenario: The versions list with an Accept header the API cannot satisfy gets 406
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I send "GET" to "/schemas/[A]/versions" with the header "Accept" set to "application/xml"
    Then the response status is 406

  @API-37 @negative @D44
  Scenario: A version's content asked as JSON gets 406
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I send "GET" to "/schemas/[A]/1" with the header "Accept" set to "application/json"
    Then the response status is 406

  @API-37 @negative @D44
  Scenario: The webhook list with an Accept header the API cannot satisfy gets 406
    Given I am "ga-admin"
    When I send "GET" to "/webhooks" with the header "Accept" set to "application/xml"
    Then the response status is 406

  @API-37 @D44
  Scenario: A version's content asked as Turtle is served
    Given a resource description schema "A" of resource type "Data"
    And I am "ga-viewer"
    When I send "GET" to "/schemas/[A]/1" with the header "Accept" set to "text/turtle"
    Then the response status is 200
    And the response Content-Type is "text/turtle"

  @API-44 @API-46 @API-47 @API-36 @negative @D44
  Scenario Outline: Client errors are 4xx Problem Details with a simpl problem type in lowerCamelCase (<case>)
    Given a fresh name "N" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I send "<method>" to "<path>"
    Then the response is a problem with status <code>
    And the problem type is a simpl problem type URN in lowerCamelCase

    Examples:
      | case                 | method | path                                   | code |
      | invalid status       | GET    | /schemas?status=WRONG                  | 400  |
      | unknown versions     | GET    | /schemas/[N]/versions                  | 404  |
      | unknown subscription | DELETE | /webhooks/00000000-0000-4000-8000-000000000000 | 404 |
