#!/usr/bin/env python3
"""Compute the next available stable version for the personal fork build."""

import re
import subprocess

UPSTREAM_REPO = "https://github.com/open-ani/animeko.git"
STABLE_TAG = re.compile(r"refs/tags/v(\d+)\.(\d+)\.(\d+)$")


def stable_tags(remote: str) -> set[tuple[int, int, int]]:
    refs = subprocess.run(
        ["git", "ls-remote", "--tags", remote],
        check=True,
        text=True,
        stdout=subprocess.PIPE,
    ).stdout.splitlines()

    versions = set()
    for ref in refs:
        match = STABLE_TAG.search(ref)
        if match is not None:
            versions.add(tuple(int(part) for part in match.groups()))
    return versions


def main() -> None:
    upstream_tags = stable_tags(UPSTREAM_REPO)
    if not upstream_tags:
        raise SystemExit("no stable upstream tags found")

    major, minor, patch = max(upstream_tags)
    origin_tags = stable_tags("origin")
    while (major, minor, patch) in origin_tags:
        patch += 1

    print(f"{major}.{minor}.{patch}")


if __name__ == "__main__":
    main()
