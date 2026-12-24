# Temporary: the installer on a machine without Java, as a person runs it.
$ErrorActionPreference = 'Stop'
"PowerShell $($PSVersionTable.PSVersion)"
$env:JAVA_HOME = 'C:\none'
$before = (Get-Item HKCU:\Environment).GetValue('Path', '', 'DoNotExpandEnvironmentNames')
Get-Content -Raw "$PSScriptRoot\..\install.ps1" | Invoke-Expression
(Get-Item HKCU:\Environment).GetValue('Path', '', 'DoNotExpandEnvironmentNames')
(Get-Item HKCU:\Environment).GetValueKind('Path')
$user = [Environment]::GetEnvironmentVariable('Path', 'User')
Set-Content "$env:RUNNER_TEMP\x.on" -Encoding Ascii 'def main(args: String[]): void { args.toList.foreach { a -> println("[" + a + "]") } }'
cmd /c "set `"PATH=C:\Windows\System32;$user`"&& where onion && onion --version && onion %RUNNER_TEMP%\x.on `"a b`" 50%% && cd /d %RUNNER_TEMP% && onion new hello && cd hello && onion test"
if ($LASTEXITCODE) { throw "cmd: $LASTEXITCODE" }
Measure-Command { onion "$env:RUNNER_TEMP\x.on" } | ForEach-Object TotalMilliseconds
Get-ChildItem "$env:LOCALAPPDATA\Onion", "$env:LOCALAPPDATA\Onion\bin", "$env:LOCALAPPDATA\Onion\dist\lib\*.jsa" | ForEach-Object FullName
Get-Content -Raw "$PSScriptRoot\..\install.ps1" | Invoke-Expression
& "$PSScriptRoot\..\install.ps1" -Uninstall
Get-ChildItem -Recurse "$env:LOCALAPPDATA\Onion" | ForEach-Object FullName
if ((Get-Item HKCU:\Environment).GetValue('Path', '', 'DoNotExpandEnvironmentNames') -ne $before) { throw 'the PATH differs' }
