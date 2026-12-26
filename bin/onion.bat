@echo off
setlocal enabledelayedexpansion

if not defined ONION_HOME (
    set "ONION_HOME=%~dp0.."
)

rem Remove trailing backslash from ONION_HOME if present
if "%ONION_HOME:~-1%"=="\" set "ONION_HOME=%ONION_HOME:~0,-1%"

rem Use java from PATH if JAVA_HOME is not set
if defined JAVA_HOME (
    set "JAVA_CMD=%JAVA_HOME%\bin\java"
) else (
    set "JAVA_CMD=java"
)

rem Check if java is available
"%JAVA_CMD%" -version >nul 2>&1
if errorlevel 1 (
    echo Error: Java not found. Please install Java or set JAVA_HOME environment variable.
    exit /b 1
)

rem Build classpath with all jars in lib directory
set "CP=%ONION_HOME%\onion.jar"
if exist "%ONION_HOME%\lib" (
    for %%F in ("%ONION_HOME%\lib\*.jar") do (
        set "CP=!CP!;%%F"
    )
)

rem Add user classpath if set
if defined CLASSPATH (
    set "CP=%CP%;%CLASSPATH%"
)

rem Dispatch to project commands, the REPL, or the script runner
rem Shared JVM setup: class-data sharing and ONION_JAVA_OPTS.
if exist "%ONION_HOME%\bin\onion-jvm.bat" call "%ONION_HOME%\bin\onion-jvm.bat"

rem These only compile or read sources, so as in onionc.bat the JVM's first compiler (C1) is faster.
rem What runs the user's program keeps both compilers.
for %%C in (build check fmt doc package) do (
    if "%~1"=="%%C" set "ONION_JVM_ARGS=!ONION_JVM_ARGS! -XX:TieredStopAtLevel=1"
)

"%JAVA_CMD%" %ONION_JVM_ARGS% %ONION_JAVA_OPTS% -classpath "%CP%" onion.tools.OnionCli %*
