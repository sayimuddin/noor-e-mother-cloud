# Noor-e-Mother Content + Admin Pack v0.4

This pack adds:
- HadeethEnc Bengali SQLite import/inspection pipeline (the publisher database is not redistributed here).
- Six-book Arabic hadith API adapter with collection/number/grade/source metadata.
- QuranEnc tafsir catalogue-driven 114-surah SQLite sync script.
- 25 expanded Bengali prophet learning biographies with Quran references and evidence-limit notes.
- Admin API for user search, disable/enable, role claims, soft-delete, content CRUD, audit logs and FCM topic notifications.

## External content and credentials
HadeethEnc Bengali SQLite must be downloaded by you from https://hadeethenc.com/bn/ after reviewing/accepting its current terms. Place it at content/hadith/hadeethenc_bn.sqlite and inspect it with the scripts. It is not included because the publisher dataset/version is a separately licensed source file.

Tafsir sync: `python scripts/sync_quranenc_tafsir.py --language bn --db content/tafsir/quranenc_bn.sqlite`. The script reads the live catalogue. If there is no Bengali tafsir edition, it says so; it will not silently replace Bengali with Arabic. To sync Arabic editions use `--language ar`.

Backend: `cd backend && npm install`, copy `.env.example` to `.env`, configure Firebase service-account path and admin UIDs, then `npm start`. Never expose service-account credentials in browser code.

## Verification boundary
Node/Python syntax, JSON and ZIP integrity checks are run on this pack. No live Firebase deployment, external content download, APK build, admin login or real-device test is claimed.

## HadeethEnc Bengali offline content (added in this package)
The supplied Bengali SQLite export is included at `content/hadith/hadeethenc_bn.sqlite`. It contains 1,924 hadith records, 414 categories and 2,626 category mappings. See `content/hadith/README.md` for schema, sample query, integration notes and attribution requirements. This is a content database added to the source pack; it is not yet wired into a Flutter app unless the app's database asset loader is connected to this path.
