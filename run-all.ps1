# =============================================================================
#  ShopSphere REST Assured demo - run everything (Windows PowerShell 5.1+ / PowerShell 7)
#
#    .\run-all.ps1                    build + start backend (H2), run ALL tests, open report, stop backend
#    .\run-all.ps1 -Groups bva        run only one tag (smoke, ep, bva, decision-table, state-transition,
#                                     security, schema, demo-defect); comma-separate for several
#    .\run-all.ps1 -InjectDefect      start the backend WITH the demo boundary defect
#    .\run-all.ps1 -ReuseBackend      test a backend that is already running (do not start/stop one)
#    .\run-all.ps1 -NoOpen            do not open the report in the browser
#    Any other arguments are passed to Maven, e.g.  .\run-all.ps1 "-Dtest=CouponTests"
#
#  If Windows blocks the script ("running scripts is disabled"), use run-all.cmd instead,
#  or run:  powershell -ExecutionPolicy Bypass -File .\run-all.ps1
# =============================================================================
param(
    [string]$Groups = "",
    [switch]$InjectDefect,
    [switch]$ReuseBackend,
    [switch]$NoOpen,
    [string]$BaseUrl = $(if ($env:BASE_URL) { $env:BASE_URL } else { "http://localhost:8080" })
)

$ErrorActionPreference = "Stop"
$Root       = Split-Path -Parent $MyInvocation.MyCommand.Path
$LogDir     = Join-Path $Root "logs"
$BackendLog = Join-Path $LogDir "backend.log"
$BackendErr = Join-Path $LogDir "backend-error.log"
$Report     = Join-Path $Root "api-tests\target\reports\surefire.html"
$MavenExtra = @($args)
$Backend    = $null
$Defect     = if ($InjectDefect) { "true" } else { "false" }

function Info($msg) { Write-Host "==> $msg" -ForegroundColor Cyan }
function Warn($msg) { Write-Host "!!  $msg" -ForegroundColor Yellow }
function Fail($msg) { Write-Host "XX  $msg" -ForegroundColor Red; Stop-Backend; exit 1 }

function Get-Health {
    try { return Invoke-RestMethod -Uri "$BaseUrl/api/health" -TimeoutSec 2 } catch { return $null }
}

function Stop-Backend {
    if ($script:Backend -and -not $script:Backend.HasExited) {
        Info "Stopping backend (pid $($script:Backend.Id))"
        Stop-Process -Id $script:Backend.Id -Force -ErrorAction SilentlyContinue
        $script:Backend.WaitForExit(10000) | Out-Null
    }
}

try {
    # ------------------------------------------------------------ 1. prerequisites
    if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
        Fail "Java not found. Install JDK 17+ and set JAVA_HOME (see README - Prerequisites)."
    }
    $javaVersion = (cmd /c "java -version 2>&1" | Select-Object -First 1)
    if ($javaVersion -match '"(\d+)') { $javaMajor = [int]$Matches[1] } else { $javaMajor = 0 }
    if ($javaMajor -lt 17) { Fail "Java 17+ required, found: $javaVersion" }
    New-Item -ItemType Directory -Force -Path $LogDir | Out-Null

    # ------------------------------------------------------------ 2. backend
    if ($ReuseBackend) {
        Info "ReuseBackend -> testing the backend already running at $BaseUrl"
        $h = Get-Health
        if (-not $h -or $h.status -ne "UP") { Fail "No healthy backend at $BaseUrl" }
    } else {
        if (Get-Health) { Fail "Something is already answering on $BaseUrl. Stop it first (or use -ReuseBackend)." }

        Info "Building backend jar (first run downloads dependencies, about 1-3 min)"
        Push-Location (Join-Path $Root "backend")
        & .\mvnw.cmd -q -B -DskipTests package
        $buildExit = $LASTEXITCODE
        Pop-Location
        if ($buildExit -ne 0) { Fail "Backend build failed." }

        $jar = Get-ChildItem (Join-Path $Root "backend\target") -Filter *.jar |
               Where-Object { $_.Name -notlike "*.original" } | Select-Object -First 1
        if (-not $jar) { Fail "Backend jar not found in backend\target." }

        $port = if ($BaseUrl -match ':(\d+)') { $Matches[1] } else { "8080" }
        Info "Starting backend: profile=test (H2 in-memory), port=$port, inject-boundary-defect=$Defect"
        $javaArgs = @("-jar", "`"$($jar.FullName)`"", "--spring.profiles.active=test",
                      "--server.port=$port", "--app.demo.inject-boundary-defect=$Defect")
        $script:Backend = Start-Process -FilePath "java" -ArgumentList $javaArgs -PassThru -NoNewWindow `
                          -RedirectStandardOutput $BackendLog -RedirectStandardError $BackendErr

        Info "Waiting for $BaseUrl/api/health = UP (max 120 s)"
        $up = $false
        for ($i = 1; $i -le 120; $i++) {
            $h = Get-Health
            if ($h -and $h.status -eq "UP") { $up = $true; break }
            if ($script:Backend.HasExited) {
                Get-Content $BackendLog -Tail 30 -ErrorAction SilentlyContinue
                Fail "Backend stopped during start-up (log: $BackendLog)"
            }
            Start-Sleep -Seconds 1
        }
        if (-not $up) {
            Get-Content $BackendLog -Tail 30 -ErrorAction SilentlyContinue
            Fail "Backend did not become healthy in 120 s (log: $BackendLog)"
        }
        Info "Backend is UP (boundaryDefectInjected=$($h.boundaryDefectInjected))"
    }

    # ------------------------------------------------------------ 3. tests
    $mvnArgs = @("-B", "test", "-DbaseUrl=$BaseUrl")
    if ($Groups) { $mvnArgs += "-Dgroups=$Groups" }
    $mvnArgs += $MavenExtra
    Info "Running REST Assured tests: mvnw $($mvnArgs -join ' ')"
    Push-Location (Join-Path $Root "api-tests")
    & .\mvnw.cmd @mvnArgs
    $testExit = $LASTEXITCODE

    # ------------------------------------------------------------ 4. report
    Info "Generating HTML report"
    & .\mvnw.cmd -q -B surefire-report:report-only site "-DgenerateReports=false"
    if ($LASTEXITCODE -ne 0) { Warn "Report generation failed (results are still in api-tests\target\surefire-reports)." }
    Pop-Location

    # The report location differs between plugin versions; take the first that exists.
    $candidates = @("api-tests\target\reports\surefire.html", "api-tests\target\site\surefire.html",
                    "api-tests\target\site\surefire-report.html") | ForEach-Object { Join-Path $Root $_ }
    $found = $candidates | Where-Object { Test-Path $_ } | Select-Object -First 1
    if ($found) { $Report = $found }
    if (Test-Path $Report) {
        Info "Report: $Report"
        if (-not $NoOpen) { Start-Process $Report }
    }

    if ($testExit -eq 0) { Info "ALL TESTS PASSED" } else { Warn "SOME TESTS FAILED (exit code $testExit) - see the report" }
    exit $testExit
}
finally {
    Stop-Backend
}
