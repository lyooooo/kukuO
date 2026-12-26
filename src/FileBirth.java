package app.weizhuang.biji;

import android.content.ContentValues;
import android.content.res.AssetFileDescriptor;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import java.io.*;


// One budget per vault scan. Only an explicit lack of STATX_BTIME
// triggers backoff. Retry after 255 skips, or at the next scan.
final class FileBirth {
 static final int NO_BIRTH=-4101;
 int misses,skip;
 void reset(){misses=skip=0;}
 boolean due(){
  if(skip==0)return true;
  skip--;return false;
 }
 long result(long value){
  if(value==NO_BIRTH){
   if(++misses>=12)skip=255;
  }else reset();
  return Math.max(0,value);
 }
 static final boolean available=load();
 static boolean load(){
  if(Build.VERSION.SDK_INT<30)return false;
  try{System.loadLibrary("filebirth");return true;}
  catch(LinkageError|SecurityException ignored){return false;}
 }
 static native long probe(int fd);
 static long inspect(AssetFileDescriptor asset){
  if(asset==null)return 0;
  try{
   ParcelFileDescriptor p=asset.getParcelFileDescriptor();
   if(p==null)return 0;
   // An embedded byte range may report the parent archive's birth time.
   if(asset.getStartOffset()!=0||(asset.getDeclaredLength()>=0&&asset.getDeclaredLength()!=p.getStatSize()))return 0;
   return probe(p.getFd());
  }catch(RuntimeException e){return 0;}
  catch(LinkageError e){return 0;}
 }
 static AssetFileDescriptor open(Store s,String doc)throws IOException{
  return s.cr.openAssetFileDescriptor(s.uri(doc),"r");
 }
 // Transfer ownership of the same handle to the stream. No second open on
 // unsupported statx, and failures to inspect do not prevent body indexing.
 static InputStream indexed(Store s,String doc,ContentValues metadata)throws IOException{
  if(metadata==null)return s.cr.openInputStream(s.uri(doc));
  metadata.put("btime",0L);
  if(!available||!s.birthProbe.due())return s.cr.openInputStream(s.uri(doc));
  AssetFileDescriptor asset=open(s,doc);
  if(asset==null)throw new IOException("Missing asset");
  try{
   metadata.put("btime",s.birthProbe.result(inspect(asset)));
   return asset.createInputStream();
  }catch(IOException|RuntimeException e){asset.close();throw e;}
 }
 static long document(Store s,String doc){
  if(!available||!s.birthProbe.due())return 0;
  try(AssetFileDescriptor asset=open(s,doc)){return s.birthProbe.result(inspect(asset));}
  catch(SecurityException e){return 0;}
  catch(IOException|RuntimeException e){return 0;}
 }
}
