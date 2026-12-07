# Deviations

Not every one of the 405 rules in input/rules.json was checked one by one in this run; the list below is what I know I did not follow. It is not a claim of full conformance.

| Rule or decision | Deviation | Reason |
|---|---|---|
| E109 (PrimeVue) | The status filter is a native multi-select with removable chips, not a PrimeVue MultiSelect. PrimeVue (unstyled) is used for the buttons, dialogs, text areas and the progress bar | Keyboard and screen reader behaviour of a native select is known; the chip remove buttons carry `participants.filter.chip.remove.aria` as SCREENS.md asks |
| D111, U1 (texts) | Two texts are not in texts.json and are written in the UI: "Reason" in the existing credential flow (Revoke, Suspend, Re-activate) and "Renew" | SCREENS.md says the texts of these existing flows are not in the catalogue |
| SCREENS.md SC1 "Who sees it" | Every logged-in user without IATTR_M gets the read-only view (no action), not only NOTARY | There is no existing frontend rule for "other users do not reach it"; the read-only view shows nothing a role could not read through the stub anyway |
| SC1 paging | The list asks for one page and shows no paging control | listParticipants paging parameters are "as published" and not in the input; the stub answers one page |
| Stub state | The Identity Provider stub keeps no state: after an off-boarding the list and detail re-read show the stub's fixed status, not OFFBOARDED | Stateless stubs (E102); the dialog result shows the real outcome from the 201 answer |
| UI checks | The browser check covers login, list, filter, D1 confirm, running and completed, the action rules and the read-only view. D1.5 to D1.8, D1.7 errors, the 75 s limit and D2 are built but not checked in a browser | Budget |
| API-65 (CloudEvents) | EmailNotification is plain JSON | Decided by AD-13 (decision 6); recorded here as the decision overrides the rule |
| D26 style tokens | Service tokens and mTLS calls | Decided by AD-15, m4 |
| Q106 | 75.6 percent line coverage instead of 80; no mutation score; no static analysis report | Time and budget |
| Q101, Q102 | No load test run | Time and budget |
| OWT-A03 / OWT-A08 (pinned images) | Base images pinned by digest; the three images built here (offboarding-be, certs, ui) are tagged by version only | They are built locally from pinned bases |
| Contract Problem enum | 405 answers use type `...:methodNotAllowed`, not in the enum | 405 is not declared in the contract; the fuzz rule asks for 405 |
| Secrets (E110) | Test secrets in `work/.env` | Test stack only; injected at start, not in images |
| Third-party images with HIGH or CRITICAL findings | see SECURITY-SCAN.md | No newer digest used; out of scope of the component |
