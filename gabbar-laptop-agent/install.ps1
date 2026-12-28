# Gabbar Laptop Agent - GitHub se seedha install
# Laptop ke PowerShell me ye ek line chalao:
# irm https://raw.githubusercontent.com/mradityatripathi5056-sudo/Iris_The_Assisatnt-/main/gabbar-laptop-agent/install.ps1 | iex

$ErrorActionPreference = "Stop"
$repoZip = "https://github.com/mradityatripathi5056-sudo/Iris_The_Assisatnt-/archive/refs/heads/main.zip"
$dest = Join-Path $env:LOCALAPPDATA "GabbarAgent"
$tmp = Join-Path $env:TEMP "gabbar-laptop-agent.zip"
$extract = Join-Path $env:TEMP "Iris_The_Assisatnt--main\gabbar-laptop-agent"

Write-Host ""
Write-Host "  GABBAR LAPTOP AGENT install ho raha hai..." -ForegroundColor Green
Write-Host ""

# Python check
$python = Get-Command python -ErrorAction SilentlyContinue
if (-not $python) { $python = Get-Command py -ErrorAction SilentlyContinue }
if (-not $python) {
    Write-Host "  Python nahi mila, install kar raha hoon..."
    winget install -e --id Python.Python.3.12 --accept-source-agreements --accept-package-agreements
    Write-Host ""
    Write-Host "  Python lag gaya. Wahi ek line EK BAAR PHIR chalao." -ForegroundColor Yellow
    return
}

# GitHub se latest code lao
Invoke-WebRequest -Uri $repoZip -OutFile $tmp
$extractRoot = Join-Path $env:TEMP "Iris_The_Assisatnt--main"
if (Test-Path $extractRoot) { Remove-Item $extractRoot -Recurse -Force }
Expand-Archive -Path $tmp -DestinationPath $env:TEMP -Force

New-Item -ItemType Directory -Force -Path $dest | Out-Null
foreach ($file in @("GabbarAgent.py", "Gabbar_Logo.svg", "README_Pehle_Ye_Padho.txt", "SKILLS.md")) {
    $src = Join-Path $extract $file
    if (Test-Path $src) { Copy-Item $src (Join-Path $dest $file) -Force }
}
# Purani config (pairing code / API key) bachi rahegi, overwrite nahi hogi

# Shortcuts: Desktop + Startup (laptop on hote hi Gabbar chalu)
$pythonw = (Get-Command pythonw -ErrorAction SilentlyContinue).Source
if (-not $pythonw) { $pythonw = $python.Source }
$ws = New-Object -ComObject WScript.Shell
foreach ($dir in @([Environment]::GetFolderPath("Desktop"), [Environment]::GetFolderPath("Startup"))) {
    $shortcut = $ws.CreateShortcut((Join-Path $dir "Gabbar Laptop Agent.lnk"))
    $shortcut.TargetPath = $pythonw
    $shortcut.Arguments = '"' + (Join-Path $dest "GabbarAgent.py") + '" --open'
    $shortcut.WorkingDirectory = $dest
    $shortcut.Description = "Gabbar Laptop Agent"
    $shortcut.Save()
}

# Phone se connect ke liye firewall (ek baar Yes dabana pad sakta hai)
try {
    Start-Process netsh -ArgumentList 'advfirewall firewall add rule name="Gabbar Laptop Agent" dir=in action=allow protocol=TCP localport=8765' -Verb RunAs
} catch {}

# Purana band, naya chalu
Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -like "*GabbarAgent.py*" } |
    ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 1
Start-Process $pythonw -ArgumentList ('"' + (Join-Path $dest "GabbarAgent.py") + '"') -WorkingDirectory $dest
Start-Sleep -Seconds 2
Start-Process "http://127.0.0.1:8765"

Write-Host ""
Write-Host "  HO GAYA BHAI! Gabbar laptop par chalu hai." -ForegroundColor Green
Write-Host "  Browser me Gabbar khul gaya hoga. Phone ka address aur"
Write-Host "  pairing code wahi page par neeche dikhega."
Write-Host ""
