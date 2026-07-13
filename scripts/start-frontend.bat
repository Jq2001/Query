@echo off
setlocal

set "ROOT=%~dp0..\front"
cd /d "%ROOT%"
if errorlevel 1 (
  echo [ERROR] Cannot enter project directory: %ROOT%
  pause
  exit /b 1
)

set "NODE_EXE=node"
where node.exe >nul 2>nul
if errorlevel 1 (
  if exist "E:\nodejs\node.exe" (
    set "NODE_EXE=E:\nodejs\node.exe"
  ) else (
    echo [ERROR] Node.js was not found.
    echo Install Node.js or add node.exe to PATH.
    pause
    exit /b 1
  )
)

if not exist "node_modules\vite\bin\vite.js" (
  echo [ERROR] Frontend dependencies are missing: node_modules\vite\bin\vite.js
  echo Run dependency installation on a networked development computer first.
  pause
  exit /b 1
)

if /i "%~1"=="--check" (
  echo [OK] Frontend script environment is ready.
  echo Node: %NODE_EXE%
  exit /b 0
)

echo Starting frontend at http://127.0.0.1:5173
"%NODE_EXE%" "node_modules\vite\bin\vite.js" --host 127.0.0.1
if errorlevel 1 echo [ERROR] Frontend process exited with an error.
pause
