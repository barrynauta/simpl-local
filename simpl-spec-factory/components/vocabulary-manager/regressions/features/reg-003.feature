Feature: REG-003 A request the HTTP layer refuses still gets a problem+json answer

  Regression scenarios: kept in every suite from now on. Source: Vocabulary Manager run 10 and run 14 suites (verbatim), see ../REGRESSIONS.md.

  # from run 14 access_control.feature
  @regression @REG-003 @D67 @D158 @negative
  Scenario: A path with an encoded slash is refused before the token check
    Given I am not authenticated
    When I send a GET request to "/vocabularies/Abc%2FDef"
    Then the response is a problem with status 400
    And the problem type is "urn:problem-type:belgif:badRequest"
    And the problem has no issues

  # from run 10 protocol.feature (the control character row was dropped from later suites)
  @regression @REG-003 @protocol @D67 @negative
  Scenario Outline: A path the firewall refuses gives 400 before the token is checked: <path>
    Given I use no token
    When I send "GET" to "<path>"
    Then the response is a problem with status 400 and type "urn:problem-type:belgif:badRequest"
    And the problem has no issues

    Examples:
      | path                       |
      | /vocabularies/Abc%2FDef    |
      | /vocabularies/Abc%00Def    |
      | /content/Abc%2FDef         |

  # from run 14 http_rules.feature
  @regression @REG-003 @D158 @D178 @negative
  Scenario: A URL that is too long gets 414 as problem+json
    Given I am authenticated as "ga-admin"
    When I send a GET request to "/vocabularies" with a query value of 200000 characters
    Then the response is a problem with status 414
