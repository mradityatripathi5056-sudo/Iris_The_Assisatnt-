# Nova app guide. Format: "## Name | aliases | packages", then the guide lines.
# Layouts change between app versions and phone brands: always check with read_screen.

## General | general, any app, common | 
- Search: magnifier icon or a "Search ..." bar at the top. After typing use type_text with submit=true, or tap the matching suggestion.
- Menus: 3 dots (desc "More options") top-right; 3 lines (desc "Menu" / "Navigation drawer") top-left; in Google apps your profile picture top-right opens account and settings.
- Create / New / Compose / Add: round "+" or pencil button, usually bottom-right.
- Back: arrow top-left, or press(back). Close: "X". Dialogs: "OK" / "Allow" / "Continue" on the right, "Cancel" on the left.
- Bottom bar tabs switch the main sections of an app. Long-press an item for Copy / Delete / Share / Select.
- Share: "Share" icon (three joined dots or an arrow), then pick the app and the person.
- Popups: update / rate us / offer / "turn on notifications" -> "Not now", "Later", "Skip", "No thanks" or "X". Permission asks -> "While using the app" or "Allow" only if the task needs it. Video ads -> "Skip ad" after about 5 seconds.
- Login, OTP, password, payment, KYC screens: stop and tell the user to do it themselves.
- Button not in the list? scroll down, or look_at_screen and tap_point.
- Faster than tapping: direct tools (send_whatsapp, make_call, play_music, maps, set_alarm, open_settings...) and the links listed under each app (open_link).

## WhatsApp | whatsapp, whats app, wa, watsapp, व्हाट्सएप, whatsapp business | com.whatsapp, com.whatsapp.w4b
Direct tools first: send_whatsapp, whatsapp_reply, read_whatsapp, chat_mode, whatsapp_call (video=true for a video call), send_photo (screenshot / latest photo).
- Bottom tabs: Chats, Updates (status + channels), Communities, Calls. Top: camera icon, search bar ("Ask Meta AI or Search"), 3-dot menu (New group, New broadcast, Linked devices, Starred, Settings).
- New chat: green round button bottom-right of Chats.
- Inside a chat, top bar: back, contact name (tap = info, mute, block), video-camera icon = Video call, phone icon = Voice call, 3-dot (View contact, Search, Mute, Disappearing messages, Wallpaper, More: Clear chat, Export chat, Block).
- Inside a chat, bottom: emoji, "Message" box, paperclip = attach (Document, Camera, Gallery, Audio, Location, Contact, Poll, Event), camera icon, mic (hold to record; becomes the Send arrow after typing).
- Reply to one message: long-press it, then the reply arrow at the top. Long-press also gives Star, Delete, Forward, Copy, 3-dot (Info, Pin, Edit).
- Status: Updates tab -> camera / pencil button bottom-right, or "My status".
- Link: https://wa.me/<countrycode+number>?text=<text> opens a chat with the text ready.
- Tasks: chat kholna = Chats tab -> search bar mein naam -> chat tap. Starred/media: chat name tap -> Media, links and docs. Group banana: 3-dot -> New group -> log chuno -> naam -> tick.
- Settings: 3-dot -> Settings (Account/Privacy: last seen, profile photo, status privacy; Chats: wallpaper, backup; Notifications). Status lagana: Updates -> My status.
- Links: https://wa.me/<number> chat kholta hai (upar wala text wala version message ready karta hai). Send hamesha user ki haan ke baad hi dabao.

## Telegram | telegram, tg, टेलीग्राम | org.telegram.messenger, org.telegram.plus
- Top-left 3 lines = menu (New Group, Contacts, Calls, Saved Messages, Settings). Top-right magnifier = search. Pencil button bottom-right = new message.
- Inside a chat: tap the name for the profile (Call, Video call, Mute); 3-dot: Call, Video Call, Search, Mute, Clear history. Bottom: emoji, "Message" box, paperclip (Gallery, File, Location, Contact, Poll), mic (tap once to switch to round video), Send arrow after typing.
- Link: https://t.me/<username> opens a person, group or channel.
- Tasks: Saved Messages = khud ko note bhejna (menu -> Saved Messages). Channel/group join: search -> naam -> Join. Media download: chat name -> Media/Files tab.
- Settings: menu -> Settings (Privacy and Security, Notifications, Data and Storage: auto-download band karne ke liye).
- Links: tg://resolve?domain=<username> aur https://t.me/<username> dono profile/channel kholte hain.

## Instagram | instagram, insta, ig, इंस्टाग्राम, instagram lite | com.instagram.android, com.instagram.lite
- Bottom bar (new layout): Home, Reels, Messages (paper plane), Search, Profile. Older layout: Home, Search, + Create, Reels, Profile, and Messages is the paper-plane / messenger icon top-right on Home. Check which with read_screen.
- Create post / story / reel: "+" (top-left of Home in the new layout, bottom-middle in the old one) -> pick from gallery -> Next -> caption -> Share.
- Messages: open a chat; "Message..." box at the bottom with camera, mic, gallery, sticker; voice and video call icons top-right.
- Profile tab: Edit profile, Share profile; 3 lines top-right = Settings and activity, Saved, Archive.
- On a post: heart = like, speech bubble = comment, paper plane = share, bookmark on the right = save.
- Links: https://instagram.com/<username> opens a profile; https://instagram.com/direct/inbox/ opens messages.
- Tasks: kisi ki profile = Search tab -> username -> profile (Follow/Message buttons). Reel save: bookmark icon; saved dekhna: Profile -> 3 lines -> Saved. Story dekhna: Home ke upar gol circles.
- Settings: Profile -> 3 lines -> Settings and activity (Account privacy, Notifications, Time management). Close Friends / story reply settings wahin.
- Links: https://instagram.com/<username> profile, https://instagram.com/reels/ reels feed, https://instagram.com/direct/inbox/ messages.

## Facebook | facebook, fb, फेसबुक, facebook lite | com.facebook.katana, com.facebook.lite
- Top: "+" (create), magnifier (search), Messenger icon. Tabs (top or bottom): Home, Video / Reels, Friends, Marketplace, Notifications, Menu (profile picture or 3 lines: Settings, Saved, Groups, Log out).
- New post: tap "What's on your mind?" at the top of Home, type, then "Post".
- Under a post: Like, Comment, Share.
- Link: https://facebook.com/<profile>.
- Tasks: dost dhoondhna = magnifier -> naam -> People. Group: Menu -> Groups. Saved posts: Menu -> Saved. Marketplace mein sirf dekho, payment/chat-link par kabhi paisa mat bhejo.
- Settings: Menu -> gear icon (Privacy, Notifications, Password and security — password user khud badle).
- Links: https://facebook.com/search/top/?q=<words> search kholta hai.

