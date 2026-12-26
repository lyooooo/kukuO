package app.weizhuang.biji;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
import android.widget.ImageView;

// The ScrollView moves the ImageView's display list; invalidate it on scroll to
// record only visible tiles. Never recycle a bitmap still owned by RenderThread.
final class StripPreview extends Drawable {
 final ImageExport editor;
 final ExportPlan plan;
 final LruCache<Integer,Bitmap> tiles=new LruCache<>(4);
 final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
 final Rect visible=new Rect();
 boolean failed;
 final int from,height;
 StripPreview(ImageExport e,ExportPlan p){editor=e;plan=p;from=-1;height=p.previewHeight;}
 StripPreview(ImageExport e,ExportPlan p,int start,int end){
  editor=e;plan=p;from=start;height=Math.max(1,Math.round((end-start)*(float)p.previewWidth/p.width));
 }
 public int getIntrinsicWidth(){return plan.previewWidth;}
 public int getIntrinsicHeight(){return height;}
 public int getOpacity(){return PixelFormat.OPAQUE;}
 public void setAlpha(int a){paint.setAlpha(a);}
 public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}
 public void draw(Canvas c){
  ImageView v=editor.image;
  if(failed||editor.closed)return;
  int top=editor.scroll.getScrollY()-v.getTop();
  visible.set(0,top,v.getWidth(),top+editor.scroll.getHeight());
  int step=StripPng.ROWS;
  float scale=Math.min((float)v.getWidth()/plan.previewWidth,(float)v.getHeight()/height);
  if(scale<=0)return;
  float offset=(v.getHeight()-scale*height)/2;
  int start=Math.max(0,(int)((visible.top-offset)/scale)-1);
  int end=Math.min(height,(int)Math.ceil((visible.bottom-offset)/scale)+1);
  try{
   for(int y=start/step*step;y<end;y+=step){
    Bitmap tile=tiles.get(y);
    if(tile==null){
     if(editor.plan!=plan)continue;
     int h=Math.min(step,height-y);
     tile=Bitmap.createBitmap(plan.previewWidth,h,Bitmap.Config.ARGB_8888);
     if(from<0)plan.draw(tile,true,y,h);else plan.drawPage(tile,from,y);
     tiles.put(y,tile);
    }
    c.drawBitmap(tile,0,y,paint);
   }
  }catch(RuntimeException|OutOfMemoryError ex){
   failed=true;tiles.evictAll();
   v.post(()->{if(editor.plan==plan&&v.getDrawable()==this){editor.plan=null;editor.hint.setText("预览失败，请缩小范围后重试");}});
  }
 }
}
