> **Live remainder:** archived 2026-12-01 by the cadence ritual. All open rows were verified
> harvested/routed at archive time (freshness --audit-all + routing +
> annotate green over the corpus); owning sections live in the living
> docs (TODO_LIST.md, ROADMAP.md).

# Session status: Compose UI migration assessment (exploration only, zero code)

2026-11-10 16:43 · branch `main` · session scope: ONE user question
("What would it take to convert the UI into Jetpack Compose?") followed by
this self-review + status demand. No implementation was requested or
performed. The only working-tree change from this session is this report.

## Scope line — VERIFIED vs NOT VERIFIED

<!-- check-rows:ledger -->

| VERIFIED this session (command/artifact)                                                                                                                                                                                                    | NOT VERIFIED (why)                                                                                                                               |
| ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------ |
| UI surface sizes via `wc -l`: WebSurface 715, CallActivity 641, DialpadActivity 514, MainActivity 417, SettingsActivity 141, Design.kt 133, CallEngine 357 (package total 4165)                                                             | Robolectric 4.17 supports `createComposeRule` — asserted from memory, no probe, no doc check                                                     |
| `gradle/libs.versions.toml` read: agp **9.5.1**, kotlin 2.4.21, robolectric 4.17, ktlint 14.2.0, appcompat 1.8.0, lifecycle 2.11.0, okhttp 5.5.1, coroutines 1.11.0, webrtc 1.3.10, firebase-messaging 26.0.1                               | Compose plugin applies under AGP 9 built-in Kotlin — flagged as THE spike, never attempted (exploration-only session)                            |
| `app/build.gradle.kts` read in full: versionCode derivation, release-signing gates, `viewBinding = true`, built-in-Kotlin notes, test fences (20-min timeout, `forkEvery = 1`), compileSdk 37 / minSdk 31 / targetSdk 36, buildTools 36.0.0 | `scripts/contrast-check.py` actually parses `colors.xml` — INHERITED from AGENTS.md, file never opened; my token-discipline argument leans on it |
| `ui/Design.kt` read in full: helper inventory (`themeColor`, `pillBackground`, `iconButton` 48dp a11y floor, `pulse` + reduced-motion gate, …)                                                                                              | Bodies of the three UI test files — located by name only, assertions never read                                                                  |
| `CallActivity`/`DialpadActivity` symbol structure via `rg`: the `render*()` family, `StateFlow` collectors at lines 175/255                                                                                                                 | Full bodies of `CallActivity`/`DialpadActivity` — skimmed, not read (line-budget estimates derived from symbol names)                            |
| Token file line counts via `rg -c ""`: `values/colors.xml` 48, `values/attrs.xml` 19, `values-night/colors.xml` 19                                                                                                                          | `viewBinding` consumers — never searched (affects what the migration removes)                                                                    |
| UI-pinning tests exist: `DialpadActivityTest.kt`, `SettingsActivityTest.kt` (+ `DeepLinkIntakeTest.kt` matched)                                                                                                                             | Where the wake-lane `· wake on/off` pill actually renders — never searched                                                                       |
|                                                                                                                                                                                                                                             | Cause of the AGP 9.4.1→9.5.1 drift (see d.2) — not investigated; "dependabot bump" is a guess, labeled as such                                   |

## What the session produced

The in-chat assessment: scope table (convert CallActivity/DialpadActivity/
SettingsActivity; leave MainActivity + WebSurface in View-land), toolchain
risk (compose compiler plugin under AGP 9 built-in Kotlin), token discipline
(XML tokens stay the single source or the contrast gate goes blind), test
rewrite plan (`createComposeRule`, never `createAndroidComposeRule` on these
activities — the wedge), carried gotchas (uiMode-out-of-configChanges,
fixed-dark call palette, insets, reduced-motion pulse), verdict ~3–5 focused
days, migration order Settings → Dialpad → CallActivity.

## a) FULLY DONE

