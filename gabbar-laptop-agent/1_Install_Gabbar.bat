@echo off
title Gabbar Laptop Agent - Install
color 0A
echo.
echo  ============================================
echo    GABBAR LAPTOP AGENT - Install ho raha hai
echo  ============================================
echo.

set "DEST=%LOCALAPPDATA%\GabbarAgent"
if not exist "%DEST%" mkdir "%DEST%"

rem Python hai ya nahi check karo, nahi hai to winget se lagao
where python >nul 2>nul
if %errorlevel% neq 0 (
  where py >nul 2>nul
  if %errorlevel% neq 0 (
    echo  Python nahi mila, install kar raha hoon... thoda time lagega.
    winget install -e --id Python.Python.3.12 --accept-source-agreements --accept-package-agreements
    echo.
    echo  Python lag gaya. Ab is file ko EK BAAR PHIR chalao.
    pause
    exit /b
  )
)

copy /Y "%~dp0GabbarAgent.py" "%DEST%\GabbarAgent.py" >nul
copy /Y "%~dp0Gabbar_Logo.svg" "%DEST%\Gabbar_Logo.svg" >nul 2>nul
if exist "%~dp0config.json" copy /Y "%~dp0config.json" "%DEST%\config.json" >nul

rem Desktop + Startup shortcut banao (laptop on hote hi Gabbar chalu)
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$dest='%DEST%';" ^
  "$py=(Get-Command pythonw -ErrorAction SilentlyContinue).Source; if(-not $py){$py=(Get-Command python).Source};" ^
  "$ws=New-Object -ComObject WScript.Shell;" ^
  "foreach($dir in @([Environment]::GetFolderPath('Desktop'),[Environment]::GetFolderPath('Startup'))){$s=$ws.CreateShortcut((Join-Path $dir 'Gabbar Laptop Agent.lnk'));$s.TargetPath=$py;$s.Arguments='\"'+$dest+'\GabbarAgent.py\" --open';$s.WorkingDirectory=$dest;$s.Description='Gabbar Laptop Agent';$s.Save()}"

rem Phone se connect hone ke liye firewall me rasta kholo (ek baar Yes dabana pad sakta hai)
powershell -NoProfile -Command "Start-Process netsh -ArgumentList 'advfirewall firewall add rule name=\"Gabbar Laptop Agent\" dir=in action=allow protocol=TCP localport=8765' -Verb RunAs" >nul 2>nul

rem Purana chala ho to band karo, phir naya start karo
powershell -NoProfile -Command "Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -like '*GabbarAgent.py*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }" >nul 2>nul
timeout /t 1 >nul
start "" pythonw "%DEST%\GabbarAgent.py"
timeout /t 2 >nul
start "" "http://127.0.0.1:8765"

echo.
echo  HO GAYA BHAI! Gabbar laptop par chalu hai.
echo.
echo  Laptop par browser me Gabbar khul gaya hoga.
echo  Wahan neeche "Phone se chalana hai?" wale hisse me
echo  phone ka address aur pairing code dikhega.
echo.
echo  Phone aur laptop ek hi Wi-Fi par rakho, phone browser
echo  me wo address kholo, code daalo - bas, pura control.
echo.
echo  Laptop on hote hi Gabbar apne aap chalu ho jayega.
echo.
pause
