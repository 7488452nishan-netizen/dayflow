<#
.SYNOPSIS
    Generates a private Android release signing keystore (.jks) for DayFlow
    and prints the Base64 string needed for GitHub Actions Secrets.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\scripts\generate-keystore.ps1
#>

$ErrorActionPreference = "Stop"

# 1. Verify keytool is installed
$keytool = Get-Command keytool -ErrorAction SilentlyContinue
if (-not $keytool) {
    Write-Host ""
    Write-Host "keytool (Java JDK) is not installed on this PC." -ForegroundColor Yellow
    Write-Host "Install JDK 21 in one command using Windows Package Manager:" -ForegroundColor Cyan
    Write-Host "  winget install EclipseAdoptium.Temurin.21.JDK" -ForegroundColor White
    Write-Host ""
    Write-Host "Then close & reopen PowerShell and run this script again." -ForegroundColor Yellow
    exit 1
}

$keystoreFile = Join-Path (Get-Location) "dayflow-release.jks"
if (Test-Path $keystoreFile) {
    Write-Host "A keystore already exists at: $keystoreFile" -ForegroundColor Red
    Write-Host "Move or back it up before generating a new one (NEVER lose your release keystore!)." -ForegroundColor Yellow
    exit 1
}

Write-Host "=== DayFlow Android Release Keystore Generator ===" -ForegroundColor Cyan
Write-Host "IMPORTANT: Save your keystore file and passwords in a safe place (e.g. password manager)." -ForegroundColor Yellow
Write-Host "If you lose this keystore, you will NOT be able to publish updates to existing users." -ForegroundColor Yellow
Write-Host ""

$alias = Read-Host "Key alias (press Enter for 'upload')"
if ([string]::IsNullOrWhiteSpace($alias)) { $alias = "upload" }

$name = Read-Host "Your Name or Organization (e.g. Nishan)"
if ([string]::IsNullOrWhiteSpace($name)) { $name = "DayFlow Developer" }

$country = Read-Host "2-letter Country Code (e.g. BD, US)"
if ([string]::IsNullOrWhiteSpace($country)) { $country = "US" }

$storePassSecure = Read-Host "Create a strong Store Password (min 6 chars)" -AsSecureString
$storePass = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($storePassSecure))

$keyPass = $storePass

& keytool -genkeypair `
    -v `
    -keystore $keystoreFile `
    -storetype JKS `
    -keyalg RSA `
    -keysize 2048 `
    -validity 10000 `
    -alias $alias `
    -storepass $storePass `
    -keypass $keyPass `
    -dname "CN=$name, O=$name, C=$country"

$base64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($keystoreFile))
$base64File = Join-Path (Get-Location) "keystore-base64.txt"
Set-Content -Path $base64File -Value $base64 -NoNewline

Write-Host ""
Write-Host "SUCCESS! Keystore created at: $keystoreFile" -ForegroundColor Green
Write-Host "Base64 saved temporarily to: $base64File (DELETE this txt file after adding to GitHub Secrets!)" -ForegroundColor Yellow
Write-Host ""
Write-Host "Add these 4 Repository Secrets in GitHub (Settings -> Secrets and variables -> Actions):" -ForegroundColor Cyan
Write-Host "  1. KEYSTORE_BASE64  -> contents of keystore-base64.txt"
Write-Host "  2. STORE_PASSWORD   -> the password you entered"
Write-Host "  3. KEY_ALIAS        -> $alias"
Write-Host "  4. KEY_PASSWORD     -> the password you entered"
Write-Host ""
Write-Host "Note: *.jks is in .gitignore so it will NOT be committed to Git." -ForegroundColor Green
