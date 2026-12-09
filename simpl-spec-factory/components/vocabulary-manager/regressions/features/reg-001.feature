Feature: REG-001 A file of exactly 5 MB is stored within the time limit

  Regression scenarios: kept in every suite from now on. Source: Vocabulary Manager run 14 suite (verbatim), see ../REGRESSIONS.md.
  Background:
    Given I am authenticated as "ga-admin"

  # from run 14 vocabulary_create.feature
  @regression @REG-001 @D15 @D71 @Q1 @Q2 @NFR-04 @slow
  Scenario: A file of exactly 5 MB is accepted
    Given the vocabulary file is a valid Turtle file of 5242880 bytes
    When I create vocabulary "$Alpha"
    Then the response status is 201
    When I send a GET request to "/content/$Alpha"
    Then the response status is 200
    And the response body is the uploaded file of "$Alpha" version 1
