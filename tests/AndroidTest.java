package app.weizhuang.biji;
import android.content.ContentValues;
import android.net.Uri;
import android.graphics.*;
import android.os.Looper;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,manifest=Config.NONE)
public class AndroidTest {
 @Test @Config(qualifiers="w320dp-h480dp-mdpi",fontScale=2f) public void compactControls96()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="compact96";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();a.palette();
   ImageExport e=new ImageExport(a);e.title="城市散步手记";
   for(int d:new int[]{1,2,3,4,5,6,6,5,4,3,2,1}){
    e.headings.put(e.lines.size(),d);e.lines.add("沿河走一段");e.lines.add("傍晚，水面上映着路灯的倒影。");
   }
   e.labels.addAll(e.lines);e.last=e.lines.size()-1;e.choose();e.render.run();
   android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
   e.styleTab.performClick();capture(panel,320,480,"/tmp/style96.png");
   assertTrue(e.scroll.getHeight()>=a.dp(90));assertTrue(e.menu);
   for(android.widget.TextView t:new android.widget.TextView[]{e.heading,e.author,e.followTheme,e.fontTab,e.saveAction,findText(panel,"取消")}){
    assertEquals(t.getText().toString(),1,t.getLineCount());assertEquals(0,t.getLayout().getEllipsisCount(0));
    assertTrue(t.getLayout().getHeight()<=t.getHeight());
   }
   // The test measures the content at a simulated size, independently of the window decor.
   Rect bounds=new Rect();e.saveAction.getDrawingRect(bounds);
   ((android.view.ViewGroup)panel).offsetDescendantRectToMyCoords(e.saveAction,bounds);
   assertTrue(new Rect(0,0,panel.getWidth(),panel.getHeight()).contains(bounds));
   assertTrue(bounds.height()>=a.dp(44));
   e.pick.performClick();assertTrue(e.picking);e.expandIcon.performClick();
   assertFalse(e.picking);assertTrue(e.expanded);
   e.collapseIcon.performClick();e.pick.performClick();e.depthButtons[3].performClick();await75(a);
   capture(panel,320,480,"/tmp/split96.png");
   assertTrue(e.separate);assertTrue(e.scroll.getHeight()>=a.dp(90));assertTrue(e.shareAction.isShown());
   capture(panel,320,720,"/tmp/tall96.png");
   assertEquals(e.standard.getHeight(),((android.view.View)e.standard.getParent()).getHeight());
   a.ux.dismiss();a.prefsPage();settle(a);capture(a.root,320,480,"/tmp/settings96.png");
   android.widget.TextView status=findText(a.root,FontPage.name(a.covers,FontPage.reading(a))+" · 跟随系统");
   assertNotNull(status);
   for(int i=0;i<status.getLineCount();i++)assertEquals(0,status.getLayout().getEllipsisCount(i));
   setting(a,"笔记字体与字号");assertNotNull(a.fontPage);a.fontPage.leave(false);
  }finally{a.disconnect();}
 }
 @Test @Config(qualifiers="w320dp-h720dp-night-mdpi") public void shareAppearance95()throws Exception{
  for(boolean system:new boolean[]{false,true}){
   for(int theme:new int[]{Main.SHELL_THEME,3})assertEquals(system,ReadingColors.isDark(theme,"obsidian",system));
   assertFalse(ReadingColors.isDark(1,"dark",system));
   assertTrue(ReadingColors.isDark(2,"moonstone",system));
   for(String token:new String[]{"system",null,""})assertEquals(system,ReadingColors.isDark(0,token,system));
   for(String token:new String[]{"dark","obsidian"})assertTrue(ReadingColors.isDark(0,token,system));
   for(String token:new String[]{"light","moonstone"})assertFalse(ReadingColors.isDark(0,token,system));
  }
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="share95";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/share95"),a.key);
  try{
   Vault vault=s.vault=new Vault(s);
   a.prefs.edit().putBoolean("shareNight",false).remove("shareAppearance").apply();
   a.palette();assertTrue(a.dark);
   Picture pic=new Picture();pic.beginRecording(320,160);pic.endRecording();
   ImageExport e=new ImageExport(a);e.source=pic;e.block(0,123,"标题","分享一张卡片");e.ready();
   assertTrue(e.followTheme.isSelected());assertTrue(e.night);
   e.styleTab.performClick();e.render.run();assertNotNull(e.plan);
   capture(a.ux.dialog.findViewById(android.R.id.content),320,720,"/tmp/appearance95.png");
   assertEquals(0,e.followTheme.getLayout().getEllipsisCount(0));
   assertEquals(a.readerPaper,e.plan.card.paper);
   ExportPlan first=e.plan;e.theme.performClick();assertSame(first,e.plan);assertTrue(e.theme.isSelected());
   e.light.performClick();e.render.run();assertFalse(e.night);assertTrue(a.dark);
   assertEquals(ReadingColors.LIGHT,e.plan.card.paper);assertEquals(1,a.prefs.getInt("shareAppearance",-1));
   assertEquals(1,new Migration(a).prefs().getInt("@shareAppearance"));
   a.ux.dismiss();
   a.prefs.edit().putInt(a.key+"theme",0).apply();
   vault.theme="obsidian";
   vault.palette.put("background-primarytrue",0xff202c39);vault.palette.put("text-normaltrue",0xff202c39);
   vault.palette.put("interactive-accenttrue",0xff91e5c3);vault.palette.put("background-secondarytrue",Color.WHITE);
   vault.palette.put("background-primaryfalse",0xfffff4dd);vault.palette.put("interactive-accentfalse",0xffefece1);
   a.palette();
   ImageExport again=new ImageExport(a);again.source=pic;again.block(0,120,"正文","正文");again.ready();
   assertTrue(again.light.isSelected());assertFalse(again.night);assertEquals(0xfffff4dd,again.cardColors().paper);
   assertTrue(ReadingColors.contrast(again.cardColors().accent,again.cardColors().paper)>=4.5f);
   again.followTheme.performClick();again.render.run();assertTrue(again.night);
   ReadingColors colors=again.cardColors();assertSame(colors,again.plan.card.colors);
   assertEquals(0xff202c39,colors.paper);assertEquals(a.readerPaper,colors.paper);assertEquals(0xff91e5c3,colors.accent);
   assertTrue(ReadingColors.contrast(colors.ink,colors.paper)>=4.5f);
   assertTrue(ReadingColors.contrast(colors.ink,colors.panel)>=4.5f);
   assertTrue(colors.web(a).contains("#91e5c3"));
   for(boolean preview:new boolean[]{false,true}){
    Bitmap b=again.output(preview);assertEquals(colors.paper,b.getPixel(0,0));b.recycle();
   }
   assertEquals(0,a.prefs.getInt("shareAppearance",-1));
   a.ux.dismiss();vault.theme="moonstone";a.palette();
   ImageExport changed=new ImageExport(a);changed.source=pic;changed.block(0,120,"正文","正文");changed.ready();
   assertFalse(changed.night);assertTrue(changed.followTheme.isSelected());assertEquals(a.readerPaper,changed.cardColors().paper);
  }finally{a.ux.dismiss();s.db.close();}
 }
 @Test @Config(qualifiers="w390dp-h812dp-mdpi") public void transfer91()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="source91";
  Store src=a.store=new Store(a,Uri.parse("content://demo/tree/source91"),a.key);
  Store dst=new Store(a,Uri.parse("content://demo/tree/target91"),"target91");
  try{
   src.config();a.covers.open();
   a.prefs.edit().putString(a.key+"nick","迟夏").putInt(Migration.ORIGIN,2024).putBoolean(a.key+"-external",true).putBoolean(a.key+"-annual-complete-2025",true).apply();
   assertEquals(2024,Migration.firstYear(a,2026));
   a.libraries.entries.put(src.tree,"source91");
   assertTrue(new Migration(a).insideLibrary(android.provider.DocumentsContract.buildDocumentUri("demo","source91/backup.kukuo")));
   assertFalse(new Migration(a).insideLibrary(android.provider.DocumentsContract.buildDocumentUri("demo","outside/backup.kukuo")));
   src.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary,liked,saved,review,first_day) VALUES(1,'old','书/猫.md','书','猫','private-body-test',1,21,32,134)");
   src.db.execSQL("INSERT INTO item(id,doc,path,folder,title,liked) VALUES(2,'gone','书/狗.md','书','狗',1)");
   src.db.execSQL("INSERT INTO shelf(name) VALUES('动物')");
   src.db.execSQL("INSERT INTO filing VALUES(1,1)");
   src.db.execSQL("INSERT INTO annotation(cid,note,body,created) VALUES(1,1,'批注',90)");
   src.db.execSQL("INSERT INTO annotation(cid,note,body,created,parent,thread) VALUES(2,1,'回复',93,1,1)");
   src.db.execSQL("INSERT INTO reaction(note,cid) VALUES(1,2)");
   src.db.execSQL("INSERT INTO follow_tag VALUES('动物/猫')");
   src.db.execSQL("INSERT INTO note_cover VALUES(1,'style','文字',-3,1,1,5)");
   src.db.execSQL("INSERT INTO annual_night VALUES(2025,1)");
   assertTrue(Portrait.save(a,a.key,true,Bitmap.createBitmap(20,20,Bitmap.Config.ARGB_8888)));
   java.io.File file=java.io.File.createTempFile("test",".kukuo",a.getCacheDir());
   Migration source=new Migration(a);source.menu();assertNotNull(a.ux.dialog);capture(a.ux.dialog.findViewById(android.R.id.content),390,660,"/tmp/move91.png");a.ux.dismiss();
   source.write(new java.io.FileOutputStream(file));
   try(java.io.DataInputStream in=Migration.stream(file)){assertEquals("source91",Migration.header(in).getString("vault"));}
   a.key="target91";a.store=dst;a.prefs.edit().remove(Migration.ORIGIN).apply();
   dst.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary,review) VALUES(10,'new','书/猫.md','书','新标题','local',43)");
   dst.db.execSQL("INSERT INTO annotation(cid,note,body,created) VALUES(1,10,'原批注',1)");
   Migration m=new Migration(a);
   assertEquals(1,m.read(file));assertEquals(0,m.read(file));
   assertEquals(3,m.id("SELECT count(*) FROM annotation"));
   assertEquals(1,m.id("SELECT count(*) FROM annotation a JOIN reaction r ON r.note=a.note AND r.cid=a.cid JOIN annotation p ON p.cid=a.parent WHERE a.note=10 AND a.body='回复' AND p.body='批注' AND a.thread=p.cid"));
   assertEquals(1,m.id("SELECT count(*) FROM filing f JOIN shelf g ON f.gid=g.gid WHERE f.note=10 AND name='动物'"));
   assertEquals(1,m.id("SELECT count(*) FROM item WHERE id=10 AND liked=1 AND review=43 AND saved=21 AND first_day=134 AND doc='new' AND summary='local'"));
   assertEquals(1,dst.missingCount());assertEquals(10,m.id("SELECT note FROM note_cover WHERE manual=1"));
   assertEquals(10,m.id("SELECT note FROM annual_night"));assertEquals(1,m.id("SELECT count(*) FROM follow_tag"));
   assertFalse(a.prefs.getBoolean(a.key+"-external",false));assertEquals("迟夏",a.ux.nickname());
   assertTrue(a.prefs.getBoolean(a.key+"-annual-complete-2025",false));assertNotNull(Portrait.load(a,a.key,true));
   assertEquals(2024,Migration.firstYear(a,2026));
   dst.db.execSQL("DELETE FROM follow_tag");
   try(java.io.RandomAccessFile f=new java.io.RandomAccessFile(file,"rw")){f.setLength(f.length()-6);}
   try{m.read(file);fail("truncated");}catch(java.io.IOException expected){}
   assertEquals(0,m.id("SELECT count(*) FROM follow_tag"));
  }finally{a.ux.dismiss();src.db.close();dst.db.close();}
 }
 long epoch75(int y,int m,int d,int hour){
  return java.time.LocalDateTime.of(y,m,d,hour,0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
 }
 void await75(Main a)throws Exception{
  a.index.submit(()->{}).get();idle(a);
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(220,java.util.concurrent.TimeUnit.MILLISECONDS);
 }
 public static class AnnualFiles extends Fake {
  long night;boolean deleted,fail,extra;
  public android.database.Cursor query(Uri uri,String[] fields,String filter,String[] args,String order){
   android.database.MatrixCursor c=new android.database.MatrixCursor(fields);
   if(fields.length==1){c.addRow(new Object[]{"demo"});return c;}
   if(fields.length==2)return c;
   String folder=android.provider.DocumentsContract.getDocumentId(uri);
   if(folder.equals("demo")){
    String dir=android.provider.DocumentsContract.Document.MIME_TYPE_DIR;
    for(String name:new String[]{"模板","排除","白板"})c.addRow(new Object[]{name,name,dir,0,0});
    if(extra)c.addRow(new Object[]{"other","新笔记.md","text/plain",System.currentTimeMillis(),100});
    c.addRow(new Object[]{"note","散步.MD","text/plain",night-3600000,200});
    for(String name:new String[]{"花.png","声音.mp3","资料.PDF","剪辑.mov","导出.canvas.bak","附件.md.zip","日记.txt",".隐藏.canvas","图表.svg","清单.base"})
     c.addRow(new Object[]{name,name,"application/octet-stream",night+60000,123});
    if(fail)c.addRow(new Object[]{null,"异常.md","text/plain",0,0});
   }else if(!deleted)c.addRow(new Object[]{folder,folder+"构思.CANVAS","application/json",night,200});
   return c;
  }
 }
 @Test public void annualFiles78()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="annualFiles78";
  AnnualFiles docs=Robolectric.buildContentProvider(AnnualFiles.class).create("files78").get();
  docs.night=epoch75(2026,6,6,3);
  Store s=a.store=new Store(a,Uri.parse("content://files78/tree/demo"),a.key){
   String raw(String doc,int limit,ContentValues metadata){if(doc.equals("actual"))return "---\ncreated: 2026-01-02\n---\n正本";assertEquals("note",doc);return "---\ncreated: 2026-04-04\n---\n正文";}
  };
  java.time.ZoneId zone=java.time.ZoneId.systemDefault();long now=epoch75(2026,12,30,12);
  java.util.concurrent.Callable<Void> scan=()->{s.inventory(false,()->{});return null;};
  try{
   s.config();a.covers.open();s.vault.templateDirs.add("模板");s.exclude(Collections.singleton("排除"));
   for(int i=0;i<2;i++)a.index.submit(scan).get();
   assertEquals(1,s.count());
   assertEquals(1,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM image",null));
   assertEquals(1,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM annual_board",null));
   s.db.execSQL("INSERT INTO item(doc,path,birth,mtime,liked) VALUES('stale','旧.pdf',20260421,?,1)",new Object[]{docs.night+5000});
   YearBook b=new YearBook(s,2026,zone,now,()->false);b.read();
   assertEquals(2,b.total);assertEquals(1,b.boards);assertEquals(1,b.created);assertEquals(1,b.dated);
   assertTrue(b.opening().contains("今年至少新增 1 篇"));
   assertTrue(b.nightNote.board());assertEquals("白板构思",b.nightNote.cardTitle());
   assertEquals("03:00",b.nightClock());assertEquals("白板最后修改",b.nightSource);
   s.db.execSQL("DELETE FROM item WHERE doc='stale'");
   docs.deleted=docs.fail=true;
   try{a.index.submit(scan).get();fail();}catch(java.util.concurrent.ExecutionException expected){assertTrue(expected.getCause() instanceof java.io.IOException);}
   b=new YearBook(s,2026,zone,now,()->false);b.read();assertEquals(2,b.total);
   docs.fail=false;a.index.submit(scan).get();
   b=new YearBook(s,2026,zone,now,()->false);b.read();
   assertEquals(1,b.total);assertEquals(0,b.boards);assertEquals("今年新增",b.additionLabel());
   b=new YearBook(s,2025,zone,now,()->false);b.read();
   assertTrue(b.opening().contains("2025 年新增 0 篇"));assertTrue(b.nightClock().isEmpty());
   s.db.execSQL("UPDATE item SET birth=0");
   b=new YearBook(s,2026,zone,now,()->false);b.read();
   assertTrue(b.opening().contains("今年改过的笔记 1 篇"));assertTrue(YearStage.data(b).isNull("created"));
   assertEquals(0,YearBook.namedDate("202602301100.md"));
   assertEquals(0,YearBook.namedDate("20260101259000.md"));
   s.db.execSQL("UPDATE item SET path='日记/20260101120000123.md',mtime=?",new Object[]{docs.night});
   b=new YearBook(s,2026,zone,now,()->false);b.read();
   assertEquals("今年改过的笔记",b.additionLabel());assertEquals(1,b.estimated);assertFalse(b.hasCount());
   assertEquals(0,b.created);assertEquals(1,b.displayed());
   s.db.execSQL("INSERT INTO item(doc,path,birth,mtime) VALUES('actual','正本.md',20260102,?)",new Object[]{docs.night});
   b=new YearBook(s,2026,zone,now,()->false);b.read();
   assertEquals(1,b.estimated);assertEquals(1,b.displayed());assertEquals("今年至少新增",b.additionLabel());
   s.db.execSQL("UPDATE item SET first_day=? WHERE doc='note'",new Object[]{java.time.LocalDate.of(2026,1,3).toEpochDay()});
   b=new YearBook(s,2026,zone,now,()->false);b.read();
   assertEquals(0,b.estimated);assertEquals(1,b.observedYear);assertEquals(1,b.displayed());
   assertEquals(1,YearStage.data(b).getInt("created"));assertEquals(1,YearStage.data(b).getInt("observed"));
   s.db.execSQL("DELETE FROM item WHERE doc='actual'");s.db.execSQL("UPDATE item SET first_day=NULL");
   b=new YearBook(s,2026,zone,now,()->false);b.read();
   s.db.execSQL("UPDATE item SET saved=?,cover='photo.jpg'",new Object[]{docs.night});
   b=new YearBook(s,2026,zone,now,()->false);b.read();
   assertEquals(1,b.spread.size());assertNull(b.spread.get(0).cover);
   assertEquals("saved",b.letter.effect);assertEquals(1,YearStage.data(b).getJSONArray("spread").length());
   s.db.execSQL("UPDATE item SET birth=20250101");
   b=new YearBook(s,2026,zone,now,()->false);b.read();
   assertEquals(0,b.estimated);assertEquals(0,b.displayed());
   s.db.execSQL("DELETE FROM item");docs.deleted=false;
   s.db.execSQL("INSERT INTO annual_board(path,mtime) VALUES('白板/新建.canvas',?)",new Object[]{docs.night});
   b=new YearBook(s,2026,zone,now,()->false);b.read();assertEquals(1,b.total);assertEquals(1,b.boards);
   assertEquals("新建",b.covers.get(0).cardTitle());assertFalse(b.hasCount());
   s.exclude(Collections.singleton("白板"));
   b=new YearBook(s,2026,zone,now,()->false);b.read();assertEquals(0,b.total);
  }finally{s.db.close();}
 }
 @Test public void arrivals83()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="arrivals83";
  AnnualFiles docs=Robolectric.buildContentProvider(AnnualFiles.class).create("files83").get();
  docs.night=System.currentTimeMillis()-1000;
  Store s=a.store=new Store(a,Uri.parse("content://files83/tree/demo"),a.key){
   String raw(String doc,int limit,ContentValues metadata){return "正文 "+doc;}
  };
  java.util.concurrent.Callable<Void> scan=()->{s.inventory(false,()->{});return null;};
  try{
   s.config();a.covers.open();a.index.submit(scan).get();
   assertEquals(0,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(first_day) FROM item",null));
   assertEquals(0,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(first_day) FROM annual_board",null));
   docs.extra=true;a.index.submit(scan).get();a.index.submit(scan).get();
   assertEquals(1,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(first_day) FROM item",null));
   YearBook b=new YearBook(s,java.time.LocalDate.now().getYear(),java.time.ZoneId.systemDefault(),System.currentTimeMillis(),()->false);b.read();
   assertEquals(1,b.observedYear);assertEquals("今年初次见面",b.additionLabel());assertTrue(YearStage.data(b).isNull("created"));
  }finally{s.db.close();}
 }
 @Test public void observation83(){
  FileBirth probe=new FileBirth();
  for(int i=0;i<12;i++){assertTrue(probe.due());assertEquals(0,probe.result(FileBirth.NO_BIRTH));}
  for(int i=0;i<255;i++)assertFalse(probe.due());
  assertTrue(probe.due());assertEquals(555,probe.result(555));assertTrue(probe.due());
  long t=epoch75(2026,1,1,12);
  assertEquals(0,Store.observationDay(0,t,1));
  assertEquals(0,Store.observationDay(t+1,t,1));
  assertEquals(0,Store.observationDay(t-1000,t,50));
  assertTrue(Store.observationDay(t-1000,t,49)>0);
 }
 @Test public void fileDates81()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="dates81";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/dates81"),a.key);
  java.time.ZoneId z=java.time.ZoneId.systemDefault();
  long t=epoch75(2026,1,1,12),now=epoch75(2026,12,31,20);
  assertEquals(0,FileBirth.inspect(null));
  try{
   s.config();a.covers.open();
   long[] dates={t,t+60000,t+120000,t+180000,t+180004,t+180006,now+1,t+270000,0};
   for(int j=0;j<dates.length;j++)s.db.execSQL("INSERT INTO item(doc,path,birth,btime,mtime) VALUES(?,?,?,?,?)",
    new Object[]{"doc"+j,j==1?"20240101143000.md":"书"+j+".md",j==2?20250101:0,dates[j],j==7?t:now});
   s.db.execSQL("INSERT INTO annual_board(path,mtime,btime) VALUES('墙.canvas',?,?)",new Object[]{now,t+360000});
   YearBook b=new YearBook(s,2026,z,now,()->false);b.read();
   assertEquals(10,b.total);assertEquals(10,b.checked);assertEquals(9,b.returned);
   assertEquals(2,b.invalid);assertEquals(3,b.clustered);assertEquals(3,b.localYear);
   assertEquals(0,b.inferred);assertEquals(1,b.dated);assertEquals(3,b.displayed());
   assertEquals("今年至少新增",b.additionLabel());
   s.db.execSQL("UPDATE item SET btime=NULL");
   s.db.execSQL("UPDATE annual_board SET btime=0");
   b=new YearBook(s,2026,z,now,()->false);b.read();
   assertEquals(1,b.checked);assertEquals(0,b.returned);assertEquals("今年改过的笔记",b.additionLabel());
  }finally{s.db.close();}
 }
 @Test @Config(qualifiers="w390dp-h812dp-mdpi") public void annual77()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="annual77";
  String album="![[a.jpg]]\n![青梅](b.png)\n![[c.jpeg|200]]\n![[d.gif]]\n![[e.webp]]";
  assertTrue(Notes.album(album));
  assertFalse(Notes.album("~~~\n"+album+"\n~~~"));
  assertFalse(Notes.album(album.replace("e.webp","a.jpg")));
  assertFalse(Notes.album(album.replace("e.webp","note.md")));
  assertFalse(Notes.album(album.replace("e.webp","https://invalid/e.png")));
  assertEquals(20240229,Notes.birth("---\n创建日期: 2024-02-29\n---\n正文"));
  assertEquals(0,Notes.birth("---\ncreated: 2025-02-29\n---\n正文"));
  assertEquals(0,Notes.birth("---\ncreated: 2025-02-28"));
  assertEquals(0,Notes.birth("---\ndate: 2025-02-28\n---\n正文"));
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/annual77"),a.key){
   String raw(String doc,int limit,ContentValues metadata){return doc.equals("5")?album:"风吹过来，窗边那盏灯晃了晃。";}
  };
  s.config();a.covers.open();
  try{
   String[] names={"沿河走一走","窗边的小灯","月亮面包店","夏日记事","一卷胶片","石桥上的薄雾","雨过天晴","猫咪自拍机","风筝的尾巴","准备过冬的小树","天台的风","十二月的梦"};
   String[] words={"沿着河边慢慢走回家。","这盏小灯，留给一场好梦。","把月亮做成面包。","把蝉声装进口袋。","胶卷里的好天气。","雾把桥藏起来了。","雨水落在树梢。","猫咪按下了快门。","跟着风走。","新叶子小到要凑近了看。","去天台吹吹风。","下雪的声音。"};
   s.db.beginTransaction();
   try{
    for(int i=1;i<=4211;i++){
     String dir=i==1?"日记/四季/秋天/散步/南岸/河畔":i<=12?"生活":"日记",name=i<=12?names[i-1]:"手记 "+i;
     s.db.execSQL("INSERT INTO item(id,doc,path,folder,samples,mtime,bytes,birth,album,liked) VALUES(?,?,?,?,?,?,?,?,?,?)",
       new Object[]{i,""+i,dir+"/"+name+".md",dir,i<=12?words[i-1]:name,epoch75(2026,1+(i-1)%12,12,i==2?3:12)+(i==2?17*60000:0),100,i<=730?20260101:20250302,i==5?1:0,i==3?1:0});
     if(i<=12)s.db.execSQL("INSERT INTO annotation(note,created,body) VALUES(?,?,?)",new Object[]{i,epoch75(2026,i,1,14),i==10?"新叶子已经长到窗台外面了。":"夹在这一页。"});
    }
    s.db.execSQL("INSERT INTO annotation(note,created,body) VALUES(10,?,'小树能过冬吗？')",new Object[]{epoch75(2025,12,12,12)});
    s.db.execSQL("INSERT INTO note_tag VALUES('摄影',8),('摄影/胶片',8),('猫咪',8),('手工',8)");
    s.db.setTransactionSuccessful();
   }finally{s.db.endTransaction();}
   a.calendar=()->java.time.LocalDate.of(2026,12,26);
   YearPages v=new YearPages(a);v.open();v.load(2026);await75(a);
   YearBook b=v.book;
   for(int direction:new int[]{-1,1}){
    v.pageShown();
    for(int action:new int[]{0,2,1}){
     android.view.MotionEvent e=android.view.MotionEvent.obtain(0,action==0?0:100,action,500+(action==0?0:direction*350),400,0);
     v.host.dispatchTouchEvent(e);e.recycle();
    }
    assertEquals(direction<0?1:0,v.page);
   }
   assertEquals(4211,b.dated);assertEquals(730,b.created);assertEquals(351,b.layers());
   assertEquals(3,b.folderCount);
   assertEquals(9,v.deck.size());assertEquals("shelf",v.story(v.deck.get(1)).effect);
   assertEquals("deep",v.story(v.deck.get(2)).effect);
   assertEquals("tags",v.story(v.deck.get(4)).effect);assertFalse(b.surprise.main.contains("/胶片"));
   assertEquals("photos",v.story(v.deck.get(3)).effect);assertEquals("好多图",v.story(v.deck.get(3)).head);
   assertEquals(Arrays.asList("a.jpg","b.png"),b.photoNames);
   assertEquals("heart",v.story(v.deck.get(5)).effect);
   assertEquals("03:17",b.nightClock());
   assertTrue(b.covers.size()>=9&&b.covers.size()<=20);
   assertEquals("书架上共有 4,211 篇笔记\n"+(v.current==2026?"今年":"2026 年")+"新增 730 篇",b.opening());
   org.json.JSONObject data=YearStage.data(b);
   assertFalse(data.has("wall"));assertFalse(data.has("sources"));
   assertEquals(4211,data.getInt("n"));assertEquals(730,data.getInt("created"));
   assertFalse(data.toString().contains("content://"));
   for(int i=0;i<v.deck.size();i++){
    YearBook.Story card=v.story(v.deck.get(i));
    org.json.JSONObject payload=YearStage.page(b,card,"",i);
    assertEquals(card.note!=null,payload.getInt("id")>=0);assertNotEquals("wall",card.effect);
    if(i==8){
     assertTrue(card.quote.isEmpty());assertEquals("03:17",payload.getString("clock"));
     assertEquals("窗边的小灯",payload.getString("title"));assertFalse(payload.toString().contains("风吹过来"));
    }
   }
   for(int j=0;j<4;j++){v.pageShown();v.move(1);}assertNull(findText(v.shell,"点开看看"));assertNotNull(findText(v.shell,"“猫咪自拍机”"));
   v.share();v.back();
   s.db.execSQL("UPDATE item SET birth=20270101 WHERE id=2");
   v.load(2026);await75(a);
   assertEquals(4210,v.book.dated);assertTrue(v.book.opening().contains("至少新增 729 篇"));
   assertEquals(729,YearStage.data(v.book).getInt("created"));
   assertEquals(0,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM note_cover",null));
   v.dialog.dismiss();await75(a);assertNull(v.stage.web);
  }finally{a.ux.dismiss();s.db.close();}
 }
 @Test @Config(qualifiers="w390dp-h812dp-mdpi") public void annual75()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="annual75";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/annual75"),a.key){
   String raw(String doc,int limit,ContentValues metadata){return doc.equals("2")?"试拍成功。照片里有 98% 是鼻子。":"这是一页正文，写了点小事。";}
  };
  s.config();a.covers.open();
  try{
   String[] titles={"窗边的小树","猫咪自拍机","沿河走一走","石桥上的薄雾","面包店的春天","新长出的薄荷","日落以前","夏日记事","有风的一天","一张旧照片","新书架","十二月的梦"};
   s.db.beginTransaction();
   try{
    for(int j=1;j<=4211;j++){
     String text=j<=12?titles[j-1]:"笔记 "+j;
     s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,samples,mtime,bytes) VALUES(?,?,?,?,?,?,?,?)",new Object[]{j,""+j,"日记/"+text+".md","日记","错误的 H1",text+"\n"+new String[]{"新叶子小到要凑近了看。","把镜头往左移一点。","河水映着清晨的天空。","太阳出来了。","今天出炉的是吐司。","薄荷又长高了一点。","风把云吹散了。","雨落在树梢。","一起去放风筝。","胶卷里的日子。","格子里多了一本书。","第一场雪。"}[(j-1)%12],epoch75(2026,2,9,1),45});
     if(j<=12)s.db.execSQL("INSERT INTO annotation(note,created,body) VALUES(?,?,?)",new Object[]{j,epoch75(2026,j,1,j==1?3:11),j==1?"今年已经长到窗台外面了。":"这一页夹着一张纸条。"});
    }
    s.db.execSQL("INSERT INTO annotation(note,created,body) VALUES(1,?,'不知道它能不能活过冬天。')",new Object[]{epoch75(2022,3,17,4)});
    s.db.execSQL("INSERT INTO note_tag VALUES('摄影',2),('猫咪',2),('3D 打印',2),('旅行',3),('摄影',4)");
    s.db.execSQL("UPDATE item SET liked=1,saved=? WHERE id=4",new Object[]{epoch75(2026,1,6,9)});
    s.db.execSQL("UPDATE item SET cover='photo.png',path='散步/黄昏的河边亮起了小灯.md' WHERE id=20");
    s.db.setTransactionSuccessful();
   }finally{s.db.endTransaction();}
   long start=System.nanoTime();
   a.calendar=()->java.time.LocalDate.of(2026,12,26);
   YearPages v=new YearPages(a);v.open();v.load(2026);await75(a);
   System.out.println("YEAR75 4211 incl. idle and UI: "+(System.nanoTime()-start)/1000000+" ms");
   assertNotNull(v.book);assertEquals(4211,v.book.total);assertEquals(4211,v.book.sameSecond);
   assertTrue(v.book.nightComment);assertEquals(12,v.book.comments);
   assertEquals("猫咪自拍机",v.book.surprise.title);assertTrue(v.book.surprise.quote.contains("试拍成功"));
   assertTrue(v.book.letter.quote.contains("2022.03.17"));assertTrue(v.book.letter.quote.contains("窗台"));
   android.view.View root=v.dialog.findViewById(android.R.id.content);
   assertEquals(9,v.deck.size());assertEquals("夜间批注",v.book.nightSource);assertTrue(v.ending().quote.isEmpty());
   assertEquals(0,v.book.nightFile);assertEquals(1,v.book.nightNote.id);
   capture(root,390,812,"/tmp/year76-start.png");
   assertNull(findText(root,"卡片数 9"));assertEquals(1,v.book.hearts.size());
   v.share();await75(a);assertTrue(v.details);assertNotNull(v.export.result);
   assertEquals(840,v.export.result.getWidth());v.export.start(true);
   for(int pass=0;pass<10;pass++)await75(a);
   assertEquals(1680,v.export.result.getWidth());assertTrue(v.export.send.isEnabled());
   v.back();assertNull(v.export);assertEquals(0,v.page);
   v.pageReady=false;v.updateNavigation();
   v.move(1);assertEquals(0,v.page);assertEquals(android.view.View.INVISIBLE,v.swipeHint.getVisibility());
   v.progress.getChildAt(8).performClick();assertEquals(0,v.page);
   v.pageShown();assertEquals(android.view.View.VISIBLE,v.swipeHint.getVisibility());
   assertEquals("滑动翻页",v.swipeHint.getText().toString());
   assertNull(findText(v.header,"滑动翻页"));
   capture(root,390,812,"/tmp/year92-hint.png");
   if(v.swipeHint.getParent()==v.host){
    float unit=Math.min(v.host.getWidth()/420f,v.host.getHeight()/680f);
    assertEquals(v.host.getWidth()/2f+102*unit,v.swipeHint.getX()+v.swipeHint.getWidth()/2f,1f);
    assertEquals(v.host.getHeight()/2f+305*unit,v.swipeHint.getY()+v.swipeHint.getHeight()/2f,1f);
    assertEquals(0xffded6f5,v.swipeHint.getCurrentTextColor());
    assertTrue(v.swipeHint.getTop()>v.host.getHeight()*.8f);
    assertTrue(v.swipeHint.getLeft()>v.host.getWidth()/2);
    assertTrue(v.swipeHint.getBottom()<=v.host.getHeight());
   }
   v.move(8);assertEquals(0,v.page);
   for(int i=0;i<5;i++){
    if(i>0){v.pageShown();v.move(1);}await75(a);
    assertEquals(i,v.page);
    if(i==4)assertNotNull(findText(root,"“猫咪自拍机”"));
   }
   v.about();assertTrue(v.details);v.back();assertEquals(4,v.page);
   assertNull(findText(root,"上一页"));assertNull(findText(root,"下一页  ›"));
   assertEquals(9,v.progress.getChildCount());
   v.pageShown();v.progress.getChildAt(8).performClick();assertEquals(4,v.page);
   for(int i=5;i<=8;i++){v.pageShown();v.progress.getChildAt(i).performClick();assertEquals(i,v.page);}
   assertNull(v.swipeHint);assertNull(findText(root,"查看笔记"));
   v.finishNight();v.load(2026);await75(a);assertEquals(8,v.page);assertTrue(v.finished);
   v.progress.getChildAt(3).performClick();assertEquals(3,v.page);
   v.progress.getChildAt(8).performClick();assertEquals(8,v.page);
   findText(root,"重新播放").performClick();assertEquals(0,v.page);
   v.progress.getChildAt(3).performClick();assertEquals(0,v.page);assertFalse(v.finished);
   int earliest=Migration.firstYear(a,2026);
   v.load(earliest-1);assertEquals(2026,v.year);
   v.about();assertNull(findText(root,String.valueOf(earliest-1)));v.back();
   a.prefs.edit().putInt(Migration.ORIGIN,2025).apply();v.load(2025);await75(a);assertFalse(v.finished);assertEquals(0,v.page);assertEquals(0,v.book.comments);assertFalse(v.book.nightComment);
   assertFalse(v.book.nightChange);
   v.dialog.dismiss();await75(a);assertNull(v.book);
   assertEquals(0,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM note_cover",null));
   assertEquals(0,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM item WHERE review>0",null));
  }finally{a.ux.dismiss();s.db.close();}
 }
 @Test @Config(qualifiers="w320dp-h620dp-mdpi") public void yearEdges75()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="edges75";a.dark=true;
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/edges75"),a.key){
   String raw(String doc,int limit,ContentValues metadata){return "---\ncreated: 2022-03-17\n---\n一杯清茶。";}
  };
  s.config();s.vault.templateDirs.add("模版");a.covers.open();
  try{
   long now=epoch75(2027,1,1,1),start=epoch75(2026,1,1,0),end=epoch75(2027,1,1,0);
   java.time.ZoneId z=java.time.ZoneId.systemDefault();
   YearBook empty=new YearBook(s,2026,z,now,()->false);empty.read();assertEquals(0,empty.total);
   s.db.execSQL("INSERT INTO item(id,doc,path,miss,hidden,mtime) VALUES(1,'1','今天.md',0,0,?),(2,'2','旧.md',1,0,0),(3,'3','隐藏.md',0,1,0),(4,'4','模版/模板.md',0,0,0)",new Object[]{end-1});
   s.db.execSQL("INSERT INTO annotation(note,created,body) VALUES(1,0,'无日期'),(1,?,'明年'),(2,?,'丢失'),(3,?,'隐藏'),(4,?,'模板')",new Object[]{end,start,start,start});
   s.db.execSQL("INSERT INTO note_tag VALUES ('动物',1),('动物/猫',1),('动物/猫/短毛',1)");
   YearBook b=new YearBook(s,2026,z,now,()->false);b.read();
   assertEquals(1,b.total);assertEquals(0,b.comments);assertEquals(1,b.nightFile);
   assertFalse(b.nightChange);assertFalse(b.nightComment);assertFalse(b.surprise.main.contains("#动物"));
   s.db.execSQL("INSERT INTO annotation(note,created,body) VALUES(1,?,'新年好')",new Object[]{start});
   b=new YearBook(s,2026,z,now,()->false);b.read();assertEquals(1,b.comments);assertTrue(b.nightComment);
   assertTrue(b.letter.main.contains("创建属性"));assertTrue(b.letter.quote.contains("当前正文"));
   assertNull(YearBook.birthday("---\ncreated: 2020-01-01\ncreated: 2024-01-01\n---\n"));
   Store.NightWindow window=new Store.NightWindow(1,"1",start+60000,start);
   assertTrue(window.valid(start+120000,start+180000));assertFalse(window.valid(start-1,start+180000));
   assertFalse(window.valid(start+120000,start+1800000));
   s.db.execSQL("UPDATE item SET body_key=?,mtime=? WHERE id=1",new Object[]{Store.bodyKey("before"),start-1});
   assertFalse(s.newBody(window,"今天.md",Store.bodyKey("before")));
   assertFalse(s.newBody(window,"旧路径.md",Store.bodyKey("after")));
   assertFalse(s.newBody(window,"今天.md",null));
   assertTrue(s.newBody(window,"今天.md",Store.bodyKey("after")));
   s.db.execSQL("INSERT INTO annual_night VALUES (2026,1)");
   a.calendar=()->java.time.LocalDate.of(2026,12,26);
   YearPages pages=new YearPages(a);pages.open();pages.load(2026);await75(a);
   assertTrue(pages.book.nightChange);assertEquals(9,pages.deck.size());assertEquals("shelf",pages.story(pages.deck.get(1)).effect);for(int i=1;i<9;i++){pages.pageShown();pages.move(1);}await75(a);
   capture(pages.dialog.findViewById(android.R.id.content),320,620,"/tmp/year75-night.png");
   pages.dialog.dismiss();await75(a);
   s.db.execSQL("DELETE FROM item WHERE id=1");
   assertEquals(0,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM annual_night",null));
  }finally{a.ux.dismiss();s.db.close();}
 }
 @Test @Config(qualifiers="w390dp-h812dp-mdpi") public void trailYear76()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="trail76";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/trail76"),a.key){
   String raw(String doc,int limit,ContentValues metadata){return "把那盏小灯留在窗边，天亮的时候再回来看看。";}
  };
  s.config();a.covers.open();
  try{
   java.time.LocalDate start=java.time.LocalDate.of(2026,12,25);
   assertEquals(0,YearPages.season(start.minusDays(1)));
   assertEquals(2026,YearPages.season(start));assertEquals(2026,YearPages.season(start.plusDays(6)));
   assertEquals(0,YearPages.season(start.plusDays(7)));assertEquals(2027,YearPages.season(start.plusYears(1)));
   a.calendar=()->start;
   a.feed(2,true);settle(a);Main.Wall wall=a.wall;
   wall.syncYear(start);capture(a.root,390,812,"/tmp/empty76.png");settle(a);
   assertNotNull(wall.yearTile);assertEquals(0,wall.rows.size());
   String[] names={"窗边的小灯","猫咪自拍机","沿河走一走","石桥上的薄雾","月亮面包店","新长出的薄荷"};
   for(int i=0;i<names.length;i++){
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,review,mtime,samples) VALUES(?,?,?,?,?,?,?)",new Object[]{i+1,"n"+i,"日记/"+names[i]+".md","日记",System.currentTimeMillis()-i*1000,epoch75(2026,2,3+i,new int[]{3,23,1,5,0,22}[i])+(i==0?17*60000:0),new String[]{"树影停在窗边，灯还亮着。","猫咪决定自己按下快门。","沿着河边慢慢走回家。","雾把桥藏起来了。","把月亮做成面包。","薄荷叶又长高了一点。"}[i]});
   }
   wall.reload(wall.seed);settle(a);wall.syncYear(start);
   capture(a.root,390,812,"/tmp/trail76.png");settle(a);capture(a.root,390,812,"/tmp/trail76.png");
   assertEquals(6,wall.rows.size());assertEquals(1,wall.rows.get(0).id);
   assertEquals(a.dp(6),wall.bounds.get(0).top);assertTrue(wall.bounds.get(0).left>wall.card);
   assertEquals(a.dp(10),wall.yearTile.getLeft());assertNotNull(wall.dateChanges);
   wall.syncYear(start.plusDays(7));assertNull(wall.yearTile);assertEquals(a.dp(10),wall.bounds.get(0).left);
   assertEquals(6,wall.rows.size());wall.syncYear(start);assertNotNull(wall.yearTile);
   {
    wall.yearTile.performClick();await75(a);assertNotNull(a.ux.dialog);
    a.calendar=()->start.plusDays(7);wall.syncYear(a.calendar.get());await75(a);
    assertNull(a.ux.dialog);assertNull(wall.yearTile);
    new YearPages(a).open();assertNull(a.ux.dialog);
    a.calendar=()->start;wall.syncYear(start);
   }
   assertEquals(6,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM item WHERE review>0",null));
   s.db.execSQL("INSERT INTO item(id,doc,path,hidden,mtime) VALUES(7,'x','排除.md',1,?),(8,'y','未来.md',0,?)",new Object[]{epoch75(2026,2,5,4),epoch75(2027,1,1,4)});
   s.db.execSQL("INSERT INTO annotation(note,created,body) VALUES(2,?,'备用夜间批注')",new Object[]{epoch75(2026,3,1,4)});
   s.db.execSQL("UPDATE item SET liked=1 WHERE id=2");
   s.db.execSQL("UPDATE item SET saved=? WHERE id=4",new Object[]{epoch75(2026,1,1,8)});
   s.db.execSQL("INSERT INTO note_tag VALUES('散步',1),('散步',3)");
   a.calendar=()->java.time.LocalDate.of(2026,12,26);
   YearPages v=new YearPages(a);v.open();v.load(2026);await75(a);
   assertEquals(1,v.book.nightNote.id);assertEquals("03:17",v.book.nightClock());assertEquals("2026.02.03  ·  文件最后修改",v.book.nightLabel());
   assertTrue(v.ending().quote.isEmpty());assertEquals(9,v.deck.size());
   for(int i=1;i<9;i++){v.pageShown();v.move(1);}v.pageShown();await75(a);
   android.view.View root=v.dialog.findViewById(android.R.id.content);
   capture(root,390,812,"/tmp/year76-night.png");
   assertNotNull(findText(root,"“窗边的小灯”"));assertNotNull(findText(root,"夜里最晚的一页"));assertNotNull(findText(root,"03:17"));
   assertNull(findText(root,"查看笔记"));assertNull(findText(root,"打开白板"));
   assertNotNull(findText(root,"合上书  ♡"));
   a.calendar=()->start.plusDays(7);wall.syncYear(a.calendar.get());settle(a);await75(a);
   assertNull(a.ux.dialog);assertNull(a.wall.yearTile);
   a.calendar=()->start;a.folder="日记";a.feed(2,false);settle(a);
   a.wall.syncYear(start);assertNull(a.wall.yearTile);assertNull(a.wall.dateChanges);
   a.feed(1,true);settle(a);a.wall.syncYear(start);assertNull(a.wall.yearTile);
  }finally{a.ux.dismiss();settle(a);s.db.close();}
 }
 @Test public void nightRanking76()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/rank76"),"rank76");
  s.config();s.vault.templateDirs.add("模板");
  java.time.ZoneId z=java.time.ZoneId.systemDefault();
  long now=epoch75(2026,12,26,12);
  try{
   YearBook b=new YearBook(s,2026,z,now,()->false);
   assertFalse(b.laterNight(epoch75(2026,12,1,21)+3599999,0));
   assertTrue(b.laterNight(epoch75(2026,1,1,22),0));
   assertTrue(b.laterNight(epoch75(2026,1,1,0),epoch75(2026,12,1,23)+3599999));
   assertTrue(b.laterNight(epoch75(2026,1,1,5)-1,epoch75(2026,1,2,4)));
   assertFalse(b.laterNight(epoch75(2026,1,1,5),0));
   String[] names={"昨天","今天","集中一","集中二","集中三","模板/明天","未来日期","失效","上一年"};
   for(int i=0;i<names.length;i++){
    long t=i<2?epoch75(2026,1,i+1,2):i==6?epoch75(2026,12,27,4):i==8?epoch75(2025,2,3,4):epoch75(2026,3,i<=4?1:i,4);
    s.db.execSQL("INSERT INTO item(id,doc,path,mtime,miss) VALUES(?,?,?,?,?)",new Object[]{i+1,"file"+i,names[i]+".md",t,i==7?1:0});
   }
   b.read();assertEquals("今天",b.nightNote.cardTitle());
   s.db.execSQL("UPDATE item SET hidden=1 WHERE id<=2");
   b=new YearBook(s,2026,z,now,()->false);b.read();assertNull(b.nightNote);
   s.db.execSQL("INSERT INTO annotation(note,created,body) VALUES(3,?,'后半夜'),(4,?,'前半夜')",new Object[]{epoch75(2026,2,2,1),epoch75(2026,2,3,23)});
   b=new YearBook(s,2026,z,now,()->false);b.read();
   assertEquals(3,b.nightNote.id);assertEquals("夜间批注",b.nightSource);assertEquals("01:00",b.nightClock());
  }finally{s.db.close();}
 }
 void setting(Main a,String name){
  android.view.View v=findText(a.root,name);
  while(!v.isClickable()&&v.getParent() instanceof android.view.View)v=(android.view.View)v.getParent();
  assertTrue(name,v.performClick());
 }
 void reminder(Main a,String name){
  setting(a,"关注提醒");
  ((android.view.View)findText(a.ux.dialog.findViewById(android.R.id.content),name).getParent()).performClick();
 }
 public static class CardFiles extends Fake {
  int edited=0;long now=System.currentTimeMillis();
  public android.database.Cursor query(Uri uri,String[] fields,String filter,String[] args,String order){
   android.database.MatrixCursor c=new android.database.MatrixCursor(fields);
   if(fields.length==1)c.addRow(new Object[]{"demo"});
   if(fields.length==5)for(int i=1;i<=6;i++)c.addRow(new Object[]{""+i,i+".md","text/plain",i<=edited?now:now-80*86400000L,90});
   return c;
  }
 }
 @Test public void cardTag63()throws Exception{
  String name="名片/灵长目人科人属智人种";
  String[] forms={"tag: "+name,"tags: ["+name+"]","tags:\n  - "+name,"tags: \""+name+"\"","tags:\n- '"+name+"'","tag: "+name};
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="card63";
  CardFiles files=Robolectric.buildContentProvider(CardFiles.class).create("card63").get();
  Store s=a.store=new Store(a,Uri.parse("content://card63/tree/demo"),a.key){
   String raw(String doc,int limit,ContentValues metadata){int i=Integer.parseInt(doc);return "---\n"+forms[i-1]+"\n修改: "+(i<=files.edited?"是":"否")+"\n---\n正文"+doc;}
  };
  try{
   s.config();a.covers.open();
   assertEquals(Store.Heat.STANDARD,s.heat());
   for(int n:new int[]{0,1,2,3,4,5,6}){
    files.edited=n;s.scan(false,()->{});
    for(Store.Heat h:Store.Heat.values()){
     s.setHeat(h);
     for(int days:new int[]{7,30}){
      List<Store.Hot> hot=s.hotTopics(files.now,days);
      assertEquals(n>=h.minimum?1:0,hot.size());
      if(!hot.isEmpty()){assertEquals(name,hot.get(0).tag);assertEquals(n,hot.get(0).count);}
     }
     assertEquals(6,s.hotTopics(files.now,0).get(0).count);
    }
   }
   // 3 vs 2 meets the ratio but fails Standard's +2 requirement.
   s.db.execSQL("UPDATE item SET mtime=? WHERE doc IN ('4','5')",new Object[]{files.now-9*86400000L});
   s.db.execSQL("UPDATE item SET mtime=? WHERE doc='6'",new Object[]{files.now-80*86400000L});
   s.setHeat(Store.Heat.STANDARD);int scope=s.topicScope();
   assertTrue(s.hotTopics(files.now,7).isEmpty());
   s.setHeat(Store.Heat.HIGH);assertEquals(3,s.hotTopics(files.now,7).get(0).count);
   s.setHeat(Store.Heat.STANDARD);
   a.prefsPage();setting(a,"话题设置");settle(a);
   ((android.view.View)findText(a.root,"热门话题灵敏度").getParent()).performClick();
   android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
   capture(panel,390,465,"/tmp/heat63.png");
   panel.findViewWithTag("heat-HIGH").performClick();settle(a);
   assertEquals(Store.Heat.HIGH,s.heat());assertNotEquals(scope,s.topicScope());
  }finally{a.disconnect();}
 }
 void hold64(Main a,int x,int y){
  android.widget.ScrollView v=a.readingScroll;
  long now=android.os.SystemClock.uptimeMillis();
  v.dispatchTouchEvent(android.view.MotionEvent.obtain(now,now,0,x,y,0));
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(android.view.ViewConfiguration.getLongPressTimeout()+180,java.util.concurrent.TimeUnit.MILLISECONDS);
  v.dispatchTouchEvent(android.view.MotionEvent.obtain(now,android.os.SystemClock.uptimeMillis(),1,x,y,0));
 }
 @Test @Config(qualifiers="zh-rCN-w390dp-h820dp-mdpi")
 public void editPress64()throws Exception{
  org.robolectric.android.controller.ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup();
  Main a=controller.get();a.key="edit64";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key){
   String raw(String doc,int limit,ContentValues metadata){return "正文";}
  };
  try{
   s.config();a.covers.open();a.palette();
   s.db.execSQL("INSERT INTO item(doc,path,folder,title) VALUES('t','名片/猫 & 鱼.md','名片','六月')");
   Store.Row note=s.query("doc='t'").get(0);
   a.detail(note);settle(a);controller.windowFocusChanged(true);
   capture(a.root,390,780,"/tmp/short64.png");
   android.widget.ScrollView scroll=a.readingScroll;
   assertTrue(scroll.getChildAt(0).getHeight()>=scroll.getHeight());
   hold64(a,170,scroll.getHeight()-36);idle(a);
   assertNotNull(a.ux.dialog);
   assertNotNull(findText(a.ux.dialog.findViewById(android.R.id.content),"知道了"));a.ux.dismiss();
   assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   a.prefs.edit().putBoolean(a.key+"-external",true).apply();
   controller.windowFocusChanged(true);hold64(a,190,scroll.getHeight()-36);idle(a);
   assertNotNull(a.ux.dialog);assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
   capture(panel,390,224,"/tmp/edit64.png");
   findText(panel,"取消").performClick();idle(a);assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   controller.windowFocusChanged(true);hold64(a,5,12);idle(a);
   assertNotNull(a.ux.dialog);panel=a.ux.dialog.findViewById(android.R.id.content);
   findText(panel,"打开 Obsidian").performClick();idle(a);
   android.content.Intent sent=Shadows.shadowOf(a).getNextStartedActivity();
   assertEquals("md.obsidian",sent.getPackage());assertEquals(note.path,sent.getData().getQueryParameter("file"));
   assertEquals("open",sent.getData().getHost());assertEquals(2,sent.getData().getQueryParameterNames().size());
   Main.ReaderPress press=a.new ReaderPress(note,a.reader);
   press.onTouch(a.reader,android.view.MotionEvent.obtain(0,0,0,20,20,0));
   press.blank=true;press.onTouch(a.reader,android.view.MotionEvent.obtain(0,20,2,20,220,0));
   assertFalse(press.onLongClick(a.reader));assertFalse(press.held);
   long top=s.writeComment(note.id,0,"先写一条批注");long child=s.reply(s.comments(note.id,"",false,1).get(0),"再回复");
   a.prefs.edit().putInt(a.key+"theme",2).apply();a.palette();a.detail(note);settle(a);
   controller.windowFocusChanged(true);capture(a.root,390,780,"/tmp/thread64.png");
   for(long id:new long[]{top,child}){
    android.view.View item=a.root.findViewWithTag(id);
    Rect area=new Rect();item.getDrawingRect(area);a.readingScroll.offsetDescendantRectToMyCoords(item,area);
    hold64(a,5,area.centerY());idle(a);assertNull(a.ux.dialog);
   }
   hold64(a,184,a.readingScroll.getHeight()-35);idle(a);assertNotNull(a.ux.dialog);
   capture(a.ux.dialog.findViewById(android.R.id.content),320,230,"/tmp/edit64dark.png");
   a.ux.dismiss();
  }finally{a.disconnect();}
 }
 @Test public void folderRank62()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="rank62";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();s.setHeat(Store.Heat.LOW);a.covers.open();a.palette();s.setTopicSources(Store.BOTH);
   long now=System.currentTimeMillis();
   String[] dirs={"旅行/山野/徒步","旅行/山野/露营","旅行","读书/小说","读书/传记","","旅行者"};
   int[] sizes={6,6,5,3,2,5,5};int id=0;
   for(int k=0;k<dirs.length;k++)for(int n=0;n<sizes[k];n++){
    String f=dirs[k];id++;
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime) VALUES(?,?,?,?,?,?)",new Object[]{id,"d"+id,(f.isEmpty()?"":f+"/")+id+".md",f,"记录",now});
    if(id<=6)s.db.execSQL("INSERT INTO note_tag VALUES('旅行',?)",new Object[]{id});
   }
   for(int days:new int[]{7,30,0}){
    Map<String,Integer> found=new HashMap<>();
    for(Store.Hot h:s.hotTopics(now,days))found.put((h.folder?"":"#")+h.tag,h.count);
    assertFalse(found.containsKey("旅行"));assertFalse(found.containsKey("旅行/山野"));
    assertEquals(Integer.valueOf(6),found.get("#旅行"));
    for(String f:new String[]{dirs[0],dirs[1]})assertEquals(Integer.valueOf(6),found.get(f));
    assertEquals(Integer.valueOf(5),found.get("/"));assertEquals(Integer.valueOf(5),found.get("旅行者"));
    if(days>0)assertEquals(Integer.valueOf(5),found.get("读书"));
   }
   s.setDepth(Store.FOLDERS,4);a.prefsPage();setting(a,"话题设置");settle(a);
   setting(a,"榜单文件夹层级");
   android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
   ((android.view.View)findText(panel,"固定层级").getParent()).performClick();
   described(panel,"增加层级").performClick();capture(panel,390,540,"/tmp/rank62.png");
   findText(panel,"确定").performClick();settle(a);
   assertEquals(2,s.rankDepth(Store.FOLDERS));assertEquals(0,s.rankDepth());
   Store.Hot h=s.hotTopics(now,7).get(0);assertEquals("旅行/山野",h.tag);assertEquals(12,h.count);
   a.topicFeed(h);settle(a);a.wall.load();settle(a);assertEquals(12,a.wall.rows.size());
   s.setRankDepth(Store.FOLDERS,-1);
   Store.Hot direct=s.hotTopics(now,7).stream().filter(t->t.folder&&t.tag.equals("旅行")).findFirst().get();
   assertEquals(5,direct.count);a.topicFeed(direct);settle(a);assertEquals(5,a.wall.rows.size());
   for(Store.Row r:a.wall.rows)assertEquals("旅行",r.folder);
   s.setTopicSources(Store.FOLDERS);s.setRankDepth(Store.FOLDERS,1);
   assertEquals(17,s.hotTopics(now,30).get(0).count);
   s.setRankDepth(Store.FOLDERS,0);s.db.execSQL("UPDATE item SET hidden=1 WHERE id<=12");
   assertTrue(s.hotTopics(now,7).stream().anyMatch(t->t.tag.equals("旅行")&&t.count==5));
  }finally{a.disconnect();}
 }
 @Test public void hierarchical61()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="hierarchy61";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();s.setHeat(Store.Heat.LOW);a.covers.open();a.palette();long now=System.currentTimeMillis();
   for(int i=1;i<=8;i++){
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime,hidden) VALUES(?,?,?,?,?,?,?)",new Object[]{i,"d"+i,i+".md","","标题",now,i==8?1:0});
    String name=i==7?"旅行者/山野":i<=3?"旅行/山野/徒步":"旅行/山野/露营";
    s.db.execSQL("INSERT INTO note_tag VALUES(?,?)",new Object[]{name,i});
   }
   s.db.execSQL("INSERT INTO note_tag VALUES('旅行/山野/徒步',4),('旅行',1)");
   for(int days:new int[]{7,30}){
    List<Store.Hot> hot=s.hotTopics(now,days);assertEquals(1,hot.size());
    assertEquals("旅行/山野",hot.get(0).tag);assertEquals(6,hot.get(0).count);
   }
   Store.Hot h=s.hotTopics(now,7).get(0);
   a.topicFeed(h);settle(a);assertEquals(6,a.wall.rows.size());
   findText(a.root,"关注话题").performClick();settle(a);
   assertEquals(Integer.valueOf(6),s.tagCounts(true).get(h.tag));
   s.markUpdates(4);assertEquals(1,s.updates().size());
   a.feed(0,true);settle(a);assertEquals(6,a.wall.rows.size());
   s.setFollowTag(h.tag,false);assertFalse(s.followsBranch(h.tag));
   s.setRankDepth(1);assertEquals("旅行",s.hotTopics(now,7).get(0).tag);assertEquals(6,s.hotTopics(now,0).get(0).count);
   s.setRankDepth(3);assertTrue(s.hotTopics(now,7).isEmpty());assertEquals(2,s.hotTopics(now,0).size());
   s.setRankDepth(-1);assertTrue(s.hotTopics(now,7).isEmpty());
   s.setRankDepth(0);s.db.execSQL("INSERT INTO note_tag VALUES('旅行/山野/徒步',5)");
   assertTrue(s.hotTopics(now,7).stream().anyMatch(t->t.tag.equals("旅行/山野/徒步")));
   a.prefsPage();setting(a,"话题设置");settle(a);setting(a,"榜单标签层级");
   android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
   ((android.view.View)findText(panel,"固定层级").getParent()).performClick();
   described(panel,"增加层级").performClick();
   capture(panel,390,580,"/tmp/rank61.png");findText(panel,"确定").performClick();settle(a);
   assertEquals(2,s.rankDepth());assertEquals(6,s.hotTopics(now,30).get(0).count);
   s.setDepth(Store.TAGS,3);assertEquals(2,s.rankDepth());assertEquals(6,s.hotTopics(now,7).get(0).count);
  }finally{a.disconnect();}
 }
 @Test public void metadata60()throws Exception{
  String yaml="aliases: [清晨, '日记: 周六']\ntags:\n  - 生活/日记\n  - 散步\n日期: 2026-04-22\n已整理: false\n关联笔记: \"[[春日计划]]\"\n摘要: |-\n  清晨沿河散步。\n  记得带上相机。\n评分: 0\n备注:\n";
  String raw="\ufeff---\r\n"+yaml+"---\r\n# 正文";
  assertEquals(yaml,Notes.front(raw));assertEquals("# 正文",Notes.body(raw));
  assertEquals("",Notes.front("# 正文\n---\nx: 1\n---"));
  assertEquals("",Notes.front("---\nabc\n"));assertEquals("正文",Notes.body("---\n---\n正文"));
  List<NoteInfo.Field> rows=NoteInfo.parse(yaml);
  assertEquals(8,rows.size());assertEquals("清晨\n日记: 周六",rows.get(0).value);
  assertEquals("生活/日记\n散步",rows.get(1).value);assertEquals("false",rows.get(3).value);
  assertEquals("清晨沿河散步。\n记得带上相机。",rows.get(5).value);
  assertEquals("0",rows.get(6).value);assertEquals("",rows.get(7).value);
  assertTrue(NoteInfo.parse("bad: [one,").isEmpty());
  assertEquals("*a",NoteInfo.parse("a: &a [*a]").get(0).value);
  assertEquals("x: 1\ny: 2",NoteInfo.parse("point: {x: 1, y: 2}").get(0).value);
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="metadata60";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();a.palette();
   NoteInfo info=new NoteInfo(a.ux,"春天的第一场散步","生活/日记/春天的第一场散步.md");
   info.open();info.loaded(yaml);settle(a);
   android.view.View panel=info.dialog.findViewById(android.R.id.content);
   assertNotNull(findText(panel,"#生活/日记   #散步"));
   capture(panel,390,720,"/tmp/info60.png");
   findText(panel,"YAML 原文").performClick();assertNotNull(findText(panel,yaml));
   findText(panel,"查看属性").performClick();assertNotNull(findText(panel,"日期"));
   a.ux.dismiss();a.prefs.edit().putInt(a.key+"theme",2).apply();a.palette();
   info.open();settle(a);assertTrue(a.dark);
   capture(info.dialog.findViewById(android.R.id.content),320,720,"/tmp/info60dark.png");
   a.ux.dismiss();info.loaded("");info.open();assertEquals(0,info.content.getChildCount());a.ux.dismiss();
  }finally{a.disconnect();}
 }
 void assertStartupMark(Main a){
  android.widget.ImageView logo=(android.widget.ImageView)described(a.root,"kukuO");
  assertNotNull(logo);assertEquals(a.RED,logo.getImageTintList().getDefaultColor());
  assertNull(a.wordmark().getImageTintList());
 }
 @Test public void startColor73()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  assertStartupMark(a);assertEquals(0xff7c3aed,a.RED);
  capture(a.root,390,800,"/tmp/welcome73.png");
 }
 @Test @Config(qualifiers="night") public void darkStart73()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  assertStartupMark(a);assertEquals(0xffbfa4ff,a.RED);
  capture(a.root,390,800,"/tmp/welcomeDark73.png");
 }
 @Test public void resume58()throws Exception{
  Robolectric.buildContentProvider(LibraryProvider.class).create("resume58");
  Uri tree=Uri.parse("content://resume58/tree/demo");
  android.content.Context app=RuntimeEnvironment.getApplication();
  app.getContentResolver().takePersistableUriPermission(tree,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
  app.getSharedPreferences("private",0).edit().putString("tree",tree.toString()).apply();
  android.os.Bundle state=new android.os.Bundle();
  state.putString("library",Libraries.key(tree));state.putLong("feedSeed",12345678);
  state.putInt("feedMode",1);state.putString("feedFolder","日记");
  Main a=Robolectric.buildActivity(Main.class).create(state).start().resume().get();
  try{
   assertEquals(Main.RESTORING,a.screen);
   assertStartupMark(a);
   capture(a.root,390,800,"/tmp/restore73.png");
   assertNull(findText(a.root,"选择你的笔记库"));assertNull(a.ux.dialog);
   android.os.Bundle repeat=new android.os.Bundle();a.onSaveInstanceState(repeat);
   assertEquals(12345678,repeat.getLong("feedSeed"));
   settle(a);settle(a);assertEquals(1,a.screen);assertEquals(tree,a.store.tree);
   assertEquals(12345678,a.wall.seed);assertEquals("日记",a.folder);
   Store owner=a.store;Main.Wall wall=a.wall;
   Bitmap sample=Bitmap.createBitmap(24,24,Bitmap.Config.ARGB_8888);a.cache.put("test",sample);
   for(int i=0;i<5;i++){
    a.onStop();a.onTrimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN);
    a.onResume();settle(a);
    assertSame(owner,a.store);assertSame(wall,a.wall);assertSame(sample,a.cache.get("test"));
    assertNull(findText(a.root,"选择你的笔记库"));assertNull(a.ux.dialog);
   }
   a.ux.profile(0,true);settle(a);a.onBackPressed();settle(a);
   assertEquals(1,a.screen);assertSame(owner,a.store);assertNull(findText(a.root,"选择你的笔记库"));
   a.onStop();app.getContentResolver().releasePersistableUriPermission(tree,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
   a.onResume();assertNull(a.store);assertEquals(0,a.screen);assertNotNull(findText(a.root,"选择你的笔记库"));
  }finally{a.disconnect();}
 }
 @Test public void restoreFailure58()throws Exception{
  Robolectric.buildContentProvider(LibraryProvider.class).create("lost58");
  Uri uri=Uri.parse("content://lost58/tree/"+Uri.encode("失效"));
  android.content.Context app=RuntimeEnvironment.getApplication();
  app.getContentResolver().takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
  app.getSharedPreferences("private",0).edit().putString("tree",uri.toString()).apply();
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  try{
   settle(a);assertNull(a.store);assertEquals(0,a.screen);assertNotNull(findText(a.root,"选择你的笔记库"));
   android.app.AlertDialog error=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   assertEquals("重试",error.getButton(-3).getText().toString());error.dismiss();
  }finally{a.disconnect();}
 }
 @Test public void resumeExpiry58()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="expiry58";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.trails.initialize();assertFalse(s.trails.expireOnResume());
   s.db.execSQL("INSERT INTO item(id,doc,review,liked,saved) VALUES(1,'old',1,1,1),(2,'new',?,0,0)",new Object[]{System.currentTimeMillis()});
   assertTrue(s.trails.expireOnResume());assertFalse(s.trails.expireOnResume());
   assertEquals(1,s.trails.total());assertEquals(1,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM item WHERE id=1 AND review=0 AND liked=1 AND saved=1",null));
  }finally{a.disconnect();}
 }
 @Test public void upgrade57()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="upgrade57";
  Uri tree=Uri.parse("content://demo/tree/demo");
  Store old=new Store(a,tree,a.key);
  old.db.execSQL("INSERT INTO item(id,doc,path,folder,title) VALUES(1,'d','日记.md','','日记')");
  old.db.execSQL("DROP TABLE annotation");
  old.db.execSQL("CREATE TABLE annotation(cid INTEGER PRIMARY KEY AUTOINCREMENT,note INTEGER NOT NULL,body TEXT NOT NULL,created INTEGER NOT NULL,edited INTEGER DEFAULT 0)");
  old.db.execSQL("INSERT INTO annotation VALUES(32,1,'升级前批注',100,0)");
  old.db.execSQL("INSERT INTO reaction(note,cid) VALUES(1,32)");
  old.db.setVersion(9);old.db.close();
  Store s=a.store=new Store(a,tree,a.key);
  try{
   assertEquals(10,s.db.getVersion());
   Store.Comment oldComment=s.likes(2,1).get(0);
   assertEquals(32,oldComment.root);assertEquals(0,oldComment.parent);
   long reply=s.reply(oldComment,"升级后回复");
   for(int i=0;i<30;i++)s.writeComment(1,0,"其他批注 "+i);
   List<Store.Comment> list=s.threads(1,false,24,reply,Collections.emptySet());
   assertEquals(25,list.size());assertEquals(reply,list.get(24).children.get(0).id);
   assertEquals("升级前批注\n\n升级后回复",s.merged(oldComment));
  }finally{a.disconnect();}
 }

 @Test @Config(qualifiers="zh-rCN-w390dp-h820dp-mdpi")
 public void trails57()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="trails57";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();Trails t=s.trails;long now=System.currentTimeMillis();
   s.db.beginTransaction();
   try{
    for(int i=1;i<=327;i++)s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,review) VALUES(?,?,?,'','笔记',?)",new Object[]{i,"d"+i,i+".md",i<10?now-31L*86400000:now-10000+i});
    s.db.setTransactionSuccessful();
   }finally{s.db.endTransaction();}
   assertTrue(t.initialize());assertEquals(327,t.total());assertEquals(0,t.max());
   TrailPage p=new TrailPage(a,true);p.open();settle(a);
   assertNotNull(findText(a.root,"预计清除 27 条"));capture(a.root,390,820,"/tmp/trails57.png");
   p.change(false,0);p.change(true,0);settle(a);assertEquals(8,p.notice.getVisibility());
   p.change(true,30);settle(a);assertNotNull(findText(a.root,"预计清除 9 条"));
   s.writeComment(1,0,"不能删除");s.db.execSQL("UPDATE item SET liked=1,saved=1 WHERE id=1");
   t.save(true,300,30);assertEquals(300,t.total());assertEquals(1,s.commentCount(1));
   assertEquals(1,s.query("id=1 AND review=0 AND liked=1 AND saved=1").size());
   t.record(1);t.record(1);assertEquals(300,t.total());assertEquals(1,s.query("id=1 AND review>0").size());
   t.save(false,1,1);t.record(2);assertEquals(300,t.total());assertEquals(0,s.query("id=2 AND review>0").size());
   t.save(true,1,1);assertEquals(1,t.total());assertFalse(t.initialize());
   android.view.View avatar=a.ux.avatar();avatar.layout(0,0,66,66);
   Bitmap b=Bitmap.createBitmap(66,66,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(b);avatar.draw(canvas);
   int pixel=b.getPixel(33,33);b.eraseColor(0);avatar.draw(canvas);assertEquals(pixel,b.getPixel(33,33));
  }finally{a.disconnect();}
 }
 @Test @Config(qualifiers="zh-rCN-w390dp-h820dp-mdpi")
 public void thread57()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="threads57";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();a.prefs.edit().putBoolean(a.key+"-external",true).apply();
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title) VALUES(1,'d','散步的尺度.md','','散步的尺度')");
   s.writeComment(1,0,"下次试试沿河走。");Store.Comment root=s.comments(1,"",false,1).get(0);
   s.writeComment(1,0,"路口的桂花已经开了。");
   s.reply(root,"记得带相机。");Store.Comment child=s.comments(1,"",false,1).get(0);
   long target=s.reply(child,"再带一卷彩色胶卷。");s.likeComment(child,true);
   assertEquals(root.id,s.likes(2,1).get(0).root);
   assertEquals(3,s.threads(0,false,2,0,Collections.emptySet()).get(0).members);
   assertEquals(1,s.threads(1,false,2,0,Collections.emptySet()).get(0).children.size());
   assertEquals(2,s.threads(1,false,1,target,Collections.emptySet()).get(0).children.size());
   android.widget.LinearLayout page=a.ux.col();android.widget.ScrollView scroll=new android.widget.ScrollView(a);
   a.show(page,2);Experience.Discussion discussion=a.ux.new Discussion(root.row,page,scroll,target);
   android.widget.LinearLayout body=a.ux.col();scroll.addView(body);a.ux.add(page,scroll,-1,0);
   a.ux.add(body,a.ux.text("散步的尺度",20,a.BLACK,true),-1,56);a.ux.put(body,discussion.box);a.ux.pad(body,16,12);
   discussion.controls(page);discussion.refresh();settle(a);capture(page,390,820,"/tmp/thread57.png");
   assertNotNull(page.findViewWithTag(target));
   android.view.View send=described(page.findViewWithTag(child.id),"转发批注");
   assertTrue(send.performLongClick());settle(a);assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   android.view.View menu=a.ux.dialog.findViewById(android.R.id.content);
   assertNotNull(findText(menu,"轻点转发单条，长按转发整组"));
   capture(menu,390,358,"/tmp/group72.png");
   findText(menu,"合并复制").performClick();settle(a);
   android.content.ClipboardManager cb=(android.content.ClipboardManager)a.getSystemService("clipboard");
   assertEquals("下次试试沿河走。\n\n记得带相机。\n\n再带一卷彩色胶卷。",cb.getPrimaryClip().getItemAt(0).getText().toString());
   assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   send.performLongClick();settle(a);
   menu=a.ux.dialog.findViewById(android.R.id.content);
   capture(menu,390,248,"/tmp/forward57.png");
   assertNull(findText(menu,"轻点转发单条，长按转发整组"));
   findText(menu,"复制到 Obsidian").performClick();settle(a);
   assertEquals(s.merged(root),cb.getPrimaryClip().getItemAt(0).getText().toString());
   assertEquals(root.row.path,Shadows.shadowOf(a).getNextStartedActivity().getData().getQueryParameter("file"));
   send.performClick();assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   assertEquals(s.merged(root),cb.getPrimaryClip().getItemAt(0).getText().toString());
   menu=a.ux.dialog.findViewById(android.R.id.content);
   assertNotNull(findText(menu,"这条批注"));findText(menu,"复制到 Obsidian").performClick();
   assertEquals(child.text,cb.getPrimaryClip().getItemAt(0).getText().toString());
   assertEquals(root.row.path,Shadows.shadowOf(a).getNextStartedActivity().getData().getQueryParameter("file"));
   s.removeComment(root);assertEquals(2,s.groupCount(child));assertEquals(3,s.commentCount(1));
   discussion.refresh();settle(a);assertNotNull(findText(page,"批注已删除"));
   s.deleteGroup(child);assertEquals(1,s.commentCount(1));assertTrue(s.likes(2,1).isEmpty());
  }finally{a.disconnect();}
 }
 @Test @Config(qualifiers="zh-rCN-w390dp-h820dp-mdpi")
 public void unified57()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="unified57";Covers c=a.covers;c.open();
  try{
   int before=c.styles.get(0).max;c.setMode(true);capture(a.root,390,820,"/tmp/initial57.png");
   Covers.LineRange r=(Covers.LineRange)((android.widget.LinearLayout)c.content.getChildAt(3)).getChildAt(1);
   drag(r,12,18);drag(r,6,18);capture(a.root,390,820,"/tmp/lines57.png");
   assertEquals(18,c.choices[0].min);assertEquals(18,c.choices[0].max);
   Covers.Art art=(Covers.Art)c.preview.getChildAt(0);assertEquals(18,art.lines.size());assertTrue(18*art.lineHeight<=art.getHeight());
   c.open();assertEquals(18,c.choices[0].min);c.setMode(false);assertEquals(before,c.choices[0].max);
   c.setMode(true);assertEquals(18,c.choices[0].min);
  }finally{a.disconnect();}
 }

 @Test public void topicFirstFrame()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="frames";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  java.util.concurrent.CountDownLatch gate=new java.util.concurrent.CountDownLatch(1);
  try{
   s.config();a.covers.open();s.last=System.currentTimeMillis();
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title) VALUES(1,'x','旅行/a.md','旅行','风景')");
   s.db.execSQL("INSERT INTO note_tag VALUES('山景',1)");
   a.host.measure(exact(390),exact(844));a.host.layout(0,0,390,844);
   a.io.execute(()->{try{gate.await(5,java.util.concurrent.TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});
   a.topics();assertSame(a.root,a.awaiting);
   a.frameDeadline=android.os.SystemClock.uptimeMillis()+1000;
   assertTrue(a.host.getViewTreeObserver().dispatchOnPreDraw());
   a.frameDeadline=0;a.host.getViewTreeObserver().dispatchOnPreDraw();assertNull(a.awaiting);
   a.feed(1,true);a.topics();gate.countDown();settle(a);
   assertNull(a.awaiting);assertEquals(1,a.topicList.size());
   List<Store.Topic> cached=a.topicList;
   a.feed(1,true);a.topics();assertSame(cached,a.topicList);assertNull(a.awaiting);
   capture(a.root,390,844,"/tmp/topics231.png");
   assertNotNull(findText(a.root,"全部话题  1"));assertNotNull(findText(a.root,"最近没什么值得关注的"));
   android.view.View page=a.root;
   findText(page,"按篇数").performClick();
   android.widget.EditText query=(android.widget.EditText)((android.view.ViewGroup)a.root.getChildAt(1)).getChildAt(0);
   query.setText("不存在");assertNotNull(findText(page,"暂无匹配话题"));
   query.setText("#山");assertNotNull(findText(page,"全部话题  1"));
   query.setText("#山景色");assertNotNull(findText(page,"暂无匹配话题"));
   query.setText("#山景");assertNotNull(findText(page,"全部话题  1"));
   query.setText("");findText(page,"按名称").performClick();assertSame(cached,a.topicList);
   ((android.view.View)findText(page,"话题").getParent()).performClick();assertSame(page,a.root);
   a.refreshTopics.run();assertSame(page,a.root);settle(a);assertSame(page,a.root);
   a.prefsPage();setting(a,"话题设置");android.widget.Switch folders=a.root.findViewWithTag("topic-2");
   folders.performClick();folders.performClick();assertEquals(Store.TAGS,s.topicSources());
   a.topics();settle(a);assertEquals(1,a.topicList.size());assertFalse(a.topicList.get(0).folder);
   s.setTopicSources(Store.FOLDERS);a.topics();settle(a);assertTrue(a.topicList.get(0).folder);
   s.exclude(Collections.singleton("旅行"));a.topics();settle(a);assertTrue(a.topicList.isEmpty());
  }finally{gate.countDown();a.disconnect();}
 }
 @Test public void topicDepth()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="depth";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();long now=System.currentTimeMillis();s.last=now;s.setTopicSources(Store.BOTH);
   for(int i=1;i<=7;i++){
    String f=i==7?"":"旅行/山野/徒步";
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime) VALUES(?,?,?,?,?,?)",new Object[]{i,"d"+i,(f.isEmpty()?"":f+"/")+i+".md",f,"散步",now});
    for(int j=0;j<12;j++)s.db.execSQL("INSERT INTO note_tag VALUES(?,?)",new Object[]{"浅层"+j,i});
    if(i<7)s.db.execSQL("INSERT INTO note_tag VALUES('旅行/山野',?)",new Object[]{i});
   }
   assertEquals(17,s.topics().size());a.prefsPage();setting(a,"话题设置");settle(a);
   a.root.findViewWithTag("depth-1").performClick();
   android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
   assertFalse(described(panel,"减少层级").isEnabled());
   described(panel,"增加层级").performClick();assertNotNull(findText(panel,"第 2 层"));
   findText(panel,"重置为第 1 层").performClick();assertNotNull(findText(panel,"第 1 层"));
   described(panel,"增加层级").performClick();
   findText(panel,"确定").performClick();settle(a);
   assertEquals(2,s.minDepth(Store.TAGS));assertEquals(1,s.minDepth(Store.FOLDERS));
   assertEquals(5,s.topics().size());a.root.findViewWithTag("depth-2").performClick();
   panel=a.ux.dialog.findViewById(android.R.id.content);
   described(panel,"增加层级").performClick();capture(panel,390,300,"/tmp/depth71.png");
   findText(panel,"确定").performClick();settle(a);
   capture(a.root,390,1100,"/tmp/depth231.png");
   assertEquals(3,s.topics().size());
   for(int days:new int[]{0,7,30}){
    List<Store.Hot> hot=s.hotTopics(now,days);assertEquals(10,hot.size());
    for(Store.Hot row:hot){assertTrue(row.tag.startsWith("浅层"));assertEquals(7,row.count);}
   }
   a.topicSearch="浅层";a.topics();settle(a);capture(a.root,390,844,"/tmp/depthSearch231.png");
   assertNotNull(findText(a.root,"暂无匹配话题"));
   s.setTopicSources(Store.FOLDERS);s.setDepth(Store.FOLDERS,3);
   assertEquals(1,s.topics().size());assertTrue(s.hotTopics(now,7).stream().anyMatch(t->t.tag.equals("旅行/山野/徒步")));
   s.setTopicSources(Store.TAGS);assertEquals(1,s.topics().size());assertEquals(10,s.hotTopics(now,0).size());
   s.setDepth(Store.TAGS,3);assertTrue(s.topics().isEmpty());assertEquals(10,s.hotTopics(now,7).size());
  }finally{a.disconnect();}
 }
 @Test public void mixedTopics()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="mixed";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();long now=System.currentTimeMillis();s.last=now;
   for(int i=1;i<=16;i++){
    String f=i<=7?"旅行":i<=13?"旅行/山野":i==14?"":"归档";
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime,hidden,miss) VALUES(?,?,?,?,?,?,?,?)",new Object[]{i,"d"+i,(f.isEmpty()?"":f+"/")+i+".md",f,"散步",now-i*1000L,i==15?1:0,i==16?2:0});
    if(i>7)s.db.execSQL("INSERT INTO note_tag VALUES('旅行',?)",new Object[]{i});
    if(i<=10)s.db.execSQL("INSERT INTO note_tag VALUES('生活',?)",new Object[]{i});
   }
   assertEquals(2,s.topics().size());
   a.prefsPage();setting(a,"话题设置");settle(a);
   android.widget.Switch tags=a.root.findViewWithTag("topic-1"),dirs=a.root.findViewWithTag("topic-2");
   assertTrue(tags.isChecked());assertFalse(dirs.isChecked());tags.performClick();assertTrue(tags.isChecked());
   dirs.performClick();assertEquals(Store.BOTH,s.topicSources());
   dirs.jumpDrawablesToCurrentState();tags.jumpDrawablesToCurrentState();capture(a.root,390,850,"/tmp/sources219.png");
   tags.performClick();assertEquals(Store.FOLDERS,s.topicSources());assertEquals(3,s.topics().size());
   assertEquals(2,s.hotTopics(now,0).size());assertEquals(1,s.hotTopics(now,7).size());
   assertEquals("旅行/山野",s.hotTopics(now,7).get(0).tag);
   s.setRankDepth(Store.FOLDERS,1);
   tags.performClick();a.prefsPage();settle(a);assertTrue(((android.widget.Switch)a.root.findViewWithTag("topic-2")).isChecked());
   List<Store.Hot> hot=s.hotTopics(now,7);
   assertEquals(3,hot.size());assertEquals(13,hot.get(0).count);assertTrue(hot.get(0).folder);
   assertEquals(10,hot.get(1).count);assertEquals(7,hot.get(2).count);
   a.topics();settle(a);capture(a.root,390,850,"/tmp/mixed219.png");
   assertEquals(5,a.topicList.size());
   android.widget.TextView first=findText(a.root,"旅行"),second=findText(a.root,"生活");
   assertEquals(first.getLeft()+first.getCompoundPaddingLeft(),second.getLeft()+second.getCompoundPaddingLeft());
   ((android.view.View)first.getParent()).performClick();settle(a);
   assertTrue(a.topicFolder);assertEquals("旅行",a.topic);a.wall.load();settle(a);assertEquals(13,a.wall.rows.size());
   for(Store.Row r:a.wall.rows)assertTrue(r.id<=13);
   findText(a.root,"关注文件夹").performClick();settle(a);assertTrue(s.followed("旅行"));assertFalse(s.followsTag("旅行"));
   assertEquals(13,(int)s.follows().get("旅行"));s.markUpdates(12);assertTrue(s.updates().contains("0旅行"));
   findText(a.root,"推荐").performClick();settle(a);assertEquals(13,a.wall.rows.size());
   a.onBackPressed();settle(a);assertEquals(5,a.screen);
   a.topicSearch="山野";a.topics();settle(a);capture(a.root,390,850,"/tmp/search219.png");
   assertNotNull(findText(a.root,"旅行/山野"));assertNotNull(findText(a.root,"全部话题  1"));
   a.topicSearch="";
   a.topicFeed("旅行");settle(a);assertFalse(a.topicFolder);assertEquals(7,a.wall.rows.size());
   for(Store.Row r:a.wall.rows)assertTrue(r.id>7);
   a.topicFeed("/",true);settle(a);assertEquals(1,a.wall.rows.size());
   s.exclude(new HashSet<>(Arrays.asList("归档","旅行/山野")));assertEquals(4,s.topics().size());
   assertTrue(s.topics().stream().noneMatch(t->t.folder&&t.tag.equals("归档")));
   s.exclude(Collections.singleton("旅行/山野"));assertEquals(5,s.topics().size());
   assertTrue(s.topics().stream().anyMatch(t->t.folder&&t.tag.equals("归档")&&t.count==1));
   assertTrue(s.hotTopics(now,7).stream().noneMatch(t->t.tag.equals("旅行/山野")));
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime) VALUES(20,'deep','旅行/海外/东京/a.md','旅行/海外/东京','夜景',?)",new Object[]{now});
   assertTrue(s.topics().stream().anyMatch(t->t.folder&&t.tag.equals("旅行/海外")&&t.count==1));
   assertEquals(8,(int)s.follows().get("旅行"));
   assertTrue(s.hotTopics(now,7).stream().anyMatch(t->t.folder&&t.tag.equals("旅行")&&t.count==8));
  }finally{a.disconnect();}
 }
 @Test public void aboutProfile()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="about";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/"+Uri.encode("我的日常")),a.key);
  try{
   s.config();a.covers.open();a.prefs.edit().putString(a.key+"nick","Universal Acid").apply();
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary,review) VALUES(1,'walk','生活/日常.md','生活','周末散步路线','去公园看看',2)");
   s.writeComment(1,0,"傍晚从河边绕回来，沿途有桂花。");
   Experience x=a.ux;x.profile(0,true);settle(a);capture(a.root,390,800,"/tmp/me236.png");
   assertNotNull(x.avatar);assertNull(x.land);
   assertNull(findText(a.root,"足迹"));findText(a.root,"设置").performClick();settle(a);
   assertNull(findText(a.root,"喜欢"));setting(a,"话题设置");assertNotNull(a.root.findViewWithTag("topic-1"));a.onBackPressed();
   assertNotNull(findText(a.root,"足迹保留"));capture(a.root,390,800,"/tmp/prefs236.png");
   x.settingsScroll.fullScroll(android.view.View.FOCUS_DOWN);
   capture(a.root,390,800,"/tmp/bottom236.png");
   ((android.view.View)findText(a.root,"关于 kukuO").getParent()).performClick();
   android.view.View panel=((android.view.ViewGroup)x.dialog.findViewById(android.R.id.content)).getChildAt(0);
   capture(panel,358,660,"/tmp/about236.png");
   assertNotNull(findText(panel,"kukuO＝库obsidian＝kukuO"));
   assertNotNull(findText(panel,"分享应用时请保留作者署名。"));
   assertNotNull(findText(panel,"作者　Universal Acid · @kukuO"));
   android.content.pm.PackageInfo pkg=a.getPackageManager().getPackageInfo(a.getPackageName(),0);
   assertNotNull(findText(panel,"版本　"+pkg.versionName+" · 构建 "+pkg.versionCode));
   findText(panel,"GitHub 主页 ↗").performClick();
   assertEquals("https://github.com/lyooooo",Shadows.shadowOf(a).getNextStartedActivity().getDataString());
   findText(panel,"开源许可").performClick();
   android.app.AlertDialog items=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   assertEquals(9,items.getListView().getCount());items.getListView().performItemClick(null,0,0);
   android.app.AlertDialog license=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   assertNotSame(items,license);assertTrue(org.robolectric.Shadows.shadowOf(license).getMessage().toString().contains("Universal Acid (@kukuO)"));license.dismiss();items.dismiss();
   capture(panel,288,410,"/tmp/small236.png");
   assertTrue(((android.view.ViewGroup)panel).getChildAt(0).canScrollVertically(1));
   findText(panel,"知道了").performClick();assertNull(x.dialog);
   Bitmap custom=x.avatar;x.land=custom;x.profile(0,true);settle(a);assertSame(custom,x.land);assertSame(custom,x.avatar);
  }finally{a.disconnect();}
 }
 @Test public void monthlySpike60()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="monthly60";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();s.setTopicSources(Store.BOTH);long now=System.currentTimeMillis(),day=86400000L;
   // 6 this week, 2 in the previous week, 3 older this month, 20 last month.
   for(int i=0;i<34;i++){
    long t=i<6?now-i*day:i<8?now-7*day:i<11?now-20*day:i<31?now-30*day:i==31?now+1:now;
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime,hidden,miss) VALUES(?,?,?,?,?,?,?,?)",new Object[]{i+1,"s"+i,"旅行/山野/"+i+".md","旅行/山野","散步",t,i==32?1:0,i==33?2:0});
    s.db.execSQL("INSERT INTO note_tag VALUES('旅行',?)",new Object[]{i+1});
   }
   assertEquals(2,s.hotTopics(now,7).size());
   for(Store.Hot h:s.hotTopics(now,7))assertEquals(6,h.count);
   List<Store.Hot> month=s.hotTopics(now,30);assertEquals(2,month.size());
   for(Store.Hot h:month)assertEquals(11,h.count);
   s.setDepth(Store.FOLDERS,2);s.setDepth(Store.TAGS,2);
   assertEquals(2,s.hotTopics(now,30).size());
   s.db.execSQL("UPDATE item SET mtime=? WHERE id<=6",new Object[]{now-15*day});
   assertTrue(s.hotTopics(now,30).isEmpty());
  }finally{a.disconnect();}
 }
 @Test public void hotBoard()throws Exception{
  assertEquals("50 篇",Main.hotLabel(50,7));
  assertEquals("51 篇 🔥",Main.hotLabel(51,7));
  assertEquals("100 篇 🔥",Main.hotLabel(100,30));
  assertEquals("101 篇 🔥🔥",Main.hotLabel(101,30));
  assertEquals("250 篇 🔥🔥🔥🔥",Main.hotLabel(250,7));
  assertEquals("251 篇 🔥🔥🔥🔥🔥",Main.hotLabel(251,7));
  assertEquals("9999 篇 🔥🔥🔥🔥🔥",Main.hotLabel(9999,30));
  assertEquals("9999 篇",Main.hotLabel(9999,0));
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="hot";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();s.setHeat(Store.Heat.LOW);a.covers.open();s.last=System.currentTimeMillis();long now=s.last;
   String[] names={"户外/徒步","图书","运动康复","饮食日记","摄影","日常","编程","画画","跑步","旅行","归档"};
   for(int i=0;i<18;i++){
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime,hidden,miss) VALUES(?,?,?,?,?,?,?,?)",new Object[]{i+1,"id"+i,"生活/"+i+".md","生活","山间徒步",now-i*10000L,i==16?1:0,i==17?2:0});
    s.db.execSQL("INSERT INTO note_tag VALUES(?,?)",new Object[]{names[Math.max(0,i-5)%names.length],i+1});
    if(i<4)s.db.execSQL("INSERT INTO note_tag VALUES('图书',?)",new Object[]{i+1});
    if(i<4)s.db.execSQL("INSERT INTO note_tag VALUES('运动康复',?)",new Object[]{i+1});
   }
   s.db.execSQL("UPDATE item SET mtime=? WHERE id=16",new Object[]{now-12*86400000L});
   List<Store.Hot> hot=s.hotTopics(now,7);
   assertEquals(3,hot.size());assertEquals(10,s.hotTopics(now,0).size());assertEquals("户外/徒步",hot.get(0).tag);assertEquals(6,hot.get(0).count);
   assertEquals(5,hot.get(1).count);
   a.topics();settle(a);capture(a.root,390,840,"/tmp/hot235.png");
   assertNotNull(findText(a.root,"热门话题榜"));
   findText(a.root,"总榜").performClick();settle(a);
   findText(a.root,"查看前 10 名").performClick();assertTrue(a.hotExpanded);
   findText(a.root,"30天").performClick();settle(a);assertEquals(30,a.hotDays);assertFalse(a.hotExpanded);
   findText(a.root,"总榜").performClick();settle(a);assertEquals(0,a.hotDays);
   ((android.view.View)findText(a.root,"户外/徒步").getParent()).performClick();settle(a);
   assertEquals("户外/徒步",a.topic);
   s.db.execSQL("UPDATE item SET mtime=? WHERE id<=6",new Object[]{now-12*86400000L});
   assertFalse(s.hotTopics(now,7).stream().anyMatch(t->t.tag.equals("户外/徒步")));
   assertEquals(6,s.hotTopics(now,30).get(0).count);
   a.topics();settle(a);capture(a.root,390,840,"/tmp/topicsTotal235.png");
   findText(a.root,"7天").performClick();settle(a);
   capture(a.root,390,840,"/tmp/quiet235.png");
   assertNotNull(findText(a.root,"最近没什么值得关注的"));
   s.db.execSQL("INSERT INTO note_tag SELECT '稳定',id FROM item WHERE id<=14");
   assertTrue(s.hotTopics(now,7).isEmpty()); // 8 vs 6
   s.db.execSQL("INSERT INTO note_tag VALUES('稳定',15)");
   assertEquals(9,s.hotTopics(now,7).get(0).count); // 9 vs 6
   s.db.beginTransaction();
   try{
    for(int id=101;id<=380;id++){
     s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime) VALUES(?,?,?,?,?,?)",new Object[]{id,"id"+id,"生活/"+id+".md","生活","日记",now});
     s.db.execSQL("INSERT INTO note_tag VALUES('户外/徒步',?)",new Object[]{id});
     if(id<=225)s.db.execSQL("INSERT INTO note_tag VALUES('图书',?)",new Object[]{id});
     if(id<=165)s.db.execSQL("INSERT INTO note_tag VALUES('运动康复',?)",new Object[]{id});
    }
    s.db.setTransactionSuccessful();
   }finally{s.db.endTransaction();}
   a.topics();settle(a);capture(a.root,390,840,"/tmp/fire235.png");
   assertNotNull(findText(a.root,"280 篇 🔥🔥🔥🔥🔥"));

  }finally{a.disconnect();}
 }
 @Test public void balancedPaper()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  String text="可以用荷荷巴油泡想要的味道，再加到蜡里。（或者浸泡油，待对比哪个更好用）（重点是没有味道的油）";
  Style st=new Style("黄油便签",8,1,0);st.min=3;st.max=10;st.size=19;
  for(int width:new int[]{150,180,210,320}){
   long seed=6L<<14;
   Covers.Art art=a.covers.new Art(st,text,seed);
   art.layout(0,0,width,a.covers.textHeight(st,text,seed,width));
   System.out.println("paper "+width+" "+art.lines);
   if(width==180){
    Bitmap sample=Bitmap.createBitmap(width*3,art.getHeight()*3,Bitmap.Config.ARGB_8888);
    Canvas c=new Canvas(sample);c.scale(3,3);art.draw(c);save(sample,"/tmp/paper233.png");
   }
   assertEquals(text,String.join("",art.lines));
   assertTrue(art.lines.size()<=7);
   assertTrue(art.lines.stream().noneMatch(s->s.length()<4||s.contains("）（")||s.startsWith("油")||s.startsWith("）")));
  }
 }
 // Skia changes edge coverage slightly when clipping paths or resampling a translated bitmap.
 // Compare every row to the single-canvas reference, including strip boundaries.
 void comparePixels(Bitmap reference,Bitmap actual,int maxError){
  assertEquals(reference.getWidth(),actual.getWidth());assertEquals(reference.getHeight(),actual.getHeight());
  int w=actual.getWidth();int[] a=new int[w],b=new int[w];long total=0;
  for(int y=0;y<actual.getHeight();y++){
   reference.getPixels(a,0,w,0,y,w,1);actual.getPixels(b,0,w,0,y,w,1);
   int row=0;
   for(int i=0;i<w;i++)if(a[i]!=b[i]){
    int error=0;for(int j=0;j<32;j+=8)error=Math.max(error,Math.abs(((a[i]>>>j)&255)-((b[i]>>>j)&255)));
    if(error>maxError)fail("Pixel mismatch "+i+","+y+" error "+error);
    row+=error;
   }
   assertTrue("Displaced row "+y,row<w*3);total+=row;
  }
  assertTrue(total*10L<(long)w*actual.getHeight());
 }
 void choosePages(ImageExport e){
  android.widget.TextView choice=e.depthButtons[e.plan.chapters.level(0)];
  if(e.menu)e.pick.performClick();
  choice=e.depthButtons[e.plan.chapters.level(0)];assertTrue(choice.isShown());choice.performClick();assertTrue(e.separate);assertTrue(e.depthButtons[e.headingDepth].isSelected());
  assertTrue(e.image.getDrawable() instanceof StripPreview);
  assertEquals(0,((StripPreview)e.image.getDrawable()).from);
 }
 void dragPreview(ImageExport e,float x,float y,float endX,float endY){
  long t=android.os.SystemClock.uptimeMillis();
  for(int i=0;i<3;i++){
   android.view.MotionEvent event=android.view.MotionEvent.obtain(t,t+i*70,i==0?0:i==1?2:1,i==0?x:endX,i==0?y:endY,0);
   e.scroll.dispatchTouchEvent(event);event.recycle();
  }
 }
 public static class TestGallery extends Fake {
  final ArrayList<java.io.ByteArrayOutputStream> images=new ArrayList<>();
  int completed;
  public Uri insert(Uri base,ContentValues values){
   Uri dest=Uri.withAppendedPath(base,Integer.toString(images.size()+1));
   java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
   images.add(out);Shadows.shadowOf(getContext().getContentResolver()).registerOutputStream(dest,out);
   return dest;
  }
  public int update(Uri uri,ContentValues values,String clause,String[] args){
   if(values.getAsInteger("is_pending")==0)completed++;
   return 1;
  }
 }
 @Test public void headingExport73()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="hierarchy";
  ImageExport e=new ImageExport(a);e.title="一座城的清晨";e.date="2026.12.25";e.night=false;
  String[] notes={e.title,"沿河的第一段路","从石桥出发","走到石桥中央，河面上还浮着薄雾。","桥边的早市","卖花的人","一束洋桔梗","摊主把刚到的花放进蓝色铁桶里。","穿过旧街，去找那家清晨就开门的面包店","门口排着三个人，空气里有黄油和麦子的香味。"};
  int[] levels={1,2,3,0,4,5,6,0,2,0};
  for(int i=0;i<notes.length;i++){
   e.lines.add(notes[i]);e.labels.add(notes[i]);if(levels[i]!=0)e.headings.put(i,levels[i]);
  }
  e.last=notes.length-1;e.choose();Shadows.shadowOf(Looper.getMainLooper()).idleFor(150,java.util.concurrent.TimeUnit.MILLISECONDS);
  ExportPlan p=e.plan;assertNotNull(p);assertEquals(3,e.breaks.length);
  assertFalse(p.card.quoted);assertEquals(notes.length,p.card.layers.size());
  assertNotSame(p.card.layout("同文",46,p.card.ink,4),p.card.layout("同文",46,p.card.ink));
  assertTrue(p.card.layout("同文",46,p.card.ink,4).getPaint().isFakeBoldText());
  int lastSize=Integer.MAX_VALUE;
  for(int i=0;i<7;i++)if(levels[i]!=0){
   int h=p.card.starts.get(i+1)-p.card.starts.get(i);
   assertTrue("Heading size at H"+levels[i],h<lastSize);lastSize=h;
  }
  Bitmap reference=p.bitmap(false);assertFalse(e.separate);
  TestGallery gallery=Robolectric.buildContentProvider(TestGallery.class).create("media").get();
  e.saveAction.performClick();waitForExport(e);assertEquals(1,gallery.completed);
  byte[] png=gallery.images.get(0).toByteArray();Bitmap full=BitmapFactory.decodeByteArray(png,0,png.length);
  save(full,"/tmp/headings73.png");
  // Allow the same clipped logo edge tolerance as exportStrip24. Check text rows exactly.
  comparePixels(reference,full,40);
  int[] row=new int[p.width],expectedRow=new int[p.width];
  for(int y=0;y<p.card.divider;y++){
   reference.getPixels(expectedRow,0,p.width,0,y,p.width,1);
   full.getPixels(row,0,p.width,0,y,p.width,1);
   assertArrayEquals(expectedRow,row);
  }
  int center=(p.card.starts.get(1)+p.card.starts.get(2)-22)/2;
  assertEquals(p.card.accent,full.getPixel(ShareCard.LEFT+3,center));
  choosePages(e);e.saveAction.performClick();waitForExport(e);assertEquals(3,gallery.completed);
  for(int i=0;i<2;i++){
   png=gallery.images.get(i+1).toByteArray();
   Bitmap part=BitmapFactory.decodeByteArray(png,0,png.length);
   Bitmap expected=Bitmap.createBitmap(reference,0,e.breaks[i],p.width,e.breaks[i+1]-e.breaks[i]);
   comparePixels(expected,part,40);part.recycle();expected.recycle();
  }
  reference.recycle();full.recycle();
  e.preparePieces();e.direct=true;e.setBounds(0,0);e.render.run();
  assertEquals(e.title,e.excerpt());assertFalse(e.plan.card.quoted);
  assertEquals(1,e.plan.card.layers.size());
  e.setBounds(1,1);e.night=true;e.render.run();
  assertFalse(e.plan.card.quoted);assertEquals(0xffbfa4ff,e.plan.card.accent);
  int middle=(e.plan.card.starts.get(0)+e.plan.card.divider-136)/4;
  assertEquals(e.plan.card.accent,e.plan.bitmap(true).getPixel(42,middle));
  e.direct=false;e.render.run();save(e.plan.bitmap(true),"/tmp/headingsDark73.png");
  a.ux.dismiss();
 }
 void waitForExport(ImageExport e)throws Exception{
  long timeout=System.nanoTime()+15000000000L;
  while(e.busy&&System.nanoTime()<timeout){Shadows.shadowOf(Looper.getMainLooper()).idle();Thread.sleep(4);}
  assertFalse(e.busy);
 }
 @Test public void fallbackHeadings73(){
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  String heading="一段很长的标题不应因为窄屏换行变成好几个段落";
  android.widget.TextView t=a.plainReader=a.txt("## "+heading+"\n正文\n```md\n# 示例\n```",16,a.BLACK,false);
  t.measure(exact(124),0);t.layout(0,0,124,t.getMeasuredHeight());
  ImageExport e=new ImageExport(a);e.start();
  assertEquals(1,e.headings.size());assertEquals(2,e.headings.get(0));assertEquals(heading,e.lines.get(0));
  assertTrue(e.lines.contains("# 示例"));a.ux.dismiss();
 }
 @Test public void plainLead74()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="sauce";
  ImageExport e=new ImageExport(a);e.title="意大利青酱";e.date="2026.12.25";
  Collections.addAll(e.lines,"▪ 罗勒青酱：松子＋帕马森奶酪＋蒜＋罗勒＋橄榄油＋盐","▪ 日晒番茄干青酱：日晒番茄干＋松子＋蒜＋橄榄油＋盐","▪ 蒜蓉青酱：蒜苔＋黑胡椒＋橄榄油＋盐");
  e.labels.addAll(e.lines);e.last=e.lines.size()-1;e.choose();
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(150,java.util.concurrent.TimeUnit.MILLISECONDS);
  TestGallery gallery=Robolectric.buildContentProvider(TestGallery.class).create("media").get();
  for(boolean dark:new boolean[]{false,true}){
   e.night=dark;e.render.run();
   ExportPlan p=e.plan;assertTrue(p.card.quoted);assertEquals(android.view.View.GONE,e.splitPanel.getVisibility());
   assertTrue(p.card.lineCuts.get(0)<p.card.starts.get(1));
   e.saveAction.performClick();waitForExport(e);
   byte[] bytes=gallery.images.get(dark?1:0).toByteArray();Bitmap png=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
   save(png,dark?"/tmp/sauceDark74.png":"/tmp/sauce74.png");
   for(Bitmap b:new Bitmap[]{png,p.bitmap(true)}){
    int scale=p.width/b.getWidth(),marks=0;
    int[] row=new int[b.getWidth()];
    for(int y=p.card.starts.get(0)/scale;y<p.card.starts.get(1)/scale;y++){
     b.getPixels(row,0,row.length,0,y,row.length,1);
     for(int pixel:row)if(pixel==p.card.marker)marks++;
    }
    assertEquals(0,marks);b.recycle();
   }
  }
  a.ux.dismiss();
 }
 @Test @Config(qualifiers="w320dp-h680dp-mdpi") public void levelStrip74()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="many";
  ImageExport e=new ImageExport(a);e.title="城市散步手记";e.night=false;
  for(int d:new int[]{1,2,3,4,5,6,6,5,4,3,2,1}){
   e.headings.put(e.lines.size(),d);e.lines.add("沿河走一段");e.lines.add("傍晚，水面上映着路灯的倒影。");
  }
  e.labels.addAll(e.lines);e.last=e.lines.size()-1;e.choose();
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(150,java.util.concurrent.TimeUnit.MILLISECONDS);
  android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
  capture(panel,320,680,"/tmp/many74.png");
  assertEquals(2,e.depthRow.getChildCount());assertTrue(e.single.isSelected());
  assertTrue(e.menu);int height=e.scroll.getHeight(),top=e.depthRow.getTop();
  e.pick.performClick();assertTrue(e.picking);
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(200,java.util.concurrent.TimeUnit.MILLISECONDS);
  capture(panel,320,680,"/tmp/manyOpen75.png");
  assertEquals(height,e.scroll.getHeight());assertEquals(top,e.depthRow.getTop());
  assertEquals(3,e.grid.getChildCount());assertTrue(e.depthButtons[6].isShown());
  e.depthButtons[6].performClick();assertFalse(e.picking);
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(170,java.util.concurrent.TimeUnit.MILLISECONDS);
  capture(panel,320,680,"/tmp/manySelected74.png");
  assertTrue(e.depthButtons[6].isSelected());assertTrue(e.pick.isSelected());
  assertEquals(0,e.pick.getLayout().getEllipsisCount(0));
  e.pick.performClick();
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(200,java.util.concurrent.TimeUnit.MILLISECONDS);
  capture(panel,320,680,"/tmp/selectedGrid75.png");
  e.picker(false);assertTrue(e.separate);
  assertEquals(6,e.headingDepth);
  assertEquals(e.plan.pages(6).length-1,e.breaks.length-1);
  a.ux.dismiss();
 }
 @Test @Config(qualifiers="w320dp-h640dp-mdpi") public void splitOriginal75()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="original75";
  ImageExport e=new ImageExport(a);e.title="散步";e.night=false;
  e.source=new Picture();Canvas canvas=e.source.beginRecording(540,3400);canvas.drawColor(Color.WHITE);e.source.endRecording();
  int i=0;
  for(int d:new int[]{1,2,3,4,5,6,6,5,4,3,2,1}){
   e.headings.put(i,d);e.block(i*120,i*120+100,"小路","小路");i++;
   e.block(i*120,i*120+100,"沿着河边走。","沿着河边走。");i++;
  }
  e.last=e.lines.size()-1;e.original=true;e.choose();e.render.run();await75(a);
  android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
  capture(panel,320,640,"/tmp/original75.png");
  int height=e.scroll.getHeight();e.pick.performClick();await75(a);
  capture(panel,320,640,"/tmp/originalGrid75.png");
  assertTrue(e.menu);assertTrue(e.picking);assertFalse(e.chooser.canScrollVertically(1));
  assertEquals(height,e.scroll.getHeight());
  for(int n=1;n<=6;n++){
   assertTrue(e.depthButtons[n].isShown());assertTrue(e.depthButtons[n].getHeight()>=44);
   assertEquals(2,e.depthButtons[n].getLineCount());
  }
  e.depthButtons[4].performClick();assertEquals(4,e.headingDepth);assertFalse(e.picking);
  e.pick.performClick();e.picker(false);assertEquals(4,e.headingDepth);
  e.single.performClick();assertFalse(e.separate);a.ux.dismiss();
 }
 @Test public void chapters72()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="chapter";
  ImageExport e=new ImageExport(a);e.title="城市散步手记";e.night=false;
  String[] notes={"城市散步手记","清晨，沿河走","过桥","雾气还没散，河上已经有人划船。","花市","摊主把刚到的洋桔梗插进一只蓝色铁桶里。","傍晚，回到老街","小书店","靠窗的位置堆满了新到的书。","巷口","过了拐角，路灯刚好亮起来。"};
  int[] depths={0,2,3,0,3,0,2,3,0,3,0};
  e.source=new Picture();Canvas canvas=e.source.beginRecording(540,notes.length*120);canvas.drawColor(Color.WHITE);e.source.endRecording();
  for(int i=0;i<notes.length;i++){
   e.block(i*120,i*120+100,notes[i],notes[i]);if(depths[i]>0)e.headings.put(i,depths[i]);
  }
  e.last=notes.length-1;e.choose();e.render.run();
  assertTrue(e.plan.height<7850);assertEquals(2,e.plan.chapters.level(0));assertEquals(3,e.breaks.length);
  assertEquals(5,e.plan.pages(3).length);choosePages(e);
  android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(150,java.util.concurrent.TimeUnit.MILLISECONDS);
  capture(panel,390,812,"/tmp/chapter72.png");
  e.pageNext.performClick();
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(230,java.util.concurrent.TimeUnit.MILLISECONDS);
  capture(panel,390,812,"/tmp/chapterNext72.png");
  assertEquals(e.breaks[1],((StripPreview)e.image.getDrawable()).from);
  assertEquals("H2 · 2 张",e.depthButtons[2].getText().toString());
  assertEquals("H3 · 4 张",e.depthButtons[3].getText().toString());
  int anchor=e.breaks[1];ExportPlan same=e.plan;
  e.depthButtons[3].performClick();
  assertSame(same,e.plan);assertSame(same.pages(3),e.breaks);
  assertEquals(3,e.headingDepth);assertEquals(5,e.breaks.length);assertEquals(2,e.pageIndex);
  assertEquals(anchor,((StripPreview)e.image.getDrawable()).from);
  assertEquals("分享 4 张",e.shareAction.getText().toString());
  assertTrue(e.depthButtons[3].isSelected());assertFalse(e.depthButtons[2].isSelected());
  capture(panel,390,812,"/tmp/depth74.png");
  e.depthButtons[2].performClick();assertEquals(1,e.pageIndex);
  e.single.performClick();assertTrue(e.single.isSelected());assertFalse(e.separate);
  e.depthButtons[3].performClick();assertEquals(0,e.pageIndex);
  e.style.performClick();e.render.run();
  int pad=e.plan.pad(540);
  assertArrayEquals(new int[]{0,470+pad,710+pad,1070+pad,e.plan.height},e.breaks);
  assertArrayEquals(new int[]{0,710+pad,e.plan.height},e.plan.pages());
  e.first=6;e.render.run();assertEquals(3,e.breaks.length);assertEquals(1070-720+pad,e.breaks[1]);
  e.first=0;e.card.performClick();e.preparePieces();e.direct=true;e.setBounds(0,e.pieces.size()-1);
  e.render.run();assertEquals(5,e.breaks.length);
  e.refine();
  android.app.AlertDialog field=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  String text=e.excerpt();
  android.widget.TextView selection=findText(field.getWindow().getDecorView(),text);
  android.text.Selection.setSelection((android.text.Spannable)selection.getText(),0,text.length());
  field.getButton(-1).performClick();e.render.run();
  assertEquals(5,e.breaks.length);assertEquals(text,e.excerpt());
  e.setBounds(e.pieces.size()-2,e.pieces.size()-1);e.render.run();
  assertFalse(e.separate);assertEquals(2,e.breaks.length);
  a.ux.dismiss();
 }
 @Test public void chapterLimits72(){
  ChapterPages chapters=new ChapterPages();
  chapters.block(0,1);chapters.block(160,2);chapters.block(290,0);
  chapters.block(400,3);chapters.block(600,0);chapters.block(4800,3);chapters.block(5000,0);
  chapters.block(9500,2);chapters.block(9550,3);chapters.block(9800,0);
  chapters.block(10300,2); // dangling heading
  ArrayList<Integer> paragraphs=new ArrayList<>(Arrays.asList(160,290,400,600,4500,4800,5000,9500,9550,9800));
  ArrayList<Integer> lines=new ArrayList<>(Arrays.asList(20,130,320,4600,4850,9690));
  chapters.protect(paragraphs,lines);
  assertEquals(Arrays.asList(400,4500,4800,9500),paragraphs);
  assertEquals(Arrays.asList(320,4600),lines);
  assertArrayEquals(new int[]{0,4800,9500,10500},chapters.plan(0,10500,paragraphs,lines));
  assertEquals(2,chapters.level(0));
 }
 @Test public void shareFlow24()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="flow";
  ImageExport e=new ImageExport(a);e.original=true;
  e.source=new Picture();Canvas src=e.source.beginRecording(320,9000);src.drawColor(Color.BLUE);Paint lower=new Paint();lower.setColor(Color.GREEN);
  src.drawRect(0,4200,320,9000,lower);e.source.endRecording();
  e.block(0,4200,"第一段",null);e.block(4200,9000,"第二段",null);
  e.last=1;e.choose();Shadows.shadowOf(Looper.getMainLooper()).idleFor(100,java.util.concurrent.TimeUnit.MILLISECONDS);
  assertNotNull(e.plan);choosePages(e);
  android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
  capture(panel,390,800,"/tmp/splitOriginal72.png");
  assertFalse(e.pageBack.isEnabled());assertTrue(e.pageNext.isEnabled());
  dragPreview(e,280,130,50,135);assertEquals(1,e.pageIndex);
  StripPreview frame=(StripPreview)e.image.getDrawable();assertEquals(e.breaks[1],frame.from);
  assertFalse(e.pageNext.isEnabled());assertTrue(e.pageBack.isEnabled());
  capture(panel,390,800,"/tmp/splitOriginalBottom72.png");
  assertEquals(Color.GREEN,frame.tiles.get(0).getPixel(40,0));
  e.expandIcon.performClick();assertTrue(e.expanded);
  dragPreview(e,70,130,240,133);assertEquals(0,e.pageIndex);
  dragPreview(e,230,200,170,75);assertEquals(0,e.pageIndex);
  e.collapseIcon.performClick();assertFalse(e.expanded);
  e.single.performClick();assertFalse(e.separate);assertTrue(e.single.isSelected());
  choosePages(e);e.pageNext.performClick();assertEquals(1,e.pageIndex);
  e.finish(false);
  waitForExport(e);
  android.content.Intent chooser=Shadows.shadowOf(a).getNextStartedActivity();assertNotNull(chooser);
  android.content.Intent intent=chooser.getParcelableExtra(android.content.Intent.EXTRA_INTENT);
  assertEquals(android.content.Intent.ACTION_SEND_MULTIPLE,intent.getAction());
  assertEquals(2,intent.getClipData().getItemCount());
  assertEquals(0,intent.getFlags()&android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
  int height=0;
  for(int i=0;i<2;i++){
   Uri uri=intent.getClipData().getItemAt(i).getUri();
   Bitmap png=BitmapFactory.decodeFile(new java.io.File(SharedImages.folder(a),uri.getLastPathSegment()).getPath());
   assertEquals(i==0?Color.BLUE:Color.GREEN,png.getPixel(40,i==0?png.getHeight()-1:0));height+=png.getHeight();png.recycle();
  }
  assertEquals(e.plan.height,height);
  TestGallery gallery=Robolectric.buildContentProvider(TestGallery.class).create("media").get();
  assertEquals("保存 2 张",e.saveAction.getText().toString());
  e.saveAction.performClick();
  waitForExport(e);assertEquals(2,gallery.completed);
  for(int i=0;i<2;i++){
   byte[] file=gallery.images.get(i).toByteArray();
   Bitmap part=BitmapFactory.decodeByteArray(file,0,file.length);
   assertEquals(e.breaks[i+1]-e.breaks[i],part.getHeight());
   assertEquals(i==0?Color.BLUE:Color.GREEN,part.getPixel(40,40));part.recycle();
  }
  e.finish(false);a.ux.dismiss();idle(a);
  waitForExport(e);assertNull(Shadows.shadowOf(a).getNextStartedActivity());
 }
 Bitmap streamed(ExportPlan p)throws Exception{
  java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
  StripPng.write(out,p.width,p.height,(b,y,h)->p.draw(b,false,y,h));
  byte[] bytes=out.toByteArray();
  return BitmapFactory.decodeByteArray(bytes,0,bytes.length);
 }
 @Test public void blankOrderedItems241()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="todo";
  ImageExport e=new ImageExport(a);
  for(String title:new String[]{"To-Do:","Not-to-Do 开关："}) {
   e.lines.add(title);e.lines.add(null);
   e.listBlock(e.lines.size()-1,new org.json.JSONArray("[[0,'1.','']]"));
  }
  e.last=3;
  for(boolean dark:new boolean[]{false,true}){
   e.night=dark;ExportPlan plan=new ExportPlan(e);
   assertEquals(4,plan.card.starts.size());
   Bitmap b=streamed(plan);
   for(int i:new int[]{1,3}){
    int start=plan.card.starts.get(i),end=i==1?plan.card.starts.get(2):plan.card.divider;
    assertTrue(end-start>45);int ink=0;
    for(int y=start;y<end-10;y++)for(int x=80;x<145;x++)if(b.getPixel(x,y)!=plan.card.paper)ink++;
    assertTrue(ink>20);
   }
   save(b,dark?"/tmp/todo241dark.png":"/tmp/todo241.png");b.recycle();
  }
 }
 @Test public void exportStrip24()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="dark";
  ImageExport e=new ImageExport(a);e.title="散步的尺度";e.date="2026.10.23";
  e.lines.add("慢下来，街道就有了细节。");e.lines.add(null);e.lines.add(null);
  e.listBlock(1,new org.json.JSONArray("[[0,'3.','<strong>旅行清单</strong>'],[1,'☑','准备好相机和充电器'],[1,'☐','带上笔记本'],[0,'4.','路上想去的地方']]"));
  e.quoteBlock(2,"<p>走走停停，记下沿途的故事。</p>");e.last=2;
  e.code=ShareCard.qr("https://example.org/walk");
  for(boolean dark:new boolean[]{true,false}){
   e.night=dark;
   ExportPlan plan=new ExportPlan(e);Bitmap expected=plan.bitmap(false),actual=streamed(plan);
   assertEquals(expected.getHeight(),actual.getHeight());
   assertEquals(dark?ShareCard.NIGHT:ShareCard.PAPER,actual.getPixel(88,plan.card.starts.get(1)+15));
   save(actual,dark?"/tmp/k24dark.png":"/tmp/k24light.png");
   comparePixels(expected,actual,40);expected.recycle();actual.recycle();
  }
 }
 @Test public void longExport24()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="long";
  ImageExport e=new ImageExport(a);e.title="沿着小路走";e.date="2026.10.23";
  String para="慢下来，街道就有了细节。修鞋摊旁边的桂花树，窗台上睡觉的猫，还有面包店每天换一次的手写菜单。";
  for(int i=0;i<69;i++){e.lines.add(para+para);e.labels.add(para);}
  e.last=e.lines.size()-1;e.choose();e.render.run();
  android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
  capture(panel,390,844,"/tmp/k24long.png");
  ExportPlan p=e.plan;assertNotNull(p);
  assertTrue(e.image.getDrawable() instanceof StripPreview);
  StripPreview preview=(StripPreview)e.image.getDrawable();
  assertTrue(preview.tiles.size()>0&&preview.tiles.size()<=4);
  assertTrue(p.height>16000&&p.height<=24000);
  e.scroll.scrollTo(0,100000);capture(panel,390,844,"/tmp/k24bottom.png");
  assertTrue(preview.tiles.size()<=4);
  int[] cuts=p.pages();assertEquals(0,cuts[0]);assertEquals(p.height,cuts[cuts.length-1]);
  for(int i=1;i<cuts.length;i++){
   assertTrue(cuts[i]>cuts[i-1]&&cuts[i]-cuts[i-1]<=7850);
   if(i<cuts.length-1)assertTrue(p.card.cuts.contains(cuts[i]));
  }
  final int[] stats=new int[3];
  long start=System.nanoTime();
  try(java.io.OutputStream out=new java.io.FileOutputStream("/tmp/k24long-output.png")){
   StripPng.write(out,p.width,p.height,(b,y,h)->{
    assertEquals(stats[0],y);stats[0]+=h;stats[1]++;stats[2]=Math.max(stats[2],b.getAllocationByteCount());
    p.draw(b,false,y,h);
   });
  }
  assertEquals(p.height,stats[0]);assertTrue(stats[2]<=1080*512*4);
  System.out.println("EXPORT24: height="+p.height+" strips="+stats[1]+" buffer="+stats[2]+" pages="+(cuts.length-1)+" ms="+(System.nanoTime()-start)/1000000);
  choosePages(e);assertTrue(e.separate);
  capture(panel,390,844,"/tmp/split72.png");
  capture(panel,320,620,"/tmp/small72.png");
  assertEquals("分享 3 张",e.shareAction.getText().toString());
  e.pageNext.performClick();assertEquals(1,e.pageIndex);
  e.pageBack.performClick();assertEquals(0,e.pageIndex);
  e.lines.set(0,para);
  e.lines.set(1,"傍晚出门，决定沿着小河绕一圈。过了桥，风里有一点桂花的甜味，才想起来又到了这个季节。");
  e.lines.set(2,"河对岸的路灯是从桥头一盏接一盏亮起来的。骑车的人停在桥上，把车靠在栏杆边，等同伴从坡下跟上来。");
  e.lines.set(3,"回程拐进一条没走过的巷子，门口摆着两把竹椅。一位阿姨把橘子皮剥成一朵小花，放在孙女的手心。");
  e.lines.set(4,"进家门前记下来，下次还想走这条路。");
  e.last=33;e.rangeLabels();e.render.run();choosePages(e);
  assertEquals(3,e.breaks.length);
  capture(panel,390,810,"/tmp/two72.png");
  e.last=1;e.render.run();assertFalse(e.separate);assertEquals(0,e.pageIndex);
  assertEquals(android.view.View.GONE,e.splitPanel.getVisibility());
  a.ux.dismiss();idle(a);assertNull(e.plan);
 }
 @Config(qualifiers="w680dp-h338dp-land-night-mdpi")
 @Test public void wideFlow()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="wide";
  ImageExport e=new ImageExport(a);e.title="一条小路";e.date="2026.12.25";
  for(int i=1;i<=88;i++){
   String text="第 "+i+" 段。走过这条安静的小路，发现河岸边多了一盏路灯。沿河的石阶上有人在钓鱼。晚风拂面，水面上闪着橘色的光。";
   e.lines.add(text);e.labels.add(text);
  }
  e.last=e.lines.size()-1;e.choose();e.render.run();
  android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
  choosePages(e);
  capture(panel,680,338,"/tmp/wide72.png");
  int[] where=new int[2];e.shareAction.getLocationInWindow(where);
  assertTrue(where[1]+e.shareAction.getHeight()<=338);
  assertTrue(e.shareAction.getHeight()>0);
  int count=e.breaks.length-1;
  for(int i=0;i<5;i++){
   dragPreview(e,280,130,50,135);assertEquals(Math.min(i+1,count-1),e.pageIndex);
  }
  e.expandIcon.performClick();
  capture(panel,680,338,"/tmp/wideExpanded72.png");
  assertTrue(e.expanded);
  for(int i=0;i<5;i++)dragPreview(e,35,135,300,146);
  assertEquals(0,e.pageIndex);e.collapseIcon.performClick();
  e.single.performClick();assertFalse(e.separate);a.ux.dismiss();
 }
 @Test public void originalLimit24()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  ImageExport e=new ImageExport(a);e.original=true;
  Picture source=e.source=new Picture();Canvas c=source.beginRecording(1080,25000);
  c.drawColor(Color.WHITE);Paint p=new Paint();p.setColor(Color.BLUE);c.drawRect(6,0,13,25000,p);source.endRecording();
  e.block(0,23910,"长图",null);
  ExportPlan plan=new ExportPlan(e);assertEquals(24000,plan.height);
  Bitmap b=Bitmap.createBitmap(plan.width,512,Bitmap.Config.ARGB_8888);
  for(int y=0;y<plan.height;y+=512){
   plan.draw(b,false,y,Math.min(512,plan.height-y));
   assertEquals(y==0?Color.WHITE:Color.BLUE,b.getPixel(54,0));
  }
  try(java.io.OutputStream out=new java.io.FileOutputStream("/tmp/k24max.png")){
   StripPng.write(out,plan.width,plan.height,(strip,y,h)->plan.draw(strip,false,y,h));
  }
  e.ends.set(0,23911);try{new ExportPlan(e);fail();}catch(IllegalArgumentException expected){}
  b.recycle();
 }
 @Test public void originalQuoteAlignment()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  Bitmap fixture=BitmapFactory.decodeFile("tests/plain234.png");
  org.json.JSONArray blocks=new org.json.JSONArray(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("tests/original233.json")),"UTF-8"));
  org.json.JSONArray rows=blocks.getJSONArray(1);
  ImageExport e=new ImageExport(a);
  e.page=a.reader=new android.webkit.WebView(a){
   protected void onMeasure(int w,int h){setMeasuredDimension(fixture.getWidth(),fixture.getHeight());}
   public void draw(Canvas c){c.drawBitmap(fixture,null,new Rect(0,0,getWidth(),getHeight()),null);}
  };
  e.pageWidth=fixture.getWidth();e.pageHeight=fixture.getHeight();
  android.widget.FrameLayout host=new android.widget.FrameLayout(a);host.addView(e.page,e.pageWidth,e.pageHeight);a.setContentView(host);
  host.measure(exact(e.pageWidth),exact(e.pageHeight));host.layout(0,0,e.pageWidth,e.pageHeight);
  e.page.setRight(e.pageWidth);e.page.setBottom(e.pageHeight);
  assertSame(a.reader,e.page);assertEquals(e.pageWidth,e.page.getWidth());assertEquals(e.pageHeight,e.page.getHeight());assertTrue(e.page.isAttachedToWindow());
  double ratio=e.pageWidth/blocks.getDouble(0);
  assertEquals(Color.WHITE,fixture.getPixel(19,320));
  e.readRules(new org.json.JSONArray(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("tests/rules234.json")),"UTF-8")));
  assertEquals(4,e.ruleBounds.size());
  for(int i=0;i<rows.length();i++){
   org.json.JSONArray r=rows.getJSONArray(i);
   e.block((int)Math.floor(r.getDouble(0)*ratio),(int)Math.ceil(r.getDouble(1)*ratio),r.getString(2),null);
  }
  e.original=true;e.last=5;a.readerPaper=Color.WHITE;
  for(int first:new int[]{0,1}){
   e.first=first;
   for(boolean small:new boolean[]{true,false}){
    Bitmap b=e.output(small);
    if(!small){Bitmap stripes=streamed(new ExportPlan(e));comparePixels(b,stripes,16);stripes.recycle();}
    int w=small?540:1080,pad=w/24;
    double zoom=(double)w/e.pageWidth;
    int x=pad+(int)(6.5*ratio*zoom);
    int start=pad+(int)((e.tops.get(1)-e.tops.get(first))*zoom);
    int end=pad+(int)((e.ends.get(1)-e.tops.get(first))*zoom);
    for(int y=pad;y<b.getHeight()-pad;y++){
     if(Math.abs(y-start)<3||Math.abs(y-end)<3)continue;
     int pixel=b.getPixel(x,y);
     if(y>=start&&y<end)assertTrue("missing stripe "+y,Color.blue(pixel)-Color.green(pixel)>45);
     else assertNotEquals("escaped stripe "+y,0xffc5aeff,pixel);
    }
    int hr=pad+(int)((e.tops.get(2)-e.tops.get(first))*zoom);
    assertTrue(Color.green(b.getPixel(pad+w/2,hr+1))<250);
    assertEquals(Color.WHITE,b.getPixel(pad+w/2,hr+6));
    if(first==0)save(b,small?"/tmp/preview234.png":"/tmp/export234.png");
   }
  }
  a.closeReader();
 }
 @Test public void quoteExport()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  ImageExport e=new ImageExport(a);e.title="CPA《会计》已学章节重点";e.date="2026.10.23";
  Collections.addAll(e.lines,null,null,"第一章 总论","一、知识点重点","财务报告目标与基本假设");
  e.quoteBlock(0,"<p><strong>整理说明</strong>：本文件基于您过往的学习记录与思考过程梳理而成，严格按教材章节归类去重，并<strong>补充了《2026年CPA会计》教材原书例题（保留原书例题标号）</strong>，每道例题下方均附有<strong>详细解析与账务处理</strong>，方便您对照教材查阅复习。</p>");
  e.quoteBlock(1,"");e.first=0;e.last=4;
  assertTrue(e.lines.get(0).startsWith("整理说明："));
  for(boolean dark:new boolean[]{false,true}){
   e.night=dark;Bitmap out=e.output(false),preview=e.output(true);
   assertEquals((out.getHeight()+1)/2,preview.getHeight());
   save(preview,dark?"/tmp/quoteNight232.png":"/tmp/quoteLight232.png");
   int bar=dark?0xffbfa4ff:0xffc5aeff;
   assertEquals(bar,out.getPixel(84,206));
   int y=206;while(y<out.getHeight()&&out.getPixel(84,y)==bar)y++;
   assertTrue(y>400&&y<out.getHeight()-200);
   for(;y<out.getHeight()-170;y++)assertNotEquals(bar,out.getPixel(84,y));
  }
 }
 @Test public void slidingSentenceRange()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="window";
  ImageExport e=new ImageExport(a);
  for(String s:new String[]{"散步的尺度","风停了。慢下来，街道就有了细节。窗台上睡着一只猫。","书店还亮着灯。","沿着河岸走回家。"}){
   e.lines.add(s);e.labels.add(s);
  }
  e.title=e.lines.get(0);e.date="2026.10.23";e.first=1;e.last=2;e.choose();
  e.freeTab.performClick();assertEquals(5,e.count());
  capture(a.ux.dialog.findViewById(android.R.id.content),390,844,"/tmp/start231.png");
  assertTrue(e.range.getWidth()>0);
  e.range.dispatchTouchEvent(android.view.MotionEvent.obtain(0,0,0,e.range.pos(1)+a.dp(9),22,0));
  e.range.dispatchTouchEvent(android.view.MotionEvent.obtain(0,20,1,e.range.pos(2)+a.dp(9),22,0));
  assertEquals("风停了。慢下来，街道就有了细节。",e.excerpt());
  e.scroll.dispatchTouchEvent(android.view.MotionEvent.obtain(0,0,0,100,200,0));
  e.scroll.dispatchTouchEvent(android.view.MotionEvent.obtain(0,30,2,100,200-a.dp(36),0));
  e.scroll.dispatchTouchEvent(android.view.MotionEvent.obtain(0,50,1,100,200-a.dp(36),0));
  assertEquals("慢下来，街道就有了细节。窗台上睡着一只猫。",e.excerpt());
  e.render.run();capture(a.ux.dialog.findViewById(android.R.id.content),390,844,"/tmp/range231.png");
  assertEquals(1080,e.output(false).getWidth());
  e.next.performClick();assertEquals("窗台上睡着一只猫。\n书店还亮着灯。",e.excerpt());
  e.step(50);assertEquals(3,e.piece);assertEquals(4,e.pieceEnd);assertFalse(e.next.isEnabled());
  e.rangeTab.performClick();assertEquals(1,e.first);assertEquals(2,e.last);
  e.freeTab.performClick();assertEquals(3,e.piece);assertEquals(4,e.pieceEnd);
  e.left.performClick();
  android.app.AlertDialog d=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  d.getListView().performItemClick(null,1,1);assertEquals(1,e.piece);assertEquals(4,e.pieceEnd);
  e.step(-10);assertEquals(0,e.piece);assertEquals(3,e.pieceEnd);
  e.setBounds(0,4);e.step(1);assertEquals(0,e.piece);assertEquals(4,e.pieceEnd);
  a.ux.dismiss();
 }
 @Test public void themeUpgrade(){
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="migration";
  assertArrayEquals(new String[]{"跟随 Obsidian（测试中）","浅色","深色","跟随系统","毛坯房"},a.themes);
  for(int old:new int[]{0,1,2,3,4,5,6,-1}){
   a.prefs.edit().putInt(a.key+"theme",old).apply();
   assertEquals(old>=0&&old<4?old:4,a.preference());
  }
 }
 @Test public void directExcerpt()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="swipe";
  assertEquals("毛坯房",a.themes[a.preference()]);
  a.prefs.edit().putInt("swipetheme",0).apply();assertEquals(0,a.preference());
  android.widget.TextView t=a.plainReader=a.txt("散步的尺度\n慢下来。看看窗外。\n再走一段。",16,a.BLACK,false);
  t.measure(exact(380),exact(180));t.layout(0,0,380,180);
  ImageExport e=new ImageExport(a);e.start();e.title="散步的尺度";e.first=1;e.last=1;
  e.freeTab.performClick();assertTrue(e.direct);assertEquals("慢下来。",e.excerpt());
  e.render.run();capture(a.ux.dialog.findViewById(android.R.id.content),390,844,"/tmp/drag230.png");
  e.scroll.dispatchTouchEvent(android.view.MotionEvent.obtain(0,0,0,100,200,0));
  e.scroll.dispatchTouchEvent(android.view.MotionEvent.obtain(0,30,2,100,200-a.dp(36),0));
  assertEquals("看看窗外。",e.excerpt());
  e.scroll.dispatchTouchEvent(android.view.MotionEvent.obtain(0,60,2,100,200,0));
  e.scroll.dispatchTouchEvent(android.view.MotionEvent.obtain(0,70,1,100,200,0));
  assertEquals("慢下来。",e.excerpt());
  e.step(100);assertEquals("再走一段。",e.excerpt());
  e.step(-100);assertEquals(0,e.piece);
  e.exact.performClick();
  android.app.AlertDialog d=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  android.widget.TextView field=(android.widget.TextView)findText(d.getWindow().getDecorView(),"慢下来。看看窗外。");
  android.text.Selection.setSelection((android.text.Spannable)field.getText(),1,6);
  d.getButton(-1).performClick();assertEquals("下来。看看",e.excerpt());
  e.style.performClick();assertTrue(e.original);assertFalse(e.direct);
  e.card.performClick();assertTrue(e.direct);assertEquals("下来。看看",e.excerpt());
  e.styleTab.performClick();assertTrue(e.direct&&e.styling);assertNotNull(e.output(true));
  e.qr.performClick();
  d=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  android.widget.EditText legend=(android.widget.EditText)findText(d.getWindow().getDecorView(),"扫码阅读原文");
  android.widget.LinearLayout fields=(android.widget.LinearLayout)legend.getParent();
  ((android.widget.EditText)fields.getChildAt(1)).setText("https://example.org/walk");
  legend.setText("一起去散步");d.getButton(-1).performClick();
  assertEquals("一起去散步",a.prefs.getString(a.key+"qrCaption",""));assertNotNull(e.code);
  Bitmap custom=e.output(false);save(custom,"/tmp/label230.png");
  e.caption="";assertFalse(custom.sameAs(e.output(false)));
  e.rangeTab.performClick();assertFalse(e.direct);assertEquals(1,e.first);assertEquals(1,e.last);
  e.style.performClick();assertFalse(e.freeTab.isEnabled());a.ux.dismiss();
 }
 @Test public void excerptCard()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  a.key="sample";a.prefs.edit().putString("samplenick","林川").apply();
  ImageExport e=new ImageExport(a);e.title="散步的尺度";e.date="2026.10.23";
  e.lines.add("慢下来，街道就有了细节。修鞋摊旁边的桂花树，窗台上睡觉的猫，还有面包店每天换一次的手写菜单。");
  assertEquals("慢下来，街道就有了细节。".length(),ShareCard.opening(e.lines.get(0)));
  e.first=e.last=0;e.code=ShareCard.qr("https://example.org/walk");e.signed=true;
  for(boolean dark:new boolean[]{false,true}){
   e.night=dark;Bitmap out=e.output(false);assertEquals(1080,out.getWidth());
   save(out,"/tmp/"+(dark?"night229":"cream229")+".png");
   Bitmap preview=e.output(true);assertEquals((out.getHeight()+1)/2,preview.getHeight());
   save(preview,"/tmp/"+(dark?"nightP229":"creamP229")+".png");
  }
  e.signed=e.showTitle=false;e.code=null;
  Bitmap anon=e.output(true);
  e.title="隐藏标题";a.prefs.edit().putString("samplenick","隐藏姓名").apply();
  assertTrue(anon.sameAs(e.output(true)));
 }
 @Test @Config(qualifiers="w390dp-h844dp-mdpi") public void commentJournal()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="journal";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/Universal_Acid"),a.key);
  try{
   s.config();a.covers.open();a.palette();Experience x=a.ux;
   a.prefs.edit().putString("journalnick","Universal Acid").putInt("journaltheme",1).apply();
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary) VALUES(1,'first','300.笔记/302.Stub/重复.md','300.笔记/302.Stub','重复','重复'),(2,'other','日记/散步.md','日记','散步','晚风')");
   s.setFollow("日记",true);s.setFollow("300.笔记/302.Stub",true);
   s.saveCover(1,a.covers.styles.get(1).json().toString(),"不妨把这一天再过一次",40,true,-1,-1);
   long first=s.writeComment(1,0,"啊？？？"),second=s.writeComment(1,0,"啊！！！");
   Calendar t=Calendar.getInstance();t.set(Calendar.HOUR_OF_DAY,7);t.set(Calendar.MINUTE,35);
   s.db.execSQL("UPDATE annotation SET created=? WHERE cid=?",new Object[]{t.getTimeInMillis(),second});
   t.add(Calendar.MINUTE,-1);s.db.execSQL("UPDATE annotation SET created=? WHERE cid=?",new Object[]{t.getTimeInMillis(),first});
   x.profile(0,true);settle(a);a.images.submit(()->{}).get();idle(a);capture(a.root,390,844,"/tmp/journal228.png");
   assertEquals(1,artCount(a.root,"不妨把这一天再过一次"));
   assertTrue(findText(a.root,"啊！！！").getTop()>=0);assertNotNull(described(a.root,"转发批注"));
   assertTrue(a.root.findViewWithTag(second).getTop()<a.root.findViewWithTag(first).getTop());
   described(a.root.findViewWithTag(first),"喜欢批注").performClick();settle(a);assertEquals(first,s.likes(2,1).get(0).id);
   findText(a.root,"最新在前").performClick();settle(a);capture(a.root,390,844,"/tmp/ascending228.png");
   assertTrue(a.root.findViewWithTag(first).getTop()<a.root.findViewWithTag(second).getTop());
   findText(a.root,"最早在前").performClick();settle(a);
   t.add(Calendar.DAY_OF_YEAR,-1);s.db.execSQL("UPDATE annotation SET created=? WHERE cid=?",new Object[]{t.getTimeInMillis(),first});
   long third=s.writeComment(1,0,"下次回看这篇的时候，记得把相似的段落整理到一起。");
   t.add(Calendar.DAY_OF_YEAR,1);t.add(Calendar.MINUTE,9);
   s.db.execSQL("UPDATE annotation SET created=? WHERE cid=?",new Object[]{t.getTimeInMillis(),third});
   a.prefs.edit().putInt("journaltheme",2).apply();x.profile(0,true);settle(a);capture(a.root,390,844,"/tmp/night228.png");
   assertNotNull(findText(a.root,"昨天"));assertEquals(2,artCount(a.root,"不妨把这一天再过一次"));
   s.writeComment(2,0,"傍晚再去河边散步");s.writeComment(1,0,"再读一次");x.profile(0,true);settle(a);
   assertEquals(3,artCount(a.root,"不妨把这一天再过一次"));
   findText(a.root,"啊？？？").performClick();settle(a);assertEquals(2,a.screen);assertNotNull(a.root.findViewWithTag(first));
  }finally{a.disconnect();}
 }
 @Test public void groupPickerPerformance()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="picker";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/vault"),a.key);
  java.util.concurrent.CountDownLatch resume=new java.util.concurrent.CountDownLatch(1);
  try{
   s.config();a.covers.open();a.palette();
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title) VALUES(1,'id','日记/春天.md','日记','在春天记下的小事')");
   for(String name:new String[]{"阅读摘录","生活灵感","旅行清单"})s.renameGroup(0,name);
   Store.Row r=s.query("id=1").get(0);s.readShelfNames();
   int[] changes={0};
   a.io.execute(()->{try{resume.await(10,java.util.concurrent.TimeUnit.SECONDS);}catch(InterruptedException ignored){}});
   Experience x=a.ux;Experience.GroupSheet p=x.new GroupSheet(r,()->changes[0]++);
   p.open();Shadows.shadowOf(Looper.getMainLooper()).idle();
   android.view.View box=x.dialog.findViewById(android.R.id.content);
   capture(box,390,400,"/tmp/before227.png");int height=p.choices.getHeight();
   assertFalse(p.counted);assertNotNull(findText(box,"生活灵感"));
   resume.countDown();settle(a);capture(box,390,400,"/tmp/after227.png");
   assertTrue(p.counted);assertEquals(height,p.choices.getHeight());
   android.view.View choice=(android.view.View)findText(box,"生活灵感").getParent();
   choice.performClick();choice.performClick();assertTrue(p.saving);settle(a);
   assertTrue(r.saved);assertEquals(1,changes[0]);assertEquals(2,s.groupOf(1));
   assertNull(x.dialog);assertNull(s.cachedShelves());
   List<Store.Shelf> groups=s.shelves();assertSame(groups,s.shelves());
   p=x.new GroupSheet(r,()->changes[0]++);p.open();settle(a);
   box=x.dialog.findViewById(android.R.id.content);capture(box,390,400,"/tmp/picker227.png");
   assertEquals(2,p.selected);
   assertTrue(((Experience.GroupSheet.Choice)findText(box,"生活灵感").getParent()).check.isSelected());
   described(box,"关闭收藏面板").performClick();settle(a);
   assertEquals(1,changes[0]);assertNull(x.dialog);
   s.db.beginTransaction();
   try{for(int i=1;i<=200;i++)s.renameGroup(0,"读书笔记 "+i);s.db.setTransactionSuccessful();}
   finally{s.db.endTransaction();}
   assertEquals(205,s.shelves().size());
   p=x.new GroupSheet(r,()->changes[0]++);p.open();settle(a);
   box=x.dialog.findViewById(android.R.id.content);capture(box,390,184+p.choices.getLayoutParams().height,"/tmp/long227.png");
   assertEquals(204,p.choices.getCount());assertTrue(p.choices.getChildCount()<=7);
   findText(box,"取消收藏").performClick();settle(a);assertFalse(r.saved);assertEquals(2,changes[0]);
   assertEquals(0,s.shelves().get(0).count);
   s.exclude(Collections.singleton("日记"));assertNull(s.cachedShelves());
   System.out.println("PASS: fixed picker height, no wait for counts, double-tap, cancel, 204 choices, cache invalidation");
  }finally{resume.countDown();a.disconnect();}
 }
 int artCount(android.view.View v,String text){
  int n=v instanceof Covers.Art&&text.equals(((Covers.Art)v).text)?1:0;
  if(v instanceof android.view.ViewGroup){
   android.view.ViewGroup group=(android.view.ViewGroup)v;
   for(int i=0;i<group.getChildCount();i++)n+=artCount(group.getChildAt(i),text);
  }
  return n;
 }
 @Test public void fixedLikedCovers()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="liked-covers";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/Universal_Acid"),a.key);
  try{
   s.config();a.covers.open();a.palette();Experience x=a.ux;
   String[] names={"周末散步路线","Morning Startup","Morning Startup","芙蓉蛋的体重管理"};
   String[] files={names[0],"2026-04-22","2026-04-23",names[3]};
   String[] excerpts={"傍晚沿河走，路过开满桂花的小院。","阳台的薄荷又冒出了新芽。","留一点时间，读完昨天的书。","每周记录体重和零食"};
   for(int i=0;i<4;i++){
    String folder=i==3?"猫咪手账":"200.生活/201.日记";
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary,liked) VALUES(?,?,?,?,?,?,?)",new Object[]{i+1,"n"+i,folder+"/"+files[i]+".md",folder,names[i],"其他摘要",i==3?0:1});
    s.saveCover(i+1,a.covers.styles.get(new int[]{3,0,1,5}[i]).json().toString(),excerpts[i],40+i,i!=1,-1,-1);
   }
   s.writeComment(4,0,"下周再称体重，记得把零食也算进去。");
   s.likeComment(s.comments(4,"",false,1).get(0),true);
   x.profile(1,true);settle(a);a.images.submit(()->{}).get();idle(a);
   capture(a.root,390,840,"/tmp/liked226.png");
   for(String text:excerpts)assertEquals(1,artCount(a.root,text));
   assertNotNull(findText(a.root,files[2]));assertNotNull(findText(a.root,"200.生活/201.日记"));assertNull(findText(a.root,names[2]));
   assertNull(findText(a.root,"加入笔记"));described(a.root,"转发批注").performLongClick();settle(a);
   assertNotNull(findText(x.dialog.findViewById(android.R.id.content),"复制文字"));x.dismiss();
   s.writeComment(1,0,"记得带相机");s.likeComment(s.comments(1,"",false,1).get(0),true);
   a.pivot=98765;x.profile(1,true);settle(a);assertEquals(2,artCount(a.root,excerpts[0]));
   Covers.Art art=(Covers.Art)described(a.root,excerpts[0]);assertEquals(Style.mix(1,40),art.seed);assertEquals(4,art.s.bg);
   x.likeScope=1;x.profile(1,true);settle(a);assertEquals(1,artCount(a.root,excerpts[0]));
   assertEquals(0,artCount(a.root,excerpts[3]));
   x.likeScope=2;x.profile(1,true);settle(a);assertEquals(1,artCount(a.root,excerpts[3]));
  }finally{a.disconnect();}
 }
 android.widget.EditText groupInput(android.view.View view){
  if(view instanceof android.widget.EditText)return (android.widget.EditText)view;
  if(view instanceof android.view.ViewGroup){
   android.view.ViewGroup group=(android.view.ViewGroup)view;
   for(int i=0;i<group.getChildCount();i++){android.widget.EditText e=groupInput(group.getChildAt(i));if(e!=null)return e;}
  }return null;
 }
 android.view.View described(android.view.View v,String name){
  if(name.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()))return v;
  if(v instanceof android.view.ViewGroup){
   android.view.ViewGroup g=(android.view.ViewGroup)v;
   for(int i=0;i<g.getChildCount();i++){android.view.View child=described(g.getChildAt(i),name);if(child!=null)return child;}
  }return null;
 }
 @Test public void collectionsAndLikes()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="groups";
  Uri tree=Uri.parse("content://demo/tree/"+Uri.encode("我的日常"));Store s=a.store=new Store(a,tree,a.key);
  try{
   s.config();a.covers.open();a.palette();Experience x=a.ux;
   String[] names={"周末的散步路线","芙蓉蛋的体重管理","想再读一遍的书","阳台种植手记"};
   for(int i=0;i<4;i++)s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary,samples,liked,saved) VALUES(?,?,?,?,?,?,?,?,?)",new Object[]{i+1,"n"+i,"生活/"+names[i]+".md","生活",names[i],names[i],names[i],i==0?1:0,100+i});
   s.db.execSQL("DELETE FROM reaction");s.db.setVersion(8);s.db.close();
   s=a.store=new Store(a,tree,a.key);s.config();
   assertEquals(1,s.likes(1,10).size());assertEquals(4,s.savedNotes(0,10).size());
   long first=s.renameGroup(0,"生活"),second=s.renameGroup(0,"阅读");
   s.renameGroup(first,"日常");s.fileNote(1,first);s.fileNote(2,first);s.fileNote(3,second);
   assertEquals(2,s.savedNotes(first,10).size());assertEquals(100,s.query("id=1").get(0).savedTime);
   assertEquals(1,s.savedNotes(0,10).size());
   try{s.renameGroup(0,"日常");fail();}catch(android.database.sqlite.SQLiteConstraintException ok){}
   long id=s.writeComment(2,0,"下周再称体重，记得把每天的零食也算进去。");
   x.profile(0,true);settle(a);described(a.root,"喜欢批注").performClick();settle(a);
   assertEquals(2,s.totals()[1]);assertEquals(1,s.likes(2,10).size());assertFalse(s.likes(2,10).get(0).row.liked);
   x.profile(1,true);settle(a);capture(a.root,390,840,"/tmp/likes225.png");
   assertNotNull(findText(a.root,names[0]));assertNotNull(findText(a.root,names[1]));
   described(a.root,"已喜欢，点击取消").performClick();settle(a);assertEquals(1,s.likes(0,10).size());
   s.writeComment(2,id,"记得称一下体重");assertEquals("记得称一下体重",s.likes(2,10).get(0).text);
   for(int i=0;i<28;i++)s.writeComment(2,0,"第"+i+"条");
   x.locate(s.likes(2,10).get(0));settle(a);assertNotNull(described(a.root,"取消喜欢批注"));
   described(a.root,"取消喜欢批注").performClick();settle(a);assertTrue(s.likes(0,10).isEmpty());
   a.onBackPressed();settle(a);
   x.profile(2,true);settle(a);capture(a.root,390,840,"/tmp/saved225.png");
   android.view.View gridOwner=a.root;described(a.root,"调整收藏分组").performClick();settle(a);
   android.view.View box=x.dialog.findViewById(android.R.id.content);
   capture(box,390,436,"/tmp/move225.png");((android.view.View)findText(box,"日常").getParent()).performClick();settle(a);
   assertEquals(3,s.savedNotes(first,10).size());assertSame(gridOwner,a.root);assertNotNull(findText(a.root,"日常 3"));assertNotNull(findText(a.root,"未分组 0"));
   findText(a.root,"管理分组").performClick();settle(a);
   described(x.dialog.findViewById(android.R.id.content),"管理日常").performClick();idle(a);
   ((android.view.View)findText(x.dialog.findViewById(android.R.id.content),"删除分组").getParent()).performClick();
   org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();settle(a);
   assertEquals(3,s.savedNotes(0,10).size());assertEquals(4,s.savedNotes(-1,10).size());
   findText(a.root,"管理分组").performClick();settle(a);
   findText(x.dialog.findViewById(android.R.id.content),"新建分组").performClick();idle(a);
   android.app.AlertDialog create=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   groupInput(create.findViewById(android.R.id.content)).setText("学习");
   create.getButton(-1).performClick();settle(a);assertTrue(x.shelfId>second);
   findText(a.root,"未分组 3").performClick();settle(a);assertEquals(0,x.shelfId);
   assertNotNull(findText(a.root,names[0]));assertNull(findText(a.root,names[2]));
   s.fileNote(3,-1);assertEquals(0,s.groupOf(3));assertEquals(3,s.savedNotes(-1,10).size());
   Store.Comment c=s.comments(2,"记得称",false,1).get(0);s.likeComment(c,true);
   s.exclude(Collections.singleton("生活"));assertTrue(s.likes(0,10).isEmpty());assertEquals(0,s.shelves().get(0).count);
   s.exclude(Collections.emptySet());s.removeComment(c);assertTrue(s.likes(0,10).isEmpty());
  }finally{a.disconnect();}
 }
 @Test public void drawerHierarchy()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="hierarchy";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/Universal_Acid"),a.key);
  try{
   s.config();a.covers.open();a.palette();
   s.db.execSQL("WITH RECURSIVE seq(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM seq WHERE n<4211) INSERT INTO item(id,doc,path,folder,title,summary,review) SELECT n,n,f||'/'||n||'.md',f,'笔记'||n,'今日',CASE WHEN n<=90 THEN n ELSE 0 END FROM (SELECT n,CASE WHEN n<=2243 THEN '300.笔记/302.Stub' ELSE '日记' END f FROM seq)");
   s.db.execSQL("INSERT INTO note_tag SELECT '信息源/图书',id FROM item WHERE id<=388");
   s.setFollow("300.笔记/302.Stub",true);s.setFollowTag("信息源/图书",true);
   s.db.execSQL("INSERT INTO follow_update VALUES(1,'信息源/图书',2)");
   assertTrue(s.hasUpdates());
   Experience x=a.ux;x.drawer();settle(a);
   android.view.View panel=((android.view.ViewGroup)x.dialog.findViewById(android.R.id.content)).getChildAt(0);
   assertNull(findText(panel,"388 篇"));assertNotNull(findText(panel,"2243 篇"));
   assertNotNull(described(panel,"有更新"));
   capture(panel,338,800,"/tmp/open224.png");
   ((android.view.View)findText(panel,"我的关注").getParent()).performClick();idle(a);
   assertTrue(s.hasUpdates());assertFalse(findText(panel,"信息源/图书").isShown());
   capture(panel,338,800,"/tmp/closed224.png");x.dismiss();
   a.prefs.edit().putInt(a.key+"theme",2).putBoolean("followNumbers",true).apply();a.palette();x.drawer();settle(a);
   panel=((android.view.ViewGroup)x.dialog.findViewById(android.R.id.content)).getChildAt(0);
   assertNull(findText(panel,"信息源/图书"));
   ((android.view.View)findText(panel,"我的关注").getParent()).performClick();settle(a);
   assertNull(findText(panel,"388 篇"));assertNotNull(described(panel,"1 篇未读"));
   capture(panel,338,800,"/tmp/dark224.png");
   ((android.view.View)findText(panel,"信息源/图书").getParent()).performClick();settle(a);
   assertEquals(Experience.CHANNEL,a.screen);assertFalse(s.hasUpdates());
   for(int i=0;i<10;i++){s.db.execSQL("INSERT INTO note_tag VALUES('tag"+i+"',1)");s.setFollowTag("tag"+i,true);}
   x.drawer();settle(a);panel=x.dialog.findViewById(android.R.id.content);
   assertNotNull(findText(panel,"查看全部 12 个关注"));assertNull(findText(panel,"tag9"));
   assertNull(findText(panel,"全部"));findText(panel,"查看全部 12 个关注").performClick();settle(a);
   assertEquals(Experience.FOLLOWING,a.screen);
   Bitmap img=Bitmap.createBitmap(20,20,Bitmap.Config.ARGB_8888);a.cache.put("test",img);a.covers.pets.put(1,img);
   a.onTrimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN);
   assertTrue(a.cache.size()<=a.cache.maxSize()/2);assertSame(img,a.cache.get("test"));assertSame(img,a.covers.pets.get(1));
   a.onTrimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW);assertEquals(0,a.cache.size());assertTrue(a.covers.pets.isEmpty());assertFalse(img.isRecycled());
   Uri share=SharedImages.create(a,img);java.io.File file=new java.io.File(SharedImages.folder(a),share.getLastPathSegment());
   assertTrue(file.setLastModified(System.currentTimeMillis()-SharedImages.LIFE-5000));SharedImages.prune(a);assertFalse(file.exists());
  }finally{a.disconnect();}
 }
 @Test public void interestWeights()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  a.key="weighted";Store s=a.store=new Store(a,Uri.parse("content://demo/tree/vault"),a.key);s.config();a.covers.open();
  try{
   assertEquals(1000,Interests.threshold(s));
   s.db.execSQL("WITH RECURSIVE seq(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM seq WHERE n<4200) INSERT INTO item(id,doc,path,folder,title,summary) SELECT n,n,f||'/'||n||'.md',f,'笔记'||n,'今日' FROM (SELECT n,CASE n%4 WHEN 0 THEN '生活日记' WHEN 1 THEN '阅读摘录' WHEN 2 THEN '工作记录' ELSE '旅行手记' END f FROM seq)");
   s.db.execSQL("INSERT INTO note_tag SELECT '猫咪',id FROM item WHERE id<=1000");
   s.db.execSQL("INSERT INTO note_tag SELECT '美食',id FROM item WHERE id<=1450");
   s.db.execSQL("INSERT INTO note_tag SELECT '日常',id FROM item WHERE id<=2380");
   s.db.execSQL("INSERT INTO note_tag SELECT '少量',id FROM item WHERE id<=999");
   Interests ranking=new Interests(s);assertFalse(ranking.enabled());
   Map<String,Integer> rules=new HashMap<>();
   rules.put("/生活日记",4);rules.put("/工作记录",0);rules.put("#少量",4);
   Interests.save(s,1000,rules);assertTrue(ranking.enabled());assertEquals(2,ranking.active.size());
   int high=0,low=0;Random random=new Random(13);
   for(int i=0;i<80;i++){
    List<Store.Row> rows=ranking.draw(i*33,8,"1,2",random);assertEquals(8,rows.size());
    Set<Long> unique=new HashSet<>();
    for(Store.Row r:rows){assertTrue(unique.add(r.id));assertTrue(r.id>2);if(r.id%4==0)high++;if(r.id%4==2)low++;}
   }
   assertTrue(high>low*3);
   rules.put("#猫咪",4);rules.put("#美食",1);Interests.save(s,1000,rules);
   assertTrue(ranking.enabled());assertEquals(4,ranking.active.size());
   Interests.Candidate c=new Interests.Candidate(1);c.match(0);c.match(4);assertEquals(2.125,c.weight(),0);
   a.prefsPage();Experience.InterestPage ui=a.ux.new InterestPage();ui.open();settle(a);
   capture(a.root,390,800,"/tmp/folders223.png");
   ui.tag=true;ui.refresh();idle(a);capture(a.root,390,800,"/tmp/tags223.png");
   ui.query.setText("#猫咪");assertEquals(2,ui.list.getChildCount());
   for(boolean dark:new boolean[]{true,false}){
    a.prefs.edit().putInt(a.key+"theme",dark?2:1).apply();a.palette();
    for(String name:new String[]{"更少","较少","较多","更多","默认"}){
     findText(ui.list,name).performClick();
     android.widget.TextView choice=findText(ui.list,name);
     assertTrue(choice.isSelected());assertEquals(a.RED,choice.getCurrentTextColor());
     assertEquals(a.WHITE,((android.graphics.drawable.GradientDrawable)choice.getBackground()).getColor().getDefaultColor());
    }
   }
   assertFalse(Interests.read(s).containsKey("#猫咪"));
   ui.change();android.app.AlertDialog dialog=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   android.widget.EditText field=(android.widget.EditText)findText(dialog.findViewById(android.R.id.content),"1000");
   field.setText("1");dialog.getButton(-1).performClick();assertEquals(1000,Interests.threshold(s));
   field.setText("1051");dialog.getButton(-1).performClick();assertEquals(1051,Interests.threshold(s));
   assertTrue(ranking.enabled());assertEquals(1,ranking.active.size());
   a.onBackPressed();assertEquals(3,a.screen);a.feed(1,true);settle(a);assertTrue(a.wall.weighted);
   a.wall.prepend(20);settle(a);a.wall.load();settle(a);
   HashSet<Long> seen=new HashSet<>();for(Store.Row r:a.wall.rows)assertTrue(seen.add(r.id));assertTrue(seen.size()>8);
   s.exclude(new HashSet<>(Arrays.asList("生活日记","工作记录")));assertFalse(ranking.enabled());
  }finally{a.disconnect();}
 }
 public static class LibraryProvider extends Fake{
  public android.database.Cursor query(Uri uri,String[] fields,String filter,String[] args,String order){
   android.database.MatrixCursor c=new android.database.MatrixCursor(fields);
   String id=android.provider.DocumentsContract.getDocumentId(uri);
   if(id.endsWith("失效"))return c;
   if(fields.length==1)c.addRow(new Object[]{"我的笔记"});
   return c;
  }
 }
 @Test public void librarySwitching()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  Robolectric.buildContentProvider(LibraryProvider.class).create("vaults");
  Uri one=Uri.parse("content://vaults/tree/"+Uri.encode("primary:个人/我的笔记"));
  Uri two=Uri.parse("content://vaults/tree/"+Uri.encode("primary:工作/我的笔记"));
  Uri stale=Uri.parse("content://vaults/tree/"+Uri.encode("primary:旅行/失效"));
  Uri expired=Uri.parse("content://vaults/tree/"+Uri.encode("primary:归档/读书摘录"));
  try{
   a.onActivityResult(4,-1,new android.content.Intent().setData(one));settle(a);settle(a);
   assertNotNull(a.store);assertEquals(one,a.store.tree);assertTrue(a.granted(one));
   String key=a.key;
   a.prefs.edit().putString(key+"nick","迟夏").putInt(key+"-quick-mode",1).apply();
   a.store.db.execSQL("INSERT INTO item(id,doc,title,path,folder) VALUES(1,'first','第一篇','第一篇.md','')");
   a.store.writeComment(1,0,"只在个人库");
   a.onActivityResult(4,-1,new android.content.Intent().setData(two));settle(a);settle(a);
   assertEquals(two,a.store.tree);assertNotEquals(key,a.key);assertEquals(0,a.store.commentCount(0));assertEquals(0,a.quickMode());
   a.prefs.edit().remove(Libraries.LIST).apply();a.libraries=new Libraries(a);
   assertEquals(2,a.libraries.entries.size());
   a.libraries.remember(two,"我的笔记");assertEquals(2,a.libraries.entries.size());
   a.libraries.rename(two);
   android.app.AlertDialog rename=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   ((android.widget.EditText)findText(rename.findViewById(android.R.id.content),"")).setText("工作手记");
   rename.getButton(-1).performClick();idle(a);a.ux.dismiss();
   assertEquals("工作手记",a.libraries.name(two));assertEquals("我的笔记",a.targetVault());
   a.libraries.remember(expired,"读书摘录");a.libraries.switchTo(expired);
   android.content.Intent picker=Shadows.shadowOf(a).getNextStartedActivity();
   assertEquals(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE,picker.getAction());assertEquals(0,picker.getFlags()&android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
   a.onActivityResult(4,0,null);assertEquals(two,a.store.tree);
   a.libraries.switchTo(one);settle(a);settle(a);assertEquals(one,a.store.tree);assertEquals(key,a.key);
   assertEquals(1,a.store.commentCount(0));assertEquals("迟夏",a.ux.nickname());assertEquals(1,a.quickMode());
   a.prefsPage();settle(a);
   a.libraries.show(false);idle(a);capture(a.ux.dialog.findViewById(android.R.id.content),390,450,"/tmp/switch223.png");
   a.libraries.show(true);idle(a);capture(a.ux.dialog.findViewById(android.R.id.content),390,474,"/tmp/manage223.png");a.ux.dismiss();
   a.onActivityResult(4,-1,new android.content.Intent().setData(stale));settle(a);
   assertEquals(one,a.store.tree);assertFalse(a.libraries.entries.containsKey(stale));
   org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().dismiss();
   a.libraries.remove(two);assertFalse(a.granted(two));assertEquals(one,a.store.tree);
   assertFalse(new Libraries(a).entries.containsKey(two));assertTrue(a.granted(one));
   a.libraries.remove(one);assertNull(a.store);assertFalse(a.granted(one));assertNull(a.prefs.getString("tree",null));
   a.onActivityResult(4,-1,new android.content.Intent().setData(one));settle(a);settle(a);
   assertEquals(1,a.store.commentCount(0));assertEquals(one,a.store.tree);
  }finally{a.disconnect();}
 }
 @Test public void quickModesAndLock()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  a.key="nav222";Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);s.config();a.covers.open();
  try{
   String vault="手记 & A#1",old="obsidian://new?vault={vault}&name=摘记-{time}";
   a.prefs.edit().putString(a.key+"vault",vault).putString(a.key+"url",old).apply();
   assertEquals(Main.STAMP,a.quickMode());assertFalse(a.external());
   assertTrue(a.quickLink(a.quickMode(),vault,new Date()).getQueryParameter("name").matches("[0-9]{17}"));
   a.prefsPage();Experience x=a.ux;screen20(a,"nav222");
   setting(a,"Obsidian 联动");x.settingsScroll.scrollTo(0,10000);capture(a.root,a.dp(390),a.dp(800),"/tmp/links222.png");
   assertNotNull(findText(a.root,vault));
   assertFalse(((android.view.View)findText(a.root,"目标库名").getParent()).isClickable());
   ((android.view.View)findText(a.root,"允许跳转到 Obsidian").getParent().getParent()).performClick();
   org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-2).performClick();idle(a);assertFalse(a.external());
   x.quickOptions();idle(a);android.view.View sheet=x.dialog.findViewById(android.R.id.content);
   capture(sheet,390,428,"/tmp/modes222.png");
   ((android.view.View)findText(sheet,"日记").getParent().getParent()).performClick();
   assertEquals(Main.DAILY,a.quickMode());a.quick();assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   sheet=x.dialog.findViewById(android.R.id.content);
   assertNotNull(findText(sheet,"轻点「＋」时"));assertNotNull(findText(sheet,"日记"));
   findText(sheet,"取消").performClick();idle(a);assertFalse(a.external());
   a.prefs.edit().putBoolean(a.key+"-external",true).apply();
   a.quick();idle(a);
   android.content.Intent daily=Shadows.shadowOf(a).getNextStartedActivity();
   assertEquals("md.obsidian",daily.getPackage());assertEquals("daily",daily.getData().getHost());
   assertEquals(vault,daily.getData().getQueryParameter("vault"));assertEquals(1,daily.getData().getQueryParameterNames().size());
   x.quickOptions();sheet=x.dialog.findViewById(android.R.id.content);
   android.view.View custom=(android.view.View)findText(sheet,"自定义 URL").getParent().getParent();
   custom.performClick();idle(a);android.app.AlertDialog warning=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   assertNotNull(findText(warning.findViewById(android.R.id.content),"自定义可能存在风险，请务必确定确信确实掌握url使用技巧"));
   assertNull(findText(sheet,old));warning.getButton(-2).performClick();idle(a);assertEquals(Main.DAILY,a.quickMode());
   custom.performClick();idle(a);android.app.AlertDialog again=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   assertNotSame(warning,again);again.getButton(-1).performClick();idle(a);
   sheet=x.dialog.findViewById(android.R.id.content);
   android.widget.EditText edit=(android.widget.EditText)findText(sheet,old);assertNotNull(edit);
   edit.setText(Main.DEFAULT+"&overwrite=true");findText(sheet,"保存并启用").performClick();assertNotNull(edit.getError());assertEquals(Main.DAILY,a.quickMode());
   findText(sheet,"文件夹示例").performClick();assertNull(edit.getError());capture(sheet,390,418,"/tmp/custom222.png");
   findText(sheet,"保存并启用").performClick();assertEquals(Main.CUSTOM,a.quickMode());assertNull(x.dialog);
   x.quickOptions();sheet=x.dialog.findViewById(android.R.id.content);
   ((android.view.View)findText(sheet,"自定义 URL").getParent().getParent()).performClick();idle(a);
   warning=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();assertNotSame(again,warning);assertTrue(warning.isShowing());
   warning.getButton(-2).performClick();idle(a);x.dismiss();
   Uri url=a.quickLink(Main.CUSTOM,vault,new Date());assertEquals(vault,url.getQueryParameter("vault"));assertTrue(url.getQueryParameter("file").matches("收件箱/[0-9]{17}"));
   assertFalse(a.safeTemplate("obsidian://new?vault={vault}&file=../{time}"));
   assertFalse(a.safeTemplate("obsidian://new?vault={vault}&name=x%26{time}"));
   assertTrue(a.safeTemplate("obsidian://open?vault={vault}&file=日志/{date}"));
   a.key="other222";assertFalse(a.external());assertEquals(Main.STAMP,a.quickMode());
  }finally{a.disconnect();}
 }
 @Test public void importedIconAndMissingStyle()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="icons221";
  Store db=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  Covers c=a.covers;
  try{
   c.open();c.edit(0);
   Uri icon=Uri.parse("content://demo/art/D2.png");
   Shadows.shadowOf(a.getContentResolver()).registerInputStreamSupplier(icon,()->{
    try{return new java.io.FileInputStream("visual/D2.png");}catch(Exception ex){throw new RuntimeException(ex);}
   });
   a.onActivityResult(10,-1,new android.content.Intent().setData(icon));settle(a);
   String path=c.draft.icon;assertTrue(path.startsWith("p_"));assertTrue(c.file(path).isFile());assertEquals("",c.draft.photo);
   c.draft.position=5;c.applySample();
   assertNotNull(a.cache.get("art/"+path));screen20(a,"icon221");
   Covers.Art art=(Covers.Art)c.preview.getChildAt(0);assertNotNull(art.sticker);assertSame(a.cache.get("art/"+path),art.sticker);assertEquals(5,art.slot());
   findText(a.root,"保存").performClick();c.open();
   Style old=c.styles.get(0);assertEquals(path,old.icon);assertEquals(5,old.position);
   String json=old.json().toString();
   db.db.execSQL("INSERT INTO item(id,doc,title,path,folder) VALUES(1,'d','日记','日记.md','')");
   db.saveCover(1,json,"保留摘录",36,true,11,15);
   Store.Row r=db.query("id=1").get(0);db.loadCovers(Collections.singletonList(r));
   old.enabled=false;c.save();assertEquals(path,c.resolve(r,99).icon);
   assertEquals(json,r.lockedStyle);
   c.styles.remove(0);c.save();Style selected=c.resolve(r,99);assertTrue(selected.enabled);assertNotEquals(old.uid,selected.uid);settle(a);
   c.open();Store.Row fresh=db.query("id=1").get(0);db.loadCovers(Collections.singletonList(fresh));
   assertEquals(selected.uid,c.resolve(fresh,99).uid);assertEquals(r.lockedStyle,fresh.lockedStyle);
   assertEquals("保留摘录",fresh.excerpt);assertEquals(11,fresh.start);assertEquals(15,fresh.end);assertTrue(fresh.manual);
   fresh.lockedStyle="broken";assertTrue(c.resolve(fresh,22).enabled);settle(a);
   db.loadCovers(Collections.singletonList(fresh));assertEquals(r.lockedStyle,fresh.lockedStyle);
   c.edit(0);c.samples.getChildAt(1).performClick();assertEquals(path,c.draft.icon);
   c.remove.performClick();org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();idle(a);
   assertFalse(c.file(path).exists());assertTrue(new java.io.File("visual/D2.png").exists());
  }finally{a.disconnect();}
 }
 @Test public void propertyIndex94()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  RenameFiles files=Robolectric.buildContentProvider(RenameFiles.class).create("props94").get();
  files.body="\ufeff---\r\naliases: [小猫, 'Mochi Cat']\r\nuid: 240203.223001\r\n状态: 已归档\r\n作者:\r\n  名字: 迟夏\r\n---\r\n随手记正文";
  Uri tree=Uri.parse("content://props94/tree/demo");
  Store s=new Store(a,tree,"props94"){
   String raw(String doc,int limit,ContentValues metadata){return files.body;}
  };
  java.util.concurrent.Callable<Void> scan=()->{s.inventory(false,()->{});return null;};
  try{
   a.index.submit(scan).get();
   long id=s.find("moCHI c",false,1).get(0).id;
   for(String q:new String[]{"小猫","240203.223001","状态","已归档","迟夏","uid","aliases"}){
    Store.Row r=s.find(q,false,3).get(0);
    assertEquals(id,r.id);assertTrue(r.propertyHit.contains(q));assertEquals("随手记正文",r.summary);
   }
   assertEquals(0,s.find("小猫",false,1,1,null).size());
   s.db.execSQL("UPDATE item SET liked=1,review=10");
   files.name="换名";files.stamp++;
   files.body="---\nalias:\n - 甜甜圈\n - 乳酪\n---\n随手记正文";
   a.index.submit(scan).get();
   assertEquals(id,s.find("乳酪",false,1).get(0).id);
   assertTrue(s.find("甜甜圈",false,1).get(0).liked);
   assertTrue(s.find("小猫",false,1).isEmpty());
   files.body="随手记正文";files.stamp++;a.index.submit(scan).get();
   assertTrue(s.find("乳酪",false,1).isEmpty());
  }finally{s.db.close();}
 }
 @Test public void propertyUpgrade94()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  Uri tree=Uri.parse("content://demo/tree/demo");
  Store old=new Store(a,tree,"old94");
  old.db.execSQL("DROP TRIGGER property_drop");old.db.execSQL("DROP TABLE note_property");
  old.db.execSQL("INSERT INTO item(id,doc,title,path,summary,liked,review) VALUES(1,'old','标题','标题.md','摘要',1,123)");
  old.db.close();
  Store s=new Store(a,tree,"old94");
  try{
   String source="---\naliases:\n  - 旧别名\n  - SecondName\n作者: '林川'\n...\n正文";
   Shadows.shadowOf(a.getContentResolver()).registerInputStreamSupplier(s.uri("old"),()->new java.io.ByteArrayInputStream(source.getBytes()));
   FullText ft=new FullText(s,new android.os.CancellationSignal());
   assertEquals(0,ft.build(n->{}));assertTrue(s.pendingProperties());
   s.backfillProperties();assertFalse(s.pendingProperties());assertEquals(0,ft.pending());
   assertTrue(ft.find("旧别名",false,5,0).isEmpty());
   Store.Row row=s.find("旧别名",false,5).get(0);
   assertTrue(row.liked);assertEquals(123,row.reviewTime);assertEquals("摘要",row.summary);
   assertEquals(1,s.find("secondname",false,5).size());
   assertEquals(1,s.find("林川",false,5).size());
   s.db.execSQL("UPDATE item SET hidden=1");assertTrue(s.find("林川",false,5).isEmpty());
   s.db.execSQL("UPDATE item SET hidden=0,miss=2");assertTrue(s.find("林川",false,5).isEmpty());
   s.db.execSQL("DELETE FROM item");
   assertEquals(0,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM note_property",null));
  }finally{s.db.close();}
 }
 @Test public void codeWrap94(){
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  ImageExport e=new ImageExport(a);
  e.lines.add(null);
  e.codeBlocks.put(0,"short");
  int h=new ExportPlan(e).height;
  e.codeBlocks.put(0,String.join("",Collections.nCopies(80,"wide string ")));
  ExportPlan plan=new ExportPlan(e);
  assertTrue(plan.height>h+500);
  assertTrue(plan.lines.size()>10);
 }
 @Test public void panelPalette94(){
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  ImageExport e=new ImageExport(a);e.title="混合内容";
  Picture pic=e.source=new Picture();Canvas c=pic.beginRecording(360,100);
  Paint ink=new Paint();ink.setColor(Color.MAGENTA);c.drawRect(120,20,240,80,ink);pic.endRecording();
  e.block(0,100,"图文",null);
  for(boolean dark:new boolean[]{false,true,false}){
   e.night=dark;a.readerPaper=dark?Color.WHITE:Color.BLACK;
   ExportPlan p=new ExportPlan(e);
   for(boolean small:new boolean[]{false,true}){
    Bitmap b=p.bitmap(small);
    int y=(p.card.starts.get(0)+100)/(small?2:1);
    assertEquals(dark?ShareCard.NIGHT:ShareCard.PAPER,b.getPixel(b.getWidth()/5,y));
    assertEquals(Color.MAGENTA,b.getPixel(b.getWidth()/2,y));b.recycle();
   }
  }
 }
 @Test public void searchBodies()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="full22";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);a.covers.open();
  try{
   for(int i=1;i<=27;i++){
    String title=i<=25?"阳台"+i:"日记"+i;
    s.db.execSQL("INSERT INTO item(id,doc,title,path,folder,summary) VALUES(?,?,?,?,?,?)",new Object[]{i,"d"+i,title,title+".md","","一句摘要"});
    final String source=(i==26?String.join("",Collections.nCopies(140000,"呀")):"")+"今天的阳台上有芙蓉蛋，hello world。";
    Shadows.shadowOf(a.getContentResolver()).registerInputStreamSupplier(s.uri("d"+i),()->new java.io.ByteArrayInputStream(source.getBytes()));
   }
   FullText f=new FullText(s,new android.os.CancellationSignal());
   assertEquals(0,f.build(n->{}));assertEquals(0,f.pending());
   System.out.println("Full text engine: "+android.database.DatabaseUtils.stringForQuery(s.db,"SELECT sql FROM sqlite_master WHERE name='body_fts'",null));
   assertEquals(2,f.find("阳台",false,30,0).size());assertEquals(27,f.find("芙蓉蛋",false,30,0).size());
   assertEquals(27,f.find("hello world",false,30,0).size());
   assertEquals(0,f.find("芙蓉火",false,30,0).size());
   s.db.execSQL("UPDATE item SET hidden=1 WHERE id=27");assertEquals(1,f.pending());assertEquals(1,f.find("阳台",false,30,0).size());
   s.db.execSQL("UPDATE item SET mtime=77 WHERE id=26");
   Shadows.shadowOf(a.getContentResolver()).registerInputStreamSupplier(s.uri("d26"),()->new java.io.ByteArrayInputStream("阳台里的西红柿".getBytes()));
   assertEquals(0,f.build(n->{}));assertEquals(1,f.find("西红柿",false,30,0).size());
   assertEquals(25,f.find("芙蓉蛋",false,30,0).size());
   Experience x=a.ux;x.openSearch();x.choose("阳台");settle(a);
   android.view.View first=findText(a.root,"阳台1");assertNotNull(first);
   findText(a.root,"查看更多").performClick();settle(a);settle(a);
   assertSame(first,findText(a.root,"阳台1"));assertNotNull(findText(a.root,"日记26"));
   android.os.CancellationSignal stop=x.queryStop;
   x.returnFromSearch();assertTrue(stop.isCanceled());assertNull(x.searchBody);assertNull(x.queryStop);
   s.db.execSQL("UPDATE item SET mtime=78 WHERE id=26");
   try{new FullText(s,stop).build(n->{});fail();}catch(android.os.OperationCanceledException expected){}
   assertEquals(1,f.pending());
  }finally{a.disconnect();}
 }
 @Test public void paletteAndDelete()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="panel213";
  Covers c=a.covers;
  try{
   String key="i_test_山间散步.jpg";
   java.nio.file.Files.copy(new java.io.File("assets/cover/sun.jpg").toPath(),c.file(key).toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
   c.open();c.edit(0);
   c.samples.getChildAt(3).performClick();assertEquals(3,c.draft.pet);assertEquals(1,c.styles.get(0).pet);
   screen20(a,"pet213");
   Covers.Art card=(Covers.Art)c.preview.getChildAt(0);
   card.dispatchTouchEvent(android.view.MotionEvent.obtain(0,0,0,card.getWidth()*.21f,card.getWidth()*.15f,0));
   card.dispatchTouchEvent(android.view.MotionEvent.obtain(0,20,1,card.getWidth()*.8f,card.getHeight()*.9f,0));
   assertEquals(5,c.draft.position);assertEquals(-1,c.styles.get(0).position);
   c.tabs[1].performClick();c.samples.getChildAt(1).performClick();
   assertEquals(1,c.draft.bg);assertEquals(3,c.draft.pet);screen20(a,"bg213");
   c.tabs[2].performClick();
   for(int i=1;i<c.samples.getChildCount();i++)if(key.equals(c.samples.getChildAt(i).getTag()))c.samples.getChildAt(i).performClick();
   assertEquals(key,c.draft.photo);screen20(a,"custom213");
   findText(a.root,"保存").performClick();c.open();c.edit(0);assertEquals(5,c.draft.position);assertEquals(key,c.draft.photo);
   c.tabs[2].performClick();c.remove.performClick();
   org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-2).performClick();idle(a);assertTrue(c.file(key).exists());
   Store db=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);db.db.execSQL("INSERT INTO item(id,doc,title,path,folder) VALUES(1,'a','a','a.md','')"); Store.Row frozen=db.query("id=1").get(0);frozen.lockedStyle=c.draft.json().toString();frozen.manual=true;
   assertEquals(key,c.resolve(frozen,0).photo);
   c.remove.performClick();org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();idle(a);
   assertFalse(c.file(key).exists());assertTrue(new java.io.File("assets/cover/sun.jpg").exists());
   c.open();assertEquals("",c.styles.get(0).photo);assertEquals("",c.resolve(frozen,0).photo);assertEquals(1,c.resolve(frozen,0).bg);assertEquals(3,c.resolve(frozen,0).pet);
  }finally{a.disconnect();}
 }
 @Test public void openAndPreview()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  a.key="pictures";a.prefs.edit().putBoolean(a.key+"-external",true).apply();Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  s.config();a.covers.open();
  a.prefs.edit().putString(a.key+"vault","中文 & A+B").commit();
  String path="旅行/照片 (春) & 测试.md";
  s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary,cover) VALUES(99,'post',?,'旅行','随笔','内容','../图/小猫%20(1).png')",new Object[]{path});
  s.db.execSQL("INSERT INTO image(doc,path,base,mtime,bytes) VALUES('photo','图/小猫 (1).png','小猫 (1).png',10,10)");
  Store.Row note=s.query("id=99").get(0);
  assertEquals("photo",s.image("旅行",note.cover)[0]);
  assertEquals("photo",s.image("旅行","小猫 (1).png")[0]);
  assertNull(s.image("旅行","../../图/小猫 (1).png"));
  try{
   Shadows.shadowOf(a.getContentResolver()).registerInputStreamSupplier(s.uri("photo"),()->{
    try{return new java.io.FileInputStream("assets/cover/pet1.png");}catch(Exception e){throw new RuntimeException(e);}
   });
   java.util.concurrent.CyclicBarrier start=new java.util.concurrent.CyclicBarrier(2);
   java.util.concurrent.Future<Bitmap> first=a.images.submit(()->{start.await();return a.localImage(s,"旅行",note.cover,540);});
   java.util.concurrent.Future<Bitmap> second=a.images.submit(()->{start.await();return a.localImage(s,"旅行","小猫 (1).png",540);});
   Bitmap shared=first.get(5,java.util.concurrent.TimeUnit.SECONDS);
   assertTrue(shared.getWidth()>0);assertSame(shared,second.get(5,java.util.concurrent.TimeUnit.SECONDS));
   assertSame(shared,a.localImage(s,"旅行",note.cover,540));
   Shadows.shadowOf(a.getContentResolver()).registerInputStream(s.uri("post"),new java.io.ByteArrayInputStream("正文\n![[小猫 (1).png|200]]".getBytes()));
   a.feed(1,true);idle(a);idle(a);
   assertNull(findText(a.root,"收藏"));
   ((android.view.View)findText(a.root,"书签").getParent()).performClick();idle(a);idle(a);
   assertEquals(4,a.mode);assertNotNull(findText(a.root.getChildAt(0),"书签"));
   a.feed(1,true);idle(a);idle(a);
   a.tile(note,200).performClick();
   assertEquals(2,a.screen);idle(a);
   assertNotNull(a.reader);
   assertNotNull(findText(a.root,"旅行"));
   a.openPhoto(note,note.cover);idle(a);
   android.app.Dialog zoom=org.robolectric.shadows.ShadowDialog.getLatestDialog();assertTrue(zoom.isShowing());zoom.dismiss();
   android.os.Bundle state=new android.os.Bundle();a.onSaveInstanceState(state);
   assertEquals("post",state.getString("document"));
   android.webkit.WebView old=a.reader;
   old.getWebViewClient().onRenderProcessGone(old,null);idle(a);
   assertNotNull(a.reader);assertNotSame(old,a.reader);
   assertEquals(1,a.history.size());
   assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   android.widget.LinearLayout bar=(android.widget.LinearLayout)a.root.getChildAt(0);
   java.util.ArrayList<android.view.View> actions=new java.util.ArrayList<>();
   bar.findViewsWithText(actions,"更多操作",android.view.View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
   assertEquals(1,actions.size());actions.get(0).performClick();
   assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   android.view.View button=a.ux.dialog.findViewById(android.R.id.content);
   assertNull(findText(button,"笔记字体与字号"));assertNotNull(findText(button,"分享图片"));
   capture(button,390,272,"/tmp/more73.png");
   ((android.view.View)findText(button,"在 Obsidian 中打开").getParent().getParent()).performClick();
   android.content.Intent sent=Shadows.shadowOf(a).getNextStartedActivity();
   assertEquals("md.obsidian",sent.getPackage());assertEquals("open",sent.getData().getHost());
   assertEquals("中文 & A+B",sent.getData().getQueryParameter("vault"));
   assertEquals(path,sent.getData().getQueryParameter("file"));
   a.onBackPressed();assertEquals(1,a.screen);
   s.exclude(Collections.singleton("图"));
   assertNotNull(s.image("旅行",note.cover));a.cache.evictAll();assertNotNull(a.localImage(s,"旅行",note.cover,540));
  }finally{a.disconnect();}
 }
 @Test public void upgrade() throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  Uri tree=Uri.parse("content://demo/tree/demo");String key="old";
  android.database.sqlite.SQLiteDatabase old=android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(new java.io.File(a.getNoBackupFilesDir(),key+".db"),null);
  old.execSQL("CREATE TABLE IF NOT EXISTS item(id INTEGER PRIMARY KEY,doc TEXT UNIQUE,path TEXT,folder TEXT,title TEXT,summary TEXT,cover TEXT,mtime INTEGER,bytes INTEGER,miss INTEGER DEFAULT 0,liked INTEGER DEFAULT 0,saved INTEGER DEFAULT 0,comment TEXT DEFAULT '',review INTEGER DEFAULT 0)");
  old.execSQL("CREATE INDEX IF NOT EXISTS channel ON item(folder,id)");
  old.execSQL("CREATE INDEX IF NOT EXISTS recent ON item(mtime DESC,id DESC)");
  old.execSQL("CREATE INDEX IF NOT EXISTS review ON item(review,id)");
  old.execSQL("CREATE INDEX IF NOT EXISTS saved ON item(saved DESC,id DESC) WHERE saved>0");
  old.execSQL("CREATE INDEX IF NOT EXISTS location ON item(path)");
  old.execSQL("CREATE INDEX IF NOT EXISTS title ON item(title)");
  old.execSQL("CREATE TABLE IF NOT EXISTS image(doc TEXT PRIMARY KEY,path TEXT,base TEXT,mtime INTEGER,bytes INTEGER,miss INTEGER DEFAULT 0)");
  old.execSQL("CREATE INDEX IF NOT EXISTS image_path ON image(path)");
  old.execSQL("CREATE INDEX IF NOT EXISTS image_name ON image(base)");
  old.execSQL("CREATE TABLE IF NOT EXISTS follow(folder TEXT PRIMARY KEY)");
  old.execSQL("CREATE TABLE IF NOT EXISTS meta(last INTEGER)");
  old.execSQL("CREATE TABLE IF NOT EXISTS bookmark(path TEXT,dir INTEGER,PRIMARY KEY(path,dir))");
  old.execSQL("CREATE TABLE IF NOT EXISTS excluded(path TEXT PRIMARY KEY)");
  old.execSQL("CREATE TABLE IF NOT EXISTS directory(path TEXT PRIMARY KEY)");
  old.execSQL("ALTER TABLE item ADD COLUMN samples TEXT");
  old.execSQL("ALTER TABLE item ADD COLUMN hidden INTEGER NOT NULL DEFAULT 0");
  old.execSQL("ALTER TABLE image ADD COLUMN hidden INTEGER NOT NULL DEFAULT 0");
  old.execSQL("CREATE TABLE IF NOT EXISTS seen(doc TEXT PRIMARY KEY) WITHOUT ROWID");
  old.execSQL("INSERT INTO item(id,doc,title,path,folder,saved,comment) VALUES(23,'d','标题','旅行/山野.md','旅行',234,'批注')");
  old.execSQL("INSERT INTO meta VALUES(987)");
  old.setVersion(2);old.close();
  Store db=new Store(a,tree,key);
  assertEquals(0,db.last);assertEquals(10,db.db.getVersion());
  ContentValues v=new ContentValues();v.put("doc","d");v.put("_tags","书籍\n日常");v.put("tagged",1);
  db.flush(new ArrayList<>(Arrays.asList(v)),new ArrayList<>(),new ArrayList<>());
  assertEquals(2,db.tags(23).size());
  Store.Row note=db.query("id=23").get(0);
  assertEquals("批注",db.comments(23,"",false,10).get(0).text);assertEquals(234,note.savedTime);
  v.put("_tags","日常");db.flush(new ArrayList<>(Arrays.asList(v)),new ArrayList<>(),new ArrayList<>());
  assertEquals(1,db.topics().size());db.db.close();
 }
 void idle(Main a)throws Exception{
  a.io.submit(()->{}).get();Shadows.shadowOf(Looper.getMainLooper()).idle();
 }
 @Test public void demo()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  assertEquals(0,a.screen);
  a.key="example";Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  s.config();a.covers.open();
  assertEquals(10,s.db.getVersion());
  for(String dir:new String[]{"旅行/山野","旅行/城市","旅行社"}){
   ContentValues v=new ContentValues();v.put("folder",dir);v.put("doc",dir);v.put("path",dir+"/test.md");
   v.put("title","例子");v.put("summary","测试文字");v.put("samples","多行笔记示例，写一点今天的事。再记一点明天的事。读书和旅行，都是生活的一部分。");v.put("_tags","读书\n旅行");v.put("tagged",1);
   s.flush(new ArrayList<>(Arrays.asList(v)),new ArrayList<>(),new ArrayList<>());
  }
  assertEquals(2,(int)s.folders().get("旅行"));assertEquals(3,s.topics().get(0).count);
  s.exclude(Collections.singleton("旅行"));
  assertEquals(1,s.folders().size());assertEquals(1,s.topics().get(0).count);
  s.exclude(Collections.emptySet());
  a.feed(1,true);idle(a);idle(a);
  a.wall.layout(0,0,390,690);idle(a);assertTrue(a.wall.visible.size()>0);
  assertEquals(3,a.wall.rows.size());
  a.topics();idle(a);assertEquals(2,a.topicList.size());
  a.topicFeed("旅行");idle(a);idle(a);assertEquals(3,a.wall.rows.size());
  a.folder="旅行";a.feed(3,false);idle(a);idle(a);assertEquals(2,a.wall.rows.size());
  a.prefsPage();a.covers.list();a.covers.edit(0);assertEquals(7,a.screen);a.onBackPressed();
  a.covers.styles.get(0).max=7;a.covers.save();Covers again=new Covers(a);again.open();
  assertEquals(7,again.styles.get(0).max);
  // Vary range and ensure recreated styles choose the same layout for the same key.
  for(int j=0;j<1000;j++){
   long k=Style.mix(1010,j);
   assertEquals(again.style(k).name,a.covers.style(k).name);
   assertTrue(again.style(k).count(k)>=3&&again.style(k).count(k)<=7);
  }
  assertEquals(12,again.styles.size());
  Bitmap board=Bitmap.createBitmap(900,760,Bitmap.Config.ARGB_8888);
  Canvas canvas=new Canvas(board);canvas.drawColor(Color.LTGRAY);int idx=0;
  String[] texts={"允许自己慢慢来。花有花期，你有节奏。","读过的书，怎么记住？合上书，用自己的话再讲一遍。","坐在草坡上，看云走过。不必赶路，慢慢等日出。","生活的诗意藏在琐碎里。窗台的光，新开的花，都值得写下。","先写下来，再慢慢修改。每天留出一刻钟，写给自己。","没有写完的，明天再继续。把线索都放在这里，留给以后的自己。"};
  for(Style st:again.styles.subList(0,6)){
   Covers.Art art=again.new Art(st,"云影慢慢移向对岸。天光把木屋染成蜂蜜色。每天在这里散步，和沿途的人打招呼。",47);
   art.layout(0,0,190,256);art.draw(new Canvas(Bitmap.createBitmap(190,256,Bitmap.Config.ARGB_8888)));
   assertTrue(art.lines.size()>=3&&art.lines.size()<=7);
   assertTrue(art.textSize>0);
   art=again.new Art(st,texts[idx],(long)(1+idx%3)<<14);
   if(st.pet>0)art.sticker=BitmapFactory.decodeFile("assets/cover/pet"+st.pet+".png");
   if(st.bg==2)art.image=BitmapFactory.decodeFile("assets/cover/sun.jpg");
   canvas.save();canvas.translate((idx%3)*300+8,(idx/3)*380+8);canvas.scale(1.5f,1.5f);canvas.clipRect(0,0,189,242);
   art.layout(0,0,189,242);art.draw(canvas);canvas.restore();idx++;
  }
  try(java.io.OutputStream out=new java.io.FileOutputStream("/tmp/native.png")){board.compress(Bitmap.CompressFormat.PNG,95,out);}
  Style layout=again.styles.get(1);
  layout.min=4;layout.max=4;
  Covers.Art mixed=again.new Art(layout,"今天用 Obsidian 整理书架，写下 2026 年的阅读计划。",123);
  mixed.layout(0,0,208,240);
  assertTrue(mixed.lines.toString(),mixed.lines.stream().anyMatch(x->x.contains("Obsidian")));
  for(String one:mixed.lines){
   assertFalse(one.matches("^[。！？，、：；）】》].*"));
   assertFalse(one.matches(".*[（【《]$"));
  }
  a.covers.edit(1);
  for(boolean font:new boolean[]{false,true}){
   Uri uri=Uri.parse("content://demo/art/"+(font?"font":"pic"));
   String asset=font?"/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf":"assets/cover/sun.jpg";
   if(!new java.io.File(asset).isFile())continue;
   Shadows.shadowOf(a.getContentResolver()).registerInputStream(uri,new java.io.FileInputStream(asset));
   a.covers.receive(new android.content.Intent().setData(uri),font);
   idle(a);
   String name=font?a.covers.draft.face:a.covers.draft.photo;
   assertFalse("import "+asset,name.isEmpty());
   assertTrue(a.covers.file(name).length()>0);
   a.covers.styles.set(1,a.covers.draft);a.covers.save();again.open();
   assertEquals(name,font?again.styles.get(1).face:again.styles.get(1).photo);
  }
  a.disconnect();
 }
 void save(Bitmap bitmap,String path)throws Exception{
  try(java.io.OutputStream out=new java.io.FileOutputStream(path)){bitmap.compress(Bitmap.CompressFormat.PNG,95,out);}
 }
 int exact(int px){return android.view.View.MeasureSpec.makeMeasureSpec(px,android.view.View.MeasureSpec.EXACTLY);}
 @Test public void shortCovers()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  Bitmap board=Bitmap.createBitmap(800,740,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(board);c.drawColor(0xfffafafa);
  String[] samples={"未命名 15","13:13 蚜虫变多了！ladybug还没发货。","Description:","一个收纳系统（3D打印）思路"};
  for(int j=0;j<4;j++){
   Style st=Style.defaults().get(j==3?5:4);
   String label=Style.choose(samples[j],"阳台种植记录",0);
   if(j==2){assertEquals("阳台种植记录",label);label=Style.choose("",samples[j],0);}
   if(j==1)assertTrue(label.startsWith("蚜虫"));
   for(int n=3;n<=7;n++){
    st.min=st.max=n;
    Covers.Art art=a.covers.new Art(st,label,0);
    art.sticker=BitmapFactory.decodeFile("assets/cover/pet"+st.pet+".png");
    art.layout(0,0,190,175);
    if(j==0||j==2)assertEquals(Collections.singletonList(label),art.lines);
    if(j==1)assertTrue(art.lines.toString(),art.lines.stream().anyMatch(x->x.contains("ladybug")));
    if(j==1&&n==4)assertTrue(art.lines.contains("还没发货。"));
    if(j==3)assertTrue(art.lines.toString(),art.lines.stream().anyMatch(x->x.contains("（3D打印）")));
    if(n==4){
     c.save();c.translate((j%2)*400+10,(j/2)*370+10);c.scale(2,2);c.clipRect(0,0,190,175);
     art.draw(c);c.restore();
    }
   }
  }
  save(board,"/tmp/short.png");
 }
 @Test public void foldersAndGallery()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  a.key="folders";Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  s.config();a.covers.open();
  Map<String,Store.Counts> data=new TreeMap<>();
  data.put("附件",new Store.Counts(0,186));data.put("日记",new Store.Counts(82,3));data.put("旅行",new Store.Counts(1,0));data.put("旅行/城市",new Store.Counts(11,12));data.put("旅行/山野",new Store.Counts(9,8));data.put("读书",new Store.Counts(36,0));data.put("工作",new Store.Counts(58,0));
  s.publishCounts(data);s.exclude(Collections.singleton("附件"));
  a.openExclusions();idle(a);Exclusions x=a.exclusions;
  x.expanded.add("旅行");x.toggle("旅行");x.filter(true);assertEquals(4,x.rows.size());
  x.search.setText("山野");assertEquals(1,x.rows.size());x.search.setText("");x.filter(false);
  assertTrue(x.summary.getText().toString().contains("21 篇"));
  int w=a.dp(390),h=a.dp(820);
  x.page.measure(exact(w),exact(h));x.page.layout(0,0,w,h);
  Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(-1);x.page.draw(c);save(b,"/tmp/exclusions.png");
  s.db.execSQL("INSERT INTO item(doc,path,folder,title) VALUES('post','日记/今天.md','日记','今天')");
  Store.Row note=s.query("doc='post'").get(0);
  for(String id:new String[]{"wide","tall"}){
   s.db.execSQL("INSERT INTO image(doc,path,base) VALUES(?,?,?)",new Object[]{id,"附件/"+id+".png",id+".png"});
   Bitmap bm=Bitmap.createBitmap(id.equals("wide")?400:60,id.equals("wide")?300:120,Bitmap.Config.ARGB_8888);
   java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();bm.compress(Bitmap.CompressFormat.PNG,100,out);
   Shadows.shadowOf(a.getContentResolver()).registerInputStreamSupplier(s.uri(id),()->new java.io.ByteArrayInputStream(out.toByteArray()));
  }
  android.widget.LinearLayout slot=a.box(true);
  a.gallery(a.root,slot,s,note,Arrays.asList("wide.png","missing.png","tall.png"));
  for(int j=0;j<100&&slot.getChildCount()==0;j++){Thread.sleep(10);idle(a);}
  Main.Gallery g=(Main.Gallery)slot.getChildAt(0);
  assertEquals(2,g.paths.size());
  for(int width:new int[]{320,390}){
   g.measure(exact(width),0);assertEquals(width*2,g.getMeasuredHeight());g.layout(0,0,width,width*2);
   assertEquals(width*2,g.strip.getChildAt(0).getHeight());assertEquals(width*2,g.strip.getWidth());
   g.scrollTo(width,0);assertEquals(width*2,g.getHeight());assertEquals("2 / 2",g.counter.getText().toString());
  }
  long time=android.os.SystemClock.uptimeMillis();
  for(int action:new int[]{0,2,2,1}){
   float px=action==0?40:action==1?340:240;
   g.dispatchTouchEvent(android.view.MotionEvent.obtain(time,time+(action==0?0:action==1?120:60),action,px,90,0));
  }
  Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
  g.computeScroll();assertEquals(0,g.getScrollX());
  a.disconnect();
 }
 public static class Fake extends android.content.ContentProvider{
  public boolean onCreate(){return true;}
  public android.database.Cursor query(Uri uri,String[] fields,String filter,String[] args,String order){
   android.database.MatrixCursor c=new android.database.MatrixCursor(fields);
   String dir=android.provider.DocumentsContract.Document.MIME_TYPE_DIR;
   if(fields.length==1){c.addRow(new Object[]{"demo"});return c;}
   switch(android.provider.DocumentsContract.getDocumentId(uri)){
    case "demo":c.addRow(new Object[]{"images","附件",dir,0,0});break;
    case "images":c.addRow(new Object[]{"sub","春天",dir,0,0});break;
    case "sub":c.addRow(new Object[]{"leaf","花.png","image/png",1,2});c.addRow(new Object[]{"hidden","私密.md","text/plain",1,2});break;
   }
   return c;
  }
  public String getType(Uri uri){return null;}
  public Uri insert(Uri u,ContentValues v){throw new AssertionError();}
  public int update(Uri u,ContentValues v,String f,String[] args){throw new AssertionError();}
  public int delete(Uri u,String f,String[] args){throw new AssertionError();}
 }
 public static class RenameFiles extends Fake{
  String name="原笔记",body="# 原标题\n笔记正文不会随文件名更改 #标签",folder="";
  long stamp=20;
  boolean copy,fail;
  public android.database.Cursor query(Uri uri,String[] fields,String filter,String[] args,String order){
   android.database.MatrixCursor c=new android.database.MatrixCursor(fields);
   if(fields.length==1){c.addRow(new Object[]{"demo"});return c;}
   if(fields.length==2)return c;
   if(!folder.isEmpty()&&"demo".equals(android.provider.DocumentsContract.getDocumentId(uri))){
    c.addRow(new Object[]{"dir",folder,android.provider.DocumentsContract.Document.MIME_TYPE_DIR,0,0});return c;
   }
   long size=body.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
   c.addRow(new Object[]{folder+"/"+name,name+".md","text/plain",stamp,size});
   if(copy)c.addRow(new Object[]{"copy","副本.md","text/plain",stamp,size});
   if(fail)c.addRow(new Object[]{null,"错误.md","text/plain",0,0});
   return c;
  }
 }
 @Test @Config(qualifiers="zh-rCN-w390dp-h820dp-mdpi")
 public void manualRecovery53()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="recovery53";
  boolean[] alive={false},available={true};
  Robolectric.buildContentProvider(RecoveryProvider.class).create("files53");
  Store s=a.store=new Store(a,Uri.parse("content://files53/tree/demo"),a.key){
   String raw(String doc,int limit,ContentValues metadata)throws java.io.IOException{
    if(doc.equals("lost")&&!alive[0])throw new java.io.FileNotFoundException();
    if(doc.equals("new")&&!available[0])throw new java.io.IOException();
    return "a";
   }
  };
  s.config();a.covers.open();
  s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary,miss,liked,review,hidden) VALUES"+
   "(1,'lost','学习/读书摘录.md','学习','散步的尺度','慢下来，街道就有了细节。',0,1,580,0),"+
   "(2,'new','随笔/散步的尺度.md','随笔','散步的尺度','慢下来，街道就有了细节。',0,0,120,0),"+
   "(3,'other','学习/散步的尺度.md','学习','散步的尺度','关于城市街道与步行的札记。',0,0,0,0),"+
   "(4,'hidden','私人/摘录.md','私人','散步的尺度','秘密',0,1,0,1),"+
   "(5,'hiddenOld','私人/旧.md','私人','旧笔记','秘密',2,1,0,1),"+
   "(6,'empty','旧/未读.md','旧','未读','未读',1,0,0,0)");
  s.fileNote(1,s.renameGroup(0,"读书"));long group=s.renameGroup(0,"随笔");s.fileNote(2,group);
  s.writeComment(1,0,"旧批注");s.writeComment(2,0,"新批注");
  s.likeComment(s.comments(1,"",false,1).get(0),true);
  Store.Row lostRow=s.query("id=1").get(0);
  assertNotNull(s.unavailable(lostRow,true));
  s.db.execSQL("UPDATE item SET miss=2 WHERE id=1");s.saveCover(1,"paper","摘录",1,true,1,2);s.saveCover(2,"star","自动",2,false,0,0);
  assertEquals(1,s.missingCount());Store.LinkNote source=s.linkChoices(null,"读书",0).get(0);
  assertEquals(0,s.linkChoices(source,"秘密",0).size());assertEquals(3,s.linkChoices(source,"步行",0).get(0).id);
  Store.LinkNote target=s.linkChoices(source,"",0).get(0);assertEquals(2,target.id);
  alive[0]=true;assertFalse(s.manualLink(source,target));alive[0]=false;
  available[0]=false;try{s.manualLink(source,target);fail();}catch(java.io.IOException expected){}available[0]=true;
  s.db.execSQL("UPDATE item SET hidden=1 WHERE id=2");assertFalse(s.manualLink(source,target));s.db.execSQL("UPDATE item SET hidden=0 WHERE id=2");
  a.feed(2,true);settle(a);
  assertNotNull(findText(a.root,"重新链接"));
  ((android.view.View)findText(a.root,"重新链接").getParent()).performClick();settle(a);
  assertEquals(Experience.RELINK,a.screen);a.onBackPressed();settle(a);assertEquals(2,a.mode);
  a.detail(lostRow);settle(a);findText(a.root,"重新链接笔记").performClick();settle(a);
  assertEquals(1,a.ux.recovery.old.id);a.onBackPressed();settle(a);assertEquals(2,a.screen);
  for(int tab:new int[]{0,2,1}){a.ux.profile(tab,true);settle(a);assertNotNull(findText(a.root,"重新链接"));}
  ((android.view.View)findText(a.root,"重新链接").getParent()).performClick();settle(a);
  Experience.Recovery ui=a.ux.recovery;
  capture(a.root,390,780,"/tmp/lost53.png");
  assertEquals(1,ui.notes.size());ui.list.performItemClick(ui.list.getChildAt(0),0,0);settle(a);
  capture(a.root,390,780,"/tmp/link53.png");
  assertEquals(2,ui.notes.size());ui.input.setText("随笔");Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(230));settle(a);
  assertEquals(1,ui.notes.size());ui.list.performItemClick(ui.list.getChildAt(0),0,0);
  findText(a.ux.dialog.findViewById(android.R.id.content),"取消").performClick();assertEquals(1,s.missingCount());
  ui.confirm(target);findText(a.ux.dialog.findViewById(android.R.id.content),"确认链接").performClick();
  settle(a);settle(a);assertEquals(0,s.missingCount());assertFalse(s.manualLink(source,target));
  assertEquals(2,s.commentCount(2));assertEquals(group,s.groupOf(2));
  assertEquals(1,s.query("id=2 AND review=580 AND liked=1 AND saved>0").size());
  assertEquals(2,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM reaction WHERE note=2",null));
  assertEquals(1,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM note_cover WHERE note=2 AND manual=1",null));
  a.onBackPressed();settle(a);assertEquals(Experience.ME,a.screen);
  assertNull(findText(a.root,"重新链接"));s.db.close();
 }
 public static class RecoveryProvider extends Fake{
  boolean restored,loading,denied;
  public android.database.Cursor query(Uri uri,String[] fields,String filter,String[] args,String order){
   android.database.MatrixCursor c=new android.database.MatrixCursor(fields);
   if(fields.length==1){c.addRow(new Object[]{"我的库"});return c;}
   String id=android.provider.DocumentsContract.getDocumentId(uri);
   if(id.equals("demo")){
    c.addRow(new Object[]{"学习","dir"});
    c.addRow(new Object[]{"新笔记.md","new"});
   }else if(id.equals("dir")){
    if(denied){c.close();throw new SecurityException();}
    if(loading){
     android.os.Bundle extras=new android.os.Bundle();
     extras.putBoolean(android.provider.DocumentsContract.EXTRA_LOADING,true);c.setExtras(extras);
    }
    if(restored)c.addRow(new Object[]{"旧笔记.md","other"});
   }
   return c;
  }
 }
 @Test public void expiredDocument54()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  RecoveryProvider provider=Robolectric.buildContentProvider(RecoveryProvider.class).create("recovery54").get();
  Store s=new Store(a,Uri.parse("content://recovery54/tree/demo"),"expired54"){
   String raw(String doc,int limit,ContentValues metadata){
    if(doc.equals("lost"))throw new SecurityException("stale document URI");
    return "a";
   }
  };
  try{
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,miss,liked,review) VALUES(1,'lost','学习/旧笔记.md','学习','旧笔记',2,1,580),(2,'new','新笔记.md','我的库','新笔记',0,0,120)");
   new FullText(s,new android.os.CancellationSignal()).setup();
   Store.LinkNote old=s.linkChoices(null,"",0).get(0),next=s.linkChoices(old,"",0).get(0);
   provider.restored=true;assertFalse(s.manualLink(old,next));provider.restored=false;
   provider.loading=true;
   try{s.manualLink(old,next);fail();}catch(Store.LinkFailure expected){assertTrue(expected.getMessage().contains("原目录"));}
   provider.loading=false;provider.denied=true;
   try{s.manualLink(old,next);fail();}catch(Store.LinkFailure expected){assertTrue(expected.getMessage().contains("原目录"));}
   provider.denied=false;
   assertEquals(1,s.missingCount());assertTrue(s.manualLink(old,next));
   assertEquals(1,s.query("id=2 AND review=580 AND liked=1").size());
  }finally{s.db.close();}
 }
 @Test @Config(qualifiers="zh-rCN-w390dp-h820dp-mdpi")
 public void manageLost55()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="lost55";
  RenameFiles files=Robolectric.buildContentProvider(RenameFiles.class).create("lost55").get();
  Store s=a.store=new Store(a,Uri.parse("content://lost55/tree/demo"),a.key){
   String raw(String doc,int limit,ContentValues metadata){return files.body;}
  };
  try{
   s.config();a.covers.open();
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary,miss,liked,review,hidden) VALUES"+
    "(1,'a','读书/城市散步.md','读书','城市散步','在街角停下来。',2,1,580,0),"+
    "(2,'b','日记/周日.md','日记','周日','散步时看到一只猫。',2,0,500,0),"+
    "(3,'c','摄影/光影.md','摄影','光影','不同时间的光线。',2,0,480,0),"+
    "(4,'d','日记/周一.md','日记','周一','下午去买面包。',2,0,350,0),"+
    "(5,'e','随笔/树.md','随笔','树','桂花开了。',2,0,220,0),"+
    "(6,'f','排除/文件.md','排除','文件','',2,0,100,1)");
   s.db.execSQL("INSERT INTO bookmark VALUES('摄影',1)");
   long shelf=s.renameGroup(0,"读书");s.fileNote(1,shelf);s.writeComment(1,0,"还有一条散步路线");
   s.pin(2,"star","自动",2,false);s.pin(5,"paper","手动",3,true);
   assertEquals(5,s.missingCount(Store.TRAIL));assertEquals(1,s.missingCount(Store.HEART));
   assertEquals(1,s.missingCount(Store.COMMENT));assertEquals(1,s.missingCount(Store.STAR));
   assertEquals(1,s.missingComments(1,0).size());
   Store.Removal plain=s.removal(null,"",true,false);assertEquals(2,plain.entries.size());
   assertTrue(plain.entries.containsKey(2L));assertTrue(plain.entries.containsKey(4L));
   a.ux.profile(0,true);settle(a);a.ux.openRecovery();settle(a);
   Experience.Recovery ui=a.ux.recovery;
   assertEquals(3,ui.notes.size());capture(a.root,390,800,"/tmp/recovery55.png");
   findText(a.root,"管理").performClick();settle(a);
   assertEquals(5,ui.notes.size());findText(a.root,"仅足迹").performClick();settle(a);
   assertEquals(2,ui.chosen.size());capture(a.root,390,800,"/tmp/manage55.png");
   ui.delay(plain);assertNotNull(a.ux.pendingClear);a.onBackPressed();settle(a);assertEquals(Experience.ME,a.screen);findText(a.host,"撤销").performClick();settle(a);
   assertNull(a.ux.pendingClear);assertEquals(5,s.missingCount());
   s.db.execSQL("UPDATE item SET liked=1 WHERE id=4");
   new FullText(s,new android.os.CancellationSignal()).setup();
   files.fail=true;
   try{s.checkMissing(plain);fail();}catch(java.io.IOException expected){}
   assertEquals(5,s.missingCount());files.fail=false;
   assertEquals(1,s.checkMissing(plain));
   assertEquals(4,s.missingCount());
   assertEquals(0,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM note_cover WHERE note=2",null));
   assertEquals(1,s.checkMissing(s.removal(Collections.singleton(1L),"",false,false)));
   assertEquals(0,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM annotation WHERE note=1",null));
   assertEquals(0,s.groupOf(1));assertEquals(1,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM shelf",null));
   assertEquals(3,s.missingCount());assertEquals(1,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM item WHERE id=6",null));
   s.db.execSQL("UPDATE item SET miss=2,review=300 WHERE doc='/原笔记'");
   Store.Removal restored=s.removal(null,"原笔记",true,false);
   assertEquals(1,restored.entries.size());assertEquals(0,s.checkMissing(restored));
   assertEquals(1,s.query("doc='/原笔记' AND review=300").size());
   s.db.execSQL("UPDATE item SET miss=2,liked=1 WHERE doc='/原笔记'");
   files.body="换成完全不同的文件";files.stamp++;
   s.checkMissing(null);
   assertEquals(1,s.query("doc='/原笔记' AND liked=0 AND review=0").size());
   assertEquals(1,s.linkChoices(null,"原笔记",0).size());
  }finally{s.db.close();}
 }
 @Test public void renamedDiaryWithSharedTemplate()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  RenameFiles files=Robolectric.buildContentProvider(RenameFiles.class).create("diary").get();
  String template=String.join("",Collections.nCopies(60,"日记模板"));
  files.body=template+"星期一";files.copy=true;
  Store s=new Store(a,Uri.parse("content://diary/tree/demo"),"diary"){
   String raw(String doc,int limit,ContentValues metadata){return doc.equals("copy")?template+"星期二":files.body;}
  };
  java.util.concurrent.Callable<Void> scan=()->{s.inventory(false,()->{});return null;};
  a.index.submit(scan).get();
  s.db.execSQL("UPDATE item SET liked=1 WHERE doc<>'copy'");
  files.name="周一";a.index.submit(scan).get();
  assertEquals(2,s.count());assertEquals("周一.md",s.query("liked=1").get(0).path);
  files.name="周三";files.body=template+"星期三";a.index.submit(scan).get();
  assertEquals(0,s.query("liked=1 AND path='周三.md'").size());
  s.db.close();
 }
 @Test public void renamedNotesKeepPersonalData()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  RenameFiles files=Robolectric.buildContentProvider(RenameFiles.class).create("renames").get();
  Store s=new Store(a,Uri.parse("content://renames/tree/demo"),"rename"){
   String raw(String doc,int limit,ContentValues metadata){return files.body;}
  };
  java.util.concurrent.Callable<Void> scan=()->{s.inventory(false,()->{});return null;};
  a.index.submit(scan).get();
  long id=s.query("1").get(0).id;
  s.db.execSQL("UPDATE item SET liked=1,review=12345");
  long group=s.renameGroup(0,"学习");s.fileNote(id,group);
  s.writeComment(id,0,"保留批注");s.likeComment(s.comments(id,"",false,1).get(0),true);
  s.saveCover(id,"paper","摘录",42,true,0,1);
  files.body=files.body.replace("原标题","新标题");files.stamp++;
  a.index.submit(scan).get();assertEquals("新标题",s.query("id="+id).get(0).title);
  files.name="改名";files.body=files.body.replace("新标题","更长的标题");files.stamp++;
  a.index.submit(scan).get();assertEquals(1,s.count());assertEquals("改名.md",s.query("id="+id).get(0).path);
  files.folder="新目录";files.fail=true;
  try{a.index.submit(scan).get();fail();}catch(java.util.concurrent.ExecutionException e){assertTrue(e.getCause() instanceof java.io.IOException);}
  assertEquals("改名.md",s.query("id="+id).get(0).path);
  files.fail=false;s.last=0;a.index.submit(scan).get();
  assertEquals(1,s.count());
  Store.Row row=s.query("liked=1 AND saved>0 AND review=12345").get(0);
  assertEquals("新目录/改名.md",row.path);assertEquals(id,row.id);assertEquals(group,s.groupOf(id));
  assertEquals(1,s.commentCount(id));assertTrue(s.tags(id).contains("标签"));
  assertEquals(2,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM reaction WHERE note="+id,null));
  assertEquals(1,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM note_cover WHERE note="+id,null));
  // Simulate an already split 0.24.1 pair, then two indistinguishable arrivals.
  s.db.execSQL("UPDATE item SET miss=2,body_key=NULL");
  s.db.execSQL("INSERT INTO item(doc,path,summary,bytes,mtime,title,tagged) SELECT '新目录/找回','新目录/找回.md',summary,bytes,mtime,title,2 FROM item");
  s.db.execSQL("INSERT INTO rename_pending SELECT id,0 FROM item WHERE miss=0");
  files.name="找回";a.index.submit(scan).get();
  assertEquals("新目录/找回.md",s.query("id="+id).get(0).path);
  files.copy=true;files.name="另一个";a.index.submit(scan).get();
  assertEquals(0,s.query("liked=1 AND path<>'新目录/找回.md'").size());
  assertEquals(3,s.count());s.db.close();
 }
 @Test public void scanExcluded()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  Robolectric.buildContentProvider(Fake.class).create("files");
  Uri tree=Uri.parse("content://files/tree/demo");
  Store s=new Store(a,tree,"scan");s.exclude(Collections.singleton("附件"));
  s.db.execSQL("INSERT INTO item(doc,path,folder,title) VALUES('hidden','日记/私密.md','日记','私密')");
  a.index.submit(()->{s.inventory(false,()->{});return null;}).get();
  assertEquals(0,s.count());assertEquals(1,s.choices().get("附件/春天").notes);
  assertEquals("leaf",s.image("","附件/春天/花.png")[0]);
  assertEquals("leaf",s.image("日记","花.png")[0]);
  s.db.execSQL("UPDATE image SET hidden=1");s.db.setVersion(4);s.db.close();
  Store next=new Store(a,tree,"scan");
  assertEquals(0,next.last);assertTrue(next.excluded.contains("附件"));assertNotNull(next.image("","花.png"));next.db.close();
 }
 @Test @Config(qualifiers="zh-rCN-w390dp-h820dp",fontScale=1.8f)
 public void titleVisibility()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  a.key="titles";Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  s.config();a.covers.open();
  s.db.execSQL("INSERT INTO item(doc,path,folder,title) VALUES('t','生活/体重管理.md','生活','　​')");
  Store.Row note=s.query("doc='t'").get(0);
  assertEquals("体重管理",note.title);assertEquals("体重管理",note.cardTitle());
  note.title="六月";
  android.widget.LinearLayout card=a.tile(note,170);
  int w=a.dp(190),h=170+a.titleHeight()+a.dp(48);
  card.measure(exact(w),exact(h));card.layout(0,0,w,h);
  android.widget.TextView t=(android.widget.TextView)card.getChildAt(1);
  assertEquals("体重管理",t.getText().toString());
  assertEquals(1,t.getLineCount());assertTrue(t.getHeight()+" vs "+t.getLayout().getHeight(),t.getHeight()>=t.getLayout().getHeight());
  a.disconnect();
 }
 public static class Appearance extends Fake{
  boolean hidden;
  long revision=1;
  public android.database.Cursor query(Uri uri,String[] fields,String filter,String[] args,String order){
   android.database.MatrixCursor c=new android.database.MatrixCursor(fields);
   if(fields.length==1){c.addRow(new Object[]{"demo"});return c;}
   switch(android.provider.DocumentsContract.getDocumentId(uri)){
    case "demo":if(!hidden)c.addRow(new Object[]{".obsidian","config"});break;
    case "config":c.addRow(new Object[]{"appearance.json","app"});c.addRow(new Object[]{"themes","themes"});c.addRow(new Object[]{"snippets","snippets"});break;
    case "themes":c.addRow(new Object[]{"Flowers","custom"});break;
    case "custom":c.addRow(new Object[]{"theme.css","sheet",revision,99});break;
    case "snippets":c.addRow(new Object[]{"my.css","mine",1,100});break;
   }
   return c;
  }
 }
 @Test public void cacheVaultTheme()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  Appearance provider=Robolectric.buildContentProvider(Appearance.class).create("styles").get();
  Uri tree=Uri.parse("content://styles/tree/demo");
  int[] count={0};
  class Fixture extends Store{
   Fixture(String key){super(a,Uri.parse("content://styles/tree/demo"),key);}
   String raw(String doc,int limit,ContentValues metadata){
    if(doc.equals("app"))return "{theme:'moonstone',cssTheme:'Flowers',baseFontSize:18,enabledCssSnippets:['my']}";
    count[0]++;
    return doc.equals("sheet")?".theme-light{--h1-color:#771177;--text-normal:#171717}":".callout-title{font-size:1.04em}";
   }
  }
  Fixture s=new Fixture("style1");s.config();
  assertEquals(s.vault.report,2,count[0]);assertTrue(s.vault.savedAt>0);
  String rules=new String(java.util.Base64.getDecoder().decode(s.vault.readerCSS));
  assertTrue(rules.contains("--h1-color")&&rules.contains(".callout-title"));s.db.close();
  s=new Fixture("style1");s.config();assertTrue(s.vault.cached);assertEquals(2,count[0]);
  assertEquals(0xff171717,s.vault.color("text-normal",false,0));
  provider.revision++;s.configTime=-9999;s.config();assertEquals(4,count[0]);
  s.config(true);assertEquals(6,count[0]);
  provider.hidden=true;s.config(true);assertTrue(s.vault.cached);assertEquals("Flowers",s.vault.style);
  assertEquals(18,s.vault.font);s.db.close();
  Fixture other=new Fixture("style2");other.config();assertFalse(other.vault.cached);assertTrue(other.vault.readerCSS.isEmpty());other.db.close();
 }

 android.widget.TextView findText(android.view.View view,String text){
  if(view instanceof android.widget.TextView&&text.contentEquals(((android.widget.TextView)view).getText()))return (android.widget.TextView)view;
  if(view instanceof android.view.ViewGroup){
   android.view.ViewGroup group=(android.view.ViewGroup)view;
   for(int i=0;i<group.getChildCount();i++){android.widget.TextView found=findText(group.getChildAt(i),text);if(found!=null)return found;}
  }
  return null;
 }
 void capture(android.view.View page,int w,int h,String file)throws Exception{
  page.measure(exact(w),exact(h));page.layout(0,0,w,h);
  Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(-1);page.draw(c);save(b,file);
 }
 @Test public void uxV3()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  a.key="ux";a.prefs.edit().putBoolean(a.key+"-external",true).apply();Uri tree=Uri.parse("content://demo/tree/"+Uri.encode("我的日常"));Store s=a.store=new Store(a,tree,a.key);s.config();a.covers.open();
  try{
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary,comment,liked,saved,review) VALUES(1,'cat','猫咪手账/体重管理.md','猫咪手账','芙蓉蛋的体重管理','每周记录','记录起始体重',1,12,1),(2,'walk','生活/日常.md','生活','周末散步路线','去公园看看','',0,0,2)");
   s.db.execSQL("INSERT INTO follow VALUES('猫咪手账')");
   s.db.setVersion(5);s.db.close();s=a.store=new Store(a,tree,a.key);s.config();
   assertEquals(1,s.commentCount(0));assertEquals(0,s.comments(1,"",true,1).get(0).created);
   long id=s.writeComment(2,0,"傍晚从河边绕回来。");s.writeComment(1,0,"下周再称体重，记得把每天的零食也算进去。");
   s.writeComment(2,id,"傍晚从河边绕回来，沿途有桂花。");
   assertEquals(1,s.find("每周",false,10).size());
   s.exclude(Collections.singleton("生活"));assertEquals(2,s.commentCount(0));s.exclude(Collections.emptySet());assertEquals(3,s.commentCount(0));
   Experience x=a.ux;x.land=BitmapFactory.decodeFile("assets/cover/road.jpg");x.avatar=BitmapFactory.decodeFile("assets/vi/avatar.png");
   x.profile(0,true);idle(a);assertNotNull(a.root.findViewWithTag(id));
   capture(a.root,a.dp(390),a.dp(845),"/tmp/profile10.png");
   x.drawer();idle(a);android.view.View panel=((android.view.ViewGroup)x.dialog.findViewById(android.R.id.content)).getChildAt(0);
   assertNotNull(findText(panel,"足迹"));assertNull(findText(panel,"交互原型"));
   capture(panel,a.dp(320),a.dp(845),"/tmp/drawer10.png");x.dismiss();
   Store.Comment c=s.comments(0,"桂花",false,1).get(0);assertEquals(id,c.id);
   x.forward(c).performClick();
   android.view.View forward=x.dialog.findViewById(android.R.id.content);
   capture(forward,390,358,"/tmp/forward72.png");
   findText(forward,"复制到 Obsidian").performClick();
   assertEquals(c.text,((android.content.ClipboardManager)a.getSystemService("clipboard")).getPrimaryClip().getItemAt(0).getText().toString());
   assertEquals(c.row.path,Shadows.shadowOf(a).getNextStartedActivity().getData().getQueryParameter("file"));
   x.openSearch();x.scope=1;x.field.setText("桂花");x.loadResults();idle(a);
   Shadows.shadowOf(a.getContentResolver()).registerInputStream(s.uri("walk"),new java.io.ByteArrayInputStream("散步日记".getBytes()));
   ((android.view.View)findText(a.root,c.text).getParent().getParent()).performClick();idle(a);idle(a);
   assertEquals(2,a.screen);assertNotNull(a.root.findViewWithTag(id));
   findText(a.root,"写批注…").performClick();android.view.View editor=x.dialog.findViewById(android.R.id.content);
   ((android.widget.EditText)findText(editor,"")).setText("第二条");findText(editor,"发送").performClick();idle(a);idle(a);
   assertEquals(2,s.commentCount(2));assertNotNull(findText(a.root,"第二条"));
   x.compose(c.row,c,()->{});editor=x.dialog.findViewById(android.R.id.content);
   ((android.widget.EditText)findText(editor,c.text)).setText("桂花开了");findText(editor,"保存修改").performClick();idle(a);
   assertEquals("桂花开了",s.comments(2,"桂花",false,1).get(0).text);
   a.onBackPressed();idle(a);assertEquals(10,a.screen);assertEquals("桂花",x.term);
   x.openTag("散步");idle(a);assertEquals(3,a.mode);a.onBackPressed();idle(a);assertEquals(10,a.screen);
   a.onBackPressed();idle(a);assertEquals(9,a.screen);
   s.removeComment(c);assertEquals(1,s.commentCount(2));
  }finally{a.disconnect();}
 }
 @Test public void preferencesAndPortraits()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="settings";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/Universal_Acid"),a.key);
  try{
   s.config();a.covers.open();Experience x=a.ux;
   x.land=BitmapFactory.decodeFile("assets/cover/road.jpg");x.avatar=BitmapFactory.decodeFile("assets/vi/avatar.png");
   s.vault.style="UA";s.vault.missing=false;a.palette();a.RED=0xff916b9f;
   a.prefsPage();idle(a);capture(a.root,390,844,"/tmp/light11.png");
   assertNotNull(findText(a.root,"毛坯房"));
   a.prefs.edit().putInt(a.key+"theme",0).apply();a.palette();a.prefsPage();idle(a);
   assertNotNull(findText(a.root,"跟随 Obsidian（测试中） · UA"));
   x.profile(0,true);settle(a);described(a.root,"编辑资料").performClick();assertNotNull(findText(x.dialog.findViewById(android.R.id.content),"更换主页背景"));x.dismiss();
   for(boolean face:new boolean[]{true,false}){
    Uri uri=s.uri("local"+face);
    Shadows.shadowOf(a.getContentResolver()).registerInputStreamSupplier(uri,()->{
     try{return new java.io.FileInputStream("assets/cover/road.jpg");}catch(Exception e){throw new RuntimeException(e);}
    });
    x.editProfile();
    android.view.View panel=((android.view.ViewGroup)x.dialog.findViewById(android.R.id.content)).getChildAt(0);
    if(face)capture(panel,390,420,"/tmp/edit11.png");
    ((android.view.View)findText(panel,face?"更换头像":"更换主页背景").getParent()).performClick();
    assertEquals(android.content.Intent.ACTION_OPEN_DOCUMENT,Shadows.shadowOf(a).getNextStartedActivity().getAction());
    a.onActivityResult(face?20:21,-1,new android.content.Intent().setData(uri));
    a.images.submit(()->{}).get();
    for(int wait=0;wait<100&&x.dialog==null;wait++){Thread.sleep(10);idle(a);}
    assertNotNull(x.dialog);panel=((android.view.ViewGroup)x.dialog.findViewById(android.R.id.content)).getChildAt(0);
    capture(panel,390,face?535:470,face?"/tmp/face11.png":"/tmp/bg11.png");
    findText(panel,"保存").performClick();idle(a);assertNotNull(Portrait.load(a,a.key,face));
    assertNotNull(findText(x.dialog.findViewById(android.R.id.content),"完成"));x.dismiss();
    Bitmap b=Portrait.decode(a,uri,face);assertNotNull(b);
    Portrait crop=new Portrait(a,b,face);crop.measure(exact(330),0);crop.layout(0,0,330,crop.getMeasuredHeight());crop.zoom(1.5f);
    crop.x=999;crop.y=-999;crop.bound();
    Bitmap out=crop.result();assertEquals(255,Color.alpha(out.getPixel(8,8)));
    x.savePortrait(face,out);idle(a);
    assertNull(Portrait.load(a,"other",face));assertEquals(face?320:1080,Portrait.load(a,a.key,face).getWidth());
    x.savePortrait(face,null);idle(a);assertNull(Portrait.load(a,a.key,face));
   }
   x.land=BitmapFactory.decodeFile("assets/cover/road.jpg");x.avatar=BitmapFactory.decodeFile("assets/vi/avatar.png");
   a.prefs.edit().putInt(a.key+"theme",2).putString(a.key+"nick","迟夏").putString(a.key+"vault","自定义的特别特别长的库名称").apply();
   a.palette();a.prefsPage();idle(a);capture(a.root,320,775,"/tmp/dark11.png");
   setting(a,"笔记库管理");settle(a);capture(a.root,390,800,"/tmp/vault70.png");
   findText(a.root,"切换笔记库").performClick();findText(a.ux.dialog.findViewById(android.R.id.content),"添加笔记库").performClick();assertEquals(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE,Shadows.shadowOf(a).getNextStartedActivity().getAction());
   a.onActivityResult(4,0,null);assertSame(s,a.store);
  }finally{a.disconnect();}
 }
 @Test public void paperAndFeed() throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="paper";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/Daily"),a.key);
  try{
   s.config();a.covers.open();a.covers.open();assertEquals(12,a.covers.styles.size());
   String[] texts={"慢慢来，也是 一种快。".replace(" ",""),"今天也要好好吃饭。","下周称体重，记得算上每天的零食。","散步的时候，风里有桂花的味道。","把喜欢的事留给清晨。","读完一页，就停下来想想。"};
   Bitmap result=Bitmap.createBitmap(780,1080,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(result);c.drawColor(0xfffafafa);
   String prompt="我想让什么成为今天的亮点？（紧急程度/满足感/喜悦度/继续）";
   for(int i=0;i<6;i++){
    Style style=a.covers.styles.get(i+6);
    Covers.Art art=a.covers.new Art(style,texts[i],31);
    art.layout(0,0,186,171);c.save();c.translate(9+390*(i%2),9+360*(i/2));c.scale(2,2);c.clipRect(0,0,186,171);art.draw(c);c.restore();
    assertEquals(texts[i],String.join("",art.lines));
    String folder=i==4?"日记/生活":"日记";
    s.db.execSQL("INSERT INTO item(doc,path,folder,title,samples,mtime) VALUES(?,?,?,?,?,?)",new Object[]{"d"+i,folder+"/2026-04-2"+i+".md",folder,"Morning Startup",prompt+(i==5?"":"\n"+texts[i]),100+i});
   }
   save(result,"/tmp/paper12.png");
   a.covers.list();findText(a.root,"整组关闭").performClick();assertEquals(6,a.covers.active.size());findText(a.root,"整组启用").performClick();assertEquals(12,a.covers.active.size());
   s.setFollow("日记",true);a.feed(0,true);idle(a);idle(a);
   assertEquals(6,a.wall.rows.size());assertEquals(105,a.wall.rows.get(0).mtime);
   assertEquals("2026-04-25",a.wall.rows.get(0).excerpt);
   for(Store.Row r:a.wall.rows)assertFalse(r.excerpt.contains("亮点"));
   a.ux.manageFollows();idle(a);
   android.view.View panel=((android.view.ViewGroup)a.ux.dialog.findViewById(android.R.id.content)).getChildAt(0);
   capture(panel,390,350,"/tmp/follow12.png");
   ((android.view.View)findText(panel,"日记/生活").getParent()).performClick();
   findText(panel,"完成 · 2").performClick();idle(a);idle(a);idle(a);
   assertEquals(6,a.wall.rows.size());assertEquals(2,s.follows().size());
   a.ux.editProfile();a.ux.editNickname();
   panel=a.ux.dialog.findViewById(android.R.id.content);
   ((android.widget.EditText)findText(panel,"我")).setText("迟夏");
   findText(panel,"保存").performClick();assertEquals("迟夏",a.ux.nickname());
   assertNotNull(findText(a.ux.dialog.findViewById(android.R.id.content),"更换头像"));
  }finally{a.disconnect();}
 }
 @Test public void followTagsAndProtectVault()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="readonly";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/Daily"),a.key);
  try{
   s.config();a.covers.open();
   for(int i=1;i<=5;i++){
    String f=i==1?"日记":i==5?"跳过":"旅行";
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime) VALUES(?,?,?,?,?,?)",new Object[]{i,"d"+i,f+"/"+i+".md",f,"笔记"+i,i});
    s.db.execSQL("INSERT INTO note_tag VALUES(?,?)",new Object[]{i==3?"散步/公园":i==4?"看书":"散步",i});
   }
   s.exclude(Collections.singleton("跳过"));
   s.setFollow("日记",true);a.feed(0,true);idle(a);idle(a);
   assertEquals(1,a.wall.rows.size());
   a.ux.manageFollows();idle(a);
   android.view.View panel=((android.view.ViewGroup)a.ux.dialog.findViewById(android.R.id.content)).getChildAt(0);
   ((android.view.View)findText(panel,"话题").getParent()).performClick();
   ((android.view.View)findText(panel,"散步").getParent()).performClick();
   Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(300));capture(panel,390,470,"/tmp/kukuO-tags.png");
   findText(panel,"完成 · 2").performClick();idle(a);idle(a);idle(a);
   assertTrue(s.followsTag("散步"));assertEquals(2,a.wall.rows.size());assertEquals(2,a.wall.rows.get(0).id);
   a.ux.land=BitmapFactory.decodeFile("assets/cover/road.jpg");
   s.db.execSQL("UPDATE item SET samples='傍晚从河边绕回来，沿途有桂花。',title='河边的桂花',path='旅行/河边的桂花.md' WHERE id=2");
   s.db.execSQL("UPDATE item SET samples='山间的云，像一封没有寄出的信。',title='山间小路',path='日记/山间小路.md' WHERE id=1");
   a.covers.active.clear();a.covers.active.add(a.covers.styles.get(6));a.covers.active.add(a.covers.styles.get(9));
   a.ux.profile(0,true);idle(a);
   ((android.view.View)findText(a.root,"关注").getParent()).performClick();idle(a);assertEquals(11,a.screen);
   capture(a.root,390,600,"/tmp/kukuO-follow.png");
   ((android.view.View)findText(a.root,"散步").getParent().getParent()).performClick();idle(a);assertEquals(12,a.screen);
   capture(a.root,390,610,"/tmp/kukuO-profile.png");
   findText(a.root,"已关注").performClick();idle(a);assertFalse(s.followsTag("散步"));
   findText(a.root,"＋ 关注").performClick();idle(a);assertTrue(s.followsTag("散步"));
   Store.Row note=s.query("id=2").get(0);note.title="H1标题效果";
   a.detail(note);idle(a);idle(a);
   assertNotNull(findText(a.root,"河边的桂花"));assertNotNull(findText(a.root,"旅行"));
   assertTrue(((android.view.View)findText(a.root,"河边的桂花").getParent()).performClick());
   android.app.Dialog info=a.ux.dialog;android.view.View infoPanel60=info.findViewById(android.R.id.content);
   assertNotNull(findText(infoPanel60,"河边的桂花"));assertNotNull(findText(infoPanel60,"旅行/河边的桂花.md"));
   info.dismiss();a.onBackPressed();idle(a);assertEquals(12,a.screen);
   a.onBackPressed();idle(a);assertEquals(11,a.screen);a.onBackPressed();idle(a);assertEquals(9,a.screen);
   a.topicFeed("散步");idle(a);idle(a);findText(a.root,"已关注").performClick();idle(a);
   assertFalse(s.followsTag("散步"));findText(a.root,"关注话题").performClick();idle(a);assertTrue(s.followsTag("散步"));
   assertFalse(a.external());a.quick();a.openOriginal(s.query("id=1").get(0));
   s.writeComment(1,0,"仅复制");a.ux.forward(s.comments(1,"",false,1).get(0)).performClick();
   android.view.View localCopy=a.ux.dialog.findViewById(android.R.id.content);
   assertNull(findText(localCopy,"复制到 Obsidian"));
   findText(localCopy,"复制文字").performClick();
   assertEquals("仅复制",((android.content.ClipboardManager)a.getSystemService("clipboard")).getPrimaryClip().getItemAt(0).getText().toString());
   assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   assertTrue(a.safeTemplate(Main.DEFAULT));assertFalse(a.safeTemplate(Main.DEFAULT+"&overwrite=true"));assertFalse(a.safeTemplate("obsidian://other"));
   a.prefs.edit().putBoolean(a.key+"-external",true).apply();
   a.ux.dismiss();a.quick();idle(a);
   Uri link=Shadows.shadowOf(a).getNextStartedActivity().getData();
   assertEquals("new",link.getHost());assertEquals(2,link.getQueryParameterNames().size());assertTrue(link.getQueryParameter("name").matches("[0-9]{17}"));
  }finally{a.disconnect();}
 }
 void drag(Covers.LineRange r,int from,int to){
  for(int action:new int[]{0,2,1}){
   android.view.MotionEvent e=android.view.MotionEvent.obtain(0,0,action,r.pos(action==0?from:to),18,0);r.dispatchTouchEvent(e);e.recycle();
  }
 }
 @Test public void tenLines()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="lines";a.covers.open();
  try{
   Covers covers=a.covers;covers.edit(6);
   capture(a.root,360,810,"/tmp/editor14.png");
   android.widget.LinearLayout range=(android.widget.LinearLayout)covers.content.getChildAt(7);
   Covers.LineRange r=(Covers.LineRange)range.getChildAt(1);
   drag(r,5,10);assertEquals(10,covers.draft.max);
   drag(r,3,10);assertEquals(10,covers.draft.min);
   drag(r,10,5);assertEquals(5,covers.draft.min);assertEquals(10,covers.draft.max);
   drag(r,10,9);drag(r,9,10);
   Covers.Art art=(Covers.Art)covers.preview.getChildAt(0);assertEquals(10,art.s.max);
   capture(a.root,360,810,"/tmp/editor14.png");
   assertEquals(10,art.lines.size());assertTrue(art.lineHeight*10<=art.getHeight());
   findText(a.root,"保存").performClick();covers.open();Style saved=covers.styles.get(6);
   assertEquals(5,saved.min);assertEquals(10,saved.max);
   for(int n=5;n<=10;n++)assertEquals(n,saved.count((long)(n-5)<<14));
  }finally{a.disconnect();}
 }
 public static class StableFiles extends Fake {
  public android.database.Cursor query(Uri uri,String[] fields,String filter,String[] args,String order){
   android.database.MatrixCursor c=new android.database.MatrixCursor(fields);
   if(fields.length==1){c.addRow(new Object[]{"demo"});return c;}
   if(fields.length==5)for(int i=1;i<=2000;i++)c.addRow(new Object[]{"d"+i,i+".md","text/plain",100+i,100});
   return c;
  }
 }
 void settle(Main a)throws Exception{a.index.submit(()->{}).get();for(int i=0;i<5;i++)idle(a);}
 void pull(Main a){
  long t=android.os.SystemClock.uptimeMillis();
  for(int action:new int[]{0,2,1}){
   android.view.MotionEvent e=android.view.MotionEvent.obtain(t,t+action*5,action,126,action==0?10:160,0);a.wall.dispatchTouchEvent(e);e.recycle();
  }
 }
 @Test public void stagedRefresh68()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="staged68";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();s.last=System.currentTimeMillis();
   for(int i=1;i<=80;i++)s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime) VALUES(?,?,?,?,?,1)",new Object[]{i,"d"+i,i+".md","","笔记"+i});
   a.pivot=0;a.feed(1,false);settle(a);Main.Wall w=a.wall;
   w.measure(exact(390),exact(630));w.layout(0,0,390,630);w.width=390;w.redraw();
   assertTrue(w.rows.size()>=12&&w.rows.size()<=32);
   assertEquals(12,w.batchSize(1));assertEquals(32,w.batchSize(100));
   List<Store.Row> fresh=s.query("id>40 ORDER BY id LIMIT 20");
   a.covers.prepare(s,w.excerpts,fresh,40,true);
   List<Store.Row> head=fresh.subList(0,8),rest=fresh.subList(8,20);
   android.graphics.Rect old=w.bounds.get(0);
   w.loading=w.adding=true;w.showBatch(head,rest,w.generation,false);
   android.view.View first=w.visible.get(0);assertNotNull(first);
   android.graphics.Rect saved=new android.graphics.Rect(w.bounds.get(0));
   w.showBatch(head,rest,w.generation,true);
   assertSame(first,w.visible.get(0));assertEquals(saved,w.bounds.get(0));
   assertSame(old,w.bounds.get(20));assertEquals(1,w.marks.size());assertEquals(1,w.boundaries.size());
   List<android.graphics.Rect> positions=new ArrayList<>(w.bounds);
   w.redraw();assertEquals(positions,w.bounds);
   System.out.println("PASS: staged refresh retains first view and old geometry with a single undo point");
  }finally{a.disconnect();}
 }
 @Test public void stableRefresh()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="perf";
  Robolectric.buildContentProvider(StableFiles.class).create("stable");
  Store s=a.store=new Store(a,Uri.parse("content://stable/tree/demo"),a.key);
  try{
   s.config();a.covers.open();s.last=System.currentTimeMillis();
   s.db.beginTransaction();
   try{
    for(int i=1;i<=2000;i++)s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime,bytes,tagged,samples) VALUES(?,?,?,?,?,?,100,2,?)",new Object[]{i,"d"+i,i+".md","demo","日记"+i,100+i,"第"+i+"天，走过河边的小路，看看窗外的风景。"});
    s.db.setTransactionSuccessful();
   }finally{s.db.endTransaction();}
   s.db.execSQL("UPDATE item SET review=mtime");
   a.feed(2,true);settle(a);capture(a.root,390,800,"/tmp/perf15.png");settle(a);
   assertFalse(a.wall.visible.isEmpty());assertTrue(a.active);
   for(int trial=0;trial<3;trial++){
    Main.Wall original=a.wall;Object card=original.visible.get(0);
    a.cache.put("sentinel",Bitmap.createBitmap(10,10,Bitmap.Config.ARGB_8888));

    long start=System.nanoTime();pull(a);boolean immediate=a.wall==original;settle(a);
    long elapsed=(System.nanoTime()-start)/1000000;
    System.out.println("stable2000 trial="+trial+" elapsed_ms="+elapsed+" wall_at_release="+immediate+" wall_after_scan="+(a.wall==original)+" same_card="+(a.wall.visible.get(0)==card)+" cached="+(a.cache.get("sentinel")!=null));
    assertTrue(immediate);assertSame(original,a.wall);assertSame(card,a.wall.visible.get(0));assertNotNull(a.cache.get("sentinel"));
    capture(a.root,390,800,"/tmp/perf15.png");settle(a);
   }
   assertEquals(0,s.notesRevision);
   Main.Wall w=a.wall;
   android.view.View kept=w.visible.get(1),old=w.visible.get(0);
   s.db.execSQL("UPDATE item SET title='更新了' WHERE id=2000");w.reload(w.seed);settle(a);
   assertSame(kept,w.visible.get(1));assertNotSame(old,w.visible.get(0));assertEquals("更新了",w.rows.get(0).title);
   w.scrollTo(0,200);int y=w.getScrollY();assertTrue(y>0);
   w.reload(w.seed);settle(a);assertEquals(y,w.getScrollY());assertTrue(w.dirty);
   a.feed(1,true);settle(a);w=a.wall;
   capture(a.root,390,800,"/tmp/perf15.png");settle(a);
   int before=w.generation;
   w.dispatchTouchEvent(android.view.MotionEvent.obtain(0,0,0,126,10,0));
   w.dispatchTouchEvent(android.view.MotionEvent.obtain(0,5,2,126,65,0));
   assertTrue(w.pullOffset>0);assertTrue(w.pulling);
   capture(a.root,390,800,"/tmp/pull232.png");
   w.dispatchTouchEvent(android.view.MotionEvent.obtain(0,8,3,126,65,0));
   assertFalse(w.pulling);assertEquals(before,w.generation);assertFalse(w.refreshing);
   long previous=a.pivot;Object shown=w.visible.get(0);assertNotNull(shown);
   int expected=w.batchSize(4.5f);
   List<android.graphics.Rect> original=new ArrayList<>(w.bounds);
   pull(a);assertSame(w,a.wall);assertSame(shown,w.visible.get(0));settle(a);
   assertSame(w,a.wall);assertEquals(previous,a.pivot);assertFalse(w.visible.isEmpty());
   int added=w.inserted.size();assertEquals(expected,added);assertTrue(added>=12&&added<=32);
   assertSame(((android.view.View)shown).getTag(),w.rows.get(added));
   assertEquals(original.get(0).width(),w.bounds.get(added).width());
   assertEquals(original.get(0).height(),w.bounds.get(added).height());
   assertEquals(1,w.boundaries.size());assertEquals(1,w.marks.size());
   capture(a.root,390,800,"/tmp/feed16.png");settle(a);
   assertFalse(w.refreshing);assertEquals(android.view.View.VISIBLE,w.previous.getVisibility());
   findText(a.root,"撤回").performClick();assertTrue(w.getScrollY()>0);
   assertEquals(android.view.View.GONE,w.previous.getVisibility());assertNull(findText(a.root,"回顶部"));
   int pos=w.getScrollY();a.detail(w.rows.get(added));idle(a);idle(a);a.onBackPressed();settle(a);
   assertSame(w,a.wall);assertEquals(pos,w.getScrollY());
   findText(a.root,"发现").performClick();assertSame(w,a.wall);assertEquals(0,w.getScrollY());
   w.prepend(1600);settle(a);assertEquals(2,w.boundaries.size());
   assertEquals(2,w.marks.size());
   List<android.graphics.Rect> actual=new ArrayList<>(w.bounds);
   int[] columns=w.heights.clone();w.redraw();assertEquals(actual,w.bounds);assertArrayEquals(columns,w.heights);
   w.load();settle(a);Set<Long> allIds=new HashSet<>();for(Store.Row r:w.rows)assertTrue(allIds.add(r.id));
   long hidden=w.rows.get(8).id;s.db.execSQL("UPDATE item SET hidden=1 WHERE id=?",new Object[]{hidden});
   w.reload(w.seed);settle(a);assertFalse(w.rows.stream().anyMatch(r->r.id==hidden));assertEquals(2,w.boundaries.size());
   w.reload(1988);w.reload(1994);settle(a);
   assertSame(w,a.wall);assertEquals(1994,a.pivot);assertEquals(24,w.rows.size());
   assertEquals(1995,w.rows.get(0).id);assertEquals(1,w.rows.get(6).id);
   w.load();settle(a);Set<Long> unique=new HashSet<>();for(Store.Row r:w.rows)assertTrue(unique.add(r.id));
   assertEquals(48,unique.size());
   int hits=a.covers.layouts.hitCount();
   for(int i=0;i<2;i++){Covers.Art art=a.covers.new Art(Style.defaults().get(0),"走过河边的小路，看看窗外的风景。",10);art.layout(0,0,180,210);}
   assertTrue(a.covers.layouts.hitCount()>hits);
   System.out.println("PASS: kept unchanged card, deferred while scrolled, newest request wins, wrapped paging unique, cached text layout");
  }finally{a.disconnect();}
 }
 @Test public void exportRange()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();
  Picture pic=new Picture();Canvas c=pic.beginRecording(240,300);c.drawColor(Color.RED);
  Paint p=new Paint();p.setColor(Color.GREEN);c.drawRect(0,100,240,200,p);pic.endRecording();
  ImageExport plainCrop=new ImageExport(a);plainCrop.source=pic;plainCrop.original=true;a.readerPaper=Color.WHITE;plainCrop.block(100,200,"裁切",null);Bitmap b=plainCrop.output(false);
  assertEquals(120,b.getHeight());assertEquals(Color.WHITE,b.getPixel(110,9));assertEquals(Color.GREEN,b.getPixel(110,50));
  assertEquals(Color.WHITE,b.getPixel(110,110));
  Uri u=SharedImages.create(a,b);
  SharedImages provider=Robolectric.buildContentProvider(SharedImages.class).create(SharedImages.AUTH).get();
  try(android.os.ParcelFileDescriptor fd=provider.openFile(u,"r")){
   Bitmap decoded=BitmapFactory.decodeFileDescriptor(fd.getFileDescriptor());
   assertEquals(b.getHeight(),decoded.getHeight());
  }
  try{provider.openFile(u,"w");fail();}catch(java.io.FileNotFoundException expected){}
  assertNull(provider.lookup(Uri.parse("content://"+SharedImages.AUTH+"/../a.png")));
  assertEquals(1,ImageExport.send(u).getFlags());assertEquals(u,ImageExport.send(u).getClipData().getItemAt(0).getUri());
  android.widget.TextView t=a.plainReader=a.txt("title\ncontent\nend",15,a.BLACK,false);
  t.measure(android.view.View.MeasureSpec.makeMeasureSpec(400,1073741824),0);t.layout(0,0,400,t.getMeasuredHeight());
  ImageExport e=new ImageExport(a);e.start();assertEquals(3,e.labels.size());e.first=1;e.last=1;e.refresh(false);e.render.run();assertNotNull(e.previewImage);
  e.title="把散步变成一件每天都想做的事";e.date="2026.10.23";e.dateMode=1;
  e.lines.set(1,"今天绕着河岸走了一圈。天色刚暗，街边的灯一盏接一盏亮起来。回程多走了一站，正好遇见晚霞。");
  e.labels.set(1,"2 · 今天绕着河岸走了一圈");
  e.lines.set(0,e.title);e.first=0;e.showTitle=false;
  int height=e.output(false).getHeight();e.first=1;assertEquals(height,e.output(false).getHeight());e.showTitle=true;
  e.code=ShareCard.qr("https://example.org/walk");e.night=true;e.render.run();
  for(boolean dark:new boolean[]{true,false}){
   e.night=dark;Bitmap out=e.output(false);
   assertEquals(dark?ShareCard.NIGHT:ShareCard.PAPER,out.getPixel(0,0));
   int[] pixels=new int[250*250];out.getPixels(pixels,0,250,790,out.getHeight()-250,250,250);
   com.google.zxing.RGBLuminanceSource rgb=new com.google.zxing.RGBLuminanceSource(250,250,pixels);
   com.google.zxing.BinaryBitmap scan=new com.google.zxing.BinaryBitmap(new com.google.zxing.common.HybridBinarizer(rgb));
   assertEquals("https://example.org/walk",new com.google.zxing.qrcode.QRCodeReader().decode(scan).getText());
   try(java.io.OutputStream stream=new java.io.FileOutputStream("/tmp/"+(dark?"dark17":"light17")+".png")){ImageExport.encode(out,stream);}
  }
  e.logo.performClick();assertFalse(e.showLogo);assertFalse(a.prefs.getBoolean("shareLogo",true));
  Bitmap clean=e.output(false);assertEquals(ShareCard.PAPER,clean.getPixel(102,clean.getHeight()-155));
  e.logo.performClick();assertTrue(e.showLogo);
  e.refresh(false);e.render.run();
  capture(a.ux.dialog.findViewById(android.R.id.content),390,800,"/tmp/editor17.png");
  assertTrue(e.range.getWidth()>0);
  e.fontTab.performClick();e.selectFace("2");e.size(24,true);e.render.run();
  assertTrue(e.fonts);assertSame(Typeface.MONOSPACE,e.book);assertEquals(0,a.noteSize());
  assertEquals(1,e.first);assertEquals(1,e.last);assertNotNull(e.plan);
  capture(a.ux.dialog.findViewById(android.R.id.content),390,800,"/tmp/share70.png");
  findText(a.ux.dialog.findViewById(android.R.id.content),"全部字体  ›").performClick();
  a.fontPage.choices.get("round").performClick();assertSame(a.regular,e.book);
  e.styleTab.performClick();assertTrue(e.styling);e.night=true;e.refresh(false);e.render.run();
  capture(a.ux.dialog.findViewById(android.R.id.content),390,800,"/tmp/style211.png");
  assertNotNull(e.heading.getLayout());assertEquals(0,e.heading.getLayout().getEllipsisCount(0));
  capture(a.ux.dialog.findViewById(android.R.id.content),320,640,"/tmp/styleSmall211.png");
  e.style.performClick();assertTrue(e.original);assertFalse(e.styling);assertFalse(e.styleTab.isEnabled());
  e.card.performClick();assertFalse(e.original);assertTrue(e.styleTab.isEnabled());assertEquals(1,e.first);
  e.range.dispatchTouchEvent(android.view.MotionEvent.obtain(0,0,0,e.range.pos(1)-9,20,0));
  e.range.dispatchTouchEvent(android.view.MotionEvent.obtain(0,10,1,1,20,0));
  assertEquals(0,e.first);assertEquals(1,e.last);
  assertTrue(a.ux.dialog.isShowing());a.ux.dismiss();
 }
 @Test public void footprints()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="footprints";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();s.last=System.currentTimeMillis();
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,mtime,review,hidden,miss) VALUES(1,'one','a/one.md','a','第一篇',100,0,0,0),(2,'two','a/two.md','a','第二篇',50,0,0,0),(3,'three','a/three.md','a','未读',999,0,0,0),(4,'four','b/four.md','b','隐藏',200,100,1,0),(5,'five','b/five.md','b','失效',100,200,0,2)");
   a.feed(1,true);settle(a);findText(a.root,"足迹").performClick();settle(a);
   assertEquals(2,a.mode);assertTrue(a.wall.rows.isEmpty());
   for(String doc:new String[]{"one","two"}){
    Shadows.shadowOf(a.getContentResolver()).registerInputStreamSupplier(s.uri(doc),()->new java.io.ByteArrayInputStream("测试正文".getBytes()));
   }
   for(int id:new int[]{1,2,1}){
    a.detail(s.query("id="+id).get(0));settle(a);a.onBackPressed();settle(a);
    assertEquals(2,a.mode);assertEquals(id,a.wall.rows.get(0).id);
    Thread.sleep(5);
   }
   assertEquals(2,a.wall.rows.size());assertEquals(2,a.wall.rows.get(1).id);
   capture(a.root,390,800,"/tmp/footprints18.png");
  }finally{s.db.close();}
 }
 void indexed(Store s,long time,String tag)throws Exception{
  ContentValues v=new ContentValues();v.put("doc","note");v.put("title","夏天");
  v.put("folder","日记");v.put("path","日记/夏天.md");v.put("summary","夏日");v.put("mtime",time);v.put("bytes",100);v.put("_tags",tag);
  s.flush(new ArrayList<>(Arrays.asList(v)),new ArrayList<>(),new ArrayList<>());
 }
 @Config(fontScale=1.3f) @Test public void reader59()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="reader59";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();a.palette();
   s.db.execSQL("INSERT INTO item(doc,path,folder,title) VALUES('t','生活/体重管理.md','生活','六月')");
   Store.Row note=s.query("doc='t'").get(0);
   assertEquals(0,a.noteSize());a.readingSize=16;
   assertTrue(a.noteZoom()>100);a.prefsPage();
   setting(a,"笔记字体与字号");
   FontPage fonts=a.fontPage;assertTrue(fonts.follow.isSelected());
   fonts.choices.get("2").performClick();fonts.size=20;fonts.update();
   assertEquals(a.dp(20),fonts.sample.getTextSize(),1f);
   assertSame(android.graphics.Typeface.MONOSPACE,fonts.sample.getTypeface());
   findText(a.root,"完成").performClick();assertEquals("2",FontPage.reading(a));
   assertEquals(20,a.noteSize());
   reminder(a,"消息数字");
   assertTrue(s.numberMode());
   a.richText(note,"# 六月\n正文");
   assertEquals("体重管理\n\n# 六月\n正文",a.plainReader.getText().toString());
   assertEquals(125,a.noteZoom());assertEquals(125,a.reader.getSettings().getTextZoom());assertEquals(a.dp(20),a.plainReader.getTextSize(),1f);
  }finally{a.disconnect();}
 }
 public static class FontFiles extends Fake{
  public android.database.Cursor query(Uri uri,String[] fields,String filter,String[] args,String order){
   android.database.MatrixCursor c=new android.database.MatrixCursor(fields);
   c.addRow(new Object[]{uri.getLastPathSegment()});return c;
  }
 }
 @Test public void fonts69()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="fonts69";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();a.palette();a.prefsPage();
   Robolectric.buildContentProvider(FontFiles.class).create("fontfiles");
   Uri uri=Uri.parse("content://fontfiles/MyFont.ttf");
   Shadows.shadowOf(a.getContentResolver()).registerInputStream(uri,a.getAssets().open("vi/Nunito.ttf"));
   new FontPage(a,null).show();FontPage f=a.fontPage;
   a.onActivityResult(8,android.app.Activity.RESULT_OK,new android.content.Intent().setData(uri));settle(a);
   String k=f.key;assertTrue(FontPage.imported(k));assertEquals("MyFont",FontPage.name(a.covers,k));assertNotNull(a.covers.font(k));
   f.choices.get(k).performClick();f.step(1);assertEquals(17,f.size);assertEquals(5,f.slider.getProgress());
   capture(a.root,390,810,"/tmp/fonts69.png");
   f.leave(true);assertEquals(k,FontPage.reading(a));
   assertEquals(404,FontPage.response(a.covers,"../secret").getStatusCode());
   try(java.io.InputStream stream=FontPage.response(a.covers,k).getData()){assertTrue(stream.read()>=0);}
   a.covers.edit(0);Style d=a.covers.draft;
   new FontPage(a,d).show();FontPage cover=a.fontPage;cover.choices.get(k).performClick();cover.step(1);
   capture(a.root,390,810,"/tmp/coverfonts69.png");assertEquals(k,cover.art.s.face);assertEquals(21,cover.art.s.size);
   cover.leave(true);assertEquals(k,d.face);assertEquals(21,d.size);assertEquals(17,a.noteSize());
   assertEquals("",a.covers.styles.get(0).face);assertSame(d,a.covers.draft);
   new FontPage(a,d).show();a.fontPage.choices.get("3").performClick();a.onBackPressed();
   assertEquals(k,d.face);assertEquals(7,a.screen);
   new FontPage(a,d).show();a.fontPage.remove(k);assertFalse(a.covers.file(k).exists());
   assertEquals("",FontPage.reading(a));assertEquals("",d.face);a.fontPage.leave(false);
   new FontPage(a,null).show();a.fontPage.follow.performClick();a.fontPage.leave(true);assertEquals(0,a.noteSize());
  }finally{a.disconnect();}
 }
 @Test public void followUpdates()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="dots";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();s.setFollow("日记",true);s.setFollowTag("散步",true);
   indexed(s,1,"散步");assertTrue(s.updates().isEmpty());s.last=123;
   indexed(s,1,"散步");assertTrue(s.updates().isEmpty());indexed(s,2,"散步");
   assertEquals(2,s.updates().size());a.feed(1,true);settle(a);assertEquals(0,a.wall.dot.getVisibility());
   assertFalse(s.numberMode());a.prefs.edit().putBoolean("followNumbers",true).apply();
   assertEquals(1,s.badgeCount());assertEquals(Integer.valueOf(1),s.updateCounts().get("1散步"));
   a.refreshDots();settle(a);assertEquals("1",a.wall.dot.getText().toString());
   assertEquals("99+",a.ux.badge(100).getText().toString());
   findText(a.root,"关注").performClick();settle(a);assertEquals(2,s.updates().size());
   capture(a.root,390,800,"/tmp/dots18.png");
   Experience.Source folder=a.ux.sources(s).get(0);assertFalse(folder.tag);
   a.ux.openChannel(folder);settle(a);assertTrue(s.updates().isEmpty());
   a.onBackPressed();settle(a);assertEquals(8,a.wall.dot.getVisibility());
   indexed(s,3,"散步");
   ContentValues other=new ContentValues();other.put("doc","other");other.put("path","旅行/夏天.md");other.put("folder","旅行");other.put("title","夏天");
   other.put("mtime",3);other.put("bytes",10);other.put("summary","散步");other.put("_tags","散步");
   s.flush(new ArrayList<>(Arrays.asList(other)),new ArrayList<>(),new ArrayList<>());
   assertEquals(2,s.badgeCount());assertEquals(Integer.valueOf(2),s.updateCounts().get("1散步"));
   a.ux.openChannel(folder);settle(a);assertEquals(Collections.singleton("1散步"),s.updates());
   a.onBackPressed();settle(a);assertEquals(0,a.wall.dot.getVisibility());
   a.ux.openChannel(a.ux.sources(s).get(0));settle(a);a.onBackPressed();settle(a);
   assertTrue(s.updates().isEmpty());assertEquals(8,a.wall.dot.getVisibility());
   indexed(s,33,"散步");s.setFollowTag("散步",false);assertEquals(Collections.singleton("0日记"),s.updates());
   a.prefsPage();reminder(a,"关闭");assertTrue(s.dotsEnabled());
   org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();settle(a);
   assertFalse(s.dotsEnabled());assertTrue(s.updates().isEmpty());indexed(s,4,"散步");assertTrue(s.updates().isEmpty());
   reminder(a,"红点");settle(a);
   assertTrue(s.dotsEnabled());assertTrue(s.updates().isEmpty());indexed(s,5,"散步");assertEquals(1,s.updates().size());
  }finally{s.db.close();}
 }
 @Test public void coverGlyphs56()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="glyphs56";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();
   String bad="今天遇见了\ufffd无法显示的字符。",good="窗前的桂花已经开了。";
   String json=a.covers.choices[0].json().toString();
   CoverGlyphs.Probe font=a.covers.glyphs.probe(a.covers.choices[0]);
   assertTrue(font.supports(good));assertTrue(font.supports("Morning 08:00\nCoffee"));
   assertEquals(font.paint.hasGlyph("🌙"),font.supports("夜晚🌙"));
   assertFalse(font.supports(bad));assertFalse(font.supports("bad\ud800"));assertFalse(font.supports("\udbff\udfff"));
   for(int i=1;i<=3;i++)s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,samples) VALUES(?,?,?,'','title',?)",
    new Object[]{i,"d"+i,"note"+i+".md",bad+"\n"+good});
   s.pin(2,json,bad,72,false);s.pin(3,json,bad,72,true);
   for(int i=1;i<=3;i++){
    List<Store.Row> rows=s.query("id="+i);
    a.covers.prepare(s,new ExcerptPicker(),rows,11);
    assertEquals(i==3?bad:good,rows.get(0).excerpt);
   }
   List<Store.Row> saved=s.query("id=2");s.loadCovers(saved);
   assertEquals(good,saved.get(0).excerpt);assertEquals(72,saved.get(0).coverSeed);
  }finally{s.db.close();}
 }
 @Test @Config(qualifiers="zh-rCN-w390dp-h820dp-mdpi")
 public void clearBack56()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="clear56";
  RenameFiles files=Robolectric.buildContentProvider(RenameFiles.class).create("clear56").get();
  Uri uri=Uri.parse("content://clear56/tree/demo");
  a.getContentResolver().takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
  Store s=a.store=new Store(a,uri,a.key){String raw(String doc,int limit,ContentValues metadata){return files.body;}};
  try{
   s.config();a.covers.open();
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,miss,review) VALUES(1,'gone','旧日记.md','','旧日记',2,5)");
   a.ux.profile(0,true);settle(a);a.ux.openRecovery();settle(a);
   Experience.Recovery ui=a.ux.recovery;
   findText(a.root,"一键清除").performClick();settle(a);
   android.view.View box=a.ux.dialog.findViewById(android.R.id.content);
   capture(box,390,328,"/tmp/confirm56.png");
   findText(box,"清除足迹").performClick();settle(a);a.onBackPressed();settle(a);
   assertEquals(Experience.ME,a.screen);assertNotNull(a.ux.pendingClear);
   assertNotNull(findText(a.host,"撤销"));
   Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(9));settle(a);settle(a);
   assertNull(a.ux.pendingClear);assertEquals(0,s.missingCount());
  }finally{s.db.close();}
 }
 public static class TemplateFiles extends Fake{
  long stamp=1;
  public android.database.Cursor query(Uri uri,String[] fields,String filter,String[] args,String order){
   android.database.MatrixCursor c=new android.database.MatrixCursor(fields);
   String parent=android.provider.DocumentsContract.getDocumentId(uri);
   String[] children;
   switch(parent){
    case "demo":children=new String[]{".obsidian","日记模板.md","共享","脚本模板"};break;
    case ".obsidian":children=new String[]{"core-plugins.json","templates.json","daily-notes.json","community-plugins.json","plugins"};break;
    case "plugins":children=new String[]{"templater-obsidian"};break;
    case "templater-obsidian":children=new String[]{"data.json"};break;
    case "共享":children=new String[]{"子目录"};break;
    case "子目录":children=new String[]{"读书.md"};break;
    case "脚本模板":children=new String[]{"散步.md"};break;
    case "日记模板.md":children=new String[]{"日记模板.md"};break;
    default:children=new String[0];
   }
   for(String n:children){
    android.database.MatrixCursor.RowBuilder b=c.newRow();
    for(String name:fields){
     if(name.equals("mime_type"))b.add(n.endsWith(".md")?"text/markdown":android.provider.DocumentsContract.Document.MIME_TYPE_DIR);
     else if(name.equals("last_modified"))b.add(stamp);
     else if(name.equals("_size"))b.add(100);
     else b.add(n);
    }
   }
   return c;
  }
 }
 @Test public void templates67()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="templates67";
  TemplateFiles provider=Robolectric.buildContentProvider(TemplateFiles.class).create("templates67").get();
  int[] reads={0};
  Store s=a.store=new Store(a,Uri.parse("content://templates67/tree/demo"),a.key){
   String raw(String doc,int limit,ContentValues metadata){
    switch(doc){
     case "core-plugins.json":return provider.stamp>2?"{\"templates\":false,\"daily-notes\":false}":"[\"templates\",\"daily-notes\"]";
     case "templates.json":return "{\"folder\":\"共享\"}";
     case "daily-notes.json":return "{\"template\":\"日记模板\"}";
     case "community-plugins.json":return "[\"templater-obsidian\"]";
     case "data.json":return "{\"templates_folder\":\"脚本模板\"}";
     case "读书.md":reads[0]++;return "---\n私密: 甲\n---\n今天最想记住的是：\n每天固定的阅读提示";
     case "日记模板.md":reads[0]++;return "今天的日记开头";
     case "散步.md":reads[0]++;return provider.stamp==1?"本周散步的固定提示":"修改以后的散步提示";
     default:return "";
    }
   }
  };
  try{
   s.config(true);a.covers.open();Vault v=s.vault;
   assertTrue(v.isTemplate("共享/子目录/读书.md"));assertFalse(v.isTemplate("共享资料/子目录/读书.md"));
   assertTrue(v.isTemplate("日记模板.md"));assertTrue(v.isTemplate("脚本模板/散步.md"));
   assertEquals(3,reads[0]);assertFalse(v.templates.fixed.contains("私密: 甲"));
   assertEquals("桂花开了",s.sample("test","本周散步的固定提示\n今天的日记开头\n每天固定的阅读提示\n今天最想记住的是：桂花开了",1,v.templates));
   Vault again=new Vault(s);again.readTemplates(".obsidian",false);assertEquals(3,reads[0]);
   provider.stamp++;s.config(true);assertTrue(s.vault.templates.fixed.contains("修改以后的散步提示"));
   assertFalse(s.vault.templates.fixed.contains("本周散步的固定提示"));
   assertTrue(new Vault(s).templates.fixed.isEmpty());
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,samples) VALUES(1,'d','散步.md','','散步','每天固定的阅读提示\n今天最想记住的是：桂花开了')");
   s.pin(1,a.covers.choices[0].json().toString(),"每天固定的阅读提示",22,false);
   List<Store.Row> rows=s.query("id=1");a.covers.prepare(s,new ExcerptPicker(),rows,11);assertEquals("桂花开了",rows.get(0).excerpt);
   CoverBook book=new CoverBook("桂花开了");
   book.read(new java.io.ByteArrayInputStream("---\n任意: 属性\n...\n> ~~~dataview\n> TABLE file.name\n> ~~~\n[字段:: 桂花开了]".getBytes()),()->false);
   assertEquals("桂花开了",book.window(0));
   provider.stamp++;s.config(true);
   assertFalse(s.vault.isTemplate("共享/子目录/读书.md"));assertFalse(s.vault.isTemplate("日记模板.md"));
   assertTrue(s.vault.isTemplate("脚本模板/散步.md"));
  }finally{a.disconnect();}
 }
 @Test public void cover66()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="cover66";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);s.config();a.covers.open();
  try{
   String file="20261225224351289",bad="CLC-ID: Keywords:",good="测试kukuO";
   Style paper=new Style(a.covers.styles.get(8).json());paper.bg=9;paper.pet=0;paper.min=paper.max=18;
   String json=paper.json().toString();
   for(int i=1;i<=6;i++){
    String sample=i==2?bad:i==5?"散步":i==6?file+"\n今天散步回家。":bad+"\n"+good;
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,samples,summary) VALUES(?,?,?,'302.Stub',?,?,?)",
      new Object[]{i,"d"+i,"d"+i+"/"+file+".md",file,sample,"ZK-ID: CLC-ID: Keywords: Source: Description: "+good});
    if(i<=3)s.pin(i,json,i==2?file:bad,33,i==3);
   }
   List<Store.Row> rows=s.query("1 ORDER BY id");
   a.covers.prepare(s,new ExcerptPicker(),rows,11);
   String[] out={good,good,bad,good,"散步","今天散步回家。"};
   for(int i=0;i<out.length;i++)assertEquals(out[i],rows.get(i).excerpt);
   rows=s.query("id<=3 ORDER BY id");s.loadCovers(rows);
   for(int i=0;i<3;i++){assertEquals(out[i],rows.get(i).excerpt);assertEquals(33,rows.get(i).coverSeed);assertEquals(json,rows.get(i).lockedStyle);}
   Covers.Art art=(Covers.Art)a.covers.card(rows.get(0));
   capture(art,260,234,"/tmp/cover66.png");assertEquals(Collections.singletonList(good),art.lines);
   for(int width:new int[]{150,180,210}){
    art=a.covers.new Art(paper,"测试kukuO\n今天散步。",7);art.layout(0,0,width,170);
    assertEquals(Arrays.asList(good,"今天散步。"),art.lines);assertTrue(art.textSize>=15);
    art=a.covers.new Art(paper,"公园门口看见一只 ladybug，停在叶子上。\n• 记得拍照",7);
    art.layout(0,0,width,220);
    assertTrue(art.lines.toString(),art.lines.stream().anyMatch(x->x.contains("ladybug")));
    assertEquals("• 记得拍照",art.lines.get(art.lines.size()-1));
    for(String line:art.lines)assertTrue(line,!line.startsWith("，")&&!line.startsWith("。")&&!line.endsWith("（"));
   }
  }finally{a.disconnect();}
 }
 @Test public void inlineModes71()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="inline71";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);s.config();a.covers.open();
  try{
   Experience x=a.ux;
   x.quickGuide(true);idle(a);
   android.app.Dialog host=x.dialog;
   android.view.View panel=host.findViewById(android.R.id.content);
   ((android.view.View)findText(panel,"新建方式").getParent()).performClick();
   assertSame(host,x.dialog);
   android.view.View locked=(android.view.View)findText(panel,"自定义 URL").getParent().getParent();
   assertTrue(locked.isEnabled());assertNotNull(findText(panel,"暂不可用，请前往设置"));
   assertEquals(0xffbd284c,findText(panel,"自定义 URL").getCurrentTextColor());
   capture(panel,390,556,"/tmp/modes71.png");
   host.dispatchKeyEvent(new android.view.KeyEvent(0,4));host.dispatchKeyEvent(new android.view.KeyEvent(1,4));
   assertTrue(host.isShowing());assertNull(findText(panel,"自定义 URL"));
   ((android.view.View)findText(panel,"新建方式").getParent()).performClick();
   ((android.view.View)findText(panel,"日记").getParent().getParent()).performClick();
   assertNull(findText(panel,"自定义 URL"));assertEquals(Main.STAMP,a.quickMode());
   x.dismiss();idle(a);assertEquals(Main.STAMP,a.quickMode());assertFalse(a.external());
   a.prefsPage();setting(a,"Obsidian 联动");setting(a,"轻点「＋」");
   panel=x.dialog.findViewById(android.R.id.content);
   ((android.view.View)findText(panel,"新建方式").getParent()).performClick();
   ((android.view.View)findText(panel,"自定义 URL").getParent().getParent()).performClick();idle(a);
   android.app.AlertDialog warning=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   assertNotNull(findText(warning.getWindow().getDecorView(),Main.URL_WARNING));
   warning.getButton(-1).performClick();idle(a);
   assertNotNull(findText(x.dialog.findViewById(android.R.id.content),"保存并启用"));x.dismiss();
   assertEquals(Main.STAMP,a.quickMode());assertFalse(a.external());
   a.prefs.edit().putString(a.key+"url",Main.DEFAULT+"&content={text}").apply();
   x.quickGuide(true);panel=x.dialog.findViewById(android.R.id.content);
   ((android.view.View)findText(panel,"新建方式").getParent()).performClick();
   ((android.view.View)findText(panel,"日记").getParent().getParent()).performClick();
   findText(panel,"确定").performClick();idle(a);assertEquals(Main.DAILY,a.quickMode());
   a.prefs.edit().putInt(a.key+"theme",2).apply();a.palette();
   x.jot(Main.DAILY);idle(a);host=x.dialog;panel=host.findViewById(android.R.id.content);
   android.widget.EditText draft=(android.widget.EditText)host.getCurrentFocus();
   draft.setText("散步时，遇见一只猫。");draft.setSelection(3);
   findText(panel,"日记").performClick();
   capture(panel,320,526,"/tmp/jot71.png");
   ((android.view.View)findText(panel,"自定义 URL").getParent().getParent()).performClick();
   assertSame(host,x.dialog);assertEquals(3,draft.getSelectionStart());assertNotNull(findText(panel,"在 Obsidian 中新建"));
   assertEquals(Main.DAILY,a.quickMode());x.dismiss();idle(a);
   assertEquals(draft.getText().toString(),a.prefs.getString(a.key+"-jot-draft",""));
  }finally{a.disconnect();}
 }
 @Test public void jot65()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="jot65";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);s.config();a.covers.open();
  try{
   a.quick();idle(a);Experience x=a.ux;
   android.view.View panel=x.dialog.findViewById(android.R.id.content);
   capture(panel,390,430,"/tmp/guide65.png");
   ((android.view.View)findText(panel,"写随手记").getParent().getParent()).performClick();
   findText(panel,"开启并写随手记").performClick();idle(a);
   assertTrue(a.external());assertTrue(a.jotFirst());assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   panel=x.dialog.findViewById(android.R.id.content);
   android.widget.EditText field=(android.widget.EditText)x.dialog.getCurrentFocus();
   String note="散步 &overwrite=true #1\n你好 + 100%";
   field.setText("下次散步，记得带上相机。");capture(panel,390,272,"/tmp/jot65.png");field.setText(note);x.dismiss();idle(a);
   a.quick();idle(a);panel=x.dialog.findViewById(android.R.id.content);assertNotNull(findText(panel,note));
   findText(panel,"复制并打开 Obsidian").performClick();idle(a);
   Uri link=Shadows.shadowOf(a).getNextStartedActivity().getData();
   assertNull(link.getQueryParameter("content"));
   android.content.ClipboardManager cb=(android.content.ClipboardManager)a.getSystemService("clipboard");
   assertEquals(note,cb.getPrimaryClip().getItemAt(0).getText().toString());
   assertFalse(a.prefs.contains(a.key+"-jot-draft"));
   a.quick(true);assertEquals("new",Shadows.shadowOf(a).getNextStartedActivity().getData().getHost());
   String tpl=Main.DEFAULT+"&content={text}";
   assertTrue(a.safeTemplate(tpl));assertFalse(a.safeTemplate(tpl+"&append=true"));
   assertFalse(a.safeTemplate("obsidian://open?vault={vault}&file=日志&content={text}"));
   a.prefs.edit().putString(a.key+"url",tpl).putInt(a.key+"-quick-mode",Main.CUSTOM).apply();
   assertTrue(a.launchQuick(Main.CUSTOM,note+"!"));link=Shadows.shadowOf(a).getNextStartedActivity().getData();
   assertEquals(note+"!",link.getQueryParameter("content"));assertNull(link.getQueryParameter("overwrite"));
   assertEquals(note,cb.getPrimaryClip().getItemAt(0).getText().toString());
   assertTrue(a.launchQuick(Main.CUSTOM,""));assertNull(Shadows.shadowOf(a).getNextStartedActivity().getData().getQueryParameter("content"));
  }finally{a.disconnect();}
 }
 @Test public void discovery65()throws Exception{
  Robolectric.buildContentProvider(LibraryProvider.class).create("discovery65");
  Uri tree=Uri.parse("content://discovery65/tree/demo");
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key=Libraries.key(tree);
  a.getContentResolver().takePersistableUriPermission(tree,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
  Store s=a.store=new Store(a,tree,a.key);s.config();a.covers.open();
  s.db.execSQL("INSERT INTO meta VALUES(?)",new Object[]{System.currentTimeMillis()});
  try{
   String json=a.covers.choices[0].json().toString();
   for(int i=1;i<=55;i++){
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,samples,mtime) VALUES(?,?,?,?,?,?,1)",new Object[]{i,"d"+i,i+".md","","笔记"+i,"早晨第"+i+"次散步。"});
    if(i<=8)s.pin(i,json,"之前的封面",7,i==6);
   }
   s.db.execSQL("UPDATE item SET review=1 WHERE id=2");s.db.execSQL("UPDATE item SET liked=1 WHERE id=3");
   s.db.execSQL("UPDATE item SET saved=1 WHERE id=4");s.writeComment(5,0,"批注");s.db.execSQL("INSERT INTO bookmark VALUES('7.md',0)");
   List<Store.Row> test=s.query("id<=8 ORDER BY id");a.covers.prepare(s,new ExcerptPicker(),test,33,true);
   assertNull(test.get(0).lockedStyle);assertNotEquals(7,test.get(0).coverSeed);
   for(int i=1;i<7;i++)assertEquals(7,test.get(i).coverSeed);
   s.db.execSQL("UPDATE item SET liked=1 WHERE id=8");s.repin(test.get(7),json,"新",33);
   assertEquals(7,android.database.DatabaseUtils.longForQuery(s.db,"SELECT seed FROM note_cover WHERE note=8",null));
   a.pivot=0;a.feed(1,false);settle(a);capture(a.root,390,800,"/tmp/home65.png");settle(a);
   Store.Row r=s.query("id=1").get(0);s.loadCovers(Collections.singletonList(r));assertNotEquals(7,r.coverSeed);
   a.wall.prepend(35);settle(a);capture(a.root,390,800,"/tmp/home65.png");settle(a);
   int added=a.wall.inserted.size();
   List<Long> ids=new ArrayList<>();for(Store.Row row:a.wall.rows)ids.add(row.id);
   assertTrue(a.wall.previousY()>0);assertEquals(36,ids.get(0).longValue());
   a.prefs.edit().putString("tree",tree.toString()).apply();
   a.onStop();a.disconnect();settle(a);
   a=Robolectric.buildActivity(Main.class).setup().get();settle(a);settle(a);
   capture(a.root,390,800,"/tmp/restored65.png");settle(a);
   List<Long> restored=new ArrayList<>();for(Store.Row row:a.wall.rows)restored.add(row.id);
   assertEquals(ids,restored);assertEquals(r.coverSeed,a.wall.rows.get(added).coverSeed);
   assertTrue(a.wall.previousY()>0);a.wall.previousBatch();assertTrue(a.wall.getScrollY()>0);
   a.wall.load();settle(a);Set<Long> unique=new HashSet<>();for(Store.Row row:a.wall.rows)assertTrue(unique.add(row.id));
  }finally{a.disconnect();}
 }
 @Test public void stableCovers()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="locked";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();s.last=System.currentTimeMillis();
   for(Style st:a.covers.styles)st.enabled=false;
   Style chosen=a.covers.styles.get(6);chosen.enabled=true;chosen.min=chosen.max=10;a.covers.save();
   String sample="沿着河岸往前走，路过一家开了很久的书店。窗边摆着几盆薄荷，空气里有淡淡的青草味。傍晚天色渐暗，桥上的灯一盏接着一盏亮起来。回程多走了一站，正好遇见晚霞。";
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,samples,mtime) VALUES(1,'note','生活/散步.md','生活','散步',?,1)",new Object[]{sample});
   s.db.execSQL("UPDATE item SET liked=1 WHERE id=1");
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,cover,mtime) VALUES(2,'image','生活/照片.md','生活','照片','test.jpg',1)");
   a.feed(1,true);settle(a);capture(a.root,390,800,"/tmp/cards181.png");settle(a);
   Store.Row r=s.query("id=1").get(0);s.loadCovers(Collections.singletonList(r));
   assertNotNull(r.lockedStyle);assertEquals(sample,r.excerpt);
   assertEquals(1,android.database.DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM note_cover",null));
   Covers.Art art=(Covers.Art)a.covers.card(r);art.layout(0,0,180,a.covers.height(r,180));assertEquals(10,art.lines.size());
   for(int n=3;n<=10;n++){
    Style exact=new Style(chosen.json());exact.min=exact.max=n;
    Covers.Art real=a.covers.new Art(exact,sample,1);
    real.layout(0,0,180,a.covers.textHeight(exact,sample,1,180));
    assertEquals("actual lines "+real.lines,n,real.lines.size());
   }
   chosen.min=chosen.max=4;chosen.bg=4;chosen.enabled=false;a.covers.styles.get(2).enabled=true;a.covers.save();
   a.covers.open();a.feed(1,true);settle(a);Store.Row next=a.wall.rows.stream().filter(z->z.id==1).findFirst().get();
   assertEquals(r.lockedStyle,next.lockedStyle);assertEquals(r.excerpt,next.excerpt);assertEquals(r.coverSeed,next.coverSeed);
   art=(Covers.Art)a.covers.card(next);art.layout(0,0,180,a.covers.height(next,180));assertEquals(7,art.s.bg);assertEquals(4,art.lines.size());
   a.covers.editNote(next);settle(a);
   android.view.View dialog=a.ux.dialog.findViewById(android.R.id.content);
   capture(dialog,390,730,"/tmp/single181.png");
   ((android.widget.EditText)findText(dialog,sample)).setText("今天日落很美。");
   Shadows.shadowOf(Looper.getMainLooper()).idleFor(100,java.util.concurrent.TimeUnit.MILLISECONDS);
   capture(dialog,390,730,"/tmp/cover23.png");
   findText(dialog,"分享").performClick();settle(a);
   android.content.Intent chooser=Shadows.shadowOf(a).getNextStartedActivity();
   assertNotNull(chooser);assertEquals(android.content.Intent.ACTION_CHOOSER,chooser.getAction());
   android.content.Intent share=chooser.getParcelableExtra(android.content.Intent.EXTRA_INTENT);
   assertEquals("image/png",share.getType());assertEquals(0,share.getFlags()&android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
   Uri shared=share.getParcelableExtra(android.content.Intent.EXTRA_STREAM);
   assertEquals(SharedImages.AUTH,shared.getAuthority());
   android.graphics.BitmapFactory.Options bounds=new android.graphics.BitmapFactory.Options();bounds.inJustDecodeBounds=true;
   android.graphics.BitmapFactory.decodeFile(new java.io.File(SharedImages.folder(a),shared.getLastPathSegment()).getPath(),bounds);
   assertEquals(1080,bounds.outWidth);
   assertTrue(a.ux.dialog.isShowing());assertNotNull(findText(dialog,"今天日落很美。"));
   Store.Row unchanged=s.query("id=1").get(0);s.loadCovers(Collections.singletonList(unchanged));
   assertEquals(next.excerpt,unchanged.excerpt);assertEquals(next.lockedStyle,unchanged.lockedStyle);
   findText(dialog,"设为封面").performClick();settle(a);
   Store.Row edited=s.query("id=1").get(0);s.loadCovers(Collections.singletonList(edited));
   assertEquals("今天日落很美。",edited.excerpt);assertEquals(sample,edited.samples);
  }finally{a.disconnect();}
 }
 void checkNav(Main a){
  android.widget.LinearLayout bar=(android.widget.LinearLayout)a.root.getChildAt(a.root.getChildCount()-1);
  assertEquals(5,bar.getChildCount());
  int end=0,lo=Integer.MAX_VALUE,hi=0;
  for(int n=0;n<5;n++){
   android.view.ViewGroup cell=(android.view.ViewGroup)bar.getChildAt(n);
   assertTrue(cell.getWidth()>=a.dp(48));
   android.view.View mark=cell.getChildAt(0);
   int middle=cell.getLeft()+mark.getLeft()+mark.getWidth()/2;
   if(n==2)assertEquals(bar.getWidth()/2,middle,2);
   int radius=n==2?mark.getWidth()/2:a.dp(10);
   if(n>0){int gap=middle-radius-end;lo=Math.min(lo,gap);hi=Math.max(hi,gap);}
   end=middle+radius;
  }
  assertTrue("Uneven nav: "+lo+" / "+hi,hi-lo<=a.dp(2));
 }
 void screen20(Main a,String name)throws Exception{
  settle(a);
  for(int j=0;j<3;j++){
   a.root.measure(exact(a.dp(390)),exact(a.dp(800)));a.root.layout(0,0,a.dp(390),a.dp(800));settle(a);
  }
  capture(a.root,a.dp(390),a.dp(800),"/tmp/ui201-"+name+".png");
 }
 @Test @Config(qualifiers="w320dp-h680dp-xhdpi") public void compactFeed()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="compact";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();a.prefs.edit().putInt("compacttheme",1).apply();
   String[] text={"下午四点的阳光，落在书页上。","今天的晚霞，像一颗融化的橘子。","风吹过树梢，今天也很温柔。","阳台的薄荷长出了新叶子。","窗边有一只暖洋洋的小猫。","给明天的自己留一张便条。"};
   String[] title={"阳光和书","散步到傍晚","河岸的风","薄荷观察日记","猫咪的午睡时间","明日清单"};
   for(int i=0;i<6;i++){
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary,liked) VALUES(?,?,?,?,?,?,?)",new Object[]{i+1,"n"+i,"日记/"+title[i]+".md","日记",title[i],text[i],i%2});
    Style st=new Style(a.covers.styles.get(new int[]{6,2,4,0,5,8}[i]).json());st.min=st.max=4;s.pin(i+1,st.json().toString(),text[i],17,true);
   }
   a.pivot=0;a.feed(1,false);settle(a);
   for(int i=0;i<4;i++){a.root.measure(exact(a.dp(320)),exact(a.dp(680)));a.root.layout(0,0,a.dp(320),a.dp(680));settle(a);}
   checkNav(a);assertEquals(6,a.wall.bounds.size());for(Rect r:a.wall.bounds)assertTrue(r.right<=a.dp(320));
   capture(a.root,a.dp(320),a.dp(680),"/tmp/ui201-compact.png");
  }finally{a.disconnect();}
 }
 @Test @Config(qualifiers="w390dp-h800dp-xhdpi") public void identity()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="vi";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/"+Uri.encode("我的日常")),a.key);
  try{
   s.config();a.covers.open();s.last=System.currentTimeMillis();a.prefs.edit().putString("vinick","迟夏").putInt("vitheme",1).apply();
   a.ux.land=BitmapFactory.decodeFile("assets/cover/road.jpg");a.ux.avatar=BitmapFactory.decodeFile("assets/vi/avatar.png");
   for(int i=1;i<=5;i++)a.covers.pets.put(i,BitmapFactory.decodeFile("assets/cover/pet"+i+".png"));
   for(String n:new String[]{"sun.jpg","road.jpg"})a.cache.put("art/asset:"+n,BitmapFactory.decodeFile("assets/cover/"+n));
   String[] names={"周末的一点小确幸","从河岸走到日落","写给明天的自己","猫咪的午睡时间","把花带回家","一本书的旅程","夜晚的厨房","和风散步"};
   String[] body={"喜欢早起的周末，烤面包的香气和刚醒来的猫。","晚霞落在水面上，像一颗融化的橘子。","慢一点也没关系，花有自己的花期。","窗台上睡着一只毛茸茸的小太阳。","把春天插进玻璃瓶里。","每一页都通向另一个夏天。","煮一碗热汤，等你回家。","风吹过树梢，今天也很温柔。"};
   String[] folders={"日记","散步","读书","猫咪手账","日记","读书","食谱","散步"};
   String[] tags={"生活碎片","城市漫步","读书笔记","养猫日常","花草","灵感","厨房","日落"};
   int[] styles={4,2,6,5,8,1,0,3};
   for(int i=0;i<32;i++){
    int j=i%8;String path=folders[j]+"/"+names[j]+(i<8?"":" "+i)+".md";
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,summary,mtime,review,liked,saved) VALUES(?,?,?,?,?,?,?,?,?,?)",new Object[]{i+1,"n"+i,path,folders[j],names[j],body[j],i<8?10000+(j+5)%8:9000-i,i<8?10000-i:0,j%3==0?1:0,j==2?500:0});
    s.db.execSQL("INSERT INTO note_tag VALUES(?,?)",new Object[]{tags[j],i+1});
    if(i>7&&j!=0)s.db.execSQL("INSERT INTO note_tag VALUES('生活碎片',?)",new Object[]{i+1});
    if(i>7&&j!=1&&j%2==0)s.db.execSQL("INSERT INTO note_tag VALUES('城市漫步',?)",new Object[]{i+1});
    Style st=new Style(a.covers.styles.get(styles[j]).json());st.min=st.max=j==0||j==3?5:4;
    s.pin(i+1,st.json().toString(),body[j],17,true);
    if(i>=2&&i<8)s.db.execSQL("INSERT INTO bookmark VALUES(?,0)",new Object[]{path});
   }
   for(String f:new String[]{"日记","散步","猫咪手账"})s.setFollow(f,true);
   for(String t:new String[]{"花草","灵感","读书笔记"})s.setFollowTag(t,true);
   s.markUpdates(1);s.markUpdates(5);
   s.writeComment(4,0,"下次记得拍一张它趴在窗台上的照片。");s.writeComment(2,0,"秋天再走一次这条路，等银杏变黄。");s.writeComment(1,0,"下个周末试试肉桂苹果吐司，配一杯热牛奶。");
   s.db.execSQL("UPDATE annotation SET created=? WHERE cid>0",new Object[]{System.currentTimeMillis()-1000000});
   a.pivot=0;a.feed(1,false);screen20(a,"home");checkNav(a);assertEquals(0,a.wall.dot.getVisibility());
   assertNotNull(a.ux.asset("vi/wordmark.png"));assertEquals(0xff7c3aed,a.RED);
   a.feed(0,false);screen20(a,"follow");
   assertEquals(a.RED,findText(a.root,"全部关注").getCurrentTextColor());
   a.topics();screen20(a,"topics");
   a.feed(4,false);screen20(a,"book");
   a.ux.profile(0,true);screen20(a,"profile");
   assertNotNull(described(a.root,"转发批注"));assertNotNull(described(a.root,"喜欢批注"));
   a.prefsPage();screen20(a,"settings");
   a.prefs.edit().putInt("vitheme",2).apply();a.feed(4,false);screen20(a,"night");checkNav(a);
   a.ux.searchPage(false);screen20(a,"search");
   assertTrue(Glyph.shapes.containsKey("expand"));assertTrue(Glyph.shapes.containsKey("collapse"));
   for(String icon:new String[]{"splitSingle","splitStack","up","info"})assertNotNull(Glyph.shapes.get(icon));
   assertEquals(45,Glyph.shapes.size());assertEquals(0xffbfa4ff,a.RED);
  }finally{a.disconnect();}
 }
 @Test public void coverEditingAndLists()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="crop";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();
   String md="---\ncreated: 2026-03-16T21:50:00\n---\n# 阳台手记\n今天的阳光很好。傍晚种了几盆香草。\n- 浇花\n- [x] 换盆\n3. 买种子\n终于等到春天了。";
   String list="• 浇花\n☑ 换盆\n3. 买种子";
   assertEquals("2026.03.16",Notes.creationDate(md));assertEquals("",Notes.creationDate("---\ncreated: 2026-02-31\n---"));
   assertEquals("2024.02.29",Notes.creationDate("---\n创建时间: 2024年2月29日\n---"));
   String samples=Notes.excerpts(md,new Random(3));assertTrue(samples,samples.contains(list.replace('\n',(char)0x2028)));
   for(int i=1;i<=4;i++){
    s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,samples) VALUES(?,?,?,?,?,?)",new Object[]{i,"d"+i,"阳台/"+i+".md","阳台","手记","我想让什么成为今天的亮点？\n"+(i==1?samples:"小猫在晒太阳。")});
    s.indexPhrases(i,"我想让什么成为今天的亮点？");
   }
   Store.Row r=s.query("id=1").get(0);
   assertTrue(ExcerptPicker.candidates(r).containsValue(list));
   assertFalse(s.repeated(ExcerptPicker.candidates(r).keySet()).isEmpty());
   Style st=a.covers.styles.get(0);st.min=st.max=5;
   s.pin(1,st.json().toString(),list,14,true);
   Shadows.shadowOf(a.getContentResolver()).registerInputStreamSupplier(s.uri("d1"),()->new java.io.ByteArrayInputStream(md.getBytes()));
   a.feed(1,true);settle(a);
   CoverEditor ed=new CoverEditor(a.covers,r);ed.open();settle(a);
   for(int i=0;i<60&&ed.base<0;i++){Thread.sleep(10);idle(a);}
   assertTrue(ed.base>=0);assertTrue(ed.section.contains(list));assertTrue(ed.from>=0);
   android.view.View v=a.ux.dialog.findViewById(android.R.id.content);
   capture(v,390,770,"/tmp/crop21.png");
   Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(120));
   capture(v,390,770,"/tmp/crop21.png");
   Covers.Art art=(Covers.Art)ed.preview.getChildAt(0);assertEquals(Arrays.asList(list.split("\n")),art.lines);
   ed.change.performClick();assertTrue(ed.picking);settle(a);capture(v,390,770,"/tmp/styles212.png");
   ed.choices.getChildAt(2).performClick();ed.drawPreview();assertTrue(ed.choices.getChildAt(2).isSelected());assertEquals(list,ed.field.getText().toString());
   ed.choices.getChildAt(0).performClick();ed.drawPreview();ed.change.performClick();assertFalse(ed.picking);
   ed.step(1);assertEquals("终于等到春天了。",ed.field.getText().toString());
   ed.sentence(0);assertEquals("阳台手记",ed.field.getText().toString());ed.step(1);assertEquals("今天的阳光很好。",ed.field.getText().toString());
   ed.save();settle(a);s.loadCovers(Collections.singletonList(r));assertTrue(r.manual);assertEquals(ed.section.indexOf("今天"),r.start);
   st.min=st.max=3;a.covers.save();assertEquals(5,a.covers.resolve(r,14).min);
   CoverEditor auto=new CoverEditor(a.covers,r);auto.open();settle(a);
   for(int i=0;i<60&&auto.book==null;i++){Thread.sleep(10);idle(a);}
   assertNotNull(auto.book);
   auto.restore();auto.jump(0,false);settle(a);assertTrue(auto.auto);
   auto.save();settle(a);s.loadCovers(Collections.singletonList(r));assertFalse(r.manual);
   CoverBook longBook=new CoverBook("最后一页");StringBuilder text=new StringBuilder();
   for(int i=0;i<3000;i++)text.append("第"+i+"个句子。\n");text.append("最后一页");
   longBook.read(new java.io.ByteArrayInputStream(text.toString().getBytes()),()->false);
   assertEquals(text.length()-4,longBook.match);assertTrue(longBook.window(longBook.match/4096).endsWith("最后一页"));
  }finally{a.disconnect();}
 }
}
