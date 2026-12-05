#!/usr/bin/env node
// Build-time downloader: bundles Arabic Quran text, Bengali meaning and QuranEnc notes.
// Source content is preserved verbatim; only app-facing JSON structure is added.
import { mkdir, writeFile } from 'node:fs/promises';
import { setTimeout as sleep } from 'node:timers/promises';

const KEY = 'bengali_zakaria';
const VERSION = '1.1.1';
const ROOT = new URL('.', import.meta.url);
const API = 'https://quranenc.com/api/v1';
const expectedAyahs = [7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6];
const tafsirDir = new URL('app/data/tafsir/' + KEY + '/', ROOT);
const quranDir = new URL('app/data/quran/', ROOT);
async function getJson(url, label) {
  let last;
  for (let attempt=1; attempt<=5; attempt++) {
    try {
      const r = await fetch(url, {headers:{accept:'application/json','user-agent':'Noor-e-Mother Quran bundle builder/0.8.4'}});
      if (!r.ok) throw new Error(`${label}: HTTP ${r.status}`);
      return await r.json();
    } catch(e) { last=e; if(attempt<5) await sleep(attempt*1500); }
  }
  throw last;
}
await mkdir(tafsirDir,{recursive:true}); await mkdir(quranDir,{recursive:true});
const namesPayload = await getJson(`${API}/translations/sowar_names?iso_code=bn`,'Bengali surah names').catch(()=>null);
const names = namesPayload || {};
const missing=[]; let verses=0, notes=0;
for(let surah=1; surah<=114; surah++) {
  try {
    const payload=await getJson(`${API}/translation/sura/${KEY}/${surah}`,`Surah ${surah}`);
    const rows=Array.isArray(payload?.result)?payload.result:[];
    if(rows.length!==expectedAyahs[surah-1]) throw new Error(`Ayah count mismatch: expected ${expectedAyahs[surah-1]}, got ${rows.length}`);
    const valid=rows.every((r,i)=>Number(r.sura)===surah && Number(r.aya)===i+1 && typeof r.arabic_text==='string' && r.arabic_text.trim() && typeof r.translation==='string' && r.translation.trim());
    if(!valid) throw new Error('Missing or invalid Arabic/Bengali verse data');
    const normalized={metadata:{source:'QuranEnc.com',translationKey:KEY,edition:'Bengali annotated translation and explanatory notes — Dr. Abu Bakr Muhammad Zakaria',version:VERSION,surah,surahName:names[String(surah)]||`সূরা ${surah}`,reuseTerms:'Preserve source text and footnotes; attribute QuranEnc.com; mention version; retain transcript information; update when source issues corrections.'},verses:rows.map(r=>({surah:Number(r.sura),ayah:Number(r.aya),translation:r.translation,footnotes:r.footnotes||'',footnotesPlain:r.footnotes||''}))};
    const arabic={number:surah,name:names[String(surah)]||`Surah ${surah}`,englishName:`Surah ${surah}`,numberOfAyahs:rows.length,ayahs:rows.map(r=>({numberInSurah:Number(r.aya),text:r.arabic_text}))};
    const translation={name:`বাংলা — আবু বকর মুহাম্মদ যাকারিয়া (QuranEnc ${VERSION})`,ayahs:rows.map(r=>({numberInSurah:Number(r.aya),text:r.translation}))};
    await writeFile(new URL(`${surah}.json`,tafsirDir),JSON.stringify(normalized),'utf8');
    await writeFile(new URL(`${surah}.json`,quranDir),JSON.stringify([arabic,translation]),'utf8');
    verses+=rows.length; notes+=rows.filter(r=>String(r.footnotes||'').trim()).length;
    console.log(`Prepared ${surah}/114 (${rows.length} ayat)`);
  } catch(e) { missing.push({surah,error:e.message}); console.error(`FAILED ${surah}: ${e.message}`); }
  await sleep(250);
}
const report={createdAt:new Date().toISOString(),source:'QuranEnc.com official API',translationKey:KEY,version:VERSION,surahsPrepared:114-missing.length,verses,versesWithFootnotes:notes,missing,complete:missing.length===0};
await writeFile(new URL('QURAN-TAFSIR-BUNDLE-REPORT.json',ROOT),JSON.stringify(report,null,2),'utf8');
if(!report.complete){console.error(`Incomplete: ${missing.length} surah(s) failed. Re-run after fixing connectivity.`);process.exitCode=1;}else console.log(`SUCCESS: 114/114 surahs, ${verses} ayat bundled.`);
