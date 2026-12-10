# =============================================================================
#  LIVE DEMO: the injected boundary defect (Windows)
#
#  Starts the backend with --app.demo.inject-boundary-defect=true. The coupon
#  minimum-order check then uses ">" instead of ">=", so the BVA test
#  "COUP-04 SAVE20 with order amount exactly 2000.00 -> 200" FAILS with 400.
#
#    .\run-demo-defect.ps1                      BVA tests against the defective backend (default)
#    .\run-demo-defect.ps1 -Groups demo-defect  only the one demo test
#
#  Then show the fix:  .\run-all.ps1 -Groups bva   -> everything passes again.
# =============================================================================
param([string]$Groups = "bva", [switch]$NoOpen)

$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
& (Join-Path $Root "run-all.ps1") -InjectDefect -Groups $Groups -NoOpen:$NoOpen @args
$code = $LASTEXITCODE

Write-Host ""
if ($code -ne 0) {
    Write-Host "Expected: COUP-04 fails because the backend wrongly rejects an order amount of exactly 2000.00." -ForegroundColor Yellow
    Write-Host "Now run .\run-all.ps1 -Groups bva (backend without the defect) to show the fix." -ForegroundColor Yellow
} else {
    Write-Host "Unexpected: no test failed. Check that /api/health showed boundaryDefectInjected=true." -ForegroundColor Red
}
exit $code
