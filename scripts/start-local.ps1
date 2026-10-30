# Run from any directory. Passwords stay in this process; no .env file is written.
[CmdletBinding()]
param(
    [switch]$FirstRun,
    [switch]$NoBuild,
    [switch]$CheckOnly,
    [ValidateRange(1,65535)][int]$DatabasePort = 3306,
    [ValidateRange(1,65535)][int]$Port = 8080
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$saved = @{}
$names = @('JAVA_HOME','DB_URL','DB_USERNAME','DB_PASSWORD',
    'BOOTSTRAP_ADMIN_USERNAME','BOOTSTRAP_ADMIN_PASSWORD',
    'SERVER_ADDRESS','SERVER_PORT','SESSION_COOKIE_SECURE','NOTIFICATIONS_ENABLED')
foreach ($name in $names) { $saved[$name] = [Environment]::GetEnvironmentVariable($name, 'Process') }

function Read-PrivateValue([string]$Prompt) {
    $secret = Read-Host $Prompt -AsSecureString
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer); $secret.Dispose() }
}

Push-Location $root
try {
    $suffix = if ($env:OS -eq 'Windows_NT') { '.exe' } else { '' }
    if ($env:JAVA_HOME) {
        $jdk = $env:JAVA_HOME
    } else {
        $compiler = Get-Command ('javac' + $suffix) -ErrorAction Stop
        $jdk = Split-Path -Parent (Split-Path -Parent $compiler.Source)
    }
    $java = Join-Path $jdk ('bin/java' + $suffix)
    $javac = Join-Path $jdk ('bin/javac' + $suffix)
    $version = (& $java --version | Out-String)
    if ($LASTEXITCODE -ne 0 -or $version -notmatch '(?m)^(openjdk|java) 17[. ]') {
        throw 'Select a Java 17 JDK using JAVA_HOME, then reopen VS Code. See docs/vscode-localhost.md.'
    }
    $compilerVersion = (& $javac --version | Out-String)
    if ($LASTEXITCODE -ne 0 -or $compilerVersion -notmatch '^javac 17[. ]') {
        throw 'A complete Java 17 JDK, including javac, is required.'
    }
    $env:JAVA_HOME = $jdk
    if (-not (Test-Path (Join-Path $root 'pom.xml'))) { throw 'Project pom.xml is missing.' }
    if (-not (Test-Path (Join-Path $root 'mvnw.cmd'))) { throw 'Project Maven wrapper is missing.' }
    Write-Host 'Java 17 JDK found. Project root and Maven wrapper found.'
    if ($CheckOnly) {
        Write-Host 'Preflight passed. Database, credentials and HTTP startup have not been tested.'
        return
    }

    # Deliberately fixed local database and loopback bind. Live delivery stays off.
    $env:DB_URL = "jdbc:mysql://127.0.0.1:${DatabasePort}/water_leak_dev?connectionTimeZone=UTC"
    $env:DB_USERNAME = 'waterline'
    $env:DB_PASSWORD = Read-PrivateValue 'Password for local MySQL user waterline'
    if ([string]::IsNullOrEmpty($env:DB_PASSWORD)) { throw 'Database password cannot be empty.' }
    $env:SERVER_ADDRESS = '127.0.0.1'
    $env:SERVER_PORT = "$Port"
    $env:SESSION_COOKIE_SECURE = 'false'
    $env:NOTIFICATIONS_ENABLED = 'false'
    $env:BOOTSTRAP_ADMIN_USERNAME = $null
    $env:BOOTSTRAP_ADMIN_PASSWORD = $null
    if ($FirstRun) {
        $env:BOOTSTRAP_ADMIN_USERNAME = 'solo'
        $env:BOOTSTRAP_ADMIN_PASSWORD = Read-PrivateValue 'Create first dashboard password for solo (12+ characters, <=72 UTF-8 bytes)'
        if ($env:BOOTSTRAP_ADMIN_PASSWORD.Length -lt 12 -or
            [Text.Encoding]::UTF8.GetByteCount($env:BOOTSTRAP_ADMIN_PASSWORD) -gt 72) {
            throw 'Dashboard password must have at least 12 characters and at most 72 UTF-8 bytes.'
        }
    }
    if (-not $NoBuild) {
        if ($env:OS -eq 'Windows_NT') { & .\mvnw.cmd -B -ntp package }
        else { & sh ./mvnw -B -ntp package }
        if ($LASTEXITCODE -ne 0) { throw 'Build failed. The application was not started.' }
    }
    $jar = Join-Path $root 'target/water-leak-detection-0.1.0-SNAPSHOT.jar'
    if (-not (Test-Path $jar)) { throw 'JAR missing. Run without -NoBuild first.' }
    Write-Host "Starting Waterline. When Spring reports Started, open http://127.0.0.1:${Port}/"
    Write-Host 'Keep this terminal open. Ctrl+C stops the app. Telegram is disabled in this local launcher.'
    & $java -jar $jar
    if ($LASTEXITCODE -ne 0) { throw 'Application exited unsuccessfully. Check the preceding startup error.' }
}
finally {
    foreach ($name in $names) { [Environment]::SetEnvironmentVariable($name, $saved[$name], 'Process') }
    Pop-Location
}
