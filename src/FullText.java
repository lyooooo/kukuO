package app.weizhuang.biji;

import android.database.*;
import android.database.sqlite.*;
import android.os.CancellationSignal;
import java.io.*;
import java.util.*;

// Used only on Main.index. Queue mutations participate in the vault scanner's transactions.
final class FullText {
 final Store store;
 final SQLiteDatabase db;
 final CancellationSignal stop;
 final android.icu.text.BreakIterator words=android.icu.text.BreakIterator.getWordInstance(Locale.CHINESE);
 FullText(Store s,CancellationSignal signal){store=s;db=s.db;stop=signal;}
 void setup(){
  stop.throwIfCanceled();
  db.beginTransactionNonExclusive();
  try{
   try{db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS body_fts USING fts5(terms,tokenize='unicode61')");}
   catch(SQLiteException unsupported){db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS body_fts USING fts4(terms,tokenize=unicode61)");}
   db.execSQL("CREATE TABLE IF NOT EXISTS body_part(id INTEGER PRIMARY KEY,note INTEGER,raw TEXT)");
   db.execSQL("CREATE INDEX IF NOT EXISTS body_owner ON body_part(note)");
   db.execSQL("CREATE TABLE IF NOT EXISTS body_pending(note INTEGER PRIMARY KEY)");
   if(DatabaseUtils.longForQuery(db,"SELECT count(*) FROM sqlite_master WHERE name='body_new'",null)==0){
    db.execSQL("CREATE TRIGGER body_new AFTER INSERT ON item BEGIN INSERT OR IGNORE INTO body_pending VALUES(new.id); END");
    db.execSQL("CREATE TRIGGER body_edit AFTER UPDATE OF doc,mtime,bytes,hidden,summary ON item BEGIN INSERT OR IGNORE INTO body_pending VALUES(new.id); END");
    db.execSQL("CREATE TRIGGER body_miss AFTER UPDATE OF miss ON item WHEN (old.miss<2)!=(new.miss<2) BEGIN INSERT OR IGNORE INTO body_pending VALUES(new.id); END");
    db.execSQL("CREATE TRIGGER body_drop AFTER DELETE ON item BEGIN INSERT OR IGNORE INTO body_pending VALUES(old.id); END");
    db.execSQL("INSERT OR IGNORE INTO body_pending SELECT id FROM item WHERE hidden=0 AND miss<2");
   }
   stop.throwIfCanceled();db.setTransactionSuccessful();
  }finally{db.endTransaction();}
 }
 // ICU supplies word boundaries. Separate Han characters preserve phrase matches
 // even when a dictionary groups the same name differently in context.
 String tokens(String raw){
  words.setText(raw);
  StringBuilder out=new StringBuilder();
  for(int l=words.first(),r;(r=words.next())!=android.icu.text.BreakIterator.DONE;l=r){
   stop.throwIfCanceled();
   boolean run=false;
   for(int i=l;i<r;){
    int cp=raw.codePointAt(i);i+=Character.charCount(cp);
    if(!Character.isLetterOrDigit(cp)){run=false;continue;}
    boolean han=Character.UnicodeScript.of(cp)==Character.UnicodeScript.HAN;
    if((!run||han)&&out.length()>0)out.append(' ');
    out.appendCodePoint(Character.toLowerCase(cp));run=!han;
   }
  }
  return out.toString();
 }
 int pending(){return (int)DatabaseUtils.longForQuery(db,"SELECT count(*) FROM body_pending",null);}
 static final int BLOCK=16384,OVERLAP=256;
 static final class Part{
  long id;String raw,terms;
  Part(long id,String raw,String terms){this.id=id;this.raw=raw;this.terms=terms;}
 }
 final ArrayList<Part> parts=new ArrayList<>();
 final ArrayList<Long> clear=new ArrayList<>(),done=new ArrayList<>();
 void flush(){
  stop.throwIfCanceled();
  db.beginTransactionNonExclusive();
  try{
   for(long id:clear){
    stop.throwIfCanceled();
    db.execSQL("DELETE FROM body_fts WHERE rowid IN (SELECT id FROM body_part WHERE note=?)",new Object[]{id});
    db.execSQL("DELETE FROM body_part WHERE note=?",new Object[]{id});
   }
   try(SQLiteStatement raw=db.compileStatement("INSERT INTO body_part(note,raw) VALUES(?,?)");
       SQLiteStatement fts=db.compileStatement("INSERT INTO body_fts(rowid,terms) VALUES(?,?)")){
    for(Part p:parts){
     stop.throwIfCanceled();
     raw.bindLong(1,p.id);raw.bindString(2,p.raw);
     fts.bindLong(1,raw.executeInsert());fts.bindString(2,p.terms);fts.execute();
    }
   }
   for(long id:done)db.execSQL("DELETE FROM body_pending WHERE note=?",new Object[]{id});
   stop.throwIfCanceled();db.setTransactionSuccessful();
  }finally{db.endTransaction();}
  clear.clear();parts.clear();done.clear();
 }
 void read(long id,String doc)throws IOException{
  try(Reader in=new InputStreamReader(store.cr.openInputStream(store.uri(doc)),"UTF-8")){
   char[] buf=new char[BLOCK];int used=0;
   while(true){
    stop.throwIfCanceled();
    int n=in.read(buf,used,Math.min(4096,buf.length-used));
    if(n>0)used+=n;
    if(n>=0&&used<BLOCK)continue;
    if(used>0){
     String text=new String(buf,0,used);
     parts.add(new Part(id,text,tokens(text)));
     if(parts.size()>=8)flush();
    }
    if(n<0)break;
    System.arraycopy(buf,BLOCK-OVERLAP,buf,0,OVERLAP);used=OVERLAP;
   }
  }
 }
 // Failed or interrupted files remain pending. A later pass replaces partial chunks.
 int build(java.util.function.IntConsumer progress){
  setup();long after=Long.MIN_VALUE;int count=0;
  while(true){
   stop.throwIfCanceled();
   Map<Long,String> batch=new LinkedHashMap<>();
   try(Cursor c=db.rawQuery("SELECT p.note,i.doc FROM body_pending p LEFT JOIN item i ON i.id=p.note AND i.hidden=0 AND i.miss<2 WHERE p.note>? ORDER BY p.note LIMIT 16",new String[]{""+after},stop)){
    while(c.moveToNext())batch.put(c.getLong(0),c.getString(1));
   }
   if(batch.isEmpty())return pending();
   for(Map.Entry<Long,String> e:batch.entrySet()){
    stop.throwIfCanceled();after=e.getKey();clear.add(after);
    try{
     if(e.getValue()!=null)read(after,e.getValue());
     done.add(after);
    }catch(IOException|SecurityException ignored){}
   }
   flush();count+=batch.size();progress.accept(count);
  }
 }
 List<Store.Row> find(String q,boolean reverse,int limit,int offset){
  String term=tokens(q);
  if(term.isEmpty()||q.length()>OVERLAP)return Collections.emptyList();
  String sql="SELECT i.*,substr(p.raw,max(1,instr(lower(p.raw),lower(?))-30),190) FROM body_fts JOIN body_part p ON p.id=body_fts.rowid JOIN item i ON i.id=p.note WHERE body_fts MATCH ? AND "+Store.VISIBLE+
   " AND NOT EXISTS(SELECT 1 FROM body_pending d WHERE d.note=i.id) AND NOT coalesce("+Store.QUICK.replace(" OR id IN"," OR i.id IN")+",0) GROUP BY i.id ORDER BY i.mtime "+(reverse?"ASC":"DESC")+",i.id LIMIT "+limit+" OFFSET "+offset;
  List<Store.Row> out=new ArrayList<>();
  try(Cursor c=db.rawQuery(sql,new String[]{q,"\""+term+"\"",q,q,q,q.toLowerCase(Locale.ROOT),q},stop)){
   while(c.moveToNext()){
    Store.Row r=new Store.Row(c);r.summary=c.getString(c.getColumnCount()-1);out.add(r);
   }
  }
  return out;
 }
}
