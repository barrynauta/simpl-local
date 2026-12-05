# Offboarding (Simpl-Open), factory build run 1: documentation

Status: proposed by the documentation step, 5 Dec 2026. The document owner checks it.

## What the component does

The Offboarding service (`offboarding-be`) lets the governance authority remove a participant from its data space for good.
An operator with role IATTR_M starts an off-boarding with a mandatory reason of 20 to 2000 characters.
The service first checks that the participant has no active contracts or negotiations and, for a provider, no published resource descriptions.
If a check fails or cannot be performed, the attempt ends STOPPED and nothing changes.
If every check passes, the service sets the participant to Offboarding, suspends and then revokes every credential, disables the participant's recorded Tier 1 accounts, sets the status to Offboarded and queues an e-mail to the participant on the Kafka topic `notifications`.
If a step after the Offboarding mark fails, the attempt ends INTERRUPTED and the operator repeats it until it completes.
When a stop was caused only by a check that could not be performed, one operator can request a forced off-boarding and a second operator confirms it (four eyes); the result is then FORCED.
Every attempt is recorded in an append-only store and can be read back through the API.
A small web UI (participant list, participant detail and two dialogs) offers the same tasks; in this build it stands in for the Identity Provider frontend.
The neighbours (Identity Provider, Catalogue, Onboarding, Users and Roles, participant agents) run as WireMock stubs in this build, so their state does not change after an off-boarding.

## The guides

| Guide | For whom | What it holds |
|---|---|---|
| [user-guide.md](user-guide.md) | GA operators and read-only users | Every task in the UI and the API, step by step, with the exact screen texts, per role and with the stories covered |
| [operator-guide.md](operator-guide.md) | Whoever runs the stack | Start and stop, every setting with default and meaning, health and metrics, logs, background jobs, failure states, backup, upgrade |
| [api-guide.md](api-guide.md) | Client developers | The six operations: purpose, role, a worked request and answer, error answers and problem types |
| [DOC-CHECK.md](DOC-CHECK.md) | The document owner | Coverage table, differences between build and specifications, and the claims checked against the running stack |

## Known limits in short

The build passed 275 of 306 test scenarios. The known failures are listed as known limits in each guide and in [DOC-CHECK.md](DOC-CHECK.md). The most visible one: the UI shows the text for an unexpected answer on every 409 answer, instead of the specific text.
