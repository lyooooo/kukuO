package app.weizhuang.biji;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.File;
import org.json.*;
import static android.view.ViewGroup.LayoutParams.*;

// Only the system tree URI identifies a vault. Display names never change its database key.
final class Libraries {
 static final String LIST="libraries-v1";
 final Main a;
 final LinkedHashMap<Uri,String> entries=new LinkedHashMap<>();
 Libraries(Main main){
  a=main;
  String saved=a.prefs.getString(LIST,null);
  if(saved!=null)try{
   JSONArray all=new JSONArray(saved);
   for(int i=0;i<all.length();i++){
    JSONArray pair=all.getJSONArray(i);Uri t=Uri.parse(pair.getString(0));
    if(DocumentsContract.isTreeUri(t))entries.put(t,pair.getString(1));
   }
   return;
  }catch(JSONException bad){entries.clear();}
  String last=a.prefs.getString("tree",null);
  if(last!=null)entries.put(Uri.parse(last),a.prefs.getString("name",""));
  for(UriPermission permission:a.getContentResolver().getPersistedUriPermissions()){
   Uri t=permission.getUri();
   if(permission.isReadPermission()&&DocumentsContract.isTreeUri(t)&&!entries.containsKey(t)
       &&new File(a.getNoBackupFilesDir(),key(t)+".db").isFile())entries.put(t,base(t));
  }
  persist();
 }
 static String key(Uri t){return UUID.nameUUIDFromBytes(t.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();}
 static String path(Uri t){
  String id=DocumentsContract.getTreeDocumentId(t);
  return id.startsWith("primary:")?"内部存储 / "+id.substring(8):t.getAuthority()+" / "+id;
 }
 static String base(Uri t){
  String id=DocumentsContract.getTreeDocumentId(t);
  String name=id.substring(Math.max(id.lastIndexOf('/'),id.lastIndexOf(':'))+1);
  return name.isEmpty()?"笔记库":name;
 }
 String name(Uri t){
  String alias=a.prefs.getString(key(t)+"-alias","");
  if(!alias.isEmpty())return alias;
  String n=entries.get(t);
  return n==null||n.isEmpty()?base(t):n;
 }
 void persist(){
  JSONArray all=new JSONArray();
  for(Map.Entry<Uri,String> e:entries.entrySet())all.put(new JSONArray().put(e.getKey().toString()).put(e.getValue()));
  a.prefs.edit().putString(LIST,all.toString()).apply();
 }
 void remember(Uri t,String title){
  LinkedHashMap<Uri,String> old=new LinkedHashMap<>(entries);
  old.remove(t);entries.clear();entries.put(t,title);entries.putAll(old);persist();
 }
 boolean current(Uri t){return a.store!=null&&a.store.tree.equals(t);}
 void pick(Uri hint){
  Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
  if(hint!=null)intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI,DocumentsContract.buildDocumentUriUsingTree(hint,DocumentsContract.getTreeDocumentId(hint)));
  a.startActivityForResult(intent,4);
 }
 boolean accessible(Uri t){
  Uri doc=DocumentsContract.buildDocumentUriUsingTree(t,DocumentsContract.getTreeDocumentId(t));
  try(Cursor c=a.getContentResolver().query(doc,new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)){
   return c!=null&&c.moveToFirst();
  }catch(RuntimeException bad){return false;}
 }
 void switchTo(Uri t){
  if(current(t)){a.ux.dismiss();return;}
  if(!a.granted(t)){pick(t);return;}
  a.ux.dismiss();a.open(t);
 }
 void show(boolean manage){
  Experience x=a.ux;
  LinearLayout b=x.sheet("");
  LinearLayout bar=x.row();
  x.add(bar,x.text(manage?"管理笔记库":"切换笔记库",19,a.BLACK,true),0,48);
  x.add(bar,x.act(manage?"完成":"管理",14,a.RED,()->{if(manage)x.dismiss();else show(true);}),58,48);
  x.put(b,bar);
  LinkedHashMap<Uri,String> list=new LinkedHashMap<>();
  if(a.store!=null)list.put(a.store.tree,a.store.name);
  list.putAll(entries);
  Set<Uri> grants=new HashSet<>();
  for(UriPermission p:a.getContentResolver().getPersistedUriPermissions())if(p.isReadPermission())grants.add(p.getUri());
  if(manage)x.put(b,x.label("各库的批注、喜欢和浏览记录分别保存在本机。"));
  if(list.isEmpty())x.add(b,a.txt("尚未添加笔记库",14,a.GRAY,false),MATCH_PARENT,80);
  for(Uri t:list.keySet()){
   boolean on=current(t),allowed=on||grants.contains(t);
   LinearLayout item=x.row(),words=x.col();
   item.setGravity(Gravity.CENTER_VERTICAL);item.setPadding(a.dp(12),a.dp(12),a.dp(4),a.dp(12));
   item.setBackground(a.bg(on?a.soft:a.BG,16));item.setSelected(on);
   View symbol=x.icon("folder",on?a.RED:a.GRAY,null,null);symbol.setBackground(a.bg(a.WHITE,13));
   x.add(item,symbol,42,42);a.spaceHorizontal(item,12);
   TextView title=x.text(name(t),16,on?a.RED:a.BLACK,true);x.ell(title,1);x.put(words,title);
   a.space(words,4);
   TextView sub=x.label(path(t));x.ell(sub,manage?2:1);x.put(words,sub);
   x.add(item,words,0,WRAP_CONTENT);a.spaceHorizontal(item,6);
   if(on)x.add(item,a.txt("当前",12,a.RED,true),40,40);
   else if(!allowed)x.add(item,a.txt("重新授权",12,a.RED,true),62,40);
   if(manage)x.add(item,x.icon("more",a.GRAY,"管理 "+name(t),()->options(t)),44,48);
   else if(!on&&allowed)x.add(item,x.icon("arrow",a.GRAY,null,null),36,44);
   item.setOnClickListener(v->{if(manage&&on)options(t);else switchTo(t);});
   a.space(b,10);x.put(b,item);
  }
  a.space(b,18);
  TextView add=x.inline(x.button("添加笔记库",()->pick(null)),"plus",18);
  x.add(b,add,MATCH_PARENT,50);a.space(b,8);
  x.add(b,a.txt("仅读取所选文件夹，不修改笔记",12,a.GRAY,false),MATCH_PARENT,28);
  x.present(b,false);
 }
 void options(Uri t){
  String[] options=current(t)?new String[]{"设置本机别名","从列表移除"}:new String[]{a.granted(t)?"切换到此库":"重新授权","设置本机别名","从列表移除"};
  new AlertDialog.Builder(a).setTitle(name(t)).setItems(options,(dialog,i)->{
   if(i==options.length-1)confirmRemove(t);
   else if(i==options.length-2)rename(t);
   else switchTo(t);
  }).show();
 }
 void rename(Uri t){
  EditText field=new EditText(a);field.setSingleLine();field.setHint(base(t));
  field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
  field.setText(a.prefs.getString(key(t)+"-alias",""));field.setSelection(field.length());
  new AlertDialog.Builder(a).setTitle("设置本机别名").setMessage("留空恢复原名。不会重命名文件夹，也不影响 Obsidian 联动。")
   .setView(field).setNegativeButton("取消",null).setPositiveButton("保存",(d,i)->{
    a.prefs.edit().putString(key(t)+"-alias",field.getText().toString().trim()).apply();
    if(a.screen==3)a.prefsPage();else if(a.store==null)a.welcome();
    show(true);
   }).show();
 }
 void confirmRemove(Uri t){
  new AlertDialog.Builder(a).setTitle("移除「"+name(t)+"」？")
   .setMessage((current(t)?"将退出当前笔记库。":"")+"移除后释放文件夹读取权限，不删除原文件。本地索引、批注和设置保留，重新添加同一文件夹可继续使用。")
   .setNegativeButton("取消",null).setPositiveButton("移除",(d,i)->remove(t)).show();
 }
 void remove(Uri t){
  boolean active=current(t);
  if(a.granted(t))try{
   a.getContentResolver().releasePersistableUriPermission(t,Intent.FLAG_GRANT_READ_URI_PERMISSION);
  }catch(SecurityException error){a.toast("无法释放读取权限，请稍后重试");return;}
  entries.remove(t);persist();
  if(t.toString().equals(a.prefs.getString("tree",null)))a.prefs.edit().remove("tree").remove("name").apply();
  if(active)a.disconnect();
  if(a.store==null)a.welcome();else if(a.screen==3)a.prefsPage();
  show(true);
 }
}
