<!-- ROADMAP.md — LONG-TERM direction and raw ideas. No bounded tasks (those go
     to TODO_LIST.md), no status indicators, no completed milestones. -->

# Roadmap

> Long-term direction and raw ideas. Items here are NOT actionable tasks.
> When an idea is refined into bounded work, it moves to TODO_LIST.md.

## Themes

### 1. Production calling polish

After the first device train validates the honesty-contract markers, harden
the call surfaces toward daily-driver quality.

Raw ideas:

- Bluetooth/watch answer-path edge cases through the Telecom integration
- Doze/battery-manager variance in the ntfy lane (accepted trade today;
  revisit if rings go missing in the field)
- Audio-focus and audio-routing polish on the WebRTC leg
- Telecom-owned audio routing on the API 34+ outbound path
  (`CallControl.requestCallEndpointChange`): evaluated 2026-11-25, NOT
  taken. The speaker is driven through `AudioManager` today and the
  `addCall` endpoint callbacks are no-ops; moving the route under
  Telecom cannot be verified on the JVM (Robolectric has no Telecom
  endpoint state). Trigger: a device report of the speaker or
  Bluetooth route disagreeing with the system call UI on API 34+
- Baseline profiles for startup + the call path (deferred 2026-10-25:
  measure a real device first — see Decisions)
- R8 full-mode sanity + baseline-profile check under AGP 9 (only
  mapping.txt existence is verified today; stretch, 2026-10-28)

### 2. Operator configuration

The origin is user-settable since 2026-10-24 (persisted in Settings,
`https://`-validated, live re-wire on save); the shipped default is the
operator's live stack. Ideas around going beyond typed configuration without
growing a second settings brain.

Raw ideas:

- Whether origin should be provisioned (QR/enrollment) instead of typed
- Multi-account / multi-line: does the single-call policy survive a second
  extension?

### 3. Distribution

Sideload is the lane (the favorable `USE_FULL_SCREEN_INTENT` default grant).
Settled 2026-10-28: releases are signed (dedicated key) and published to
Forgejo releases, which Obtainium on the phone turns into in-place
updates — no USB, no wireless debugging.

Raw ideas:

- Play Store, later, if ever — Play would re-audit the full-screen-intent
  grant; the sideload lane keeps it by default
- A public update endpoint: Obtainium only reaches the forge on the home
  LAN or the NetBird VPN (the forge's certificate comes from the internal
  dnsblockd CA, which Android apps do not trust — the per-app insecure
  toggle bridges it). A publicly-trusted vhost (or publishing the APK to
  the public stack origin) would make updates work on mobile data
- GitHub releases as a second mirror: `gh` is on the box but its token is
  currently invalid, and the mirror PAT lacks `workflow` scope — one
  Obtainium source is enough while the forge works
- Release-mode UX and endpoint (harvested 2026-11-27 from the 10-28
  release-lane report): the app version in Settings, a check-for-update
  deep link into Obtainium, Obtainium setup screenshots in the README,
  and a publicly-trusted forge endpoint (auth included) so updates work
  off the home LAN/VPN

### 4. Auth surface

The in-shell OIDC detour (ONE blessed authority at a time, emulator-proven
2026-10-27) is the shipped login path. Raw ideas about what could come
after it — none actionable today.

Raw ideas:

- OAuth outside the WebView — SHIPPED IN PART (0.2.3): the begin hop
  opens the system browser and a private-use return link lands back in
  the shell, so the IdP already gets its own hardened browser surface
  (no in-shell navigation policy to bend, no shared cookie jar). Reword
  the remainder to the verified-App-Link half: serve `assetlinks.json`
  from the stack so an `https://<origin>/auth/finish` return address can
  replace the custom scheme any app may claim (R18 + the passkey
  `get_login_creds` relation)
- A detour TTL: today the blessing dies on the next origin commit/start
  or an explicit retry-clear, so a stalled dance keeps it indefinitely —
  a time cap would bound a dance that never completes
