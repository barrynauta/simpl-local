I've written the review (`inventory-review.md`) and the links file (`links.json`) next to the inventory.

**Extraction issues:** 3 of the 307 are parser errors and 304 are real properties of the specs.
- **SIMPL-5152/AC6 "no Then":** the source has `then:` followed by four sub-items, and the script dropped them.
- **SIMPL-20519, two paths "without a method":** the markdown underscores (`_POST /…_`, `PUT _/…_`) hid the method, so the script linked extra operations.

I also found parser problems that are not in the issue list:
- **Merged criteria:** SIMPL-278 has 6 criteria that became 4, and SIMPL-6284 has 8 that became 2.
- **Lost nested items:** sub-lists were dropped in SIMPL-4637, SIMPL-15909 and SIMPL-18603.
- **`[DEPRECATES]` notes:** they sit on the wrong criterion or shift the labels in SIMPL-22924, 24263, 22677, 22684 and 24269.
- **Footnotes:** they are appended to the last criterion of a story.
- **Cut requirements:** BP03A.02 and BP03A.03 are cut off at 600 characters.
- **Wrong user story:** SIMPL-22924's "As a" was taken from a sentence that starts "As a result".

**Spot check:** 8 of 10 stories match.
- **SIMPL-18603:** AC1 and AC2 lost their field lists.
- **SIMPL-31516:** AC4 has a footnote appended to it.

**Links:** 747 in total, 188 named and 559 inferred. All 294 links to process requirements are inferred, because no criterion names a requirement id.

**Coverage:**
- **Criteria:** 111 of the 567 live criteria link to neither an operation nor a requirement.
- **Operations:** 6 of 46 have no criterion: version info, get one validation rule, both onboarding-status operations, delete document, and supported MIME types.
- **Requirements:** 14 of 28 have none, covering monetisation, agent deployment, key pair, credentials and the whole 3A.4 group.

**Main word pairs** (may mean the same):
- onboarding procedure template / onboarding template / onboarding procedure
- NOTARY / Tier2 authorization operator
- T2IAA_M / Tier 2 authorization manager
- APPLICANT / user responsible for onboarding / applicant dataspace participant user
- approved / accepted
- ERROR / FAULT
- rejection cause / rejection reason
- application instructions / onboarding instructions
- event log / business log
- HOURS, DAYS, YEARS / HOUR, DAY, YEAR

**My choices:**
- I did not read the `attempt1/` and `attempt2/` folders, so this review is independent of them.
- The spot check used a fixed random seed (20261202).
- I marked a link "named" only when the text uses the API's own path, so old path names count as inferred.