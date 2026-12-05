# Noor-e-Mother v0.8.4 — Quran, Salah Time & Qibla update

এই আপডেটে নামাজের সময়, কিবলা কম্পাস এবং ১১৪ সূরার অফলাইন কুরআন ডেটা তৈরির ব্যবস্থা উন্নত করা হয়েছে।

## ১) Salah Time
- GPS লোকেশন দিয়ে AlAdhan Timings API থেকে Fajr, Sunrise, Dhuhr, Asr, Maghrib ও Isha দেখায়।
- Karachi, Muslim World League, ISNA, Umm Al-Qura এবং Egyptian হিসাব পদ্ধতি নির্বাচন করা যায়।
- হানাফি/শাফেয়ি Asr school নির্বাচন করা যায়।
- API-র সময় স্থানীয় মসজিদের সময়সূচির সঙ্গে মিলিয়ে নেবেন।

## ২) Qibla Compass
- GPS coordinates থেকে কাবার দিকে great-circle initial bearing গণনা করে।
- ডিগ্রি (উত্তর থেকে clockwise) সবসময় দেখায়।
- সমর্থিত ডিভাইসে DeviceOrientation/compass sensor দিয়ে লাইভ সূচক ঘোরে।
- HTTPS secure origin, Location permission এবং Compass permission প্রয়োজন হতে পারে। সেন্সর না থাকলে ডিগ্রি দেখানো থাকবে।

## ৩) Quran + Bengali translation + explanatory notes
এই প্যাকেজে `prepare-tafsir.mjs` build-time downloader আছে। ইন্টারনেট-সক্ষম Node.js 20+ মেশিনে project root থেকে চালান:

```bash
node prepare-tafsir.mjs
```

এটি QuranEnc.com API-র `bengali_zakaria` সংস্করণ থেকে আরবি আয়াত, বাংলা অনুবাদ এবং মূল ব্যাখ্যামূলক footnotes সংগ্রহ করে `app/data/quran/1..114.json` ও `app/data/tafsir/bengali_zakaria/1..114.json` তৈরি করবে। ১১৪ সূরার প্রত্যাশিত আয়াত সংখ্যা (মোট ৬২৩৬) মিলিয়ে যাচাই করে `QURAN-TAFSIR-BUNDLE-REPORT.json` তৈরি করে। কোনো সূরা ব্যর্থ হলে exit code 1 দেবে; অসম্পূর্ণ ডেটাকে complete বলবে না।

**গুরুত্বপূর্ণ:** এই ZIP-এ ১১৪ সূরার ডাউনলোড করা payload এখনো অন্তর্ভুক্ত নয়, কারণ এই execution environment থেকে QuranEnc DNS resolve হচ্ছে না। Build করার আগে আপনার ইন্টারনেট-সক্ষম Windows PC-তে উপরের command চালাতে হবে। সফল রিপোর্টে `complete: true`, `surahsPrepared: 114`, `verses: 6236` না দেখা পর্যন্ত প্রকাশ করবেন না।

QuranEnc পুনঃপ্রকাশের শর্ত: অনুবাদ/টীকার মূল কনটেন্ট পরিবর্তন, সংযোজন বা বিয়োজন করবেন না; QuranEnc.com-কে স্পষ্ট attribution দিন; version ও transcript information বজায় রাখুন; উৎসের নতুন সংস্করণ এলে আপডেট করুন। QuranEnc-এর এই কনটেন্ট Abu Bakr Muhammad Zakaria-এর বাংলা annotated translation এবং explanatory notes; এটিকে আলাদা পূর্ণাঙ্গ তাফসির গ্রন্থ হিসেবে বর্ণনা করা যাবে না।

## Verification boundary
- JavaScript syntax check: pass
- Build script syntax check: pass
- ১১৪ সূরার expected ayah-count table: 114 entries / 6236 total
- Live QuranEnc download: এই পরিবেশে DNS resolution failure-এর কারণে সম্পন্ন হয়নি
- Real GPS, compass sensor, prayer-time local verification: বাস্তব HTTPS deployment ও ফোনে পরীক্ষা প্রয়োজন
- Android APK build / Firebase live auth / Gemini live call: এই ZIP-এ সম্পন্ন বা যাচাইকৃত নয়


## Automatic Windows Setup (v0.8.5)

সম্পূর্ণ Windows setup, Quran data download, validation, PWA ZIP, backend checks এবং Android APK build-এর চেষ্টা করতে `SETUP-NOOR-E-MOTHER.bat` চালান। বিস্তারিত: `SETUP-AUDIT-BN-v0.8.5.md`।
