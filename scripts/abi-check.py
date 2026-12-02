#!/usr/bin/env python3
"""ABI completeness gate for the universal APK.

The release lane ships ONE APK to every device class (no splits, no
abiFilters — Obtainium needs no filter because the artifact is
universal): phones are arm64-v8a, emulators and Chromebook-class
hardware are x86/x86_64, older devices armeabi-v7a. The stream-webrtc
AAR carries all four; a dependency swap, a stray abiFilters, or an
R8/packaging regression would silently shrink that set, and the loss
only surfaces as a crash on SOMEONE ELSE'S device (an x86_64
Chromebook installing an arm-only APK gets an unusable app, not a
build error). This gate turns that into a red build at the exact
artifact that ships.

"Any .so under lib/<abi>/" is NOT a sufficient assertion: androidx
datastore ships libdatastore_shared_counter.so for every ABI, so a
webrtc dependency that dropped one ABI would keep the directory
non-empty while the app crashes on that device class at first WebRTC
use. The gate therefore demands the LOAD-BEARING lib — the WebRTC JNI
bridge — in every required ABI. If the upstream lib name ever changes,
this gate reds with that fact in the message; that is the intended
behavior, update LOAD_BEARING_LIB in the same change.

Run by verify-gate.sh (debug APK), release.sh (signed APK), and CI
(both artifacts). Stdlib only — same constraint as contrast-check.py.

Usage: abi-check.py <apk>
       abi-check.py <apk> --expect arm64-v8a[,x86_64]
                     (a RESTRICTED artifact: exactly these ABIs, no others)
       abi-check.py --self-test    (prove the gate itself with embedded fixtures)
Exit: 0 the expected ABI set is present (or self-test green), 1 a missing
      or unexpected ABI (or a self-test case failed), 2 usage error.
"""

import io
import sys
import tempfile
import zipfile
from collections.abc import Iterable
from pathlib import Path

REQUIRED_ABIS = ("arm64-v8a", "armeabi-v7a", "x86", "x86_64")

# The one native lib without which the app cannot place a call.
LOAD_BEARING_LIB = "libjingle_peerconnection_so.so"


def missing_abis(entries: Iterable[str]) -> list[str]:
    """The required ABIs whose load-bearing lib is absent from the APK entries.

    Pure on purpose: the self-test drives this function with embedded
    fixtures, so the verdict logic is proven without an APK on disk.
    """
    present = set(entries)
    return [
        abi for abi in REQUIRED_ABIS if f"lib/{abi}/{LOAD_BEARING_LIB}" not in present
    ]


def restricted_verdict(
    entries: Iterable[str], expected: Iterable[str]
) -> tuple[list[str], list[str]]:
    """The ABIs missing from, and the ABIs beyond, a restricted artifact.

    A build filtered to arm64-v8a must NOT quietly stay universal: the whole
    point of the small artifact is the size, and a stray abiFilters
    regression that rebuilt all four would otherwise look like success. The
    two failures are reported separately, and both are fatal.
    """
    present = set(entries)
    wanted = set(expected)
    missing = [abi for abi in wanted if f"lib/{abi}/{LOAD_BEARING_LIB}" not in present]
    unexpected = [
        abi
        for abi in REQUIRED_ABIS
        if abi not in wanted and f"lib/{abi}/{LOAD_BEARING_LIB}" in present
    ]
    return missing, unexpected


def _embedded_apk(entries: Iterable[str]) -> zipfile.ZipFile:
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w") as apk:
        for entry in entries:
            apk.writestr(entry, b"")
    buffer.seek(0)
    return zipfile.ZipFile(buffer)


