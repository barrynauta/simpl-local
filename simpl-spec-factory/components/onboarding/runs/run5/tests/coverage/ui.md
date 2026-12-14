# UI coverage (`@ui`, Gherkin only)

Step 60 adds the browser steps. These scenarios do not run in the `api` or `store-down` modes
(run.sh excludes `@ui`). Set-up steps reuse the API step texts of the suite where they exist, so the
data part already runs; the browser steps are undefined until step 60.

## Files and counts

| File | Scenario definitions | Runnable scenarios (outline rows expanded) |
|---|---|---|
| features/ui_access_and_entry.feature | 20 | 26 |
| features/ui_applicant_requests.feature | 33 | 41 |
| features/ui_notary_requests.feature | 38 | 47 |
| features/ui_templates.feature | 18 | 19 |
| features/ui_rules.feature | 19 | 25 |
| features/ui_credentials.feature | 10 | 17 |
| Total | 138 | 175 |

One scenario is `@wip` as well as `@ui`: the deployment guide check (SIMPL-20516/AC5, SIMPL-20250/AC9).

## Stories treated

All 79 stories with `[UI]` in the title in ids.json. 71 have live criteria; 8 have none after D74 and
D2 (SIMPL-257, SIMPL-1148, SIMPL-1152, SIMPL-2815, SIMPL-3910, SIMPL-15909, SIMPL-18603, SIMPL-18671).
No API-area story was taken over.

Live UI criteria: 275. Tagged: 273. Uncovered: 2.

## Uncovered live criteria

| Criterion | Reason |
|---|---|
| SIMPL-268/AC3 | The credentials archive is superseded and not built (D78). The UI downloads one file, certificate.pem, covered under SIMPL-22408. |
| SIMPL-5594/AC2 | A renewed credential is superseded and not built (D78). Later clicks download the same credential (SIMPL-22408/AC3 scenario). |

## Unassigned live criteria (neither the API area list nor a UI story)

| Criterion | Note |
|---|---|
| SIMPL-5488/AC1 to AC5 | `[API] Applicant dataspace participant submits the credentials creation`. D78: an Identity Provider operation, stubbed in the factory stack. The UI credential scenarios touch it through the IdP stub journal, but they do not carry these tags. Needs an owner (API area or uncovered with the D78 reason). |

## Assumptions and readings

- AC numbering of stories with unnumbered bold 'Given' lines:
  - SIMPL-278 (6 lines, 4 ids): AC1 buttons; AC2 approve (confirm and process); AC3 reject (confirm and process); AC4 feedback.
  - SIMPL-6284 (8 lines, 2 ids): AC1 the submit flow (lines 1 to 4); AC2 the disabled states and the expiry date (lines 5 to 8).
  - SIMPL-259 has 3 numbered items but 2 ids: item 3 ('login rejected') is folded into AC2.
- SIMPL-24286/AC3 is in the D74 retire list, but D74's settled text says 'un-retire SIMPL-24286/AC3'. It is tagged and tested. It is not counted in the 275.
- Status labels are compared ignoring case (D28 gives 'In progress', the settled build text 'IN PROGRESS').
- Landing after login is the request list for every applicant (D2, D67 as built). The legacy route /onboarding/application/request goes to the creation page (D67 as built).
- Who decided a request is not shown; the decision time is (D35). This narrows SIMPL-264/AC3, SIMPL-4637/AC1, SIMPL-4697/AC5 and SIMPL-4699/AC3.
- Comments and instructions are plain text in a plain text area (D25). 'Rich text' in SIMPL-4637/AC4 and SIMPL-4655/AC1 is read that way.
- The author of a comment is the username (D77).
- 'ERROR' rule states mean FAULT (D8). SIMPL-8226/AC2 ('SUCCESS or FAULT', no retry button) is read as SUCCESS or REJECTED, since a FAULT is exactly what the retry button is for.
- The 'Additional documents requested' badge (D75) is checked on the applicant list and detail. SIMPL-4649/AC4 ('status indicating additional documents are requested') is read with D10 and D75: the status stays, the new slot shows.
- The NOTARY may comment and request documents only in IN_REVIEW (D10).
- eIDAS items depend on the UI switch at container start (D68). The step 'the UI runs with the eIDAS feature enabled/disabled' must pick the matching UI instance.
- The 'configured maximum' nesting of SIMPL-8500/AC10 is a UI setting. The build has no depth limit on the API (D8 as built).
- Accounts made by registration scenarios are removed in a cleanup (step 60 to implement).

