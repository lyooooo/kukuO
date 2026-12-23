package app.weizhuang.biji;
import org.json.*;
import java.util.*;

class Style {
 static final String[] BG={"米纸","方格","山间晨光","晚霞","墨夜","横线","远山","奶油原纸","黄油便签","雾蓝活页","青绿方格","樱粉撕页","米白稿纸"};
 static final String[] FONT={"宋体","黑体","等宽","手写体"};
 static final String[] PET={"无图案","奶油熊","云朵兔","橘子猫","草莓小鸡","星星狐"};
 String icon="";
 void icon(String path){icon=path;pet=path.isEmpty()?0:PET.length;}
 String name,photo="",face="",uid="";
 int position=-1;
 int bg,font,pet,size=20,min=3,max=6;
 boolean enabled=true,paper;
 Style(String n,int b,int f,int p){name=n;bg=b;font=f;pet=p;}
 static List<Style> defaults(){
  return new ArrayList<>(Arrays.asList(new Style("奶油熊手记",0,0,1),new Style("云朵兔方格",1,1,2),new Style("山间晨光",2,0,0),new Style("暮色诗集",4,0,5),new Style("草莓便笺",3,1,4),new Style("橘猫日记",5,0,3)));
 }
 static void addPaper(List<Style> list){
  int[] fonts={0,3,0,0,3,1};
  for(int i=0;i<6;i++){
   Style s=new Style(BG[i+7],i+7,fonts[i],0);s.paper=true;s.size=19;s.max=5;list.add(s);
  }
 }
 JSONArray json(){
  return new JSONArray().put(name).put(bg).put(font).put(pet).put(size).put(min).put(max).put(enabled).put(photo).put(face).put(paper).put(uid).put(position).put(icon);
 }
 Style(JSONArray a){
  this(a.optString(0),a.optInt(1),a.optInt(2),a.optInt(3));
  String custom=a.optString(13,"");
  if(custom.startsWith("p_")&&!custom.contains("/"))icon(custom);
  else if(pet<0||pet>=PET.length)pet=0;
  size=a.optInt(4);min=a.optInt(5);max=a.optInt(6);enabled=a.optBoolean(7);
  photo=a.optString(8);face=a.optString(9);paper=a.optBoolean(10);uid=a.optString(11,"");position=a.optInt(12,-1);if(position<0||position>5)position=-1;
 }
 static List<Style> load(String str){
  ArrayList<Style> saved=new ArrayList<>();boolean any=false;
  try{
   JSONArray all=new JSONArray(str);
   for(int i=0;i<all.length();i++){Style s=new Style(all.getJSONArray(i));saved.add(s);any|=s.enabled;}
  }catch(Exception e){return defaults();}
  return any?saved:defaults();
 }
 int count(long stable){return min+(int)Math.floorMod(stable>>>14,(long)(max-min+1));}
 static long mix(long id,long seed){
  long x=id^seed;
  x=(x^(x>>>30))*0xbf58476d1ce4e5b9L;
  x=(x^(x>>>27))*0x94d049bb133111ebL;
  return (x^(x>>>31))&Long.MAX_VALUE;
 }
 static String choose(String samples,String fallback,long stable){
  if(samples==null||samples.isEmpty())return fallback;
  String[] rows=samples.split("\n");
  for(int i=0;i<rows.length;i++){
   String text=rows[(int)(((stable>>>9)+i)%rows.length)].trim();
   text=LABEL.matcher(text).replaceFirst("").trim();
   text=CLOCK.matcher(text).replaceFirst("").trim();
   if(!text.isEmpty())return text;
  }
  return fallback;
 }
 static final java.util.regex.Pattern LABEL=java.util.regex.Pattern.compile("(?i)^(?:description|summary|title|描述|摘要|标题)\\s*[:：]\\s*");
 static final java.util.regex.Pattern CLOCK=java.util.regex.Pattern.compile("^(?:[01]?\\d|2[0-3]):[0-5]\\d(?::[0-5]\\d)?\\s+(?=.{4})");
}