## Messenger | messenger, fb messenger | com.facebook.orca
- Chats list; pencil top-right = new message; search bar at the top. Inside a chat: voice call and video call icons top-right; "Aa" message box, camera, gallery, mic, like at the bottom.

## Snapchat | snapchat, snap, स्नैपचैट | com.snapchat.android
- Opens on the camera. Big round button = take snap (hold = video). Bottom tabs: Map, Chat, Camera, Stories, Spotlight.
- After a snap: blue "Send To" arrow bottom-right, pick friends, Send. Chat tab: tap a friend; message box at the bottom, call and video icons at the top.
- Tasks: dost add = Chat tab -> + / search -> username. Memories: camera screen par neeche swipe / gallery icon. Story lagana: snap ke baad 'My Story'.
- Settings: Profile (Bitmoji top-left) -> gear top-right (Notifications, Privacy: who can contact/view story).
- Link: https://snapchat.com/add/<username> dost add karne ki profile kholta hai.

## X (Twitter) | x, twitter, ट्विटर | com.twitter.android
- Bottom tabs: Home, Search, (Grok), Communities, Notifications, Messages. Profile picture top-left = menu (Profile, Bookmarks, Settings).
- New post: round "+" / feather button bottom-right -> type -> "Post".
- Link: https://x.com/<username>.
- Tasks: search = Search tab -> words -> Latest/People tabs. Post save: bookmark icon; dekhna: profile picture -> Bookmarks. Kisi ko follow: profile -> Follow.
- Settings: profile picture -> Settings and privacy (Notifications, Privacy and safety).
- Links: https://x.com/search?q=<words> search, https://x.com/<username> profile.

## LinkedIn | linkedin, linked in | com.linkedin.android
- Bottom tabs: Home, Video, My Network, Post (+), Notifications, Jobs. Search bar at the top; messaging icon top-right; profile picture top-left (View profile, Settings).
- New post: "Post" tab -> type -> Post. Jobs: Jobs tab -> search bar.
- Tasks: naukri = Jobs tab -> title/city search -> job tap (Apply user khud kare). Connection bhejna: profile -> Connect. Profile edit: apni photo -> View profile -> pencil.
- Settings: profile picture -> Settings (Visibility, Notifications, Sign in & security — password user khud).
- Links: https://linkedin.com/in/<id> profile, https://linkedin.com/jobs/search/?keywords=<words> jobs search.

## Threads | threads | com.instagram.barcelona
- Bottom: Home, Search, New thread (+ / pencil), Activity (heart), Profile. New thread -> type -> Post.

## Pinterest | pinterest | com.pinterest
- Bottom: Home, Search, + Create, Messages / Updates, Saved / Profile. Open a pin and tap the red "Save" to keep it on a board.
- Tasks: idea dhoondhna = Search tab -> words -> pin tap -> Save (board chuno). Apne boards: Saved/Profile tab.
- Settings: Profile -> 3-dot / gear (Notifications, Privacy).
- Link: https://pinterest.com/search/pins/?q=<words> search kholta hai.

## Reddit | reddit | com.reddit.frontpage
- Bottom: Home, Communities, Create (+), Chat, Inbox. Magnifier top = search. Up / down arrows on a post = vote.
- Link: https://reddit.com/r/<community>.
- Tasks: community join = search -> r/<name> -> Join. Post save: bookmark icon; Saved: profile -> Saved. Comment: speech-bubble icon.
- Settings: profile picture -> Settings (Notifications, Account).
- Links: https://reddit.com/r/<community> community, https://reddit.com/search/?q=<words> search.

## Quora | quora | com.quora.android
- Bottom: Home, Following, Answer, Spaces, Notifications. "Ask" / search bar at the top.

## Discord | discord | com.discord
- Left column = servers, next to it the channels; bottom: Home, Notifications, You. Message box "Message #channel" at the bottom.

## Signal | signal | org.thoughtcrime.securesms
- Pencil bottom-right = new chat. Inside a chat: video and voice call icons top-right; message box, "+" attach and mic at the bottom.

## ShareChat | sharechat, share chat | in.mohalla.sharechat
- Bottom tabs: Home, Video, Create (+), Chat, Profile. Magnifier at the top = search.

## Moj | moj | in.mohalla.video
- Swipe up for the next video. Bottom: Home, Discover, + Create, Inbox, Profile.

## Josh | josh | com.eterno.shortvideos
- Swipe up for the next video. Bottom: Home, Discover, + Create, Inbox, Profile.

## Truecaller | truecaller, true caller | com.truecaller
- Search bar at the top: type a number to see whose it is. Tabs: Calls, Messages, Contacts, Premium. Block: open the number -> Block. For calling use make_call.
- Tasks: number pehchanna = search bar mein number -> naam/spam report dikhta hai. Spam block: number kholo -> Block -> Block spam. SMS tab mein OTP wale messages kabhi mat padho/batao.
- Settings: profile/3-dot -> Settings (Block, Notifications, Caller ID). Premium kharidna user ka kaam hai.

## Phone | phone, dialer, dial pad, call app, फोन, dialler | com.google.android.dialer, com.samsung.android.dialer, com.android.dialer, com.android.contacts, com.android.incallui
Use make_call / call_log / answer_call / reject_call instead of tapping.
- Tabs: Favourites, Recents, Contacts, Keypad (green round icon bottom-right opens the keypad).
- During a call: Mute, Keypad, Speaker, Add call, Hold, red End button at the bottom.
- Tasks: number save = Keypad mein number -> Add to contacts. Block: Recents -> number -> Details/Block. Voicemail: keypad par 1 long-press (carrier par nirbhar).
- Settings: 3-dot -> Settings (Display options, Blocked numbers, Calling accounts/SIM). Call recording har phone par nahi hoti.

## Messages | messages, sms, text message, मैसेज | com.google.android.apps.messaging, com.samsung.android.messaging, com.android.mms
Use send_sms / read_sms. "Start chat" button bottom-right = new message; send arrow is right of the text box. Never read out or type OTPs for anyone else.
- Tasks: chat kholna = list mein naam tap; naya = Start chat -> naam/number. Photo bhejna: chat mein + / gallery icon -> photo -> Send. Block: chat -> 3-dot -> Details -> Block.
- Settings: profile/3-dot -> Settings (Notifications, Spam protection, RCS chats). OTP kabhi kisi ko mat batao/type karo.

## Contacts | contacts, contact list, कॉन्टैक्ट | com.google.android.contacts, com.samsung.android.app.contacts
Use find_contact / add_contact / update_contact / delete_contact. In the app: "+" bottom-right = new contact; open a contact for Call, Text, Video, Edit (pencil).

