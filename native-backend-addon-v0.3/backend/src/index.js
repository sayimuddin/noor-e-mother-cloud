import 'dotenv/config';
import express from 'express';
import cors from 'cors';
import helmet from 'helmet';
import rateLimit from 'express-rate-limit';
import { initializeApp, applicationDefault, getApps } from 'firebase-admin/app';
import { getAuth } from 'firebase-admin/auth';
import { getFirestore, FieldValue } from 'firebase-admin/firestore';

if (!getApps().length) initializeApp({ credential: applicationDefault() });
const db = getFirestore();
const app = express();
app.disable('x-powered-by');
app.use(helmet({contentSecurityPolicy:{directives:{defaultSrc:["'self'"],scriptSrc:["'self'",'https://www.gstatic.com'],styleSrc:["'self'","'unsafe-inline'"],connectSrc:["'self'",'https://identitytoolkit.googleapis.com','https://securetoken.googleapis.com','https://www.googleapis.com','https://*.googleapis.com','wss://*.googleapis.com','https://api.alquran.cloud'],frameSrc:['https://accounts.google.com','https://*.firebaseapp.com'],imgSrc:["'self'",'data:']}}}));
const origins = (process.env.CORS_ORIGINS || '').split(',').map(s=>s.trim()).filter(Boolean);
app.use(cors({ origin(origin, cb) { if (!origin || origins.includes(origin)) return cb(null, true); cb(new Error('Origin not allowed')); }, credentials: false }));
app.use(express.json({ limit: '256kb' }));
app.use('/api/', rateLimit({ windowMs: 60_000, limit: 90, standardHeaders: 'draft-7', legacyHeaders: false }));

const allowedCollections = new Set(['profiles','pregnancy','visits','medicines','medicineEvents','appointments','medicalRecords','memories','family','deliveryPlans','postpartum','newborn','vaccinations','bookmarks','tasbih']);
async function requireUser(req,res,next) {
  try {
    const h=req.headers.authorization||'';
    if (!h.startsWith('Bearer ')) return res.status(401).json({error:'Missing Firebase ID token'});
    req.user=await getAuth().verifyIdToken(h.slice(7), true);
    next();
  } catch { return res.status(401).json({error:'Invalid or revoked Firebase ID token'}); }
}
function requireAdmin(req,res,next) { if (req.user?.admin === true) return next(); return res.status(403).json({error:'Admin role required'}); }
app.get('/health',(_req,res)=>res.json({ok:true,service:'noor-e-mother-api',version:'0.3.0'}));
app.use('/admin', express.static(new URL('../public', import.meta.url).pathname));
app.use('/app', express.static(new URL('../../../app', import.meta.url).pathname));
app.get('/', (_req,res)=>res.redirect('/app/'));
app.get('/api/me/:collection',requireUser,async(req,res)=>{
  const c=req.params.collection; if(!allowedCollections.has(c)) return res.status(400).json({error:'Collection not allowed'});
  const snap=await db.collection('users').doc(req.user.uid).collection(c).orderBy('updatedAt','desc').limit(100).get().catch(async()=>db.collection('users').doc(req.user.uid).collection(c).limit(100).get());
  res.json({items:snap.docs.map(d=>({id:d.id,...d.data()}))});
});
app.put('/api/me/:collection/:id',requireUser,async(req,res)=>{
  const {collection,id}=req.params; if(!allowedCollections.has(collection)||!/^[A-Za-z0-9_-]{1,100}$/.test(id)) return res.status(400).json({error:'Invalid resource'});
  const data=req.body; if(!data||typeof data!=='object'||Array.isArray(data)||JSON.stringify(data).length>40_000) return res.status(400).json({error:'Invalid payload'});
  delete data.uid; delete data.role; delete data.admin;
  await db.collection('users').doc(req.user.uid).collection(collection).doc(id).set({...data,updatedAt:FieldValue.serverTimestamp()}, {merge:true});
  res.json({ok:true,id});
});
app.delete('/api/me/:collection/:id',requireUser,async(req,res)=>{
  const {collection,id}=req.params; if(!allowedCollections.has(collection)) return res.status(400).json({error:'Invalid collection'});
  await db.collection('users').doc(req.user.uid).collection(collection).doc(id).delete(); res.json({ok:true});
});
app.get('/api/admin/overview',requireUser,requireAdmin,async(_req,res)=>{
  const users=await db.collection('users').count().get();
  const reports=await db.collectionGroup('medicalRecords').count().get();
  res.json({users:users.data().count,medicalRecords:reports.data().count,generatedAt:new Date().toISOString()});
});
app.get('/api/admin/users',requireUser,requireAdmin,async(req,res)=>{
  const pageSize=Math.min(Math.max(Number(req.query.limit)||25,1),100);
  const result=await getAuth().listUsers(pageSize, typeof req.query.pageToken==='string'?req.query.pageToken:undefined);
  res.json({users:result.users.map(u=>({uid:u.uid,email:u.email||null,displayName:u.displayName||null,disabled:u.disabled,admin:u.customClaims?.admin===true})),nextPageToken:result.pageToken||null});
});

