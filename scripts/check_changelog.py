#!/usr/bin/env python3
"""Changelog guard for `make lint`. See docs/features/whats-new.md, "Maintaining the changelog"."""

import re
import subprocess
import sys
from pathlib import Path

CHANGELOG_DIR = "docs/wiki/changelog"
SUBJECT = re.compile(r"^(\w+)(\([^)]*\))?(!)?:")


def git(*args):
    return subprocess.run(["git", *args], capture_output=True, text=True, check=True).stdout


def next_version(tag, commits):
    """Mirror release-please: breaking bumps major, feat bumps minor, fix bumps patch. None: no release."""
    major, minor, patch = (int(part) for part in tag.lstrip("v").split("."))
    bump = None
    for message in commits:
        match = SUBJECT.match(message)
        if match is None:
            continue
        kind, _, bang = match.groups()
        if bang or "BREAKING CHANGE" in message:
            return f"{major + 1}.0.0"
        if kind == "feat":
            bump = "minor"
        elif kind == "fix" and bump is None:
            bump = "patch"
    if bump == "minor":
        return f"{major}.{minor + 1}.0"
    if bump == "patch":
        return f"{major}.{minor}.{patch + 1}"
    return None


def changed_tagged_file(tag, existed_at, unchanged_since):
    """A tagged JSON already reached users. Adding one that was missing at the tag is allowed."""
    path = f"{CHANGELOG_DIR}/{tag.lstrip('v')}.json"
    if existed_at(tag, path) and not unchanged_since(tag, path):
        return [f"{path} changed after tag {tag}. Tagged changelog JSON is final."]
    return []


def fetch_tags():
    """Stale local tags pick the wrong next version. Offline, fall back to the local tags."""
    try:
        subprocess.run(["git", "fetch", "--tags", "--quiet"], capture_output=True, timeout=30)
    except (OSError, subprocess.TimeoutExpired):
        print("check_changelog: git fetch --tags failed, using local tags.")


def main():
    fetch_tags()
    tags =[t for t in git("tag", "--list", "v*", "--sort=-v:refname").split() if re.fullmatch(r"v\d+\.\d+\.\d+", t)]
    if not tags:
        print("check_changelog: no release tags, skipped.")
        return 0

    def existed_at(tag, path):
        return subprocess.run(["git", "cat-file", "-e", f"{tag}:{path}"], capture_output=True).returncode == 0

    def unchanged_since(tag, path):
        return subprocess.run(["git", "diff", "--quiet", tag, "HEAD", "--", path]).returncode == 0

    # shortcut: newest tag only, since older JSON was edited before this guard existed.
    errors = changed_tagged_file(tags[0], existed_at, unchanged_since)

    commits = [m for m in git("log", "--format=%B%x00", f"{tags[0]}..HEAD").split("\0") if m.strip()]
    version = next_version(tags[0], [m.strip() for m in commits])
    if version and not Path(f"{CHANGELOG_DIR}/{version}.json").is_file():
        errors.append(f"Missing {CHANGELOG_DIR}/{version}.json for the next release (feat/fix since {tags[0]}).")

    for error in errors:
        print(f"check_changelog: {error}", file=sys.stderr)
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
