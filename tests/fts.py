"""Exercise both virtual table dialects with the SQL shipped by the app."""
import re, sqlite3
from pathlib import Path
src = Path("src/FullText.java").read_text()
store = Path("src/Store.java").read_text()
quick = re.search('String QUICK="([^"]+)', store)[1].replace(' OR id IN',' OR i.id IN')
visible = re.search('String VISIBLE="([^"]+)',store)[1]
ddl = re.findall('db.execSQL\\("((?:CREATE|INSERT OR IGNORE)[^"]+)"',src)
query = re.search('String sql="([^"]+)',src)[1] + visible + " AND NOT EXISTS(SELECT 1 FROM body_pending d WHERE d.note=i.id) AND NOT coalesce(" + quick + ",0) GROUP BY i.id ORDER BY i.mtime DESC,i.id LIMIT 25 OFFSET 0"
for engine in ('fts5','fts4'):
 db = sqlite3.connect(':memory:')
 db.execute('CREATE TABLE item(id INTEGER PRIMARY KEY,doc,mtime,bytes,title,path,summary,hidden DEFAULT 0,miss DEFAULT 0)')
 db.execute('CREATE TABLE note_tag(tag,note)')
 db.execute('CREATE TABLE note_property(note INTEGER PRIMARY KEY,fields TEXT)')
 for statement in ddl:
  if 'VIRTUAL TABLE' in statement and engine not in statement:continue
  db.execute(statement)
 for i in [1,2]:
  db.execute("INSERT INTO item(id,title) VALUES(?,?)",(i,'芙蓉蛋' if i==1 else '日记'))
  db.execute("INSERT INTO body_part(note,raw) VALUES(?,?)",(i,'看见芙蓉蛋'))
  db.execute("INSERT INTO body_fts(rowid,terms) VALUES(?,?)",(i,'看 见 芙 蓉 蛋'))
 def found():
  return [r[0] for r in db.execute(query,('芙蓉蛋','"芙 蓉 蛋"',*(['芙蓉蛋']*5)))]
 assert not found()
 db.execute("DELETE FROM body_pending")
 assert found()==[2]
 db.execute("INSERT INTO note_property VALUES(2,'aliases: 芙蓉蛋')")
 assert not found()
 db.execute("DELETE FROM note_property")
 assert found()==[2]
 db.execute("UPDATE item SET mtime=1 WHERE id=2")
 assert not found()
 db.execute("DELETE FROM body_fts WHERE rowid IN (SELECT id FROM body_part WHERE note=2)")
 db.execute("DELETE FROM body_pending")
 assert not found()
 print("PASS:",engine,"queue, phrase lookup, duplicate exclusion and invalidation")
