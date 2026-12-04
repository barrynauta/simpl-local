I wrote `inventory-review.md` and `links.json` (864 links) in `components/onboarding/inventory/`. One thing is left over: four scratch scripts in `/tmp` (`r12b_*`). Deleting them needed an approval I couldn't get in this headless run, so they are still there.

**Extraction issues:** 33 of the 257 are parser errors and 224 are real properties of the specs.
- **No acceptance criteria found (10 stories):** each has plain numbered or bulleted criteria with no Given/When/Then.
- **Several scenarios merged into one criterion:** SIMPL-266, SIMPL-278, SIMPL-6284 and SIMPL-7923. Inline "when"/"then" was also not split in SIMPL-5114/AC2.
- **Keywords missed:** a lowercase "when"/"then" at the start of a line (SIMPL-5691/AC7), and Jira `*`/`{*}` markup hiding them (SIMPL-8227; the same markup also dropped its first criterion).
- **Lost sub-list:** a "then:" followed by a nested list (SIMPL-5152/AC6); its four items are gone.
- **Methods and paths:** "GET request to" was not read as a method (4 issues), and server prefixes like `/v1` or `/tier1/v2` were not stripped (3 issues).

I also found parser errors that raised no issue: 7 wrong story titles, 124 of 132 broken user-story fields, and paths without a leading slash that were never picked up.

**Spot check (10 random stories):** 8 match the source. In SIMPL-22924 the deprecation marker lines are attached to the wrong criteria. SIMPL-256 has neither of its two criteria, and its title is stored as "Acceptance Criteria".

**Coverage:**
- 65 of 517 live criteria link to no operation and no requirement.
- 6 of 46 operations have no criterion.
- 14 of 28 business process requirements have no criterion: monetisation, agent deployment, key pair, credentials, and all of 3A.4.

**Links:** 198 named and 666 inferred. No criterion names a business process id, so every requirement link is inferred.

**Main word pairs:**
- onboarding procedure template / onboarding template / onboarding procedure
- Applicant / user responsible for onboarding / applicant dataspace participant
- NOTARY / Tier 2 authorization operator / approving authority user
- "accepted" / APPROVED, "status new" / IN PROGRESS, ERROR / FAULT
- rejection cause / rejection reason, application / onboarding instructions
- business log / event log

**Choices I made:**
- Paths with their own server prefix count as named.
- Older path forms like `/onboarding-request/...` count as inferred.
- I did not use footnotes as the basis for any link.
- UI criteria that only cover layout, login or navigation get no operation link.