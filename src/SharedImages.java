package app.weizhuang.biji;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
import java.util.UUID;

// A separate temporary PNG for each explicitly shared page. Never expose a filesystem path.
public final class SharedImages extends ContentProvider {
 static final String AUTH="app.weizhuang.biji.share";
 static final long LIFE=24*60*60*1000L;
 static File folder(Context c){return new File(c.getCacheDir(),"outgoing");}
 static void prune(Context c){
  File[] files=folder(c).listFiles();
  if(files!=null)for(File f:files)if(System.currentTimeMillis()-f.lastModified()>LIFE)f.delete();
 }
 static Uri create(Context c,android.graphics.Bitmap png)throws IOException{
  return create(c,out->ImageExport.encode(png,out));
 }
 static Uri create(Context c,StripPng.Writer writer)throws IOException{
  File dir=folder(c);dir.mkdirs();prune(c);
  File file=new File(dir,UUID.randomUUID()+".png");
  boolean done=false;
  try{
   try(OutputStream out=new FileOutputStream(file)){writer.write(out);}
   done=true;
  }finally{if(!done)file.delete();}
  return Uri.parse("content://"+AUTH+"/"+file.getName());
 }
 File lookup(Uri u){
  String name=u.getLastPathSegment();
  if(!AUTH.equals(u.getAuthority())||name==null||!name.matches("[a-f0-9-]{36}\\.png")||u.getPathSegments().size()!=1)return null;
  File f=new File(folder(getContext()),name);
  return f.isFile()&&System.currentTimeMillis()-f.lastModified()<=LIFE?f:null;
 }
 public boolean onCreate(){return true;}
 public String getType(Uri u){return "image/png";}
 public Cursor query(Uri u,String[] projection,String sel,String[] args,String order){
  File f=lookup(u);if(f==null)return null;
  String[] keys=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
  MatrixCursor c=new MatrixCursor(keys);MatrixCursor.RowBuilder row=c.newRow();
  for(String k:keys)row.add(OpenableColumns.SIZE.equals(k)?(Object)f.length():OpenableColumns.DISPLAY_NAME.equals(k)?"kukuO.png":null);
  return c;
 }
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
  File f=lookup(u);if(!"r".equals(mode)||f==null)throw new FileNotFoundException();
  return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String sel,String[] args){throw new UnsupportedOperationException();}
 public int delete(Uri u,String sel,String[] args){throw new UnsupportedOperationException();}
}
