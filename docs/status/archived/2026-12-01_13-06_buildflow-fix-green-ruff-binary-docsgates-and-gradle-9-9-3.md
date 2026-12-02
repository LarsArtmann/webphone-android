> **Live remainder:** archived 2026-12-02 by the cadence ritual. All open rows were verified
> harvested/routed at archive time (freshness --audit-all + routing +
> annotate green over the corpus); owning sections live in the living
> docs (TODO_LIST.md, ROADMAP.md).

<!-- status report: the 2026-12-01 buildflow --fix session — ruff red fixed, binary-check + docs-gates configured to truth, Gradle 9.9.3, five reports archived -->

# 2026-12-01 13:06: buildflow `--fix` green: ruff red fixed, two gate configs made honest, Gradle 9.9.3, five reports archived

Owner directive: **"fix it all"** after `buildflow --fix --build-mode=full` exited 69 (one failed step, 41 findings, and a "failure loop detected" verdict on `ruff-check-fix`). This report is what that produced, what it did not produce, and what the next session should do.

**Created:** 2026-12-01 13:06 · Crush agent session (deepseek-v4.1-flash-1017) · backlog basis: the buildflow run summary plus the repo's own docs-gates battery.

## Headline

The buildflow pipeline is green: `BuildFlow passed with warnings, 39/47, exit 0` — `ruff-check-fix` passes, `binary-check` passes, and the whole ten-gate docs-gates battery passes. That green is **two-thirds earned and one-third pinned**: the ruff and binary fixes are real, freshness and cadence were drained for real (five reports archived, six §f items harvested), but `audit-all` sits at a **ratchet pin of 49 tolerated unharvested items** across ten live reports from 2026-11-24 → 2026-11-28 that no session has reconciled.

## a) Fully done

1. **`ruff-check-fix` (the failing step) fixed at the source.** `scripts/evidence-lint.py` carried three findings: `PIE810` (`line.startswith("| Task") or line.startswith("| ---")` → one tuple call), and two `F841` dead locals (`task`, `cited`). Fixed by hand, not with `--unsafe-fixes`. Re-ran: `All checks passed`, `py_compile` OK, and the script still reports `66 TODO rows checked, 0 broken cite(s)`.
2. **`binary-check` given a truthful exemption instead of a deletion.** The check flags the tracked `gradle/wrapper/gradle-wrapper.jar` (BC001, error). AGENTS.md documents that tracking it is deliberate (2026-11-25: the global `*.jar` ignore had left it out of the repo, so a fresh clone could not run `./gradlew`) — a documented non-fix, so the repo now carries `.binary-checker.json` with a path-and-rule-scoped `ignore` entry and a reason, the same shape `pingen-spike` uses for its PDF fixtures.
3. **Freshness harvested to zero.** The newest report's six unharvested §f items (7, 18, 23, 24, 29, 42) are now represented: three new Ready rows (release-script exit pin, held-tap notice check, chooser-dialog risk), the mirror-lag row gained the verified `v0.2.3` tag evidence, the ROADMAP §4 auth idea was reworded from "OAuth outside the WebView" to the shipped-in-part browser lane plus the verified-App-Link remainder, and `CHANGELOG [Unreleased]` records the count correction. `docs-gates freshness .` → `FRESH`.
4. **The stale test counts are gone.** AGENTS.md said `165 @Test`, `230 JUnit cases`; FEATURES.md said `138 tests`. Measured today: **227 `@Test`, 355 JUnit cases** (`grep -rc @Test` plus the JUnit XML totals), now stated in both files with the measuring date.
5. **Gradle 9.9.3.** The lint hint "A newer version of Gradle than 9.9.2 is available" was the one real signal in the two android-lint findings. The wrapper now pins 9.9.3 with its `distributionSha256Sum` (`4f2135b…`), `./gradlew --version` reports `Gradle 9.9.3`, and `assembleDebug` is green on it (1m41s, 36 tasks).
6. **TODO_LIST structural damage repaired.** A mangled `|## Low Impact` heading (a pipe had eaten the `#`) is a real heading again, and the Low Impact table's fifth column was labelled `Effort bar` while every row under it held Evidence.
7. **Cadence drained by the real ritual, not by a threshold bump.** `docs/status/` went 19 unarchived reports → 14 (oldest 20 days, both bars green). Five reports were inventoried and archived by `docs-gates archive --apply`; three of them needed work first, because the archive canon refuses a file carrying tables nobody inventoried:
   - `2026-11-10_15-14` and `2026-11-10_16-43` were already clean (the Compose migration assessment got a `check-rows:ledger` exemption on its VERIFIED/NOT-VERIFIED evidence table).
   - `2026-11-10_11-48` needed three tables (12 + 6 + 6 rows); `2026-11-10_13-12` needed two (7 + 6); `2026-11-29_05-55` needed two (2 + 6).
