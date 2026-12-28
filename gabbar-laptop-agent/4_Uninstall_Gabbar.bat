@echo off
title Gabbar Laptop Agent - Hatao
powershell -NoProfile -Command "Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -like '*GabbarAgent.py*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }"
del "%USERPROFILE%\Desktop\Gabbar Laptop Agent.lnk" >nul 2>nul
del "%APPDATA%\Microsoft\Windows\Start Menu\Programs\Startup\Gabbar Laptop Agent.lnk" >nul 2>nul
powershell -NoProfile -Command "Start-Process netsh -ArgumentList 'advfirewall firewall delete rule name=\"Gabbar Laptop Agent\"' -Verb RunAs" >nul 2>nul
echo.
echo Gabbar band ho gaya aur shortcuts hat gaye.
echo Files poori hatani ho to ye folder delete kar do:
echo %LOCALAPPDATA%\GabbarAgent
echo.
pause
