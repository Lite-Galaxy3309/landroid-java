@echo off
setlocal
set "DIR=%~dp0"
if not exist "%DIR%target\landroid.jar" (
  echo Build the project first: mvn clean package
  exit /b 1
)
java -jar "%DIR%target\landroid.jar" %*
