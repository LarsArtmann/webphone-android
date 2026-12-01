#!/usr/bin/env python3
"""Fixture-tree test for scripts/evidence-lint.py.

The lint guards TODO_LIST citations against rot: a bare `HH-MM` token must
be the suffix of a real report or plan, a `docs/status/...` path must
prefix-match a real file, and a plan id must exist under docs/planning/.
Each case below builds a throwaway tree in a tmpdir, points the REAL lint
at it, and asserts the verdict and the message — a lost regex or a walk
that stops seeing docs/status/archived/ reds here instead of passing
silently.

Run: python3 scripts/test-evidence-lint.py   (stdlib only, exit 1 on any
mismatch). Wired into scripts/verify-gate.sh step 9 and CI.
"""

from __future__ import annotations

import importlib.util
import io
import sys
import tempfile
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path
from typing import Any

LINT = Path(__file__).resolve().parent / "evidence-lint.py"

HEADER = "# TODO list\n\nSome prose a reader sees.\n\n"
TABLE = "| Task | Status | Evidence |\n| --- | --- | --- |\n"


class Fixture:
    """A throwaway repo root with the three paths the lint reads."""

    def __init__(self, root: Path) -> None:
        self.root = root
        self.todo = root / "TODO_LIST.md"
        self.status = root / "docs" / "status"
        self.planning = root / "docs" / "planning"
        self.planning.mkdir(parents=True)
        self.status.mkdir(parents=True)

    def report(self, name: str, archived: bool = False) -> None:
        folder = self.status / "archived" if archived else self.status
        folder.mkdir(exist_ok=True)
        (folder / name).write_text("# report\n")

    def plan(self, name: str, body: str) -> None:
        (self.planning / name).write_text(body)

    def rows(self, *evidence: str, prose: str = "") -> int:
        """Write the table; return the 1-based line number of the first row."""
        lines = (
            HEADER
            + prose
            + TABLE
            + "".join(f"| task | Ready | {e} |\n" for e in evidence)
        ).splitlines(keepends=True)
        self.todo.write_text("".join(lines))
        return len(lines) - len(evidence) + 1


def load_lint() -> Any:
    """Import the lint by path (its filename is not a module name)."""
    spec = importlib.util.spec_from_file_location("evidence_lint_under_test", LINT)
    if spec is None or spec.loader is None:
        raise SystemExit(f"cannot load the lint from {LINT}")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def verdict(module: Any, fixture: Fixture) -> tuple[int, str, str]:
    """Point the lint at one fixture root and run its main() `Any` because
    the script is loaded by path: its globals and main() exist at runtime
    but not to a type checker."""
    module.TODO = fixture.todo
    module.STATUS = fixture.status
    module.PLANNING = fixture.planning
    out, err = io.StringIO(), io.StringIO()
    with redirect_stdout(out), redirect_stderr(err):
        code = module.main()
    return code, out.getvalue(), err.getvalue()


def main() -> int:
    failures: list[str] = []

    def expect(condition: bool, what: str) -> None:
        print(("ok   " if condition else "FAIL ") + what)
        if not condition:
            failures.append(what)

    module = load_lint()

    with tempfile.TemporaryDirectory() as tmp:
        base = Path(tmp)

        clean = Fixture(base / "clean")
        clean.report("2026-12-01_16-11_a.md")
        clean.report("2026-11-11_16-59_b.md", archived=True)
        clean.plan("plan.md", "M050 lands it.\n")
        clean.rows(
            "16-11 §e3, M050, docs/status/2026-12-01_16-",
            "16-59 §a1 (the archived one)",
        )
        code, out, err = verdict(module, clean)
        expect(
            code == 0 and "2 TODO rows checked, 0 broken cite(s)" in out,
            f"a live time, an archived time, a path prefix and a plan id all resolve ({out.strip()}{err.strip()})",
        )

        dead = Fixture(base / "dead-time")
        dead.report("2026-12-01_16-11_a.md")
        row = dead.rows("23-02 §e3")
        code, out, err = verdict(module, dead)
        expect(
            code == 1 and f"TODO_LIST.md:{row}: cites report '23-02'" in err,
            f"a bare time with no report behind it fails at the row ({err.strip()})",
        )

        gone = Fixture(base / "gone-path")
        gone.report("2026-12-01_16-11_a.md")
        row = gone.rows("docs/status/2026-01-01_00-00_gone.md")
        code, out, err = verdict(module, gone)
        expect(
            code == 1 and "cites docs/status/2026-01-01_00-00…" in err,
            f"a report path that no file starts with fails ({err.strip()})",
        )

        no_plan = Fixture(base / "no-plan")
        no_plan.report("2026-12-01_16-11_a.md")
        no_plan.plan("plan.md", "M050 lands it.\n")
        no_plan.rows("M999 §d1")
        code, out, err = verdict(module, no_plan)
        expect(
            code == 1 and "cites plan id 'M999'" in err,
            f"a plan id absent from docs/planning/ fails ({err.strip()})",
        )

        # A full timestamp names another repo's plan (e.g. a webphone
        # report this tree cannot see). TIME_TOKEN's `(?<![\w-])` /
        # `(?![\w-])` boundaries and the FULL_TIMESTAMP strip each refuse
        # it, so a single loosening stays invisible; removing all three
        # reds this case (meta-proven 2026-12-01).
        foreign = Fixture(base / "foreign-timestamp")
        foreign.report("2026-12-01_16-11_a.md")
        foreign.rows("2026-11-28_14-33 §b2 (another repo's plan)")
        code, out, err = verdict(module, foreign)
        expect(
            code == 0,
            f"a full timestamp naming another repo's plan is skipped, not chased ({err.strip()})",
        )

        version = Fixture(base / "version")
        version.report("2026-12-01_16-11_a.md")
        version.rows("Dependabot 0.64 / ktlint 1.8.0")
        code, out, err = verdict(module, version)
        expect(
            code == 0 and "1 TODO rows checked" in out,
            "a dotted version in evidence is never read as a report time (the token needs a dash)",
        )

        prose = Fixture(base / "prose")
        prose.report("2026-12-01_16-11_a.md")
        prose.rows(
            "16-11 §e3", prose="See 99-99 and docs/status/1970-01-01_00-00_x.md.\n\n"
        )
        code, out, err = verdict(module, prose)
        expect(
            code == 0 and "1 TODO rows checked" in out,
            f"citations in prose outside the table are out of scope ({out.strip()}{err.strip()})",
        )

    if failures:
        print(f"test-evidence-lint: {len(failures)} failure(s)", file=sys.stderr)
        return 1
    print("test-evidence-lint: all green against the fixture trees")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
