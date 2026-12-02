<!-- docs/status/2026-12-02_19-15_release-0-2-5-two-artifacts-shipped-outside-verified-no-device-proof.md
     Point-in-time snapshot. Living docs are the current truth. -->

# Release 0.2.5: two artifacts shipped, outside-verified, no device proof

## Scope line

**Verified in this session** (commands, not memory): the release ran end to
end as `scripts/release.sh --arm64 --post-publish`; the forge answer was read
back over the REST API (`release.json` for tag `v0.2.5`); both assets were
downloaded ANONYMOUSLY (no token header) and hashed; the downloaded files were
then run through the same battery the lane trusts (`aapt2 dump badging`,
`zipalign -c -P 16 4`, `scripts/abi-check.py [--expect arm64-v8a]`,
`apksigner verify --print-certs`); the composite gate ran green twice
(`scripts/verify-gate.sh` at `eff6b1c` and `7428dae`); docs gates ran green
(`docs-gates run .`, ten gates); both remotes were pushed and
`scripts/mirror-lag.sh` reported `mirror OK … (b238923)`.

**NOT verified**: no emulator train was run, so neither published artifact has
ever booted; no CI job executed (the Actions billing blocker stands); no phone
was attached, so Obtainium has not seen 0.2.5; `scripts/ci-rehearsal.sh` and
the BuildFlow composite were not run. The release body's sentence about how
Obtainium picks between two assets is a DESIGN statement, not a tested one.

Repo at report time: `git rev-parse --short HEAD` = `b238923` (the shipped
0.2.5 tree plus its gate stamp); the auto-commit daemon then committed this
report and its TODO rows as `ef421e2`. `version.txt` = 0.2.6; the tree was
clean when the report was written.

## What did I FORGET?

1. **The device proof.** 0.2.4 was published AND trained on the AVD in one
   session; 0.2.5 was published without either artifact booting. The AGENTS
   release ritual for 0.2.4 included the train, and I did not carry it over
   when the cut got quick.
2. **README.** The two-artifact model and the Obtainium per-app filter are
   documented in AGENTS/FEATURES/CHANGELOG, which are developer docs. The
   phone owner reads the README, and it still describes one APK.
3. **That the tag's own tree lacks the release facts.** I committed
   AGENTS/FEATURES after the publish, so `v0.2.5`'s tree does not contain the
   paragraph describing `v0.2.5`. The facts live one commit later.
4. **A script for the outside battery.** I verified the release by hand in a
   throwaway python block; `scripts/release-verify.sh` is still only a TODO
   row, so the next release will re-improvise the same checks.
5. **The arm64 artifact's first boot.** Publishing a variant nobody has ever
   launched is not proof of a variant.

## What could I have done BETTER?

1. **Read my own summary.** It flagged that `app-release.apk` currently holds
   the arm64 build and that the restricted build writes the same path. That
   should have predicted the `stage()` failure before the first attempt
   instead of after it.
2. **Order the release commits.** Docs first, release second: the tag then
   describes a tree that knows what shipped.
3. **Treat the formatting tool as a hazard.** Three dprint rounds mangled the
   struck report line (ordered-list renumbering plus inline-code
   normalization). I should have kept the struck item outside the numbered
   list from the start, or used the docs-health annotate writer.
4. **State the untested claim.** The release body asserts that Obtainium
   installs the universal APK unless a filter names the ABI. I wrote it as
   fact because the design says so; in a published artifact that sentence
   needs either a test behind it or a "verify before relying" caveat.
5. **Run the train between publish and "done".** It costs ~10 minutes and
   would have turned "the digest matches" into "the thing boots".

## What could I STILL improve?

1. Make the release lane run the train automatically (the existing TODO row),
   so a release without device proof cannot happen by forgetting.
2. Give the restricted build its own output path, so `app-release.apk` stops
   meaning two different artifacts depending on the last command.
3. Decide the steady state: is `--arm64` a flag forever, or the default while
   the universal APK remains the fallback?
4. Prove Obtainium's asset choice on the phone, with two assets present.
5. Keep AGENTS' update-lane paragraph as a ledger of releases; it now names
   v0.2.1–v0.2.5 with sizes and digests, and it should keep that shape.

## a) FULLY DONE

