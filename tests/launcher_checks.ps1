# Exercise parsing/preflight under Windows PowerShell 5.1, the shipped task host.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
foreach ($path in @('scripts/start-local.ps1','scripts/start-simulator.ps1')) {
    $tokens = $null; $parseErrors = $null
    [Management.Automation.Language.Parser]::ParseFile((Join-Path $root $path), [ref]$tokens, [ref]$parseErrors) | Out-Null
    if ($parseErrors.Count) { throw "PowerShell syntax errors in $path" }
}
$beforeJava = $env:JAVA_HOME
$beforePassword = $env:DB_PASSWORD
try {
    $env:DB_PASSWORD = 'preflight-must-not-change-or-print-this'
    & (Join-Path $root 'scripts/start-local.ps1') -CheckOnly
    if ($env:JAVA_HOME -ne $beforeJava -or $env:DB_PASSWORD -ne 'preflight-must-not-change-or-print-this') {
        throw 'Launcher did not preserve its caller process configuration.'
    }
} finally { $env:DB_PASSWORD = $beforePassword }
foreach ($path in @('.vscode/tasks.json','.vscode/extensions.json')) {
    Get-Content (Join-Path $root $path) -Raw | ConvertFrom-Json | Out-Null
}
Write-Host 'Windows launcher syntax, real JDK preflight, environment restoration and VS Code JSON passed.'