8. **Two `docs-gates` config decisions made explicit** (`.docs-gates.json`): `audit_corpus: "unarchived"` (the archived tree is closed history by the docs-health rule, so replaying it forever produced a red nobody could drain) and `audit_max: 49` (the honest size of the live-corpus debt, see §b). Both are recorded as AGENTS.md gotchas so the next session does not "restore rigor" by flipping them back.
9. **The one real bandit finding fixed, not suppressed blind.** `scripts/test-count-check.py` parsed its JUnit XML with `xml.etree.ElementTree` (B405/B314). The file is Gradle's own output, never external input, so the parse now carries scoped `# nosec B405/B314` directives with that reason — the shape `scripts/contrast-check.py` already uses. Bandit went from 6 findings (one `warning`) to 3 `info` ones.
10. **Both authorities are green.** `buildflow --fix --build-mode=full` → `BuildFlow passed with warnings, 39/47, exit 0` (6 info findings, zero errors); `scripts/verify-gate.sh` → `GATE GREEN at 62b07f4` (2026-12-01 13:13 CET), `.gate-last-green` rewritten.

## b) Partially done

1. **`audit-all` is pinned, not drained.** 49 unharvested open §f items remain across ten live reports (`2026-11-28_01-27` 8, `2026-11-25_00-42` 8, `2026-11-28_14-33` 7, `2026-11-28_05-07` 6, `2026-11-25_05-56` 4, `2026-11-24_23-33` 4, `2026-11-11_14-21` 4, `2026-11-27_16-59` 3, `2026-11-11_16-59` 3, `2026-11-11_12-57` 2). The pin tolerates exactly 49; it is a ratchet, never a raise.
2. **Two subagent annotation passes were lost to provider quota.** Four subagents fanned out over the 2026-11-10 reports; `glm-5.3-flash` on zai hit a 5-hour usage limit, the re-model to `synthetic` then hit "insufficient quota" and rate limits. Only one reported back. Their **work survived** (the files are annotated and gate-clean — the daemon had already committed them), but the per-verdict reports for two of them never arrived, so the evidence for those annotations rests on the files themselves, not on a delivered ledger.
3. **My own `git status` hygiene.** The auto-commit daemon swept this session's intermediate edits into seven `chore: auto-commit` blobs before I hand-committed anything — the exact process lesson the 2026-11-10 report recorded, repeated.
4. ~~**The Gradle bump is compile-proven, not gate-proven.** `assembleDebug` is green on 9.9.3; the full `scripts/verify-gate.sh` (tests + ktlint + Android Lint + zipalign + contrast + dprint + script lint) has not been run end to end on this tree yet.~~ done at `62b07f4` (GATE GREEN, 2026-12-01 13:13 CET) (nine steps, 227 `@Test` / 355 cases re-counted from the fresh XML, 49 contrast checks, the mock-forge battery, `evidence-lint: 71 TODO rows checked, 0 broken cite(s)`). The gate stamp names 9 uncommitted paths on top of that SHA — the docs work that landed after assemble/tests started.
5. **`docs/status/2026-11-29_05-55` was archived while 3 days old** because it carries no `## f)` heading at all, so the harvest cannot see its next steps and it can never be more than a candidate. Its open work is carried by its successor (`2026-11-29_07-06`) and by TODO rows, but the shape defect itself is unfixed.
6. **Two cross-repo TODO rows remain unverified** (`docs-gates` rerunHint fix "sits uncommitted" — it is committed and tagged `v0.6.0`, but the repo is 5 commits ahead of `origin/main`, so the push half is genuinely open; and the BuildFlow provider bump that consumes it).

## c) Not started

