# Iris & Adam

Android voice assistant jo pura phone chala sakta hai. Neon cyberpunk theme, animated Iris aur Adam. "Iris" bolo to ladki ki aawaz, "Adam" bolo to ladke ki. Naam baat mein kahin bhi aa sakta hai: "Iris, WhatsApp kholo", "Adam bhai time kya hua".

Aawaz aur dimaag: Gemini Live API (aapki apni API key). Wake word: Vosk, phone par offline (Indian English model).

## Kya kar sakta hai

- Koi bhi app kholna, screen padhna, tap, type, scroll, back/home/recents/notifications
- Screen ki photo dekh kar samjhana (Android 11+)
- WhatsApp message, SMS, call (bhejne se pehle bolkar poochhta hai, aap "haan" bolo tabhi)
- Notifications padhna
- Alarm, timer, torch, volume, gaana play/pause/next
- YouTube search, link kholna, Google Search se taaza jaankari
- Beech mein tok sakte ho, wo ruk kar sunegi
- Hindi, English, Hinglish, Indian accent

Bank, UPI, payment aur trading apps mein ye kuch nahi dabata. Password aur OTP nahi bharta.

## APK kahan milega

Har push par GitHub khud APK banata hai. Repo ke **Releases** mein sabse naya `Iris-Adam-XX.apk` download kariye.

## Pehli baar setup

1. APK install kariye (Chrome "unknown apps" ki permission maangega, de dijiye).
2. Gemini API key banaiye: https://aistudio.google.com/apikey
3. App kholiye, key daaliye, aawazein chuniye, **Save**.
4. **Permissions** mein sab ko **OK** kariye:
   - Mic, contacts, SMS, call, notification
   - Phone control (Accessibility). Agar grey ho ya "Restricted setting" likha aaye: App info kholo, upar right ke 3 dots mein **Allow restricted settings**, phir dobara on kariye.
   - Notifications padhna
   - Battery: background mein chalne do. Xiaomi/Redmi/Realme/Vivo/Oppo par Autostart bhi on kariye aur Recent apps mein app ko lock kar dijiye.
5. **Start** dabaiye. Notification mein "'Iris' ya 'Adam' boliye" dikhega.

## Kharcha

Gemini Live audio ka paisa aapki API key se lagta hai (taaza rate Google AI Studio par dekhiye). Wake word phone par offline chalta hai, uska koi kharcha nahi.

## Dikkat ho to

- **Naam bolne par nahi jaagta:** paas se saaf "Iris" boliye. Setup mein "Aasaan wake word" on karke dekhiye.
- **Galti se jaag jaata hai:** "Aasaan wake word" off rakhiye.
- **Khud ki aawaz sunke ruk jaati hai:** "Echo fix" on kariye, ya earphone lagaiye.
- **Aawaz dheemi hai:** baat ke dauran volume button dabaiye (ye call volume hai).
- **Model error:** Setup mein model khali chhod dijiye, app khud doosra model try karta hai.
- Log section mein dikhta hai kya suna, kya bola aur kya kiya.

## Build

GitHub Actions (`.github/workflows/build.yml`): Vosk model download, `gradle assembleRelease`, Release mein APK. App ek fixed key (`app/iris.keystore`) se sign hota hai, isliye naya APK purane ke upar install ho jata hai.
