# HadeethEnc Bengali offline database

The supplied official HadeethEnc Bengali SQLite export is included as `hadeethenc_bn.sqlite`.

## Verified structure
- `categories`: 414 rows
- `hadeeths`: 1,924 rows
- `category_hadeeth`: 2,626 category-to-hadith mappings
- Main Bengali content fields: `title`, `hadeeth`, `explanation`, `hints`
- Arabic source field: `hadeeth_ar`
- Grading/source fields: `grade`, `attribution`

## App integration
Use this database as a read-only bundled asset for offline browsing. Copy it to the app's writable database directory on first launch, then query it locally. Preserve the original Bengali and Arabic text and metadata. Do not silently rewrite, shorten, or merge hadith records. Use `category_hadeeth` to filter by category; join it to `categories` and `hadeeths`.

Suggested query:

```sql
SELECT h.id, h.title, h.hadeeth, h.explanation, h.hints,
       h.hadeeth_ar, h.grade, h.attribution
FROM hadeeths h
JOIN category_hadeeth ch ON ch.hadeeth_id = h.id
WHERE ch.category_id = ?
ORDER BY h.tarteeb, h.id;
```

## Attribution and licensing
This dataset was supplied by the user as an HadeethEnc Bengali SQLite download. Before publishing/distributing the app, follow the current HadeethEnc reuse terms: retain source attribution and version information, do not alter the source text, and check the publisher's latest conditions. Keep this source note visible in the app's Hadith Library / About section.

Official source: https://hadeethenc.com/bn/
