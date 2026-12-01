> **Live remainder:** archived 2026-12-01 by the cadence ritual. All open rows were verified
> harvested/routed at archive time (freshness --audit-all + routing +
> annotate green over the corpus); owning sections live in the living
> docs (TODO_LIST.md, ROADMAP.md).

<!-- status report: the sign-in handoff driven from compile-red to a green tree and the 0.2.3 release -->

# 2026-11-29 05:55: sign-in handoff: app half green, both repos committed, 0.2.3 released

Owner directive: "get it all done and working and release a new version via
forgejo". This report is what that produced, and what it did not.

## Where the two repos stand

| Repo                                                                                                     | State at report time                                                                                                        |
| -------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| ~~webphone-android~~ done — 0.2.3 is published (scripts/release.sh; .gate-last-green at the report time) | ~~app half compiles and passes; whole gate GREEN (`.gate-last-green`); released as 0.2.3 on the forge~~                     |
| ~~webphone~~ done — webphone commits 7833160f / 91ba5c7d, go test green at report time                   | ~~fixture unit + AGENTS entry committed and pushed to `origin/main` (`7833160f`, `91ba5c7d`); whole `go test ./...` green~~ |

The daemon pause markers (`.tq/daemon-pause`) are lifted in both repos: every
unit was committed by hand before the marker went.

## What was done

1. **The compile fix.** `SessionApi.redeemSignInHandoff` is `internal` (its
   parameter type `HandoffClaim` is internal; nothing outside the module calls
   it). Three test-source errors followed in `WebSurfacePolicyTest`
   (`ShadowToast.shownToasts` is private in Robolectric; a `loadedEntry()`
   call on the wrong receiver). The six touched classes then passed.
2. **Four meta-proofs** (`scripts/meta-prove.sh`, in tree copies): the proof
   rides the begin hop (`WebSurfacePolicyTest`), a transient probe answer is
   never learned (`SignInHandoffTest`), the vendored fixture is decoded
   through the real intake (`WireContractTest`), and Back abandons a held tap
   (`WebSurfacePolicyTest`). Each pin went RED with its fix broken and GREEN
   restored, except the last, whose restore command was miswritten after the
   RED half had already been observed (its GREEN half is the class run).
3. **Docs.** The contract note's status line and proof ledger now say the
   truth; `CHANGELOG.md`, `FEATURES.md`, `TODO_LIST.md` and `AGENTS.md` carry
   the handoff; the forge release notes are the 0.2.3 changelog section.

## What is NOT done (and why it matters)

| Item                                                                                                                                                                          | Why it is open                                                                                                                                                   |
| ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| The live stack still predates the server half (probe answers 404) **→ routed to TODO_LIST High Impact Deploy the webphone build that carries the sign-in handoff**            | Deploying webphone is a SystemNix fleet deploy (`nix run .#deploy`, sudo); not run from an agent session. The shell keeps the WebView lane until then, by design |
| The real Pocket ID passkey in the browser lane **→ routed to TODO_LIST High Impact Deploy the webphone build that carries the sign-in handoff**                               | Needs the operator's device and passkey; nothing automated can perform it                                                                                        |
| The loopback handoff proof with a fake OIDC provider **→ routed to TODO_LIST Ready Loopback handoff proof with a fake OIDC provider**                                         | Not built: `scripts/loopback-live-check.sh` boots WITHOUT OIDC. A Ready row in `TODO_LIST.md` carries the design                                                 |
| The emulator hop for the return link **→ routed to TODO_LIST Ready Emulator hop for the return link**                                                                         | Not run (the session's Gradle budget went to the proofs and the gate). A Ready row carries the exact command                                                     |
| webphone `test-race` on `internal/cqrs` (900 s timeout in buildflow) **→ routed to TODO_LIST Medium Impact Cross-repo (webphone): the sibling's own backlog for the handoff** | Unrelated package, host load 70+ during the run; the plain suite is green                                                                                        |
| webphone `docs-gates audit-all` **→ routed to TODO_LIST Medium Impact Cross-repo (webphone): the sibling's own backlog for the handoff**                                      | Fails on archived 2026-09/10 reports (unharvested CRM cross-doc items); predates this work                                                                       |

## Owner questions that remain

1. Deploy webphone (SystemNix): the handoff lane opens only after the live
   stack serves `GET /api/auth/oauth2/shell` with 204.
2. After that deploy: one real sign-in on the phone (tap sign-in, browser,
   passkey, back in the shell signed-in). That is the first device proof of
   the whole contract.