const aiLimiter=rateLimit({windowMs:60_000,limit:12,standardHeaders:'draft-7',legacyHeaders:false});
app.post('/api/ai/chat',requireUser,aiLimiter,async(req,res)=>{
  const message=String(req.body?.message||'').trim();
  if(!message||message.length>4000) return res.status(400).json({error:'Message must be 1–4000 characters'});
  if(!process.env.AI_API_KEY) return res.status(503).json({error:'AI provider is not configured'});
  const system=`You are Noor AI, a Bengali-first pregnancy and Islamic companion. Give general educational information only. Never diagnose, prescribe, recommend starting/stopping/changing medication or dosage, or claim certainty from incomplete reports. For pregnancy emergency symptoms (heavy bleeding, severe abdominal pain, fainting, seizures, severe headache/vision changes, chest pain, breathing difficulty, fever, or reduced fetal movement later in pregnancy), advise immediate contact with their obstetric clinician/emergency services. Do not fabricate Quran verses, hadith, citations, tafsir, or religious rulings; distinguish verified source material from general explanation and refer complex rulings to qualified scholars. Be concise, compassionate, and ask the user to remove personal identifiers from uploaded reports.`;
  try {
    const r=await fetch(`${(process.env.AI_BASE_URL||'https://api.openai.com/v1').replace(/\/$/,'')}/chat/completions`,{method:'POST',headers:{Authorization:`Bearer ${process.env.AI_API_KEY}`,'Content-Type':'application/json'},body:JSON.stringify({model:process.env.AI_MODEL||'gpt-4.1-mini',messages:[{role:'system',content:system},{role:'user',content:message}],temperature:0.3})});
    const payload=await r.json(); if(!r.ok) return res.status(502).json({error:'AI provider request failed',providerStatus:r.status});
    res.json({answer:payload.choices?.[0]?.message?.content||'দুঃখিত, উত্তর পাওয়া যায়নি।'});
  } catch { res.status(502).json({error:'AI provider unavailable'}); }
});

let qfToken=null, qfTokenExpiry=0;
async function getQfToken(){
  const env=process.env.QF_ENV==='production'?'production':'prelive';
  const authBase=env==='production'?'https://oauth2.quran.foundation':'https://prelive-oauth2.quran.foundation';
  if(qfToken && Date.now()<qfTokenExpiry-60_000) return qfToken;
  const id=process.env.QF_CLIENT_ID, secret=process.env.QF_CLIENT_SECRET;
  if(!id||!secret) throw new Error('Quran Foundation credentials are not configured');
  const form=new URLSearchParams({grant_type:'client_credentials',scope:process.env.QF_SCOPES||'content.quran.read'});
  const r=await fetch(`${authBase}/oauth2/token`,{method:'POST',headers:{Authorization:'Basic '+Buffer.from(`${id}:${secret}`).toString('base64'),'Content-Type':'application/x-www-form-urlencoded'},body:form});
  const data=await r.json(); if(!r.ok) throw new Error('Quran Foundation OAuth failed');
  qfToken=data.access_token; qfTokenExpiry=Date.now()+(Number(data.expires_in)||3600)*1000; return qfToken;
}
app.get('/api/content/quran/*',requireUser,async(req,res)=>qfProxy(req,res,'quran'));
app.get('/api/content/tafsirs/*',requireUser,async(req,res)=>qfProxy(req,res,'tafsirs'));
async function qfProxy(req,res,kind){
  try {
    const env=process.env.QF_ENV==='production'?'production':'prelive';
    const base=env==='production'?'https://apis.quran.foundation/content/api/v4':'https://apis-prelive.quran.foundation/content/api/v4';
    const path=req.params[0].split('/').filter(Boolean).map(encodeURIComponent).join('/');
    const endpoint = kind === 'quran' ? path : `tafsirs/${path}`;
    const url=new URL(`${base}/${endpoint}`);
    for(const [k,v] of Object.entries(req.query)) if(typeof v==='string') url.searchParams.set(k,v);
    const token=await getQfToken();
    const r=await fetch(url,{headers:{'x-auth-token':token,'x-client-id':process.env.QF_CLIENT_ID}});
    const body=await r.text(); res.status(r.status).type(r.headers.get('content-type')||'application/json').send(body);
  } catch(e){res.status(503).json({error:e.message||'Content service unavailable'});}
}
app.use((err,_req,res,_next)=>{console.error(err);res.status(500).json({error:'Internal server error'});});
const port=Number(process.env.PORT)||8787;
app.listen(port,()=>console.log(`Noor API listening on ${port}`));
