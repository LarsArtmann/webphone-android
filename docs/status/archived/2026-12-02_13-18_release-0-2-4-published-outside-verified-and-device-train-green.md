> **Live remainder:** archived 2026-12-02 by the cadence ritual. All open rows were verified
> harvested/routed at archive time (freshness --audit-all + routing +
> annotate green over the corpus); owning sections live in the living
> docs (TODO_LIST.md, ROADMAP.md).

# Status — 0.2.4 published and proven from the outside; the device train boots the shipped artifact

- Date: 2026-12-02 13:18 CET (Wednesday)
- Session: the three owner-gated items — push both remotes, run the device train on
  Gradle 9.9.3, publish 0.2.4 — plus the report ritual this file is the anchor of.
- Tree at close: `0151f56` (clean), gate GREEN at `97a4e20` (0 uncommitted paths).
- Remotes: origin and github both at `0151f56` (mirror-lag proof, repeated after
  every hand commit).
- Published: v0.2.4 (versionCode 204), 45,946,161 bytes.
- Live docs: `version.txt` is 0.2.5 (post-publish bump, committed).

## What did I forget? What could I have done better? What could I still improve?

**Forgot.** To run the outside-in battery on the DOWNLOADED bytes. The 0.2.2
precedent checked badging, alignment, ABI and signer on the bytes pulled back
from the forge; today only the sha256 was compared. The bytes are proven
identical, so the local gate's verdicts transfer — but "identical bytes" is an
argument, not a measurement, and `scripts/release-verify.sh` exists as a TODO
row for exactly this. Second: the train's logcat evidence was not archived; the
in-script scan reads the last 200 lines only, and an empty grep printed nothing,
which I read as "no crash" without asserting the app's pid.

**Could have done better.** The gate ran three times for one tree. The first run
started before the doc edits were committed, so its stamp named a tree with one
uncommitted path and I re-ran to stamp the clean tree — the last run was
necessary, the second was mine to prevent by committing first. The 05-42 report
was also corrupted once by a strike script whose `^<n>. ` regex matched every
numbered list in the file (97 items struck instead of the 41 §f items) and had
to be restored from HEAD; the scoped second attempt was correct.

**Could still improve.** Release-lane text and evidence discipline: the epilogue
still calls the forge repo private and demands a token, `--post-publish` still
prints a "next: cut the changelog" instruction for a bump it just performed, and
the release smoke is a manual follow-up step that should ride the release. On
the process side, a pre-commit dprint guard would close the one hole proven
today: an auto-commit blob in history (`a019542`) carries a `FEATURES.md` that
`dprint check` reformats.

## a) FULLY DONE

### 1. The changelog was cut for 0.2.4 and committed (`1004410`)

The `[Unreleased]` entries moved under a dated 0.2.4 heading (the release lane
refuses to publish without one), with a plain sentence saying the release carries
no app-code change; a fresh empty `[Unreleased]` stays at the top.

### 2. 0.2.4 published through the full release gate

`scripts/release.sh --post-publish` ran the whole gate, not a shortcut:
`assembleRelease` + `testDebugUnitTest` + `ktlintCheck` (BUILD SUCCESSFUL in
2m40s, 84 actionable tasks), the 16 KB `zipalign -c -P 16 4` check, the ABI gate
(the JNI bridge present for arm64-v8a, armeabi-v7a, x86, x86_64), `apksigner
--print-certs` and the signer-vs-keystore comparison, shellcheck over
`scripts/*.sh`, and the contrast gate (49 checks, 0 failures).

### 3. The release body is the first to carry a digest block, and it matches

The published body ends with a `### sha256` section naming
7fe530e3cdb37a9c271e9976997d659ffaf556be7811014c963bbe7dd9039ec2, and the API
reports one asset (`webphone-android-0.2.4.apk`, 45,946,161 bytes) on a
non-draft, non-prerelease release.

### 4. Verified from the OUTSIDE: the downloaded bytes equal the staged artifact

