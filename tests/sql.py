import sqlite3,re,pathlib
db=sqlite3.connect(':memory:')
run=db.execute
for sql in re.findall(r'db.execSQL\("((?:CREATE |ALTER TABLE annotation )[^"]+)"',pathlib.Path('src/Store.java').read_text()):
    run(sql)
db.executemany("insert into item(id,doc,folder,mtime,review,saved) values(?,?,?,?,?,?)",((i,str(i),str(i%20),i//10,i//12,i if i%7==0 else 0) for i in range(1,100001)))
for cond in ["id>99000 and id<=100000 order by id","folder='1' and id>100 order by id","(mtime,id)<(9000,90000) order by mtime desc,id desc","(review,id)>(500,5000) order by review,id","saved>0 and (saved,id)<(88000,88000) order by saved desc,id desc"]:
    query="select * from item where miss<2 and "+cond+" limit 24"
    plan=str(run("explain query plan "+query).fetchall())
    print(plan)
    assert 'TEMP B-TREE' not in plan and 'SCAN ' not in plan
    assert len(run(query).fetchall())==24
run("insert into seen select doc from item where id<>7")
for i in [1,2]:
    run("UPDATE item SET miss=miss+1 WHERE miss<2 AND doc NOT IN (SELECT doc FROM seen)")
    assert run("select miss,saved from item where id=7").fetchone()==(i,7)
run("update item set miss=0,title='新标题' where doc='7'")
assert run("select saved from item where id=7").fetchone()==(7,)
assert run('pragma integrity_check').fetchone()==('ok',)
print('PASS: 100k actual schema, query plans, missing and recovery')
src=pathlib.Path('src/Store.java').read_text()
for sql in re.findall(r'db.execSQL\("(ALTER TABLE (?!annotation )[^"]+)"',src):run(sql)
assert run("select saved,hidden from item where id=7").fetchone()==(7,0)
run("update item set path='日记/2026/春.md' where id=7")
run("update item set path='日记本/夏.md' where id=8")
run("update item set path='整理.md' where id=9")
run("insert into bookmark values('日记',1),('整理.md',0),('日记/2026/春.md',0)")
books=re.search(r'String BOOKS="([^"]+)"',src)[1]
q="select id from item where hidden=0 and miss<2 and "+books+" order by id"
assert run(q).fetchall()==[(7,),(9,)]
run("update item set hidden=1 where path>=? and path<?",('日记/','日记0'))
assert run(q).fetchall()==[(9,)]
assert run("select hidden from item where id=8").fetchone()==(0,)
run('update item set hidden=0 where hidden=1')
assert run(q).fetchall()==[(7,),(9,)]
assert run("select saved from item where id=7").fetchone()==(7,)
print('PASS: upgrade, file and folder bookmarks, duplicates, exclusions, local saved state')
topics=re.search(r'String TOPICS="([^"]+)"',src)[1]
run("insert into note_tag select '读书',id from item where id%100=0")
run("insert or ignore into note_tag values('山野',7),('山野',7),('山野',8)")
assert ('读书',1000,1) in [r[:3] for r in run(topics).fetchall()]
assert ('山野',2,2) in [r[:3] for r in run(topics).fetchall()]
run("update item set hidden=1 where path>=? and path<?",('日记/','日记0'))
assert ('山野',1,1) in [r[:3] for r in run(topics).fetchall()]
run("update item set miss=2 where id=8")
assert not any(t[0]=='山野' for t in run(topics))
q="SELECT item.* FROM note_tag t CROSS JOIN item ON item.id=t.note WHERE hidden=0 AND miss<2 AND t.tag=? AND t.note>? AND t.note<=? ORDER BY t.note LIMIT 24"
plan=str(run('explain query plan '+q,('读书',100,99000)).fetchall())
assert 'PRIMARY KEY (tag=? AND note>' in plan and 'TEMP B-TREE' not in plan
print('PASS: topic counts, hidden and missing notes, tag pagination',plan)
