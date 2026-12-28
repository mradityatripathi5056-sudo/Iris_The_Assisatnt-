============================================================
  GABBAR LAPTOP AGENT
  Laptop ka pura control - laptop se bhi, phone se bhi
============================================================

LAGANA (sirf ek baar, 2 minute)
--------------------------------
1. Is ZIP ko laptop par extract karo (right-click > Extract All).
2. "1_Install_Gabbar.bat" par double-click karo.
   - Python nahi hoga to khud install karega, phir file dobara chalana.
   - Firewall wala "Yes" aaye to Yes dabana (phone se connect ke liye).
3. Browser me Gabbar khul jayega. Desktop par shortcut bhi ban jayega,
   aur laptop on hote hi Gabbar apne aap chalu ho jayega.

PHONE SE CHALANA
----------------
1. Phone aur laptop ek hi Wi-Fi par rakho.
2. Laptop wale Gabbar page me neeche "Phone se chalana hai?" hisse me
   address (jaise http://192.168.1.5:8765) aur pairing code dikhega.
3. Phone ke browser me wo address kholo, pairing code daalo.
   Ek baar hi daalna hai, phone yaad rakh lega.
4. Phone browser ke menu se "Add to Home Screen" kar lo -
   Gabbar app ki tarah home screen par aa jayega, kaale logo ke saath.

GHAR KE BAHAR SE CHALANA (kahin se bhi)
---------------------------------------
Dono par Tailscale (free) lagao - laptop par bhi, phone par bhi,
ek hi account se login karo. Phir Gabbar page me 100. se shuru
hone wala address dikhega, phone par wahi kholo.
Router me port forwarding KABHI mat karna - wo unsafe hai.

KYA-KYA KAR SAKTA HAI
---------------------
Bol kar ya likh kar (Hindi/English dono):
  "Chrome kholo" / "VS Code kholo" / "koi bhi app kholo"
  "YouTube par lofi search karo" / "google search karo ..."
  "Volume badhao" / "volume 50" / "mute karo" / "next gaana"
  "Brightness 70"
  "Screenshot lo" (Pictures me save + phone par live screen)
  "Laptop lock karo" / "screen jagao"
  "Battery batao" / "status"
  "Downloads kholo" / "downloads me kya hai"
  "File dhundo report"
  "Likho: jo text laptop par likhna hai"
  "Note banao: ..." / "folder banao Photos"
  "Clipboard me kya hai" / "copy karo" / "paste karo"
  "Bolo: laptop ye bolega"
  "WiFi settings kholo" / "bluetooth kholo" / "update kholo"
  "Chrome band karo" (important hai, pehle puchega)
  "Install karo VLC" (puchega, phir winget se install)
  "Download karo https://..." (Downloads me save)
  "Laptop band karo" / "restart karo" / "sleep karo" (puchega)
  Kai kaam ek saath: "Chrome kholo aur volume badhao"

Phone par haath se bhi:
  - Live laptop screen dekho, screen par tap = wahi click
  - Touchpad se mouse chalao, left/right/double click, scroll
  - Keyboard se laptop par likho
  - Mic button se bol kar command do (Chrome browser me)

CONFIRMATION RULE
-----------------
Faltu confirmation nahi puchega. Sirf important kaam par puchega:
shutdown, restart, sleep, app band karna, software install,
Recycle Bin khaali, system command. Delete hamesha Recycle Bin
me jata hai, permanent nahi - wapas aa sakta hai.

EK SACH WALI LIMIT - UNLOCK
---------------------------
Lock kar sakta hai, screen jaga sakta hai. Lekin Windows ki lock
screen ka PIN/password agent bypass nahi kar sakta - ye Windows
ki security hai, koi bhi sahi agent ye nahi kar sakta. Laptop
lock ho to PIN laptop par ya Windows Hello (fingerprint/face)
se khulega. Uske baad pura control phone se chalega.
Tip: Settings > Accounts > Sign-in options me "Require sign-in"
ko apne hisaab se rakho, aur laptop ko sleep ki jagah sirf
screen-off par rakho to phone se turant kaam hoga.

POORI AI SAMAJH (optional, recommended)
--------------------------------------
Bina key ke Gabbar upar wale commands samajhta hai.
Gemini API key daal do to Gabbar meri tarah khuli baat samjhega
aur khud plan bana kar kaam karega:
1. aistudio.google.com par free API key banao.
2. Laptop par %LOCALAPPDATA%\GabbarAgent\config.json kholo.
3. "gemini_api_key": "" me apni key daal kar save karo.
4. Gabbar band karke dobara chalao (3_Stop, phir 2_Start).
Key sirf tumhare laptop par rehti hai, kahin bheji nahi jati
(sirf Google ko, jab AI se poochna ho).

SURAKSHA
--------
- Pairing code kisi ko mat do. Code wala hi laptop chala sakta hai.
- Code badalna ho to config.json me "token" khaali karke restart karo,
  naya code ban jayega.
- Gabbar band karna ho to 3_Stop_Gabbar.bat, hatana ho to
  4_Uninstall_Gabbar.bat chalao.

DIKKAT AAYE TO
--------------
- Phone par page na khule: dono ek Wi-Fi par hain? Laptop par
  Gabbar chal raha hai (desktop shortcut se kholo)? Firewall me
  Yes dabaya tha? Install file ek baar phir chalao.
- App na khule: app ka sahi naam bolo, ya pehle "install karo ..."
  se lagao.
- Kuch aur atke to Gabbar ko (mujhe) screenshot bhej do, wahi se
  theek kar dunga.

V2 - HAMESHA SCREEN READING + CODE WORD + APP SKILLS
----------------------------------------------------
- Gabbar background me har kuch second me screen padhta hai
  (Windows UI Automation + Windows OCR, koi API nahi).
- "Screen padho" bolo - kya dikh raha hai, kaun se button hain,
  sab bata dega. "Submit button click karo" bolo - naam wala
  button dhundh kar khud click kar dega.
- Page par "Hamesha suno" ON karo, phir bas bolo:
  "Gabbar click", "Gabbar enter", "Gabbar, likho hello",
  "Gabbar, Login button click karo". Apna code word bhi
  page par bana sakte ho.
- 20 apps ki skill lagi hai (Chrome, YouTube, Gmail, WhatsApp,
  VS Code, Word, Excel, MT5, TradingView...). SKILLS.md dekho.
- GitHub se install/update: PowerShell me ek line -
  irm https://raw.githubusercontent.com/mradityatripathi5056-sudo/Iris_The_Assisatnt-/main/gabbar-laptop-agent/install.ps1 | iex