## Contradictions found

- D67: the decision text routes an applicant by request count, but 'Build becomes' says the request list always, and the legacy URL goes to the creation page. SIMPL-23304/AC3 literally says 'details of my request'; SIMPL-21608/AC4, SIMPL-22684/AC5 and AC6 say the creation or detail page. The scenarios follow the build line and D2.
- D78 vs SIMPL-17750/AC2 and SIMPL-17945/AC3: those say 'disabled'; D78 (from SIMPL-22408, newest) says the button stays enabled once a credential is linked, and is not displayed before a CSR. The scenarios follow D78.
- D74: SIMPL-24286/AC3 is both in 'retires' and named as un-retired.
- D34: the decision text renames the column to 'Applicant email' with a substring filter; 'Build becomes' keeps 'Requester email' with an exact, case-insensitive filter. The scenarios follow the build line.
- Vocabulary: the regression feature's `@ui` scenarios use other phrases (for example 'the user opens the onboarding request'). Step 60 may want to align both.

## Criterion to scenario map (file:line of the Scenario line)

| Criterion | Scenarios |
|---|---|
| SIMPL-246/AC1 | ui_access_and_entry.feature:33 |
| SIMPL-246/AC2 | ui_access_and_entry.feature:75, ui_access_and_entry.feature:83 |
| SIMPL-246/AC3 | ui_access_and_entry.feature:90 |
| SIMPL-255/AC1 | ui_access_and_entry.feature:33 |
| SIMPL-255/AC2 | ui_access_and_entry.feature:75 |
| SIMPL-255/AC3 | ui_access_and_entry.feature:99 |
| SIMPL-256/AC1 | ui_access_and_entry.feature:12 |
| SIMPL-259/AC1 | ui_access_and_entry.feature:63 |
| SIMPL-259/AC2 | ui_access_and_entry.feature:75 |
| SIMPL-260/AC1 | ui_access_and_entry.feature:63 |
| SIMPL-260/AC2 | ui_access_and_entry.feature:83 |
| SIMPL-260/AC3 | ui_access_and_entry.feature:83 |
| SIMPL-261/AC1 | ui_applicant_requests.feature:14 |
| SIMPL-261/AC2 | ui_applicant_requests.feature:59 |
| SIMPL-261/AC3 | ui_applicant_requests.feature:59 |
| SIMPL-261/AC4 | ui_applicant_requests.feature:59 |
| SIMPL-263/AC1 | ui_applicant_requests.feature:90 |
| SIMPL-263/AC2 | ui_applicant_requests.feature:90 |
| SIMPL-263/AC3 | ui_applicant_requests.feature:90 |
| SIMPL-264/AC1 | ui_applicant_requests.feature:113 |
| SIMPL-264/AC2 | ui_applicant_requests.feature:113 |
| SIMPL-264/AC3 | ui_applicant_requests.feature:113 |
| SIMPL-266/AC1 | ui_applicant_requests.feature:122 |
| SIMPL-266/AC2 | ui_applicant_requests.feature:122 |
| SIMPL-266/AC3 | ui_applicant_requests.feature:122 |
| SIMPL-268/AC1 | ui_credentials.feature:91 |
| SIMPL-268/AC2 | ui_credentials.feature:100 |
| SIMPL-271/AC1 | ui_access_and_entry.feature:63 |
| SIMPL-271/AC2 | ui_access_and_entry.feature:111 |
| SIMPL-271/AC3 | ui_access_and_entry.feature:111 |
| SIMPL-272/AC1 | ui_access_and_entry.feature:63 |
| SIMPL-272/AC2 | ui_access_and_entry.feature:124 |
| SIMPL-272/AC3 | ui_access_and_entry.feature:124 |
| SIMPL-273/AC1 | ui_notary_requests.feature:15 |
| SIMPL-273/AC2 | ui_notary_requests.feature:21 |
| SIMPL-274/AC1 | ui_notary_requests.feature:15 |
| SIMPL-274/AC2 | ui_notary_requests.feature:28 |
| SIMPL-274/AC3 | ui_notary_requests.feature:37 |
| SIMPL-275/AC1 | ui_notary_requests.feature:50 |
| SIMPL-275/AC2 | ui_notary_requests.feature:50 |
| SIMPL-275/AC3 | ui_notary_requests.feature:50 |
| SIMPL-275/AC4 | ui_notary_requests.feature:37 |
| SIMPL-276/AC1 | ui_notary_requests.feature:68 |
| SIMPL-276/AC2 | ui_notary_requests.feature:68 |
| SIMPL-276/AC3 | ui_notary_requests.feature:79 |
| SIMPL-276/AC4 | ui_notary_requests.feature:89 |
| SIMPL-277/AC1 | ui_notary_requests.feature:111 |
| SIMPL-277/AC2 | ui_notary_requests.feature:111 |
| SIMPL-277/AC3 | ui_notary_requests.feature:111 |
| SIMPL-278/AC1 | ui_notary_requests.feature:128 |
| SIMPL-278/AC2 | ui_notary_requests.feature:136 |
| SIMPL-278/AC3 | ui_notary_requests.feature:152, ui_notary_requests.feature:165 |
| SIMPL-278/AC4 | ui_notary_requests.feature:136, ui_notary_requests.feature:152 |
| SIMPL-4636/AC1 | ui_credentials.feature:19 |
| SIMPL-4636/AC2 | ui_credentials.feature:40 |
| SIMPL-4636/AC3 | ui_credentials.feature:40 |
| SIMPL-4636/AC4 | ui_credentials.feature:50 |
| SIMPL-4636/AC5 | ui_credentials.feature:40 |
| SIMPL-4637/AC1 | ui_applicant_requests.feature:90 |
| SIMPL-4637/AC3 | ui_applicant_requests.feature:122 |
| SIMPL-4637/AC4 | ui_applicant_requests.feature:161 |
| SIMPL-4637/AC5 | ui_applicant_requests.feature:161 |
| SIMPL-4649/AC1 | ui_notary_requests.feature:245 |
| SIMPL-4649/AC2 | ui_notary_requests.feature:245 |
| SIMPL-4649/AC3 | ui_notary_requests.feature:253 |
| SIMPL-4649/AC4 | ui_notary_requests.feature:263 |
| SIMPL-4650/AC1 | ui_applicant_requests.feature:194 |
| SIMPL-4650/AC2 | ui_applicant_requests.feature:194 |
| SIMPL-4650/AC3 | ui_applicant_requests.feature:227 |
| SIMPL-4650/AC4 | ui_applicant_requests.feature:236 |
| SIMPL-4650/AC5 | ui_applicant_requests.feature:236 |
| SIMPL-4650/AC6 | ui_applicant_requests.feature:245 |
| SIMPL-4652/AC1 | ui_notary_requests.feature:274 |
| SIMPL-4652/AC2 | ui_notary_requests.feature:274 |
| SIMPL-4652/AC3 | ui_notary_requests.feature:274 |
| SIMPL-4652/AC4 | ui_notary_requests.feature:283 |
| SIMPL-4653/AC1 | ui_applicant_requests.feature:184 |
| SIMPL-4653/AC2 | ui_applicant_requests.feature:184 |
| SIMPL-4653/AC3 | ui_applicant_requests.feature:184 |
| SIMPL-4655/AC1 | ui_notary_requests.feature:296 |
| SIMPL-4655/AC2 | ui_notary_requests.feature:296 |
| SIMPL-4655/AC3 | ui_notary_requests.feature:296 |
| SIMPL-4655/AC4 | ui_notary_requests.feature:296 |
| SIMPL-4655/AC5 | ui_notary_requests.feature:307 |
| SIMPL-4690/AC1 | ui_applicant_requests.feature:161 |
| SIMPL-4690/AC2 | ui_applicant_requests.feature:161 |
| SIMPL-4690/AC3 | ui_applicant_requests.feature:161 |
| SIMPL-4690/AC4 | ui_applicant_requests.feature:161 |
| SIMPL-4690/AC5 | ui_applicant_requests.feature:172 |
| SIMPL-4697/AC1 | ui_notary_requests.feature:128 |
| SIMPL-4697/AC2 | ui_notary_requests.feature:152 |
| SIMPL-4697/AC3 | ui_notary_requests.feature:152 |
| SIMPL-4697/AC4 | ui_notary_requests.feature:152 |
| SIMPL-4697/AC5 | ui_notary_requests.feature:152 |
| SIMPL-4699/AC1 | ui_applicant_requests.feature:122 |
| SIMPL-4699/AC2 | ui_applicant_requests.feature:122 |
| SIMPL-4699/AC3 | ui_applicant_requests.feature:122 |
| SIMPL-4746/AC1 | ui_templates.feature:10 |
| SIMPL-4746/AC2 | ui_templates.feature:10 |
| SIMPL-4746/AC3 | ui_templates.feature:20 |
| SIMPL-4746/AC4 | ui_templates.feature:28 |
| SIMPL-4746/AC5 | ui_templates.feature:10 |
| SIMPL-4747/AC1 | ui_templates.feature:28 |
| SIMPL-4747/AC2 | ui_templates.feature:39 |
| SIMPL-4747/AC3 | ui_templates.feature:39 |
| SIMPL-4747/AC4 | ui_templates.feature:39 |
| SIMPL-4747/AC5 | ui_templates.feature:39 |
| SIMPL-4747/AC6 | ui_templates.feature:39 |
| SIMPL-4747/AC7 | ui_templates.feature:39 |
| SIMPL-5594/AC1 | ui_credentials.feature:91 |
| SIMPL-5594/AC3 | ui_credentials.feature:76 |
| SIMPL-5594/AC4 | ui_credentials.feature:100 |
| SIMPL-5698/AC1 | ui_applicant_requests.feature:73 |
| SIMPL-5698/AC2 | ui_applicant_requests.feature:73 |
| SIMPL-5698/AC3 | ui_applicant_requests.feature:81 |
| SIMPL-5698/AC4 | ui_applicant_requests.feature:59 |
| SIMPL-5698/AC5 | ui_applicant_requests.feature:51 |
| SIMPL-6283/AC1 | ui_notary_requests.feature:196 |
| SIMPL-6283/AC2 | ui_notary_requests.feature:196 |
| SIMPL-6283/AC3 | ui_notary_requests.feature:196 |
| SIMPL-6283/AC4 | ui_notary_requests.feature:196 |
| SIMPL-6283/AC5 | ui_notary_requests.feature:209 |
| SIMPL-6283/AC6 | ui_notary_requests.feature:209 |
| SIMPL-6284/AC1 | ui_applicant_requests.feature:256 |
| SIMPL-6284/AC2 | ui_applicant_requests.feature:81, ui_applicant_requests.feature:271, ui_applicant_requests.feature:278 |
| SIMPL-7923/AC1 | ui_rules.feature:15 |
| SIMPL-7923/AC2 | ui_rules.feature:20 |
| SIMPL-7923/AC3 | ui_rules.feature:30 |
| SIMPL-7923/AC4 | ui_rules.feature:40 |
| SIMPL-7923/AC5 | ui_rules.feature:73 |
| SIMPL-7923/AC6 | ui_rules.feature:73 |
| SIMPL-7923/AC7 | ui_rules.feature:86 |
| SIMPL-7923/AC8 | ui_rules.feature:73, ui_rules.feature:86 |
| SIMPL-8226/AC1 | ui_notary_requests.feature:321 |
| SIMPL-8226/AC2 | ui_notary_requests.feature:340 |
| SIMPL-8226/AC3 | ui_notary_requests.feature:356 |
| SIMPL-8227/AC1 | ui_templates.feature:187 |
| SIMPL-8227/AC2 | ui_templates.feature:187 |
| SIMPL-8227/AC3 | ui_templates.feature:201 |
| SIMPL-8227/AC4 | ui_templates.feature:201 |
| SIMPL-8227/AC5 | ui_templates.feature:217 |
| SIMPL-8228/AC1 | ui_notary_requests.feature:365 |
| SIMPL-8228/AC2 | ui_notary_requests.feature:372 |
| SIMPL-8228/AC3 | ui_notary_requests.feature:372 |
| SIMPL-8228/AC4 | ui_notary_requests.feature:372 |
| SIMPL-8228/AC5 | ui_notary_requests.feature:384 |
| SIMPL-8228/AC6 | ui_notary_requests.feature:175 |
| SIMPL-8228/AC7 | ui_notary_requests.feature:184 |
| SIMPL-8500/AC1 | ui_rules.feature:45 |
| SIMPL-8500/AC2 | ui_rules.feature:45 |
| SIMPL-8500/AC3 | ui_rules.feature:121 |
| SIMPL-8500/AC4 | ui_rules.feature:121 |
| SIMPL-8500/AC5 | ui_rules.feature:106 |
| SIMPL-8500/AC6 | ui_rules.feature:121 |
| SIMPL-8500/AC7 | ui_rules.feature:139 |
| SIMPL-8500/AC8 | ui_rules.feature:139 |
| SIMPL-8500/AC9 | ui_rules.feature:139 |
| SIMPL-8500/AC10 | ui_rules.feature:162 |
| SIMPL-8500/AC11 | ui_rules.feature:106 |
| SIMPL-8500/AC12 | ui_rules.feature:106 |
| SIMPL-8887/AC1 | ui_templates.feature:39, ui_templates.feature:59 |
| SIMPL-8887/AC2 | ui_templates.feature:80 |
| SIMPL-8887/AC3 | ui_templates.feature:80 |
| SIMPL-9746/AC1 | ui_templates.feature:39 |
| SIMPL-9746/AC2 | ui_templates.feature:39 |
| SIMPL-9746/AC3 | ui_templates.feature:68 |
| SIMPL-10511/AC1 | ui_rules.feature:15 |
| SIMPL-10511/AC2 | ui_rules.feature:20 |
| SIMPL-10511/AC3 | ui_rules.feature:30 |
| SIMPL-10511/AC4 | ui_rules.feature:40 |
| SIMPL-10511/AC5 | ui_rules.feature:61 |
| SIMPL-10511/AC6 | ui_rules.feature:61 |
| SIMPL-10511/AC7 | ui_rules.feature:86 |
| SIMPL-10511/AC8 | ui_rules.feature:61, ui_rules.feature:86 |
| SIMPL-13256/AC1 | ui_notary_requests.feature:224 |
| SIMPL-13256/AC2 | ui_notary_requests.feature:224 |
| SIMPL-13256/AC3 | ui_notary_requests.feature:234 |
| SIMPL-13257/AC1 | ui_applicant_requests.feature:206 |
| SIMPL-13257/AC2 | ui_applicant_requests.feature:194 |
| SIMPL-15726/AC1 | ui_credentials.feature:19 |
| SIMPL-15726/AC2 | ui_credentials.feature:62 |
| SIMPL-17750/AC1 | ui_credentials.feature:91 |
| SIMPL-17750/AC2 | ui_credentials.feature:114 |
| SIMPL-17944/AC1 | ui_credentials.feature:19 |
| SIMPL-17944/AC2 | ui_credentials.feature:40 |
| SIMPL-17944/AC3 | ui_credentials.feature:50 |
| SIMPL-17944/AC4 | ui_credentials.feature:40 |
| SIMPL-17945/AC1 | ui_credentials.feature:91 |
| SIMPL-17945/AC2 | ui_credentials.feature:100 |
| SIMPL-17945/AC3 | ui_credentials.feature:76 |
| SIMPL-17945/AC4 | ui_credentials.feature:100 |
| SIMPL-18234/AC1 | ui_templates.feature:39 |
| SIMPL-18234/AC2 | ui_templates.feature:39 |
| SIMPL-18234/AC3 | ui_templates.feature:91 |
| SIMPL-18234/AC4 | ui_templates.feature:91 |
| SIMPL-18234/AC5 | ui_templates.feature:104 |
| SIMPL-18234/AC6 | ui_templates.feature:91 |
| SIMPL-18329/AC1 | ui_applicant_requests.feature:147 |
| SIMPL-18911/AC1 | ui_templates.feature:117 |
| SIMPL-20243/AC1 | ui_applicant_requests.feature:295 |
| SIMPL-20243/AC2 | ui_applicant_requests.feature:295 |
| SIMPL-20243/AC3 | ui_applicant_requests.feature:308 |
| SIMPL-20243/AC4 | ui_applicant_requests.feature:308 |
| SIMPL-20243/AC5 | ui_applicant_requests.feature:324 |
| SIMPL-20243/AC6 | ui_applicant_requests.feature:337 |
| SIMPL-20243/AC7 | ui_applicant_requests.feature:337 |
| SIMPL-20250/AC1 | ui_rules.feature:186 |
| SIMPL-20250/AC2 | ui_rules.feature:199 |
| SIMPL-20250/AC3 | ui_rules.feature:186 |
| SIMPL-20250/AC4 | ui_rules.feature:208 |
| SIMPL-20250/AC5 | ui_rules.feature:228 |
| SIMPL-20250/AC6 | ui_rules.feature:243 |
| SIMPL-20250/AC7 | ui_rules.feature:228, ui_rules.feature:243 |
| SIMPL-20250/AC8 | ui_rules.feature:261 |
| SIMPL-20250/AC9 | ui_templates.feature:177 |
| SIMPL-20516/AC1 | ui_templates.feature:138 |
| SIMPL-20516/AC2 | ui_templates.feature:138 |
| SIMPL-20516/AC3 | ui_templates.feature:153 |
| SIMPL-20516/AC4 | ui_templates.feature:167 |
| SIMPL-20516/AC5 | ui_templates.feature:177 |
| SIMPL-20517/AC1 | ui_templates.feature:129 |
| SIMPL-21599/AC1 | ui_notary_requests.feature:396 |
| SIMPL-21608/AC3 | ui_access_and_entry.feature:172 |
| SIMPL-21608/AC4 | ui_access_and_entry.feature:160 |
| SIMPL-21608/AC7 | ui_applicant_requests.feature:59 |
| SIMPL-22408/AC1 | ui_credentials.feature:91 |
| SIMPL-22408/AC2 | ui_credentials.feature:100 |
| SIMPL-22408/AC3 | ui_credentials.feature:114 |
| SIMPL-22408/AC4 | ui_credentials.feature:100 |
| SIMPL-22408/AC5 | ui_credentials.feature:76 |
| SIMPL-22408/AC6 | ui_credentials.feature:131 |
| SIMPL-22676/AC1 | ui_access_and_entry.feature:141 |
| SIMPL-22676/AC2 | ui_access_and_entry.feature:160 |
| SIMPL-22676/AC3 | ui_applicant_requests.feature:105 |
| SIMPL-22676/AC4 | ui_access_and_entry.feature:205 |
| SIMPL-22676/AC5 | ui_applicant_requests.feature:134 |
| SIMPL-22676/AC6 | ui_applicant_requests.feature:59 |
| SIMPL-22684/AC1 | ui_access_and_entry.feature:20 |
| SIMPL-22684/AC2 | ui_access_and_entry.feature:33 |
| SIMPL-22684/AC3 | ui_access_and_entry.feature:43 |
| SIMPL-22684/AC4 | ui_access_and_entry.feature:51 |
| SIMPL-22684/AC5 | ui_access_and_entry.feature:141 |
| SIMPL-22684/AC6 | ui_access_and_entry.feature:150 |
| SIMPL-22684/AC7 | ui_applicant_requests.feature:14 |
| SIMPL-22684/AC8 | ui_applicant_requests.feature:59 |
| SIMPL-22684/AC9 | ui_applicant_requests.feature:30 |
| SIMPL-23302/AC1 | ui_access_and_entry.feature:141, ui_applicant_requests.feature:14 |
| SIMPL-23302/AC2 | ui_applicant_requests.feature:59 |
| SIMPL-23304/AC1 | ui_access_and_entry.feature:20 |
| SIMPL-23304/AC2 | ui_access_and_entry.feature:184 |
| SIMPL-23304/AC3 | ui_access_and_entry.feature:190 |
| SIMPL-23304/AC4 | ui_access_and_entry.feature:190 |
| SIMPL-24262/AC1 | ui_rules.feature:172 |
| SIMPL-24268/AC1 | ui_notary_requests.feature:15, ui_notary_requests.feature:101 |
| SIMPL-24268/AC2 | ui_notary_requests.feature:111 |
| SIMPL-24271/AC1 | ui_applicant_requests.feature:23 |
| SIMPL-24286/AC1 | ui_applicant_requests.feature:40 |
| SIMPL-24286/AC2 | ui_applicant_requests.feature:51 |
| SIMPL-24286/AC3 | ui_applicant_requests.feature:59 |
| SIMPL-31016/AC1 | ui_notary_requests.feature:111 |
| SIMPL-31018/AC1 | ui_applicant_requests.feature:359 |
| SIMPL-31018/AC2 | ui_applicant_requests.feature:359 |
| SIMPL-31018/AC3 | ui_applicant_requests.feature:374 |
| SIMPL-31018/AC4 | ui_applicant_requests.feature:374 |
| SIMPL-31018/AC5 | ui_applicant_requests.feature:386 |
| SIMPL-31019/AC1 | ui_notary_requests.feature:414 |
| SIMPL-31019/AC2 | ui_notary_requests.feature:414 |
| SIMPL-31019/AC3 | ui_notary_requests.feature:429 |
| SIMPL-31019/AC4 | ui_notary_requests.feature:445 |
| SIMPL-31019/AC5 | ui_notary_requests.feature:429, ui_notary_requests.feature:445 |
| SIMPL-31019/AC6 | ui_notary_requests.feature:460 |
| SIMPL-31308/AC1 | ui_applicant_requests.feature:14 |
| SIMPL-31308/AC2 | ui_applicant_requests.feature:30 |
| SIMPL-31476/AC1 | ui_applicant_requests.feature:90 |

## Step 60: browser steps

Written in step 60. The step texts of step 40 are unchanged; set-up data in three docstrings was corrected
(see "Test-writer fixes"). Details and results are in COVERAGE.md, section "UI automation (step 60)".
