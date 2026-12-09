Feature: REG-009 Only the vocabularyFile part has a size limit of its own

  Regression scenarios: kept in every suite from now on. Source: Vocabulary Manager run 13 suite (verbatim), see ../REGRESSIONS.md.
  Background:
    Given I am authenticated as "ga-admin"

  # from run 13 vocabulary_create.feature
  @regression @REG-009 @D76 @D51 @Q2 @NFR-04 @negative
  Scenario: A multipart request of exactly 6 MB passes the size check
    When I create a vocabulary with the parts
      | part           | value                   |
      | name           | {Alpha}                 |
      | description    | Some text.              |
      | changelog      | Initial version.        |
      | vocabularyFile | default-turtle          |
      | padding        | pad-request-to:6291456  |
    Then the response is a problem with status 400 and type "urn:problem-type:belgif:badRequest"
    And the problem has an issue in "body" named "padding"
    And no vocabulary of this scenario is stored