## Gmail | gmail, email, mail, ईमेल, g mail | com.google.android.gm
- Compose: pencil "Compose" button bottom-right -> To, Subject, Compose email -> Send (paper plane top-right).
- Search: "Search in mail" bar at the top. 3 lines top-left: Inbox, Starred, Snoozed, Sent, Drafts, Spam, Bin, Settings.
- Open email: reply arrow; 3-dot for Reply all, Forward, Mark unread; bin icon at the top = delete.
- Link: mailto:<address>?subject=<subject>&body=<text> opens a ready email; then tap Send. Confirm the address, subject and text with the user first.
- Tasks: mail dhoondhna = 'Search in mail' mein sender/words (from:<name>, has:attachment bhi chalta hai). Star: mail khol kar star icon; Starred folder 3-lines menu mein. Attachment download: mail mein file card par download icon.
- Settings: 3 lines -> Settings -> account (Notifications, Signature, Vacation responder). Account/password user khud sambhale.
- Link: mailto:<address>?subject=<subject>&body=<text> (upar). Bhejne se pehle address+text user se confirm karo.

## Outlook | outlook, hotmail, microsoft outlook | com.microsoft.office.outlook
- New email: pencil / "New mail" bottom-right. Bottom: Mail, Search, Calendar (or Apps). Folders: profile icon top-left.

## Google Meet | meet, google meet, duo, google duo | com.google.android.apps.tachyon, com.google.android.apps.meetings
- "New" / "New meeting" to start, "Join with a code" to type a code. In a call: mic, camera and red end button at the bottom; 3-dot for more.
- Link: https://meet.google.com/<code>.
- Tasks: meeting join = 'Join with a code' -> code -> Join. Nayi meeting = New -> Start instant meeting, link Share se bhejo. Schedule: Calendar mein event + 'Add Google Meet'.
- Call mein: neeche mic/camera band-chalu, chat bubble, haath uthana (raise hand), 3-dot mein captions/settings.
- Link: https://meet.google.com/<code> seedha join screen kholta hai.

## Zoom | zoom | us.zoom.videomeetings
- Home: New Meeting, Join (enter the meeting ID), Schedule, Share screen. In a meeting: Mute / Unmute and Start / Stop video at the bottom-left, red Leave / End at the top-right.
- Link: https://zoom.us/j/<meeting id>.
- Tasks: join = Join -> Meeting ID (+ passcode user de to) -> Join Meeting. Schedule = Schedule -> topic/time -> Save, invite Share karo.
- Meeting mein: Mute/Stop video neeche-left, Participants/Chat neeche, Leave top-right (laal). Settings: neeche Settings tab (Meetings, Notifications).
- Link: https://zoom.us/j/<meeting id> join kholta hai.

## Microsoft Teams | teams, ms teams, microsoft teams | com.microsoft.teams
- Bottom: Activity, Chat, Teams, Calendar, Calls. Join a meeting from Calendar -> Join. In a call: camera, mic and red hang-up button.

## Chrome | chrome, google chrome, browser, क्रोम | com.android.chrome, com.chrome.beta
- Address bar at the top (bottom on some phones): type a site or a search, then submit. Square with a number next to it = all tabs; "+" there = new tab.
- 3-dot: New tab, New Incognito tab, History, Downloads, Bookmarks, Recent tabs, Share, Find in page, Translate, Desktop site, Settings.
- Faster: open_link with the full https:// address.
- Tasks: site kholna = address bar mein naam/URL + submit (open_link zyada tez hai). Download dekhna: 3-dot -> Downloads. Page save: 3-dot -> star/Bookmark; Bookmarks 3-dot mein.
- Settings: 3-dot -> Settings (Privacy: clear browsing data; Passwords user khud dekhe; Site settings: notifications band karna). Incognito: 3-dot -> New Incognito tab.
- Link: https://www.google.com/search?q=<words> search kholta hai.

## Firefox | firefox, mozilla | org.mozilla.firefox
- Address bar at the bottom or top; tabs button next to it; 3-dot for History, Bookmarks, Downloads, Settings. Faster: open_link.

## Samsung Internet | samsung internet, internet browser | com.sec.android.app.sbrowser
- Address bar at the top; bottom bar: back, forward, home, bookmarks, tabs, 3 lines menu. Faster: open_link.

## Brave | brave, brave browser | com.brave.browser
- Address bar at the top or bottom; tabs button; 3-dot menu like Chrome. Faster: open_link.

## Google | google, google search, google app, search | com.google.android.googlequicksearchbox
- Search bar at the top; mic icon = voice search; camera icon = Lens. Bottom: Home, Search, Saved / Notifications.
- Faster: open_link https://www.google.com/search?q=<words>, or answer yourself with Google Search.

## Gemini | gemini, bard, google gemini | com.google.android.apps.bard
- "Ask Gemini" box at the bottom, mic, "+" for photos and files; menu top-left for old chats.

## ChatGPT | chatgpt, chat gpt, openai | com.openai.chatgpt
- Message box at the bottom ("Ask anything"), "+" for photos and files, mic and voice mode button on the right; two lines top-left = old chats; pencil = new chat.

## Claude | claude, anthropic | com.anthropic.claude
- Message box at the bottom, "+" for photos and files, voice button; menu top-left for old chats; new chat button at the top.

## Perplexity | perplexity | ai.perplexity.app.android
- "Ask anything" box at the bottom, mic; Library tab for old searches.

## YouTube | youtube, yt, यूट्यूब, you tube | com.google.android.youtube, app.revanced.android.youtube
Use youtube_search to find videos and play_music for songs.
- Bottom tabs: Home, Shorts, + (Create), Subscriptions, You (History, Playlists, Downloads, Settings). Magnifier top-right = search; cast icon at the top.
- Playing a video: tap the video once to show controls. Centre = pause / play; double-tap the left / right side = back / forward 10 seconds; square bottom-right = full screen; gear = quality, speed, captions. "Skip" / "Skip ad" bottom-right of the video after a few seconds.
- Under the video: Like, Dislike, Share, Download, Save (playlist); "Subscribe" next to the channel name.
- Shorts: swipe up = next. Link: https://www.youtube.com/results?search_query=<words>.
- Tasks: channel kholna = video ke neeche channel naam tap -> Subscribe/Videos/Playlists tabs. Download (Premium/offline): video ke neeche Download; Downloads 'You' tab mein. History: You tab -> History.
- Settings: You tab -> gear (Quality, Notifications, Playback, Downloads). Playback speed: video par gear -> Playback speed.
- Links: https://www.youtube.com/results?search_query=<words> search, https://www.youtube.com/watch?v=<id> video, https://www.youtube.com/@<channel> channel.

