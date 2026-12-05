# Noor-e-Mother v0.8.5 — ZIP Audit & Automatic Setup

## এই ZIP-এ যা পরীক্ষা করা হয়েছে

- PWA source: `app/index.html`, `app/app.js`, `app/integrations.js`, `app/sw.js` এবং CSS উপস্থিত।
- ইসলামিক কনটেন্ট: HadeethEnc বাংলা JSON, ২৫ নবীর কনটেন্ট JSON এবং Dua/Azkar JSON অন্তর্ভুক্ত।
- Quran: এই source ZIP-এ ১১৪ সূরার ডাউনলোড করা JSON নেই। `prepare-tafsir.mjs` Windows PC-তে QuranEnc API থেকে ১১৪ সূরার আরবি পাঠ, বাংলা অনুবাদ ও মূল explanatory footnotes নামাবে। ১১৪/১১৪ ও ৬২৩৬ আয়াত যাচাই না হলে setup থেমে যাবে।
- Salah: AlAdhan Timing API-তে GPS coordinates, calculation method ও Asr school পাঠানো হয়। ইন্টারনেট এবং location permission লাগে; স্থানীয় মসজিদের timetable-এর সঙ্গে সময় মিলিয়ে নিতে হবে।
- Qibla: great-circle bearing ও DeviceOrientation ব্যবহার করে। Android WebView-তে runtime location permission flow যোগ করা হয়েছে। Compass sensor না থাকলে degree bearing-ই দেখাবে।
- Android: Gradle project আছে, কিন্তু Gradle Wrapper নেই। Setup BAT Gradle 8.9 নামিয়ে ব্যবহার করার চেষ্টা করবে। JDK 17–21, Android SDK API 35 এবং Build Tools 35 লাগবে।
- Android WebView PWA-কে deployed HTTPS URL থেকে লোড করে; তাই HTTPS URL না দিলে APK build ইচ্ছাকৃতভাবে skip হবে।
- Firebase Google Services plugin এখন `google-services.json` থাকলেই apply হবে। Firebase config না থাকলে shell build হতে পারে, কিন্তু Google Login/Cloud Sync চালু হবে না।
- Backend: `admin-content-backend-v0.4/backend`-এর package ও syntax checks setup script চালাবে।

## চালানোর নিয়ম

1. ZIP Extract করুন।
2. Windows 10/11-এ `SETUP-NOOR-E-MOTHER.bat`-এ Right-click → Run as administrator না করেও চালাতে পারেন; winget দিয়ে prerequisite install করতে হলে Windows-এর অনুমতি চাইতে পারে।
3. Quran ডেটা download শেষ হওয়া পর্যন্ত অপেক্ষা করুন। ১১৪ সূরা/৬২৩৬ আয়াত যাচাই না হলে script final complete ZIP বানাবে না।
4. Firebase Project না থাকলে Project ID, Admin UID, Gemini Key, service-account path, PWA URL ও API URL-এর prompt-এ এখন ফাঁকা রেখে Enter দিন।
5. PWA HTTPS URL না থাকলে `dist/Noor-e-Mother-PWA.zip` তৈরি হবে; APK build হবে না। PWA host-এ deploy করে URL পাওয়ার পর BAT আবার চালান।
6. Firebase চালু করার পর `google-services.json` path দিন; Web Config app-এর Cloud ও Admin screen-এ বসাতে হবে।

## Output

- `dist/Noor-e-Mother-PWA.zip` — Hosting-এ upload করার PWA package
- `dist/Noor-e-Mother-debug.apk` — শুধু প্রয়োজনীয় Android SDK/JDK/HTTPS URL থাকলে
- `dist/Noor-e-Mother-v0.8.5-COMPLETE-SOURCE.zip` — Quran data সহ source; secrets বাদ দেওয়া হবে
- `dist/SETUP-SUMMARY-BN.txt` — build summary ও বাকি external requirements

## যেগুলো BAT নিজে তৈরি করতে পারে না

- আপনার Google account-এ Firebase Project তৈরি/Google Sign-in provider enable/Firestore rules deploy করা।
- Hosting account-এ PWA/backend upload ও domain/SSL configure করা।
- Google থেকে service-account JSON বা Android OAuth client স্বয়ংক্রিয়ভাবে ইস্যু করা।
- বাস্তব ফোনের GPS, compass, notification, exact alarm, biometric এবং Google Login পরীক্ষা করা।

Gemini API Key local `backend/.env`-এ রাখা হবে; service-account JSON ও `google-services.json` final source ZIP-এ অন্তর্ভুক্ত করা হবে না। এগুলো কাউকে পাঠাবেন না।

## Known limitations

- QuranEnc Bengali Zakaria content হলো বাংলা annotated translation ও explanatory footnotes; এটিকে স্বতন্ত্র পূর্ণাঙ্গ Tafsir গ্রন্থ বলা যাবে না। QuranEnc attribution/version এবং republishing terms বজায় রাখতে হবে।
- Medical/local profile data বর্তমানে browser localStorage-এ থাকে; এটি নিজে থেকে at-rest encryption নয়। Cloud backup-এর encryption আলাদা।
- Native alarm notification-এর action Firestore-এ log করার অংশে source TODO রয়েছে; local cancel/repeat flow-ও বাস্তব ফোনে পরীক্ষা করতে হবে।
- APK debug build release signing নয়। Public release-এর আগে signing key, privacy/security review ও device testing প্রয়োজন।
