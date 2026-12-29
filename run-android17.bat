@echo off
setlocal
set "DIR=%~dp0"
call "%DIR%run.bat" --version=17 %*
