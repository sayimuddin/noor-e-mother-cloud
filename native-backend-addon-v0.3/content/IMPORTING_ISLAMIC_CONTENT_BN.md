# Islamic content import — Bengali

## Quran and Tafsir
Use Quran Foundation Content APIs from the backend only. Create a Backend app in Quran Foundation Developer Console and grant the required read scopes (Quran, translations, tafsir, audio, and hadith as needed). The API secret must never be embedded in Android/PWA. This add-on has a server proxy, but credentials are not included. Production data must be rendered without altering the Quran text and with source/translation attribution.

## Hadith
HadeethEnc publishes downloadable Bengali content in CSV, SQLite and Excel. Download the current Bengali version from the official site, accept the site's terms, keep the publisher/source/version in each record, do not modify/add/delete translated text, and periodically update to the latest version. Import the dataset into Firestore `publicContent/hadith/items` or a dedicated read-only database after validating its schema and licence notice. Do not scrape or bundle third-party copyrighted collections without permission.

## 25 Prophets
`prophets_catalog_bn.json` contains only names. A genuinely complete biography library requires a curated editorial process and references per entry. Qur'an does not name all 25 in one ordered biography; some details are from tafsir/hadith and require source grading. Do not invent dates, family trees, locations, or narratives. Store per paragraph: Arabic source reference, Bengali rendering, source title, hadith grade (where applicable), reviewer, review date.
