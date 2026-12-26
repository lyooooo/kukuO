package app.weizhuang.biji;
import android.database.*;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import org.json.*;
import java.util.*;
import java.util.regex.*;
import java.io.*;

class Vault {
 final Store s;
 String theme="",style="",accent="",css="";
 int font=17;
 boolean missing,bookmarksRead,configAbsent;
 final Set<String> files=new HashSet<>(),folders=new HashSet<>();
 Vault(Store s){this.s=s;}
 String child(String parent,String name)throws IOException{
  if(parent==null)return null;
  try(Cursor c=s.cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(s.tree,parent),
      new String[]{Document.COLUMN_DISPLAY_NAME,Document.COLUMN_DOCUMENT_ID},null,null,null)){
   if(c==null||c.getExtras().getBoolean(DocumentsContract.EXTRA_LOADING)||c.getExtras().containsKey(DocumentsContract.EXTRA_ERROR))throw new IOException();
   while(c.moveToNext())if(name.equals(c.getString(0)))return c.getString(1);
  }
  return null;
 }
 void parse(JSONArray a,int depth)throws JSONException{
  if(depth>32||a==null)return;
  for(int j=0;j<a.length();j++){
   JSONObject o=a.getJSONObject(j);
   String type=o.optString("type"),p=o.optString("path");
   if("group".equals(type))parse(o.optJSONArray("items"),depth+1);
   if(p.isEmpty())continue;
   if("file".equals(type))files.add(p);
   if("folder".equals(type))folders.add(p.replaceFirst("/+$",""));
  }
 }
 String readerCSS="",report="默认主题";
 void refresh(boolean force){
  String config;
  try{
   config=child(DocumentsContract.getTreeDocumentId(s.tree),".obsidian");
   if(config==null){configAbsent=true;missing=true;unavailable("无法读取 .obsidian");return;}
  }catch(Exception e){missing=true;unavailable("无法读取 .obsidian");return;}
  try{
   String bookmark=child(config,"bookmarks.json");
   if(bookmark!=null)parse(new JSONObject(s.read(bookmark,2097152)).getJSONArray("items"),0);
   Vault previous=s.vault;
   if(previous==null||!previous.bookmarksRead||!previous.files.equals(files)||!previous.folders.equals(folders)){
   s.db.beginTransactionNonExclusive();
   try{
    s.db.execSQL("DELETE FROM bookmark");
    for(String p:files)s.db.execSQL("INSERT OR IGNORE INTO bookmark VALUES(?,0)",new Object[]{p});
    for(String p:folders)s.db.execSQL("INSERT OR IGNORE INTO bookmark VALUES(?,1)",new Object[]{p});
    s.db.setTransactionSuccessful();
   }finally{s.db.endTransaction();}
   }
   bookmarksRead=true;
  }catch(Exception ignored){} // An incomplete bookmarks sync must not disable appearance.
  readTemplates(config,force);
  readAppearance(config,force);
 }
 // Per-vault, memory-only template cues. Never invoke Obsidian or plugin scripts.
 Notes.Templates templates=new Notes.Templates();
 final Set<String> templateDirs=new LinkedHashSet<>(),templateFiles=new LinkedHashSet<>();
 String templateStamp="";
 boolean isTemplate(String path){
  if(templateFiles.contains(path))return true;
  for(String dir:templateDirs)if(path.startsWith(dir+"/"))return true;
  return false;
 }
 void templatePath(String value,boolean folder){
  String path=value.trim().replace('\\','/').replaceAll("^/+|/+$","");
  if(path.isEmpty()||path.length()>512||path.split("/").length>20)return;
  for(String part:path.split("/"))if(part.isEmpty()||part.startsWith("."))return;
  if(folder)templateDirs.add(path);
  else templateFiles.add(path.toLowerCase(Locale.ROOT).endsWith(".md")?path:path+".md");
 }
 void setting(String dir,String name,String key,boolean folder){
  try{
   String doc=child(dir,name);if(doc==null)return;
   Object path=new JSONObject(s.raw(doc,65536)).opt(key);
   if(path instanceof String)templatePath((String)path,folder);
  }catch(Exception ignored){}
 }
 String resolve(String root,String path)throws IOException{
  String dir=root;
  for(String part:path.split("/")){dir=child(dir,part);if(dir==null)return null;}
  return dir;
 }
 void readTemplates(String config,boolean force){
  boolean core=true,daily=true;
  try{
   String doc=child(config,"core-plugins.json");
   if(doc!=null){
    String data=s.raw(doc,65536).trim();
    if(data.startsWith("{")){
     JSONObject enabled=new JSONObject(data);
     core=enabled.optBoolean("templates",true);daily=enabled.optBoolean("daily-notes",true);
    }else{
     JSONArray enabled=new JSONArray(data);core=daily=false;
     for(int i=0;i<enabled.length();i++){
      core|="templates".equals(enabled.optString(i));daily|="daily-notes".equals(enabled.optString(i));
     }
    }
   }
  }catch(Exception ignored){}
  if(core)setting(config,"templates.json","folder",true);
  if(daily)setting(config,"daily-notes.json","template",false);
  try{
   String doc=child(config,"community-plugins.json");
   JSONArray active=doc==null?new JSONArray():new JSONArray(s.raw(doc,65536));
   for(int i=0;i<active.length();i++)if("templater-obsidian".equals(active.optString(i)))
    setting(child(child(config,"plugins"),"templater-obsidian"),"data.json","templates_folder",true);
  }catch(Exception ignored){}
  if(templateFiles.isEmpty()&&templateDirs.isEmpty())return;
  String root=DocumentsContract.getTreeDocumentId(s.tree);
  Map<String,Asset> sources=new TreeMap<>();
  ArrayDeque<String> queue=new ArrayDeque<>(templateDirs);
  for(String file:templateFiles)try{
   int slash=file.lastIndexOf('/');
   String parent=slash<0?root:resolve(root,file.substring(0,slash));
   String doc=child(parent,file.substring(slash+1));
   if(doc!=null)try(Cursor c=s.cr.query(s.uri(doc),new String[]{Document.COLUMN_DISPLAY_NAME,Document.COLUMN_DOCUMENT_ID,Document.COLUMN_LAST_MODIFIED,Document.COLUMN_SIZE},null,null,null)){
    if(c!=null&&c.moveToFirst()&&doc.equals(c.getString(1)))sources.put(file,new Asset(c));
    else sources.put(file,new Asset(doc));
   }catch(Exception unavailable){sources.put(file,new Asset(doc));}
  }catch(Exception ignored){}
  Set<String> visited=new HashSet<>();
  String[] projection={Document.COLUMN_DISPLAY_NAME,Document.COLUMN_DOCUMENT_ID,Document.COLUMN_LAST_MODIFIED,Document.COLUMN_SIZE,Document.COLUMN_MIME_TYPE};
  int scanned=0;
  while(!queue.isEmpty()&&scanned++<24&&sources.size()<64){
   String dir=queue.remove();
   try{
    String id=resolve(root,dir);if(id==null||!visited.add(id))continue;
    try(Cursor c=s.cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(s.tree,id),projection,null,null,null)){
     while(c!=null&&c.moveToNext()&&sources.size()<64){
      String name=c.getString(0);if(name==null||name.startsWith(".")||name.contains("/"))continue;
      if(Document.MIME_TYPE_DIR.equals(c.getString(4))){if(queue.size()<24)queue.add(dir+"/"+name);}
      else if(name.toLowerCase(Locale.ROOT).endsWith(".md"))sources.put(dir+"/"+name,new Asset(c));
     }
    }
   }catch(Exception ignored){}
  }
  StringBuilder stamp=new StringBuilder();boolean reliable=true;
  for(Asset f:sources.values()){
   stamp.append(f.id).append(':').append(f.time).append(':').append(f.size).append('\n');
   reliable&=f.time>0&&f.size>=0;
  }
  templateStamp=stamp.toString();Vault old=s.vault;
  if(!force&&reliable&&old!=null&&templateStamp.equals(old.templateStamp)){templates=old.templates;return;}
  int remaining=262144;
  for(Asset f:sources.values()){
   if(remaining<=0)break;
   try{
    String raw=s.raw(f.id,Math.min(16384,remaining));remaining-=raw.length();templates.learn(raw);
   }catch(Exception ignored){templateStamp="";}
  }
 }
 static class Asset{
  String id;long time,size;
  Asset(String doc){id=doc;size=-1;}
  Asset(Cursor c){
   id=c.getString(1);
   int t=c.getColumnIndex(Document.COLUMN_LAST_MODIFIED),b=c.getColumnIndex(Document.COLUMN_SIZE);
   time=t<0?0:c.getLong(t);size=b<0||c.isNull(b)?-1:c.getLong(b);
  }
 }
 Map<String,Asset> assets(String dir)throws IOException{
  Map<String,Asset> map=new HashMap<>();
  if(dir==null)return map;
  String[] fields={Document.COLUMN_DISPLAY_NAME,Document.COLUMN_DOCUMENT_ID,Document.COLUMN_LAST_MODIFIED,Document.COLUMN_SIZE};
  try(Cursor c=s.cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(s.tree,dir),fields,null,null,null)){
   if(c==null||c.getExtras().getBoolean(DocumentsContract.EXTRA_LOADING)||c.getExtras().containsKey(DocumentsContract.EXTRA_ERROR))throw new IOException();
   while(c.moveToNext())map.put(c.getString(0),new Asset(c));
  }
  return map;
 }
 // Read only Style Settings data for an enabled plugin. Do not load plugin code.
 Asset styleSettings(String config){
  try{
   String enabled=child(config,"community-plugins.json");
   if(enabled==null)return null;
   JSONArray plugins=new JSONArray(s.raw(enabled,65536));
   for(int i=0;i<plugins.length();i++)if("obsidian-style-settings".equals(plugins.optString(i)))
    return assets(child(child(config,"plugins"),"obsidian-style-settings")).get("data.json");
  }catch(Exception ignored){}
  return null;
 }
 String classes="";
 static final Pattern SECTION=Pattern.compile("(?s)/\\*\\s*@settings\\b(.*?)\\*/");
 static final Pattern IDENT=Pattern.compile("(?m)^\\s*id:\\s*['\"]?([\\w-]+)");
 static final Pattern TOKEN=Pattern.compile("[a-zA-Z_][\\w-]{0,80}");
 String overrides(String sheet,JSONObject settings){
  Set<String> groups=new HashSet<>(),flags=new LinkedHashSet<>();
  Matcher sections=SECTION.matcher(sheet);
  while(sections.find()){
   Matcher id=IDENT.matcher(sections.group(1));
   if(id.find())groups.add(id.group(1));
  }
  StringBuilder out=new StringBuilder();
  for(Iterator<String> it=settings.keys();it.hasNext()&&out.length()<32768&&flags.size()<128;){
   String key=it.next();String[] parts=key.split("@@");
   if(parts.length!=2||!groups.contains(parts[0])||!TOKEN.matcher(parts[1]).matches())continue;
   String name=parts[1];Object value=settings.opt(key);
   if(value instanceof Boolean){
    if(Boolean.TRUE.equals(value)&&sheet.contains("."+name))flags.add(name);
    continue;
   }
   String val=String.valueOf(value);
   if(TOKEN.matcher(val).matches()&&sheet.contains("."+val))flags.add(val);
   String mode="";
   if(name.endsWith("-light")||name.endsWith("-dark")){
    int i=name.lastIndexOf('-');mode=".theme"+name.substring(i);name=name.substring(0,i);
   }
   if(val.length()<=128&&VALUE.matcher(val).matches()&&sheet.contains("--"+name))
    out.append("body").append(mode).append("{--").append(name).append(':').append(val).append(";}");
  }
  classes=String.join(" ",flags);
  return out.toString();
 }
 boolean cached;long savedAt;
 boolean restore(String signature,String status){
  try(Cursor c=s.db.rawQuery("SELECT stamp,profile,saved FROM appearance_cache WHERE id=1",null)){
   if(!c.moveToFirst()||signature!=null&&!signature.equals(c.getString(0)))return false;
   JSONObject data=new JSONObject(c.getString(1));
   style=data.getString("style");theme=data.getString("mode");accent=data.getString("accent");font=data.getInt("font");
   readerCSS=data.getString("rules");classes=data.optString("classes","");
   JSONObject colors=data.getJSONObject("colors");
   for(Iterator<String> it=colors.keys();it.hasNext();){String k=it.next();palette.put(k,colors.getInt(k));}
   savedAt=c.getLong(2);cached=true;report=data.getString("label")+" · "+status;
   return true;
  }catch(Exception e){return false;}
 }
 void unavailable(String why){
  if(!restore(null,why+"，使用上次保存"))report=why;
 }
 void readAppearance(String config,boolean force){
  try{
   String doc=child(config,"appearance.json");
   if(doc==null){unavailable("未找到外观配置");return;}
   JSONObject a=new JSONObject(s.raw(doc,262144));
   theme=a.optString("theme","system");style=a.optString("cssTheme","");accent=a.optString("accentColor","");
   font=Math.max(12,Math.min(28,a.optInt("baseFontSize",16)));
   List<Asset> list=new ArrayList<>();
   String label=style.isEmpty()?"默认主题":Notes.cut(style,24);
   if(!style.isEmpty()){
    if(!valid(style)){unavailable("主题名称无效");return;}
    Asset file=assets(child(child(config,"themes"),style)).get("theme.css");
    if(file==null){unavailable("未找到 "+label+" 的主题文件");return;}
    list.add(file);
   }
   JSONArray snippets=a.optJSONArray("enabledCssSnippets");
   boolean partial=false;
   if(snippets!=null&&snippets.length()>0){
    Map<String,Asset> map=assets(child(config,"snippets"));
    int loaded=0;
    for(int i=0;i<Math.min(24,snippets.length());i++){
     String name=snippets.optString(i);
     if(!valid(name))continue;
     Asset file=map.get(name.endsWith(".css")?name:name+".css");
     if(file!=null){list.add(file);loaded++;}
    }
    label+=" · 片段 "+loaded+"/"+snippets.length();
    partial=loaded!=snippets.length();
   }
   Asset custom=styleSettings(config);
   JSONArray stamp=new JSONArray().put(4).put(theme).put(style).put(accent).put(font);
   boolean reliable=true;
   if(custom!=null){
    stamp.put(custom.id).put(custom.time).put(custom.size);
    reliable=custom.time>0&&custom.size>=0;
   }
   for(Asset f:list){
    stamp.put(f.id).put(f.time).put(f.size);
    if(f.time<=0||f.size<0)reliable=false;
   }
   if(partial&&restore(null,"片段不完整，使用上次保存"))return;
   if(!force&&reliable&&restore(stamp.toString(),"本地缓存"))return;
   StringBuilder all=new StringBuilder();
   for(int i=0;i<list.size();i++){
    if(all.length()>=1572864){partial=true;break;}
    String part=s.raw(list.get(i).id,i==0&&!style.isEmpty()?1048576:131072);
    if(part.trim().isEmpty()&&i==0&&!style.isEmpty()){unavailable("主题文件为空");return;}
    all.append(part).append('\n');
   }
   if(custom!=null)try{
    all.append(overrides(all.toString(),new JSONObject(s.raw(custom.id,262144))));
    label+=" · 样式设置";
   }catch(Exception ignored){partial=true;}
   css=all.toString().replaceAll("(?s)/\\*.*?\\*/","");
   prepare();
   if(partial){report=label+" · 部分读取";return;}
   JSONObject data=new JSONObject().put("style",style).put("mode",theme).put("accent",accent).put("font",font)
    .put("classes",classes).put("rules",readerCSS).put("colors",new JSONObject(palette)).put("label",label);
   long now=System.currentTimeMillis();
   s.db.execSQL("INSERT OR REPLACE INTO appearance_cache VALUES(1,?,?,?)",new Object[]{stamp.toString(),data.toString(),now});
   savedAt=now;report=label+" · 已保存到本机";
  }catch(Exception e){unavailable("外观读取或保存失败");}
 }
 boolean valid(String name){return !name.isEmpty()&&!name.contains("/")&&!name.contains("\\")&&!name.startsWith(".");}
 // Only keep ordinary reading-view selectors and visual properties. No assets,
 // imports, generated content, positioning or executable markup cross the bridge.
 static final Pattern RULE=Pattern.compile("(?:^|(?<=[{}]))([^{}]+)\\{([^{}]*)\\}");
 static final Pattern TARGET=Pattern.compile("(?i)(?:^|[\\s>+~,(])(?:body|html|h[1-6]|p|strong|em|a|blockquote|pre|code|table|td|th|mark|li)(?![\\w-])|:root|\\.(?:is-mobile|is-phone|mod-android|is-android|theme-(?:dark|light)|markdown-(?:preview|rendered|reading)|callout|inline-title|el-|internal-link|external-link|tag|table-wrapper|task-list-item)");
 static final Pattern SELECTOR=Pattern.compile("[\\p{L}\\p{M}0-9_ .,:#>+~*=\"'\\[\\]()-]+");
 static final Pattern PROP=Pattern.compile("--[\\w-]+|color|background(?:-color|-clip)?|box-decoration-break|table-layout|font(?:-size|-family|-weight|-style)?|line-height|letter-spacing|text-(?:align|decoration|shadow)|box-shadow|(?:margin|padding|border)(?:-[a-z-]+)?");
 static final Pattern VALUE=Pattern.compile("[\\p{L}0-9 .#%,()_+*/'\"!-]+");
 static String readingRules(String css){
  StringBuilder out=new StringBuilder();
  Matcher rule=RULE.matcher(css);
  while(rule.find()){
   String sel=rule.group(1).trim().replaceAll("\\s+"," ");
   if(!sel.contains("(")&&sel.contains(",")){
    StringJoiner keep=new StringJoiner(",");
    for(String part:sel.split(","))if(!part.contains(".cm-")&&!part.contains(".markdown-source-view"))keep.add(part.trim());
    sel=keep.toString();
   }
   if(sel.startsWith(".cm-")||sel.startsWith(".markdown-source-view"))continue;
   if(sel.isEmpty()||sel.length()>512||(!TARGET.matcher(sel).find()&&!rule.group(2).contains("--"))||!SELECTOR.matcher(sel).matches()||(sel.contains(":has(")&&!sel.equals(".markdown-rendered p:has(+ table)")))continue;
   StringBuilder props=new StringBuilder();
   for(String pair:rule.group(2).split(";")){
    int colon=pair.indexOf(':');if(colon<1)continue;
    String key=pair.substring(0,colon).trim(),v=pair.substring(colon+1).trim();
    if(key.equals("width")&&v.matches("100% *(?:!important)?")&&sel.endsWith("table")){props.append("width:100%;");continue;}
    if(v.length()>256||!PROP.matcher(key).matches()||!VALUE.matcher(v).matches())continue;
    String lower=v.toLowerCase(Locale.ROOT);
    if(lower.contains("url")||lower.contains("expression")||lower.contains("image-set")||lower.contains("/*"))continue;
    if(key.startsWith("border")&&v.contains("color-mix(in oklch, var(--color-accent) 40%, transparent)"))
     props.append(key).append(':').append(v.replace("color-mix(in oklch, var(--color-accent) 40%, transparent)","rgba(var(--accent-rgb),.4)")).append(';');
    props.append(key).append(':').append(v).append(';');
   }
   if(out.length()+props.length()>262144&&!sel.contains("callout")&&!sel.contains("markdown-")&&!sel.startsWith("body"))continue;
   if(out.length()+props.length()>393216)continue;
   if(props.length()>0)out.append(sel).append('{').append(props).append('}');
  }
  return out.toString();
 }
 final Map<String,Integer> palette=new HashMap<>();
 void prepare(){
  for(boolean dark:new boolean[]{false,true})for(String name:new String[]{"background-primary","background-secondary","text-normal","text-muted","interactive-accent"}){
   int color=extract(name,dark,0);
   if(color!=0)palette.put(name+dark,color);
  }
  if(css.contains("--text-title-1-b")&&css.contains("--accent-h")){
   for(boolean dark:new boolean[]{false,true})palette.putIfAbsent("interactive-accent"+dark,0xff916b9f);
  }
  readerCSS=java.util.Base64.getEncoder().encodeToString(readingRules(css).getBytes(java.nio.charset.StandardCharsets.UTF_8));
  css="";
 }
 int color(String name,boolean dark,int fallback){return palette.getOrDefault(name+dark,fallback);}
 int extract(String var,boolean dark,int fallback){
  String value="";
  Matcher rule=RULE.matcher(css);
  Pattern prop=Pattern.compile("--"+var+"\\s*:\\s*(#[a-fA-F0-9]{6}|#[a-fA-F0-9]{3})\\s*(?:!important)?(?:;|$)");
  while(rule.find()){
   String selector=rule.group(1).trim();
   if(selector.equals("body")||selector.equals(":root")||selector.contains(dark?".theme-dark":".theme-light")){
    Matcher m=prop.matcher(rule.group(2));if(m.find())value=m.group(1);
   }
  }
  if(var.equals("interactive-accent")&&!accent.isEmpty())value=accent;
  return Notes.hex(value,fallback);
 }
}
