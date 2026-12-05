#!/usr/bin/env python3
"""Sync all 114 surahs for every tafsir edition listed by QuranEnc for a language."""
import argparse,json,sqlite3,time,urllib.request,sys
BASE="https://quranenc.com/api/v1"
def get(url):
 req=urllib.request.Request(url,headers={"User-Agent":"Noor-e-Mother-content-sync/0.4"})
 with urllib.request.urlopen(req,timeout=30) as r:return json.loads(r.read().decode())
def main():
 p=argparse.ArgumentParser();p.add_argument("--language",default="bn");p.add_argument("--db",default="content/tafsir/quranenc.sqlite");p.add_argument("--delay",type=float,default=.2);a=p.parse_args()
 cat=get(f"{BASE}/tafsirs/list/{a.language}?localization={a.language}")
 items=cat.get("tafsirs",[]) if isinstance(cat,dict) else cat
 if not items:print(f"No QuranEnc tafsir edition listed for language={a.language}; nothing fabricated.");sys.exit(2)
 db=sqlite3.connect(a.db);db.execute("CREATE TABLE IF NOT EXISTS tafsir(key TEXT,surah INTEGER,id TEXT,from_aya INTEGER,to_aya INTEGER,type TEXT,text TEXT,PRIMARY KEY(key,surah,id))")
 db.execute("CREATE TABLE IF NOT EXISTS editions(key TEXT PRIMARY KEY,language TEXT,title TEXT,version TEXT,last_update TEXT)")
 total=0
 for it in items:
  key=it.get("key") or it.get("tafsir_key")
  if not key:continue
  db.execute("INSERT OR REPLACE INTO editions VALUES(?,?,?,?,?)",(key,a.language,it.get("title",""),str(it.get("version","")),str(it.get("last_update",""))))
  for surah in range(1,115):
   try:
    data=get(f"{BASE}/tafsir/sura/{key}/{surah}");rows=data.get("result",data if isinstance(data,list) else [])
    for row in rows:
     db.execute("INSERT OR REPLACE INTO tafsir VALUES(?,?,?,?,?,?,?)",(key,surah,str(row.get("id","")),int(row.get("from_aya",0)),int(row.get("to_aya",0)),str(row.get("type","")),str(row.get("text",""))));total+=1
    db.commit()
   except Exception as e:print(f"warning: {key} surah {surah}: {e}",file=sys.stderr)
   time.sleep(a.delay)
 db.close();print(f"Saved {total} blocks from {len(items)} edition(s) into {a.db}")
if __name__=="__main__":main()
