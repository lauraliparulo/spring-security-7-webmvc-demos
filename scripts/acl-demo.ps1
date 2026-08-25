$ErrorActionPreference = 'Stop'

$baseUrl = if ($env:BASE_URL) { $env:BASE_URL } else { 'http://localhost:8080' }
$aliceUser = if ($env:ALICE_USER) { $env:ALICE_USER } else { 'alice' }
$alicePass = if ($env:ALICE_PASS) { $env:ALICE_PASS } else { 'password' }
$bobUser = if ($env:BOB_USER) { $env:BOB_USER } else { 'bob' }
$bobPass = if ($env:BOB_PASS) { $env:BOB_PASS } else { 'password' }
$carolUser = if ($env:CAROL_USER) { $env:CAROL_USER } else { 'carol' }
$carolPass = if ($env:CAROL_PASS) { $env:CAROL_PASS } else { 'password' }

$useColor = -not $env:NO_COLOR
$failures = 0

function Write-Header {
    param([string]$Text)
    if ($useColor) {
        Write-Host "`n== $Text ==" -ForegroundColor Blue
    } else {
        Write-Host "`n== $Text =="
    }
}

function Write-Info {
    param([string]$Text)
    if ($useColor) {
        Write-Host "[INFO] $Text" -ForegroundColor Cyan
    } else {
        Write-Host "[INFO] $Text"
    }
}

function Write-Pass {
    param([string]$Text)
    if ($useColor) {
        Write-Host "[PASS] $Text" -ForegroundColor Green
    } else {
        Write-Host "[PASS] $Text"
    }
}

function Write-Warn {
    param([string]$Text)
    if ($useColor) {
        Write-Host "[WARN] $Text" -ForegroundColor Yellow
    } else {
        Write-Host "[WARN] $Text"
    }
}

function Write-Fail {
    param([string]$Text)
    if ($useColor) {
        Write-Host "[FAIL] $Text" -ForegroundColor Red
    } else {
        Write-Host "[FAIL] $Text"
    }
}

function Invoke-Api {
    param(
        [string]$Method,
        [string]$User,
        [string]$Pass,
        [string]$Endpoint,
        [object]$Payload = $null
    )

    $url = "$baseUrl$Endpoint"
    $pair = "{0}:{1}" -f $User, $Pass
    $auth = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes($pair))

    $headers = @{
        Authorization = "Basic $auth"
    }

    if ($null -ne $Payload) {
        $headers['Content-Type'] = 'application/json'
    }

    try {
        if ($null -ne $Payload) {
            $bodyJson = $Payload | ConvertTo-Json -Depth 5 -Compress
            $response = Invoke-WebRequest -Uri $url -Method $Method -Headers $headers -Body $bodyJson -UseBasicParsing
        } else {
            $response = Invoke-WebRequest -Uri $url -Method $Method -Headers $headers -UseBasicParsing
        }

        return [pscustomobject]@{
            Status = [int]$response.StatusCode
            Body = [string]$response.Content
        }
    } catch {
        $status = 0
        $body = ''

        if ($_.Exception.Response) {
            $status = [int]$_.Exception.Response.StatusCode.value__
            try {
                $stream = $_.Exception.Response.GetResponseStream()
                if ($stream) {
                    $reader = New-Object System.IO.StreamReader($stream)
                    $body = $reader.ReadToEnd()
                    $reader.Close()
                }
            } catch {
                $body = ''
            }
        }

        return [pscustomobject]@{
            Status = $status
            Body = [string]$body
        }
    }
}

function Assert-Status {
    param(
        [int]$Expected,
        [string]$Step,
        [object]$Result
    )

    if ($Result.Status -eq $Expected) {
        Write-Pass "$Step (HTTP $($Result.Status))"
        return $true
    }

    Write-Fail "$Step (expected HTTP $Expected, got $($Result.Status))"
    if ($Result.Body) {
        $oneLine = ($Result.Body -replace '\r?\n', ' ')
        if ($oneLine.Length -gt 200) {
            $oneLine = $oneLine.Substring(0, 200) + '...'
        }
        Write-Warn "Response: $oneLine"
    }
    $script:failures += 1
    return $false
}

function Get-IdFromJson {
    param([string]$Body)

    if (-not $Body) {
        return $null
    }

    try {
        $obj = $Body | ConvertFrom-Json
        if ($null -ne $obj.id) {
            return [string]$obj.id
        }
    } catch {
        if ($Body -match '"id"\s*:\s*(\d+)') {
            return $Matches[1]
        }
    }

    return $null
}

Write-Header 'Spring ACL Runtime Demo (Windows CMD/PowerShell)'
Write-Info "Target API: $baseUrl"
Write-Info 'Override values with BASE_URL/ALICE_PASS/BOB_PASS/CAROL_PASS'

