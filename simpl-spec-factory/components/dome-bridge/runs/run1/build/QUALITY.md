# Quality

Measured on 22 December 2026, on the finished build. The reports are in `reports/`.

## Q1: response time and throughput

`python3 -I tools/measure.py 120`: 120 seconds, 10 callers, the DOME stub answers a search after 90 ms.

| Operation | Calls | per second | p95 | Target | Errors |
|---|---|---|---|---|---|
| searchDome | 10859 | 90.5 | 105 ms | < 500 ms, >= 20 per second | 0 |
| putPublicationConnection | 74 | 0.6 | 17 ms | < 300 ms | 0 |
| patchOnboardingProfile | 74 | 0.6 | 11 ms | < 300 ms | 0 |
| withdrawOffering | 74 | 0.6 | 11 ms | < 300 ms | 0 |
| alignOffering | 74 | 0.6 | 10 ms | < 300 ms | 0 |
| requestOnboarding | 148 | 1.2 | 10 ms | < 300 ms | 0 |
| the other 13 operations | 20 to 645 each | 0.2 to 5.4 | 8 ms at most | < 300 ms | 0 |

Met for every operation. Nine callers search and one goes through the other operations. `deleteDiscoveryConfiguration` is measured after the load, because without a configuration every search fails.

`bash tools/silent-dome.sh`: 503 after 10.03 seconds while DOME is silent. The target is 10.5 seconds. Met.

The measurement ran on one machine together with the stack, so the numbers say little about a real environment.

## Q2: limits

- The limits of D27 and D10 have tests, at the limit and above it: `OnboardingTest`, `OfferingTest`, `SearchTest`, `EveryOperationTest`.
- Every query of the store has a time limit of 5 seconds and reads one record or a bounded list. The list of live offerings in a deactivation has at most one row per AI service (design load: 1000).
- At most 10 connections to the store, 100 request threads and 4 workers.
- Every container has a memory and CPU limit; the Bridge has 512 MB and 1 CPU, and used about 255 MB after the smoke test.

## Q3: reliability

- Ready about 5 seconds after its start in the container. The target is 60 seconds. Met.
- `bash tools/restore-test.sh`: the restored database has the same rows in every table, among them 82 offering records and 1 waiting work item. Met.
- A work item of a stopped replica goes on after its lease: `FailureTest`.
- Availability 99.5 percent, recovery time 30 minutes and recovery point 24 hours depend on the operation of the agent. They were not measured.

## Q4: load and scaling

One data space, 20 searches per second, 1000 offering records, 10 orders per minute. The chart asks for two replicas. All state is in PostgreSQL and OpenBao. Two Bridges on one store were tested only through the takeover of work, not under load.

## Q5: maintainability

| What | Target | Result |
|---|---|---|
| Own tests | all green | 225 run, 0 failed |
| Line coverage (JaCoCo) | >= 80 % | 95.8 % (branches 86.8 %) |
| Mutation score of the domain (PIT) | >= 60 % | 100 %, 92 of 92 |
| Static analysis (SpotBugs) | no HIGH | 0 high, 30 medium |
| Complexity per method | <= 15 | 9 at most |

The 30 medium findings: 26 say that a class keeps a reference to a list, a map or a service it was given. The code does not change these lists and maps after it made them. 1 is about a constructor that can throw. 3 say that an answer of OkHttp or Camel could be null in theory.

## Fuzzing

Schemathesis with the decided contract, seed 1, 30 examples, 280 seconds each, with the tokens of `fm1`, `qma1` and `publisher1` at the same time: about 305,000 cases, no 5xx answer. What it reported:

| Report | Times | Meaning |
|---|---|---|
| Valid request answered 412 or 428 | 9 | As specified: `If-Match` was missing or did not match |
| Valid request answered 400, null character | 8 | The store cannot hold it. The contract does not say so; see `DEVIATIONS.md` |
| Valid request answered 400, page times size | 1 | As decided in D27 |
| 400 not in the contract of `getOffering` and `withdrawOffering` | 2 | An identifier outside the pattern of D28. The served contract names this 400 |
| Search without a body answered 200 | 1 | A real fault, repaired after this run and tested in `SearchTest` |

After the repair the run was repeated on the final contract checks for 90 seconds with each token: about 108,000 cases, no 5xx, nothing new except a page number too large for the Bridge, which gives 400.
