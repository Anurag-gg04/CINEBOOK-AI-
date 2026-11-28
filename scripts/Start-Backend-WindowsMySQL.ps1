$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $root 'backend'

# Prefer the supported JDK 21 installation. This avoids accidentally launching
# Maven with a newer global JDK that is not compatible with the current test stack.
$jdk21 = $null
$adoptiumRoot = 'C:\Program Files\Eclipse Adoptium'
if (Test-Path $adoptiumRoot) {
    $jdk21 = Get-ChildItem $adoptiumRoot -Directory -Filter 'jdk-21*' |
        Sort-Object Name -Descending |
        Select-Object -First 1 -ExpandProperty FullName
}

if (-not $jdk21 -and $env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    $versionOutput = (& (Join-Path $env:JAVA_HOME 'bin\java.exe') -version 2>&1 | Out-String)
    if ($versionOutput -match 'version "21\.') { $jdk21 = $env:JAVA_HOME }
}

if (-not $jdk21) {
    throw 'JDK 21 was not found. Install Eclipse Temurin JDK 21, then rerun this script.'
}

$env:JAVA_HOME = $jdk21
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    throw 'Maven 3.9+ is required and must be available on PATH.'
}

$javaVersion = (cmd.exe /c "java -version 2>&1" | Out-String)
$mavenVersion = (& mvn -v 2>&1 | Out-String)
if ($javaVersion -notmatch 'version "21\.' -or $mavenVersion -notmatch 'Java version: 21\.') {
    throw "Maven is not running on JDK 21. JAVA_HOME=$env:JAVA_HOME`n$mavenVersion"
}

if (-not (Test-NetConnection -ComputerName 'localhost' -Port 3306 -InformationLevel Quiet -WarningAction SilentlyContinue)) {
    throw 'Windows MySQL is not reachable on localhost:3306. Start the MySQL80 service and create the cinebook_fresh database/user first.'
}

$dbPasswordSecure = Read-Host 'Enter the cinebook_fresh_app MySQL password' -AsSecureString
$demoPasswordSecure = Read-Host 'Choose a local demo-account password (at least 12 characters)' -AsSecureString
try {
    $dbPassword = [System.Net.NetworkCredential]::new('', $dbPasswordSecure).Password
    $demoPassword = [System.Net.NetworkCredential]::new('', $demoPasswordSecure).Password
    if ([string]::IsNullOrWhiteSpace($dbPassword)) { throw 'The MySQL application password cannot be blank.' }
    if ($demoPassword.Length -lt 12) { throw 'The demo-account password must be at least 12 characters.' }

    $env:DB_URL = 'jdbc:mysql://localhost:3306/cinebook_fresh?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC'
    $env:DB_USERNAME = 'cinebook_fresh_app'
    $env:DB_PASSWORD = $dbPassword
    $env:DEMO_ACCOUNT_PASSWORD = $demoPassword
    $env:APP_SEED_ENABLED = 'true'
    $env:APP_REDIS_ENABLED = 'false'
    $env:APP_CACHE_TYPE = 'none'
    $env:APP_MESSAGING_ENABLED = 'false'
    $env:APP_MAIL_ENABLED = 'false'
    $env:PAYMENT_MODE = 'SIMULATOR'
    $env:APP_PAYMENT_SIMULATOR_ENABLED = 'true'

    $secretBytes = New-Object byte[] 48
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($secretBytes) } finally { $rng.Dispose() }
    $env:JWT_SECRET = [Convert]::ToBase64String($secretBytes)

    Write-Host "Starting CineBook against Windows MySQL database 'cinebook_fresh' using JDK 21." -ForegroundColor Cyan
    Write-Host 'Flyway will apply the repository migrations to this separate, empty database on first startup.' -ForegroundColor Yellow

    Push-Location $backend
    try {
        & mvn -B spring-boot:run
        if ($LASTEXITCODE -ne 0) { throw "Spring Boot exited with code $LASTEXITCODE." }
    }
    finally {
        Pop-Location
    }
}
finally {
    @('DB_PASSWORD', 'DEMO_ACCOUNT_PASSWORD', 'JWT_SECRET') | ForEach-Object {
        Remove-Item "Env:$_" -ErrorAction SilentlyContinue
    }
    $dbPassword = $null
    $demoPassword = $null
    $secretBytes = $null
    $dbPasswordSecure.Dispose()
    $demoPasswordSecure.Dispose()
}
