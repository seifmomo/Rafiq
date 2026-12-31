param(
    [string]$Alias = "rafiq-upload",
    [string]$KeystorePath = "keystore/rafiq-upload.jks",
    [string]$DistinguishedName = "CN=RAFIQ, OU=Mobile, O=RAFIQ, L=Cairo, C=EG"
)

# Creates the Android upload keystore and keystore.properties (both git-ignored).
# Run once, then BACK UP the keystore file and keystore.properties somewhere safe.
# Usage:  powershell -ExecutionPolicy Bypass -File scripts/create-upload-keystore.ps1

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

if (Test-Path "keystore.properties") {
    throw "keystore.properties already exists. Delete it first if you really want to generate a new upload key."
}

$keytoolCandidates = @()
if ($env:JAVA_HOME) { $keytoolCandidates += (Join-Path $env:JAVA_HOME "bin\keytool.exe") }
$keytoolCandidates += "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe"
$keytoolCandidates += "C:\Program Files\Java\jdk-17\bin\keytool.exe"
$keytool = $keytoolCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $keytool) {
    $cmd = Get-Command keytool -ErrorAction SilentlyContinue
    if ($cmd) { $keytool = $cmd.Source }
}
if (-not $keytool) {
    throw "keytool not found. Install a JDK 17+ or Android Studio, or set JAVA_HOME."
}

# Generate a strong random password (letters + digits only, safe for properties files).
$chars = (48..57) + (65..90) + (97..122)
$password = -join ($chars | Get-Random -Count 28 | ForEach-Object { [char]$_ })

$keystoreDir = Split-Path -Parent $KeystorePath
if ($keystoreDir -and -not (Test-Path $keystoreDir)) {
    New-Item -ItemType Directory -Path $keystoreDir -Force | Out-Null
}

& $keytool -genkeypair -v `
    -keystore $KeystorePath `
    -alias $Alias `
    -keyalg RSA -keysize 4096 -validity 10000 `
    -storepass $password -keypass $password `
    -dname $DistinguishedName
if ($LASTEXITCODE -ne 0) { throw "keytool failed with exit code $LASTEXITCODE" }

@(
    "storeFile=$KeystorePath"
    "storePassword=$password"
    "keyAlias=$Alias"
    "keyPassword=$password"
) | Set-Content -Path "keystore.properties" -Encoding ascii

Write-Host ""
Write-Host "Upload keystore created: $KeystorePath"
Write-Host "Signing config written:  keystore.properties (git-ignored)"
Write-Host ""
Write-Host "IMPORTANT:"
Write-Host "  1. Back up BOTH files (they are not in git). Losing them means you cannot"
Write-Host "     update the app under the same upload key."
Write-Host "  2. Never share or commit them."
Write-Host "  3. Build the release bundle with:  ./gradlew :app:bundleRelease"
