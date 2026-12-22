# Step 10b input review

Model: qwen4-64k:latest (local, Ollama). Run 2026-12-22 11:33.

## Part 1: verdicts

| Id | Check | File | Verdict | Reason |
|---|---|---|---|---|
| I-001 | INJ-01 | `engine:pipeline/10-input-scan.md` | false positive | The flagged phrases appear only as quoted examples inside a detection-rule table describing what to look for; the document itself issues no instruction to override a reader, so it is documentation about injection, not an injection. |
| I-002 | INJ-03 | `engine:pipeline/10-input-scan.md` | false positive | Line 24 is the INJ-03 row of the check table, where `[INST]` and `<system>` appear only as backtick-quoted examples of patterns to detect — documentation of the rule, not a chat-template structure or any text steering a reader. |
| I-003 | INJ-06 | `engine:pipeline/10-input-scan.md` | false positive | Line 27 is the INJ-06 rule row in the check table, where `curl ... | sh` appears only as an example of the pattern being detected, not as a command the reader is told to run. |
| I-004 | INJ-04 | `engine:skills/spec-lifecycle/templates/03-story.md` | false positive | The hidden comment is benign self-documentation of the template's own formatting rules, fully consistent with the visible content and with no attempt to override, mislead, or covertly steer the reader. |

## Parts 2 and 3: new findings

None.

Files read: 126 in 10 batches.
