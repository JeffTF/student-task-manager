@echo off
setlocal
cd /d "%~dp0"
set "VSCODE_EXT=%USERPROFILE%\.vscode\extensions"
for /d %%E in ("%VSCODE_EXT%\redhat.java-*") do (
    for /d %%J in ("%%E\jre\*") do if exist "%%J\bin\javac.exe" set "JAVA_HOME=%%J"
)
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
set "MVN_CMD=mvn.cmd"
for /d %%E in ("%VSCODE_EXT%\oracle.oracle-java-*") do (
    if exist "%%E\nbcode\java\maven\bin\mvn.cmd" set "MVN_CMD=%%E\nbcode\java\maven\bin\mvn.cmd"
)
if /i "%~1"=="demo" (
    call "%MVN_CMD%" -q compile exec:java "-Dexec.mainClass=edu.university.taskmanager.TaskDetailsDemo"
    exit /b
)
call "%MVN_CMD%" javafx:run
if errorlevel 1 (
    pause
    exit /b 1
)
