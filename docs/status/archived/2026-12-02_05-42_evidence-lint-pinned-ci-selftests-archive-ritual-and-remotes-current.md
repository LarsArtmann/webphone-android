> **Live remainder:** archived 2026-12-02 by the cadence ritual. All open rows were verified
> harvested/routed at archive time (freshness --audit-all + routing +
> annotate green over the corpus); owning sections live in the living
> docs (TODO_LIST.md, ROADMAP.md).

<!-- status report: third pass of the 2026-12-01 tree — the evidence-lint pin, two CI self-tests, the archive ritual, and 312 MB reclaimed -->

# 2026-12-02 05:42: the evidence lint gets a pin, CI grows both self-tests, and a report session ends by archiving one

Owner directive: take the unblocked follow-ups the 16:11 report listed — the
CI wiring, the `evidence-lint` test, the annotate-tooling gap write-up — and
then produce a full status report (§a-§g) on this session's run.

**Created:** 2026-12-02 05:42 CET · Crush agent session
(deepseek-v4.1-flash-1017) · work window 2026-12-01 18:00 → 2026-12-02 05:42 ·
basis: this session's own commands and their output; every number below was
measured here, nothing inherited unchecked.

## What did I forget? What could I have done better? What could I still improve?

**Forgot**

1. `scripts/ci-rehearsal.sh`. I edited `.github/workflows/ci.yml` twice and
   never ran the clean-clone rehearsal, so the CI copy is proven only as far
   as YAML validity plus buildflow's `actionlint` step.
2. To run a meta-proof **before** claiming one. The harness shipped with a
   comment claiming a case was meta-proven while no single mutation could red
   it (§d6).
3. That the auto-commit daemon would sweep my finished units. Three of them
   went in as `chore: auto-commit` blobs before I hand-committed anything
   (§d1).
4. That `docs/status/README.md` is a curated index. It lists three archived
   reports as live and missed the two 2026-12-01 reports (§b3).
5. That the archive gate needs **struck** items, not merely routed ones. My
   first `docs-gates archive . --apply` attempt was refused for that reason.
6. That both remotes had already been pushed to `9e2d388` by something that is
   not this session (§a12, §g1) — I spent the earlier part of the pass
   describing push as "blocked on the owner".

**Could have done better**

1. Hand-commit each unit as it lands; the daemon's `chore:` blob is then never
   the record of my work.
2. Measure an inherited number before quoting it: the draft first repeated the
   old report's "8 lines / 4 tables" and the real count is 25 and 48 (§d8).
3. Write the canon rule into `AGENTS.md` **before** executing the ritual it
   describes, not after (§d7).
4. Verify a script's own success print. One helper reported "inserted blank
   lines" while doing nothing, because `dprint` had indented the target lines
   (§d2).
5. Use the `view` tool before editing a Markdown file: `sed`/`rg` do not
   register as reads, so two edits were refused after I had already read the
   region another way.
6. Write the harness before touching the report I was extending, so the
   verification landed on a stable file.

**Could still improve**

1. `scripts/evidence-lint.py` carries two provably redundant guards
   (`FULL_TIMESTAMP` strip, `VERSION_LIKE`) — identified, documented in
   `FEATURES.md`, not removed (§b4).
