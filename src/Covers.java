package app.weizhuang.biji;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import android.app.AlertDialog;
import android.util.LruCache;
import java.util.*;
import java.io.*;
import org.json.*;
import static android.view.ViewGroup.LayoutParams.*;

class Covers {
 final Main a;
 final CoverGlyphs glyphs=new CoverGlyphs(this);
 static Typeface builtin(Style style){
  return Typeface.create(BUILTIN[style.font],style.bg>=7?Typeface.NORMAL:Typeface.BOLD);
 }
 List<Style> styles=Style.defaults(),active=new ArrayList<>();
 final LruCache<String,Typeface> faces=new LruCache<>(4);
 static final Typeface[] BUILTIN={Typeface.SERIF,Typeface.SANS_SERIF,Typeface.MONOSPACE,Typeface.create("cursive",0)};
 static class Layout {
  final float size,leading;
  final String[] lines;
  Layout(Art art){size=art.textSize;leading=art.lineHeight;lines=art.lines.toArray(new String[0]);}
 }
 final LruCache<String,Layout> layouts=new LruCache<>(128);
 final Map<Integer,Bitmap> pets=new HashMap<>();
 int editIndex,previewIndex;
 Style draft;
 String pref;
 final File dir;
 long sample=20;
 Covers(Main main){
  a=main;dir=new File(a.getNoBackupFilesDir(),"art");dir.mkdirs();
 }
 boolean unified;
 int minLines,maxLines;
 Style effective(Style source){
  if(!unified)return source;
  Style copy=new Style(source.json());copy.min=minLines;copy.max=maxLines;return copy;
 }
 void setMode(boolean same){
  unified=same;a.prefs.edit().putBoolean(pref+"-same",same).apply();refresh();list();
 }
 void open(){
  readPhotos();
  pref=a.key+"-styles";styles=Style.load(a.prefs.getString(pref,""));previewIndex=0;
  unified=a.prefs.getBoolean(pref+"-same",false);
  minLines=a.prefs.getInt(pref+"-lo",6);maxLines=a.prefs.getInt(pref+"-hi",12);
  for(Style s:styles){
   checkFace(s);
   if(!photos.contains(s.photo))s.photo="";
   if(!s.icon.isEmpty()&&!icons.contains(s.icon))s.icon("");
  }
  if(!a.prefs.getBoolean(pref+"-paper",false)){Style.addPaper(styles);previewIndex=styles.size()-6;save();}else if(styles.stream().anyMatch(s->s.uid.isEmpty()))save();else refresh();
 }
 void refresh(){
  active.clear();for(Style s:styles)if(s.enabled)active.add(s);
  choices=active.stream().map(this::effective).toArray(Style[]::new);frozen.evictAll();
 }
 void save(){
  JSONArray all=new JSONArray();
  for(Style s:styles){if(s.uid.isEmpty())s.uid=UUID.randomUUID().toString();all.put(s.json());}
  a.prefs.edit().putString(pref,all.toString()).putBoolean(pref+"-paper",true).apply();refresh();
 }
 Style style(long key){return choices[(int)(key%choices.length)];}
 volatile Style[] choices=Style.defaults().toArray(new Style[0]);
 final LruCache<String,Style> frozen=new LruCache<>(48);
 void prepare(Store store,ExcerptPicker picker,List<Store.Row> rows,long seed){
  prepare(store,picker,rows,seed,false);
 }
 void prepare(Store store,ExcerptPicker picker,List<Store.Row> rows,long seed,boolean recommend){
  Style[] pool=choices;store.loadCovers(rows);
  if(recommend){
   store.markForReroll(rows,seed);
   for(Store.Row r:rows)if(r.priorSeed>=0){
    long next=seed;
    for(int n=0;n<16;n++){
     Style choice=pool[(int)(Style.mix(r.id,next)%pool.length)];
     if(next!=r.priorSeed&&(pool.length==1||!choice.json().toString().equals(r.lockedStyle)))break;
     next=Style.mix(r.id+n+1,next);
    }
    r.coverSeed=next;r.lockedStyle=null;r.excerpt=null;
   }
  }
  picker.select(store,rows,seed,pool,glyphs);
 }
 Style resolve(Store.Row r,long key){return resolve(r,key,false);}
 Style resolve(Store.Row r,long key,boolean snapshot){
  if(r.lockedStyle==null)return style(key);
  String cacheKey=(r.manual?"M":"A")+r.lockedStyle;
  Style old=frozen.get(cacheKey);
  if(old==null){
   try{old=new Style(new JSONArray(r.lockedStyle));}catch(JSONException bad){return snapshot?style(key):replaceMissing(r,key);}
   Style match=null;
   for(Style current:styles)if(old.uid.isEmpty()?current.name.equals(old.name):current.uid.equals(old.uid)){
    match=current;break;
   }
   if(match==null||old.bg<0||old.bg>=Style.BG.length||old.font<0||old.font>=Style.FONT.length||
     old.min<1||old.max<old.min||old.max>18||old.size<1)return snapshot?style(key):replaceMissing(r,key);
   if(!r.manual){old.min=unified?minLines:match.min;old.max=unified?maxLines:match.max;}
   checkFace(old);
   if(!photos.contains(old.photo))old.photo="";
   if(!old.icon.isEmpty()&&!icons.contains(old.icon))old.icon("");
   frozen.put(cacheKey,old);
  }
  return old;
 }
 // Repair on display. The conditional write cannot overwrite a later manual edit.
 Style replaceMissing(Store.Row r,long key){
  String previous=r.lockedStyle;
  Style picked=style(Style.mix(key,previous.hashCode()));
  String replacement=picked.json().toString();
  r.lockedStyle=replacement;
  Store owner=a.store;
  if(owner!=null){
   long note=r.id;
   a.io.execute(()->{
    if(owner.db.isOpen())owner.db.execSQL("UPDATE note_cover SET style=? WHERE note=? AND style=?",
     new Object[]{replacement,note,previous});
   });
  }
  return picked;
 }
 static int rowsFor(int target,float em){
  // Leave room for complete words and punctuation. Never stretch a short title into isolated glyphs.
  int shortLimit=Math.max(1,(int)(em/3.5f));
  // A random target is a ceiling. Avoid squeezing medium excerpts into tall, narrow columns.
  return Math.min(target,Math.min(shortLimit,Math.max(4,(int)(em/6.6f))));
 }
 int height(Store.Row r,int width){return height(r,width,false);}
 int height(Store.Row r,int width,boolean snapshot){
  if(r.cover!=null)return width*(91+(int)(r.id%6)*7)/100;
  long k=Style.mix(r.id,r.coverSeed<0?a.pivot:r.coverSeed);Style s=resolve(r,k,snapshot);
  String text=r.excerpt!=null?r.excerpt:Style.choose(r.samples,r.cardTitle(),k);
  return textHeight(s,text,k,width);
 }
 static final int MAX_HEIGHT_TENTHS=31;
 int textHeight(Style s,String text,long k,int width){
  float em=0;for(int i=0;i<text.length();i++)em+=text.charAt(i)<128?.55f:1f;
  int forced=1;for(int i=0;i<text.length();i++)if(text.charAt(i)==10)forced++;
  int rows=Math.min(s.count(k),Math.max(forced,rowsFor(s.count(k),em)));
  int header=s.pet>0?width*39/100:width/4;
  return Math.max(width*9/10,Math.min(width*Math.min(MAX_HEIGHT_TENTHS,23+Math.max(0,rows-10))/10,header+rows*Math.min(a.dp(s.size)*3/2,width/5)));
 }
 View card(Store.Row r){return card(r,false);}
 View card(Store.Row r,boolean snapshot){
  long seed=r.coverSeed<0?a.pivot:r.coverSeed,k=Style.mix(r.id,seed);
  Style s=resolve(r,k,snapshot);
  String text=r.excerpt!=null?r.excerpt:Style.choose(r.samples,r.cardTitle(),k);
  Art art=new Art(s,text,k);
  Store owner=a.store;
  if(!snapshot&&r.cover==null&&r.lockedStyle==null&&owner!=null){
   art.pin=()->{
    if(a.store!=owner||r.lockedStyle!=null)return;
    String json=s.json().toString();
    r.lockedStyle=json;r.excerpt=text;r.coverSeed=seed;
    a.io.execute(()->{if(r.priorSeed>=0)owner.repin(r,json,text,seed);else owner.pin(r.id,json,text,seed,false);});
   };
  }
  return art;
 }
 void fit(Art art,int limit){
  int w=Math.max(a.dp(136),Math.min(a.dp(210),(a.getResources().getDisplayMetrics().widthPixels-a.dp(28))/2));
  int h=textHeight(art.s,art.text,art.seed,w);
  float zoom=Math.min(1f,(float)a.dp(limit)/h);
  art.setScaleX(zoom);art.setScaleY(zoom);
  art.setLayoutParams(new FrameLayout.LayoutParams(w,h,Gravity.CENTER));
 }
 void editNote(Store.Row note){
  new CoverEditor(this,note).open();
 }
 String label(String path){int i=path.indexOf('_',2);return i<0?path:path.substring(i+1);}
 File file(String n){return new File(dir,new File(n).getName());}
 Bitmap loadPicture(String key)throws IOException{
  if(key.startsWith("asset:")){
   try(InputStream in=a.getAssets().open("cover/"+key.substring(6))){return BitmapFactory.decodeStream(in);}
  }
  return loadLocal(key,1024);
 }
 Bitmap loadLocal(String key,int limit){
  BitmapFactory.Options op=new BitmapFactory.Options();op.inJustDecodeBounds=true;
  BitmapFactory.decodeFile(file(key).getPath(),op);
  if(op.outWidth<1||op.outHeight<1)return null;
  op.inJustDecodeBounds=false;op.inSampleSize=1;
  while(Math.max(op.outWidth,op.outHeight)/op.inSampleSize>limit)op.inSampleSize*=2;
  return BitmapFactory.decodeFile(file(key).getPath(),op);
 }
 // ICU's character boundaries protect combining marks, emoji modifiers and ZWJ sequences.
 final android.icu.text.BreakIterator graphemes=android.icu.text.BreakIterator.getCharacterInstance(Locale.CHINESE);
 final android.icu.text.BreakIterator words=android.icu.text.BreakIterator.getWordInstance(Locale.CHINESE);
 static final String OPEN="（【「『《〈〔“‘([{";
 static final String CLOSE="，。；、：,;:）】”’》」』〉〕)]}！!？?…%％.";
 static boolean latin(int cp){
  return cp<128&&(Character.isLetterOrDigit(cp)||cp=='_'||cp=='-');
 }
 static boolean numericJoin(String text,int pos){
  if(pos<=0||pos>=text.length())return false;
  char l=text.charAt(pos-1),r=text.charAt(pos);
  if(Character.isDigit(l)&&"年月日时分秒元万亿℃度米岁页".indexOf(r)>=0)return true;
  return pos>1&&Character.isDigit(text.charAt(pos-2))&&".:/,-".indexOf(l)>=0&&Character.isDigit(r);
 }
 static final String[] POSITIONS={"自动","左上","上方居中","右上","左下","下方居中","右下"};
 void positionMenu(Style style,java.util.function.IntConsumer apply){
  if(style.pet==0)return;
  new ViAlert(a).setTitle("图案位置").setSingleChoiceItems(POSITIONS,style.position+1,(d,i)->{
   d.dismiss();apply.accept(i-1);
  }).show();
 }
 void enableDrag(Art art,java.util.function.IntConsumer apply){
  if(art.s.pet==0)return;
  art.setOnTouchListener(new View.OnTouchListener(){
   int before;
   public boolean onTouch(View view,MotionEvent event){
    float w=art.getWidth(),h=art.getHeight(),x=event.getX(),y=event.getY();
    switch(event.getActionMasked()){
     case MotionEvent.ACTION_DOWN:
      int slot=art.slot();float size=Math.min(w*.275f,h*.27f);
      float cx=w*(.21f+.29f*(slot%3)),cy=slot>=3?h-size*.56f:size*.56f;
      if(Math.abs(x-cx)>Math.max(size*.6f,a.dp(20))||Math.abs(y-cy)>Math.max(size*.6f,a.dp(20)))return false;
      before=art.s.position;view.getParent().requestDisallowInterceptTouchEvent(true);return true;
     case MotionEvent.ACTION_CANCEL:
      art.s.position=before;art.invalidate();break;
     case MotionEvent.ACTION_MOVE:
     case MotionEvent.ACTION_UP:
      int pos=(y<h/2?0:3)+(x<w*.355f?0:x<w*.645f?1:2);
      if(art.s.position!=pos){art.s.position=pos;art.invalidate();}
      if(event.getActionMasked()==MotionEvent.ACTION_MOVE)return true;
      apply.accept(pos);break;
    }
    view.getParent().requestDisallowInterceptTouchEvent(false);return true;
   }
  });
 }
 TextView position;
 void positionLabel(){
  position.setVisibility(draft.pet==0?View.GONE:View.VISIBLE);
  position.setText("拖动图案调整位置    ·    "+POSITIONS[draft.position+1]+"  ›");
 }
 class Art extends View {
  int slot(){return s.position>=0?s.position:(int)((seed>>>9)%3)+(((seed>>>7)&1)==1?3:0);}

