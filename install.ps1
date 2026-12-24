# Installs Onion on Windows. On Linux and macOS, use install.sh.
#
#   irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
#
# Nothing has to be there first, and it needs no administrator: without a JDK 17 or later, it
# installs one for Onion alone. Run it again to update. With options:
#
#   & ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
#
#   -VSCode            add the extension to VS Code, and to the editors built on it
#   -Version 0.171.0   a release other than the latest
#   -NoJdk             never download a JDK
#   -NoModifyPath      leave the PATH alone
#   -Uninstall         remove what this script installed
#
# Environment variables:
#   ONION_INSTALL_DIR  where to install (default: %LOCALAPPDATA%\Onion)
#   ONION_VERSION      the same as -Version
#
# Windows PowerShell 5.1 runs this too. Keep the file ASCII: 5.1 reads it in the system's code page.
param(
    [string]$Version = $(if ($env:ONION_VERSION) { $env:ONION_VERSION } else { 'latest' }),
    [switch]$VSCode,
    [switch]$NoJdk,
    [switch]$NoModifyPath,
    [switch]$Uninstall
)

# In a function, so that a download cut in the middle runs nothing. `throw` and not `exit`:
# under `iex`, `exit` closes the window with the message in it.
function Install-Onion {
    $ErrorActionPreference = 'Stop'
    $ProgressPreference = 'SilentlyContinue'   # the progress bar of 5.1 slows a download down many times
    [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
    Add-Type -AssemblyName System.IO.Compression.FileSystem

    $releases = if ($env:ONION_RELEASES) { $env:ONION_RELEASES } else { 'https://github.com/onion-lang/onion/releases' }   # only the tests set these two
    $jdkApi = if ($env:ONION_JDK_API) { $env:ONION_JDK_API } else { 'https://api.adoptium.net' }
    $jdkFeature = 25
    $prefix = if ($env:ONION_INSTALL_DIR) { $env:ONION_INSTALL_DIR } else { Join-Path $env:LOCALAPPDATA 'Onion' }
    $prefix = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($prefix)
    $binDir = Join-Path $prefix 'bin'
    $homeDir = Join-Path $prefix 'dist'
    $jdkDir = Join-Path $prefix 'jdk'

    function Get-File($url, $file) { Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $file }

    function Assert-Checksum($file, $expected) {
        if (-not $expected -or (Get-FileHash -Algorithm SHA256 -LiteralPath $file).Hash -ne $expected) {
            throw "The checksum of $(Split-Path -Leaf $file) does not match. Nothing was changed; try again."
        }
    }

    # What a program prints. In 5.1, `2>&1` on a program turns its first line on stderr into an error.
    function Get-Output($program, $arguments) {
        $start = New-Object Diagnostics.ProcessStartInfo $program, $arguments
        $start.UseShellExecute = $false
        $start.CreateNoWindow = $true
        $start.RedirectStandardOutput = $true
        $start.RedirectStandardError = $true
        try { $process = [Diagnostics.Process]::Start($start) } catch { return '' }
        $errors = $process.StandardError.ReadToEndAsync()
        $text = $process.StandardOutput.ReadToEnd()
        $process.WaitForExit()
        return $text + $errors.Result
    }

    # What the Java that the launchers would start is: a 'jdk', only a 'runtime' (without the
    # module jdk.jdi, Onion runs but its debugger does not), or 'none' that is new enough.
    function Get-JavaKind {
        $java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java' } else { 'java' }
        if ((Get-Output $java '-version') -notmatch ' version "(?:1\.)?(\d+)') { return 'none' }
        if ([int]$Matches[1] -lt 17) { return 'none' }
        if ((Get-Output $java '--list-modules') -match '(?m)^jdk\.jdi') { return 'jdk' }
        return 'runtime'
    }

    function Install-Jdk($work) {
        $processor = if ($env:PROCESSOR_ARCHITEW6432) { $env:PROCESSOR_ARCHITEW6432 } else { $env:PROCESSOR_ARCHITECTURE }
        $arch = if ($processor -eq 'ARM64') { 'aarch64' } else { 'x64' }
        $url = "$jdkApi/v3/assets/latest/$jdkFeature/hotspot?architecture=$arch&image_type=jdk&os=windows&vendor=eclipse"
        try { $answer = Invoke-RestMethod -UseBasicParsing -Uri $url } catch {
            throw "Cannot reach $jdkApi. Install a JDK 17 or later yourself, then run this again. ($_)"
        }
        $package = @($answer)[0].binary.package
        if (-not $package) { throw "There is no JDK $jdkFeature for Windows $arch. Install a JDK 17 or later yourself, then run this again." }
        $mark = Join-Path $jdkDir 'onion-checksum'
        if ((Test-Path -LiteralPath $mark) -and (Get-Content -LiteralPath $mark) -eq $package.checksum) { return }

        Write-Host "Downloading a JDK for Onion (Eclipse Temurin $jdkFeature, about 140 MB)..."
        $zip = Join-Path $work 'jdk.zip'
        Get-File $package.link $zip
        Assert-Checksum $zip $package.checksum
        $unpacked = Join-Path $work 'jdk'
        [IO.Compression.ZipFile]::ExtractToDirectory($zip, $unpacked)
        $root = @(Get-ChildItem -LiteralPath $unpacked -Directory)[0].FullName
        Set-Content -LiteralPath (Join-Path $root 'onion-checksum') -Value $package.checksum
        Move-Into $root $jdkDir
    }

    # Puts a new directory in the place of the old one. Windows refuses to move a directory with
    # a running program in it, so nothing is lost when Onion is still open somewhere.
    function Move-Into($from, $to) {
        if (Test-Path -LiteralPath $to) {
            $old = Join-Path (Split-Path -Parent $from) ('old-' + (Split-Path -Leaf $to))
            try { Move-Item -LiteralPath $to -Destination $old } catch {
                throw "$to is in use. Close the programs that run Onion, VS Code included, then run this again."
            }
        }
        Move-Item -LiteralPath $from -Destination $to
    }

    function Get-Onion($work) {
        $wanted = $Version -replace '^v', ''
        if ($wanted -eq 'latest') { $from = "$releases/latest/download" }
        elseif ($wanted -match '^\d+\.\d+\.\d+[0-9A-Za-z.+-]*$') { $from = "$releases/download/v$wanted" }
        else { throw "Not an Onion version: $Version" }
        $sums = Join-Path $work 'checksums.txt'
        try { Get-File "$from/checksums.txt" $sums } catch { throw "Cannot download Onion $wanted from $releases. ($_)" }
        $line = @(Get-Content -LiteralPath $sums | Where-Object { $_ -match '^(\S+)\s+onion-dist-(\S+)\.zip$' })[0]
        if (-not $line) { throw "Release $wanted has no onion-dist ZIP." }
        $null = $line -match '^(\S+)\s+onion-dist-(\S+)\.zip$'
        $checksum = $Matches[1]
        $found = $Matches[2]
        Write-Host "Downloading Onion $found..."
        $zip = Join-Path $work "onion-dist-$found.zip"
        Get-File "$releases/download/v$found/onion-dist-$found.zip" $zip
        Assert-Checksum $zip $checksum
        $dist = Join-Path $work 'dist'
        [IO.Compression.ZipFile]::ExtractToDirectory($zip, $dist)
        return $dist
    }

    # A command in bin starts the one of the distribution, with the JDK that was installed for it.
    # Without `call`, which would expand a % in the arguments a second time.
    function Write-Command($name) {
        $lines = '@echo off', 'setlocal', 'set "ONION_HOME="',
            'if exist "%~dp0..\jdk\bin\java.exe" set "JAVA_HOME=%~dp0..\jdk"',
            "`"%~dp0..\dist\bin\$name`" %*"
        Set-Content -LiteralPath (Join-Path $binDir $name) -Value $lines -Encoding Ascii
    }

    # The user's PATH as it is stored: the usual way to read it replaces %USERPROFILE% and the like,
    # and writing that back would fix them for good.
    function Set-UserPath([scriptblock]$change) {
        $key = [Microsoft.Win32.Registry]::CurrentUser.CreateSubKey('Environment')
        try {
            $stored = [string]$key.GetValue('Path', '', 'DoNotExpandEnvironmentNames')
            $entries = @(if ($stored) { $stored -split ';' })
            $changed = @(& $change $entries) -join ';'
            if ($changed -eq $stored) { return $false }
            $key.SetValue('Path', $changed, 'ExpandString')
        } finally { $key.Close() }
        # Setting any variable this way tells the running programs to read the PATH again.
        [Environment]::SetEnvironmentVariable('ONION_INSTALLER', '1', 'User')
        [Environment]::SetEnvironmentVariable('ONION_INSTALLER', $null, 'User')
        return $true
    }

    function Add-Extension {
        $extension = Join-Path $homeDir 'editors\onion-lang.vsix'
        $editors = @('code', 'code-insiders', 'codium', 'cursor', 'windsurf' |
            ForEach-Object { Get-Command "$_.cmd" -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1 } |
            ForEach-Object { $_.Path })
        if (-not $VSCode) {
            if ($editors -and (Test-Path -LiteralPath $extension)) {
                Write-Host "`nFor VS Code: run this installer with -VSCode, or`n`n  code --install-extension `"$extension`""
            }
            return
        }
        if (-not (Test-Path -LiteralPath $extension)) { throw 'Onion is installed, but this release has no VS Code extension. The first one is 0.171.0.' }
        if (-not $editors) { throw 'Onion is installed, but VS Code was not found. Install it, open a new terminal, then run this again.' }
        foreach ($editor in $editors) {
            $log = Get-Output $env:ComSpec "/d /c `"`"$editor`" --install-extension `"$extension`" --force`""
            if ($log -notmatch 'successfully installed') { throw "Onion is installed, but $editor did not take the extension.`n$log" }
            Write-Host "Added the Onion extension to $editor."
        }
    }

    if ($Uninstall) {
        if (-not (Test-Path -LiteralPath (Join-Path $homeDir 'onion.jar'))) { throw "There is no Onion in $prefix." }
        foreach ($directory in $homeDir, $jdkDir) {
            if (Test-Path -LiteralPath $directory) { Remove-Item -LiteralPath $directory -Recurse -Force }
        }
        Get-ChildItem -LiteralPath $binDir -Filter 'onion*.bat' | Remove-Item -Force
        if (-not $NoModifyPath) { $null = Set-UserPath { param($entries) $entries | Where-Object { $_ -ne $binDir } } }
        Write-Host 'Onion is removed.'
        return
    }

    if ((Test-Path -LiteralPath $homeDir) -and -not (Test-Path -LiteralPath (Join-Path $homeDir 'onion.jar'))) {
        throw "$homeDir holds something other than Onion. Set ONION_INSTALL_DIR to another directory."
    }
    $null = New-Item -ItemType Directory -Force -Path $binDir
    # On the same disk as the target, so that putting a finished download in place is one step.
    $work = Join-Path $prefix ('install-' + [Guid]::NewGuid().ToString('N').Substring(0, 8))
    $null = New-Item -ItemType Directory -Path $work
    try {
        $hasJdk = Test-Path -LiteralPath $jdkDir
        if ($NoJdk) {
            if (-not $hasJdk -and (Get-JavaKind) -eq 'none') { throw 'Onion needs Java 17 or later. Install it, or leave out -NoJdk.' }
        } elseif ($hasJdk -or (Get-JavaKind) -ne 'jdk') {
            Install-Jdk $work   # or update it
        }
        Move-Into (Get-Onion $work) $homeDir
        foreach ($command in Get-ChildItem -LiteralPath (Join-Path $homeDir 'bin') -Filter '*.bat') {
            if ($command.Name -ne 'onion-jvm.bat') { Write-Command $command.Name }
        }

        # This first run also writes the class archive that halves the time later runs take to
        # start. A JVM that cannot write one still runs the program.
        $check = Join-Path $work 'check.on'
        Set-Content -LiteralPath $check -Value 'println("ok")' -Encoding Ascii
        $onion = Join-Path $binDir 'onion.bat'
        $env:ONION_GENERATE_CDS = '1'
        try { $log = Get-Output $env:ComSpec "/d /c `"`"$onion`" `"$check`"`"" } finally { $env:ONION_GENERATE_CDS = $null }
        if ($log -notmatch '(?m)^ok\s*$') { throw "Onion is installed in $homeDir, but does not run.`n$log" }
        $null = (Get-Output $env:ComSpec "/d /c `"`"$onion`" --version`"") -match 'version (\S+)'
        Write-Host "Installed Onion $($Matches[1]) in $prefix"
    } finally {
        Remove-Item -LiteralPath $work -Recurse -Force -ErrorAction SilentlyContinue
    }

    if ($NoModifyPath) {
        Write-Host "To use the commands, add $binDir to your PATH."
    } else {
        if (Set-UserPath { param($entries) if ($entries -contains $binDir) { $entries } else { @($binDir) + $entries } }) {
            Write-Host "Added $binDir to your PATH. Terminals and editors that are already open need a restart."
        }
        if (($env:Path -split ';') -notcontains $binDir) { $env:Path = "$binDir;$env:Path" }
    }
    Add-Extension
    Write-Host "`nThen try it:`n`n  onion repl          # type Onion, see the result`n  onion new hello     # start a project"
}

Install-Onion
