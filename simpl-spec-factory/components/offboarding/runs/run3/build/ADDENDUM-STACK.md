# Run 3 addendum: stale agent proxy (6 Dec 2026)

During the write step the code writer recreated the 'agents' WireMock container (11:56:59 UTC). It came back on 172.31.83.3. The 'agents-tls' nginx was not restarted and kept the address it had resolved at start (172.31.83.6): proxy_pass http://agents:8080 without a resolver. From 11:57:05 UTC every agent call answered 502 (connection refused), so the suite at 12:20 UTC ran against a stack whose agents could not be reached: about 75 of 88 failures.

Fix (operator side, no code change): docker restart offb-factory-run3-agents-tls-1, then smoke.sh passed (COMPLETED). Steps suite, store_down, load, verify, report and export were run again with --only. The first report is report/REPORT-before-proxy-fix.md; the first export is runs/run3-before-proxy-fix.

Build defect to carry into the next run: nginx must re-resolve the upstream (resolver 127.0.0.11 valid=10s with a variable in proxy_pass), or agents-tls must depend on and restart with agents.