- Multi-host IdP allowance: the single-authority policy hands off
  mid-dance if the login ever chains through a second host; whether any
  real IdP fan-out needs an allowance (and its shape) is undefined

### 5. Engineering practice

Repo-process ideas — none urgent, all cheap when they ripen.

Raw ideas:

- A `pre-<jump>` git tag before big migrations (bisect anchor — daemon
  commits make history dense; born from the 48-file ktlint blob)
- A quarterly toolchain-review cadence so the repo never again sits
  3 Kotlin minors behind (the 2026-10-28 jump closed a 2.1.0 → 2.4.21 gap)
- Forgejo-side CI: a `.forgejo/workflows` pipeline on the primary remote
  (the gogenfilter pilot pattern) — an execution home that does not
  depend on GitHub Actions billing
- Standing bare-row backlog sweep over the live status reports (~400
  rows at the 2026-11-11 measure), keeping the status-README
  archive-section count in sync as part of the ritual
- A `security.txt` once a real contact address exists (SECURITY.md is
  GitHub-advisory-only today)
- Architecture tests (ArchUnit vs Konsist) to enforce the prose-only
  conventions mechanically: singleton engines, `CallEngine` as the only
  call-state writer, `MainActivity` as the only VIEW entry. ArchUnit is
  mature, Konsist is still pre-1.0 — re-check both before adopting.
- A TODO↔plan coverage cross-check (diff every plan item against the
  TODO rows claiming it) so a "nothing dropped" claim is mechanical
  rather than a hand count. The plans are archived now, which is why
  this stays an idea: `scripts/evidence-lint.py` already verifies that
  every row's CITE resolves.

### 6. Wake-lane hardening (parking set)

The ring-or-silence plan's remaining 20% (P1–P7, 2026-11-10; P8–P9
shipped immediately as the request-building dedup and the
`assertNotNull` fix) — parked here with their triggers, not scheduled.

Raw ideas:

- Keep-alive alarm as a belt-and-braces lane restart (a battery-cost
  decision — trigger: rings go missing in Doze despite the lane)
- Ring-arrival counter, private log only (no telemetry by decision —
  trigger: a field "how often does this even fire" question)
- CallStyle shade on the API 31-33 direct-dial path (trigger: a
  platform train with a 31-33 device)
- Localization of the wake/session strings (trigger: a second locale
  wanting the shell)
- WakeLane history ring-buffer, last 5 transitions feeding the
  wake-off detail sheet (trigger: a diagnosed flap the pill alone
  could not explain)
- `NtfySubscriptionServiceTest` label rename to the new seam
  vocabulary (trigger: the next test touched in that file anyway)
- Pill tap-through to the dialer when wake is on (trigger: first
  UX pass on the pill; needs the detail sheet shipped first)

## Decisions

The made-in-head calls, written down (2026-10-25 sweep). Each carries its
revisit trigger — a decision without one is a grudge.

- **TLS is NOT pinned.** The stack is Caddy-fronted with Let's Encrypt
  certificates that rotate; SPKI pinning would brick every call at the
  next renewal. Trust = platform TLS store + HTTPS-only
  (`usesCleartextTraffic="false"`). Revisit only behind a long-lived
  internal CA.
- **API 31-33 outbound stays direct-dial, permanently.** `placeCall`
  is gone from the API 36 stubs and `addCall` needs 34+; there is no
  Telecom surface outbound below 34 until minSdk rises to 34. Not a
  gap — the honest degradation. Inbound is Telecom-integrated
  everywhere.
- **CallEndpoint-based speaker routing: NOT for v0.1.**
  `setCommunicationDevice` works on the supported range today; the
  CallEndpoint shape aligns with `addCall` but only exists on 34+.
  Revisit when minSdk reaches 34.
- **WorkManager as ntfy reconnect fallback: REJECTED.** Its minimum
  cadence is 15 minutes — that defeats a push socket, which is the
  entire lane. The real fix shipped: sticky FGS + the battery
  exemption ask. Revisit only if OEM task-killers defeat the FGS in
  the field.
