Feature: REG-007 The whole text Latest ACTIVE version is the link

  Regression scenarios: kept in every suite from now on. Source: Vocabulary Manager run 14 suite (verbatim), see ../REGRESSIONS.md.

  # from run 14 ui/vocabulary_details_ui.feature
  @regression @REG-007 @ui @AC_SIMPL-18559_AC1 @D36 @D118 @D64
  Scenario: A deprecated version warns and links to the latest ACTIVE version
    Given vocabulary "$Apple" has 2 versions
    And I am logged in to the UI as "ga-viewer"
    When I open the route "/vocabularies/$Apple/versions/1"
    Then the region "Version 1" shows "This version is deprecated."
    And the region "Version 1" has the link "Latest ACTIVE version: 2" to "/vocabularies/$Apple/versions/2"
    And the row of version 1 shows "This version is deprecated." and the link "Latest ACTIVE version: 2"