| Item                                                                                                                                                         | Evidence                                                                                                                                                                                                                                             |
| ------------------------------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Cut the `## [0.2.5] - 2026-12-02` CHANGELOG section (arm64 variant + `--expect` gate), moved out of `[Unreleased]`, fresh `[Unreleased]` heading left behind | `CHANGELOG.md`; the release body was generated from that section                                                                                                                                                                                     |
| Fixed the `--post-publish` advice text                                                                                                                       | The changelog-cut advice now lives in the `bump` case arm (`scripts/release.sh`); after a post-publish bump the lane prints `commit the bumped version.txt; cut '## [0.2.6]' … only when the next release's content is final` (seen in the real run) |
| Found and fixed the universal-APK destruction bug                                                                                                            | First attempt died at ``cp: cannot stat '…/app-release.apk.universal'``; the preserved copy now lives at ``work/release/<version>/universal.apk`` with a `[ -f ]                                                                                     | | die`` guard (``scripts/release.sh``, commit ``4343aec`) |
| Published `v0.2.5` with TWO assets, both signed by the release key                                                                                           | Forge release, tag `v0.2.5`, name `webphone-android 0.2.5`, non-draft, non-prerelease                                                                                                                                                                |
| Universal APK                                                                                                                                                | `webphone-android-0.2.5.apk`, 45,946,161 B, sha256 `56a0b7640732e5e3820958143a5e55fd6b9d288fee9a5e5261462e7abd825972`                                                                                                                                |
| arm64-v8a APK                                                                                                                                                | `webphone-android-0.2.5-arm64-v8a.apk`, 14,127,003 B, sha256 `2b7dbf9bfd885cef23b55dfa5c077ec28f1216ddd47254309832d3b55eca9b2a`                                                                                                                      |
| Body carries both digests                                                                                                                                    | `### sha256` block lists both files; each digest equals the downloaded bytes                                                                                                                                                                         |
| Anonymous (token-less) downloads byte-identical to the staged files                                                                                          | Both assets: `local == anon` true, byte counts equal to the API `size`                                                                                                                                                                               |
| Downloaded artifacts pass the outside battery                                                                                                                | badging `205`/`0.2.5` on both; `zipalign -c -P 16 4` OK on both; ABI gate green on four ABIs (universal) and exactly `arm64-v8a` (`--expect`); signer `f8dcb663…` on both                                                                            |
| Tag mirrored to GitHub                                                                                                                                       | `git ls-remote --tags github 'v0.2.5'` → `refs/tags/v0.2.5`                                                                                                                                                                                          |
| `version.txt` → 0.2.6 (post-publish)                                                                                                                         | So the next build can never be mistaken for the published one                                                                                                                                                                                        |
| AGENTS updated with the release ledger                                                                                                                       | v0.2.1–v0.2.5 proven, 0.2.5 two-artifact sizes + digests, the `work/release/<version>/` preservation rule and why (AGP deletes stray outputs)                                                                                                        |
| FEATURES gap cell refreshed                                                                                                                                  | The arm64 row no longer claims "the publish arm has never run"                                                                                                                                                                                       |
| Struck the two report items this session resolved                                                                                                            | `--post-publish` advice (done) and the arm64 publish-arm exercise (verified live)                                                                                                                                                                    |
| Composite gate green on the pre-release tree and the post-docs tree                                                                                          | `eff6b1c`, then `7428dae`; stamp committed at `b238923`                                                                                                                                                                                              |
| Docs gates green (ten gates)                                                                                                                                 | After the strike + formatting, and again after the archive sweep                                                                                                                                                                                     |
| Both remotes pushed, mirror proven                                                                                                                           | `4343aec..b238923` on origin and github; `mirror OK: github/main == origin/main (b238923)`                                                                                                                                                           |
| Cadence ritual done: the previous report archived                                                                                                            | `docs-gates archive . --apply` moved `2026-12-02_15-35` into `docs/status/archived/` with the Live-remainder banner after its 48 live §f items were struck as routed; the live index was regenerated (15 unarchived, threshold 15)                   |

## b) PARTIALLY DONE

| Item                  | What exists                                                                              | What is missing                                                                                        |
| --------------------- | ---------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------ |
| The arm64-v8a variant | Build filter, CI steps, release flag, `--expect` gate, a PUBLISHED signed artifact       | It has never launched; CI has never executed its steps; Obtainium's choice with two assets is untested |
| The update path       | A live release the forge API serves; both assets downloadable anonymously                | The phone has taken no prompt since 0.2.1; the Obtainium half stays unproven                           |
| Release documentation | AGENTS, FEATURES, CHANGELOG all name the variant, flag, gates and sizes                  | README (the owner-facing doc) still describes a single APK                                             |
| The release lane      | Gate, sign, tag, publish, digest block, `--arm64`, post-publish bump, outside-verifiable | No automated outside battery, no train step, no unit pin on the exit status                            |
| Build-output hygiene  | `release.sh` preserves and stages the universal artifact correctly                       | `app/build/outputs/apk/release/app-release.apk` still changes meaning with `-Pwebphone.abi`            |

