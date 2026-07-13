@echo off
setlocal

set "BACKEND=%~dp0..\back"
cd /d "%BACKEND%"
if errorlevel 1 (
  echo [ERROR] Cannot enter backend directory: %BACKEND%
  pause
  exit /b 1
)

if not exist "mvnw.cmd" (
  echo [ERROR] Maven wrapper was not found: %BACKEND%\mvnw.cmd
  pause
  exit /b 1
)

where java.exe >nul 2>nul
if errorlevel 1 (
  if exist "D:\java\develop\java8\bin\java.exe" (
    set "JAVA_HOME=D:\java\develop\java8"
    set "PATH=%JAVA_HOME%\bin;%PATH%"
  ) else (
    echo [ERROR] Java was not found.
    echo Install Java 8 or add java.exe to PATH.
    pause
    exit /b 1
  )
)

if /i "%~1"=="--check" (
  echo [OK] Mock backend script environment is ready.
  java -version
  exit /b 0
)

echo Starting mock backend at http://127.0.0.1:8080
echo This mode does not connect to Kingdee.
call "%BACKEND%\mvnw.cmd" spring-boot:run -Dspring-boot.run.profiles=mock
if errorlevel 1 echo [ERROR] Backend process exited with an error.
pause
