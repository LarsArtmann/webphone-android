# Status Reports

Point-in-time snapshots. **Living docs (`FEATURES.md`, `TODO_LIST.md`,
`CHANGELOG.md`, `ROADMAP.md`) are the current truth**; a report is what
was believed at its timestamp.

> Reading an old report: `~~struck~~` items carry an inline resolution
> (`done at <hash>` / `done — evidence` / `**→ routed**` to TODO_LIST or
> ROADMAP); BARE items were still open when the file was last annotated.

## Live reports (newest first)

| Report                                                                                                                                                                                                                                                                                                                                                                                        | Scope |
| --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----- |
| [2026-12-02_15-35 — the arm64-v8a variant is gated in CI and wired into the release lane](2026-12-02_15-35_arm64-v8a-variant-gated-in-ci-and-the-release-lane.md)                                                                                                                                                                                                                             |       |
| [2026-12-01_16-11 — Audit ratchet drained 48 → 0, ABI self-test, release digests, gate green](2026-12-01_16-11_audit-ratchet-drained-abi-selftest-release-digests-gate-green.md)                                                                                                                                                                                                              |       |
| [2026-11-29_07-06 — sign-in handoff: 0.2.3 released from a green tree, both repos pushed, the live stack and device proofs still open](2026-11-29_07-06_sign-in-handoff-0.2.3-released-stack-deploy-and-device-proofs-open.md)                                                                                                                                                                |       |
| [2026-11-28_20-29 — Pocket ID sign-in natively: the contract note and a byte-pinned cross-repo fixture exist, the app half is REWRITTEN but uncommitted and COMPILE-RED (one known line), and the auto-commit daemon is paused in BOTH repos by this session](2026-11-28_20-29_sign-in-handoff-contract-note-and-fixture-written-app-half-rewritten-uncommitted-compile-red-daemon-paused.md) |       |
| [2026-11-28_14-33 — Pocket ID sign-in natively: the server half landed on webphone `main` (pushed by the daemon, with red intermediates) and CHANGED the wire; the app half is whole-gate green but now sits BEHIND the contract](2026-11-28_14-33_sign-in-handoff-server-half-landed-red-intermediates-pushed-app-half-behind-the-wire.md)                                                   |       |
| [2026-11-28_05-07 — Pocket ID sign-in natively: the browser-lane app half is green on its own classes; the server half, the whole gate and every on-device proof are still open](2026-11-28_05-07_pocket-id-native-sign-in-browser-lane-app-half-green-server-half-and-proofs-open.md)                                                                                                        |       |
| [2026-11-28_01-27 — Whole list, second round: gate hardening, release lane, deploy and CI rehearsal shipped](2026-11-28_01-27_second-whole-list-round-gate-hardening-release-lane-deploy-ci-rehearsal.md)                                                                                                                                                                                     |       |
| [2026-11-27_16-59 — The whole list driven: docs-gates green for the first time, buildflow green, gate RED at one style step](2026-11-27_16-59_whole-list-driven-gate-red-at-ktlint-docs-gates-green-first-time.md)                                                                                                                                                                            |       |
| [2026-11-25_05-56 — Lint is in the gate, the toolchain is current, the tree is red mid-fix, origin moved](2026-11-25_05-56_lint-gated-toolchain-current-tree-red-mid-d7-and-origin-moved.md)                                                                                                                                                                                                  |       |
| [2026-11-25_00-42 — Android Lint at zero errors, the speaker route pinned, Dependabot's killer found](2026-11-25_00-42_lint-zero-errors-speaker-route-pinned-dependabot-root-cause.md)                                                                                                                                                                                                        |       |
| [2026-11-24_23-33 — Android Lint was never gated (two real bugs found and fixed) + version-lag audit](2026-11-24_23-33_android-lint-never-gated-two-bugs-fixed-and-version-lag-audit.md)                                                                                                                                                                                                      |       |
| [2026-11-11_14-56 — BuildFlow Gate Green: Fleet Gates, Docs Sweep, Formatter Lane](2026-11-11_14-56_buildflow-gate-green-docs-sweep-and-fleet-gates.md)                                                                                                                                                                                                                                       |       |
| [2026-11-11_14-21 — v0.2.2: the first fully-verified release cycle (outside-in proof)](2026-11-11_14-21_v0.2.2-release-cycle-outside-in-proof.md)                                                                                                                                                                                                                                             |       |
| [2026-11-11_13-39 — The Universal-APK ABI Gate](2026-11-11_13-39_abi-universal-apk-gate.md)                                                                                                                                                                                                                                                                                                   |       |
| [2026-11-11_12-57 — the passkey-login root cause found and the app half fixed (WebView WebAuthn opt-in), emulator-proven; stack half (assetlinks on the IdP host) drafted and waiting](2026-11-11_12-57_oauth-broken-rootcause-passkey-webview-optin-status.md)                                                                                                                               |       |

## Archive

Everything older is **fully annotated and archived** in
[`archived/`](archived/README.md) — every numbered item carries an inline
verdict (done / Won't implement / routed), and reports archived with open
routed items carry a `> **Live remainder:**` banner naming the owning
living docs. The 2026-10-28 docs-health sweep resolved ≈990 numbered
items and table rows across the corpus; the 2026-11-11 buildflow-gate
sweep struck the remaining audit-all debt and archived seven more reports. The 2026-11-27 sweep resolved the last 290 bare rows of the
seven overdue late-October reports and archived them.
Start from `TODO_LIST.md`, not the archive.