## c) NOT STARTED

1. Emulator train on the shipped 0.2.5 (either artifact).
2. A first boot of the arm64-v8a APK anywhere.
3. `scripts/ci-rehearsal.sh` end to end — it is the only executor of the new
   CI steps while Actions billing is broken.
4. BuildFlow composite (`buildflow --fix --build-mode=full`) on this tree.
5. `scripts/release-verify.sh` (scripting the battery run by hand here).
6. README documentation of the two artifacts and the Obtainium filter.
7. Setting and verifying the per-app APK filter on the phone.
8. First CI evidence after the billing fix.

## d) TOTALLY FUCKED UP

1. **The 0.2.5 lane shipped a latent data-destruction bug.** `stage()` copied
   the preserved universal APK into the same directory the next variant
   repackages, and AGP deleted it, so the first real cut aborted after a full
   gate. It was found by running the lane, not by reading it. Fixed `4343aec`.
2. **A published release with no device proof.** Both artifacts are
   byte-verified and signer-verified, but neither has ever executed. Calling
   0.2.5 "shipped" is honest about the forge and silent about the phone.
3. **An untested behavioural claim inside the release body.** "Obtainium and
   Android install the universal APK unless the per-app APK filter names
   `arm64-v8a`" is design intent; nothing in this repo proves it.
4. **Formatting fought back three times.** A struck item inside an ordered
   list is renumbered/absorbed by dprint; the first attempts produced a
   mangled line and a merged paragraph. Not a data loss, but a visible
   low-quality artifact in a report that claims care.

## e) WHAT WE SHOULD IMPROVE

1. **A release is not done until the artifact boots.** Make the train a lane
   step, or at minimum a mandatory post-publish action recorded in the stamp.
2. **Docs in the tagged tree.** Put the release-facts edits in the same commit
   that `release.sh` tags (the lane commits `version.txt` only today).
3. **Artifact paths that cannot lie.** `app-release.apk` should never be two
   different builds depending on the last command.
4. **Claims in published bodies need a test or a caveat.** The digest block is
   a model; the Obtainium sentence should be labelled an assumption until
   proven.
5. **The outside battery as code.** Anything run twice by hand becomes a
   script with a self-test.
6. **AGENTS as the release ledger.** Sizes, digests and proof status per
   release, in one paragraph, carried forward each cut.
7. **Stop hand-editing list-shaped reports.** Use the docs-health annotate
   writer; the tool and the gate agree on markers, my hands did not.

## f) Next (ranked, up to 25)

