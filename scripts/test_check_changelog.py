#!/usr/bin/env python3
"""Self-check for the changelog guard. Run directly: python3 scripts/test_check_changelog.py"""

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from check_changelog import changed_tagged_file, next_version


def test_next_version():
    cases = [
        (["chore: screenshots", "docs: wiki"], None),
        (["fix(routes): a", "chore: b"], "1.3.1"),
        (["fix: a", "feat(map): b", "fix: c"], "1.4.0"),
        (["feat!: drop old import"], "2.0.0"),
        (["fix: a\n\nBREAKING CHANGE: format"], "2.0.0"),
        (["Merge branch main"], None),
    ]
    for commits, expected in cases:
        assert next_version("v1.3.0", commits) == expected, (commits, expected)


def test_tagged_file_added_after_tag_passes():
    assert changed_tagged_file("v1.3.0", lambda t, p: False, lambda t, p: False) == []


def test_tagged_file_edited_after_tag_fails():
    assert len(changed_tagged_file("v1.3.0", lambda t, p: True, lambda t, p: False)) == 1


if __name__ == "__main__":
    for name, test in list(globals().items()):
        if name.startswith("test_"):
            test()
    print("ok")