  Style s; String text;long seed;Bitmap image,sticker;Typeface face;
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  final ArrayList<String> lines=new ArrayList<>();
  volatile int mount;boolean loading;Runnable pin;
  float textSize,lineHeight;
  Art(Style style,String t,long key){
   super(a);s=new Style(style.json());seed=key;
   if(t.length()>180){graphemes.setText(t);text=t.substring(0,graphemes.preceding(181));graphemes.setText("");}
   else text=t;
   face=FontPage.ROUND.equals(s.face)?a.regular:builtin(s);
   setContentDescription(t);
  }
  protected void onDetachedFromWindow(){mount++;loading=false;super.onDetachedFromWindow();}
  protected void onAttachedToWindow(){
   super.onAttachedToWindow();int ticket=++mount;if(pin!=null){pin.run();pin=null;}
   String src=!s.photo.isEmpty()?s.photo:s.bg==2?"asset:sun.jpg":s.bg==6?"asset:road.jpg":"";
   if(s.pet>0)sticker=s.icon.isEmpty()?pets.get(s.pet):a.cache.get("art/"+s.icon);
   if(!src.isEmpty())image=a.cache.get("art/"+src);
   Typeface cached=s.face.isEmpty()?null:faces.get(s.face);
   if(cached!=null&&cached!=face){face=cached;compose();invalidate();}
   boolean needImage=image==null&&!src.isEmpty(),needFont=cached==null&&FontPage.imported(s.face);
   if(!needImage&&!needFont&&(s.pet==0||sticker!=null))return;
   boolean needSticker=s.pet>0&&sticker==null;
   loading=true;
   a.images.execute(()->{
    if(ticket!=mount)return;
    Bitmap art=null,paper=null;Typeface font=null;
    try{
     if(needSticker)art=s.icon.isEmpty()?loadPicture("asset:pet"+s.pet+".png"):loadLocal(s.icon,384);
     if(needImage&&mount==ticket){
      paper=a.cache.get("art/"+src);
      if(paper==null)paper=loadPicture(src);
     }
     if(needFont&&mount==ticket)font=font(s.face);
    }catch(Exception ignored){}
    Bitmap badge=art,background=paper;Typeface family=font;
    a.runOnUiThread(()->{
     if(ticket!=mount)return;
     loading=false;
     if(badge!=null){
      if(s.icon.isEmpty())pets.put(s.pet,badge);else a.cache.put("art/"+s.icon,badge);
      sticker=badge;
     }
     if(background!=null){a.cache.put("art/"+src,background);image=background;}
     if(family!=null){face=family;compose();}
     invalidate();
    });
   });
  }
  protected void onSizeChanged(int w,int h,int ow,int oh){compose();}
  void compose(){
   lines.clear();
   if(getWidth()<1||getHeight()<1)return;
   // Reuse only built-in font layouts. Imported fonts may still be loading.
   if(!s.face.isEmpty()){breakLines();return;}
   String key=getWidth()+":"+getHeight()+":"+s.font+":"+s.bg+":"+s.pet+":"+s.size+":"+s.count(seed)+":"+text;
   Layout saved=layouts.get(key);
   if(saved==null){breakLines();layouts.put(key,new Layout(this));}
   else{textSize=saved.size;lineHeight=saved.leading;Collections.addAll(lines,saved.lines);}
  }
  void breakLines(){
   int w=getWidth(),h=getHeight(),count=s.count(seed);
   if(w<1||h<1)return;
   float area=h-(s.pet==0?h*.13f:Math.min(w*.275f,h*.27f)+h*.07f);
   String rest=text.trim();if(rest.isEmpty())return;
   float width=w*(s.bg==9?.75f:s.bg==12?.78f:s.bg>=7?.80f:.84f);
   if(s.bg>=7&&s.pet==0)area=h*.72f;
   p.setTypeface(face);
   textSize=Math.min(a.dp(s.size),Math.min(w*.139f,area/1.43f));
   p.setTextSize(textSize);
   if(rest.indexOf(10)>=0){
    // Reserve a line for each following item. A short list should not shrink
    // to fit unused rows when the selected style permits up to 18 lines.
    String[] items=rest.split("\\n+");
    int needed=0;
    for(String item:items)needed+=Math.max(1,(int)Math.ceil(p.measureText(item)/width));
    int planned=Math.min(count,needed);
    textSize=Math.min(textSize,area/(planned*1.43f));lineHeight=textSize*1.43f;p.setTextSize(textSize);
    for(int i=0;i<items.length&&lines.size()<count;i++){
     String part=items[i].trim();if(part.isEmpty())continue;
     int remaining=Math.min(count,(int)(area/lineHeight+.01f))-lines.size();
     if(remaining<=0)break;
     int free=Math.max(1,remaining-(items.length-i-1));
     if(remaining==1&&i+1<items.length)part+="…";
     int budget=Math.min(free,Math.max(1,(int)Math.ceil(p.measureText(part)/width)));
     int begin=lines.size();
     balanced(part,width,budget);
     // A word moved to the next line may need one more row than the width estimate.
     if(free>budget&&lines.size()>begin&&lines.get(lines.size()-1).endsWith("…")&&!part.endsWith("…")
        &&(lines.size()+1+items.length-i-1)*lineHeight<=area){
      lines.subList(begin,lines.size()).clear();balanced(part,width,budget+1);
     }
    }
    return;
   }
   float measured=p.measureText(rest);
   // A small size adjustment is less disruptive than a lone trailing glyph.
   if(measured>width&&measured<=width*1.10f){
    textSize*=width/measured*.99f;p.setTextSize(textSize);lineHeight=textSize*1.43f;
    if(p.measureText(rest)<=width){lines.add(rest);return;}
   }
   float em=measured/textSize;
   int target=count;
   count=rowsFor(target,em);
   // Choose the size and line budget together. Reserve room for punctuation and word boundaries.
   if(target>count&&em>=24){
    textSize=Math.min(textSize,width/((float)Math.ceil(em/count*1.25f)+.12f));
   }else count=Math.min(target,Math.max(count,(int)Math.ceil(measured/width)));
   if(p.measureText(rest)>width)textSize=Math.min(textSize,area/(count*1.43f));
   lineHeight=textSize*1.43f;
   p.setTextSize(textSize);
   balanced(rest,width,count);
  }
  void balanced(String rest,float width,int count){
   if(p.measureText(rest)<=width){lines.add(rest);return;}
   int origin=lines.size();
   // Work on code point boundaries and use the actual glyph widths of the selected font.
   int n=rest.codePointCount(0,rest.length());
   int[] offsets=new int[n+1];float[] advance=new float[n+1];
   boolean[] separate=new boolean[n+1],closing=new boolean[n+1],stop=new boolean[n+1],pause=new boolean[n+1],legal=new boolean[n+1];
   float[] widths=new float[rest.length()],penalty=new float[n+1];p.getTextWidths(rest,widths);
   graphemes.setText(rest);words.setText(rest);
   for(int i=1;i<=n;i++){
    int ch=rest.codePointAt(offsets[i-1]);int pos=offsets[i]=offsets[i-1]+Character.charCount(ch);
    advance[i]=advance[i-1]+widths[offsets[i-1]];
    int next=i==n?-1:rest.codePointAt(pos);
    stop[i]="。！？!?.".indexOf(ch)>=0||(i>1&&stop[i-1]&&"」』”’》）".indexOf(ch)>=0);
    closing[i]=CLOSE.indexOf(ch)>=0;
    pause[i]=closing[i]||Character.isWhitespace(ch);
    legal[i]=graphemes.isBoundary(pos)&&CLOSE.indexOf(next)<0&&OPEN.indexOf(ch)<0&&!Character.isWhitespace(next);
    if(!legal[i])continue;
    if(latin(ch)&&latin(next)||numericJoin(rest,pos))penalty[i]=180;
    else if(stop[i])penalty[i]=0;
    else if(pause[i])penalty[i]=.6f;
    else if(words.isBoundary(pos))penalty[i]=2.4f;
    else penalty[i]=9;
    if(OPEN.indexOf(next)>=0){penalty[i]=0;separate[i]=closing[i];}
    if(i==1&&"•☐☑".indexOf(ch)>=0)legal[i]=false;
    if(i>1&&Character.isWhitespace(ch)&&"•☐☑".indexOf(rest.codePointAt(offsets[i-2]))>=0)legal[i]=false;
    if(!pause[i]&&"油液粉酱茶酒汤剂".indexOf(next)>=0)penalty[i]+=9;
    if(!pause[i]&&"的了和与在是把就也对从被到".indexOf(next)>=0)penalty[i]+=4;
    if("一二三四五六七八九十几".indexOf(ch)>=0&&i<n)penalty[i]+=6;
    if("很更最与和把被让在为从还没不就也".indexOf(ch)>=0)penalty[i]+=7;
    if(latin(ch)&&next>127&&Character.isLetter(next))penalty[i]=.6f;
    if(!pause[i]&&i+1<n&&"。！？!?,，".indexOf(rest.codePointAt(offsets[i+1]))>=0)penalty[i]+=6;
   }
   // Keep fitting Latin tokens intact even when the last line must be shortened.
   for(int i=0;i<n;){
    if(!latin(rest.codePointAt(offsets[i]))){i++;continue;}
    int first=i++;
    while(i<n&&latin(rest.codePointAt(offsets[i])))i++;
    if(advance[i]-advance[first]<=width)
     for(int k=first+1;k<i;k++)legal[k]=false;
   }
   // Protect groups which can fit intact on a line.
   int open=-1;
   for(int i=1;i<=n;i++){
    int ch=rest.codePointAt(offsets[i-1]);
    if(OPEN.indexOf(ch)>=0)open=i;
    if(open>0&&"）】」』》〉〕”’)]}".indexOf(ch)>=0){
     if(advance[i]-advance[open-1]<=width)
      for(int k=open;k<i;k++)penalty[k]+=45;
     open=-1;
    }
   }
   float maxWidth=Math.min(advance[n],width*count);

   float[][] cost=new float[count+1][n+1];int[][] prev=new int[count+1][n+1];
   for(float[] row:cost)Arrays.fill(row,Float.POSITIVE_INFINITY);
   cost[0][0]=0;
   for(int row=1;row<=count;row++){
    for(int end=row;end<=n;end++){
     if(!legal[end])continue;
     float joined=0;
     for(int start=end-1;start>=row-1;start--){
      if(start+1<end&&separate[start+1])joined+=32;
      float len=advance[end]-advance[start];if(len>width+.25f)break;
      if(!Float.isFinite(cost[row-1][start]))continue;
      float delta=(len-width)/textSize;
      float shortfall=Math.max(0,Math.min(width*.52f,4.2f*textSize)-len)/textSize;
      float value=cost[row-1][start]+joined+delta*delta*.38f+(end==n?0:penalty[end])+(len<textSize*1.8f?21:0);
      if(advance[n]>width*2.5f)value+=shortfall*shortfall*4;
      
      if(value<cost[row][end]){cost[row][end]=value;prev[row][end]=start;}
     }
    }
   }
   // Prefer the selected length unless it would strand words or punctuation.
   int best=0,chosen=count;float low=Float.POSITIVE_INFINITY;
   for(int rows=1;rows<=count;rows++){
    float slack=(width-advance[n]/rows)/textSize;
    float value=cost[rows][n]-rows*.38f*slack*slack+(count-rows)*32;
    if(value<low){low=value;chosen=rows;best=n;}
   }
   count=chosen;
   float dots=p.measureText("…");
   for(int end=1;best!=n&&end<n;end++){
    if(penalty[end]>=45)continue;
    float loss=(maxWidth-advance[end])/textSize;
    if(!stop[end]&&advance[end]-advance[prev[count][end]]+dots>width)continue;
    float value=cost[count][end]+loss*.9f+(stop[end]?3:18);
    if(value<low){low=value;best=end;}
   }
   if(best==0){lines.add(TextUtils.ellipsize(rest,new android.text.TextPaint(p),width,TextUtils.TruncateAt.END).toString());return;}
   int end=best;
   for(int row=count;row>0;row--){
    int start=prev[row][end];String line=rest.substring(offsets[start],offsets[end]).trim();
    if(row==count&&best<n&&!stop[end]){
     line=line.replaceFirst("[，、；,;]+$","");

     line=line+"…";
    }
    if(!line.isEmpty())lines.add(origin,line);end=start;
   }
  }
  protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight();int b=s.bg;
   int[] bg={0xfffff2da,0xffe1f1ff,0xff525a60,0xffffdfe9,0xff1e2635,0xfff1fae8,0xff464350,0xfffcf5e8,0xfffff1b6,0xffe6f0f7,0xffeaf1dd,0xffffe7e1,0xfff8f2e6};
   int[] fg={0xff513527,0xff173968,-1,0xff67324b,0xffffe7b5,0xff224d39,-1,0xff392d21,0xff483420,0xff243443,0xff22432e,0xff532e29,0xff322f2d};
   c.drawColor(bg[b]);p.setShader(null);p.setStyle(Paint.Style.FILL);p.setAlpha(255);
   if(image!=null){
    float z=Math.max(w/image.getWidth(),h/image.getHeight());
    float x=(w-image.getWidth()*z)/2,y=(h-image.getHeight()*z)/2;
    c.drawBitmap(image,null,new RectF(x,y,w-x,h-y),p);c.drawColor(0x68000000);
   }else if(b==0||b==1||b==5){
    p.setColor(b==1?0x185b87b0:b==5?0x25347c45:0x09a07733);
    p.setStrokeWidth(1);
    float gap=b==1?a.dp(16):b==5?a.dp(25):a.dp(4);
    for(float y=gap;y<h;y+=gap)c.drawLine(0,y,w,y,p);
    if(b==1)for(float x=gap;x<w;x+=gap)c.drawLine(x,0,x,h,p);
   }else if(b==3||b==4){
    p.setShader(new LinearGradient(0,h,w,0,b==3?0xffefb5c8:0xff16202b,b==3?0xfffff3d9:0xff435064,Shader.TileMode.CLAMP));
    c.drawRect(0,0,w,h,p);p.setShader(null);
   }
   boolean paper=b>=7&&image==null;
   if(paper)Paper.paint(c,w,h,b,s.pet==0,lineHeight,lines.size());
   boolean left=(b==1||b==3||b==5||paper)&&image==null;
   float header=s.pet==0?0:Math.min(w*.275f,h*.27f);
   p.setAlpha(255);
   boolean below=s.pet!=0&&slot()>=3;
   if(s.pet!=0){
    int slot=slot()%3;
    float x=w*(slot==0?.21f:slot==1?.5f:.79f);
    float y=below?h-header*.56f:header*.56f,sz=header*1.04f;
    if(sticker!=null){
     c.save();c.rotate(slot==0?-8:slot==2?8:0,x,y);
     float scale=sz/Math.max(sticker.getWidth(),sticker.getHeight());
     float dx=sticker.getWidth()*scale/2,dy=sticker.getHeight()*scale/2;
     c.drawBitmap(sticker,null,new RectF(x-dx,y-dy,x+dx,y+dy),p);c.restore();
    }
    p.setTypeface(Typeface.DEFAULT);p.setColor(0xffffb231);p.setTextSize(header*.29f);
    c.drawText("✦",w*(slot==0?.73f:.12f),y+header*.13f,p);
    p.setColor(0xffed8275);p.setTextSize(header*.22f);c.drawText("✧",w*(slot==2?.37f:.83f),y-header*.05f,p);
   }
   p.setTypeface(face);p.setTextSize(textSize);
   if(paper&&header==0&&(b==7||b==10||b==11))header=h*.13f;
   float y=(below?0:header)+(h-header-lines.size()*lineHeight)/2+lineHeight*.75f;
   for(int j=0;j<lines.size();j++,y+=lineHeight){
    String line=lines.get(j);float length=p.measureText(line),x=paper?w*(b==9?.175f:b==12?.145f:.105f):left?w*.09f:(w-length)/2;
    if(paper&&b==7&&j==lines.size()-1){
     Paint ink=new Paint(3);ink.setStyle(Paint.Style.STROKE);ink.setColor(0xffefd078);ink.setStrokeWidth(w*.012f);ink.setStrokeCap(Paint.Cap.ROUND);
     c.drawArc(x+length-Math.min(length,w*.21f),y+textSize*.20f,x+length,y+textSize*.60f,200,118,false,ink);
    }
    boolean mark=j==Math.min(1,lines.size()-1)&&image==null&&b!=4&&!paper;
    if(mark){
     p.setColor(b==0?0xfff16c50:b==3?0x99ff819b:0xc9ffda62);
     c.save();c.rotate(-1.3f,x,y);
     c.drawRoundRect(x,y+textSize*(b==0?.16f:-.28f),x+length,y+textSize*.24f,4,4,p);c.restore();
    }
    p.setColor(image!=null?-1:mark&&b==0?0xffbc4428:fg[b]);c.drawText(line,x,y,p);
   }
  }
 }
 LinearLayout content;
 FrameLayout preview;
 ScrollView scroll;
 LinearLayout page(String title,String right,Runnable go){
  LinearLayout b=a.box(true),bar=a.box(false);a.add(bar,a.ux.icon("back",a.BLACK,"返回",a::onBackPressed),60,52,0);
  a.add(bar,a.txt(title,19,a.BLACK,true),0,52,1);
  a.add(bar,a.action(right,16,a.RED,go),60,52,0);a.add(b,bar,MATCH_PARENT,52,0);
  scroll=new ScrollView(a);content=a.box(true);content.setPadding(a.dp(15),a.dp(12),a.dp(15),a.dp(32));scroll.addView(content);scroll.setBackgroundColor(a.BG);
  a.add(b,scroll,MATCH_PARENT,0,1);
  preview=new FrameLayout(a);preview.setBackground(a.bg(a.WHITE,16));preview.setClipToOutline(true);
  a.add(content,preview,MATCH_PARENT,248,0);
  return b;
 }
 TextView previewCount;
 int previewLimit(){
  return unified&&draft==null?Math.max(232,Math.min(348,a.getResources().getConfiguration().screenHeightDp*42/100)):232;
 }
 static String rangeText(int lo,int hi){return lo==hi?"固定 "+lo+" 行":lo+"–"+hi+" 行";}
 void render(Style s){
  preview.removeAllViews();
  String demo="允许自己慢慢来。花有花期，你有节奏。今天也要好好吃饭，早点睡觉。给自己留一点发呆的时间。";
  if(s==draft||unified){
   Style copy=new Style(effective(s).json());copy.min=copy.max;
   demo+="傍晚绕过那条熟悉的小路，在桥边停一停，看远处的灯一点点亮起来。路边的桂花已经开了，风吹过树梢，空气里有淡淡的甜味。小巷里还有一家亮着灯的书店，门口的猫打了个哈欠。挑一本喜欢的书，回家泡一杯茶，今天就这样慢慢过完。";
   Art art=new Art(copy,demo,0);fit(art,previewLimit());preview.addView(art);
   if(s==draft)enableDrag(art,pos->{draft.position=pos;positionLabel();});
   if(previewCount!=null)previewCount.setText("预览 "+copy.max+" 行  ·  短文按内容自然排版");
  }else{
   Art art=new Art(s,demo,Style.mix(201,sample));fit(art,previewLimit());preview.addView(art);
  }
 }
 void button(String label,Runnable go){
  TextView v=a.action(label,15,a.BLACK,go);v.setBackground(a.bg(a.WHITE,12));a.space(content,8);a.add(content,v,MATCH_PARENT,48,0);
 }
 final List<TextView> rangeLabels=new ArrayList<>();
 void list(){
  rangeLabels.clear();
  LinearLayout b=page("文字封面","＋ 新建",()->edit(-1));
  draft=null;previewCount=a.txt("",12,a.GRAY,false);
  preview.getLayoutParams().height=a.dp(previewLimit()+16);
  LinearLayout modes=a.ux.tabs(new String[]{"统一设置","按样式设置"},unified?0:1,i->setMode(i==0));
  modes.setBackground(a.bg(a.WHITE,16));content.addView(modes,0);
  render(styles.get(previewIndex));
  if(unified){
   LinearLayout range=a.box(true),header=a.box(false);range.setBackground(a.bg(a.WHITE,14));
   a.add(header,a.txt("随机行数",15,a.BLACK,true),0,44,1);
   TextView low=a.txt("",14,a.RED,true),high=a.txt("",14,a.RED,true);
   a.add(header,low,88,44,0);a.add(header,high,88,44,0);
   a.add(range,header,MATCH_PARENT,44,0);a.add(range,new LineRange(low,high),MATCH_PARENT,60,0);
   a.add(range,previewCount,MATCH_PARENT,32,0);a.space(content,8);a.ux.put(content,range);
   a.add(content,a.txt("自动保存 · 各样式原行数保留，手动封面不变",12,a.GRAY,false),MATCH_PARENT,38,0);
  }
  button("预览下一套样式   ›",()->{sample++;previewIndex=(previewIndex+1)%styles.size();render(styles.get(previewIndex));});
  a.add(content,a.txt("新封面从已启用样式中抽取，原图优先",12,a.GRAY,false),MATCH_PARENT,44,0);
  a.add(content,a.txt("已有底图与摘录保留，可在笔记「…」中单独编辑",12,a.GRAY,false),MATCH_PARENT,26,0);
  for(boolean paper:new boolean[]{true,false}){
   int n=0,on=0;
   for(Style st:styles)if(st.paper==paper){n++;if(st.enabled)on++;}
   if(n==0)continue;
   LinearLayout group=a.box(false);TextView title=a.txt(paper?"简洁便笺":"其他样式",17,a.BLACK,true);title.setGravity(Gravity.CENTER_VERTICAL);a.add(group,title,0,48,1);
   boolean enable=on<n;
   a.add(group,a.action(enable?"整组启用":"整组关闭",14,a.RED,()->{
    if(!enable&&active.stream().allMatch(st->st.paper==paper)){a.toast("请先启用另一组中的样式");return;}
    int y=scroll.getScrollY();for(Style st:styles)if(st.paper==paper)st.enabled=enable;
    save();list();scroll.post(()->scroll.scrollTo(0,y));
   }),90,48,0);a.add(content,group,MATCH_PARENT,48,0);
   for(int i=0;i<styles.size();i++){
   if(styles.get(i).paper!=paper)continue;
   int idx=i;Style s=styles.get(i);LinearLayout line=a.box(false);line.setBackground(a.bg(a.WHITE,12));line.setClipToOutline(true);
   a.add(line,new Art(s,"慢慢来",sample),68,82,0);
   LinearLayout info=a.box(true);
   a.add(info,a.txt(s.name,16,a.BLACK,true),MATCH_PARENT,32,0);
   String family=s.face.isEmpty()?Style.FONT[s.font]:Notes.cut(FontPage.name(this,s.face),10);
   TextView meta=a.txt(family+" · "+rangeText(unified?minLines:s.min,unified?maxLines:s.max),13,a.GRAY,false);
   meta.setTag(family);rangeLabels.add(meta);a.add(info,meta,MATCH_PARENT,25,0);
   a.add(line,info,0,80,1);
   line.setOnClickListener(v->edit(idx));
   Switch toggle=a.toggle("启用"+s.name,s.enabled);
   toggle.setOnClickListener(v->{
    if(!toggle.isChecked()&&active.size()==1){toggle.setChecked(true);a.toast("请至少保留一套启用样式");return;}
    s.enabled=toggle.isChecked();save();int y=scroll.getScrollY();list();scroll.post(()->scroll.scrollTo(0,y));
   });
   a.add(line,toggle,62,54,0);a.add(content,line,MATCH_PARENT,82,0);a.space(content,8);
  }
  }
  a.show(b,6);
 }
 void edit(int idx){
  panel=0;editIndex=idx;draft=idx==-1?new Style("新样式",3,1,4):new Style(styles.get(idx).json());editor();
 }
 void picker(String title,String[] names,int selected,java.util.function.IntConsumer done){
  new ViAlert(a).setTitle(title).setSingleChoiceItems(names,selected,(d,i)->{d.dismiss();done.accept(i);editor();}).show();
 }
 Typeface font(String key){
  if(FontPage.ROUND.equals(key))return a.regular;
  if(!FontPage.imported(key))return null;
  Typeface got=faces.get(key);
  if(got==null)try{
   got=new Typeface.Builder(file(key)).build();
   if(got!=null)faces.put(key,got);
  }catch(RuntimeException ignored){}
  return got;
 }
 void checkFace(Style s){
  if(!s.face.isEmpty()&&!FontPage.ROUND.equals(s.face)&&(!FontPage.imported(s.face)||!file(s.face).isFile()))s.face="";
 }
 class LineRange extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  final TextView low,high;
  final boolean global=draft==null;
  final Style model=global?effective(styles.get(previewIndex)):draft;
  void persist(){
   if(!global||minLines==model.min&&maxLines==model.max)return;
   minLines=model.min;maxLines=model.max;
   a.prefs.edit().putInt(pref+"-lo",minLines).putInt(pref+"-hi",maxLines).apply();refresh();
   for(TextView label:rangeLabels)label.setText(label.getTag()+" · "+rangeText(minLines,maxLines));
  }
  int active;float start;
  LineRange(TextView l,TextView h){
   super(a);low=l;high=h;setClickable(true);
   low.setOnClickListener(v->choose(true));high.setOnClickListener(v->choose(false));
   update(false);
  }
  void choose(boolean min){
   String[] labels=new String[18];for(int i=0;i<18;i++)labels[i]=(i+1)+" 行";
   new ViAlert(a).setTitle(min?"最少行数":"最多行数").setSingleChoiceItems(labels,(min?model.min:model.max)-1,(d,i)->{
    if(min){model.min=i+1;model.max=Math.max(model.min,model.max);}
    else{model.max=i+1;model.min=Math.min(model.min,model.max);}
    update(min);persist();d.dismiss();
   }).show();
  }
  float pos(int n){return a.dp(23)+(getWidth()-2*a.dp(23))*(n-1)/17f;}
  void update(boolean min){
   low.setText("最少 "+model.min+" 行");high.setText("最多 "+model.max+" 行");
   setContentDescription("随机行数 "+model.min+" 至 "+model.max+" 行");
   Art art=(Art)preview.getChildAt(0);
   art.s.min=art.s.max=min?model.min:model.max;fit(art,previewLimit());
   previewCount.setText("预览 "+art.s.max+" 行  ·  短文按内容自然排版");art.compose();art.invalidate();invalidate();
  }
  void move(float x){
   if(active==0){
    if(Math.abs(x-start)<a.dp(2))return;
    active=x<start?-1:1;
   }
   int n=Math.max(1,Math.min(18,1+Math.round((x-pos(1))*17/Math.max(1,pos(18)-pos(1)))));
   int l=model.min,h=model.max;
   if(active<0)model.min=Math.min(n,h);else model.max=Math.max(n,l);
   if(l!=model.min||h!=model.max)update(active<0);
  }
  public boolean onTouchEvent(MotionEvent e){
   float x=e.getX();
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     getParent().requestDisallowInterceptTouchEvent(true);start=x;
     float l=pos(model.min),r=pos(model.max);
     active=l==r&&Math.abs(x-l)<a.dp(13)?0:x<(l+r)/2?-1:1;
     setPressed(true);move(x);if(active!=0)update(active<0);break;
    case MotionEvent.ACTION_MOVE:move(x);break;
    case MotionEvent.ACTION_UP:move(x);performClick();finish();break;
    case MotionEvent.ACTION_CANCEL:finish();break;
   }
   return true;
  }
  void finish(){persist();active=0;setPressed(false);getParent().requestDisallowInterceptTouchEvent(false);invalidate();}
  public boolean performClick(){super.performClick();return true;}
  protected void onDraw(Canvas c){
   float y=a.dp(19),l=pos(model.min),r=pos(model.max);
   p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(a.dp(4));
   p.setColor(a.dark?0xff45454d:0xffe6e6ec);c.drawLine(pos(1),y,pos(18),y,p);
   p.setColor(a.RED);c.drawLine(l,y,r,y,p);
   p.setTextAlign(Paint.Align.CENTER);p.setTextSize(a.dp(12));
   for(int i=1;i<=18;i++){
    boolean selected=i>=model.min&&i<=model.max;
    p.setColor(selected?a.WHITE:a.GRAY);c.drawCircle(pos(i),y,a.dp(1),p);
    if(i!=1&&i%3!=0)continue;
    p.setColor(selected?a.RED:a.GRAY);c.drawText(""+i,pos(i),a.dp(49),p);
   }
   for(int side=-1;side<=1;side+=2){
    float x=side<0?l:r;
    if(active==side){p.setColor((a.RED&0xffffff)|0x28000000);c.drawCircle(x,y,a.dp(17),p);}
    p.setColor(a.RED);c.drawCircle(x,y,a.dp(10),p);p.setColor(a.WHITE);c.drawCircle(x,y,a.dp(7),p);
   }
  }
 }
 int panel;
 LinearLayout samples;
 TextView selectedName,remove;
 final TextView[] tabs=new TextView[3];
 HorizontalScrollView strip;
 final Set<String> photos=new TreeSet<>(),icons=new TreeSet<>();
 TextView importIcon;
 void readPhotos(){
  icons.clear();
  String[] symbols=dir.list((d,n)->n.startsWith("p_"));
  if(symbols!=null)Collections.addAll(icons,symbols);
  photos.clear();
  String[] keys=dir.list((d,n)->n.startsWith("i_"));
  if(keys!=null)Collections.addAll(photos,keys);
 }
 void palette(){
  LinearLayout box=a.ux.col();box.setBackground(a.bg(a.WHITE,16));a.ux.pad(box,10,10);
  LinearLayout bar=a.ux.row();bar.setBackground(a.bg(a.BG,12));a.ux.pad(bar,3,3);
  String[] titles={"固定图案","背景","我的图片"};
  for(int j=0;j<3;j++){
   int index=j;tabs[j]=a.action(titles[j],14,a.BLACK,()->showPanel(index));
   a.add(bar,tabs[j],0,40,1);
  }
  a.ux.put(box,bar);a.space(box,10);
  strip=new HorizontalScrollView(a);strip.setHorizontalScrollBarEnabled(false);
  samples=a.ux.row();strip.addView(samples);a.ux.add(box,strip,MATCH_PARENT,106);
  LinearLayout info=a.ux.row();selectedName=a.ux.text("",12,a.GRAY,false);a.ux.ell(selectedName,1);
  a.ux.add(info,selectedName,0,40);
  importIcon=a.ux.inline(a.action("导入图标",13,a.RED,()->pick(false,true)),"plus",16);
  a.ux.add(info,importIcon,88,42);
  remove=a.action("删除图片",13,a.dark?0xffffa4b7:0xffbb3451,this::confirmDelete);
  a.ux.add(info,remove,78,42);a.ux.put(box,info);
  a.space(content,8);a.ux.put(content,box);showPanel(panel);
 }
 void showPanel(int next){
  panel=next;
  for(int i=0;i<tabs.length;i++){
   boolean on=i==next;tabs[i].setSelected(on);tabs[i].setTextColor(on?a.RED:a.GRAY);
   tabs[i].setBackground(on?a.bg(a.soft,10):null);
  }
  samples.removeAllViews();
  if(next==2){
   tile("添加图片",a.ux.tintIcon("plus"),null,()->pick(false));
   for(String path:photos){
    ImageView img=new ImageView(a);img.setScaleType(ImageView.ScaleType.CENTER_CROP);
    img.setTag(path);
    tile(label(path),img,path,()->{draft.photo=path;applySample();});
   }
   strip.setOnScrollChangeListener((v,x,y,ox,oy)->loadVisible());
  }else{
   strip.setOnScrollChangeListener((v,x,y,ox,oy)->loadVisible());
   String[] names=next==0?Style.PET:Style.BG;
   for(int i=0;i<names.length;i++){
    if(next==0&&i==1)for(String path:icons){
     ImageView thumb=new ImageView(a);thumb.setScaleType(ImageView.ScaleType.FIT_CENTER);thumb.setTag(path);
     a.ux.pad(thumb,7,7);
     tile(label(path),thumb,path,()->{draft.icon(path);applySample();});
    }
    int n=i;Style swatch=new Style(names[i],next==0?0:i,0,next==0?i:0);
    View sample;
    if(next==1)sample=new Art(swatch,"",0);
    else if(i==0)sample=a.txt("∅",25,a.GRAY,false);
    else sample=new Art(swatch,"",0){
     protected void onDraw(Canvas c){
      if(sticker==null)return;
      float size=Math.min(getWidth(),getHeight())*.78f,x=(getWidth()-size)/2,y=(getHeight()-size)/2;
      c.drawBitmap(sticker,null,new RectF(x,y,x+size,y+size),p);
     }
    };
    tile(names[i],sample,n,()->{
     if(next==0){draft.icon="";draft.pet=n;}else{draft.bg=n;draft.photo="";}
     applySample();
    });
   }
  }
  markSample(true);
 }
 void tile(String title,View sample,Object id,Runnable click){
  LinearLayout tile=a.ux.col();tile.setGravity(Gravity.CENTER);tile.setTag(id);
  tile.setContentDescription(title);tile.setOnClickListener(v->click.run());
  a.ux.round(sample,9);a.ux.add(tile,sample,66,66);
  TextView name=a.txt(title,11,a.BLACK,false);a.ux.ell(name,1);a.ux.add(tile,name,70,26);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(a.dp(76),a.dp(102));lp.rightMargin=a.dp(6);samples.addView(tile,lp);
 }
 void applySample(){markSample(false);positionLabel();render(draft);}
 void markSample(boolean reset){
  Object id=panel==0?(draft.icon.isEmpty()?Integer.valueOf(draft.pet):draft.icon):draft.photo.isEmpty()?Integer.valueOf(draft.bg):draft.photo;
  View activeTile=null;
  for(int i=0;i<samples.getChildCount();i++){
   LinearLayout tile=(LinearLayout)samples.getChildAt(i);
   boolean on=id.equals(tile.getTag());tile.setSelected(on);
   android.graphics.drawable.GradientDrawable bg=a.bg(on?a.soft:a.BG,12);
   if(on){bg.setStroke(a.dp(2),a.RED);activeTile=tile;}
   tile.setBackground(bg);
   TextView name=(TextView)tile.getChildAt(1);
   name.setTextColor(on?a.RED:a.BLACK);name.setText((on?"✓ ":"")+tile.getContentDescription());
  }
  String bg=draft.photo.isEmpty()?Style.BG[draft.bg]:label(draft.photo);
  importIcon.setVisibility(panel==0?View.VISIBLE:View.GONE);
  String pattern=draft.icon.isEmpty()?Style.PET[draft.pet]:label(draft.icon);
  selectedName.setText(panel==2&&photos.isEmpty()?"可一次添加多张图片":"图案 · "+pattern+"    背景 · "+bg);
  remove.setText(panel==0?"删除图标":"删除图片");
  remove.setVisibility((panel==2&&!draft.photo.isEmpty())||(panel==0&&!draft.icon.isEmpty())?View.VISIBLE:View.GONE);
  HorizontalScrollView view=strip;View target=activeTile;
  view.post(()->{
   if(view!=strip||!view.isAttachedToWindow())return;
   if(reset)view.scrollTo(target==null?0:target.getLeft()-(view.getWidth()-target.getWidth())/2,0);
   loadVisible();
  });
 }
 void loadVisible(){
  if(panel==1)return;
  int start=Math.max(1,strip.getScrollX()/a.dp(82)-1);
  int end=Math.min(samples.getChildCount(),start+strip.getWidth()/a.dp(82)+5);
  for(int i=start;i<end;i++){
   View child=((LinearLayout)samples.getChildAt(i)).getChildAt(0);
   if(!(child instanceof ImageView))continue;
   ImageView img=(ImageView)child;
   String path=(String)img.getTag();if(path==null)continue;img.setTag(null);
   a.images.execute(()->{
    Bitmap b=loadLocal(path,192);
    if(b!=null)a.runOnUiThread(()->{if(img.isAttachedToWindow())img.setImageBitmap(b);});
   });
  }
 }
 void confirmDelete(){
  if(panel==0){
   String path=draft.icon;
   if(!icons.contains(path))return;
   new ViAlert(a).setTitle("删除这个图标？")
    .setMessage(label(path)+"\n\n仅删除 kukuO 内的副本。使用它的样式和封面将不再显示这个图案，保留背景和文字。立即生效。")
    .setNegativeButton("取消",null).setPositiveButton("删除",(d,i)->{
     if(!file(path).delete()){a.toast("图标删除失败");return;}
     icons.remove(path);a.cache.remove("art/"+path);
     for(Style s:styles)if(path.equals(s.icon))s.icon("");
     if(path.equals(draft.icon))draft.icon("");
     save();showPanel(0);applySample();
    }).show();
   return;
  }
  String path=draft.photo;
  if(!photos.contains(path))return;
  new ViAlert(a).setTitle("删除这张背景图片？")
   .setMessage(label(path)+"\n\n仅删除 kukuO 内的副本。所有笔记库中使用它的样式和固定封面将改用原有内置背景，文字和图案保留。此操作立即生效。")
   .setNegativeButton("取消",null).setPositiveButton("删除",(d,i)->deletePhoto(path)).show();
 }
 void deletePhoto(String path){
  if(!photos.contains(path)||!path.startsWith("i_")||!new File(path).getName().equals(path))return;
  if(!file(path).delete()){a.toast("图片删除失败");return;}
  photos.remove(path);a.cache.remove("art/"+path);
  for(Style s:styles)if(path.equals(s.photo))s.photo="";
  if(path.equals(draft.photo))draft.photo="";
  save();showPanel(2);render(draft);a.toast("已删除本地背景副本");
 }
 void editor(){
  LinearLayout b=page(editIndex<0?"新建样式":"编辑样式","保存",()->{
   if(editIndex<0){previewIndex=styles.size();styles.add(draft);}
   else{previewIndex=editIndex;styles.set(editIndex,draft);}
   draft=null;save();list();a.toast("样式已保存");
  });
  previewCount=a.txt("",12,a.GRAY,false);render(draft);
  position=a.action("",13,a.RED,()->positionMenu(draft,pos->{draft.position=pos;positionLabel();render(draft);}));
  positionLabel();a.ux.add(content,position,MATCH_PARENT,42);
  palette();
  button("名称   ·   "+draft.name,()->a.ask("样式名称",draft.name,t->{if(!t.isEmpty())draft.name=Notes.cut(t,20);editor();}));
  if(unified){
   a.add(content,a.txt("统一设置 · "+rangeText(minLines,maxLines)+" · 可在文字封面页切换",13,a.GRAY,false),MATCH_PARENT,48,0);
  }else{
  LinearLayout range=a.box(true),header=a.box(false);range.setBackground(a.bg(a.WHITE,14));a.space(content,8);
  a.add(header,a.txt("随机行数",15,a.BLACK,true),0,44,1);
  TextView low=a.txt("",14,a.RED,true),high=a.txt("",14,a.RED,true);
  a.add(header,low,83,44,0);a.add(header,high,83,44,0);a.spaceHorizontal(header,8);
  a.add(range,header,MATCH_PARENT,44,0);a.add(range,new LineRange(low,high),MATCH_PARENT,60,0);
  a.add(range,previewCount,MATCH_PARENT,30,0);
  a.space(range,5);a.add(content,range,MATCH_PARENT,WRAP_CONTENT,0);
  a.add(content,a.txt("行数适用于本样式的已有封面，底图与摘录不变",12,a.GRAY,false),MATCH_PARENT,32,0);
  }
  String faceName=draft.face.isEmpty()?Style.FONT[draft.font]:FontPage.name(this,draft.face);
  button("字体与字号   ·   "+Notes.cut(faceName,12)+"  "+draft.size+"   ›",()->new FontPage(a,draft).show());
  if(editIndex>=0)button("删除此样式",()->{
   if(active.size()==1&&styles.get(editIndex).enabled){a.toast("请至少保留一套启用样式");return;}
   new ViAlert(a).setMessage("删除这套样式？关联的封面下次显示时会从启用的样式中重新抽取，保留原摘录。").setNegativeButton("取消",null).setPositiveButton("删除",(d,i)->{
    styles.remove(editIndex);previewIndex=0;save();list();
   }).show();
  });
  a.show(b,7);
 }
 void pick(boolean font){pick(font,false);}
 void pick(boolean font,boolean icon){
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(font?"*/*":"image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  a.startActivityForResult(i,icon?10:font?8:9);
 }
 void receive(Intent data,boolean font){receive(data,font,false);}
 void receive(Intent data,boolean font,boolean icon){
  FontPage library=a.fontPage;Style target=draft;List<Uri> uris=new ArrayList<>();ClipData clip=data.getClipData();
  if(clip!=null)for(int j=0;j<clip.getItemCount();j++)uris.add(clip.getItemAt(j).getUri());
  else if(data.getData()!=null)uris.add(data.getData());
  a.toast("正在导入…");
  a.io.execute(()->{
   int count=0;String last="";Bitmap validated=null;
   for(Uri u:uris){
    File f=null;
    try{
     if(!"content".equals(u.getScheme()))continue;
     String name="素材";
     try(android.database.Cursor c=a.getContentResolver().query(u,new String[]{"_display_name"},null,null,null)){
      if(c!=null&&c.moveToFirst()){
       String raw=c.getString(0).replace('/','-');
       name=Notes.cut(raw,42);
      }
     }
     String key=(icon?"p_":font?"f_":"i_")+UUID.randomUUID()+"_"+name;
     f=file(key);
     try(InputStream in=a.getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(f)){
      byte[] buf=new byte[32768];int total=0,n;
      while((n=in.read(buf))!=-1){total+=n;if(total>32*1024*1024)throw new IOException();out.write(buf,0,n);}
     }
     if(font){
      if(new Typeface.Builder(f).build()==null)throw new IOException();
     }
     else{
      Bitmap test=icon?loadLocal(key,384):loadPicture(key);if(test==null)throw new IOException();
      // Only the last valid import becomes the current preview. Reuse its
      // already sampled pixels instead of decoding the same file twice.
      if(validated!=null)validated.recycle();
      validated=test;
     }
     count++;last=key;
    }catch(Exception e){if(f!=null)f.delete();}
   }
   String selected=last;int done=count;Bitmap ready=validated;
   a.runOnUiThread(()->{
    if(font&&library!=null){
     if(a.fontPage!=library)return;
     if(done>0)library.importedFace(selected);
    }else{
     if(a.screen!=7||draft!=target||target==null)return;
     if(done>0){
      if(ready!=null)a.cache.put("art/"+selected,ready);
      if(icon){draft.icon(selected);readPhotos();panel=0;}
      else if(font)draft.face=selected;
      else{draft.photo=selected;readPhotos();panel=2;}
      editor();
     }
    }
    a.toast("已导入 "+done+" / "+uris.size()+" 项"+(done<uris.size()?"，请检查格式和大小":""));
   });
  });
 }
}
