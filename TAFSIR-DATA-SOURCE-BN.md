# Quran ও বাংলা ব্যাখ্যামূলক নোট — উৎস ও পুনঃপ্রকাশের নিয়ম

- Arabic Quran: AlQuran Cloud API (`quran-uthmani`), build-time fetch only.
- Bengali Quran meaning translation + explanatory footnotes: QuranEnc official API, key `bengali_zakaria`, version `1.1.1`, credited to Dr. Abu Bakr Muhammad Zakaria.
- এই কনটেন্টকে পূর্ণাঙ্গ স্বতন্ত্র তাফসির গ্রন্থ বলা হচ্ছে না; এটি বাংলা অনুবাদের সঙ্গে প্রকাশিত আয়াতভিত্তিক ব্যাখ্যামূলক টীকা।
- QuranEnc-এর শর্ত: মূল অনুবাদ ও footnotes অপরিবর্তিত রাখতে হবে, QuranEnc.com ও সংস্করণ উল্লেখ করতে হবে, transcript/version information রাখতে হবে এবং নতুন সংস্করণ/সংশোধন প্রকাশ হলে আপডেট করতে হবে। Quran content-এর পাশে অনুপযুক্ত বিজ্ঞাপন দেখানো যাবে না।
- অ্যাপ ব্যবহারকারীর জন্য কোনো download action নেই। ডেভেলপার build করার সময় `node prepare-tafsir.mjs` চালালে ১১৪টি Quran JSON ও ১১৪টি Bengali annotated-note JSON স্থানীয় `app/data`-তে তৈরি হবে।
- `QURAN-TAFSIR-BUNDLE-REPORT.json`-এ 114/114 যাচাই না হওয়া পর্যন্ত production publish করবেন না।

Official edition: https://quranenc.com/en/browse/bengali_zakaria
API documentation: https://quranenc.com/en/home/api/
Quran data API: https://alquran.cloud/api
