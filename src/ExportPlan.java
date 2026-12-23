package app.weizhuang.biji;

import android.graphics.*;
import java.util.*;

// One layout in final output coordinates. A strip is a half-open interval [y, y+rows).
final class ExportPlan {
 final ImageExport editor;
 final ShareCard card;
 final int width,height,previewWidth,previewHeight,top,bottom,paper;
 final ArrayList<Integer> cuts,lines;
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
   for(int i=e.first;i<e.last;i++){
    int end=e.ends.get(i),next=e.tops.get(i+1);
    if(end<=next)cuts.add(p+scaled(end+(next-end)/2-top,w));
   }
  }else{
   top=bottom=0;card=new ShareCard(e);card.measure();
   width=1080;height=card.height;previewWidth=540;previewHeight=(height+1)/2;
   cuts=card.cuts;lines=card.lineCuts;
  }
  if(height<1||height>StripPng.MAX_HEIGHT)throw new IllegalArgumentException();
 }
 int pad(int width){return Math.max(1,width/24);}
 int scaled(int h,int w){return (int)Math.ceil(h*((double)w/editor.sourceWidth()));}
 void draw(Bitmap image,boolean preview,int y,int rows){
  Canvas c=new Canvas(image);
  c.clipRect(0,0,image.getWidth(),rows);
  c.translate(0,-y);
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
 int[] pages(){
  ArrayList<Integer> ends=new ArrayList<>();ends.add(0);
  int at=0;
  while(height-at>PAGE){
   int remaining=height-at,n=(remaining+PAGE-1)/PAGE,target=at+remaining/n;
   int lo=at+Math.max(1,(target-at)/2),hi=Math.min(height-800,at+PAGE);
   int cut=nearest(cuts,lo,hi,target);
   if(cut<0)cut=nearest(lines,lo,hi,target);
   // Very tall indivisible panels are sliced without dropping or repeating pixels.
   at=cut<0?target:cut;ends.add(at);
  }
  ends.add(height);
  int[] result=new int[ends.size()];for(int i=0;i<result.length;i++)result[i]=ends.get(i);
  return result;
 }
}
