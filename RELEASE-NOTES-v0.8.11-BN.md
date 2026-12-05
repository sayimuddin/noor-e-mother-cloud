# Noor-e-Mother v0.8.11 — Google Cloud & JARVIS update

## এই সংস্করণে যুক্ত
- Welcome screen-এ Firebase Web Config সংরক্ষণ এবং Google Sign Up / Login control।
- Firebase Authentication UID অনুযায়ী `users/{uid}/privateState/main`-এ ব্যক্তিগত app state সংরক্ষণ।
- Login হলে Cloud state restore; নতুন account-এ backup না থাকলে বর্তমান local profile প্রথম backup হিসেবে upload।
- অ্যাপের `save()`-এর পর debounce করে স্বয়ংক্রিয় Cloud Sync (ইন্টারনেট না থাকলে local state রাখা হয়; পরবর্তী save-এ sync চেষ্টা হয়)।
- Logout-এ স্থানীয় app profile মুছে UI reload, যাতে পরের ব্যবহারকারী আগের profile দেখতে না পান।
- JARVIS: প্রতিদিন প্রথম app open-এ নির্দিষ্ট সালাম/Welcome line; একই দিনে পরবর্তী app open-এ ভিন্ন greeting। বাংলা TTS native bridge থাকলে সেটি ব্যবহার করে, অন্যথায় browser speech synthesis fallback।
- Service Worker cache version bump এবং footer version bump।

## Firebase setup বাধ্যতামূলক
1. Firebase project `noor-e-mother-2026`-এ Web App তৈরি/নির্বাচন করুন।
2. Authentication → Sign-in method → Google Enable করুন এবং support email নির্বাচন করুন।
3. Authentication → Settings → Authorized domains-এ `noor-e-mother.gt.tc` যোগ করুন (নিজস্ব APK/WebView domain প্রয়োজন হলে সেটিও যাচাই করুন)।
4. Firestore Database তৈরি করুন এবং `integration-source-v0.3/firebase/firestore.rules` deploy করুন। Rules-এ প্রত্যেক user শুধু নিজের `/users/{uid}/...` ডেটা পড়তে/লিখতে পারে।
5. Web App config-এর JSON প্রথমবার welcome screen-এ paste করে **Firebase Config সংরক্ষণ** চাপুন; এরপর **Google দিয়ে Sign Up / Login** চাপুন। Config browser localStorage-এ থাকে।

## গুরুত্বপূর্ণ নিরাপত্তা/সীমাবদ্ধতা
- এই সংস্করণে Cloud payload Firestore-এ UID-scoped security rules দিয়ে রাখা হয়; application-layer end-to-end encryption চালু নেই। Firebase transport/storage protection থাকলেও একে E2E encrypted বলা যাবে না। সংবেদনশীল রিপোর্টের production rollout-এর আগে আলাদা client-side key-management ও encrypted file storage বাস্তবায়ন/নিরীক্ষা প্রয়োজন।
- Offline অবস্থায় local changes থাকবে; sync পুনরায় চেষ্টা হয় পরবর্তী data save-এ। এই সংস্করণে সম্পূর্ণ background retry queue/merge-conflict resolution নেই। একাধিক ডিভাইসে একই সময়ে edit করলে শেষ successful save জিততে পারে।
- Browser/PWA-তে autoplay audio policy-র কারণে প্রথম voice greeting নাও বাজতে পারে; Android WebView native TTS bridge-এ এটি বেশি নির্ভরযোগ্য, তবে বাস্তব APK/ডিভাইসে পরীক্ষা আবশ্যক।
- Native Android project-এর `JarvisVoice.kt` tap-to-talk recognizer দেয়; always-on microphone নয়। এই build-এর JARVIS startup greeting TTS only, সবসময় শোনা নয়।
- Google OAuth popup/redirect এবং APK signing/build এই ZIP-এ সম্পন্ন নয়। Firebase config, authorized domains, Android SHA fingerprints / Google services config এবং Android build environment দিয়ে বাস্তব ডিভাইসে পরীক্ষা করতে হবে।

## Quick checks performed
- `node --check app.js` — pass
- `node --check integrations.js` — pass
- ZIP integrity — verify with `unzip -t` after packaging
