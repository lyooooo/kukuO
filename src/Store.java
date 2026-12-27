package app.weizhuang.biji;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import java.util.*;
import java.util.regex.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

class Store {
 final String dotsKey;
 final Trails trails;
 final SharedPreferences settings;
 boolean dotsEnabled(){return settings.getBoolean("followDots",true);}
 boolean numberMode(){return settings.getBoolean("followNumbers",false);}
 int badgeCount(){
  if(!dotsEnabled())return 0;
  if(!numberMode())return hasUpdates()?1:0;
  return (int)DatabaseUtils.longForQuery(db,"SELECT count(*) FROM (SELECT u.note FROM follow_update u INDEXED BY update_note CROSS JOIN item i ON i.id=u.note WHERE "+VISIBLE+" GROUP BY u.note)",null);
 }
 Map<String,Integer> updateCounts(){
  Map<String,Integer> counts=new HashMap<>();
  if(!dotsEnabled())return counts;
  if(!numberMode()){for(String k:updates())counts.put(k,1);return counts;}
  try(Cursor c=db.rawQuery("SELECT u.kind,u.source,count(*) FROM follow_update u CROSS JOIN item i ON i.id=u.note WHERE "+VISIBLE+" GROUP BY u.kind,u.source",null)){
   while(c.moveToNext())counts.put(c.getInt(0)+c.getString(1),c.getInt(2));
  }
  return counts;
 }
 boolean hasSources(){
  return DatabaseUtils.longForQuery(db,"SELECT EXISTS(SELECT 1 FROM follow) OR EXISTS(SELECT 1 FROM follow_tag)",null)!=0;
 }
 void clearDots(){
  db.execSQL("DELETE FROM follow_update");
  settings.edit().putLong(dotsKey,settings.getLong("dotsEpoch",0)).apply();
 }
 void readSource(boolean tag,String key){
  db.execSQL("DELETE FROM follow_update WHERE note IN (SELECT note FROM follow_update WHERE kind=? AND source=?)",new Object[]{tag?1:0,key});
 }
 void clearDot(boolean tag,String key){
  db.execSQL("DELETE FROM follow_update WHERE kind=? AND source=?",new Object[]{tag?1:0,key});
 }
 boolean hasUpdates(){
  return dotsEnabled()&&DatabaseUtils.longForQuery(db,"SELECT EXISTS(SELECT 1 FROM follow_update u CROSS JOIN item i ON i.id=u.note WHERE "+VISIBLE+")",null)!=0;
 }
 Set<String> updates(){
  Set<String> keys=new HashSet<>();
  if(!dotsEnabled())return keys;
  try(Cursor c=db.rawQuery("SELECT DISTINCT u.kind,u.source FROM follow_update u CROSS JOIN item i ON i.id=u.note WHERE i.hidden=0 AND i.miss<2",null)){
   while(c.moveToNext())keys.add(c.getInt(0)+c.getString(1));
  }
  return keys;
 }
 void markUpdates(long id){
  db.execSQL("DELETE FROM follow_update WHERE note=?",new Object[]{id});
  db.execSQL("INSERT OR IGNORE INTO follow_update SELECT 0,f.folder,i.id FROM item i JOIN follow f ON "+FOLLOW_MATCH+" WHERE i.id=?",new Object[]{id});
  db.execSQL("INSERT OR IGNORE INTO follow_update SELECT 1,tag,note FROM note_tag WHERE note=? AND tag IN (SELECT tag FROM follow_tag)",new Object[]{id});
  db.execSQL("INSERT OR IGNORE INTO follow_update SELECT 1,b.tag,t.note FROM note_tag t JOIN follow_branch b ON "+CHILD_TAG+" WHERE t.note=?",new Object[]{id});
 }
 final FileBirth birthProbe=new FileBirth();
 final Uri tree;
 final ContentResolver cr;
 final SQLiteDatabase db;
 volatile boolean stopped,paused,unknownImageStamp;
 volatile long last,notesRevision,imageRevision;
 // No recurring timer or read log. Compare two ordinary, complete scans only
 // after a successful explicit handoff to the local Obsidian app.
 volatile long scannedFrom;
 volatile NightWindow handoff;
 static final class NightWindow {
  final long note,opened,baseline;
  final String doc;
  final java.time.ZoneId zone=java.time.ZoneId.systemDefault();
  NightWindow(long note,String doc,long opened,long baseline){
   this.note=note;this.doc=doc;this.opened=opened;this.baseline=baseline;
  }
  java.time.ZonedDateTime local(long t){return java.time.Instant.ofEpochMilli(t).atZone(zone);}
  boolean valid(long modified,long now){
   return baseline>0&&baseline<=opened&&opened<modified&&modified<=now&&now-baseline<=900000
    &&zone.equals(java.time.ZoneId.systemDefault())&&local(now).getHour()<5
    &&local(baseline).toLocalDate().equals(local(now).toLocalDate());
  }
 }
 void openedInObsidian(Row r){
  long t=System.currentTimeMillis();
  handoff=!r.board()&&scannedFrom>0&&t-scannedFrom<=900000&&java.time.LocalTime.now().getHour()<5?
   new NightWindow(r.id,r.doc,t,scannedFrom):null;
 }
 boolean newBody(NightWindow window,String path,byte[] key){
  if(key==null)return false;
  try(Cursor c=db.rawQuery("SELECT body_key,mtime FROM item WHERE id=? AND doc=? AND path=? AND miss=0 AND hidden=0",
      new String[]{""+window.note,window.doc,path})){
   return c.moveToFirst()&&!c.isNull(0)&&c.getLong(1)>0&&c.getLong(1)<window.opened&&!Arrays.equals(key,c.getBlob(0));
  }
 }
 static final Pattern IMAGE_EXT=Pattern.compile(".+\\.(png|jpe?g|gif|webp|bmp|heic)");
 static boolean unchanged(SQLiteStatement stmt,String doc,long mt,long bytes,String path){
  stmt.bindString(1,doc);stmt.bindLong(2,mt);stmt.bindLong(3,bytes);stmt.bindString(4,path);
  return stmt.simpleQueryForLong()!=0;
 }
 final String name;
 volatile Vault vault;
 volatile Set<String> excluded=new HashSet<>();
 static final String BOOKS="id IN (SELECT i.id FROM bookmark b JOIN item i ON i.path=b.path WHERE b.dir=0 UNION ALL SELECT i.id FROM bookmark b CROSS JOIN item i WHERE b.dir=1 AND i.path>=b.path||'/' AND i.path<b.path||'0')";
 long configTime;
 void config(){config(false);}
 synchronized void config(boolean force){
  if(!force&&vault!=null&&android.os.SystemClock.elapsedRealtime()-configTime<1200)return;
  Vault v=new Vault(this);v.refresh(force);vault=v;configTime=android.os.SystemClock.elapsedRealtime();
 }
 // Directory metadata is separate from the feed. A tree can be excluded before
 // its first scan and still supply attachments without reading any Markdown.
 static class Counts {
  int notes,pictures;
  Counts(int n,int p){notes=n;pictures=p;}
 }
 Map<String,Counts> directoryCounts(){
  Map<String,Counts> counts=new TreeMap<>();
  try(Cursor c=db.rawQuery("SELECT path,notes,pictures FROM folder_stats",null)){
   while(c.moveToNext())counts.put(c.getString(0),new Counts(c.getInt(1),c.getInt(2)));
  }
  return counts;
 }
 Map<String,Counts> choices(){
  Map<String,Counts> counts=directoryCounts();
  if(counts.isEmpty()){
   try(Cursor c=db.rawQuery("SELECT path FROM directory",null)){
    while(c.moveToNext()){
     String d=c.getString(0).replaceFirst("/+$","");
     if(!d.isEmpty())counts.put(d,new Counts(0,0));
    }
   }
  }
  for(String d:excluded)counts.putIfAbsent(d,new Counts(0,0));
  return counts;
 }
 void publishCounts(Map<String,Counts> current){
  Map<String,Counts> old=directoryCounts();
  db.beginTransactionNonExclusive();
  try{
   for(Map.Entry<String,Counts> entry:current.entrySet()){
    String path=entry.getKey();Counts now=entry.getValue(),before=old.remove(path);
    if(before==null||before.notes!=now.notes||before.pictures!=now.pictures)
     db.execSQL("INSERT OR REPLACE INTO folder_stats VALUES(?,?,?)",new Object[]{path,now.notes,now.pictures});
   }
   for(String path:old.keySet())db.execSQL("DELETE FROM folder_stats WHERE path=?",new Object[]{path});
   db.execSQL("DELETE FROM directory");
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
 }
 void exclude(Set<String> dirs){
  synchronized(lock){
   db.beginTransactionNonExclusive();
   try{
    db.execSQL("DELETE FROM excluded");
    for(String d:dirs)db.execSQL("INSERT INTO excluded VALUES(?)",new Object[]{d});
    db.execSQL("UPDATE item SET hidden=0 WHERE hidden=1");
    for(String d:dirs)db.execSQL("UPDATE item SET hidden=1 WHERE path>=? AND path<?",new Object[]{d+"/",d+"0"});
    for(String d:dirs)db.execSQL("DELETE FROM annual_board WHERE path>=? AND path<?",new Object[]{d+"/",d+"0"});
    db.execSQL("DELETE FROM meta");db.setTransactionSuccessful();
   }finally{db.endTransaction();}
   last=0;excluded=new HashSet<>(dirs);notesRevision++;
  }
 }
 Store(Context c,Uri t,String key){
  topicKey=key+"topicSources";dotsKey=key+"dotsEpoch";settings=c.getSharedPreferences("private",0);tree=t; cr=c.getContentResolver();
  trails=new Trails(this,key);
  String id=DocumentsContract.getTreeDocumentId(t);
  String title=id.substring(Math.max(id.lastIndexOf('/'),id.lastIndexOf(':'))+1);
  try(Cursor x=cr.query(uri(id),new String[]{Document.COLUMN_DISPLAY_NAME},null,null,null)){
   if(x!=null&&x.moveToFirst()&&x.getString(0)!=null)title=x.getString(0);
  }catch(Exception ignored){}
  name=title;
  db=SQLiteDatabase.openOrCreateDatabase(new File(c.getNoBackupFilesDir(),key+".db"),null);
  db.enableWriteAheadLogging();
  db.execSQL("CREATE TABLE IF NOT EXISTS annual_board(path TEXT PRIMARY KEY,mtime INTEGER NOT NULL)");
  try(Cursor columns=db.rawQuery("SELECT * FROM annual_board LIMIT 0",null)){
   if(columns.getColumnIndex("btime")<0)db.execSQL("ALTER TABLE annual_board ADD COLUMN btime INTEGER");
   if(columns.getColumnIndex("first_day")<0)db.execSQL("ALTER TABLE annual_board ADD COLUMN first_day INTEGER");
  }
  db.execSQL("CREATE TABLE IF NOT EXISTS annual_night(year INTEGER PRIMARY KEY,note INTEGER NOT NULL)");
  db.execSQL("CREATE TABLE IF NOT EXISTS item(id INTEGER PRIMARY KEY,doc TEXT UNIQUE,path TEXT,folder TEXT,title TEXT,summary TEXT,cover TEXT,mtime INTEGER,bytes INTEGER,miss INTEGER DEFAULT 0,liked INTEGER DEFAULT 0,saved INTEGER DEFAULT 0,comment TEXT DEFAULT '',review INTEGER DEFAULT 0)");
  db.execSQL("CREATE TRIGGER IF NOT EXISTS annual_forget AFTER DELETE ON item BEGIN DELETE FROM annual_night WHERE note=OLD.id; END");
  db.execSQL("CREATE INDEX IF NOT EXISTS channel ON item(folder,id)");
  db.execSQL("CREATE INDEX IF NOT EXISTS recent ON item(mtime DESC,id DESC)");
  db.execSQL("CREATE INDEX IF NOT EXISTS review ON item(review,id)");
  db.execSQL("CREATE INDEX IF NOT EXISTS saved ON item(saved DESC,id DESC) WHERE saved>0");
  db.execSQL("CREATE INDEX IF NOT EXISTS location ON item(path)");
  db.execSQL("CREATE INDEX IF NOT EXISTS missing_local ON item(miss) WHERE miss>0");
  db.execSQL("CREATE INDEX IF NOT EXISTS title ON item(title)");
  db.execSQL("CREATE TABLE IF NOT EXISTS image(doc TEXT PRIMARY KEY,path TEXT,base TEXT,mtime INTEGER,bytes INTEGER,miss INTEGER DEFAULT 0)");
  db.execSQL("CREATE INDEX IF NOT EXISTS image_path ON image(path)");
  db.execSQL("CREATE INDEX IF NOT EXISTS image_name ON image(base)");
  db.execSQL("CREATE TABLE IF NOT EXISTS note_cover(note INTEGER PRIMARY KEY,style TEXT NOT NULL,excerpt TEXT NOT NULL,seed INTEGER NOT NULL)");
  db.execSQL("CREATE TABLE IF NOT EXISTS follow_update(kind INTEGER,source TEXT,note INTEGER,PRIMARY KEY(kind,source,note)) WITHOUT ROWID");
  db.execSQL("CREATE INDEX IF NOT EXISTS update_note ON follow_update(note)");
  long epoch=settings.getLong("dotsEpoch",0);
  if(!dotsEnabled()||epoch!=settings.getLong(key+"dotsEpoch",0)){
   clearDots();
  }
  db.execSQL("CREATE TABLE IF NOT EXISTS follow_tag(tag TEXT PRIMARY KEY)");
  db.execSQL("CREATE TABLE IF NOT EXISTS follow_branch(tag TEXT PRIMARY KEY)");
  db.execSQL("CREATE TABLE IF NOT EXISTS follow(folder TEXT PRIMARY KEY)");
  db.execSQL("CREATE TABLE IF NOT EXISTS appearance_cache(id INTEGER PRIMARY KEY,stamp TEXT,profile TEXT,saved INTEGER)");
  db.execSQL("CREATE TABLE IF NOT EXISTS meta(last INTEGER)");
  db.execSQL("CREATE TABLE IF NOT EXISTS bookmark(path TEXT,dir INTEGER,PRIMARY KEY(path,dir))");
  db.execSQL("CREATE TABLE IF NOT EXISTS excluded(path TEXT PRIMARY KEY)");
  db.execSQL("CREATE TABLE IF NOT EXISTS directory(path TEXT PRIMARY KEY)");
  try(Cursor c1=db.rawQuery("SELECT path FROM excluded",null)){
   while(c1.moveToNext())excluded.add(c1.getString(0));
  }
  synchronized(lock){
   if(db.getVersion()<2){
    db.beginTransactionNonExclusive();
    try{
     db.execSQL("ALTER TABLE item ADD COLUMN samples TEXT");
     db.execSQL("ALTER TABLE item ADD COLUMN hidden INTEGER NOT NULL DEFAULT 0");
     db.execSQL("ALTER TABLE image ADD COLUMN hidden INTEGER NOT NULL DEFAULT 0");
     db.execSQL("DELETE FROM meta");db.setVersion(2);db.setTransactionSuccessful();
    }finally{db.endTransaction();}
   }
  }
  db.execSQL("CREATE TABLE IF NOT EXISTS note_tag(tag TEXT,note INTEGER,PRIMARY KEY(tag,note)) WITHOUT ROWID");
  db.execSQL("CREATE INDEX IF NOT EXISTS note_tags ON note_tag(note)");
  synchronized(lock){
   if(db.getVersion()<3){
    db.beginTransactionNonExclusive();
    try{
     db.execSQL("ALTER TABLE item ADD COLUMN tagged INTEGER DEFAULT 0");
     db.execSQL("DELETE FROM meta");db.setVersion(3);db.setTransactionSuccessful();
    }finally{db.endTransaction();}
   }
  }
  synchronized(lock){
   if(db.getVersion()<4){
    db.beginTransactionNonExclusive();
    try{db.execSQL("DELETE FROM meta");db.setVersion(4);db.setTransactionSuccessful();}
    finally{db.endTransaction();}
   }
  }
  db.execSQL("CREATE TABLE IF NOT EXISTS folder_stats(path TEXT PRIMARY KEY,notes INTEGER,pictures INTEGER) WITHOUT ROWID");
  synchronized(lock){
   if(db.getVersion()<5){
    db.beginTransactionNonExclusive();
    try{
     db.execSQL("UPDATE image SET hidden=0 WHERE hidden<>0");
     db.execSQL("DELETE FROM meta");db.setVersion(5);db.setTransactionSuccessful();
    }finally{db.endTransaction();}
   }
  }
  synchronized(lock){
   db.beginTransactionNonExclusive();
   try{
    db.execSQL("CREATE TABLE IF NOT EXISTS annotation(cid INTEGER PRIMARY KEY AUTOINCREMENT,note INTEGER NOT NULL,body TEXT NOT NULL,created INTEGER NOT NULL,edited INTEGER DEFAULT 0)");
    db.execSQL("CREATE INDEX IF NOT EXISTS annotation_note ON annotation(note,cid)");
    if(db.getVersion()<6){
     db.execSQL("INSERT INTO annotation(note,body,created) SELECT id,comment,0 FROM item WHERE trim(comment)<>'' ORDER BY review,id");
     db.execSQL("UPDATE item SET comment='' WHERE comment<>''");
     db.setVersion(6);
    }
    db.setTransactionSuccessful();
   }finally{db.endTransaction();}
  }
  db.execSQL("CREATE INDEX IF NOT EXISTS follow_recent ON item((CASE WHEN instr(path,'/')=0 THEN '/' ELSE folder END),mtime DESC,id DESC)");
  if(db.getVersion()==6){
   db.beginTransaction();
   try{
    db.execSQL("INSERT OR IGNORE INTO follow SELECT '/' FROM follow WHERE folder=? AND EXISTS(SELECT 1 FROM item WHERE folder=? AND instr(path,'/')=0)",new Object[]{name,name});
    db.execSQL("DELETE FROM follow WHERE folder=? AND EXISTS(SELECT 1 FROM follow WHERE folder='/') AND NOT EXISTS(SELECT 1 FROM item WHERE folder=? AND instr(path,'/')>0)",new Object[]{name,name});
    db.setVersion(7);db.setTransactionSuccessful();
   }finally{db.endTransaction();}
  }
  db.execSQL("CREATE TABLE IF NOT EXISTS cover_phrase(note INTEGER,fp INTEGER,PRIMARY KEY(note,fp)) WITHOUT ROWID");
  db.execSQL("CREATE INDEX IF NOT EXISTS phrase_lookup ON cover_phrase(fp,note)");
  db.execSQL("CREATE TABLE IF NOT EXISTS phrase_pending(note INTEGER PRIMARY KEY)");
  if(db.getVersion()<8){
   db.beginTransaction();
   try{
    try(Cursor schema=db.rawQuery("SELECT * FROM note_cover LIMIT 0",null)){
     if(schema.getColumnIndex("manual")<0){
      db.execSQL("ALTER TABLE note_cover ADD COLUMN manual INTEGER DEFAULT 0");
      db.execSQL("ALTER TABLE note_cover ADD COLUMN start_offset INTEGER DEFAULT -1");
      db.execSQL("ALTER TABLE note_cover ADD COLUMN end_offset INTEGER DEFAULT -1");
     }
    }
    db.execSQL("INSERT OR IGNORE INTO phrase_pending SELECT id FROM item WHERE samples IS NOT NULL");
    db.setVersion(8);db.setTransactionSuccessful();
   }finally{db.endTransaction();}
  }
  migratePersonal();
  if(db.getVersion()<10){
   db.beginTransactionNonExclusive();
   try{
    try(Cursor columns=db.rawQuery("SELECT * FROM annotation LIMIT 0",null)){
     if(columns.getColumnIndex("thread")<0){
      db.execSQL("ALTER TABLE annotation ADD COLUMN thread INTEGER NOT NULL DEFAULT 0");
      db.execSQL("ALTER TABLE annotation ADD COLUMN parent INTEGER NOT NULL DEFAULT 0");
     }
    }
    db.execSQL("CREATE INDEX IF NOT EXISTS annotation_thread ON annotation(note,thread,cid)");
    db.setVersion(10);db.setTransactionSuccessful();
   }finally{db.endTransaction();}
  }
  // Pending arrivals survive an interrupted inventory. A single upgrade pass also
  // considers pairs that older versions have already split into two rows.
  db.execSQL("CREATE TABLE IF NOT EXISTS rename_pending(note INTEGER PRIMARY KEY,fresh INTEGER NOT NULL)");
  try(Cursor columns=db.rawQuery("SELECT * FROM item LIMIT 0",null)){
   if(columns.getColumnIndex("btime")<0)db.execSQL("ALTER TABLE item ADD COLUMN btime INTEGER");
   if(columns.getColumnIndex("first_day")<0)db.execSQL("ALTER TABLE item ADD COLUMN first_day INTEGER");
   if(columns.getColumnIndex("birth")<0)db.execSQL("ALTER TABLE item ADD COLUMN birth INTEGER");
   if(columns.getColumnIndex("album")<0)db.execSQL("ALTER TABLE item ADD COLUMN album INTEGER");
   if(columns.getColumnIndex("body_key")<0){
    db.beginTransactionNonExclusive();
    try{
     db.execSQL("ALTER TABLE item ADD COLUMN body_key BLOB");
     db.execSQL("INSERT OR IGNORE INTO rename_pending SELECT id,0 FROM item WHERE hidden=0 AND miss=0");
     db.setTransactionSuccessful();
    }finally{db.endTransaction();}
   }
  }
  // Keep properties out of item.* (feed, covers and exports). NULL is an
  // unfinished upgrade, no row means the note has no front matter.
  if(DatabaseUtils.longForQuery(db,"SELECT count(*) FROM sqlite_master WHERE name='note_property'",null)==0){
   db.beginTransactionNonExclusive();
   try{
    db.execSQL("CREATE TABLE IF NOT EXISTS note_property(note INTEGER PRIMARY KEY,fields TEXT)");
    db.execSQL("CREATE INDEX IF NOT EXISTS property_pending ON note_property(note) WHERE fields IS NULL");
    db.execSQL("CREATE TRIGGER IF NOT EXISTS property_drop AFTER DELETE ON item BEGIN DELETE FROM note_property WHERE note=old.id; END");
    db.execSQL("INSERT OR IGNORE INTO note_property(note) SELECT id FROM item");
    db.setTransactionSuccessful();
   }finally{db.endTransaction();}
  }
  last=DatabaseUtils.longForQuery(db,"SELECT coalesce(max(last),0) FROM meta",null);
 }
 // cid=0 is a note. Annotation IDs are positive and stable across edits.
 void migratePersonal(){
  if(db.getVersion()>=9)return;
  db.beginTransaction();
  try{
   db.execSQL("CREATE TABLE IF NOT EXISTS reaction(seq INTEGER PRIMARY KEY AUTOINCREMENT,note INTEGER NOT NULL,cid INTEGER NOT NULL,UNIQUE(note,cid))");
   db.execSQL("CREATE TABLE IF NOT EXISTS shelf(gid INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL UNIQUE COLLATE NOCASE)");
   db.execSQL("CREATE TABLE IF NOT EXISTS filing(note INTEGER PRIMARY KEY,gid INTEGER NOT NULL)");
   db.execSQL("CREATE INDEX IF NOT EXISTS filing_group ON filing(gid)");
   db.execSQL("INSERT OR IGNORE INTO reaction(note,cid) SELECT id,0 FROM item WHERE liked=1 ORDER BY id DESC");
   db.execSQL("CREATE TRIGGER IF NOT EXISTS like_new AFTER INSERT ON item WHEN NEW.liked=1 BEGIN INSERT OR IGNORE INTO reaction(note,cid) VALUES(NEW.id,0); END");
   db.execSQL("CREATE TRIGGER IF NOT EXISTS like_change AFTER UPDATE OF liked ON item WHEN OLD.liked<>NEW.liked BEGIN DELETE FROM reaction WHERE note=NEW.id AND cid=0; INSERT INTO reaction(note,cid) SELECT NEW.id,0 WHERE NEW.liked=1; END");
   db.execSQL("CREATE TRIGGER IF NOT EXISTS unlike_deleted AFTER DELETE ON annotation BEGIN DELETE FROM reaction WHERE note=OLD.note AND cid=OLD.cid; END");
   db.execSQL("CREATE TRIGGER IF NOT EXISTS clear_personal AFTER DELETE ON item BEGIN DELETE FROM reaction WHERE note=OLD.id; DELETE FROM filing WHERE note=OLD.id; END");
   db.execSQL("CREATE TRIGGER IF NOT EXISTS unfile AFTER DELETE ON shelf BEGIN DELETE FROM filing WHERE gid=OLD.gid; END");
   db.setVersion(9);db.setTransactionSuccessful();
  }finally{db.endTransaction();}
 }
 static class Shelf{
  final long id;final String name;long count;
  Shelf(long id,String name){this.id=id;this.name=name;}
 }
 // The picker can display names immediately. Count snapshots are immutable once published.
 volatile List<Shelf> shelfNames;
 volatile List<Shelf> shelfCounts;
 volatile long countedRevision=-1;
 List<Shelf> cachedShelves(){
  List<Shelf> cached=shelfCounts;
  return countedRevision==notesRevision?cached:null;
 }
 List<Shelf> readShelfNames(){
  List<Shelf> result=shelfNames;
  if(result!=null)return result;
  result=new ArrayList<>();result.add(new Shelf(-1,"全部"));result.add(new Shelf(0,"未分组"));
  try(Cursor c=db.rawQuery("SELECT gid,name FROM shelf ORDER BY gid",null)){
   while(c.moveToNext())result.add(new Shelf(c.getLong(0),c.getString(1)));
  }
  return shelfNames=Collections.unmodifiableList(result);
 }
 List<Shelf> shelves(){
  long revision=notesRevision;
  List<Shelf> cached=cachedShelves();if(cached!=null)return cached;
  Map<Long,Shelf> groups=new LinkedHashMap<>();
  for(Shelf g:readShelfNames())groups.put(g.id,new Shelf(g.id,g.name));
  try(Cursor c=db.rawQuery("SELECT coalesce(f.gid,0),count(*) FROM item i LEFT JOIN filing f ON f.note=i.id WHERE i.saved>0 AND "+VISIBLE+" GROUP BY 1",null)){
   while(c.moveToNext()){
    long count=c.getLong(1);groups.get(-1L).count+=count;
    Shelf group=groups.get(c.getLong(0));if(group!=null)group.count=count;
   }
  }
  shelfCounts=Collections.unmodifiableList(new ArrayList<>(groups.values()));
  countedRevision=revision;return shelfCounts;
 }
 long renameGroup(long id,String value){
  String name=value.trim();
  if(name.isEmpty()||name.equals("未分组")||name.equals("全部"))throw new IllegalArgumentException();
  ContentValues values=new ContentValues();values.put("name",name);
  if(id==0)id=db.insertOrThrow("shelf",null,values);
  else if(db.update("shelf",values,"gid=?",new String[]{""+id})!=1)throw new IllegalStateException();
  shelfNames=shelfCounts=null;return id;
 }
 void deleteGroup(long id){db.delete("shelf","gid=?",new String[]{""+id});shelfNames=shelfCounts=null;}
 long groupOf(long id){
  return DatabaseUtils.longForQuery(db,"SELECT coalesce((SELECT gid FROM filing WHERE note=?),0)",new String[]{""+id});
 }
 void fileNote(long note,long group){
  db.beginTransaction();
  try{
   if(group>0&&DatabaseUtils.longForQuery(db,"SELECT count(*) FROM shelf WHERE gid=?",new String[]{""+group})==0)throw new IllegalArgumentException();
   db.execSQL("UPDATE item SET saved=CASE WHEN ?<0 THEN 0 WHEN saved>0 THEN saved ELSE ? END WHERE id=?",new Object[]{group,System.currentTimeMillis(),note});
   db.execSQL("DELETE FROM filing WHERE note=?",new Object[]{note});
   if(group>0)db.execSQL("INSERT INTO filing SELECT id,? FROM item WHERE id=?",new Object[]{group,note});
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
  shelfCounts=null;
 }
 List<Row> savedNotes(long group,int limit){
  String scope=group<0?"":group==0?" AND id NOT IN (SELECT note FROM filing)":" AND id IN (SELECT note FROM filing WHERE gid="+group+")";
  List<Row> rows=query("saved>0"+scope+" ORDER BY saved DESC,id DESC LIMIT "+limit);
  if(group>=0){for(Row r:rows)r.shelf=group;}
  else if(!rows.isEmpty()){
   Map<Long,Row> lookup=new HashMap<>();
   for(Row r:rows){r.shelf=0;lookup.put(r.id,r);}
   try(Cursor c=db.rawQuery("SELECT note,gid FROM filing WHERE note IN ("+android.text.TextUtils.join(",",lookup.keySet())+")",null)){
    while(c.moveToNext())lookup.get(c.getLong(0)).shelf=c.getLong(1);
   }
  }
  return rows;
 }
 void likeComment(Comment c,boolean on){
  if(on)db.execSQL("INSERT OR IGNORE INTO reaction(note,cid) SELECT note,cid FROM annotation WHERE note=? AND cid=?",new Object[]{c.row.id,c.id});
  else db.execSQL("DELETE FROM reaction WHERE note=? AND cid=? AND cid>0",new Object[]{c.row.id,c.id});
 }
 List<Comment> likes(int filter,int take){
  List<Comment> result=new ArrayList<>();
  String type=filter==1?" AND r.cid=0":filter==2?" AND r.cid>0":"";
  String sql="SELECT i.*,a.thread,a.parent,1,r.cid,a.body,a.created,a.edited FROM reaction r JOIN item i ON i.id=r.note LEFT JOIN annotation a ON a.cid=r.cid AND a.note=i.id WHERE "+VISIBLE+type+" ORDER BY r.seq DESC LIMIT "+take;
  try(Cursor c=db.rawQuery(sql,null)){while(c.moveToNext())result.add(new Comment(c));}
  return result;
 }
 static final String VISIBLE="i.hidden=0 AND i.miss<2";
 static final String FROM_COMMENTS=" FROM annotation a JOIN item i ON i.id=a.note WHERE "+VISIBLE;
 static final String COMMENT_FIELDS="a.thread,a.parent,EXISTS(SELECT 1 FROM reaction r WHERE r.note=a.note AND r.cid=a.cid),a.cid,a.body,a.created,a.edited";
 static final String COMMENT_QUERY="SELECT i.*,"+COMMENT_FIELDS+FROM_COMMENTS;
 static class Comment{
  boolean liked;final Row row;final long id,created,edited;final String text;
  final long root,parent;
  long latest;int members=1;boolean open;
  final List<Comment> children=new ArrayList<>();
  Comment(Cursor c){this(c,new Row(c));}
  Comment(Cursor c,Row note){
   row=note;int at=c.getColumnCount()-4;liked=c.getInt(at-1)!=0;
   id=c.getLong(at);root=c.getLong(at-3)==0?id:c.getLong(at-3);parent=c.getLong(at-2);text=c.getString(at+1);created=c.getLong(at+2);edited=c.getLong(at+3);
  }
 }
 List<Comment> comments(long note,String q,boolean oldest,int take){return comments(note,q,oldest,take,0,null);}
 List<Comment> comments(long note,String q,boolean oldest,int take,int offset,android.os.CancellationSignal stop){
  List<Comment> out=new ArrayList<>();List<String> args=new ArrayList<>();
  String sql=COMMENT_QUERY;
  if(note!=0){sql+=" AND a.note=?";args.add(""+note);}
  if(!q.isEmpty()){sql+=" AND instr(lower(a.body),lower(?))>0";args.add(q);}
  sql+=" ORDER BY a.cid "+(oldest?"ASC":"DESC")+" LIMIT "+take;
  try(Cursor c=db.rawQuery(sql+" OFFSET "+offset,args.toArray(new String[0]),stop)){while(c.moveToNext())out.add(new Comment(c));}
  return out;
 }
 long commentCount(long note){
  return DatabaseUtils.longForQuery(db,"SELECT count(*)"+FROM_COMMENTS+(note==0?"":" AND a.note=?"),note==0?null:new String[]{""+note});
 }
 long writeComment(long note,long id,String text){
  ContentValues v=new ContentValues();v.put("body",text);
  if(id==0){v.put("created",System.currentTimeMillis());v.put("note",note);return db.insertOrThrow("annotation",null,v);}
  v.put("edited",System.currentTimeMillis());
  if(db.update("annotation",v,"cid=? AND note=?",new String[]{""+id,""+note})!=1)throw new IllegalStateException();
  return id;
 }
 long reply(Comment parent,String text){
  ContentValues values=new ContentValues();
  values.put("note",parent.row.id);values.put("body",text);values.put("created",System.currentTimeMillis());
  values.put("thread",parent.root);values.put("parent",parent.id);
  db.beginTransactionNonExclusive();
  try{
   if(DatabaseUtils.longForQuery(db,"SELECT count(*) FROM annotation WHERE note=? AND cid=?",new String[]{""+parent.row.id,""+parent.id})==0)throw new IllegalStateException();
   long id=db.insertOrThrow("annotation",null,values);db.setTransactionSuccessful();return id;
  }finally{db.endTransaction();}
 }
 static final String THREAD="coalesce(nullif(thread,0),cid)";
 static final String MEMBERS="note=? AND (cid=? OR thread=?)";
 String[] members(Comment c){return new String[]{""+c.row.id,""+c.root,""+c.root};}
 int groupCount(Comment c){return (int)DatabaseUtils.longForQuery(db,"SELECT count(*) FROM annotation WHERE "+MEMBERS,members(c));}
 void deleteGroup(Comment c){db.delete("annotation",MEMBERS,members(c));}
 String merged(Comment c){
  StringBuilder out=new StringBuilder();
  try(Cursor cur=db.rawQuery("SELECT body FROM annotation WHERE "+MEMBERS+" ORDER BY cid",members(c))){
   while(cur.moveToNext()){
    if(out.length()>0)out.append("\n\n");
    out.append(cur.getString(0));
    if(out.length()>180000)throw new IllegalStateException("clipboard");
   }
  }
  return out.toString();
 }
 // The first surviving member represents a thread even after root-only deletion.
 List<Comment> threads(long note,boolean asc,int take,long focus,Set<Long> expanded){
  List<Comment> rows=new ArrayList<>();
  String filter=note==0?"":" AND a.note="+note;
  String groups="SELECT min(cid) AS head,max(cid) AS lastid,max(created) AS latest,count(*) AS members"+FROM_COMMENTS+filter+
    " GROUP BY "+THREAD;
  long focusRoot=focus==0?0:DatabaseUtils.longForQuery(db,"SELECT ifnull((SELECT "+THREAD+" FROM annotation WHERE cid=? AND note=?),0)",new String[]{""+focus,""+note});
  String order=asc?" ASC":" DESC";
  String ordered=groups+" ORDER BY lastid"+order+" LIMIT "+take;
  if(focusRoot!=0)ordered="SELECT * FROM ("+ordered+") UNION "+groups+" HAVING "+THREAD+"="+focusRoot;
  String sql="SELECT i.*,g.latest,g.members,"+COMMENT_FIELDS+" FROM ("+ordered+") g JOIN annotation a ON a.cid=g.head JOIN item i ON i.id=a.note ORDER BY g.lastid"+order;
  try(Cursor cur=db.rawQuery(sql,null)){
   while(cur.moveToNext()){
    Comment c=new Comment(cur);c.latest=cur.getLong(cur.getColumnIndexOrThrow("latest"));c.members=cur.getInt(cur.getColumnIndexOrThrow("members"));
    if(note!=0&&c.members>1){
     c.open=expanded.contains(c.root)||focusRoot==c.root&&focus!=c.id;
     try(Cursor replies=db.rawQuery("SELECT "+COMMENT_FIELDS+" FROM annotation a WHERE a.note=? AND a.thread=? AND a.cid>? ORDER BY a.cid"+(c.open?"":" LIMIT 1"),
      new String[]{""+note,""+c.root,""+c.id})){
      while(replies.moveToNext())c.children.add(new Comment(replies,c.row));
     }
    }
    rows.add(c);
   }
  }
  return rows;
 }
 void removeComment(Comment c){db.delete("annotation","cid=? AND note=?",new String[]{""+c.id,""+c.row.id});}
 static final String FOLDER_KEY="(CASE WHEN instr(path,'/')=0 THEN '/' ELSE folder END)";
 boolean followsTag(String tag){return DatabaseUtils.longForQuery(db,"SELECT count(*) FROM follow_tag WHERE tag=?",new String[]{tag})>0;}
 static final String TAG_TREE="id IN (SELECT note FROM note_tag WHERE tag=? OR (tag>=?||'/' AND tag<?||'0'))";
 static final String CHILD_TAG="t.tag>=b.tag||'/' AND t.tag<b.tag||'0'";
 static final String FOLLOW_TAGS="SELECT tag,note FROM note_tag WHERE tag IN (SELECT tag FROM follow_tag)"+
   " UNION ALL SELECT b.tag,t.note FROM follow_branch b CROSS JOIN note_tag t WHERE "+CHILD_TAG;
 boolean followsBranch(String tag){return DatabaseUtils.longForQuery(db,"SELECT count(*) FROM follow_branch WHERE tag=?",new String[]{tag})>0;}
 void setFollowTag(String tag,boolean on){setFollowTag(tag,on,false);}
 void setFollowTag(String tag,boolean on,boolean branch){
  db.beginTransaction();
  try{
   db.execSQL(on?"INSERT OR IGNORE INTO follow_tag VALUES(?)":"DELETE FROM follow_tag WHERE tag=?",new Object[]{tag});
   if(!on||branch)db.execSQL(on?"INSERT OR IGNORE INTO follow_branch VALUES(?)":"DELETE FROM follow_branch WHERE tag=?",new Object[]{tag});
   if(!on)clearDot(true,tag);
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
 }
 Map<String,Integer> tagCounts(boolean only){
  Map<String,Integer> out=new LinkedHashMap<>();
  String sql="SELECT t.tag,"+(only?"count(DISTINCT t.note)":"count(*)")+" FROM "+(only?"("+FOLLOW_TAGS+")":"note_tag")+
    " t JOIN item i ON i.id=t.note WHERE "+VISIBLE+" GROUP BY t.tag ORDER BY 2 DESC,1";
  try(Cursor c=db.rawQuery(sql,null)){while(c.moveToNext())out.put(c.getString(0),c.getInt(1));}
  return out;
 }
 void setFollow(String key,boolean on){
  db.execSQL(on?"INSERT OR IGNORE INTO follow VALUES(?)":"DELETE FROM follow WHERE folder=?",new Object[]{key});
  if(!on)clearDot(false,key);
 }
 static final String FOLLOW_MATCH="((f.folder='/' AND instr(i.path,'/')=0) OR (f.folder<>'/' AND i.path>=f.folder||'/' AND i.path<f.folder||'0'))";
 // Separate the loose-file branch to keep the indexed path range usable.
 static final String FOLLOW_RANGE=" FROM follow f CROSS JOIN item i WHERE f.folder<>'/' AND i.path>=f.folder||'/' AND i.path<f.folder||'0'";
 static final String FOLLOW_LOOSE=" FROM follow f CROSS JOIN item i WHERE f.folder='/' AND (CASE WHEN instr(i.path,'/')=0 THEN '/' ELSE i.folder END)='/'";
 static final String FOLLOWED_IDS="SELECT i.id"+FOLLOW_RANGE+" UNION ALL SELECT i.id"+FOLLOW_LOOSE;
 static final String DIR_MATCH="(path>=?||'/' AND path<?||'0')";
 Map<String,Integer> followChoices(){
  Map<String,Integer> all=folders();
  int loose=(int)DatabaseUtils.longForQuery(db,"SELECT count(*) FROM item i WHERE "+VISIBLE+" AND instr(path,'/')=0",null);
  if(loose>0)all.put("/",loose);
  return all;
 }
 Map<String,Integer> follows(){
  Map<String,Integer> all=new TreeMap<>();
  String suffix=" AND "+VISIBLE+" GROUP BY f.folder";
  String sql="SELECT f.folder,count(*)"+FOLLOW_RANGE+suffix+" UNION ALL SELECT f.folder,count(*)"+FOLLOW_LOOSE+suffix;
  try(Cursor c=db.rawQuery(sql,null)){
   while(c.moveToNext())all.put(c.getString(0),c.getInt(1));
  }return all;
 }
 Map<String,Integer> directories(boolean followedOnly){
  Map<String,Integer> result=new LinkedHashMap<>();
  try(Cursor c=db.rawQuery("SELECT "+FOLDER_KEY+" AS dir,count(*) FROM item i WHERE "+VISIBLE+(followedOnly?" AND "+FOLDER_KEY+" IN (SELECT folder FROM follow)":"")+" GROUP BY dir ORDER BY dir",null)){
   while(c.moveToNext())result.put(c.getString(0),c.getInt(1));
  }return result;
 }
 long[] totals(){
  long[] out=new long[5];
  try(Cursor c=db.rawQuery("SELECT count(*),sum(liked=1),sum(saved>0),sum(review>0) FROM item WHERE hidden=0 AND miss<2",null)){
   if(c.moveToFirst())for(int i=0;i<4;i++)out[i]=c.getLong(i);
  }
  out[1]+=DatabaseUtils.longForQuery(db,"SELECT count(*) FROM reaction r JOIN item i ON i.id=r.note WHERE r.cid>0 AND "+VISIBLE,null);
  out[4]=DatabaseUtils.longForQuery(db,"SELECT count(*) FROM item WHERE hidden=0 AND miss<2 AND "+BOOKS,null);
  return out;
 }
 static final String QUICK="(instr(lower(title),lower(?))>0 OR instr(lower(summary),lower(?))>0 OR instr(lower(path),lower(?))>0 OR id IN (SELECT note FROM note_tag WHERE tag=?) OR id IN (SELECT note FROM note_property WHERE instr(lower(fields),lower(?))>0))";
 List<Row> find(String q,boolean reverse,int limit){return find(q,reverse,limit,0,null);}
 List<Row> find(String q,boolean reverse,int limit,int offset,android.os.CancellationSignal stop){
  List<Row> out=new ArrayList<>();
  String sql="SELECT item.*,(SELECT fields FROM note_property WHERE note=item.id) FROM item WHERE hidden=0 AND miss<2 AND "+QUICK+" ORDER BY mtime "+(reverse?"ASC":"DESC")+",id LIMIT "+limit+" OFFSET "+offset;
  try(Cursor c=db.rawQuery(sql,new String[]{q,q,q,q.toLowerCase(Locale.ROOT),q},stop)){
   String needle=q.toLowerCase(Locale.ROOT);
   while(c.moveToNext()){
    Row row=new Row(c);
    String fields=c.getString(c.getColumnCount()-1);
    if(fields!=null&&!needle.isEmpty()){
     for(String line:fields.split("\n"))if(line.toLowerCase(Locale.ROOT).contains(needle)){
      row.propertyHit=line;break;
     }
    }
    out.add(row);
   }
  }
  return out;
 }
 Uri uri(String doc){return DocumentsContract.buildDocumentUriUsingTree(tree,doc);}
 String read(String doc,int limit)throws IOException{return Notes.body(raw(doc,limit));}
 String raw(String doc,int limit)throws IOException{return raw(doc,limit,null);}
 long boardBirth(String doc){
  return FileBirth.document(this,doc);
 }
 String raw(String doc,int limit,ContentValues metadata)throws IOException{
  InputStream stream=FileBirth.indexed(this,doc,metadata);
  if(stream==null)throw new IOException("No document stream");
  try(Reader in=new InputStreamReader(stream,StandardCharsets.UTF_8)){
   char[] buf=new char[4096];StringBuilder b=new StringBuilder();
   while(b.length()<limit){
    int n=in.read(buf,0,Math.min(limit-b.length(),buf.length));
    if(n<0)break;
    b.append(buf,0,n);
   }
   return b.toString();
  }
 }
 // Positional reads avoid loading entire long notes. Pipes fall back to the preview.
 String sample(String doc,String preview,long bytes,Notes.Templates rules){
  if(preview.length()>=130000&&bytes>131072){
   try(InputStream stream=cr.openInputStream(uri(doc))){
    if(stream instanceof FileInputStream){
     java.nio.channels.FileChannel f=((FileInputStream)stream).getChannel();
     if(f.size()==bytes){
      java.nio.ByteBuffer buf=java.nio.ByteBuffer.allocate(8192);
      long offset=(long)(rand.nextDouble()*(bytes-buf.capacity()));
      if(f.read(buf,offset)>0){
       buf.flip();
       String part=StandardCharsets.UTF_8.decode(buf).toString().replace("\ufffd","");
       String found=Notes.excerptsBody(part,rand,rules);
       if(!found.isEmpty())return found;
      }
     }
    }
   }catch(IOException|RuntimeException ignored){}
  }
  return Notes.excerptsBody(preview,rand,rules);
 }
 // One indexed read for a page. Do not copy attachment or font bytes into SQLite.
 void loadCovers(Collection<Row> rows){
  Map<Long,Row> lookup=new HashMap<>();
  StringBuilder ids=new StringBuilder();
  for(Row r:rows)if(r.cover==null){
   if(ids.length()>0)ids.append(',');
   ids.append(r.id);lookup.put(r.id,r);
  }
  if(ids.length()==0)return;
  try(Cursor c=db.rawQuery("SELECT note,style,excerpt,seed,manual,start_offset,end_offset FROM note_cover WHERE note IN ("+ids+")",null)){
   while(c.moveToNext()){
    Row r=lookup.get(c.getLong(0));r.priorSeed=-1;r.lockedStyle=c.getString(1);r.excerpt=c.getString(2);r.coverSeed=c.getLong(3);r.manual=c.getInt(4)!=0;r.start=c.getInt(5);r.end=c.getInt(6);
   }
  }
 }
 // One eligibility check per draw. Keep the prior pin until the new card is actually shown.
 void markForReroll(List<Row> rows,long seed){
  Map<Long,Row> byId=new HashMap<>();
  for(Row r:rows)if(r.cover==null&&!r.manual&&r.lockedStyle!=null&&r.coverSeed!=seed)byId.put(r.id,r);
  if(byId.isEmpty())return;
  String sql="SELECT i.id FROM item i WHERE i.id IN ("+android.text.TextUtils.join(",",byId.keySet())+") AND "+UNTOUCHED;
  try(Cursor c=db.rawQuery(sql,null)){
   while(c.moveToNext()){
    Row r=byId.get(c.getLong(0));r.priorSeed=r.coverSeed;
   }
  }
 }
 void repin(Row r,String json,String text,long seed){
  db.execSQL("UPDATE note_cover SET style=?,excerpt=?,seed=? WHERE note=? AND manual=0 AND seed=? AND EXISTS(SELECT 1 FROM item i WHERE i.id=? AND "+UNTOUCHED+")",
   new Object[]{json,text,seed,r.id,r.priorSeed,r.id});
 }
 void pin(long note,String style,String excerpt,long seed,boolean edit){
  if(edit)saveCover(note,style,excerpt,seed,true,-1,-1);
  else db.execSQL("INSERT OR IGNORE INTO note_cover(note,style,excerpt,seed) VALUES(?,?,?,?)",new Object[]{note,style,excerpt,seed});
 }
 void saveCover(long note,String style,String excerpt,long seed,boolean manual,int start,int end){
  db.execSQL("INSERT OR REPLACE INTO note_cover(note,style,excerpt,seed,manual,start_offset,end_offset) VALUES(?,?,?,?,?,?,?)",new Object[]{note,style,excerpt,seed,manual?1:0,start,end});
 }
 void indexPhrases(long id,String samples){
  db.execSQL("DELETE FROM cover_phrase WHERE note=?",new Object[]{id});
  db.execSQL("DELETE FROM phrase_pending WHERE note=?",new Object[]{id});
  if(samples==null)return;
  HashSet<Integer> keys=new HashSet<>();
  for(String raw:samples.split("\n")){
   String k=Notes.fingerprint(raw);
   if(k.length()>=5)keys.add(k.hashCode());
  }
  for(int k:keys)db.execSQL("INSERT INTO cover_phrase VALUES(?,?)",new Object[]{id,k});
 }
 void backfillPhrases() throws InterruptedException{
  while(true){
   check();
   db.beginTransactionNonExclusive();
   try{
    Map<Long,String> batch=new LinkedHashMap<>();
    try(Cursor c=db.rawQuery("SELECT p.note,i.samples FROM phrase_pending p LEFT JOIN item i ON i.id=p.note LIMIT 64",null)){
     while(c.moveToNext())batch.put(c.getLong(0),c.getString(1));
    }
    if(batch.isEmpty())return;
    for(Map.Entry<Long,String> e:batch.entrySet())indexPhrases(e.getKey(),e.getValue());
    db.setTransactionSuccessful();
   }finally{db.endTransaction();}
  }
 }
 Set<Integer> repeated(Collection<String> keys){
  Set<Integer> result=new HashSet<>();
  StringBuilder ids=new StringBuilder();
  for(String k:keys)if(k.length()>=5){if(ids.length()>0)ids.append(',');ids.append(k.hashCode());}
  if(ids.length()>0)try(Cursor c=db.rawQuery("SELECT p.fp FROM cover_phrase p JOIN item i ON i.id=p.note WHERE p.fp IN ("+ids+") AND "+VISIBLE+" GROUP BY p.fp HAVING count(*)>=3",null)){
   while(c.moveToNext())result.add(c.getInt(0));
  }
  return result;
 }
 static class Row{
  volatile long shelf=-1;
  String lockedStyle;
  long priorSeed=-1;boolean manual;int start=-1,end=-1;long coverSeed=-1;long id,mtime,reviewTime,savedTime;String createdDate="",samples,excerpt,propertyHit;String doc,path,folder,title,summary,cover,comment; boolean liked,saved;
  // Annual-only Canvas projection. Negative keys cannot alias a Markdown row.
  Row(long boardId,String name,long modified){
   id=boardId;path=name;mtime=modified;folder=dir();title=cardTitle();
  }
  boolean board(){return id<0;}
  Row(Cursor c){
   id=c.getLong(0);doc=c.getString(1);path=c.getString(2);folder=c.isNull(3)?dir():c.getString(3);title=Notes.title(c.getString(4),path);summary=c.getString(5);cover=c.getString(6);mtime=c.getLong(7);liked=c.getInt(10)!=0;saved=c.getLong(11)!=0;comment=c.getString(12);reviewTime=c.getLong(13);samples=c.getString(14);savedTime=c.getLong(11);
  }
  // Keep indexed H1 for search. The displayed title always follows the file.
  String cardTitle(){return board()?path.substring(path.lastIndexOf('/')+1,path.length()-7):Notes.title(null,path);}
  String dir(){int i=path==null?-1:path.lastIndexOf('/');return i<0?"":path.substring(0,i);}
 }
 long count(){return DatabaseUtils.longForQuery(db,"SELECT count(*) FROM item WHERE hidden=0 AND miss<2",null);}
 List<Row> query(String where,String...args){
  return page(false,where,args);
 }
 List<Row> page(boolean topic,String where,String...args){
  String sql=topic?"SELECT item.* FROM note_tag t CROSS JOIN item ON item.id=t.note WHERE hidden=0 AND miss<2 AND ":"SELECT * FROM item WHERE hidden=0 AND miss<2 AND ";
  ArrayList<Row>a=new ArrayList<>();
  try(Cursor c=db.rawQuery(sql+where,args)){
   while(c.moveToNext())a.add(new Row(c));
  }
  return a;
 }
 Map<String,Integer> folders(){
  Map<String,Integer> result=new TreeMap<>();
  try(Cursor c=db.rawQuery("SELECT folder,count(*) FROM item WHERE hidden=0 AND miss<2 AND instr(path,'/')>0 GROUP BY folder",null)){
   while(c.moveToNext()){
    String d=c.getString(0);int num=c.getInt(1);
    while(true){
     result.put(d,result.getOrDefault(d,0)+num);
     int at=d.lastIndexOf('/');if(at<0)break;d=d.substring(0,at);
    }
   }
  }
  return result;
 }
 static final int TAGS=1,FOLDERS=2,BOTH=TAGS|FOLDERS;
 final String topicKey;
 int topicSources(){
  int flags=settings.getInt(topicKey,TAGS)&BOTH;
  return flags==0?TAGS:flags;
 }
 void setTopicSources(int flags){
  if(flags<1||flags>BOTH)throw new IllegalArgumentException("Invalid topic sources");
  settings.edit().putInt(topicKey,flags).apply();
 }
 static final int MAX_DEPTH=99;
 int minDepth(int source){
  return Math.max(1,Math.min(MAX_DEPTH,settings.getInt(topicKey+"-depth-"+source,1)));
 }
 void setDepth(int source,int depth){
  if((source!=TAGS&&source!=FOLDERS)||depth<1||depth>MAX_DEPTH)throw new IllegalArgumentException();
  settings.edit().putInt(topicKey+"-depth-"+source,depth).apply();
 }
 // Zero selects the deepest qualifying topics. -1 counts exact paths only.
 String rankKey(int source){
  if(source!=TAGS&&source!=FOLDERS)throw new IllegalArgumentException();
  return topicKey+(source==TAGS?"-rankDepth":"-folderRankDepth");
 }
 int rankDepth(){return rankDepth(TAGS);}
 int rankDepth(int source){return settings.getInt(rankKey(source),0);}
 void setRankDepth(int n){setRankDepth(TAGS,n);}
 void setRankDepth(int source,int n){
  if(n< -1||n>MAX_DEPTH)throw new IllegalArgumentException();
  settings.edit().putInt(rankKey(source),n).apply();
 }
 enum Heat {
  LOW("低",5,3), STANDARD("标准",3,2), HIGH("高",2,1);
  final String label;final int minimum,gain;
  Heat(String label,int minimum,int gain){this.label=label;this.minimum=minimum;this.gain=gain;}
  String trending(String current,String both){
   String previous="("+both+"-"+current+")";
   return "("+current+">="+minimum+" AND "+current+"-"+previous+">="+gain+" AND 2*"+current+">=3*"+previous+")";
  }
 }
 Heat heat(){
  String value=settings.getString(topicKey+"-heat","");
  for(Heat h:Heat.values())if(h.name().equals(value))return h;
  return Heat.STANDARD;
 }
 void setHeat(Heat h){settings.edit().putString(topicKey+"-heat",h.name()).apply();}
 int topicScope(){return topicSources()|(minDepth(TAGS)<<2)|(minDepth(FOLDERS)<<9)|
   ((rankDepth(TAGS)+1)<<16)|((rankDepth(FOLDERS)+1)<<23)|(heat().ordinal()<<30);}
 // Apply after rolling up folders but before ranking. The synthetic root is level one.
 String depthFilter(){
  int tag=minDepth(TAGS),folder=minDepth(FOLDERS);
  if(tag==1&&folder==1)return "";
  return "(CASE WHEN name='/' THEN 1 ELSE 1+length(name)-length(replace(name,'/','')) END)"+
   ">=(CASE WHEN dir=1 THEN "+folder+" ELSE "+tag+" END)";
 }
 static class Hot {
  final String tag;final int count;final boolean folder;
  final boolean branch;
  Hot(String tag,int count,boolean folder){this(tag,count,folder,folder);}
  Hot(String tag,int count,boolean folder,boolean branch){this.tag=tag;this.count=count;this.folder=folder;this.branch=branch;}
  String title(){return folder?(tag.equals("/")?"根目录":tag):"# "+tag;}
 }
 // Expand distinct directory summaries, not every note. "/" denotes loose vault files.
 static String ancestors(String direct,String rollup){
  return "SELECT * FROM (WITH RECURSIVE direct AS ("+direct+"),"+
   " tree(leaf,parent,tail) AS (SELECT leaf,'',leaf||'/' FROM direct WHERE leaf<>'/'"+
   " UNION ALL SELECT leaf,parent||substr(tail,1,instr(tail,'/')),substr(tail,instr(tail,'/')+1)"+
   " FROM tree WHERE tail<>''),"+
   " paths(leaf,dir) AS (SELECT leaf,substr(parent,1,length(parent)-1) FROM tree WHERE parent<>''"+
   " UNION ALL SELECT '/','/' FROM direct WHERE leaf='/')"+
   " SELECT dir,"+rollup+" FROM paths JOIN direct USING(leaf) GROUP BY dir)";
 }
 // The monthly leaderboard also admits weekly spikes. Use the same timestamp
 // and the same visible rows for both comparisons, including parent folders.
 // Expand only visible, in-window rows. DISTINCT removes duplicate ancestors
 // when the same file has sibling tags or an explicit parent as well.
 static String rankedTags(int days,int depth){
  return "(WITH RECURSIVE tree(tag,tail,note,mtime,lvl) AS ("+
   "SELECT '',t.tag||'/',t.note,i.mtime,0 FROM item i JOIN note_tag t ON t.note=i.id WHERE "+VISIBLE+
   (days>0?" AND i.mtime>?2 AND i.mtime<=?3":"")+
   " UNION ALL SELECT tag||substr(tail,1,instr(tail,'/')),substr(tail,instr(tail,'/')+1),note,mtime,lvl+1"+
   " FROM tree WHERE tail<>''"+(depth>0?" AND lvl<"+depth:"")+
   ") SELECT DISTINCT substr(tag,1,length(tag)-1) AS tag,note,mtime FROM tree WHERE lvl"+
   (depth>0?"="+depth:">=1")+") i";
 }
 static String hotGroup(boolean folder,int days,int depth){
  String weekly=days==30?",sum(CASE WHEN i.mtime>?4 THEN 1 ELSE 0 END) AS wk"+
   ",sum(CASE WHEN i.mtime>?5 THEN 1 ELSE 0 END) AS fortnight":"";
  String counts=(days>0?"sum(CASE WHEN i.mtime>?1 THEN 1 ELSE 0 END)":"count(*)")+
   " AS recent,count(*) AS n,max(i.mtime) AS last_edit"+weekly;
  if(!folder&&depth>=0)return "SELECT i.tag AS name,0 AS dir,"+counts+" FROM "+rankedTags(days,depth)+" GROUP BY 1";
  counts+=" FROM item i"+
   (folder?"":" JOIN note_tag t ON t.note=i.id")+" WHERE "+VISIBLE+
   (days>0?" AND i.mtime>?2 AND i.mtime<=?3":"")+" GROUP BY 1";
  if(!folder)return "SELECT t.tag AS name,0 AS dir,"+counts;
  if(depth<0)return "SELECT "+FOLDER_KEY+" AS name,1 AS dir,"+counts;
  String level=depth==0?"":" WHERE (CASE WHEN dir='/' THEN 1 ELSE 1+length(dir)-length(replace(dir,'/','')) END)="+depth;
  String extra=days==30?",wk,fortnight":"";
  String sums=days==30?",sum(wk) AS wk,sum(fortnight) AS fortnight":"";
  return "SELECT dir AS name,1 AS dir,recent,n,last_edit"+extra+" FROM ("+
   ancestors("SELECT "+FOLDER_KEY+" AS leaf,"+counts,"sum(recent) AS recent,sum(n) AS n,max(last_edit) AS last_edit"+sums)+")"+level;
 }
 List<Hot> hotTopics(long now,int days){
  ArrayList<Hot> result=new ArrayList<>();
  int flags=topicSources();
  long span=days*86400000L;
  int tags=rankDepth(TAGS),folders=rankDepth(FOLDERS);
  String groups=hotGroup(flags==FOLDERS,days,flags==FOLDERS?folders:tags);
  if(flags==BOTH)groups+=" UNION ALL "+hotGroup(true,days,folders);
  String sql="SELECT name,recent,dir,last_edit FROM ("+groups+")";
  String[] args=null;
  if(days>0){
   Heat rule=heat();
   sql+=" WHERE ("+rule.trending("recent","n")+(days==30?" OR "+rule.trending("wk","fortnight"):"")+")";
   args=new String[]{Long.toString(now-span),Long.toString(now-2*span),Long.toString(now)};
   if(days==30){
    args=Arrays.copyOf(args,5);args[3]=Long.toString(now-7*86400000L);args[4]=Long.toString(now-14*86400000L);
   }
  }
  // List visibility preferences must never discard leaderboard candidates.
  // Prune ancestors before the top-ten limit. Folders never suppress tags.
  boolean autoTags=tags==0&&(flags&TAGS)!=0,autoFolders=folders==0&&(flags&FOLDERS)!=0;
  if(autoTags||autoFolders){
   String scope=autoTags&&autoFolders?"":autoFolders?"dir=1 AND ":"dir=0 AND ";
   sql="WITH RECURSIVE eligible AS ("+sql+"), prefixes(kind,path,tail) AS ("+
    "SELECT dir,'',name FROM eligible WHERE "+scope+"name<>'/' AND instr(name,'/')>0 UNION ALL "+
    "SELECT kind,path||substr(tail,1,instr(tail,'/')),substr(tail,instr(tail,'/')+1) FROM prefixes WHERE instr(tail,'/')>0) "+
    "SELECT * FROM eligible WHERE (dir||':'||name) NOT IN (SELECT kind||':'||substr(path,1,length(path)-1) FROM prefixes WHERE path<>'')";
  }
  try(Cursor c=db.rawQuery(sql+" ORDER BY recent DESC,last_edit DESC,name,dir LIMIT 10",args)){
   while(c.moveToNext()){
    boolean folder=c.getInt(2)==1;
    result.add(new Hot(c.getString(0),c.getInt(1),folder,(folder?folders:tags)>=0));
   }
  }
  return result;
 }
 static class Topic extends Hot {
  final String source,cover,searchName;final int folders;
  Topic(Cursor c){
   super(c.getString(0),c.getInt(1),c.getInt(6)==1);
   folders=c.getInt(2);source=c.getString(3);cover=c.getString(4);
   searchName=(folder&&tag.equals("/")?"根目录":tag).toLowerCase(Locale.ROOT);
  }
 }
 static final String TOPICS="SELECT t.tag,count(*),count(DISTINCT n.folder),n.path,n.cover,max(n.cover IS NOT NULL),0 FROM note_tag t JOIN item n ON n.id=t.note WHERE n.hidden=0 AND n.miss<2 GROUP BY t.tag";
 static final String DIR_TOPICS=ancestors(
  "SELECT "+FOLDER_KEY+" AS leaf,count(*) AS amount,i.path,i.cover,max(i.cover IS NOT NULL) AS has_cover FROM item i WHERE "+VISIBLE+" GROUP BY 1",
  "sum(amount),1,path,cover,max(has_cover),1");
 List<Topic> topics(){
  ArrayList<Topic> all=new ArrayList<>();
  int flags=topicSources();
  String sql=flags==TAGS?TOPICS:flags==FOLDERS?DIR_TOPICS:TOPICS+" UNION ALL "+DIR_TOPICS;
  String depth=depthFilter();
  if(!depth.isEmpty())sql="WITH ranked(name,n,folders,path,cover,has_cover,dir) AS ("+sql+") SELECT * FROM ranked WHERE "+depth;
  try(Cursor c=db.rawQuery(sql+" ORDER BY 2 DESC,1,7",null)){while(c.moveToNext())all.add(new Topic(c));}
  return all;
 }
 List<String> tags(long id){
  ArrayList<String> result=new ArrayList<>();
  try(Cursor c=db.rawQuery("SELECT tag FROM note_tag WHERE note=? ORDER BY tag",new String[]{Long.toString(id)})){
   while(c.moveToNext())result.add(c.getString(0));
  }
  return result;
 }
 boolean followed(String f){return DatabaseUtils.longForQuery(db,"SELECT count(*) FROM follow WHERE folder=?",new String[]{f})>0;}
 String[] image(String dir,String raw){
  String p=Uri.decode(raw).replace((char)92,'/');
  if(p.contains(":"))return null;
  String rel=Notes.resolve(dir,p);
  if(rel==null)return null;
  for(String col:new String[]{"path","path","base"}){
   if(col.equals("base")&&p.contains("/"))break;
   try(Cursor c=db.rawQuery("SELECT doc,mtime,bytes FROM image WHERE miss<2 AND "+col+"=? LIMIT 2",new String[]{col.equals("base")?p.substring(p.lastIndexOf('/')+1):rel})){
    if(c.getCount()==1&&c.moveToFirst())return new String[]{c.getString(0),c.getString(1)+":"+c.getString(2)};
   }
   rel=Notes.resolve("",p);if(rel==null)break;
  }
  return null;
 }
 void check()throws InterruptedException{
  while(paused&&!stopped)Thread.sleep(150);
  if(stopped||Thread.currentThread().isInterrupted())throw new InterruptedException();
 }
 final Random rand=new Random();
 static final Object lock=new Object();
 void putProperties(long id,String text){
  if(text.isEmpty())db.execSQL("DELETE FROM note_property WHERE note=?",new Object[]{id});
  else db.execSQL("INSERT OR REPLACE INTO note_property VALUES(?,?)",new Object[]{id,text});
 }
 boolean pendingProperties(){
  return DatabaseUtils.longForQuery(db,"SELECT EXISTS(SELECT 1 FROM note_property p JOIN item i ON i.id=p.note WHERE p.fields IS NULL AND "+VISIBLE+")",null)!=0;
 }
 // Upgrade only. Read just the header, without updating the item, its
 // notification state, or the full-text index. Resume after interruption.
 String readProperties(String doc)throws IOException{
  InputStream stream=cr.openInputStream(uri(doc));
  if(stream==null)throw new IOException();
  try(Reader in=new InputStreamReader(stream,StandardCharsets.UTF_8)){
   char[] buf=new char[4096];StringBuilder text=new StringBuilder();
   int start=0;
   while(text.length()<131072){
    int n=in.read(buf,0,Math.min(buf.length,131072-text.length()));
    if(n<0)break;
    text.append(buf,0,n);
    for(int end;(end=text.indexOf("\n",start))>=0;start=end+1){
     String line=text.substring(start,end);
     if(start==0){
      if(!Notes.withoutBOM(line).trim().equals("---"))return "";
     }else if((line.startsWith("---")||line.startsWith("..."))&&line.trim().length()==3)return NoteInfo.searchFields(text.toString());
    }
   }
   return NoteInfo.searchFields(text.toString());
  }
 }
 void backfillProperties()throws InterruptedException{
  long after=Long.MIN_VALUE;
  while(true){
   check();
   Map<Long,String> batch=new LinkedHashMap<>();
   try(Cursor c=db.rawQuery("SELECT p.note,i.doc FROM note_property p JOIN item i ON i.id=p.note WHERE p.fields IS NULL AND p.note>? AND "+VISIBLE+" ORDER BY p.note LIMIT 32",new String[]{""+after})){
    while(c.moveToNext())batch.put(c.getLong(0),c.getString(1));
   }
   if(batch.isEmpty())return;
   for(Map.Entry<Long,String> e:batch.entrySet()){
    check();after=e.getKey();
    try{e.setValue(readProperties(e.getValue()));}
    catch(IOException|SecurityException unavailable){e.setValue(null);}
   }
   db.beginTransactionNonExclusive();
   try{
    for(Map.Entry<Long,String> e:batch.entrySet())if(e.getValue()!=null)putProperties(e.getKey(),e.getValue());
    db.setTransactionSuccessful();
   }finally{db.endTransaction();}
  }
 }
 void scan(boolean deep,Runnable first)throws Exception{
  synchronized(lock){check();config();inventory(deep,first);backfillProperties();backfillPhrases();}
 }
 void inventory(boolean deep,Runnable first)throws Exception{inventory(deep,first,false);}
 void inventory(boolean deep,Runnable first,boolean verifyNow)throws Exception{
  android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
  ArrayDeque<String[]> q=new ArrayDeque<>();
  q.add(new String[]{DocumentsContract.getTreeDocumentId(tree),"",""});
  Map<String,Counts> totals=new TreeMap<>();
  birthProbe.reset();
  Map<String,Long> boards=new HashMap<>(),boardDates=new HashMap<>(),previous=new HashMap<>();
  if(!deep)try(Cursor c=db.rawQuery("SELECT path,mtime FROM annual_board WHERE mtime>0 AND btime IS NOT NULL",null)){
   while(c.moveToNext())previous.put(c.getString(0),c.getLong(1));
  }
  HashSet<String> dirs=new HashSet<>();
  String[] projection={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE,Document.COLUMN_LAST_MODIFIED,Document.COLUMN_SIZE};
  int changed=0,errors=0;boolean notified=false;unknownImageStamp=deep;
  long started=System.currentTimeMillis(),nightStamp=0;
  NightWindow window=deep||verifyNow?null:handoff;
  scannedFrom=0;handoff=null;
  // Disk-backed scratch inventory. All statements use short transactions, no open transaction during SAF reads.
  boolean verifyMissing=verifyNow||System.currentTimeMillis()-last>=900000;
  db.execSQL("CREATE TABLE IF NOT EXISTS seen(doc TEXT PRIMARY KEY) WITHOUT ROWID");
  db.execSQL("DELETE FROM seen");
  ArrayList<ContentValues> notes=new ArrayList<>(),pics=new ArrayList<>();
  ArrayList<String> seen=new ArrayList<>();
  String match=" WHERE doc=? AND mtime=? AND bytes=? AND path=? AND miss=0 AND hidden=0";
  try(SQLiteStatement noteCheck=db.compileStatement("SELECT EXISTS(SELECT 1 FROM item"+match+" AND tagged=2)");
      SQLiteStatement photoCheck=db.compileStatement("SELECT EXISTS(SELECT 1 FROM image"+match+")")){
  while(!q.isEmpty()){
   check();
   String[] d=q.remove();
   if(!dirs.add(d[0]))continue;
   boolean skipNotes=!d[2].isEmpty();
   Counts counts=new Counts(0,0);
   if(!d[1].isEmpty())totals.put(d[1].substring(0,d[1].length()-1),counts);
   try(Cursor c=cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree,d[0]),projection,null,null,null)){
    if(c==null||c.getExtras().getBoolean(DocumentsContract.EXTRA_LOADING)||c.getExtras().containsKey(DocumentsContract.EXTRA_ERROR))throw new IOException();
    while(c.moveToNext()){
     check();
     String doc=c.getString(0),n=c.getString(1);
     if(n==null||doc==null){errors++;continue;}
     if(n.startsWith(".")||n.contains("/"))continue;
     String path=d[1]+n;
     if(Document.MIME_TYPE_DIR.equals(c.getString(2))){q.add(new String[]{doc,path+"/",skipNotes||excluded.contains(path)?"skip":""});continue;}
     String lower=n.toLowerCase(Locale.ROOT);boolean md=lower.endsWith(".md");
     if(lower.endsWith(".canvas")){
      if(!skipNotes&&(vault==null||!vault.isTemplate(path))){
       long time=c.getLong(3);boards.put(path,time);
       if(!Objects.equals(previous.get(path),time))boardDates.put(path,boardBirth(doc));
      }
      continue;
     }
     if(!md&&!IMAGE_EXT.matcher(lower).matches())continue;
     if(md)counts.notes++;else counts.pictures++;
     if(md&&skipNotes){
      // Some providers preserve document IDs across moves into hidden folders.
      try(Cursor old=db.rawQuery("SELECT path FROM item WHERE doc=? AND hidden=0",new String[]{doc})){
       if(old.moveToFirst()){db.execSQL("UPDATE item SET hidden=1,path=?,folder=?,tagged=0 WHERE doc=?",new Object[]{path,d[1].substring(0,d[1].length()-1),doc});notesRevision++;}
      }
      continue;
     }
     long mt=c.getLong(3),sz=c.isNull(4)?-1:c.getLong(4);
     if(md||verifyMissing)seen.add(doc);
     boolean same=!deep&&mt>0&&sz>=0&&unchanged(md?noteCheck:photoCheck,doc,mt,sz,path);
     if(!same){
      ContentValues v=new ContentValues();
      v.put("doc",doc);v.put("path",path);v.put("mtime",mt);v.put("bytes",sz);v.put("miss",0);v.put("hidden",0);
      if(md){
       String s;boolean fullLengthAtLimit;
       try{String full=raw(doc,131072,v);fullLengthAtLimit=full.length()==131072;s=Notes.body(full);
        v.put("birth",Notes.birth(full));
        v.put("_fields",NoteInfo.searchFields(full));
        v.put("album",Notes.album(s)?1:0);
        v.put("tagged",2);v.put("_tags",String.join("\n",Notes.tags(full)));
       }catch(Exception e){errors++;continue;}
       Vault current=vault;
       v.put("samples",sample(doc,s,sz,current==null||current.isTemplate(path)?null:current.templates));
       String text=s.replaceFirst("^# +[^\\n]*","").trim();
       // Reuse the bounded preview. Never treat a truncated prefix as a full match.
       if(text.isEmpty()||fullLengthAtLimit)v.putNull("body_key");
       else v.put("body_key",bodyKey(text));
       if(window!=null&&window.doc.equals(doc)&&window.valid(mt,started)
          &&newBody(window,path,v.getAsByteArray("body_key")))nightStamp=mt;
       Matcher h=Notes.HEAD.matcher(s);
       String title=h.find()?h.group(1).trim():n.substring(0,n.length()-3);
       v.put("title",Notes.cut(title,180));
       v.put("folder",d[1].isEmpty()?name:d[1].substring(0,d[1].length()-1));
       v.put("summary",Notes.cut(Notes.plain(text),160));
       v.put("cover",Notes.firstImage(s));
       notes.add(v);changed++;
      }else{if(mt<=0||sz<0)unknownImageStamp=true;v.put("base",n);pics.add(v);}
     }
     if(seen.size()>=256||notes.size()+pics.size()>=32||(!notes.isEmpty()&&changed==12)){
      flush(notes,pics,seen);if(changed==12&&!notified){notified=true;first.run();}
     }
    }
   }
  }
  }
  check();flush(notes,pics,seen);
  if(errors>0)throw new IOException();
  publishCounts(totals);
  long now=System.currentTimeMillis();
  boolean arrivals=DatabaseUtils.longForQuery(db,"SELECT EXISTS(SELECT 1 FROM rename_pending)",null)!=0;
  {
   long old=count(),present=DatabaseUtils.longForQuery(db,"SELECT count(*) FROM item WHERE hidden=0 AND doc IN (SELECT doc FROM seen)",null);
   if(old>0&&(present==0||present*2<old))throw new IOException();
   db.beginTransactionNonExclusive();
   try{
    if(arrivals)reconcileRenames();
    syncBoards(boards,boardDates,arrivals,now);
    if(arrivals)db.execSQL("DELETE FROM rename_pending");
    // A recent successful scan may flag a missing file, but only the
    // periodic verification may promote a first miss to a hidden row.
    if(!verifyMissing){
     try(SQLiteStatement absent=db.compileStatement("UPDATE item SET miss=1 WHERE hidden=0 AND miss=0 AND doc NOT IN (SELECT doc FROM seen)")){
      if(absent.executeUpdateDelete()>0)notesRevision++;
     }
    }else{
     try(SQLiteStatement missing=db.compileStatement("UPDATE item SET miss=miss+1 WHERE hidden=0 AND miss<2 AND doc NOT IN (SELECT doc FROM seen)");
         SQLiteStatement images=db.compileStatement("UPDATE image SET miss=miss+1 WHERE miss<2 AND doc NOT IN (SELECT doc FROM seen)")){
      if(missing.executeUpdateDelete()>0)notesRevision++;
      if(images.executeUpdateDelete()>0)imageRevision++;
     }
     db.execSQL("DELETE FROM meta");db.execSQL("INSERT INTO meta VALUES(?)",new Object[]{now});
    }
    db.setTransactionSuccessful();
   }finally{db.endTransaction();}
   if(verifyMissing)last=now;
   if(window!=null&&changed==1&&window.valid(nightStamp,now))
    db.execSQL("INSERT OR IGNORE INTO annual_night(year,note) VALUES(?,?)",new Object[]{window.local(now).getYear(),window.note});
   scannedFrom=started;
  }
 }
 // Publish only after a complete scan. No board JSON, nodes or referenced
 // media enter the Markdown index. Keep unchanged rows across scans.
 // One nullable SQLite integer per file (local epoch day). The first
 // successful scan establishes the baseline. Never synthesize a file birth.
 static long observationDay(long baseline,long now,long arrivals){
  if(baseline<=0||baseline>now||arrivals==0||arrivals>=50)return 0;
  return java.time.Instant.ofEpochMilli(now).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay();
 }
 void syncBoards(Map<String,Long> boards,Map<String,Long> dates,boolean arrivals,long now){
  int added=boards.size();
  Set<String> changed=new HashSet<>();
  ArrayList<String> removed=new ArrayList<>();
  try(Cursor c=db.rawQuery("SELECT path,mtime,btime FROM annual_board",null)){
   while(c.moveToNext()){
    String path=c.getString(0);Long time=boards.get(path);
    if(time==null)removed.add(path);
    else{
     added--;
     if(time==c.getLong(1)&&(!dates.containsKey(path)||!c.isNull(2)&&dates.get(path)==c.getLong(2)))boards.remove(path);
     else changed.add(path);
    }
   }
  }
  long fresh=arrivals&&last>0?DatabaseUtils.longForQuery(db,
   "SELECT count(*) FROM (SELECT 1 FROM rename_pending WHERE fresh=1 LIMIT 50)",null):0;
  long day=observationDay(last,now,fresh+added);
  // Only genuinely new live IDs remain after relinking. Old imports,
  // concurrent losses and incomplete scans must not acquire a new birthday.
  if(day!=0&&fresh>0){
   db.execSQL("UPDATE item SET first_day=? WHERE id IN (SELECT note FROM rename_pending WHERE fresh=1) "+
    "AND first_day IS NULL AND hidden=0 AND miss=0 AND doc IN (SELECT doc FROM seen) "+
    "AND (mtime=0 OR mtime BETWEEN ? AND ?) AND NOT EXISTS "+
    "(SELECT 1 FROM item AS prior WHERE prior.hidden=0 AND prior.miss=0 AND prior.doc NOT IN (SELECT doc FROM seen))",
    new Object[]{day,last-999,now});
  }
  for(String path:removed)db.delete("annual_board","path=?",new String[]{path});
  for(Map.Entry<String,Long> e:boards.entrySet()){
   String path=e.getKey();long time=e.getValue();
   if(changed.contains(path)){
    db.execSQL("UPDATE annual_board SET mtime=?,btime=? WHERE path=?",new Object[]{time,dates.get(path),path});
   }else{
    boolean record=day!=0&&removed.isEmpty()&&(time==0||time>=last-999&&time<=now);
    db.execSQL("INSERT INTO annual_board(path,mtime,btime,first_day) VALUES(?,?,?,?)",new Object[]{path,time,dates.get(path),record?day:null});
   }
  }
 }
 static byte[] bodyKey(String text){
  try{return java.security.MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));}
  catch(java.security.NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
 }
 // Bit flags are local to the recovery screen. A footprint is disposable only
 // when no other explicit user action is attached to the record.
 static final int TRAIL=1,HEART=2,STAR=4,COMMENT=8,MANUAL=16,BOOKMARK=32;
 static final String FLAGS="(CASE WHEN i.review>0 THEN 1 ELSE 0 END"+
  "+2*(i.liked=1 OR EXISTS(SELECT 1 FROM reaction r JOIN annotation a ON a.cid=r.cid WHERE a.note=i.id AND r.note=i.id))"+
  "+4*(i.saved>0)+8*EXISTS(SELECT 1 FROM annotation WHERE note=i.id)"+
  "+16*EXISTS(SELECT 1 FROM note_cover WHERE note=i.id AND manual=1)"+
  "+32*(i."+BOOKS+"))";
 static final String UNTOUCHED="i.review=0 AND i.liked=0 AND i.saved=0 AND coalesce(i.comment,'')='' "+
  "AND NOT EXISTS(SELECT 1 FROM annotation WHERE note=i.id) "+
  "AND NOT EXISTS(SELECT 1 FROM filing WHERE note=i.id) "+
  "AND NOT EXISTS(SELECT 1 FROM bookmark b WHERE (b.dir=0 AND b.path=i.path) OR (b.dir=1 AND i.path>=b.path||'/' AND i.path<b.path||'0'))";
 static final String LOST="i.hidden=0 AND i.miss>0 AND "+FLAGS+">0";
 long missingCount(){return missingCount(0);}
 int plainCount(){
  return (int)DatabaseUtils.longForQuery(db,"SELECT count(*) FROM item i WHERE i.hidden=0 AND i.miss>0 AND "+FLAGS+"=1",null);
 }
 long missingCount(int mask){
  return DatabaseUtils.longForQuery(db,"SELECT count(*) FROM item i WHERE i.hidden=0 AND i.miss>0 AND ("+FLAGS+"&"+(mask==0?63:mask)+")<>0",null);
 }
 static String reasons(int flags,int comments){
  List<String> all=new ArrayList<>();
  if((flags&HEART)!=0)all.add("喜欢");
  if((flags&STAR)!=0)all.add("收藏");
  if(comments>0)all.add(comments+" 条批注");
  if((flags&MANUAL)!=0)all.add("手动封面");
  if((flags&BOOKMARK)!=0)all.add("书签");
  return all.isEmpty()?"足迹":String.join(" · ",all);
 }
 static final class Removal{
  final Map<Long,Long> entries=new HashMap<>();
  int comments,plain;
  void add(long id,int flags,int count){
   entries.put(id,((long)count<<8)|flags);
   comments+=count;if(flags==TRAIL)plain++;
  }
 }
 // No previews, Markdown or attachment data are loaded for bulk operations.
 Removal removal(Set<Long> ids,String term,boolean onlyTrails,boolean noComments){
  Removal out=new Removal();
  String sql="SELECT i.id,"+FLAGS+",(SELECT count(*) FROM annotation WHERE note=i.id) FROM item i WHERE i.hidden=0 AND i.miss>0";
  String[] args=null;
  if(!term.isEmpty()){sql+=LINK_FILTER;args=new String[]{term,term,term};}
  try(Cursor c=db.rawQuery(sql,args)){
   while(c.moveToNext()){
    long id=c.getLong(0);int flags=c.getInt(1),count=c.getInt(2);
    if(flags==0||ids!=null&&!ids.contains(id)||onlyTrails&&flags!=TRAIL||noComments&&count!=0)continue;
    out.add(id,flags,count);
   }
  }
  return out;
 }
 List<String> missingComments(long id,int offset){
  List<String> out=new ArrayList<>();
  try(Cursor c=db.rawQuery("SELECT body FROM annotation a JOIN item i ON i.id=a.note WHERE i.hidden=0 AND i.miss>0 AND a.note=? ORDER BY cid DESC LIMIT 17 OFFSET ?",new String[]{""+id,""+offset})){
   while(c.moveToNext())out.add(c.getString(0));
  }
  return out;
 }
 // Run on the serial index executor, after the undo window. No SAF reads
 // while holding a write transaction. Refresh bookmarks even on a short scan.
 int checkMissing(Removal request)throws Exception{
  synchronized(lock){
   check();config(true);inventory(false,()->{},true);check();
   if(request==null)return 0;
   synchronized(this){
    if(!vault.configAbsent&&!vault.bookmarksRead)throw new IOException();
    return clearConfirmed(request);
   }
  }
 }
 private int clearConfirmed(Removal request)throws Exception{
  db.beginTransactionNonExclusive();
  try{
   Removal current=removal(request.entries.keySet(),"",false,false);
   db.execSQL("CREATE TABLE IF NOT EXISTS clear_queue(note INTEGER PRIMARY KEY)");
   db.execSQL("DELETE FROM clear_queue");
   int count=0;
   try(SQLiteStatement insert=db.compileStatement("INSERT INTO clear_queue SELECT id FROM item WHERE id=? AND hidden=0 AND miss>=2 AND doc NOT IN (SELECT doc FROM seen)")){
    for(Map.Entry<Long,Long> row:current.entries.entrySet()){
     if(!row.getValue().equals(request.entries.get(row.getKey())))continue;
     insert.bindLong(1,row.getKey());count+=insert.executeUpdateDelete();
    }
   }
   String selected=" IN (SELECT note FROM clear_queue)";
   if(count>0){
    boolean fts=DatabaseUtils.longForQuery(db,"SELECT count(*) FROM sqlite_master WHERE name='body_part'",null)>0;
    if(fts){
     db.execSQL("DELETE FROM body_fts WHERE rowid IN (SELECT id FROM body_part WHERE note"+selected+")");
     db.execSQL("DELETE FROM body_part WHERE note"+selected);
    }
    for(String table:new String[]{"annotation","reaction","filing","note_cover","note_tag","cover_phrase","phrase_pending","follow_update","rename_pending"})
     db.execSQL("DELETE FROM "+table+" WHERE note"+selected);
    db.execSQL("DELETE FROM item WHERE id"+selected);
    if(fts)db.execSQL("DELETE FROM body_pending WHERE note"+selected);
    db.execSQL("DELETE FROM clear_queue");
   }
   if(stopped||Thread.currentThread().isInterrupted())throw new InterruptedException();
   db.setTransactionSuccessful();return count;
  }finally{db.endTransaction();notesRevision++;shelfCounts=null;}
 }
 static final String LINK_FILTER=" AND (instr(lower(i.path),lower(?)) OR instr(lower(i.title),lower(?)) OR instr(lower(i.summary),lower(?)))";
 static final class LinkNote{
  final long id,mtime,bytes;
  final String path,doc,summary,reason;
  int flags,comments;
  LinkNote(Cursor c,String why){
   id=c.getLong(0);path=c.getString(1);doc=c.getString(2);summary=c.getString(3);
   mtime=c.getLong(4);bytes=c.getLong(5);reason=why;
  }
  String name(){return Notes.title(null,path);}
 }
 LinkNote unavailable(Row r,boolean gone){
  String[] args={""+r.id,r.doc,r.path};
  if(gone){
   ContentValues first=new ContentValues();first.put("miss",1);
   if(db.update("item",first,"id=? AND doc=? AND path=? AND miss=0 AND hidden=0",args)>0)notesRevision++;
  }
  try(Cursor c=db.rawQuery("SELECT id,path,doc,summary,mtime,bytes FROM item i WHERE id=? AND doc=? AND path=? AND "+LOST,args)){
   return c.moveToFirst()?new LinkNote(c,""):null;
  }
 }
 static final int LINK_PAGE=32;
 List<LinkNote> linkChoices(LinkNote old,String term,int offset){
  return linkChoices(old,term,offset,null);
 }
 List<LinkNote> linkChoices(LinkNote old,String term,int offset,android.os.CancellationSignal stop){
  return linkChoices(old,term,offset,stop,true);
 }
 List<LinkNote> linkChoices(LinkNote old,String term,int offset,android.os.CancellationSignal stop,boolean expanded){
  boolean missing=old==null;
  String rank=missing?"0":
   "CASE WHEN i.body_key=o.body_key THEN 6 WHEN length(o.summary)>0 AND i.summary=o.summary THEN 5 "+
   "WHEN length(o.title)>0 AND i.title=o.title THEN 4 WHEN length(o.summary)>=12 AND substr(i.summary,1,12)=substr(o.summary,1,12) THEN 3 "+
   "WHEN i.bytes=o.bytes AND i.bytes>0 AND i.mtime=o.mtime AND i.mtime>0 THEN 2 WHEN i.folder=o.folder THEN 1 ELSE 0 END";
  String[] hints={"","同一文件夹","大小和时间相同","开头相似","标题相同","摘要相同","正文匹配"};
  String sql="SELECT i.id,i.path,i.doc,i.summary,i.mtime,i.bytes,"+rank+" AS score,"+
   (missing?FLAGS+",(SELECT count(*) FROM annotation WHERE note=i.id)":"0,0")+" FROM item i "+
   (missing?"WHERE "+LOST:"JOIN item o ON o.id=? WHERE i.miss=0 AND i.hidden=0 AND o.miss>0 AND o.hidden=0");
  ArrayList<String> args=new ArrayList<>();
  if(!missing)args.add(""+old.id);
  else if(!expanded)sql+=" AND "+FLAGS+"<>1";
  if(!term.isEmpty()){
   sql+=LINK_FILTER;
   for(int k=0;k<3;k++)args.add(term);
  }
  sql+=(missing?" ORDER BY max(i.review,i.saved) DESC":" ORDER BY score DESC,i.mtime DESC")+",i.id LIMIT "+(LINK_PAGE+1)+" OFFSET "+offset;
  List<LinkNote> result=new ArrayList<>();
  try(Cursor c=db.rawQuery(sql,args.toArray(new String[0]),stop)){
   while(c.moveToNext()){
    int score=c.getInt(6);
    int flags=c.getInt(7),comments=c.getInt(8);
    LinkNote n=new LinkNote(c,missing?reasons(flags,comments):hints[score]);
    n.flags=flags;n.comments=comments;result.add(n);
   }
  }
  return result;
 }
 boolean linkCurrent(LinkNote n,boolean missing){
  return DatabaseUtils.longForQuery(db,"SELECT count(*) FROM item i WHERE i.id=? AND i.doc=? AND i.path=? AND "+
   "coalesce(i.mtime,0)=CAST(? AS INTEGER) AND coalesce(i.bytes,0)=CAST(? AS INTEGER) AND "+(missing?LOST:"i.miss=0 AND i.hidden=0"),
   new String[]{""+n.id,n.doc,n.path,""+n.mtime,""+n.bytes})==1;
 }
 static final class LinkFailure extends IOException{
  LinkFailure(String reason){super(reason);}
 }
 // A moved SAF document may throw SecurityException even when the tree grant
 // is intact. Only a complete listing from that tree can establish absence.
 private boolean originalAbsent(LinkNote old,LinkNote target)throws IOException{
  if(old.doc.startsWith(DETACHED))return true;
  try{raw(old.doc,1);return false;}
  catch(IOException|RuntimeException stale){/* verify independently below */}
  String parent=DocumentsContract.getTreeDocumentId(tree);
  String[] parts=old.path.split("/",-1);
  String[] fields={Document.COLUMN_DISPLAY_NAME,Document.COLUMN_DOCUMENT_ID};
  try{
   for(int i=0;i<parts.length;i++){
    String found=null;
    try(Cursor c=cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree,parent),fields,null,null,null)){
     if(c==null||c.getExtras().getBoolean(DocumentsContract.EXTRA_LOADING)||
        c.getExtras().containsKey(DocumentsContract.EXTRA_ERROR))throw new IOException();
     while(c.moveToNext()){
      String name=c.getString(0),id=c.getString(1);
      if(name==null||id==null)throw new IOException();
      if(old.doc.equals(id))return false;
      if(parts[i].equals(name)){
       if(found!=null)throw new IOException();
       found=id;
      }
     }
    }
    if(found==null)return true;
    parent=found;
   }
   // The user may have picked a re-created document at exactly the old path.
   return target.doc.equals(parent)&&old.path.equals(target.path);
  }catch(SecurityException denied){throw new LinkFailure("无法读取原目录，请检查笔记库的读取授权");}
  catch(IOException|RuntimeException incomplete){throw new LinkFailure("原目录暂时无法核对，请等待同步完成后重新扫描");}
 }
 // Called on the index executor. Keep the live ID so cached feed links still resolve.
 boolean manualLink(LinkNote old,LinkNote target)throws IOException{
  synchronized(lock){
   if(stopped||old.id==target.id||!linkCurrent(old,true)||!linkCurrent(target,false))return false;
   if(!originalAbsent(old,target))return false;
   try{raw(target.doc,1);}
   catch(FileNotFoundException gone){throw new LinkFailure("目标笔记已不可用，请重新扫描后再选择");}
   catch(SecurityException denied){throw new LinkFailure("无法读取目标笔记，请检查笔记库的读取授权");}
   catch(IOException|RuntimeException offline){throw new LinkFailure("目标笔记暂时无法读取，请确认文件已下载到本机");}
   db.beginTransactionNonExclusive();
   try{
    if(stopped||!linkCurrent(old,true)||!linkCurrent(target,false))return false;
    Object[] args={target.id,old.id};
    db.execSQL("UPDATE annotation SET note=? WHERE note=?",args);
    db.execSQL("UPDATE OR IGNORE reaction SET note=? WHERE note=?",args);
    db.execSQL("UPDATE OR IGNORE filing SET note=? WHERE note=?",args);
    db.execSQL("DELETE FROM note_cover WHERE note=? AND manual=0 AND EXISTS(SELECT 1 FROM note_cover WHERE note=? AND manual=1)",args);
    db.execSQL("UPDATE OR IGNORE note_cover SET note=? WHERE note=?",args);
    db.execSQL("UPDATE item SET first_day=(SELECT first_day FROM item WHERE id=?) WHERE id=?",new Object[]{old.id,target.id});
    db.execSQL("UPDATE item SET liked=max(liked,(SELECT liked FROM item WHERE id=?)),saved=max(saved,(SELECT saved FROM item WHERE id=?)),review=max(review,(SELECT review FROM item WHERE id=?)) WHERE id=?",
     new Object[]{old.id,old.id,old.id,target.id});
    for(String table:new String[]{"note_cover","note_tag","cover_phrase","phrase_pending","follow_update","rename_pending"})
     db.execSQL("DELETE FROM "+table+" WHERE note=?",new Object[]{old.id});
    db.execSQL("DELETE FROM item WHERE id=?",new Object[]{old.id});
    db.setTransactionSuccessful();
   }finally{db.endTransaction();}
   notesRevision++;shelfCounts=null;return true;
  }
 }
 // Only after a complete directory walk. A live original, duplicate template,
 // ambiguous move or an excluded file must never donate its personal data.
 void reconcileRenames(){
  if(DatabaseUtils.longForQuery(db,"SELECT EXISTS(SELECT 1 FROM item WHERE hidden=0 AND doc NOT IN (SELECT doc FROM seen))",null)!=0){
   ArrayList<long[]> pairs=new ArrayList<>();
   String live="doc IN (SELECT doc FROM seen)";
   String sql="SELECT max(CASE WHEN NOT ("+live+") THEN id END) AS gone,"+
    "max(CASE WHEN "+live+" AND id IN (SELECT note FROM rename_pending) THEN id END) AS arrived "+
    // Shared diary templates can have identical 160-character previews.
    // Use the full key unless an older row in that group lacks one.
    "FROM item WHERE hidden=0 GROUP BY CASE WHEN body_key IS NULL OR summary IN "+
    "(SELECT summary FROM item WHERE hidden=0 AND body_key IS NULL) THEN summary ELSE body_key END "+
    "HAVING count(*)=2 AND gone IS NOT NULL AND arrived IS NOT NULL";
   try(Cursor c=db.rawQuery(sql,null)){
    while(c.moveToNext())pairs.add(new long[]{c.getLong(0),c.getLong(1)});
   }
   for(long[] pair:pairs)relink(pair[0],pair[1]);
  }
 }
 void relink(long old,long next){
  String[] args={Long.toString(old),Long.toString(next)};
  // Older indexes and long notes only have a preview. Require corroborating
  // file metadata as well. Never match on title or timestamps alone.
  String query="SELECT n.doc,n.path,n.folder,n.title,n.summary,n.cover,n.mtime,n.bytes,n.samples,n.tagged,n.body_key,n.birth,n.album,n.btime,"+
   "max(o.review,n.review) AS review,max(o.saved,n.saved) AS saved,max(o.liked,n.liked) AS liked "+
   "FROM item o,item n JOIN rename_pending p ON p.note=n.id WHERE o.id=? AND n.id=? "+
   "AND (p.fresh=1 OR o.miss>0) AND (o.miss<2 OR (o.mtime>0 AND o.mtime=n.mtime)) "+
   "AND ((o.body_key IS NOT NULL AND o.body_key=n.body_key) OR "+
   "((o.body_key IS NULL OR n.body_key IS NULL) AND length(o.summary)>0 AND o.summary=n.summary "+
   "AND o.cover IS n.cover AND o.bytes>0 AND o.bytes=n.bytes AND o.mtime>0 AND o.mtime=n.mtime))";
  ContentValues values=new ContentValues();
  try(Cursor c=db.rawQuery(query,args)){
   if(!c.moveToFirst())return;
   DatabaseUtils.cursorRowToContentValues(c,values);
  }
  values.put("miss",0);
  // Retain the original id, including its annotation IDs and cover. Merge any
  // activity on the new row before deleting it (clear_personal runs on delete).
  Object[] ids={old,next};
  db.execSQL("UPDATE annotation SET note=? WHERE note=?",ids);
  db.execSQL("UPDATE OR IGNORE reaction SET note=? WHERE note=?",ids);
  db.execSQL("UPDATE OR IGNORE filing SET note=? WHERE note=?",ids);
  db.execSQL("UPDATE OR IGNORE note_cover SET note=? WHERE note=?",ids);
  db.execSQL("DELETE FROM note_cover WHERE note=?",new Object[]{next});
  for(String table:new String[]{"note_tag","cover_phrase","phrase_pending","follow_update","note_property"}){
   db.execSQL("DELETE FROM "+table+" WHERE note=?",new Object[]{old});
   db.execSQL("UPDATE "+table+" SET note=? WHERE note=?",ids);
  }
  db.delete("item","id=?",new String[]{args[1]});
  db.update("item",values,"id=?",new String[]{args[0]});
  notesRevision++;
 }
 // A provider can recycle a path-based ID after deletion. Keep a confirmed
 // missing row separate when the replacement has a different full body.
 static final String DETACHED="kukuO:local-missing/";
 void separateReplacement(ContentValues v){
  byte[] key=v.getAsByteArray("body_key");
  if(key==null)return;
  String doc=v.getAsString("doc");
  try(Cursor c=db.rawQuery("SELECT id,body_key FROM item WHERE doc=? AND path=? AND miss>=2 AND hidden=0 AND body_key IS NOT NULL",new String[]{doc,v.getAsString("path")})){
   if(c.moveToFirst()&&!Arrays.equals(c.getBlob(1),key)){
    db.execSQL("UPDATE item SET doc=? WHERE id=?",new Object[]{DETACHED+UUID.randomUUID(),c.getLong(0)});
   }
  }
 }
 void flush(List<ContentValues> notes,List<ContentValues> pics,List<String> seen){
  if(notes.isEmpty()&&pics.isEmpty()&&seen.isEmpty())return;
  db.beginTransactionNonExclusive();
  try{
   for(String id:seen)db.execSQL("INSERT OR IGNORE INTO seen VALUES(?)",new Object[]{id});
   boolean notify=!notes.isEmpty()&&last>0&&dotsEnabled()&&hasSources();
   boolean checkReused=!notes.isEmpty()&&DatabaseUtils.longForQuery(db,"SELECT EXISTS(SELECT 1 FROM item WHERE miss>0 AND miss>=2)",null)!=0;
   for(ContentValues v:notes){
    if(checkReused)separateReplacement(v);
    boolean updated=notify&&v.containsKey("mtime")&&v.containsKey("bytes")&&v.containsKey("path")&&DatabaseUtils.longForQuery(db,"SELECT NOT EXISTS(SELECT 1 FROM item WHERE doc=? AND mtime IS ? AND bytes IS ? AND title IS ? AND summary IS ? AND path IS ?)",new String[]{v.getAsString("doc"),v.getAsString("mtime"),v.getAsString("bytes"),v.getAsString("title"),v.getAsString("summary"),v.getAsString("path")})!=0;
    String tags=v.getAsString("_tags");v.remove("_tags");
    String fields=v.getAsString("_fields");v.remove("_fields");
    if(db.update("item",v,"doc=?",new String[]{v.getAsString("doc")})==0){
     v.put("id",(rand.nextLong()&0x3fffffffffffffffL)+1);db.insertOrThrow("item",null,v);
     db.execSQL("INSERT INTO rename_pending VALUES(?,1)",new Object[]{v.getAsLong("id")});
    }
    long note=v.containsKey("id")?v.getAsLong("id"):DatabaseUtils.longForQuery(db,"SELECT id FROM item WHERE doc=?",new String[]{v.getAsString("doc")});
    db.execSQL("DELETE FROM note_tag WHERE note=?",new Object[]{note});
    if(!tags.isEmpty())for(String tag:tags.split("\n"))db.execSQL("INSERT OR IGNORE INTO note_tag VALUES(?,?)",new Object[]{tag,note});
    if(fields!=null)putProperties(note,fields);
    if(v.containsKey("samples"))indexPhrases(note,v.getAsString("samples"));
    if(updated)markUpdates(note);
   }
   for(ContentValues v:pics)db.insertWithOnConflict("image",null,v,SQLiteDatabase.CONFLICT_REPLACE);
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
  if(!notes.isEmpty())notesRevision++;if(!pics.isEmpty())imageRevision++;
  notes.clear();pics.clear();seen.clear();
 }
}
