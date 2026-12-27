package app.weizhuang.biji;
import android.graphics.*;
import android.text.*;
import java.util.*;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

// Stable 1080px design space, shared by the low-resolution editor and final PNG.
final class ShareCard {
 final ImageExport e;
 final int paper,ink,muted,body;
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final ArrayList<Runnable> layers=new ArrayList<>();
 final ArrayList<Integer> cuts=new ArrayList<>(),lineCuts=new ArrayList<>();
 final ArrayList<Integer> starts=new ArrayList<>();
 void layer(int top,Runnable draw){
  if(!layers.isEmpty())cuts.add(top-16);
  starts.add(top);layers.add(draw);
 }
 void breaks(StaticLayout block,int top){
  for(int i=1;i<block.getLineCount();i++)lineCuts.add(top+block.getLineTop(i));
 }
 Canvas c;
 int y=72;
 ShareCard(ImageExport editor){
  e=editor;colors=e.cardColors();
  paper=colors.paper;ink=body=colors.ink;muted=colors.muted;
  accent=colors.accent;marker=colors.soft;
 }
 static BitMatrix qr(String url)throws WriterException{
  return new QRCodeWriter().encode(url,BarcodeFormat.QR_CODE,1,1,Collections.singletonMap(EncodeHintType.CHARACTER_SET,"UTF-8"));
 }
 static final int LEFT=80,WIDTH=920;
 static final int PAPER=ReadingColors.LIGHT,NIGHT=ReadingColors.DARK;
 final ReadingColors colors;
 final int accent,marker;
 static final class Book {
  static Typeface load(Main a){
   try{return Typeface.createFromAsset(a.getAssets(),"vi/Excerpt.otf");}
   catch(RuntimeException missing){return Typeface.SERIF;}
  }
 }
 static final float[] HEADING_SCALE={1f,1.52f,1.28f,1.14f,1.04f,.96f,.88f};
 StaticLayout layout(String s,int size,int color){return layout(s,size,color,0);}
 StaticLayout layout(String s,int size,int color,int level){
  String key=s.length()<=1024?level+"/"+size+"/"+color+"/"+s:null;
  StaticLayout cached=key==null?null:e.layouts.get(key);
  if(cached!=null)return cached;
  TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
  p.setTextSize(size);p.setColor(color);
  if(e.book==null)e.book=Book.load(e.a);
  p.setTypeface(e.book);p.setLetterSpacing(level==0?.055f:.018f);
  p.setFakeBoldText(level!=0);
  p.setStyle(Paint.Style.FILL_AND_STROKE);p.setStrokeWidth(size*0.012f);p.setStrokeJoin(Paint.Join.ROUND);
  int width=level==2?WIDTH-Math.round(size*.58f):WIDTH;
  StaticLayout result=StaticLayout.Builder.obtain(s,0,s.length(),p,width).setIncludePad(false)
   .setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY).setLineSpacing(0,1.01f).build();
  if(key!=null)e.layouts.put(key,result);return result;
 }
 // The same layout drives measuring, chapter boundaries, preview and strip drawing.
 void textBlock(String text,int size,int level){
  if(level==0){
   if(layers.isEmpty()){quoted=true;y+=102;}
   passage(text,size,layers.isEmpty());return;
  }
  int top=y,em=Math.round(size*HEADING_SCALE[level]);
  StaticLayout block=layout(text,em,ink,level);
  layer(top,()->{
   c.save();c.translate(LEFT,top);
   if(level==2){
    int radius=Math.max(2,Math.round(em*.08f)),half=Math.round(em*.43f);
    int mid=(block.getLineAscent(0)+block.getLineDescent(0))/2+block.getLineBaseline(0);
    paint.setColor(accent);c.drawRoundRect(0,mid-half,2*radius,mid+half,radius,radius,paint);
    c.translate(WIDTH-block.getWidth(),0);
   }
   block.draw(c);c.restore();
  });
  y+=block.getHeight();
  if(y>StripPng.MAX_HEIGHT)throw new IllegalArgumentException();
 }
 int previousLevel;
 void beginBlock(ChapterPages chapters,int level,boolean separator,int size){
  if(!layers.isEmpty())y+=previousLevel>0?22:level>0?Math.max(44,size):32;
  if(!separator)chapters.block(layers.isEmpty()?0:y-16,level);
  previousLevel=level;
 }
 // Do not paraphrase the selection. Only a short opening sentence is promoted.
 static int opening(String s){
  int end=0;
  for(int i=0;i<s.length()&&i<110;i++){
   char ch=s.charAt(i);
   if(ch=='\n'){end=i;break;}
   if("。！？!?".indexOf(ch)>=0||ch=='.'&&(i+1==s.length()||Character.isWhitespace(s.charAt(i+1)))){
    end=i+1;
    while(end<s.length()&&"。！？!?」』”’）】".indexOf(s.charAt(end))>=0)end++;
    break;
   }
  }
  return end==0?s.length():end;
 }
 void passage(String value,int size,boolean lead){
  if(value.isEmpty())return;
  StaticLayout block=null;
  if(lead){
   int cut=opening(value);
   if(cut>160){paragraph(layout(value,size,body));return;}
   String first=value.substring(0,cut);
   StaticLayout big=layout(first,Math.round(size*1.19f),ink);
   if(big.getLineCount()<=3){
    int pause=first.indexOf('，')+1;
    if(pause>=3&&pause<=8&&big.getLineCount()>1&&first.length()-pause>=4){
     StaticLayout split=layout(first.substring(0,pause)+"\n"+first.substring(pause),Math.round(size*1.19f),ink);
     if(split.getLineCount()<=big.getLineCount())big=split;
    }
    paragraph(big);
    String rest=value.substring(cut).trim();
    if(rest.isEmpty())return;
    y+=22;block=layout(rest,size,body);
   }
  }
  paragraph(block==null?layout(value,size,body):block);
 }
 void paragraph(StaticLayout block){
  int top=y;breaks(block,top);
  layer(top,()->{
   c.save();c.translate(LEFT,top);block.draw(c);c.restore();
  });
  y+=block.getHeight();if(y>StripPng.MAX_HEIGHT)throw new IllegalArgumentException();
 }
 void quote(int top){
  c.save();c.translate(LEFT,top);paint.setColor(accent);
  Path p=new Path();p.moveTo(40,0);p.cubicTo(18,9,0,30,0,50);
  p.cubicTo(0,82,45,79,45,53);p.cubicTo(45,40,36,32,22,33);
  p.quadTo(27,18,46,6);p.close();
  c.drawPath(p,paint);c.translate(55,0);c.drawPath(p,paint);c.restore();
 }
 void label(String s,int x,int baseline,int size,int color,Typeface font,boolean right,int max){
  TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);p.setTextSize(size);p.setTypeface(font);
  p.setTextAlign(right?Paint.Align.RIGHT:Paint.Align.LEFT);
  c.drawText(TextUtils.ellipsize(s.replace('\n',' '),p,max,TextUtils.TruncateAt.END).toString(),x,baseline,p);
 }
 void header(boolean show){
  if(e.signed){
   Bitmap avatar=e.x.avatar;
   if(avatar==null)avatar=e.x.avatar=e.x.asset("vi/avatar.png");
   c.save();c.translate(LEFT,88);
   Path circle=new Path();circle.addCircle(90,90,90,Path.Direction.CW);c.clipPath(circle);
   paint.setAlpha(255);e.x.crop(c,avatar,180,180,paint);c.restore();
   label(e.x.nickname(),302,show?165:199,62,ink,e.a.strong,false,698);
  }
  if(show){
   String title=e.title.trim();
   if(!title.startsWith("《")||!title.endsWith("》"))title="《"+title+"》";
   label("摘录于 "+title,e.signed?302:LEFT,e.signed?236:126,44,muted,e.a.regular,false,e.signed?698:WIDTH);
  }
 }
 void quoteBlock(CharSequence text,int size){
  int top=y;
  if(text.length()==0){
   layer(top,()->{paint.setColor(colors.line);c.drawRect(LEFT,top,LEFT+WIDTH,top+3,paint);});
   y+=3;return;
  }
  TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
  p.setTextSize(Math.min(Math.round(50*e.shareSize/18f),size));p.setTypeface(e.faceKey.equals("book")?e.a.regular:e.book);p.setColor(ink);p.linkColor=accent;
  StaticLayout block=StaticLayout.Builder.obtain(text,0,text.length(),p,WIDTH-45)
   .setIncludePad(true).setLineSpacing(0,1.14f).build();
  int h=block.getHeight();breaks(block,top);
  if(h>StripPng.MAX_HEIGHT-y)throw new IllegalArgumentException();
  layer(top,()->{
   c.save();c.translate(LEFT,top);paint.setColor(colors.quote);
   c.drawRoundRect(0,0,9,h,4,4,paint);
   c.translate(45,0);block.draw(c);c.restore();
  });
  y+=h;
 }
 void list(ArrayList<ImageExport.Item> items,int size){
  TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
  p.setTextSize(Math.min(Math.round(46*e.shareSize/18f),size));p.setTypeface(e.faceKey.equals("book")?e.a.regular:e.book);p.setColor(ink);p.linkColor=accent;
  TextPaint bullet=new TextPaint(p);bullet.setColor(accent);bullet.setTextAlign(Paint.Align.RIGHT);
  for(ImageExport.Item item:items){
   if(item!=items.get(0))y+=16;
   int indent=Math.min(item.depth,7)*58+Math.max(64,(int)Math.ceil(bullet.measureText(item.marker))+18);
   StaticLayout block=StaticLayout.Builder.obtain(item.text,0,item.text.length(),p,WIDTH-indent)
     .setIncludePad(false).setLineSpacing(0,1.12f).build();
   int top=y;breaks(block,top);
   layer(top,()->{
    c.save();c.translate(LEFT+indent,top);
    c.drawText(item.marker,-16,block.getLineBaseline(0),bullet);
    block.draw(c);c.restore();
   });
   y+=block.getHeight();if(y>StripPng.MAX_HEIGHT)throw new IllegalArgumentException();
  }
 }
 void codeBlock(String source){
  TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
  p.setTypeface(Typeface.MONOSPACE);p.setColor(ink);
  p.setTextSize(Math.round(34*e.shareSize/18f));
  StaticLayout block=StaticLayout.Builder.obtain(source,0,source.length(),p,WIDTH-64)
    .setIncludePad(true).setLineSpacing(0,1.14f).build();
  int top=y,h=block.getHeight()+52;
  if(h>StripPng.MAX_HEIGHT-y)throw new IllegalArgumentException();
  breaks(block,top+26);
  layer(top,()->{
   c.save();c.translate(LEFT,top);
   paint.setColor(colors.panel);
   c.drawRoundRect(0,0,WIDTH,h,20,20,paint);
   c.translate(32,26);block.draw(c);c.restore();
  });
  y+=h;
 }
 void panel(int i){
  int from=e.tops.get(i),to=e.ends.get(i),top=y;
  float zoom=928f/e.sourceWidth();
  int h=(int)Math.ceil((to-from)*zoom);
  if(h>StripPng.MAX_HEIGHT-y)throw new IllegalArgumentException();
  layer(top,()->{
   c.save();c.translate(76,top);c.clipRect(0,0,928,h);c.drawColor(paper);
   c.scale(zoom,zoom);e.drawSection(c,from,to,paper);c.restore();
  });
  y+=h;
 }
 boolean show,quoted;
 int quoteY,divider,height;
 void measure(ChapterPages chapters){
  show=e.showTitle&&!e.title.isEmpty();
  layers.clear();y=e.signed?350:show?194:84;
  quoteY=y;int total=0;
  android.util.SparseIntArray runs=e.direct&&e.headings.size()>0?new android.util.SparseIntArray():null;
  String excerpt=e.direct?e.excerpt(runs):null;
  if(e.direct)total=excerpt.length();else for(int i=e.first;i<=e.last;i++)if(e.lines.get(i)!=null&&!e.fileLabel(i))total+=e.lines.get(i).length();
  int size=total<=100?80:total<=220?57:total<=480?46:36;
  size=Math.round(size*e.shareSize/18f);
  quoted=false;
  if(e.direct){
   if(runs==null||runs.size()==0)textBlock(excerpt,size,0);
   else for(int i=0;i<runs.size();i++){
    int start=runs.keyAt(i),end=i+1<runs.size()?Math.min(excerpt.length(),runs.keyAt(i+1)):excerpt.length();
    if(start>=end)continue;
    String part=excerpt.substring(start,end).trim();if(part.isEmpty())continue;
    int level=runs.valueAt(i);
    beginBlock(chapters,level,false,size);
    textBlock(part,size,level);
   }
  }
  else for(int i=e.first;i<=e.last;i++){
   String line=e.lines.get(i);
   if(e.fileLabel(i))continue;
   if(line!=null&&line.trim().isEmpty())continue;
   int level=e.headings.get(i);
   beginBlock(chapters,level,e.separator(i),size);
   if(e.lists.get(i)!=null){list(e.lists.get(i),size);continue;}
   String source=e.codeBlocks.get(i);
   if(source!=null){codeBlock(source);continue;}
   CharSequence quote=e.quotes.get(i);
   if(quote!=null){quoteBlock(quote,size);continue;}
   if(line==null)panel(i);else textBlock(line.trim(),size,level);
  }
  if(layers.isEmpty()&&!show)throw new IllegalArgumentException();
  divider=y+(layers.isEmpty()?0:136);
  height=divider+(e.code!=null?250:182);
  if(height>StripPng.MAX_HEIGHT)throw new IllegalArgumentException();
 }
 void draw(Canvas target){
  c=target;c.drawColor(paper);
  Rect clip=c.getClipBounds();
  if(clip.top<quoteY+105){
   paint.setAntiAlias(true);header(show);if(quoted)quote(quoteY);
  }
  for(int i=0;i<layers.size();i++){
   if(starts.get(i)>clip.bottom+20)break;
   if(i+1<starts.size()&&starts.get(i+1)<clip.top-20)continue;
   layers.get(i).run();
  }
  if(clip.bottom<divider)return;
  paint.setColor(colors.line);c.drawRect(76,divider,1004,divider+2,paint);
  int mid=divider+(e.code==null?88:125);
  if(e.showLogo){
   Glyph.brand(c,76,mid-38,76);
   if(e.mark==null||e.markDark!=e.night){e.markDark=e.night;e.mark=e.x.asset(e.night?"vi/wordmark-dark.png":"vi/wordmark.png");}
   if(e.mark!=null)c.drawBitmap(e.mark,null,new Rect(169,mid-22,344,mid+23),paint);
   else label("kukuO",169,mid+18,49,ink,e.a.strong,false,222);
  }
  if(e.code==null)label(e.date,1000,mid+15,42,muted,e.a.latin,true,540);
  else{
   if(!e.caption.isEmpty())label(e.caption,792,mid-4,e.caption.length()>10?32:38,muted,e.a.regular,true,395);
   label(e.date,792,mid+(e.caption.isEmpty()?13:50),34,muted,e.a.latin,true,400);
   int n=e.code.getWidth(),unit=176/n;
   if(unit<2)throw new IllegalArgumentException();
   int ox=916-n*unit/2,oy=mid-n*unit/2;
   paint.setColor(Color.WHITE);c.drawRoundRect(824,mid-92,1008,mid+92,10,10,paint);
   paint.setColor(Color.BLACK);paint.setAntiAlias(false);
   for(int j=0;j<n;j++)for(int i=0;i<n;i++)if(e.code.get(i,j))
    c.drawRect(ox+i*unit,oy+j*unit,ox+(i+1)*unit,oy+(j+1)*unit,paint);
  }
 }
}