An anonymous download of the asset measured 45,946,161 bytes and the same
sha256 the release body claims. The signer is the v0.2.1 key
(f8dcb6639400ba4819cba957cca1a5885e4481faf491486cc4dd948cc12fb875).

### 5. Both remotes carry the tag

`git ls-remote --tags github` lists v0.2.4, so the push mirror carried the tag
as well as the branch — the first release tag verified on the GitHub side.

### 6. The tree moved to 0.2.5 immediately (`669597f`)

`--post-publish` bumped `version.txt`; the bump was committed and pushed so a
tree that claims a published version can never build the next update.

### 7. Push performed and mirror parity proven repeatedly

Hand pushes to `origin` and `github` after every commit; `scripts/mirror-lag.sh`
printed zero lag each time, ending at `0151f56` on both.

### 8. Device train on Gradle 9.9.3, in RELEASE smoke mode

`assembleDebug` green in 13s first (the wrapper patch proven on a debug build),
then `emulator-train.sh --release` on the API 36 AVD: boot in 55.3s, the signed
0.2.4 APK installed — through the signature-mismatch uninstall path, because the
AVD still held the previous release smoke — launched, and the screenshot shows
the shell chrome ("Not connected" pill, dial button, settings button). The
offline overlay was captured under airplane mode; the crash scan found no
`FATAL`.

### 9. Gate green on the final clean tree, and the stamp is committed

`verify-gate.sh` (nine steps) green at `97a4e20` with 0 uncommitted paths; the
stamp itself was committed and pushed (`0151f56`).

### 10. Doc memory updated with what this session proved

`AGENTS.md`'s update-lane paragraph now names v0.2.1 through v0.2.4, the digest
block, the release-smoke boot and the emulator-train verdict, and it states
precisely what remains unproven (no Obtainium prompt yet; the phone already took
the release-keyed 0.2.1 by adb, so the one-time uninstall is behind us).
`FEATURES.md`'s digest row lost its stale "releases before 0.2.4 carry no block"
gap text, and the completed release TODO row was removed.

### 11. The previous report is fully struck (41/41) and ready for archive

Every §f item in `2026-12-02_05-42` now carries a struck verdict: the three this
session finished (release, train, mirror) name their evidence, the rest keep
their route to a living doc. `docs-gates rows` on the file is clean,
`freshness --dump-items` extracts zero open items, and `docs-gates annotate .`
reports 62 files / 1322 struck items / 0 findings.

### 12. docs gates green

`docs-gates run .` → PASS on all ten gates (freshness, audit-all, annotate,
routing, cadence, stub, citations, stamps, vocabulary, agents).

## b) PARTIALLY DONE

1. **The outside-in verification** — bytes proven identical by digest; the
   artifact's own properties (badging both version fields, 16 KB alignment, ABI
   set, cert equality) were proven on the LOCAL bytes only. Nothing suggests a
   difference, but the standard the 0.2.2 cycle set was not met.
2. **The Obtainium half** — the release is publicly installable, but no update
   prompt has been observed on the phone. Owner-only.
3. **The device train's evidence** — screenshots and a 200-line crash scan
   exist; the full logcat buffer and the app's pid were not captured.
4. **The archive ritual** — the 05-42 report is struck, not yet archived at the
   time of writing; this report session archives it.
5. **The live index** — `docs/status/README.md` is regenerated by this session,
   not by a gate, so it can drift again on the next report.

## c) NOT STARTED

1. `scripts/ci-rehearsal.sh` — still never run, and `ci.yml` has been edited
   twice since the last chance.
