package app.weizhuang.biji;
import java.util.*;

// A JVM microbenchmark for the extraction stage only. No user files or SQLite.
final class ScanBench {
 static String[] notes=new String[1000];
 static long extract(){
  Random seed=new Random(71);long signature=1;
  for(String raw:notes){
   String body=Notes.body(raw);
   signature=31*signature+Notes.tags(raw).hashCode();
   signature=31*signature+Objects.hashCode(Notes.firstImage(body));
   signature=31*signature+Notes.excerptsBody(body,seed,null).hashCode();
  }
  return signature;
 }
 public static void main(String[] args){
  for(int i=0;i<notes.length;i++){
   StringBuilder note=new StringBuilder();
   if(i%2==0)note.append("---\ntags: [日常, Travel/City, 阅读/方法]\n---\n");
   for(int j=0;j<8;j++){
    note.append("傍晚从河边绕回来，沿途有桂花。").append(i+j).append('\n');
    if(i%3==0)note.append("沿途看见 [[小路|一条小路]] #旅行/散步 %% #不计 %%\n");
    if(i%4==0)note.append("![[相册/").append(j).append(".jpg|240]]\n");
   }
   notes[i]=note.toString();
  }
  long check=extract();
  for(int i=0;i<4;i++)if(check!=extract())throw new AssertionError();
  long[] samples=new long[9];
  for(int i=0;i<samples.length;i++){
   long t=System.nanoTime();if(check!=extract())throw new AssertionError();
   samples[i]=System.nanoTime()-t;
  }
  Arrays.sort(samples);
  System.out.println("notes="+notes.length+" checksum="+check+" median_ms="+samples[4]/1e6);
 }
}