## YouTube Music | youtube music, yt music | com.google.android.apps.youtube.music
Use play_music. Bottom: Home, Samples, Explore, Library. Magnifier top-right = search. Mini player at the bottom: tap it for the full player (shuffle, previous, play / pause, next, repeat).

## Spotify | spotify, स्पॉटिफाई | com.spotify.music
Use play_music. Bottom: Home, Search, Your Library, (Premium / Create). In a playlist or album: green round play button, shuffle icon next to it. Mini player sits above the bottom bar.
- Link: https://open.spotify.com/search/<words>.
- Tasks: gaana/playlist = Search tab -> naam -> tap karke play (play_music tez hai). Like: player mein + / heart; Liked Songs Your Library mein. Playlist banana: Your Library -> + -> naam.
- Download (Premium): playlist/album mein download arrow; offline sunna Library -> Downloaded. Settings: Home par profile/gear (Audio quality, Notifications, Data saver).
- Links: spotify:search:<words> app mein search, https://open.spotify.com/search/<words> web search.

## JioSaavn | jiosaavn, saavn, jio saavn | com.jio.media.jiobeats
Use play_music. Bottom: Home, Search, Library, Pro. Search -> tap the song -> it plays.
- Tasks: Search -> gaana/artist -> tap play (play_music tez hai). Playlist: Library -> Playlists -> Create. Download Pro mein hota hai, kharidna user ka kaam.
- Settings: profile/gear (Audio quality, Notifications). Link: https://www.jiosaavn.com/search/<words>.

## Gaana | gaana, गाना app | com.gaana
Use play_music. Bottom: Home, Search, Podcasts / Radio, My Music. Search -> tap the song.
- Tasks: Search -> gaana tap play (play_music tez hai). Apni playlist: My Music -> Playlists. Download Gaana Plus mein.
- Settings: profile -> Settings (Audio quality, Notifications). Link: https://gaana.com/search/<words>.

## Wynk Music | wynk, wynk music | com.bsbportal.music
Use play_music. Bottom: Home, Search, (Podcasts), My Music.
- Tasks: Search -> gaana tap play (play_music tez hai). Downloads/Library tab mein saved gaane. HelloTunes/caller tune kharidna user ka kaam hai.
- Settings: profile/menu -> Settings (Audio quality, Notifications).

## Amazon Music | amazon music, prime music | com.amazon.mp3
- Bottom: Home, Find (search), Library. Search -> song -> play.

## Apple Music | apple music | com.apple.android.music
- Bottom: Home / Listen Now, Browse, Radio, Library, Search.

## Netflix | netflix, नेटफ्लिक्स | com.netflix.mediaclient
- First screen "Who's watching?" -> tap the profile. Bottom: Home, (Games), New & Hot, My Netflix (downloads, My List). Magnifier top-right = search.
- Title page: "Play", "My List", "Download". In the player: tap for controls; "Skip Intro" and "Next Episode" bottom-right.
- Tasks: search = magnifier -> title. My List mein add: title page -> My List (+). Download: title/episode par download icon; Downloads 'My Netflix' mein. Profile badalna: My Netflix -> profile photo.
- Settings: My Netflix -> menu/gear (App Settings: download quality, notifications; Account user khud).
- Link: https://netflix.com/search?q=<words> search kholta hai.

## Prime Video | prime video, amazon prime, prime, amazon prime video | com.amazon.avod.thirdpartyclient
- Bottom: Home, (Store), Live, Find / Search, My Stuff / Downloads. Title page: "Watch now" / "Play", "Download", "Watchlist".
- Tasks: search = Find/Search tab -> title. Watchlist: title page -> Watchlist (+). Download: title page -> Download; My Stuff/Downloads mein milta hai. Rent/buy kabhi mat karo — user khud.
- Settings: My Stuff -> gear (Stream & download quality, Notifications).
- Link: https://primevideo.com search ke liye app ka Find tab zyada bharosemand hai.

## JioHotstar | hotstar, jiohotstar, jio hotstar, disney hotstar, jiocinema, jio cinema | in.startv.hotstar, com.jio.media.ondemand
- Bottom: Home, Search, (Sparks / News), Downloads, My Space. Live cricket is on Home or Sports. Title page: "Watch Now".
- Tasks: search = Search tab -> title/team. Live match: Home/Sports banner tap. Download: title page par Download (plan par nirbhar); Downloads tab mein.
- Settings: My Space -> gear/menu (Downloads quality, Notifications, Account user khud). Subscription kharidna user ka kaam.

## SonyLIV | sonyliv, sony liv | com.sonyliv
- Bottom: Home, Search, (Shorts / Premium), Downloads, My Account. Live sports on Home.

## ZEE5 | zee5, zee 5, zee five | com.graymatrix.did
- Bottom: Home, (Shows / Movies), Search, Downloads, More.

## MX Player | mx player, mxplayer | com.mxtech.videoplayer.ad, com.mxtech.videoplayer.pro
- Local videos: Folders tab -> tap a file. Online tab for shows. In the player: lock icon; swipe up / down on the left = brightness, on the right = volume.

## VLC | vlc, vlc player | org.videolan.vlc
- Bottom: Video, Audio, Browse, Playlists, More. Tap a file to play.

## JioTV | jiotv, jio tv | com.jio.jioplay.tv
- Channels by category; search at the top; tap a channel to play.

## Pocket FM | pocket fm, pocketfm | com.radio.pocketfm
- Bottom: Home, Search / Explore, Library. Open a show -> Play.

## Kuku FM | kuku fm, kukufm, kuku | com.vlv.aravali
- Bottom: Home, Search, Library. Open a show -> Play.

## Google Maps | maps, google maps, map, मैप, navigation | com.google.android.apps.maps
Use the maps tool. Links: google.navigation:q=<place> starts driving navigation directly (add &mode=w for walking, &mode=l for two-wheeler); geo:0,0?q=<place> shows a place; https://www.google.com/maps/search/<words> for nearby searches.
- App: "Search here" bar at the top; chips below it (Restaurants, Petrol, ATMs, Hotels). Place card: Directions (blue), Start, Call, Save, Share.
- Directions: pick car / two-wheeler / walk / transit at the top, then "Start". Bottom tabs: Explore, You, Contribute. Profile picture top-right: Location sharing, Offline maps, Timeline, Settings.
- Tasks: jagah save = place card -> Save -> list chuno; Saved 'You' tab mein. Rasta share: Directions -> 3-dot -> Share directions. Live location share sirf user ke kehne par: profile -> Location sharing.
- Settings: profile photo -> Settings (Navigation settings: avoid tolls/highways, voice; Offline maps download).
- Links upar: google.navigation:q=<place> navigation, geo:0,0?q=<place> jagah, https://www.google.com/maps/search/<words> nearby search.

