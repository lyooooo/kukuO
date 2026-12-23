package app.weizhuang.biji;
import android.graphics.*;

final class Paper {
 private static Bitmap grain;
 static void paint(Canvas c,float w,float h,int b,boolean decorate,float step,int count){
  if(w<=0)return;
  Paint p=new Paint(3);
  if(grain==null){
   int[] dots=new int[96*96];java.util.Random r=new java.util.Random(23);
   for(int i=0;i<dots.length;i++)dots[i]=r.nextBoolean()?0x15ffffff:r.nextInt(10)<<24|0x583816;
   grain=Bitmap.createBitmap(dots,96,96,Bitmap.Config.ARGB_8888);
  }
  p.setShader(new BitmapShader(grain,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT));
  c.drawRect(0,0,w,h,p);p.setShader(null);
  c.save();float k=w/180f;c.scale(k,k);float H=h/k;
  p.setStrokeWidth(.55f);
  if(b==7&&decorate){
   c.rotate(-5,90,10);p.setColor(0x89d7b687);Path tape=new Path();tape.moveTo(59,4);tape.lineTo(122,4);
   for(int i=1;i<=8;i++)tape.lineTo(122-i%2*1.7f,4+2*i);
   for(int i=8;i>=0;i--)tape.lineTo(59+i%2*1.7f,4+2*i);
   tape.close();c.drawPath(tape,p);
  }else if(b==8){
   p.setShader(new LinearGradient(161,H-19,180,H,new int[]{0xfffff3bf,0xfff7dc82,0xffac893f,0xfffaf7ed},new float[]{0,.46f,.58f,.8f},Shader.TileMode.CLAMP));
   Path fold=new Path();fold.moveTo(151,H);fold.quadTo(165,H-1,165,H-14);fold.quadTo(179,H-15,180,H-29);fold.lineTo(180,H);fold.close();c.drawPath(fold,p);
  }else if(b==9){
   float gap=step>0?step/k:16;
   p.setColor(0x404a849d);for(float y=((H-count*gap)/2+gap*.92f)%gap;y<H;y+=gap)c.drawLine(23,y,180,y,p);
   for(int j=1;j<=3;j++){float y=H*j/4;p.setColor(0x66515961);c.drawCircle(12,y,4.4f,p);p.setColor(0xfffafafa);c.drawCircle(12,y+1,4,p);}
  }else if(b==10){
   p.setColor(0x40829a6f);for(int x=6;x<180;x+=11)c.drawLine(x,0,x,H,p);
   for(int y=4;y<H;y+=11)c.drawLine(0,y,180,y,p);
   if(decorate){
    c.translate(0,2);c.rotate(22,155,15);Path clip=new Path();clip.moveTo(150,1);clip.lineTo(150,24);clip.cubicTo(150,31,160,31,160,24);clip.lineTo(160,4);
    clip.cubicTo(160,-2,152,-2,152,4);clip.lineTo(152,21);clip.cubicTo(152,26,158,26,158,21);clip.lineTo(158,6);
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setColor(0xff686658);c.drawPath(clip,p);p.setStrokeWidth(.65f);p.setColor(0xfffaf9ec);c.drawPath(clip,p);
   }
  }else if(b==11){
   p.setColor(0x998e584e);for(int x=2;x<180;x+=9)c.drawLine(x,13,x+5,13,p);
  }else if(b==12){p.setColor(0xb7c07858);c.drawLine(16,0,16,H,p);}
  c.restore();
 }
}
