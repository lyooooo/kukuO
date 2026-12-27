package app.weizhuang.biji;

import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.zip.*;
import org.json.*;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;

// Logical records only. Never restore database files, provider IDs or URI grants.
final class Migration {
 static final int EXPORT=91,IMPORT=92;
 static final String ORIGIN="kukuO.firstYear";
 static int firstYear(Main a,int now){
  int installed=now;
  try{
   long t=a.getPackageManager().getPackageInfo(a.getPackageName(),0).firstInstallTime;
   if(t>0)installed=Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).getYear();
  }catch(Exception ignored){}
  if(installed<2000||installed>now)installed=now;
  int original=a.prefs.getInt(ORIGIN,installed);
  return original>=2000?Math.min(installed,original):installed;
 }
 final Main a;
 final Experience x;
 final Store s;
 final String key;
 final SQLiteDatabase db;
 Migration(Main a){this.a=a;x=a.ux;s=a.store;key=a.key;db=s.db;}
 boolean active(){return !a.isFinishing()&&!a.isDestroyed()&&a.store==s;}
 void menu(){
  LinearLayout b=x.sheet("数据迁移");
  x.put(b,x.text("当前笔记库 · "+s.name,16,a.BLACK,true));
  a.space(b,10);
  x.put(b,x.text("旧设备先导出，换机后打开同一笔记库，等扫描完成再导入。每个库单独迁移。",14,a.GRAY,false));
  a.space(b,12);
  x.option(b,"download","导出 kukuO 数据","保存到文件",()->pick(EXPORT));
  x.option(b,"folder","导入 kukuO 数据","选择文件",()->pick(IMPORT));
  a.space(b,12);
  x.put(b,x.text("包含批注与回复、喜欢、收藏分组、足迹、关注、封面、时间档案和常用设置。笔记原文、附件、搜索索引与 Obsidian 跳转授权不随包迁移。",13,a.GRAY,false));
  a.space(b,8);
  x.put(b,x.text("迁移包未加密，含文件路径、批注、封面摘录和个人素材。请保存在笔记库之外，只导入自己的文件。",13,a.GRAY,false));
  x.cancel(b);x.present(b,false);
 }
 void pick(int request){
  if(!active())return;
  if(a.scanning){a.toast("请等笔记库扫描完成再迁移");return;}
  Intent i=new Intent(request==EXPORT?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT);
  i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(request==EXPORT?"application/octet-stream":"*/*");
  if(request==EXPORT)i.putExtra(Intent.EXTRA_TITLE,"kukuO-"+LocalDate.now()+".kukuo");
  try{x.dismiss();a.migration=this;a.startActivityForResult(i,request);}
  catch(RuntimeException e){a.migration=null;a.toast("无法打开系统文件选择器");}
 }
 void busy(String title){
  LinearLayout b=x.sheet(title);ProgressBar spin=new ProgressBar(a);
  spin.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(a.RED));
  x.add(b,spin,MATCH_PARENT,42);x.present(b,false);x.dialog.setCancelable(false);
 }
 boolean insideLibrary(Uri uri){
  try{
   String doc=DocumentsContract.getDocumentId(uri);
   for(Uri tree:a.libraries.entries.keySet())if(Objects.equals(tree.getAuthority(),uri.getAuthority())){
    String root=DocumentsContract.getTreeDocumentId(tree);
    if(doc.equals(root)||doc.startsWith(root+(root.endsWith(":")?"":"/")))return true;
   }
  }catch(IllegalArgumentException ignored){}
  return false;
 }
 void result(Uri uri,boolean save){
  if(!active()||!"content".equals(uri.getScheme()))return;
  if(save&&insideLibrary(uri)){a.toast("请将迁移包保存到笔记库外");return;}
  busy(save?"正在导出…":"正在检查迁移包…");
  a.index.execute(()->{
   File tmp=null;
   try{
    if(save){
     // Never hold a SQLite transaction while a remote document provider is writing.
     tmp=File.createTempFile("move-",".tmp",a.getCacheDir());
     try(OutputStream local=new FileOutputStream(tmp)){write(local);}
     try(InputStream in=new FileInputStream(tmp);OutputStream out=a.getContentResolver().openOutputStream(uri,"w")){
      copy(in,out,MAX,false);
     }
     tmp.delete();
     done("已导出当前库的 kukuO 数据");return;
    }
    tmp=File.createTempFile("move-",".tmp",a.getCacheDir());
    try(InputStream in=a.getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(tmp)){
     copy(in,out,MAX,false);
    }
    File file=tmp;
    JSONObject header;
    try(DataInputStream in=stream(file)){header=header(in);}
    a.runOnUiThread(()->{
     if(!active()){file.delete();return;}
     x.dismiss();
     String msg="来源　"+header.optString("vault")+"\n目标　"+s.name+(s.name.equals(header.optString("vault"))?"":"（库名不同）")+"\n批注　"+header.optLong("comments")+" 条\n\n按库内相对路径合并，请确认是同一个库。保留已有记录和手动封面，未匹配的记录可在「重新链接」中处理。\n\n会应用迁移包的阅读与分享设置、个人资料和封面样式，建议先导出本机数据。";
     android.app.AlertDialog d=new ViAlert(a).setTitle("导入到当前笔记库？").setMessage(msg)
      .setNegativeButton("取消",(v,i)->file.delete()).setPositiveButton("确认导入",(v,i)->restore(file)).show();
     d.setOnCancelListener(v->file.delete());
    });
   }catch(Exception e){if(tmp!=null)tmp.delete();done(save?"导出失败，请检查保存位置和空间":"无法读取，请选择完整的 kukuO 迁移包");}
  });
 }
 void done(String text){a.runOnUiThread(()->{if(active()){x.dismiss();a.toast(text);}});}
 void restore(File f){
  if(!active()){f.delete();return;}
  busy("正在合并本地记录…");
  a.index.execute(()->{
   try{
    int missing=read(f);
    a.runOnUiThread(()->{if(active()){
     x.dismiss();a.toast(missing==0?"已导入 kukuO 数据":"已导入，"+missing+" 篇笔记待重新链接");
     a.recreate();
    }});
   }catch(Exception e){done("导入失败，请检查文件是否完整和设备剩余空间");}
   finally{f.delete();}
  });
 }

 static final long MAX=512L<<20;
 static final int RECORD=2<<20;
 static void require(boolean valid)throws IOException{if(!valid)throw new IOException("invalid migration");}
 static void copy(InputStream in,OutputStream out,long limit,boolean exact)throws IOException{
  byte[] buf=new byte[32768];
  while(limit>0){
   int n=in.read(buf,0,(int)Math.min(buf.length,limit));
   if(n<0){require(!exact);return;}
   out.write(buf,0,n);limit-=n;
  }
  if(!exact)require(in.read()==-1);
 }
 static void put(DataOutputStream out,Object record)throws IOException{
  byte[] encoded=record.toString().getBytes(StandardCharsets.UTF_8);
  require(encoded.length<=RECORD);out.writeInt(encoded.length);out.write(encoded);
 }
 static String get(DataInputStream in)throws IOException{
  int n=in.readInt();require(n>0&&n<=RECORD);
  byte[] bytes=new byte[n];in.readFully(bytes);return new String(bytes,StandardCharsets.UTF_8);
 }
 static DataInputStream stream(File file)throws IOException{
  try(InputStreamCheck check=new InputStreamCheck(file)){return check.open();}
 }
 static class InputStreamCheck implements Closeable{
  InputStream file;
  InputStreamCheck(File f)throws IOException{file=new BufferedInputStream(new FileInputStream(f));}
  DataInputStream open()throws IOException{
   InputStream z=new GZIPInputStream(file,32768);file=null;
   return new DataInputStream(new BufferedInputStream(new FilterInputStream(z){
    long left=MAX;
    public int read(byte[] b,int off,int len)throws IOException{
     int n=super.read(b,off,len);if(n>0){left-=n;require(left>=0);}return n;
    }
   }));
  }
  public void close()throws IOException{if(file!=null)file.close();}
 }
 static JSONObject header(DataInputStream in)throws Exception{
  require(in.readUTF().equals("kukuO-1"));JSONObject h=new JSONObject(get(in));
  require(h.getString("vault").length()<512&&h.getInt("year")>=2000&&h.getInt("year")<=LocalDate.now().getYear()+1);
  return h;
 }
 static final String[] STR={"nick","-styles","qrCaption","topicSources-heat","dotsEpoch-interests","@noteFace","@shareFace"};
 static final String[] BOOL={"-styles-same","-styles-paper","-trails57on","@followDots","@followNumbers","@shareLogo"};
 static final String[] INT={"-styles-lo","-styles-hi","theme","-trails57","-trails57days","topicSources","topicSources-depth-1","topicSources-depth-2","topicSources-rankDepth","topicSources-folderRankDepth","dotsEpoch-interests-min","@noteSize","@shareSize","@shareDate","@shareAppearance"};
 String pref(String k){return k.startsWith("@")?k.substring(1):key+k;}
 JSONObject prefs()throws Exception{
  JSONObject o=new JSONObject();Map<String,?> all=a.prefs.getAll();
  for(String[] group:new String[][]{STR,BOOL,INT})for(String name:group)o.put(name,all.get(pref(name)));
  o.put("@shareAppearance",a.prefs.getInt("shareAppearance",0));
  for(int y=firstYear(a,LocalDate.now().getYear());y<=LocalDate.now().getYear();y++)
   if(a.prefs.getBoolean(key+"-annual-complete-"+y,false))o.put("year"+y,true);
  return o;
 }
 static void asset(Set<String> names,String name){
  if(name!=null&&name.matches("[fpi]_[a-fA-F0-9-]{36}_[^/\\\\]*"))names.add(name);
 }
 Set<String> assets(JSONObject o){
  Set<String> names=new HashSet<>();
  asset(names,o.optString("@noteFace"));asset(names,o.optString("@shareFace"));
  for(Style st:Style.load(o.optString("-styles"))){
   asset(names,st.face);asset(names,st.photo);asset(names,st.icon);
  }
  return names;
 }
 File local(String name){
  if(name.equals("avatar")||name.equals("banner"))return Portrait.file(a,key,name.equals("avatar"));
  return a.covers.file(name);
 }
 void write(OutputStream dest)throws Exception{
  try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(dest,32768)))){
   Set<String> names=new HashSet<>();
   JSONObject options=prefs();
   out.writeUTF("kukuO-1");
   put(out,new JSONObject().put("vault",s.name).put("year",firstYear(a,LocalDate.now().getYear()))
    .put("comments",DatabaseUtils.longForQuery(db,"SELECT count(*) FROM annotation",null)).put("settings",options));
   synchronized(Store.lock){
    db.beginTransactionNonExclusive();
    try{
     rows(out,"group","SELECT name FROM shelf ORDER BY gid");
     rows(out,"folder","SELECT folder FROM follow");
     rows(out,"tag","SELECT tag FROM follow_tag");
     rows(out,"branch","SELECT tag FROM follow_branch");
     rows(out,"exclude","SELECT path FROM excluded");
     rows(out,"board","SELECT path,first_day FROM annual_board WHERE first_day IS NOT NULL");
     rows(out,"note","SELECT i.path,i.liked,i.saved,i.review,i.first_day,g.name FROM item i LEFT JOIN filing f ON f.note=i.id LEFT JOIN shelf g ON g.gid=f.gid WHERE i.liked=1 OR i.saved>0 OR i.review>0 OR i.first_day IS NOT NULL OR EXISTS(SELECT 1 FROM annotation a WHERE a.note=i.id) OR EXISTS(SELECT 1 FROM note_cover c WHERE c.note=i.id)");
     rows(out,"comment","SELECT i.path,a.cid,a.body,a.created,a.edited,a.thread,a.parent,EXISTS(SELECT 1 FROM reaction r WHERE r.cid=a.cid AND r.note=i.id) FROM annotation a JOIN item i ON a.note=i.id ORDER BY a.cid");
     rows(out,"cover","SELECT i.path,c.style,c.excerpt,c.seed,c.manual,c.start_offset,c.end_offset FROM note_cover c JOIN item i ON i.id=c.note");
     rows(out,"night","SELECT i.path,n.year FROM annual_night n JOIN item i ON n.note=i.id");
     db.setTransactionSuccessful();
    }finally{db.endTransaction();}
   }
   names.addAll(assets(options));names.add("avatar");names.add("banner");
   long total=0;
   for(String name:names){
    File f=local(name);if(!f.isFile())continue;
    long len=f.length();total+=len;require(len>0&&len<=32L<<20&&total<MAX);
    put(out,new JSONArray().put("asset").put(name).put(len));
    try(InputStream in=new FileInputStream(f)){copy(in,out,len,true);}
   }
   put(out,new JSONArray().put("end"));require(out.size()<MAX-(1<<20));
  }
 }
 void rows(DataOutputStream out,String type,String sql)throws Exception{
  try(Cursor c=db.rawQuery(sql,null)){
   while(c.moveToNext()){
    require(!s.stopped);
    JSONArray row=new JSONArray().put(type);
    for(int i=0;i<c.getColumnCount();i++){
     if(c.isNull(i))row.put(JSONObject.NULL);
     else if(c.getType(i)==Cursor.FIELD_TYPE_INTEGER)row.put(c.getLong(i));
     else row.put(c.getString(i));
    }
    put(out,row);
   }
  }
 }
 SharedPreferences.Editor settings(JSONObject o,int year)throws Exception{
  SharedPreferences.Editor edit=a.prefs.edit();
  edit.putInt(ORIGIN,Math.min(year,firstYear(a,LocalDate.now().getYear())));
  for(int y=year;y<=LocalDate.now().getYear();y++)if(o.optBoolean("year"+y))edit.putBoolean(key+"-annual-complete-"+y,true);
  for(String k:BOOL)if(o.has(k))edit.putBoolean(pref(k),o.getBoolean(k));
  for(String k:INT)if(o.has(k)){
   int n=o.getInt(k);
   require(n>=-1&&n<=100000000);
   if(k.equals("theme"))require(n>=0&&n<a.themes.length);
   if(k.equals("@shareDate")||k.equals("@shareAppearance"))require(n>=0&&n<=2);
   if(k.endsWith("Size"))require(n>=0&&n<=100);
   if(k.startsWith("-styles-"))require(n>=1&&n<=18);
   if(k.startsWith("topicSources"))require(n<=99);
   if(k.startsWith("-trails"))require(n>=0);
   edit.putInt(pref(k),n);
  }
  for(String k:STR)if(o.has(k)){
   String value=o.getString(k);
   if(k.equals("-styles")){
    JSONArray list=new JSONArray(value);require(list.length()<=1000);
    for(int i=0;i<list.length();i++){
     Style st=new Style(list.getJSONArray(i));
     require(st.bg>=0&&st.bg<Style.BG.length&&st.font>=0&&st.font<Style.FONT.length&&st.min>=1&&st.max<=18&&st.min<=st.max&&st.size>0&&st.size<=120);
     require(!st.photo.contains("/")&&!st.face.contains("/"));
    }
   }else if(k.endsWith("Face"))require(!value.contains("/")&&value.length()<512);
   edit.putString(pref(k),value);
  }
  return edit;
 }
 long id(String query,String... args){
  try(Cursor c=db.rawQuery(query,args)){return c.moveToFirst()?c.getLong(0):0;}
 }
 int missing;
 final Map<Long,Long> comments=new HashMap<>();
 void merge(JSONArray r)throws Exception{
  String type=r.getString(0),path=r.getString(1);
  require(path.length()>0&&path.length()<16384&&path.indexOf(0)<0);
  switch(type){
   case "group":db.execSQL("INSERT OR IGNORE INTO shelf(name) VALUES(?)",new Object[]{path});return;
   case "tag":db.execSQL("INSERT OR IGNORE INTO follow_tag VALUES(?)",new Object[]{path});return;
   case "branch":db.execSQL("INSERT OR IGNORE INTO follow_branch VALUES(?)",new Object[]{path});return;
   case "folder":db.execSQL("INSERT OR IGNORE INTO follow VALUES(?)",new Object[]{path});return;
   case "exclude":db.execSQL("INSERT OR IGNORE INTO excluded VALUES(?)",new Object[]{path});return;
   case "board":db.execSQL("UPDATE annual_board SET first_day=coalesce(first_day,?) WHERE path=?",new Object[]{r.getLong(2),path});return;
  }
  require(!path.startsWith("/")&&!("/"+path+"/").contains("/../")&&path.toLowerCase(Locale.ROOT).endsWith(".md"));
  long note=id("SELECT id FROM item WHERE path=? ORDER BY miss,hidden,id LIMIT 1",path);
  if(type.equals("note")){
   if(note==0){
    int cut=path.lastIndexOf('/');
    ContentValues v=new ContentValues();
    v.put("doc","missing:"+UUID.randomUUID());v.put("miss",2);v.put("path",path);
    v.put("folder",cut<0?s.name:path.substring(0,cut));v.put("title",path.substring(cut+1,path.length()-3));
    v.put("summary","");v.put("mtime",0);v.put("bytes",0);note=db.insertOrThrow("item",null,v);
    missing++;
   }
   long saved=r.getLong(3),review=r.getLong(4);
   require(saved>=0&&review>=0);
   db.execSQL("UPDATE item SET liked=max(liked,?),saved=max(saved,?),review=max(review,?),first_day=coalesce(first_day,?) WHERE id=?",
    new Object[]{r.getInt(2)==1?1:0,saved,review,r.isNull(5)?null:r.getLong(5),note});
   if(saved>0&&!r.isNull(6))db.execSQL("INSERT OR IGNORE INTO filing SELECT ?,gid FROM shelf WHERE name=?",new Object[]{note,r.getString(6)});
   return;
  }
  require(note>0);
  if(type.equals("comment")){
   long old=r.getLong(2),created=r.getLong(4),edited=r.getLong(5),root=r.getLong(6),parent=r.getLong(7);
   String body=r.getString(3);require(body.length()<=500000&&old>0&&created>=0&&edited>=0);
   long thread=comments.containsKey(root)?comments.get(root):0;
   long reply=comments.containsKey(parent)?comments.get(parent):thread;
   long cid=id("SELECT cid FROM annotation WHERE note=? AND created=? AND body=? AND thread=? AND parent=? LIMIT 1",
    ""+note,""+created,body,""+thread,""+reply);
   if(cid==0){
    ContentValues v=new ContentValues();v.put("note",note);v.put("body",body);v.put("created",created);v.put("edited",edited);
    v.put("thread",thread);v.put("parent",reply);cid=db.insertOrThrow("annotation",null,v);
   }
   if(root>0&&thread==0)comments.put(root,cid);
   comments.put(old,cid);
   if(r.getInt(8)==1)db.execSQL("INSERT OR IGNORE INTO reaction(note,cid) VALUES(?,?)",new Object[]{note,cid});
  }else if(type.equals("cover")){
   int manual=r.getInt(5);
   if(manual==1)db.execSQL("DELETE FROM note_cover WHERE manual=0 AND note=?",new Object[]{note});
   db.execSQL("INSERT OR IGNORE INTO note_cover(note,style,excerpt,seed,manual,start_offset,end_offset) VALUES(?,?,?,?,?,?,?)",
    new Object[]{note,r.getString(2),r.getString(3),r.getLong(4),manual==1?1:0,r.getInt(6),r.getInt(7)});
  }else if(type.equals("night")){
   db.execSQL("INSERT OR IGNORE INTO annual_night VALUES(?,?)",new Object[]{r.getInt(2),note});
  }else throw new IOException();
 }
 int read(File file)throws Exception{
  missing=0;comments.clear();
  Map<String,File> files=new HashMap<>();
  try(DataInputStream in=stream(file)){
   JSONObject h=header(in),o=h.getJSONObject("settings");
   SharedPreferences.Editor edit=settings(o,h.getInt("year"));
   Set<String> allowed=assets(o);allowed.add("avatar");allowed.add("banner");
   synchronized(Store.lock){
    db.beginTransactionNonExclusive();
    try{
     while(true){
      require(!s.stopped);
      JSONArray row=new JSONArray(get(in));
      if("end".equals(row.getString(0)))break;
      if(!"asset".equals(row.getString(0))){merge(row);continue;}
      String name=row.getString(1);long len=row.getLong(2);
      require(allowed.remove(name)&&len>0&&len<=32L<<20);
      File tmp=File.createTempFile("asset-",".tmp",a.getCacheDir());
      files.put(name,tmp);
      try(FileOutputStream dst=new FileOutputStream(tmp)){copy(in,dst,len,true);}
      if(name.startsWith("f_"))require(new Typeface.Builder(tmp).build()!=null);
      else{
       BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
       BitmapFactory.decodeFile(tmp.getPath(),bounds);
       int limit=name.equals("avatar")||name.equals("banner")?4096:65535;
       require(bounds.outWidth>0&&bounds.outHeight>0&&bounds.outWidth<=limit&&bounds.outHeight<=limit);
      }
     }
     require(in.read()==-1&&!s.stopped);
     // Apply merged exclusions on the first frame after the activity reloads.
     try(Cursor folders=db.rawQuery("SELECT path FROM excluded",null)){
      while(folders.moveToNext()){
       String prefix=folders.getString(0);
       Object[] bounds={prefix+"/",prefix+"0"};
       db.execSQL("UPDATE item SET hidden=1 WHERE path>=? AND path<?",bounds);
       db.execSQL("DELETE FROM annual_board WHERE path>=? AND path<?",bounds);
      }
     }
     for(Map.Entry<String,File> entry:files.entrySet()){
      File dest=local(entry.getKey());
      if(dest.exists()&&dest.getParentFile().equals(a.covers.dir))continue;
      require(entry.getValue().renameTo(dest));
     }
     db.setTransactionSuccessful();
    }finally{db.endTransaction();}
    edit.apply();s.shelfNames=null;s.shelfCounts=null;s.notesRevision++;
   }
   return missing;
  }finally{for(File tmp:files.values())tmp.delete();comments.clear();}
 }
}
