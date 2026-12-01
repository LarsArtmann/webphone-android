# Audit ratchet drained 48 → 0, ABI self-test, release digests, gate green

**2026-12-01 16:11 CET** — second session of the day, continuing the
13:06 buildflow/ruff/docs-gates/Gradle-9.9.3 session.

**Scope line.** Everything below is what THIS session did or noticed. The
prior session's report (`2026-12-01_13-06`) is the baseline; its §f items
that closed here were struck in place rather than restated.

**Headline.** The `audit-all` ratchet that the morning session left pinned
at 48 is now drained to **zero** and the pin is GONE (strict fleet
default). Two gate gaps became real capabilities: the ABI checker now
proves itself against embedded fixtures, and a published release now
states its APK's sha256. Gate verdict: **GATE GREEN at `8d5f514`**
(`.gate-last-green`, 16:18 CET) and `docs-gates run .` **PASS** on all
ten gates with the strict audit.

## What did I forget? What could I have done better? What could I still improve?

Forgot: nothing was left half-executed, but I formatted per-touched-file
instead of tree-wide, so the first full gate run died at step 8 with **4
unformatted reports** I had edited earlier in the session.

Could have done better: the annotation pass mixed three writing tools
(`annotate.go repair`, hand-written python strikes, `dprint fmt`), and
each pair produced one artifact I had to repair — a verdict inserted
mid-sentence, a struck item that a later pass indented into the previous
item's block, and a `C/path` false positive caused by exactly that
merging.

Could still improve: the strict audit is now real, so every future report
must harvest or annotate its own §f in the session that writes it; and
three annotate-tooling gaps (whole-item strikes, wrapped-item routing,
blank-line separation) are worth filing upstream instead of working
around by hand a fourth time.

---

## a) FULLY DONE

### 1. The `audit-all` ratchet: 48 unharvested items → 0

Every historical open item in the ten live reports now carries a verdict.
Nothing was pinned away and nothing was deleted; each item is either
struck with evidence (a path, a commit, or a check that actually ran) or
struck with a route (the webphone lane, a ROADMAP question, or an
existing `TODO_LIST` row).

| Report             | Items | Verdicts                                                                                                                                                      |
| ------------------ | ----- | ------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `2026-11-11_12-57` | 2     | `forkEvery` cost measured (170 s vs 181 s); `scripts/pin-devshells.sh` exists                                                                                 |
| `2026-11-11_14-21` | 4     | §f lists harvested; `abi-check --self-test` built HERE; x86_64 is the AVD's own ABI and the train installed on it; release digest line built HERE             |
| `2026-11-11_16-59` | 3     | deploy landed (Verified badges); `/tmp` leftovers gone; journalctl routed to the SystemNix lane                                                               |
| `2026-11-24_23-33` | 4     | `allWarningsAsErrors` set; Dependabot answer in AGENTS; lint suppressions unnecessary; CVE pass → routed + new row                                            |
| `2026-11-25_00-42` | 8     | `tools:targetApi`, warnings-as-errors, FEATURES lint row, prune refuted (only HEAD+main), pin-to-green superseded, arch tests → ROADMAP, speaker → device row |
| `2026-11-25_05-56` | 4     | CVE duplicate harvested, prune+script superseded, API 31-33 → device-train row, SARIF → routed                                                                |
| `2026-11-27_16-59` | 3     | process rules in AGENTS, `.gate-last-green` exists, TODO↔plan → ROADMAP                                                                                       |
| `2026-11-28_01-27` | 8     | buildflow comment reworded HERE, proguard review proven by shipping R8, d7/squash/key-rotation routed, 0.2.3 published, screenshot-tap helper refused         |
| `2026-11-28_05-07` | 6     | server scope superseded, `mintSession` routed (still one call — verified), lint green, old comment sites gone, Custom Tab → new rows                          |
| `2026-11-28_14-33` | 6     | FEATURES + CHANGELOG rows verified present, evidence path verified, webphone items routed, release-gate question → ROADMAP                                    |
| `2026-11-29_07-06` | 2     | archive sweep and contract-note re-read routed to the device-proof row                                                                                        |

