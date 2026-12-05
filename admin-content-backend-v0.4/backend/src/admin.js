import {getAuth} from "firebase-admin/auth";
import {getFirestore,FieldValue} from "firebase-admin/firestore";
const admins=new Set((process.env.ADMIN_UIDS||"").split(",").map(x=>x.trim()).filter(Boolean));
export async function requireUser(req,res,next){
 try{const token=(req.headers.authorization||"").replace(/^Bearer\s+/i,"");if(!token)return res.status(401).json({error:"Firebase ID token required"});req.user=await getAuth().verifyIdToken(token,true);next();}
 catch{return res.status(401).json({error:"Invalid or revoked token"});}
}
export function requireAdmin(req,res,next){if(req.user?.admin===true||admins.has(req.user?.uid))return next();return res.status(403).json({error:"Admin role required"});}
export async function audit(req,action,target,details={}){await getFirestore().collection("adminAudit").add({actorUid:req.user.uid,actorEmail:req.user.email||null,action,target,details,createdAt:FieldValue.serverTimestamp()});}
export function safeUser(u){return {uid:u.uid,email:u.email||null,displayName:u.displayName||null,disabled:!!u.disabled,emailVerified:!!u.emailVerified,creationTime:u.metadata?.creationTime||null,lastSignInTime:u.metadata?.lastSignInTime||null,customClaims:u.customClaims||{}};}
