import "dotenv/config";
import express from "express";import cors from "cors";import helmet from "helmet";import rateLimit from "express-rate-limit";
import {initializeApp,applicationDefault} from "firebase-admin/app";
import {getAuth} from "firebase-admin/auth";import {getFirestore,FieldValue} from "firebase-admin/firestore";import {getMessaging} from "firebase-admin/messaging";
import {requireUser,requireAdmin,audit,safeUser} from "./admin.js";import content from "./content.js";
initializeApp({credential:applicationDefault(),projectId:process.env.FIREBASE_PROJECT_ID});
const app=express(),origins=(process.env.ALLOWED_ORIGINS||"").split(",").map(x=>x.trim()).filter(Boolean);
app.use(helmet({contentSecurityPolicy:{directives:{defaultSrc:["'self'"],scriptSrc:["'self'",'https://www.gstatic.com'],styleSrc:["'self'","'unsafe-inline'"],connectSrc:["'self'",'https://identitytoolkit.googleapis.com','https://securetoken.googleapis.com','https://www.googleapis.com','https://*.googleapis.com','wss://*.googleapis.com','https://api.alquran.cloud'],frameSrc:['https://accounts.google.com','https://*.firebaseapp.com'],imgSrc:["'self'",'data:']}}}));app.use(cors({origin:origins.length?origins:false}));app.use(express.json({limit:"1mb"}));app.use(rateLimit({windowMs:60000,limit:120,standardHeaders:"draft-7",legacyHeaders:false}));
app.get("/health",(_,res)=>res.json({ok:true,service:"Noor-e-Mother API",version:"0.8.2",aiConfigured:!!process.env.GEMINI_API_KEY,firebaseProjectConfigured:!!process.env.FIREBASE_PROJECT_ID}));
app.use("/admin",express.static(new URL("../public",import.meta.url).pathname));
app.use("/app",express.static(new URL("../../../app",import.meta.url).pathname));
app.get("/",(_req,res)=>res.redirect("/app/"));
let qfToken=null,qfTokenExpiry=0;
async function getQfToken(){
 const env=process.env.QF_ENV==="production"?"production":"prelive";
 const authBase=env==="production"?"https://oauth2.quran.foundation":"https://prelive-oauth2.quran.foundation";
 if(qfToken&&Date.now()<qfTokenExpiry-60000)return qfToken;
 const id=process.env.QF_CLIENT_ID,secret=process.env.QF_CLIENT_SECRET;
 if(!id||!secret)throw new Error("Quran Foundation credentials are not configured");
 const form=new URLSearchParams({grant_type:"client_credentials",scope:process.env.QF_SCOPES||"content.quran.read"});
 const r=await fetch(`${authBase}/oauth2/token`,{method:"POST",headers:{Authorization:"Basic "+Buffer.from(`${id}:${secret}`).toString("base64"),"Content-Type":"application/x-www-form-urlencoded"},body:form});
 const data=await r.json();if(!r.ok)throw new Error("Quran Foundation OAuth failed");qfToken=data.access_token;qfTokenExpiry=Date.now()+(Number(data.expires_in)||3600)*1000;return qfToken;
}
app.get("/api/content/quran/*",requireUser,async(req,res)=>qfProxy(req,res,"quran"));
app.get("/api/content/tafsirs/*",requireUser,async(req,res)=>qfProxy(req,res,"tafsirs"));
async function qfProxy(req,res,kind){try{const env=process.env.QF_ENV==="production"?"production":"prelive",apiBase=env==="production"?"https://apis.quran.foundation/content/api/v4":"https://apis-prelive.quran.foundation/content/api/v4",path=req.params[0].split("/").filter(Boolean).map(encodeURIComponent).join("/"),endpoint=kind==="quran"?path:`tafsirs/${path}`,url=new URL(`${apiBase}/${endpoint}`);for(const [k,v] of Object.entries(req.query))if(typeof v==="string")url.searchParams.set(k,v);const token=await getQfToken(),r=await fetch(url,{headers:{"x-auth-token":token,"x-client-id":process.env.QF_CLIENT_ID}}),body=await r.text();res.status(r.status).type(r.headers.get("content-type")||"application/json").send(body)}catch(e){res.status(503).json({error:e.message||"Quran content service unavailable"})}}
app.use("/api/content",content);
app.get("/api/admin/overview",requireUser,requireAdmin,async(_req,res)=>{
 const firestore=getFirestore();
 const [users,contentCount,requests]=await Promise.all([firestore.collection("users").count().get(),firestore.collection("content").count().get(),firestore.collection("userDeletionRequests").count().get()]);
 res.json({users:users.data().count,content:contentCount.data().count,deletionRequests:requests.data().count,generatedAt:new Date().toISOString()});
});
app.get("/api/admin/users",requireUser,requireAdmin,async(req,res)=>{
 const n=Math.min(Math.max(+req.query.limit||30,1),100),page=String(req.query.pageToken||"");
 const result=await getAuth().listUsers(n,page||undefined),q=String(req.query.q||"").toLowerCase();
 res.json({users:result.users.map(safeUser).filter(u=>!q||`${u.email||""} ${u.displayName||""} ${u.uid}`.toLowerCase().includes(q)),nextPageToken:result.pageToken||null});
});
app.get("/api/admin/users/:uid",requireUser,requireAdmin,async(req,res)=>{try{res.json(safeUser(await getAuth().getUser(req.params.uid)));}catch{return res.status(404).json({error:"User not found"});}});
app.post("/api/admin/users/:uid/disable",requireUser,requireAdmin,async(req,res)=>{
 const disabled=!!req.body?.disabled,u=await getAuth().updateUser(req.params.uid,{disabled});await audit(req,disabled?"user.disable":"user.enable",req.params.uid);res.json({user:safeUser(u)});
});
app.put("/api/admin/users/:uid/claims",requireUser,requireAdmin,async(req,res)=>{
 const role=String(req.body?.role||"");if(!["admin","content_manager","support"].includes(role))return res.status(400).json({error:"Unsupported role"});
 const u=await getAuth().getUser(req.params.uid),claims={...(u.customClaims||{})};if(req.body?.enabled===false)delete claims[role];else claims[role]=true;
 await getAuth().setCustomUserClaims(req.params.uid,claims);await audit(req,"user.role.update",req.params.uid,{role,enabled:req.body?.enabled!==false});res.json({uid:req.params.uid,customClaims:claims});
});
app.delete("/api/admin/users/:uid",requireUser,requireAdmin,async(req,res)=>{
 if(req.params.uid===req.user.uid)return res.status(400).json({error:"Cannot delete own admin account"});
 await getAuth().updateUser(req.params.uid,{disabled:true});await getFirestore().collection("userDeletionRequests").doc(req.params.uid).set({status:"soft_deleted",requestedBy:req.user.uid,requestedAt:FieldValue.serverTimestamp()});
 await audit(req,"user.soft_delete",req.params.uid);res.json({ok:true,message:"Account disabled; user data retained for controlled retention review."});
});
app.get("/api/admin/audit",requireUser,requireAdmin,async(req,res)=>{
 const s=await getFirestore().collection("adminAudit").orderBy("createdAt","desc").limit(Math.min(Math.max(+req.query.limit||50,1),100)).get();res.json({items:s.docs.map(d=>({id:d.id,...d.data()}))});
});
app.post("/api/admin/notifications/topic",requireUser,requireAdmin,async(req,res)=>{
 const {topic,title,body}=req.body||{};if(!/^[\w-]{1,80}$/.test(String(topic||""))||!title||!body)return res.status(400).json({error:"topic, title, body required"});
 const id=await getMessaging().send({topic,notification:{title:String(title).slice(0,100),body:String(body).slice(0,300)}});await audit(req,"notification.send",topic,{messageId:id});res.json({ok:true,messageId:id});
});
app.post("/api/ai/chat",requireUser,async(req,res)=>{
 if(!process.env.GEMINI_API_KEY)return res.status(503).json({error:"AI key not configured"});const message=String(req.body?.message||"").slice(0,4000);if(!message.trim())return res.status(400).json({error:"message required"});
 const prompt=`You are Noor AI. Answer in Bengali when appropriate. Never diagnose, prescribe or change medicines. For urgent symptoms advise immediate clinical care. Never fabricate Quran or hadith references. User: ${message}`;
 try{const model=process.env.GEMINI_MODEL||"gemini-3.8-flash",x=await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent?key=${process.env.GEMINI_API_KEY}`,{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({contents:[{parts:[{text:prompt}]}]})});const d=await x.json();if(!x.ok)return res.status(502).json({error:"AI provider error"});res.json({reply:d.candidates?.[0]?.content?.parts?.map(p=>p.text||"").join("\\n")||"উত্তর পাওয়া যায়নি।"});}catch{return res.status(502).json({error:"AI provider unavailable"});}
});
app.listen(+(process.env.PORT||8080),()=>console.log("Noor-e-Mother v0.4 listening"));
