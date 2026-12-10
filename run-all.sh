#!/usr/bin/env bash
# =============================================================================
#  ShopSphere REST Assured demo – run everything (macOS / Linux)
#
#    ./run-all.sh                     build + start backend (H2), run ALL tests, open report, stop backend
#    ./run-all.sh -Dgroups=bva        pass any Maven option to the test run (here: only BVA tests)
#
#  Environment variables:
#    INJECT_DEFECT=true   start the backend with the demo boundary defect (used by run-demo-defect.sh)
#    REUSE_BACKEND=1      do not start/stop a backend; test the one already running on BASE_URL
#    BASE_URL=...         default http://localhost:8080
#    NO_OPEN=1            do not open the report in a browser (CI)
# =============================================================================
set -u

ROOT="$(cd "$(dirname "$0")" && pwd)"
BASE_URL="${BASE_URL:-http://localhost:8080}"
INJECT_DEFECT="${INJECT_DEFECT:-false}"
REUSE_BACKEND="${REUSE_BACKEND:-0}"
LOG_DIR="$ROOT/logs"
BACKEND_LOG="$LOG_DIR/backend.log"
REPORT="$ROOT/api-tests/target/reports/surefire.html"
BACKEND_PID=""

info()  { printf '\033[1;36m==> %s\033[0m\n' "$*"; }
warn()  { printf '\033[1;33m!!  %s\033[0m\n' "$*"; }
fail()  { printf '\033[1;31mXX  %s\033[0m\n' "$*"; exit 1; }

health() { curl -s --max-time 2 "$BASE_URL/api/health" 2>/dev/null; }

stop_backend() {
  if [ -n "$BACKEND_PID" ] && kill -0 "$BACKEND_PID" 2>/dev/null; then
    info "Stopping backend (pid $BACKEND_PID)"
    kill "$BACKEND_PID" 2>/dev/null
    for _ in $(seq 1 20); do kill -0 "$BACKEND_PID" 2>/dev/null || break; sleep 0.5; done
    kill -9 "$BACKEND_PID" 2>/dev/null || true
  fi
}
trap stop_backend EXIT INT TERM

# ---------------------------------------------------------------- 1. prerequisites
command -v java >/dev/null 2>&1 || fail "Java not found. Install JDK 17+ and set JAVA_HOME (see README → Prerequisites)."
JAVA_MAJOR=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d. -f1)
[ "${JAVA_MAJOR:-0}" -ge 17 ] 2>/dev/null || fail "Java 17+ required, found: $(java -version 2>&1 | head -1)"
command -v curl >/dev/null 2>&1 || fail "curl is required."
chmod +x "$ROOT/backend/mvnw" "$ROOT/api-tests/mvnw" 2>/dev/null || true
mkdir -p "$LOG_DIR"

# ---------------------------------------------------------------- 2. backend
if [ "$REUSE_BACKEND" = "1" ]; then
  info "REUSE_BACKEND=1 → testing the backend already running at $BASE_URL"
  health | grep -q '"UP"' || fail "No healthy backend at $BASE_URL"
else
  if health | grep -q '"status"'; then
    fail "Something is already answering on $BASE_URL. Stop it first (or run with REUSE_BACKEND=1)."
  fi

  info "Building backend jar (first run downloads dependencies, ~1–3 min)"
  (cd "$ROOT/backend" && ./mvnw -q -B -DskipTests package) || fail "Backend build failed."
  JAR=$(ls "$ROOT"/backend/target/*.jar 2>/dev/null | grep -v '\.original$' | head -1)
  [ -n "$JAR" ] || fail "Backend jar not found in backend/target."

  PORT=$(echo "$BASE_URL" | sed -E 's#.*:([0-9]+).*#\1#'); [[ "$PORT" =~ ^[0-9]+$ ]] || PORT=8080
  info "Starting backend: profile=test (H2 in-memory), port=$PORT, inject-boundary-defect=$INJECT_DEFECT"
  java -jar "$JAR" --spring.profiles.active=test --server.port="$PORT" \
       --app.demo.inject-boundary-defect="$INJECT_DEFECT" > "$BACKEND_LOG" 2>&1 &
  BACKEND_PID=$!

  info "Waiting for $BASE_URL/api/health = UP (max 120 s)"
  for i in $(seq 1 120); do
    if health | grep -q '"UP"'; then break; fi
    kill -0 "$BACKEND_PID" 2>/dev/null || { tail -30 "$BACKEND_LOG"; fail "Backend stopped during start-up (log: $BACKEND_LOG)"; }
    sleep 1
    [ "$i" -eq 120 ] && { tail -30 "$BACKEND_LOG"; fail "Backend did not become healthy in 120 s (log: $BACKEND_LOG)"; }
  done
  info "Backend is UP: $(health)"
fi

# ---------------------------------------------------------------- 3. tests
info "Running REST Assured tests: mvnw test $*"
(cd "$ROOT/api-tests" && ./mvnw -B test -DbaseUrl="$BASE_URL" "$@")
TEST_EXIT=$?

# ---------------------------------------------------------------- 4. report
info "Generating HTML report"
(cd "$ROOT/api-tests" && ./mvnw -q -B surefire-report:report-only site -DgenerateReports=false) \
  || warn "Report generation failed (test results are still in api-tests/target/surefire-reports)."

# The report location differs between plugin versions; take the first that exists.
for candidate in "$ROOT/api-tests/target/reports/surefire.html" "$ROOT/api-tests/target/site/surefire.html" \
                 "$ROOT/api-tests/target/site/surefire-report.html"; do
  [ -f "$candidate" ] && { REPORT="$candidate"; break; }
done
if [ -f "$REPORT" ]; then
  info "Report: $REPORT"
  if [ "${NO_OPEN:-0}" != "1" ]; then
    if command -v open >/dev/null 2>&1; then open "$REPORT"
    elif command -v xdg-open >/dev/null 2>&1; then xdg-open "$REPORT" >/dev/null 2>&1 &
    fi
  fi
fi

if [ $TEST_EXIT -eq 0 ]; then info "ALL TESTS PASSED"; else warn "SOME TESTS FAILED (exit code $TEST_EXIT) – see the report"; fi
exit $TEST_EXIT
