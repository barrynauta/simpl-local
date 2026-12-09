# Regressions: Schema Manager

Every bug found once stays a test. The code is generated again each run, so an old bug can come back.

The test writer (step 40) takes every scenario into the suite. The code writer (step 50) gets this register only, never the scenarios. Step 70a reports the regression scenarios on their own line, and a REG id that fails (a bug that came back) blocks acceptance.

Built on 9 December 2026 from the reports of run 1 (28 October 2026) and run 1.2 (4 November 2026). Only build bugs are here. Test bugs, spec gaps, reading gaps and environment faults are not.

| Id | Found in | What went wrong | Right behaviour | Criteria and decisions | Retired by |
|---|---|---|---|---|---|

**No build bug yet.** Run 1 passed 291 of 291 API and 36 of 36 UI scenarios on its first full suite run. Run 1.2 passed 293 of 293 and 36 of 36. The first REG id comes from the first build bug that a later run finds.

## Not taken

- **Run 1, same "unique" names in every scenario (222 failures).** A test-writer bug: the scenario counter was kept on the behave context. Fixed in the test code, not a build bug.
- **Run 1, the UI check waited for any notification.** A bug in the code writer's own check script; the UI was not changed.
- **Run 1, compile errors, a Testcontainers version and one wrong integration assertion.** Found and fixed by the code writer before delivery (BUILD-LOG section 2). Not seen by the black-box suite.
- **Run 1.2, a RESOURCE schema without a declared resource type was accepted.** A spec gap, not a build bug: no spec stated the rule, upstream applies it. Closed by decision D64 (run 1 digest) and covered by the two `@D64 @pso-source` scenarios in the suite.
- **PSO suite, 4 remaining failures.** Not build defects (findings.md, run 1.2): decisions taken differently, out-of-scope operations and scenarios PSO marks `@bug`.
