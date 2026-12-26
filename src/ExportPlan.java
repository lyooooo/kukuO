package app.weizhuang.biji;

import android.graphics.*;
import java.util.*;

// One layout in final output coordinates. A strip is a half-open interval [y, y+rows).
final class ExportPlan {
 final ImageExport editor;
 final ShareCard card;
 final int width,height,previewWidth,previewHeight,top,bottom,paper;
 final ArrayList<Integer> cuts,lines;
 final ChapterPages chapters=new ChapterPages();
 static final int PAGE=7850;
 ExportPlan(ImageExport e){
  editor=e;paper=e.a.readerPaper;
  if(e.original){
   card=null;top=e.tops.get(e.first);bottom=e.ends.get(e.last);
   if(top<0||bottom<=top||bottom>e.sourceHeight()||e.sourceWidth()<=0)throw new IllegalArgumentException();
   int w=Math.min(1080,e.sourceWidth()),p=pad(w),small=Math.min(540,w);
   width=w+2*p;height=scaled(bottom-top,w)+2*p;
   previewWidth=small+2*pad(small);previewHeight=scaled(bottom-top,small)+2*pad(small);
   cuts=new ArrayList<>();lines=new ArrayList<>();
   for(int i=e.first;i<=e.last;i++){
    int before=0;
    if(i>e.first){
     int end=e.ends.get(i-1),next=e.tops.get(i);
     // DOM rectangles round the previous bottom up and the next top down.
     before=end<=next+1?p+scaled(next+(end-next)/2-top,w):-1;
     if(before>0&&before<height)cuts.add(before);
    }
    if(!e.separator(i))chapters.block(before,e.headings.get(i));
   }
  }else{
   top=bottom=0;card=new ShareCard(e);card.measure(chapters);
   width=1080;height=card.height;previewWidth=540;previewHeight=(height+1)/2;
   cuts=card.cuts;lines=card.lineCuts;
  }
  if(height<1||height>StripPng.MAX_HEIGHT)throw new IllegalArgumentException();
  chapters.protect(cuts,lines);
 }
 int pad(int width){return Math.max(1,width/24);}
 int scaled(int h,int w){return (int)Math.ceil(h*((double)w/editor.sourceWidth()));}
 void draw(Bitmap image,boolean preview,int y,int rows){
  Canvas c=new Canvas(image);
  c.clipRect(0,0,image.getWidth(),rows);
  c.translate(0,-y);paint(c,preview);
 }
 // Scale the final export coordinates after slicing. Preview padding can round differently.
 void drawPage(Bitmap tile,int from,int y){
  Canvas c=new Canvas(tile);
  c.translate(0,-y);float scale=(float)previewWidth/width;c.scale(scale,scale);
  c.translate(0,-from);paint(c,false);
 }
 private void paint(Canvas c,boolean preview){
  if(card!=null){
   if(preview)c.scale(.5f,.5f);
   try{card.draw(c);}finally{card.c=null;}
  }else{
   c.drawColor(paper);
   int w=Math.min(editor.sourceWidth(),preview?540:1080);
   c.translate(pad(w),pad(w));float scale=(float)w/editor.sourceWidth();c.scale(scale,scale);
   if(c.clipRect(0,0,editor.sourceWidth(),bottom-top))editor.drawSection(c,top,bottom,paper);
  }
 }
 Bitmap bitmap(boolean preview){
  int h=preview?previewHeight:height,w=preview?previewWidth:width;
  Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);draw(b,preview,0,h);return b;
 }
 static int nearest(List<Integer> points,int lo,int hi,int target){
  int best=-1;
  for(int p:points)if(p>=lo&&p<=hi&&(best<0||Math.abs(p-target)<Math.abs(best-target)))best=p;
  return best;
 }
 // The selector, preview and exporter share the same boundaries for each depth.
 private final int[][] byDepth=new int[7][];
 int[] pages(){return pages(0);}
 int[] pages(int preferred){
  int depth=chapters.level(preferred);
  if(byDepth[depth]==null)byDepth[depth]=chapters.plan(depth,height,cuts,lines);
  return byDepth[depth];
 }
}
