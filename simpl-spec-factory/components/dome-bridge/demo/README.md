# DOME Bridge demo

One page that shows both directions of the DOME Bridge on screen, against the Bridge of run 1 and the DOME stub.

```
python3 demo.py --fresh
```

It starts the Bridge stack if needed (with `--fresh` on empty data), turns DOME discovery on, connects an approved onboarding, and opens http://127.0.0.1:8700. Nothing to install: only the Python standard library and Docker. Ctrl-C stops the page; `bash <run>/build/stack.sh down` stops the stack.

| Panel | What it is | Stories |
|---|---|---|
| 1. Simpl: publish an AI service | Demo page for the Governance Authority's AI services: publish, new version, withdraw | DOME-15, 16, 17 |
| 2. DOME Marketplace (stub) | What the TMF620 stub holds, read every two seconds; new and changed offerings light up | stub contract |
| 3. Simpl: search with the DOME scope | The search the Query Mapper Adapter makes through the Bridge | DOME-6 |
| Calls to the Bridge | Every call the demo makes, with status and answer | |

**What it is not.** Panels 1 and 3 are demo pages, not Simpl screens (the real UIs are DOME-8 and the catalogue search, not built). Panel 2 reads our stub, not the real DOME; a demo against the DOME sandbox needs the onboarding credentials asked in `05-code/DOME-QUESTIONS.md`.

**A demo in five steps.**
1. Panel 2: the four seed offerings of the stub (one retired).
2. Panel 3: search "AI". DOME results come back through the Bridge, marked "from DOME".
3. Panel 1: publish "Grid Load Forecast AI". It goes PUBLISHING, then PUBLISHED with a DOME id; panel 2 lights up a new Active offering with its link back to Simpl (`energy-ds:<aiServiceId>`).
4. Panel 3: search "forecast". The new service is found in DOME.
5. Panel 1: "New version" (panel 2 shows 1.1), then "Withdraw" (panel 2 shows it retired; a search no longer finds it).

The script finds the stack in `../runs/run1/build/stack.sh` or the run folder; set `STACK_SCRIPT` otherwise. Ports and users are those of the local test stack (`API_URL`, `TOKEN_URL`, `DOME_STUB_URL` override them).
