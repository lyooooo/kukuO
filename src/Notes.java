package app.weizhuang.biji;
import java.util.*;
import java.util.regex.*;

class Notes {
 static final Pattern IMG=Pattern.compile("!\\[\\[([^|#\\]]+)(?:[^\\]]*)\\]\\]|!\\[[^\\]]*\\]\\(((?:[^()\\n]++|\\([^()\\n]*\\))+)\\)");
 static final Pattern LINK=Pattern.compile("(?<!!)\\[\\[([^|#\\]]+)(?:[^\\]]*)\\]\\]");
 static final Pattern INVISIBLE=Pattern.compile("[\\p{Z}\\s\\p{Cf}\\p{Cc}#*_~\u2800]+");
 static String title(String heading,String path){
  if(heading!=null&&!INVISIBLE.matcher(heading).replaceAll("").isEmpty())return heading.trim();
  String name=path==null?"":path.substring(path.lastIndexOf('/')+1).replaceFirst("(?i)\\.md$","").trim();
  return name.replaceAll("[\\p{Z}\\s\\p{Cf}\\p{Cc}\u2800]+","").isEmpty()?"未命名笔记":name;
 }
 static final Pattern HEAD=Pattern.compile("(?m)^# +(.+)$");
 static final Pattern FRONT=Pattern.compile("\\A\\uFEFF?---[ \\t]*\\r?\\n(.*?)^(?:---|\\.\\.\\.)[ \\t]*(?:\\r?\\n|\\z)",Pattern.MULTILINE|Pattern.DOTALL);
 static String front(String s){
  Matcher m=FRONT.matcher(s);return m.find()?m.group(1):"";
 }
 static String body(String s){
  Matcher m=FRONT.matcher(s);return (m.find()?s.substring(m.end()):s).trim();
 }
 static final Pattern MARKS=Pattern.compile("[*#_>\u0060\\[\\]]");
 static final Pattern GAP=Pattern.compile("\\s+");
 static final Pattern BULLET=Pattern.compile("^[\\s+~=-]+");
 static String plain(String s){
  return GAP.matcher(MARKS.matcher(IMG.matcher(s).replaceAll("")).replaceAll("")).replaceAll(" ").trim();
 }
 static String cut(String s,int n){return s.length()>n?s.substring(0,n>0&&Character.isHighSurrogate(s.charAt(n-1))?n-1:n):s;}
 static List<String> images(String s){
  ArrayList<String> a=new ArrayList<>();
  Matcher m=IMG.matcher(s);
  while(a.size()<24 && m.find()){
   String p=(m.group(1)==null?m.group(2):m.group(1)).trim();
   p=p.replaceFirst("\\s+[\"'][^\"']*[\"']\\s*$","").replaceAll("^<|>$","").replaceFirst("[?#].*$","").trim();
   if(p.toLowerCase(Locale.ROOT).matches(".+\\.(png|jpe?g|webp|gif|bmp|heic)")&&!p.contains(":"))a.add(p);
  }
  return a;
 }
 static String resolve(String dir,String name){
  if(name.contains(":"))return null;
  ArrayList<String> path=new ArrayList<>();
  for(String p:((name.startsWith("/")?"":dir+"/")+name).split("/")){
   if(p.equals("")||p.equals("."))continue;
   if(p.equals("..")){if(path.isEmpty())return null;path.remove(path.size()-1);}
   else path.add(p);
  }
  return String.join("/",path);
 }
 // Only explicitly named creation properties qualify. A generic "date" can be an event.
 static String creationDate(String raw){
  String[] lines=raw.replaceFirst("^\\uFEFF","").split("\\r?\\n",512);
  if(!lines[0].trim().equals("---"))return "";
  Pattern field=Pattern.compile("(?i)^(?:created(?:[ _-]?(?:at|date|time))?|creation[ _-]?(?:date|time)|date[ _-]?created|ctime|创建日期|创建时间|创建于|创建)\\s*[:：]\\s*(.*)");
  Pattern date=Pattern.compile("^[\\[\"' ]*(\\d{4})[-./年](\\d{1,2})[-./月](\\d{1,2})(?:日|[T \"'\\]]|$)");
  for(int i=1;i<lines.length;i++){
   if(lines[i].trim().equals("---")||lines[i].trim().equals("..."))break;
   Matcher f=field.matcher(lines[i]);if(!f.matches())continue;
   Matcher m=date.matcher(f.group(1));if(!m.find())continue;
   try{
    java.time.LocalDate d=java.time.LocalDate.of(Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)));
    return d.format(java.time.format.DateTimeFormatter.ofPattern("yyyy.MM.dd",Locale.ROOT));
   }catch(java.time.DateTimeException ignored){}
  }
  return "";
 }
 static String timestamp(Date now){return new java.text.SimpleDateFormat("yyyyMMddHHmmssSSS",Locale.ROOT).format(now);}
 static String quick(String template,String vault,String stamp){
  return template.replace("{vault}",vault).replace("{time}",stamp);
 }
 static int hex(String value,int fallback){
  if(!value.matches("#([a-fA-F0-9]{3}|[a-fA-F0-9]{6})"))return fallback;
  String v=value.substring(1);
  if(v.length()==3)v=v.replaceAll("(.)","$1$1");
  return 0xff000000|Integer.parseInt(v,16);
 }
 static final Pattern TAG=Pattern.compile("(?<![\\p{L}\\p{N}_/#\\\\])#([\\p{L}\\p{N}\\p{M}_/-]+)");
 static final Pattern FIELD=Pattern.compile("(?i)^tags?\\s*:\\s*(.*)$");
 static final Pattern VALID=Pattern.compile("[\\p{L}\\p{N}\\p{M}_/-]{1,128}");
 static void tag(Set<String> out,String t){
  String name=t.trim().replaceAll("^[\"'#]+|[\"']+$","").toLowerCase(Locale.ROOT);
  if(VALID.matcher(name).matches()&&!name.matches("[0-9]+")&&!name.startsWith("/")&&!name.endsWith("/"))out.add(name);
 }
 static Set<String> tags(String raw){
  Set<String> out=new TreeSet<>();
  String[] lines=raw.replaceFirst("^\\uFEFF","").split("\n");
  boolean yaml=lines.length>0&&lines[0].trim().equals("---"),list=false,comment=false;
  String fence=null;
  for(int j=yaml?1:0;j<lines.length;j++){
   String line=lines[j],t=line.trim();
   if(yaml){
    if(t.equals("---")||t.equals("...")){yaml=false;continue;}
    Matcher m=FIELD.matcher(line);
    if(m.matches()){
     list=true;
     for(String v:m.group(1).replace("[","").replace("]","").split("[,\\s]+"))tag(out,v);
    }else if(list&&t.startsWith("- "))tag(out,t.substring(2));
    else if(!t.isEmpty()&&!t.startsWith("#"))list=false;
    continue;
   }
   if(fence!=null){if(t.startsWith(fence))fence=null;continue;}
   if(t.startsWith("\u0060\u0060\u0060")||t.startsWith("~~~")){fence=t.substring(0,3);continue;}
   if(t.contains("%%")||comment){
    StringBuilder keep=new StringBuilder();int start=0,end;
    while((end=t.indexOf("%%",start))>=0){if(!comment)keep.append(t,start,end);comment=!comment;start=end+2;}
    if(!comment)keep.append(t.substring(start));t=keep.toString();
   }
   if(!t.contains("#"))continue;
   Matcher m=TAG.matcher(t.replaceAll("\u0060[^\u0060]*\u0060|\\[\\[[^\\]]+\\]\\]|\\]\\([^)]*\\)"," "));
   while(m.find())tag(out,m.group(1));
  }
  return out;
 }
 static final Pattern CODE=Pattern.compile("\u0060+[^\u0060]*\u0060+");
 static final Pattern WEB=Pattern.compile("(?i)https?://\\S+|www\\.\\S+");
 static final Pattern WIKI=Pattern.compile("\\[\\[([^#|\\]]+)(?:#[^|\\]]*)?(?:\\|([^\\]]+))?\\]\\]");
 static final Pattern MDLINK=Pattern.compile("\\[([^\\]]+)\\]\\([^)]*\\)");
 static final Pattern HEADING=Pattern.compile("^#{1,6}(?:\\s|$)");
 static final Pattern PREFIX=Pattern.compile("^(?:>\\s*)*(?:\\[![^\\]]+\\][+-]?\\s*)?(?:(?:[-*+] |\\d+[.)] )\\s*)?");
 static final Pattern SENTENCE=Pattern.compile("[。！？!?]+[”’」』】）)]*|\\.(?=\\s|$)");
 static final Pattern NOISE=Pattern.compile("(?i)^(?:[-*+]\\s+)?(?:\\[[ xX-]\\]|(?:tags?|author|date|source|created|updated|title|url)\\s*[:：]|.{1,24}::|(?:来源|链接|创建时间|更新时间|作者)[:：])");
 static String cleanText(String t){
  t=PREFIX.matcher(t).replaceFirst("");
  t=IMG.matcher(t).replaceAll("");
  Matcher m=WIKI.matcher(t);StringBuffer out=new StringBuffer();
  while(m.find()){
   String label=m.group(2)==null?m.group(1).substring(m.group(1).lastIndexOf('/')+1):m.group(2);
   m.appendReplacement(out,Matcher.quoteReplacement(label));
  }
  m.appendTail(out);
  t=MDLINK.matcher(out).replaceAll("$1");
  t=WEB.matcher(CODE.matcher(t).replaceAll(" ")).replaceAll(" ");
  t=TAG.matcher(t).replaceAll(" ");
  t=GAP.matcher(t.replace("**","").replace("~~","").replace("==","").replace("__","")).replaceAll(" ").trim();
  return t;
 }
 static final Pattern DATE=Pattern.compile("\\d{4}[-./年]\\d{1,2}[-./月]\\d{1,2}日?");
 static String fingerprint(String s){
  String t=DATE.matcher(s).replaceAll("");StringBuilder out=new StringBuilder();
  for(int i=0;i<t.length()&&out.length()<13;i++){
   char ch=t.charAt(i);
   if(Character.isLetterOrDigit(ch))out.append(Character.toLowerCase(ch));
  }
  return out.toString();
 }
 static final Pattern ITEM=Pattern.compile("^(?:>\\s*)*([-*+]|[0-9]+[.)、]|[•·])\\s+(?:\\[([ xX-])\\]\\s*)?(.+)$");
 static String listItem(String t){
  Matcher m=ITEM.matcher(t);if(!m.matches())return null;
  String body=cleanText(m.group(3));if(body.isEmpty())return "";
  return (m.group(2)!=null?("x".equalsIgnoreCase(m.group(2))?"☑ ":"☐ "):Character.isDigit(m.group(1).charAt(0))?m.group(1)+" ":"• ")+body;
 }
 static class Pool {
  String[] pick=new String[10];double[] score=new double[10];Random random;
  String fallback="";
  Pool(Random r){random=r;}
  void offer(String text,boolean complete){
   text=text.trim();
   int n=text.length();if(n<4)return;
   int letters=0;
   for(int i=0;i<n;i++)if(Character.isLetter(text.charAt(i)))letters++;
   if(letters<3||letters*3<n)return;
   if(n<10){if(fallback.length()<n)fallback=text;return;}
   int min=0;
   for(int j=0;j<pick.length;j++){
    if(text.equals(pick[j]))return;
    if(score[j]<score[min])min=j;
   }
   double weight=(complete?3:1)*(n>=15&&n<=58?3:1);
   double value=Math.pow(random.nextDouble(),1.0/weight);
   if(value>score[min]){pick[min]=text;score[min]=value;}
  }
  String result(){
   List<String> list=new ArrayList<>();for(String p:pick)if(p!=null)list.add(p);
   if(list.isEmpty())return fallback;
   if(!fallback.isEmpty()&&list.size()<pick.length)list.add(fallback);
   return String.join("\n",list);
  }
  void paragraph(String text){
   Matcher m=SENTENCE.matcher(text);int start=0,group=0;
   while(m.find()){
    int end=m.end();
    if(end-start<=100)offer(text.substring(start,end),true);else longPart(text,start,end);
    if(end-group>=18){
     if(group!=start&&end-group<=78)offer(text.substring(group,end),true);
     group=end;
    }
    start=end;
   }
   if(text.length()>start)longPart(text,start,text.length());
  }
  void longPart(String t,int start,int end){
   while(start<end){
    int stop=Math.min(end,start+150);
    if(stop<end){
     for(int j=stop;j>start+24;j--)if("，；、,:; ".indexOf(t.charAt(j-1))>=0){stop=j;break;}
     if(Character.isLowSurrogate(t.charAt(stop)))stop--;
    }
    offer(t.substring(start,stop),false);start=stop;
   }
  }
 }
 static String excerpts(String raw,Random rand){
  Pool pool=new Pool(rand);String fence=null;boolean comment=false;
  StringBuilder paragraph=new StringBuilder(),items=new StringBuilder();int itemCount=0;
  for(String l:body(raw).split("\n")){
   String t=l.trim();
   if(fence!=null){if(t.startsWith(fence))fence=null;continue;}
   if(t.startsWith("\u0060\u0060\u0060")||t.startsWith("~~~")||t.equals("$$")){
    fence=t.equals("$$")?t:t.substring(0,3);t="";
   }
   if(t.contains("%%")||comment){
    StringBuilder keep=new StringBuilder();int start=0,end;
    while((end=t.indexOf("%%",start))>=0){if(!comment)keep.append(t,start,end);comment=!comment;start=end+2;}
    if(!comment)keep.append(t.substring(start));t=keep.toString().trim();
   }
   String item=listItem(t);
   if(items.length()>0&&(item==null||items.length()+item.length()>178||itemCount>=18)){
    pool.offer(items.toString(),true);items.setLength(0);itemCount=0;
   }
   if(item!=null){
    if(paragraph.length()>0){pool.paragraph(paragraph.toString());paragraph.setLength(0);}
    if(!item.isEmpty()){
     if(items.length()>0)items.append((char)0x2028);
     items.append(cut(item,178));itemCount++;
    }
    continue;
   }
   boolean ignore=t.isEmpty()||HEADING.matcher(t).find()||t.startsWith("<")||t.startsWith("$$")||t.indexOf('|')!=t.lastIndexOf('|')||NOISE.matcher(t).find();
   String p=ignore?"":cleanText(t);
   if(p.isEmpty()||paragraph.length()>1000){
    if(paragraph.length()>0)pool.paragraph(paragraph.toString());
    paragraph.setLength(0);
   }
   if(!p.isEmpty()){
    if(paragraph.length()>0)paragraph.append(' ');
    paragraph.append(p);
    if(p.length()<=178)pool.offer(p,SENTENCE.matcher(p).find());
   }
  }
  if(paragraph.length()>0)pool.paragraph(paragraph.toString());
  if(items.length()>0)pool.offer(items.toString(),true);
  return pool.result();
 }
}
