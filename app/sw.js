const CACHE='noor-mother-v0813-jarvis-voice';
const TAFSIR_FILES=Array.from({length:114},(_,i)=>`./data/tafsir/bengali_zakaria/${i+1}.json`);
const QURAN_FILES=Array.from({length:114},(_,i)=>`./data/quran/${i+1}.json`);
const CORE_FILES=['./','./index.html','./styles.css','./app.js','./integrations.js','./manifest.webmanifest','./data/hadeethenc_bn.json','./data/prophets_bn.json','./data/dua_azkar_bn.json'];
self.addEventListener('install',e=>e.waitUntil((async()=>{
  const cache=await caches.open(CACHE);
  await cache.addAll(CORE_FILES);
  // Quran/Tafsir are optional at source-build time; cache each existing bundle asset.
  // Missing data never blocks installation of the rest of the PWA.
  await Promise.all([...TAFSIR_FILES,...QURAN_FILES].map(async url=>{
    try{const response=await fetch(url);if(response.ok)await cache.put(url,response);}catch{}
  }));
  await self.skipWaiting();
})()));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{
  if(e.request.method!=='GET')return;
  e.respondWith(caches.match(e.request).then(cached=>cached||fetch(e.request).then(response=>{
    if(response.ok){const copy=response.clone();caches.open(CACHE).then(cache=>cache.put(e.request,copy));}
    return response;
  }).catch(()=>caches.match('./index.html'))));
});
