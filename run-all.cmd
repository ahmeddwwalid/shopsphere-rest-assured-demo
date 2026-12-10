@echo off
rem Double-click friendly launcher: runs run-all.ps1 even when PowerShell scripts are blocked.
rem Usage: run-all.cmd [-Groups bva] [-NoOpen] [-InjectDefect]
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0run-all.ps1" %*
set EXITCODE=%ERRORLEVEL%
if "%~1"=="" pause
exit /b %EXITCODE%
