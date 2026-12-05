import { Router } from "express";
import { requireUser, requireAdmin } from "./admin.js";

const router = Router();

/**
 * QuranEnc content is conditional-republication material. Preserve publisher attribution,
 * version and source URL. Do not scrape or redistribute a complete dump without checking terms.
 */
router.get("/quranenc/tafsir/:surah/:ayah", requireUser, async (req, res) => {
  const { surah, ayah } = req.params;
  const url = `https://quranenc.com/api/v1/translation/aya/bn.bengali_mokhtasar/${surah}/${ayah}`;
  try {
    const r = await fetch(url);
    if (!r.ok) return res.status(502).json({ error: "QuranEnc unavailable", status: r.status });
    const data = await r.json();
    res.json({ ...data, provider: "QuranEnc", attribution: "Tafsir Center for Quranic Studies — Al-Mukhtasar (Bengali)", source: "https://quranenc.com/en/browse/bengali_mokhtasar" });
  } catch { res.status(502).json({ error: "Content provider request failed" }); }
});

/**
 * HadeethEnc API endpoint/keys should be configured from the provider's current API docs.
 * The adapter intentionally requires an explicit configured base URL to avoid inventing
 * an endpoint or serving a fake "complete" hadith corpus.
 */
router.get("/hadith", requireUser, async (req, res) => {
  const base = process.env.HADEETHENC_API_BASE;
  if (!base) return res.status(503).json({ error: "Set HADEETHENC_API_BASE after verifying the provider API terms and endpoint." });
  try {
    const url = new URL(base);
    url.searchParams.set("language", req.query.language || "bn");
    url.searchParams.set("page", req.query.page || "1");
    const r = await fetch(url);
    if (!r.ok) return res.status(502).json({ error: "HadeethEnc provider unavailable" });
    const data = await r.json();
    res.json({ data, provider: "HadeethEnc", attribution: "HadeethEnc.com — preserve original text and attribution" });
  } catch { res.status(502).json({ error: "Hadith provider request failed" }); }
});

router.post("/admin/content", requireUser, requireAdmin, async (req, res) => {
  const { getFirestore } = await import("firebase-admin/firestore");
  const { type, id, payload } = req.body || {};
  if (!type || !id || !payload || typeof payload !== "object") return res.status(400).json({ error: "type, id, payload required" });
  await getFirestore().collection("content").doc(`${type}_${id}`).set({ type, ...payload, updatedAt: new Date().toISOString(), updatedBy: req.user.uid }, { merge: true });
  res.json({ ok: true });
});

export default router;