| #  | Task                                                                                                                                 | Home                                                                                                                                                                                                                |
| -- | ------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1  | Run `emulator-train.sh --release` against the DOWNLOADED 0.2.5 APK, so the published bytes are what boots                            | TODO_LIST "Release smoke as a release-lane step: run `scripts/emulator-train.sh --release` against the just-signed APK so the shipped artifact has device proof in the same command"                                |
| 2  | Boot the arm64-v8a APK once: the variant has never executed anywhere                                                                 | TODO_LIST "Boot the arm64-v8a artifact once (it has never executed anywhere)"                                                                                                                                       |
| 3  | Prove Obtainium's pick with two assets present, then set the per-app APK filter on the phone                                         | TODO_LIST "Connect the phone to Obtainium (repo is PUBLIC since 2026-11-11, so the forge token is optional now"                                                                                                     |
| 4  | Write `release-verify.sh`: script the anonymous download and the digest, badging, zipalign, ABI and signer battery run by hand today | TODO_LIST "`scripts/release-verify.sh`: script the outside-in release battery (anonymous download, byte-identical sha256, both version fields, 16 KB alignment, ABI completeness, signer equality, digest-vs-body)" |
| 5  | Give the restricted build a distinct output path                                                                                     | TODO_LIST "Name the restricted APK distinctly in the build dir: a `-Pwebphone.abi` build overwrites `app-release.apk`"                                                                                              |
| 6  | Make the two-asset cut the default instead of a flag                                                                                 | TODO_LIST "Make `--arm64` the release default (publish both assets every cut) unless the owner says the flag stays opt-in"                                                                                          |
| 7  | Document the two artifacts and the filter in the README                                                                              | TODO_LIST "README: document the two artifacts and Obtainium's per-app APK filter so a phone owner can pick the 13.5 MiB build deliberately"                                                                         |
| 8  | Run `ci-rehearsal.sh` end to end: the arm64 CI steps have never executed anywhere                                                    | TODO_LIST "Gate step 10: run `scripts/ci-rehearsal.sh` after any `ci.yml` edit — the clean-clone rehearsal is the only thing that executes the workflow's steps"                                                    |
| 9  | First CI evidence once billing is fixed                                                                                              | TODO_LIST "First CI evidence: after the billing fix (M003), force one `workflow_dispatch` run and archive its"                                                                                                      |
| 10 | Run the composite buildflow full pass on this tree                                                                                   | TODO_LIST "Run `buildflow --fix --build-mode=full` on the 0.2.4 tree (the last composite run predates the release)"                                                                                                 |
| 11 | Pin the release lane's exit status with a unit test for exit 0 with and without `--post-publish`                                     | TODO_LIST "Unit pin for `scripts/release.sh` exit 0 with and without `--post-publish`"                                                                                                                              |
| 12 | Land release-facts doc edits in the commit the tag names                                                                             | TODO_LIST "Release docs land in the tagged tree: commit AGENTS/FEATURES release facts before `release.sh` tags"                                                                                                     |
| 13 | Label the release body's Obtainium asset-choice sentence as unproven (or prove it)                                                   | TODO_LIST "Label the release body's Obtainium asset-choice sentence as unproven (or prove it)"                                                                                                                      |
| 14 | Regenerate the live index by script rather than by hand                                                                              | TODO_LIST "Regenerate `docs/status/README.md`'s live-reports index from the directory"                                                                                                                              |
| 15 | Add a pre-commit dprint guard for markdown so an unformatted blob cannot enter history again                                         | TODO_LIST "Pre-commit dprint guard for `.md`: `a019542` (auto-commit) carried a FEATURES.md that `dprint check` reformats"                                                                                          |
| 16 | Record the dprint ordered-list renumbering hazard in AGENTS: a struck item must live outside a numbered list                         | TODO_LIST "AGENTS: the dprint ordered-list renumbering hazard (a struck item must live outside a numbered list)"                                                                                                    |
| 17 | Keep the release epilogue honest as the lane grows                                                                                   | TODO_LIST "Release epilogue: drop the read-only-token wording (both remotes are PUBLIC since 2026-11-11) and say what the phone still needs"                                                                        |
| 18 | Assert the app pid and archive the full logcat in the train                                                                          | TODO_LIST "Train evidence: assert the app pid after launch and archive the FULL logcat buffer, not a 200-line grep that prints nothing on success"                                                                  |
| 19 | Owner: fix the GitHub Actions billing so CI can finally execute                                                                      | TODO_LIST "Owner: fix GitHub Actions billing (failed payment / spending limit)"                                                                                                                                     |
| 20 | Owner: back up the release keystore and prove the backup restores                                                                    | TODO_LIST "Owner: back up `~/.config/webphone-android/release.keystore` + `release.properties` and prove the"                                                                                                       |
| 21 | Owner decision: may a tooling-only release spend a version number                                                                    | TODO_LIST "Owner decision: may a tooling-only release spend a version number — 0.2.4 carried no app-code change and spent 204"                                                                                      |
| 22 | Annotate and archive the oldest live report, whose items are mostly superseded                                                       | TODO_LIST "Annotate + archive `2026-11-11_12-57` (74 bare rows) once its §f chain is fully represented"                                                                                                             |
| 23 | Push the docs-gates commits and tag the rerunHint fix                                                                                | TODO_LIST "docs-gates: commit + push + tag the `rerunHint` advisory fix"                                                                                                                                            |
| 24 | Bump the BuildFlow docs-gates provider afterwards                                                                                    | TODO_LIST "BuildFlow: bump the docs-gates provider dependency once the rerunHint fix is tagged"                                                                                                                     |
| 25 | Keep the mirror proven after each hand push                                                                                          | TODO_LIST "Push `main` to both remotes + `scripts/mirror-lag.sh` after the next hand commit"                                                                                                                        |

## g) Questions I cannot answer myself

1. **Is the two-asset model the steady state?** I can make `--arm64` the
   default, keep it a flag, or publish only one artifact per cut. The
   decision changes what every future release body looks like, and it is a
   product choice (do you want the phone to take the 13.5 MiB build by
   default, with the universal APK as the fallback?).
2. **Has Obtainium offered ANY prompt since 0.2.1?** The phone took 0.2.1 by
   adb and the update half has been unproven since. If a prompt has silently
   appeared (or failed), that single fact tells me whether the asset choice
   matters more than the filter.
3. **Should a release block on a device train?** I can wire the train into
   `release.sh` (publish after it passes) or run it as a mandatory step right
   after publishing. The first makes releases slower and provable; the second
   keeps the cut fast but can publish an artifact that never boots. Your call.
