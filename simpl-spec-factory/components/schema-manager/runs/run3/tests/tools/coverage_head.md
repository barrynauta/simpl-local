# Coverage of the Schema Manager API test suite

The tables below come from the feature tags. Rebuild them from `work/` with:

```
cat tools/coverage_head.md > COVERAGE.md
python3 tools/make_coverage.py ../input/ids.json ../input/decisions/decisions.json >> COVERAGE.md
cat tools/coverage_tail.md >> COVERAGE.md
```

Scope notes:

- A scenario counts for a criterion when it has the tag `@AC_<story>_<ACn>`.
- `@ui` scenarios run in a browser with `./run.sh ui` (step 60, Playwright for Python). See the section "UI scenarios" at the end.
- `@a11y` scenarios (4, one per main page) run an axe check against WCAG 2.1 A and AA.
- Two scenarios are `@wip` (health and expired token). See questions Q1 and Q2.
- `@store_down` scenarios run only in `./run.sh store-down`, against a second backend whose store is stopped.
- The mapping of unnamed AC numbers to story text follows the order of the scenarios in each story. Where a heading was empty, the mapping is noted in the AC mapping section at the end.

