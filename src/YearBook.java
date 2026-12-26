package app.weizhuang.biji;

import android.database.Cursor;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.BooleanSupplier;
import app.weizhuang.biji.Store.Row;

// A short-lived, read-only projection of one vault. No year-long browsing log.
// Scans only the metadata columns. Load a bounded set of covers and
// verify the few passages actually quoted against the current document.
final class YearBook {
 static final String VALID="i.miss=0 AND i.hidden=0 AND i.path LIKE '%.md'";
 // Limit every year statistic, including the batch detector, to the same
 // two document types. A Canvas file is one book, regardless of its nodes.
 static final String BOOKS="(SELECT i.id,i.mtime,i.saved,i.path,i.bytes,i.liked,i.cover IS NOT NULL AS illustrated,i.birth,i.album,i.btime,i.first_day "+
   "FROM item i WHERE "+VALID+" UNION ALL SELECT -rowid,mtime,0,path,0,0,0,0,0,btime,first_day FROM annual_board WHERE path LIKE '%.canvas') i";
 final int year;
 final ZoneId zone;
 final long start,end,now,seed;
 final Store store;
 final Vault vault;
 final BooleanSupplier cancel;
 int inferred,estimated,updated;
 int checked,returned,invalid,clustered,local,localYear;
 int observedYear;
 final ArrayList<Row> spread=new ArrayList<>(3),hearts=new ArrayList<>(3);
 // A full timestamp is a naming hint, never a filesystem creation attribute.
 static int namedDate(String path){
  int from=path.lastIndexOf('/')+1,len=path.length()-from-3;
  if(len!=12&&len!=14&&len!=17)return 0;
  for(int i=from;i<from+len;i++)if(path.charAt(i)<'0'||path.charAt(i)>'9')return 0;
  int date=Integer.parseInt(path.substring(from,from+8));
  if(date<19000101)return 0;
  try{
   LocalDate.of(date/10000,date/100%100,date%100);
   int time=Integer.parseInt(path.substring(from+8,from+Math.min(len,14)));
   if(len==12)time*=100;
   LocalTime.of(time/10000,time/100%100,time%100);
   return date;
  }catch(DateTimeException invalid){return 0;}
 }
 int total,boards,sameSecond,comments,created,dated,pending,folderCount;
 final ArrayList<Row> covers=new ArrayList<>();
 final long[] front=new long[9];
 int register(Row r){
  if(r==null)return -1;
  for(int i=0;i<covers.size();i++)if(covers.get(i).id==r.id)return i;
  if(r.cover==null)r.coverSeed=seed;
  covers.add(r);return covers.size()-1;
 }
 void front(long id){
  for(int i=0;i<front.length;i++)if(front[i]==0||score(front[i])>score(id)){
   long other=front[i];front[i]=id;id=other;if(id==0)break;
  }
 }
 // Never substitute modification, import or first-seen time for creation.
 boolean complete(){return dated+local==total;}
 boolean hasCreation(){return complete()||created+localYear>0;}
 boolean hasCount(){return hasCreation()||observedYear>0;}
 int displayed(){return hasCreation()?created+localYear:observedYear>0?observedYear:updated;}
 String period(){return day(now).getYear()==year?"今年":year+" 年";}
 String additionLabel(){
  if(!hasCreation())return period()+(observedYear>0?"初次见面":"改过的笔记");
  return period()+(complete()?"新增":"至少新增");
 }
 String opening(){
  return "书架上共有 "+String.format(Locale.ROOT,"%,d",total)+" 篇笔记\n"+additionLabel()+
    " "+String.format(Locale.ROOT,"%,d",displayed())+" 篇";
 }
 String greeting(){
  if(observedYear>0)return hasCreation()?"另外还有 "+observedYear+" 篇，\n和 kukuO 初次见面。":"翻到这一页，\n我们才算认识啦。";
  if(!hasCreation())return "有些笔记来得比我早，\n我还没认全它们呢。";
  if(localYear>0||local>0&&complete())return "参考了本机创建时间，\n搬家时也可能换生日。";
  if(!complete()){
   if(dated+boards==total)return "白板没写生日，\n这一笔我先留着。";
   return "还有些笔记的生日，\nkukuO 没认出来。";
  }
  if(created==0)return "这回，去找老朋友吧。";
  if(created==1)return "新来的那一本，\n已经有自己的位置啦。";
  if(created==total)return "这一整架书，\n都是这一年长出来的。";
  if(created>=100)return "等一下，我去找个\n大一点的书架。";
  return "新来的几本，\n已经和老朋友坐在一起啦。";
 }
 int columns(){return total<11?5:total<=21?7:12;}
 int layers(){return 1+(total-1)/columns();}
 Story openingStory(){return new Story(opening(),greeting(),"","").scene("open",null);}
 final HashSet<Long> featured=new HashSet<>();
 boolean used(long id){return id==0||featured.contains(id);}
 void feature(String label,String art,Story story){
  if(story.note!=null&&!featured.add(story.note.id))return;
  extras.add(new Extra(label,art,story));
 }
 boolean nightComment,nightChange;
 final Set<Long> templates=new HashSet<>();
 final List<Story> stories=new ArrayList<>();
 Story surprise,letter;
 final ArrayList<String> photoNames=new ArrayList<>(2);
 Row photoNote;
 final List<Extra> extras=new ArrayList<>();
 static final class Extra{
  final String label,art;
  final Story story;
  Extra(String label,String art,Story story){this.label=label;this.art=art;this.story=story;}
 }
 void extra(String label,String art,String head,String main,String title,String quote){
  extras.add(new Extra(label,art,new Story(head,main,title,quote)));
 }
 Row nightNote;
 String nightSource="";
 long nightTime;
 // The night crosses midnight. Rank local wall times, then use the newer
 // timestamp to break ties. Do not retain a separate history of file times.
 int nightRank(long time){
  LocalTime t=Instant.ofEpochMilli(time).atZone(zone).toLocalTime();
  return t.getHour()>=22||t.getHour()<5?t.minusHours(22).toSecondOfDay():-1;
 }
 boolean laterNight(long t,long best){
  int rank=nightRank(t);
  if(rank<0)return false;
  int old=best==0?-1:nightRank(best);
  return rank>old||rank==old&&t>best;
 }
 String nightClock(){
  if(nightTime==0)return "";
  return DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT).format(Instant.ofEpochMilli(nightTime).atZone(zone));
 }
 String nightLabel(){
  return (nightTime==0?"":DATE.format(day(nightTime))+"  ·  ")+nightSource;
 }
 static final class Story{
  final String head,main,quote,title;
  Row note;
  String effect="book";
  Story scene(String name,Row r){effect=name;note=r;return this;}
  Story(String head,String main,String title,String quote){
   this.head=head;this.main=main;this.title=title;this.quote=quote;
  }
 }
 YearBook(Store store,int year,ZoneId zone,long now,BooleanSupplier cancel){
  this.store=store;vault=store.vault;this.year=year;this.zone=zone;this.now=now;this.cancel=cancel;
  start=LocalDate.of(year,1,1).atStartOfDay(zone).toInstant().toEpochMilli();
  end=Math.min(now+1,LocalDate.of(year+1,1,1).atStartOfDay(zone).toInstant().toEpochMilli());
  seed=Style.mix(store.tree.toString().hashCode(),year);
 }
 static String shortText(String text,int limit){
  if(text==null)return "";
  text=Notes.GAP.matcher(text).replaceAll(" ").trim();
  return text.length()<=limit?text:Notes.cut(text,limit)+"…";
 }
 LocalDate day(long t){return Instant.ofEpochMilli(t).atZone(zone).toLocalDate();}
 boolean inYear(long t){return t>=start&&t<end;}
 boolean eligible(long id){return !templates.contains(id);}
 long score(long id){return Style.mix(id,seed);}
 // Rotate one position per year so a small pool cannot pick the same ending
 // in adjacent years. No persistent choices or links to prior years required.
 int cycle(int size,int salt){
  return (int)((Style.mix(store.tree.toString().hashCode(),salt)%size+year)%size);
 }
 Cursor query(String sql,String...args){return store.db.rawQuery(sql,args);}
 void check(){if(cancel.getAsBoolean())throw new java.util.concurrent.CancellationException();}
 Row row(long id){
  if(id==0)return null;
  if(id<0){
   try(Cursor c=query("SELECT path,mtime FROM annual_board WHERE rowid=?",""+(-id))){
    return c.moveToFirst()?new Row(id,c.getString(0),c.getLong(1)):null;
   }
  }
  try(Cursor c=query("SELECT i.* FROM item i WHERE "+VALID+" AND i.id=?",""+id)){
   return c.moveToFirst()?new Row(c):null;
  }
 }
 static int stamp(LocalDate d){return d.getYear()*10000+d.getMonthValue()*100+d.getDayOfMonth();}
 void read(){
  check();
  HashSet<Long> batches=new HashSet<>();
  try(Cursor c=query("SELECT i.mtime/60000 FROM "+BOOKS+" WHERE i.mtime>=? AND i.mtime<? GROUP BY 1 HAVING count(*)>=10 OR (count(*)>=3 AND min(i.mtime/1000)=max(i.mtime/1000))",""+start,""+end)){
   while(c.moveToNext())batches.add(c.getLong(0));
  }
  // Many files born together typically indicate a copy or vault restore.
  HashSet<Long> copies=new HashSet<>();
  try(Cursor c=query("SELECT btime/60000 FROM "+BOOKS+" WHERE btime>0 AND btime<=? GROUP BY 1 HAVING count(*)>=10 OR (count(*)>=3 AND min(btime/1000)=max(btime/1000))",""+now)){
   while(c.moveToNext())copies.add(c.getLong(0));
  }
  long deepest=0,brief=0,rich=0,oldest=0;
  int depth=0,liked=0,savedCount=0,illustrated=0,longest=0,shortest=Integer.MAX_VALUE;
  long longId=0,shortId=0,heart=0,picture=0,album=0;
  Set<String> folders=new HashSet<>();
  long dayStart=day(start).toEpochDay(),dayEnd=day(end-1).toEpochDay();
  long bulk=0;int run=0,today=stamp(day(now));
  try(Cursor c=query("SELECT * FROM "+BOOKS+" ORDER BY i.mtime,i.id")){
   while(c.moveToNext()){
    check();long id=c.getLong(0),mt=c.getLong(1),saved=c.getLong(2);String path=c.getString(3);
    if(path==null||vault!=null&&vault.isTemplate(path)){templates.add(id);continue;}
    total++;if(id<0)boards++;front(id);
    long bt=c.getLong(9);
    if(!c.isNull(9))checked++;
    if(bt>0){
     returned++;
     if(bt<946684800000L||bt>now||(mt>0&&bt/1000>mt/1000)){invalid++;bt=0;}
     else if(copies.contains(bt/60000)){clustered++;bt=0;}
    }
    int birth=c.getInt(7);
    if(c.isNull(7))pending++;
    if(birth>0&&birth<=today&&(mt<=0||birth<=stamp(day(mt)))){
     dated++;if(birth/10000==year)created++;
    }
    else if(bt>0){local++;if(inYear(bt))localYear++;}
    else{
     if(!c.isNull(10)){
      long seen=c.getLong(10);
      if(seen>=dayStart&&seen<=dayEnd)observedYear++;
     }else{
      // Filename dates are context only. They never become a creation count.
      int named=id>0?namedDate(path):0;
      if(named>0&&named<=today&&(mt<=0||named<=stamp(day(mt)))){
       inferred++;if(named/10000==year)estimated++;
      }
     }
    }
    if(inYear(mt))updated++;
    if(c.getInt(8)==1&&(album==0||score(id)<score(album)))album=id;
    int slash=path.lastIndexOf('/');
    if(slash>0)folders.add(path.substring(0,slash));
    int last=path.length()-(id<0?7:3);
    if(last<=slash)continue;
    int size=path.codePointCount(slash+1,last);
    if(size>longest){longest=size;longId=id;}
    if(size>0&&size<shortest){shortest=size;shortId=id;}
    if(c.getInt(5)==1){liked++;if(heart==0||score(id)<score(heart))heart=id;}
    if(c.getInt(6)==1){illustrated++;if(picture==0||score(id)<score(picture))picture=id;}
    if(inYear(saved))savedCount++;
    if(mt>=946684800000L&&mt<=now){
     long sec=mt/1000;
     run=bulk==sec?run+1:1;bulk=sec;sameSecond=Math.max(sameSecond,run);
    }
    if(inYear(mt)&&!batches.contains(mt/60000)){
     if(laterNight(mt,nightTime)){nightTime=mt;nightFile=id;}
    }
    int d=0;for(int i=0;i<path.length();i++)if(path.charAt(i)=='/')d++;
    if(deepest==0||d>depth||d==depth&&score(id)<score(deepest)){depth=d;deepest=id;}
    if(c.getLong(4)>0&&c.getLong(4)<1200&&(brief==0||score(brief)>score(id)))brief=id;
    if(c.getLong(4)>0&&c.getLong(4)<65536&&(rich==0||score(rich^47)>score(id^47)))rich=id;
    if(inYear(saved)&&(oldest==0||saved<oldest)){oldest=saved;kept=id;}
   }
  }
  if(total==0)return;
  // A small vault restored in the same second is suspicious too.
  if(sameSecond>=3&&sameSecond*2>=total&&total<20){
   nightFile=nightTime=0;
  }
  if(sameSecond<50||sameSecond*2<total)sameSecond=0;
  folderCount=folders.size();
  Story tower=new Story(total+" 篇笔记，\n排了 "+layers()+" 层。",total==1?"躺着，正舒服。":total>108?"还有一层。还有一层……":total%columns()==0?"刚好摆满。":"靠一靠，站稳啦。","","").scene("shelf",null);
  feature(total>108?"云端书架":"一格书架","folder",tower);
  annotations();check();
  if(nightNote!=null)featured.add(nightNote.id);
  if(letter==null)letter=new Story("留一张空白纸条","还没有这一年的批注。\n等哪一页有了下文，再翻回来。","","");
  if(!letter.effect.equals("saved"))letter.effect="letter";
  if(letter.note!=null)featured.add(letter.note.id);
  for(long id:front)if(id!=0)register(row(id));
  // Prefer one real note per feature. Reserve rare matches before the broad ones.
  tags();
  if(surprise!=null)featured.add(surprise.note.id);
  if(total>1&&!used(album))structures(album);
  if(album==0&&!used(picture))structures(picture);
  if(!used(brief)&&brief!=album&&brief!=picture)structures(brief);
  if(!used(rich)&&rich!=brief&&rich!=album&&rich!=picture)structures(rich);
  Story odd=null;
  for(Story st:stories)if(st.effect.equals("photos"))odd=st;
  if(odd==null&&!stories.isEmpty())odd=stories.get(cycle(stories.size(),17));
  if(odd!=null)featured.add(odd.note.id);
  if(depth>0&&total>1){
   if(used(deepest))deepest=otherDeep(depth);
   Row far=row(deepest);
   if(far!=null)feature("书架深处","folder",new Story("藏在第 "+depth+" 层。","藏得这么好，\n还是被我找到了。",far.cardTitle(),shortText(far.dir(),64)).scene("deep",far));
  }
  if(surprise==null){
   Row pick=null;
   for(long id:front)if(!used(id)){pick=row(id);break;}
   if(pick!=null)featured.add(pick.id);
   surprise=pick!=null?new Story("书页间的偶遇","从书架上抽到了一篇。",pick.cardTitle(),excerpt(pick)).scene("book",pick):
    new Story("小小的书架","先给下一本留个空位。","","");
  }
  if(odd!=null)extras.add(new Extra("书架里的小怪书","surprise",odd));
  else if(shortest>0&&longest>=shortest+3&&!used(longId)){
   Row r=row(longId);
   if(r!=null)feature("书架里的小怪书","surprise",new Story("最长的文件名，\n有 "+longest+" 个字。","书脊差点写不下了。",r.cardTitle(),"").scene("book",r));
  }
  if(heart!=0){
   collect(hearts,"i.liked=1 ORDER BY i.mtime DESC,i.id",heart);
   Row r=hearts.get(0);featured.add(r.id);
   extras.add(new Extra("心形书签","asleep",new Story("有 "+liked+" 篇笔记，\n还亮着小红心。",liked==1?"这一篇，还记得吗？":"翻到喜欢的那页，\n留一颗心。",r.cardTitle(),"").scene("heart",r)));
  }
  if(savedCount>0){
   collect(spread,"i.saved>=? AND i.saved<? ORDER BY i.saved,i.id",kept,""+start,""+end);
   Row r=spread.get(0);featured.add(r.id);
   Story savedStory=new Story("这一年收藏的笔记，\n还有 "+savedCount+" 篇。","最早收进本地收藏的，\n是这一篇。",r.cardTitle(),DATE.format(day(oldest))+"  ·  本地收藏").scene("saved",r);
   if(letter.effect.equals("saved"))letter=savedStory;
   else extras.add(new Extra("收藏夹","lamp",savedStory));
  }
  if(illustrated>0&&!used(picture)){
   Row r=row(picture);
   if(r!=null)feature("相册一角","surprise",new Story("有 "+illustrated+" 篇笔记，\n封面上有图。","从现在的书架上挑一张。",r.cardTitle(),"").scene("book",r));
  }
  if(longest>=shortest+3&&!used(shortId)){
   Row r=row(shortId);
   if(r!=null)feature("短短的名字","galaxy",new Story("最短的文件名，\n有 "+shortest+" 个字。","短短几个字，装下一整页。",r.cardTitle(),"").scene("book",r));
  }
  // The reader can expand the grid beyond nine. Keep aggregates after featured books.
  extras.sort(Comparator.comparingInt(e->{
   switch(e.story.effect){
    case "shelf":return 0;
    case "deep":return 1;
    case "heart":case "saved":return 3;
    default:return e.story.note==null?4:e.label.equals("书架里的小怪书")?2:5;
   }
  }));
  // Five extras plus opening, surprise, letter and closing. Sparse vaults
  // get real inventory facts instead of invented activity or duplicate files.
  if(extras.size()<5)extra("书架的格子","folder",folderCount==0?"都在第一格。":folderCount+" 个文件夹。",folderCount==0?"打开书架，伸手就够到了。":"翻过一格，又是一格。","","");
  if(extras.size()<5)extra("书页与画布","surprise",(total-boards)+" 篇文字笔记，\n"+boards+" 张白板。",boards==0?"这一架，都装着文字。":"有些想法，得摊开来看。","","");
  if(extras.size()<5)extra("书脊上的字","lamp","最长的名字，\n有 "+longest+" 个字。","书脊给它留了位置。","","");
  if(extras.size()<5)extra("书架的空位","folder","这一格还放得下\n"+(layers()*columns()-total)+" 本。","下一本，会是什么呢？","","");
  register(surprise.note);register(letter.note);register(nightNote);
  for(Extra e:extras)register(e.story.note);
  for(List<Row> group:Arrays.asList(spread,hearts))for(int j=0;j<group.size();j++){
   Row r=covers.get(register(group.get(j)));
   r.cover=null;r.coverSeed=seed;group.set(j,r);
  }
  store.loadCovers(covers);
  check();
 }
 void collect(List<Row> group,String clause,long first,String...args){
  Row lead=row(first);
  if(lead==null)throw new IllegalStateException();
  group.add(lead);
  try(Cursor c=query("SELECT i.id FROM item i WHERE "+VALID+" AND "+clause,args)){
   while(group.size()<3&&c.moveToNext()){
    long key=c.getLong(0);if(key==first||!eligible(key))continue;
    Row entry=row(key);if(entry!=null)group.add(entry);
   }
  }
 }
 long otherDeep(int depth){
  try(Cursor c=query("SELECT i.id FROM "+BOOKS+" WHERE length(path)-length(replace(path,'/',''))=?+0 ORDER BY i.id",""+depth)){
   while(c.moveToNext()){check();long id=c.getLong(0);if(eligible(id)&&!used(id))return id;}
  }
  return 0;
 }
 long kept,nightFile;
 String raw(Row r,int limit){
  check();if(r==null||r.board())return "";
  try{return store.raw(r.doc,limit);}catch(Exception unavailable){return "";}
 }
 String excerpt(Row r){
  return excerpt(r,raw(r,8192));
 }
 String excerpt(Row r,String raw){
  if(raw.isEmpty()||Notes.withoutBOM(raw).startsWith("---")&&Notes.front(raw).isEmpty())return "";
  String body=Notes.body(raw);
  String sample=Notes.excerptsBody(body,new Random(score(r.id)),vault==null?null:vault.templates);
  for(String line:sample.split("\n")){
   String value=shortText(line,62);
   if(value.length()>2&&!value.equals(r.cardTitle())&&body.contains(value.replaceFirst("…$","")))return value;
  }
  return "";
 }
 void structures(long id){
  Row r=row(id);if(r==null)return;
  String raw=raw(r,131072);if(raw.isEmpty()||Notes.withoutBOM(raw).startsWith("---")&&Notes.front(raw).isEmpty())return;
  String body=Notes.body(raw).trim();
  ArrayList<String> names=new ArrayList<>();
  if(Notes.album(body,names)){
   photoNames.clear();photoNote=r;
   for(String path:names)if(!path.equals(r.cover)&&photoNames.size()<2)photoNames.add(path);
   stories.add(new Story("好多图","翻着翻着，\n像翻开了一本相册。",r.cardTitle(),"").scene("photos",r));return;
  }
  if(raw.length()>=131072)return;
  Notes.CoverSource src=new Notes.CoverSource();int levels=0,links=0,tasks=0,lines=0;
  for(String line:body.split("\n")){
   String t=src.line(line,null);
   if(t.isEmpty())continue;
   lines++;int d=0;while(d<t.length()&&t.charAt(d)=='#')d++;
   if(d>=1&&d<=6&&t.length()>d+1&&t.charAt(d)==' ')levels|=1<<d;
   if(t.startsWith("- [ ] ")||t.startsWith("* [ ] "))tasks++;
   for(int pos=0;(pos=t.indexOf("[[",pos))>=0;){
    int stop=t.indexOf("]]",pos+2);if(stop<0)break;
    if((pos==0||t.charAt(pos-1)!='!')&&stop>pos+2)links++;pos=stop+2;
   }
  }
  String title=r.cardTitle(),head,main;
  if(levels==126){head="六级标题，\n在同一页集合。";main="从 H1 到 H6，\n一个也没落下。";}
  else if(links>=6){head="这一页有 "+links+" 扇门。";main="每一个双链，\n都通向另一页。";}
  else if(tasks>=6){head=tasks+" 个小方框。";main="排排坐，等着打勾。";}
  else if(body.length()<=200&&body.matches("[^\\r\\n<>#\\[\\]{}:*_=]+")&&!title.matches("[0-9_-]+")
     &&title.codePointCount(0,title.length())>=body.codePointCount(0,body.length())+5){
    head="标题先说完了。";main="它的文件名，\n比正文还长。";
  }else if(lines==1&&body.length()<100&&!Notes.plain(body).isEmpty()){
   head="只有一行。";main="薄薄的一页，\n也有自己的位置。";
  }else return;
  stories.add(new Story(head,main,title,excerpt(r,raw)).scene("book",r));
 }
 void tags(){
  int tagged=0,stickers=0;
  long prev=-1,chosen=0;List<String> group=new ArrayList<>();String best="";
  try(Cursor c=query("SELECT t.note,t.tag FROM note_tag t JOIN item i ON i.id=t.note WHERE "+VALID+" ORDER BY t.note,t.tag")){
   while(c.moveToNext()){
    check();long id=c.getLong(0);if(!eligible(id))continue;
    if(id!=prev){group.clear();prev=id;tagged++;}
    stickers++;
    if(group.size()==3)continue;
    String tag=c.getString(1);if(tag==null||tag.isEmpty()||tag.length()>22)continue;
    boolean related=false;String key=tag.toLowerCase(Locale.ROOT);
    for(String old:group){
     String other=old.toLowerCase(Locale.ROOT);
     if(key.startsWith(other+"/")||other.startsWith(key+"/")||other.equals(key)){related=true;break;}
    }
    if(related)continue;
    group.add(tag);
    if(group.size()==3&&!used(id)&&(chosen==0||score(id)<score(chosen))){
     chosen=id;best="#"+String.join("   #",group);
    }
   }
  }
  if(tagged>1)extra("标签集市","moon","贴上标签的笔记，\n有 "+tagged+" 篇。","现在书架上，一共贴着 "+stickers+" 枚标签。\n同一个标签贴在两篇笔记上，就算两枚。","","");
  Row r=row(chosen);
  if(r!=null)surprise=new Story("原来如此。",best,r.cardTitle(),excerpt(r)).scene("tags",r);
 }
 static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("uuuu.MM.dd",Locale.ROOT);
 void annotations(){
  long best=0,note=0,at=0,old=0,prior=0,prevId=0,prevTime=0,prevCid=0,oldCid=0;
  String quote="",before="";
  long commentNight=0,commentId=0,lastAnnotated=0;
  BitSet days=new BitSet(367);int notes=0;
  try(Cursor c=query("SELECT a.note,a.created,a.cid FROM annotation a JOIN item i ON i.id=a.note WHERE "+VALID+
      " AND a.created>0 AND a.created<? AND trim(a.body)<>'' ORDER BY a.note,a.created,a.cid",""+end)){
   while(c.moveToNext()){
    check();long id=c.getLong(0),t=c.getLong(1),cid=c.getLong(2);if(!eligible(id))continue;
    if(inYear(t)){
     comments++;
     if(id!=lastAnnotated){notes++;lastAnnotated=id;}
     days.set(day(t).getDayOfYear());
     if(laterNight(t,commentNight)){commentNight=t;commentId=id;}
     long gap=prevId==id?ChronoUnit.DAYS.between(day(prevTime),day(t)):0;
     if(note==0||gap>best||gap==best&&score(cid)<score(prior)){
      best=gap;note=id;at=t;prior=cid;old=prevId==id?prevTime:0;oldCid=old==0?0:prevCid;
     }
    }
    prevId=id;prevTime=t;prevCid=cid;
   }
  }
  if(comments>=2)extra("页边纸条","asleep","有 "+days.cardinality()+" 天，\n页边冒出了小纸条。","这一年还留着 "+comments+" 条批注，\n散落在 "+notes+" 篇笔记里。","","");
  nightComment=commentNight>0;
  long marked=0;
  try(Cursor c=query("SELECT i.id FROM annual_night n JOIN item i ON n.note=i.id WHERE "+VALID+" AND n.year=?",""+year)){
   if(c.moveToFirst()&&eligible(c.getLong(0)))marked=c.getLong(0);
  }
  nightChange=marked!=0;
  // Old confirmed handoffs have no timestamp. They cannot outrank dated
  // files. Annotation times are a separate fallback, never file edits.
  if(nightFile!=0){
   nightNote=row(nightFile);nightSource=nightFile<0?"白板最后修改":"文件最后修改";
  }else if(marked!=0){
   nightNote=row(marked);nightSource="夜间改动 · 未记录时刻";
  }else if(nightComment){
   nightNote=row(commentId);nightTime=commentNight;nightSource="夜间批注";
  }
  Row r=row(note);
  if(r==null){
   Row saved=row(kept);
   if(saved!=null)letter=new Story("夹在书架里的那一页","没有找到这一年的批注。\n倒是这篇收藏，一直留到了现在。",saved.cardTitle(),"").scene("saved",saved);
   return;
  }
  try(Cursor c=query("SELECT created,substr(body,1,128),cid FROM annotation WHERE note=? AND cid IN (?,?)",""+note,""+prior,""+oldCid)){
   while(c.moveToNext()){
    if(c.getLong(2)==prior&&c.getLong(0)==at)quote=shortText(c.getString(1),52);
    else if(c.getLong(0)==old&&before.isEmpty())before=shortText(c.getString(1),52);
   }
  }
  if(quote.isEmpty())return;
  String label="页边留下了 "+comments+" 条批注。";
  String pair=DATE.format(day(at))+"  ·  批注\n"+quote;
  if(best>0&&!before.isEmpty()){
   letter=new Story("隔了 "+best+" 天，\n这一页又有了下文。",label,r.cardTitle(),DATE.format(day(old))+"  ·  批注\n"+before+"\n\n"+pair);
  }else{
   String raw=raw(r,8192),prefix="";LocalDate born=birthday(raw);
   if(born!=null&&born.isBefore(day(at))&&r.mtime>0&&r.mtime<=now&&!born.isAfter(day(r.mtime))){
    long gap=ChronoUnit.DAYS.between(born,day(at));
    if(gap>=365)prefix="按创建属性里的日期，隔了 "+gap+" 天，\n这一页多了一句批注。";
   }
   String passage=excerpt(r,raw);
   letter=new Story(label,prefix.isEmpty()?"其中一张纸条，夹在了这里。":prefix,r.cardTitle(),
      (passage.isEmpty()?"":"当前正文\n"+passage+"\n\n")+pair);
  }
  letter.note=r;
 }
 static LocalDate birthday(String raw){
  int stamp=Notes.birth(raw);
  return stamp==0?null:LocalDate.of(stamp/10000,stamp/100%100,stamp%100);
 }
}
