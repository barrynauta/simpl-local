# Off-boarding a participant: navigation (step 5)

Status: **draft for the designer** (4 Dec 2026); U2 to U17 of [QUESTIONS.md](QUESTIONS.md) accepted 4 Dec 2026, U1 open; the forced off-boarding (D2, D1.8) added after the validation (decision 3); round 2 of the validation renamed the screens to SC1 and SC2 (m7) and added the participant's own users and the repeat from an error state (m33). Screens are in [SCREENS.md](SCREENS.md): SC1 participant list, SC2 participant detail, D1 off-boarding dialog with its states D1.1 to D1.8, D2 forced off-boarding dialog with its states D2.1 to D2.5, E1 e-mail. No role changes: both operators of a forced off-boarding hold IATTR_M. Factory run 1 (5 Dec 2026) added the pager of SC1 (U22) and named the read-only view as every user without IATTR_M who can read the list (U23).

No new page or menu entry is added. The off-boarding is reached only from the existing participant list and participant detail of the Identity Provider frontend (A24, OB-R01).

## Per role

| Role | Lands on | Reaches the off-boarding | Can do |
|---|---|---|---|
| GA operator, role IATTR_M | The Identity Provider frontend's existing start page; the participant list (SC1) through its existing navigation | SC1 row action Off-board or Repeat off-boarding; SC2 action bar, the same actions | Start and repeat an off-boarding, see its result, filter the list on status; request a forced off-boarding after a stop on a check that could not be performed, and confirm or cancel another operator's request (never confirm their own) |
| Read-only user of the list: any user who can read it without role IATTR_M (for example NOTARY, U23) | As today | Not at all: the actions are not shown (C20) | See SC1 and SC2 with the status column, status field and filter |
| Any other GA user | As today | Not at all: SC1 and SC2 are not reachable (unchanged) | |
| Participant | No screen of this process | Not at all | Receives E1 at its registered contact address when the off-boarding completes or is forced |
| Participant's own Tier 1 users (for example the applicant) | The Identity Provider frontend's login | Not at all | After off-boarding their accounts are disabled (AD-21): a login shows the existing disabled-account message of the frontend (to check, U1); a session already open runs on until its token expires (step 2 §9, m26). During Offboarding an applicant who reads its own participant sees the new status with `participants.status.*` (m33) |

## Where each action leads

| From | Action | To |
|---|---|---|
| SC1 | Choose or remove a status, Clear filter | SC1, filtered, page 1 (filter kept in the page address, U9) |
| SC1 | Previous, Next under the table | SC1, the previous or next page (page kept in the page address with the filter, U22) |
| SC1 | Organisation name | SC2 |
| SC2 | Back to participants | SC1 with the same filter |
| SC1, SC2 | Off-board (ACTIVE) | D1.1 confirmation |
| SC1, SC2 | Repeat off-boarding (OFFBOARDING) | D1.2 repeat confirmation |
| D1.1, D1.2 | Cancel, Escape | back to SC1 or SC2, nothing sent |
| D1.1, D1.2 | Off-board, Repeat off-boarding | D1.3 running |
| D1.3 | answer 201 COMPLETED | D1.4 completed |
| D1.3 | answer 201 STOPPED | D1.5 stopped |
| D1.3 | answer 201 INTERRUPTED | D1.6 interrupted |
| D1.3 | any other answer, or no answer | D1.7 error |
| D1.6 | Repeat off-boarding | D1.2 |
| D1.7 (status re-read OFFBOARDING) | Repeat off-boarding | D1.2 (m33) |
| D1.5 (only NOT_POSSIBLE, no FAILED) | Request forced off-boarding | D2.1 request |
| D2.1 | Send request | D2.2 request sent |
| D2.1 | Cancel | back to D1.5 |
| SC2 (pending forced request) | Review forced off-boarding | D2.3 (another operator) or D2.4 (the requester) |
| D2.3 | Confirm forced off-boarding | D1.3 running, then D1.8 forced (or D1.5, D1.6, D1.7) |
| D2.3, D2.4 | Cancel request | D2.5 cancelled |
| D2.2 to D2.5, D1.8 | Close | back to SC1 or SC2, read again (P6) |
| D1.4 to D1.7 | Close or Escape | back to SC1 or SC2, read again (P6); focus as P8 (M20) |
| D1.7 after 401 | Close | the frontend's existing login |
| D1.7 after 404 | Close | SC1 (the participant is gone from the list) |
| Offboarding service, after COMPLETED | (no user action) | E1 to the participant, unless there is no address (C12) |

## Diagram

```mermaid
flowchart TD
    start(["GA operator logged in<br/>(IATTR_M)"]) --> SC1
    ro(["Read-only user<br/>(for example NOTARY)"]) -->|"no off-boarding actions"| SC1
    SC1["SC1 Participant list<br/>status column, status filter"]
    SC2["SC2 Participant detail<br/>status, status since"]
    SC1 -->|"organisation"| SC2
    SC2 -->|"Back to participants"| SC1
    SC1 -->|"Off-board (ACTIVE)"| C1
    SC2 -->|"Off-board (ACTIVE)"| C1
    SC1 -->|"Repeat off-boarding (OFFBOARDING)"| C2
    SC2 -->|"Repeat off-boarding (OFFBOARDING)"| C2
    subgraph D1["D1 Off-boarding dialog"]
        C1["D1.1 Confirmation"]
        C2["D1.2 Repeat confirmation"]
        R["D1.3 Running<br/>up to 60 s, UI waits 75 s"]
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
        ERR -->|"Repeat off-boarding<br/>(re-read OFFBOARDING)"| C2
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
    SC2 -->|"Review forced off-boarding"| RV
    SC2 -->|"Review forced off-boarding (own)"| OWN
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
    back(["Back to SC1 or SC2,<br/>read again"])
    OK -.->|"Offboarding service, outbox"| E1["E1 E-mail to the participant"]
```
