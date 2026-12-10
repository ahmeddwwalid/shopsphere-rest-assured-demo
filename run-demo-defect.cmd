@echo off
rem Double-click friendly launcher for the injected-defect demo.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0run-demo-defect.ps1" %*
set EXITCODE=%ERRORLEVEL%
if "%~1"=="" pause
exit /b %EXITCODE%
