[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [ValidatePattern('^[A-Za-z0-9._-]+$')]
    [string]$Username,

    [Parameter(Mandatory)]
    [ValidateLength(8, 128)]
    [string]$ClientPassword,

    [ValidateRange(1, 3650)]
    [int]$ValidityDays = 365,

    [string]$TrustStorePassword = 'password',

    [string]$TrustStorePath = (Join-Path $PSScriptRoot '..\src\main\resources\truststore.p12'),

    [string]$OutputDirectory = (Join-Path $PSScriptRoot '..\certificates')
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$keytool = $null
if ($env:JAVA_HOME) {
    $javaHomeKeytool = Join-Path $env:JAVA_HOME 'bin\keytool.exe'
    if (Test-Path $javaHomeKeytool) {
        $keytool = $javaHomeKeytool
    }
}

if (-not $keytool) {
    $keytoolCommand = Get-Command keytool -ErrorAction SilentlyContinue
    if ($keytoolCommand) {
        $keytool = $keytoolCommand.Source
    }
}

if (-not $keytool) {
    throw 'Unable to find keytool. Set JAVA_HOME to a JDK installation or add its bin directory to PATH.'
}

$trustStorePath = [System.IO.Path]::GetFullPath($TrustStorePath)
$outputDirectory = [System.IO.Path]::GetFullPath($OutputDirectory)
if (-not (Test-Path $trustStorePath)) {
    throw "Truststore not found: $trustStorePath"
}

New-Item -ItemType Directory -Force -Path $outputDirectory | Out-Null
$timestamp = Get-Date -Format 'yyyyMMdd-HHmmssfff'
$clientAlias = "client-$Username-$timestamp"
$clientBundle = Join-Path $outputDirectory "$clientAlias.p12"
$certificateFile = Join-Path $outputDirectory "$clientAlias.crt"

& $keytool -genkeypair `
    -alias $clientAlias `
    -dname "CN=$Username" `
    -keyalg RSA `
    -keysize 3072 `
    -validity $ValidityDays `
    -sigalg SHA384withRSA `
    -ext 'BC=ca:false' `
    -ext 'KU=digitalSignature,keyEncipherment' `
    -ext 'EKU=clientAuth' `
    -storetype PKCS12 `
    -keystore $clientBundle `
    -storepass $ClientPassword `
    -keypass $ClientPassword `
    -noprompt
if ($LASTEXITCODE -ne 0) {
    throw 'Failed to create the client certificate.'
}

& $keytool -list `
    -alias $clientAlias `
    -keystore $clientBundle `
    -storetype PKCS12 `
    -storepass $ClientPassword
if ($LASTEXITCODE -ne 0) {
    throw 'The generated PKCS#12 bundle could not be opened for browser import.'
}

& $keytool -exportcert `
    -alias $clientAlias `
    -keystore $clientBundle `
    -storetype PKCS12 `
    -storepass $ClientPassword `
    -rfc `
    -file $certificateFile
if ($LASTEXITCODE -ne 0) {
    throw 'Failed to export the client certificate.'
}

& $keytool -importcert `
    -alias $clientAlias `
    -file $certificateFile `
    -keystore $trustStorePath `
    -storetype PKCS12 `
    -storepass $TrustStorePassword `
    -noprompt
if ($LASTEXITCODE -ne 0) {
    throw 'Failed to import the client certificate into the server truststore.'
}

& $keytool -list `
    -alias $clientAlias `
    -keystore $trustStorePath `
    -storetype PKCS12 `
    -storepass $TrustStorePassword
if ($LASTEXITCODE -ne 0) {
    throw 'The client certificate was not available in the server truststore after import.'
}

Remove-Item $certificateFile -Force
Write-Output "Client certificate created: $clientBundle"
Write-Output "Import the .p12 file into your browser or operating system certificate store using password: $ClientPassword"
Write-Output "Restart the application to reload: $trustStorePath"
