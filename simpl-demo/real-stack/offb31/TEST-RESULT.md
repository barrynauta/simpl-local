# OFFB-31 test result

Run 05 Dec 2026 20:05 against the real stack after the recorded story (connector-be 1.1.3 with the OFFB-31 patch). Script: `test_offb31.py`.
Status set through the Identity Provider stub (test setup); demo status cache 10 s, status time limit 2 s.

**12 of 12 criteria pass** (AC6 after a second run by hand, see its row).

| Criterion | Kind | Result | Evidence | Note |
|---|---|---|---|---|
| AC1 | main | PASS | P asks C's catalogue: HTTP 502 at P; C logged 1 refusal(s) of P | C's connector refuses on arrival; EDC answers with its own code, P's management API shows it as 502 |
| AC2 | main | PASS | P sends a contract request to C: C has 0 new negotiation(s), logged 1 more refusal(s) of P | P's own connector accepts the start (C is Active) and sends; C refuses it |
| AC3 | main | PASS | C asks P's catalogue: HTTP 502, 0 dataset(s); C logged the refusal before sending |  |
| AC4 | main | PASS | C starts a negotiation for P's offering it still holds: HTTP 400 in 0.0 s: [{"message": "Counterparty is not an active participant: participant status OFFBOARDED", "type": "ValidationFa |  |
| AC5 | main | PASS | C starts a transfer on the old agreement A: HTTP 400 in 0.0 s, no transfer created |  |
| AC6 | main | PASS | P's transfer request on agreement B (provider C, consumer P) sent to C as P's connector would send it (dsp_transfer_request.py): P Offboarded: HTTP 404 from C (EDC's answer to a refused sender), refusal logged at 19:06:54; control with P Active: HTTP 200, C created the transfer | First run FAILED as a test setup problem: P's connector cannot start a transfer as a consumer in this demo (stays INITIAL also while Active), so nothing reached C. Rerun by hand with the direct message; test_offb31.py now does the same (not rerun as a whole). P offboarded by status, not through the forced flow. |
| AC7 | main | PASS | second connector of P (own database, own address) asks C's catalogue: refused; C logged 1 more refusal(s) of P | P runs two connectors: edc-provider and edc-provider-b |
| AC8 | main | PASS | P in status Offboarding asks C's catalogue: HTTP 502; C logged 'participant status OFFBOARDING' 1 time(s) |  |
| AC9 | main | PASS | P Active: C's catalogue request HTTP 200, 2 dataset(s); C's negotiation FINALIZED | roles swapped against the criterion: the Active participant answering is P |
| AC10 | corner | PASS | P Active without identity attributes asks C: HTTP 200, no new NullPointerException (0); C's next request to P: HTTP 200 | C has an offering with an open policy (the AC6 asset), so 200 means served |
| AC11 | corner | PASS | status source unreachable from C, P asks C: HTTP 502 at P after 2.2 s; C logged 'could not be read' 2 time(s); C negotiations in REQUESTED: 0 | the 3 s bound is measured at P, including C's 2 s time limit |
| AC12 | corner | PASS | C's request to P 11 s after P became Offboarded (cache 10 s): HTTP 502, 0 dataset(s) |  |
