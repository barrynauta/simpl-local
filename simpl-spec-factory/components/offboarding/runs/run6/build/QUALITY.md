# Quality

## Tests

| part | tests | line coverage | report |
|---|---|---|---|
| offboarding-be | 32 JUnit tests (domain, web gate, HTTP client and neighbours, address guard, circuit breaker) | 33.6 % overall: domain 83 %, client 72 %, web 58 %, service/store/jobs/config 0 % | `offboarding-be/target/site/jacoco/` (run `./mvnw verify`) |
| offboarding-fe | 75 Jest tests in 5 suites | 89.4 % | `offboarding-fe/coverage/` |
| stack | `smoke.sh`, forced flow, API checks, 4500 fuzz requests | not measured | see BUILD-LOG.md |

The backend service, store and job code has no unit tests. It is exercised only through the stack checks (see DEVIATIONS.md, item 2).

## Regressions

- **REG-001, microsecond timestamps.** `DomainClock` truncates to microseconds, a unit test covers it, and the API answers and log lines show six fraction digits.
- **REG-002, recovered attempt logged as an attempt record with `recovered` true.** Implemented in `OffboardingService.recover()` and `AttemptLog`. No automated test covers it.
- **REG-003, accessible name contains the visible text.** `action-button.component.ts` starts every aria-label with the visible label (WCAG 2.5.3). `screens.spec.ts` checks the offboard button's label and that the status toggle has no overriding aria-label.

- **E119.** The agents container was recreated, and smoke passed afterwards.

## Static checks

- Spotless (palantir format) runs at compile through simpl-parent.
- ESLint is configured for the UI.
- Trivy findings are in SECURITY-SCAN.md.

## Known minor issues

- In map log records, the `message` field repeats the map as `key="value"` text, next to the nested JSON fields.
- `yarn build` must run through `npx yarn@1.22.22` on a host without a global yarn.
