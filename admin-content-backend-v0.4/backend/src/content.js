import {Router} from "express";
import {getFirestore,FieldValue} from "firebase-admin/firestore";
import {requireUser,requireAdmin,audit} from "./admin.js";
const r=Router();
r.get("/hadith/:book/:number",requireUser,async(req,res)=>{
 const book=String(req.params.book).toLowerCase(),allowed=["bukhari","muslim","abudawud","tirmidhi","nasai","ibnmajah"];
 if(!allowed.includes(book))return res.status(400).json({error:"Unsupported collection"});
 try{const base=(process.env.HADITH_ARABIC_API_BASE||"https://sahih-al-bukhari.com/api/v1").replace(/\/$/,"");
 const x=await fetch(`${base}/hadith/${book}/${encodeURIComponent(req.params.number)}`);const d=await x.json();
 if(!x.ok)return res.status(x.status===429?429:502).json({error:"Provider error",detail:d});
 res.set("Cache-Control","public,max-age=3600");res.json({...d,provider:"sahih-al-bukhari.com API; retain its attribution and canonical reference"});}
 catch{return res.status(502).json({error:"Hadith provider unavailable"});}
});
r.get("/",requireUser,async(req,res)=>{
 const type=String(req.query.type||"");const limit=Math.min(Math.max(+req.query.limit||30,1),100);
 let q=getFirestore().collection("content");if(type)q=q.where("type","==",type);q=q.orderBy("updatedAt","desc").limit(limit);
 const s=await q.get();res.json({items:s.docs.map(d=>({id:d.id,...d.data()}))});
});
r.post("/admin",requireUser,requireAdmin,async(req,res)=>{
 const {type,id,payload}=req.body||{};
 if(!/^[a-z][a-z0-9_-]{1,39}$/i.test(String(type||""))||!/^[\w-]{1,100}$/.test(String(id||""))||!payload||typeof payload!=="object"||Array.isArray(payload))return res.status(400).json({error:"Valid type, id, object payload required"});
 const ref=getFirestore().collection("content").doc(`${type}_${id}`);
 await ref.set({type,...payload,updatedAt:FieldValue.serverTimestamp(),updatedBy:req.user.uid},{merge:true});await audit(req,"content.upsert",ref.id,{type});res.json({ok:true,id:ref.id});
});
r.patch("/admin/:id",requireUser,requireAdmin,async(req,res)=>{
 const p=req.body?.payload;if(!p||typeof p!=="object"||Array.isArray(p))return res.status(400).json({error:"payload object required"});
 const ref=getFirestore().collection("content").doc(req.params.id);if(!(await ref.get()).exists)return res.status(404).json({error:"Not found"});
 await ref.set({...p,updatedAt:FieldValue.serverTimestamp(),updatedBy:req.user.uid},{merge:true});await audit(req,"content.update",ref.id);res.json({ok:true});
});
r.delete("/admin/:id",requireUser,requireAdmin,async(req,res)=>{
 const ref=getFirestore().collection("content").doc(req.params.id);if(!(await ref.get()).exists)return res.status(404).json({error:"Not found"});
 await ref.delete();await audit(req,"content.delete",ref.id);res.json({ok:true});
});
export default r;
