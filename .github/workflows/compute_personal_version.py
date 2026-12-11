#!/usr/bin/env python3
"""Compute the next stable patch version for the personal fork build."""

import re
import subprocess
from pathlib import Path


def parse_version(value: str) -> tuple[int, int, int] | None:
    match = re.fullmatch(r"(\d+)\.(\d+)\.(\d+)", value)
    if match is None:
        return None
    return tuple(int(part) for part in match.groups())


def main() -> None:
    properties = Path("gradle.properties").read_text(encoding="utf-8")
    base_match = re.search(r"^version\.name=([^-\s]+)", properties, re.MULTILINE)
    if base_match is None:
        raise SystemExit("version.name is missing from gradle.properties")
    base = parse_version(base_match.group(1))
    if base is None:
        raise SystemExit(f"version.name has no stable base version: {base_match.group(1)}")

    refs = subprocess.run(
        ["git", "ls-remote", "--tags", "origin"],
        check=True,
        text=True,
        stdout=subprocess.PIPE,
    ).stdout.splitlines()

    major, minor, base_patch = base
    series_pattern = re.compile(rf"refs/tags/v{major}\.{minor}\.(\d+)$")
    patches = []
    for ref in refs:
        match = series_pattern.search(ref)
        if match is not None:
            patches.append(int(match.group(1)))

    if not patches or max(patches) < base_patch:
        patch = base_patch
    else:
        patch = max(patches) + 1

    print(f"{major}.{minor}.{patch}")


if __name__ == "__main__":
    main()
