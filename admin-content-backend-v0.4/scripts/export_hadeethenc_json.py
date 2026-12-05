#!/usr/bin/env python3
import sqlite3,sys,json
src,out=sys.argv[1],sys.argv[2];db=sqlite3.connect(f"file:{src}?mode=ro",uri=True);db.row_factory=sqlite3.Row
tables=[x[0] for x in db.execute("select name from sqlite_master where type='table' and name not like 'sqlite_%'")]
data={"provider":"HadeethEnc.com","notice":"Original provider data; retain publisher attribution and edition metadata.","tables":{}}
for t in tables:data["tables"][t]=[dict(r) for r in db.execute('SELECT * FROM "'+t.replace('"','""')+'"')]
open(out,"w",encoding="utf-8").write(json.dumps(data,ensure_ascii=False))
print("Exported tables:",len(tables))
