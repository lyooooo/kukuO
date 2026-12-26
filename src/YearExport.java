package app.weizhuang.biji;

import android.content.Intent;
import android.graphics.*;
import android.net.Uri;
import android.os.Build;
import android.util.Base64;
import android.view.*;
import android.widget.*;
import static android.view.ViewGroup.LayoutParams.*;

// One decoded frame at a time. Save/share the same bitmap the user inspected.
final class YearExport {
 final YearPages p;
 final Main a;
 final Experience x;
 final ImageView preview;
 final TextView status,one,all,save,send;
 int ticket;
 boolean busy,grid;
 Bitmap result;
 YearExport(YearPages pages){
  p=pages;a=p.a;x=p.x;
  preview=new ImageView(a);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
  status=a.txt("",13,p.muted,false);
  one=x.act("当前页",14,p.ink,()->start(false));
  all=x.act("九宫格",14,p.ink,()->start(true));
  save=x.inline(x.act("保存图片",15,0xff342349,()->publish(true)),"download",16);
  send=x.inline(x.act("分享",15,a.WHITE,()->publish(false)),"share",16);
 }
 void open(){
  LinearLayout b=p.body(),tabs=x.row();
  tabs.setBackground(a.bg(p.surface,22));x.pad(tabs,3,3);
  x.add(tabs,one,0,40);x.add(tabs,all,0,40);x.put(b,tabs);a.space(b,12);
  int h=a.getResources().getConfiguration().screenHeightDp;
  x.add(b,preview,MATCH_PARENT,Math.max(228,Math.min(556,h-320)));
  a.space(b,8);x.put(b,status);
  x.add(b,x.act("返回回顾",14,p.accent,p::back),MATCH_PARENT,44);
  if(Build.VERSION.SDK_INT>=29){
   save.setBackground(a.bg(0xffeee3ff,22));x.add(p.footer,save,0,46);a.spaceHorizontal(p.footer,10);
  }
  send.setBackground(a.bg(a.RED,22));x.add(p.footer,send,0,46);
  start(false);
 }
 void actions(boolean on){
  for(View v:new View[]{save,send}){v.setEnabled(on);v.setAlpha(on?1:.45f);}
 }
 void close(){ticket++;preview.setImageDrawable(null);result=null;}
 boolean current(int t){return t==ticket&&p.export==this&&a.store==p.owner&&p.dialog.isShowing();}
 void start(boolean multiple){
  if(busy)return;
  close();grid=multiple;actions(false);
  one.setBackground(grid?null:a.bg(a.RED,20));all.setBackground(grid?a.bg(a.RED,20):null);
  preview.setContentDescription(grid?"年度回顾九宫格":"第 "+(p.page+1)+" 页预览");
  status.setText("正在整理书页…");
  int t=ticket;
  try{
   result=Bitmap.createBitmap(grid?1680:840,grid?2720:1360,Bitmap.Config.ARGB_8888);
   result.eraseColor(0xff11132c);frame(t,0,0);
  }catch(RuntimeException|OutOfMemoryError ex){failed(t);}
 }
 void failed(int t){
  if(!current(t))return;
  ticket++;result=null;actions(false);status.setText("生成失败，点上方选项重试");
 }
 void frame(int t,int pos,int wait){
  if(!current(t))return;
  int i=grid?pos:p.page,id=p.deck.get(i);
  YearStage stage=p.stage;
  if(stage.web==null||!stage.ready||stage.installed!=p.generation||wait>=60){
   try{place(t,pos,still(id));}catch(RuntimeException|OutOfMemoryError e){failed(t);}
   return;
  }
  if(grid||id!=YearPages.NIGHT)stage.ensureCovers();
  if(stage.fetching&&!stage.loaded){preview.postDelayed(()->frame(t,pos,wait+1),100);return;}
  try{
   String data=YearStage.encoded(YearStage.page(p.book,p.story(id),p.label(id),i));
   stage.web.evaluateJavascript("yearPhoto('"+data+"')",s->{
    if(!current(t))return;
    if("\"\"".equals(s)){preview.postDelayed(()->frame(t,pos,wait+1),100);return;}
    if(s==null||s.length()<8||s.length()>3000000){failed(t);return;}
    a.images.execute(()->{
     try{
      byte[] raw=Base64.decode(s.substring(1,s.length()-1),Base64.DEFAULT);
      Bitmap b=BitmapFactory.decodeByteArray(raw,0,raw.length);
      a.runOnUiThread(()->place(t,pos,b));
     }catch(RuntimeException|OutOfMemoryError e){a.runOnUiThread(()->failed(t));}
    });
   });
  }catch(Exception e){failed(t);}
 }
 Bitmap still(int id){
  LinearLayout b=x.col();b.setGravity(Gravity.CENTER);p.render(b,id);
  int w=p.dp(328);
  b.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.UNSPECIFIED);
  int h=b.getMeasuredHeight();b.layout(0,0,w,h);
  Bitmap image=Bitmap.createBitmap(840,1360,Bitmap.Config.ARGB_8888);
  Canvas c=new Canvas(image);c.drawColor(0xff16193c);
  float k=Math.min(750f/w,1210f/Math.max(1,h));
  c.translate((840-w*k)/2,(1360-h*k)/2);c.scale(k,k);b.draw(c);
  return image;
 }
 void place(int t,int pos,Bitmap frame){
  if(!current(t)){if(frame!=null)frame.recycle();return;}
  if(frame==null){failed(t);return;}
  Canvas c=new Canvas(result);
  int w=grid?560:840,h=grid?906:1360,l=pos%3*w,y=pos/3*h,pad=grid?5:0;
  Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
  c.drawBitmap(frame,null,new Rect(l+pad,y+pad,l+w-pad,y+h-pad),paint);frame.recycle();
  if(grid&&pos<8){status.setText("正在整理书页  "+(pos+1)+" / 9");preview.post(()->frame(t,pos+1,0));return;}
  preview.setImageBitmap(result);actions(true);
  status.setText("分享前，请检查图片里的文件名、封面和批注");
 }
 void publish(boolean local){
  if(busy||result==null||!send.isEnabled())return;
  int t=ticket;Bitmap image=result;busy=true;actions(false);
  status.setText(local?"正在保存…":"正在准备分享…");
  a.images.execute(()->{
   Uri uri=null;boolean ok=false;
   try{
    if(local)GallerySave.save(a,image);else uri=SharedImages.create(a,image);
    ok=true;
   }catch(Exception|OutOfMemoryError ignored){}
   Uri shared=uri;boolean success=ok;
   a.runOnUiThread(()->{
    if(!current(t))return;
    busy=false;actions(true);
    status.setText(!success?"导出失败，请检查可用空间":local?"已保存到相册":"分享前，请检查图片里的文件名、封面和批注");
    if(shared!=null)try{a.startActivity(Intent.createChooser(ImageExport.send(shared),"分享年度回顾"));}
    catch(RuntimeException e){a.toast("无法打开系统分享");}
   });
  });
 }
}
