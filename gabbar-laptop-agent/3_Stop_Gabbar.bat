@echo off
title Gabbar Laptop Agent - Band karo
powershell -NoProfile -Command "Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -like '*GabbarAgent.py*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }"
echo Gabbar band ho gaya. Dobara chalana ho to 2_Start_Gabbar.bat chalao.
pause
