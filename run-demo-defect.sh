#!/usr/bin/env bash
# =============================================================================
#  LIVE DEMO: the injected boundary defect (macOS / Linux)
#
#  Starts the backend with --app.demo.inject-boundary-defect=true. The coupon
#  minimum-order check then uses ">" instead of ">=", so the BVA test
#  "COUP-04 SAVE20 with order amount exactly 2000.00 → 200" FAILS with 400.
#
#    ./run-demo-defect.sh                  run the BVA tests (default) against the defective backend
#    ./run-demo-defect.sh -Dgroups=demo-defect   only the one demo test
#
#  Then show the fix:  ./run-all.sh -Dgroups=bva   → everything passes again.
# =============================================================================
ROOT="$(cd "$(dirname "$0")" && pwd)"
[ $# -eq 0 ] && set -- -Dgroups=bva

INJECT_DEFECT=true "$ROOT/run-all.sh" "$@"
EXIT=$?

echo
if [ $EXIT -ne 0 ]; then
  printf '\033[1;33m%s\033[0m\n' "Expected: COUP-04 fails because the backend wrongly rejects an order amount of exactly 2000.00."
  printf '\033[1;33m%s\033[0m\n' "Now run ./run-all.sh -Dgroups=bva (backend without the defect) to show the fix."
else
  printf '\033[1;31m%s\033[0m\n' "Unexpected: no test failed. Check that /api/health showed boundaryDefectInjected=true."
fi
exit $EXIT
