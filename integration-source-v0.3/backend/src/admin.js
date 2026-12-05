import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";

const adminUids = new Set((process.env.ADMIN_UIDS || "").split(",").map(x => x.trim()).filter(Boolean));

export async function requireUser(req, res, next) {
  try {
    const token = (req.headers.authorization || "").replace(/^Bearer\s+/i, "");
    if (!token) return res.status(401).json({ error: "Missing Firebase ID token" });
    req.user = await getAuth().verifyIdToken(token);
    next();
  } catch { res.status(401).json({ error: "Invalid authentication token" }); }
}

export async function requireAdmin(req, res, next) {
  if (!req.user || !adminUids.has(req.user.uid)) return res.status(403).json({ error: "Admin only" });
  next();
}

export async function adminSummary() {
  const db = getFirestore();
  const users = await db.collection("users").count().get();
  const content = await db.collection("content").count().get();
  return { userDocuments: users.data().count, contentDocuments: content.data().count, generatedAt: new Date().toISOString() };
}
