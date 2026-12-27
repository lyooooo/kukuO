package app.weizhuang.biji;

import android.app.Dialog;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.events.*;
import org.yaml.snakeyaml.parser.ParserImpl;
import org.yaml.snakeyaml.reader.StreamReader;
import static android.view.ViewGroup.LayoutParams.*;

final class NoteInfo {
 final Experience ui;
 final Main a;
 final String name,path;
 String source;
 boolean ready,parsing,raw;
 LinearLayout content;
 Dialog dialog;
 List<Field> fields;
 NoteInfo(Experience ui,String name,String path){this.ui=ui;a=ui.a;this.name=name;this.path=path;}
 void loaded(String value){source=value;ready=true;refresh();}
 void open(){
  LinearLayout box=ui.sheet("笔记信息"),file=ui.col();
  ui.pad(file,14,13);file.setBackground(a.bg(a.BG,14));
  TextView title=ui.inline(ui.text(name,16,a.BLACK,true),"note",19);
  ui.put(file,title);a.space(file,6);
  TextView location=ui.label(path);location.setTextIsSelectable(true);
  ui.put(file,location);ui.put(box,file);
  content=ui.col();ui.put(box,content);
  a.space(box,12);
  TextView close=ui.act("完成",15,a.RED,ui::dismiss);close.setBackground(a.bg(a.soft,14));
  ui.add(box,close,MATCH_PARENT,46);
  ui.present(box,false);dialog=ui.dialog;raw=false;refresh();
 }
 void refresh(){
  if(dialog==null||dialog!=ui.dialog||!dialog.isShowing())return;
  content.removeAllViews();
  if(!ready){ui.add(content,ui.label("正在读取…"),MATCH_PARENT,48);return;}
  if(source==null){ui.add(content,ui.label("文件暂不可用，无法读取属性"),MATCH_PARENT,48);return;}
  if(source.trim().isEmpty())return;
  if(fields==null){
   if(!parsing){
    parsing=true;
    a.io.execute(()->{
     List<Field> result=parse(source);
     a.runOnUiThread(()->{fields=result;refresh();});
    });
   }
   ui.add(content,ui.label("正在读取属性…"),MATCH_PARENT,48);return;
  }
  boolean fallback=fields.isEmpty();
  LinearLayout bar=ui.row();a.space(content,8);
  ui.add(bar,ui.text(fallback?"YAML 原文":"属性",15,a.BLACK,true),WRAP_CONTENT,48);
  if(!fallback){
   a.spaceHorizontal(bar,6);ui.add(bar,ui.label(String.valueOf(fields.size())),0,48);
   TextView mode=ui.act(raw?"查看属性":"YAML 原文",13,a.RED,()->{raw=!raw;refresh();});
   mode.setMinimumWidth(a.dp(76));ui.add(bar,mode,WRAP_CONTENT,48);
  }
  ui.put(content,bar);
  if(fallback||raw){
   TextView block=ui.text(source,14,a.BLACK,false);block.setTextIsSelectable(true);
   ui.pad(block,12,10);block.setBackground(a.bg(a.BG,12));ui.put(content,block);return;
  }
  boolean first=true;
  for(Field f:fields){
   if(!first)ui.line(content);first=false;
   boolean stacked=f.key.length()>9||a.getResources().getConfiguration().fontScale>1.3f;
   LinearLayout row=stacked?ui.col():ui.row();row.setGravity(Gravity.TOP);ui.pad(row,2,11);
   TextView key=ui.text(f.key,14,a.GRAY,false);
   if(stacked){ui.put(row,key);a.space(row,5);}
   else{ui.add(row,key,92,WRAP_CONTENT);a.spaceHorizontal(row,12);}
   boolean tags=f.key.equalsIgnoreCase("tags")||f.key.equalsIgnoreCase("tag");
   String value=f.value;
   if(tags&&!value.isEmpty()){
    StringBuilder tagList=new StringBuilder();
    for(String item:value.split("\n")){
     if(tagList.length()>0)tagList.append("   ");
     if(!item.startsWith("#"))tagList.append('#');
     tagList.append(item);
    }
    value=tagList.toString();
   }
   TextView v=ui.text(value.isEmpty()?"—":value,14,value.isEmpty()?a.GRAY:tags?a.RED:a.BLACK,false);
   v.setTextIsSelectable(true);v.setLineSpacing(a.dp(3),1f);
   ui.add(row,v,stacked?MATCH_PARENT:0,WRAP_CONTENT);ui.put(content,row);
  }
 }
 static String searchFields(String raw){
  String header=Notes.front(raw).trim();
  if(header.isEmpty())return "";
  List<Field> parsed=parse(header);
  if(parsed.isEmpty())return header;
  StringBuilder text=new StringBuilder();
  for(Field f:parsed){
   if(text.length()>0)text.append('\n');
   text.append(f.key).append(": ").append(f.value.replace('\n',' '));
  }
  return text.toString();
 }
 static class Field {
  final String key,value;
  Field(String key,String value){this.key=key;this.value=value;}
 }
 // Read syntax events only. Never construct tagged objects or expand aliases.
 static List<Field> parse(String value){
  List<Field> result=new ArrayList<>();
  if(value.length()>65536)return result;
  try{
   ParserImpl p=new ParserImpl(new StreamReader(value),new LoaderOptions());
   if(!(p.getEvent() instanceof StreamStartEvent)||!(p.getEvent() instanceof DocumentStartEvent)
      ||!(p.getEvent() instanceof MappingStartEvent))return result;
   while(!(p.peekEvent() instanceof MappingEndEvent)){
    if(result.size()>=64)throw new IllegalArgumentException();
    String key=((ScalarEvent)p.getEvent()).getValue();
    if(key.isEmpty())throw new IllegalArgumentException();
    result.add(new Field(key,read(p,0)));
   }
   p.getEvent();
   if(!(p.getEvent() instanceof DocumentEndEvent)||!(p.getEvent() instanceof StreamEndEvent))result.clear();
  }catch(RuntimeException malformed){result.clear();}
  return result;
 }
 static String read(ParserImpl p,int depth){
  if(depth>8)throw new IllegalArgumentException();
  Event e=p.getEvent();
  if(e instanceof ScalarEvent)return ((ScalarEvent)e).getValue();
  if(e instanceof AliasEvent)return "*"+((AliasEvent)e).getAnchor();
  boolean map=e instanceof MappingStartEvent;
  if(!map&&!(e instanceof SequenceStartEvent))throw new IllegalArgumentException();
  StringBuilder out=new StringBuilder();
  int n=0;
  while(!(p.peekEvent() instanceof CollectionEndEvent)){
   if(++n>256)throw new IllegalArgumentException();
   if(n>1)out.append(depth==0?"\n":", ");
   if(map)out.append(((ScalarEvent)p.getEvent()).getValue()).append(": ");
   out.append(read(p,depth+1));
  }
  p.getEvent();
  if(depth==0)return out.toString();
  return map?"{"+out+"}":"["+out+"]";
 }
}
