@echo off
setlocal
set "DIR=%~dp0"
if not exist "%DIR%target\landroid.jar" (
  echo target\landroid.jar not found. Building Landroid Java...
  call "%DIR%build.bat"
  if errorlevel 1 (
    echo.
    echo Build failed. Install a JDK 8+ and Maven, then run:
    echo   mvn clean package
    exit /b 1
  )
)
if not exist "%DIR%target\landroid.jar" (
  echo Build did not produce target\landroid.jar.
  exit /b 1
)
java -jar "%DIR%target\landroid.jar" %*