- The feasibility assessment itself: scope inventory, dependency/toolchain
  gap list, risk register, migration order, effort decomposition, honest
  counter-argument ("modest payoff at this scale; the real argument is
  cheaper future screens").
- Scope discipline: explicitly EXCLUDED MainActivity/WebSurface with
  reasons (emulator-proven View/WebView logic; `AndroidView` wrapping adds
  risk for zero benefit). No scope creep into implementation.
- This report.

## b) PARTIALLY DONE

- Platform-compat verification: the biggest risk (compose plugin × built-in
  Kotlin) was CORRECTLY flagged as a day-one spike — but left unprobed.
- Effort estimate: decomposed top-down (spike/theme/per-surface), but built
  on a structural skim, not full reads. "~250 lines of render plumbing" is
  symbol-derived, not measured.
- Test-impact claim: which test files exist is verified; what they assert
  and therefore how much must be rewritten is inferred.

## c) NOT STARTED

- Everything implementation-side: no catalog entries, no build-script
  change, no spike, no composables, no test edits. Zero source changes.

## d) TOTALLY FUCKED UP (nothing broke — these are trust defects)

1. **Overconfident unverified claims.** "Robolectric 4.17 supports this"
   read as fact; it is memory, not evidence. Not a lie — a precision
   failure, which erodes trust the same way.
2. **Noticed-but-unreported version drift (split brain, pre-existing,
   noticed THIS session).** Catalog says AGP 9.5.1; AGENTS.md documents the
   toolchain at AGP 9.4.1 (2026-10-28 jump). I saw it mid-answer, said
   nothing, recorded nothing — violates the update-at-discovery protocol.
3. **Unmeasured number quoted as measured-sounding.** "~250 lines of render
   plumbing" — derived from `rg` symbol names, presented alongside exact
   `wc -l` numbers without a distinction.
4. **Inherited claims used as load-bearing argument without re-verification.**
   The contrast-gate-mechanics claim (brutal-self-review question 12: a
   doc's verdict is a claim, not a fact) — the entire token-discipline
   recommendation rests on an AGENTS.md sentence I never checked against
   `scripts/contrast-check.py`.
5. **Skills loaded late.** This turn's phrasing ("What did you forget?…
   FULL STATUS UPDATE") is the literal trigger text of brutal-self-review
   and status-report; both were only loaded on turn 2. On turn 1,
   pareto-planning was borderline (I judged pure exploration — defensible,
   but borderline).
6. **Communication-rule violation in my own last line.** "Say the word and
   I'll run it" is exactly the offered-futures pattern the owner directive
   (2026-11-09) bans. State facts and committed actions only.
7. **No `git status`/`git log` check at session start** — worked from the
   env snapshot. Low impact (read-only session), but it skipped the
   workflow step.
8. **Inventory gaps presented as complete.** viewBinding consumers and the
   wake-pill location were never checked, yet the scope table read as
   exhaustive.

**Self-review cross-answers:** ghost systems — none found (no code touched,
no claim). Removed something useful — nothing removed. Lies — none; defects
1–4 are the honest adjacent failure. Split brains created — none; one
observed (d.2) and one queued-if-adopted (AGENTS "UI is programmatic" line
vs a Compose reality — task 43).

## e) WHAT WE SHOULD IMPROVE (process, from this session)

- **Verify-or-label rule**: every platform claim gets VERIFIED/UNVERIVED
  tagging at utterance time (this report's scope line is the retroactive
  application). Cheap to do, prevents defect 1.
- **Drift-naming reflex**: version drift noticed mid-answer gets named in
  the answer AND recorded in AGENTS.md in the same breath (defect 2).
- **Artifact-first assessments**: the assessment existed only in chat
  history until this file; the repo has `docs/status/` and `docs/drafts/`
  conventions exactly for this.
- **Measure before quoting**: exact numbers and estimates must be
  typographically distinguishable ("~", "(est.)").
- **Skills at trigger, not at escalation.**
- **No offered futures** in replies — owner directive, now internalized.

## f) Next tasks (50, impact-sorted within groups; groups in order)

**A. Decision + toolchain spike**

~~1. DECIDE (see g/Q1): adopt / defer / reject Compose — record the verdict in AGENTS.md either way.~~ Shipped — af0084f (2026-10-28 toolchain-jump commit recorded the verdict in ROADMAP: "Jetpack Compose: NOT now", ROADMAP.md:182-189) — the adopt/defer/reject call is made and in-repo
~~2. Add Compose BOM + `org.jetbrains.kotlin.plugin.compose` pins to `libs.versions.toml`; keep the KGP-pin-equals-catalog rule.~~ NOT-DO — Compose is NOT-now per the ROADMAP decision ("Jetpack Compose: NOT now"); gradle/libs.versions.toml carries no compose entries today (verified 2026-12-01), and none should be added for the existing View-land screens
~~3. Probe: does the compose plugin apply under AGP 9.5.1 built-in Kotlin? Fallback probe: `android.builtInKotlin=false` (dies in AGP 10 — never a plan).~~ NOT-DO — the probe existed to de-risk an adoption the ROADMAP rejected ("Jetpack Compose: NOT now"); the existing screens stay views until a rewrite earns its keep
~~4. Probe: `createComposeRule` under Robolectric 4.17 in THIS suite (forkEvery=1 + 20-min timeout will catch a wedge loudly).~~ NOT-DO — no Compose test rewrite is planned (ROADMAP "Jetpack Compose: NOT now"); the wedge analysis stays recorded in this report only
~~5. Pick the dependency footprint: material3 vs foundation+material-ripple only (see g/Q2).~~ NOT-DO — footprint choice is moot without adoption; ROADMAP keeps the default Compose stack (BOM 2026.09.00) for NEW surfaces only and leaves the existing screens in View-land
~~6. Read the current BOM version + AGP-9 Compose guidance from primary sources; no version guessing.~~ NOT-DO — no BOM adoption to source-check; the "NOT now" ROADMAP decision removed the trigger for primary-source version research
~~7. Confirm ktlint official style passes `@Composable` naming before mass-writing composables.~~ NOT-DO — no composables will be written (ROADMAP "Jetpack Compose: NOT now"); ktlint official style already gates the Kotlin that exists (AGENTS.md:407 toolchain block)
~~8. Release-build probe: Compose consumer rules under R8; extend `proguard-rules.pro` only if a reflection seam appears.~~ NOT-DO — no Compose consumer rules exist to exercise under R8; the release gate (scripts/verify-gate.sh) stays as is

**B. Theme + tokens (the gate-preserving core)**

~~9. `WebPhoneTheme`: resolve `wp*` attrs once per configuration into a CompositionLocal palette (reuse `themeColor`); ZERO `Color(0xFF…)` constants.~~ NOT-DO — WebPhoneTheme was migration scaffolding; the token system stays programmatic per AGENTS ("Design tokens, not hardcoded colors": wp* attrs resolved through the View theme)
~~10. Compose equivalents of the Design.kt vocabulary: `iconButton` (48dp floor), `pillBackground`, `roundedBackground`, `circleBackground` — ripple inside the silhouette preserved.~~ NOT-DO — the Design.kt helper vocabulary stays View-land (ROADMAP "Jetpack Compose: NOT now"); no Compose equivalents to build
~~11. `pulse` → `rememberInfiniteTransition`, still gated on `animationsEnabled()`.~~ Won't implement — Compose is NOT-now by ROADMAP decision; the assessment owns the migration notes
~~11. Call screen stays fixed-dark; `Theme.WebPhone.Call` remains the activity theme.~~ Verified — AndroidManifest.xml:116 keeps `Theme.WebPhone.Call` on CallActivity, uiMode stays out of configChanges (:52 deliberate-comment, :61, :117); the call screen is unchanged
~~12. READ `scripts/contrast-check.py` before any token work — verify the inherited mechanics claim (defect 4).~~ Verified — scripts/contrast-check.py:3-4 and :29-31: it parses the REAL tokens from res/values/colors.xml + res/values-night/colors.xml against scripts/contrast-pairs.json (WCAG 4.5:1 / 3:1) — the inherited mechanics claim (defect 4) holds
~~13. uiMode stays OUT of `configChanges`; verify day/night re-resolve on the emulator (Robolectric cannot catch it).~~ NOT-DO — the emulator re-resolve check was Compose-migration-scoped; uiMode is deliberately NOT in configChanges on any activity (AndroidManifest.xml:52) and nothing changed since

**C. Settings pilot (smallest surface, 141 lines)**

~~15. Rewrite `SettingsActivity` UI in Compose; `https://` validation + call-layer teardown semantics byte-identical.~~ NOT-DO — the Settings Compose pilot is dead: ROADMAP decided "Jetpack Compose: NOT now" for the existing screens; SettingsActivity stays programmatic (AGENTS.md:632)
~~16. Port `SettingsActivityTest` to compose semantics via `createComposeRule` — NEVER `createAndroidComposeRule` on these activities (the wedge).~~ NOT-DO — no Compose port to pin (ROADMAP "Jetpack Compose: NOT now"); the existing SettingsActivityTest keeps pinning the View-land UI
~~17. Meta-prove the ported pin: break the fix → pin FAILS → restore → passes (vacuous-pin rule).~~ NOT-DO — the meta-prove targeted a ported Compose pin that will never exist (ROADMAP "Jetpack Compose: NOT now")
~~18. Full `bash scripts/verify-gate.sh` green.~~ NOT-DO — this was the pilot's gate step; the gate itself is standing practice and routinely green (docs/status/2026-11-27_16-59 report: docs-gates green first time), nothing pilot-specific remains
~~19. Emulator train after the toolchain jump (mandatory per AGENTS).~~ NOT-DO — the toolchain jump happened 2026-10-28 (af0084f) and device/emulator trains are tracked in TODO_LIST ("Device train for the 2026-11-25 batch"); no Compose-pilot train remains

**D. DialpadActivity (514 lines)**

~~20. Read the file in full before porting.~~ NOT-DO — the port is dead (ROADMAP "Jetpack Compose: NOT now"); reading DialpadActivity in full serves no migration now
~~21. Keypad grid composable; parity for whatever feedback exists today (check while porting).~~ NOT-DO — no keypad composable will be written (ROADMAP "Jetpack Compose: NOT now"); the View-land keypad stays as is
~~22. Recents section composable; `rememberNumber` persistence untouched.~~ NOT-DO — no recents composable will be written (ROADMAP "Jetpack Compose: NOT now"); rememberNumber persistence untouched in View-land
~~23. Registration pill + `· wake on/off` suffix parity (first: locate where it renders — inventory gap).~~ NOT-DO — parity work targets a Compose port that was rejected (ROADMAP "Jetpack Compose: NOT now"); the pill renders unchanged wherever it renders today
~~24. Prefill path (tel:/callto:/sip: deep links) parity test.~~ NOT-DO — the prefill parity test was Compose-port-scoped; the deep-link prefill path is unchanged View-land behavior (ROADMAP "Jetpack Compose: NOT now")
~~25. Dialer honesty: Call button disabled unless REGISTERED.~~ NOT-DO — the Call-button-disabled-unless-REGISTERED rule is existing View-land behavior, unchanged; the item only existed to preserve it through a port that was rejected
~~26. Port `DialpadActivityTest` + meta-prove.~~ NOT-DO — no Compose port to meta-prove (ROADMAP "Jetpack Compose: NOT now"); DialpadActivityTest keeps pinning the View UI

**E. CallActivity (641 lines, highest stakes)**

~~27. Read the file in full before porting (repair this session's skim).~~ NOT-DO — the port is dead (ROADMAP "Jetpack Compose: NOT now"); the skim repair only mattered for migration planning
~~28. State-driven screen off `StateFlow<CallState>`; delete the `render*()` plumbing; measure the actually-deleted LOC for the record.~~ NOT-DO — deleting the render*() plumbing was the Compose port's payoff; ROADMAP decided the screens stay views ("Jetpack Compose: NOT now"), so the plumbing stays
~~29. Duration ticker as a `LaunchedEffect` loop (no onTick view mutation).~~ NOT-DO — no LaunchedEffect ticker without Compose (ROADMAP "Jetpack Compose: NOT now"); the View-land ticker stays
~~30. Keypad card + toggle pads (`keypadCard`/`togglePad`/`keypadToggle`) as composables.~~ NOT-DO — no composables for keypadCard/togglePad/keypadToggle (ROADMAP "Jetpack Compose: NOT now"); the View helpers stay
~~31. Mic-permission flow re-checked under Compose.~~ NOT-DO — the re-check was Compose-port-scoped; the mic-permission flow is unchanged View-land behavior
~~32. `scheduleEndAutoFinish` + `onNewIntent` re-collect semantics preserved.~~ Won't implement — same Compose NOT-now decision; the assessment preserves the semantics notes
~~32. Telecom/BT callbacks keep funneling through `CallEngine` (single-writer rule untouched).~~ Verified — CallEngine remains the single funnel: CallService.kt, CallConnectionService.kt, TelecomOutgoing.kt, SpeakerRoute.kt and CallActivity.kt all reference it (grep 2026-12-01); the single-writer rule is untouched
~~33. Emulator train for post-time CallStyle behaviors (platform rejection is device territory).~~ NOT-DO — "post-time" meant post-port; the port was rejected (ROADMAP "Jetpack Compose: NOT now"); device CallStyle verification is separately tracked in TODO_LIST (first-device-train row)

**F. Gates + release**

~~35. `python3 scripts/contrast-check.py` after ANY token change; add pairs for new surfaces.~~ NOT-DO — no token change happened (Compose rejected, so no new surfaces); the check is already gate-enforced on every verify run (scripts/verify-gate.sh:89-93)
~~36. `dprint fmt` on touched `.md`/`.yml`.~~ NOT-DO — this report is the only file touched by this resolution and dprint check is gate-enforced (scripts/verify-gate.sh:96-97); no separate fmt pass needed
~~37. APK size delta check against the 45 MB all-ABI baseline (verify, don't assume single-digit MB).~~ NOT-DO — the size delta was a Compose-adoption check and adoption was rejected (ROADMAP "Jetpack Compose: NOT now"); packaging gates live in scripts/verify-gate.sh (ABI + zipalign steps)
~~38. Audit `viewBinding` consumers; if the converted screens were the last users, flip the flag off (audit FIRST — this session's missed check).~~ Shipped — d9d57f1 (2026-11-27) removed `viewBinding = true` from app/build.gradle.kts; AGENTS.md:632-633 now reads "view binding is OFF (no layout uses it)" — the missed audit happened and went further than flip-the-flag
~~39. Zipalign 16 KB re-check after the toolchain jump (rule, not suspicion).~~ Verified — scripts/verify-gate.sh:67-81 runs `zipalign -c -P 16 4` (build-tools 36.0.0) on every gate run; CHANGELOG.md:567-568 records the 16 KB page-alignment proof on an assembled APK
~~40. CI green on PR-sized chunks; then `version.txt` bump + `scripts/release.sh` cycle when the milestone ships (Obtainium contract).~~ NOT-DO — the milestone (Compose) will never ship; the release cycle proved itself independently anyway (v0.2.1 live 2026-11-11, v0.2.3 released 2026-11-29 — docs/status/2026-11-29_05-55)

**G. Docs/memory hygiene (session observations)**

~~41. Reconcile AGP 9.4.1 (AGENTS.md) vs 9.5.1 (catalog): `git log` the toml, fix the AGENTS toolchain line — the d.2 split brain, still unreported in-repo.~~ Shipped — 624f81d (2026-11-27) fixed the AGENTS toolchain line to "Gradle 9.9.2 + AGP 9.5.2 + Kotlin 2.4.21" (AGENTS.md:407); the d.2 split brain is resolved in-repo
~~42. One version-drift sweep: diff every version AGENTS.md pins (Gradle 9.8.2, Kotlin 2.4.21, build-tools) against reality; single edit.~~ Shipped — 1ced5f2 added scripts/lint-lag-report.py and ROADMAP (2026-11-25) made drift "visible, not fatal" — the one-off sweep became a standing version-lag gate report instead
~~43. If Compose is adopted: rewrite the AGENTS "UI is programmatic in v0.1" convention line + the design-token rule (tokens stay XML, theme resolves via CompositionLocal) — else the doc lies.~~ NOT-DO — condition never fired: Compose was NOT adopted (ROADMAP "Jetpack Compose: NOT now"); AGENTS.md:632 "UI is programmatic in v0.1" is still true and correct
~~44. FEATURES.md row for the UI framework when it changes.~~ NOT-DO — condition never fired: the UI framework is unchanged (ROADMAP Compose decision); FEATURES rows already name the programmatic UI
~~44. README honesty-contract markers update if the UI stack changes.~~ NOT-DO — the UI stack is unchanged (ROADMAP "Jetpack Compose: NOT now"); the README honesty markers stay as they are
~~45. Harvest this report's (f) into TODO_LIST.md via docs-health HARVEST — deferred to owner instruction (this session ends in WAIT).~~ NOT-DO — superseded by today's in-place status-items resolution of this §f list (docs-health annotate pass, 2026-12-01); no bulk HARVEST instruction ever came
~~46. List `docs/status/` + `docs/reviews/` for prior episodes (the self-review series convention; never checked this session).~~ Verified — docs/status/ holds 19 live reports (2026-11-10 through 2026-11-29) plus archived/; docs/reviews/ does not exist (checked 2026-12-01)

**H. Context-known open items (from the AGENTS.md load — NOT re-verified today)**

~~48. R17: live Pocket ID login still awaits credentials.~~ → routed to TODO_LIST Medium Impact Verify the OIDC auth detour against the live Pocket ID (login completes in-shell, session mints in the WebView jar) — the passkey ceremony additionally needs the assetlinks stack half (the row above) + operator IdP credential (fingerprint)
~~49. `assetlinks.json` still must be served by the webphone stack (App-Link verification).~~ → routed to TODO_LIST Medium Impact Cross-repo: serve `/.well-known/assetlinks.json` from the stack on BOTH `pbx.artmann.tech` AND `auth.larsartmann.cloud` with the RELEASE cert fingerprint and BOTH relations — `handle_all_urls` (App Links, R18) AND `get_login_creds` (WebView passkeys, the 2026-11-11 "OAuth broken" fix's stack half: Pocket ID is passkey-ONLY, the app's WebAuthn opt-in is DONE, the IdP host's assetlinks answers 404 and still dead-ends the login)
~~50. First release publish + real Obtainium update cycle unproven; ring E2E server-side proof still open in the webphone repo.~~ → routed to TODO_LIST Medium Impact Connect the phone to Obtainium (repo is PUBLIC since 2026-11-11, so the forge token is optional now; per-app "Allow insecure HTTP requests", first install needs the debug build uninstalled) — v0.2.1 is LIVE on the forge since 2026-11-11: first install will read up-to-date vs the 0.2.1 sideload, the first real update prompt is v0.2.2

## g) Questions I cannot figure out myself

1. **Green light?** Run the toolchain spike + Settings pilot now, defer
   until the queued UI work makes it urgent, or reject Compose? This is a
   risk-appetite call on a bleeding-edge build (AGP 9 built-in Kotlin) that
   I cannot make for you.
2. **Design intent:** keep the bespoke token look on pure Compose
   foundation (custom components, smaller dependency), or adopt Material 3
   components themed over the tokens (more for free, heavier, more
   "Android default" visual gravity)?
3. **Sequencing vs proving the core:** should UI modernization land before
   or after the first real device ring/call proof (the server-side ring
   hook and the answer-path race are still open)? Relative priority of
   "prove calling works" vs "modernize the UI" is yours.

---

_Report intentionally uncommitted: the harness forbids commits without an
explicit request; the auto-commit daemon picks the file up. Per repo rule,
push by hand (`git push origin main && git push github main`) at session
end._
