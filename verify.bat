@echo off
setlocal
set "DIR=%~dp0"
java -jar "%DIR%target\landroid.jar" --selftest --date=2026-12-29
if errorlevel 1 exit /b 1
java -jar "%DIR%target\landroid.jar" --selftest --version=17 --date=2026-12-29
