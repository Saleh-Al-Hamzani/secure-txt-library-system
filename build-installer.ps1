
$ErrorActionPreference = "Stop"

# Project configuration
$AppName = "Secure TXT Library System"
$MainClass = "libery_System.EncryptedTxtLibraryManager"
$Version = "1.0.0"

$Root = $PSScriptRoot
$Build = Join-Path $Root "build"
$Classes = Join-Path $Build "classes"
$Input = Join-Path $Build "input"
$Installer = Join-Path $Build "installer"

$Source = Join-Path $Root "EncryptedTxtLibraryManager.java"
$Jar = Join-Path $Input "SecureTxtLibrarySystem.jar"

Write-Host "`n=== Secure TXT Library System Builder ===" -ForegroundColor Cyan

# Verify tools
foreach ($tool in @("javac", "jar", "jpackage")) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        throw "$tool is not available. Check your JDK installation."
    }
}

# Verify source
if (-not (Test-Path $Source)) {
    throw "Java source file not found: $Source"
}

# Clean previous build
Remove-Item $Build -Recurse -Force -ErrorAction SilentlyContinue

New-Item $Classes -ItemType Directory -Force | Out-Null
New-Item $Input -ItemType Directory -Force | Out-Null
New-Item $Installer -ItemType Directory -Force | Out-Null

# Compile
Write-Host "`n[1/3] Compiling Java..." -ForegroundColor Yellow

& javac -encoding UTF-8 -d $Classes $Source

if ($LASTEXITCODE -ne 0) {
    throw "Java compilation failed."
}

# Create executable JAR
Write-Host "`n[2/3] Creating JAR..." -ForegroundColor Yellow

& jar --create --file $Jar --main-class $MainClass -C $Classes .

if ($LASTEXITCODE -ne 0) {
    throw "JAR creation failed."
}

# Create Windows installer
Write-Host "`n[3/3] Creating Windows Installer..." -ForegroundColor Yellow

& jpackage `
    --type exe `
    --name $AppName `
    --app-version $Version `
    --vendor "Saleh Al-Hamzani" `
    --description "Secure TXT-based Library Management System with AES-256-GCM encryption." `
    --input $Input `
    --main-jar "SecureTxtLibrarySystem.jar" `
    --main-class $MainClass `
    --dest $Installer `
    --win-menu `
    --win-shortcut `
    --win-dir-chooser `
    --win-menu-group "Secure TXT Library System"

if ($LASTEXITCODE -ne 0) {
    throw "Installer creation failed. Check that WiX Toolset is installed."
}

Write-Host "`n=== BUILD COMPLETED ===" -ForegroundColor Green

Get-ChildItem $Installer -Filter "*.exe" | ForEach-Object {
    Write-Host "Installer: $($_.FullName)" -ForegroundColor Green
}
