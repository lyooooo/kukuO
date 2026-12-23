package app.weizhuang.biji;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Build;
import android.view.*;
import android.webkit.WebView;
import android.widget.*;
import java.util.ArrayList;
import java.io.*;
import java.util.concurrent.*;
import org.json.*;
import static android.view.ViewGroup.LayoutParams.*;

final class ImageExport {
 final Main a;
 final Experience x;
 final View owner;
 final Rect visible=new Rect();
 final ArrayList<Integer> tops=new ArrayList<>(),ends=new ArrayList<>();
 final ArrayList<String> labels=new ArrayList<>();
 final android.util.SparseArray<CharSequence> quotes=new android.util.SparseArray<>();
 static final class Item {
  final int depth;final String marker;final CharSequence text;
  Item(JSONArray row)throws JSONException{
   depth=row.getInt(0);marker=row.getString(1);
   String html=row.getString(2);
   CharSequence body=html.indexOf('<')<0&&html.indexOf('&')<0?html:
    android.text.Html.fromHtml(html,android.text.Html.FROM_HTML_MODE_COMPACT);
   int n=body.length();while(n>0&&body.charAt(n-1)=='\n')n--;
   text=body.subSequence(0,n);
  }
 }
 final android.util.SparseArray<ArrayList<Item>> lists=new android.util.SparseArray<>();
 void listBlock(int index,JSONArray rows)throws JSONException{
  ArrayList<Item> items=new ArrayList<>();
  StringBuilder plain=new StringBuilder();
  for(int i=0;i<rows.length();i++){
   Item item=new Item(rows.getJSONArray(i));items.add(item);
   if(i>0)plain.append('\n');
   plain.append(item.marker).append(' ').append(item.text);
  }
  lists.put(index,items);lines.set(index,plain.toString());
 }
 void quoteBlock(int index,String html){
  if(html.isEmpty()){quotes.put(index,"");return;}
  android.text.Spanned value=android.text.Html.fromHtml(html,android.text.Html.FROM_HTML_MODE_COMPACT);
  int end=value.length();
  while(end>0&&value.charAt(end-1)=='\n')end--;
  if(end>0){
   quotes.put(index,value.subSequence(0,end));
   lines.set(index,value.subSequence(0,end).toString());
  }
 }
 Picture source;
 // Resolve the page at native pixels before applying export scaling or padding.
 // Recording WebView into Picture can replay backgrounds in a different coordinate space.
 WebView page;
 int pageWidth,pageHeight;
 final ArrayList<RectF> ruleBounds=new ArrayList<>();
 final ArrayList<Integer> ruleColors=new ArrayList<>();
 static long nextToken;
 final long ruleToken=++nextToken;
 boolean measuring;
 void readRules(JSONArray data)throws JSONException{
  double scale=pageWidth/data.getDouble(0);
  JSONArray rules=data.getJSONArray(1);
  ruleBounds.clear();ruleColors.clear();
  for(int i=0;i<rules.length();i++){
   JSONArray line=rules.getJSONArray(i);
   float l=(float)(line.getDouble(0)*scale),t=(float)(line.getDouble(1)*scale);
   ruleBounds.add(new RectF(l,t,l+(float)(line.getDouble(2)*scale),t+(float)(line.getDouble(3)*scale)));
   ruleColors.add(line.getInt(4));
  }
 }
 void prepareRules(Dialog dialog){
  if(page==null)return;
  measuring=true;
  page.evaluateJavascript("prepareExportRules("+ruleToken+")",raw->{
   if(!dialog.isShowing()||page!=a.reader)return;
   try{readRules(new JSONArray(raw));}
   catch(JSONException|RuntimeException error){dialog.dismiss();waitMessage();return;}
   if(ruleBounds.isEmpty()){measuring=false;refresh(toEnd);return;}
   Runnable aligned=()->{
    if(!measuring||!dialog.isShowing()||page!=a.reader)return;
    measuring=false;refresh(toEnd);
   };
   // Some devices throttle compositing behind a fullscreen dialog. JS has already
   // forced layout, so a delayed software draw can still proceed in that case.
   image.postDelayed(aligned,900);
   // The next software draw must not contain the old composited decorations.
   page.postVisualStateCallback(ruleToken,new WebView.VisualStateCallback(){
    public void onComplete(long id){
     image.removeCallbacks(aligned);aligned.run();
    }
   });
   page.invalidate();
  });
 }
 void restoreRules(){
  if(page!=null&&page==a.reader)page.evaluateJavascript("restoreExportRules("+ruleToken+")",null);
 }
 void drawRules(Canvas out,int from,int to){
  if(ruleBounds.isEmpty())return;
  Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  out.save();out.clipRect(0,0,pageWidth,to-from);out.translate(0,-from);
  for(int i=0;i<ruleBounds.size();i++){
   RectF rect=ruleBounds.get(i);
   if(rect.bottom<=from||rect.top>=to)continue;
   paint.setColor(ruleColors.get(i));out.drawRect(rect,paint);
  }
  out.restore();
 }

