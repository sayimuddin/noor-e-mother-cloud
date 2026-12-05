# Islamic content provenance and completion notes

## 25 Prophets
`prophets_bn.json` includes concise Bengali educational summaries of the 25 prophets named in Islamic teaching. These are not full biographies or a substitute for sourced seerah/tafsir. Details beyond the Qur'an and sound hadith are intentionally not invented.

## Tafsir
The API adapter requests QuranEnc Bengali Al-Mukhtasar content and preserves attribution to Tafsir Center for Quranic Studies. QuranEnc content has conditional republication terms; review current terms and preserve publisher attribution before caching or redistributing. Source: https://quranenc.com/en/browse/bengali_mokhtasar

## Hadith
The API adapter is a provider connector, not a bundled corpus. Configure `HADEETHENC_API_BASE` only after checking the current HadeethEnc API docs, language availability, pagination, and reuse terms. Do not scrape or relabel hadith. Preserve hadith grading, source book, narrator, translator and provider attribution.

## Audio
Quran recitation audio requires a separately licensed/attributed audio source. Bengali text-to-speech is not a replacement for Arabic recitation.