Result: `docs-freshness --audit-all` → **FRESH, 0 unharvested**, 15 live
reports replayed.

### 2. The pin is gone, not lowered

`.docs-gates.json` is now `{"audit_corpus": "unarchived"}` — no
`audit_max`. The strict fleet default applies, so the next unharvested
item is a NEW item and it must be harvested rather than pinned. The
AGENTS gotcha was rewritten to say that (it previously claimed strict
while the file said 48 — a split brain this pass closed).

### 3. `scripts/abi-check.py --self-test` (new capability)

The ABI gate is the one check that protects someone else's device class,
and until today nothing proved the checker itself worked. It now has six
embedded fixtures driven through a pure `missing_abis(entries)` seam:

1. all four ABIs carry the bridge → green;
2. `arm64-v8a` dropped → names exactly that ABI;
3. **the androidx trap** — every ABI holds some OTHER `.so`, so an "any
   `.so`" assertion would pass while WebRTC crashes on that device class;
4. no `lib/` entries at all;
5. `x86` dropped, the rest present;
6. a real zip read from disk.

Meta-proven: replacing the verdict with `return []` fails four cases
(exit 1), so the pin is not vacuous. Wired into
`scripts/verify-gate.sh` step 9, which is why the gate log now prints
`ABI gate self-test: all 6 cases green`.

### 4. The release body carries each asset's sha256 (new capability)

