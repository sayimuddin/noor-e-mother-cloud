# Noor-e-Mother v0.8 — GitHub Bengali Tafsir Integration (PWA + Android Native Host)

এই প্যাকটি v0.6 PWA-র উপর ভিত্তি করে Firebase, cloud sync, family summary sharing, Noor AI, encrypted medical export, Quran/Tafsir offline caching এবং Android native bridge-এর source একত্র করেছে। এটি এখনো deployed production service বা signed APK নয়।

## 1) PWA চালানো

`admin-content-backend-v0.4/backend/src/server.js` একই origin-এ PWA-কে `/app/`, Admin-কে `/admin/` এবং API-কে `/api/`-এ serve করে। চাইলে `app/` আলাদা HTTPS hosting-এও deploy করতে পারেন; সে ক্ষেত্রে CORS ও Firebase Authorized Domains ঠিক করতে হবে। প্রথমবার Hadith/Prophet JSON cache এবং Quran/Tafsir download করতে ইন্টারনেট প্রয়োজন।

## 2) Firebase Login ও Google Login

1. Firebase Console-এ project তৈরি করুন এবং Web App যোগ করুন।
2. Authentication-এ Google provider এবং প্রয়োজন হলে Email/Password provider চালু করুন।
3. Authorized domains-এ PWA domain যোগ করুন।
4. Firestore Database তৈরি করুন এবং `admin-content-backend-v0.4/firebase/firestore.rules` এবং প্রয়োজন হলে `storage.rules` deploy করুন।
5. PWA → Cloud ও Admin → Backend API Base URL এবং Firebase Web Config JSON দিন → Config সংরক্ষণ → Google Login।
6. Cloud Sync-এ প্রতিবার আলাদা encryption passphrase দিতে হবে। Passphrase server-এ রাখা হয় না। Cloud-এ পুরো app-state AES-256-GCM ciphertext হিসেবে যায়। Passphrase হারালে cloud backup restore করা যাবে না।

## 3) Backend ও Noor AI

`admin-content-backend-v0.4/backend/`-কে মূল backend হিসেবে ব্যবহার করুন। `native-backend-addon-v0.3/backend/`-এ আগের reference backend আছে—দুটো একসঙ্গে চালাবেন না:

```bash
cd native-backend-addon-v0.3/backend
cp .env.example .env
npm install
npm run check
npm start
```

`.env`-এ `FIREBASE_PROJECT_ID`, `GOOGLE_APPLICATION_CREDENTIALS`, `ALLOWED_ORIGINS`, `GEMINI_API_KEY`, `GEMINI_MODEL`, Quran Foundation credentials প্রয়োজন নেই; বাংলা Tafsir GitHub static JSON dataset থেকে আসে। Service-account JSON ও AI key কখনো PWA/Android source-এ রাখবেন না। PWA-র Cloud ও Admin tab-এ backend base URL দিন। Backend `/api/ai/chat` route Firebase ID token যাচাই করে AI request করে।

## 4) Admin Dashboard

মূল backend `/admin/` path-এ Admin UI এবং `/app/` path-এ PWA serve করে—একই origin রাখলে Firebase session ও localStorage config share হবে। PWA-র Cloud ও Admin tab-এ `https://your-api-domain/admin/` দিন। Admin endpoint ব্যবহার করতে Firebase account-এ server-side `admin=true` custom claim থাকতে হবে। `scripts/set-admin.mjs` trusted UID-তে claim দেওয়ার জন্য আছে। Admin panel-এ user list/disable, content save এবং audit log route রয়েছে। API-র admin authorization server-side; শুধু UI লুকিয়ে রাখা নয়।

## 5) Family Sharing

Cloud tab-এ অন্য সদস্যের Firebase UID দিয়ে Read-only Share দিন। বর্তমানে share করা হয় শুধু সীমিত pregnancy summary: নাম, gestational week/day ও EDD। মেডিক্যাল রিপোর্ট, prescription, emergency record বা full app database share করা হয় না। Firestore rules family member-কে শুধু ওই shared summary পড়তে দেয়; owner-এর অন্য subcollection পড়তে দেয় না।

## 6) Medical Vault

Medical Vault tab-এ ১০+ অক্ষরের passphrase দিয়ে medical records, visits, appointments ও emergency card-এর encrypted JSON export/import করা যায়। Encryption: PBKDF2-SHA256 (250,000 iterations) + AES-256-GCM।

