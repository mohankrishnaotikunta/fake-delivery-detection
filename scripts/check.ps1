# One-command verification: backend tests, frontend tests + build, (optionally) live e2e smoke test.
#   ./scripts/check.ps1            # unit + integration (no database needed)
#   ./scripts/check.ps1 -E2E       # also starts MongoDB in Docker, boots the API, runs scripts/smoke.mjs
param([switch]$E2E)
$ErrorActionPreference = 'Continue'  # native stderr (JVM warnings) is not an error; exit codes are checked in Step
$root = Split-Path $PSScriptRoot -Parent
function Step($name, $block) { Write-Host "`n=== $name ===" -ForegroundColor Cyan; $global:LASTEXITCODE = 0; & $block; if ($LASTEXITCODE -ne 0) { throw "$name failed" } }

Push-Location "$root/backend"; try { Step 'Backend tests' { .\mvnw.cmd -B -q verify } } finally { Pop-Location }
Push-Location "$root/frontend"; try {
  if (-not (Test-Path node_modules)) { Step 'npm ci' { npm ci --no-audit --no-fund } }
  Step 'Frontend tests' { npm test }
  Step 'Frontend build' { npm run build }
} finally { Pop-Location }

if ($E2E) {
  $cname = 'fdd-smoke-mongo'; $api = $null
  try {
    $null = docker rm -f $cname 2>&1
    Step 'Start MongoDB' { $null = docker run -d --name $cname -p 27018:27017 mongo:7 }
    Start-Sleep 6
    $env:MONGODB_URI = 'mongodb://localhost:27018/fdd_smoke'
    $api = Start-Process -PassThru -WindowStyle Hidden java -ArgumentList '-jar', "$root/backend/target/verify-1.0.0.jar", '--server.port=8089'
    for ($i = 0; $i -lt 40; $i++) { try { if ((Invoke-RestMethod http://localhost:8089/actuator/health).status -eq 'UP') { break } } catch {}; Start-Sleep 1 }
    Step 'E2E smoke test' { node "$root/scripts/smoke.mjs" http://localhost:8089 }
  } finally {
    if ($api) { Stop-Process -Id $api.Id -Force -ErrorAction SilentlyContinue }
    $null = docker rm -f $cname 2>&1
    Remove-Item Env:MONGODB_URI -ErrorAction SilentlyContinue
  }
}
Write-Host "`nAll checks passed" -ForegroundColor Green
