# Gabbar Laptop Agent 🐈‍⬛

Laptop ka pura control — **laptop se bhi, phone se bhi**. Hamesha screen
padhta hai, code word sunke button click / type / Enter karta hai, aur har
badi app ki skill pehle se lagi hai. Faltu confirmation nahi — sirf important
kaam (shutdown, restart, app band, install) par puchega.

## Laptop me install (ek line)

PowerShell kholo (Start menu me `PowerShell` likho) aur ye chalao:

```powershell
irm https://raw.githubusercontent.com/mradityatripathi5056-sudo/Iris_The_Assisatnt-/main/gabbar-laptop-agent/install.ps1 | iex
```

Bas. Browser me Gabbar khul jayega, desktop shortcut ban jayega, aur laptop
on hote hi Gabbar apne aap chalu hoga. Update ke liye wahi line dobara chalao —
pairing code aur settings bache rahenge.

## Phone se chalana

1. Phone aur laptop ek hi Wi-Fi par rakho.
2. Laptop wale Gabbar page me neeche phone ka address aur pairing code dikhega.
3. Phone browser me wo address kholo, code daalo (ek baar hi).
4. Browser menu se **Add to Home Screen** — Gabbar app jaisa lag jayega.
5. Ghar ke bahar se: dono par [Tailscale](https://tailscale.com) (free) lagao,
   phir `100.` wala address use karo. Port forwarding kabhi mat karna.

## API kis ki use hogi?

**Koi API zaroori nahi hai.**

| Kaam | Kaise hota hai | API? |
|---|---|---|
| Hamesha screen reading | Windows UI Automation + Windows ki apni OCR | Nahi |
| Code word / voice | Browser ki speech recognition (Chrome/Edge) | Nahi |
| Button naam se click | Screen elements + OCR se dhundh kar | Nahi |
| Har app ki skill | Local shortcuts/playbooks | Nahi |
| Phone control | Apna local server + pairing code | Nahi |

**Optional:** `config.json` me apni free **Gemini API key**
([aistudio.google.com](https://aistudio.google.com) se banti hai) daal do to
Gabbar khuli baat bhi samjhega, aur jo button screen reading se na mile use
AI vision se dhundh lega. Key sirf tumhare laptop par rehti hai.

## Code words

"Hamesha suno" ON karke bas bolo:

- `Gabbar click` — click
- `Gabbar enter` — Enter
- `Gabbar, Submit button click karo` — naam wala button dhundh kar click
- `Gabbar, likho hello bhai` — keyboard se likhega
- `Gabbar save / copy / paste / screenshot / lock / screen padho`

Apna code word bhi bana sakte ho page par: code word + usse kya kare.
Jaise `gabbar submit` → `Submit button click karo`.

## App skills

Chrome/Edge, YouTube, Gmail, WhatsApp, Telegram, VS Code, Word, Excel,
PowerPoint, File Explorer, Spotify, VLC, Zoom/Teams, Discord, TradingView,
MT5, Notepad, Paint, Settings, Instagram — poori list [SKILLS.md](SKILLS.md) me.
Bolo: *"Chrome me naya tab kholo"*, *"Word me bold karo"*,
*"VS Code me terminal kholo"*.

## Ek sach wali limit

Lock kar sakta hai, screen jaga sakta hai — lekin Windows lock screen ka
PIN/password koi agent bypass nahi kar sakta, ye Windows ki security hai.
PIN khulte hi pura control phone se chalega.

## Suraksha

- Pairing code kisi ko mat do — code wala hi laptop chala sakta hai.
- Delete hamesha Recycle Bin me jata hai, permanent nahi.
- Band karna ho to `3_Stop_Gabbar.bat`, hatana ho to `4_Uninstall_Gabbar.bat`.

Developer: Aditya · Gabbar 🐈‍⬛
