# Off-boarding a participant: a new business process through all eight steps

An experiment of the AI mini-lab (4 Dec 2026). A new Simpl-Open business process, off-boarding a participant from a data space, is written from scratch and taken through the eight steps of the software life cycle. Each step has its own folder. People approve every step before the next one starts.

The aim is to test, on a small real process, how far the work can be split as on the mini-lab deck: in the early steps people write and AI checks, in the later steps AI writes and people check. The decision stays with a person in every step.

| Folder | Step | Who writes | Approver | Status |
|---|---|---|---|---|
| [01-requirements](01-requirements/REQUIREMENTS.md) | Requirements | People (the agreed minimum), with an AI check | Barry Nauta | approved 4 Dec 2026 |
| [02-architecture](02-architecture/ARCHITECTURE.md) | Architecture | AI, against the Simpl-Open patterns and API guidelines | Barry Nauta | approved 4 Dec 2026 |
| [03-user-stories](03-user-stories/README.md) | User stories | AI | Barry Nauta | approved 4 Dec 2026 |
| [04-acceptance-criteria](04-acceptance-criteria/README.md) | Acceptance criteria | People write the main criteria, AI adds the corner cases (this run: AI drafted both, marked main or corner) | Barry Nauta | accepted 4 Dec 2026 by the operator; C1, C2 open |
| [05-ux-ui](05-ux-ui/) | UX and UI | AI | Barry Nauta | draft 4 Dec 2026; U2 to U17 accepted and carried into steps 2 to 4, U1 open |
| [06-code](06-code/) | Code | AI (spec factory, step 50) | gates | not started |
| [07-testing](07-testing/) | Testing | AI (spec factory, steps 40, 45, 60, 70) | gates | not started |
| [08-documentation](08-documentation/) | Documentation | AI | Barry Nauta | not started |

Inputs are limited to the approved requirements, the public Simpl-Open architecture and API guidelines, and public component documentation. No contract positions, earlier proposals or correspondence. The journal is in [JOURNAL.md](JOURNAL.md).

Changing course is part of the test. When a later decision changes an earlier step, the change is made in that step, carried to every step that traces to it, and the code is rebuilt. Each step therefore names the ids it traces to (requirements OB-R, process steps BP-OB, decisions AD, questions), so the reach of a change can be found.