Write-Header 'Step 1: Create album #1 as Alice'
$album1Payload = @{
    artist = 'Def Leppard'
    title = 'Pyromania'
    yearOfRelease = 1983
    genre = 'rock'
}
$r = Invoke-Api -Method 'POST' -User $aliceUser -Pass $alicePass -Endpoint '/api/albums' -Payload $album1Payload
if (-not (Assert-Status -Expected 200 -Step 'Create album #1' -Result $r)) { exit 1 }
$album1Id = Get-IdFromJson -Body $r.Body
if (-not $album1Id) {
    Write-Fail 'Could not parse album #1 id from response'
    exit 1
}
Write-Info "Album #1 id: $album1Id"

Write-Header 'Step 2: Grant Bob READ and Carol WRITE on album #1'
$r = Invoke-Api -Method 'POST' -User $aliceUser -Pass $alicePass -Endpoint "/api/albums/$album1Id/share?user=$bobUser&perm=READ"
Assert-Status -Expected 204 -Step "Grant $bobUser READ on album #1" -Result $r | Out-Null

$r = Invoke-Api -Method 'POST' -User $aliceUser -Pass $alicePass -Endpoint "/api/albums/$album1Id/share?user=$carolUser&perm=WRITE"
Assert-Status -Expected 204 -Step "Grant $carolUser WRITE on album #1" -Result $r | Out-Null

Write-Info "Demo matrix for album ${album1Id}:"
Write-Host "  - $bobUser = READ"
Write-Host "  - $carolUser = WRITE"

Write-Header 'Step 3: Verify Bob and Carol on album #1'
$r = Invoke-Api -Method 'GET' -User $bobUser -Pass $bobPass -Endpoint "/api/albums/$album1Id"
Assert-Status -Expected 200 -Step "$bobUser can READ album #1" -Result $r | Out-Null

$bobWritePayload = @{
    artist = 'Def Leppard'
    title = 'High n Dry'
    yearOfRelease = 1981
    genre = 'rock'
}
$r = Invoke-Api -Method 'PUT' -User $bobUser -Pass $bobPass -Endpoint "/api/albums/$album1Id" -Payload $bobWritePayload
Assert-Status -Expected 403 -Step "$bobUser cannot WRITE album #1" -Result $r | Out-Null

$carolWritePayload = @{
    artist = 'Def Leppard'
    title = 'Piromania (Remastered)'
    yearOfRelease = 1983
    genre = 'rock'
}
$r = Invoke-Api -Method 'PUT' -User $carolUser -Pass $carolPass -Endpoint "/api/albums/$album1Id" -Payload $carolWritePayload
Assert-Status -Expected 200 -Step "$carolUser can WRITE album #1" -Result $r | Out-Null

Write-Header 'Step 4: Prove object-specific ACL with album #2'
$album2Payload = @{
    artist = 'Poison'
    title = 'Flesh and Blood'
    yearOfRelease = 1991
    genre = 'rock'
}
$r = Invoke-Api -Method 'POST' -User $aliceUser -Pass $alicePass -Endpoint '/api/albums' -Payload $album2Payload
if (-not (Assert-Status -Expected 200 -Step 'Create album #2' -Result $r)) { exit 1 }
$album2Id = Get-IdFromJson -Body $r.Body
if (-not $album2Id) {
    Write-Fail 'Could not parse album #2 id from response'
    exit 1
}
Write-Info "Album #2 id: $album2Id"

$r = Invoke-Api -Method 'POST' -User $aliceUser -Pass $alicePass -Endpoint "/api/albums/$album2Id/share?user=$bobUser&perm=WRITE"
Assert-Status -Expected 204 -Step "Grant $bobUser WRITE on album #2" -Result $r | Out-Null

$bobWrite2Payload = @{
    artist = 'Poison'
    title = 'Native Tongue'
    yearOfRelease = 1993
    genre = 'rock'
}
$r = Invoke-Api -Method 'PUT' -User $bobUser -Pass $bobPass -Endpoint "/api/albums/$album2Id" -Payload $bobWrite2Payload
Assert-Status -Expected 200 -Step "$bobUser can WRITE album #2" -Result $r | Out-Null

Write-Header 'Summary'
if ($failures -eq 0) {
    Write-Pass 'Demo succeeded. ACL behavior is visible per object, principal, and permission.'
    Write-Info "Album #1: $bobUser=READ, $carolUser=WRITE"
    Write-Info "Album #2: $bobUser=WRITE"
    exit 0
}

Write-Fail "Demo completed with $failures failed checks"
exit 1
