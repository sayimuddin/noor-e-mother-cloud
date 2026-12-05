# Noor-e-Mother v0.8.3 — QuranEnc Bengali edition integration

এই প্যাকেজটি v0.8.1 source-এর উপর তৈরি। এতে Faith Library, Digital Tasbih, selected Family Sharing, PDF report export এবং browser Bengali voice input fallback-এর কোড যুক্ত/উন্নত করা হয়েছে। এটি source package; live Firebase/AI configuration বা signed APK নয়।

## নতুন/উন্নত ফিচার
- **Dua & Azkar:** `app/data/dua_azkar_bn.json`-এ কুরআনের নির্বাচিত দোয়া ও পরিচিত যিকির, আরবি, বাংলা অর্থ, উচ্চারণ, সূত্র এবং দৈনিক পাঠ-গণনা। প্রতিটি হাদিস সূত্র public release-এর আগে নির্ভরযোগ্য হাদিস সংস্করণের সঙ্গে পুনরায় মিলিয়ে নেবেন।
- **Digital Tasbih:** নির্বাচিত যিকির, ৩৩/৯৯/১০০/নিজস্ব লক্ষ্য, local counter, vibration feedback এবং সেশন হিস্ট্রি।
- **Family Sharing:** Firebase UID-তে explicit consent-সহ pregnancy summary, appointments, baby notes, memories আলাদাভাবে share; active shares তালিকা এবং revoke। মেডিক্যাল রিপোর্ট, প্রেসক্রিপশন বা জরুরি কার্ড default-এ share হয় না।
- **Noor AI:** Firebase authenticated backend route আগের মতো; Bengali browser SpeechRecognition fallback যুক্ত। Android Native bridge থাকলে native voice path ব্যবহৃত হবে। AI key server-এর `.env`-এ না দিলে AI response চালু হবে না।
- **Bengali Voice Assistant:** browser SpeechRecognition/TTS fallback + Android native SpeechRecognizer/TTS bridge. বাংলা female voice device-এ উপলব্ধ থাকলে best-effort selection; সব ডিভাইসে female voice নিশ্চয়তা নেই।
- **Google Login & Cloud Sync:** Firebase Web SDK login ও PBKDF2-SHA256 + AES-256-GCM encrypted cloud backup source আছে। বাস্তব Firebase project, Google provider, authorized domain, Firestore rules deploy করা আবশ্যক।
- **Admin Dashboard:** backend admin UI/API source আছে। Service account, Firebase project, admin custom claim এবং deployment ছাড়া live admin operation হবে না।
- **PDF Export:** Settings থেকে browser print dialog খুলে Pregnancy & Health Report-কে Save as PDF করা যায়।
- **Tafsir:** app local bundled JSON পড়বে, কোনো in-app download নেই। কিন্তু এই archive-এ এখনো ১১৪টি আসল Tafsir JSON payload নেই; `node prepare-tafsir.mjs` build-time preparation করতে হবে এবং output report-এ 114/114 যাচাই করতে হবে। Quran JSON payload-ও একইভাবে প্রস্তুত না থাকলে Quran content load হবে না।

## প্রয়োজনীয় External Configuration
1. Firebase project + Google/Email Auth provider + Firestore database + authorized domains.
2. Backend `.env`: `FIREBASE_PROJECT_ID`, `GOOGLE_APPLICATION_CREDENTIALS`, `ALLOWED_ORIGINS`, `ADMIN_UIDS` (optional), `GEMINI_API_KEY`, `GEMINI_MODEL`.
3. `firebase/firestore.rules` deploy করুন। Firebase service account JSON এবং Gemini API key chat বা frontend-এ দেবেন না।
4. Android build-এর জন্য `google-services.json`, Web Client ID, deployed HTTPS PWA URL, Android SDK/Gradle build এবং real device test লাগবে।

## Verification boundary
এই source patch-এর পরে JS syntax checks, JSON parse, service worker asset list, share payload shape এবং zip integrity পরীক্ষা করা হবে। Firebase live auth/cloud, Gemini live response, Admin API, SpeechRecognition/TTS device output, PDF print rendering, Android Gradle build, native biometric/alarm এবং full 114-surah/tafsir data coverage এই environment-এ যাচাই করা সম্ভব নয়। এগুলো configure করে বাস্তব ডিভাইসে পরীক্ষা না করা পর্যন্ত production-ready বলা যাবে না।

## Backend চালু করার কমান্ড

```bash
cd admin-content-backend-v0.4/backend
cp .env.example .env
npm install
npm run check
npm start
```

`.env`-এ নিজের Firebase Project ID, Firebase Admin service-account path, allowed origin এবং Gemini API key/model বসাতে হবে। `GEMINI_MODEL`-এর default `gemini-3.8-flash`; Google model availability পরিবর্তন করতে পারে, তাই deployment-এর আগে বর্তমান model catalogue মিলিয়ে নেবেন।