 int sourceWidth(){return page==null?source.getWidth():pageWidth;}
 int sourceHeight(){return page==null?source.getHeight():pageHeight;}
 void drawSection(Canvas out,int from,int to,int paper){
  if(page==null){
   out.save();out.translate(0,-from);out.drawPicture(source);out.restore();return;
  }
  if(page!=a.reader||page.getWidth()!=pageWidth||page.getHeight()!=pageHeight||
     !page.isAttachedToWindow())throw new IllegalStateException("Reader layout changed");
  raster(out,page,from,to,paper);
  drawRules(out,from,to);
 }
 Bitmap scratch;
 void raster(Canvas out,View view,int from,int to,int paper){
  int w=view.getWidth();
  if(w<=0||from<0||to<=from||to>view.getHeight())throw new IllegalArgumentException();
  // Reuse a bounded strip, including one overlap row for bilinear filtering.
  int step=Math.max(1,1048576/w-2);
  Rect clip=out.getClipBounds();
  int first=Math.max(from,from+clip.top-2),last=Math.min(to,from+clip.bottom+2);
  if(first>=last)return;
  int needed=Math.min(to-from,step+2);
  if(scratch==null||scratch.getWidth()!=w||scratch.getHeight()<needed){
   releaseScratch();scratch=Bitmap.createBitmap(w,needed,Bitmap.Config.ARGB_8888);
  }
  Bitmap pixels=scratch;
  Canvas raw=new Canvas(pixels);
  Paint filter=new Paint(Paint.FILTER_BITMAP_FLAG);
  Rect src=new Rect(),dst=new Rect();
  for(int y=first;y<last;){
    int end=Math.min(last,y+step),start=Math.max(from,y-1),stop=Math.min(to,end+1);
    pixels.eraseColor(paper);
    raw.save();
    raw.clipRect(0,0,w,stop-start);
    raw.translate(view.getScrollX(),view.getScrollY()-start);
    view.draw(raw);
    raw.restore();
    src.set(0,0,w,stop-start);dst.set(0,start-from,w,stop-from);
    out.save();out.clipRect(0,y-from,w,end-from);
    out.drawBitmap(pixels,src,dst,filter);
    out.restore();y=end;
   }
 }
 void releaseScratch(){if(scratch!=null){scratch.recycle();scratch=null;}}

