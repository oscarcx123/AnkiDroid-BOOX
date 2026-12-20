# SPDX-License-Identifier: GPL-3.0-or-later
"""Replay the linear downstream commits without changing the active checkout."""
import argparse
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


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["latest", "export", "check", "stage"])
    parser.add_argument("target", nargs="?")
    parser.add_argument("--base", help="Override the nearest upstream version tag")
    parser.add_argument("--out", type=Path)
    args = parser.parse_args()
    base = args.base or git("describe", "--tags", "--match", "v[0-9]*", "--abbrev=0", "--first-parent")
    if not re.fullmatch(STABLE, base):
        parser.error("Expected a stable base tag vX.Y.Z")
    print("Upstream base:", base, flush=True)
    if args.action == "latest":
        tags = git("ls-remote", "--tags", "--refs", UPSTREAM, "v*").splitlines()
        stable = [line.split("/")[-1] for line in tags if re.fullmatch(STABLE, line.split("/")[-1])]
        latest = max(stable, key=version)
        print("Latest stable:", latest, "upgrade available" if version(latest) > version(base) else "current")
        return
    if git("status", "--porcelain"):
        parser.error("Commit or stash local changes first")
    span = base + "..HEAD"
    git("merge-base", "--is-ancestor", base, "HEAD")
    if git("rev-list", "--merges", span) or not git("rev-list", span):
        parser.error("Expected a nonempty linear downstream series")
    if args.action == "export":
        out = (args.out or ROOT / "boox-patches" / git("rev-parse", "--short", "HEAD")).resolve()
        out.mkdir(parents=True, exist_ok=False)
        print(git("format-patch", "--full-index", "--binary", "-o", str(out), span))
        return
    target = args.target
    if not target or not re.fullmatch(STABLE + r"(?:(?:alpha|beta|rc)\d+)?", target):
        parser.error("Specify a version tag")
    if args.action == "stage" and (not re.fullmatch(STABLE, target) or version(target) <= version(base)):
        parser.error("Only newer stable releases can be staged")
    ref = "refs/tags/" + target
    if subprocess.run(["git", "show-ref", "--verify", "--quiet", ref], cwd=ROOT).returncode:
        git("fetch", "--no-tags", UPSTREAM, ref + ":" + ref)
    print("Target:", target, git("rev-parse", ref + "^{commit}"))
    ours = set(git("diff", "--name-only", base, "HEAD").splitlines())
    theirs = set(git("diff", "--no-renames", "--name-only", base, ref).splitlines())
    storage = sorted(path for path in theirs if path.endswith(("/SetupStorage.kt", "/CollectionHelper.kt", "/AndroidManifest.xml", "/SelectStoragePermissionsTest.kt")))
    if storage:
        print("Shared collection compatibility review:", *storage, sep="\n", flush=True)
    print("Review overlapping files even after a clean merge:", *sorted(ours & theirs), sep="\n", flush=True)
    if args.action == "check":
        return subprocess.run(["git", "merge-tree", "--write-tree", "--merge-base=" + base, ref, "HEAD"], cwd=ROOT).returncode
    dest = (args.out or ROOT.parent / ("boox-" + target)).resolve()
    if dest.exists() or ROOT in dest.parents:
        parser.error("Choose a new directory outside this checkout")
    commits = git("rev-list", "--reverse", span).splitlines()
    git("worktree", "add", "-b", "codex/boox-" + target, str(dest), ref)
    print("Candidate:", dest, flush=True)
    result = subprocess.run(["git", "cherry-pick", *commits], cwd=dest)
    if result.returncode:
        print("Resolve in the candidate directory, then git cherry-pick --continue or --abort")
    else:
        print("Build and test the candidate before publishing. No push or installation performed.")
    return result.returncode


if __name__ == "__main__":
    try:
        sys.exit(main())
    except subprocess.CalledProcessError as exc:
        sys.exit(exc.returncode)
