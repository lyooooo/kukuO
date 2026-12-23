package app.weizhuang.biji;

import android.database.Cursor;
import android.text.TextUtils;
import java.util.*;
import org.json.*;

final class Interests {
 static final int DEFAULT=1000;
 static final double[] WEIGHTS={.25,.5,1,2,4};
 static String key(Store s){return s.dotsKey+"-interests";}
 static int threshold(Store s){return Math.max(2,s.settings.getInt(key(s)+"-min",DEFAULT));}
 static Map<String,Integer> read(Store s){
  Map<String,Integer> result=new HashMap<>();
  try{
   JSONObject obj=new JSONObject(s.settings.getString(key(s),"{}"));
   for(Iterator<String> it=obj.keys();it.hasNext();){
    String k=it.next();int v=obj.optInt(k,2);
    if(k.length()>1&&v>=0&&v<5&&v!=2)result.put(k,v);
   }
  }catch(JSONException ignored){}
  return result;
 }
 static void save(Store s,int min,Map<String,Integer> rules){
  s.settings.edit().putInt(key(s)+"-min",Math.max(2,min)).putString(key(s),new JSONObject(rules).toString()).apply();
 }
 final Store s;
 Interests(Store store){s=store;}
 final Map<String,Integer> active=new HashMap<>();
 String raw;int min;long revision;boolean tags;
 // On the IO thread. Stop once the indexed source has enough visible notes.
 boolean enabled(){
  String data=s.settings.getString(key(s),"{}");int threshold=threshold(s);
  long updated=s.notesRevision;
  if(updated!=revision||min!=threshold||!data.equals(raw)){
   active.clear();tags=false;
   for(Map.Entry<String,Integer> e:read(s).entrySet()){
    String key=e.getKey();boolean tag=key.startsWith("#");
    String from=tag?"note_tag t JOIN item i ON i.id=t.note WHERE t.tag=?":"item i WHERE "+Store.FOLDER_KEY+"=?";
    try(Cursor c=s.db.rawQuery("SELECT 1 FROM "+from+" AND "+Store.VISIBLE+" LIMIT 1 OFFSET "+(threshold-1),new String[]{key.substring(1)})){
     if(c.moveToFirst()){active.put(key,e.getValue());tags|=tag;}
    }
   }
   raw=data;min=threshold;revision=updated;
  }
  return !active.isEmpty();
 }
 static class Candidate{
  long id;double sum,rank;int hits;
  Candidate(long n){id=n;}
  void match(Integer level){if(level!=null){sum+=WEIGHTS[level];hits++;}}
  double weight(){return hits==0?1:sum/hits;}
 }
 void collect(Map<Long,Candidate> pool,String where,int limit){
  if(limit<=0)return;
  try(Cursor c=s.db.rawQuery("SELECT id,"+Store.FOLDER_KEY+" FROM item i WHERE "+Store.VISIBLE+" AND "+where+" ORDER BY id LIMIT "+limit,null)){
   while(c.moveToNext()){
    Candidate n=new Candidate(c.getLong(0));n.match(active.get("/"+c.getString(1)));pool.put(n.id,n);
   }
  }
 }
 // Random IDs allow a bounded circular seek. Rank lightweight candidates without
 // replacement, then fetch full rows only for the winners.
 List<Store.Row> draw(long pivot,int take,String seen,Random random){
  int size=take*4;
  String skip=seen.isEmpty()?"":"id NOT IN ("+seen+") AND ";
  Map<Long,Candidate> pool=new LinkedHashMap<>();
  collect(pool,skip+"id>"+pivot,size);
  collect(pool,skip+"id<="+pivot,size-pool.size());
  if(pool.isEmpty())return new ArrayList<>();
  if(tags)try(Cursor c=s.db.rawQuery("SELECT note,tag FROM note_tag WHERE note IN ("+TextUtils.join(",",pool.keySet())+")",null)){
   while(c.moveToNext())pool.get(c.getLong(0)).match(active.get("#"+c.getString(1)));
  }
  // Keep the best k keys, dropping the current worst in O(log k).
  PriorityQueue<Candidate> best=new PriorityQueue<>(take,(l,r)->Double.compare(r.rank,l.rank));
  for(Candidate n:pool.values()){
   n.rank=-Math.log1p(-random.nextDouble())/n.weight();
   if(best.size()==take){
    if(n.rank>=best.peek().rank)continue;
    best.poll();
   }
   best.offer(n);
  }
  StringBuilder ids=new StringBuilder();
  for(Candidate n:best){if(ids.length()!=0)ids.append(',');ids.append(n.id);}
  List<Store.Row> rows=s.query("id IN ("+ids+")");
  rows.sort(Comparator.comparingDouble(r->pool.get(r.id).rank));
  return rows;
 }
}