`scripts/forgejo-release.py` appends a `### sha256` block
(`<hex>  <filename>`, `sha256sum` shape) to the notes and **PATCHes the
body when the notes change**, so a re-publish can never leave a digest
that describes the previous asset. The 45 MB download travels over an
unverified TLS session (the forge's internal CA), which makes the release
body the only place a human can check the artifact.

`scripts/test-forgejo-release.py` grew a mock `PATCH` handler and two
expectations: identical notes must NOT PATCH, changed notes MUST. 13
expectations, 11 API calls, all green.

### 5. `.buildflow.yml`'s stale comment

It said "the four scripts are checked by ruff, mypy and bandit". There are
seven python scripts and two self-check harnesses that run in the gate.
Reworded.

### 6. `TODO_LIST.md`: six new rows, one stale row removed

New, because the work is real and had no home: the dependency CVE pass
(with the invisible `libwebrtc` named), Custom Tab theming (+ warm-up),
the prerelease-lane dry run, the key-rotation runbook, the optional SARIF
upload, and `scripts/release-verify.sh` (the outside-in release battery
two reports point at, which had no row). Removed: the "drain the
`audit-all` ratchet" row (done). `scripts/evidence-lint.py`: **73 rows,
0 broken cites**.

### 7. `ROADMAP.md`: two ideas, one open question

Ideas (they are ideas, not tasks): architecture tests (ArchUnit vs
Konsist) and a TODO↔plan coverage cross-check. Open question: **"Release
gate: device proof first?"** — 0.2.1-0.2.3 all shipped on a green local
gate with no device proof, and that is the owner's call, not an agent's.

### 8. `FEATURES.md` + `CHANGELOG.md`

Two FEATURES rows (`Universal-APK ABI gate + self-test`, `Release body
carries each asset's sha256`) with honest caveats ("Nothing in the ABI
check needs a device"; "releases before 0.2.4 carry no digest block"),
and two `### Added` entries under `[Unreleased]`.

### 9. The 13:06 report itself

Ten of its §f items were struck with evidence (ratchet drain, the 00-42
batch, dprint pass, TODO column shapes, the now-meaningless `audit_max`
reminder, the handoff-report re-read, evidence-lint over archival cites,
test-count agreement, contrast re-run, archived-annotation spot check).
A `## Follow-up pass` section records what this session changed. The
survivors were renumbered 1-15 so the list no longer carries duplicate
numbers (it had two "13." and two "19." before).

### 10. Archived-annotation spot check (the prior session's step 5)

- `d820810` — "fix: make wake-lane failures visible and flap-safe": adds
  `WakeLane.kt`, the `CallLayer` wire, the pill hook. Claim matches.
- `a02377e` — cited as the tree position / daemon commit. Matches.
- `7833160f` and `91ba5c7d` — not this repo's commits, so checked in
  `~/projects/webphone`: "auth: pin the sign-in handoff's wire names into
  a fixture the Android shell decodes" and "docs: describe the native-shell
  sign-in handoff and its pinned wire fixture". Both claims match.

### 11. The buildflow verdict

`buildflow --fix --build-mode=full --budget 15m` → exit 0, **39/47, "passed
with warnings", 8 findings (5 info)**, 19.1 s. The detect-only tools
report `android-lint` 1 (the `OldTargetApi` version-lag info), `bandit` 4
(a fake token and the harness's own `subprocess` use, all info) and —
after the fix below — `mypy` 0. The perf advisory flags several steps
slower than baseline (docs-gates +130%, lychee +69%), which is the
strict-audit replay plus a cold cache, not a code change.

### 12. The gate

- `nix develop -c bash scripts/verify-gate.sh` → **GATE GREEN**
  (`last gate: GREEN at 8d5f514 on 2026-12-01 16:18 CET (5 uncommitted
  path(s) on top of it)`). Steps 1-8 passed; step 9 ran the mock-forge
  test, the new ABI self-test, and evidence-lint.
- `docs-gates run .` → **PASS**, 10/10 gates, with the strict audit.
- `nix run nixpkgs#dprint -- check` → clean (exit 0).
- `python3 scripts/test-forgejo-release.py` → 13/13 green.
- `python3 scripts/abi-check.py --self-test` → 6/6 green; on the real
  debug APK → green for all four ABIs.
- `python3 scripts/evidence-lint.py` → 72 rows, 0 broken.

### 13. Cadence: one report fully annotated and archived

Writing this report pushed `docs/status/` to 16 live files, and the
cadence gate (threshold 15) went red — correctly. The archive ritual
needs a report with **zero un-struck §f items**, and every old report
still had tens. The smallest, and the one whose work is genuinely done or
elsewhere, was `2026-11-11_16-59` (the forge-badge session): its ten
remaining items were struck with nine routes (SystemNix lane, owner, the
crush-config repo, the push row) and one done (`/tmp` cleanup, verified).
`check-rows --strict` complete → `docs-gates archive . --apply` moved it
to `docs/status/archived/` with its banner. Cadence: 15 live reports,
oldest 20 days, **ARCHIVE-HEALTHY**.

This is also the first evidence that the strict audit and the archive
ritual compose: annotating an old report now means striking every item,
not just the ones freshness happens to flag.

## b) PARTIALLY DONE

1. **CI does not run the ABI self-test.** `verify-gate.sh` does; `ci.yml`
   still only runs `abi-check.py <apk>`. The fix is one line, but CI
   cannot execute at all today (Actions billing), so the change would be
   unprovable until the owner fixes billing.
2. **Annotation numbering is inconsistent.** Struck items keep their
   original number while survivors are sometimes renumbered, so a report
   can show two item 37s (the 11-29 report does). I renumbered the 12-01
   report by hand but did not sweep the other nine.
3. **`scripts/evidence-lint.py` still has no test.** It is gate step 9 and
   the thing that keeps TODO cites honest.
4. **`buildflow --fix --build-mode=full` is re-run at the very end of this
   session** (after this report), not before writing it — the report's own
   §f had to be harvested first to keep the strict audit green.
5. **The `docs-gates` provider bump**: the repo is 5 commits ahead of
   `origin/main` with `v0.6.0` tagged, so the deployed binary still prints
   the wrong `--audit-all` advisory. The TODO row stands.
6. **`AGENTS.md` slimming (M082)** — untouched apart from the one gotcha
   rewrite; it is now larger than when the row was written.

## c) NOT STARTED (deliberately)

1. **Push to `origin` and `github`**, plus `scripts/mirror-lag.sh`. Owner
   policy: nothing pushes a remote automatically, and no instruction to
   push was given.
2. **`emulator-train` on Gradle 9.9.3.** Still my judgement call that a
   patch bump does not need the train; the AGENTS rule names toolchain
   _jumps_. Recorded as a judgement, not silently skipped.
3. **CI evidence.** Billing-blocked; `scripts/ci-rehearsal.sh` covers the
   local rehearsal instead.
4. **Any device train or live-stack proof** — unchanged, owner-gated.
5. **Release 0.2.4** carrying the new digest block.
6. **`git remote prune`** needed no work: the github remote carries only
   `HEAD` and `main`, and `prune` reports nothing (that refuted the
   report's "5 stale `dependabot/*` refs" premise).

## d) TOTALLY FUCKED UP

1. **Exit 20 on the first full gate run**: four reports I had edited were
   never dprint-formatted, because I ran `dprint fmt` per file as I went
   instead of over the tree at the end. The gate caught it in step 8; one
   `dprint fmt` of the four fixed it. Cheap, but it cost a whole gate run.
2. **`repair` spec with kind and value glued** (`w:AGENTS forbids…` in one
   field) aborted the pass with "bad kind". Known trap, hit anyway.
3. **The `r` verdict landed mid-sentence** in the 16-59 report ("verify the
   **→ routed…** three phases ran green") because `repair` appends to the
   item's FIRST line, not to its end. Hand-fixed into three clean lines.
4. **Two hand-written strikes poisoned a later block**: in the 11-29
   report, a struck `~~37.~~` line immediately after item 36 became item
   36's continuation, so item 36's `docs/error-contract.md` was read as
   part of the verdict and `docs-annotate` failed with
   `C/path: verdict cites missing docs/error-contract.md`. Fixed by
   separating struck items with a blank line — after which the gate passed.
   The lesson is structural, not cosmetic: **a struck list item must be its
   own block.**
5. **Adding a TODO row moved the audit count**: the new CVE row shifted
   token document-frequencies and resurfaced two items in `2026-11-29` that
   had passed before. Not a bug (the matcher is fail-closed by design), but
   a trap worth naming: living-doc edits perturb `--audit-all`.
6. **The 16-59 report's first repair left a dangling continuation**
   ("…(release" struck, "smoke)." not). Fixed by extending the strike over
   both lines.

7. **My own mock handler introduced two `mypy-check` errors.** The new
   `PATCH` branch reused the local name `release` in a scope where the
   `GET` and `POST` branches had already typed it `dict`, so mypy reported
   an assignment clash and a `next(..., None)` arg-type error in
   `scripts/test-forgejo-release.py`. Caught by the buildflow pass and
   fixed by naming the locals `found` / `target`; mypy is back to zero
   findings. Worth remembering that the python harnesses ARE type-checked
   even though the repo's suite is the JVM one.

## e) WHAT WE SHOULD IMPROVE

1. **`docs-gates` / `annotate.go` needs four fixes**, each of which I
   worked around by hand today:
   - a strike must cover the item's continuation lines (today only the
     first line is struck);
   - `r` on a wrapped item must append at the END of the item, never the
     first line;
   - a struck item must be separated from the preceding item by a blank
     line, or the annotate gate reads the previous item's paths as the
     verdict (the `C/path` false positive);
   - renumbering is inconsistent between runs (sometimes survivors shift,
     sometimes they keep duplicates).
2. **Format the tree, not the file**: run `dprint fmt` over the whole tree
   once before the gate. Per-file discipline is invisible to CI.
3. **Harvest §f at write time.** The strict audit makes this a hard rule
   now: a status report that lands without its items harvested reds the
   gate on the next run.
4. **Add the ABI self-test to `ci.yml`** so the CI copy and the local copy
   check the same things (inert until billing is fixed, but then correct).
5. **Give `scripts/evidence-lint.py` a test.** It is a gate step with no
   pin on its own behaviour.
6. **Stop hand-writing strikes.** Every hand-written strike today caused
   one of the six defects in §d; the tool is nearly right and should be
   made fully right rather than bypassed.
7. **Name counts in comments with a date, or don't name them.** The
   `.buildflow.yml` comment drifted from four scripts to seven in three
   weeks; the fix was cheap, the delay wasn't.
8. **A struck item's number is history; say so in the canon.** The
   duplicated-number wart exists because the rule is implicit.

## f) Next (ranked, up to 50)

Items already tracked in the living docs carry their pointer; the rest are
new here.

1. Push `main` to both remotes, then `scripts/mirror-lag.sh` — **→ TODO_LIST "Push `main` to both remotes"**
2. File `docs/drafts/2026-12-01_docs-health-annotate-multiline-item-gaps.md` upstream (draft written 2026-12-01; the four asks are whole-item strike, marker at item end, struck-item separation, a `renumber` mode) — filing touches the SKILLS and docs-gates repos, so it waits for an owner go.
3. Sweep the nine other live reports for duplicated §f numbering after strikes (cosmetic, one pass, `docs-gates rows` after).
4. Re-run `emulator-train` once on Gradle 9.9.3 to honour the toolchain rule even for a patch bump — **→ TODO_LIST "Device train for the 2026-11-25 batch"**
5. Commit + push + tag the `docs-gates` `rerunHint` fix and bump the BuildFlow provider dependency — **→ TODO_LIST "docs-gates: commit + push + tag the `rerunHint` advisory fix"**
6. Release 0.2.4 so the first release body with a digest block exists (0.2.3 shipped without one).
7. Re-read the two rules this session exercised — C/path and P/verdict-inside — and add the "struck item is its own block" rule to the docs-health canon.
8. Dependency CVE pass: a Gradle lockfile plus OSV-Scanner — **→ TODO_LIST "Dependency CVE pass"**
9. Custom Tab theming for the browser sign-in lane — **→ TODO_LIST "Custom Tab theming for the browser sign-in lane"**
10. Prerelease lane dry run (`-rc` as a prerelease, prove Obtainium ignores it) — **→ TODO_LIST "Prerelease lane dry run"**
11. Key-rotation runbook linked from `--init-key` — **→ TODO_LIST "Key-rotation runbook"**
12. Optional SARIF upload as a code-scanning alert — **→ TODO_LIST "Optional: upload the Android Lint SARIF report"**
13. Architecture tests (ArchUnit vs Konsist) — **→ ROADMAP "Architecture tests"**
14. TODO↔plan coverage cross-check — **→ ROADMAP "TODO↔plan coverage cross-check"**
15. Answer the release-gate question (device proof first?) — **→ ROADMAP "Release gate: device proof first?"**
16. Restore the two `audit_max` behaviours that no longer apply: delete the dead reminder idea, and record that the config now inherits strict.
17. Verify the strict audit's friction once: write a throwaway report with one unharvested item and confirm the gate reds, then delete it (a negative run for the new regime).
18. Spot-check the remaining archived reports' hash verdicts (three were checked; thirty-four remain).
19. Re-run `scripts/contrast-check.py` after any token change (gate step 7 already covers it).

20. Measure `AGENTS.md` size and decide whether the slimming row should be split — **→ TODO_LIST "M082: AGENTS slim-down below 30 KB"**
21. Re-run `scripts/test-count-check.py` after any test-source edit (gate step 2 already does).
22. Check the release lane's `--post-publish` arm once against the mock forge (report 01-27 §f8).
23. Confirm the nine-step gate's timings did not regress after the step-9 additions.
24. Decide whether `abi-check.py --self-test` should also gate `release.sh` (today only the build gate runs it).
25. Re-read `.gate-last-green` before any green claim — it names HEAD and the dirty count, and this report's own stamp line is the only change after the last Gradle run.
26. Keep `docs/status/README.md`'s index in sync with this report (the cadence gate owns the count).

## g) Questions I cannot answer myself

1. **Push now?** Both remotes are behind local (the daemon commits, nothing
   pushes). I did not push because nothing does that without instruction.
   Say the word and I push `origin` then `github` and prove zero lag with
   `scripts/mirror-lag.sh`.
2. **Strict audit or a tolerance for the session-end report?** I removed
   `audit_max` because the live corpus reached zero, which means the next
   report written without harvesting its §f will red the doc gate. Keep it
   strict (harvest in-session, always), or allow a tolerance equal to the
   newest report's own item count?
3. **Spend the 15 minutes on `emulator-train` for Gradle 9.9.3?** It is a
   patch bump and I judged the train unnecessary; the AGENTS rule names
   toolchain _jumps_. If you want the rule to mean "every wrapper bump",
   I will run it and update the rule to say so.

## Follow-up pass (third session, 2026-12-01 18:00–19:10 CET)

This pass took the three unblocked items of the prior §f list — the CI
self-test wiring, the evidence-lint pin, and a buildflow verdict on the
final tree — which are therefore closed and no longer listed there. Nothing
here is a new claim about a device or the live stack.

### Landed

| What                                                                                                 | Proof                                                                                                                                                                                                                                                                              |
| ---------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `scripts/test-evidence-lint.py`: 7 fixture cases over throwaway trees, driving the REAL lint by path | `python3 scripts/test-evidence-lint.py` → all green; **meta-proven**: disabling the time check, the archived `rglob`, the path-prefix check or the plan-id check each reds exactly its own case, and removing the timestamp boundaries plus the strip reds the full-timestamp case |
| Gate step 9 runs the harness beside the lint it pins                                                 | `scripts/verify-gate.sh` — a green citation verdict now means the lint checked something                                                                                                                                                                                           |
| CI carries both the ABI self-test and the evidence lint + fixtures (inert until billing)             | `.github/workflows/ci.yml` steps "ABI gate self-test" and "Evidence-link lint + fixtures"                                                                                                                                                                                          |
| Claim drift fixed where the counts moved                                                             | `.buildflow.yml` (seven → eight python scripts, harness list), `AGENTS.md` (evidence-lint gotcha names its pin), `FEATURES.md` (new row; the CI row now lists the evidence step), `CHANGELOG.md`                                                                                   |
| §11/§12 numbering slip in this report's §a fixed                                                     | `### 12. The gate` / `### 13. Cadence` — no duplicated section numbers                                                                                                                                                                                                             |
| The four annotate-tooling gaps are written up as a fileable draft                                    | `docs/drafts/2026-12-01_docs-health-annotate-multiline-item-gaps.md` — each ask cites the source line it works around                                                                                                                                                              |

### Findings worth keeping

1. **The evidence lint carries two redundant mechanisms.** `FULL_TIMESTAMP`
   strips a full stamp before the token scan, but `TIME_TOKEN`'s
   `(?<![\w-])` / `(?![\w-])` boundaries already refuse a token glued to a
   `_` or `-`; `VERSION_LIKE` guards a `\d+\.\d+` shape the token regex can
   never produce. Both are behaviour-neutral today, so the lint was left
   alone and the redundancy is recorded in `FEATURES.md`. Removing them is
   a one-line cleanup for whoever next touches the file.
2. **A pin with three independent guards cannot be proven by one
   mutation.** Breaking only the strip left the fixture green; the proof
   needed the strip and both boundaries removed together. That is the
   honest shape of the claim, and the test comment says so.

### Still blocked on the owner

Push (nothing pushes without instruction), the strict-audit tolerance
question, `emulator-train` on Gradle 9.9.3, and release 0.2.4 — §g stands
unchanged.
