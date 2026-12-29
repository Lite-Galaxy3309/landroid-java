@echo off
setlocal EnableDelayedExpansion
set "DIR=%~dp0"

set "JAVAC=javac"
set "JAR=jar"
if defined JAVA_HOME (
  if not exist "%JAVA_HOME%\bin\javac.exe" (
    echo JAVA_HOME does not contain javac: %JAVA_HOME%
    exit /b 1
  )
  if exist "%JAVA_HOME%\bin\javac.exe" set "JAVAC=%JAVA_HOME%\bin\javac.exe"
  if exist "%JAVA_HOME%\bin\jar.exe" set "JAR=%JAVA_HOME%\bin\jar.exe"
) else (
  where javac >nul 2>nul
  if errorlevel 1 (
    echo JDK not found. Install JDK 8+ and set JAVA_HOME, or add javac to PATH.
    exit /b 1
  )
)

if not exist "%DIR%target" mkdir "%DIR%target"
if not exist "%DIR%target\classes" mkdir "%DIR%target\classes"

> "%DIR%target\sources.txt" (
  for /f "delims=" %%F in ('dir /b /s "%DIR%src\main\java\*.java"') do (
    set "P=%%F"
    set "P=!P:\=/!"
    echo "!P!"
  )
)

"%JAVAC%" -source 1.8 -target 1.8 -encoding UTF-8 -d "%DIR%target\classes" @"%DIR%target\sources.txt"
if errorlevel 1 exit /b 1

if not exist "%DIR%target\classes\fonts" mkdir "%DIR%target\classes\fonts"
copy /Y "%DIR%src\main\resources\fonts\DroidSansMono.ttf" "%DIR%target\classes\fonts\" >nul

"%JAR%" cfe "%DIR%target\landroid.jar" com.android.egg.landroid.desktop.Main -C "%DIR%target\classes" .
if errorlevel 1 exit /b 1

echo Built %DIR%target\landroid.jar
