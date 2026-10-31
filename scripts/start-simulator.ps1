[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$DeviceId,
    [ValidateSet('normal','loss','recovery','transient','offline','gap','retry','reboot','backlog')]
    [string]$Scenario = 'recovery',
    [ValidateRange(1,3600)][int]$Duration = 65,
    [ValidateRange(1,65535)][int]$Port = 8080
)
$ErrorActionPreference = 'Stop'
$savedKey = $env:DEVICE_SECRET
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    $pythonArgs = @()
    if (Get-Command py -ErrorAction SilentlyContinue) { $python = 'py'; $pythonArgs = @('-3') }
    elseif (Get-Command python3 -ErrorAction SilentlyContinue) { $python = 'python3' }
    else { $python = 'python' }
    & $python @pythonArgs --version
    if ($LASTEXITCODE -ne 0) { throw 'Install Python 3.10+ and reopen VS Code.' }
    $secret = Read-Host 'Paste the one-time SIMULATOR device key (hidden)' -AsSecureString
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
    try { $env:DEVICE_SECRET = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer); $secret.Dispose() }
    if ([string]::IsNullOrEmpty($env:DEVICE_SECRET)) { throw 'Device key cannot be empty.' }
    & $python @pythonArgs simulator/simulator.py --base-url "http://127.0.0.1:${Port}" --device-id $DeviceId --scenario $Scenario --duration $Duration --seed 7
    if ($LASTEXITCODE -ne 0) { throw 'Simulator failed. Check the API status and configuration; do not paste your key into support messages.' }
}
finally { $env:DEVICE_SECRET = $savedKey; Pop-Location }
