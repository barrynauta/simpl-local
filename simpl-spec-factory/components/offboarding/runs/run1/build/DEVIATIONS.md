# Deviations

Not every one of the 405 rules in input/rules.json was checked one by one in this run; the list below is what I know I did not follow. It is not a claim of full conformance.

| Rule or decision | Deviation | Reason |
|---|---|---|
| D102, E109, D111 (UI stories OFFB-18, 19, 20, 27) | UI not built; port 4733 not served | Budget of the run spent on the backend, stack and tests |
| API-65 (CloudEvents) | EmailNotification is plain JSON | Decided by AD-13 (decision 6); recorded here as the decision overrides the rule |
| D26 style tokens | Service tokens and mTLS calls | Decided by AD-15, m4 |
| Q106 | 75.6 percent line coverage instead of 80; no mutation score; no static analysis report | Time and budget |
| Q101, Q102 | No load test run | Time and budget |
| OWT-A03 / OWT-A08 (pinned images) | Base images pinned by digest; the two images built here are tagged by version only | They are built locally from pinned bases |
| Contract Problem enum | 405 answers use type `...:methodNotAllowed`, not in the enum | 405 is not declared in the contract; the fuzz rule asks for 405 |
| Secrets (E110) | Test secrets in `work/.env` | Test stack only; injected at start, not in images |
| Third-party images with HIGH or CRITICAL findings | see SECURITY-SCAN.md | No newer digest used; out of scope of the component |