def self_test() -> int:
    """Prove the gate against embedded fixtures, so a green gate means something.

    The third case is the one that matters: a dependency that keeps every
    lib/<abi>/ directory non-empty with SOME other .so must still red,
    because androidx alone would otherwise satisfy an "any .so" assertion
    while WebRTC crashes on that device class.
    """
    every_abi = [f"lib/{abi}/{LOAD_BEARING_LIB}" for abi in REQUIRED_ABIS]
    android_x_trap = [
        f"lib/{abi}/libdatastore_shared_counter.so" for abi in REQUIRED_ABIS
    ]

    cases = [
        ("all four ABIs carry the bridge", every_abi, []),
        ("arm64-v8a dropped", every_abi[1:], ["arm64-v8a"]),
        (
            "only a foreign .so per ABI (the androidx trap)",
            android_x_trap,
            list(REQUIRED_ABIS),
        ),
        ("no lib/ entries at all", ["classes.dex"], list(REQUIRED_ABIS)),
        (
            "x86 dropped, the rest present",
            [e for e in every_abi if "/x86/" not in e],
            ["x86"],
        ),
    ]

    failures = 0
    for name, entries, expected in cases:
        with _embedded_apk(entries) as apk:
            got = missing_abis(apk.namelist())
        ok = got == expected
        print(("ok   " if ok else "FAIL ") + name)
        if not ok:
            print(f"     expected {expected}, got {got}", file=sys.stderr)
            failures += 1

    with tempfile.TemporaryDirectory() as tmp:
        on_disk = Path(tmp) / "fixture.apk"
        with zipfile.ZipFile(on_disk, "w") as apk:
            for entry in every_abi:
                apk.writestr(entry, b"")
        with zipfile.ZipFile(on_disk) as apk:
            ok = missing_abis(apk.namelist()) == []
        print(("ok   " if ok else "FAIL ") + "a real zip on disk reads green")
        failures += 0 if ok else 1

    arm_only = [f"lib/arm64-v8a/{LOAD_BEARING_LIB}"]
    restricted_cases = [
        (
            "restricted: arm64-only satisfies --expect arm64-v8a",
            arm_only,
            ["arm64-v8a"],
            ([], []),
        ),
        (
            "restricted: a universal APK is NOT arm64-only",
            every_abi,
            ["arm64-v8a"],
            ([], ["armeabi-v7a", "x86", "x86_64"]),
        ),
        (
            "restricted: arm64-only does not satisfy --expect x86_64",
            arm_only,
            ["x86_64"],
            (["x86_64"], ["arm64-v8a"]),
        ),
    ]
    for name, entries, expected_abis, want in restricted_cases:
        with _embedded_apk(entries) as apk:
            got = restricted_verdict(apk.namelist(), expected_abis)
        ok = got == want
        print(("ok   " if ok else "FAIL ") + name)
        if not ok:
            print(f"     expected {want}, got {got}", file=sys.stderr)
            failures += 1

    if failures:
        print(f"ABI gate self-test: {failures} case(s) failed", file=sys.stderr)
        return 1

    print(
        f"ABI gate self-test: all {len(cases) + len(restricted_cases) + 1} cases green"
    )
    return 0


def _usage() -> int:
    print(
        "usage: abi-check.py <apk> [--expect ABI[,ABI...]] | abi-check.py --self-test",
        file=sys.stderr,
    )
    return 2


def main() -> int:
    args = sys.argv[1:]
    if args == ["--self-test"]:
        return self_test()

    apk_path: str | None = None
    expected: list[str] | None = None
    index = 0
    while index < len(args):
        arg = args[index]
        if arg == "--expect":
            if index + 1 >= len(args):
                return _usage()
            expected = [
                abi.strip() for abi in args[index + 1].split(",") if abi.strip()
            ]
            if not expected or any(abi not in REQUIRED_ABIS for abi in expected):
                print(
                    f"--expect must name ABIs from {', '.join(REQUIRED_ABIS)}; "
                    f"got '{args[index + 1]}'",
                    file=sys.stderr,
                )
                return 2
            index += 2
            continue
        if arg.startswith("-") or apk_path is not None:
            return _usage()
        apk_path = arg
        index += 1
    if apk_path is None:
        return _usage()

    with zipfile.ZipFile(apk_path) as apk:
        entries = apk.namelist()

    if expected is not None:
        missing, unexpected = restricted_verdict(entries, expected)
        if missing:
            print(
                f"ABI GATE RED: {apk_path} is missing {LOAD_BEARING_LIB} for "
                f"{', '.join(missing)}, which --expect requires.",
                file=sys.stderr,
            )
        if unexpected:
            print(
                f"ABI GATE RED: {apk_path} also carries {LOAD_BEARING_LIB} for "
                f"{', '.join(unexpected)} — the artifact is not restricted to "
                f"{', '.join(expected)} (did the abiFilters property get lost?).",
                file=sys.stderr,
            )
        if missing or unexpected:
            return 1
        print(
            f"ABI gate green: {apk_path} carries {LOAD_BEARING_LIB} for exactly "
            f"{', '.join(expected)}"
        )
        return 0

    missing = missing_abis(entries)
    if missing:
        print(
            f"ABI GATE RED: {apk_path} is missing {LOAD_BEARING_LIB} for "
            f"{', '.join(missing)}. The APK must stay universal — check the "
            "stream-webrtc dependency and any abiFilters/packaging changes.",
            file=sys.stderr,
        )
        return 1

    print(
        f"ABI gate green: {LOAD_BEARING_LIB} present for {', '.join(REQUIRED_ABIS)} in {apk_path}"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
