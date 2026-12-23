package app.weizhuang.biji;
import android.graphics.*;
import android.graphics.drawable.Drawable;

// All positions are relative to the header. Keep the moon clear of the search icon.
final class NightSky extends Drawable {
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 final Path ridge=new Path(),star=new Path(),moon=new Path();
 LinearGradient sky;
 NightSky(){
  star.moveTo(0,-1);star.quadTo(.1f,-.1f,.8f,0);star.quadTo(.1f,.1f,0,1);
  star.quadTo(-.1f,.1f,-.8f,0);star.quadTo(-.1f,-.1f,0,-1);
  moon.moveTo(0,-15);moon.cubicTo(-22,-12,-14,21,6,14);moon.quadTo(13,11,14,4);
  moon.cubicTo(3,10,-8,-4,0,-15);
 }
 protected void onBoundsChange(Rect b){
  sky=new LinearGradient(0,0,b.width()*.22f,b.height(),new int[]{0xff48308d,0xff7551bb,0xffad86e5},null,Shader.TileMode.CLAMP);
 }
 void sparkle(Canvas c,float x,float y,float s){
  c.save();c.translate(x,y);c.scale(s,s);c.drawPath(star,p);c.restore();
 }
 public void draw(Canvas c){
  float w=getBounds().width(),h=getBounds().height(),s=Math.min(w/390,h/160);
  p.setShader(sky);c.drawRect(0,0,w,h,p);p.setShader(null);
  p.setColor(0xffffebc2);c.save();c.translate(.8f*w,(w>h*2.7f?.16f:.32f)*h);c.scale(s,s);c.drawPath(moon,p);c.restore();
  sparkle(c,.701f*w,.2f*h,5*s);sparkle(c,.88f*w,.4f*h,4*s);
  p.setColor(0xcde6d9ff);sparkle(c,.21f*w,.17f*h,4*s);sparkle(c,.61f*w,.39f*h,3*s);
  for(int i=1;i<=27;i++)c.drawCircle((i*73%101)*.01f*w,(i*37%53+3)*.01f*h,(i%3+2)*.34f*s,p);
  c.save();c.scale(w/390,h/213);
  ridge.reset();ridge.moveTo(0,111);ridge.cubicTo(108,105,159,180,264,125);
  ridge.cubicTo(312,103,349,75,390,98);ridge.lineTo(390,213);ridge.lineTo(0,213);ridge.close();
  p.setColor(0xff6844ac);c.drawPath(ridge,p);
  ridge.reset();ridge.moveTo(0,122);ridge.cubicTo(100,91,225,199,390,117);
  ridge.lineTo(390,213);ridge.lineTo(0,213);ridge.close();p.setColor(0xff49317f);c.drawPath(ridge,p);
  ridge.reset();ridge.moveTo(0,158);ridge.cubicTo(140,179,242,108,390,164);
  ridge.lineTo(390,213);ridge.lineTo(0,213);ridge.close();p.setColor(0xff392665);c.drawPath(ridge,p);c.restore();
 }
 public int getOpacity(){return PixelFormat.OPAQUE;}
 public void setAlpha(int v){p.setAlpha(v);}
 public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
}