## Google Photos | photos, google photos | com.google.android.apps.photos
- Bottom: Photos, Collections (albums, favourites, Bin), Search / Ask Photos. Open a photo: Share, Edit, Lens, Delete (bin) at the bottom; swipe up for details. Long-press to select many.
- To send the latest photo to someone use send_photo(source=last_photo).
- Tasks: photo dhoondhna = Search tab mein 'beach', kisi ka naam ya saal likho. Album banana: Collections -> + Create album. Delete ki photo: Collections -> Bin (30 din).
- Settings: profile photo -> Photos settings (Backup user khud on/off kare — storage/account ka mamla hai).
- Latest photo bhejna ho to send_photo(source=last_photo) use karo.

## Gallery | gallery, गैलरी, photo gallery | com.sec.android.gallery3d, com.miui.gallery, com.coloros.gallery3d, com.oneplus.gallery, com.vivo.gallery, com.android.gallery3d, com.motorola.gallery, com.transsion.gallery
- Tabs: Pictures / Photos, Albums, (Stories). Open a photo: bottom bar Share, Edit, Delete, More (3 dots: details, set as wallpaper). Long-press to select many.
- To send the latest photo or screenshot to someone use send_photo.
- Tasks: album kholna = Albums tab. Photo share: photo kholo -> Share -> app/person. Wallpaper: photo -> 3-dot/More -> Set as wallpaper. Delete: bin icon, confirm user se.
- Settings: 3-dot -> Settings (sync/backup user khud). Latest photo/screenshot bhejne ke liye send_photo.

## Camera | camera, कैमरा, cam | com.android.camera, com.sec.android.app.camera, com.google.android.GoogleCamera, com.oplus.camera, com.oppo.camera, com.android.camera2, com.motorola.camera3, com.vivo.camera, com.transsion.camera
Use take_photo. Big round button bottom-centre = shutter; round arrows next to it = switch front / back; small thumbnail bottom-left = last photo. Mode strip above the shutter: Photo, Video, Portrait, Night, Pro. Video: switch to Video, red button to start / stop.
- Tasks: video = mode strip mein Video -> laal button start/stop. Front camera = gol arrows wala switch (take_photo selfie=true). Photo dekhna: neeche-left thumbnail.
- Settings: gear icon (photo size, grid, location tag). Flash: bijli wala icon (Auto/On/Off).

## Google Drive | drive, google drive | com.google.android.apps.docs
- "+ New" bottom-right (Upload, Scan, Folder, Docs, Sheets). Search bar at the top. Bottom: Home, Starred, Shared, Files. 3-dot on a file: Share, Download, Rename, Make available offline.
- Tasks: file dhoondhna = search bar (type:pdf, owner:me jaise words bhi). Share: file 3-dot -> Share -> email/link (link sharing user se poochh kar). Download/offline: 3-dot -> Download / Make available offline.
- Settings: profile/3-lines -> Settings (backup, notifications). Bin: 3-lines -> Bin. Link: https://drive.google.com.

## Google Docs | docs, google docs | com.google.android.apps.docs.editors.docs
- "+" bottom-right = new document. Open a doc: pencil = edit; 3-dot: Share & export, Find, Print.
- Tasks: naya doc = + -> New document; naam upar tap karke badlo. Share: upar share icon -> email (user se confirm). PDF banana: 3-dot -> Share & export -> Save as PDF.
- Settings: 3-lines menu -> Settings. Link: https://docs.google.com.

## Google Sheets | sheets, google sheets | com.google.android.apps.docs.editors.sheets
- "+" bottom-right = new sheet. Tap a cell, type in the bar, tick to save.

## Google Slides | slides, google slides | com.google.android.apps.docs.editors.slides
- "+" = new presentation; play button at the top to present.

## Calendar | calendar, google calendar, कैलेंडर | com.google.android.calendar, com.samsung.android.calendar, com.android.calendar, com.coloros.calendar
Use calendar_events / add_event. In the app: "+" bottom-right (Event, Task, Birthday); 3 lines top-left to switch Day / 3 days / Week / Month / Schedule.
- Tasks: event banana calendar_events/add_event se tez hai. App mein: + -> Event -> title/time -> Save. Event dhoondhna: magnifier top par.
- Settings: 3 lines -> Settings (notifications, default view). Doosra account/calendar dikhana bhi wahin se.
- Link: https://calendar.google.com.

## Google Keep | keep, google keep, keep notes | com.google.android.keep
Nova's own notes: note_add / note_list. In Keep: "+" bottom-right (Text, List, Picture, Drawing, Audio); Title and Note boxes; the back arrow saves.

## Google Lens | lens, google lens | com.google.ar.lens
- Point the camera and tap the shutter (magnifier); modes: Translate, Search, Homework, Text. Gallery icon on the left picks a saved photo. look_at_screen can also read things for the user.

## Google Translate | translate, google translate, anuvad, अनुवाद | com.google.android.apps.translate
- Language buttons at the top (tap to change, arrows to swap). "Enter text" box; Mic, Conversation, Camera at the bottom. Faster: translate yourself.

## Play Store | play store, playstore, google play, app store | com.android.vending
- Search bar at the top ("Search apps & games"). Bottom: Games, Apps, Search, (Books). App page: green "Install", "Open", "Update", "Uninstall". Profile picture top-right: Manage apps & device (Update all), Payments (never touch), Settings.
- Links: market://details?id=<package> opens an app page; market://search?q=<words> searches. Free installs are fine when the user asks; never buy a paid app or an in-app item.
- Tasks: app update = profile photo -> Manage apps & device -> Updates available -> Update all (ya ek app Update). App dhoondhna = upar search; Install sirf free app aur user ke kehne par.
- Settings: profile -> Settings (Network preferences: auto-update Wi-Fi par; Notifications). Payments/subscription kabhi mat chhuo.
- Links: market://details?id=<package> app page, market://search?q=<words> search.

## Files | files, file manager, my files, downloads, फाइल, files by google | com.google.android.apps.nbu.files, com.sec.android.app.myfiles, com.mi.android.globalFileexplorer, com.coloros.filemanager, com.android.documentsui, com.transsion.filemanagerx
- Files by Google: bottom Clean, Browse, Share. Browse: Downloads, Images, Videos, Audio, Documents, Apps, Internal storage.
- Samsung My Files: Recent, Categories (Images, Videos, Audio, Documents, Downloads, APKs), Storage. Long-press a file: Share, Move, Copy, Rename, Delete.
- Tasks: download dhoondhna = Browse -> Downloads. Badi file saaf karna = Clean tab -> suggestions (delete se pehle user se poochho). Share: file long-press -> Share.
- Settings: 3-dot/menu -> Settings (hidden files dikhana). APK install karna user khud kare.

