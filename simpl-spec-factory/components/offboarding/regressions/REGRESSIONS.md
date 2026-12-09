# Regressions: Offboarding

Every bug found once stays a test. The code is generated again each run, so an old bug can come back: the accessibility fault of run 4 came back in run 5. A bug goes in here when a run, the real stack or a person finds it, before the next run is prepared. Each row has at least one scenario in `features/`, tagged `@regression` and its `@REG-nnn`. A regression is never deleted; it is retired only by a decision that changes the behaviour, named in the last column.

The test writer (step 40) takes every scenario into the suite. The code writer (step 50) gets this register only, never the scenarios. Step 70a reports the regression scenarios on their own line, and names any REG id that failed (a bug that came back).

| Id | Found in | What went wrong | Right behaviour | Criteria and decisions | Retired by |
|---|---|---|---|---|---|
| REG-001 | Run 5 suite (5 scenarios); full stack, 8 Dec 2026 | An answer carried timestamps in nanoseconds, the store keeps microseconds, so `requestedAt` in the answer differed from a later read (`.607071777Z` against `.607072Z`). | Every instant the service stores or returns has microsecond precision (D159), so an answer and every later read carry the same value. | OFFB-9/AC2, AC7, OFFB-11/AC3, AC12, D156, D125, D159 | |
| REG-002 | Run 5 suite (2 scenarios); full stack, 9 Dec 2026 | The recovery job closed an attempt as INTERRUPTED but logged only a plain line, not the attempt record. | The attempt the recovery job closes is logged as an attempt record with `recovered` true, like every other attempt. | OFFB-3/AC15, OFFB-9/AC11, OFFB-11/AC15, D134, Q107 | |
| REG-003 | Run 4 build note; run 5 suite; full stack, 9 Dec 2026 | axe `label-content-name-mismatch` on `#status-filter-toggle`: a text chevron inside the button became part of its name, so the visible text did not match (WCAG 2.5.3). | The visible text of every control is part of its accessible name; decorative marks are not text (an `aria-hidden` icon). | NFR-10, D129, E109 | |
