# Load test

There is no load test in this suite. The brief asks for a Locust test only when a Q decision gives load or
latency targets. All Q decisions (Q1 to Q8) are dropped, so there are no targets to check.
`./run.sh load` writes `reports/load.json` saying so and exits 0. See COVERAGE.md, section "Q decisions".
