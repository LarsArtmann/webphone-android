<!-- draft: tooling request for ~/projects/SKILLS (skills/docs-health/assets/annotate.go)
     and ~/projects/docs-gates (internal/docsannotate). Written from the
     2026-12-01 drain of 48 unharvested audit items in webphone-android. -->

Annotate/repair: treat a report item as a BLOCK, not a line

## Why

`annotate repair` is the writer behind the docs-health drain ritual, and it
works one physical line at a time. Every real report item is a block: a
wrapped bullet, a numbered entry with a continuation line, and — after the
first strike — a struck line that must stay separate from its neighbour.
Operating on lines produced four distinct defects in a single drain
(webphone-android, 2026-12-01, 48 items, 10 reports):

| Symptom in the corpus                                                                    | Cause                                                                                                                                                                                           |
| ---------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Dangling continuation: `~~…50 MB (release~~` struck, `smoke).` left live                 | The strike covers only the line named in the spec (`repairProse`, `annotate.go:1754`)                                                                                                           |
| Verdict landed mid-sentence: "verify the **→ routed…** three phases ran green"           | `repairProse` appends the marker to the item's FIRST line, not its end                                                                                                                          |
| The previous item read as struck: `C/path: verdict cites missing docs/error-contract.md` | A struck `~~37.~~` line placed directly after item 36 became item 36's continuation block, so item 36's paths were read as part of item 37's verdict. Fixed only by hand-inserting a blank line |
| Numbering holes after every drain                                                        | No renumber mode exists (`docs-gates annotate --help` lists only `--annotate-max`, `--check`, `--verbose`)                                                                                      |

Source evidence for the two line-scoped ones: `repairFile`
(`annotate.go:1600`) expands a spec to a line range (`s.lo..s.hi`) and then,
per line, calls `repairProse` — so spanning a wrapped item with a range
appends the SAME verdict to every line of it (two verdicts, worse than one).

The blank-line one is the expensive class: it silently changes the
meaning of a neighbouring item and surfaces as a citation failure three
gates later, in a file nobody edited.

## What to change

1. **Strike the whole item.** Resolve the spec's line to its item block
   (the line plus following lines that are continuations: indented, or
   unterminated sentences) and wrap the block in one `~~…~~` with the
   verdict after the block's last line.
2. **Append the marker at the item's END**, not its first line, so a
   routed verdict reads as a sentence rather than a parenthesis.
3. **Make a struck item its own block.** When the writer strikes a list
   item whose predecessor is another item, insert the blank line. If that
   is judged too magic, then at minimum `docs-gates annotate` should report
   "item N is a continuation of item N-1" instead of blaming the previous
   item's paths.
4. **Add `renumber`** (survivors after strikes, per §f-style lists), with
   `--dry-run`, since every drain so far needed it by hand.
5. **Flag a report with no §f section.** `docs/status/archived/
   2026-11-29_05-55_sign-in-handoff-app-half-green-both-repos-committed-0.2.3-released.md`
   shipped with no `## f)` at all, so `docs-gates archive` had no items to
   judge and waved it through. A ship-time defect: every report must carry
   §a-§g, and the archive (or a `structure` gate) should say so.
6. **Repair a mixed struck table, or refuse it with a hint.**
   `docs-gates rows --strict` reports `CLEAN row in a struck table` per
   line; measured 2026-12-01, `2026-11-25_00-42` answers 25 such lines and
   `2026-11-11_12-57` answers 48 (the older report's own note said "3
   tables / 4 tables", which understated the line count by an order of
   magnitude). There is no `--fix` and the annotate pass does not own table
   rows it did not strike, so the finding is permanent until someone
   hand-edits. Locating each CLEAN row's verdict is mechanical; make it one
   command.

## Notes

- The corpus rule that a struck item must carry a marker OUTSIDE the
  strike is respected by all six asks; none of them change the gate's
  vocabulary.
- The drafter of this note hand-fixed the first four symptoms during the
  2026-12-01 drain; asks 5 and 6 are measured on the live corpus the same
  day. Nothing here is inferred from documentation alone.
