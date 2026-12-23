package app.weizhuang.biji;
import android.app.*;
import android.graphics.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;

final class Exclusions extends BaseAdapter {
 final Main a;
 final Store store;
 final TreeMap<String,Store.Counts> tree=new TreeMap<>();
 final Set<String> selected,expanded=new HashSet<>(),parents=new HashSet<>();
 final List<String> rows=new ArrayList<>();
 final LinearLayout page;
 final TextView all,only,save,summary,reset,empty;
 final EditText search;
 final ListView list;
 boolean filtered=false;
 String query="";
 boolean loaded;
 Exclusions(Main owner){
  a=owner;store=a.store;selected=new HashSet<>(store.excluded);
  page=a.box(true);LinearLayout top=a.box(false);
  a.add(top,a.ux.icon("back",a.BLACK,"返回",this::back),64,52,0);
  a.add(top,a.txt("排除文件夹",19,a.BLACK,true),0,52,1);
  reset=a.action("清空",14,a.RED,()->{selected.clear();apply();});
  a.add(top,reset,64,52,0);a.add(page,top,MATCH_PARENT,54,0);
  LinearLayout body=a.box(true);body.setPadding(a.dp(16),a.dp(2),a.dp(16),0);
  TextView info=a.txt("选中后隐藏该目录和子目录的笔记。其他笔记引用的图片仍会显示。",14,a.dark?0xffbadad3:0xff26675a,false);
  info.setBackground(a.bg(a.dark?0xff203831:0xffedf8f4,14));info.setGravity(Gravity.START);
  info.setPadding(a.dp(14),a.dp(12),a.dp(14),a.dp(12));info.setLineSpacing(a.dp(3),1);
  a.add(body,info,MATCH_PARENT,WRAP_CONTENT,0);a.space(body,12);
  LinearLayout bar=a.box(false);bar.setBackground(a.bg(a.BG,24));
  View lens=a.ux.icon("search",a.GRAY,null,null);
  a.add(bar,lens,38,42,0);search=new EditText(a);search.setSingleLine();search.setTextSize(15);
  search.setHint("搜索文件夹名称或路径");search.setHintTextColor(a.GRAY);search.setTextColor(a.BLACK);search.setBackground(null);
  a.add(bar,search,0,42,1);View clear=a.ux.icon("close",a.GRAY,"清空",()->search.setText(""));
  clear.setContentDescription("清除搜索");clear.setVisibility(View.INVISIBLE);a.add(bar,clear,42,42,0);
  a.add(body,bar,MATCH_PARENT,42,0);a.space(body,12);
  LinearLayout tabs=a.box(false);
  all=a.action("全部",14,a.BLACK,()->filter(false));only=a.action("已排除",14,a.BLACK,()->filter(true));
  a.add(tabs,all,0,36,1);a.spaceHorizontal(tabs,8);a.add(tabs,only,0,36,1);
  a.add(body,tabs,MATCH_PARENT,38,0);a.space(body,6);
  list=new ListView(a);list.setDivider(null);list.setAdapter(this);list.setVerticalScrollBarEnabled(false);
  list.setOnItemClickListener((parent,v,i,id)->toggle(rows.get(i)));
  empty=a.txt("正在读取文件夹…",14,a.GRAY,false);
  a.add(body,empty,MATCH_PARENT,0,1);a.add(body,list,MATCH_PARENT,0,1);list.setEmptyView(empty);
  a.add(page,body,MATCH_PARENT,0,1);
  LinearLayout footer=a.box(false);footer.setPadding(a.dp(18),a.dp(9),a.dp(16),a.dp(12));
  summary=a.txt("",14,a.BLACK,true);summary.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  save=a.action("保存",16,-1,this::commit);save.setBackground(a.bg(a.RED,26));
  a.add(footer,summary,0,52,1);a.add(footer,save,112,46,0);a.add(page,footer,MATCH_PARENT,76,0);
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence t,int i,int j,int k){}
   public void onTextChanged(CharSequence t,int i,int j,int k){}
   public void afterTextChanged(Editable t){
    query=t.toString().trim().toLowerCase(Locale.ROOT);clear.setVisibility(query.isEmpty()?View.INVISIBLE:View.VISIBLE);
    apply();list.setSelection(0);
   }
  });
  a.show(page,8);apply();reload();
 }
 static String parent(String dir){int p=dir.lastIndexOf('/');return p<0?"":dir.substring(0,p);}
 static String name(String dir){return dir.substring(dir.lastIndexOf('/')+1);}
 void reload(){
  a.io.execute(()->{
   Map<String,Store.Counts> snapshot=store.choices();
   TreeMap<String,Store.Counts> grouped=new TreeMap<>();
   Set<String> branches=new HashSet<>();
   for(Map.Entry<String,Store.Counts> item:snapshot.entrySet()){
    String path=item.getKey();
    while(!path.isEmpty()){
     Store.Counts total=grouped.computeIfAbsent(path,k->new Store.Counts(0,0));
     total.notes+=item.getValue().notes;total.pictures+=item.getValue().pictures;
     path=parent(path);if(!path.isEmpty())branches.add(path);
    }
   }
   a.runOnUiThread(()->{
    if(a.root!=page)return;
    tree.clear();tree.putAll(grouped);parents.clear();parents.addAll(branches);
    if(!loaded)for(String selectedPath:selected)for(String dir=parent(selectedPath);!dir.isEmpty();dir=parent(dir))expanded.add(dir);
    loaded=true;apply();
   });
  });
 }
 String inherited(String d){
  for(String p=parent(d);!p.isEmpty();p=parent(p))if(selected.contains(p))return p;
  return "";
 }
 void filter(boolean on){filtered=on;apply();list.setSelection(0);}
 void toggle(String d){
  String via=inherited(d);
  if(!via.isEmpty()){a.toast("请先取消排除「"+name(via)+"」");return;}
  if(!selected.remove(d))selected.add(d);
  apply();
 }
 void apply(){
  rows.clear();int notes=0,hidden=0;
  Set<String> collapsed=new HashSet<>();
  for(Map.Entry<String,Store.Counts> entry:tree.entrySet()){
   String dir=entry.getKey(),p=parent(dir);
   boolean own=selected.contains(dir),inherited=!inherited(dir).isEmpty();
   if(own&&!inherited)notes+=entry.getValue().notes;
   if(own||inherited)hidden++;
   if(filtered&&!own&&!inherited)continue;
   if(!query.isEmpty()){
    if(!dir.toLowerCase(Locale.ROOT).contains(query))continue;
   }else if(!filtered&&!p.isEmpty()&&(!expanded.contains(p)||collapsed.contains(p))){collapsed.add(dir);continue;}
   rows.add(dir);
  }
  all.setText("全部目录  "+tree.size());only.setText("已排除  "+hidden);
  for(TextView t:new TextView[]{all,only}){
   boolean active=(t==only)==filtered;
   t.setTextColor(active?a.RED:a.GRAY);t.setBackground(a.bg(active?(a.soft):a.BG,20));
  }
  reset.setEnabled(!selected.isEmpty());reset.setAlpha(reset.isEnabled()?1f:.38f);
  boolean dirty=!selected.equals(store.excluded);save.setEnabled(dirty);save.setAlpha(dirty?1f:.42f);
  summary.setText("已选 "+selected.size()+" 个目录\n隐藏 "+notes+" 篇笔记");
  if(loaded)empty.setText(!query.isEmpty()?"没有匹配的文件夹":filtered?"没有排除的文件夹":a.scanning?"正在整理目录…":"未找到子文件夹");
  notifyDataSetChanged();
 }
 public int getCount(){return rows.size();}
 public String getItem(int position){return rows.get(position);}
 public long getItemId(int position){return position;}
 final class RowView extends LinearLayout{
  final TextView title,detail;final View arrow,folder,box;
  RowView(){
   super(a);setGravity(Gravity.CENTER_VERTICAL);
   arrow=a.ux.icon("arrow",a.GRAY,null,null);a.add(this,arrow,36,54,0);
   folder=a.ux.tintIcon("folder");a.add(this,folder,30,58,0);a.spaceHorizontal(this,8);
   LinearLayout labels=a.box(true);title=a.txt("",15,a.BLACK,true);detail=a.txt("",12,a.GRAY,false);
   for(TextView t:new TextView[]{title,detail}){t.setSingleLine();t.setEllipsize(TextUtils.TruncateAt.MIDDLE);t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);}
   a.add(labels,title,MATCH_PARENT,25,0);a.add(labels,detail,MATCH_PARENT,22,0);a.add(this,labels,0,64,1);
   box=a.ux.icon("check",a.RED,null,null);a.add(this,box,38,48,0);
  }
  void bind(String path){
   Store.Counts stat=tree.get(path);String via=inherited(path);
   boolean locked=!via.isEmpty(),checked=locked||selected.contains(path),flat=filtered||!query.isEmpty();
   boolean branch=!flat&&parents.contains(path);
   int depth=path.split("/").length-1;
   setPadding(flat?0:a.dp(Math.min(4,depth)*15),0,0,0);
   arrow.setVisibility(branch?VISIBLE:flat?GONE:INVISIBLE);
   arrow.setRotation(expanded.contains(path)?90:0);
   arrow.setContentDescription((expanded.contains(path)?"收起":"展开")+name(path));
   arrow.setOnClickListener(v->{if(!expanded.remove(path))expanded.add(path);apply();});
   arrow.setFocusable(false);
   title.setText(flat?path:name(path));title.setTextColor(checked&&!locked?a.RED:a.BLACK);
   String desc=stat.notes+" 篇笔记"+(stat.pictures>0?"  ·  "+stat.pictures+" 张图片":"");
   if(locked)desc="随「"+name(via)+"」排除"+(selected.contains(path)?" · 已单选":"");
   else if(stat.notes==0&&stat.pictures>0)desc="仅图片  ·  "+stat.pictures+" 张";
   detail.setText(desc);
   setAlpha(locked?.63f:1f);
   box.setSelected(checked);box.setAlpha(checked?1f:.38f);folder.setAlpha(checked?.6f:1f);
   setContentDescription(path+"，"+desc+"，"+(checked?"已排除":"未排除"));
  }
 }
 public View getView(int i,View old,ViewGroup p){
  RowView row=old==null?new RowView():(RowView)old;row.bind(rows.get(i));return row;
 }
 void back(){
  if(selected.equals(store.excluded)){a.prefsPage();return;}
  new AlertDialog.Builder(a).setTitle("保存排除设置？").setNegativeButton("放弃更改",(d,i)->a.prefsPage())
    .setNeutralButton("继续编辑",null).setPositiveButton("保存",(d,i)->commit()).show();
 }
 void commit(){
  if(a.root!=page||a.store!=store||selected.equals(store.excluded))return;
  a.saveExclusions(store,new HashSet<>(selected));
 }
}
