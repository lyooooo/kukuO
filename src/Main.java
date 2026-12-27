package app.weizhuang.biji;
import android.app.*;
import android.content.*;
import android.database.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.text.style.*;
import android.util.LruCache;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import java.text.SimpleDateFormat;
import java.io.*;
import static android.view.ViewGroup.LayoutParams.*;
import static app.weizhuang.biji.Store.Row;

public class Main extends Activity {
 java.util.function.Supplier<java.time.LocalDate> calendar=java.time.LocalDate::now;
 YearPages activeReview;
 int RED=0xff7c3aed,BLACK=0xff302644,GRAY=0xff71687f,WHITE=-1,BG=0xfff8f7fc;
 int readerInk,readerPaper,readerAccent,readerPanel,soft;
 ReadingColors readerColors;
 Typeface regular,medium,strong,latin;
 Typeface face(String file){
  return Typeface.createFromAsset(getAssets(),"vi/"+file+".ttf");
 }
 ImageView wordmark(){
  ImageView v=new ImageView(this);v.setContentDescription("kukuO");
  v.setScaleType(ImageView.ScaleType.FIT_CENTER);
  v.setImageBitmap(ux.asset(dark?"vi/wordmark-dark.png":"vi/wordmark.png"));return v;
 }
 ImageView startupWordmark(){
  ImageView v=wordmark();
  v.setImageTintList(android.content.res.ColorStateList.valueOf(RED));
  return v;
 }
 static final String DEFAULT="obsidian://new?vault={vault}&name={time}";
 final ExecutorService io=Executors.newSingleThreadExecutor(),index=Executors.newSingleThreadExecutor(),images=Executors.newFixedThreadPool(2);
 final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>((int)Math.min(16777216,Runtime.getRuntime().maxMemory()/10)){
  protected int sizeOf(String k,Bitmap b){return b.getAllocationByteCount();}
 };
 Experience ux=new Experience(this);
 SharedPreferences prefs;
 Libraries libraries;
 FrameLayout host;
 LinearLayout root,home;
 volatile Store store;
 String key,folder="",search="";
 int mode=1,screen,epoch;
 volatile boolean active;
 boolean scanning,quickReturn,pending,watching;
 long lastAttempt;
 final Runnable refresh=()->{
  if(active&&store!=null){
   if(scanning)pending=true;
   else scan(false);
  }
 };
 final ContentObserver observer=new ContentObserver(new Handler(Looper.getMainLooper())){
  public void onChange(boolean self){
   if(active&&store!=null){
    host.removeCallbacks(refresh);
    host.postDelayed(refresh,Math.max(2000L,lastAttempt+30000L-SystemClock.elapsedRealtime()));
   }
  }
 };
 void watch(){
  if(!active||watching||store==null)return;
  try{getContentResolver().registerContentObserver(store.tree,true,observer);watching=true;}
  catch(RuntimeException ignored){}
 }
 void unwatch(){
  host.removeCallbacks(refresh);pending=false;
  if(watching){getContentResolver().unregisterContentObserver(observer);watching=false;}
 }
 Covers covers;
 String topic="",topicSearch="";
 boolean topicRecent,topicAlpha,topicFolder,topicBranch;
 List<Store.Topic> topicList=Collections.emptyList();
 void chooseFolder(Map<String,Integer> data){
  List<String> dirs=new ArrayList<>(data.keySet());dirs.add(0,"");
  String[] labels=new String[dirs.size()];
  labels[0]="全部笔记";
  for(int j=1;j<labels.length;j++){
   String f=dirs.get(j);
   labels[j]=f+"   ·   "+data.get(f)+" 篇";
  }
  new ViAlert(this).setTitle("全部文件夹").setItems(labels,(d,j)->{
   folder=dirs.get(j);feed(1,false);
  }).setNeutralButton("管理排除范围",(d,j)->{prefsPage();openExclusions();}).show();
 }
 void topicFeed(String t){topicFeed(t,false);}
 void topicFeed(Store.Hot t){topicFeed(t.tag,t.folder,t.branch);}
 void topicFeed(String t,boolean dir){topicFeed(t,dir,dir);}
 void topicFeed(String t,boolean dir,boolean branch){
  topicBranch=branch;
  topicFolder=dir;
  topic=t;topicRecent=false;feed(3,true);
 }
 ImageView topicImage(Store.Topic t){
  int slash=t.source.lastIndexOf('/');
  return photo(slash<0?"":t.source.substring(0,slash),t.cover,420);
 }
 View feature(Store.Topic t,int idx){
  FrameLayout card=new FrameLayout(this);
  TextView v=action(t.title()+"\n"+t.count+" 篇笔记",16,-1,()->topicFeed(t));
  int[] c={0xff467d78,0xffb76273,0xff736099,0xff955937};
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{c[idx%4]+0x212121,c[idx%4]});g.setCornerRadius(dp(18));
  card.setBackground(g);card.setClipToOutline(true);
  if(t.cover!=null)card.addView(topicImage(t));
  else{
   View mark=ux.icon(t.folder?"folder":"hash",Color.WHITE,null,null);
   mark.setAlpha(.38f);mark.setRotation(12);mark.setScaleX(1.65f);mark.setScaleY(1.65f);
   FrameLayout.LayoutParams badge=new FrameLayout.LayoutParams(dp(42),dp(42),Gravity.TOP|Gravity.END);
   badge.topMargin=dp(4);badge.rightMargin=dp(7);card.addView(mark,badge);
  }
  v.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0,0x990c0e18}));v.setMaxLines(3);v.setEllipsize(TextUtils.TruncateAt.END);v.setGravity(Gravity.BOTTOM|Gravity.START);
  if(v.getTextSize()>dp(20))v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,dp(20));
  v.setPadding(dp(13),dp(10),dp(13),dp(14));card.addView(v);return card;
 }
 int hotDays=7;
 boolean hotExpanded;
 static String hotLabel(int count,int days){
  int level=days==0?0:Math.min(5,Math.max(0,(count-1)/50));
  StringBuilder label=new StringBuilder(count+" 篇");
  if(level>0)label.append(' ');
  for(int i=0;i<level;i++)label.append("🔥");
  return label.toString();
 }
 // One snapshot of the current vault only. Reuse the topic list, never the views.
 List<Store.Hot> hotCache=Collections.emptyList();
 int cachedDays=-1,cachedSources;
 long cachedNotes,cachedImages;
 Runnable refreshTopics,topTopics;
 volatile int topicTicket;
 class HotBoard {
  final LinearLayout owner,boxView=box(true),items=box(true);
  final Store db;
  final int[] periods={7,30,0};
  final TextView[] tabs=new TextView[3];
  List<Store.Hot> data=Collections.emptyList();
  boolean ready;Runnable apply;
  HotBoard(LinearLayout b,Store s){
   owner=b;db=s;
   boxView.setBackground(bg(BG,18));ux.pad(boxView,12,8);
   LinearLayout header=box(false);
   TextView heading=txt("热门话题榜",16,BLACK,true);
   heading.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);ux.ell(heading,1);
   heading.setPadding(0,0,dp(6),0);add(header,fitLabel(heading,16),0,44,1);
   for(int i=0;i<periods.length;i++){
    int days=periods[i];
    tabs[i]=action(days==0?"总榜":days+"天",13,GRAY,()->{
     if(days==hotDays)return;
     hotDays=days;hotExpanded=false;load(false);
    });
    tabs[i].setPadding(dp(4),0,dp(4),0);add(header,fitLabel(tabs[i],13,16),48,38,0);
   }
   ux.put(boxView,header);
   ux.put(boxView,items);
  }
  void load(boolean force){
   int days=hotDays,token=++topicTicket,flags=db.topicScope();
   long notes=db.notesRevision,images=db.imageRevision;
   for(int i=0;i<tabs.length;i++){
    boolean selected=periods[i]==days;
    tabs[i].setSelected(selected);tabs[i].setBackground(selected?bg(WHITE,13):null);
    tabs[i].setTextColor(selected?RED:GRAY);
   }
   boolean valid=flags==cachedSources&&notes==cachedNotes&&images==cachedImages;
   boolean warm=!force&&valid&&days==cachedDays;
   if(warm){
    data=hotCache;draw();if(!ready){ready=true;apply.run();}
   }
   List<Store.Hot> previous=data;
   boolean full=force||!valid;
   io.execute(()->{
    if(topicTicket!=token)return;
    List<Store.Hot> result=db.hotTopics(System.currentTimeMillis(),days);
    if(topicTicket!=token)return;
    boolean changed=warm&&!sameBoard(result,previous);
    List<Store.Topic> topics=full?db.topics():null;
    runOnUiThread(()->{
     if(root!=owner||store!=db||topicTicket!=token)return;
     if(flags!=db.topicScope()){load(true);return;}
     cachedSources=flags;cachedNotes=notes;cachedImages=images;cachedDays=days;
     hotCache=data=result;
     if(!warm||changed)draw();
     if(topics!=null)topicList=topics;
     if(topics!=null||!ready){ready=true;apply.run();}
     frameReady(owner);
    });
   });
  }
  boolean sameBoard(List<Store.Hot> x,List<Store.Hot> y){
   if(x.size()!=y.size())return false;
   for(int i=0;i<x.size();i++){
    Store.Hot u=x.get(i),v=y.get(i);
    if(u.count!=v.count||u.folder!=v.folder||u.branch!=v.branch||!u.tag.equals(v.tag))return false;
   }
   return true;
  }
  void draw(){
   items.removeAllViews();
   if(data.isEmpty()){
    add(items,txt(hotDays==0?"还没有话题":"最近没什么值得关注的",14,GRAY,false),MATCH_PARENT,52,0);
    return;
   }
   for(int i=0;i<Math.min(hotExpanded?10:3,data.size());i++){
    Store.Hot t=data.get(i);LinearLayout row=box(false);row.setGravity(Gravity.CENTER_VERTICAL);
    TextView rank=txt(""+(i+1),14,i<3?RED:GRAY,true);
    if(i<3)rank.setBackground(bg(soft,9));add(row,fitLabel(rank,14),26,26,0);spaceHorizontal(row,10);
    TextView name=txt(t.folder?ux.folderName(t.tag):t.tag,15,BLACK,true);
    ux.inline(name,t.folder?"folder":"hash",18);
    name.setContentDescription((t.folder?"文件夹 ":"标签 ")+name.getText());
    name.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);ux.ell(name,1);
    add(row,name,0,46,1);spaceHorizontal(row,8);
    TextView amount=txt(hotLabel(t.count,hotDays),13,GRAY,false);
    amount.setMaxWidth(dp(Math.max(100,(getResources().getConfiguration().screenWidthDp-100)/2)));
    add(row,fitLabel(amount,13,16),WRAP_CONTENT,46,0);
    row.setOnClickListener(v->topicFeed(t));
    row.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x207c3aed),null,bg(-1,12)));
    ux.put(items,row);
   }
   if(data.size()>3)add(items,action(hotExpanded?"收起榜单":"查看前 "+data.size()+" 名",13,RED,()->{hotExpanded=!hotExpanded;draw();}),MATCH_PARENT,42,0);
  }
 }
 void topics(){
  Store s=store;mode=3;wall=null;home=null;history.clear();
  LinearLayout b=box(true),bar=box(false);
  add(bar,ux.icon("back",BLACK,"返回",()->feed(1,true)),46,54,0);
  add(bar,txt("话题广场",19,BLACK,true),0,54,1);
  add(bar,ux.icon("sync",BLACK,"刷新",()->{scan(false);if(refreshTopics!=null)refreshTopics.run();}),46,54,0);add(b,bar,MATCH_PARENT,54,0);
  EditText input=new EditText(this);input.setSingleLine();input.setHint(s.topicSources()==Store.TAGS?"搜索笔记标签":s.topicSources()==Store.FOLDERS?"搜索文件夹":"搜索标签或文件夹");input.setHintTextColor(GRAY);input.setTextColor(BLACK);input.setTextSize(15);input.setText(topicSearch);ux.inline(input,"search",18);input.setBackground(bg(BG,24));input.setPadding(dp(16),0,dp(16),0);
  LinearLayout inputBar=box(false);inputBar.setPadding(dp(15),0,dp(15),0);add(inputBar,input,MATCH_PARENT,41,0);add(b,inputBar,MATCH_PARENT,48,0);
  ListView list=new ListView(this);list.setDivider(null);
  LinearLayout section=box(true);section.setPadding(dp(16),dp(14),dp(16),0);
  HotBoard board=new HotBoard(b,s);ux.put(section,board.boxView);
  TextView title=txt("精选话题",17,BLACK,true);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);title.setMinHeight(dp(36));add(section,title,MATCH_PARENT,WRAP_CONTENT,0);
  HorizontalScrollView strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);
  LinearLayout cards=box(false);strip.addView(cards);add(section,strip,MATCH_PARENT,126,0);
  LinearLayout line=box(false);TextView count=txt("读取话题中…",16,BLACK,true);count.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  add(line,fitLabel(count,16),0,50,1);TextView sort=ux.inline(action(topicAlpha?"按名称":"按篇数",14,GRAY,()->{}),"sort",17);sort.setMinWidth(dp(70));add(line,sort,WRAP_CONTENT,50,0);
  add(section,line,MATCH_PARENT,52,0);list.addHeaderView(section,null,false);
  title.setVisibility(View.GONE);strip.setVisibility(View.GONE);
  class Topics extends BaseAdapter {
   List<Store.Topic> filtered=Collections.emptyList(),sortedSource,alphabetical;
   final ArrayList<Store.Topic> matches=new ArrayList<>();
   List<Store.Topic> lastOrder;
   String lastQuery="";
   void apply(){
    if(!board.ready)return;
    String q=topicSearch.trim();
    if(q.startsWith("#"))q=q.substring(1);
    q=q.toLowerCase(Locale.ROOT);
    if(sortedSource!=topicList){sortedSource=topicList;alphabetical=null;}
    if(topicAlpha&&alphabetical==null){
     alphabetical=new ArrayList<>(topicList);
     alphabetical.sort((x,y)->x.tag.compareTo(y.tag));
    }
    List<Store.Topic> ordered=topicAlpha?alphabetical:topicList;
    // Extending a search only narrows the existing result. A new snapshot,
    // a different sort or removing a character requires the full list again.
    if(q.isEmpty()){matches.clear();filtered=ordered;}
    else{
     if(lastOrder==ordered&&!lastQuery.isEmpty()&&q.startsWith(lastQuery)){
      int kept=0;
      for(int i=0;i<matches.size();i++){
       Store.Topic t=matches.get(i);
       if(t.searchName.contains(q))matches.set(kept++,t);
      }
      matches.subList(kept,matches.size()).clear();
     }else{
      matches.clear();
      for(Store.Topic t:ordered)if(t.searchName.contains(q))matches.add(t);
     }
     filtered=matches;
    }
    lastOrder=ordered;lastQuery=q;
    board.boxView.setVisibility(q.isEmpty()?View.VISIBLE:View.GONE);
    title.setVisibility(q.isEmpty()&&!filtered.isEmpty()?View.VISIBLE:View.GONE);strip.setVisibility(title.getVisibility());
    cards.removeAllViews();
    for(int j=0;q.isEmpty()&&j<Math.min(6,filtered.size());j++){
     add(cards,feature(filtered.get(j),j),144,116,0);spaceHorizontal(cards,9);
    }
    count.setText(filtered.isEmpty()?(scanning?"正在整理话题…":"暂无匹配话题"):"全部话题  "+filtered.size());
    notifyDataSetChanged();
   }
   public int getCount(){return filtered.size();}
   public Object getItem(int i){return filtered.get(i);}
   public long getItemId(int i){return i;}
   public View getView(int i,View old,ViewGroup parent){
    Store.Topic t=filtered.get(i);
    LinearLayout l=(LinearLayout)old;
    if(l==null){
     l=box(false);l.setPadding(dp(16),dp(6),dp(16),dp(6));add(l,new FrameLayout(Main.this),48,48,0);spaceHorizontal(l,12);
     LinearLayout info=box(true);TextView label=txt("",16,BLACK,true),sub=txt("",13,GRAY,false);
     label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);label.setSingleLine();label.setEllipsize(TextUtils.TruncateAt.END);sub.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
     label.setMinHeight(dp(28));sub.setMinHeight(dp(23));info.setMinimumHeight(dp(56));
     add(info,label,MATCH_PARENT,WRAP_CONTENT,0);add(info,sub,MATCH_PARENT,WRAP_CONTENT,0);
     add(l,info,0,WRAP_CONTENT,1);add(l,ux.icon("arrow",GRAY,null,null),24,50,0);
    }
    FrameLayout badge=(FrameLayout)l.getChildAt(0);badge.removeAllViews();badge.setBackground(bg(colors[Math.floorMod(t.tag.hashCode(),colors.length)],13));badge.setClipToOutline(true);
    badge.addView(ux.tintIcon(t.folder?"folder":"hash"));if(t.cover!=null)badge.addView(topicImage(t));
    LinearLayout info=(LinearLayout)l.getChildAt(2);
    ((TextView)info.getChildAt(0)).setText(t.title());((TextView)info.getChildAt(1)).setText(t.count+" 篇笔记   ·   "+(t.folder?"文件夹":t.folders+" 个文件夹"));
    return l;
   }
  }
  Topics adapter=new Topics();list.setAdapter(adapter);
  list.setOnItemClickListener((parent,v,i,id)->{if(i>0)topicFeed(adapter.filtered.get(i-1));});
  sort.setOnClickListener(v->{topicAlpha=!topicAlpha;sort.setText(topicAlpha?"按名称":"按篇数");adapter.apply();});
  input.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence t,int a,int b,int c){}
   public void onTextChanged(CharSequence t,int a,int b,int c){}
   public void afterTextChanged(Editable t){topicSearch=t.toString();adapter.apply();}
  });
  add(b,list,MATCH_PARENT,0,1);nav(b,3);show(b,5);
  board.apply=adapter::apply;
  refreshTopics=()->board.load(true);
  topTopics=()->{if(input.length()!=0)input.setText("");list.setSelection(0);};
  board.load(false);
  if(!board.ready)awaitFrame(b);
 }
 long pivot;
 TextView status;
 Wall wall;
 ArrayDeque<Row> history=new ArrayDeque<>();
 int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
 GradientDrawable bg(int color,int r){GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(r));return b;}
 Switch toggle(String label,boolean on){
  Switch v=new Switch(this);v.setContentDescription(label);v.setChecked(on);
  int[][] states={{android.R.attr.state_checked},{}};
  v.setThumbTintList(new android.content.res.ColorStateList(states,new int[]{RED,GRAY}));
  v.setTrackTintList(new android.content.res.ColorStateList(states,new int[]{(RED&0xffffff)|0x55000000,(GRAY&0xffffff)|0x33000000}));
  return v;
 }
 SeekBar slider(){
  SeekBar bar=new SeekBar(this);
  android.content.res.ColorStateList tint=android.content.res.ColorStateList.valueOf(RED);
  bar.setProgressTintList(tint);bar.setThumbTintList(tint);
  bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(soft));
  return bar;
 }
 LinearLayout box(boolean vertical){
  LinearLayout b=new LinearLayout(this);b.setOrientation(vertical?1:0);b.setGravity(Gravity.CENTER_VERTICAL);return b;
 }
 final class ActionLabel extends TextView {
  Glyph symbol;
  ActionLabel(){super(Main.this);}
  protected void onDraw(Canvas canvas){
   if(symbol==null){super.onDraw(canvas);return;}
   canvas.save();canvas.translate(getScrollX(),getScrollY());
   int icon=symbol.getBounds().width(),gap=getCompoundDrawablePadding();
   TextPaint paint=getPaint();paint.setColor(getCurrentTextColor());
   float available=Math.max(0,getWidth()-icon-gap);
   CharSequence label=TextUtils.ellipsize(getText(),paint,available,TextUtils.TruncateAt.END);
   float left=Math.max(0,(available-paint.measureText(label,0,label.length()))/2);
   canvas.save();canvas.translate(left,(getHeight()-icon)/2f);
   symbol.setState(getDrawableState());symbol.draw(canvas,getCurrentTextColor());canvas.restore();
   float baseline=(getHeight()-paint.ascent()-paint.descent())/2;
   canvas.drawText(label,0,label.length(),left+icon+gap,baseline,paint);
   canvas.restore();
  }
 }
 // Fit a single line inside a bounded control. Body text always keeps the user's scale.
 TextView fitLabel(TextView label,int sp){return fitLabel(label,sp,0);}
 TextView fitLabel(TextView label,int sp,int capDp){
  int min=dp(11),max=Math.round(android.util.TypedValue.applyDimension(
   android.util.TypedValue.COMPLEX_UNIT_SP,sp,getResources().getDisplayMetrics()));
  if(capDp>0)max=Math.min(max,dp(capDp));
  label.setMaxLines(1);label.setHorizontallyScrolling(false);
  if(max>min)label.setAutoSizeTextTypeUniformWithConfiguration(min,max,1,android.util.TypedValue.COMPLEX_UNIT_PX);
  return label;
 }
 TextView txt(String s,int size,int color,boolean bold){
  return formatLabel(new TextView(this),s,size,color,bold);
 }
 TextView formatLabel(TextView v,String s,int size,int color,boolean bold){
  v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER);
  v.setIncludeFontPadding(false);v.setTypeface(!TextUtils.isEmpty(s)&&TextUtils.isDigitsOnly(s)?latin:bold?strong:regular);return v;
 }
 TextView action(String s,int size,int color,Runnable r){
  TextView t=formatLabel(new ActionLabel(),s,size,color,true);t.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x207c3aed),null,bg(-1,20)));t.setOnClickListener(v->r.run());return t;
 }
 void add(LinearLayout b,View v,int w,int h,float weight){b.addView(v,new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight));}
 void space(LinearLayout b,int h){add(b,new View(this),MATCH_PARENT,h,0);}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 // Keep the last composed frame during short async reads. Never wait on the UI
 // thread or hold a screenshot. Slow reads fall through to the loading UI.
 View awaiting;
 long frameDeadline;
 void awaitFrame(View page){
  if(!host.isLaidOut())return;
  awaiting=page;frameDeadline=SystemClock.uptimeMillis()+80;
  host.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
   public boolean onPreDraw(){
    if(awaiting==page&&SystemClock.uptimeMillis()<frameDeadline)return false;
    frameReady(page);
    host.getViewTreeObserver().removeOnPreDrawListener(this);
    return true;
   }
  });
 }
 void frameReady(View page){if(page==awaiting)awaiting=null;}
 void show(LinearLayout v,int page){
  if(ux.pendingClear!=null)ux.pendingClear.detach();
  awaiting=null;topicTicket++;refreshTopics=topTopics=null;
  if(v.getBackground()==null)v.setBackgroundColor(WHITE);
  if(page!=8)exclusions=null;
  if(page!=Experience.RELINK&&ux.recovery!=null){
   ux.recovery.cancelQuery();ux.recovery=null;
  }
  if(page!=Experience.FOLLOWING)ux.updateListDots=null;
  if(page!=Experience.CHANNEL)ux.channelScroll=null;
  if(page!=FontPage.SCREEN&&page!=3&&page!=6&&page!=7&&page!=8&&page!=TrailPage.SCREEN&&page!=Experience.INTERESTS&&page!=Experience.RELINK)ux.settingsScroll=null;
  if(page!=Experience.ME)ux.profileScroll=null;
  if(page!=Experience.SEARCH){ux.cancelSearch();ux.pendingInput=null;ux.searchBody=null;ux.searchScroll=null;ux.field=null;}
  recoverReader=null;readingScroll=null;closeReader();screen=page;if(page==1)refreshDots();root=v;host.removeAllViews();host.addView(v,new FrameLayout.LayoutParams(MATCH_PARENT,MATCH_PARENT));
  if(ux.pendingClear!=null)ux.pendingClear.mount();
 }
 protected void onCreate(Bundle b){
  super.onCreate(b);
  regular=face("Regular");medium=regular;strong=face("Bold");
  latin=new Typeface.Builder(getAssets(),"vi/Nunito.ttf").setFontVariationSettings("'wght' 600").build();
  prefs=getSharedPreferences("private",0);libraries=new Libraries(this);covers=new Covers(this);
  getWindow().setStatusBarColor(WHITE);getWindow().setNavigationBarColor(WHITE);
  host=new FrameLayout(this);host.setBackgroundColor(WHITE);
  host.setSystemUiVisibility(0x2000|0x10|0x400|0x200|0x100);
  host.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  setContentView(host);
  io.execute(()->SharedImages.prune(getApplicationContext()));
  String t=prefs.getString("tree",null);
  if(t==null||prefs.getBoolean("choose",false)){welcome();return;}
  Uri saved=Uri.parse(t);
  if(!android.provider.DocumentsContract.isTreeUri(saved)){welcome();return;}
  restoreLibrary(saved,b);
 }
 boolean granted(Uri u){
  for(UriPermission p:getContentResolver().getPersistedUriPermissions())if(p.isReadPermission()&&p.getUri().equals(u))return true;
  return false;
 }
 protected void onResume(){
  boolean returning=!active;super.onResume();active=true;retryImages();
  if(store!=null){
   if(!granted(store.tree)){disconnect();welcome();toast("授权已失效，请重新选择");return;}
   if(wall!=null&&wall.trailHome)wall.syncYear(calendar.get());
   if(returning&&!scanning)store.stopped=false;
   if(ux.pendingClear!=null)ux.pendingClear.resume();
   if(returning){
    Store owner=store;
    io.execute(()->{
     if(store!=owner||!owner.trails.expireOnResume())return;
     runOnUiThread(()->{
      if(store==owner&&screen==1&&mode==2)feed(2,false);
     });
    });
   }
   if(returning&&screen==Experience.SEARCH)ux.loadResults();
   resumeReader();watch();if(screen==3||screen==1&&mode==4)syncConfig();if(quickReturn||System.currentTimeMillis()-store.last>900000)scan(false);
   else if(returning&&!scanning)checkFollows(store);
   quickReturn=false;
   if(pendingMigration!=null){
    Runnable task=pendingMigration;pendingMigration=null;task.run();
   }
  }
 }
 protected void onStop(){if(wall!=null)wall.savePosition();if(ux.saveJot!=null)ux.saveJot.run();if(ux.pendingClear!=null)ux.pendingClear.pause();if(screen==Experience.SEARCH){ux.searchY=ux.searchScroll.getScrollY();ux.cancelSearch();}if(reader!=null)reader.onPause();active=false;unwatch();if(store!=null)store.stopped=true;super.onStop();}
 protected void onDestroy(){
  disconnect();images.shutdownNow();index.execute(io::shutdown);index.shutdown();super.onDestroy();
 }
 void releaseCaches(){
  cache.evictAll();aliases.evictAll();dimensions.evictAll();
  if(screen!=5&&cachedDays!=-1)clearTopics();
  covers.layouts.evictAll();covers.glyphs.clear();covers.faces.evictAll();covers.frozen.evictAll();covers.pets.clear();
 }
 public void onTrimMemory(int n){
  super.onTrimMemory(n);
  // UI_HIDDEN is a visibility change, not a low-memory warning.
  if(n==TRIM_MEMORY_UI_HIDDEN)cache.trimToSize(cache.maxSize()/2);
  else if(n>=TRIM_MEMORY_RUNNING_LOW)releaseCaches();
  else if(n>=TRIM_MEMORY_RUNNING_MODERATE)cache.trimToSize(cache.maxSize()/2);
 }
 public void onLowMemory(){super.onLowMemory();releaseCaches();}
 void clearTopics(){
  topicTicket++;cachedDays=-1;cachedSources=0;
  topicList=Collections.emptyList();hotCache=Collections.emptyList();
 }
 void disconnect(){
  if(ux.pendingClear!=null){ux.pendingClear.pause();ux.pendingClear.detach();ux.pendingClear=null;}
  fontPage=null;opening++;clearTopics();
  ux.cancelSearch();ux.dismiss();ux=new Experience(this);closeReader();waitingImages.clear();unwatch();
  lastAttempt=0;Store s=store;store=null;epoch++;scanning=false;wall=null;home=null;history.clear();releaseCaches();
  if(s!=null){s.stopped=true;index.execute(()->io.execute(()->s.db.close()));}
 }
 void welcome(){
  restoreState=null;palette();
  LinearLayout b=box(true);b.setPadding(dp(24),dp(26),dp(24),dp(16));
  LinearLayout logo=box(false);logo.setGravity(Gravity.CENTER);
  add(logo,startupWordmark(),102,32,0);add(b,logo,MATCH_PARENT,48,0);
  View art=new View(this){
   protected void onDraw(Canvas c){
    float side=Math.min(dp(128),Math.min(getWidth(),getHeight())*.7f);
    Glyph.brand(c,(getWidth()-side)/2,(getHeight()-side)/2,side);
   }
  };
  add(b,art,MATCH_PARENT,0,2);
  add(b,txt("选择你的笔记库",29,BLACK,true),MATCH_PARENT,54,0);
  add(b,txt("把 Obsidian 笔记变成可以刷的图文",15,GRAY,false),MATCH_PARENT,36,0);
  if(!libraries.entries.isEmpty()){
   TextView t=action("已添加的笔记库  ·  "+libraries.entries.size()+" 个    ›",16,BLACK,()->libraries.show(false));
   t.setBackground(bg(BG,14));add(b,t,MATCH_PARENT,56,0);
  }
  add(b,new View(this),MATCH_PARENT,0,1);
  TextView pick=action("选择本地文件夹",18,WHITE,()->libraries.pick(null));
  pick.setBackground(bg(RED,30));add(b,pick,MATCH_PARENT,56,0);
  add(b,txt("仅在本机读取，不会上传",13,GRAY,false),MATCH_PARENT,42,0);show(b,0);
 }
 Migration migration;
 Runnable pendingMigration;
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==Migration.EXPORT||request==Migration.IMPORT){
   Migration m=migration;migration=null;
   if(m!=null&&result==RESULT_OK&&data!=null&&data.getData()!=null){
    Uri uri=data.getData();
    if(active)m.result(uri,request==Migration.EXPORT);
    else pendingMigration=()->m.result(uri,request==Migration.EXPORT);
   }
   return;
  }
  if(request==20||request==21){if(result==RESULT_OK&&data!=null&&data.getData()!=null&&store!=null)ux.pickResult(data.getData(),request==20);else if(store!=null)ux.editProfile();return;}
  if((request==8&&fontPage!=null||(request==8||request==9||request==10)&&screen==7)&&result==RESULT_OK&&data!=null){covers.receive(data,request==8,request==10);return;}
  if(request==4&&result==RESULT_OK&&data!=null&&data.getData()!=null){
   Uri t=data.getData();
   try{getContentResolver().takePersistableUriPermission(t,Intent.FLAG_GRANT_READ_URI_PERMISSION);open(t);}
   catch(Exception e){toast("无法保留读取权限，请选择本地文件夹");}
  }
 }
 protected void onSaveInstanceState(Bundle out){
  super.onSaveInstanceState(out);
  if(screen==RESTORING&&restoreState!=null){
   for(String field:new String[]{"library","document","feedFolder"})
    if(restoreState.containsKey(field))out.putString(field,restoreState.getString(field));
   out.putInt("readingY",restoreState.getInt("readingY"));
   if(restoreState.containsKey("feedSeed")){
    out.putLong("feedSeed",restoreState.getLong("feedSeed"));
    out.putInt("feedMode",restoreState.getInt("feedMode"));
   }
  }
  if(store!=null&&(screen==1||screen==2)&&wall!=null&&(mode<=2||mode==4)){
   out.putString("library",key);out.putLong("feedSeed",wall.seed);
   out.putInt("feedMode",mode);out.putString("feedFolder",folder);
  }
  if(screen==2&&store!=null&&!history.isEmpty()){
   out.putString("library",key);out.putString("document",history.peekLast().doc);
   out.putInt("readingY",readingY());
  }
 }
 static final int RESTORING=16;
 Bundle restoreState;
 int opening;
 void restoreLibrary(Uri tree,Bundle state){
  palette();
  LinearLayout page=box(true);page.setGravity(Gravity.CENTER);
  add(page,startupWordmark(),104,36,0);
  TextView progress=txt("正在恢复笔记库…",14,GRAY,false);
  progress.setVisibility(View.INVISIBLE);add(page,progress,MATCH_PARENT,48,0);
  show(page,RESTORING);restoreState=state;
  host.postDelayed(()->{if(root==page&&!isDestroyed())progress.setVisibility(View.VISIBLE);},450);
  open(tree,state,true);
 }
 void open(Uri t){open(t,null,false);}
 void open(Uri t,Bundle state,boolean restoring){
  if(!granted(t)){
   if(restoring){restoreState=null;welcome();}
   toast("授权已失效，请重新选择原文件夹");return;
  }
  if(libraries.current(t)){ux.dismiss();return;}
  int request=++opening;
  ux.dismiss();
  String k=Libraries.key(t);
  final Dialog wait;
  if(restoring)wait=null;
  else{
   LinearLayout loading=ux.sheet("正在打开笔记库");
   ux.add(loading,txt(libraries.name(t),15,GRAY,false),MATCH_PARENT,42);
   ProgressBar progress=new ProgressBar(this);progress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(RED));
   ux.add(loading,progress,MATCH_PARENT,46);
   ux.present(loading,false);wait=ux.dialog;
   wait.setOnCancelListener(d->{if(opening==request){opening++;if(screen==RESTORING)welcome();}});
  }
  io.execute(()->{
   Store candidate=null;
   try{
    if(!libraries.accessible(t))throw new IOException();
    candidate=new Store(getApplicationContext(),t,k);
    Store s=candidate;s.config();boolean offer=s.trails.initialize();
    String doc=state!=null&&k.equals(state.getString("library"))?state.getString("document"):null;
    List<Row> restored=doc==null?Collections.emptyList():s.query("doc=? LIMIT 1",doc);
    Bitmap face=Portrait.load(this,k,true),land=Portrait.load(this,k,false);
    runOnUiThread(()->{
     if(opening!=request||isDestroyed()||isFinishing()||wait!=null&&!wait.isShowing()){
      s.db.close();return;
     }
     if(!granted(t)){
      s.db.close();if(wait!=null)wait.dismiss();
      if(store==null)welcome();
      toast("授权已失效，请重新选择原文件夹");return;
     }
     restoreState=null;
     disconnect();store=s;key=k;quickReturn=false;topic="";topicFolder=topicRecent=topicAlpha=false;hotDays=7;hotExpanded=false;
     ux.avatar=face;ux.land=land;covers.open();topicSearch="";palette();watch();
     libraries.remember(t,s.name);
     prefs.edit().putString("tree",t.toString()).putString("name",s.name).putBoolean("choose",false).apply();
     restoringFeed=true;
     if(state!=null&&k.equals(state.getString("library"))&&state.containsKey("feedSeed")){
      folder=state.getString("feedFolder","");search="";pivot=state.getLong("feedSeed");
      feed(state.getInt("feedMode",1),false);
     }else feed(1,true);
     restoringFeed=false;
     if(!restored.isEmpty()){detail(restored.get(0));restoreY=state.getInt("readingY");}
     if(offer)TrailPage.offer(this,s);
     if(active&&System.currentTimeMillis()-s.last>900000)scan(false);else if(active)checkFollows(s);
    });
   }catch(Exception e){
    if(candidate!=null)candidate.db.close();
    runOnUiThread(()->{
     if(opening!=request||isDestroyed()||isFinishing()||wait!=null&&!wait.isShowing())return;
     if(wait!=null)wait.dismiss();
     if(screen==RESTORING)welcome();
     ViAlert problem=new ViAlert(this);
     if(restoring)problem.setNeutralButton("重试",(d,i)->restoreLibrary(t,state));
     problem.setTitle("暂时无法打开笔记库")
      .setMessage(libraries.name(t)+"\n请检查文件夹是否已移动、存储设备是否连接，或重新授权。")
      .setNegativeButton("取消",null).setPositiveButton("重新选择",(d,i)->libraries.pick(t)).show();
    });
   }
  });
 }
 void checkFollows(Store s){
  io.execute(()->{
   if((!s.dotsEnabled()||!s.hasSources())&&!s.pendingProperties())return;
   runOnUiThread(()->{
    if(store!=s||!active||scanning)return;
    host.removeCallbacks(refresh);
    long wait=lastAttempt==0?0:Math.max(0,lastAttempt+30000-SystemClock.elapsedRealtime());
    if(wait==0)scan(false);else host.postDelayed(refresh,wait);
   });
  });
 }
 void refreshDots(){
  Store s=store;Wall w=wall;
  if(s==null||w==null||w.dot==null)return;
  io.execute(()->{
   int pending=s.badgeCount();
   runOnUiThread(()->{
    if(store!=s||wall!=w)return;
    boolean unread=s.dotsEnabled()&&pending>0;
    if(unread){
     ux.paintBadge(w.dot,pending);
     FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)w.dot.getLayoutParams();
     lp.width=dp(ux.badgeWidth(pending));lp.height=dp(s.numberMode()?16:8);
     lp.leftMargin=(int)(w.dotLabel.getPaint().measureText("关注")/2)+dp(2)+lp.width/2;
     lp.bottomMargin=dp(10);w.dot.setLayoutParams(lp);
    }
    w.dot.setVisibility(unread?View.VISIBLE:View.GONE);
    w.dotLabel.setContentDescription(unread?"关注"+ux.unreadHint(pending):"关注");
   });
  });
 }
 void scan(boolean deep){
  if(deep&&scanning){toast("正在整理，请稍后再试");return;}
  Store s=store;if(s==null||scanning||!active||screen==4)return;
  host.removeCallbacks(refresh);pending=false;lastAttempt=SystemClock.elapsedRealtime();scanning=true;s.stopped=false;s.paused=false;
  long beforeNotes=s.notesRevision,beforeImages=s.imageRevision;
  Vault oldVault=s.vault;
  if(screen==1&&wall!=null&&wall.rows.isEmpty())status.setText("正在整理笔记…");
  index.execute(()->{
   boolean ok=true;
   boolean upgrading=false;
   try{upgrading=s.pendingProperties();s.scan(deep,()->runOnUiThread(()->{if(store==s&&screen==1&&wall!=null&&wall.rows.isEmpty())wall.reload(wall.requestedSeed);}));}
   catch(Exception e){ok=false;}
   boolean done=ok;
   Vault next=s.vault;
   boolean propertiesUpdated=upgrading;
   boolean changed=deep||beforeNotes!=s.notesRevision||beforeImages!=s.imageRevision;
   boolean bookmarks=oldVault==null||next==null||!next.files.equals(oldVault.files)||!next.folders.equals(oldVault.folders)||oldVault.missing!=next.missing;
   runOnUiThread(()->{
    if(store!=s)return;
    scanning=false;retryImages();
    if(screen==4)return;
    if(s.stopped&&active){scan(false);return;}
    if(!active)return;
    if(beforeNotes!=s.notesRevision){
     refreshDots();
     if(screen==Experience.FOLLOWING&&ux.updateListDots!=null)ux.updateListDots.run();
    }
    if(pending){pending=false;host.postDelayed(refresh,30000);}
    if(beforeImages!=s.imageRevision&&s.unknownImageStamp){
     // Missing/zero modification times cannot safely identify a cached image.
     for(String k:cache.snapshot().keySet())if(!k.startsWith("art/"))cache.remove(k);
     dimensions.evictAll();aliases.evictAll();
    }
    if(screen==1&&wall!=null){
     int bg=BG,ink=BLACK,accent=RED,paper=WHITE,muted=GRAY;
     if(oldVault!=next)palette();
     if(bg!=BG||ink!=BLACK||accent!=RED||paper!=WHITE||muted!=GRAY)feed(mode,false);
     else{
      if(changed||mode==4&&bookmarks){
       if(wall.linkHint!=null)wall.linkHint.run();
       wall.dirty=true;
       if(wall.getScrollY()==0&&!wall.touching)wall.reload(wall.requestedSeed);
       if(beforeNotes!=s.notesRevision&&wall.filters!=null)wall.filters.run();
      }
      wall.footer();
     }
    }else if(screen==Experience.RELINK)ux.recovery.load(false);
    else if(screen==8)exclusions.reload();
    else if(screen==3){palette();prefsPage();}
    else if(changed||propertiesUpdated&&screen==Experience.SEARCH){
     if(screen==Experience.ME){ux.profileY=ux.profileScroll.getScrollY();ux.profile(ux.tab,false);}
     else if(screen==Experience.SEARCH)ux.loadResults();
     else if(screen==5&&refreshTopics!=null)refreshTopics.run();
     else if(wall!=null)wall.dirty=true;
    }
    if(!done)toast("部分文件不可用，已保留原索引");
    else if(deep)toast("扫描完成");
   });
  });
 }
 boolean external(){return store!=null&&prefs.getBoolean(key+"-external",false);}
 void blocked(){toast("只读保护，尚未开启 Obsidian 联动，可在设置中开启。");}
 static final int STAMP=0,DAILY=1,CUSTOM=2;
 static final String[] QUICK_NAMES={"时间戳笔记","日记","自定义 URL"};
 static final String URL_WARNING="自定义可能存在风险，请务必确定确信确实掌握url使用技巧";
 int quickMode(){
  int mode=prefs.getInt(key+"-quick-mode",STAMP);
  return mode==DAILY||mode==CUSTOM?mode:STAMP;
 }
 String targetVault(){
  String vault=prefs.getString(key+"vault",store.name).trim();
  return vault.isEmpty()?store.name:vault;
 }
 // Only structured Obsidian destinations. Build query parameters separately so a
 // vault name or filename can never add flags such as overwrite or append.
 Uri customLink(String template,String vault,String stamp){
  if(template.length()>1024)return null;
  String[] pair=template.split("[?]",-1);
  if(pair.length!=2)return null;
  String action=pair[0].equals("obsidian://new")?"new":pair[0].equals("obsidian://open")?"open":null;
  if(action==null)return null;
  String[] args=pair[1].split("&",-1);
  boolean content=args.length==3&&action.equals("new")&&args[2].equals("content={text}");
  if(args.length!=2&&!content)return null;
  String file=args[0].equals("vault={vault}")?args[1]:args[1].equals("vault={vault}")?args[0]:null;
  if(file==null)return null;
  boolean path=file.startsWith("file=");
  if(!path&&(!action.equals("new")||!file.startsWith("name=")))return null;
  String pattern=file.substring(5);
  if(action.equals("new")&&!pattern.substring(pattern.lastIndexOf('/')+1).contains("{time}"))return null;
  String name=pattern.replace("{time}",stamp).replace("{date}",stamp.substring(0,4)+"-"+stamp.substring(4,6)+"-"+stamp.substring(6,8));
  if(!path&&name.contains("/"))return null;
  for(String segment:name.split("/",-1)){
   if(!segment.matches("[\\p{L}\\p{N} _.-]{1,120}")||segment.startsWith(".")||segment.endsWith(".")||!segment.equals(segment.trim()))return null;
  }
  return new Uri.Builder().scheme("obsidian").authority(action).appendQueryParameter("vault",vault)
    .appendQueryParameter(path?"file":"name",name).build();
 }
 boolean safeTemplate(String template){return customLink(template,"vault","20260601120000000")!=null;}
 Uri quickLink(int mode,String vault,Date now){
  if(mode==CUSTOM)return customLink(prefs.getString(key+"url",""),vault,Notes.timestamp(now));
  Uri.Builder link=new Uri.Builder().scheme("obsidian").authority(mode==DAILY?"daily":"new").appendQueryParameter("vault",vault);
  if(mode!=DAILY)link.appendQueryParameter("name",Notes.timestamp(now));
  return link.build();
 }
 static final String READ_ONLY="kukuO 仅读取笔记。新建与编辑由 Obsidian 完成。";
 boolean jotFirst(){return prefs.getBoolean(key+"-jot-first",false);}
 void quick(){quick(false);}
 void quick(boolean hold){
  if(store==null)return;
  if(!external()){ux.quickGuide(false);return;}
  if(hold!=jotFirst())ux.jot(quickMode());else launchQuick(quickMode(),"");
 }
 boolean carries(int mode){
  return mode==CUSTOM&&prefs.getString(key+"url","").endsWith("&content={text}");
 }
 boolean launchQuick(int mode,String text){
  if(!external()){blocked();return false;}
  Uri link=quickLink(mode,targetVault(),new Date());
  if(link==null){toast("自定义 URL 无效，请在设置中重新配置");return false;}
  boolean copy=!text.isEmpty()&&!carries(mode);
  if(!text.isEmpty()&&!copy){
   link=link.buildUpon().appendQueryParameter("content",text).build();
   if(link.toString().length()>60000){toast("内容过长，请切换到时间戳笔记后复制");return false;}
  }
  try{
   if(copy){
    ClipData data=ClipData.newPlainText("随手记",text);
    PersistableBundle opts=new PersistableBundle();opts.putBoolean("android.content.extra.IS_SENSITIVE",true);
    data.getDescription().setExtras(opts);
    ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(data);
   }
   startActivity(new Intent(Intent.ACTION_VIEW,link).setPackage("md.obsidian"));quickReturn=true;
   return true;
  }catch(Exception e){toast(text.isEmpty()?"请检查 Obsidian 是否已安装":"未能打开 Obsidian，已保留草稿");return false;}
 }
 void ask(String title,String old,java.util.function.Consumer<String> save){
  EditText input=new EditText(this);input.setText(old);input.setSelection(old.length());
  new ViAlert(this).setTitle(title).setView(input).setNegativeButton("取消",null).setPositiveButton("确定",(d,w)->save.accept(input.getText().toString().trim())).show();
 }
 boolean dark;
 FontPage fontPage;
 int readingSize=17;
 int noteSize(){return prefs.getInt("noteSize",0);}
 float notePixels(){return notePixels(noteSize());}
 float notePixels(int n){
  return android.util.TypedValue.applyDimension(n==0?android.util.TypedValue.COMPLEX_UNIT_SP:android.util.TypedValue.COMPLEX_UNIT_DIP,n==0?readingSize:n,getResources().getDisplayMetrics());
 }
 int noteZoom(){return Math.max(1,Math.round(100f*notePixels()/(readingSize*getResources().getDisplayMetrics().density)));}
 static final int SHELL_THEME=4;
 final String[] themes={"跟随 Obsidian（测试中）","浅色","深色","跟随系统","毛坯房"};
 int preference(){
  // Both legacy slots 4 (retired) and 5 (shell) resolve to the default reader.
  int saved=prefs.getInt(key+"theme",SHELL_THEME);
  return saved>=0 && saved<SHELL_THEME?saved:SHELL_THEME;
 }
 void palette(){
  Vault v=store==null?null:store.vault;
  int choice=v==null?3:preference();
  int mode=getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK;
  dark=ReadingColors.isDark(choice,v==null?null:v.theme,mode==android.content.res.Configuration.UI_MODE_NIGHT_YES);
  ReadingColors ui=ReadingColors.builtIn(dark);
  WHITE=ui.paper;BG=ui.panel;BLACK=ui.ink;GRAY=ui.muted;RED=ui.accent;soft=ui.soft;
  readerColors=ReadingColors.resolve(dark,choice==0?v:null);
  readerPaper=readerColors.paper;readerPanel=readerColors.panel;
  readerInk=readerColors.ink;readerAccent=readerColors.accent;
  readingSize=choice==0?v.font:16;
  host.setBackgroundColor(WHITE);
  host.setSystemUiVisibility((dark?0:0x2010)|0x700);
  getWindow().setStatusBarColor(WHITE);getWindow().setNavigationBarColor(WHITE);
 }
 void themeDialog(){
  Vault v=store.vault;
  String status=v.report;
  if(v.savedAt>0)status+="\n上次保存  "+new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.ROOT).format(new Date(v.savedAt));
  final String report=status;
  ux.choices("主题",themes,preference(),i->{
   prefs.edit().putInt(key+"theme",i).apply();palette();prefsPage();
  },b->{
   TextView info=ux.label(report);ux.pad(info,14,8);ux.put(b,info);
   ux.add(b,action("重新读取库主题",14,RED,()->{
   ux.dismiss();
   Store owner=store;
   io.execute(()->{
    owner.config(true);
    runOnUiThread(()->{
     if(store!=owner||screen!=3)return;
     palette();prefsPage();themeDialog();
    });
   });
  }),MATCH_PARENT,46);
  });
 }
 Exclusions exclusions;
 void openExclusions(){exclusions=new Exclusions(this);}
 void saveExclusions(Store s,Set<String> selected){
  s.stopped=true;wall=null;home=null;cache.evictAll();
  LinearLayout busy=box(true);add(busy,txt("正在更新排除范围…",16,GRAY,false),MATCH_PARENT,MATCH_PARENT,0);show(busy,4);
  index.execute(()->{
   try{
    s.exclude(selected);
    runOnUiThread(()->{if(store==s){feed(1,true);scan(false);toast("排除设置已保存");}});
   }catch(RuntimeException e){
    runOnUiThread(()->{if(store==s){prefsPage();toast("保存失败，原有设置已保留");}});
   }
  });
 }
 void syncConfig(){
  Store s=store;
  if(s==null)return;
  io.execute(()->{
   s.config();
   runOnUiThread(()->{
    if(store!=s)return;
    if(screen==3){palette();prefsPage();}
    else if(screen==1&&mode==4&&wall!=null){wall.dirty=true;if(wall.getScrollY()==0&&!wall.touching)wall.reload(wall.seed);}
   });
  });
 }
 void prefsPage(){ux.preferences();}
 void nav(LinearLayout b,int selected){ux.nav(b,selected);}
 boolean restoringFeed;
 void feed(int next,boolean reset){
  palette();
  if(reset){folder="";search="";pivot=new Random().nextLong()&0x3fffffffffffffffL;}
  mode=next;history.clear();Store s=store;
  TextView dot=null,dotLabel=null;
  LinearLayout b=box(true),bar=box(false);
  add(bar,ux.icon(mode==3?"back":"menu",BLACK,mode==3?"返回":"打开侧边栏",()->{if(mode==3)ux.backFromTag();else ux.drawer();}),48,48,0);
  if(mode<3){
   String[] names={"关注","发现","足迹"};
   for(int i=0;i<3;i++){
    int j=i;LinearLayout tab=box(true);tab.setGravity(Gravity.CENTER);
    TextView label=action(names[i],i==mode?18:16,i==mode?BLACK:GRAY,()->{if(j==1&&mode==1)wall.scrollTo(0,0);else feed(j,true);});
    label.setSelected(i==mode);label.setTypeface(i==mode?strong:medium);fitLabel(label,i==mode?18:16);
    if(i==0){
     FrameLayout cell=new FrameLayout(this);cell.setClipChildren(false);tab.setClipChildren(false);cell.addView(label,MATCH_PARENT,MATCH_PARENT);
     dotLabel=label;dot=txt("",11,-1,true);dot.setVisibility(View.GONE);
     FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(dp(8),dp(8),Gravity.CENTER);
     lp.leftMargin=(int)(label.getPaint().measureText(names[i])/2)+dp(5);lp.bottomMargin=dp(10);
     cell.addView(dot,lp);add(tab,cell,MATCH_PARENT,40,0);
    }else add(tab,label,MATCH_PARENT,40,0);
    View line=new View(this);line.setBackground(bg(i==mode?RED:WHITE,2));add(tab,line,26,3,0);
    add(bar,tab,0,48,1);
   }
  }else add(bar,txt(mode==3?(topicFolder?Notes.cut(topic.equals("/")?"根目录":topic.substring(topic.lastIndexOf('/')+1),12):"# "+Notes.cut(topic,12)):mode==4?"书签":mode==7?"本地收藏":"喜欢",20,BLACK,true),0,48,1);
  add(bar,ux.icon("search",BLACK,"搜索笔记、批注、标签",ux::openSearch),48,48,0);add(b,bar,MATCH_PARENT,50,0);
  HorizontalScrollView strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);
  LinearLayout chips=box(false);strip.addView(chips);LinearLayout filters=box(false);add(filters,strip,0,43,1);add(b,filters,MATCH_PARENT,43,0);
  if(mode==3){
   String tag=topic;boolean dir=topicFolder,branch=topicBranch;
   String followLabel=dir?"关注文件夹":"关注话题";
   if(dir){
    TextView path=txt(ux.folderName(tag)+(branch||tag.equals("/")?"":" · 仅本层"),13,GRAY,false);
    ux.inline(path,"folder",16);path.setPadding(dp(14),0,dp(8),0);add(chips,path,WRAP_CONTENT,40,0);
   }
   TextView subscribe=action(followLabel,13,RED,()->{});subscribe.setEnabled(false);
   io.execute(()->{boolean on=dir?s.followed(tag):s.followsTag(tag);runOnUiThread(()->{
    subscribe.setEnabled(true);subscribe.setSelected(on);subscribe.setText(on?"已关注":followLabel);
   });});
   subscribe.setOnClickListener(v->{
    boolean on=!v.isSelected();v.setSelected(on);subscribe.setText(on?"已关注":followLabel);
    io.execute(()->{if(dir)s.setFollow(tag,on);else s.setFollowTag(tag,on,branch);});toast((on?"已关注 ":"已取消关注 ")+(dir?ux.folderName(tag):"#"+tag));
   });
   add(filters,subscribe,dir?90:76,43,0);
  }
  if(mode==3)add(filters,ux.inline(action(topicRecent?"最近":"推荐",14,RED,()->{topicRecent=!topicRecent;feed(3,false);}),"sort",16),70,43,0);
  status=txt("",12,GRAY,false);
  wall=new Wall(s);Wall w=wall;w.dot=dot;w.dotLabel=dotLabel;
  if(w.randomFeed){
   w.previous=action("撤回",13,RED,w::previousBatch);w.previous.setVisibility(View.GONE);
   add(filters,w.previous,64,43,0);
  }
  if(mode==2||mode==6||mode==7){
   LinearLayout hint=ux.col();ux.pad(hint,16,0);ux.put(b,hint);
   int scope=mode==2?Store.TRAIL:mode==6?Store.HEART:Store.STAR;
   w.linkHint=()->io.execute(()->{
    long lost=s.missingCount(scope);
    runOnUiThread(()->{if(root==b){hint.removeAllViews();ux.recoveryHint(hint,lost);}});
   });
   w.linkHint.run();
  }
  add(b,w,MATCH_PARENT,0,1);nav(b,mode);home=b;show(b,1);awaitFrame(b);
  if(mode==0){
   b.removeView(filters);ux.followStrip(b,w,s);
   w.load();return;
  }
  if(mode==3&&topicFolder){w.load();return;}
  w.filters=()->io.execute(()->{
   Map<String,Integer> tree=s.folders();
   List<String> all=new ArrayList<>();all.add("");
   for(String path:tree.keySet())if(!path.contains("/")&&all.size()<=40)all.add(path);
   runOnUiThread(()->{
    if(w!=wall||tree.equals(w.tree))return;
    if(w.tree!=null){chips.removeAllViews();filters.removeViewAt(filters.getChildCount()-1);}
    w.tree=tree;
    if(folder.equals("/"))all.add(1,folder);
    if(!folder.isEmpty()&&tree.containsKey(folder)&&!all.contains(folder))all.add(1,folder);
    add(filters,ux.icon("down",BLACK,"选择文件夹",()->chooseFolder(tree)),42,43,0);
    if(!search.isEmpty())add(chips,action("  "+Notes.cut(search,12)+" ×  ",14,RED,()->{search="";feed(mode,false);}),WRAP_CONTENT,40,0);
    for(String f:all){
     boolean on=f.equals(folder);
     String name=f.equals("/")?"根目录":f.isEmpty()?("全部"):f.substring(f.lastIndexOf('/')+1);
     TextView t=txt("  "+Notes.cut(name,14)+"  ",15,on?RED:GRAY,on);
     t.setSelected(on);t.setTypeface(on?strong:medium);
     if(on){t.setBackground(bg(soft,16));t.post(()->strip.scrollTo(Math.max(0,t.getLeft()-dp(20)),0));}
     t.setOnClickListener(v->{if(!on){folder=f;feed(mode,false);}else w.scrollTo(0,0);});
     add(chips,t,WRAP_CONTENT,34,0);spaceHorizontal(chips,4);
    }
    chips.setPadding(dp(7),dp(4),dp(7),0);
   });
  });
  if(!restoringFeed||!w.restoreFeed())w.load();w.filters.run();
 }
 class Wall extends ScrollView{
  Runnable linkHint;
  ExcerptPicker excerpts=new ExcerptPicker();long seed=pivot,requestedSeed=pivot;
  final boolean randomFeed=mode==1||mode==3&&!topicRecent;
  final HashSet<Long> inserted=new HashSet<>();
  final HashSet<Long> boundaries=new HashSet<>();
  final ArrayList<TextView> marks=new ArrayList<>();
  TextView dot,dotLabel;
  TextView previous;
  boolean adding;
  volatile int generation;
  boolean dirty,touching;
  long imageVersion;
  Map<String,Integer> tree;
  Runnable filters;
  final TextView footerView=status;
  FrameLayout canvas;
  ArrayList<Row> rows=new ArrayList<>();
  ArrayList<Rect> bounds=new ArrayList<>();
  Map<Integer,View> visible=new HashMap<>();
  boolean loading,end,wrap,more;
  long after,sort;
  int[] heights={0,0};
  int width,card;
  final int footerHeight=titleHeight()+dp(48);
  Store s;
  float down;
  Runnable resume;
  final boolean discovery=mode==1&&folder.isEmpty()&&search.isEmpty();
  final boolean trailHome=mode==2&&folder.isEmpty()&&search.isEmpty();
  int cardYear;
  final Runnable changeSeason=()->syncYear(calendar.get());
  View yearTile;
  BroadcastReceiver dateChanges;
  final Interests interests;
  boolean weighted;
  Wall(Store db){
   super(Main.this);s=db;interests=new Interests(db);imageVersion=s.imageRevision;setOverScrollMode(OVER_SCROLL_NEVER);after=mode==1||mode==3&&!topicRecent?pivot:0;
   status.setOnClickListener(v->{
    if(!more||wall!=this)return;
    if(weighted){weighted=false;inserted.clear();wrap=false;after=seed=new Random().nextLong()&0x3fffffffffffffffL;}
    rows.clear();boundaries.clear();clearMarks();scrollTo(0,0);more=false;redraw();load();
   });
   canvas=new FrameLayout(Main.this);addView(canvas);canvas.addView(status,new FrameLayout.LayoutParams(MATCH_PARENT,dp(44)));
   setBackgroundColor(BG);setVerticalScrollBarEnabled(false);
   resume=()->s.paused=false;
   setOnScrollChangeListener((v,x,y,ox,oy)->{
    s.paused=true;removeCallbacks(resume);postDelayed(resume,240);
    updatePrevious();drawRange();if(y+getHeight()*2>canvas.getHeight())load();
   });
  }
  float downX,pullOffset,pullStart;
  boolean pulling,refreshing;
  final Paint ring=new Paint(Paint.ANTI_ALIAS_FLAG);
  android.animation.ValueAnimator settling;
  void shift(float px){
   pullOffset=px;canvas.setTranslationY(px);invalidate();
  }
  void settlePull(float target){
   if(settling!=null)settling.cancel();
   if(pullOffset==target||!android.animation.ValueAnimator.areAnimatorsEnabled()){shift(target);return;}
   settling=android.animation.ValueAnimator.ofFloat(pullOffset,target);
   settling.setDuration(target==0?205:140);
   settling.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
   settling.addUpdateListener(v->shift((Float)v.getAnimatedValue()));settling.start();
  }
  void finishPull(){
   if(!refreshing)return;
   refreshing=false;settlePull(0);
  }
  protected void dispatchDraw(Canvas out){
   super.dispatchDraw(out);
   if(pullOffset<dp(2))return;
   float t=Math.min(1,pullOffset/dp(46)),cx=getWidth()/2f,cy=pullOffset/2+getScrollY(),radius=dp(9)*t;
   ring.setStyle(Paint.Style.STROKE);ring.setStrokeCap(Paint.Cap.ROUND);ring.setStrokeWidth(dp(2));
   ring.setColor(soft);out.drawCircle(cx,cy,radius,ring);
   ring.setColor(RED);
   boolean spin=refreshing&&android.animation.ValueAnimator.areAnimatorsEnabled();
   float start=spin?(SystemClock.uptimeMillis()%800)*.45f:210*t-90;
   out.drawArc(cx-radius,cy-radius,cx+radius,cy+radius,start,refreshing?245:320*t,false,ring);
   if(spin)postInvalidateOnAnimation();
  }
  protected void onAttachedToWindow(){
   super.onAttachedToWindow();
   if(!trailHome)return;
   dateChanges=new BroadcastReceiver(){
    public void onReceive(Context context,Intent intent){syncYear(calendar.get());}
   };
   IntentFilter dates=new IntentFilter(Intent.ACTION_DATE_CHANGED);
   dates.addAction(Intent.ACTION_TIME_CHANGED);dates.addAction(Intent.ACTION_TIMEZONE_CHANGED);
   registerReceiver(dateChanges,dates);
   syncYear(calendar.get());
  }
  void syncYear(java.time.LocalDate date){
   int year=trailHome?YearPages.season(date):0;
   removeCallbacks(changeSeason);
   if(trailHome&&isAttachedToWindow()){
    java.time.LocalDate boundary=year!=0?java.time.LocalDate.of(year+1,1,1):date.withMonth(12).withDayOfMonth(25);
    long delay=boundary.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()-System.currentTimeMillis();
    if(delay>0)postDelayed(changeSeason,delay);
   }
   if(trailHome&&activeReview!=null&&year!=activeReview.current)activeReview.dialog.dismiss();
   if(year==cardYear)return;
   if(yearTile!=null){canvas.removeView(yearTile);yearTile=null;}
   cardYear=year;redraw();
  }
  protected void onDetachedFromWindow(){
   removeCallbacks(changeSeason);
   if(dateChanges!=null){unregisterReceiver(dateChanges);dateChanges=null;}
   touching=pulling=refreshing=false;if(settling!=null)settling.cancel();shift(0);
   removeCallbacks(resume);s.paused=false;super.onDetachedFromWindow();
  }
  void cancelChild(MotionEvent e){
   MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
   super.dispatchTouchEvent(cancel);cancel.recycle();
  }
  public boolean dispatchTouchEvent(MotionEvent e){
   int action=e.getActionMasked();
   if(action==MotionEvent.ACTION_DOWN){
    if(refreshing)return true;
    touching=true;downX=e.getX();down=getScrollY()==0?e.getY():Float.MAX_VALUE;
   }
   if(refreshing&&!touching)return true;
   float dy=e.getY()-down;
   if(action==MotionEvent.ACTION_POINTER_DOWN){
    down=Float.MAX_VALUE;
    if(pulling){pulling=false;settlePull(0);}
   }
   if(action==MotionEvent.ACTION_MOVE&&down!=Float.MAX_VALUE){
    float dx=Math.abs(e.getX()-downX);
    if(!pulling&&(dx>dp(9)&&dx>dy||dy< -dp(8)||getScrollY()!=0))down=Float.MAX_VALUE;
    else if(randomFeed&&(pulling||dy>dp(8))){
     if(!pulling){cancelChild(e);pulling=true;if(settling!=null)settling.cancel();pullStart=pullOffset;}
     float offset=Math.max(0,dy-dp(8))*.61f;
     if(offset>dp(46))offset=dp(46)+dp(26)*(1-(float)Math.exp(-(offset-dp(46))/dp(65)));
     shift(offset+pullStart*(1-Math.min(1,offset/dp(72))));return true;
    }
   }
   if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
    touching=false;boolean owned=pulling;pulling=false;
    if(action==MotionEvent.ACTION_UP&&dy>=dp(84)&&getScrollY()==0&&(!randomFeed||owned)){
     if(!owned)cancelChild(e);
     if(randomFeed){
      refreshing=true;settlePull(dp(46));
      prepend(new Random().nextLong()&0x3fffffffffffffffL);
      if(!loading)finishPull();
     }else if(dirty)reload(seed);
     scan(false);return true;
    }
    if(owned){settlePull(0);return true;}
   }
   return super.dispatchTouchEvent(e);
  }
  protected void onSizeChanged(int w,int h,int ow,int oh){
   super.onSizeChanged(w,h,ow,oh);if(w<=0)return;
   if(width!=w){width=w;post(()->{if(card!=(width-dp(28))/2)redraw();});}
   else post(this::drawRange);
  }
  void redraw(){
   if(wall!=this||width<=0)return;
   for(View v:visible.values())canvas.removeView(v);
   clearMarks();visible.clear();bounds.clear();heights=new int[]{dp(6),dp(6)};card=(width-dp(28))/2;layoutMore();
  }
  void layoutMore(){
   if(width==0||wall!=this||card<=0)return;
   // The invitation occupies one column, never a history row or a paging key.
   if(bounds.isEmpty()&&cardYear!=0){
    int h=Math.max(dp(205),Math.min(dp(310),card+footerHeight));
    FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(card,h);
    lp.leftMargin=dp(10);lp.topMargin=dp(6);
    if(yearTile==null){
     yearTile=YearPages.invitation(Main.this,cardYear);
     canvas.addView(yearTile,0,lp);
    }else yearTile.setLayoutParams(lp);
    heights[0]=lp.topMargin+h+dp(8);
   }
   for(int i=bounds.size();i<rows.size();i++)place(i);
   finishLayout();
  }
  void divider(int top,int index){
   TextView label=txt("—   之前浏览   —",12,GRAY,false);
   FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(MATCH_PARENT,dp(36));lp.topMargin=top;
   canvas.addView(label,lp);marks.add(index,label);
  }
  void place(int i){
    Row r=rows.get(i);
    if(i>0&&boundaries.contains(r.id)){
     int top=Math.max(heights[0],heights[1]);
     divider(top,marks.size());heights[0]=heights[1]=top+dp(36);
    }
    int k=heights[0]<=heights[1]?0:1;
    int x=dp(10)+k*(card+dp(8)),y=heights[k];
    int h=covers.height(r,card)+footerHeight;
    bounds.add(i,new Rect(x,y,x+card,y+h));heights[k]+=h+dp(8);
    View kept=visible.get(i);
    if(kept!=null){
     FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)kept.getLayoutParams();
     if(lp.leftMargin!=x||lp.topMargin!=y){lp.leftMargin=x;lp.topMargin=y;kept.setLayoutParams(lp);}
    }
  }
  void finishLayout(){
   int bottom=Math.max(heights[0],heights[1]);
   FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)footerView.getLayoutParams();
   if(lp.topMargin!=bottom||lp.height!=dp(64)){lp.topMargin=bottom;lp.height=dp(64);footerView.setLayoutParams(lp);}
   updatePrevious();footer();
   drawRange();
   if(bottom<getHeight()*(randomFeed?1:2))load();
  }
  void footer(){
   String label=scanning&&rows.isEmpty()?"正在整理笔记…":rows.isEmpty()?(mode==2?(folder.isEmpty()?"读过的笔记会留在这里":"此文件夹暂无足迹"):mode==4?(s.vault.missing?"无法读取 .obsidian，请检查文件夹权限":"未找到可显示的 Obsidian 书签"):mode==0?"点「全部关注」添加文件夹或话题":"暂时没有笔记"):more?"继续浏览   ›":end?"到底啦，刷新看看":"";
   if(!TextUtils.equals(footerView.getText(),label))footerView.setText(label);
  }
  void drawRange(){
   if(wall!=this)return;
   int lo=getScrollY()-dp(400),hi=getScrollY()+getHeight()+dp(400);
   Iterator<Map.Entry<Integer,View>> it=visible.entrySet().iterator();
   while(it.hasNext()){
    Map.Entry<Integer,View> e=it.next();Rect p=bounds.get(e.getKey());
    if(p.bottom<lo||p.top>hi){canvas.removeView(e.getValue());it.remove();}
   }
   int start=0,stop=bounds.size();
   while(start<stop){int m=(start+stop)/2;if(bounds.get(m).top<lo-card*Covers.MAX_HEIGHT_TENTHS/10-footerHeight)start=m+1;else stop=m;}
   for(int i=start;i<bounds.size();i++){
    Rect p=bounds.get(i);if(p.top>hi)break;
    if(p.bottom<lo||visible.containsKey(i))continue;
    View v=tile(rows.get(i),p.height()-footerHeight);
    FrameLayout.LayoutParams l=new FrameLayout.LayoutParams(card,p.height());l.leftMargin=p.left;l.topMargin=p.top;
    v.setTag(rows.get(i));visible.put(i,v);canvas.addView(v,l);
   }
   if(end||yearTile!=null||!visible.isEmpty())frameReady(home);
  }
  void clearMarks(){
   for(View mark:marks)canvas.removeView(mark);marks.clear();updatePrevious();
  }
  int previousY(){
   int y=getScrollY(),max=canvas.getHeight()-getHeight();
   for(View mark:marks){
    int target=((FrameLayout.LayoutParams)mark.getLayoutParams()).topMargin;
    if(target>y+dp(4)&&y<max-1)return target;
   }
   return 0;
  }
  void updatePrevious(){
   if(previous==null)return;
   previous.setVisibility(previousY()>0?View.VISIBLE:View.GONE);
  }
  // Persist only row ids, separators and pagination state, never note text.
  final String feedKey=key+"-discovery65";
  void savePosition(){
   if(discovery&&!rows.isEmpty()&&wall==this) prefs.edit().putInt(feedKey+"-y",getScrollY()).apply();
  }
  void remember(){
   if(!discovery||wall!=this)return;
   StringBuilder order=new StringBuilder();
   for(Row r:rows){
    if(order.length()>0)order.append(',');
    if(boundaries.contains(r.id))order.append('-');
    order.append(r.id);
   }
   prefs.edit().putString(feedKey,order.toString()).putLong(feedKey+"-seed",seed)
    .putLong(feedKey+"-after",after).putBoolean(feedKey+"-wrap",wrap)
    .putBoolean(feedKey+"-weighted",weighted).putBoolean(feedKey+"-end",end)
    .putInt(feedKey+"-y",getScrollY()).apply();
  }
  boolean restoringOrder;
  boolean restoreFeed(){
   if(!discovery)return false;
   String order=prefs.getString(feedKey,"");
   if(order.isEmpty()||order.length()>26000)return false;
   long saved=prefs.getLong(feedKey+"-seed",seed);
   int y=prefs.getInt(feedKey+"-y",0),ticket=generation;
   restoringOrder=loading=true;
   io.execute(()->{
    List<Row> page=new ArrayList<>();Set<Long> dividers=new HashSet<>();
    List<Long> ids=new ArrayList<>();
    try{
     for(String n:order.split(",")){
      long id=Long.parseLong(n);
      if(id==0||id==Long.MIN_VALUE)throw new NumberFormatException();
      if(id<0)dividers.add(-id);
      ids.add(Math.abs(id));
     }
    }catch(NumberFormatException ignored){ids.clear();}
    if(!ids.isEmpty()&&ids.size()<=1224){
     Map<Long,Row> live=new HashMap<>();
     for(Row r:s.page(false,"id IN ("+TextUtils.join(",",ids)+")"))live.put(r.id,r);
     boolean mark=false;
     for(long id:ids){
      mark|=dividers.remove(id);
      Row r=live.remove(id);if(r==null)continue;
      if(mark&&!page.isEmpty())dividers.add(id);
      mark=false;page.add(r);
     }
     covers.prepare(s,excerpts,page,saved);
    }
    runOnUiThread(()->{
     if(wall!=this||generation!=ticket)return;
     restoringOrder=loading=false;
     if(page.isEmpty()){load();return;}
     seed=requestedSeed=pivot=saved;after=prefs.getLong(feedKey+"-after",saved);
     wrap=prefs.getBoolean(feedKey+"-wrap",false);weighted=prefs.getBoolean(feedKey+"-weighted",false);
     end=prefs.getBoolean(feedKey+"-end",false);more=page.size()>=1200&&!end;
     rows.addAll(page);boundaries.addAll(dividers);
     for(Row r:page)inserted.add(r.id);
     restoreScroll=y;layoutMore();
     if(dirty)reload(seed);
    });
   });
   return true;
  }
  int restoreScroll;
  void previousBatch(){
   int target=previousY();
   if(target>0)scrollTo(0,target);
   updatePrevious();
  }
  protected void onLayout(boolean changed,int left,int top,int right,int bottom){
   super.onLayout(changed,left,top,right,bottom);
   if(restoreScroll>0&&!bounds.isEmpty()&&canvas.getHeight()>getHeight()){
    int y=restoreScroll;restoreScroll=0;scrollTo(0,y);
   }
   updatePrevious();
  }
  void prepend(long next){
   if(wall!=this||adding)return;
   if(rows.isEmpty()){reload(next);return;}
   if(rows.size()>=1200){toast("当前列表已满，请在底部继续浏览");return;}
   adding=true;generation++;request(true,next);
  }
  void reload(long next){
   if(wall!=this)return;
   if(adding||restoringOrder){dirty=true;return;}
   requestedSeed=next;generation++;request(true,next);
  }
  void load(){
   if(loading||end||more||wall!=this)return;
   request(false,seed);
  }
  boolean same(Row l,Row r){
   return l.id==r.id&&l.mtime==r.mtime&&l.liked==r.liked&&l.saved==r.saved&&
    Objects.equals(l.doc,r.doc)&&Objects.equals(l.path,r.path)&&Objects.equals(l.folder,r.folder)&&
    Objects.equals(l.title,r.title)&&Objects.equals(l.cover,r.cover)&&Objects.equals(l.excerpt,r.excerpt)&&
    Objects.equals(l.summary,r.summary);
  }
  int initialRemaining;
  int batchSize(float screens){
   int viewport=getHeight()>0?getHeight():getResources().getDisplayMetrics().heightPixels-dp(156);
   int n=Math.min(24,bounds.size()),total=0;
   for(int i=0;i<n;i++)total+=bounds.get(i).height()+dp(8);
   int w=card>0?card:(getResources().getDisplayMetrics().widthPixels-dp(28))/2;
   float mean=n>0?total/(float)n:w*1.1f+footerHeight+dp(8);
   return Math.max(12,Math.min(32,Math.round(2*screens*viewport/Math.max(1,mean))));
  }
  // Each separator resets both columns. The old suffix can therefore move as a unit.
  void insertHead(int prefix,List<Row> part){
   int oldSize=rows.size();
   if(prefix==0)boundaries.add(rows.get(0).id);
   for(Row r:part)inserted.add(r.id);
   rows.addAll(prefix,part);
   if(rows.size()>=1200&&!end)more=true;
   if(card<=0||bounds.size()!=oldSize||prefix>0&&marks.isEmpty()){redraw();return;}
   int start=prefix==0?dp(6):((FrameLayout.LayoutParams)marks.get(0).getLayoutParams()).topMargin+dp(36);
   int left=heights[0],right=heights[1];
   Iterator<Map.Entry<Integer,View>> it=visible.entrySet().iterator();
   while(it.hasNext()){
    Map.Entry<Integer,View> e=it.next();
    if(e.getKey()>=prefix){canvas.removeView(e.getValue());it.remove();}
   }
   heights[0]=heights[1]=dp(6);
   for(int i=0;i<prefix;i++){
    Rect r=bounds.get(i);heights[r.left==dp(10)?0:1]=r.bottom+dp(8);
   }
   for(int i=prefix;i<prefix+part.size();i++)place(i);
   int top=Math.max(heights[0],heights[1]),delta=top+dp(36)-start;
   for(int i=prefix+part.size();i<bounds.size();i++)bounds.get(i).offset(0,delta);
   for(TextView mark:marks){
    FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)mark.getLayoutParams();
    lp.topMargin+=delta;mark.setLayoutParams(lp);
   }
   if(prefix==0)divider(top,0);
   heights[0]=left+delta;heights[1]=right+delta;
   finishLayout();
  }
  void showBatch(List<Row> head,List<Row> rest,int ticket,boolean complete){
   if(wall!=this||generation!=ticket)return;
   boolean started=!rows.isEmpty()&&rows.get(0)==head.get(0);
   if(!started){
    if(screen!=1||touching||getScrollY()!=0){
     if(complete){loading=adding=false;dirty=true;finishPull();}
     return;
    }
    insertHead(0,head);finishPull();
   }
   if(!complete)return;
   // Do not move a previous batch that the reader already reached.
   int edge=Integer.MAX_VALUE;
   if(started&&bounds.size()>=head.size()){
    int[] ends={0,0};
    for(int i=0;i<head.size();i++){
     Rect rect=bounds.get(i);ends[rect.left==dp(10)?0:1]=rect.bottom+dp(8);
    }
    edge=Math.min(ends[0],ends[1]);
   }
   if(!rest.isEmpty()&&(getScrollY()==0||edge>=getScrollY()+getHeight())){
    insertHead(head.size(),rest);
   }
   loading=adding=false;finishPull();remember();
   if(dirty&&screen==1&&!touching&&getScrollY()==0)reload(seed);
  }
  // Keep the original bottom cursor. Each new block has its own cover seed.
  void mergeHead(long next,int ticket,boolean byTag,String base,String[] args,String cursor,boolean manual){
   ArrayList<Row> old=new ArrayList<>(rows);
   boolean validate=dirty||!manual||imageVersion!=s.imageRevision;
   int take=Math.min(discovery?batchSize(4.5f):8,1200-old.size());
   boolean stage=discovery&&!validate&&card>0&&getHeight()>0&&4*(card*9/10+footerHeight+dp(8))>getHeight();
   dirty=false;
   io.execute(()->{
    StringBuilder ids=new StringBuilder();
    for(Row r:old){if(ids.length()!=0)ids.append(',');ids.append(r.id);}
    Map<Long,Row> available=new HashMap<>();
    if(validate)for(Row r:s.page(byTag,base+" AND "+cursor+" IN ("+ids+")",args))available.put(r.id,r);
    if(validate)s.loadCovers(available.values());
    ArrayList<Row> fresh=new ArrayList<>();
    if(manual){
     if(discovery&&interests.enabled())fresh.addAll(interests.draw(next,take,ids.toString(),new Random(next)));
     else{
     String clause=base+" AND "+cursor+" NOT IN ("+ids+") AND "+cursor;
     fresh.addAll(s.page(byTag,clause+">"+next+" ORDER BY "+cursor+" LIMIT "+take,args));
     if(fresh.size()<take)fresh.addAll(s.page(byTag,clause+"<="+next+" ORDER BY "+cursor+" LIMIT "+(take-fresh.size()),args));
     }
     if(!validate&&!fresh.isEmpty()){
      int split=stage?Math.min(8,fresh.size()):fresh.size();
      List<Row> head=fresh.subList(0,split),rest=fresh.subList(split,fresh.size());
      covers.prepare(s,excerpts,head,next,discovery);
      if(!rest.isEmpty()){
       runOnUiThread(()->showBatch(head,rest,ticket,false));
       covers.prepare(s,excerpts,rest,next,discovery);
      }
      runOnUiThread(()->showBatch(head,rest,ticket,true));
      return;
     }
     covers.prepare(s,excerpts,fresh,next,discovery);
    }
    runOnUiThread(()->{
     if(wall!=this||ticket!=generation)return;
     loading=adding=false;finishPull();
     if(screen!=1||touching||getScrollY()!=0){dirty=true;return;}
     boolean modified=false,mark=false;
     ArrayList<Row> tail=new ArrayList<>();
     HashSet<Long> nextMarks=new HashSet<>();
     for(Row r:old){
      mark|=boundaries.contains(r.id);
      if(validate){
       Row current=available.get(r.id);
       if(current==null){modified=true;inserted.remove(r.id);continue;}
       if(current.mtime!=r.mtime||!Objects.equals(current.path,r.path)||!Objects.equals(current.samples,r.samples)||!Objects.equals(current.cover,r.cover)||!Objects.equals(current.title,r.title)){
        if(current.lockedStyle==null){current.coverSeed=r.coverSeed;current.excerpt=Style.choose(current.samples,current.cardTitle(),current.coverSeed);}r=current;modified=true;
       }
      }
      if(mark&&!tail.isEmpty())nextMarks.add(r.id);
      mark=false;tail.add(r);
     }
     if(manual&&fresh.isEmpty())toast("这里的笔记都刷过啦");
     if(!modified&&imageVersion==s.imageRevision&&!fresh.isEmpty()){
      insertHead(0,fresh);remember();
     }else if(modified||imageVersion!=s.imageRevision){
      if(!fresh.isEmpty()&&!tail.isEmpty())nextMarks.add(tail.get(0).id);
      for(Row r:fresh)inserted.add(r.id);
      boundaries.clear();boundaries.addAll(nextMarks);
      rows.clear();rows.addAll(fresh);rows.addAll(tail);
      imageVersion=s.imageRevision;
      if(rows.size()>=1200&&!end)more=true;
      remember();redraw();
     }
     if(dirty)reload(seed);
    });
   });
  }
  void request(boolean replace,long next){
   loading=true;int ticket=generation;
   boolean wrapped=!replace&&wrap;
   long after=replace?(mode==1||mode==3&&!topicRecent?next:0):this.after;
   ExcerptPicker picker=replace?new ExcerptPicker():excerpts;
   long pictureRevision=s.imageRevision;
   String where="1";ArrayList<String> args=new ArrayList<>();
   String scope=mode==3&&topicFolder?topic:folder;
   if(scope.equals("/"))where+=" AND instr(path,'/')=0";
   else if(mode==3&&topicFolder&&!topicBranch){where+=" AND folder=?";args.add(scope);}
   else if(!scope.isEmpty()){where+=" AND "+Store.DIR_MATCH;args.add(scope);args.add(scope);}
   boolean byTag=mode==3&&!topicFolder&&!topicBranch;
   if(mode==3&&!topicFolder&&topicBranch){where+=" AND "+Store.TAG_TREE;Collections.addAll(args,topic,topic,topic);}
   if(byTag){where+=" AND t.tag=?";args.add(topic);}
   if(!search.isEmpty()){where+=" AND "+Store.QUICK;Collections.addAll(args,search,search,search,search.toLowerCase(Locale.ROOT),search);}
   if(mode==0)where+=" AND (id IN ("+Store.FOLLOWED_IDS+") OR id IN (SELECT note FROM ("+Store.FOLLOW_TAGS+")))";
   if(mode==4)where+=" AND "+Store.BOOKS;
   if(mode==7)where+=" AND saved>0";
   if(mode==2)where+=" AND review>0";
   if(mode==6)where+=" AND liked=1";
   int tab=mode==2?8:mode==0?2:mode==3?(topicRecent?2:1):mode;boolean shuffle=tab<2;
   String col=tab==2?"mtime":tab==7?"saved":tab==8?"review":"id";
   boolean asc=tab==6;
   String cursor=byTag?"t.note":"id";
   if(shuffle&&(adding||replace&&next==seed&&!inserted.isEmpty())){
    mergeHead(next,ticket,byTag,where,args.toArray(new String[0]),cursor,adding);return;
   }
   if(!replace&&shuffle&&!inserted.isEmpty())where+=" AND "+cursor+" NOT IN ("+TextUtils.join(",",inserted)+")";
   String base=where;
   if(shuffle)where+=" AND "+cursor+">"+after+" AND "+cursor+"<="+(wrapped?next:Long.MAX_VALUE)+" ORDER BY "+cursor;
   else{
    String op=asc?">":"<",order=asc?" ASC":" DESC";
    if(tab==6||tab==4){if(after!=0)where+=" AND id>"+after;where+=" ORDER BY id";}
    else {if(after!=0)where+=" AND ("+col+",id)"+op+"("+sort+","+after+")";
    where+=" ORDER BY "+col+order+",id"+order;}
   }
   boolean opening=shuffle&&!replace&&rows.isEmpty()&&!wrap&&!more;
   int take=opening?8:!replace&&initialRemaining>0?initialRemaining:24;
   initialRemaining=0;
   String query=where+" LIMIT "+take;
   boolean continueDraw=weighted&&!replace;
   boolean consider=discovery&&(continueDraw||!"{}".equals(s.settings.getString(Interests.key(s),"{}")));
   ArrayList<Long> seen=new ArrayList<>();
   if(consider&&!replace)for(Row r:rows)seen.add(r.id);
   io.execute(()->{
    if(generation!=ticket)return;
    String[] params=args.toArray(new String[0]);
    boolean draw=consider&&(interests.enabled()||continueDraw);
    long start=seen.isEmpty()?next:new Random().nextLong()&0x3fffffffffffffffL;
    List<Row> page=draw?interests.draw(start,take,TextUtils.join(",",seen),new Random(start)):s.page(byTag,query,params);
    boolean cross=!draw&&shuffle&&!wrapped&&page.size()<take;
    if(cross)page.addAll(s.page(byTag,base+" AND "+cursor+">0 AND "+cursor+"<="+next+" ORDER BY "+cursor+" LIMIT "+(take-page.size()),params));
    if(generation!=ticket)return;
    covers.prepare(s,picker,page,next,discovery&&(!replace||next!=seed));
    runOnUiThread(()->{
     if(wall!=this||generation!=ticket)return;
     loading=false;finishPull();
     if(replace){
      if(screen!=1||getScrollY()!=0||touching){dirty=true;return;}
      dirty=false;
      boolean identical=next==seed&&imageVersion==pictureRevision&&rows.size()==page.size()&&page.size()<take;
      for(int i=0;identical&&i<page.size();i++)identical=same(rows.get(i),page.get(i));
      if(identical){footer();return;}
      Map<Long,View> keep=new HashMap<>();
      if(seed==next)for(Map.Entry<Integer,View> e:visible.entrySet()){
       Row old=rows.get(e.getKey());
       if(old.cover==null||imageVersion==pictureRevision)keep.put(old.id,e.getValue());
      }
      Map<Integer,View> retained=new HashMap<>();
      for(int i=0;i<page.size();i++){
       Row r=page.get(i);View v=keep.get(r.id);if(v==null)continue;
       Row old=(Row)v.getTag();
       if(old!=null&&same(old,r)){page.set(i,old);retained.put(i,v);}
      }
      HashSet<View> retainedViews=new HashSet<>(retained.values());
      for(View v:visible.values())if(!retainedViews.contains(v))canvas.removeView(v);
      boundaries.clear();inserted.clear();clearMarks();visible=retained;rows.clear();bounds.clear();heights=new int[]{dp(6),dp(6)};
      seed=pivot=next;imageVersion=pictureRevision;excerpts=picker;more=false;
     }
     weighted=draw;rows.addAll(page);wrap=wrapped||cross;end=page.size()<take;
     if(rows.size()>=1200&&!end)more=true;
     if(!page.isEmpty()){Row r=page.get(page.size()-1);this.after=r.id;sort=tab==2?r.mtime:tab==7?r.savedTime:tab==8?r.reviewTime:r.id;}
     remember();layoutMore();
     if(discovery&&opening&&!end&&!loading){
      initialRemaining=batchSize(4f)-page.size();load();
     }
     if(dirty&&!replace&&discovery&&screen==1&&!touching&&getScrollY()==0)reload(seed);
    });
   });
  }
 }
 View heart(Row r){return heart(r,null);}
 View heart(Row r,Runnable changed){
  Store s=store;View owner=root;View h=ux.icon("heart",BLACK,"喜欢",null);
  Runnable paint=()->{h.setSelected(r.liked);h.setContentDescription(r.liked?"已喜欢，点击取消":"喜欢");h.invalidate();};
  paint.run();
  h.setOnClickListener(v->{
   boolean next=!r.liked;r.liked=next;paint.run();v.setEnabled(false);
   io.execute(()->{
    try{s.db.execSQL("UPDATE item SET liked=? WHERE id=?",new Object[]{next?1:0,r.id});}
    catch(RuntimeException e){runOnUiThread(()->{r.liked=!next;paint.run();v.setEnabled(true);toast("更新失败，请重试");});return;}
    runOnUiThread(()->{v.setEnabled(true);if(changed!=null&&root==owner&&store==s)changed.run();});
   });
  });return h;
 }
 int[] colors={0xfffff1d8,0xffe1efff,0xffe7f2e7,0xffffe8eb,0xffeee8ff,0xfff6f0e5};
 int measuredTitleHeight;
 int titleHeight(){
  if(measuredTitleHeight==0){
   TextView probe=txt("标题Aa🌿\n笔记Aa🌿",15,BLACK,true);
   probe.measure(0,0);
   measuredTitleHeight=Math.max(dp(46),probe.getMeasuredHeight()+dp(8));
  }
  return measuredTitleHeight;
 }
 LinearLayout tile(Row r,int height){return tile(r,height,null);}
 LinearLayout tile(Row r,int height,Runnable filing){
  LinearLayout b=box(true);b.setBackground(bg(WHITE,16));b.setClipToOutline(true);b.setElevation(dp(1));
  b.setOnClickListener(v->detail(r));
  FrameLayout top=new FrameLayout(this);
  top.addView(covers.card(r));
  if(r.cover==null)b.setOnLongClickListener(v->{covers.editNote(r);return true;});
  if(r.cover!=null)top.addView(photo(r,r.cover,540));
  b.addView(top,new LinearLayout.LayoutParams(MATCH_PARENT,height));
  TextView title=txt(r.cardTitle(),15,BLACK,true);title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);title.setPadding(dp(9),0,dp(9),0);
  b.addView(title,new LinearLayout.LayoutParams(MATCH_PARENT,titleHeight()));
  LinearLayout by=box(false);by.setPadding(dp(10),0,0,0);
  String f=r.folder.substring(r.folder.lastIndexOf('/')+1);if(f.isEmpty())f="根目录";
  TextView avatar=txt(Notes.cut(f,1),11,0xff292932,true);avatar.setBackground(bg(colors[Math.floorMod(f.hashCode(),6)],20));
  if(filing==null)add(by,getResources().getConfiguration().fontScale>1.25f?fitLabel(avatar,11):avatar,21,21,0);
  TextView who=txt(f,12,GRAY,false);who.setPadding(dp(5),0,0,0);who.setSingleLine();who.setEllipsize(TextUtils.TruncateAt.END);who.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  if(getResources().getConfiguration().fontScale>1.25f)fitLabel(who,12);
  add(by,who,0,40,1);
  if(filing!=null)add(by,ux.icon("more",GRAY,"调整收藏分组",filing),44,48,0);
  add(by,heart(r),filing!=null?44:48,48,0);add(b,by,MATCH_PARENT,48,0);return b;
 }
 ImageView photo(Row r,String path,int limit){return photo(r.dir(),path,limit);}
 final LruCache<List<Object>,String> aliases=new LruCache<>(256);
 List<Object> alias(Store s,String directory,String path,int limit){return Arrays.asList(s.tree,s.imageRevision,directory,path,limit);}
 final LruCache<String,android.util.Size> dimensions=new LruCache<>(256);
 android.util.Size bounds(Store s,String[] entry)throws IOException{
  String key=s.tree+"|"+entry[0]+"|"+entry[1];
  android.util.Size size=dimensions.get(key);
  if(size!=null)return size;
  BitmapFactory.Options op=new BitmapFactory.Options();op.inJustDecodeBounds=true;
  try(InputStream in=s.cr.openInputStream(s.uri(entry[0]))){BitmapFactory.decodeStream(in,null,op);}
  if(op.outWidth<=0||op.outHeight<=0)return null;
  size=new android.util.Size(op.outWidth,op.outHeight);dimensions.put(key,size);return size;
 }
 // Shared only by image workers. Bound lock storage independently of vault size.
 final Object[] decodeLocks=new Object[32];
 {Arrays.setAll(decodeLocks,i->new Object());}
 Bitmap localImage(Store s,String directory,String path,int limit)throws IOException{
  List<Object> lookup=alias(s,directory,path,limit);
  String known=aliases.get(lookup);
  if(known!=null){Bitmap hit=cache.get(known);if(hit!=null)return hit;}
  String[] entry=s.image(directory,path);if(entry==null)return null;
  String id=s.tree+"|"+entry[0]+"|"+entry[1]+"|"+limit;
  aliases.put(lookup,id);
  synchronized(decodeLocks[id.hashCode()&(decodeLocks.length-1)]){
   Bitmap hit=cache.get(id);
   return hit!=null?hit:decodeLocal(s,entry,limit,id);
  }
 }
 Bitmap decodeLocal(Store s,String[] entry,int limit,String id)throws IOException{
  Bitmap bmp;
  android.util.Size size=bounds(s,entry);if(size==null)return null;
  Uri u=s.uri(entry[0]);BitmapFactory.Options op=new BitmapFactory.Options();op.inSampleSize=1;
  while(Math.max(size.getWidth(),size.getHeight())/op.inSampleSize>limit*1.25)op.inSampleSize*=2;
  try(InputStream in=s.cr.openInputStream(u)){bmp=BitmapFactory.decodeStream(in,null,op);}
  if(bmp!=null&&store==s&&bmp.getAllocationByteCount()<=cache.maxSize()/2)cache.put(id,bmp);
  return bmp;
 }
 final Set<Runnable> waitingImages=new HashSet<>();
 void retryImages(){
  ArrayList<Runnable> requests=new ArrayList<>(waitingImages);
  waitingImages.clear();for(Runnable task:requests)task.run();
 }
 ImageView photo(String directory,String path,int limit){
  ImageView view=new ImageView(this);view.setScaleType(ImageView.ScaleType.CENTER_CROP);Store s=store;
  class Request implements View.OnAttachStateChangeListener,Runnable{
   volatile boolean off;
   volatile int serial;
   public void onViewDetachedFromWindow(View v){off=true;serial++;waitingImages.remove(this);}
   public void onViewAttachedToWindow(View v){off=false;run();}
   public void run(){
    if(off||s!=store||view.getDrawable()!=null)return;
    String key=aliases.get(alias(s,directory,path,limit));
    Bitmap hit=key==null?null:cache.get(key);
    if(hit!=null){view.setBackgroundColor(WHITE);view.setImageBitmap(hit);return;}
    if(!active){waitingImages.add(this);return;}
    boolean duringScan=scanning;int ticket=++serial;
    images.execute(()->{
     if(off||serial!=ticket||store!=s)return;
     Bitmap loaded=null;
     try{loaded=localImage(s,directory,path,limit);}catch(Exception ignored){}
     Bitmap out=loaded;
     runOnUiThread(()->{
      if(off||serial!=ticket||store!=s)return;
      if(out!=null){view.setBackgroundColor(WHITE);view.setImageBitmap(out);}
      else if(scanning)waitingImages.add(this);
      else if(duringScan)run();
      else if(limit>=900)view.setContentDescription("未找到本地附件 "+path);
     });
    });
   }
  }
  view.addOnAttachStateChangeListener(new Request());return view;
 }
 void injectPicture(android.webkit.WebView web,Store s,Row row,List<String> paths,int idx){
  if(web!=reader||s!=store)return;
  if(idx>=paths.size()){attachmentsReady=true;restorePosition(web,0);return;}
  if(!active){waitingImages.add(()->injectPicture(web,s,row,paths,idx));return;}
  boolean duringScan=scanning;
  images.execute(()->{
   String data="";
   try{
    Bitmap bitmap=localImage(s,row.dir(),paths.get(idx),960);
    if(bitmap!=null){
     ByteArrayOutputStream bytes=new ByteArrayOutputStream();
     bitmap.compress(Bitmap.CompressFormat.WEBP,86,bytes);
     data=android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP);
    }
   }catch(Exception ignored){}
   String payload=data;
   runOnUiThread(()->{
    if(web!=reader||s!=store)return;
    if(payload.isEmpty()&&scanning){waitingImages.add(()->injectPicture(web,s,row,paths,idx));return;}
    if(payload.isEmpty()&&duringScan){injectPicture(web,s,row,paths,idx);return;}
    web.evaluateJavascript("attachmentReady("+idx+",'"+payload+"')",ok->{
     if(web==reader){web.requestLayout();injectPicture(web,s,row,paths,idx+1);}
    });
   });
  });
 }
 // WebView reports both text and blank areas as UNKNOWN. Probe only a
 // stationary touch, so ordinary taps and scrolling never require a DOM walk.
 class ReaderPress implements View.OnTouchListener,View.OnLongClickListener {
  final Row row;final View page=root;
  final int slop=ViewConfiguration.get(Main.this).getScaledTouchSlop();
  float x,y;int token;boolean blank,held,handled;
  ReaderPress(Row row,View v){this.row=row;v.setOnTouchListener(this);v.setOnLongClickListener(this);}
  boolean nativeBlank(float x,float y){return false;}
  final Runnable probe=()->{
   android.webkit.WebView w=reader;
   if(!held||w==null||page!=root||!w.isShown())return;
   int ticket=token;
   w.evaluateJavascript("window.readerBlank && readerBlank("+x+","+y+")",result->{
    if(held&&ticket==token&&reader==w)blank="true".equals(result);
   });
  };
  final Runnable trigger=()->{
   if(reader!=null&&held&&blank&&!handled&&page==root&&reader.isShown())reader.performLongClick();
  };
  void cancel(View v){
   held=blank=handled=false;token++;v.removeCallbacks(probe);v.removeCallbacks(trigger);
  }
  public boolean onTouch(View v,MotionEvent e){
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:
     cancel(v);held=true;x=e.getX();y=e.getY();
     if(v==reader){
      int delay=ViewConfiguration.getLongPressTimeout();
      v.postDelayed(probe,Math.min(150,delay/2));v.postDelayed(trigger,delay);
     }else if(v==plainReader){
      TextView t=(TextView)v;Layout l=t.getLayout();
      if(l!=null&&!t.hasSelection()){
       int line=l.getLineForVertical((int)y-t.getTotalPaddingTop()+t.getScrollY());
       float u=x-t.getTotalPaddingLeft()+t.getScrollX();
       blank=u<l.getLineLeft(line)-dp(4)||u>l.getLineRight(line)+dp(4);
      }
     }else blank=nativeBlank(x,y);
     break;
    case MotionEvent.ACTION_MOVE:
     if(Math.abs(x-e.getX())>slop||Math.abs(y-e.getY())>slop)cancel(v);
     break;
    default:cancel(v);
   }
   return false;
  }
  public boolean onLongClick(View v){
   if(!held||!blank||page!=root||!active||screen!=2||!v.isShown()||!v.hasWindowFocus())return false;
   if(v!=reader&&v!=plainReader&&!nativeBlank(x,y))return false;
   if(!handled){handled=true;ux.editOriginal(row);}
   return true;
  }
 }
 void openOriginal(Row row){
  if(!external()){blocked();return;}
  try{startActivity(originalIntent(row.path));if(store!=null){store.openedInObsidian(row);if(store.handoff!=null)quickReturn=true;}}
  catch(ActivityNotFoundException|SecurityException e){toast("无法打开，请确认已安装并启用 Obsidian");}
 }
 Intent originalIntent(String path){
  String vault=targetVault();
  Uri link=new Uri.Builder().scheme("obsidian").authority("open")
    .appendQueryParameter("vault",vault).appendQueryParameter("file",path).build();
  return new Intent(Intent.ACTION_VIEW,link).setPackage("md.obsidian");
 }
 ImageButton originalButton(Row row){
  ImageButton open=new ImageButton(this);
  open.setBackgroundColor(Color.TRANSPARENT);open.setScaleType(ImageView.ScaleType.FIT_CENTER);
  int inset=dp(8);open.setPadding(inset,inset,inset,inset);
  open.setImageDrawable(new Glyph("link",RED,dark));
  open.setContentDescription("在 Obsidian 中打开原笔记");
  open.setTooltipText("在 Obsidian 中打开");
  open.setOnClickListener(v->openOriginal(row));
  return open;
 }
 class Gallery extends HorizontalScrollView {
  final LinearLayout strip=box(false);
  final Row note;final List<String> paths;final double ratio;
  int width,page,startPage,axis;
  float downX,downY;
  final TextView counter=txt("",13,GRAY,false);
  final Paint dots=new Paint(Paint.ANTI_ALIAS_FLAG);
  final View rail=new View(Main.this){
   protected void onDraw(Canvas c){
    float progress=width==0?0:getScrollXForGallery()/(float)width;
    int n=paths.size();float gap=Math.min(dp(13),getWidth()/(float)(n+1));
    float l=(getWidth()-(n-1)*gap)/2,y=getHeight()/2f;
    dots.setColor(soft);
    if(n>9)c.drawRoundRect(l,y-dp(2),getWidth()-l,y+dp(2),dp(2),dp(2),dots);
    else for(int i=0;i<n;i++)c.drawCircle(l+i*gap,y,dp(3),dots);
    dots.setColor(RED);float x=l+gap*progress;
    c.drawRoundRect(x-dp(6),y-dp(3),x+dp(6),y+dp(3),dp(3),dp(3),dots);
   }
   public boolean onTouchEvent(MotionEvent e){
    int n=paths.size();float gap=Math.min(dp(13),getWidth()/(float)(n+1));
    if(e.getActionMasked()==MotionEvent.ACTION_UP)go(Math.round((e.getX()-getWidth()/2f)/gap+(n-1)*.5f));
    return true;
   }
  };
  int getScrollXForGallery(){return getScrollX();}
  void go(int n){
   int i=Math.max(0,Math.min(paths.size()-1,n));
   smoothScrollTo(width*i,0);
  }
  View controls(){
   LinearLayout row=box(false);
   add(row,ux.icon("back",GRAY,"上一张",()->go(page-1)),48,48,0);
   add(row,rail,0,48,1);add(row,counter,68,48,0);
   add(row,ux.icon("arrow",GRAY,"下一张",()->go(page+1)),48,48,0);
   counter.setTypeface(latin);updateCounter();return row;
  }
  void updateCounter(){
   counter.setText((page+1)+" / "+paths.size());
   counter.setContentDescription("第 "+(page+1)+" 张，共 "+paths.size()+" 张");
   if(counter.getParent() instanceof LinearLayout){
    LinearLayout group=(LinearLayout)counter.getParent();
    for(int i:new int[]{0,3}){
     boolean ok=i==0?page>0:page<paths.size()-1;
     group.getChildAt(i).setEnabled(ok);group.getChildAt(i).setAlpha(ok?1f:.3f);
    }
   }
  }
  public boolean dispatchTouchEvent(MotionEvent e){
   if(paths.size()<2)return false;
   int action=e.getActionMasked();
   if(action==MotionEvent.ACTION_DOWN){
    downX=e.getX();downY=e.getY();axis=0;startPage=page;releaseSpeed=0;
    getParent().requestDisallowInterceptTouchEvent(true);
   }else if(action==MotionEvent.ACTION_MOVE&&axis==0){
    float dx=Math.abs(e.getX()-downX),dy=Math.abs(e.getY()-downY);
    if(Math.max(dx,dy)>ViewConfiguration.get(Main.this).getScaledTouchSlop()){
     axis=dx>dy?1:2;
     if(axis==2)getParent().requestDisallowInterceptTouchEvent(false);
    }
   }
   if(axis==2&&action==MotionEvent.ACTION_MOVE)return true;
   boolean handled=super.dispatchTouchEvent(e);
   if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
    getParent().requestDisallowInterceptTouchEvent(false);
    float delta=downX-e.getX();
    if(action==MotionEvent.ACTION_CANCEL||axis!=1)go(page);
    else if(Math.abs(delta)>width*.22f)go(startPage+(delta>0?1:-1));
    else if(Math.abs(releaseSpeed)>dp(450))go(startPage+(releaseSpeed>0?1:-1));
    else go(page);
   }
   return handled;
  }
  int releaseSpeed;
  @Override public void fling(int velocity){releaseSpeed=velocity;}
  Gallery(Row row,List<String> valid,double tallest){
   super(Main.this);note=row;paths=valid;ratio=tallest;
   setHorizontalScrollBarEnabled(false);
   addView(strip,new FrameLayout.LayoutParams(WRAP_CONTENT,MATCH_PARENT));
   for(String path:paths)strip.addView(new FrameLayout(Main.this),new LinearLayout.LayoutParams(1,MATCH_PARENT));
   fill(0);
  }
  protected void onMeasure(int ws,int hs){
   int w=MeasureSpec.getSize(ws);
   if(w!=width){
    int current=page;
    width=w;
    if(current>0)post(()->{if(width==w)scrollTo(width*current,0);});
    for(int i=0;i<paths.size();i++)strip.getChildAt(i).getLayoutParams().width=w;
    strip.forceLayout();
   }
   int h=Math.max(1,(int)Math.round(w*ratio));
   super.onMeasure(ws,MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));
  }
  protected void onScrollChanged(int x,int y,int oldX,int oldY){
   super.onScrollChanged(x,y,oldX,oldY);
   rail.invalidate();
   if(width>0){
    int next=Math.max(0,Math.min(paths.size()-1,Math.round(x/(float)width)));
    if(page!=next){page=next;fill(page);updateCounter();}
   }
  }
  void fill(int center){
   for(int i=0;i<paths.size();i++){
    FrameLayout frame=(FrameLayout)strip.getChildAt(i);
    if(Math.abs(i-center)>1)frame.removeAllViews();
    else if(frame.getChildCount()==0){
     ImageView view=photo(note,paths.get(i),960);view.setContentDescription("笔记图片 "+(i+1)+" / "+paths.size());view.setScaleType(ImageView.ScaleType.FIT_CENTER);
     frame.addView(view,new FrameLayout.LayoutParams(MATCH_PARENT,MATCH_PARENT));
    }
   }
  }
 }
 void gallery(LinearLayout owner,LinearLayout slot,Store s,Row note,List<String> paths){
  if(root!=owner||store!=s)return;
  boolean duringScan=scanning;
  images.execute(()->{
   ArrayList<String> valid=new ArrayList<>();double max=0;
   for(String path:paths){
    if(!active){runOnUiThread(()->{if(active)gallery(owner,slot,s,note,paths);else waitingImages.add(()->gallery(owner,slot,s,note,paths));});return;}
    try{
     String[] entry=s.image(note.dir(),path);if(entry==null)continue;
     android.util.Size size=bounds(s,entry);if(size==null)continue;
     valid.add(path);max=Math.max(max,size.getHeight()/(double)size.getWidth());
    }catch(Exception ignored){}
   }
   double ratio=max;
   runOnUiThread(()->{
    if(root!=owner||store!=s)return;
    if(valid.size()<paths.size()){
     if(scanning)waitingImages.add(()->gallery(owner,slot,s,note,paths));
     else if(duringScan){gallery(owner,slot,s,note,paths);return;}
    }
    Gallery old=slot.getChildCount()>0?(Gallery)slot.getChildAt(0):null;
    String last=old==null?null:old.paths.get(old.page);
    slot.removeAllViews();
    if(valid.isEmpty())return;
    Gallery gallery=new Gallery(note,valid,ratio);
    add(slot,gallery,MATCH_PARENT,WRAP_CONTENT,0);
    if(valid.size()>1)add(slot,gallery.controls(),MATCH_PARENT,48,0);
    int target=valid.indexOf(last);
    if(target>0)gallery.post(()->gallery.scrollTo(target*gallery.width,0));
   });
  });
 }
 void openPhoto(Row row,String path){
  Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar_Fullscreen);
  FrameLayout stage=new FrameLayout(this);stage.setBackgroundColor(Color.BLACK);
  ImageView photo=photo(row,path,2048);photo.setScaleType(ImageView.ScaleType.FIT_CENTER);
  photo.setContentDescription("双击或双指缩放图片");
  stage.addView(photo,MATCH_PARENT,MATCH_PARENT);
  class Zoom extends GestureDetector.SimpleOnGestureListener{
   float factor=1,x,y;
   void set(float f,float fx,float fy){
    float next=Math.min(5,Math.max(1,f)),ratio=next/factor;
    float dx=fx-photo.getWidth()/2f,dy=fy-photo.getHeight()/2f;
    x=dx+(x-dx)*ratio;y=dy+(y-dy)*ratio;
    factor=next;photo.setScaleX(next);photo.setScaleY(next);move(0,0);
   }
   void move(float dx,float dy){
    float mx=photo.getWidth()*(factor-1)/2,my=photo.getHeight()*(factor-1)/2;
    x=Math.max(-mx,Math.min(mx,x+dx));y=Math.max(-my,Math.min(my,y+dy));
    photo.setTranslationX(x);photo.setTranslationY(y);
   }
   public boolean onDown(MotionEvent e){return true;}
   public boolean onDoubleTap(MotionEvent e){set(factor>1?1:2.5f,e.getX(),e.getY());return true;}
   public boolean onScroll(MotionEvent down,MotionEvent now,float dx,float dy){
    if(now.getPointerCount()==1)move(-dx,-dy);return true;
   }
  }
  Zoom zoom=new Zoom();GestureDetector gestures=new GestureDetector(this,zoom);
  ScaleGestureDetector scale=new ScaleGestureDetector(this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
   public boolean onScale(ScaleGestureDetector g){zoom.set(zoom.factor*g.getScaleFactor(),g.getFocusX(),g.getFocusY());return true;}
  });
  scale.setQuickScaleEnabled(false);
  stage.setOnTouchListener((v,e)->{scale.onTouchEvent(e);gestures.onTouchEvent(e);return true;});
  View close=ux.icon("close",Color.WHITE,"关闭图片",d::dismiss);
  close.setBackground(bg(0x88000000,24));
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END);
  lp.topMargin=lp.rightMargin=dp(12);stage.addView(close,lp);
  d.setContentView(stage);d.show();
 }
 void detail(Row r){detail(r,0);}
 void detail(Row r,long focus){
  ux.entering();
  Store s=store;
  if(history.size()>=24)history.removeFirst();history.addLast(r);
  LinearLayout b=box(true),bar=box(false);
  add(bar,ux.icon("back",BLACK,"返回",this::onBackPressed),48,52,0);
  String directory=r.dir().isEmpty()?"/":r.dir();
  String leaf=directory.equals("/")?"根目录":directory.substring(directory.lastIndexOf('/')+1);
  String filename=Notes.title(null,r.path);
  LinearLayout identity=box(true);identity.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=txt(filename,16,BLACK,true),folder=txt(leaf,12,GRAY,false);
  for(TextView line:new TextView[]{title,folder}){
   line.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);line.setSingleLine();line.setEllipsize(TextUtils.TruncateAt.END);
  }
  ux.inline(folder,"folder",14);
  add(identity,title,MATCH_PARENT,WRAP_CONTENT,0);
  add(identity,folder,MATCH_PARENT,WRAP_CONTENT,0);
  NoteInfo info=new NoteInfo(ux,filename,r.path);
  identity.setContentDescription(filename+"，"+ux.folderName(directory)+"，查看笔记信息和完整路径");
  identity.setOnClickListener(v->info.open());
  add(bar,identity,0,WRAP_CONTENT,1);spaceHorizontal(bar,6);
  TextView follow=action("关注",13,RED,()->{});GradientDrawable pill=bg(WHITE,20);pill.setStroke(dp(1),RED);follow.setBackground(pill);
  follow.setEnabled(false);
  io.execute(()->{
   s.readShelfNames();
   if(r.saved)r.shelf=s.groupOf(r.id);
   boolean f=s.followed(directory);
   boolean saved=!s.query("id=? AND "+Store.BOOKS,Long.toString(r.id)).isEmpty();
   runOnUiThread(()->{follow.setEnabled(true);follow.setSelected(f);follow.setText(f?"已关注":"关注");pill.setColor(f?soft:WHITE);if(saved)ux.inline(title,"book",18);});});
  follow.setOnClickListener(v->{
   boolean f=!follow.isSelected();follow.setSelected(f);follow.setText(f?"已关注":"关注");pill.setColor(f?soft:WHITE);
   io.execute(()->s.setFollow(directory,f));
   toast((f?"已关注文件夹 · ":"已取消关注 · ")+ux.folderName(directory));
  });
  follow.setContentDescription("关注文件夹 "+leaf);add(bar,follow,76,38,0);spaceHorizontal(bar,4);add(bar,ux.icon("more",BLACK,"更多操作",()->ux.more(r)),48,48,0);spaceHorizontal(bar,4);bar.setMinimumHeight(dp(54));add(b,bar,MATCH_PARENT,WRAP_CONTENT,0);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout article=box(true);article.setGravity(Gravity.TOP);scroll.addView(article);add(b,scroll,MATCH_PARENT,0,1);
  Experience.Discussion discussion=ux.new Discussion(r,b,scroll,focus);
  discussion.controls(b);show(b,2);readingScroll=scroll;restoreY=0;recoveries=0;
  add(article,txt("正在读取…",15,GRAY,false),MATCH_PARENT,100,0);
  io.execute(()->{
   String content,metadata=null;Store.LinkNote missing=null;
   try{String raw=s.raw(r.doc,131072);r.createdDate=Notes.creationDate(raw);metadata=Notes.front(raw);content=Notes.body(raw);s.trails.record(r.id);}
   catch(Exception e){missing=s.unavailable(r,e instanceof FileNotFoundException);content="文件暂不可用，以下为缓存摘要。\n\n"+r.summary;}
   Store.LinkNote lost=missing;String body=content,front=metadata;List<String> tags=s.tags(r.id);
   runOnUiThread(()->{
    if(root!=b)return;
    info.loaded(front);article.removeAllViews();
    LinearLayout inner=box(true);inner.setPadding(dp(16),dp(16),dp(16),dp(32));add(article,inner,MATCH_PARENT,WRAP_CONTENT,0);

    if(lost!=null){
     TextView link=ux.inline(action("重新链接笔记",15,RED,()->{
      if(ux.pendingClear!=null){toast("已有清除任务，请稍候");return;}
      ux.recovery=ux.new Recovery();ux.recovery.open(lost);
     }),"link",18);
     link.setBackground(bg(soft,14));add(inner,link,MATCH_PARENT,48,0);space(inner,12);
    }
    if(front!=null){
     LinearLayout prose=box(true);prose.setPadding(dp(16),dp(16),dp(16),0);
     article.addView(prose,0,new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
     inner.setPadding(dp(16),0,dp(16),dp(72));
     // Child controls and WebView get first refusal. Only unclaimed space
     // reaches the article; recheck after asynchronous layout changes.
     new ReaderPress(r,article){
      boolean nativeBlank(float x,float y){
       discussion.jump=false;
       if(article.isLayoutRequested()||inner.isLayoutRequested())return false;
       if(y<prose.getBottom())return y<prose.getPaddingTop()||x<prose.getPaddingLeft()||x>=prose.getWidth()-prose.getPaddingRight();
       float localY=y-inner.getTop(),localX=x-inner.getLeft();
       for(int i=0;i<inner.getChildCount();i++){
        View child=inner.getChildAt(i);
        if(localY<child.getTop()||localY>=child.getBottom())continue;
        float u=localX-child.getLeft();
        if(child==discussion.box)return discussion.blank(u,localY-child.getTop());
        if(child instanceof TextView){
         TextView label=(TextView)child;Layout l=label.getLayout();
         if(l==null)return false;
         int line=l.getLineForVertical((int)localY-child.getTop()-label.getTotalPaddingTop());
         return u<l.getLineLeft(line)-dp(6)||u>l.getLineRight(line)+dp(6);
        }
        return u<0||u>=child.getWidth();
       }
       return true;
      }
     };
     add(prose,richText(r,body),MATCH_PARENT,WRAP_CONTENT,0);
    }else add(inner,richText(r,body,false),MATCH_PARENT,WRAP_CONTENT,0);
    if(!tags.isEmpty()){
     HorizontalScrollView tagStrip=new HorizontalScrollView(this);LinearLayout labels=box(false);tagStrip.addView(labels);
     for(String tag:tags)add(labels,action("  #"+tag+"  ",15,RED,()->{topicSearch="";topicFeed(tag);}),WRAP_CONTENT,44,0);
     add(inner,tagStrip,MATCH_PARENT,44,0);
    }
    if(body.length()>=131072)add(inner,txt("长文仅预览前 13 万字",14,GRAY,false),MATCH_PARENT,42,0);
    if(r.mtime>0)add(inner,txt(new SimpleDateFormat("yyyy.MM.dd",Locale.ROOT).format(new Date(r.mtime)),13,GRAY,false),MATCH_PARENT,46,0);
    add(inner,discussion.box,MATCH_PARENT,WRAP_CONTENT,0);discussion.refresh();
   });
  });
 }
 void spaceHorizontal(LinearLayout b,int width){add(b,new View(this),width,1,0);}
 void jump(Row source,String link){
  Store s=store;LinearLayout origin=root;
  io.execute(()->{
   String n=link.endsWith(".md")?link:link+".md";
   String rel=Notes.resolve(source.dir(),n);
   if(rel==null)return;
   List<Row> found=s.query("path=? LIMIT 2",rel);
   if(found.isEmpty())found=s.query("path=? LIMIT 2",n);
   if(found.isEmpty())found=s.query("(title=? OR substr(path,-length(?))=?) LIMIT 2",link,"/"+n,"/"+n);
   List<Row> list=found;
   runOnUiThread(()->{if(root==origin){if(list.size()==1)detail(list.get(0));else toast(list.isEmpty()?"未找到关联笔记":"存在同名笔记，请搜索");}});
  });
 }
 ScrollView readingScroll;
 int restoreY,recoveries;
 Runnable recoverReader;
 int readingY(){return restoreY>0?restoreY:readingScroll==null?0:readingScroll.getScrollY();}
 void resumeReader(){
  if(screen!=2)return;
  android.webkit.WebView web=reader;
  if(web==null){if(recoverReader!=null)recoverReader.run();return;}
  web.onResume();web.requestLayout();web.invalidate();
  if(!attachmentsReady)return;
  web.evaluateJavascript("!!document.querySelector('main > *')",ok->{
   if(web==reader&&"false".equals(ok)&&recoverReader!=null)recoverReader.run();
  });
 }
 void restorePosition(android.webkit.WebView web,int attempt){
  if(reader!=web||restoreY<=0||readingScroll==null||attempt>40)return;
  web.evaluateJavascript("!!(document.querySelector('main[data-ready=true]') && Array.from(document.images).every(i=>i.complete))",ok->{
   if(reader!=web||readingScroll==null)return;
   if("true".equals(ok)||attempt==40)readingScroll.postDelayed(()->{
    if(web==reader&&readingScroll!=null){readingScroll.scrollTo(0,restoreY);restoreY=0;}
   },100);
   else web.postDelayed(()->restorePosition(web,attempt+1),125);
  });
 }
 android.webkit.WebView reader;
 boolean attachmentsReady;TextView plainReader;
 void closeReader(){
  plainReader=null;attachmentsReady=false;
  if(reader==null)return;
  if(reader.getParent() instanceof ViewGroup)((ViewGroup)reader.getParent()).removeView(reader);
  android.webkit.WebView old=reader;reader=null;old.stopLoading();old.destroy();
 }
 String rgb(int c){return String.format(Locale.ROOT,"#%06x",c&0xffffff);}
 View richText(Row row,String body){return richText(row,body,true);}
 View richText(Row row,String body,boolean editable){
  String source=body;
  String heading=row.cardTitle();
  String plain=body.startsWith("# "+heading+"\n")||body.equals("# "+heading)?body:heading+"\n\n"+body;
  TextView fallback=plainReader=txt(plain,readingSize,readerInk,false);fallback.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,notePixels());fallback.setBackgroundColor(readerPaper);fallback.setGravity(Gravity.START);fallback.setTextIsSelectable(true);
  FrameLayout frame=new FrameLayout(this);
  String faceKey=FontPage.reading(this);FontPage.apply(this,faceKey,fallback);
  if(editable)new ReaderPress(row,fallback);
  frame.addView(fallback,new FrameLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
  recoverReader=()->{
   if(!active||plainReader!=fallback||!(frame.getParent() instanceof ViewGroup)||recoveries>=2)return;
   recoveries++;restoreY=readingY();
   ViewGroup parent=(ViewGroup)frame.getParent();int index=parent.indexOfChild(frame);
   ViewGroup.LayoutParams lp=frame.getLayoutParams();closeReader();parent.removeView(frame);
   parent.addView(richText(row,body,editable),index,lp);
  };
  try{
   android.webkit.WebView web=new android.webkit.WebView(this);reader=web;
   if(editable)new ReaderPress(row,web);
   web.setBackgroundColor(readerPaper);
   web.setVisibility(View.INVISIBLE);
   android.webkit.WebSettings settings=web.getSettings();
   settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
   settings.setAllowFileAccessFromFileURLs(false);settings.setAllowUniversalAccessFromFileURLs(false);
   settings.setBlockNetworkLoads(true);settings.setJavaScriptEnabled(true);
   settings.setTextZoom(noteZoom());settings.setDomStorageEnabled(false);
   String encoded=android.util.Base64.encodeToString(source.getBytes(java.nio.charset.StandardCharsets.UTF_8),android.util.Base64.NO_WRAP);
   List<String> paths=Notes.images(source);Store owner=store;
   String names=android.util.Base64.encodeToString(new org.json.JSONArray(paths).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8),android.util.Base64.NO_WRAP);
   String title64=android.util.Base64.encodeToString(heading.getBytes(java.nio.charset.StandardCharsets.UTF_8),android.util.Base64.NO_WRAP);
   String rules=preference()==0&&owner.vault!=null?owner.vault.readerCSS:"";
   String classes=preference()==0&&owner.vault!=null?owner.vault.classes:"";
   String family=FontPage.imported(faceKey)?"local":faceKey;
   String call="displayNote('"+encoded+"',{ink:'"+rgb(readerInk)+"',paper:'"+rgb(readerPaper)+"',panel:'"+rgb(readerPanel)+"',accent:'"+rgb(readerAccent)+"',dark:"+dark+",face:'"+family+"',font:"+readingSize+",follow:"+(preference()==0)+",shell:"+(preference()==SHELL_THEME)+",classes:'"+classes+"',css:'"+rules+"',title:'"+title64+"',names:'"+names+"'})";
   web.setWebViewClient(new android.webkit.WebViewClient(){
    public android.webkit.WebResourceResponse shouldInterceptRequest(android.webkit.WebView v,android.webkit.WebResourceRequest req){
     if(!"https://font.invalid/selected".equals(req.getUrl().toString()))return null;
     return FontPage.response(covers,faceKey);
    }
    public boolean shouldOverrideUrlLoading(android.webkit.WebView v,android.webkit.WebResourceRequest req){
     Uri u=req.getUrl();
     if(reader==v&&req.hasGesture()&&"image.invalid".equals(u.getHost())&&u.getPath()!=null){
      try{int i=Integer.parseInt(u.getPath().substring(1));if(i>=0&&i<paths.size())openPhoto(row,paths.get(i));}
      catch(IllegalArgumentException|IndexOutOfBoundsException ignored){}
      return true;
     }
     if(reader==v&&req.hasGesture()&&"note.invalid".equals(u.getHost())&&u.getPath()!=null&&u.getPath().length()>1)jump(row,u.getPath().substring(1));
     return true;
    }
    public void onPageFinished(android.webkit.WebView v,String url){
     if(reader!=v||!"file:///android_asset/reader.html".equals(url))return;
     v.evaluateJavascript("typeof displayNote==='function' && ("+call+",true)",ok->{
      if(reader!=v||!"true".equals(ok))return;
      fallback.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);web.requestLayout();injectPicture(web,owner,row,paths,0);
     });
    }
    public boolean onRenderProcessGone(android.webkit.WebView v,android.webkit.RenderProcessGoneDetail d){
     if(reader==v){
      restoreY=readingY();reader=null;attachmentsReady=false;frame.removeView(v);v.destroy();
      fallback.setVisibility(View.VISIBLE);
      if(recoverReader!=null)frame.post(recoverReader);
     }return true;
    }
   });
   frame.addView(web,new FrameLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
   web.loadUrl("file:///android_asset/reader.html");
  }catch(RuntimeException e){closeReader();plainReader=fallback;}
  return frame;
 }
 public void onBackPressed(){
  if(screen==RESTORING){opening++;finish();return;}
  if(screen==4)return;
  if(screen==Experience.RELINK){ux.recovery.back();return;}
  if(screen==Experience.FOLLOWING){ux.leaveFollowing();return;}
  if(screen==Experience.CHANNEL){ux.leaveChannel();return;}
  if(screen==Experience.SEARCH){ux.returnFromSearch();return;}
  if(screen==Experience.ME){feed(1,true);return;}
  if(screen==3&&ux.section!=Experience.ROOT){ux.section(Experience.ROOT);return;}
  if(screen==3&&ux.settingsMe){ux.settingsMe=false;ux.profile(ux.tab,false);return;}
  if(screen==1&&ux.fromDrawer){ux.fromDrawer=false;ux.profile(ux.tab,false);return;}
  if(screen==8){exclusions.back();return;}
  if(screen==FontPage.SCREEN){fontPage.leave(false);return;}
  if(screen==7){covers.list();return;}
  if(screen==6||screen==TrailPage.SCREEN||screen==Experience.INTERESTS){ux.hideKeyboard();prefsPage();return;}
  if(screen==5){feed(1,true);return;}
  if(screen==1&&mode==3){ux.backFromTag();return;}
  if(screen==2){
   history.removeLast();
   if(!history.isEmpty())detail(history.removeLast());
   else if(ux.origin==Experience.CHANNEL)ux.channel(false);
   else if(ux.origin==Experience.ME)ux.profile(ux.tab,false);
   else if(ux.origin==Experience.SEARCH)ux.searchPage(false);
   else if(wall!=null&&wall.randomFeed&&home!=null){
    int y=wall.getScrollY();Wall current=wall;show(home,1);
    if(current.dirty&&y==0)current.reload(current.seed);else current.redraw();
    current.post(()->{if(wall==current&&screen==1)current.scrollTo(0,y);});
   }
   else if(mode==2||mode==4||mode==7||mode==6||mode==0||mode==3)feed(mode,false);
   else{show(home,1);if(wall.dirty&&wall.getScrollY()==0)wall.reload(wall.seed);else wall.redraw();}
  }else if(screen==3||screen==1&&(mode!=1||!folder.isEmpty()||!search.isEmpty()))feed(1,true);
  else super.onBackPressed();
 }
}
