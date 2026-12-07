#!/usr/bin/env bash
# Linux/macOS equivalent of check.ps1 (unit + integration; add --e2e for live smoke test).
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
(cd "$root/backend" && ./mvnw -B -q verify)
(cd "$root/frontend" && { [ -d node_modules ] || npm ci --no-audit --no-fund; } && npm test && npm run build)
if [ "${1:-}" = "--e2e" ]; then
  docker rm -f fdd-smoke-mongo >/dev/null 2>&1 || true
  docker run -d --name fdd-smoke-mongo -p 27018:27017 mongo:7 >/dev/null
  trap 'kill ${API_PID:-0} 2>/dev/null || true; docker rm -f fdd-smoke-mongo >/dev/null 2>&1 || true' EXIT
  sleep 6
  MONGODB_URI=mongodb://localhost:27018/fdd_smoke java -jar "$root/backend/target/verify-1.0.0.jar" --server.port=8089 & API_PID=$!
  for _ in $(seq 40); do curl -sf localhost:8089/actuator/health >/dev/null && break; sleep 1; done
  node "$root/scripts/smoke.mjs" http://localhost:8089
fi
echo "All checks passed"
