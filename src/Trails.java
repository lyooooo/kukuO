package app.weizhuang.biji;
import android.database.DatabaseUtils;
import android.content.SharedPreferences;


final class Trails {
 final Store s;
 final String key;
 final SharedPreferences p;
 Trails(Store owner,String id){s=owner;p=s.settings;key=id+"-trails57";}
 boolean enabled(){return p.getBoolean(key+"on",true);}
 int max(){return p.getInt(key,300);}
 int days(){return p.getInt(key+"days",30);}
 static String value(int n,String unit){return n==0?"不限":n+" "+unit;}
 String summary(){return enabled()?value(max(),"条")+" · "+value(days(),"天"):"已关闭";}
 long total(){return DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM item WHERE review>0",null);}
 long cutoff(int days){return days==0?0:Math.max(0,System.currentTimeMillis()-86400000L*days-1);}
 long excess(long total,int count,int days){
  long kept=days==0?total:DatabaseUtils.longForQuery(s.db,"SELECT count(*) FROM item WHERE review>?",new String[]{""+cutoff(days)});
  return total-(count==0?kept:Math.min(count,kept));
 }
 // Never trim an existing library silently on its first upgrade.
 boolean initialize(){
  if(!p.contains(key)){
   long n=total();
   if(excess(n,300,30)>0){save(true,0,0);return true;}
   save(true,300,30);
  }else trim();
  return false;
 }
 void save(boolean enabled,int max,int days){
  p.edit().putBoolean(key+"on",enabled).putInt(key,max).putInt(key+"days",days).apply();
  trim();
 }
 void record(long id){
  if(!enabled())return;
  s.db.execSQL("UPDATE item SET review=? WHERE id=?",new Object[]{System.currentTimeMillis(),id});
  trim();
 }
 // The count limit is maintained when a visit is written. On foreground
 // transitions only time can have changed. Probe the review index first.
 boolean expireOnResume(){
  int days=days();
  if(!enabled()||days==0||!p.contains(key))return false;
  String[] args={""+cutoff(days)};
  if(DatabaseUtils.longForQuery(s.db,"SELECT EXISTS(SELECT 1 FROM item WHERE review>0 AND review<=?)",args)==0)return false;
  android.content.ContentValues clear=new android.content.ContentValues();
  clear.put("review",0);
  return s.db.update("item",clear,"review>0 AND review<=?",args)>0;
 }
 void trim(){
  if(!enabled()||!p.contains(key))return;
  int days=days(),n=max();
  if(days>0)s.db.execSQL("UPDATE item SET review=0 WHERE review>0 AND review<=?",new Object[]{cutoff(days)});
  if(n>0)s.db.execSQL("UPDATE item SET review=0 WHERE id IN (SELECT id FROM item WHERE review>0 ORDER BY review DESC,id DESC LIMIT -1 OFFSET ?)",new Object[]{n});
 }
}
