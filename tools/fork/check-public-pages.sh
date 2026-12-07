#!/usr/bin/env bash
# Fork-only (D20, D21). Checks the pages a visitor to the GitHub repository is sent to:
#   1. the fork's note is still on line 1 of the root README.md;
#   2. that note and docs/fork/README.md name no folder on the owner's PC;
#   3. no tracked file contains this PC's user name.
# Run it from the project on the build PC (check 3 uses the logged-in user's name).
# Exit code 1 when something is wrong. Called by sync-upstream.sh; see CLAUDE.md workflow step 5.
set -u
cd "$(git rev-parse --show-toplevel)"
bad=0
# Drive paths (not URLs), UNC paths, home and mount paths, and this PC's own folder names.
PC_PATHS='(^|[^A-Za-z])[A-Za-z]:[\\/]|\\\\|~/|/home/|/mnt/|wsl|ubuntu|CodeProjects|xdrip-signing'

if ! head -n 1 README.md | grep -q 'FORK:'; then
  echo "FAIL: the fork's note is not on line 1 of README.md (FORK-CHANGES.md, 'The GitHub front page')."; bad=1
fi
if awk '/^# /{exit} {print}' README.md | grep -n -i -E "$PC_PATHS"; then
  echo "FAIL: the note at the top of README.md names a folder on the owner's PC (D21)."; bad=1
fi
if grep -n -i -E "$PC_PATHS" docs/fork/README.md; then
  echo "FAIL: docs/fork/README.md names a folder on the owner's PC (D21)."; bad=1
fi
if git grep -n -i -w -e "$(id -un)" -- . >/dev/null; then
  git grep -l -i -w -e "$(id -un)" -- .
  echo "FAIL: the files above contain this PC's user name (D21)."; bad=1
fi
[ "$bad" = 0 ] && echo "Public pages OK: front-page note present, no PC folders in the two READMEs, no PC user name in the repository."
exit "$bad"
