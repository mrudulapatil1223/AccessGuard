param([string]$Origin = 'http://127.0.0.1:8080')
$ErrorActionPreference = 'Stop'
for ($Attempt = 0; $Attempt -lt 30; $Attempt++) {
    try {
        if ((Invoke-RestMethod "$Origin/health" -TimeoutSec 2).status -eq 'UP') { exit 0 }
    } catch {
        Start-Sleep -Seconds 2
    }
}
throw 'AccessGuard readiness check timed out.'
