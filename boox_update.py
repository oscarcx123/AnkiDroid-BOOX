# SPDX-License-Identifier: GPL-3.0-or-later
"""Apply the frozen BOOX patch to a new upstream checkout without changing the active checkout."""
import argparse
import hashlib
import os
import shutil
import tempfile
from pathlib import Path
import re
import subprocess
import sys

ROOT = Path(__file__).resolve().parent
UPSTREAM = "https://github.com/ankidroid/Anki-Android.git"
STABLE = r"v(\d+)\.(\d+)\.(\d+)"


def git(*args, cwd=ROOT):
    return subprocess.check_output(["git", *args], cwd=cwd).decode("utf-8").strip()


def version(tag):
    return tuple(map(int, re.fullmatch(STABLE, tag).groups()))


BASE = "v2.25.3"
PATCH = ROOT / "patches" / "AnkiDroid-BOOX-2.25.3-R8.patch"
DIGEST = "2c5f05a88eaf1715e6a209383895ba65802b15e6bfe6dcdfa8e52aadf23e4d17"
R8_TREE = "0509ec72a2571880d494b4d14652bea6315c67df"


def apply_patch(target, dest=None):
    ref = "refs/tags/" + target
    git("fetch", "--no-tags", UPSTREAM, ref)
    commit = git("rev-parse", "FETCH_HEAD^{commit}")
    print("Upstream:", target, commit, flush=True)
    # A temporary index allows checking the same patch without changing the user's files.
    with tempfile.TemporaryDirectory() as tmp:
        env = dict(os.environ, GIT_INDEX_FILE=str(Path(tmp) / "index"))
        subprocess.run(["git", "read-tree", commit], cwd=ROOT, env=env, check=True)
        command = ["git", "apply", "--cached"]
        if target != BASE:
            command.append("--3way")
        subprocess.run([*command, str(PATCH)], cwd=ROOT, env=env, check=True)
        tree = subprocess.check_output(["git", "write-tree"], cwd=ROOT, env=env, text=True).strip()
    if target == BASE and tree != R8_TREE:
        raise SystemExit("The patched tree differs from the verified R8 source")
    print("Patched tree:", tree, flush=True)
    if dest is not None:
        candidate = git("commit-tree", tree, "-p", commit, "-m", f"Apply BOOX R8 to {target}")
        git("worktree", "add", "--detach", str(dest), candidate)
        print("Candidate:", dest)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["latest", "export", "check", "stage"])
    parser.add_argument("target", nargs="?")
    parser.add_argument("--out", type=Path)
    args = parser.parse_args()
    base = BASE
    print("Upstream base:", base, flush=True)
    if args.action == "latest":
        tags = git("ls-remote", "--tags", "--refs", UPSTREAM, "v*").splitlines()
        stable = [line.split("/")[-1] for line in tags if re.fullmatch(STABLE, line.split("/")[-1])]
        latest = max(stable, key=version)
        print("Latest stable:", latest, "upgrade available" if version(latest) > version(base) else "current")
        return
    if hashlib.sha256(PATCH.read_bytes()).hexdigest() != DIGEST:
        parser.error("BOOX patch checksum mismatch")
    if args.action == "export":
        out = (args.out or ROOT / "boox-patches" / "R8").resolve()
        out.mkdir(parents=True, exist_ok=False)
        print(shutil.copyfile(PATCH, out / PATCH.name))
        return
    target = args.target
    if not target or not re.fullmatch(STABLE, target) or version(target) < version(base):
        parser.error("Specify a stable version at or after " + base)
    dest = None
    if args.action == "stage":
        dest = (args.out or ROOT.parent / ("boox-" + target)).resolve()
        if dest.exists() or ROOT in dest.parents:
            parser.error("Choose a new directory outside this checkout")
    apply_patch(target, dest)


if __name__ == "__main__":
    try:
        sys.exit(main())
    except subprocess.CalledProcessError as exc:
        sys.exit(exc.returncode)