 int first,last,seenFirst=-1,seenLast;
 boolean busy;
 ImageExport(Main host){a=host;x=a.ux;owner=a.root;}
 void start(){
  WebView web=a.reader;
  if(web==null){plain();return;}
  if(!a.attachmentsReady||!web.isShown()){waitMessage();return;}
  web.postVisualStateCallback(0,new WebView.VisualStateCallback(){
   public void onComplete(long id){
    if(owner!=a.root||web!=a.reader)return;
    web.evaluateJavascript("typeof exportBlocks==='function'?exportBlocks():null",raw->{
     if(owner!=a.root||web!=a.reader)return;
     try{
      JSONArray data=new JSONArray(raw),rows=data.getJSONArray(1);
      page=web;pageWidth=web.getWidth();pageHeight=web.getHeight();
      if(pageWidth<1||pageHeight<1||data.getDouble(0)<=0){waitMessage();return;}
      double scale=pageWidth/data.getDouble(0);
      web.getLocalVisibleRect(visible);
      for(int i=0;i<rows.length();i++){
       JSONArray r=rows.getJSONArray(i);
       int end=(int)Math.ceil(r.getDouble(1)*scale);
       if(end>sourceHeight()+3){waitMessage();return;}
       int index=lines.size();
       block((int)Math.floor(r.getDouble(0)*scale),end,r.getString(2),r.isNull(3)?null:r.getString(3));
       if(lines.size()>index&&r.length()>4){
        if(r.optJSONArray(4)!=null)listBlock(index,r.getJSONArray(4));
        else quoteBlock(index,r.getString(4));
       }
      }
      ready();
     }catch(Exception|OutOfMemoryError ex){waitMessage();}
    });
   }
  });
 }
 void waitMessage(){a.toast("正文尚未准备好，请稍后重试");}
 void plain(){
  TextView t=a.plainReader;
  if(t==null||t.getLayout()==null||t.getWidth()==0){waitMessage();return;}
  android.text.Layout layout=t.getLayout();
  t.getLocalVisibleRect(visible);
  source=new Picture();Canvas c=source.beginRecording(t.getWidth(),t.getHeight());
  c.translate(t.getTotalPaddingLeft(),t.getTotalPaddingTop());layout.draw(c);source.endRecording();
  for(int i=0;i<layout.getLineCount();i++){
   String line=t.getText().subSequence(layout.getLineStart(i),layout.getLineEnd(i)).toString().trim();
   if(!line.isEmpty())block(t.getTotalPaddingTop()+layout.getLineTop(i),t.getTotalPaddingTop()+layout.getLineBottom(i),line,line);
  }
  ready();
 }
 void block(int top,int end,String label,String line){
  top=Math.max(0,top);end=Math.min(sourceHeight(),end);
  if(end<=top)return;
  if(top<visible.bottom&&end>visible.top){
   if(seenFirst<0)seenFirst=labels.size();seenLast=labels.size();
  }
  lines.add(line);tops.add(top);ends.add(end);labels.add((labels.size()+1)+" · "+label);
 }
 final ArrayList<String> lines=new ArrayList<>();
 String title="",date="",link="",caption="扫码阅读原文";
 boolean night=true,showTitle=true,showLogo=true,signed,original;
 com.google.zxing.common.BitMatrix code;
 TextView dateButton,left,right,theme,author,heading,logo,qr,style,hint;
 ImageView image;
 ScrollView scroll;
 Range range;
 Bitmap previewImage,mark;boolean markDark;Typeface book;
 void ready(){
  if(labels.isEmpty()){a.toast("暂无可导出的正文");return;}
  caption=a.prefs.getString(a.key+"qrCaption",caption);
  showLogo=a.prefs.getBoolean("shareLogo",true);
  night=a.prefs.getBoolean("shareNight",false);
  Store.Row note=a.history.peekLast();
  if(note!=null)title=Notes.title(note.title,note.path);
  java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("yyyy.MM.dd",java.util.Locale.ROOT);
  dates[0]=note==null?"":note.createdDate;
  dates[1]=note==null||note.mtime<=0?"":fmt.format(new java.util.Date(note.mtime));
  dates[2]=fmt.format(new java.util.Date());
  dateMode=a.prefs.getInt("shareDate",1);
  if(dates[dateMode].isEmpty()){
   if(dateMode==0)a.toast("未找到创建日期，本次使用"+(dates[1].isEmpty()?"今天":"最后修改日期"));
   dateMode=dates[1].isEmpty()?2:1;
  }
  date=dates[dateMode];
  first=seenFirst<0?0:seenFirst;last=seenFirst<0?Math.min(4,labels.size()-1):seenLast;
  choose();
 }
 final String[] dates={"","",""},dateNames={"创建时间","最后修改","今天"};
 int dateMode;
 void pickDate(){
  String[] options=new String[3];
  for(int i=0;i<3;i++)options[i]=dateNames[i]+"    "+(dates[i].isEmpty()?"未提供":dates[i]);
  new AlertDialog.Builder(a).setTitle("卡片日期").setSingleChoiceItems(options,dateMode,(d,i)->{
   if(dates[i].isEmpty()){a.toast(i==0?"请在笔记属性中填写 created 或创建时间":"该文件没有修改时间");return;}
   dateMode=i;date=dates[i];a.prefs.edit().putInt("shareDate",i).apply();d.dismiss();refresh(true);
  }).setNegativeButton("取消",null).show();
 }
 TextView chip(LinearLayout bar,Runnable click){
  TextView v=x.act("",13,a.BLACK,click);x.ell(v,1);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,a.dp(48),1);
  lp.setMargins(a.dp(3),a.dp(3),a.dp(3),a.dp(3));bar.addView(v,lp);return v;
 }
 void state(TextView v,boolean on){
  v.setSelected(on);v.setBackground(a.bg(on?a.soft:a.BG,14));v.setTextColor(on?a.RED:a.GRAY);
 }
 int lowIndex(){return direct?piece:first;}
 int highIndex(){return direct?pieceEnd:last;}
 int count(){return direct?pieces.size():labels.size();}
 void setBounds(int lo,int hi){
  if(direct){piece=lo;pieceEnd=hi;clipped=null;}
  else{first=lo;last=hi;}
 }
 void select(boolean start){
  String unit=direct?"句":"段";
  ArrayAdapter<String> rows=new ArrayAdapter<String>(a,android.R.layout.select_dialog_singlechoice,direct?pieces:labels){
   public View getView(int i,View recycled,ViewGroup parent){
    TextView row=(TextView)super.getView(i,recycled,parent);
    if(direct)row.setText((i+1)+" · "+getItem(i).trim());
    return row;
   }
  };
  new AlertDialog.Builder(a).setTitle(start?"从哪一"+unit+"开始":"到哪一"+unit+"结束")
   .setSingleChoiceItems(rows,start?lowIndex():highIndex(),(d,i)->{
    if(start)setBounds(i,Math.max(highIndex(),i));else setBounds(Math.min(lowIndex(),i),i);
    d.dismiss();refresh(!start);
   }).setNegativeButton("取消",null).show();
 }
 void editLink(){
  EditText field=new EditText(a);field.setSingleLine();field.setHint("https://");field.setText(link);
  field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
  LinearLayout fields=x.col();x.pad(fields,22,10);
  EditText legend=new EditText(a);legend.setSingleLine();legend.setHint("留空隐藏文案");legend.setText(caption);
  legend.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(12)});
  for(EditText input:new EditText[]{field,legend}){
   boolean address=input==field;
   String name=address?"公开链接":"二维码文案 · 最多 12 字";
   input.setContentDescription(name);input.setTextSize(15);
   TextView label=a.txt(name,13,a.GRAY,false);label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
   label.setTextColor(input.getHintTextColors());x.add(fields,label,MATCH_PARENT,32);x.add(fields,input,MATCH_PARENT,48);
  }
  ScrollView form=new ScrollView(a);form.addView(fields);
  AlertDialog d=new AlertDialog.Builder(a).setTitle("分享二维码").setMessage("仅填入可公开的网页地址，二维码会包含完整链接。")
   .setView(form).setPositiveButton("确定",null).setNegativeButton("取消",null)
   .setNeutralButton("移除",(v,i)->{code=null;link="";refresh(true);}).show();
  d.getButton(-1).setOnClickListener(v->{
   try{
    String value=field.getText().toString().trim();java.net.URI uri=new java.net.URI(value);
    if(!"https".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||value.length()>300)
     throw new IllegalArgumentException();
    com.google.zxing.common.BitMatrix matrix=ShareCard.qr(value);
    if(matrix.getWidth()>88)throw new IllegalArgumentException();
    caption=legend.getText().toString().replace('\n',' ').trim();
    a.prefs.edit().putString(a.key+"qrCaption",caption).apply();
    code=matrix;link=value;d.dismiss();refresh(true);
   }catch(Exception ex){field.setError("请使用较短的 HTTPS 网页链接");}
  });
 }
 TextView control(LinearLayout bar,String name,Runnable action){
  TextView t=x.act(name,13,a.BLACK,action);x.ell(t,1);t.setPadding(0,0,0,0);x.add(bar,t,0,44);return t;
 }
 // Free excerpts stay in the editor. Original blocks, including captured panels, never change.
 final ArrayList<String> pieces=new ArrayList<>();
 final ArrayList<Integer> origins=new ArrayList<>();
 int piece,pieceEnd,priorFirst=-1,priorLast=-1;
 String clipped;
 boolean direct;
 TextView freeTab,previous,next,exact;
 LinearLayout quick,steps;
 View freeLine;
 String excerpt(){
  if(clipped!=null)return clipped;
  StringBuilder out=new StringBuilder();
  for(int i=piece;i<=pieceEnd;i++){
   if(i>piece&&!origins.get(i).equals(origins.get(i-1)))out.append('\n');
   out.append(pieces.get(i));
  }
  return out.toString().trim();
 }
 void preparePieces(){
  if(!pieces.isEmpty())return;
  java.text.BreakIterator sentences=java.text.BreakIterator.getSentenceInstance(java.util.Locale.CHINA);
  java.text.BreakIterator chars=java.text.BreakIterator.getCharacterInstance(java.util.Locale.CHINA);
  for(int i=0;i<lines.size();i++){
   String text=lines.get(i);
   if(text==null||i==0&&title.equals(text))continue;
   text=text.trim();if(text.isEmpty())continue;
   sentences.setText(text);chars.setText(text);
   for(int start=0;start<text.length();){
    int end=sentences.following(start);
    if(end<=start)end=text.length();
    if(end-start>100){
     int stop=chars.preceding(start+97);
     if(stop>start)end=stop;
    }
    String s=text.substring(start,end);
    if(!s.isEmpty()){pieces.add(s);origins.add(i);}
    start=end;
   }
  }
 }
 void directMode(boolean on){
  if(on&&original)return;
  if(on&&!direct){
   preparePieces();
   if(pieces.isEmpty()){a.toast("没有可拖选的纯文字，请使用段落模式");return;}
   if(priorFirst!=first||priorLast!=last){
    priorFirst=first;priorLast=last;
    piece=0;while(piece+1<pieces.size()&&origins.get(piece)<first)piece++;
    pieceEnd=piece;clipped=null;
   }
  }
  direct=on;panel(false);refresh(false);
 }
 void step(int n){
  int span=pieceEnd-piece;
  int dst=Math.max(0,Math.min(pieces.size()-1-span,piece+n));
  if(dst==piece)return;
  setBounds(dst,dst+span);refresh(false);
 }
 void refine(){
  StringBuilder text=new StringBuilder();
  for(int i=origins.get(piece);i<=origins.get(pieceEnd);i++){
   String s=lines.get(i);
   if(s==null||s.trim().isEmpty()||i==0&&title.equals(s))continue;
   if(text.length()>0)text.append('\n');
   text.append(s);
  }
  TextView field=a.txt(text.toString(),16,a.BLACK,false);
  field.setGravity(Gravity.START);field.setTextIsSelectable(true);field.setLineSpacing(0,1.3f);
  field.setPadding(a.dp(22),a.dp(12),a.dp(22),a.dp(20));
  ScrollView box=new ScrollView(a);box.addView(field);
  AlertDialog d=new AlertDialog.Builder(a).setTitle("长按文字，拖动两端选取").setView(box)
    .setNegativeButton("取消",null).setPositiveButton("使用选文",null).show();
  box.setBackgroundColor(a.WHITE);
  d.getButton(-1).setOnClickListener(v->{
   int l=field.getSelectionStart(),r=field.getSelectionEnd();
   if(l<0||r<0||l==r){a.toast("请先长按选中文字");return;}
   String s=text.substring(Math.min(l,r),Math.max(l,r)).trim();
   if(s.isEmpty()||s.length()>10000){a.toast("请选择 1 至 10000 个字符");return;}
   clipped=s;d.dismiss();refresh(false);
  });
 }
 final View.OnTouchListener swipe=new View.OnTouchListener(){
  float anchor;
  public boolean onTouch(View v,MotionEvent event){
   if(!direct||styling||original)return false;
   int action=event.getActionMasked();
   if(action==MotionEvent.ACTION_DOWN){anchor=event.getY();return true;}
   if(action==MotionEvent.ACTION_MOVE){
    int amount=(int)((anchor-event.getY())/a.dp(34));
    if(amount!=0){step(amount);anchor-=amount*a.dp(34);}
   }
   return true;
  }
 };
 LinearLayout selection,appearance,limits;
 TextView card,rangeTab,styleTab;
 View rangeLine,styleLine;
 boolean styling;
 void panel(boolean design){
  styling=design&&!original;
  selection.setVisibility(styling?View.GONE:View.VISIBLE);
  appearance.setVisibility(styling?View.VISIBLE:View.GONE);
  boolean free=direct&&!styling;
  steps.setVisibility(direct?View.VISIBLE:View.GONE);
  quick.setVisibility(direct?View.GONE:View.VISIBLE);

  freeTab.setEnabled(!original);freeTab.setAlpha(original?.45f:1f);
  freeTab.setSelected(free);freeTab.setTextColor(free?a.RED:a.GRAY);
  freeLine.setVisibility(free?View.VISIBLE:View.INVISIBLE);
  rangeLine.setVisibility(styling||free?View.INVISIBLE:View.VISIBLE);
  styleLine.setVisibility(styling?View.VISIBLE:View.INVISIBLE);
  rangeTab.setTextColor(styling||free?a.GRAY:a.RED);
  styleTab.setTextColor(styling?a.RED:a.GRAY);
  rangeTab.setSelected(!styling&&!free);styleTab.setSelected(styling);
  styleTab.setEnabled(!original);styleTab.setAlpha(original?.45f:1f);
 }
 View tab(LinearLayout tabs,TextView label){
  LinearLayout cell=x.col();cell.setGravity(Gravity.CENTER);
  x.add(cell,label,MATCH_PARENT,46);
  View line=new View(a);line.setBackground(a.bg(a.RED,2));x.add(cell,line,24,3);
  x.add(tabs,cell,0,50);return line;
 }
 void choose(){
  boolean wide=a.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
  LinearLayout b=x.col(),top=x.row();b.setBackgroundColor(a.WHITE);x.pad(b,16,wide?4:10);
  x.add(top,x.act("取消",14,a.GRAY,x::dismiss),56,48);
  x.add(top,a.txt("分享图片",17,a.BLACK,true),0,48);split=x.act("分图",13,a.RED,()->{
   if(plan==null||busy)return;
   new AlertDialog.Builder(a).setTitle("导出方式")
    .setSingleChoiceItems(new String[]{"单张长图","分成 "+(breaks.length-1)+" 张"},separate?1:0,(d,i)->{
     separate=i==1;updateSplit();d.dismiss();
    }).show();
  });
  split.setVisibility(View.INVISIBLE);x.add(top,split,56,48);x.put(b,top);
  LinearLayout body=wide?x.row():x.col();x.add(b,body,MATCH_PARENT,0);
  LinearLayout preview=x.col();preview.setGravity(Gravity.CENTER_HORIZONTAL);preview.setBackground(a.bg(a.dark?a.BG:0xfff4f2fa,18));
  x.add(body,preview,wide?0:MATCH_PARENT,wide?MATCH_PARENT:0);
  a.space(preview,10);
  LinearLayout modes=x.row();modes.setBackground(a.bg(a.dark?a.soft:0xffe7e3f2,24));x.pad(modes,3,3);
  card=x.act("卡片",13,a.RED,()->{if(original){original=false;refresh(false);}});
  style=x.act("原文",13,a.GRAY,()->{if(!original){original=true;direct=false;refresh(false);}});
  x.add(modes,card,70,40);x.add(modes,style,70,40);x.put(preview,modes);
  modes.getLayoutParams().width=WRAP_CONTENT;
  scroll=new ScrollView(a);scroll.setFillViewport(true);scroll.setOnTouchListener(swipe);
  image=new ImageView(a);image.setAdjustViewBounds(true);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
  scroll.setOnScrollChangeListener((v,l,t,ol,ot)->{if(image.getDrawable() instanceof StripPreview)image.invalidate();});
  LinearLayout stage=x.col();stage.setGravity(Gravity.CENTER);x.pad(stage,12,10);
  x.put(stage,image);scroll.addView(stage,new ScrollView.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
  x.add(preview,scroll,MATCH_PARENT,0);
  hint=a.txt("",12,a.GRAY,false);x.add(preview,hint,MATCH_PARENT,38);
  LinearLayout panel=x.col();panel.setGravity(Gravity.CENTER_VERTICAL);
  if(wide)a.spaceHorizontal(body,12);
  x.add(body,panel,wide?0:MATCH_PARENT,wide?MATCH_PARENT:WRAP_CONTENT);
  LinearLayout tabs=x.row();
  rangeTab=x.act("段落选择",15,a.RED,()->directMode(false));freeTab=x.act("自由拖选",15,a.GRAY,()->directMode(true));styleTab=x.act("卡片样式",15,a.GRAY,()->panel(true));
  rangeLine=tab(tabs,rangeTab);freeLine=tab(tabs,freeTab);styleLine=tab(tabs,styleTab);x.put(panel,tabs);
  selection=x.col();appearance=x.col();appearance.setGravity(Gravity.CENTER_VERTICAL);
  int height=wide?148:168;
  x.add(panel,selection,MATCH_PARENT,height);x.add(panel,appearance,MATCH_PARENT,height);
  selection.setGravity(Gravity.CENTER_VERTICAL);
  limits=x.row();
  left=control(limits,"",()->select(true));right=control(limits,"",()->select(false));
  left.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);right.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);
  x.put(selection,limits);range=new Range();x.add(selection,range,MATCH_PARENT,52);
  quick=x.row();
  control(quick,"全文",()->{first=0;last=labels.size()-1;refresh(false);}).setBackground(a.bg(a.BG,14));
  if(seenFirst>=0){a.spaceHorizontal(quick,10);control(quick,"当前画面",()->{first=seenFirst;last=seenLast;refresh(false);}).setBackground(a.bg(a.BG,14));}
  x.put(selection,quick);
  steps=x.col();steps.setGravity(Gravity.CENTER);

  LinearLayout jump=x.row();
  previous=control(jump,"上一句",()->step(-1));
  exact=control(jump,"自由选字",this::refine);state(exact,true);
  next=control(jump,"下一句",()->step(1));
  x.put(steps,jump);x.put(selection,steps);
  LinearLayout tools=x.row(),details=x.row();
  theme=chip(tools,()->{night=!night;a.prefs.edit().putBoolean("shareNight",night).apply();refresh(false);});
  heading=chip(tools,()->{showTitle=!showTitle;refresh(false);});
  author=chip(tools,()->{signed=!signed;refresh(false);});
  x.put(appearance,tools);a.space(appearance,6);
  logo=chip(details,()->{showLogo=!showLogo;a.prefs.edit().putBoolean("shareLogo",showLogo).apply();refresh(true);});
  dateButton=chip(details,this::pickDate);qr=chip(details,this::editLink);x.put(appearance,details);
  for(TextView v:new TextView[]{heading,author,logo,qr})x.inline(v,"check",16);
  theme.setTextColor(a.RED);dateButton.setTextColor(a.RED);
  x.inline(theme,"theme",16);x.inline(dateButton,"clock",16);
  x.line(panel);a.space(panel,wide?4:12);
  LinearLayout actions=x.row();
  if(Build.VERSION.SDK_INT>=29){
   TextView save=x.inline(x.act("保存图片",15,a.RED,()->finish(true)),"download",18);
   save.setBackground(a.bg(a.soft,18));a.add(actions,save,0,48,2);a.spaceHorizontal(actions,12);
  }
  TextView send=x.inline(x.button("分享",()->finish(false)),"share",18);
  send.setBackground(a.bg(a.RED,18));a.add(actions,send,0,48,3);x.put(panel,actions);
  Dialog d=x.dialog=new Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  d.setContentView(b);Window w=d.getWindow();w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
  w.setGravity(Gravity.BOTTOM);d.setOnDismissListener(ignored->{if(x.dialog==d)x.dialog=null;closed=true;plan=null;layouts.evictAll();image.removeCallbacks(render);image.setImageDrawable(null);previewImage=null;releaseScratch();restoreRules();});
  d.show();w.setLayout(MATCH_PARENT,MATCH_PARENT);prepareRules(d);refresh(false);
 }
 final android.util.LruCache<String,android.text.StaticLayout> layouts=new android.util.LruCache<>(64);
 ExportPlan plan;
 TextView split;
 boolean separate,closed;
 int[] breaks;
 void updateSplit(){
  split.setVisibility(breaks.length>2?View.VISIBLE:View.INVISIBLE);
  split.setText(separate?"分 "+(breaks.length-1)+" 张":"单张 ▾");
  split.setContentDescription(separate?"已选分图，点击改为单张":"已选单张，点击分成 "+(breaks.length-1)+" 张");
  split.setSelected(separate);
 }
 boolean toEnd;
 final Runnable render=()->{
  if(closed)return;
  previewImage=null;plan=null;split.setVisibility(View.INVISIBLE);
  if(measuring){hint.setText("正在对齐原文…");return;}
  try{
   ExportPlan ready=plan=new ExportPlan(this);
   breaks=ready.pages();updateSplit();
   if(ready.previewHeight<=1536){
    previewImage=ready.bitmap(true);image.setImageBitmap(previewImage);
   }else image.setImageDrawable(new StripPreview(this,ready));
   String count="已选 "+(last-first+1)+" 段";if(direct){
    count=clipped==null?"已选 "+(pieceEnd-piece+1)+" / "+pieces.size()+" 句":"自由选字";
    if(!styling&&pieceEnd-piece+1<pieces.size())count+="  ·  上下拖动卡片换文";
   }
   hint.setText(count);
   final String status=count;
   scroll.post(()->{
    if(plan!=ready)return;
    scroll.scrollTo(0,toEnd?image.getHeight():0);
    if(scroll.canScrollVertically(1)||scroll.canScrollVertically(-1))hint.setText((direct&&!styling?"已选 "+(pieceEnd-piece+1)+" 句":status)+(direct&&!styling?"  ·  点卡片样式查看长图":"  ·  上下滑动预览长图"));
   });
  }catch(RuntimeException|OutOfMemoryError problem){
   plan=null;split.setVisibility(View.INVISIBLE);image.setImageDrawable(null);hint.setText(!original&&!showTitle&&first==0&&last==0&&title.equals(lines.get(0))?"仅选中标题，请扩展选区或打开原文标题":"选区过长或无法渲染，请缩小范围");
  }
 };
 // Reference renderer used for pixel comparisons. Production exports use strips.
 Bitmap output(boolean small){return new ExportPlan(this).bitmap(small);}
 void refresh(boolean end){
  toEnd=end;range.invalidate();
  previous.setEnabled(piece>0);previous.setAlpha(piece>0?1f:.38f);
  next.setEnabled(pieceEnd+1<pieces.size());next.setAlpha(next.isEnabled()?1f:.38f);
  String unit=direct?" 句":" 段";
  left.setText("起点   第 "+(lowIndex()+1)+unit);right.setText("终点   第 "+(highIndex()+1)+unit);
  previous.setText(pieceEnd>piece?"前移一句":"上一句");next.setText(pieceEnd>piece?"后移一句":"下一句");
  card.setSelected(!original);style.setSelected(original);
  card.setBackground(original?null:a.bg(a.WHITE,21));style.setBackground(original?a.bg(a.WHITE,21):null);
  card.setTextColor(original?a.GRAY:a.RED);style.setTextColor(original?a.RED:a.GRAY);
  theme.setText(night?"深色":"浅色");heading.setText("原文标题");
  logo.setText("标志");logo.setContentDescription(showLogo?"隐藏分享标志":"显示分享标志");
  author.setText("头像署名");qr.setText("二维码");
  dateButton.setText(dateNames[dateMode]);
  panel(styling);
  state(heading,showTitle);state(logo,showLogo);state(author,signed);state(qr,code!=null);state(dateButton,true);state(theme,true);
  image.removeCallbacks(render);previewImage=null;plan=null;image.postOnAnimation(render);
 }
 void finish(boolean save){
  if(busy)return;
  if(plan==null||closed){a.toast("请先确认图片预览");return;}
  publish(plan,save,separate?breaks:new int[]{0,plan.height});
 }
 final class Range extends View {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  boolean low;
  Range(){super(a);setContentDescription("拖动左端选择起点，右端选择终点");}
  float pos(int i){return a.dp(23)+(getWidth()-a.dp(46))*((float)i/count());}
  protected void onDraw(Canvas c){
   float y=getHeight()/2f,l=pos(lowIndex()),r=pos(highIndex()+1);
   p.setColor(a.dark?0xff43434a:0xffe6e5ea);p.setStrokeWidth(a.dp(6));p.setStrokeCap(Paint.Cap.ROUND);
   c.drawLine(pos(0),y,pos(count()),y,p);
   p.setColor(a.RED);c.drawLine(l,y,r,y,p);
   for(int i=0;i<2;i++){
    float mid=(i==0?l-a.dp(9):r+a.dp(9));
    p.setColor(a.RED);c.drawRoundRect(mid-a.dp(10),y-a.dp(18),mid+a.dp(10),y+a.dp(18),a.dp(8),a.dp(8),p);
    p.setColor(Color.WHITE);p.setStrokeWidth(a.dp(2));c.drawLine(mid,y-a.dp(6),mid,y+a.dp(6),p);
   }
  }
  public boolean onTouchEvent(MotionEvent event){
   float at=event.getX();
   if(event.getActionMasked()==MotionEvent.ACTION_DOWN){
    low=at<(pos(lowIndex())+pos(highIndex()+1))/2;
    getParent().requestDisallowInterceptTouchEvent(true);
   }
   if(event.getActionMasked()==MotionEvent.ACTION_CANCEL)return true;
   int edge=Math.round((at+(low?1:-1)*a.dp(9)-pos(0))*count()/Math.max(1,pos(count())-pos(0)));
   int lo=lowIndex(),hi=highIndex();
   if(low)lo=Math.min(hi,Math.max(0,edge));else hi=Math.max(lo,Math.min(count()-1,edge-1));
   if(lo!=lowIndex()||hi!=highIndex()){
    setBounds(lo,hi);
    refresh(!low);
    if(event.getActionMasked()==MotionEvent.ACTION_MOVE){image.removeCallbacks(render);image.postDelayed(render,65);}
   }
   return true;
  }
 }
 static void encode(Bitmap b,OutputStream out)throws IOException{
  if(out==null||!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();
 }
 static Intent send(Uri uri){
  Intent i=new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  i.setClipData(ClipData.newRawUri("kukuO",uri));return i;
 }
 static Intent send(ArrayList<Uri> files){
  if(files.size()==1)return send(files.get(0));
  Intent i=new Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/png")
   .putParcelableArrayListExtra(Intent.EXTRA_STREAM,files).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  ClipData clip=ClipData.newRawUri("kukuO",files.get(0));
  for(int j=1;j<files.size();j++)clip.addItem(new ClipData.Item(files.get(j)));
  i.setClipData(clip);return i;
 }
 boolean current(ExportPlan job){
  return !closed&&x.dialog!=null&&x.dialog.isShowing()&&plan==job&&owner==a.root&&!a.isDestroyed()&&!a.isFinishing();
 }
 // The worker owns one strip. Only the UI thread may sample a live WebView.
 void strip(ExportPlan job,Bitmap pixels,int y,int rows)throws IOException{
  FutureTask<Boolean> frame=new FutureTask<>(()->{
   if(!current(job))return false;
   job.draw(pixels,false,y,rows);return true;
  });
  a.runOnUiThread(frame);
  try{if(!frame.get())throw new IOException("Selection changed");}
  catch(ExecutionException ex){throw new IOException(ex.getCause());}
  catch(InterruptedException ex){
   // Never let the worker recycle a strip while the UI is still drawing into it.
   while(!frame.isDone())try{frame.get();}catch(InterruptedException|ExecutionException ignored){}
   Thread.currentThread().interrupt();throw new IOException(ex);
  }
 }
 void publish(ExportPlan job,boolean save,int[] pages){
  busy=true;Dialog active=x.dialog;
  String status=hint.getText().toString();hint.setText("正在生成图片…");
  String name="kukuO-"+System.currentTimeMillis();
  new Thread(()->{
   ArrayList<Uri> files=new ArrayList<>();
   int written=0;
   try{
    for(int i=1;i<pages.length;i++){
     int start=pages[i-1],height=pages[i]-start;
     StripPng.Writer writer=out->StripPng.write(out,job.width,height,(b,y,h)->strip(job,b,start+y,h));
     if(save)GallerySave.save(a,writer,name+(pages.length>2?"-"+i:""));
     else files.add(SharedImages.create(a,writer));
     written++;
    }
    a.runOnUiThread(()->{
     busy=false;if(!current(job)||active!=x.dialog||!active.isShowing())return;
     hint.setText(status);
     if(save){a.toast("已保存到相册");return;}
     try{a.startActivity(Intent.createChooser(send(files),"分享图片"));}
     catch(RuntimeException e){a.toast("无法打开系统分享");}
    });
   }catch(Exception|OutOfMemoryError ex){
    int count=written;
    a.runOnUiThread(()->{
     busy=false;if(closed)return;
     if(current(job)){hint.setText(status);a.toast(save&&count>0?"已保存 "+count+" 张，其余图片生成失败":"图片导出失败，请缩小范围或检查可用空间");}
     else if(save&&count>0)a.toast("已保存 "+count+" 张，其余已取消");
    });
   }
  },"kukuO-PNG").start();
 }
}
