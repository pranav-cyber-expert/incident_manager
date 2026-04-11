param(
    [string] $GatewayBaseUrl = "http://127.0.0.1:18090",
    [string] $IncidentBaseUrl = "http://127.0.0.1:18080",
    [string] $DatabaseContainer = "ims-postgres"
)

$ErrorActionPreference = "Stop"

function Write-Step {
    param([string] $Message)
    Write-Host ""
    Write-Host "==> $Message"
}

function Wait-HttpOk {
    param(
        [string] $Url,
        [int] $TimeoutSeconds = 120
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $response = Invoke-WebRequest -UseBasicParsing -Uri $Url -TimeoutSec 5
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 300) {
                return
            }
        } catch {
            Start-Sleep -Seconds 3
        }
    }

    throw "Timed out waiting for $Url"
}

function Invoke-LoginWithRetry {
    param(
        [string] $Url,
        [string] $Body,
        [int] $TimeoutSeconds = 120
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        try {
            return Invoke-RestMethod -Method Post -Uri $Url -ContentType "application/json" -Body $Body -TimeoutSec 10
        } catch {
            Start-Sleep -Seconds 3
        }
    }

    throw "Timed out waiting for login at $Url"
}

Write-Step "Waiting for gateway health"
Wait-HttpOk "$GatewayBaseUrl/actuator/health"

Write-Step "Logging in as seeded service desk user"
$loginBody = @{
    email = "service.desk@ims.local"
    password = "password123"
} | ConvertTo-Json -Compress
$token = Invoke-LoginWithRetry -Url "$IncidentBaseUrl/auth/login" -Body $loginBody
if ([string]::IsNullOrWhiteSpace($token)) {
    throw "Login did not return a JWT"
}

Write-Step "Verifying gateway rejects unauthenticated reporting request"
try {
    Invoke-WebRequest -UseBasicParsing -Uri "$GatewayBaseUrl/gateway/reporting/analytics/operational" -TimeoutSec 10 | Out-Null
    throw "Expected unauthenticated gateway request to fail"
} catch {
    if ($_.Exception.Response.StatusCode.value__ -ne 403 -and $_.Exception.Response.StatusCode.value__ -ne 401) {
        throw
    }
}

Write-Step "Creating incident through incident manager"
$caseBody = @{
    title = "Compose smoke test incident $(Get-Date -Format 'yyyyMMddHHmmss')"
    description = "Validating Docker Compose event flow"
    severity = "HIGH"
    assignmentGroupId = 1
} | ConvertTo-Json -Compress
$headers = @{ Authorization = "Bearer $token" }
$createdCase = Invoke-RestMethod -Method Post -Uri "$IncidentBaseUrl/cases" -ContentType "application/json" -Headers $headers -Body $caseBody
if (-not $createdCase.id) {
    throw "Case creation did not return an id"
}
Write-Host "Created case id: $($createdCase.id)"

Write-Step "Waiting for outbox publish"
$published = $false
for ($i = 0; $i -lt 30; $i++) {
    $outboxStatus = docker exec $DatabaseContainer psql -U postgres -d incident_db -t -A -c "select status from outbox_events where aggregate_id = $($createdCase.id) and event_type = 'CASE_CREATED' order by id desc limit 1;"
    if (($outboxStatus | Select-Object -Last 1).Trim() -eq "PUBLISHED") {
        $published = $true
        break
    }
    Start-Sleep -Seconds 2
}
if (-not $published) {
    throw "Outbox event was not published for case $($createdCase.id)"
}

Write-Step "Waiting for reporting and SLA projections through gateway"
for ($i = 0; $i -lt 30; $i++) {
    try {
        $reporting = Invoke-RestMethod -Uri "$GatewayBaseUrl/gateway/reporting/analytics/operational" -Headers $headers -TimeoutSec 10
        $slaSummary = Invoke-RestMethod -Uri "$GatewayBaseUrl/gateway/sla/severity-summary" -Headers $headers -TimeoutSec 10
        $slaHigh = $slaSummary | Where-Object { $_.severity -eq "HIGH" }

        if ($reporting.totalIncidents -ge 1 -and $slaHigh.totalIncidents -ge 1) {
            Write-Host "Reporting total incidents: $($reporting.totalIncidents)"
            Write-Host "SLA HIGH incidents: $($slaHigh.totalIncidents)"
            Write-Step "Smoke test passed"
            exit 0
        }
    } catch {
        Write-Host "Projection read not ready yet: $($_.Exception.Message)"
    }
    Start-Sleep -Seconds 2
}

throw "Projection verification did not complete in time"