## Clock | clock, alarm, घड़ी, alarm clock | com.google.android.deskclock, com.sec.android.app.clockpackage, com.android.deskclock, com.oneplus.deskclock, com.coloros.alarmclock
Use set_alarm / set_timer. Tabs: Alarm, World clock, Timer, Stopwatch, (Bedtime). Alarm tab: "+" to add, the switch turns an alarm on / off.
- Tasks: alarm/timer set_alarm/set_timer se tez hai. Stopwatch: Stopwatch tab -> play. World clock: + -> sheher. Bedtime tab mein sleep schedule.
- Settings: 3-dot -> Settings (alarm sound, snooze length, silent mode mein bhi bajna).

## Calculator | calculator, कैलकुलेटर | com.google.android.calculator, com.sec.android.app.popupcalculator, com.miui.calculator, com.coloros.calculator
Calculate yourself and say the answer.

## Recorder | recorder, voice recorder, sound recorder, recording | com.google.android.apps.recorder, com.sec.android.app.voicenote, com.android.soundrecorder, com.coloros.soundrecorder
- Big red / round button = start; the same or a square button = stop; then save and name.

## Settings | settings, सेटिंग, setting, phone settings | com.android.settings
Use open_settings(page) for a direct page, and quick_toggle / set_brightness / volume / set_dnd for switches. In Settings: "Search settings" bar at the top finds anything. Before changing screen lock, security, accounts or reset options ask the user.
- Tasks: kuch bhi dhoondhna = upar 'Search settings' mein likho (jaise 'hotspot', 'app lock'). App ki jaankari: Apps -> app -> Storage (cache clear), Permissions, Force stop — open_settings(page=apps, app=<name>) seedha kholta hai.
- Aam raaste: Battery -> Battery usage; Display -> Dark theme/Brightness; Sound -> ringtone; Accessibility -> installed apps (Nova yahin on hoti hai).
- Lock/security/account/reset badalne se pehle hamesha user se poochho; PIN/password user khud daale.

## Google Home | google home, home app | com.google.android.apps.chromecast.app
- Favourites / Devices tabs; tap a device tile to turn it on / off.

## Google Fit | fit, google fit | com.google.android.apps.fitness
- Home shows steps and Heart Points; "+" adds an activity; Journal and Browse tabs.

## Samsung Health | samsung health, health app | com.sec.android.app.shealth
- Home shows steps, sleep, water; tap a card for details; 3 lines for more.

## Google News | google news, news | com.google.android.apps.magazines
- Bottom: For you, Headlines, Following, Newsstand. Faster: search the news yourself.

## Google Classroom | classroom, google classroom | com.google.android.apps.classroom
- Class cards on home; "+" top-right joins a class; inside a class: Stream, Classwork, People.

## Amazon | amazon, amazon shopping, अमेज़न | in.amazon.mShop.android.shopping, com.amazon.mShop.android.shopping
- Search bar at the top ("Search Amazon.in") with mic and camera. Bottom: Home, You (Your Orders, Buy Again, Lists, Account), More, Cart, Menu.
- Product page: price, "Add to Cart", "Buy Now". Track: You -> Your Orders -> the order -> Track package.
- Never place an order or pay: tell the user the item and price and let them press Buy / Place order. Amazon Pay is off limits.
- Tasks: order track = You -> Your Orders -> order -> Track package. Wishlist: product par heart; Lists 'You' tab mein. Return: Your Orders -> item -> Return (final step user).
- Settings: Menu (3 lines) -> Settings (Notifications, Addresses user khud).
- Links: https://www.amazon.in/s?k=<words> search, https://www.amazon.in/dp/<ASIN> product. Order/pay kabhi mat karo.

## Flipkart | flipkart, फ्लिपकार्ट | com.flipkart.android
- Search bar at the top. Bottom: Home, (Play / SuperCoin), Categories, Account (Orders, Wishlist), Cart. Product: "Add to cart", "Buy now". Orders: Account -> Orders. Never place an order or pay.
- Tasks: order track = Account -> Orders -> order. Wishlist: product par heart; Account -> Wishlist. Return: Orders -> item -> Return (final user).
- Settings: Account -> gear (Notifications, Addresses user khud).
- Link: https://www.flipkart.com/search?q=<words> search. Order/pay kabhi mat karo.

## Meesho | meesho, मीशो | com.meesho.supply
- Search bar at the top. Bottom: Home, Categories, (Mall), Orders, Account. Product: "Add to Cart", "Buy Now". Never place an order or pay.
- Tasks: order = Orders tab -> order tap (track/return wahin, final step user). Wishlist: product par heart.
- Settings: Account -> Settings (Notifications, Address user khud).
- Link: https://meesho.com/search?q=<words> search. Order/pay kabhi mat karo.

## Myntra | myntra | com.myntra.android
- Magnifier at the top; bottom: Home, (FWD / Minis), Categories, Profile; bag icon top-right. Product: pick a size, "Add to bag". Never pay.
- Tasks: bag = top-right bag icon. Wishlist: product par heart; neeche Profile/Wishlist. Order: Profile -> Orders. Size chart product page par hota hai.
- Settings: Profile -> gear (Notifications). Link: https://www.myntra.com/<item-with-dashes> (jaise running-shoes). Order/pay kabhi mat karo.

## Ajio | ajio | com.ril.ajio
- Search at the top; bottom: Home, Categories, (Stores), Wishlist, Bag / Account. Pick a size -> "Add to bag". Never pay.
- Tasks: bag = Bag tab/icon. Wishlist: heart icon. Order: Account -> Orders. Size chunna zaroori hai Add to bag se pehle.
- Settings: Account -> Settings (Notifications). Link: https://www.ajio.com/search/?text=<words> search. Order/pay kabhi mat karo.

## Nykaa | nykaa | com.fsn.nykaa
- Search at the top; bottom: Home, Categories, (Luxe / Offers), Account; bag top-right. Never pay.

## Shopsy | shopsy | com.flipkart.shopsy
- Search bar at the top; Home, Categories, Orders, Account. Never pay.

## Snapdeal | snapdeal | com.snapdeal.main
- Search bar at the top; Home, Categories, Account, Cart. Never pay.

## Lenskart | lenskart | com.lenskart.app
- Search at the top; categories on Home (Eyeglasses, Sunglasses, Contact lenses); "Buy now" / "Add to cart". Never pay.

## JioMart | jiomart, jio mart | com.jpl.jiomart
- Search at the top; Home, Categories, (Deals), Account, Cart. Never pay.