- **Crash reporting: NONE by policy.** A personal stack with one
  operator; logcat + `adb bugreport` + the train scripts are the
  pipeline. Revisit ACRA (self-hosted) if daily-driver failures become
  untraceable.
- **Emulator snapshots: OFF (`-no-snapshot`).** Determinism over boot
  time — a train must prove the cold path a real user gets. Revisit
  if train boot time becomes a real tax.
- **WebView stance:** Safe Browsing stays default-on (the island is
  the only content and it is trusted, but the cost of the default is
  zero); user-agent stays WebView-default (no spoofing — the island
  knows its own shell); pinch-zoom stays enabled (accessibility over
  app-look); API 31-32 keeps the web app's own theme toggle as the
  dark-mode fallback (algorithmic darkening needs 33+).
- **Kotlin linter: ktlint (since 2026-10-28).** Official style via the
  root `.editorconfig`, plugin 14.2.0, CI-gated; `ktlintFormat` fixes
  mechanically. This supersedes the earlier "none for v0.1,
  review-enforced" stance — the toolchain jump made a mechanical gate
  cheap, and the AGP 9 migration itself argued for a codified style.
  detekt stays REJECTED (stalled at 1.23.8 since 2025-02; KGP 2.4
  compat risk) — re-evaluate when detekt 2.x stabilizes.
- **Jetpack Compose: NOT now.** The app is a WebView shell with three
  small programmatic screens (`CallActivity`, `DialpadActivity`, the
  shell chrome); Compose adds a runtime dependency, a compiler plugin,
  and a rewrite for zero user value at v0.1. The DEFAULT for any NEW
  native surface is Compose (BOM 2026.09.00 +
  `org.jetbrains.kotlin.plugin.compose` — the built-in Kotlin setup
  makes the compose compiler plugin a one-liner); the existing screens
  stay views until a rewrite earns its keep.
- **values-de (German strings): not now.** The UI is English-only;
  strings are already extractor-safe (positional args, no string
  concatenation in layouts). Revisit when there is a second user who
  wants it.
- **Dependency version drift is visible, not fatal (2026-11-25).**
  Android Lint's four drift checks are informational; the gate prints
  them as a version-lag report (`scripts/lint-lag-report.py`) and stays
  green. Dependabot has never opened a PR here, so the report is the
  live signal. Revisit if drift is ignored for two quarters or an
  owner wants it fatal.
- **Konsist is rejected (2026-11-25).** Latest is `1.0.0-beta.1`; the
  one rule this repo wanted (tests never reach a wired path without
  their seam) ships as a dependency-free source guard,
  `TestHermeticityGuardTest`. Revisit at a stable 1.0 and a second
  rule worth a dependency.

## Open questions

Unresolved questions route here until an answer turns them into bounded work
(TODO_LIST) or non-goals.

- **Release gate: device proof first?** 0.2.1-0.2.3 all shipped on a green
  local gate with no device proof (the train that would give one needs the
  live stack). Keep shipping on the gate alone, or make a device proof a
  precondition for the next release tag?
- **Speaker default (2026-11-25):** the loudspeaker is no longer forced
  on for calls; audio follows the platform default route. Keep that, or
  force speaker on for the first calls until the device train confirms
  the earpiece route is audible on the Edge 60?
- **targetSdk 37:** the toolchain compiles against 37 and lint's
  `OldTargetApi` is informational on purpose. Move targetSdk to 37
  before or after the API 37 emulator train?
- **Live-stack access (the device-train blocker):** which test extension
  (+ account, if login needs one) may the app use against the operator's
  stack, and is the stack reachable? Everything self-serve is done.
- **Logout semantics (drives the deregistration design):** when a user logs
  out on the island, does the server KEEP the `/api/push-devices` rows (the
  native side must deregister BEFORE the cookie dies → JS bridge needed), or
  PURGE them (the shipped cookie-poll watcher suffices)?
- **One agent session per checkout (2026-11-28):** the auto-commit daemon
  commits whatever is on disk, so two agent sessions in one checkout fold
  half-written files into each other's green trees (seen 2026-11-27: a
  broken test source and an unformatted table from the second session).
  Rule going forward, or a worktree per session?
