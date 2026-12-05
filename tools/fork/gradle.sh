#!/usr/bin/env bash
# Run Gradle on the current working tree, in the fast Linux-side mirror.
# Usage: tools/fork/gradle.sh <gradle args>
#   tools/fork/gradle.sh assembleProdRelease testProdReleaseUnitTest          (full suite, ~6 min)
#   tools/fork/gradle.sh :app:testProdReleaseUnitTest --tests '*AscendingOtherAlertsTest'
# Test reports: ~/xdrip-build/app/build/reports/tests/testProdReleaseUnitTest/index.html
set -euo pipefail
source "$(dirname "$0")/env.sh"
"$XDRIP_SRC/tools/fork/mirror.sh"
cd "$XDRIP_BUILD"
exec ./gradlew --no-daemon "$@"