**গুরুত্বপূর্ণ:** এই Vault export encrypted; কিন্তু বর্তমান browser PWA-র live localStorage ডেটা নিজে থেকে at-rest encrypted নয়। Production-এ sensitive record রাখার আগে Android native secure storage/EncryptedFile বা equivalent local storage migration ও security review আবশ্যক।

## 7) Offline Quran ও Tafsir

- Quran tab-এ ১১৪ সূরা Arabic + Bengali translation cache করার বোতাম আছে। ডাউনলোড সম্পূর্ণ হলে IndexedDB থেকে offline পড়া যাবে। Browser storage quota/device space-এর সীমা প্রযোজ্য।
- বাংলা Tafsir হিসেবে spa5k/tafsir_api-এর Fathul Majid, Ahsanul Bayaan, Abu Bakr Zakaria, Ibn-e-Kaseer এবং Bengali Mokhtasar edition বেছে নেওয়া যায়। সূরা নির্বাচন করে “এই আয়াতের তাফসির দেখুন” চাপুন। “১১৪ সূরার তাফসির অফলাইনে সংরক্ষণ” চাপলে প্রতিটি সূরার JSON ফাইল IndexedDB-তে ক্যাশ হবে। প্রথমবার ডাউনলোডে ইন্টারনেট ও পর্যাপ্ত স্টোরেজ প্রয়োজন।
- এই সংস্করণে Quran Foundation API ব্যবহার করা হয় না। GitHub dataset-এর কোনো সূরা/আয়াতের Tafsir অনুপস্থিত থাকতে পারে; অ্যাপ অনুপস্থিত আয়াতের জন্য নিজে থেকে ব্যাখ্যা তৈরি করে না।
- কোনো Bengali Tafsir resource provider-এ না থাকলে অ্যাপ সেটি বানিয়ে দেখাবে না; উপলব্ধ resource-ই তালিকায় আসবে।

## 8) Android Native Alarm, Biometric ও Bengali Voice

Android project: `integration-source-v0.3/android/`। Native bridge ও alarm source: `app/src/main/java/com/nooremother/nativebridge/`।

1. PWA HTTPS-এ deploy করুন।
2. `app/src/main/res/values/noor_strings.xml`-এ `noor_pwa_url`-এর placeholder বদলে deployed PWA URL দিন।
3. Firebase project-এর `google-services.json` Android app module-এ যোগ করুন; Google Sign-in-এর Web Client ID resource-ও configure করুন।
4. Launcher screen থেকে “Open Noor-e-Mother App” চাপলে WebView PWA খোলে এবং `NoorNative` bridge expose করে।
5. ওষুধ যোগ করার সময় native exact alarm schedule হয়; notification-এ “খেয়েছি” বা “বাদ দিন” চাপা না পর্যন্ত ৫ মিনিট পরপর one-shot alarm পুনরায় schedule হয়। Boot receiver restart/package update-এর পর সক্রিয় alarm reschedule করে। Android Settings-এ Exact Alarm ও Notification permission দিতে হবে। Force-stop, battery restriction, permission revoke বা OEM policy delivery-তে প্রভাব ফেলতে পারে।
6. Unlock screen-এর biometric button Android BiometricPrompt ব্যবহার করে। Bengali voice button tap-to-talk SpeechRecognizer ব্যবহার করে; background/always-on microphone নেই। TTS installed Bengali voice ব্যবহার করে; নারী কণ্ঠ device TTS engine-এ থাকলে তবেই নির্বাচন/শোনা যাবে।
7. Gradle build ও real device test না হওয়া পর্যন্ত alarm, biometric, voice-কে production verified বলা যাবে না।

## 9) কী পরীক্ষা হয়েছে / কী বাকি

এই প্যাকে JavaScript syntax, JSON parsing, SQLite integrity, ZIP integrity, static asset references এবং API route wiring static-check করা হবে। এই পরিবেশে Firebase project credentials, QF credentials, AI provider key, deployed HTTPS domain, Android SDK/Gradle device environment নেই। তাই live Google login, cloud write/read, admin claim, live AI, Quran/Tafsir API download, Kotlin compile, signed APK, biometric prompt, notification permission, reboot alarm ও OEM-specific delivery বাস্তবে পরীক্ষা করা হয়নি। এগুলো সেটআপের পর পরীক্ষা আবশ্যক।