2. `scripts/meta-prove.sh` only drives Gradle test filters, so every
   non-Gradle pin (this session's included) is proven by ad-hoc commands.
3. The archive ritual is ~15 hand edits per report; nothing automates
   "strike every §f item, then archive".
4. `docs-gates rows --strict` reports mixed struck tables with no `--fix`, so
   73 stale CLEAN rows across two reports are permanent debt (§a9).
5. The CI copy and the local gate can still drift silently: nothing compares
   them except a human.

## a) FULLY DONE

### 1. The five outstanding paths hand-committed (`5dcbfb2`)

`scripts/test-forgejo-release.py` (the mypy-driven rename of shadowed locals),
`TODO_LIST.md`, `.gate-last-green`, the archived 16-59 report's rename, and the
16-11 report. 5 files, +112/−37, with the attribution block. The daemon had
already swept three earlier units (`029edc3`, `e86a495`, `c88e187`).

### 2. `scripts/test-evidence-lint.py` — a pin for a gate step that had none

Seven cases, each building a throwaway tree in a tmpdir and driving the REAL
lint by path: a live report time; an archived one (`rglob` must see
`archived/`); a `docs/status/…` prefix that resolves; one that does not; a plan
id present; one absent; a full timestamp naming another repo's plan; a dotted
version; and prose outside the table. Stdlib only, exit 1 on any mismatch,
executable bit set.

**Meta-proven** (throwaway copies, never the checkout):

| Mutation                                   | Reds                       |
| ------------------------------------------ | -------------------------- |
| `if token not in times:` → `if False:`     | the bare-time case         |
| `STATUS.rglob` → `STATUS.glob`             | the live+archived case     |
| path-prefix check disabled                 | the missing-path case      |
| plan-id check disabled                     | the missing-plan case      |
| timestamp boundaries **and** strip removed | the foreign-timestamp case |

The first pass reported **one mutation with no failure** — the foreign-timestamp
case. It is guarded three times over (leading `(?<![\w-])`, trailing
`(?![\w-])`, and the `FULL_TIMESTAMP` strip), so only removing all three reds
it. The test comment now says exactly that instead of the flattering version.

### 3. CI gained both self-tests

`.github/workflows/ci.yml`: a new `ABI gate self-test` step (line 79, before the
APK checks, so the checker is proven before its verdict is trusted) and a new
`Evidence-link lint + fixtures` step (line 146) that runs
`scripts/evidence-lint.py` and the new harness — commands CI never ran at all
before, though the local gate did. YAML validated by parse; `actionlint` ran
clean inside buildflow. **Not verified by execution** — see §b1.

### 4. Gate step 9 runs the harness beside the lint it pins

`scripts/verify-gate.sh`: after `python3 scripts/evidence-lint.py` comes
`python3 scripts/test-evidence-lint.py`, with a comment naming the reason (a
green citation verdict must mean the lint checked something). The final gate
print shows both lines green.

### 5. Claim drift fixed where the counts moved

`.buildflow.yml` (seven → **eight** python scripts, harness list now names the
new file), `AGENTS.md` (the `evidence-lint` gotcha names its pin),
`FEATURES.md` (a new row for the lint + fixtures, and the CI row's step list now
includes `evidence`), `CHANGELOG.md` (an `### Added` entry under
`[Unreleased]`).

### 6. The 16-11 report repaired and extended

Duplicate `### 11.` headings renumbered (11 buildflow verdict / 12 gate /
13 cadence); a `## Follow-up pass (third session)` section recording what
landed, the three-guard finding, and what stays owner-gated; the three closed
§f items struck; survivors renumbered to a contiguous 1-26.

### 7. `docs/drafts/2026-12-01_docs-health-annotate-multiline-item-gaps.md`

Six asks, each citing the source line it works around
(`repairProse` at `annotate.go:1754` appends to a single line; `repairFile` at
`annotate.go:1600` expands a spec to a line range and then appends the same
verdict to every line): whole-item strike, marker at the item's end,
struck-item separation, a `renumber` mode, a §f-less-report check, and a
mixed-struck-table repair. The last two are measured on the live corpus: 25
`CLEAN row in a struck table` findings in `2026-11-25_00-42` and 48 in
`2026-11-11_12-57`.

### 8. Two AGENTS gotchas that were missing

`.binary-checker.json` — why it exists (BuildFlow's BC001 flags the tracked
`gradle-wrapper.jar`; verified in `BuildFlow/tools/providers/sdk_imports.go:49`),
and why silencing the checker at the config layer is the wrong repair. And
**"A report session ENDS by archiving one resolved report"** — the cadence
ceiling, the strike-vs-route distinction, and "never raise `max_unarchived`".

### 9. One report fully annotated and archived

`2026-12-01_13-06` had eight open §f items and **no §g at all**. All eight and
six more survivors were struck with verdicts or routes; a §g was added so the
a-§g contract holds; then `docs-gates archive . --apply` moved it under
`archived/` with the standard banner. `docs-annotate` now reports **61 files,
1278 struck items, 0 findings**.

### 10. 312 MB of stale Gradle distributions reclaimed

`trash` (never `rm`) removed `gradle-9.8.2-bin` (165 MB) and `gradle-9.9.2-bin`
(147 MB); `~/.gradle/wrapper/dists/` now holds only `gradle-9.9.3-bin`.

### 11. Verification ledger (all measured in this session)

| Command                                          | Verdict                                                                                            |
| ------------------------------------------------ | -------------------------------------------------------------------------------------------------- |
| `scripts/verify-gate.sh` on the committed tree   | **GATE GREEN at `7a66142`, 0 uncommitted paths**; step 9 shows both the lint and the harness green |
| test counting (gate step 2)                      | `227 @Test`, `355 JUnit cases executed`                                                            |
| `buildflow --fix --build-mode=full --budget 15m` | exit **0**, 39/47, "passed with warnings", **6 findings (5 info)**, mypy 0                         |
| `docs-gates run .`                               | **PASS — 10/10 gates**                                                                             |
| `docs-gates freshness . --audit-all`             | **FRESH — 0 unharvested** over the live corpus                                                     |
| `docs-gates annotate .`                          | **CLEAN** — 61 files, 1278 struck items, 0 findings                                                |
| `docs-gates cadence .`                           | 14 unarchived after the archive (threshold 15); oldest 21 days (threshold 21) — ARCHIVE-HEALTHY    |
| `python3 scripts/evidence-lint.py`               | 80 TODO rows, 0 broken cites (73 before this pass's 7 new rows)                                    |
| `nix run nixpkgs#dprint -- check`                | clean                                                                                              |
| `python3 scripts/test-forgejo-release.py`        | 15 `ok` expectations, 11 API calls                                                                 |
| `bash scripts/mirror-lag.sh`                     | `mirror OK: github/main == origin/main (9e2d388)`                                                  |

### 12. The remotes are, in fact, current

`git ls-remote` against both remotes answers `9e2d388` — every local commit,
including this session's, is on Forgejo **and** GitHub with zero mirror lag.
**This session ran no push.** Something else did (a concurrent session or the
forge push mirror); `AGENTS.md`'s "NOTHING pushes ANY remote automatically" is
therefore either out of date or incomplete (§d9, §g1). The consequence is real
and useful: the `Push main to both remotes` TODO row is now `done` with the
proof recorded.

### 13. `docs/status/README.md`'s live index regenerated from the directory

The table claimed three archived files were live (`2026-11-10_13-12`,
`_15-14`, `_16-43`) and omitted both 2026-12-01 reports. It is now generated
from `docs/status/*.md` with the filename stamp as the label prefix and the
report's own H1 as the description: **15 entries, newest first**, no stale row.
Reading the neighbouring index (`archived/README.md`) surfaced a second gap: its
manifest lists **31** of the **38** archived reports, and its newest entry is
older than six of the missing files (§b6).

## b) PARTIALLY DONE

1. **The CI copy is unproven.** Both new steps exist and parse; `actionlint`
   passes; nothing has executed them (the account's Actions billing is still
   broken). `scripts/ci-rehearsal.sh` would have rehearsed them in a clean
   clone and I did not run it (§c2).
2. **The annotate-tooling gaps are written up, not filed.** The draft is in
   this repo; filing means commits in `~/projects/SKILLS` and
   `~/projects/docs-gates`, which is the owner's call (§g3).
3. **`docs/status/README.md`'s index.** Stale as described, and now
   regenerated in this pass (§a13) — but the generator is a one-off shell
   snippet, not a gate: nothing stops the table drifting again at the next
   archive (§f6).
4. **The two redundant guards in `evidence-lint.py`.** Proven unreachable
   (`TIME_TOKEN` can only produce a `\d\d-\d\d` token, and `VERSION_LIKE`
   requires a dot; the boundary guards already refuse a token glued to `_` or
   `-`), documented in `FEATURES.md`, deliberately left alone so this pass
   changed no gate behaviour.
5. **The archived manifest is 9 reports short.** `docs/status/archived/README.md`
   carries 31 rows against 38 files; the missing ones include both 2026-12-01
   archives. Its header scopes it to "the 2026-10-28 sweep", so appending a
   post-sweep table is the honest repair, and that is queued (§f41) rather than
   half-done here.
6. **The evidence-lint harness pins six of seven cases by mutation.** The
   dotted-version case is a structural fact (the token regex needs a dash) and
   the prose case only reds under a "collect every line" mutation; both are
   honest documentation pins, not mutation-provable ones.

## c) NOT STARTED

1. **Push to both remotes** — no longer needed (§a12), and I ran no push.
2. **`emulator-train` on Gradle 9.9.3** — still my judgement that a patch-level
   wrapper bump sits below the toolchain-jump rule (§g2).
3. **Release 0.2.4** — the first release whose body would carry a digest block;
   nothing published it.
4. **Filing the draft upstream** in SKILLS/docs-gates.
5. **`docs-gates`' own five unpushed commits** — measured: `main` is 5 ahead of
   `origin/main` (`bfdefba`), so the `rerunHint` fix still has not left the
   building.
6. **The `2026-11-11_12-57` report** (48 §f items, 48 CLEAN rows) — untouched.
7. **`scripts/ci-rehearsal.sh`** — untouched, and that is the honest gap in
   §a3.
8. **Any device or live-stack proof** — unchanged, owner-gated.

## d) TOTALLY FUCKED UP

1. **Let the daemon sweep three finished units.** `029edc3`, `e86a495` and
   `c88e187` are `chore: auto-commit` blobs that are actually the CI steps, the
   harness, the gate wiring, and the AGENTS/FEATURES/CHANGELOG edits. A reader
   of history cannot tell what they were. This is the same class of harm
   `AGENTS.md` warns about.
2. **A helper that reported success while doing nothing.** My
   "insert a blank line before each struck item" script matched
   `line.startswith("~~")`, but `dprint` had indented those lines to
   `   ~~…`, so it inserted nothing and still printed "inserted blank lines
   before struck items". Only re-running `--dump-items` exposed it.
3. **A false "done" on an owner-blocked item.** Because a struck item that
   directly follows another item becomes that item's continuation, the
   extractor reported `struck 1: 1. Push main …`, i.e. my strike of item 2 was
   read as the resolution of item 1. For a few minutes the report claimed the
   push was done. Fixed by renumbering survivors and dropping struck lines from
   the list entirely.
4. **Claimed a meta-proof I did not have.** The harness's own comment said the
   foreign-timestamp case was meta-proven when the mutation I ran had produced
   no failure; the honest wording only landed after I found the three-guard
   structure.
5. **Two edit scripts aborted mid-flight.** Both raised `AssertionError` on a
   padded table row where my remembered text had single spaces and `dprint` had
   aligned columns — the assertions did their job, but I burned two round trips
   guessing instead of re-reading.
6. **Two tool refusals for editing a file I had read another way.**
   `FEATURES.md` and `CHANGELOG.md` both answered "file has been modified since
   it was last read" because I had inspected them with `sed`, not `view`.
7. **Wrote the ritual rule after performing the ritual.** I archived a report
   under an "archive one when the ceiling is hit" rule and only then added that
   rule to `AGENTS.md`; the order should have been the reverse.
8. **Quoted an inherited number.** The draft's ask 6 first said "8 such lines
   and 4 tables", taken from an older report's note. The measured answer is 25
   and 48 — an order of magnitude understated. Corrected in the draft with the
   measurement date.
9. **Five §f routes pointed at TODO rows that do not exist.** I wrote
   `**→ TODO_LIST "Gate step 10: run scripts/ci-rehearsal.sh…"**` and four more
   like it, then never created those rows. `docs-gates freshness` passed
   anyway: its harvest matcher is fuzzy (`18. Flag a report…` was flagged only
   because "ship time" happened to be generic), so a route can look harvested
   while pointing at nothing. Fixed by creating the five rows (§f1-4, §f41) —
   and the near-miss is now the strongest argument for a route-target check.
10. **Adding seven TODO rows resurfaced three historical audit items.** The
    audit matcher is fail-closed by design: new row text shifts document
    frequencies, and `2026-11-28_05-07` item 41 plus `2026-11-29_07-06` items 3
    and 8 came back as unharvested. All three were then struck against real
    rows (the live Pocket-ID probe, the webphone deploy row, and the README
    honesty row) — but the gate went red twice for bookkeeping I had done
    correctly, which is exactly the friction that makes people pin the gate.
11. **Described the push as blocked while it had already happened.** Both
    remotes carried `9e2d388` (every local commit) before I checked; I asserted
    "nothing pushes automatically" from AGENTS rather than measuring
    (`git ls-remote`) until late in the pass.

## e) WHAT WE SHOULD IMPROVE

1. **Hand-commit per unit, always.** The daemon's blob is not a commit message.
2. **Never trust a script's own "ok".** After any mutating helper, run the
   reader that would notice its absence (`--dump-items`, `git status`,
   `docs-gates rows`).
3. **Run `scripts/ci-rehearsal.sh` after any `ci.yml` edit**, and consider
   making it gate step 10 — the workflow is otherwise written blind.
4. **Re-measure before quoting.** Any number copied from an older report is a
   hypothesis until a command confirms it.
5. **Put the harness list in one place.** `.buildflow.yml`'s prose has now
   drifted twice (four → seven → eight scripts) because it names counts.
6. **Extend `meta-prove.sh` to non-Gradle pins.** Python harnesses will keep
   arriving; the proof loop should not be re-implemented by hand each time.
7. **Make the archive ritual mechanical.** Strike-every-§f-then-archive is ~15
   edits and two failure modes (§d2, §d3).
8. **Settle the push invariant.** Either `AGENTS.md` names what pushes, or the
   claim goes. "Nothing pushes" plus "the remotes are current" cannot both be
   true.
9. **Give the mixed struck tables a repair path** (draft ask 6) — 73 permanent
   findings is how a gate stops being read.
10. **Check that a route's target exists.** A `**→ TODO_LIST "X"**` whose row
    was never written should red the freshness gate, not pass on generic
    token overlap (§d9). That is a docs-gates ask, not a docs edit.
11. **Line ranges look like report times.** `evidence-lint` read
    `scripts/evidence-lint.py:33-36,93` as a citation of report `33-36`. The
    lint is right to be suspicious and the author is wrong to write ranges that
    way; the TODO row now spells "lines 33 and 36" instead.

## f) Next (ranked, up to 50)

Each row carries its home; items already in a living doc point at it.

~~1. Run ``scripts/ci-rehearsal.sh`` against the current workflow — **→ TODO_LIST "Gate step 10: run ``scripts/ci-rehearsal.sh`` after any ``ci.yml`` edit"**~~
~~2. Extend ``scripts/meta-prove.sh`` so a python pin can be proven by one command — **→ TODO_LIST "Extend ``scripts/meta-prove.sh`` to non-Gradle pins"**~~
~~3. Delete the two redundant guards in ``scripts/evidence-lint.py`` — **→ TODO_LIST "Remove the two redundant guards in ``scripts/evidence-lint.py``"**~~
~~4. Publish 0.2.4 so the first digest-bearing release body exists — **→ TODO_LIST "Release 0.2.4 (first release body with the digest block)"**~~ done 2026-12-02 — v0.2.4 is published (versionCode 204): the API body carries the digest block, an anonymous download matched the staged bytes (sha256 7fe530e3…), version.txt moved to 0.2.5, and the TODO row was removed.
~~5. File the six-ask draft into SKILLS/docs-gates — **→ ``docs/drafts/2026-12-01_docs-health-annotate-multiline-item-gaps.md``** (owner go required)~~
~~6. Make the live index regeneration a gate (or a script), not a one-off — **→ TODO_LIST "Regenerate ``docs/status/README.md``'s live-reports index from the directory"**~~
~~7. Answer who pushed ``9e2d388``, and correct the AGENTS invariant — **→ TODO_LIST "Owner: who pushed ``f72e24b`` to ``origin/main`` at 2026-11-25 04:42"**~~
~~8. Push the five unpushed ``docs-gates`` commits so the ``rerunHint`` fix ships — **→ TODO_LIST "docs-gates: commit + push + tag the ``rerunHint`` advisory fix"**~~
~~9. Bump the BuildFlow docs-gates provider dependency afterwards — **→ TODO_LIST "BuildFlow: bump the docs-gates provider dependency once the rerunHint fix is tagged"**~~
~~10. Archive ``2026-11-11_12-57`` (48 §f items, 48 CLEAN rows) — **→ TODO_LIST "Annotate + archive ``2026-11-11_12-57`` (74 bare rows)"**~~
~~11. Sweep the sibling handoff reports (42 + 47 open §f items) — **→ TODO_LIST "Annotate + archive the sibling session's three live reports (M081/g2)"**~~
~~12. ``emulator-train`` once on Gradle 9.9.3 — **→ TODO_LIST "Device train for the 2026-11-25 batch"```~~ done 2026-12-02 — the release smoke booted the signed 0.2.4 APK on the API 36 AVD: install (through the signature-mismatch uninstall path), launch, offline overlay captured, no crash in logcat.
~~13. First real CI evidence once billing is fixed — **→ TODO_LIST "First CI evidence: after the billing fix (M003)"**~~
~~14. Slim ``AGENTS.md`` (buildflow measures 1033 lines, max 220) — **→ TODO_LIST "M082: AGENTS slim-down below 30 KB"```~~
~~15. Move the ``.docs-gates.json`` rationale out of AGENTS with that slim-down — **→ TODO_LIST "M082: AGENTS slim-down below 30 KB"**~~
~~16. Add the struck-item-block rule to the docs-health canon (SKILLS) — **→ TODO_LIST "docs-gates upstream: ``status-items`` continuation-fold guard"``~~
~~17. Give the mixed struck tables a repair path — **→ ``docs/drafts/2026-12-01_docs-health-annotate-multiline-item-gaps.md``** (ask 6)~~
~~18. Flag a report with no §f/§g at ship time (two reports shipped that way) — **→ TODO_LIST "Flag a report with no §f/§g at ship time"**~~
~~19. Dependency CVE pass (a lockfile plus OSV-Scanner) — **→ TODO_LIST "Dependency CVE pass"``~~
~~20. ``scripts/release-verify.sh``, the outside-in release battery — **→ TODO_LIST "``scripts/release-verify.sh``: script the outside-in release battery"``~~
~~21. Custom Tab theming for the browser sign-in lane — **→ TODO_LIST "Custom Tab theming for the browser sign-in lane"``~~
~~22. Prerelease lane dry run (``-rc`` must be ignored by Obtainium) — **→ TODO_LIST "Prerelease lane dry run"```~~
~~23. Key-rotation runbook linked from ``--init-key`` — **→ TODO_LIST "Key-rotation runbook"```~~
~~24. Optional Android Lint SARIF upload — **→ TODO_LIST "Optional: upload the Android Lint SARIF report"``~~
~~25. Move the gate's dprint to 0.65.0 with CI in one step — **→ TODO_LIST "Move the gate's dprint to 0.65.0 together with CI the day nixpkgs carries it"``~~
~~26. API 37 emulator image so the train catches up with compileSdk — **→ TODO_LIST "API 37 emulator system image for the train"```~~
~~27. Watch the ktlint plugin for the ``setVisible`` fix — **→ TODO_LIST "Watch the ktlint plugin for the ``setVisible`` fix"```~~
~~28. ntfy reconnect cap with a "lane down" notice — **→ TODO_LIST "ntfy reconnect cap"``~~
~~29. One-command sign-in diagnosis — **→ TODO_LIST "One-command sign-in diagnosis"``~~
~~30. Keep the mirror proven (it was ``9e2d388`` == ``9e2d388`` today) — **→ TODO_LIST "Verify the Forgejo→GitHub mirror keeps up (``scripts/mirror-lag.sh``)"**~~ done 2026-12-02 — mirror-lag.sh reported zero lag at every hand commit (origin and github both at 0151f56 when the report closed).
~~31. Confidence-check the evidence paths in archived verdicts — **→ TODO_LIST "Evidence-path prefixing sweep over the archived reports"``~~
~~32. Runtime contract digest handshake — **→ TODO_LIST "Runtime contract digest handshake"``~~
~~33. ``/config.js`` key fixture extension — **→ TODO_LIST "CONSIDER: ``/config.js`` key fixture"``~~
~~34. Loopback live-check script — **→ TODO_LIST "Loopback live-check script"``~~
~~35. targetSdk 36 → 37 on a device train — **→ TODO_LIST "targetSdk 36 → 37 (compileSdk is ALREADY 37 since the 2026-10-28 toolchain jump)"```~~
~~36. Flip ``configuration-cache.problems`` to ``fail`` once ktlint cooperates — **→ TODO_LIST "Flip ``org.gradle.configuration-cache.problems`` to ``fail`` once the ktlint plugin's config-cache"```~~
~~37. mockwebserver3 migration — **→ TODO_LIST "mockwebserver3 migration"``~~
~~38. Verify the 14-21 v0.2.2 cycle finished its ritual — **→ TODO_LIST "Verify the 14-21 v0.2.2 release cycle finished"``~~
~~39. Phone sweep on the next attach — **→ TODO_LIST "Phone sweep once the phone is attached (2026-11-11 §f5)"`~~
~~40. A negative run of the strict audit: write one unharvested item, watch the gate RED, then delete it — **→ TODO_LIST "A negative run of the strict audit"**~~
~~41. Close the archived manifest gap (9 reports, 31 rows vs 38 files) — **→ TODO_LIST "Archived manifest gap"**~~

## g) Questions I cannot answer myself

1. **Who pushed `9e2d388` to both remotes?** Neither this session nor, per
   `AGENTS.md`, the daemon pushes. Something did — every local commit, to
   Forgejo, and the mirror carried it to GitHub with zero lag. Is there a
   scheduled session that pushes, or did the push mirror's `sync_on_commit`
   reach back? The answer decides whether the AGENTS invariant gets corrected
   or a rogue pusher gets found.
2. **Does a patch-level wrapper bump need `emulator-train`?** The rule names
   toolchain _jumps_; 9.9.2 → 9.9.3 is a wrapper patch and I judged it below
   the rule. If you want the rule to read "every wrapper bump", say so and I
   will run the train and update the rule.
3. **May I file the six-ask draft myself?** It means commits in
   `~/projects/SKILLS` (the docs-health writer) and `~/projects/docs-gates`
   (the gate), i.e. touching two other repos, plus a push that nothing does
   without instruction.
