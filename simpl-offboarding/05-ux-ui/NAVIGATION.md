# Off-boarding a participant: navigation (step 5)

Status: **draft for the designer** (4 Dec 2026); U2 to U17 of [QUESTIONS.md](QUESTIONS.md) accepted 4 Dec 2026, U1 open; the forced off-boarding (D2, D1.8) added after the validation (decision 3). Screens are in [SCREENS.md](SCREENS.md): S1 participant list, S2 participant detail, D1 off-boarding dialog with its states D1.1 to D1.8, D2 forced off-boarding dialog with its states D2.1 to D2.5, E1 e-mail. No role changes: both operators of a forced off-boarding hold IATTR_M.

No new page or menu entry is added. The off-boarding is reached only from the existing participant list and participant detail of the Identity Provider frontend (A24, OB-R01).

## Per role

| Role | Lands on | Reaches the off-boarding | Can do |
|---|---|---|---|
| GA operator, role IATTR_M | The Identity Provider frontend's existing start page; the participant list (S1) through its existing navigation | S1 row action Off-board or Repeat off-boarding; S2 action bar, the same actions | Start and repeat an off-boarding, see its result, filter the list on status; request a forced off-boarding after a stop on a check that could not be performed, and confirm or cancel another operator's request (never confirm their own) |
| Read-only user of the list (for example NOTARY) | As today | Not at all: the actions are not shown (C20) | See S1 and S2 with the status column, status field and filter |
| Any other GA user | As today | Not at all: S1 and S2 are not reachable (unchanged) | |
| Participant | No screen | Not at all | Receives E1 at its registered contact address when the off-boarding completes |

## Where each action leads

| From | Action | To |
|---|---|---|
| S1 | Choose or remove a status, Clear filter | S1, filtered (filter kept in the page address, U9) |
| S1 | Organisation name | S2 |
| S2 | Back to participants | S1 with the same filter |
| S1, S2 | Off-board (ACTIVE) | D1.1 confirmation |
| S1, S2 | Repeat off-boarding (OFFBOARDING) | D1.2 repeat confirmation |
| D1.1, D1.2 | Cancel, Escape | back to S1 or S2, nothing sent |
| D1.1, D1.2 | Off-board, Repeat off-boarding | D1.3 running |
| D1.3 | answer 201 COMPLETED | D1.4 completed |
| D1.3 | answer 201 STOPPED | D1.5 stopped |
| D1.3 | answer 201 INTERRUPTED | D1.6 interrupted |
| D1.3 | any other answer, or no answer | D1.7 error |
| D1.6 | Repeat off-boarding | D1.2 |
| D1.5 (only NOT_POSSIBLE, no FAILED) | Request forced off-boarding | D2.1 request |
| D2.1 | Send request | D2.2 request sent |
| D2.1 | Cancel | back to D1.5 |
| S2 (pending forced request) | Review forced off-boarding | D2.3 (another operator) or D2.4 (the requester) |
| D2.3 | Confirm forced off-boarding | D1.3 running, then D1.8 forced (or D1.5, D1.6, D1.7) |
| D2.3, D2.4 | Cancel request | D2.5 cancelled |
| D2.2 to D2.5, D1.8 | Close | back to S1 or S2, read again (P6) |
| D1.4 to D1.7 | Close | back to S1 or S2, read again (P6) |
| D1.7 after 401 | Close | the frontend's existing login |
| D1.7 after 404 | Close | S1 (the participant is gone from the list) |
| Offboarding service, after COMPLETED | (no user action) | E1 to the participant, unless there is no address (C12) |

## Diagram

```mermaid
flowchart TD
    start(["GA operator logged in<br/>(IATTR_M)"]) --> S1
    ro(["Read-only user<br/>(for example NOTARY)"]) -->|"no off-boarding actions"| S1
    S1["S1 Participant list<br/>status column, status filter"]
    S2["S2 Participant detail<br/>status, status since"]
    S1 -->|"organisation"| S2
    S2 -->|"Back to participants"| S1
    S1 -->|"Off-board (ACTIVE)"| C1
    S2 -->|"Off-board (ACTIVE)"| C1
    S1 -->|"Repeat off-boarding (OFFBOARDING)"| C2
    S2 -->|"Repeat off-boarding (OFFBOARDING)"| C2
    subgraph D1["D1 Off-boarding dialog"]
        C1["D1.1 Confirmation"]
        C2["D1.2 Repeat confirmation"]
        R["D1.3 Running<br/>up to 60 s"]
        OK["D1.4 Completed"]
        ST["D1.5 Stopped<br/>checks listed"]
        INT["D1.6 Interrupted"]
        ERR["D1.7 Error<br/>status re-read"]
        C1 -->|"Off-board"| R
        C2 -->|"Repeat off-boarding"| R
        R -->|"201 COMPLETED"| OK
        R -->|"201 STOPPED"| ST
        R -->|"201 INTERRUPTED"| INT
        R -->|"4xx, 5xx, no answer"| ERR
        INT -->|"Repeat off-boarding"| C2
        FRC["D1.8 Forced"]
    end
    subgraph D2["D2 Forced off-boarding dialog"]
        RQ["D2.1 Request<br/>reason required"]
        SENT["D2.2 Request sent<br/>waits for a second operator"]
        RV["D2.3 Review<br/>another operator"]
        OWN["D2.4 Review<br/>the requester"]
        CAN["D2.5 Cancelled"]
        RQ -->|"Send request"| SENT
        RV -->|"Cancel request"| CAN
        OWN -->|"Cancel request"| CAN
    end
    ST -->|"Request forced off-boarding<br/>(not possible only)"| RQ
    S2 -->|"Review forced off-boarding"| RV
    S2 -->|"Review forced off-boarding (own)"| OWN
    RV -->|"Confirm forced off-boarding"| R
    R -->|"201 FORCED"| FRC
    FRC -->|"Close"| back
    SENT -->|"Close"| back
    CAN -->|"Close"| back
    C1 -->|"Cancel"| back
    C2 -->|"Cancel"| back
    OK -->|"Close"| back
    ST -->|"Close"| back
    INT -->|"Close"| back
    ERR -->|"Close"| back
    back(["Back to S1 or S2,<br/>read again"])
    OK -.->|"Offboarding service, outbox"| E1["E1 E-mail to the participant"]
```
