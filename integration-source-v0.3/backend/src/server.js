import "dotenv/config";
import express from "express";
import cors from "cors";
import { initializeApp, applicationDefault } from "firebase-admin/app";
import { requireUser, requireAdmin, adminSummary } from "./admin.js";
import contentRouter from "./content.js";

initializeApp({ credential: applicationDefault(), projectId: process.env.FIREBASE_PROJECT_ID });
const app = express();
app.use(cors({ origin: process.env.ALLOWED_ORIGINS?.split(",") || false }));
app.use(express.json({ limit: "1mb" }));
app.get("/health", (_req, res) => res.json({ ok: true, service: "noor-e-mother-api" }));
app.use("/api/content", contentRouter);

app.post("/api/ai/chat", requireUser, async (req, res) => {
  const key = process.env.GEMINI_API_KEY;
  if (!key) return res.status(503).json({ error: "AI backend key is not configured" });
  const message = String(req.body?.message || "").slice(0, 4000);
  if (!message.trim()) return res.status(400).json({ error: "message required" });
  const prompt = `You are Noor AI, a Bengali-first pregnancy and Islamic information assistant. Reply in the user's language. Do not diagnose, prescribe, change medication, or claim certainty. For urgent pregnancy warning signs (bleeding, severe pain, fainting, severe headache/vision change, breathing difficulty, reduced fetal movement later in pregnancy), advise immediate clinician/emergency care. For religious rulings, distinguish sourced text from general explanation and recommend a qualified scholar. User: ${message}`;
  try {
    const model = process.env.GEMINI_MODEL || "gemini-2.0-flash";
    const response = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent?key=${key}`, {
      method: "POST", headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ contents: [{ parts: [{ text: prompt }] }] })
    });
    const data = await response.json();
    if (!response.ok) return res.status(502).json({ error: "AI provider error", detail: data.error?.message || "unknown" });
    res.json({ reply: data.candidates?.[0]?.content?.parts?.map(p => p.text || "").join("\n") || "উত্তর পাওয়া যায়নি।", safety: "Information only; not a substitute for medical care." });
  } catch { res.status(502).json({ error: "AI provider request failed" }); }
});

app.get("/api/admin/summary", requireUser, requireAdmin, async (_req, res) => {
  try { res.json(await adminSummary()); } catch { res.status(500).json({ error: "Could not load admin summary" }); }
});

const port = Number(process.env.PORT || 8080);
app.listen(port, () => console.log(`Noor-e-Mother API listening on ${port}`));
