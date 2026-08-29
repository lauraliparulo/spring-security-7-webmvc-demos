[CmdletBinding()]
param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$ClientId = "service-client",
    [string]$ClientSecret = "service-secret",
    [string]$Scope = "albums.read",
    [string]$ApiPath = "/api/albums",
    [switch]$TokenOnly
)

$ErrorActionPreference = "Stop"

function Get-AccessToken {
    param(
        [string]$TokenEndpoint,
        [string]$OAuthClientId,
        [string]$OAuthClientSecret,
        [string]$OAuthScope
    )

    $pair = "${OAuthClientId}:${OAuthClientSecret}"
    $credentials = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes($pair))
    $response = Invoke-RestMethod -Method Post -Uri $TokenEndpoint -Headers @{
        Authorization = "Basic $credentials"
    } -ContentType "application/x-www-form-urlencoded" `
        -Body "grant_type=client_credentials&scope=$([uri]::EscapeDataString($OAuthScope))"

    if ([string]::IsNullOrWhiteSpace($response.access_token)) {
        throw "The authorization server response did not include an access_token."
    }

    return $response.access_token
}

$normalizedBaseUrl = $BaseUrl.TrimEnd("/")
$token = Get-AccessToken -TokenEndpoint "$normalizedBaseUrl/oauth2/token" `
    -OAuthClientId $ClientId -OAuthClientSecret $ClientSecret -OAuthScope $Scope

if ($TokenOnly) {
    $token
    return
}

$normalizedApiPath = "/" + $ApiPath.TrimStart("/")
Write-Host "Access token: $token"
Write-Host "Calling $normalizedBaseUrl$normalizedApiPath with an OAuth2 bearer token..."
Invoke-RestMethod -Method Get -Uri "$normalizedBaseUrl$normalizedApiPath" -Headers @{
    Authorization = "Bearer $token"
    Accept = "application/json"
}