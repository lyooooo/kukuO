package app.weizhuang.biji;
import android.content.*;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.MediaStore;
import java.io.*;

// API 29+. Only publish a newly allocated gallery item. No vault or caller URI.
final class GallerySave {
 static void save(Context context,Bitmap bitmap)throws IOException{
  save(context,out->ImageExport.encode(bitmap,out),"kukuO-"+System.currentTimeMillis());
 }
 static void save(Context context,StripPng.Writer writer,String name)throws IOException{
  ContentResolver media=context.getContentResolver();
  ContentValues values=new ContentValues();
  values.put(MediaStore.MediaColumns.DISPLAY_NAME,name+".png");
  values.put(MediaStore.MediaColumns.MIME_TYPE,"image/png");
  values.put(MediaStore.MediaColumns.RELATIVE_PATH,"Pictures/kukuO");
  values.put(MediaStore.MediaColumns.IS_PENDING,1);
  Uri owned=media.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),values);
  if(owned==null)throw new IOException();
  boolean done=false;
  try{
   try(OutputStream out=media.openOutputStream(owned)){if(out==null)throw new IOException();writer.write(out);}
   values.clear();values.put(MediaStore.MediaColumns.IS_PENDING,0);
   if(media.update(owned,values,null,null)!=1)throw new IOException();
   done=true;
  }finally{if(!done)media.delete(owned,null,null);}
 }
}
