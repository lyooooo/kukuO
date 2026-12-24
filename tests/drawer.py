"""Count SQLite VM instructions for home badge checks on a synthetic vault."""
import sqlite3, re, pathlib
db = sqlite3.connect(':memory:')
src = pathlib.Path('src/Store.java').read_text()
for sql in re.findall(r'db.execSQL\("((?:CREATE |ALTER TABLE annotation )[^"]+)"',src):
    db.execute(sql)
db.execute("ALTER TABLE item ADD COLUMN hidden INTEGER DEFAULT 0")
db.executemany("insert into item(id,doc,folder) values(?,?,?)",((i,str(i),str(i%40)) for i in range(1,100001)))
db.execute("insert into follow_update select 0,folder,id from item where id<=10000")
old = re.search(r'"(SELECT DISTINCT u.kind,u.source FROM follow_update[^"]+)"',src)[1]
new = re.search(r'"(SELECT EXISTS\(SELECT 1 FROM follow_update[^"]+)"',src)[1]+'i.hidden=0 AND i.miss<2)'
def measure(q):
    ticks=0
    def step():
        nonlocal ticks
        ticks+=1
        return 0
    db.set_progress_handler(step,1)
    result=db.execute(q).fetchall()
    db.set_progress_handler(None,0)
    return result,ticks
a,b=measure(old)
c,d=measure(new)
assert len(a)==40 and c==[(1,)] and d<b
print(f'PASS: badge query, 100000 notes / 10000 updates / 40 folders, SQLite {sqlite3.sqlite_version}, instructions {b} -> {d}')
db.execute("update item set hidden=1 where id<=5000")
db.execute("update item set miss=2 where id>5000")
assert not measure(old)[0] and measure(new)[0]==[(0,)]
print('PASS: hidden and missing notes do not trigger badge')
