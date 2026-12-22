# Build log

Run 1, 22 December 2026. Step 50, the code writer. Nobody was asked anything; the choices below are the writer's.

## Result

| Finish line | Result |
|---|---|
| Clean start | `bash stack.sh down`, then `up`: ready in 20 to 30 seconds with a filled build cache |
| Smoke test | passed |
| Own tests | 225, all green; 95.8 % of the lines |
| User interface | none in this build |
| Trivy | HIGH 41 to 6, CRITICAL 1 to 0 |
| Fuzzing | about 305,000 cases, then 108,000 after the last repairs; no 5xx in either |
| Stack | left running |

## Rounds of repair

1. First start: Maven could not read a registry address with an encoded slash; the Simpl HTTP client needed its own set-up for a party outside the data space.
2. Integration tests: a number such as `1e400` and an open circuit both gave 500.
3. First fuzz run and failure tests: a multipart header without a boundary gave 500; an unknown path on the management port gave 500.
4. Trivy: own PostgreSQL and OpenBao images. A newer Handlebars broke the stubs and was taken back.
5. Second fuzz run: an identifier with odd characters gave 400 before the role was checked. A search without a body gave 200.
6. Full test run: a new test left a second Bridge without environments running, which took the work of other tests. It now closes.

After round 5 the fuzz run was repeated for 90 seconds with each token: about 108,000 cases, no 5xx. It led to one better error text, for a page number that is too large.

### After the first run of the sealed suites

Real faults of the build, repaired:

1. D10: the reason of DOME was cut at 500 characters together with our own text around it. Now only DOME's reason is cut, at exactly 500 characters. Control characters are removed; before, each became a space.
2. D22: an open circuit made the last look-up of a lost create wait far beyond the bound. Now the work ends as `FAILED` within the bound. It waits for the circuit only when the remaining delays allow it.
3. The stubs answered any path through one catch-all mapping. Now they have one mapping per operation of the stub contract.

Not faults of the build: steps that sent no request, a stack that was not clean (E5), an open circuit left by an earlier scenario (D9), and one offering id used again in several scenarios (D23). The smoke test leaves a deactivated onboarding behind, so run `stack.sh down` and `up` after it.

### After the second run of the sealed suites

70 scenarios failed; no fault of the Bridge was found. The journal of the DOME stub shows two causes. The suite used one offering id in many scenarios, so records and DOME offerings of earlier scenarios were still there (table 3.3, D16, D23). And it searched while the circuit of an earlier scenario was open (D9). The criteria of the failed offering scenarios were replayed by hand on a clean stack, each with an id of its own; all gave the answers of the inputs.

Technology stack: the version of the Spotless plugin is now written at the plugin itself. For `simpl-http-client` see `DEVIATIONS.md`. Tomcat went to 11.0.29 because of a new security finding.

## Gaps in the specifications, and what was chosen

| Gap | Choice |
|---|---|
| Which token the Bridge shows to the Schema Manager | Its own service account, client credentials |
| A readable secret without the needed keys, when connecting | 422 `credentialsRefused`, as for refused credentials |
| Which answers of the token endpoint are a refusal | 400, 401 and 403; another 4xx is an error of DOME |
| What `attempts` counts | Tries of the last order; a call the open circuit stopped is no try |
| From when a retry delay counts | From the start of the try, or the bound of D22 cannot hold with time-outs of 5 seconds |
| The problem type for 405 | `methodNotAllowed` |
| `If-Match: *` and weak tags | 412: only the exact version counts |
| Order of "nothing changes" (D29) and the state check of a profile change | First version and state, then "nothing changes" |
| `lifecycleStatus` on a create | Not sent; DOME sets it |
| Audit of the withdrawals inside a deactivation | One entry for the deactivation; each withdrawal is in the normal log |
| A prepared correction or withdrawal | Not stored, only returned |
| An `aiServiceId` of `.` or `..` | Allowed by the pattern, but no HTTP client can address it in a path |
| The environment of an onboarding is no longer declared | Requests give 500, orders become `FAILED` with that reason |
| The environment `production` in DOME-4 is not in the build profile | The own tests use `notoken` |
| The scheme of `website` | Any absolute address |
| D26 gives 500 when the store is down, the task text gave 503 as an example | D26 |

## Known limits

- The stubs show how we think DOME works. The real DOME can differ.
- The Bridge keeps 5 failures in a row per kind of call and per replica. Two replicas open their circuits on their own.
- Changing the DOME environments while orders wait makes those orders fail.
