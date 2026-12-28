@echo off
title Gabbar Laptop Agent
set "DEST=%LOCALAPPDATA%\GabbarAgent"
if exist "%DEST%\GabbarAgent.py" (
  start "" pythonw "%DEST%\GabbarAgent.py"
) else (
  start "" pythonw "%~dp0GabbarAgent.py"
)
timeout /t 2 >nul
start "" "http://127.0.0.1:8765"
