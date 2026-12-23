package app.weizhuang.biji;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;

// Transient, per-editor text. Offsets refer to the cleaned text, never to the vault file.
final class CoverBook {
 static final int BLOCK=4096;
 private final List<byte[]> blocks=new ArrayList<>();
 private StringBuilder pending=new StringBuilder();
 int length,match=-1;
 final String anchor;
 CoverBook(String anchor){this.anchor=anchor;}
 void append(String p)throws IOException{
  if(p.isEmpty())return;
  // Avoid repeated array copies on notes with a very long single paragraph.
  if(length!=0){pending.append('\n');length++;}
  for(int i=0;i<p.length();i+=BLOCK){
   int end=Math.min(i+BLOCK,p.length());
   pending.append(p,i,end);length+=end-i;
   if(pending.length()>=BLOCK+180)pack(BLOCK);
  }
 }
 private void pack(int size)throws IOException{
  if(match<0&&!anchor.isEmpty()){
   int found=pending.indexOf(anchor);
   if(found>=0)match=length-pending.length()+found;
  }
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  // UTF-16 units keep surrogate pairs intact across block boundaries when joined.
  try(DataOutputStream data=new DataOutputStream(new BufferedOutputStream(new DeflaterOutputStream(bytes)))){
   for(int i=0;i<size;i++)data.writeChar(pending.charAt(i));
  }
  blocks.add(bytes.toByteArray());pending.delete(0,size);
 }
 void finish()throws IOException{
  while(pending.length()>0)pack(Math.min(BLOCK,pending.length()));
  pending=null;
 }
 String window(int first)throws IOException{
  StringBuilder b=new StringBuilder();
  for(int n=first;n<Math.min(first+3,blocks.size());n++){
   try(DataInputStream data=new DataInputStream(new BufferedInputStream(new InflaterInputStream(new ByteArrayInputStream(blocks.get(n)))))){
    for(int j=0;j<Math.min(BLOCK,length-n*BLOCK);j++)b.append(data.readChar());
   }
  }
  return b.toString();
 }
 void read(InputStream stream,java.util.function.BooleanSupplier stopped)throws IOException{
  boolean first=true,yaml=false,comment=false;String fence=null;
  try(BufferedReader r=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){
   String l;
   while(!stopped.getAsBoolean()&&(l=r.readLine())!=null){
    String t=l.trim();
    if(first){first=false;if(t.replace("\ufeff","").equals("---")){yaml=true;continue;}}
    if(yaml){if(t.equals("---"))yaml=false;continue;}
    if(fence!=null){if(t.startsWith(fence))fence=null;continue;}
    if(t.startsWith("```")||t.startsWith("~~~")||t.equals("$$")){fence=t.substring(0,Math.min(t.length(),3));continue;}
    if(comment||t.contains("%%")){
     StringBuilder keep=new StringBuilder();int start=0,end;
     while((end=t.indexOf("%%",start))>=0){if(!comment)keep.append(t,start,end);comment=!comment;start=end+2;}
     if(!comment)keep.append(t.substring(start));t=keep.toString().trim();
    }
    if(t.isEmpty()||t.startsWith("<")||t.indexOf('|')!=t.lastIndexOf('|'))continue;
    String item=Notes.listItem(t);
    if(item!=null)append(item);
    else if(!Notes.NOISE.matcher(t).find())append(Notes.cleanText(Notes.HEADING.matcher(t).replaceFirst("")).trim());
   }
  }
  finish();
 }
}
