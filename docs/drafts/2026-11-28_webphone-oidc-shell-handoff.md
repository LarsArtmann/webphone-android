<!-- contract note: the native-shell sign-in handoff, BOTH halves (webphone + webphone-android) -->

# Pocket ID sign-in natively: the shell handoff contract

Status: **both halves implemented**. Server: webphone `main` (`internal/sso/handoff`,
`internal/server/auth/sso_handoff.go`, `sso_api.go`). App: webphone-android
(`shell/SignInHandoff.kt`, `shell/SessionApi.kt`, `shell/WebSurface.kt`,
`shell/MainActivity.kt`), released in the app version that first carries it.
The live stack (`pbx.artmann.tech`) still has to be DEPLOYED from a webphone
build that includes the server half; until then its probe answers 404 and the
shell keeps the WebView lane by design. This note is the ONE table both halves
are tested against. It is not an issue to file: it is the cross-repo contract
record both repos' code cites.

| Half                       | Home                                                                                                                | Pinned by                                                                                                                                   |
| -------------------------- | ------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------- |
| wire names, return link    | webphone `internal/sso/handoff/handoff.go`                                                                          | `handoff_test.go`, the byte-pinned fixture `docs/contracts/wire/sso-handoff.json` (rendered by `webphone contracts`)                        |
| probe, redemption (HTTP)   | webphone `internal/server/auth/sso_handoff.go`                                                                      | `internal/server/sso_handoff_api_test.go`                                                                                                   |
| begin (shell form), bounce | webphone `internal/server/auth/sso_api.go` (`SSOBegin`, `SSOCallback`)                                              | `internal/server/sso_handoff_api_test.go`                                                                                                   |
| fixture rendering          | webphone `internal/sso/handoff/fixtures.go` + `internal/server/wirefixtures.go`                                     | `wirefixtures_test.go`, `handoff_test.go`, `sso_handoff_api_test.go` (the fixture's paths must answer on the real mux)                      |
| shell side                 | webphone-android `shell/SignInHandoff.kt`, `SessionApi.kt`, `WebSurface.kt`, `DeepLinkTarget.kt`, `MainActivity.kt` | `SignInHandoffTest`, `SessionApiHandoffTest`, `SignInLaneTest`, `WebSurfacePolicyTest`, `MainActivitySignInHandoffTest`, `WireContractTest` |
| deployment-level proof     | webphone-android `scripts/loopback-live-check.sh` + `wire/LoopbackLiveContractTest`                                 | a real webphone binary, a fake OIDC provider, the real parsers.                                                                             | NOT BUILT: `scripts/loopback-live-check.sh` today boots the server WITHOUT OIDC, so it proves no handoff hop. The handoff is proven on both sides only by the JVM and Go suites; the first device proof is the owner's real Pocket ID passkey (below) |

## Why a handoff at all

The island's Pocket ID login cannot complete inside the shell's WebView:
Pocket ID is passkey-only and accepts exactly its own App URL as a WebAuthn
origin (pocket-id/pocket-id#1845, closed NOT_PLANNED 2026-10-15), while a
WebView's FOR_APP WebAuthn signs with the APP's origin. The system browser
can, because a browser's WebAuthn origin IS the web origin. But the browser
then holds the finished sign-in in ITS cookie jar, where the shell cannot
read it. The handoff carries the sign-in across.

The long WHY lives in the two package docs (webphone `handoff.go`, the app's
`SignInHandoff`); this note is the wire.

## The wire

Every hop is a GET. Three secrets ride it: the **nonce** (`app_state`), the
**proof**, and the **ticket**. All three share one shape,
`^[A-Za-z0-9_-]{16,128}$` (the shell mints each from 32 random bytes, which
is 43 unpadded base64url characters).

| Hop    | Who     | Request                                                                                                               | Good answer                                                                                                                       | Refusal                                                                                                            |
| ------ | ------- | --------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------ |
| probe  | shell   | `GET /api/auth/oauth2/shell`                                                                                          | `204`, `Cache-Control: no-store`                                                                                                  | the styled `404`: the OIDC seam is off, or the server predates the contract                                        |
| begin  | browser | `GET /api/auth/oauth2/begin?shell=android&app_state=<nonce>&proof=<secret>`                                           | `302` to the IdP; sets `wp_sso_state`, `wp_sso_nonce`, `wp_sso_verifier` and the marker `wp_sso_shell=<nonce>.<digest>`           | `400`: an unknown shell, or a nonce or proof outside the shape. Answered BEFORE any IdP call and before any cookie |
| dance  | browser | the IdP's own pages, then `GET /api/auth/oauth2/callback?code&state` (same-origin GET navigation)                     |                                                                                                                                   | any failure: `303 /login?sso_error=<code>` (the browser lane's own vocabulary)                                     |
| bounce | stack   | the callback's answer on a shell attempt                                                                              | `303 cloud.larsartmann.webphone://auth/finish?app_state=<nonce>&ticket=<ticket>`; NO session cookie; every attempt cookie expired |                                                                                                                    |
| redeem | shell   | `GET /api/auth/oauth2/finish?ticket=<ticket>` with `X-WebPhone-Shell: android` and `X-WebPhone-Shell-Proof: <secret>` | `303 /` plus the `webphone_session` cookie (the session is BORN here; the ticket dies)                                            | see the refusal table below                                                                                        |

A begin hop WITHOUT the `shell` parameter is the plain browser lane and stays
byte-identical to the pre-handoff server; it also expires any `wp_sso_shell`
cookie it finds, so a browser login never bounces to a scheme it cannot open.

## Three secrets, three fences

A ticket is a bearer credential. Each secret closes one way this can go wrong.

| Secret                    | Minted by | Travels                                            | Stored                                                                         | Closes                                                                                                                                                               |
| ------------------------- | --------- | -------------------------------------------------- | ------------------------------------------------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| nonce `app_state`         | the shell | begin query, the shell cookie, the return link     | the shell's prefs, with the attempt                                            | the forged return link: a link that does not echo the shell's own nonce is dropped BEFORE any request (it would otherwise sign the shell into an attacker's account) |
| proof                     | the shell | begin query, the redemption header. NEVER the link | the shell's prefs; on the stack only its SHA-256 digest, inside `wp_sso_shell` | the caught return link: a private-use scheme is claimable (RFC 8252 §7.2), so a rogue app can hold the ticket. It never holds the proof                              |
| `X-WebPhone-Shell` header | the shell | the redemption only                                | nowhere                                                                        | the cross-site spend: a navigation, an image or a form cannot carry a custom header, so no foreign page can spend a ticket into a browser's jar                      |

## Lifetimes and budgets

| Thing                        | Value                                                                               | Why                                                                                                     |
| ---------------------------- | ----------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------- |
| attempt cookies (`wp_sso_*`) | 600 s, path `/api/auth/oauth2`, HttpOnly, SameSite=Lax, Secure on a TLS stack       | the dance's own window; expired the moment the callback consumes them                                   |
| handoff ticket               | 5 min from the bounce, single use                                                   | the shell redeems within seconds; the rest is patience for a chooser dialog or a slow device            |
| ticket ledger                | in memory, per process, cap 256 (oldest evicted, dead entries swept on every issue) | every entry costs a finished IdP login, so the cap only bounds a storm the login limiter already fences |
| the shell's open attempt     | 10 min from the tap, superseded by the next tap                                     | matches the cookies' window; a link older than that could not be redeemed anyway                        |
| probe                        | 60 per minute, burst 60                                                             | the shell asks on every signed-out resume; it must never starve a real sign-in                          |
| begin, callback, redeem      | 30 per minute, burst 5                                                              | the login bucket                                                                                        |

## Refusal vocabulary

| Condition                                                | Stack answers                                | Shell consequence                                                                                                         |
| -------------------------------------------------------- | -------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------- |
| the stack predates the contract, or OIDC is off          | probe `404`                                  | the WebView lane (the auth detour); never a split-brain in which the browser signs in and the shell does not              |
| the probe cannot be answered (transport, proxy 5xx)      | none                                         | NOT a verdict: the shell stores nothing and a later tap asks again; this one tap takes the WebView lane after at most 5 s |
| unknown shell, malformed nonce or proof on begin         | `400`                                        | cannot happen from the shell; the browser shows the stack's sentence                                                      |
| the IdP leg fails, or the marker is missing or malformed | `303 /login?sso_error=<code>` in the browser | the user is on the stack's own login page with its sentence; Back returns to the shell, which taps again                  |
| unknown, expired, used ticket, or a server restart       | `303 /login?sso_error=stale`                 | `Landed`: the WebView shows the stack's own sentence, verbatim                                                            |
| no shell header on the redemption                        | `400`                                        | cannot happen from the shell (it always sends the header)                                                                 |
| a foreign proof on the redemption                        | `403`; the ticket STAYS alive                | `Refused`: its own sentence, back to the origin root, re-wire                                                             |
| anything else (5xx, limiter, dead link)                  | any                                          | `Failed`: "the phone system didn't answer", back to the origin root, re-wire                                              |

A foreign proof never burns the ticket: a holder without the proof must not be
able to void the sign-in it is trying to steal.

## PAIRED facts: change both sides or neither

| Fact                                                               | webphone                                                                                              | webphone-android                                                                                                                                           |
| ------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------- |
| return address                                                     | `handoff.AndroidFinishURL`                                                                            | `HANDOFF_RETURN_SCHEME`/`HOST`/`PATH` AND the manifest VIEW filter                                                                                         |
| the one shell name                                                 | `handoff.Android`                                                                                     | `HANDOFF_SHELL`                                                                                                                                            |
| wire names (`shell`, `app_state`, `proof`, `ticket`, both headers) | `handoff.ShellParam`, `AppStateParam`, `ProofParam`, `TicketParam`, `ShellHeader`, `ShellProofHeader` | `SessionApi.HANDOFF_PARAM_SHELL`, `HANDOFF_SHELL_HEADER`, `HANDOFF_PROOF_HEADER`; `HANDOFF_PARAM_APP_STATE`, `HANDOFF_PARAM_PROOF`, `HANDOFF_PARAM_TICKET` |
| route paths                                                        | `internal/server/server.go`                                                                           | `SessionApi.SIGN_IN_ENTRY_PATH`, `HANDOFF_PROBE_PATH`, `HANDOFF_FINISH_PATH`                                                                               |
| the secret shape                                                   | `handoff.secretShape`                                                                                 | `HANDOFF_TOKEN_SHAPE`                                                                                                                                      |

The byte-pinned fixture `docs/contracts/wire/sso-handoff.json` is rendered from
the webphone constants by `webphone contracts`; the shell vendors it with
`scripts/sync-wire-fixtures.sh` and `WireContractTest` decodes it through the
REAL parsers (`deepLinkTarget`, the launch URI builder, the redemption request
builder). A renamed wire name reds a LOCAL test on whichever side moved second.

## Decisions (reversible ones taken, owner-only ones listed)

1. **Return address: the private-use scheme, frozen.** It is proof-bound, so
   a caught link is worthless, and it needs no DNS and no server file. The
   verified App Link (`https://<stack>/...` plus `assetlinks.json`) removes the
   chooser and the rogue-app question entirely, but couples the lane to the
   stack serving that file and to the release certificate: it is a ROADMAP
   item on both sides, not the shipped contract.
2. **The session is born at the redemption, not at the callback.** An
   abandoned handoff leaves a dead ledger entry, never a live session nobody
   can reach.
3. **`AndroidFinishURL` is a constant**, not an `auth.oauth2.*` option. One
   shipped shell exists; a fork with another application id cannot use the
   lane until that changes. Acceptable today, recorded here.
4. **The ledger is in memory.** webphone is single-instance; a restart voids
   pending handoffs and the shell lands on the stack's "attempt expired"
   sentence, which costs less than persisting a bearer credential for a
   finished sign-in.
5. **Owner-only steps.** Deploying the stack (the live `pbx.artmann.tech`
   still serves a server that predates the contract: its probe answers 404 and
   the shell keeps the WebView lane, which is the designed safe state), and
   the one proof nobody can fake: a real Pocket ID passkey in the Custom Tab.

## Caveats a reviewer should know

- **A caught link is inert, a logged link too.** The system logs the intent
  URI, ticket included. Without the proof the ticket cannot be spent, and it
  dies with its five minutes.
- **Another app may claim the scheme.** Android then shows a chooser; the
  wrong pick is harmless (no proof there either) and the user picks the shell.
- **IdP failures strand the user in the browser tab** on
  `/login?sso_error=...`. The sentence is the stack's own; Back returns to
  the shell. An error form of the return link (no ticket, an `error` value)
  would land them back in the app with its own message: a contract extension
  on both sides, tracked in both TODO lists.
- **The held tap.** While the shell waits for the probe (first tap after an
  install, or after a transient answer) the tap is consumed, not queued; a
  second tap during the hold does nothing, Back abandons it, and a slow stack
  gets a notice after one second. The bound is five seconds.

## Proof ledger

| Claim                                                                                               | Server                         | Shell                                                | Deployment level                                                                                  |
| --------------------------------------------------------------------------------------------------- | ------------------------------ | ---------------------------------------------------- | ------------------------------------------------------------------------------------------------- |
| the ledger: single use, foreign proof leaves the ticket alive, TTL, cap, malformed tickets unhashed | `handoff_test.go` (10)         | n/a                                                  | open: a loopback boot with OIDC on (the fake-IdP harness is not built)                            |
| the HTTP surface: probe, marker, refusals, header fence, redemption                                 | `sso_handoff_api_test.go` (13) | n/a                                                  | open: same harness                                                                                |
| the nonce fence: a forged link never yields a ticket and never voids the dance                      | n/a                            | `SignInHandoffTest`, `MainActivitySignInHandoffTest` | emulator hop: a link without an open attempt logs `return link without an open attempt — ignored` |
| the proof binding: minted per attempt, persisted, on begin, on the redemption                       | `handoff_test.go`              | `SignInHandoffTest`, `SessionApiHandoffTest`         | open: same harness (the whole dance)                                                              |
| the wire names are the same on both sides                                                           | `wirefixtures_test.go`         | `WireContractTest`                                   | pinned by the byte-pinned fixture itself                                                          |
| a transient probe answer never steers a later tap                                                   | n/a                            | `SignInHandoffTest`, `WebSurfacePolicyTest`          | emulator                                                                                          |
| the manifest routes the return address to the one exported intake                                   | n/a                            | `SignInHandoffTest`                                  | emulator hop                                                                                      |

Status of every deployment-level proof: NOT RUN as of 2026-11-29. The latest
status report under `docs/status/` says what was run since.

## Verification commands

```console
# webphone (inside nix develop)
go test -count=1 ./internal/sso/... ./internal/server/ -run 'SSO|Handoff|Shell|WireFixture'
go test -count=1 ./internal/arch/
go run ./cmd/webphone contracts          # re-renders docs/contracts/wire/

# webphone-android
scripts/sync-wire-fixtures.sh --check    # drift gate for the vendored fixture
nix develop -c ./gradlew :app:testDebugUnitTest --tests '*Handoff*' --tests '*SignInLane*' --tests '*WireContract*'
# NOT yet a handoff proof (the boot has no OIDC; see the proof ledger):
scripts/loopback-live-check.sh
```

💘 Generated with Crush
