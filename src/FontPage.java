package app.weizhuang.biji;

import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;

// One local library, independent reading preference and cover draft.
final class FontPage {
 static final int SCREEN=17;
 static final String ROUND="round";
 final Main a;
 final Experience x;
 final Covers c;
 final Style draft;
 android.app.Dialog overlay;
 ImageExport export;
 final String initial;
 final int scrollY;
 String key;
 int size;
 TextView title,sample,value,follow;
 SeekBar slider;
 FrameLayout thumbnail;
 Covers.Art art;
 int height;
 LinearLayout list;
 final Map<String,View> choices=new LinkedHashMap<>();
 FontPage(Main owner,Style style){
  a=owner;x=a.ux;c=a.covers;draft=style;
  scrollY=style==null?0:c.scroll.getScrollY();
  key=style==null?reading(a):style.face.isEmpty()?String.valueOf(style.font):style.face;
  initial=key;
  size=style==null?a.noteSize():style.size;
 }
 static boolean imported(String k){return k.startsWith("f_")&&!k.contains("/");}
 // The WebView can only stream the selected private copy. No file names enter scripts.
 static android.webkit.WebResourceResponse response(Covers c,String k){
  if(imported(k))try{
   Map<String,String> headers=new HashMap<>();
   headers.put("Access-Control-Allow-Origin","*");headers.put("Cache-Control","no-store");
   return new android.webkit.WebResourceResponse(k.toLowerCase(Locale.ROOT).endsWith(".otf")?"font/otf":"font/ttf",null,200,"OK",headers,new java.io.FileInputStream(c.file(k)));
  }catch(java.io.IOException ignored){}
  return new android.webkit.WebResourceResponse("text/plain","utf-8",404,"Not Found",null,null);
 }
 static String reading(Main a){
  String k=a.prefs.getString("noteFace","");
  return ROUND.equals(k)||k.matches("[0-3]")||imported(k)&&a.covers.file(k).isFile()?k:"";
 }
 static String name(Covers c,String k){
  if(k.isEmpty())return "跟随主题";
  if(k.equals("book"))return "书摘体";
  if(ROUND.equals(k))return "圆体";
  if(imported(k))return c.label(k).replaceFirst("(?i)\\.(ttf|otf)$","");
  return Style.FONT[Integer.parseInt(k)];
 }
 static Typeface system(Main a,String k){
  if(k.isEmpty())return a.preference()==Main.SHELL_THEME?a.regular:Typeface.SANS_SERIF;
  if(k.equals("book"))return ShareCard.Book.load(a);
  if(ROUND.equals(k))return a.regular;
  return Covers.BUILTIN[Integer.parseInt(k)];
 }
 static void apply(Main a,String k,TextView t){
  t.setTag(k);
  if(!imported(k)){t.setTypeface(system(a,k));return;}
  Typeface cached=a.covers.faces.get(k);
  if(cached!=null){t.setTypeface(cached);return;}
  t.setTypeface(Typeface.SANS_SERIF);
  a.images.execute(()->{
   Typeface font=a.covers.font(k);
   if(font!=null)a.runOnUiThread(()->{if(k.equals(t.getTag()))t.setTypeface(font);});
  });
 }
 void show(){
  a.fontPage=this;
  LinearLayout page=x.col(),bar=x.row();page.setBackgroundColor(a.BG);
  x.add(bar,x.icon("back",a.BLACK,"返回",()->leave(false)),64,52);
  x.add(bar,a.fitLabel(a.txt(draft==null?"笔记字体与字号":"封面字体与字号",18,a.BLACK,true),18),0,52);
  x.add(bar,a.fitLabel(x.act("完成",15,a.RED,()->leave(true)),15,20),64,52);x.put(page,bar);
  LinearLayout preview=x.col();x.pad(preview,18,14);
  title=x.text("午后的书店",19,a.readerInk,true);
  sample=x.text("推开窗，风翻过一页书。茶还温着，阳光刚好落在手边。 15:30",16,a.readerInk,false);
  sample.setLineSpacing(0,1.35f);sample.setIncludeFontPadding(true);title.setIncludeFontPadding(true);
  x.put(preview,title);a.space(preview,5);x.put(preview,sample);
  ScrollView paper=new ScrollView(a);paper.addView(preview);paper.setBackground(a.bg(a.readerPaper,18));paper.setClipToOutline(true);
  LinearLayout top=x.col();x.pad(top,15,4);
  height=Math.max(88,Math.min(186,a.getResources().getConfiguration().screenHeightDp/4));
  LinearLayout hero=x.row();
  if(draft!=null){
   thumbnail=new FrameLayout(a);thumbnail.setBackground(a.bg(a.WHITE,16));thumbnail.setClipToOutline(true);
   x.add(hero,thumbnail,Math.min(130,height),height);a.spaceHorizontal(hero,8);
   title.setText("月光 Aa");sample.setText("把晚风写进日记里。");x.pad(preview,12,10);
  }
  x.add(hero,paper,0,height);x.put(top,hero);x.put(page,top);
  ScrollView scroll=new ScrollView(a);LinearLayout body=x.col();x.pad(body,15,8);
  scroll.setVerticalScrollBarEnabled(false);scroll.addView(body);x.add(page,scroll,MATCH_PARENT,0);
  LinearLayout options=x.col(),line=x.row();x.pad(options,14,7);options.setBackground(a.bg(a.WHITE,16));
  value=x.text("",15,a.BLACK,true);x.add(line,value,0,42);
  if(draft==null){
   follow=x.act("跟随系统",13,a.RED,()->{size=0;update();});x.add(line,a.fitLabel(follow,13),92,34);
  }else x.add(line,a.fitLabel(x.act("恢复默认",13,a.RED,()->{size=20;update();}),13),88,36);
  x.put(options,line);
  LinearLayout scale=x.row();
  x.add(scale,x.act("A",14,a.GRAY,()->step(-1)),40,46);
  slider=a.slider();slider.setContentDescription("调整字号");slider.setMax(max()-min());
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
   public void onProgressChanged(SeekBar s,int n,boolean user){if(user){size=n+min();update();}}
  });
  x.add(scale,slider,0,48);x.add(scale,a.fitLabel(x.act("A",23,a.BLACK,()->step(1)),23),40,46);
  scale.getChildAt(0).setContentDescription("减小字号");scale.getChildAt(2).setContentDescription("增大字号");
  x.put(options,scale);x.put(body,options);
  LinearLayout header=x.row();x.add(header,x.text("字体库",16,a.BLACK,true),0,52);
  x.add(header,a.fitLabel(x.act("＋ 导入字体",14,a.RED,()->c.pick(true)),14),100,48);x.put(body,header);
  list=x.col();x.put(body,list);reload();
  a.space(body,10);x.put(body,x.label("支持 TTF、OTF，可多选。笔记和封面共用字体库，分别设置。"));a.space(body,24);
  if(a.screen==2&&draft==null)overlay(page,false);
  else a.show(page,SCREEN);
 }
 void overlay(View page,boolean sheet){
  overlay=new android.app.Dialog(a);overlay.requestWindowFeature(Window.FEATURE_NO_TITLE);
  overlay.setContentView(page);Window w=overlay.getWindow();
  w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));w.setGravity(Gravity.BOTTOM);
  overlay.setOnDismissListener(d->{
   if(a.fontPage==this)a.fontPage=null;
   if(x.dialog==overlay)x.dialog=null;
   if(export==null&&a.screen==2&&a.recoverReader!=null&&(!initial.equals(reading(a))||sizeChanged)){
    a.recoveries=0;a.recoverReader.run();
   }
  });
  if(!sheet)x.dialog=overlay;
  overlay.show();w.setLayout(MATCH_PARENT,sheet?Math.max(a.dp(220),a.getResources().getDisplayMetrics().heightPixels/2):MATCH_PARENT);
 }
 boolean sizeChanged;
 void share(ImageExport e){
  export=e;key=e.faceKey;a.fontPage=this;
  LinearLayout b=x.col(),bar=x.row();x.pad(b,16,10);b.setBackground(a.bg(a.WHITE,20));
  x.add(bar,x.text("全部字体",17,a.BLACK,true),0,48);
  x.add(bar,a.fitLabel(x.act("＋ 导入字体",14,a.RED,()->c.pick(true)),14),100,48);x.put(b,bar);
  ScrollView sc=new ScrollView(a);list=x.col();sc.addView(list);x.add(b,sc,MATCH_PARENT,0);
  reload();overlay(b,true);
 }
 void importedFace(String k){
  key=k;
  if(export!=null){export.selectFace(k);overlay.dismiss();}else reload();
 }
 int min(){return draft==null?12:14;}
 int max(){return draft==null?28:29;}
 int nearest(){return Math.min(max(),Math.max(min(),size==0?Math.round(a.notePixels(0)/a.getResources().getDisplayMetrics().density):size));}
 void step(int n){size=Math.min(max(),Math.max(min(),nearest()+n));update();}
 void reload(){
  list.removeAllViews();choices.clear();if(sample!=null)sample.setTag(null);
  String[] files=c.dir.list((d,k)->imported(k)&&c.file(k).isFile());
  if(files!=null){
   Arrays.sort(files,Comparator.comparing(c::label,String.CASE_INSENSITIVE_ORDER));
   for(String k:files)choice(k);
  }
  if(export!=null)choice("book");else if(draft==null)choice("");
  choice(ROUND);
  for(int i=0;i<Style.FONT.length;i++)choice(String.valueOf(i));
  if(export==null)update();
 }
 void choice(String k){
  LinearLayout row=x.row(),tap=x.row();x.pad(tap,14,0);
  TextView label=x.text(name(c,k),15,a.BLACK,false);x.ell(label,1);
  if(!imported(k))label.setTypeface(system(a,k));
  x.add(tap,label,0,54);
  if(!imported(k)){
   TextView demo=a.txt("月光 Aa",16,a.GRAY,false);demo.setTypeface(system(a,k));x.add(tap,a.fitLabel(demo,16,20),94,54);
  }
  x.add(tap,x.icon("check",a.RED,null,null),26,48);
  if(export!=null){
   boolean on=k.equals(key);tap.setSelected(on);row.setBackground(a.bg(on?a.soft:a.WHITE,12));
   tap.getChildAt(tap.getChildCount()-1).setVisibility(on?View.VISIBLE:View.INVISIBLE);
   tap.setOnClickListener(v->{export.selectFace(k);overlay.dismiss();});
  }else tap.setOnClickListener(v->{key=k;update();});x.add(row,tap,0,54);
  if(imported(k))x.add(row,x.icon("trash",a.GRAY,"删除 "+name(c,k),()->confirm(k)),46,48);
  choices.put(k,tap);x.put(list,row);a.space(list,6);
 }
 void update(){
  float px=a.notePixels(size);
  value.setText(size==0?"字号 · 自动":"字号 · "+size);
  slider.setProgress(nearest()-min());
  if(follow!=null){follow.setSelected(size==0);follow.setBackground(a.bg(size==0?a.soft:a.WHITE,12));follow.setTextColor(size==0?a.RED:a.GRAY);}
  if(!key.equals(sample.getTag())){
   apply(a,key,sample);apply(a,key,title);
   if(draft!=null){
    Style st=c.effective(new Style(draft.json()));configure(st);
    thumbnail.removeAllViews();
    art=c.new Art(st,"把晚风写进日记里。路过街角的书店，灯光正好。",0);
    thumbnail.addView(art);
   }
   for(Map.Entry<String,View> entry:choices.entrySet()){
    LinearLayout tap=(LinearLayout)entry.getValue();boolean selected=key.equals(entry.getKey());
    tap.setSelected(selected);((View)tap.getParent()).setBackground(a.bg(selected?a.soft:a.WHITE,14));
    ((TextView)tap.getChildAt(0)).setTextColor(selected?a.RED:a.BLACK);
    tap.getChildAt(tap.getChildCount()-1).setVisibility(selected?View.VISIBLE:View.INVISIBLE);
   }
  }
  if(art!=null){
   art.s.size=size;c.fit(art,height-8);
   float zoom=Math.min(art.getScaleX(),(float)a.dp(Math.min(130,height)-8)/art.getLayoutParams().width);
   art.setScaleX(zoom);art.setScaleY(zoom);art.compose();art.invalidate();
  }
  title.getPaint().setFakeBoldText(true);
  title.setTextSize(0,px*1.22f);sample.setTextSize(0,px);
 }
 void configure(Style style){
  style.size=size;style.face=key;
  if(!imported(key)&&!ROUND.equals(key)){style.font=Integer.parseInt(key);style.face="";}
 }
 void confirm(String k){
  new ViAlert(a).setTitle("删除「"+name(c,k)+"」？").setMessage("只删除 kukuO 内的字体副本。所有库中使用它的笔记将跟随主题，封面将使用内置字体。")
   .setNegativeButton("取消",null).setPositiveButton("删除",(d,i)->remove(k)).show();
 }
 void remove(String k){
  if(!imported(k)||!c.file(k).delete()){a.toast("未能删除字体");return;}
  if(k.equals(a.prefs.getString("noteFace","")))a.prefs.edit().remove("noteFace").apply();
  c.faces.remove(k);c.glyphs.clear();c.frozen.evictAll();
  for(Style s:c.styles)if(k.equals(s.face))s.face="";
  if(draft!=null&&k.equals(draft.face))draft.face="";
  if(key.equals(k))key=draft==null?"":String.valueOf(draft.font);
  if(k.equals(a.prefs.getString("shareFace","")))a.prefs.edit().remove("shareFace").apply();
  if(export!=null&&k.equals(export.faceKey)){key="book";export.selectFace(key);}
  reload();
 }
 void leave(boolean save){
  a.fontPage=null;
  if(draft==null){
   sizeChanged=save&&size!=a.noteSize();
   if(save)a.prefs.edit().putString("noteFace",key).putInt("noteSize",size).apply();
   if(overlay!=null)overlay.dismiss();else a.prefsPage();
  }else{
   if(save)configure(draft);
   c.editor();ScrollView sv=c.scroll;sv.post(()->sv.scrollTo(0,scrollY));
  }
 }
}