2. Filing the six-ask docs-health draft into `~/projects/SKILLS` and
   `~/projects/docs-gates` (needs the owner's go).
3. The negative run of the strict audit (write one unharvested item, watch it
   red, delete the file).
4. The archived-manifest gap (9 reports missing from the archived README).
5. `scripts/release-verify.sh` — the outside-in battery, i.e. the row that
   would have made today's verification complete instead of partial.
6. The five unpushed `docs-gates` commits and the BuildFlow provider bump that
   waits on them.
7. Removing the two redundant guards in `scripts/evidence-lint.py`.
8. Extending `scripts/meta-prove.sh` to python pins.
9. The buildflow composite run (`buildflow --fix --build-mode=full`) on this
   tree — only `verify-gate.sh` ran.

## d) TOTALLY FUCKED UP

1. **I corrupted the 05-42 report and restored it.** A strike script matched
   `^<number>. ` on every line, striking 97 numbered items across §a–§f instead
   of the 41 in §f. The file was uncommitted, so `git show HEAD:` restored it
   byte-identical; the scoped retry (bounded to the §f section range) struck
   exactly 41. No loss, but it is the second session in a row where a bulk
   Markdown rewrite misfired.
2. **Two of the three gate runs were avoidable.** The first stamp named a tree
   with 1 uncommitted path (`FEATURES.md`); the daemon had swept the other doc
   edits but not that one. Committing all docs before starting the gate would
   have produced one clean stamp.
3. **A commit in history is not dprint-clean.** `a019542` (auto-commit
   heuristic) carries a `FEATURES.md` whose table padding `dprint` reformats —
   proven by formatting that blob through `dprint fmt --stdin FEATURES.md` and
   diffing the output. The gate's dprint step ran later, on the formatted
   working tree, so the green verdict is honest for the tree and the blob in
   history is not. The daemon can always win this race; a pre-commit guard for
   `.md` is the fix.
4. **`rm -f` in a cleanup command** was blocked by the rm-recursive-guard — the
   house rule is `trash`, and I reached for the wrong tool out of habit.
5. **I misread `docs-gates rows --bare` as a failure.** Its "1/1 file(s)
   incomplete" output is the bare-row LISTING mode, which flags every flat
   table row by design; the default mode (`rows TODO_LIST.md`) is clean. One
   wasted check plus a false alarm in my own reasoning.
6. **A truncated digest in memory text invites the annotate ref check.** Writing
   `7fe530e3…` inside backticks would have been resolved as a ref; the reports
   carry it as prose instead. This is a near-miss, not damage, but it is the
   same class of trap that bit the previous session with a version tag.

## e) WHAT WE SHOULD IMPROVE

1. **Verify the downloaded artifact with the gate's own battery.** Download,
   then run badging, alignment, ABI and signer checks against the bytes the
   phone would actually get. `scripts/release-verify.sh` is the home.
2. **Commit doc edits before the gate starts**, so the stamp names a clean tree
   in one run, and let the daemon's timing stop mattering.
3. **Give the release its device proof in the same command.** A `--post-train`
   flag (or a documented follow-up line) that runs the release smoke against
   the just-signed APK would have turned three owner asks into one.
4. **Fix the release-lane text to match the repo's reality**: both remotes are
   public, the forge token is optional for installs, and the epilogue should say
   what the phone still needs rather than restating a private-repo token dance.
5. **Stop printing work that is already done.** `--post-publish` prints "next:
   cut CHANGELOG for 0.2.5" after it performed the bump; the remaining step is
   to commit, and the text should say that.
6. **Archive train evidence, not just crash-scan it.** Assert the pid after
   launch and keep the full logcat buffer beside the screenshots.
7. **Keep bulk Markdown rewrites section-scoped** and re-run `--dump-items`
   after every mutating helper; both misfires in two sessions would have been
   caught instantly by the extractor count.
8. **Make the live index a script, not a session step** — the curation drifts
   the moment a report is added by hand.

## f) Next (ranked, up to 50)

Each row carries its home; items already in a living doc point at it.

~~1. `scripts/release-verify.sh`: the outside-in battery on the DOWNLOADED asset (badging both version fields, 16 KB alignment, ABI completeness, signer equality, digest-vs-body) — **→ TODO_LIST "`scripts/release-verify.sh`: script the outside-in release battery (anonymous download, byte-id"~~
~~2. Run `scripts/ci-rehearsal.sh` against the current workflow — **→ TODO_LIST "Gate step 10: run `scripts/ci-rehearsal.sh` after any `ci.yml` edit"~~
~~3. Commit doc edits before starting the gate so the stamp names a clean tree — **→ TODO_LIST "Pre-commit dprint guard for `.md`: a019542 (auto-commit) carried a FEATURES.md that `dprint check` reformats"~~
~~4. File the six-ask docs-health draft into SKILLS/docs-gates — **→ `docs/drafts/2026-12-01_docs-health-annotate-multiline-item-gaps.md`** (owner go required)~~
~~5. Fix the release epilogue (both remotes are public; the token is optional; say what the phone still needs) — **→ TODO_LIST "Release epilogue: drop the \"read-only token for this private repo\" wording"~~
~~6. Fix the `--post-publish` advice text (print the step that remains, not a changelog cut already done) — **→ TODO_LIST "`--post-publish` advice: after the bump it still prints"~~
~~7. Make the release smoke a release-lane step against the just-signed APK — **→ TODO_LIST "Release smoke as a release-lane step: run `scripts/emulator-train.sh --release`"~~
~~8. Capture full train evidence (assert the pid, archive the whole logcat buffer) — **→ TODO_LIST "Train evidence: assert the app pid after launch and archive the FULL logcat buffer"~~
~~9. Run `buildflow --fix --build-mode=full` on this tree (only the wrapped gate ran) — **→ TODO_LIST "Run `buildflow --fix --build-mode=full` on the 0.2.4 tree"~~
~~10. A negative run of the strict audit — **→ TODO_LIST "A negative run of the strict audit"~~
~~11. Close the archived manifest gap (9 reports, 31 rows vs 38 files) — **→ TODO_LIST "Archived manifest gap: 9 archived reports are absent"~~
~~12. Regenerate the live index from the directory, ideally as a script or gate — **→ TODO_LIST "Regenerate `docs/status/README.md`'s live-reports index from the directory"~~
~~13. Remove the two redundant evidence-lint guards — **→ TODO_LIST "Remove the two redundant guards in `scripts/evidence-lint.py`"~~
~~14. Extend `scripts/meta-prove.sh` to python pins — **→ TODO_LIST "Extend `scripts/meta-prove.sh` to non-Gradle pins"~~
~~15. Push the five unpushed `docs-gates` commits — **→ TODO_LIST "docs-gates: commit + push + tag the `rerunHint` advisory fix"~~
~~16. Bump the BuildFlow docs-gates provider afterwards — **→ TODO_LIST "BuildFlow: bump the docs-gates provider dependency"~~
~~17. Annotate + archive `2026-11-11_12-57` (74 bare rows) — **→ TODO_LIST "Annotate + archive `2026-11-11_12-57`"~~
~~18. Sweep the sibling handoff reports (42 + 47 open items) — **→ TODO_LIST "Annotate + archive the sibling session's three live reports"~~
~~19. First CI evidence once the Actions billing is fixed — **→ TODO_LIST "First CI evidence: after the billing fix"~~
~~20. Slim `AGENTS.md` (buildflow measures it far above the 220-line bar) and move the `.docs-gates.json` rationale with it — **→ TODO_LIST "M082: AGENTS slim-down below 30 KB"~~
~~21. Keep the mirror proven automatically (pre-push) instead of by hand after each commit — **→ TODO_LIST "Verify the Forgejo→GitHub mirror keeps up"~~
~~22. Key-rotation runbook linked from `--init-key` — **→ TODO_LIST "Key-rotation runbook"~~
~~23. Prerelease lane dry run (`-rc` must be ignored by Obtainium) — **→ TODO_LIST "Prerelease lane dry run"~~
~~24. Custom Tab theming for the browser sign-in lane — **→ TODO_LIST "Custom Tab theming for the browser sign-in lane"~~
~~25. Move the gate's dprint to 0.65.0 with CI in one step — **→ TODO_LIST "Move the gate's dprint to 0.65.0"~~
~~26. Watch the ktlint plugin for the `setVisible` fix — **→ TODO_LIST "Watch the ktlint plugin for the `setVisible` fix"~~
~~27. Flip `configuration-cache.problems` to `fail` once ktlint cooperates — **→ TODO_LIST "Flip `org.gradle.configuration-cache.problems` to `fail`"~~
~~28. mockwebserver3 migration — **→ TODO_LIST "mockwebserver3 migration"~~
~~29. Dependency CVE pass (lockfile + OSV-Scanner) — **→ TODO_LIST "Dependency CVE pass"~~
~~30. Optional Android Lint SARIF upload — **→ TODO_LIST "Optional: upload the Android Lint SARIF report"~~
~~31. Runtime contract digest handshake — **→ TODO_LIST "Runtime contract digest handshake"~~
~~32. `/config.js` key fixture extension — **→ TODO_LIST "CONSIDER: `/config.js` key fixture"~~
~~33. Loopback live-check script — **→ TODO_LIST "Loopback live-check script"~~
~~34. Phone sweep on the next attach — **→ TODO_LIST "Phone sweep once the phone is attached"~~
~~35. Verify the 14-21 v0.2.2 cycle finished its ritual — **→ TODO_LIST "Verify the 14-21 v0.2.2 release cycle finished"~~
~~36. Evidence-path prefix sweep over the archived reports — **→ TODO_LIST "Evidence-path prefixing sweep over the archived reports"~~
~~37. API 37 emulator image so the train catches up with compileSdk — **→ TODO_LIST "API 37 emulator system image for the train"~~
~~38. targetSdk 36 → 37 on a device train — **→ TODO_LIST "targetSdk 36 → 37"~~
~~39. One-command sign-in diagnosis — **→ TODO_LIST "One-command sign-in diagnosis"~~
~~40. ntfy reconnect cap with a lane-down notice — **→ TODO_LIST "ntfy reconnect cap"~~
~~41. Add the struck-item-block rule to the docs-health canon — **→ TODO_LIST "docs-gates upstream: `status-items` continuation-fold guard"~~
~~42. Flag a report with no §f/§g at ship time — **→ TODO_LIST "Flag a report with no §f/§g at ship time"~~
~~43. Give the mixed struck tables a repair path — **→ `docs/drafts/2026-12-01_docs-health-annotate-multiline-item-gaps.md`** (ask 6)~~
~~44. Decide the artifact shape: universal APK vs per-ABI assets — **→ TODO_LIST "Owner decision: universal APK vs per-ABI assets"~~
~~45. Decide whether a tooling-only release may spend a version number (0.2.4 spent 204 with no app-code change) — **→ TODO_LIST "Owner decision: may a tooling-only release spend a version number"~~
~~46. Record the release cadence (0.2.3 → 0.2.4 in three days, 0.2.5 pending) — **→ ROADMAP "Open questions"** (release-numbering policy is an owner call)~~
~~47. Prove the GitHub tag mirroring stays automatic on the next release — **→ TODO_LIST "Verify the Forgejo→GitHub mirror keeps up"~~

## g) Questions I cannot answer myself

1. **Do you want smaller per-ABI artifacts (e.g. arm64-only)?** Today the lane
   publishes ONE universal 45.9 MB APK by contract, and the natives are almost
   all of it (compressed: x86_64 12.8 MB, x86 12.3 MB, arm64-v8a 11.5 MB,
   armeabi-v7a 6.6 MB, everything else 2.5 MB). An arm64-only build would be
   about 14 MB, but it breaks the universal-APK contract the ABI gate enforces,
   needs the release lane to publish several assets with distinct names, and
   needs a per-app Obtainium filter so the phone does not install the wrong one.
   Keep universal, or split?
2. **Did an Obtainium update prompt actually appear on the phone for 0.2.4?**
   That is the last unproven link in the lane; nothing I can run on this host
   observes the phone's Obtainium.
3. **May I file the six-ask docs-health draft myself?** It means commits in
   `~/projects/SKILLS` and `~/projects/docs-gates` plus a push to those repos,
   which nothing does without instruction.
