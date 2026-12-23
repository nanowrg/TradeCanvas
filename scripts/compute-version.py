#!/usr/bin/env python3
"""Compute the next semantic version (MAJOR.MINOR.PATCH) and Android versionCode
based on the scale and nature of Git changes since the latest vX.Y.Z tag.

Bump rules (unless overridden via FORCE_BUMP=major|minor|patch):
  - major: BREAKING CHANGE / conventional `!:` marker, OR >= 30 code files changed,
           OR (>= 2500 changed lines AND (>= 15 files OR >= 12 commits)).
  - minor: conventional `feat:` commit, OR >= 300 changed lines,
           OR >= 6 code files changed, OR >= 5 commits.
  - patch: small/few changes (fixes, tweaks, minor updates).
"""

from __future__ import annotations

import os
import re
import subprocess
import sys
from typing import Dict, List, Optional, Tuple

TAG_RE = re.compile(r"^v(\d+)\.(\d+)\.(\d+)$")
BREAKING_RE = re.compile(
    r"(?m)^(BREAKING[ -]CHANGE:|(feat|fix|refactor|perf|chore|build|ci|docs|style|test)(\([^)]+\))?!:)"
)
FEAT_RE = re.compile(r"(?m)^feat(\([^)]+\))?:")
IGNORED_SUFFIXES = (".md", ".txt", ".png", ".jpg", ".jpeg", ".webp", ".svg", ".ico")


def run_git(args: List[str]) -> str:
    res = subprocess.run(
        ["git", *args],
        check=False,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
    )
    if res.returncode != 0:
        raise RuntimeError(f"git {' '.join(args)} failed: {res.stderr.strip()}")
    return res.stdout


def parse_semver(tag: str) -> Optional[Tuple[int, int, int]]:
    m = TAG_RE.match(tag.strip())
    if not m:
        return None
    return int(m.group(1)), int(m.group(2)), int(m.group(3))


def latest_tag() -> Optional[Tuple[str, Tuple[int, int, int]]]:
    tags_raw = run_git(["tag", "-l", "v*"]).splitlines()
    parsed: List[Tuple[Tuple[int, int, int], str]] = []
    for t in tags_raw:
        t = t.strip()
        ver = parse_semver(t)
        if ver is not None:
            parsed.append((ver, t))
    if not parsed:
        return None
    parsed.sort(key=lambda item: item[0])
    ver, tag = parsed[-1]
    return tag, ver


def collect_changes(since_tag: str) -> Dict[str, object]:
    rev_range = f"{since_tag}..HEAD"
    commit_count_raw = run_git(["rev-list", "--count", rev_range]).strip()
    commit_count = int(commit_count_raw) if commit_count_raw else 0

    commit_messages = run_git(["log", rev_range, "--format=%B"])
    has_breaking = bool(BREAKING_RE.search(commit_messages))
    has_feat = bool(FEAT_RE.search(commit_messages))

    numstat_raw = run_git(["diff", "--numstat", rev_range])
    files_changed = 0
    insertions = 0
    deletions = 0
    for line in numstat_raw.splitlines():
        parts = line.split("\t")
        if len(parts) < 3:
            continue
        add_s, del_s, path = parts[0], parts[1], parts[-1]
        if path.lower().endswith(IGNORED_SUFFIXES):
            continue
        files_changed += 1
        if add_s.isdigit():
            insertions += int(add_s)
        if del_s.isdigit():
            deletions += int(del_s)

    return {
        "commits": commit_count,
        "files": files_changed,
        "insertions": insertions,
        "deletions": deletions,
        "lines": insertions + deletions,
        "has_breaking": has_breaking,
        "has_feat": has_feat,
    }


def decide_bump(stats: Dict[str, object], force_bump: str = "") -> Tuple[str, str]:
    forced = force_bump.strip().lower()
    if forced in {"major", "minor", "patch"}:
        return forced, f"manual override ({forced})"

    commits = int(stats["commits"])
    files = int(stats["files"])
    lines = int(stats["lines"])
    has_breaking = bool(stats["has_breaking"])
    has_feat = bool(stats["has_feat"])

    summary = f"{commits} commits, {files} files, {lines} lines"

    if has_breaking:
        return "major", f"breaking change marker ({summary})"
    if files >= 30 or (lines >= 2500 and (files >= 15 or commits >= 12)):
        return "major", f"large overhaul ({summary})"
    if has_feat:
        return "minor", f"feature commit ({summary})"
    if lines >= 300 or files >= 6 or commits >= 5:
        return "minor", f"moderate changes ({summary})"
    return "patch", f"small changes ({summary})"


def compute_next_version(
    prev: Optional[Tuple[int, int, int]],
    bump: str,
) -> Tuple[int, int, int, int]:
    if prev is None:
        return 1, 0, 1, 10001
    major, minor, patch = prev
    prev_code = major * 10000 + minor * 100 + patch
    if bump == "major":
        next_ver = (major + 1, 0, 0)
    elif bump == "minor":
        next_ver = (major, minor + 1, 0)
    else:
        next_ver = (major, minor, patch + 1)
    nm, nn, np = next_ver
    next_code = max(nm * 10000 + nn * 100 + np, prev_code + 1)
    return nm, nn, np, next_code


def main() -> int:
    force_bump = os.environ.get("FORCE_BUMP", "")
    last = latest_tag()
    if last is None:
        nm, nn, np, code = compute_next_version(None, "patch")
        bump = "patch"
        reason = "initial release"
        prev_label = "none"
    else:
        tag, ver = last
        prev_label = tag
        stats = collect_changes(tag)
        bump, reason = decide_bump(stats, force_bump=force_bump)
        nm, nn, np, code = compute_next_version(ver, bump)

    version_name = f"{nm}.{nn}.{np}"
    next_tag = f"v{version_name}"

    print(f"Version bump: {prev_label} -> {next_tag} (code={code}, bump={bump}, reason={reason})")

    gh_out = os.environ.get("GITHUB_OUTPUT")
    if gh_out:
        with open(gh_out, "a", encoding="utf-8") as f:
            f.write(f"tag={next_tag}\n")
            f.write(f"name={version_name}\n")
            f.write(f"code={code}\n")
            f.write(f"bump={bump}\n")
            f.write(f"reason={reason}\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
