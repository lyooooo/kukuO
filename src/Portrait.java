package app.weizhuang.biji;
import android.content.Context;
import android.graphics.*;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.AtomicFile;
import android.view.*;
import java.io.*;

final class Portrait extends View {
 static File file(Context c,String key,boolean face){
  return new File(c.getNoBackupFilesDir(),key+(face?".face.png":".banner.jpg"));
 }
 static Bitmap load(Context c,String key,boolean face){
  try(InputStream in=new AtomicFile(file(c,key,face)).openRead()){return BitmapFactory.decodeStream(in);}
  catch(IOException e){return null;}
 }
 static boolean save(Context c,String key,boolean face,Bitmap bitmap){
  AtomicFile f=new AtomicFile(file(c,key,face));FileOutputStream stream=null;
  try{
   if(bitmap==null){f.delete();return !f.getBaseFile().exists();}
   stream=f.startWrite();
   if(!bitmap.compress(face?Bitmap.CompressFormat.PNG:Bitmap.CompressFormat.JPEG,90,stream))throw new IOException();
   f.finishWrite(stream);return true;
  }catch(Exception e){if(stream!=null)f.failWrite(stream);return false;}
 }
 static Bitmap decode(Context c,Uri uri,boolean face){
  try{
   BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
   try(InputStream in=c.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opts);}
   if(opts.outWidth<=0||opts.outHeight<=0)return null;
   opts.inJustDecodeBounds=false;opts.inSampleSize=1;
   while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>(face?1200:2048))opts.inSampleSize*=2;
   int angle=1;
   try(InputStream in=c.getContentResolver().openInputStream(uri)){angle=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);}catch(IOException ignored){}
   Bitmap b;
   try(InputStream in=c.getContentResolver().openInputStream(uri)){b=BitmapFactory.decodeStream(in,null,opts);}
   if(b==null||angle<2||angle>8)return b;
   Matrix m=new Matrix();m.setRotate(new int[]{0,0,0,180,180,90,90,-90,-90}[angle]);
   if(angle==2||angle==4||angle==5||angle==7)m.postScale(-1,1);
   return Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),m,true);
  }catch(Exception|OutOfMemoryError e){return null;}
 }
 final Bitmap source;
 final boolean face;
 final Paint paint=new Paint(3);
 float x,y,z=1,lastX,lastY;
 Portrait(Main a,Bitmap b,boolean face){super(a);source=b;this.face=face;setContentDescription("拖动调整图片位置");}
 protected void onMeasure(int ws,int hs){
  int w=MeasureSpec.getSize(ws);setMeasuredDimension(w,face?Math.min(w,Math.round(265*getResources().getDisplayMetrics().density)):w*8/15);
 }
 float width(){return face?getHeight():getWidth();}
 float scale(){return z*Math.max(width()/source.getWidth(),getHeight()/(float)source.getHeight());}
 float clamp(float value,float limit){limit=Math.max(0,limit);return Math.max(-limit,Math.min(value,limit));}
 void bound(){x=clamp(x,(source.getWidth()*scale()-width())/2);y=clamp(y,(source.getHeight()*scale()-getHeight())/2);}
 void zoom(float v){x*=v/z;y*=v/z;z=v;bound();invalidate();}
 public boolean onTouchEvent(MotionEvent e){
  int act=e.getActionMasked();
  getParent().requestDisallowInterceptTouchEvent(act!=MotionEvent.ACTION_UP&&act!=MotionEvent.ACTION_CANCEL);
  if(act==MotionEvent.ACTION_MOVE){x+=e.getX()-lastX;y+=e.getY()-lastY;bound();invalidate();}
  lastX=e.getX();lastY=e.getY();return true;
 }
 void drawImage(Canvas c,float w,float h){
  c.save();c.translate(w/2,h/2);float k=w/width();c.scale(k,k);c.translate(x,y);
  c.scale(scale(),scale());c.drawBitmap(source,-source.getWidth()/2f,-source.getHeight()/2f,paint);c.restore();
 }
 protected void onDraw(Canvas c){
  if(face){Path p=new Path();p.addCircle(getWidth()/2f,getHeight()/2f,getHeight()/2f,Path.Direction.CW);c.clipPath(p);}
  if(!face)drawImage(c,width(),getHeight());
  if(face){c.translate((getWidth()-width())/2,0);drawImage(c,width(),getHeight());}
 }
 Bitmap result(){
  Bitmap out=Bitmap.createBitmap(face?320:1080,face?320:576,Bitmap.Config.ARGB_8888);
  drawImage(new Canvas(out),out.getWidth(),out.getHeight());return out;
 }
}