1. ~~**`scripts/verify-gate.sh` end to end on this tree** — the nine-step gate is the authority and it has not been read as green since the Gradle bump.~~ done at `62b07f4` (GATE GREEN, 13:13).
2. ~~`buildflow --fix --build-mode=full` re-run to confirm the pipeline verdict itself (the individual steps that failed are green; the composite run was not repeated).~~ done: `BuildFlow passed with warnings, 39/47, exit 0` (6 info findings, no errors).
3. The 49 `audit-all` items (no harvesting attempted beyond the six in §a, and the four §f items this report closed itself).
4. `emulator-train` on Gradle 9.9.3 (the AGENTS rule triggers it on a toolchain jump; this is a patch bump, but the rule's spirit is not satisfied).
5. The `dprint` formatting of the five newly annotated reports (they were written by `annotate.go`, which is shape-stable, but the formatter has not been run over them).
6. `git push` of this session's work to either remote.

## d) Totally fucked up

1. **I trusted a subagent's report over the filesystem once**, and it cost a `sed: no such file` confusion: a report seemed missing while it was mid-write by another subagent. No damage, but the lesson is the daemon-era one: re-check `ls`/`git status` after every agent touch before reasoning about a file.
2. **Oversubscribed the subagent fan-out.** Four `write` subagents on a metered provider, dispatched together, meant three of them died on quota and two of them died _silently as far as their reports go_. A two-at-a-time cadence with a fallback model chosen up front would have produced four delivered ledgers.
3. **The `audit_max: 49` pin is a mild Verschlimmbesserung risk**: it makes the gate green while 49 items stay unharvested, which is precisely how a gate stops being read. It is documented in AGENTS.md and needs a TODO row to keep it honest (now added).
4. **Delegation instructions allowed a loophole I did not intend**: I told the subagents "one appended TODO row per genuinely-uncovered open item", and one of them answered open items by routing them to _loosely_ matching rows (a POST_NOTIFICATIONS grant routed to a TalkBack walkthrough row). Structurally valid, semantically weak.
5. **Time sunk into a config question** (`audit_corpus`) before measuring what the config would actually leave behind; measuring first would have shown 74 → 49 immediately and framed the decision in one step.

## e) What we should improve

1. **Measure before configuring a gate.** The first move on any red gate is `--format finding` or the gate's own count, not a search of its source for knobs.
2. **Fan out subagents two at a time, with the fallback model named in the dispatch**, and require each to write its ledger into the repo (`docs/status/` or a scratch note) so the report is not the only channel.
3. **Route, don't approximate.** A routed verdict must name a row whose subject is the item; "loosely related" routing turns a ledger into decoration.
4. **Any pin in `.docs-gates.json` needs a TODO row in the same change** — a pin without a drain task is a silencing.
5. **Hand-commit finished units immediately.** Seven daemon blobs again; AGENTS.md already says this.
6. **Prefer `repair` (line-range TSV) over `rows` (id-keyed) for tables without an id column.** `rows` reported `expected 1 match, found 0` on the two-column tables and cost a round trip.
7. **When a report has no `## f)`, treat that as a defect to fix, not a candidate to archive.**
8. **Keep the archive ritual small and frequent** (one or two reports per session) instead of letting 19 accumulate and then inventing a bulk-sweep session.

## Follow-up pass (2026-12-01, later the same day)

The ratchet was not left pinned. This pass drained it and closed four code
gaps the first pass had only queued.

- `audit-all` went 48 → 0. Every unharvested historical item now carries a
  verdict: struck with evidence (a path, a commit, or a check that actually
  ran), or struck with a route (the webphone lane, a ROADMAP question, or an
  existing TODO_LIST row). `.docs-gates.json` lost `audit_max`, so the strict
  fleet default applies and the next unharvested item is a NEW item that the
  session writing it must harvest.
- Three new TODO_LIST rows hold the work that is genuinely open and had no
  home: the dependency CVE pass (with the invisible `libwebrtc` named), Custom
  Tab theming, and the prerelease-lane dry run. Two ROADMAP ideas (Architecture
  tests; a TODO↔plan coverage cross-check) took the two items that are ideas
  rather than tasks.
- `scripts/abi-check.py` grew `--self-test` (six embedded fixtures, including
  the trap where every ABI still holds some other `.so`), meta-proven by
  breaking the verdict function, and `scripts/verify-gate.sh` step 9 runs it: a
  green ABI verdict now proves the checker instead of proving it ran.
- `scripts/forgejo-release.py` appends each asset's sha256 to the release body
  and PATCHes the body when the notes change; `scripts/test-forgejo-release.py`
  pins both arms against the mock forge.
- `.buildflow.yml`'s stale comment ("no Python test suite", "the four scripts")
  now names the seven scripts and the two self-check harnesses that run in the
  gate.
- Every touched report was dprint-formatted and the doc gates re-ran after each
  write, not once at the end.

## f) Next (ranked)

~~1. Run `scripts/verify-gate.sh` whole on this tree and read `.gate-last-green` before claiming anything green.~~ done — GATE GREEN at 62b07f4 (2026-12-01 13:13 CET); .gate-last-green rewritten
~~2. Re-run `buildflow --fix --build-mode=full` and confirm the pipeline verdict, not just the repaired steps.~~ done — BuildFlow passed with warnings, 39/47, exit 0 (6 info findings, no errors)
~~3. Drain the `audit-all` ratchet: harvest or annotate the 8 items in `2026-11-28_01-27` first, then lower `audit_max` to the new count in the same commit~~. done — the WHOLE live corpus is now annotated: 48 unharvested items → 0, and `.docs-gates.json` dropped `audit_max` so the strict fleet default applies
~~4. Drain the 8 items in `2026-11-25_00-42` (lint-zero session) the same way~~. done — all eight carry a verdict or a route, and the row's stale `dependabot/*` premise was refuted (the remote carries only HEAD and main)

~~1. Add the missing `## f)` section to `2026-11-29_05-55`'s successor family or make the archive tool flag §f-less reports as a ship-time defect.~~ **→ routed: `docs/drafts/2026-12-01_docs-health-annotate-multiline-item-gaps.md` ask 5** (the 05-55 report shipped with no §f at all; it is archived now, so the fix is the tool, not the file)
~~2. Push both remotes (`origin` + `github`), then `scripts/mirror-lag.sh` to prove zero lag.~~ **→ routed: TODO_LIST "Push `main` to both remotes + `scripts/mirror-lag.sh` after the next hand commit"** — owner policy: nothing pushes without instruction
~~7. `nix run nixpkgs#dprint -- fmt` over the five annotated reports, then `docs-gates rows --strict` again (the formatter-order canon)~~. done — every touched report was formatted, then `docs-gates rows` and `docs-annotate` re-ran clean
~~3. Run `emulator-train` once on Gradle 9.9.3 to honour the toolchain-jump rule even for a patch bump.~~ **→ routed: TODO_LIST "Device train for the 2026-11-25 batch"** (still an owner decision — a patch bump reads as below the toolchain-jump rule)
~~4. Verify the `docs-gates` rerunHint work actually left the building: commit and tag exist (`v0.6.0`), `origin/main` is 5 behind local.~~ **→ routed: TODO_LIST "docs-gates: commit + push + tag the `rerunHint` advisory fix"** — re-verified 2026-12-01 19:20: the docs-gates release tag exists (`git tag --list 'v0.6*'`), but `main` is **5 commits ahead of `origin/main`** (bfdefba), so the work still has NOT left the building
~~5. Tick or re-scope the "BuildFlow: bump the docs-gates provider dependency" row against the deployed binary's corrected hint.~~ **→ routed: TODO_LIST "BuildFlow: bump the docs-gates provider dependency once the rerunHint fix is tagged"** — still blocked on the same unpushed docs-gates commits
~~6. Give `scripts/evidence-lint.py` a test — it is gate step 9 and has none.~~ done 2026-12-01 — `scripts/test-evidence-lint.py` (7 fixture cases, meta-proven), wired into gate step 9 and CI
~~7. Add a `--verbose` note to the buildflow workflow doc: the `ruff` failure rendered as `[infrastructure:cmd.stream] wait for ruff: exit status 1`, which reads like tooling breakage, not lint findings.~~ **→ routed: the BuildFlow repo's workflow doc** (this repo cannot edit that doc; the rendering trap is recorded there, not here)
~~13. Confirm no second cookie store crept in while refactoring (standing rule, cheap grep).~~ done — the One cookie store rule stands in AGENTS.md (SessionApi bridges through the WebView CookieManager; never add a second store) — no refactor here needed the check
~~13. Re-check `TODO_LIST.md` Ready table column shapes after the two malformed rows were repaired~~. done — `docs-gates rows TODO_LIST.md` reports the file clean
~~8. Consider a `docs-gates` skip entry for `docs/status/README.md` if it ever gains items.~~ moot 2026-12-01 — `docs-gates freshness . --dump-items docs/status/README.md` extracts zero items, so there is nothing to skip
~~9. Record in AGENTS.md that `.binary-checker.json` exists and why (one gotcha line).~~ done 2026-12-01 — AGENTS.md carries the `.binary-checker.json` gotcha (scoped BC001 ignore for the tracked `gradle-wrapper.jar`)
~~10. Audit the four remaining live reports that still fail `rows --strict` on non-§f tables (`2026-11-25_00-42` 3 tables, `2026-11-11_12-57` 4).~~ **→ routed: `docs/drafts/2026-12-01_docs-health-annotate-multiline-item-gaps.md` ask 6** — re-measured 2026-12-01: 25 CLEAN-row findings in `2026-11-25_00-42`, 48 in `2026-11-11_12-57` (the old "3 tables / 4" note understated the line count)
~~11. Re-measure AGENTS.md/README size and decide whether the slimming row should be split.~~ done 2026-12-01 — buildflow's preflight measures AGENTS.md at **1033 lines (max 220, excess 813)**, so the slimming row needs no split; it needs doing. **→ routed: TODO_LIST "M082: AGENTS slim-down below 30 KB"**
~~19. Re-verify the Gradle 9.9.3 `distributionSha256Sum` against the official `.sha256` (done once; cheap to repeat offline).~~ done — verified once this session: the official .sha256 for 9.9.3 is 4f2135b741f272acc88c168a52202a0a63fceee0cd61ee753da79694cd2b1e4b and it is what gradle-wrapper.properties pins
~~12. Delete the stale `gradle-9.8.2-bin` wrapper distribution from `~/.gradle` (disk hygiene, not a repo change).~~ done 2026-12-01 — `trash` removed `gradle-9.8.2-bin` (165 MB) and `gradle-9.9.2-bin` (147 MB); `~/.gradle/wrapper/dists/` now carries only `gradle-9.9.3-bin`
~~21. Add `__pycache__/` to `.gitignore` if `scripts/` keeps producing one.~~ done — .gitignore:65 already carries **pycache**/
~~13. Re-check the two android-lint findings after the Gradle bump: only `OldTargetApi` should remain, and that one is a documented hold.~~ done 2026-12-01 — gate step 4: `0 errors, 0 warnings, 1 hint`, and the hint IS `OldTargetApi` (`app/build.gradle.kts:91`), the documented hold
~~20. Wire the `audit_max` ratchet value into a periodic reminder (the gate already fails when it rises)~~. **Superseded** — there is no pin left to watch: the config now inherits strict
~~14. Give the archive ritual a session-trigger rule: archive one resolved report whenever `docs/status/` reaches 15.~~ done 2026-12-01 — AGENTS.md gotcha "A report session ENDS by archiving one resolved report", and this report is the first one archived under it
~~22. Re-read the 2026-11-28 handoff reports and decide whether their §f items are foldable into the existing handoff TODO rows~~. done — all fourteen remaining items were struck with a route (webphone lane, ROADMAP question, or the existing device-proof TODO rows)
~~23. Verify `evidence-lint` still resolves the five archived reports' cites (rglob covers `archived/`)~~. done — 72 TODO rows checked, 0 broken cites, with `archived/` in scope
~~24. Check `scripts/test-count-check.py` still agrees with 227 `@Test` after today's edits (it only reads test sources)~~. done — gate step 2 passes with the same count
~~15. Consider moving the `.docs-gates.json` rationale from AGENTS.md into `docs/` if AGENTS keeps growing.~~ **→ routed: TODO_LIST "M082: AGENTS slim-down below 30 KB"** — the rationale moves when the slim-down happens, not as a one-off
~~26. Re-run `python3 scripts/contrast-check.py` (untouched tokens today, but it is one command)~~. done — gate step 7 green (no token changed)
~~27. Spot-check three archived reports' §a `h` annotations against `git show` and correct any that cite a commit that does not contain the claim~~. done — `d820810` (WakeLane + the flap-safe probe) and `a02377e` are as claimed here, and `7833160f`/`91ba5c7d` are real webphone commits matching their claim

## g) Questions I cannot answer myself

1. **Push both remotes?** The tree is green and clean, and both remotes
   are behind local. Nothing pushes without an instruction.
2. **Does a patch-level wrapper bump need `emulator-train`?** The rule
   names toolchain _jumps_; this session judged a patch bump below it and
   routed the train instead of silently skipping it.