## Blinkit | blinkit, grofers, ब्लिंकिट | com.grofers.customerapp
- Search bar at the top ("Search 'milk'"); "ADD" button on each item, "+" / "-" to change quantity; green cart bar at the bottom "View cart". Never pay or place the order; the user does it.
- Tasks: item = search -> ADD, + / - se quantity. Cart: neeche green 'View cart' bar. Order track: profile -> Your orders (live order Home par bhi dikhta hai).
- Address badalna: upar location tap (user se confirm). Link: https://blinkit.com/s/?q=<words> search. Order/pay user khud kare.

## Zepto | zepto | com.zeptoconsumerapp
- Search at the top; "ADD" on items; cart at the bottom or top. Never pay.
- Tasks: item = search -> ADD, cart neeche/top par. Order track: profile/account -> Orders.
- Address: upar location se badlo (confirm karke). Link: https://www.zepto.com. Order/pay user khud kare.

## Swiggy | swiggy, instamart, स्विगी | in.swiggy.android
- Home: Food, Instamart, Dineout tiles; search bar at the top. Restaurant -> "ADD" on dishes -> "View Cart" at the bottom. Orders: profile icon top-right -> Orders; a live order shows on Home. Never pay or place the order.
- Tasks: khana = Food tile/search -> restaurant -> dish ADD -> View Cart. Grocery = Instamart tile -> search -> ADD. Order track: profile -> Orders; live order Home par.
- Settings: profile icon -> Settings (Notifications, Addresses user khud).
- Link: https://www.swiggy.com/search?query=<words> search. Order/pay user khud kare.

## Zomato | zomato, जोमाटो | com.application.zomato
- Search at the top ("Restaurant name or a dish"); Delivery and Dining tabs. Restaurant -> "ADD" -> "View cart". Profile icon top-right -> Your orders. Never pay.
- Tasks: khana = Delivery tab -> search restaurant/dish -> ADD -> View cart. Table book: Dining tab. Order track: profile -> Your orders.
- Settings: profile icon -> Settings (Notifications, Addresses user khud).
- Link: https://www.zomato.com search ke liye app ka search bar bharosemand hai. Order/pay user khud kare.

## BigBasket | bigbasket, big basket, bb | com.bigbasket.mobileapp
- Search at the top; "Add" on items; basket icon for the cart. Never pay.

## Tata 1mg | 1mg, tata 1mg | com.aranoah.healthkart.plus
- Search medicines at the top; "Add to cart"; prescription upload. Never order medicine or pay; give the information, the user decides.

## PharmEasy | pharmeasy, pharm easy | com.phonegap.rxpal
- Search at the top; Add to cart; prescription upload. Never order or pay.

## Urban Company | urban company, urbanclap, urban clap | com.urbanclap.urbanclap
- Service tiles on Home (Salon, AC repair, Cleaning, Plumber...). The user confirms the slot and pays.

## OLX | olx | com.olx.southasia
- Search at the top; Sell (+) at the bottom; Chats tab. Never pay anyone through a chat link.

## Practo | practo | com.practo.fabric
- Search doctors or specialities at the top; booking needs the user's confirmation and payment.

## Uber | uber, उबर | com.ubercab
- "Where to?" box at the top -> type the destination -> pick a ride (Auto, Moto, Go, Premier) with prices -> "Choose / Confirm <ride>" -> confirm pickup. Tell the user the price and get a clear yes before the final confirm button. Activity tab = past trips.
- Tasks: ride = 'Where to?' -> destination -> ride type chuno (price dikhta hai) -> price user ko bata kar haan lo, tabhi Confirm. Trip share/cancel: ride ke dauran neeche panel mein.
- Settings: Account tab -> Settings (Notifications, Saved places). Payment method user khud sambhale.

## Ola | ola, ola cabs | com.olacabs.customer
- "Where to?" / "Search destination" -> pick a ride with its price -> "Book <ride>". Get a clear yes with the price first.
- Tasks: ride = destination likho -> ride type+price -> user ki haan ke baad Book. Driver ko call/message: ride screen par buttons.
- Settings: profile/menu -> Settings (Saved places, Notifications). Payment user khud.

## Rapido | rapido | com.rapido.passenger
- "Where are you going?" -> Bike / Auto / Cab with price -> "Book". Get a clear yes with the price first.
- Tasks: ride = 'Where are you going?' -> Bike/Auto/Cab+price -> user ki haan ke baad Book. Captain ko call: ride screen se.
- Settings: profile -> Settings (Notifications, Saved addresses). Payment user khud.

## Namma Yatri | namma yatri | in.juspay.nammayatri
- "Where to?" -> pick an estimate -> "Request". Get a clear yes first.

## IRCTC Rail Connect | irctc, rail connect, train ticket, railway | cris.org.in.prs.ima
- Login by the user. "Book Ticket": From, To, Date, Class, Quota -> "Search Trains". Booking and payment only by the user. PNR: "PNR Enquiry" or "My Bookings".
- Tasks: train dhoondhna = Book Ticket -> From/To/Date/Class -> Search Trains (availability dikhti hai). PNR: home par PNR Enquiry -> number. My Bookings mein purane tickets.
- Login, captcha aur payment sirf user kare. Ticket book karne ka final step kabhi mat dabao.

## Where is my Train | where is my train, train status, wimt, train running status | com.whereismytrain.android
- Search bar: train number or name -> live running status. "PNR" tab for PNR status. Works offline.

## ixigo | ixigo, ixigo trains | com.ixigo.train.ixitrain, com.ixigo
- Trains: Search trains, PNR status, Running status tiles. Flights and bus tabs. Never pay.

## MakeMyTrip | makemytrip, mmt, make my trip | com.makemytrip
- Tiles: Flights, Hotels, Trains, Bus, Cabs, Holidays. From, To, Date -> Search. Never pay.
- Tasks: flight = Flights tile -> From/To/Date -> Search (price/filter dikhao). Hotel = Hotels -> sheher/dates. Booking dekhna: My Trips tab.
- Settings: profile -> Settings (Notifications). Payment/booking final step user khud kare.

## Goibibo | goibibo | com.goibibo
- Tiles: Flights, Hotels, Trains, Bus, Cabs. Search like MakeMyTrip. Never pay.

## RedBus | redbus, red bus | in.redbus.android
- From, To, Date -> "Search buses" -> pick a bus -> seat. Never pay.

## Cleartrip | cleartrip | com.cleartrip.android
- Flights, Hotels, Buses tiles; search like the others. Never pay.

## IndiGo | indigo, 6e, indigo airlines | in.goindigo.android
- Book, Check-in, Flight status, My bookings. Web check-in needs the PNR and the user's details.

## Booking.com | booking, booking.com | com.booking
- Destination, dates, guests -> Search; Bookings / Trips tab for existing bookings.

