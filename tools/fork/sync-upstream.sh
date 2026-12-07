#!/usr/bin/env bash
# Merge an upstream release tag into a new branch sync/<tag>. See docs/fork/MAINTENANCE.md, Task 1.
# Usage: tools/fork/sync-upstream.sh [tag]   (default: newest upstream release tag)
set -euo pipefail
cd "$(dirname "$0")/../.."
[ -z "$(git status --porcelain --untracked-files=no)" ] || { echo "Working tree not clean."; exit 1; }
git checkout -q master
git fetch -q upstream --tags
TAG="${1:-$(gh release list -R NightscoutFoundation/xDrip --limit 1 --json tagName --jq '.[0].tagName')}"
git rev-parse -q --verify "refs/tags/$TAG" >/dev/null || { echo "Unknown tag $TAG"; exit 1; }
if git merge-base --is-ancestor "$TAG" master; then echo "Already contains $TAG"; exit 0; fi
PREV="$(git describe --tags --abbrev=0 --match '20[0-9][0-9].[0-9][0-9].[0-9][0-9]' master)"
echo "Merging upstream $TAG (fork is on $PREV)"
git checkout -q -B "sync/$TAG"
if git merge --no-ff --no-edit -m "Merge upstream release $TAG" "$TAG"; then
  echo "Merged cleanly."
else
  echo; echo "CONFLICTS - resolve using docs/fork/FORK-CHANGES.md:"; git diff --name-only --diff-filter=U
  exit 2
fi
echo; echo "Upstream changes to alert/notification code since $PREV:"
git log --oneline "$PREV..$TAG" -- \
  app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/AlertPlayer.java \
  app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/Notifications.java \
  app/src/main/java/com/eveningoutpost/dexdrip/utilitymodels/XdripNotification.java \
  app/src/main/java/com/eveningoutpost/dexdrip/services/MissedReadingService.java \
  app/src/main/java/com/eveningoutpost/dexdrip/services/SnoozeOnNotificationDismissService.java \
  app/src/main/java/com/eveningoutpost/dexdrip/models/BgReading.java || true
echo; echo "FORK hooks present: $(git grep -c 'FORK:' -- app/ | awk -F: '{s+=$2} END {print s}')"
if head -n 1 README.md | grep -q 'FORK:'; then echo "Front-page note present (README.md line 1)."
else echo "WARNING: the fork's note is not on line 1 of README.md. Put it back (FORK-CHANGES.md, 'The GitHub front page')."; fi
echo "Next: full test suite, then merge into master (MAINTENANCE.md Task 1 step 5)."