- **Icon parity:** the native launcher leads with the handset glyph; the PWA
  uses a link glyph. Keep them diverged, or adopt the handset in both (change
  both or neither)?
- **Visibility end-state:** both remotes are PRIVATE today; the sibling
  `webphone` repo is public and this README reads public-facing. Keep private
  until the honesty-contract markers clear, then flip the GitHub twin public
  — or stay private?
- **In-shell dialable links (R08):** should `tel:`/`callto:`/`sip:` links
  tapped INSIDE island pages route straight to the native dialer (no chooser
  bounce), or keep browser-parity hand-off? Product call — both defensible.
- **IdP cancel/error redirect target:** when the user cancels Pocket ID
  consent (or the IdP errors), where does the server land the callback —
  island root, a styled origin error page, or the IdP? The Android detour
  clears on ANY origin commit, so all three work; the on-device assertion
  depends on knowing the intended target (no explicit error-callback handler
  was found in `internal/sso/sso.go`).
- **crush-daily scheduler coexistence:** the scheduler dispatches
  autonomous gate runs on this repo; can it SKIP when a session is actively
  building (flock/lockfile or a repo-busy marker)? Its config lives outside
  the repo.
- **Concurrent-agent policy:** serialize sessions on this repo at the
  dispatcher, or keep parallel work with the merge-around protocol
  (freshness checks + hand-committed format passes)?
- **Auto-commit daemon policy (§g, asked 2026-10-28 twice):** the daemon
  blobbed agent work five times in one day; is the verified
  squash-into-one-hand-commit remedy + a faster hand-commit cadence the
  accepted steady state, or should the daemon be disabled/paced for this
  repo (a SystemNix knob) while agent sessions run?
- **Release-first for v0.2.0 (§g):** `version.txt` claims 0.2.0 while the
  release lane is unpublished — cut v0.2.0 NOW via `scripts/release.sh`
  (needs the Forgejo token, M032/M033) so Obtainium's first update cycle
  starts from a real baseline, or let more work pile onto 0.2.0 first?
  Also gates the honest rewrite of the "v0.1 scaffold" status line.
- **M050's Android end-state (§g):** when the consent Cancel fires and
  the IdP errors back to the origin, the shell currently commits the
  origin, clears the detour, and renders the IdP's error page in-shell.
  Keep that, or auto-retry / return to the island home instead? Decides
  whether M050 is a verification pass or a design change. (Server-side
  twin: the IdP cancel/error redirect-target question above.)

- **Release automation:** should `scripts/release.sh` auto-bump and
  auto-cut the CHANGELOG after a publish (no hand step left to forget),
  or stay explicit so a human reads each release?
- **Task vocabulary:** do J-/M-IDs (the archived plans' labels) become
  the canonical task vocabulary for TODO rows, CHANGELOG entries and
  reports, or keep prose rows that cite IDs only as evidence?
- **CHANGELOG for CI-only bumps:** do dependency bumps that Dependabot
  or an agent makes get a CHANGELOG line, or stay commit-only?

## Non-goals

- **Multi-call:** single-call by product decision — a personal extension
  line; a second call waits, it never silently replaces.
- **Web-only call UI regression:** the platform decision moved the call
  contract into Kotlin because the browser cannot ring a closed app; do not
  move signaling/audio back into the WebView.
- **A second login surface:** the island login is the ONE login surface; the
  shell never grows its own login form.
- **Hard Google dependency:** the ntfy lane must keep working with zero
  Google dependencies; FCM is an additive lane, never a requirement.
- **Version-catalog update plugin: evaluated, NOT adopted (M042,
  2026-10-28).** Dependabot already owns the bump cadence and the audit
  confirmed all 14 `libs.*` aliases map cleanly (J12, `fec6741`); a
  third-party update plugin would duplicate that for one catalog file.
  Revisit only if Dependabot's PRs start missing catalog entries.