## Airbnb | airbnb | com.airbnb.android
- "Where to?" search; tabs Explore, Wishlists, Trips, Inbox, Profile.

## OYO | oyo, oyo rooms | com.oyo.consumer
- Search a city or hotel, dates -> list of rooms. Never pay.

## DigiLocker | digilocker, digi locker | com.digilocker.android
- Login by the user (Aadhaar / OTP). Issued documents: Aadhaar, Driving licence, PAN, marksheets. Never read out ID numbers to anyone else.

## mAadhaar | maadhaar, aadhaar app, aadhar | in.gov.uidai.mAadhaarPlus
- Login and OTP by the user. Never type or read out Aadhaar numbers or OTPs.

## UMANG | umang | in.gov.umang.negd.g2c
- Search services at the top (EPFO, gas booking, DigiLocker...). Login and OTP by the user.

## MyJio | myjio, jio app, my jio | com.jio.myjio
- Home shows the plan, data left and validity. Recharge needs payment: the user does it.

## Airtel Thanks | airtel, airtel thanks | com.myairtelapp
- Home shows the plan and data left; Recharge, Bills. Payment by the user.

## Vi | vi, vodafone idea, vodafone | com.mventus.selfcare.activity
- Home shows balance and data; recharge by the user.

## Cricbuzz | cricbuzz, cricket score | com.cricbuzz.android
- Home shows live matches; tap a match for score, commentary, scorecard. Faster: Google Search the live score.

## Dailyhunt | dailyhunt, daily hunt | com.eterno
- News feed by language; topic tabs at the top.

## Inshorts | inshorts | com.nis.app
- Swipe up for the next 60-word story.

## Shazam | shazam | com.shazam.android
- Big Shazam button in the middle: tap it and let it listen; it shows the song.

## Alexa | alexa, amazon alexa | com.amazon.dee.app
- Devices tab controls smart devices; Alexa button at the top to speak.

## Apna | apna, apna jobs | com.apnatime
- Jobs feed; search by role and city; "Apply" on a job.

## Naukri | naukri, naukri.com | naukriApp.appModules.login
- Search jobs at the top; Recommended jobs; profile to update the resume.

## Microsoft 365 | office, microsoft office, word, excel, powerpoint, microsoft 365 | com.microsoft.office.officehubrow, com.microsoft.office.word, com.microsoft.office.excel, com.microsoft.office.powerpoint
- "+" / Create at the bottom (Document, Workbook, Presentation, Scan); Home shows recent files.

## WPS Office | wps, wps office | cn.wps.moffice_eng
- "+" bottom-right creates a file; recent files on Home; Files tab opens files from the phone.

## CamScanner | camscanner, cam scanner | com.intsig.camscanner
- Big camera button at the bottom to scan; then crop, filter, "Share" / "PDF".

## Adobe Scan | adobe scan | com.adobe.scan.android
- Opens the camera and captures pages; tap the thumbnail -> "Save PDF".

## Canva | canva | com.canva.editor
- Search templates at the top; "+" creates a design; tap elements to edit; Share / download icon top-right.

## Snapseed | snapseed | com.niksoftware.snapseed
- Tap "+" / Open to pick a photo; Looks and Tools; Export at the bottom.

## PicsArt | picsart, picsart editor | com.picsart.studio
- "+" bottom-centre starts editing; tools bar at the bottom; Save / Share top-right.

## InShot | inshot | com.camerasideas.instashot
- Video, Photo, Collage buttons on home; pick media -> tools at the bottom -> Save top-right.

## VN Editor | vn, vn editor, vn video editor | com.frontrow.vlog
- "+" New project -> pick clips -> edit the timeline -> Export top-right.

## Duolingo | duolingo | com.duolingo
- Home path: tap the next lesson circle -> "Start". Answers: tap words, "Check", "Continue".

## Physics Wallah | pw, physics wallah, physicswallah | xyz.penpencil.physicswala
- Batches, Study tab, Downloads; tap a lecture to play.

## Samsung Notes | samsung notes | com.samsung.android.app.notes
- "+" / pen button bottom-right creates a note; back saves.

## Free Fire | free fire, freefire, ff, free fire max, ff max | com.dts.freefireth, com.dts.freefiremax
- Use game_mode (DND, brightness) and open_app. Nova never plays matches for the user (unfair to other players and too slow). Lobby: "Start" top-right, mode selector left of it; tips from look_at_screen are fine.

## BGMI | bgmi, pubg, battlegrounds, battleground | com.pubg.imobile
- Same as Free Fire: game_mode, open the game, give tips; never play matches.

## Ludo King | ludo, ludo king | com.ludo.king
- Modes: vs Computer, Local multiplayer, Online, Play with Friends. Tap the dice to roll, tap a token to move.

## Candy Crush | candy crush | com.king.candycrushsaga
- Tap the next level on the map -> "Play". Swap candies by swiping.

## Subway Surfers | subway surfers, subway | com.kiloo.subwaysurf
- Tap to start; swipe left / right / up / down to move.

## Clash of Clans | clash of clans, coc | com.supercell.clashofclans
- Online game: open it and give tips; don't play attacks for the user.

## Chess.com | chess, chess.com | com.chess
- Play -> pick a time control; tap a piece then a square to move.

## Blocked apps | gpay, google pay, phonepe, phone pe, paytm, bhim, cred, yono, sbi, hdfc, icici, axis, kotak, groww, zerodha, kite, upstox, angel one, dhan, mt5, metatrader, mobikwik, amazon pay, dream11, mpl, rummy, google wallet, bank app | com.google.android.apps.nbu.paisa.user, com.phonepe.app, net.one97.paytm, in.org.npci.upiapp, com.dreamplug.androidapp, com.sbi.lotusintouch, com.snapwork.hdfc, com.csam.icici.bank.imobile, com.axis.mobile, com.msf.kbank.mobile, com.nextbillion.groww, com.zerodha.kite3, in.upstox.pro, com.msf.angelmobile, com.dhan.live, net.metaquotes.metatrader5, com.mobikwik_new, com.app.dream11Pro, com.mpl.androidapp, com.google.android.apps.walletnfcrel
Banking, UPI, payment, trading, betting and real-money game apps: Nova may only open them. Never tap, type, read the screen, pay, send money or trade inside them. Tell the user to do it themselves.
- Paytm, PhonePe, Google Pay (GPay), BHIM aur sab bank/UPI/trading apps: Nova sirf app KHOL sakti hai (open_app). Andar tap, type, screen padhna, balance dekhna, paisa bhejna, recharge/bill pay, trade — kuch nahi.
- PIN, OTP, password kabhi mat maango, mat batao, mat type karo. User ko saaf bolo: 'Ye aapko khud karna hoga', aur app khol kar chhod do.
