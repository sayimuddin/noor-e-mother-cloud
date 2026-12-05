// Run only from a trusted operator machine with Firebase Admin credentials.
import 'dotenv/config';
import { initializeApp, applicationDefault } from 'firebase-admin/app';
import { getAuth } from 'firebase-admin/auth';
initializeApp({credential:applicationDefault()});
const uid=process.argv[2]; if(!uid) throw new Error('Usage: node scripts/set-admin.mjs <trusted-firebase-uid>');
const user=await getAuth().getUser(uid); await getAuth().setCustomUserClaims(uid,{...(user.customClaims||{}),admin:true});
console.log(`Admin claim set for ${uid}. User must refresh their ID token.`);
