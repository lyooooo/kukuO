package app.weizhuang.biji;
import java.util.*;
import java.util.regex.*;
import static app.weizhuang.biji.Store.Row;

// One per feed. Work only with previously indexed text, off the UI thread.
final class ExcerptPicker {
 static final Pattern ANSWER=Pattern.compile("[?？]\\s*(?:[（(][^()（）]{0,80}[）)]\\s*)?(?:[：:]\\s*)?");
 static final Pattern SPLIT=Pattern.compile("(?<=[。！？!?；;])\\s*");
 final ArrayDeque<Set<String>> window=new ArrayDeque<>();
 final Map<String,Integer> seen=new HashMap<>();
 static String fingerprint(String s){return Notes.fingerprint(s);}
 static void add(Map<String,String> opts,String raw){
  String s=Style.choose(raw,"",0).replace((char)0x2028,(char)10);
  if(s.startsWith("（")||s.startsWith("(")||s.contains("{{")||s.contains("<%"))return;
  String key=fingerprint(s);if(key.length()>=3)opts.merge(key,s,(a,b)->a.length()>=b.length()?a:b);
 }
 static Map<String,String> candidates(Row row){
  Map<String,String> opts=new LinkedHashMap<>();
  if(row.samples!=null)for(String line:row.samples.split("\n")){
   if(line.indexOf(0x2028)>=0){add(opts,line);continue;}
   int colon=line.indexOf('：');
   if(colon<0)colon=line.indexOf(": ");
   if(colon>=3&&colon<=16&&line.length()-colon>4)add(opts,line.substring(colon+1));
   add(opts,line);
   Matcher m=ANSWER.matcher(line);if(m.find())add(opts,line.substring(m.end()));
   for(String part:SPLIT.split(line))if(part.length()>=5)add(opts,part);
  }
  if(row.samples!=null&&row.summary!=null&&row.summary.length()>=40&&!row.summary.contains("%%")&&!row.summary.contains("|")&&!row.summary.contains("~~~")&&!row.summary.contains("$$")&&!Notes.NOISE.matcher(row.summary).find()){
   String longer=Notes.cleanText(row.summary);
   if(opts.containsKey(fingerprint(longer))&&!ANSWER.matcher(longer).find()&&row.samples.indexOf(0x2028)<0&&longer.length()<=100)add(opts,longer);
  }
  return opts;
 }
 static final Pattern PERSONAL=Pattern.compile("我|觉得|发现|希望|记得|喜欢|今天|终于|突然|原来");
 static final Pattern END=Pattern.compile("[。！？.!?…][”’」』】）)]*$");
 static long rank(String t,int capacity,long seed){
  int units=0;
  for(int i=0;i<t.length();i++)units+=t.charAt(i)<128?1:2;
  int n=units/2;
  long score=Style.mix(seed,t.hashCode())%22;
  score+=Math.min(100,n*110/capacity);
  if(n>capacity)score-=Math.min(110,(n-capacity)*100/capacity);
  if(END.matcher(t).find())score+=35;
  if(PERSONAL.matcher(t).find())score+=24;
  if(ANSWER.matcher(t).find())score-=100;
  if(t.indexOf('：')>0)score-=36;
  if(t.indexOf(10)>=0)score+=40;
  return score;
 }
 void select(Store store,List<Row> rows,long seed,Style[] styles,CoverGlyphs glyphs){
  Map<Row,Map<String,String>> all=new LinkedHashMap<>();
  Map<String,Integer> batch=new HashMap<>();
  Map<Row,Style> repairs=new HashMap<>();
  Set<String> fresh=new HashSet<>();
  for(Row row:rows){
   if(row.cover!=null)continue;
   if(row.lockedStyle!=null&&!row.manual)try{
    Style pinned=new Style(new org.json.JSONArray(row.lockedStyle));
    if(pinned.font>=0&&pinned.font<Covers.BUILTIN.length&&pinned.min>=1&&pinned.max>=pinned.min&&pinned.max<=18
       &&!glyphs.probe(pinned).supports(row.excerpt))repairs.put(row,pinned);
   }catch(org.json.JSONException ignored){}
   boolean choose=row.lockedStyle==null||repairs.containsKey(row);
   Map<String,String> opts=choose?candidates(row):Collections.singletonMap(fingerprint(row.excerpt),row.excerpt);
   all.put(row,opts);if(choose)fresh.addAll(opts.keySet());
   for(String key:opts.keySet())batch.merge(key,1,Integer::sum);
  }
  Set<Integer> common=store.repeated(fresh);
  for(Map.Entry<Row,Map<String,String>> entry:all.entrySet()){
   Row r=entry.getKey();Map<String,String> opts=entry.getValue();
   boolean repair=repairs.containsKey(r);
   String previous=r.excerpt;
   long k=Style.mix(r.id,repair?r.coverSeed:seed);long best=Long.MIN_VALUE;
   Style style=repair?repairs.get(r):styles[(int)(k%styles.length)];
   CoverGlyphs.Probe font=r.lockedStyle==null||repair?glyphs.probe(style):null;
   int target=style.count(k);
   if(font!=null){
    if(!repair)r.coverSeed=seed;
    r.excerpt=Notes.title(r.title,r.path);
    if(r.title!=null&&!r.title.equals(Notes.title(null,r.path))&&!opts.isEmpty()&&opts.keySet().stream().allMatch(fp->batch.get(fp)>1||common.contains(fp.hashCode())))r.excerpt=Notes.title(null,r.path);
   }
   if(font!=null)for(Map.Entry<String,String> choice:opts.entrySet()){
    String key=choice.getKey(),t=choice.getValue();
    if(batch.get(key)>1||seen.containsKey(key)||common.contains(key.hashCode()))continue;
    int capacity=target*(style.bg>=7?7:8);
    if(t.indexOf(10)>=0){
     String[] lines=t.split("\n");t=String.join("\n",Arrays.copyOf(lines,Math.min(lines.length,target)));
    }
    long score=rank(t,capacity,k);
    if(score>best&&font.supports(t)){best=score;r.excerpt=t;}
   }
   if(font!=null&&best==Long.MIN_VALUE&&!font.supports(r.excerpt)){
    String file=Notes.title(null,r.path);
    r.excerpt=font.supports(file)?file:font.supports("笔记")?"笔记":font.supports("Note")?"Note":"";
   }
   if(repair&&!r.excerpt.isEmpty()){
    store.db.execSQL("UPDATE note_cover SET excerpt=? WHERE note=? AND manual=0 AND style=? AND excerpt=? AND seed=?",
     new Object[]{r.excerpt,r.id,r.lockedStyle,previous,r.coverSeed});
   }
   String chosen=fingerprint(r.excerpt);window.addLast(Collections.singleton(chosen));
   seen.merge(chosen,1,Integer::sum);
   if(window.size()>120)for(String key:window.removeFirst())if(seen.merge(key,-1,Integer::sum)==0)seen.remove(key);
  }
 }
}
