# Schema Manager: second factory candidate

Status, 13 December 2026: **run 3 is GOOD ENOUGH**, factory plus operator. 183 of 183 tested criteria pass (100 %), 292 of 294 scenarios (2 `@wip` until the next run), the same result in two runs, 0 server errors in fuzzing, technology stack 43 of 43, interfaces 0 errors. Five hand fixes (3 test, 2 code), one of them taken over by the build profile; agent cost 105.98 USD. Run 2 (10 December 2026) is the baseline of the cycle: GOOD ENOUGH at 171 of 188 (91.0 %). Reports: [`runs/run3/report/acceptance.md`](./runs/run3/report/acceptance.md) and [`runs/run3/report/OPERATOR-PATCH.md`](./runs/run3/report/OPERATOR-PATCH.md). Since run 3 the input set has the neighbour contracts and their seed data ([`specs/reference/`](./specs/reference/seed/README.md)), and 18 out-of-scope or withdrawn criteria are retired by their decisions ([`decisions/proposed-2026-12-13.md`](./decisions/proposed-2026-12-13.md)).

Earlier: **run 1 done** (2026-10-28). The generated build passes 291 of 291 black-box API scenarios and 36 of 36 UI scenarios. The local upstream stack (May 2026): 5 of 291 API and 0 of 36 UI, mostly because of one rule that no spec states (see below). Details: [`findings.md`](./findings.md).

## Why this candidate

The Vocabulary Manager was well specified: paired API and UI stories, 30 decisions to make it buildable. The Schema Manager was chosen as the **less well documented** contrast: 55 live stories out of 91 (36 cancelled), 11 "[ENHANCE]" stories that revisit earlier ones, and side effects (e-mail to Providers, webhooks) next to the API.

## Summary

- **Input:** published or to-be-published material only: 55 stories without review comments, the canonical OpenAPI, the BP02C business process ([`specs/`](./specs/README.md)). Stories collected locally with a Jira token and Mistral Small 3.2.
- **Digest:** 63 decisions ([`spec-digest.md`](./spec-digest.md)), twice the Vocabulary Manager's 30. Main gaps: how a schema is identified (name, name and resource type, or name and schema type), the default properties (referenced, not published), the semantic validation rules, a status model that contradicts itself, and webhook and e-mail content.
- **Contract findings:** the canonical OpenAPI also contains six Vocabulary Manager operations that the service does not implement (a stale copy); `GET /schemas/{schemaName}` is missing; the "full" file still refers to an external file.
- **Build:** Spring Boot, PostgreSQL, Vue 3, Keycloak, Mailpit and a Vocabulary Manager stub, from the specs and digest only ([`generated/run1/`](./generated/run1/)). 291 of 291 API, 36 of 36 UI.
- **Upstream applies a rule no spec states:** a schema file must declare its resource type inside the Turtle. Every create in the test suite fails on it, so the upstream baseline says little about the rest.
- **Lesson:** as with the first candidate, the specs plus a written decision list are buildable. Here the list is twice as long, and at least one rule lives only in the code. The decision list is the real deliverable for the spec owners.

![Schema Manager swap test: existing and generated UI and back-end, crossed](./experiments/swap/swap-overview.svg)

## Layout

| Path | What |
|---|---|
| [`specs/`](./specs/README.md) | Frozen input set and story index |
| [`spec-digest.md`](./spec-digest.md) | Step 1: scope, enhancement pairs, decisions D1 to D64 (D64 from the PSO tests, run 1.2), open questions |
| [`tests/`](./tests/README.md) | Steps 2 and 4: 291 API and 36 UI scenarios (behave, requests, Playwright), webhook receiver, fixtures, reports |
| [`generated/run1/`](./generated/run1/) | Step 3: the build, with `TRACEABILITY.md` and `BUILD-LOG.md` |
| [`pipeline/`](./pipeline/) | The briefs for steps 2 to 4 as used |
| [`experiments/swap/`](./experiments/swap/README.md) | Step 5: swap experiments with upstream |
| [`experiments/pso/`](./experiments/pso/README.md) | Step 6: the PSO test suite on the build and upstream |
| [`findings.md`](./findings.md) | Findings per step |

Swap tests (28 Oct): the same API walk on both backends gives the same status for 33 of 41 calls; each UI works for every user action on the other backend, with a few empty columns and one blank page. The schema files are not interchangeable: the rules for a valid file differ and neither is published. See [`experiments/swap/`](./experiments/swap/README.md).

PSO tests (29 Oct): the API tests of the PSO test team pass 20 of 27 on the build (upstream 14 of 27); none of the 7 failures is a build defect. See [`experiments/pso/`](./experiments/pso/README.md).

Run 1.2 (4 Nov): with the PSO tests as a source below the specifications, one decision was added (D64, a RESOURCE schema declares its resource type). Own suites 293 of 293 API and 36 of 36 UI; PSO 23 of 27 with the environment stand-ins (was 21). See [`findings.md`](./findings.md).
