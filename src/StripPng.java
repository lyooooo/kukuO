package app.weizhuang.biji;

import android.graphics.Bitmap;
import java.io.*;
import java.util.zip.*;

// One continuous zlib stream across IDAT chunks. No full-size image or encoded byte array.
final class StripPng {
 static final int ROWS=512,MAX_HEIGHT=24000;
 interface Writer {void write(OutputStream out)throws IOException;}
 interface Draw {void draw(Bitmap strip,int y,int rows)throws IOException;}
 static void chunk(DataOutputStream out,String tag,byte[] bytes,int length)throws IOException{
  byte[] type=tag.getBytes("US-ASCII");
  CRC32 crc=new CRC32();crc.update(type);crc.update(bytes,0,length);
  out.writeInt(length);out.write(type);out.write(bytes,0,length);out.writeInt((int)crc.getValue());
 }
 static void write(OutputStream dest,int width,int height,Draw draw)throws IOException{
  if(width<=0||width>1170||height<=0||height>MAX_HEIGHT)throw new IOException("Invalid PNG dimensions");
  DataOutputStream out=new DataOutputStream(dest);
  out.writeLong(0x89504e470d0a1a0aL);
  byte[] header=java.nio.ByteBuffer.allocate(13).putInt(width).putInt(height).put((byte)8).put((byte)6).array();
  chunk(out,"IHDR",header,header.length);
  Deflater z=new Deflater(3);
  Bitmap strip=null;
  try{
   int step=Math.min(ROWS,height);
   strip=Bitmap.createBitmap(width,step,Bitmap.Config.ARGB_8888);
   int[] colors=new int[width*16];
   byte[] raw=new byte[(1+4*width)*16],packed=new byte[32768];
   for(int y=0;y<height;y+=step){
    int rows=Math.min(height-y,step);
    draw.draw(strip,y,rows);
    for(int i=0;i<rows;i+=16){
     int n=Math.min(16,rows-i),pos=0;
     strip.getPixels(colors,0,width,0,i,width,n);
     for(int row=0,k=0;row<n;row++){
      raw[pos++]=0;
      for(int x=0;x<width;x++){
       int p=colors[k++];
       raw[pos++]=(byte)(p>>>16);raw[pos++]=(byte)(p>>>8);
       raw[pos++]=(byte)p;raw[pos++]=(byte)(p>>>24);
      }
     }
     z.setInput(raw,0,pos);
     while(!z.needsInput()){
      int len=z.deflate(packed);
      if(len>0)chunk(out,"IDAT",packed,len);
     }
    }
   }
   z.finish();
   while(!z.finished()){
    int len=z.deflate(packed);
    if(len>0)chunk(out,"IDAT",packed,len);
   }
   chunk(out,"IEND",packed,0);
  }finally{z.end();if(strip!=null)strip.recycle();}
 }
}
