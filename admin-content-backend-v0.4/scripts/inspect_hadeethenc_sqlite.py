#!/usr/bin/env python3
import sqlite3,sys,json,os
p=sys.argv[1];db=sqlite3.connect(f"file:{p}?mode=ro",uri=True)
tables=[x[0] for x in db.execute("select name from sqlite_master where type='table' order by name")]
print(json.dumps({"file":p,"bytes":os.path.getsize(p),"tables":tables},ensure_ascii=False,indent=2))
for t in tables:
 q=t.replace('"','""');cols=[x[1] for x in db.execute(f'pragma table_info("{q}")')];n=db.execute(f'SELECT COUNT(*) FROM "{q}"').fetchone()[0];print(t,n,cols)
