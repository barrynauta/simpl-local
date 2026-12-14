# Regressions in the suite

Every scenario of `input/regressions/features/` is in the suite. None is dropped and none is `@wip`: no live decision contradicts one. All keep their original tags (`@regression`, `@REG-nnn`, criteria, decisions, rules, `@negative`, `@ui`, `@a11y`, `@requests`, `@ui-governance`). Comments that the source carries about dropped decisions (D31 on REG-011, D73 on REG-016) are kept.

API scenarios are in `features/regression.feature`. UI scenarios are in `features/regression_ui.feature` (Gherkin only, step 60 adds the browser steps).

| REG | Scenarios | File | Tags kept | Wording changes |
|---|---|---|---|---|
| REG-001 | 2 | regression.feature | @regression @REG-001 @D8; second also @AC_SIMPL-24263_AC2 | "Main document" and "Extra document" became "Statutes" and "Annex". The rule name check uses `{P1.name}` (this suite names a rule `<name> <run id>`). Background written into each scenario. |
| REG-002 | 1 | regression.feature | @regression @REG-002 @D30 @D29 @BLG-trace-w3c @MSV-07 | Create body uses `participantType.id` (D14) instead of `participantType.value`. |
| REG-003 | 1 API, 2 UI | both | @regression @REG-003 @AC_SIMPL-5152_AC6 @D10; UI: @ui @AC_SIMPL-4655_AC4 / @AC_SIMPL-4690_AC4 @D25 | Scenario titles shortened. |
| REG-004 | 1 | regression.feature | @regression @REG-004 @AC_SIMPL-20532_AC5 @D21 @negative | The APPLICATION_PROVIDER document is "Statutes" (pdf, UPLOAD) instead of "Document A" (json). The stored type check reads the list: an UPLOAD item and no EIDAS item. |
| REG-005 | 1 | regression_ui.feature | @regression @REG-005 @ui @AC_SIMPL-8887_AC1 @D21 | Title shortened. |
| REG-006 | 2 + outline of 3 rows | regression_ui.feature | @regression @REG-006 @ui @a11y @NFR-10 @D67 @D10 / @D27 @D34 / @D27 | None. |
| REG-007 | 1 | regression_ui.feature | @regression @REG-007 @ui @a11y @NFR-10 | Background written into the scenario. |
| REG-008 | 2 | regression_ui.feature | @regression @REG-008 @ui @AC_SIMPL-8226_AC2 / AC3 @D8 | Titles shortened. |
| REG-009 | 1 | regression_ui.feature | @regression @REG-009 @AC_SIMPL-8226_AC1 @D7 @D8 @ui @ui-governance | None. |
| REG-010 | 1 | regression_ui.feature | @regression @REG-010 @ui @AC_SIMPL-271_AC3 @D27 | Title shortened. |
| REG-011 | outline of 3 rows + 1 | regression.feature | @regression @REG-011 @AC_SIMPL-22405_AC4 / AC8 @negative @requests @D12 @D18 | Standard template set up first (its timeframe of 10 DAY is what the check reads). |
| REG-012 | 1 | regression_ui.feature | @regression @REG-012 @D14 @D21 @negative @ui | None. |
| REG-013 | 1 | regression_ui.feature | @regression @REG-013 @AC_SIMPL-13257_AC1 @D10 @D75 @ui | `{PDF.id}` became `{MIME:application/pdf}`; standard template set up first. |
| REG-014 | 1 | regression_ui.feature | @regression @REG-014 @AC_SIMPL-18911_AC1 @D21 @D5 @negative @ui @ui-governance | None. |
| REG-015 | 1 | regression_ui.feature | @regression @REG-015 @AC_SIMPL-20516_AC2 @D24 @ui @ui-governance | None. |
| REG-016 | 1 | regression_ui.feature | @regression @REG-016 @AC_SIMPL-8227_AC4 @D17 @ui @ui-governance | The step "I save identity attribute code number 1 as IA1" became the placeholder `{IA:1}`. |

Totals: 9 API scenario runs (7 scenarios, one outline of 3 rows) and 18 UI scenario runs. The `api` mode of `run.sh` runs the API ones; step 60 runs the UI ones.
