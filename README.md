# Nova & Adam

Android voice assistant jo pura phone chala sakta hai. Clean professional chat UI, animated Nova aur Adam.
"Nova" bolo to ladki ki aawaz, "Adam" bolo to ladke ki. Naam baat mein kahin bhi aa sakta hai:
"Nova, WhatsApp kholo", "Adam bhai time kya hua". (Purana naam "Iris" bhi wake word mein chalta hai.)

Aawaz aur dimaag: Gemini Live API (aapki apni API key). Wake word: Vosk, phone par offline (Indian English model).

## Kya kar sakti hai

- Chat mein **photo attach** karke bhejo (+ button): Nova photo dekh kar samjhayegi, text padhegi, sawaal ka jawab degi
- Koi bhi app kholna, screen padhna, tap, type, scroll, back/home/recents/notifications
- **Screen Reading Always On:** kaam dekh-dekh kar karti hai, ho gaya ya nahi khud verify karti hai
  (Settings > Automation & Screen Reading mein band bhi kar sakte ho)
- WhatsApp message, SMS, call — **turant, bina baar-baar poochhe**. Confirmation sirf delete/switch off
  jaise wapas-na-aane-wale kaam par
- **Connectors:** Gmail, Google Calendar, Drive, GitHub, Spotify, WhatsApp, Telegram, Notion, Maps —
  app kholkar kaam (asli account sync ke liye apna login/API key lagega)
- **Automation:** notification triage, missed-call/message follow-up, subah ka brief, battery-low saver,
  meeting/driving mode, busy auto-reply, quiet hours
- Notifications padhna, alarm, timer, torch, volume, gaana play/pause/next
- YouTube search, link kholna, Google Search se taaza jaankari
- Beech mein tok sakte ho, wo ruk kar sunegi
- Hindi, English, Hinglish, Indian accent

Bank, UPI, payment aur trading apps mein ye kuch nahi dabati, unki screen bhi nahi padhti.
Password aur OTP nahi bharti. Payment ka final step aap khud karte ho.

## APK kahan milega

Har push par GitHub khud APK banata hai. Repo ke **Releases** mein sabse naya APK download kariye.
Package naam purana hi hai, isliye naya APK purane ke upar install ho jata hai, data bacha rehta hai.

## Pehli baar setup

1. APK install kariye (Chrome "unknown apps" ki permission maangega, de dijiye).
2. Gemini API key banaiye: https://aistudio.google.com/apikey
3. App kholiye, **Brain & Voice** mein key daaliye, aawazein chuniye, **Save**.
4. **Permissions** mein sab ko **OK** kariye:
   - Mic, contacts, SMS, call, notification
   - Phone control (Accessibility). Agar grey ho ya "Restricted setting" likha aaye: App info kholo,
     upar right ke 3 dots mein **Allow restricted settings**, phir dobara on kariye.
   - Notifications padhna
   - Battery: background mein chalne do. Xiaomi/Redmi/Realme/Vivo/Oppo par Autostart bhi on kariye
     aur Recent apps mein app ko lock kar dijiye.
5. **Start** dabaiye. Notification mein "'Nova' ya 'Adam' boliye" dikhega.

## Kharcha

Gemini Live audio ka paisa aapki API key se lagta hai (taaza rate Google AI Studio par dekhiye).
Wake word phone par offline chalta hai, uska koi kharcha nahi.

## Dikkat ho to

- **Naam bolne par nahi jaagti:** paas se saaf "Nova" boliye. Brain & Voice mein "Aasaan wake word" on karke dekhiye.
- **Galti se jaag jaati hai:** "Aasaan wake word" off rakhiye.
- **Khud ki aawaz sunke ruk jaati hai:** "Echo fix" on kariye, ya earphone lagaiye.
- **Aawaz dheemi hai:** baat ke dauran volume button dabaiye (ye call volume hai).
- **Model error:** Brain & Voice mein model khali chhod dijiye, app khud doosra model try karta hai.
- Log section mein dikhta hai kya suna, kya bola aur kya kiya.

## Build

GitHub Actions (`.github/workflows/build.yml`): Vosk model download, `gradle assembleRelease`, Release mein APK.

---
Developer Aditya
