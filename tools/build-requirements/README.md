# build-requirements

Builds [`Requirements/`](../../Requirements/README.md) from two local clones of the Simpl-Open foundations repositories:

- `requirements`, the PBI export (default `~/src/gitlab/foundations/requirements/requirements`)
- `business-processes`, the process descriptions, dynamic views and tile icons (default `~/src/gitlab/foundations/business-processes`)

```
git -C ~/src/gitlab/foundations/requirements pull
git -C ~/src/gitlab/foundations/business-processes pull
python3 tools/build-requirements/build.py
```

It wipes `Requirements/` and builds it again. It needs Python 3.10+ and Pillow. It prints the number of pages, processes, items and dead links, and exits with 1 if a link is dead.

## What it changes compared to the export

- The business process folders sit directly under `Requirements/`, named like the `business-processes` folders (`bp03a-onboarding-participant-providers`). For BP11 and SA10, which have no folder there, the name comes from the L0 title.
- A process folder's `README.md` is the L0 item. Its *Relations* section holds what is under it only once: the export's Children list is replaced by the tree, with the L1 items on top (and their item counts), expandable down to the user stories. The L1 table and the separate Tree section of the export are left out. The L1 folders sit directly in it, without an `L0-SIMPL-...` folder.
- Next to it: `business-process.md`, the dynamic view and the step pages, with their pictures in `media/`. The process text itself (overview, actors, assumptions, prerequisites, steps, outcomes) is only on `README.md`, from the Jira export, which is newer than the capture in `business-processes`. `business-process.md` keeps only what `README.md` lacks: the figures, the list of step pages, the canonical source, related links and the source defects found at capture. Links to processes without requirements point to `business-processes` on code.europa.eu.
- The non-functional L0 (`SIMPL-10886`) and its 75 items are left out, also from the PBI Browser, the Traceability Tree and the totals.
- `README.md` is the tile overview of all processes. Processes without items get a grey tile without a link. BP02 has no tile of its own; its subprocesses BP02A to BP02G each have one.
- `zz_out_of_scope/` (cancelled PBIs) is left out.
- Acceptance criteria that the export has in bold from start to end lose that bold; in a GIVEN, WHEN, THEN criterion only the keywords stay bold, as in the other stories. Stray escaped asterisks after such a line are dropped. Lines with bold inside them are left as they are (5 lines).
- Two Jira fields on the status line of item pages are left out: *To Integrate* (SC-1's integration planning) and *PUBLISHED IN WEB SITE* (whether the item is on the public site). The status label stays as the export maps it: *Planned*, *In development* or *Developed* (for example the Jira statuses *Ready for DG Acceptance* and *DevTeam PBI is ready for Implementation check* both show as Developed).
- The PBI Browser and Traceability Tree are in `pbi-browser.md`; the items by folder are in `all-items.md`.

## Icons

`icons/` holds the icons that `business-processes/media` does not have: BP02E, BP02F, BP02G and BP10 from the [public index page](https://simpl-programme.ec.europa.eu/documentation/requirements/business-processes-overview), and BP02A, BP02B, BP02C, BP11 and SA10, drawn by `make_icons.py` in the same style. To replace one, put a 128 x 128 PNG named like `bp11-icon.png` in `icons/` and run the build.
