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
  String s=Style.choose(Notes.coverText(raw),"",0).replace((char)0x2028,(char)10);
  if(s.contains("{{")||s.contains("<%"))return;
  String key=fingerprint(s);if(!key.isEmpty())opts.merge(key,s,(a,b)->a.length()>=b.length()?a:b);
 }
 static Map<String,String> candidates(Row row){return candidates(row,null);}
 static Map<String,String> candidates(Row row,Notes.Templates rules){
  Map<String,String> opts=new LinkedHashMap<>();
  if(row.samples!=null)for(String line:row.samples.split("\n")){
   if(rules!=null)line=rules.strip(line);
   line=Notes.coverText(line);
   if(line.isEmpty())continue;
   if(line.indexOf(0x2028)>=0){add(opts,line);continue;}
   int colon=line.indexOf('：');
   if(colon<0)colon=line.indexOf(": ");
   if(colon>=3&&colon<=16&&line.length()-colon>4)add(opts,line.substring(colon+1));
   add(opts,line);
   Matcher m=ANSWER.matcher(line);if(m.find())add(opts,line.substring(m.end()));
   // Parenthetical options after a template question are not a standalone answer.
   for(String part:SPLIT.split(line))if(part.length()>=5&&!part.startsWith("（")&&!part.startsWith("("))add(opts,part);
  }
  // Flattened summaries lose Markdown fences and field boundaries. Never append
  // them to a valid parsed excerpt.
  String file=Notes.title(null,row.path);
  opts.values().removeIf(t->t.equalsIgnoreCase(file)||t.equalsIgnoreCase(file+".md"));
  // Recover a short answer lost by the previous sampler. Only use a bounded, plain
  // legacy summary with a known field prefix. Do not promote arbitrary summaries.
  if(opts.isEmpty()&&row.summary!=null&&row.summary.length()<160){
   String raw=row.summary.trim(),tail=Notes.coverText(raw);
   if(Notes.LABEL_RUN.matcher(raw).find()&&!tail.equals(raw)&&!tail.equalsIgnoreCase(file)&&!tail.equalsIgnoreCase(file+".md")
      &&!raw.contains("%%")&&!raw.contains("~~~")&&!raw.contains("$$")&&!raw.contains("|")
      &&!raw.contains("<")&&!Notes.NOISE.matcher(tail).find())add(opts,Notes.cleanText(tail));
  }
  if(rules!=null&&!rules.fixed.isEmpty())opts.values().removeIf(t->rules.strip(t).isEmpty());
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
  Vault vault=store.vault;
  for(Row row:rows){
   Notes.Templates rules=vault==null||vault.isTemplate(row.path)?null:vault.templates;
   if(row.cover!=null)continue;
   if(row.lockedStyle!=null&&!row.manual)try{
    Style pinned=new Style(new org.json.JSONArray(row.lockedStyle));
    if(pinned.font>=0&&pinned.font<Covers.BUILTIN.length&&pinned.min>=1&&pinned.max>=pinned.min&&pinned.max<=18
       &&(!glyphs.probe(pinned).supports(row.excerpt)||!Notes.coverText(row.excerpt).equals(row.excerpt)
          ||rules!=null&&!rules.strip(row.excerpt).equals(row.excerpt)||row.excerpt.equalsIgnoreCase(Notes.title(null,row.path))))repairs.put(row,pinned);
   }catch(org.json.JSONException ignored){}
   boolean choose=row.lockedStyle==null||repairs.containsKey(row);
   Map<String,String> opts=choose?candidates(row,rules):Collections.singletonMap(fingerprint(row.excerpt),row.excerpt);
   all.put(row,opts);if(choose)fresh.addAll(opts.keySet());
   for(String key:opts.keySet())batch.merge(key,1,Integer::sum);
  }
  Set<Integer> common=store.repeated(fresh);
  for(Map.Entry<Row,Map<String,String>> entry:all.entrySet()){
   Row r=entry.getKey();Map<String,String> opts=entry.getValue();
   boolean repair=repairs.containsKey(r);
   String previous=r.excerpt;
   long k=Style.mix(r.id,repair||r.priorSeed>=0?r.coverSeed:seed);long best=Long.MIN_VALUE;
   Style style=repair?repairs.get(r):styles[(int)(k%styles.length)];
   CoverGlyphs.Probe font=r.lockedStyle==null||repair?glyphs.probe(style):null;
   int target=style.count(k);String filename=Notes.title(null,r.path);
   if(font!=null){
    if(!repair&&r.priorSeed<0)r.coverSeed=seed;
    r.excerpt=Notes.title(r.title,r.path);
    if(vault!=null&&vault.templates.fixed.contains(r.excerpt))r.excerpt=filename;
    if(r.title!=null&&!r.title.equals(Notes.title(null,r.path))&&!opts.isEmpty()&&opts.keySet().stream().allMatch(fp->batch.get(fp)>1||common.contains(fp.hashCode())))r.excerpt=Notes.title(null,r.path);
   }
   if(font!=null)for(Map.Entry<String,String> choice:opts.entrySet()){
    String key=choice.getKey(),t=choice.getValue();
    boolean repeated=batch.get(key)>1||seen.containsKey(key)||common.contains(key.hashCode());
    // Splitting at a question mark removes its option block. Test the original
    // sample too, so the bare prompt cannot return as a repeated short answer.
    if(repeated&&ANSWER.matcher(t).find()&&(t.contains("（")||t.contains("(")
       ||r.samples!=null&&(r.samples.contains(t+"（")||r.samples.contains(t+"("))))continue;
    int capacity=target*(style.bg>=7?7:8);
    if(t.indexOf(10)>=0){
     String[] lines=t.split("\n");t=String.join("\n",Arrays.copyOf(lines,Math.min(lines.length,target)));
    }
    long score=rank(t,capacity,k)-(repeated?1000:0);
    if(t.startsWith("（")||t.startsWith("("))score-=180;
    if(t.equalsIgnoreCase(filename)||t.equalsIgnoreCase(filename+".md"))continue;
    if(score>best&&font.supports(t)){best=score;r.excerpt=t;}
   }
   if(font!=null&&best==Long.MIN_VALUE&&!font.supports(r.excerpt)){
    r.excerpt=font.supports(filename)?filename:font.supports("笔记")?"笔记":font.supports("Note")?"Note":"";
   }
   if(repair&&!r.excerpt.isEmpty()&&!r.excerpt.equals(previous)){
    store.db.execSQL("UPDATE note_cover SET excerpt=? WHERE note=? AND manual=0 AND style=? AND excerpt=? AND seed=?",
     new Object[]{r.excerpt,r.id,r.lockedStyle,previous,r.coverSeed});
   }
   String chosen=fingerprint(r.excerpt);window.addLast(Collections.singleton(chosen));
   seen.merge(chosen,1,Integer::sum);
   if(window.size()>120)for(String key:window.removeFirst())if(seen.merge(key,-1,Integer::sum)==0)seen.remove(key);
  }
 }
}
