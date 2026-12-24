# Installs an Onion release for the rest of a GitHub Actions job. action.yml runs it on Windows,
# with Windows PowerShell 5.1. ONION_VERSION names the release (0.171.0 or v0.171.0), or latest.
$ErrorActionPreference = 'Stop'
$env:ONION_INSTALL_DIR = Join-Path $env:RUNNER_TEMP ('onion-' + [Guid]::NewGuid().ToString('N').Substring(0, 6))
try {
    $log = & (Join-Path $PSScriptRoot '..\install.ps1') -NoJdk -NoModifyPath 6>&1 | ForEach-Object { Write-Host $_; "$_" }
} catch {
    Write-Host "::error title=setup-onion::$_"
    exit 1
}
$null = ($log -join "`n") -match 'Installed Onion (\S+)'
# Not Add-Content, which starts a file with a byte order mark in 5.1.
[IO.File]::AppendAllText($env:GITHUB_PATH, "$(Join-Path $env:ONION_INSTALL_DIR 'bin')`n")
[IO.File]::AppendAllText($env:GITHUB_ENV, "ONION_HOME=$(Join-Path $env:ONION_INSTALL_DIR 'dist')`n")
[IO.File]::AppendAllText($env:GITHUB_OUTPUT, "version=$($Matches[1])`n")
