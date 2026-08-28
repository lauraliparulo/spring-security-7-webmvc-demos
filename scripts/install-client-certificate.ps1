[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [ValidatePattern('^[A-Za-z0-9._-]+$')]
    [string]$Username,

    [string]$ClientCertificatePath,

    [Parameter(Mandatory)]
    [SecureString]$ClientPassword,

    [switch]$KeepExisting
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

if (-not $ClientCertificatePath) {
    $certificatesDirectory = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\certificates'))
    $ClientCertificatePath = Get-ChildItem -Path $certificatesDirectory -Filter "client-$Username-*.p12" -File |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1 -ExpandProperty FullName

    if (-not $ClientCertificatePath) {
        throw "No client certificate bundle was found for username '$Username' in $certificatesDirectory."
    }
}

$clientCertificatePath = [System.IO.Path]::GetFullPath($ClientCertificatePath)
if (-not (Test-Path -LiteralPath $clientCertificatePath -PathType Leaf)) {
    throw "Client certificate bundle not found: $clientCertificatePath"
}

$pfxData = Get-PfxData -FilePath $clientCertificatePath -Password $ClientPassword
$certificate = $pfxData.EndEntityCertificates | Select-Object -First 1
if (-not $certificate) {
    throw "No end-entity certificate was found in $clientCertificatePath."
}

$expectedSubject = "CN=$Username"
if ($certificate.Subject -ne $expectedSubject) {
    throw "The certificate subject '$($certificate.Subject)' does not match '$expectedSubject'."
}

$clientAuthenticationOid = '1.3.6.1.5.5.7.3.2'
$enhancedKeyUsage = $certificate.Extensions |
    Where-Object { $_.Oid.Value -eq '2.5.29.37' } |
    ForEach-Object { $_.EnhancedKeyUsages.Value }
if ($enhancedKeyUsage -notcontains $clientAuthenticationOid) {
    throw "The certificate does not include the TLS client authentication enhanced key usage."
}

$personalStore = 'Cert:\CurrentUser\My'
$existingCertificates = Get-ChildItem -Path $personalStore |
    Where-Object { $_.Subject -eq $expectedSubject -and $_.Thumbprint -ne $certificate.Thumbprint }

$importedCertificate = Import-PfxCertificate `
    -FilePath $clientCertificatePath `
    -CertStoreLocation $personalStore `
    -Password $ClientPassword `
    -Exportable

if (-not $importedCertificate.HasPrivateKey) {
    throw "The imported certificate does not have a private key."
}

if (-not $KeepExisting) {
    foreach ($existingCertificate in $existingCertificates) {
        Remove-Item -Path "Cert:\CurrentUser\My\$($existingCertificate.Thumbprint)" -Force
    }
}

Write-Output "Installed client certificate: $($importedCertificate.Subject)"
Write-Output "Thumbprint: $($importedCertificate.Thumbprint)"
Write-Output "Store: Current User > Personal > Certificates"
if ($KeepExisting) {
    Write-Output 'Existing certificates for this user were kept.'
}
else {
    Write-Output 'Older certificates for this user were removed.'
}
Write-Output 'Restart Microsoft Edge before opening https://localhost:8443/.'
