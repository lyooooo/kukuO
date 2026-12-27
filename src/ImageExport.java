package app.weizhuang.biji;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Build;
import android.view.*;
import android.util.SparseIntArray;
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
 final SparseIntArray headings=new SparseIntArray();
 // Synthetic file labels belong to the attribution. Authored headings stay in the text.
 boolean fileLabel(int i){return i==0&&headings.get(i)==0&&!title.isEmpty()&&title.equals(lines.get(i));}
 boolean separator(int i){CharSequence q=quotes.get(i);return q!=null&&q.length()==0;}
 final android.util.SparseArray<String> codeBlocks=new android.util.SparseArray<>();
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
 int palette=-1,revision;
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
  if(page==null||closed||dialog==null)return;
  // Native-only cards never sample the WebView. Avoid a compositor wait
  // on simple notes, including while switching the card palette.
  int next=0;
  if(!original){
   if(webPanels==null){
    webPanels=false;
    for(int i=0;i<lines.size();i++)if(lines.get(i)==null&&quotes.get(i)==null&&codeBlocks.get(i)==null){
     webPanels=true;break;
    }
   }
   if(webPanels)next=night?2:1;
   else if(palette==-1)return;
  }
  if(palette==next)return;
  boolean wasCard=palette>0;
  palette=next;
  int ticket=++revision;
  measuring=true;
  String colors=next==0?"null":cardColors().web(a);
  page.evaluateJavascript("prepareExportRules("+ruleToken+","+next+","+colors+")",raw->{
   if(ticket!=revision||closed||!dialog.isShowing()||page!=a.reader)return;
   try{readRules(new JSONArray(raw));}
   catch(JSONException|RuntimeException error){dialog.dismiss();waitMessage();return;}
   // Even with no separators, an original image needs a new frame without zoom controls.
   if(palette==0&&ruleBounds.isEmpty()&&!wasCard&&Boolean.FALSE.equals(webPanels)){
    measuring=false;requestRender();return;
   }
   Runnable aligned=()->{
    if(ticket!=revision||closed||!measuring||!dialog.isShowing()||page!=a.reader)return;
    measuring=false;requestRender();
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
 ImageExport(Main host){a=host;x=a.ux;owner=a.root;night=a.dark;}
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
        if(r.get(4) instanceof Number)headings.put(index,r.getInt(4));
        else if(r.optJSONArray(4)!=null)listBlock(index,r.getJSONArray(4));
        else if(r.optJSONObject(4)!=null)codeBlocks.put(index,r.getJSONObject(4).getString("code"));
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
  char fence=0;int fenceLength=0,level=0;
  for(int i=0;i<layout.getLineCount();i++){
   int start=layout.getLineStart(i);
   String line=t.getText().subSequence(start,layout.getLineEnd(i)).toString().trim();
   if(start==0||t.getText().charAt(start-1)=='\n'){
    level=0;
    char mark=line.isEmpty()?0:line.charAt(0);
    int n=0;while(n<line.length()&&line.charAt(n)==mark)n++;
    if(n>=3&&(mark=='`'||mark=='~')){
     if(fence==0){fence=mark;fenceLength=n;}
     else if(fence==mark&&n>=fenceLength&&n==line.length())fence=0;
    }else if(fence==0&&mark=='#'&&n<=6&&n<line.length()&&Character.isWhitespace(line.charAt(n))){
     int j=start;
     while(j<t.length()&&t.getText().charAt(j)==' ')j++;
     if(j-start<4&&j<t.length()&&t.getText().charAt(j)=='#')level=n;
    }
   }
   if(line.isEmpty())continue;
   int index=lines.size(),top=t.getTotalPaddingTop()+layout.getLineTop(i);
   if(level>0){
    // A soft wrap inside a Markdown heading still represents a single block.
    while(i+1<layout.getLineCount()&&t.getText().charAt(layout.getLineEnd(i)-1)!='\n')i++;
    line=t.getText().subSequence(start,layout.getLineEnd(i)).toString().trim().substring(level).trim();
   }
   block(top,t.getTotalPaddingTop()+layout.getLineBottom(i),line,line);
   if(level>0&&lines.size()>index)headings.put(index,level);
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
 boolean night,showTitle=true,showLogo=true,signed,original;
 com.google.zxing.common.BitMatrix code;
 TextView dateButton,left,right,followTheme,light,theme,author,heading,logo,qr,style,hint;
 // Persist intent, never the current system night bit. The old shareNight
 // boolean did not distinguish a preference from the old editor default.
 int cardMode;
 Boolean webPanels;
 final ReadingColors[] palettes=new ReadingColors[2];
 ReadingColors cardColors(){
  if(night==a.dark&&a.readerColors!=null)return a.readerColors;
  int index=night?1:0;
  if(palettes[index]==null){
   Vault custom=a.store!=null&&a.preference()==0?a.store.vault:null;
   palettes[index]=ReadingColors.resolve(night,custom);
  }
  return palettes[index];
 }
 void selectAppearance(int mode){
  if(cardMode==mode)return;
  cardMode=mode;
  a.prefs.edit().putInt("shareAppearance",mode).apply();
  boolean resolved=mode==0?a.dark:mode==2;
  if(resolved==night){appearanceState();return;}
  keepY=scroll.getScrollY();night=resolved;refresh(false);
 }
 void appearanceState(){
  state(followTheme,cardMode==0);state(light,cardMode==1);state(theme,cardMode==2);
  followTheme.setContentDescription("跟随主题，当前为"+(a.dark?"深色":"浅色"));
 }
 ImageView image;
 ScrollView scroll;
 Range range;
 Bitmap previewImage,mark;boolean markDark;Typeface book;
 void ready(){
  if(labels.isEmpty()){a.toast("暂无可导出的正文");return;}
  caption=a.prefs.getString(a.key+"qrCaption",caption);
  showLogo=a.prefs.getBoolean("shareLogo",true);
  cardMode=a.prefs.getInt("shareAppearance",0);
  if(cardMode<0||cardMode>2)cardMode=0;
  night=cardMode==0?a.dark:cardMode==2;
  Store.Row note=a.history.peekLast();
  if(note!=null)title=note.cardTitle();
  java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("yyyy.MM.dd",java.util.Locale.ROOT);
  dates[0]=note==null?"":note.createdDate;
  dates[1]=note==null||note.mtime<=0?"":fmt.format(new java.util.Date(note.mtime));
  dates[2]=fmt.format(new java.util.Date());
  dateMode=a.prefs.getInt("shareDate",1);
  if(dateMode<0||dateMode>=dates.length)dateMode=1;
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
  new ViAlert(a).setTitle("卡片日期").setSingleChoiceItems(options,dateMode,(d,i)->{
   if(dates[i].isEmpty()){a.toast(i==0?"请在笔记属性中填写 created 或创建时间":"该文件没有修改时间");return;}
   dateMode=i;date=dates[i];a.prefs.edit().putInt("shareDate",i).apply();d.dismiss();refresh(true);
  }).setNegativeButton("取消",null).show();
 }
 TextView chip(LinearLayout bar,Runnable click){
  TextView v=x.act("",13,a.BLACK,click);x.ell(v,1);x.pad(v,5,0);a.fitLabel(v,13,16);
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
  new ViAlert(a).setTitle(start?"从哪一"+unit+"开始":"到哪一"+unit+"结束")
   .setSingleChoiceItems(rows,start?lowIndex():highIndex(),(d,i)->{
    if(start)setBounds(i,Math.max(highIndex(),i));else setBounds(Math.min(lowIndex(),i),i);
    d.dismiss();rangeChanged(!start);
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
   x.add(fields,label,MATCH_PARENT,32);x.add(fields,input,MATCH_PARENT,48);
  }
  ScrollView form=new ScrollView(a);form.addView(fields);
  AlertDialog d=new ViAlert(a).setTitle("分享二维码").setMessage("仅填入可公开的网页地址，二维码会包含完整链接。")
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
  TextView t=x.act(name,13,a.BLACK,action);x.ell(t,1);a.fitLabel(t,13,18);t.setPadding(0,0,0,0);x.add(bar,t,0,44);return t;
 }
 // Free excerpts stay in the editor. Original blocks, including captured panels, never change.
 final ArrayList<String> pieces=new ArrayList<>();
 final ArrayList<Integer> origins=new ArrayList<>();
 int piece,pieceEnd,priorFirst=-1,priorLast=-1;
 String clipped;
 boolean direct,resumeDirect;
 TextView freeTab,previous,next,exact;
 LinearLayout quick,steps;
 View freeLine;
 // Keep offsets from the original selection, even if headings have identical text.
 final SparseIntArray clippedMarks=new SparseIntArray();
 static void markRun(SparseIntArray marks,int offset,int level){
  if(marks!=null&&(marks.size()==0||level!=0||marks.valueAt(marks.size()-1)!=0))marks.append(offset,level);
 }
 String excerpt(){return excerpt(null);}
 String excerpt(SparseIntArray marks){
  if(clipped!=null){
   if(marks!=null)for(int i=0;i<clippedMarks.size();i++)marks.append(clippedMarks.keyAt(i),clippedMarks.valueAt(i));
   return clipped;
  }
  StringBuilder out=new StringBuilder();
  for(int i=piece;i<=pieceEnd;i++){
   if(i==piece||!origins.get(i).equals(origins.get(i-1))){
    if(i>piece)out.append('\n');
    markRun(marks,out.length(),headings.get(origins.get(i)));
   }
   out.append(pieces.get(i));
  }
  if(marks!=null&&out.length()>0&&out.charAt(0)<=' '){
   int start=0;while(start<out.length()&&out.charAt(start)<=' ')start++;
   SparseIntArray copy=marks.clone();marks.clear();
   for(int i=0;i<copy.size();i++)marks.put(Math.max(0,copy.keyAt(i)-start),copy.valueAt(i));
  }
  return out.toString().trim();
 }
 void preparePieces(){
  if(!pieces.isEmpty())return;
  java.text.BreakIterator sentences=java.text.BreakIterator.getSentenceInstance(java.util.Locale.CHINA);
  java.text.BreakIterator chars=java.text.BreakIterator.getCharacterInstance(java.util.Locale.CHINA);
  for(int i=0;i<lines.size();i++){
   String text=lines.get(i);
   if(text==null||fileLabel(i))continue;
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
  direct=on;styling=false;refresh(false);
 }
 void step(int n){
  int span=pieceEnd-piece;
  int dst=Math.max(0,Math.min(pieces.size()-1-span,piece+n));
  if(dst==piece)return;
  setBounds(dst,dst+span);rangeChanged(false);
 }
 void refine(){
  StringBuilder text=new StringBuilder();SparseIntArray marks=new SparseIntArray();
  for(int i=origins.get(piece);i<=origins.get(pieceEnd);i++){
   String s=lines.get(i);
   if(s==null||s.trim().isEmpty()||fileLabel(i))continue;
   if(text.length()>0)text.append('\n');
   markRun(marks,text.length(),headings.get(i));text.append(s);
  }
  TextView field=a.txt(text.toString(),16,a.BLACK,false);
  field.setGravity(Gravity.START);field.setTextIsSelectable(true);field.setLineSpacing(0,1.3f);
  field.setPadding(a.dp(22),a.dp(12),a.dp(22),a.dp(20));
  ScrollView box=new ScrollView(a);box.addView(field);
  AlertDialog d=new ViAlert(a).setTitle("长按文字，拖动两端选取").setView(box)
    .setNegativeButton("取消",null).setPositiveButton("使用选文",null).show();
  box.setBackgroundColor(a.WHITE);
  d.getButton(-1).setOnClickListener(v->{
   int l=field.getSelectionStart(),r=field.getSelectionEnd();
   if(l<0||r<0||l==r){a.toast("请先长按选中文字");return;}
   String s=text.substring(Math.min(l,r),Math.max(l,r)).trim();
   if(s.isEmpty()||s.length()>10000){a.toast("请选择 1 至 10000 个字符");return;}
   int start=Math.min(l,r);
   while(text.charAt(start)<=' ')start++;
   clippedMarks.clear();
   for(int i=0;i<marks.size()&&marks.keyAt(i)<start+s.length();i++){
    int offset=marks.keyAt(i)-start;
    clippedMarks.put(Math.max(0,offset),marks.valueAt(i));
   }
   clipped=s;d.dismiss();refresh(false);
  });
 }
 final View.OnTouchListener swipe=new View.OnTouchListener(){
  float anchor;
  public boolean onTouch(View v,MotionEvent event){
   if(!direct||styling||original||expanded)return false;
   int action=event.getActionMasked();
   if(action==MotionEvent.ACTION_DOWN){anchor=event.getY();return true;}
   if(action==MotionEvent.ACTION_MOVE){
    int amount=(int)((anchor-event.getY())/a.dp(34));
    if(amount!=0){step(amount);anchor-=amount*a.dp(34);}
   }
   return true;
  }
 };
 LinearLayout selection,appearance,limits,fontPanel,modeRow,tabs,fontTiles;
 TextView card,rangeTab,styleTab,fontTab,selectTab,sizeLabel;
 View rangeLine,styleLine,fontLine;
 SeekBar fontSize;
 boolean styling,fonts,expanded,loadingFace;
 int shareSize=18,faceTicket,keepY=-1;
 String faceKey="book";
 void panel(boolean design){
  styling=design&&!original;
  fonts=fonts&&styling;
  selection.getLayoutParams().height=a.dp(original?138:panelHeight());
  selection.setVisibility(styling?View.GONE:View.VISIBLE);
  appearance.setVisibility(styling&&!fonts?View.VISIBLE:View.GONE);
  fontPanel.setVisibility(fonts?View.VISIBLE:View.GONE);
  steps.setVisibility(direct?View.VISIBLE:View.GONE);
  quick.setVisibility(direct?View.GONE:View.VISIBLE);
  modeRow.setVisibility(original?View.GONE:View.VISIBLE);
  tabs.setVisibility(original?View.GONE:View.VISIBLE);
  freeTab.setEnabled(!original);state(freeTab,direct);state(rangeTab,!direct);
  indicate(selectTab,rangeLine,!styling);indicate(styleTab,styleLine,styling&&!fonts);indicate(fontTab,fontLine,fonts);
  styleTab.setEnabled(!original);
 }
 void indicate(TextView tab,View line,boolean on){
  tab.setTextColor(on?a.RED:a.GRAY);tab.setSelected(on);line.setVisibility(on?View.VISIBLE:View.INVISIBLE);
 }
 void fontRefresh(){
  if(keepY<0)keepY=scroll.getScrollY();
  toEnd=false;requestRender();
 }
 void selectFace(String key){
  if(closed||busy)return;
  int ticket=++faceTicket;loadingFace=FontPage.imported(key);
  if(FontPage.imported(key)){
   a.images.execute(()->{
    Typeface t=a.covers.font(key);
    a.runOnUiThread(()->{
     if(closed||ticket!=faceTicket||busy)return;
     if(t==null){a.toast("字体不可用，已恢复书摘体");selectFace("book");return;}
     applyFace(key,t);
    });
   });
  }else applyFace(key,key.equals("book")?null:FontPage.system(a,key));
 }
 void applyFace(String key,Typeface t){
  loadingFace=false;faceKey=key;book=t;layouts.evictAll();
  a.prefs.edit().putString("shareFace",key).apply();
  tiles();fontRefresh();
 }
 void tiles(){
  fontTiles.removeAllViews();
  java.util.Set<String> faces=new java.util.LinkedHashSet<>();
  faces.add(faceKey);java.util.Collections.addAll(faces,"book","round","0","1","2","3");
  for(String k:faces){
   boolean active=k.equals(faceKey);
   LinearLayout tile=x.col();tile.setGravity(Gravity.CENTER);tile.setSelected(active);
   android.graphics.drawable.GradientDrawable bg=a.bg(active?a.soft:a.BG,12);
   if(active)bg.setStroke(a.dp(1),a.RED);tile.setBackground(bg);
   TextView demo=a.txt("春 Aa",19,active?a.RED:a.BLACK,false);
   if(k.equals("book")){if(defaultBook==null)defaultBook=ShareCard.Book.load(a);demo.setTypeface(defaultBook);}
   else if(FontPage.imported(k))demo.setTypeface(book);else demo.setTypeface(FontPage.system(a,k));
   x.add(tile,a.fitLabel(demo,19),MATCH_PARENT,29);
   TextView name=a.txt(FontPage.name(a.covers,k),12,active?a.RED:a.GRAY,false);x.ell(name,1);x.pad(name,4,0);x.add(tile,a.fitLabel(name,12),MATCH_PARENT,22);
   tile.setOnClickListener(v->selectFace(k));x.add(fontTiles,tile,94,58);a.spaceHorizontal(fontTiles,8);
  }
  ((HorizontalScrollView)fontTiles.getParent()).scrollTo(0,0);
 }
 Typeface defaultBook;
 void size(int n,boolean save){
  int nextSize=Math.max(12,Math.min(32,n));
  if(save)a.prefs.edit().putInt("shareSize",nextSize).apply();
  if(nextSize==shareSize)return;
  shareSize=nextSize;sizeLabel.setText("字号  "+shareSize);fontSize.setProgress(shareSize-12);
  fontRefresh();
 }
 LinearLayout typography(){
  LinearLayout b=x.col(),bar=x.row(),scale=x.row();
  sizeLabel=x.text("字号  "+shareSize,14,a.BLACK,true);x.add(bar,a.fitLabel(sizeLabel,14,18),0,32);
  x.add(bar,a.fitLabel(x.act("重置",13,a.GRAY,()->{size(18,true);selectFace("book");}),13,16),64,32);x.put(b,bar);
  fontSize=a.slider();fontSize.setMax(20);fontSize.setProgress(shareSize-12);fontSize.setContentDescription("分享卡字号");
  fontSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   boolean dragging;
   public void onStartTrackingTouch(SeekBar s){dragging=true;}
   public void onProgressChanged(SeekBar s,int n,boolean user){if(user)size(n+12,!dragging);}
   public void onStopTrackingTouch(SeekBar s){dragging=false;size(s.getProgress()+12,true);}
  });
  x.add(scale,x.act("A",14,a.GRAY,()->size(shareSize-1,true)),44,40);x.add(scale,fontSize,0,40);
  x.add(scale,a.fitLabel(x.act("A",21,a.BLACK,()->size(shareSize+1,true)),21),44,40);x.put(b,scale);
  HorizontalScrollView strip=new HorizontalScrollView(a);strip.setHorizontalScrollBarEnabled(false);
  fontTiles=x.row();strip.addView(fontTiles);tiles();x.add(b,strip,MATCH_PARENT,58);
  x.add(b,x.act("全部字体  ›",14,a.RED,()->new FontPage(a,null).share(this)),MATCH_PARENT,shortTab?39:42);
  return b;
 }
 boolean shortTab;
 int panelHeight(){return shortTab?169:174;}
 View tab(LinearLayout tabs,TextView label){
  LinearLayout cell=x.col();cell.setGravity(Gravity.CENTER);
  x.pad(label,5,0);x.add(cell,a.fitLabel(label,15,20),MATCH_PARENT,shortTab?41:46);
  View line=new View(a);line.setBackground(a.bg(a.RED,2));x.add(cell,line,24,3);
  x.add(tabs,cell,0,shortTab?44:50);return line;
 }
 void choose(){
  boolean wide=a.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
  shortTab=wide;
  boolean compact=wide||a.getResources().getConfiguration().screenHeightDp<560;
  LinearLayout b=x.col(),top=x.row();b.setBackgroundColor(a.WHITE);x.pad(b,16,wide?2:compact?4:10);
  x.add(top,a.fitLabel(x.act("取消",14,a.GRAY,()->{if(picking)picker(false);else x.dismiss();}),14,18),48,48);
  LinearLayout center=x.row();center.setGravity(Gravity.CENTER);x.add(top,center,0,48);
  LinearLayout preview=x.col(),controls=x.col();
  FrameLayout editor=new FrameLayout(a);
  ScrollView toolsScroll=new ScrollView(a);
  // Size against the actual dialog, including split screen and system insets.
  // Reserve space for the picture and pager; only the tools may scroll.
  LinearLayout body=wide?x.row():new LinearLayout(a){
   {setOrientation(VERTICAL);}
   protected void onMeasure(int w,int h){
    super.onMeasure(w,h);
    if(expanded)return;
    int footer=controls.getMeasuredHeight()-editor.getMeasuredHeight();
    int space=editor.getMeasuredHeight()+preview.getMeasuredHeight();
    int limit=Math.max(a.dp(96),space-a.dp(compact?137:148));
    ViewGroup.LayoutParams lp=controls.getLayoutParams();
    int height=standard.getMeasuredHeight()>limit?footer+limit:WRAP_CONTENT;
    if(lp.height!=height){lp.height=height;super.onMeasure(w,h);}
   }
  };
  x.add(b,body,MATCH_PARENT,0);
  LinearLayout canvas=wide?x.col():body;
  if(wide)x.add(body,canvas,0,MATCH_PARENT);
  x.put(canvas,top);
  preview.setGravity(Gravity.CENTER_HORIZONTAL);preview.setBackground(a.bg(a.dark?a.BG:0xfff4f2fa,18));
  x.add(canvas,preview,MATCH_PARENT,0);

  LinearLayout modes=x.row();modes.setBackground(a.bg(a.dark?a.soft:0xffe7e3f2,24));x.pad(modes,3,3);
  card=x.act("卡片",13,a.RED,()->{picker(false);if(original){original=false;direct=resumeDirect&&first==priorFirst&&last==priorLast;refresh(false);}});
  style=x.act("原文",13,a.GRAY,()->{picker(false);if(!original){resumeDirect=direct;original=true;direct=false;refresh(false);}});
  x.add(modes,a.fitLabel(card,13,18),0,40);x.add(modes,a.fitLabel(style,13,18),0,40);x.add(center,modes,a.getResources().getConfiguration().screenWidthDp<(wide?550:350)?118:146,44);
  scroll=new PageScroll();scroll.setFillViewport(true);scroll.setOnTouchListener(swipe);
  image=new ImageView(a);image.setAdjustViewBounds(true);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
  scroll.setOnScrollChangeListener((v,l,t,ol,ot)->{if(image.getDrawable() instanceof StripPreview)image.invalidate();});
  LinearLayout stage=x.col();stage.setGravity(Gravity.CENTER);x.pad(stage,12,10);
  x.put(stage,image);scroll.addView(stage,new ScrollView.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
  x.add(preview,scroll,MATCH_PARENT,0);
  LinearLayout pager=x.row();
  pageBack=x.icon("arrow",a.RED,"上一张",()->turnPage(-1));pageBack.setRotation(180);
  pageNext=x.icon("arrow",a.RED,"下一张",()->turnPage(1));
  hint=a.txt("",12,a.GRAY,false);hint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  x.add(pager,pageBack,44,44);x.add(pager,a.fitLabel(hint,12,16),0,38);x.add(pager,pageNext,44,44);x.put(preview,pager);
  pageBack.setVisibility(View.GONE);pageNext.setVisibility(View.GONE);
  standard=x.col();standard.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout panel=standard;
  toolsScroll.addView(standard,MATCH_PARENT,WRAP_CONTENT);
  editor.addView(toolsScroll,MATCH_PARENT,WRAP_CONTENT);
  chooser=new ScrollView(a);chooser.setFillViewport(true);chooser.setVisibility(View.GONE);
  LinearLayout content=x.col(),bar=x.row();
  x.add(bar,a.fitLabel(x.text("选择标题层级",16,a.BLACK,true),16),0,44);
  x.add(bar,x.icon("close",a.GRAY,"收起层级选择",()->picker(false)),44,44);
  x.put(content,bar);grid=x.col();x.add(content,grid,MATCH_PARENT,0);
  chooser.addView(content,MATCH_PARENT,WRAP_CONTENT);
  editor.addView(chooser,MATCH_PARENT,MATCH_PARENT);
  // Keep the editor measured while the grid is visible. The preview and footer
  // must not be pushed up when the original/selection controls are shorter.
  if(wide){
   controls.setPadding(a.dp(12),0,0,0);
   x.add(controls,editor,MATCH_PARENT,0);
  }else a.add(controls,editor,MATCH_PARENT,WRAP_CONTENT,1);
  x.add(body,controls,wide?0:MATCH_PARENT,wide?MATCH_PARENT:WRAP_CONTENT);
  expandIcon=x.icon("expand",a.RED,"放大预览",()->togglePreview(controls));
  collapseIcon=x.icon("collapse",a.RED,"收起预览",()->togglePreview(controls));
  collapseIcon.setVisibility(View.GONE);
  x.add(top,expandIcon,48,48);x.add(top,collapseIcon,48,48);
  tabs=x.row();
  selectTab=x.act("选取",15,a.RED,()->panel(false));
  fontTab=x.act("Aa  字体",15,a.GRAY,()->{fonts=true;panel(true);});
  styleTab=x.act("样式",15,a.GRAY,()->{fonts=false;panel(true);});
  rangeLine=tab(tabs,selectTab);fontLine=tab(tabs,fontTab);styleLine=tab(tabs,styleTab);x.put(panel,tabs);
  selection=x.col();appearance=x.col();appearance.setGravity(Gravity.CENTER_VERTICAL);
  int height=panelHeight();
  shareSize=Math.max(12,Math.min(32,a.prefs.getInt("shareSize",18)));
  fontPanel=typography();x.add(panel,fontPanel,MATCH_PARENT,height);
  modeRow=x.row();rangeTab=control(modeRow,"按段落",()->directMode(false));a.spaceHorizontal(modeRow,6);
  freeTab=control(modeRow,"自由拖选",()->directMode(true));x.put(selection,modeRow);
  x.add(panel,selection,MATCH_PARENT,height);x.add(panel,appearance,MATCH_PARENT,height);
  selection.setGravity(Gravity.CENTER_VERTICAL);
  limits=x.row();
  left=control(limits,"",()->select(true));right=control(limits,"",()->select(false));
  left.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);right.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);
  x.put(selection,limits);range=new Range();x.add(selection,range,MATCH_PARENT,shortTab?37:42);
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
  LinearLayout colors=x.row();x.put(appearance,colors);
  followTheme=chip(colors,()->selectAppearance(0));followTheme.setText("跟随主题");
  light=chip(colors,()->selectAppearance(1));light.setText("浅色");
  theme=chip(colors,()->selectAppearance(2));theme.setText("深色");
  heading=chip(tools,()->{showTitle=!showTitle;refresh(false);});
  author=chip(tools,()->{signed=!signed;refresh(false);});
  x.put(appearance,tools);
  logo=chip(tools,()->{showLogo=!showLogo;a.prefs.edit().putBoolean("shareLogo",showLogo).apply();refresh(true);});
  dateButton=chip(details,this::pickDate);qr=chip(details,this::editLink);x.put(appearance,details);
  for(TextView v:new TextView[]{heading,author,logo,qr})x.inline(v,"check",16);
  x.inline(dateButton,"clock",16);
  // Give the two four-character options more space than the short logo switch.
  ((LinearLayout.LayoutParams)logo.getLayoutParams()).weight=.7f;
  x.line(controls);a.space(controls,wide?2:compact?4:12);
  splitPanel=x.col();splitPanel.setVisibility(View.GONE);
  depthRow=x.row();depthRow.setBackground(a.bg(a.BG,16));x.pad(depthRow,3,3);
  single=x.act("单张长图",14,a.RED,()->selectSplit(-1));
  pick=x.act("按标题分图",14,a.GRAY,()->picker(!picking));
  single.setContentDescription("单张长图");
  x.put(splitPanel,depthRow);
  depthRow.addOnLayoutChangeListener((v,l,t,r,bottom,ol,ot,or,ob)->{
   if(r-l!=or-ol&&r>l&&!closed&&plan!=null&&breaks.length>2)updateDepths();
  });
  a.space(splitPanel,wide?2:compact?4:10);x.put(controls,splitPanel);
  LinearLayout actions=x.row();
  if(Build.VERSION.SDK_INT>=29){
   saveAction=x.inline(x.act("保存图片",15,a.RED,()->finish(true)),"download",18);
   x.pad(saveAction,7,0);saveAction.setBackground(a.bg(a.soft,18));a.add(actions,a.fitLabel(saveAction,15,18),0,48,2);a.spaceHorizontal(actions,12);
  }
  shareAction=x.inline(x.button("分享",()->finish(false)),"share",18);
  shareAction.setBackground(a.bg(a.RED,18));a.add(actions,a.fitLabel(shareAction,15,18),0,48,3);x.put(controls,actions);
  Dialog d=x.dialog=new Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  d.setContentView(b);Window w=d.getWindow();w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
  w.setGravity(Gravity.BOTTOM);d.setOnDismissListener(ignored->{if(x.dialog==d)x.dialog=null;closed=true;plan=null;layouts.evictAll();image.removeCallbacks(render);image.setImageDrawable(null);previewImage=null;releaseScratch();restoreRules();});
  d.setOnKeyListener((dlg,key,event)->{
   if(key!=KeyEvent.KEYCODE_BACK||(!expanded&&!picking))return false;
   if(event.getAction()==KeyEvent.ACTION_UP){if(expanded)collapseIcon.performClick();else picker(false);}
   return true;
  });
  d.show();w.setLayout(MATCH_PARENT,MATCH_PARENT);refresh(false);
  String saved=a.prefs.getString("shareFace","book");
  if(!saved.equals("book"))selectFace(saved);
 }
 final android.util.LruCache<String,android.text.StaticLayout> layouts=new android.util.LruCache<>(64);
 ExportPlan plan;
 TextView single,saveAction,shareAction;
 LinearLayout splitPanel,depthRow,grid,standard;
 ScrollView chooser;
 TextView pick;
 boolean picking,menu;
 String depthKey="";
 final TextView[] depthButtons=new TextView[7];

 View pageBack,pageNext,expandIcon,collapseIcon;
 boolean separate,closed,toEnd;
 int pageIndex,headingDepth;
 int[] breaks;
 void togglePreview(View panel){
  if(picking)picker(false);
  expanded=!expanded;panel.setVisibility(expanded?View.GONE:View.VISIBLE);
  expandIcon.setVisibility(expanded?View.GONE:View.VISIBLE);
  collapseIcon.setVisibility(expanded?View.VISIBLE:View.GONE);
  if(plan!=null&&!busy)previewHint();
 }
 void updateSplit(){
  boolean available=plan!=null&&breaks.length>2;
  splitPanel.setVisibility(available?View.VISIBLE:View.GONE);
  if(!available){separate=false;picker(false);}
  String amount=separate?" "+(breaks.length-1)+" 张":"";
  if(saveAction!=null)saveAction.setText(separate?"保存"+amount:"保存图片");
  shareAction.setText("分享"+amount);
  if(available)updateDepths();
  pageBack.setVisibility(separate?View.VISIBLE:View.GONE);
  pageNext.setVisibility(separate?View.VISIBLE:View.GONE);
  if(!separate)pageIndex=0;
 }
 void splitState(TextView button,boolean active){
  button.setSelected(active);
  button.setTextColor(active?a.RED:a.GRAY);
  button.setBackground(active?a.bg(a.WHITE,13):null);
 }
 void picker(boolean show){
  if(show&&(!menu||plan==null||busy||closed))return;
  if(picking==show)return;
  picking=show;standard.setVisibility(show?View.INVISIBLE:View.VISIBLE);
  chooser.setVisibility(show?View.VISIBLE:View.GONE);
  if(show){
   chooser.scrollTo(0,0);
   chooser.setTranslationY(a.dp(6));chooser.animate().translationY(0).setDuration(140).start();
   chooser.announceForAccessibility("选择标题层级");
  }
  if(plan!=null&&breaks.length>2)updateDepths();
 }
 int labelWidth(String name){
  Paint p=new Paint(single.getPaint());p.setTextSize(14*a.getResources().getDisplayMetrics().scaledDensity);
  return (int)Math.ceil(p.measureText(name))+a.dp(14);
 }
 TextView levelCell(int depth){
  TextView t=new TextView(a){
   final Paint check=Glyph.brush();
   @Override protected void onDraw(Canvas c){
    super.onDraw(c);if(!isSelected())return;
    check.setColor(a.RED);check.setStrokeWidth(a.dp(2));
    float x=getWidth()-a.dp(16),y=a.dp(13);
    c.drawLine(x-a.dp(4),y,x-a.dp(1),y+a.dp(3),check);
    c.drawLine(x-a.dp(1),y+a.dp(3),x+a.dp(5),y-a.dp(4),check);
   }
  };
  a.formatLabel(t,"",18,a.BLACK,true);t.setOnClickListener(v->selectSplit(depth));return t;
 }
 void updateDepths(){
  int levels=plan.chapters.levels,selected=separate?plan.chapters.level(headingDepth):-1;
  int width=depthRow.getWidth();
  if(width==0)width=a.dp(a.getResources().getConfiguration().screenWidthDp-32);
  int amount=Math.max(1,Integer.bitCount(levels));
  int slot=(width-a.dp(6))/(amount+1);
  boolean popup=amount>2||levels!=0&&labelWidth("单张长图")>slot;
  String[] labels=new String[7];String key=levels+"/"+width+"/"+selected+"/"+picking+"/"+original;
  for(int d=0;d<=6;d++){
   if(d==0?levels!=0:(levels&(1<<d))==0)continue;
   int n=plan.pages(d).length-1;key+="/"+n;
   String msg=d==0?"分成 "+n+" 张":amount==1?"按 H"+d+" 分 "+n+" 张":"H"+d+" · "+n+" 张";
   labels[d]=msg;
   if(d!=0&&labelWidth(msg)>slot)popup=true;
  }
  if(!popup&&picking){picker(false);return;}
  key+="/"+popup;
  if(depthKey.equals(key))return;
  depthKey=key;menu=popup;depthRow.removeAllViews();grid.removeAllViews();
  java.util.Arrays.fill(depthButtons,null);
  single.setCompoundDrawables(null,null,null,null);((Main.ActionLabel)single).symbol=null;
  splitState(single,!separate&&!picking);
  x.add(depthRow,single,0,44);
  if(menu){
   String label=selected>0?"按 H"+selected+" 分 "+(plan.pages(selected).length-1)+" 张":"按标题分图";
   pick.setText(label);pick.setContentDescription(label+(picking?"，收起层级选择":"，选择标题层级"));
   splitState(pick,separate||picking);
   if(picking)pick.setBackground(a.bg(a.soft,13));
   boolean roomy=labelWidth(label)+a.dp(40)<(width-a.dp(6))*5/9&&labelWidth("单张长图")+a.dp(24)<(width-a.dp(6))*4/9;
   if(roomy)x.inline(single,"splitSingle",17);
   Glyph chevron=new Glyph(picking?"down":"up",pick.getCurrentTextColor(),a.dark);
   chevron.setBounds(0,0,a.dp(16),a.dp(16));
   Glyph multi=new Glyph("splitStack",pick.getCurrentTextColor(),a.dark);
   multi.setBounds(0,0,a.dp(17),a.dp(17));
   pick.setCompoundDrawables(roomy?multi:null,null,chevron,null);pick.setCompoundDrawablePadding(a.dp(4));
   int spare=(width-a.dp(6))*5/9-labelWidth(label)-a.dp(roomy?41:20);
   int inset=Math.max(0,spare/2);
   pick.setPadding(inset,0,inset,0);
   a.add(depthRow,pick,0,44,1.25f);
   a.fitLabel(pick,14,18);
  }
  a.fitLabel(single,14,18);
  int columns=amount==4||(!original&&a.getResources().getConfiguration().fontScale>=1.55f)?2:3;
  columns=Math.min(amount,columns);
  int index=0;
  LinearLayout line=null;
  for(int i=0;i<labels.length;i++){
   if(labels[i]==null)continue;
   int d=i,count=plan.pages(i).length-1;
   TextView button=menu?levelCell(d):x.act(labels[i],14,a.GRAY,()->selectSplit(d));
   depthButtons[i]=button;button.setContentDescription(i==0?labels[i]:"按 "+i+" 级标题分图，共 "+count+" 张");
   splitState(button,selected==i);
   if(!menu){x.add(depthRow,button,0,44);a.fitLabel(button,14,18);continue;}
   if(index%columns==0){
    if(index>0)a.space(grid,original?6:8);
    line=x.row();a.add(grid,line,MATCH_PARENT,original?44:54,1);
   }else a.spaceHorizontal(line,8);
   String name="H"+d;
   android.text.SpannableString label=new android.text.SpannableString(name+"\n"+count+" 张");
   label.setSpan(new android.text.style.RelativeSizeSpan(.73f),name.length()+1,label.length(),0);
   if(selected!=i)label.setSpan(new android.text.style.ForegroundColorSpan(a.GRAY),name.length()+1,label.length(),0);
   button.setText(label);button.setTextColor(selected==i?a.RED:a.BLACK);button.setLineSpacing(a.dp(original?1:3),1f);
   button.setMaxLines(2);button.setAutoSizeTextTypeUniformWithConfiguration(a.dp(10),a.dp(18),1,0);
   android.graphics.drawable.GradientDrawable bg=a.bg(selected==i?a.soft:a.BG,15);
   if(selected==i)bg.setStroke(a.dp(1),a.RED);
   button.setBackground(bg);
   a.add(line,button,0,MATCH_PARENT,1);index++;
  }
  while(menu&&index%columns!=0){
   a.spaceHorizontal(line,8);x.add(line,new View(a),0,MATCH_PARENT);index++;
  }
 }
 void selectSplit(int depth){
  if(plan==null||closed||busy||breaks.length<=2)return;
  boolean on=depth>=0;
  if(on==separate&&(!on||plan.chapters.level(headingDepth)==depth)){picker(false);return;}
  // When comparing chapter levels, keep the same passage in view.
  int offset=0;
  float scale=(float)image.getWidth()/plan.width;
  if(separate&&on){
   int within=scale>0?Math.round(scroll.getScrollY()/scale):0;
   offset=Math.min(breaks[pageIndex+1]-1,breaks[pageIndex]+within);
  }
  separate=on;headingDepth=on?depth:0;
  breaks=plan.pages(headingDepth);
  pageIndex=0;
  while(pageIndex<breaks.length-2&&breaks[pageIndex+1]<=offset)pageIndex++;
  toEnd=false;keepY=offset>breaks[pageIndex]?Math.round((offset-breaks[pageIndex])*scale):-1;
  if(picking)picker(false);
  updateSplit();showPreview();
 }
 boolean canTurn(int delta){
  return separate&&plan!=null&&!busy&&pageIndex+delta>=0&&pageIndex+delta<breaks.length-1;
 }
 void turnPage(int delta){
  boolean turn=canTurn(delta);
  if(turn){
   pageIndex+=delta;toEnd=false;keepY=-1;showPreview();
   image.setTranslationX(delta*a.dp(32));
  }
  image.animate().translationX(0).setDuration(150).start();
 }
 // Lock the gesture axis before the range editor or ScrollView starts moving.
 final class PageScroll extends ScrollView {
  float downX,downY;
  int axis;
  final int slop;
  PageScroll(){super(a);slop=ViewConfiguration.get(a).getScaledTouchSlop();}
  @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
   super.onSizeChanged(w,h,oldW,oldH);
   if(image!=null)image.invalidate();
  }
  @Override public boolean dispatchTouchEvent(MotionEvent event){
   int action=event.getActionMasked();
   if(picking){if(action==MotionEvent.ACTION_UP)picker(false);return true;}
   if(action==MotionEvent.ACTION_DOWN){
    image.animate().cancel();image.setTranslationX(0);
    downX=event.getX();downY=event.getY();axis=separate&&!busy?0:1;
   }
   float dx=event.getX()-downX,dy=event.getY()-downY;
   if(action==MotionEvent.ACTION_POINTER_DOWN){
    if(axis==2){image.animate().translationX(0).setDuration(120).start();axis=3;}
    else axis=1;
   }
   if(axis==3)return true;
   if(axis==0&&action==MotionEvent.ACTION_MOVE&&Math.max(Math.abs(dx),Math.abs(dy))>slop){
    axis=Math.abs(dx)>Math.abs(dy)*1.25f?2:1;
    if(axis==2){
     MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);
     super.dispatchTouchEvent(cancel);cancel.recycle();
    }
   }
   if(axis!=2)return super.dispatchTouchEvent(event);
   int delta=dx<0?1:-1;
   if(action==MotionEvent.ACTION_MOVE)image.setTranslationX(dx*(canTurn(delta)?.36f:.1f));
   if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
    if(action==MotionEvent.ACTION_UP&&Math.abs(dx)>=a.dp(32))turnPage(delta);
    else image.animate().translationX(0).setDuration(120).start();
    axis=0;
   }
   return true;
  }
 }
 void previewHint(){
  if(separate){
   pageBack.setEnabled(canTurn(-1));pageNext.setEnabled(canTurn(1));
   pageBack.setAlpha(pageBack.isEnabled()?1f:.3f);pageNext.setAlpha(pageNext.isEnabled()?1f:.3f);
   hint.setText((pageIndex+1)+" / "+(breaks.length-1)+"  ·  左右滑动翻页");return;
  }
  String count="已选 "+(last-first+1)+" 段";
  boolean drag=direct&&!styling&&!expanded;
  if(direct)count=clipped==null?"已选 "+(pieceEnd-piece+1)+" / "+pieces.size()+" 句":"自由选字";
  if(drag&&pieceEnd-piece+1<pieces.size())count+="  ·  上下拖动卡片换文";
  else if(scroll.canScrollVertically(1)||scroll.canScrollVertically(-1))count+=drag?"  ·  放大查看长图":"  ·  上下滑动预览长图";
  hint.setText(count);
 }
 void showPreview(){
  ExportPlan ready=plan;
  previewImage=null;image.animate().cancel();image.setTranslationX(0);
  if(separate){
   pageIndex=toEnd?breaks.length-2:Math.min(pageIndex,breaks.length-2);
   image.setImageDrawable(new StripPreview(this,ready,breaks[pageIndex],breaks[pageIndex+1]));
  }else if(ready.previewHeight<=1536&&breaks.length<=2){
   previewImage=ready.bitmap(true);image.setImageBitmap(previewImage);
  }else image.setImageDrawable(new StripPreview(this,ready));
  previewHint();
  android.graphics.drawable.Drawable frame=image.getDrawable();
  if(keepY<0&&!toEnd)scroll.scrollTo(0,0);
  scroll.post(()->{
   if(plan!=ready||image.getDrawable()!=frame)return;
   scroll.scrollTo(0,keepY>=0?keepY:toEnd?image.getHeight():0);keepY=-1;
   if(!busy)previewHint();
  });
 }
 final Runnable render=()->{
  if(closed)return;
  previewImage=null;plan=null;
  if(measuring){hint.setText("正在对齐原文…");return;}
  try{
   plan=new ExportPlan(this);
   if(headingDepth!=0&&plan.chapters.level(headingDepth)!=headingDepth)headingDepth=0;
   breaks=plan.pages(headingDepth);updateSplit();showPreview();
  }catch(RuntimeException|OutOfMemoryError problem){
   plan=null;updateSplit();image.setImageDrawable(null);hint.setText(!original&&!showTitle&&first==0&&last==0&&fileLabel(0)?"仅选中标题，请扩展选区或打开原文标题":"选区过长或无法渲染，请缩小范围");
  }
 };
 // Reference renderer used for pixel comparisons. Production exports use strips.
 Bitmap output(boolean small){return new ExportPlan(this).bitmap(small);}
 void rangeLabels(){
  range.invalidate();
  previous.setEnabled(piece>0);previous.setAlpha(piece>0?1f:.38f);
  next.setEnabled(pieceEnd+1<pieces.size());next.setAlpha(next.isEnabled()?1f:.38f);
  String unit=direct?" 句":" 段";
  left.setText("起点   第 "+(lowIndex()+1)+unit);right.setText("终点   第 "+(highIndex()+1)+unit);
  previous.setText(pieceEnd>piece?"前移一句":"上一句");next.setText(pieceEnd>piece?"后移一句":"下一句");
 }
 void rangeChanged(boolean end){
  toEnd=end;rangeLabels();requestRender();
 }
 void refresh(boolean end){
  toEnd=end;rangeLabels();
  prepareRules(x.dialog);
  card.setSelected(!original);style.setSelected(original);
  card.setBackground(original?null:a.bg(a.WHITE,21));style.setBackground(original?a.bg(a.WHITE,21):null);
  card.setTextColor(original?a.GRAY:a.RED);style.setTextColor(original?a.RED:a.GRAY);
  heading.setText("原文标题");
  logo.setText("标志");logo.setContentDescription(showLogo?"隐藏分享标志":"显示分享标志");
  author.setText("头像署名");qr.setText("二维码");
  dateButton.setText(dateNames[dateMode]);
  panel(styling);
  state(heading,showTitle);state(logo,showLogo);state(author,signed);state(qr,code!=null);state(dateButton,true);appearanceState();
  requestRender();
 }
 void requestRender(){
  image.removeCallbacks(render);previewImage=null;plan=null;image.postOnAnimation(render);
 }
 void finish(boolean save){
  if(loadingFace){a.toast("正在加载字体");return;}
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
    rangeChanged(!low);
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
     if(save){a.toast(pages.length>2?"已保存 "+(pages.length-1)+" 张到相册":"已保存到相册");return;}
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
