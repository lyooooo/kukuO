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
   String raw(String doc,int limit){int i=Integer.parseInt(doc);return "---\n"+forms[i-1]+"\n修改: "+(i<=files.edited?"是":"否")+"\n---\n正文"+doc;}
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
   a.prefsPage();settle(a);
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
   String raw(String doc,int limit){return "正文";}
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
   s.setDepth(Store.FOLDERS,4);a.prefsPage();settle(a);
   ((android.view.View)findText(a.root,"榜单文件夹层级").getParent()).performClick();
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
   a.prefsPage();settle(a);((android.view.View)findText(a.root,"榜单标签层级").getParent()).performClick();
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
   ((android.view.View)findText(menu,"合并复制").getParent()).performClick();settle(a);
   android.content.ClipboardManager cb=(android.content.ClipboardManager)a.getSystemService("clipboard");
   assertEquals("下次试试沿河走。\n\n记得带相机。\n\n再带一卷彩色胶卷。",cb.getPrimaryClip().getItemAt(0).getText().toString());
   assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   send.performLongClick();settle(a);
   menu=a.ux.dialog.findViewById(android.R.id.content);
   capture(menu,390,248,"/tmp/forward57.png");
   ((android.view.View)findText(menu,"整组带到 Obsidian").getParent()).performClick();settle(a);
   assertEquals(s.merged(root),cb.getPrimaryClip().getItemAt(0).getText().toString());
   assertEquals(root.row.path,Shadows.shadowOf(a).getNextStartedActivity().getData().getQueryParameter("file"));
   send.performClick();assertEquals(child.text,cb.getPrimaryClip().getItemAt(0).getText().toString());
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
   query.setText("");findText(page,"按名称").performClick();assertSame(cached,a.topicList);
   ((android.view.View)findText(page,"话题").getParent()).performClick();assertSame(page,a.root);
   a.refreshTopics.run();assertSame(page,a.root);settle(a);assertSame(page,a.root);
   a.prefsPage();android.widget.Switch folders=a.root.findViewWithTag("topic-2");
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
   assertEquals(17,s.topics().size());a.prefsPage();settle(a);
   a.root.findViewWithTag("depth-1").performClick();
   android.view.View panel=a.ux.dialog.findViewById(android.R.id.content);
   android.widget.NumberPicker pick=panel.findViewWithTag("depth-picker");pick.setValue(2);
   findText(panel,"确定").performClick();settle(a);
   assertEquals(2,s.minDepth(Store.TAGS));assertEquals(1,s.minDepth(Store.FOLDERS));
   assertEquals(5,s.topics().size());a.root.findViewWithTag("depth-2").performClick();
   panel=a.ux.dialog.findViewById(android.R.id.content);
   pick=panel.findViewWithTag("depth-picker");pick.setValue(2);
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
   a.prefsPage();settle(a);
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
   x.preferences();settle(a);capture(a.root,390,800,"/tmp/prefs236.png");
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
  e.split.performClick();
  android.widget.ListView options=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getListView();
  options.performItemClick(null,1,1);assertTrue(e.separate);
 }
 @Test public void shareFlow24()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="flow";
  ImageExport e=new ImageExport(a);e.original=true;
  e.source=new Picture();Canvas src=e.source.beginRecording(320,9000);src.drawColor(Color.BLUE);e.source.endRecording();
  e.block(0,4200,"第一段",null);e.block(4200,9000,"第二段",null);
  e.last=1;e.choose();Shadows.shadowOf(Looper.getMainLooper()).idleFor(100,java.util.concurrent.TimeUnit.MILLISECONDS);
  assertNotNull(e.plan);choosePages(e);e.finish(false);
  long timeout=System.nanoTime()+15000000000L;
  while(e.busy&&System.nanoTime()<timeout){Shadows.shadowOf(Looper.getMainLooper()).idle();Thread.sleep(4);}
  assertFalse(e.busy);
  android.content.Intent chooser=Shadows.shadowOf(a).getNextStartedActivity();assertNotNull(chooser);
  android.content.Intent intent=chooser.getParcelableExtra(android.content.Intent.EXTRA_INTENT);
  assertEquals(android.content.Intent.ACTION_SEND_MULTIPLE,intent.getAction());
  assertEquals(2,intent.getClipData().getItemCount());
  assertEquals(0,intent.getFlags()&android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
  int height=0;
  for(int i=0;i<2;i++){
   Uri uri=intent.getClipData().getItemAt(i).getUri();
   Bitmap png=BitmapFactory.decodeFile(new java.io.File(SharedImages.folder(a),uri.getLastPathSegment()).getPath());
   assertEquals(Color.BLUE,png.getPixel(40,i==0?png.getHeight()-1:0));height+=png.getHeight();png.recycle();
  }
  assertEquals(e.plan.height,height);
  e.finish(false);a.ux.dismiss();idle(a);
  while(e.busy&&System.nanoTime()<timeout){Shadows.shadowOf(Looper.getMainLooper()).idle();Thread.sleep(4);}
  assertFalse(e.busy);assertNull(Shadows.shadowOf(a).getNextStartedActivity());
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
  a.ux.dismiss();idle(a);assertNull(e.plan);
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
   assertNotNull(findText(panel,"388 篇"));assertNotNull(findText(panel,"2243 篇"));
   capture(panel,338,800,"/tmp/open224.png");
   ((android.view.View)findText(panel,"我的关注").getParent()).performClick();idle(a);
   assertTrue(s.hasUpdates());assertFalse(findText(panel,"信息源/图书").isShown());
   capture(panel,338,800,"/tmp/closed224.png");x.dismiss();
   a.prefs.edit().putInt(a.key+"theme",2).apply();a.palette();x.drawer();settle(a);
   panel=((android.view.ViewGroup)x.dialog.findViewById(android.R.id.content)).getChildAt(0);
   assertNull(findText(panel,"信息源/图书"));
   ((android.view.View)findText(panel,"我的关注").getParent()).performClick();settle(a);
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
   x.settingsScroll.scrollTo(0,10000);capture(a.root,a.dp(390),a.dp(800),"/tmp/links222.png");
   ((android.view.View)findText(a.root,"允许跳转到 Obsidian").getParent().getParent()).performClick();
   org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-2).performClick();idle(a);assertFalse(a.external());
   x.quickOptions();idle(a);android.view.View sheet=x.dialog.findViewById(android.R.id.content);
   capture(sheet,390,428,"/tmp/modes222.png");
   ((android.view.View)findText(sheet,"日记").getParent().getParent()).performClick();
   assertEquals(Main.DAILY,a.quickMode());a.quick();assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   android.app.AlertDialog intro=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   String guidance=((android.widget.TextView)intro.findViewById(android.R.id.message)).getText().toString();
   assertTrue(guidance.contains(vault+" · 日记"));assertTrue(guidance.contains(Main.READ_ONLY));
   intro.getButton(-2).performClick();idle(a);a.quick();
   assertSame(intro,org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog());assertFalse(a.external());
   a.prefs.edit().putBoolean(a.key+"-external",true).apply();
   a.quick();org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getButton(-1).performClick();idle(a);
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
   a.images.submit(()->{}).get();screen20(a,"icon221");
   Covers.Art art=(Covers.Art)c.preview.getChildAt(0);assertNotNull(art.sticker);assertEquals(5,art.slot());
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
   String raw(String doc,int limit)throws java.io.IOException{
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
   String raw(String doc,int limit){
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
   String raw(String doc,int limit){return files.body;}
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
   String raw(String doc,int limit){return doc.equals("copy")?template+"星期二":files.body;}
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
   String raw(String doc,int limit){return files.body;}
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
   String raw(String doc,int limit){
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
   findText(a.root,"编辑").performClick();assertNotNull(findText(x.dialog.findViewById(android.R.id.content),"更换主页背景"));x.dismiss();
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
   assertNotNull(findText(a.root,"迟夏"));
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
   a.ux.editProfile();a.ux.editValue("nick");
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
   s.writeComment(1,0,"仅复制");a.ux.transfer(s.comments(1,"",false,1).get(0));
   assertEquals("仅复制",((android.content.ClipboardManager)a.getSystemService("clipboard")).getPrimaryClip().getItemAt(0).getText().toString());
   assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   assertTrue(a.safeTemplate(Main.DEFAULT));assertFalse(a.safeTemplate(Main.DEFAULT+"&overwrite=true"));assertFalse(a.safeTemplate("obsidian://other"));
   a.prefs.edit().putBoolean(a.key+"-external",true).apply();
   a.quick();assertNull(Shadows.shadowOf(a).getNextStartedActivity());
   android.app.AlertDialog confirm=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
   confirm.getButton(-1).performClick();idle(a);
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
   pull(a);assertSame(w,a.wall);assertSame(shown,w.visible.get(0));settle(a);
   assertSame(w,a.wall);assertEquals(previous,a.pivot);assertFalse(w.visible.isEmpty());
   assertSame(shown instanceof android.view.View?((android.view.View)shown).getTag():null,w.rows.get(8));
   assertEquals(1,w.boundaries.size());assertEquals(1,w.marks.size());
   capture(a.root,390,800,"/tmp/feed16.png");settle(a);
   assertFalse(w.refreshing);assertEquals(android.view.View.VISIBLE,w.previous.getVisibility());
   findText(a.root,"撤回").performClick();assertTrue(w.getScrollY()>0);
   assertEquals(android.view.View.GONE,w.previous.getVisibility());assertNull(findText(a.root,"回顶部"));
   int pos=w.getScrollY();a.detail(w.rows.get(8));idle(a);idle(a);a.onBackPressed();settle(a);
   assertSame(w,a.wall);assertEquals(pos,w.getScrollY());
   findText(a.root,"发现").performClick();assertSame(w,a.wall);assertEquals(0,w.getScrollY());
   w.prepend(1600);settle(a);assertEquals(2,w.boundaries.size());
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
   ((android.view.View)findText(a.root,"笔记字号").getParent()).performClick();
   org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getListView().performItemClick(null,5,5);
   assertEquals(20,a.noteSize());
   ((android.view.View)findText(a.root,"提醒样式").getParent()).performClick();
   org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getListView().performItemClick(null,1,1);
   assertTrue(s.numberMode());
   a.richText(note,"# 六月\n正文");
   assertEquals("体重管理\n\n# 六月\n正文",a.plainReader.getText().toString());
   assertEquals(125,a.noteZoom());assertEquals(125,a.reader.getSettings().getTextZoom());assertEquals(a.dp(20),a.plainReader.getTextSize(),1f);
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
   a.prefsPage();((android.view.View)findText(a.root,"关注更新提醒").getParent().getParent()).performClick();settle(a);
   assertFalse(s.dotsEnabled());assertTrue(s.updates().isEmpty());indexed(s,4,"散步");assertTrue(s.updates().isEmpty());
   ((android.view.View)findText(a.root,"关注更新提醒").getParent().getParent()).performClick();settle(a);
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
  Store s=a.store=new Store(a,uri,a.key){String raw(String doc,int limit){return files.body;}};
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
 @Test public void stableCovers()throws Exception{
  Main a=Robolectric.buildActivity(Main.class).setup().get();a.key="locked";
  Store s=a.store=new Store(a,Uri.parse("content://demo/tree/demo"),a.key);
  try{
   s.config();a.covers.open();s.last=System.currentTimeMillis();
   for(Style st:a.covers.styles)st.enabled=false;
   Style chosen=a.covers.styles.get(6);chosen.enabled=true;chosen.min=chosen.max=10;a.covers.save();
   String sample="沿着河岸往前走，路过一家开了很久的书店。窗边摆着几盆薄荷，空气里有淡淡的青草味。傍晚天色渐暗，桥上的灯一盏接着一盏亮起来。回程多走了一站，正好遇见晚霞。";
   s.db.execSQL("INSERT INTO item(id,doc,path,folder,title,samples,mtime) VALUES(1,'note','生活/散步.md','生活','散步',?,1)",new Object[]{sample});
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
   assertEquals(39,Glyph.shapes.size());assertEquals(0xffbfa4ff,a.RED);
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
   CoverEditor auto=new CoverEditor(a.covers,r);auto.open();settle(a);auto.restore();settle(a);assertTrue(auto.auto);
   auto.save();settle(a);s.loadCovers(Collections.singletonList(r));assertFalse(r.manual);
   CoverBook longBook=new CoverBook("最后一页");StringBuilder text=new StringBuilder();
   for(int i=0;i<3000;i++)text.append("第"+i+"个句子。\n");text.append("最后一页");
   longBook.read(new java.io.ByteArrayInputStream(text.toString().getBytes()),()->false);
   assertEquals(text.length()-4,longBook.match);assertTrue(longBook.window(longBook.match/4096).endsWith("最后一页"));
  }finally{a.disconnect();}
 }
}
