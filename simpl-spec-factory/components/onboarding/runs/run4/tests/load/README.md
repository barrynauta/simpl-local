# Load test

There is no load test in this suite. All quality targets Q1 to Q8 are dropped (journal O42), so no decision sets
a response time, throughput or capacity target to test against. D76 (seeding the store for a load test) is dropped
with them.

`./run.sh load` writes this note as JSON to `reports/load.json` and exits 0, so a pipeline that calls the load
mode still works. If a Q target is set later, add the load script here and call it from `run.sh`.
