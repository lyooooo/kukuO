package app.weizhuang.biji;
import android.database.Cursor;
import android.content.ClipboardManager;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.text.style.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import java.text.SimpleDateFormat;
import static android.view.ViewGroup.LayoutParams.*;
import static app.weizhuang.biji.Store.*;

final class Experience {
 final Main a;
 static final int ME=9,SEARCH=10;
 int tab,limit=24,profileY,searchY,origin,searchFrom,scope,searchLimit=24;volatile int revision;
 boolean oldest,reverse,settingsMe,fromDrawer;
 String term="";
 boolean tagFromSearch,priorRecent,priorTopicFolder,priorBranch;
 int priorMode;
 long priorPivot;
 String priorFolder,priorTopic;
 void openTag(String tag){
  remember();hideKeyboard();searchY=searchScroll.getScrollY();
  priorMode=a.mode;priorFolder=a.folder;priorTopic=a.topic;priorTopicFolder=a.topicFolder;priorBranch=a.topicBranch;priorRecent=a.topicRecent;priorPivot=a.pivot;
  tagFromSearch=true;a.topicFeed(tag);
 }
 void backFromTag(){
  if(!tagFromSearch){a.topics();return;}
  tagFromSearch=false;a.mode=priorMode;a.folder=priorFolder;a.topic=priorTopic;a.topicFolder=priorTopicFolder;a.topicBranch=priorBranch;a.topicRecent=priorRecent;a.pivot=priorPivot;
  a.wall=null;a.home=null;searchPage(false);
 }
 Dialog dialog;
 ScrollView profileScroll,searchScroll;
 LinearLayout searchBody;
 EditText field;
 Bitmap avatar,land;
 Experience(Main a){this.a=a;}
 int dp(int n){return a.dp(n);}
 LinearLayout col(){LinearLayout b=a.box(true);b.setGravity(Gravity.TOP);return b;}
 LinearLayout row(){return a.box(false);}
 void add(LinearLayout b,View v,int w,int h){a.add(b,v,w,h,w==0||h==0?1:0);}
 void put(LinearLayout b,View v){add(b,v,MATCH_PARENT,WRAP_CONTENT);}
 void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 TextView text(String s,int size,int color,boolean bold){
  TextView t=a.txt(s,size,color,bold);t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);return t;
 }
 TextView label(String s){return text(s,13,a.GRAY,false);}
 TextView act(String t,int size,int color,Runnable r){return a.action(t,size,color,r);}
 TextView button(String s,Runnable run){TextView v=act(s,15,a.WHITE,run);v.setBackground(a.bg(a.RED,25));return v;}
 void line(LinearLayout b){View v=new View(a);v.setBackgroundColor(a.dark?0xff39393e:0xffefeff1);b.addView(v,MATCH_PARENT,1);}
 void ell(TextView t,int lines){t.setMaxLines(lines);t.setEllipsize(TextUtils.TruncateAt.END);}
 void round(View v,int radius){v.setBackground(a.bg(a.BG,radius));v.setClipToOutline(true);}
 void hideKeyboard(){View v=a.getCurrentFocus();if(v!=null)((InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(),0);}
 Bitmap asset(String file){
  try(InputStream in=a.getAssets().open(file)){return BitmapFactory.decodeStream(in);}catch(Exception e){return null;}
 }
 void crop(Canvas canvas,Bitmap src,int w,int h,Paint paint){
  if(src==null||w==0||h==0)return;
  float scale=Math.max((float)w/src.getWidth(),(float)h/src.getHeight());
  canvas.save();canvas.translate((w-src.getWidth()*scale)/2,(h-src.getHeight()*scale)/2);
  canvas.scale(scale,scale);canvas.drawBitmap(src,0,0,paint);canvas.restore();
 }
 View avatar(){
  if(avatar==null)avatar=asset("vi/avatar.png");
  return new View(a){
   final Paint bitmapPaint=new Paint(3),p=new Paint(3);final Path circle=new Path();
   protected void onDraw(Canvas c){
    float r=getWidth()/2f;circle.reset();circle.addCircle(r,r,r,Path.Direction.CW);
    c.save();c.clipPath(circle);crop(c,avatar,getWidth(),getHeight(),bitmapPaint);c.restore();
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(0x99ffffff);c.drawCircle(r,r,r-.5f*dp(1),p);
   }
  };
 }
 FrameLayout banner(LinearLayout content){

  FrameLayout f=new FrameLayout(a){
   final Paint p=new Paint(3);
   final Path outline=new Path();
   public void draw(Canvas c){
    if(!getClipToOutline()){super.draw(c);return;}
    outline.reset();outline.addRoundRect(0,0,getWidth(),getHeight(),dp(16),dp(16),Path.Direction.CW);
    c.save();c.clipPath(outline);super.draw(c);c.restore();
   }
   protected void onDraw(Canvas c){crop(c,land,getWidth(),getHeight(),p);}
  };
  f.setWillNotDraw(false);
  content.setBackground(land==null?new NightSky():new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x70211b30,0xe5211b30}));
  f.addView(content,MATCH_PARENT,WRAP_CONTENT);return f;
 }
 View thumb(Row r){
  if(r.cover!=null){ImageView v=a.photo(r,r.cover,240);round(v,9);return v;}
  TextView v=a.txt(Notes.cut(r.cardTitle(),8),12,0xff653447,true);ell(v,3);v.setBackground(a.bg(a.colors[Math.floorMod(r.id,6)],9));pad(v,4,0);return v;
 }
 View icon(String kind,int color,String description,Runnable click){
  Glyph glyph=new Glyph(kind,color,a.dark);
  View v=new View(a){
   protected void onSizeChanged(int w,int h,int ow,int oh){
    int size=Math.min(Math.min(w,h),dp(kind.equals("forward")?21:kind.equals("arrow")?17:kind.equals("close")||kind.equals("down")?20:kind.equals("plus")?27:24));
    int x=(w-size)/2,y=(h-size)/2;glyph.setBounds(x,y,x+size,y+size);
   }
   protected void onDraw(Canvas c){glyph.setState(getDrawableState());glyph.draw(c);}
   protected void drawableStateChanged(){super.drawableStateChanged();invalidate();}
  };
  if(description!=null)v.setContentDescription(description);
  if(click!=null||kind.equals("heart")||kind.equals("star")){
   v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x227c3aed),null,a.bg(-1,30)));
   if(click!=null)v.setOnClickListener(x->click.run());
  }
  return v;
 }
 View logoView(){
  return new View(a){
   protected void onDraw(Canvas c){
    int size=Math.min(getWidth(),getHeight());
    Glyph.brand(c,(getWidth()-size)/2f,(getHeight()-size)/2f,size);
   }
  };
 }
 View tintIcon(String kind){
  if("logo".equals(kind))return logoView();
  return icon(kind,a.RED,null,null);
 }
 // Distances between layout boxes, in dp. See VI 1.1.
 static final int ACTION_GAP=6, FIELD_GAP=8, ROW_GAP=12, NAV_GAP=2, COUNT_GAP=4;
 TextView inline(TextView t,String key,int size){
  Glyph g=new Glyph(key,t.getCurrentTextColor(),a.dark);g.setBounds(0,0,dp(size),dp(size));
  t.setCompoundDrawables(g,null,null,null);boolean centered=(t.getGravity()&Gravity.HORIZONTAL_GRAVITY_MASK)==Gravity.CENTER_HORIZONTAL;
  t.setCompoundDrawablePadding(dp(centered?ACTION_GAP:FIELD_GAP));
  if(centered){
   // TextView otherwise centers only the label inside the remaining space.
   t.setMaxLines(1);t.setHorizontallyScrolling(false);t.setEllipsize(android.text.TextUtils.TruncateAt.END);
   if(t instanceof Main.ActionLabel)((Main.ActionLabel)t).symbol=g;
  }
  return t;
 }
 void dismiss(){if(dialog!=null){dialog.dismiss();dialog=null;}}
 LinearLayout sheet(String name){
  dismiss();LinearLayout box=col();pad(box,18,12);box.setBackground(a.bg(a.WHITE,21));
  LinearLayout handle=row();handle.setGravity(Gravity.CENTER);View h=new View(a);h.setBackground(a.bg(0xffd5d5da,3));add(handle,h,36,4);add(box,handle,MATCH_PARENT,12);
  if(!name.isEmpty())add(box,a.txt(name,17,a.BLACK,true),MATCH_PARENT,48);
  return box;
 }
 void present(LinearLayout box,boolean keyboard){
  Dialog d=dialog=new Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  ScrollView sc=new ScrollView(a);sc.addView(box);d.setContentView(sc);
  Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(0));w.setGravity(Gravity.BOTTOM);w.setDimAmount(.38f);
  if(keyboard)w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
  d.setOnDismissListener(ignored->{if(dialog==d)dialog=null;});d.setCanceledOnTouchOutside(true);d.show();w.setLayout(MATCH_PARENT,WRAP_CONTENT);
 }
 void cancel(LinearLayout b){
  TextView v=act("取消",15,a.BLACK,this::dismiss);v.setBackground(a.bg(a.BG,12));a.space(b,10);add(b,v,MATCH_PARENT,46);
 }
 void editOriginal(Row r){
  if(dialog!=null||a.screen!=2||!a.active)return;
  View page=a.root;Store owner=a.store;
  boolean enabled=a.external();
  LinearLayout b=sheet(enabled?"在 Obsidian 中编辑？":"尚未开启 Obsidian 联动");
  LinearLayout card=row(),info=col();pad(card,14,13);card.setBackground(a.bg(a.BG,14));
  add(card,tintIcon("note"),24,32);a.spaceHorizontal(card,ROW_GAP);
  TextView title=text(r.cardTitle(),16,a.BLACK,true);put(info,title);a.space(info,4);
  put(info,label(a.targetVault()+" / "+folderName(r.dir().isEmpty()?"/":r.dir())));
  add(card,info,0,WRAP_CONTENT);put(b,card);a.space(b,14);
  if(enabled){
   LinearLayout actions=row();
   TextView stay=act("取消",15,a.GRAY,this::dismiss);stay.setBackground(a.bg(a.BG,24));
   TextView open=inline(button("打开 Obsidian",()->{
    dismiss();
    if(a.store==owner&&a.root==page&&a.screen==2&&a.active)a.openOriginal(r);
   }),"edit",17);
   a.add(actions,stay,0,48,1);a.spaceHorizontal(actions,10);a.add(actions,open,0,48,2);
   put(b,actions);
  }else{
   put(b,label("请在「设置 → Obsidian 联动」中开启「允许跳转到 Obsidian」，再长按空白处编辑原笔记。"));
   a.space(b,14);TextView ok=act("知道了",15,a.RED,this::dismiss);
   ok.setBackground(a.bg(a.soft,24));add(b,ok,MATCH_PARENT,48);
  }
  present(b,false);
 }
 void more(Row r){
  LinearLayout b=sheet("更多操作");LinearLayout link=row();pad(link,9,7);link.setBackground(a.bg(a.soft,12));
  ImageButton logo=a.originalButton(r);logo.setClickable(false);logo.setFocusable(false);add(link,logo,46,46);
  LinearLayout info=col();put(info,text("在 Obsidian 中打开",16,a.BLACK,true));TextView path=label(a.external()?r.path:"只读保护已开启，外部跳转已关闭");ell(path,2);put(info,path);add(link,info,0,WRAP_CONTENT);
  add(link,icon("arrow",a.GRAY,null,null),24,44);link.setOnClickListener(v->{dismiss();a.openOriginal(r);});put(b,link);a.space(b,8);option(b,"share","分享图片","选择范围",()->{dismiss();new ImageExport(a).start();});
  if(r.cover==null)option(b,"edit","编辑封面","仅此篇",()->{dismiss();a.covers.editNote(r);});
  cancel(b);present(b,false);
 }
 void copy(Comment c,String text,boolean open){
  if(text==null||text.isEmpty()){a.toast("批注已删除");return;}
  try{
   ClipboardManager cb=(ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
   ClipData data=ClipData.newPlainText("kukuO 批注",text);
   PersistableBundle opts=new PersistableBundle();opts.putBoolean("android.content.extra.IS_SENSITIVE",true);data.getDescription().setExtras(opts);
   cb.setPrimaryClip(data);
  }catch(RuntimeException e){a.toast("复制失败，请尝试单条复制");return;}
  dismiss();
  if(!open){if(Build.VERSION.SDK_INT<33)a.toast("批注已复制");return;}
  if(!a.external()){a.toast("已复制 · 当前库未开启 Obsidian 跳转");return;}
  a.toast("已复制，到原文中粘贴");a.openOriginal(c.row);
 }
 void merge(Comment c,boolean open){
  Store s=a.store;View owner=a.root;Dialog current=dialog;
  a.io.execute(()->{
   try{
    String result=s.merged(c);
    a.runOnUiThread(()->{if(owner==a.root&&s==a.store&&dialog==current&&a.active)copy(c,result,open);});
   }catch(RuntimeException e){a.runOnUiThread(()->a.toast("无法合并，请尝试单条复制"));}
  });
 }
 View forward(Comment c){
  View button=icon("forward",a.GRAY,"转发批注",()->forwardSheet(c,1));
  if(Build.VERSION.SDK_INT>=30)button.setStateDescription("轻点选择单条，长按选择整组");
  button.setOnLongClickListener(v->{
   Store s=a.store;View owner=a.root;Dialog prior=dialog;
   a.io.execute(()->{
    int n;
    try{n=s.groupCount(c);}
    catch(RuntimeException error){
     a.runOnUiThread(()->{if(a.root==owner&&a.store==s&&dialog==prior&&a.active)a.toast("无法读取整组批注，请重试");});
     return;
    }
    a.runOnUiThread(()->{
     if(a.root!=owner||a.store!=s||dialog!=prior||!a.active)return;
     if(n==0){a.toast("批注已删除");return;}
     forwardSheet(c,n);
    });
   });return true;
  });
  return button;
 }
 void forwardSheet(Comment c,int count){
  boolean group=count>1,open=a.external();
  LinearLayout b=sheet(group?"整组批注 · "+count+" 条":"这条批注");
  TextView info=label(open?"复制后打开原笔记，请自行粘贴。":"当前库未开启 Obsidian 联动，仍可复制文字。");
  info.setGravity(Gravity.CENTER);put(b,info);a.space(b,14);
  if(open){
   TextView go=button("复制到 Obsidian",()->{if(group)merge(c,true);else copy(c,c.text,true);});
   add(b,inline(go,"forward",18),MATCH_PARENT,48);a.space(b,6);
  }
  TextView plain=act(group?"合并复制":"复制文字",15,a.RED,()->{if(group)merge(c,false);else copy(c,c.text,false);});
  plain.setBackground(a.bg(a.soft,16));add(b,plain,MATCH_PARENT,48);
  cancel(b);
  if(a.prefs.getBoolean("forwardSheetHint",false)){present(b,false);return;}
  LinearLayout stack=col();stack.setGravity(Gravity.CENTER_HORIZONTAL);
  TextView tip=a.txt("轻点转发单条，长按转发整组",14,a.WHITE,true);
  pad(tip,16,10);tip.setBackground(a.bg(a.RED,18));add(stack,tip,WRAP_CONTENT,WRAP_CONTENT);
  View tail=new View(a){
   final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
   final Path triangle=new Path();
   protected void onSizeChanged(int w,int h,int oldW,int oldH){
    triangle.reset();triangle.lineTo(w,0);triangle.lineTo(w/2f,h);triangle.close();
   }
   protected void onDraw(Canvas canvas){ink.setColor(a.RED);canvas.drawPath(triangle,ink);}
  };
  add(stack,tail,14,7);a.space(stack,6);put(stack,b);present(stack,false);
  a.prefs.edit().putBoolean("forwardSheetHint",true).apply();
 }
 void compose(Row r,Comment c,Runnable changed){compose(r,c,null,changed);}
 void compose(Row r,Comment c,Comment reply,Runnable changed){
  Store store=a.store;LinearLayout box=sheet(""),top=row();EditText input=new EditText(a);
  input.setTextColor(a.BLACK);input.setHintTextColor(a.GRAY);input.setTextSize(16);input.setHint("写下此刻的想法…");input.setBackground(a.bg(a.BG,14));pad(input,14,12);input.setGravity(Gravity.TOP|Gravity.START);
  input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);input.setMinLines(4);input.setMaxLines(8);
  add(top,act("取消",15,a.GRAY,this::dismiss),60,46);add(top,a.txt(reply!=null?"回复批注":c==null?"写批注":"编辑批注",17,a.BLACK,true),0,46);
  TextView submit=button(c==null?"发送":"保存修改",()->{});add(top,submit,88,40);put(box,top);
  TextView title=label(reply==null?"《"+r.cardTitle()+"》":"回复 · "+reply.text);ell(title,1);add(box,title,MATCH_PARENT,40);put(box,input);
  TextView count=label("");count.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);add(box,count,MATCH_PARENT,32);
  input.addTextChangedListener(new Watch(){
   public void afterTextChanged(Editable e){boolean on=!e.toString().trim().isEmpty();submit.setEnabled(on);submit.setAlpha(on?1:.45f);count.setText(e.length()+" 字");}
  });
  input.setText(c==null?"":c.text);input.setSelection(input.length());
  submit.setOnClickListener(v->{
   String value=input.getText().toString().trim();if(value.isEmpty())return;
   submit.setEnabled(false);write(()->{if(reply==null)store.writeComment(r.id,c==null?0:c.id,value);else store.reply(reply,value);},changed,submit);
  });
  present(box,true);input.requestFocus();
 }
 abstract static class Watch implements TextWatcher{
  public void beforeTextChanged(CharSequence t,int i,int j,int k){}
  public void onTextChanged(CharSequence t,int i,int j,int k){}
 }
 void write(Runnable work,Runnable changed,View submit){
  Store s=a.store;View owner=a.root;Dialog current=dialog;
  a.io.execute(()->{
   try{if(a.store!=s)return;work.run();}catch(RuntimeException e){
    a.runOnUiThread(()->{if(submit!=null)submit.setEnabled(true);a.toast("批注更新失败，请重试");});return;
   }
   a.runOnUiThread(()->{if(a.store!=s)return;if(current==dialog)dismiss();if(owner==a.root)changed.run();});
  });
 }
 void options(Comment c,Runnable changed){
  Store store=a.store;LinearLayout b=sheet("批注操作");
  option(b,"note","复制文字","",()->copy(c,c.text,false));
  option(b,"edit","编辑批注","",()->compose(c.row,c,changed));
  option(b,"trash","删除批注","",()->{
   dismiss();View owner=a.root;
   a.io.execute(()->{
    int n=c.id==c.root?store.groupCount(c):1;
    a.runOnUiThread(()->{
     if(a.root!=owner||a.store!=store)return;
     ViAlert confirm=new ViAlert(a);
     confirm.setTitle("删除这条批注？").setMessage(n>1?"仅删除主批注会保留回复。删除整组将清除全部 "+n+" 条批注和相关喜欢，无法撤销。":"删除后无法恢复，不影响原笔记。")
      .setNegativeButton("取消",null).setPositiveButton(n>1?"仅删除这条":"删除",(d,i)->write(()->store.removeComment(c),changed,null));
     if(n>1)confirm.setNeutralButton("删除整组",(d,i)->write(()->store.deleteGroup(c),changed,null));
     confirm.show();
    });
   });
  });cancel(b);present(b,false);
 }
 LinearLayout source(Comment c,boolean click){
  LinearLayout b=row();round(b,10);add(b,thumb(c.row),56,56);a.spaceHorizontal(b,10);
  LinearLayout info=col();TextView title=text(c.row.cardTitle(),14,a.BLACK,true);ell(title,1);put(info,title);
  TextView folder=label(c.row.folder);ell(folder,1);put(info,folder);add(b,info,0,WRAP_CONTENT);
  if(click){add(b,icon("arrow",a.GRAY,null,null),30,48);b.setOnClickListener(v->locate(c));}return b;
 }
 String time(Comment c){
  String d=c.created==0?"旧版批注":new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.ROOT).format(new Date(c.created));
  return d+(c.edited>0?" · 已编辑":"");
 }
 void locate(Comment c){a.detail(c.row,c.id);}
 View comment(Comment c,String quote,Runnable changed){
  boolean child=c.id!=c.root;
  LinearLayout outer=row();outer.setGravity(Gravity.TOP);pad(outer,0,3);
  if(!child){FrameLayout photo=new FrameLayout(a);photo.addView(avatar(),new FrameLayout.LayoutParams(dp(34),dp(34),Gravity.CENTER));add(outer,photo,34,48);a.spaceHorizontal(outer,10);}
  LinearLayout body=col(),top=row();add(outer,body,0,WRAP_CONTENT);
  String stamp=time(c);
  if(c.created!=0&&android.text.format.DateUtils.isToday(c.created))stamp=(child?"":"今天 ")+stamp.substring(11);
  TextView info=label((child?"":nickname()+"  ")+stamp);ell(info,3);add(top,info,0,WRAP_CONTENT);
  add(top,commentHeart(c),48,48);add(top,forward(c),48,48);put(body,top);
  if(quote!=null){TextView ref=label("↳ "+quote);ell(ref,1);put(body,ref);}
  TextView content=text(c.text,16,a.BLACK,false);content.setLineSpacing(dp(2),1.08f);content.setMinimumHeight(dp(36));
  content.setOnClickListener(v->compose(c.row,null,c,changed));
  content.setOnLongClickListener(v->{options(c,changed);return true;});
  put(body,content);outer.setTag(c.id);
  return outer;
 }
 class Discussion {
  final Row r;final Store s=a.store;final LinearLayout owner,box=col();final ScrollView scroll;
  final TextView badge=a.txt("0",13,a.BLACK,true);
  long target;int take=24;
  boolean jump;
  Discussion(Row note,LinearLayout page,ScrollView view,long focus){
   r=note;owner=page;scroll=view;target=focus;jump=focus!=0;
   scroll.setOnTouchListener((v,e)->{if(e.getActionMasked()==MotionEvent.ACTION_DOWN)jump=false;return false;});
   box.addOnLayoutChangeListener((v,l,t,x,y,ol,ot,ox,oy)->{if(jump)position();});
  }
  void position(){
   scroll.post(()->{
    if(a.root!=owner||!jump||box.getParent()==null)return;
    View v=target==0?box:box.findViewWithTag(Long.valueOf(target));if(v==null)v=box;
    Rect rect=new Rect();v.getDrawingRect(rect);scroll.offsetDescendantRectToMyCoords(v,rect);scroll.scrollTo(0,Math.max(0,rect.top-dp(16)));
   });
  }
  void writeNew(){compose(r,null,()->{target=0;jump=true;refresh();});}
  final Set<Long> expanded=new HashSet<>();
  int generation;
  View heading,firstPrompt;
  // Offsets are relative to the discussion box. Protect the full width of
  // populated threads, including indents, avatar gutters and reply controls.
  boolean blank(float x,float y){
   if(heading==null||box.isLayoutRequested())return false;
   if(y<heading.getBottom())return x>heading.getRight()+dp(8);
   return firstPrompt!=null&&(x<firstPrompt.getLeft()-dp(6)||x>firstPrompt.getRight()+dp(6));
  }
  void refresh(){
   long id=target;int size=take,ticket=++generation;
   Set<Long> open=new HashSet<>(expanded);
   a.io.execute(()->{
    long count=s.commentCount(r.id);
    List<Comment> list=s.threads(r.id,false,size+1,id,open);
    a.runOnUiThread(()->{
     if(a.root!=owner||ticket!=generation)return;
     box.removeAllViews();line(box);badge.setText(""+count);
     heading=text("共 "+count+" 条批注",15,a.BLACK,true);add(box,heading,WRAP_CONTENT,48);
     firstPrompt=null;
     if(count==0){
      TextView prompt=act("写下第一条批注…",15,a.GRAY,this::writeNew);pad(prompt,16,0);
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(WRAP_CONTENT,dp(54));lp.gravity=Gravity.CENTER_HORIZONTAL;
      box.addView(prompt,lp);firstPrompt=prompt;
     }
     int idx=0;
     for(Comment c:list){
      if(idx++>=size&&id!=c.id&&c.children.stream().noneMatch(k->k.id==id))continue;
      boolean missing=c.id!=c.root;
      if(missing)add(box,label("批注已删除"),MATCH_PARENT,40);
      else put(box,comment(c,null,()->{expanded.add(c.root);refresh();}));
      if(missing||!c.children.isEmpty()){
       LinearLayout indent=row(),stack=col();indent.setPadding(dp(16),0,0,0);
       View rule=new View(a);rule.setBackground(a.bg((a.RED&0xffffff)|0x44000000,2));add(indent,rule,2,MATCH_PARENT);
       a.spaceHorizontal(indent,16);add(indent,stack,0,WRAP_CONTENT);put(box,indent);
       Map<Long,String> quotes=new HashMap<>();
       List<Comment> items=c.children;if(missing){items=new ArrayList<>(c.children);items.add(0,c);}
       for(Comment reply:items){
        String quote=reply.parent==c.root?null:quotes.getOrDefault(reply.parent,"批注已删除");
        put(stack,comment(reply,quote,()->{expanded.add(c.root);refresh();}));
        quotes.put(reply.id,reply.text);
       }
       if(c.open)expanded.add(c.root);
       int extra=c.members-(missing?1:2);
       if(extra>0){
        TextView more=act(c.open?"收起回复  ︿":"展开另外 "+extra+" 条回复  ﹀",13,a.RED,()->{
         target=0;jump=false;if(c.open)expanded.remove(c.root);else expanded.add(c.root);refresh();
        });
        more.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);add(stack,more,MATCH_PARENT,44);
       }
      }
      a.space(box,10);line(box);
     }
     if(id!=0&&jump){
      View item=box.findViewWithTag(Long.valueOf(id));
      if(item!=null){item.setBackground(a.bg(a.soft,10));item.postDelayed(()->item.setBackground(null),2400);}
     }
     if(list.size()>size)add(box,act("查看更多批注",14,a.GRAY,()->{take+=24;refresh();}),MATCH_PARENT,46);
     if(jump)position();
    });
   });
  }
  void controls(LinearLayout page){
   LinearLayout controls=row();pad(controls,10,6);
   TextView write=act("写批注…",15,a.GRAY,this::writeNew);write.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);write.setBackground(a.bg(a.BG,24));write.setSingleLine();
   write.setPadding(dp(13),0,dp(6),0);inline(write,"edit",17);add(controls,write,0,41);add(controls,a.heart(r),48,48);
   View star=icon("star",a.BLACK,"本地收藏",null);
   Runnable paint=()->{star.setSelected(r.saved);star.setContentDescription(r.saved?"管理收藏分组":"本地收藏");star.invalidate();};
   paint.run();star.setOnClickListener(v->new GroupSheet(r,paint).open());
   add(controls,star,48,48);
   LinearLayout link=row();add(link,icon("chat",a.BLACK,null,null),24,44);a.spaceHorizontal(link,COUNT_GAP);link.setGravity(Gravity.CENTER);add(link,badge,WRAP_CONTENT,44);
   link.setMinimumWidth(dp(48));link.setMinimumHeight(dp(48));link.setContentDescription("查看批注");link.setOnClickListener(v->{target=0;jump=true;position();});putCompact(controls,link);
   line(page);put(page,controls);
  }
 }
 void putCompact(LinearLayout b,View v){add(b,v,WRAP_CONTENT,WRAP_CONTENT);}
 void nav(LinearLayout b,int selected){
  line(b);LinearLayout bar=row();bar.setPadding(dp(4),dp(2),dp(4),dp(2));
  String[] names={"首页","话题","＋","书签","我的"},icons={"home","hash","","book","me"};
  for(int j=0;j<5;j++){
   if(j==2){View plus=icon("plus",a.WHITE,"新建 · "+Main.QUICK_NAMES[a.quickMode()],a::quick);
    plus.setContentDescription(a.jotFirst()?"随手记，长按打开 Obsidian":"打开 Obsidian，长按写随手记");
    plus.setOnLongClickListener(v->{a.quick(true);return true;});
    plus.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),a.bg(a.RED,16),null));
    FrameLayout center=new FrameLayout(a);
    // Reserve the extra painted width before sharing the remaining space equally.
    // The 24 dp glyphs have roughly 20 dp of visible ink.
    int buttonWidth=54, glyphWidth=20;
    center.addView(plus,new FrameLayout.LayoutParams(dp(buttonWidth),dp(48),Gravity.CENTER));
    a.add(bar,center,buttonWidth-glyphWidth,60,1);continue;}
   int i=j;boolean on=j==0&&selected<3||j==1&&selected==3||j==3&&selected==4||j==4&&selected==5;
   int color=on?a.RED:a.GRAY;LinearLayout cell=col();cell.setGravity(Gravity.CENTER);
   View mark=icon(icons[i],color,null,null);mark.setSelected(on);
   cell.setSelected(on);cell.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x187c3aed),null,a.bg(-1,22)));
   add(cell,mark,24,24);a.space(cell,NAV_GAP);TextView navLabel=a.txt(names[i],12,color,on);
   navLabel.setTypeface(on?a.strong:a.medium);navLabel.setMinHeight(dp(20));navLabel.setMaxLines(1);add(cell,navLabel,MATCH_PARENT,WRAP_CONTENT);
   cell.setOnClickListener(v->{tagFromSearch=false;fromDrawer=false;settingsMe=false;
    if(on&&i==4&&profileScroll!=null){profileScroll.smoothScrollTo(0,0);return;}
    if(on&&i==3&&a.wall!=null){a.wall.smoothScrollTo(0,0);a.syncConfig();return;}
    if(on&&i==1&&a.topTopics!=null){a.topTopics.run();return;}
    if(i==1){a.topicSearch="";a.topics();}
    else if(i==3){a.feed(4,true);a.syncConfig();}
    else if(i==4)profile(0,true);
    else{if(a.screen==1&&a.mode==1&&a.folder.isEmpty())a.wall.scrollTo(0,0);else a.feed(1,true);if(System.currentTimeMillis()-a.store.last>900000)a.scan(false);}
   });add(bar,cell,0,60);
  }
  put(b,bar);
 }
 LinearLayout tabs(String[] names,int current,java.util.function.IntConsumer click){
  LinearLayout b=row();
  for(int j=0;j<names.length;j++){
   int index=j;boolean on=index==current;
   LinearLayout t=col();t.setGravity(Gravity.CENTER);add(t,a.fitLabel(a.txt(names[j],on?16:15,on?a.BLACK:a.GRAY,on),on?16:15),MATCH_PARENT,43);
   View dot=new View(a);if(on)dot.setBackground(a.bg(a.RED,4));add(t,dot,25,3);
   t.setSelected(on);t.setOnClickListener(v->{if(!on)click.accept(index);});add(b,t,0,49);
  }return b;
 }
 void settings(){section=0;settingsMe=a.screen==ME;if(settingsMe)profileY=profileScroll.getScrollY();a.prefsPage();a.syncConfig();}
 void stats(LinearLayout bar,long value,String title,Runnable run){
  LinearLayout item=col();item.setGravity(Gravity.CENTER);
  TextView count=a.txt(""+value,18,-1,true);a.fitLabel(count,18);
  TextView label=a.txt(title,12,0xffeeeeee,false);label.setMinHeight(dp(21));
  add(item,count,MATCH_PARENT,26);add(item,label,MATCH_PARENT,WRAP_CONTENT);item.setOnClickListener(v->run.run());item.setMinimumHeight(dp(52));add(bar,item,0,WRAP_CONTENT);
 }
 int likeScope;
 long shelfId=-1;
 void refreshMine(){
  if(a.screen!=ME)return;
  profileY=profileScroll.getScrollY();profile(tab,false);
 }
 View commentHeart(Comment c){
  Store s=a.store;View owner=a.root;
  View h=icon("heart",a.GRAY,null,null);
  Runnable paint=()->{h.setSelected(c.liked);h.setContentDescription(c.liked?"取消喜欢批注":"喜欢批注");h.invalidate();};
  paint.run();
  h.setOnClickListener(v->{
   boolean next=!c.liked;v.setEnabled(false);
   a.io.execute(()->{
    try{s.likeComment(c,next);}catch(RuntimeException e){
     a.runOnUiThread(()->{v.setEnabled(true);a.toast("未能保存喜欢，请重试");});return;
    }
    a.runOnUiThread(()->{
     if(a.store!=s||owner!=a.root)return;
     c.liked=next;paint.run();v.setEnabled(true);
     if(a.screen==ME&&tab==1)refreshMine();
    });
   });
  });
  return h;
 }
 // Scale the feed layout as a whole so the line breaks and artwork stay fixed.
 View likeCover(Row r){return coverPreview(r,64,88);}
 View coverPreview(Row r,int maxWidth,int maxHeight){return coverPreview(r,maxWidth,maxHeight,false);}
 View coverPreview(Row r,int maxWidth,int maxHeight,boolean snapshot){
  if(r.cover!=null)return thumb(r);
  int width=Math.max(dp(100),(a.getResources().getDisplayMetrics().widthPixels-dp(28))/2);
  int height=a.covers.height(r,width,snapshot);
  float scale=Math.min(dp(maxWidth)/(float)width,dp(maxHeight)/(float)height);
  View art=a.covers.card(r,snapshot);art.setPivotX(0);art.setPivotY(0);
  art.setScaleX(scale);art.setScaleY(scale);
  FrameLayout frame=new FrameLayout(a);
  frame.addView(art,width,height);
  frame.setBackground(a.bg(a.BG,9));frame.setClipToOutline(true);
  frame.setLayoutParams(new FrameLayout.LayoutParams(Math.round(width*scale),Math.round(height*scale),Gravity.CENTER));
  return frame;
 }
 View likedItem(Comment c,Row cover){
  boolean note=c.id==0;Row r=c.row;
  LinearLayout box=col(),card=row(),info=col();pad(card,0,11);
  FrameLayout slot=new FrameLayout(a);View thumbnail=likeCover(cover);
  if(cover.cover==null)slot.addView(thumbnail);
  else slot.addView(thumbnail,dp(64),dp(68));
  add(card,slot,64,WRAP_CONTENT);a.spaceHorizontal(card,12);
  if(note){
   TextView title=text(r.cardTitle(),16,a.BLACK,true);ell(title,2);put(info,title);
   a.space(info,5);
   String path=r.folder==null||r.folder.isEmpty()?"根目录":r.folder;
   TextView desc=label(path);
   ell(desc,1);put(info,desc);
  }else{
   TextView excerpt=text(c.text,15,a.BLACK,false);ell(excerpt,2);put(info,excerpt);
   a.space(info,5);
   TextView from=inline(label(r.cardTitle()),"chat",15);ell(from,1);put(info,from);
  }
  add(card,info,0,WRAP_CONTENT);
  add(card,note?a.heart(r,this::refreshMine):commentHeart(c),48,48);
  if(!note){add(card,forward(c),48,48);card.setOnLongClickListener(v->{options(c,this::refreshMine);return true;});}
  card.setOnClickListener(v->{if(note)a.detail(r);else locate(c);});
  put(box,card);line(box);return box;
 }
 void filterBar(LinearLayout list,List<Shelf> groups,boolean likes){
  LinearLayout bar=row(),rail=row();HorizontalScrollView strip=new HorizontalScrollView(a);
  strip.setHorizontalScrollBarEnabled(false);strip.addView(rail);add(bar,strip,0,52);
  String[] names={"全部","笔记","批注"};
  for(int j=0;j<(likes?3:groups.size());j++){
   int idx=j;Shelf g=likes?null:groups.get(j);
   boolean selected=likes?likeScope==j:shelfId==g.id;
   String name=likes?names[j]:g.name+" "+g.count;
   TextView chip=act(name,14,selected?a.RED:a.GRAY,()->{
    if(likes)likeScope=idx;else shelfId=g.id;
    profile(likes?1:2,true);
   });
   if(!likes)chip.setTag(g);
   chip.setSelected(selected);pad(chip,13,0);ell(chip,1);chip.setMaxWidth(dp(156));
   chip.setBackground(a.bg(selected?a.soft:a.BG,20));add(rail,chip,WRAP_CONTENT,36);a.spaceHorizontal(rail,7);
   if(selected)strip.post(()->strip.scrollTo(Math.max(0,chip.getRight()-strip.getWidth()+dp(8)),0));
  }
  if(!likes)rail.setTag("shelf-rail");
  if(!likes)add(bar,act("管理分组",14,a.RED,()->new GroupSheet(null,null).open()),78,48);
  put(list,bar);a.space(list,4);
 }
 class GroupSheet{
  final Row note;final Runnable changed;final Store store=a.store;final View owner=a.root;
  GroupSheet(Row r,Runnable done){note=r;changed=done;}
  boolean valid(){return store==a.store&&owner==a.root;}
  Dialog picker;
  boolean saving;
  long selected=-1;
  List<Shelf> data;
  ListView choices;
  TextView subject;
  final class Choice extends LinearLayout{
   final TextView name=text("",15,a.BLACK,false),count=label("");
   final View check=icon("check",a.RED,null,null);
   Shelf group;
   Choice(){
    super(a);setOrientation(HORIZONTAL);setGravity(Gravity.CENTER_VERTICAL);pad(this,12,0);
    setLayoutParams(new AbsListView.LayoutParams(MATCH_PARENT,dp(54)));
    add(this,icon("folder",a.RED,null,null),24,44);a.spaceHorizontal(this,11);
    ell(name,1);add(this,name,0,44);a.spaceHorizontal(this,6);
    add(this,count,WRAP_CONTENT,44);a.spaceHorizontal(this,8);
    check.setSelected(true);add(this,check,24,44);
    setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x207c3aed),null,a.bg(-1,13)));
    setOnClickListener(v->{
     if(saving||dialog!=picker||!valid())return;
     if(group.id==selected){picker.cancel();return;}
     check.setScaleX(.65f);check.setScaleY(.65f);
     check.animate().scaleX(1).scaleY(1).setDuration(120).start();
     move(group.id);
    });
   }
   // Keyboard focus in ListView must not toggle the saved-group checkmark.
   @Override public void dispatchSetSelected(boolean selected){}
   void bind(Shelf g,boolean counted){
    group=g;name.setText(g.name);
    count.setText(counted?g.count+" 篇":"");mark();
   }
   void mark(){
    boolean on=group.id==selected;
    setActivated(on);name.setTypeface(on?a.strong:a.regular);name.setTextColor(on?a.RED:a.BLACK);
    check.setVisibility(on?View.VISIBLE:View.INVISIBLE);
    setBackground(on?a.bg(a.soft,13):null);
   }
  }
  boolean counted;
  void highlight(long id){
   selected=id;
   for(int i=0;i<choices.getChildCount();i++)((Choice)choices.getChildAt(i)).mark();
  }
  void picker(){
   if(!valid()||dialog!=null)return;
   data=store.cachedShelves();counted=data!=null;
   if(!counted)data=store.shelfNames;
   selected=note.saved?note.shelf:-1;
   LinearLayout box=sheet(""),head=row();
   add(head,text("收藏到",19,a.BLACK,true),0,44);
   add(head,icon("close",a.GRAY,"关闭收藏面板",()->picker.cancel()),44,44);put(box,head);
   subject=label(note.cardTitle());ell(subject,1);put(box,subject);a.space(box,14);
   choices=new ListView(a);choices.setDivider(null);choices.setSelector(new ColorDrawable(0));
   choices.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
   int room=owner.getHeight()>0?owner.getHeight():a.getResources().getDisplayMetrics().heightPixels;
   int slots=Math.min(6,Math.max(1,(room-dp(212))/dp(54)));
   int rows=Math.min(slots,data==null?3:data.size()-1);
   FrameLayout viewport=new FrameLayout(a);
   viewport.addView(choices,MATCH_PARENT,MATCH_PARENT);
   TextView waiting=a.txt("正在读取分组…",14,a.GRAY,false);
   if(data==null)viewport.addView(waiting,MATCH_PARENT,MATCH_PARENT);
   add(box,viewport,MATCH_PARENT,54*rows);
   a.space(box,10);line(box);a.space(box,10);
   LinearLayout buttons=row();
   TextView create=inline(act("新建分组",15,a.RED,()->{if(!saving)rename(null);}),"plus",18);
   create.setBackground(a.bg(a.soft,14));add(buttons,create,0,48);
   if(note.saved){
    a.spaceHorizontal(buttons,10);
    TextView remove=act("取消收藏",14,a.BLACK,()->move(-1));remove.setBackground(a.bg(a.BG,14));add(buttons,remove,0,48);
   }
   put(box,buttons);a.space(box,4);
   BaseAdapter adapter=new BaseAdapter(){
    public int getCount(){return data==null?0:data.size()-1;}
    public Shelf getItem(int i){return data.get(i+1);}
    public long getItemId(int i){return getItem(i).id;}
    public boolean hasStableIds(){return true;}
    public View getView(int i,View reusable,ViewGroup parent){
     Choice cell=reusable==null?new Choice():(Choice)reusable;
     cell.bind(getItem(i),counted);return cell;
    }
   };
   choices.setAdapter(adapter);
   Runnable position=()->{
    for(int i=0;i<adapter.getCount();i++)if(adapter.getItemId(i)==selected){
     if(i>=rows)choices.setSelection(Math.max(0,i-rows/2));break;
    }
   };
   position.run();
   picker=dialog=new Dialog(a);picker.requestWindowFeature(Window.FEATURE_NO_TITLE);
   picker.setContentView(box);Window window=picker.getWindow();
   window.setBackgroundDrawable(new ColorDrawable(0));window.setGravity(Gravity.BOTTOM);
   window.setDimAmount(.32f);window.setWindowAnimations(android.R.style.Animation_InputMethod);
   window.setLayout(MATCH_PARENT,WRAP_CONTENT);
   picker.setOnDismissListener(d->{if(dialog==picker)dialog=null;});picker.setCanceledOnTouchOutside(true);
   picker.show();
   if(counted&&(!note.saved||selected>=0))return;
   boolean loadNames=data==null,lookup=note.saved&&selected<0;
   a.io.execute(()->{
    if(a.store!=store)return;
    try{
     List<Shelf> names=store.readShelfNames();long current=lookup?store.groupOf(note.id):-1;
     if(loadNames||lookup)a.runOnUiThread(()->{
      if(dialog!=picker||!valid()||saving)return;
      if(lookup)selected=note.shelf=current;
      data=names;counted=false;viewport.removeView(waiting);adapter.notifyDataSetChanged();position.run();
     });
     List<Shelf> totals=store.shelves();
     a.runOnUiThread(()->{
      if(dialog!=picker||!valid()||saving)return;
      data=totals;counted=true;adapter.notifyDataSetChanged();
     });
    }catch(RuntimeException failure){
     a.runOnUiThread(()->{if(dialog==picker&&data==null){dismiss();a.toast("分组读取失败，请重试");}});
    }
   });
  }
  void open(){
   if(note!=null){picker();return;}
   LinearLayout box=sheet("管理分组"),choices=col();put(box,choices);
   add(box,inline(act("新建分组",15,a.RED,()->rename(null)),"plus",18),MATCH_PARENT,48);
   add(box,button("完成",Experience.this::dismiss),MATCH_PARENT,46);
   present(box,false);Dialog current=dialog;
   a.io.execute(()->{
    List<Shelf> groups=store.shelves();
    a.runOnUiThread(()->{
     if(!valid()||dialog!=current)return;
     for(Shelf g:groups){
      if(g.id<0)continue;
      LinearLayout item=row();pad(item,8,2);
      add(item,icon("folder",a.RED,null,null),26,48);a.spaceHorizontal(item,10);
      TextView name=text(g.name,15,a.BLACK,false);ell(name,2);add(item,name,0,WRAP_CONTENT);
      add(item,label(g.count+" 篇"),WRAP_CONTENT,48);
      if(g.id>0){
       add(item,icon("more",a.GRAY,"管理"+g.name,()->options(g)),44,48);
       item.setOnClickListener(v->options(g));
      }else a.spaceHorizontal(item,44);
      put(choices,item);
     }
    });
   });
  }
  // Moving within All changes two counters, not the contents or order of the grid.
  boolean updateCounters(long from,long to){
   if(a.screen!=ME||tab!=2||shelfId!=-1||from<0||to<0||from==to)return false;
   LinearLayout rail=owner.findViewWithTag("shelf-rail");
   if(rail==null)return false;
   TextView old=null,next=null;
   for(int i=0;i<rail.getChildCount();i++){
    View v=rail.getChildAt(i);
    if(!(v.getTag() instanceof Shelf))continue;
    long id=((Shelf)v.getTag()).id;
    if(id==from)old=(TextView)v;
    if(id==to)next=(TextView)v;
   }
   if(old==null||next==null)return false;
   for(TextView chip:new TextView[]{old,next}){
    Shelf g=(Shelf)chip.getTag(),updated=new Shelf(g.id,g.name);
    updated.count=Math.max(0,g.count+(chip==old?-1:1));
    chip.setTag(updated);chip.setText(updated.name+" "+updated.count);
   }
   return true;
  }
  void move(long id){
   if(saving||dialog!=picker||!valid())return;
   saving=true;long previous=selected;highlight(id);
   picker.setCancelable(false);choices.setEnabled(false);
   subject.postDelayed(()->{if(saving&&dialog==picker)subject.setText("正在保存…");},250);
   a.io.execute(()->{
    try{store.fileNote(note.id,id);}catch(RuntimeException ex){
     a.runOnUiThread(()->{
      saving=false;if(dialog!=picker||!valid())return;
      picker.setCancelable(true);choices.setEnabled(true);highlight(previous);subject.setText("保存失败，请重试");
     });return;
    }
    a.runOnUiThread(()->{
     saving=false;if(store!=a.store)return;
     note.saved=id>=0;note.shelf=id;
     if(dialog==picker)dismiss();
     if(valid()){if(!updateCounters(previous,id))changed.run();a.toast(id<0?"已取消收藏":"已收藏");}
    });
   });
  }
  void options(Shelf group){
   LinearLayout b=sheet(group.name);
   option(b,"edit","重命名","",()->rename(group));
   option(b,"trash","删除分组","",()->new ViAlert(a).setTitle("删除这个分组？")
    .setMessage("组内笔记将移到「未分组」，保留收藏和原笔记。")
    .setNegativeButton("取消",null).setPositiveButton("删除",(d,i)->{
     dismiss();a.io.execute(()->{
      try{store.deleteGroup(group.id);}catch(RuntimeException ex){a.runOnUiThread(()->a.toast("删除失败，请重试"));return;}
      a.runOnUiThread(()->{if(valid()){if(shelfId==group.id)shelfId=-1;refreshMine();a.toast("已删除分组，收藏已保留");}});
     });
    }).show());
   add(b,act("返回分组",14,a.RED,this::open),MATCH_PARENT,48);present(b,false);
  }
  void rename(Shelf group){
   EditText input=new EditText(a);input.setSingleLine();input.setHint("分组名称");input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
   if(group!=null){input.setText(group.name);input.selectAll();}
   LinearLayout wrap=col();pad(wrap,20,6);put(wrap,input);
   AlertDialog d=new ViAlert(a).setTitle(group==null?"新建分组":"重命名分组").setView(wrap)
    .setPositiveButton(note==null?"保存":"新建分组并收藏",null).setNegativeButton("取消",null).show();
   d.getButton(-1).setOnClickListener(v->{
    String name=input.getText().toString().trim();
    if(name.isEmpty()||name.equals("未分组")||name.equals("全部")){input.setError("请换一个分组名称");return;}
    v.setEnabled(false);d.setCancelable(false);d.getButton(-2).setEnabled(false);
    a.io.execute(()->{
     try{
      long id=store.renameGroup(group==null?0:group.id,name);
      a.runOnUiThread(()->{
       d.dismiss();if(!valid())return;
       if(note!=null)move(id);else{dismiss();shelfId=id;profile(2,true);}
      });
     }catch(RuntimeException e){a.runOnUiThread(()->{
      v.setEnabled(true);d.setCancelable(true);d.getButton(-2).setEnabled(true);
      input.setError(e instanceof android.database.sqlite.SQLiteConstraintException?"该名称已存在":"保存失败，请重试");
     });}
    });
   });
  }
 }
 // Keep timeline order. Only adjacent comments on the same note and day share a header.
 void journal(LinearLayout list,List<Comment> entries,Map<Long,Row> previews){
  SimpleDateFormat date=new SimpleDateFormat("yyyy-MM-dd",Locale.ROOT);
  SimpleDateFormat clock=new SimpleDateFormat("HH:mm",Locale.ROOT);
  SimpleDateFormat shortDate=new SimpleDateFormat("M月d日",Locale.CHINA);
  Calendar now=Calendar.getInstance();String today=date.format(now.getTime());
  now.add(Calendar.DAY_OF_YEAR,-1);String yesterday=date.format(now.getTime());
  String prior=null;long last=0;LinearLayout group=null;
  for(Comment c:entries){
   Date instant=new Date(c.latest);String key=c.latest==0?"":date.format(instant);
   boolean anotherDay=!key.equals(prior);
   if(anotherDay){
    String caption=key.isEmpty()?"旧版批注":key.equals(today)?"今天":key.equals(yesterday)?"昨天":
     key.substring(0,4).equals(today.substring(0,4))?shortDate.format(instant):key;
    LinearLayout head=row();a.spaceHorizontal(head,4);
    add(head,text(caption,15,a.BLACK,true),0,44);
    if(prior==null){
     TextView order=inline(act(oldest?"最早在前":"最新在前",13,a.GRAY,()->{oldest=!oldest;profile(0,true);}),"sort",16);
     order.setMinWidth(dp(86));add(head,order,WRAP_CONTENT,44);
    }
    put(list,head);
   }
   if(anotherDay||last!=c.row.id){
    if(!anotherDay)a.space(list,12);
    group=col();group.setBackground(a.bg(a.WHITE,16));pad(group,14,0);put(list,group);
    LinearLayout header=row(),names=col();pad(header,0,12);
    Row r=previews.get(c.row.id);
    FrameLayout slot=new FrameLayout(a);
    if(r.cover!=null)slot.addView(thumb(r),dp(40),dp(44));else slot.addView(coverPreview(r,40,48));
    add(header,slot,40,WRAP_CONTENT);a.spaceHorizontal(header,11);
    TextView title=text(r.cardTitle(),15,a.BLACK,true);ell(title,1);put(names,title);a.space(names,3);
    String folder=r.dir().isEmpty()?"根目录":r.dir();
    TextView sub=text(folder,12,a.GRAY,false);
    ell(sub,1);sub.setEllipsize(TextUtils.TruncateAt.MIDDLE);put(names,sub);
    add(header,names,0,WRAP_CONTENT);add(header,icon("arrow",a.GRAY,null,null),22,44);
    header.setOnClickListener(v->locate(c));put(group,header);
   }
   line(group);
   LinearLayout entry=col();entry.setTag(c.id);
   TextView body=text(c.text,16,a.BLACK,false);ell(body,5);body.setLineSpacing(dp(2),1.1f);
   body.setPadding(0,dp(12),0,dp(3));body.setMinimumHeight(dp(44));
   body.setOnClickListener(v->locate(c));body.setOnLongClickListener(v->{options(c,this::refreshMine);return true;});
   put(entry,body);
   LinearLayout tools=row();
   String time=(key.isEmpty()?"":clock.format(instant))+(c.edited==0?"":key.isEmpty()?"已编辑":" · 已编辑");
   TextView stamp=text(time,12,a.GRAY,false);ell(stamp,2);add(tools,stamp,0,WRAP_CONTENT);
   if(c.members>1)stamp.setText(time+" · 共 "+c.members+" 条");
   add(tools,commentHeart(c),48,48);add(tools,forward(c),48,48);put(entry,tools);put(group,entry);
   last=c.row.id;prior=key;
  }
  a.space(list,14);
 }
 void profile(int which,boolean reset){
  tagFromSearch=false;fromDrawer=false;settingsMe=false;if(reset){limit=24;profileY=0;}
  tab=which;a.palette();a.history.clear();a.wall=null;a.home=null;
  Store s=a.store;
  LinearLayout page=col(),body=col();ScrollView scroll=profileScroll=new ScrollView(a);scroll.addView(body);add(page,scroll,MATCH_PARENT,0);nav(page,5);a.show(page,ME);a.awaitFrame(page);
  LinearLayout head=col(),actions=row();head.setPadding(dp(13),dp(4),dp(13),dp(17));
  add(actions,icon("menu",-1,"打开侧边栏",this::drawer),44,44);add(actions,new View(a),0,1);
  add(actions,icon("search",-1,"搜索",this::openSearch),44,44);
  add(actions,a.fitLabel(inline(act("设置",14,-1,this::settings),"gear",17),14),72,44);put(head,actions);
  LinearLayout identity=row();pad(identity,6,6);add(identity,avatar(),66,66);a.spaceHorizontal(identity,14);
  LinearLayout name=col();TextView nick=text(nickname(),23,-1,true);ell(nick,1);LinearLayout edit=row();edit.setWeightSum(1);nick.setMinHeight(dp(36));add(edit,nick,0,WRAP_CONTENT);add(edit,icon("edit",-1,"编辑资料",this::editProfile),36,36);add(name,edit,WRAP_CONTENT,WRAP_CONTENT);TextView who=text(a.libraries.name(s.tree)+"  ⌄",13,-1,false);ell(who,1);
  who.setContentDescription("切换笔记库");who.setOnClickListener(v->a.libraries.show(false));add(name,who,MATCH_PARENT,38);add(identity,name,0,WRAP_CONTENT);
  identity.setContentDescription("编辑头像和背景");identity.setOnClickListener(v->editProfile());put(head,identity);a.space(head,10);LinearLayout numbers=row();numbers.setMinimumHeight(dp(54));add(head,numbers,MATCH_PARENT,WRAP_CONTENT);put(body,banner(head));
  LinearLayout sections=tabs(new String[]{"批注","喜欢","本地收藏"},which,j->profile(j,true));sections.setBackgroundColor(a.WHITE);put(body,sections);line(body);
  LinearLayout list=col();pad(list,which==2?8:which==0?12:16,which==0?0:5);put(body,list);
  if(which==0){scroll.setFillViewport(true);list.setBackgroundColor(a.BG);body.setBackgroundColor(a.BG);}
  int size=limit,scope=likeScope;long group=shelfId;boolean asc=oldest;
  a.io.execute(()->{
   long total=s.count(),comments=s.commentCount(0),lost=s.missingCount(which==0?COMMENT:which==1?HEART:STAR);int followed=s.follows().size()+s.tagCounts(true).size();
   List<Comment> cs=which==0?s.threads(0,asc,size+1,0,Collections.emptySet()):which==1?s.likes(scope,size+1):Collections.emptyList();
   List<Shelf> groups=which==2?s.shelves():Collections.emptyList();
   List<Row> rows=which==2?s.savedNotes(group,size+1):Collections.emptyList();
   Map<Long,Row> previews=new LinkedHashMap<>();
   if(which!=2){
    for(Comment c:cs.subList(0,Math.min(size,cs.size())))previews.putIfAbsent(c.row.id,c.row);
    a.covers.prepare(s,new ExcerptPicker(),new ArrayList<>(previews.values()),a.pivot);
   }else if(which==2)a.covers.prepare(s,new ExcerptPicker(),rows,a.pivot);
   a.runOnUiThread(()->{
    if(a.root!=page)return;
    a.frameReady(page);
    stats(numbers,total,"笔记",()->a.feed(1,true));stats(numbers,followed,"关注",this::openFollowing);stats(numbers,comments,"批注",()->profile(0,true));
    if(lost>0){a.space(list,8);recoveryHint(list,lost);}
    if(which!=0)filterBar(list,groups,which==1);
    if(which==2)cards(list,rows.subList(0,Math.min(size,rows.size())),true);
    else if(which==0)journal(list,cs.subList(0,Math.min(size,cs.size())),previews);
    else for(Comment c:cs.subList(0,Math.min(size,cs.size())))put(list,likedItem(c,previews.get(c.row.id)));
    if(rows.isEmpty()&&cs.isEmpty())add(list,a.txt(which==0?"还没有批注，写点什么吧":which==1?(scope==2?"还没有喜欢的批注":scope==1?"还没有喜欢的笔记":"点亮爱心，留下喜欢的笔记和批注"):"点亮星标，把笔记收进收藏夹",14,a.GRAY,false),MATCH_PARENT,136);
    if(which!=2?cs.size()>size:rows.size()>size)add(list,act("查看更多",15,a.GRAY,()->{profileY=scroll.getScrollY();limit+=24;profile(which,false);}),MATCH_PARENT,54);
    scroll.post(()->scroll.scrollTo(0,profileY));
   });
  });
 }
 void cards(LinearLayout b,List<Row> list){cards(b,list,false);}
 void cards(LinearLayout b,List<Row> list,boolean saved){
  LinearLayout shelf=row();shelf.setGravity(Gravity.TOP);LinearLayout[] cols={col(),col()};
  add(shelf,cols[0],0,WRAP_CONTENT);a.spaceHorizontal(shelf,8);add(shelf,cols[1],0,WRAP_CONTENT);put(b,shelf);
  int width=(a.getResources().getDisplayMetrics().widthPixels-dp(24))/2;int[] h={0,0};
  for(Row r:list){int i=h[0]<=h[1]?0:1,cover=a.covers.height(r,width);LinearLayout tile=a.tile(r,cover,saved?()->new GroupSheet(r,this::refreshMine).open():null);
   put(cols[i],tile);a.space(cols[i],9);h[i]+=cover+a.titleHeight()+dp(57);}
 }
 void menuRow(LinearLayout b,String symbol,String name,String value,boolean on,Runnable click){
  LinearLayout link=row();pad(link,8,2);if(on)link.setBackground(a.bg(a.soft,12));
  int color=on?a.RED:a.BLACK;
  a.spaceHorizontal(link,4);add(link,tintIcon(symbol),24,44);a.spaceHorizontal(link,ROW_GAP);
  TextView title=text(name,15,color,on);ell(title,2);add(link,title,0,WRAP_CONTENT);if(value.endsWith("›")){add(link,label(value.replace("›","")),WRAP_CONTENT,44);add(link,icon("arrow",a.GRAY,null,null),20,44);}else add(link,text(value,13,on?a.RED:a.GRAY,false),WRAP_CONTENT,44);
  link.setOnClickListener(v->{dismiss();click.run();});put(b,link);
 }
 void drawerFeed(int mode,String folder){
  fromDrawer=a.screen==ME;if(fromDrawer)profileY=profileScroll.getScrollY();a.folder=folder;a.search="";a.feed(mode,false);
 }
 // Rebuild only the visible preview. Opening a group never marks updates as read.
 int badgeWidth(int n){return !a.store.numberMode()?8:n>99?30:n>9?22:16;}
 String unreadHint(int n){return a.store.numberMode()?"，"+n+" 篇未读":"，有更新";}
 void paintBadge(TextView v,int n){
  v.setSingleLine();v.setGravity(Gravity.CENTER);v.setIncludeFontPadding(false);v.setPadding(0,0,0,0);
  v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,10);
  v.setTextColor(Color.WHITE);v.setBackground(a.bg(0xffe62850,9));
  v.setText(a.store.numberMode()?(n>99?"99+":String.valueOf(n)):"");
  v.setContentDescription(unreadHint(n).substring(1));
 }
 TextView badge(int n){TextView v=a.txt("",10,-1,true);paintBadge(v,n);return v;}
 void drawerFollowing(LinearLayout content,Dialog d,Store s,int total){
  boolean unread=total>0;
  String pref=a.key+"-drawer-expanded";
  a.space(content,6);line(content);a.space(content,5);
  LinearLayout group=row(),toggle=row(),items=col();
  a.spaceHorizontal(toggle,12);add(toggle,tintIcon("follow"),24,48);a.spaceHorizontal(toggle,ROW_GAP);
  TextView name=text("我的关注",15,a.BLACK,true);add(toggle,name,WRAP_CONTENT,48);
  View caret=icon("down",a.GRAY,null,null);add(toggle,caret,25,48);
  TextView dot=badge(total);add(toggle,dot,badgeWidth(total),s.numberMode()?16:8);
  add(group,toggle,0,50);
  put(content,group);
  LinearLayout inset=row();a.spaceHorizontal(inset,24);
  pad(items,6,0);add(inset,items,0,WRAP_CONTENT);put(content,inset);
  class Preview{
   boolean expanded=a.prefs.getBoolean(pref,true),started;
   void display(){
    caret.setRotation(expanded?0:-90);
    toggle.setContentDescription((expanded?"收起":"展开")+"我的关注"+(unread?unreadHint(total):""));
    inset.setVisibility(expanded?View.VISIBLE:View.GONE);
    dot.setVisibility(unread&&!expanded?View.VISIBLE:View.GONE);
    if(!expanded||started)return;
    started=true;
    a.io.execute(()->{
     if(!s.db.isOpen())return;
     List<Source> list=sources(s);
     a.runOnUiThread(()->{
      if(dialog!=d||!d.isShowing()||a.store!=s)return;
      int shown=Math.min(6,list.size());
      for(int i=0;i<shown;i++){
       Source src=list.get(i);LinearLayout item=row();pad(item,6,2);
       String title=src.tag?src.key:folderName(src.key);
       FrameLayout symbol=new FrameLayout(a);
       symbol.addView(icon(src.tag?"hash":"folder",a.RED,null,null),new FrameLayout.LayoutParams(dp(19),dp(19),Gravity.CENTER));
       add(item,symbol,28,28);a.spaceHorizontal(item,7);
       TextView label=text(title,14,a.BLACK,src.unread);ell(label,1);
       label.setEllipsize(TextUtils.TruncateAt.MIDDLE);add(item,label,0,44);
       a.spaceHorizontal(item,6);
       if(src.unread)add(item,badge(src.unreadCount),badgeWidth(src.unreadCount),s.numberMode()?16:8);
       else add(item,text(src.count+" 篇",12,a.GRAY,false),WRAP_CONTENT,44);
       item.setContentDescription(src.type()+"，"+title+(src.unread?unreadHint(src.unreadCount):"，"+src.count+" 篇"));
       item.setOnClickListener(v->{dismiss();openChannel(src);});put(items,item);
      }
      if(list.isEmpty()||list.size()>shown)add(items,act(list.isEmpty()?"添加关注":"查看全部 "+list.size()+" 个关注",14,a.RED,()->{
       dismiss();if(list.isEmpty())manageFollows();else openFollowing();
      }),MATCH_PARENT,48);
     });
    });
   }
  }
  Preview preview=new Preview();
  toggle.setOnClickListener(v->{preview.expanded=!preview.expanded;a.prefs.edit().putBoolean(pref,preview.expanded).apply();preview.display();});
  preview.display();
 }
 void drawer(){
  dismiss();Store s=a.store;Dialog d=dialog=new Dialog(a){
   float x,y;
   public boolean dispatchTouchEvent(MotionEvent e){
    int action=e.getActionMasked();
    if(action==MotionEvent.ACTION_DOWN){x=e.getX();y=e.getY();}
    if(action==MotionEvent.ACTION_UP&&x-e.getX()>dp(54)&&x-e.getX()>Math.abs(y-e.getY())){
     MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
     super.dispatchTouchEvent(cancel);cancel.recycle();dismiss();return true;
    }
    return super.dispatchTouchEvent(e);
   }
  };d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout panel=col();panel.setBackgroundColor(a.WHITE);pad(panel,14,9);
  LinearLayout head=row();
  ImageView brand=new ImageView(a);brand.setImageResource(a.getApplicationInfo().icon);add(head,brand,32,32);a.spaceHorizontal(head,8);add(head,a.wordmark(),83,28);add(head,new View(a),0,1);add(head,icon("close",a.GRAY,"关闭",this::dismiss),44,44);put(panel,head);
  ScrollView sc=new ScrollView(a);LinearLayout content=col();sc.addView(content);add(panel,sc,MATCH_PARENT,0);
  a.space(content,8);LinearLayout library=col();pad(library,15,20);TextView title=text(a.libraries.name(s.tree),20,-1,true);ell(title,1);put(library,title);
  TextView total=text("当前笔记库",13,-1,false);put(library,total);FrameLayout hero=banner(library);round(hero,16);hero.setOnClickListener(v->{dismiss();drawerFeed(1,"");});put(content,hero);
  menuRow(content,"folder","切换笔记库","›",false,()->a.libraries.show(false));
  line(panel);menuRow(panel,"gear","设置","›",false,this::settings);
  d.setContentView(panel);Window w=d.getWindow();w.setGravity(Gravity.START);w.setBackgroundDrawable(new ColorDrawable(0));w.setDimAmount(.4f);
  d.setOnDismissListener(ignored->{if(dialog==d)dialog=null;});d.setCanceledOnTouchOutside(true);d.show();w.setLayout(Math.min(dp(338),(int)(.82*a.getResources().getDisplayMetrics().widthPixels)),MATCH_PARENT);
  panel.setTranslationX(-w.getAttributes().width);
  panel.animate().translationX(0).setDuration(180).start();
  a.io.execute(()->{
   int unread=s.badgeCount();long[] n=s.totals();long count=s.commentCount(0);
   a.runOnUiThread(()->{
    if(a.store!=s||dialog!=d||!d.isShowing())return;
    total.setText("当前笔记库  ·  "+n[0]+" 篇笔记");
    add(content,label("  我的内容"),MATCH_PARENT,42);
    String[] labels={"我的批注","喜欢","本地收藏","Obsidian 书签","足迹"},symbols={"chat","heart","star","book","clock"};
    long[] counts={count,n[1],n[2],n[4],n[3]};
    for(int j=0;j<5;j++){
     int i=j;boolean selected=a.screen==ME&&tab==i||a.screen==1&&(i==3&&a.mode==4||i==4&&a.mode==2);
     menuRow(content,symbols[i],labels[i],""+counts[i],selected,()->{
      if(i<3)profile(i,true);else drawerFeed(i==3?4:2,"");
     });
    }
    drawerFollowing(content,d,s,unread);
   });
  });
 }
 List<String> history(){
  List<String> list=new ArrayList<>();
  try{org.json.JSONArray array=new org.json.JSONArray(a.prefs.getString(a.key+"-queries","[]"));for(int i=0;i<array.length();i++)list.add(array.getString(i));}catch(Exception ignored){}
  return list;
 }
 void remember(){
  if(term.isEmpty())return;
  List<String> h=history();h.remove(term);h.add(0,term);
  a.prefs.edit().putString(a.key+"-queries",new org.json.JSONArray(h.subList(0,Math.min(8,h.size()))).toString()).apply();
 }
 void openSearch(){
  tagFromSearch=false;searchFrom=a.screen;expanded=false;term="";scope=0;searchY=0;searchLimit=24;reverse=false;
  if(a.screen==ME)profileY=profileScroll.getScrollY();searchPage(true);
 }
 void searchPage(boolean focus){
  LinearLayout page=col(),bar=row();add(bar,icon("back",a.BLACK,"返回",a::onBackPressed),44,52);
  LinearLayout container=row();container.setBackground(a.bg(a.BG,22));a.spaceHorizontal(container,12);add(container,icon("search",a.GRAY,null,null),18,38);a.spaceHorizontal(container,FIELD_GAP);
  EditText input=field=new EditText(a);input.setSingleLine();input.setTextSize(15);input.setTextColor(a.BLACK);input.setHintTextColor(a.GRAY);input.setBackground(null);input.setPadding(0,0,0,0);input.setHint("搜笔记、属性、批注或标签");input.setText(term);input.setSelection(term.length());input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
  add(container,input,0,42);
  View clear=icon("close",a.GRAY,"清空输入",()->input.setText(""));clear.setContentDescription("清空输入");add(container,clear,32,40);add(bar,container,0,42);
  Runnable submit=()->{hideKeyboard();remember();loadResults();};
  add(bar,act("搜索",15,a.RED,submit),56,54);put(page,bar);
  searchScroll=new ScrollView(a);searchBody=col();searchScroll.addView(searchBody);add(page,searchScroll,MATCH_PARENT,0);
  a.show(page,SEARCH);
  input.setOnEditorActionListener((v,i,e)->{submit.run();return true;});
  input.addTextChangedListener(new Watch(){
   int ticket;Runnable pending=()->{if(field==input&&a.root==page&&ticket==revision)loadResults();};
   public void afterTextChanged(Editable e){
    cancelSearch();ticket=revision;expanded=false;term=e.toString().trim();searchY=0;searchLimit=24;clear.setVisibility(term.isEmpty()?View.GONE:View.VISIBLE);
    pendingInput=pending;input.removeCallbacks(pending);input.postDelayed(pending,210);
   }
  });
  clear.setVisibility(term.isEmpty()?View.GONE:View.VISIBLE);loadResults();
  if(focus)input.post(()->{if(a.root==page){input.requestFocus();((InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(input,InputMethodManager.SHOW_IMPLICIT);}});
 }
 void choose(String q){
  scope=0;field.setText(q);field.setSelection(q.length());hideKeyboard();remember();loadResults();
 }
 CharSequence highlight(String s,String q){
  SpannableString value=new SpannableString(s==null?"":s);
  if(!q.isEmpty()){
   java.util.regex.Matcher m=java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(q),java.util.regex.Pattern.CASE_INSENSITIVE).matcher(value);
   while(m.find())value.setSpan(new ForegroundColorSpan(a.RED),m.start(),m.end(),33);
  }
  return value;
 }
 void result(LinearLayout b,Row r,Comment c,String q){
  LinearLayout link=row(),info=col();pad(link,0,12);
  TextView title=text("",16,a.BLACK,true);title.setText(highlight(r.cardTitle(),q));ell(title,2);put(info,title);
  TextView excerpt=label("");String raw=c!=null?c.text:r.propertyHit!=null?r.propertyHit:r.summary;
  if(raw==null)raw="";
  int start=Math.max(0,raw.toLowerCase(Locale.ROOT).indexOf(q.toLowerCase(Locale.ROOT))-30);
  excerpt.setText(highlight((start>0?"…":"")+Notes.cut(raw.substring(Math.min(start,raw.length())),160),q));ell(excerpt,3);put(info,excerpt);
  TextView foot=label(c==null?r.path:r.folder+" · "+time(c));ell(foot,1);put(info,foot);add(link,info,0,WRAP_CONTENT);
  a.spaceHorizontal(link,10);add(link,thumb(r),66,72);put(b,link);line(b);
  link.setOnClickListener(v->{if(c==null)a.detail(r);else locate(c);});
 }
 void suggestions(LinearLayout b,List<String> picks,List<Row> recent){
  List<String> history=history();
  if(!history.isEmpty()){
   LinearLayout top=row();add(top,text("搜索历史",16,a.BLACK,true),0,46);
   add(top,act("清空",13,a.GRAY,()->new ViAlert(a).setTitle("清空搜索历史？").setNegativeButton("取消",null).setPositiveButton("清空",(d,i)->{a.prefs.edit().remove(a.key+"-queries").apply();loadResults();}).show()),48,46);put(b,top);
   LinearLayout chips=null;
   for(int i=0;i<history.size();i++){
    if(i%3==0){chips=row();put(b,chips);a.space(b,7);}
    String h=history.get(i);TextView chip=act(Notes.cut(h,9),13,a.BLACK,()->choose(h));ell(chip,1);round(chip,18);add(chips,chip,0,34);a.spaceHorizontal(chips,6);
   }
  }
  if(!picks.isEmpty()){
   LinearLayout top=row();add(top,text("猜你想找",16,a.BLACK,true),0,46);
   add(top,a.fitLabel(act("换一换",13,a.GRAY,()->{Collections.shuffle(picks);b.removeAllViews();suggestions(b,picks,recent);}),13),62,46);put(b,top);
   LinearLayout pair=null;
   for(int j=0;j<Math.min(picks.size(),6);j++){
    if(j%2==0){pair=row();put(b,pair);}
    String word=picks.get(j);LinearLayout one=row();add(one,text(""+(j+1),14,j<2?a.RED:a.GRAY,true),22,38);
    TextView title=text(word,14,a.BLACK,false);ell(title,1);add(one,title,0,38);one.setOnClickListener(v->choose(word));add(pair,one,0,40);
   }
  }
  if(!recent.isEmpty()){add(b,text("足迹",16,a.BLACK,true),MATCH_PARENT,48);cards(b,recent);}
  if(recent.isEmpty()&&picks.isEmpty())add(b,a.txt("输入关键词开始搜索",15,a.GRAY,false),MATCH_PARENT,120);
 }
 CancellationSignal queryStop;
 Runnable pendingInput;
 boolean expanded;
 void cancelSearch(){
  revision++;
  if(field!=null&&pendingInput!=null)field.removeCallbacks(pendingInput);
  if(queryStop!=null)queryStop.cancel();
  queryStop=null;
 }
 void loadResults(){
  if(a.screen!=SEARCH||searchBody==null)return;
  cancelSearch();
  int ticket=revision;Store s=a.store;LinearLayout body=searchBody;
  body.removeAllViews();
  if(!term.isEmpty())put(body,tabs(new String[]{"笔记","批注","标签"},scope,j->{
   scope=j;expanded=false;searchLimit=24;searchY=0;hideKeyboard();loadResults();
  }));
  LinearLayout list=col();pad(list,16,6);put(body,list);
  if(!term.isEmpty()){
   queryStop=new CancellationSignal();
   new SearchPage(list,s,queryStop).fetch(searchLimit,expanded);
   return;
  }
  a.io.execute(()->{
   if(ticket!=revision)return;
   List<String> tags=new ArrayList<>();
   List<Row> rows=s.query("review>0 ORDER BY review DESC,id DESC LIMIT 10");
   try(Cursor cur=s.db.rawQuery("SELECT t.tag FROM note_tag t JOIN item i ON i.id=t.note WHERE "+VISIBLE+" GROUP BY t.tag ORDER BY count(*) DESC LIMIT 18",null)){while(cur.moveToNext())tags.add(cur.getString(0));}
   if(ticket!=revision)return;
   if(tags.size()<6)for(Row r:s.query("1 ORDER BY mtime DESC LIMIT 6"))if(!tags.contains(r.cardTitle()))tags.add(r.cardTitle());
   a.covers.prepare(s,new ExcerptPicker(),rows,a.pivot);
   a.runOnUiThread(()->{
    if(a.store!=s||a.screen!=SEARCH||revision!=ticket)return;
    suggestions(list,tags,rows);
    searchScroll.post(()->{if(ticket==revision)searchScroll.scrollTo(0,searchY);});
   });
  });
 }
 final class SearchPage {
  final LinearLayout list,items=col();
  final Store store;
  final int which=scope;
  final String q=term;
  final boolean rev=reverse;
  final CancellationSignal stop;
  final TextView count=label("正在搜索…"),more;
  int quick,full;boolean initial=true;
  SearchPage(LinearLayout list,Store store,CancellationSignal stop){
   this.list=list;this.store=store;this.stop=stop;
   LinearLayout header=row();add(header,count,0,40);
   if(which!=2)add(header,a.fitLabel(inline(act(rev?"最早优先":"最近优先",13,a.GRAY,()->{reverse=!reverse;searchY=0;loadResults();}),"sort",16),13),80,40);
   put(list,header);put(list,items);
   more=act("查看更多",15,a.RED,()->fetch(24,which==0));
   add(list,more,MATCH_PARENT,54);more.setVisibility(View.GONE);
  }
  boolean live(){return !stop.isCanceled()&&a.store==store&&a.screen==SEARCH&&queryStop==stop;}
  void fetch(int take,boolean deep){
   if(!live())return;
   more.setEnabled(false);more.setText("正在加载…");
   int offset=quick,skip=full;
   a.io.execute(()->{
    if(stop.isCanceled())return;
    try{
     List<Row> notes=new ArrayList<>();List<Comment> comments=new ArrayList<>();List<String> tags=new ArrayList<>();
     if(which==0)notes.addAll(store.find(q,rev,take+1,offset,stop));
     else if(which==1)comments.addAll(store.comments(0,q,rev,take+1,offset,stop));
     else try(Cursor cur=store.db.rawQuery("SELECT DISTINCT t.tag FROM note_tag t JOIN item i ON i.id=t.note WHERE "+VISIBLE+" AND instr(lower(t.tag),lower(?))>0 ORDER BY t.tag LIMIT "+(take+1)+" OFFSET "+offset,new String[]{q.replaceFirst("^#","")},stop)){
      while(cur.moveToNext())tags.add(cur.getString(0));
     }
     int n=notes.size()+comments.size()+tags.size();
     a.runOnUiThread(()->{
      if(!live())return;
      for(int i=0;i<Math.min(n,take);i++){
       if(which==0)result(items,notes.get(i),null,q);
       else if(which==1)result(items,comments.get(i).row,comments.get(i),q);
       else{String tag=tags.get(i);menuRow(items,"hash",tag,"›",false,()->openTag(tag));}
      }
      quick+=Math.min(n,take);
      if(deep&&which==0&&n<=take){
       expanded=true;
       more.setVisibility(View.VISIBLE);more.setText("正在检索正文…");
       count.setText("快速匹配 "+quick+" 项");
       a.index.execute(()->bodies(Math.max(1,take-n),skip));
      }else finish(n>take,0,false);
     });
    }catch(OperationCanceledException ignored){}
    catch(android.database.sqlite.SQLiteException e){fail();}
   });
  }
  void bodies(int take,int skip){
   if(stop.isCanceled())return;
   try{
    FullText engine=new FullText(store,stop);
    long[] last={0};
    int pending=engine.build(n->{
     long now=SystemClock.uptimeMillis();if(now-last[0]<400)return;last[0]=now;
     a.runOnUiThread(()->{if(live())more.setText("正在索引正文 · 已处理 "+n+" 篇");});
    });
    List<Row> rows=engine.find(q,rev,take+1,skip);
    a.runOnUiThread(()->{
     if(!live())return;
     if(!rows.isEmpty()&&full==0)add(items,text("正文匹配",14,a.RED,true),MATCH_PARENT,42);
     for(int i=0;i<Math.min(rows.size(),take);i++)result(items,rows.get(i),null,q);
     full+=Math.min(rows.size(),take);finish(rows.size()>take,pending,true);
    });
   }catch(OperationCanceledException ignored){}
   catch(RuntimeException e){fail();}
  }
  void fail(){
   a.runOnUiThread(()->{if(live()){
    more.setVisibility(View.VISIBLE);more.setEnabled(true);more.setText("搜索未完成，点击重试");
   }});
  }
  void finish(boolean next,int pending,boolean searched){
   int shown=quick+full;
   boolean offer=which==0&&!searched&&q.length()<=FullText.OVERLAP;
   count.setText((next?"已显示 ":"找到 ")+shown+" 项"+(pending>0?" · "+pending+" 篇待读取":""));
   if(shown==0)count.setText(offer?"快速搜索暂无匹配":pending>0?"暂无匹配 · "+pending+" 篇待读取":"没有找到相关内容");
   more.setText("查看更多");more.setEnabled(true);
   more.setVisibility(next||offer?View.VISIBLE:View.GONE);
   more.setContentDescription(offer&&!next?"查看更多，搜索全文":"查看更多");
   if(offer&&!next)more.setText("查看更多 · 搜索全文");
   searchLimit=Math.max(24,shown);
   if(initial){
    initial=false;
    searchScroll.post(()->{if(live())searchScroll.scrollTo(0,searchY);});
   }
  }
 }
 void entering(){
  if(a.screen==2)return;
  a.history.clear();origin=a.screen;
  if(origin==CHANNEL)channelY=channelScroll.getScrollY();
  if(origin==ME)profileY=profileScroll.getScrollY();
  if(origin==SEARCH){remember();hideKeyboard();searchY=searchScroll.getScrollY();}
 }
 void returnFromSearch(){
  hideKeyboard();revision++;
  if(searchFrom==ME)profile(tab,false);else if(a.wall!=null&&a.wall.randomFeed&&a.home!=null){a.show(a.home,1);a.wall.redraw();}else a.feed(a.mode,false);
 }

 String nickname(){return a.prefs.getString(a.key+"nick","我");}
 ScrollView settingsScroll;
 LinearLayout group(LinearLayout body,String title){
  TextView h=label(title);h.setPadding(dp(6),dp(10),0,dp(6));put(body,h);
  LinearLayout b=col();b.setBackground(a.bg(a.WHITE,16));b.setClipToOutline(true);put(body,b);return b;
 }
 void settingDivider(LinearLayout b){
  View divider=new View(a);divider.setBackgroundColor(a.dark?0x1fffffff:0x10000000);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH_PARENT,1);
  lp.leftMargin=dp(14)+dp(24)+dp(ROW_GAP);b.addView(divider,lp);
 }
 // The name and its value normally share a baseline. Give a long value its own
 // line rather than squeezing both into narrow columns.
 void settingText(LinearLayout item,TextView name,TextView info,int gap,int trailing){
  int room=dp(a.getResources().getConfiguration().screenWidthDp-30-24-ROW_GAP-trailing)
   -item.getPaddingLeft()-item.getPaddingRight();
  float need=name.getPaint().measureText(name.getText().toString())+dp(gap)+info.getPaint().measureText(info.getText().toString());
  if(info.length()>0&&need>room){
   LinearLayout copy=col();put(copy,name);a.space(copy,2);put(copy,info);add(item,copy,0,WRAP_CONTENT);
  }else{
   add(item,name,WRAP_CONTENT,WRAP_CONTENT);a.spaceHorizontal(item,gap);
   info.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);add(item,info,0,WRAP_CONTENT);
  }
 }
 LinearLayout option(LinearLayout b,String symbol,String title,String value,Runnable run){
  if(b.getChildCount()>0)settingDivider(b);
  LinearLayout item=row();item.setMinimumHeight(dp(56));item.setPadding(dp(14),dp(10),dp(10),dp(10));
  item.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x207e7e88),null,new ColorDrawable(-1)));
  if(symbol==null)a.spaceHorizontal(item,24);else add(item,tintIcon(symbol),24,28);a.spaceHorizontal(item,ROW_GAP);
  TextView info=label(value);ell(info,2);
  settingText(item,text(title,15,a.BLACK,false),info,8,23);
  add(item,icon("arrow",a.GRAY,null,null),23,26);
  item.setOnClickListener(v->run.run());put(b,item);return item;
 }
 static final int RELINK=14;
 Recovery recovery;
 void openRecovery(){
  if(pendingClear!=null){a.toast("已有清除任务，请稍候");return;}
  if(a.screen==ME)profileY=profileScroll.getScrollY();
  recovery=new Recovery();recovery.open(null);
 }
 void recoveryHint(LinearLayout parent,long count){
  if(count==0)return;
  LinearLayout hint=row();pad(hint,12,4);hint.setBackground(a.bg(a.soft,14));
  add(hint,tintIcon("link"),21,38);a.spaceHorizontal(hint,8);
  add(hint,text(count+" 篇笔记未找到",14,a.BLACK,false),0,WRAP_CONTENT);
  add(hint,text("重新链接",14,a.RED,true),WRAP_CONTENT,40);
  add(hint,icon("arrow",a.RED,null,null),19,40);
  hint.setOnClickListener(v->openRecovery());put(parent,hint);
 }
 // The undo timer belongs to the active vault, not a particular list view.
 PendingClear pendingClear;
 final class PendingClear implements Runnable{
  final Store owner=a.store;
  final Removal request;
  final LinearLayout bar=row();
  final TextView message=text("",14,a.BLACK,true);
  long remaining=8000,deadline;
  boolean running;
  PendingClear(Removal r){
   request=r;
   bar.setBackground(a.bg(a.WHITE,18));bar.setElevation(dp(6));pad(bar,14,4);
   add(bar,message,0,48);add(bar,act("撤销",15,a.RED,this::undo),64,48);
  }
  void mount(){
   if(running||bar.getParent()!=null)return;
   if(recovery!=null&&recovery.busy&&a.root==recovery.page){
    put(recovery.tools,bar);return;
   }
   FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT,Gravity.BOTTOM);
   lp.setMargins(dp(14),0,dp(14),dp(a.screen==3?14:82));
   a.host.addView(bar,lp);
  }
  void detach(){
   if(bar.getParent() instanceof ViewGroup)((ViewGroup)bar.getParent()).removeView(bar);
  }
  void pause(){
   a.host.removeCallbacks(this);
   if(deadline!=0){remaining=Math.max(0,deadline-SystemClock.elapsedRealtime());deadline=0;}
  }
  void resume(){
   if(running||deadline!=0||pendingClear!=this)return;
   deadline=SystemClock.elapsedRealtime()+remaining;run();
  }
  public void run(){
   if(pendingClear!=this||owner!=a.store||running||!a.active)return;
   long left=deadline-SystemClock.elapsedRealtime();
   if(left>0){
    mount();message.setText((left+999)/1000+" 秒后清除 "+request.entries.size()+" 条记录");
    a.host.postDelayed(this,Math.min(1000,left));return;
   }
   running=true;detach();
   if(recovery!=null)recovery.heading.setText("正在核对笔记库…");
   if(!a.granted(owner.tree)){finish("请重新授权笔记库后再检查");return;}
   a.index.execute(()->{
    String result;
    try{
     int count=owner.checkMissing(request);
     result="已清除 "+count+" 条记录"+(count<request.entries.size()?"，已跳过状态变化的记录":"");
    }catch(Exception e){result="未能完整核对笔记库，未清除记录";}
    String feedback=result;a.runOnUiThread(()->finish(feedback));
   });
  }
  void undo(){
   if(pendingClear!=this||running)return;
   pause();detach();pendingClear=null;
   if(recovery!=null&&recovery.busy){
    recovery.busy=false;recovery.list.setEnabled(true);recovery.input.setEnabled(true);
    recovery.showTools();recovery.load(false);
   }
   a.toast("已撤销，记录已保留");
  }
  void finish(String result){
   if(pendingClear!=this||owner!=a.store)return;
   pendingClear=null;a.toast(result);
   if(a.wall!=null)a.wall.dirty=true;
   if(recovery!=null){
    recovery.busy=false;recovery.managing=false;recovery.chosen.clear();
    recovery.previous="";recovery.first=recovery.top=0;recovery.open(null);
   }else if(a.screen==ME)refreshMine();
   else if(a.screen==1&&a.wall!=null){
    if(a.wall.linkHint!=null)a.wall.linkHint.run();
    if(a.mode==2||a.mode==6||a.mode==7)a.wall.reload(a.wall.requestedSeed);
   }
  }
 }
 class Recovery{
  final Store s=a.store;
  final int from=a.screen;
  LinkNote old;
  LinearLayout page;
  EditText input;
  ListView list;
  TextView heading,empty;
  final ArrayList<LinkNote> notes=new ArrayList<>();
  String previous="";
  int first,top;
  volatile int ticket;
  boolean busy,more;
  boolean managing,expanded;
  final HashSet<Long> chosen=new HashSet<>();
  LinearLayout quick,tools;
  TextView manage,remove;

  void menu(LinkNote note){
   hideKeyboard();
   LinearLayout box=sheet("管理本地记录");
   TextView file=text(note.path,14,a.GRAY,false);pad(file,12,8);put(box,file);
   option(box,"link","重新链接","",()->{dismiss();open(note);});
   option(box,"sync","重新检查","",()->{dismiss();verify();});
   if(note.comments>0)option(box,"chat","查看批注",note.comments+" 条",()->comments(note,0));
   TextView clear=act("清除本地记录",15,0xffe64a61,()->{dismiss();prepare(Collections.singleton(note.id),false);});
   add(box,clear,MATCH_PARENT,50);cancel(box);present(box,false);
  }
  void comments(LinkNote note,int offset){
   LinearLayout box=sheet("批注");present(box,false);Dialog current=dialog;
   a.io.execute(()->{
    List<String> comments=s.missingComments(note.id,offset);
    a.runOnUiThread(()->{
     if(dialog!=current||a.root!=page)return;
     if(comments.isEmpty())put(box,label("没有可显示的批注"));
     for(String value:comments.subList(0,Math.min(16,comments.size()))){
      TextView content=text(value,16,a.BLACK,false);pad(content,8,8);content.setTextIsSelectable(true);put(box,content);
      TextView copy=act("复制批注",14,a.RED,()->{
       ClipboardManager clipboard=(ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
       ClipData clip=ClipData.newPlainText("kukuO 批注",value);
       PersistableBundle extras=new PersistableBundle();extras.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(extras);
       clipboard.setPrimaryClip(clip);a.toast("批注已复制");
      });add(box,copy,MATCH_PARENT,44);line(box);
     }
     if(offset>0)add(box,act("上一页",14,a.RED,()->comments(note,offset-16)),MATCH_PARENT,44);
     if(comments.size()>16)add(box,act("下一页",14,a.RED,()->comments(note,offset+16)),MATCH_PARENT,44);
     add(box,act("完成",15,a.BLACK,()->menu(note)),MATCH_PARENT,46);
    });
   });
  }
  void showTools(){
   tools.removeAllViews();
   manage.setText(managing?"取消":"管理");
   if(!managing)return;
   line(tools);
   LinearLayout picks=row(),actions=row();pad(actions,14,8);
   add(picks,act("全选",14,a.RED,()->select(0)),0,44);
   add(picks,act("仅足迹",14,a.RED,()->select(1)),0,44);
   add(picks,act("无批注",14,a.RED,()->select(2)),0,44);
   add(picks,act("全不选",14,a.GRAY,()->{chosen.clear();selection();}),0,44);
   put(tools,picks);
   add(actions,act("重新检查",15,a.RED,()->verify()),0,46);
   remove=act("",15,0xffe3445b,()->prepare(new HashSet<>(chosen),false));
   remove.setBackground(a.bg(a.dark?0xff402832:0xffffeff2,22));add(actions,remove,0,46);
   put(tools,actions);selection();
  }
  void selection(){
   if(managing){
    remove.setText("清除所选（"+chosen.size()+"）");
    remove.setEnabled(!chosen.isEmpty());remove.setAlpha(chosen.isEmpty()?.45f:1f);
   }
   adapter.notifyDataSetChanged();
  }
  void select(int type){
   if(busy)return;
   String query=input.getText().toString().trim();int token=ticket;
   a.io.execute(()->{
    Removal found=s.removal(null,query,type==1,type==2);
    a.runOnUiThread(()->{
     if(a.root!=page||!managing||ticket!=token||busy)return;
     chosen.clear();chosen.addAll(found.entries.keySet());selection();
    });
   });
  }
  void overview(int plain,boolean filtering){
   quick.removeAllViews();quick.setVisibility(View.GONE);
   if(old!=null||filtering||managing||plain==0)return;
   quick.setVisibility(View.VISIBLE);
   LinearLayout strip=row();pad(strip,12,4);strip.setBackground(a.bg(a.soft,14));
   add(strip,tintIcon("clock"),20,40);a.spaceHorizontal(strip,8);
   add(strip,text("失效足迹 · "+plain,15,a.BLACK,true),0,WRAP_CONTENT);
   add(strip,act("一键清除",14,a.RED,()->prepare(null,true)),78,44);put(quick,strip);
   add(quick,act(expanded?"收起普通足迹":"查看失效足迹（"+plain+"）",13,a.GRAY,()->{
    expanded=!expanded;first=top=0;load(false);
   }),MATCH_PARENT,40);
  }
  void prepare(Set<Long> ids,boolean plain){
   if(busy)return;
   hideKeyboard();busy=true;
   a.io.execute(()->{
    Removal request=s.removal(ids,"",plain,false);
    a.runOnUiThread(()->{
     if(a.root!=page)return;
     busy=false;
     int count=request.entries.size();
     if(count==0){a.toast("没有符合条件的记录");load(false);return;}
     askClear(request,plain);
    });
   });
  }
  void askClear(Removal request,boolean plain){
   int count=request.entries.size();
   LinearLayout box=sheet("");a.space(box,10);
   LinearLayout title=row();
   FrameLayout badge=new FrameLayout(a);badge.setBackground(a.bg(a.soft,14));
   badge.addView(tintIcon(plain?"clock":"trash"),new FrameLayout.LayoutParams(dp(23),dp(23),Gravity.CENTER));
   add(title,badge,44,44);a.spaceHorizontal(title,12);
   TextView titleText=text(plain?"清除 "+count+" 条失效足迹？":"清除 "+count+" 篇笔记的本地记录？",18,a.BLACK,true);
   add(title,titleText,0,WRAP_CONTENT);put(box,title);a.space(box,16);
   LinearLayout panel=col();pad(panel,14,13);round(panel,14);
   TextView scope=text(plain?"仅清除普通足迹和自动封面。喜欢、收藏、批注、手动封面及书签关联的记录都会保留。":
    "将清除所选笔记的足迹、喜欢、收藏和封面设置。",15,a.BLACK,false);
   scope.setLineSpacing(0,1.25f);put(panel,scope);
   if(request.comments>0){a.space(panel,8);put(panel,text("同时删除 "+request.comments+" 条批注",15,a.dark?0xffff95af:0xffbd284c,true));}
   put(box,panel);a.space(box,14);
   TextView note=label("不修改笔记库文件。确认后 8 秒内可以撤销。");note.setLineSpacing(0,1.2f);put(box,note);
   a.space(box,18);LinearLayout actions=row();
   TextView cancel=act("取消",15,a.BLACK,Experience.this::dismiss);round(cancel,22);add(actions,cancel,0,48);a.spaceHorizontal(actions,12);
   TextView clear=act(plain?"清除足迹":"清除记录",15,a.dark?0xffff95af:0xffbd284c,()->{dismiss();delay(request);});
   clear.setBackground(a.bg(a.dark?0xff482636:0xffffedf2,22));add(actions,clear,0,48);
   put(box,actions);a.space(box,6);present(box,false);
  }
  void delay(Removal request){
   if(busy||a.root!=page||a.store!=s||pendingClear!=null)return;
   busy=true;cancelQuery();tools.removeAllViews();list.setEnabled(false);input.setEnabled(false);quick.setVisibility(View.GONE);
   pendingClear=new PendingClear(request);pendingClear.resume();
  }
  void verify(){
   if(busy||a.root!=page||a.store!=s)return;
   if(!a.granted(s.tree)){a.toast("请重新授权笔记库后再检查");managing=false;chosen.clear();open(null);return;}
   hideKeyboard();cancelQuery();busy=true;tools.removeAllViews();quick.setVisibility(View.GONE);
   heading.setText("正在核对笔记库…");input.setEnabled(false);list.setEnabled(false);
   a.index.execute(()->{
    String message;
    try{
     s.checkMissing(null);message="已重新检查笔记库";
    }catch(Exception e){message="未能完整核对笔记库，未清除记录";}
    String result=message;
    a.runOnUiThread(()->{
     if(a.root!=page||a.store!=s)return;
     a.toast(result);busy=false;a.wall=null;a.home=null;chosen.clear();managing=false;previous="";first=top=0;open(null);
    });
   });
  }
  final Runnable search=()->load(false);
  CancellationSignal pending;
  void cancelQuery(){
   ticket++;a.host.removeCallbacks(search);
   if(pending!=null)pending.cancel();
   pending=null;
  }
  void back(){
   if(pendingClear!=null){managing=false;old=null;}
   else if(busy)return;
   if(managing){managing=false;chosen.clear();showTools();load(false);return;}
   hideKeyboard();cancelQuery();
   if(from==2){a.detail(a.history.removeLast());return;}
   if(old!=null){open(null);return;}
   if(from==ME)profile(tab,false);else if(from==3)preferences();else a.feed(a.mode,false);
  }
  void open(LinkNote source){
   hideKeyboard();cancelQuery();
   if(source!=null&&input!=null){
    previous=input.getText().toString();first=list.getFirstVisiblePosition();
    top=list.getChildCount()==0?0:list.getChildAt(0).getTop();
   }
   old=source;notes.clear();more=false;page=col();page.setBackgroundColor(a.WHITE);
   LinearLayout bar=row();add(bar,icon("back",a.BLACK,"返回",this::back),50,52);
   add(bar,a.txt(old==null?"重新链接笔记":"选择对应笔记",18,a.BLACK,true),0,52);
   manage=act("管理",15,a.RED,()->{
    if(busy)return;
    hideKeyboard();managing=!managing;chosen.clear();first=top=0;showTools();load(false);
   });
   if(old==null)add(bar,manage,56,52);else a.spaceHorizontal(bar,50);
   put(page,bar);
   LinearLayout head=col();pad(head,16,6);put(page,head);
   if(old!=null){
    LinearLayout origin=col();pad(origin,14,12);origin.setBackground(a.bg(a.soft,14));
    put(origin,text("原笔记",12,a.RED,true));describe(origin,old,2);put(head,origin);a.space(head,12);
   }
   LinearLayout field=row();round(field,14);pad(field,10,0);add(field,icon("search",a.GRAY,null,null),24,44);
   input=new EditText(a);input.setSingleLine();input.setBackground(null);input.setTextSize(15);
   input.setHint(old==null?"搜索未找到的笔记":"搜索文件名、路径或摘要");
   input.setHintTextColor(a.GRAY);input.setTextColor(a.BLACK);pad(input,8,2);
   if(old==null)input.setText(previous);
   add(field,input,0,46);
   View clear=icon("close",a.GRAY,"清空搜索",()->input.setText(""));
   clear.setVisibility(input.length()==0?View.GONE:View.VISIBLE);add(field,clear,38,44);
   put(head,field);quick=col();quick.setPadding(0,dp(10),0,0);quick.setVisibility(View.GONE);put(head,quick);heading=label("正在查找…");add(head,heading,MATCH_PARENT,39);
   list=new ListView(a);list.setDivider(new ColorDrawable(a.dark?0x22ffffff:0x10000000));list.setDividerHeight(1);
   list.setAdapter(adapter);add(page,list,MATCH_PARENT,0);
   empty=a.txt("",15,a.GRAY,false);pad(empty,28,12);add(page,empty,MATCH_PARENT,0);list.setEmptyView(empty);
   tools=col();put(page,tools);showTools();
   list.setOnItemClickListener((p,v,i,id)->{
    if(busy)return;
    if(i==notes.size()){load(true);return;}
    LinkNote n=notes.get(i);
    if(managing){if(!chosen.add(n.id))chosen.remove(n.id);selection();}
    else if(old==null)open(n);else confirm(n);
   });
   input.setOnEditorActionListener((v,id,event)->{hideKeyboard();return true;});
   input.addTextChangedListener(new Watch(){public void afterTextChanged(Editable e){
    clear.setVisibility(e.length()==0?View.GONE:View.VISIBLE);
    cancelQuery();first=top=0;if(managing){chosen.clear();selection();}a.host.postDelayed(search,180);
   }});
   a.show(page,RELINK);load(false);
  }
  void describe(LinearLayout box,LinkNote n,int lines){
   TextView name=text(n.name(),16,a.BLACK,true);ell(name,lines);put(box,name);a.space(box,4);
   TextView path=label(n.path);ell(path,lines);put(box,path);
   if(!TextUtils.isEmpty(n.summary)){a.space(box,5);TextView excerpt=text(n.summary,14,a.GRAY,false);ell(excerpt,lines);put(box,excerpt);}
  }
  final BaseAdapter adapter=new BaseAdapter(){
   public int getCount(){return notes.size()+(more?1:0);}
   public Object getItem(int i){return i<notes.size()?notes.get(i):null;}
   public long getItemId(int i){return i;}
   public View getView(int i,View recycled,ViewGroup parent){
    if(i==notes.size()){TextView next=a.txt("查看更多",15,a.RED,true);pad(next,12,16);return next;}
    LinkNote n=notes.get(i);LinearLayout item=row();pad(item,16,13);
    LinearLayout words=col();
    if(!n.reason.isEmpty()){put(words,text(n.reason,12,a.RED,true));a.space(words,4);}
    describe(words,n,1);add(item,words,0,WRAP_CONTENT);a.spaceHorizontal(item,8);
    if(managing){
     boolean selected=chosen.contains(n.id);
     TextView mark=a.txt(selected?"✓":"",16,a.WHITE,true);
     GradientDrawable circle=a.bg(selected?a.RED:a.WHITE,16);circle.setStroke(dp(1),selected?a.RED:a.GRAY);
     mark.setBackground(circle);mark.setContentDescription(selected?"已选择":"未选择");add(item,mark,25,25);
    }else if(old==null){
     View moreIcon=icon("more",a.GRAY,"管理 "+n.name(),()->{if(!busy)menu(n);});
     moreIcon.setFocusable(false);add(item,moreIcon,46,46);
    }else add(item,icon("arrow",a.GRAY,null,null),22,42);
    return item;
   }
  };
  void load(boolean append){
   if(a.root!=page||a.store!=s||busy)return;
   cancelQuery();CancellationSignal stop=pending=new CancellationSignal();
   int t=ticket,offset=append?notes.size():0;String q=input.getText().toString().trim();
   LinkNote source=old;boolean all=expanded||managing||!q.isEmpty();
   a.io.execute(()->{
    if(ticket!=t)return;
    List<LinkNote> found;
    int plain=source==null&&!append&&q.isEmpty()?s.plainCount():0;
    try{found=s.linkChoices(source,q,offset,stop,all);}catch(OperationCanceledException canceled){return;}
    a.runOnUiThread(()->{
     if(ticket!=t||a.root!=page||a.store!=s)return;
     if(!append)notes.clear();more=found.size()>LINK_PAGE;
     notes.addAll(found.subList(0,Math.min(LINK_PAGE,found.size())));
     if(!append)overview(plain,!q.isEmpty());
     heading.setText(!q.isEmpty()?"搜索结果":source!=null?"可能是原笔记 · 按匹配程度排列":all?"全部失效记录":"待重新链接");
     empty.setText(!q.isEmpty()?"没有找到匹配的笔记，试试其他关键词":source==null?"没有待链接的记录\n\n刚移动过文件？请在设置中重新扫描笔记库。":"当前库没有可选笔记");
     if(plain>0&&!all&&notes.isEmpty()){heading.setText("");empty.setText("没有其他待处理记录");}
     adapter.notifyDataSetChanged();
     if(!append)list.setSelectionFromTop(source==null?first:0,source==null?top:0);
    });
   });
  }
  void confirm(LinkNote target){
   hideKeyboard();LinearLayout box=sheet("确认重新链接");
   put(box,label("原文件"));put(box,text(old.path,15,a.BLACK,true));a.space(box,14);
   put(box,text("链接到",13,a.RED,true));put(box,text(target.path,15,a.BLACK,true));a.space(box,14);
   TextView info=label("合并足迹、喜欢、收藏和批注。分组或手动封面冲突时，保留目标笔记的设置。仅更新本地记录，不修改原文件。合并后无法撤销。");
   pad(info,12,12);round(info,12);put(box,info);a.space(box,12);
   add(box,button("确认链接",()->apply(target)),MATCH_PARENT,48);cancel(box);present(box,false);
  }
  void apply(LinkNote target){
   if(busy||a.root!=page||a.store!=s)return;
   LinkNote source=old;busy=true;cancelQuery();dismiss();heading.setText("正在核对文件…");
   a.index.execute(()->{
    String result;
    try{result=s.manualLink(source,target)?null:"文件状态已变化，请重新扫描笔记库";}
    catch(LinkFailure e){result=e.getMessage();}
    catch(IOException e){result="文件暂时无法读取，请稍后重试";}
    catch(android.database.sqlite.SQLiteFullException e){result="本机存储空间不足，请释放空间后重试";}
    catch(RuntimeException e){result="本地记录合并失败，请重试";}
    String error=result;
    List<Row> linked=error==null&&from==2?s.query("id=?",Long.toString(target.id)):Collections.emptyList();
    a.runOnUiThread(()->{
     busy=false;if(a.root!=page||a.store!=s)return;
     if(error!=null){a.toast(error);load(false);return;}
     a.toast("已链接到「"+target.name()+"」");
     if(!linked.isEmpty()){
      if(a.wall!=null)a.wall.dirty=true;
      a.history.removeLast();a.detail(linked.get(0));return;
     }
     a.wall=null;a.home=null;
     previous="";first=top=0;open(null);
    });
   });
  }
 }
 static final int INTERESTS=13;
 class InterestPage{
  final Store s=a.store;
  int min=Interests.threshold(s),limit=16;
  boolean tag;
  Map<String,Integer> rules=Interests.read(s),dirs,topics;
  LinearLayout page=col(),body=col(),list=col(),scopes=col();
  ScrollView scroll=new ScrollView(a);
  TextView threshold,reset;
  EditText query=new EditText(a);
  void open(){
   page.setBackgroundColor(a.BG);
   LinearLayout bar=row();add(bar,icon("back",a.BLACK,"返回",a::onBackPressed),54,54);
   add(bar,a.txt("推荐偏好",18,a.BLACK,true),0,54);
   reset=act("重置",14,a.RED,this::restore);add(bar,reset,54,54);put(page,bar);
   scroll.addView(body);scroll.setVerticalScrollBarEnabled(false);add(page,scroll,MATCH_PARENT,0);pad(body,16,10);
   LinearLayout card=col();card.setBackground(a.bg(a.WHITE,16));pad(card,16,13);
   LinearLayout top=row();add(top,text("偏好生效门槛",16,a.BLACK,true),0,46);
   threshold=act("",15,a.RED,this::change);threshold.setBackground(a.bg(a.soft,14));pad(threshold,12,0);add(top,threshold,WRAP_CONTENT,40);put(card,top);
   a.space(card,6);put(card,label("只影响「发现 → 全部」的随机推荐。低于门槛的分类不参与加权，已设偏好会保留。"));put(body,card);
   a.space(body,8);put(body,scopes);a.space(body,12);
   query.setSingleLine();query.setTextSize(15);query.setTextColor(a.BLACK);query.setHintTextColor(a.GRAY);
   query.setBackground(a.bg(a.WHITE,14));pad(query,14,0);add(body,query,MATCH_PARENT,46);
   query.addTextChangedListener(new Watch(){public void afterTextChanged(Editable e){limit=16;render();}});
   a.space(body,12);put(body,list);put(list,label("正在统计当前库…"));
   a.space(body,6);put(body,label("按笔记所在的直接文件夹和完整标签分别统计。多项偏好取平均值，修改自动保存，下批推荐生效。"));a.space(body,24);
   threshold.setText("满 "+min+" 篇  ›");a.show(page,INTERESTS);
   a.io.execute(()->{
    Map<String,Integer> d=s.directories(false),t=s.tagCounts(false);
    a.runOnUiThread(()->{
     if(a.root!=page||a.store!=s)return;
     dirs=d;topics=t;tag=count(d)==0&&count(t)>0;refresh();
    });
   });
  }
  long count(Map<String,Integer> entries){return entries.values().stream().filter(n->n>=min).count();}
  void save(){Interests.save(s,min,rules);}
  void refresh(){
   threshold.setText("满 "+min+" 篇  ›");
   if(dirs==null)return;
   scopes.removeAllViews();
   put(scopes,tabs(new String[]{"文件夹 "+count(dirs),"标签 "+count(topics)},tag?1:0,i->{tag=i==1;refresh();}));
   query.setHint(tag?"搜索标签":"搜索文件夹");query.setText("");
  }
  void change(){
   EditText input=new EditText(a);input.setInputType(InputType.TYPE_CLASS_NUMBER);input.setText(""+min);input.selectAll();
   LinearLayout wrap=col();pad(wrap,22,6);put(wrap,input);
   AlertDialog d=new ViAlert(a).setTitle("最低笔记数").setMessage("每个分类至少 2 篇，默认 1000 篇。").setView(wrap)
    .setNeutralButton("用默认值",(v,i)->{min=Interests.DEFAULT;save();refresh();})
    .setPositiveButton("确定",null).setNegativeButton("取消",null).show();
   d.getButton(-1).setOnClickListener(v->{
    int n=0;try{n=Integer.parseInt(input.getText().toString());}catch(NumberFormatException ignored){}
    if(n<2){input.setError("请输入至少为 2 的整数");return;}
    min=n;save();refresh();d.dismiss();
   });
  }
  void restore(){
   new ViAlert(a).setTitle("重置本库推荐偏好？").setMessage("文件夹和标签全部恢复默认推荐，门槛恢复为 1000 篇。")
    .setNegativeButton("取消",null).setPositiveButton("重置",(v,i)->{rules.clear();min=Interests.DEFAULT;save();refresh();}).show();
  }
  void render(){
   if(dirs==null)return;
   list.removeAllViews();String q=query.getText().toString().trim().toLowerCase(Locale.ROOT);
   if(tag&&q.startsWith("#"))q=q.substring(1);
   Map<String,Integer> items=tag?topics:dirs;
   ArrayList<String> keys=new ArrayList<>();
   for(String k:items.keySet())if(items.get(k)>=min&&(tag?k:folderName(k)).toLowerCase(Locale.ROOT).contains(q))keys.add(k);
   keys.sort((l,r)->Integer.compare(items.get(r),items.get(l)));
   if(keys.isEmpty()){
    boolean empty=count(items)==0;
    add(list,a.txt(empty?"暂无满 "+min+" 篇的"+(tag?"标签":"文件夹"):"没有匹配的结果",15,a.GRAY,false),MATCH_PARENT,76);
    if(empty&&min>2)add(list,act("调整门槛",15,a.RED,this::change),MATCH_PARENT,48);
   }
   for(int i=0;i<Math.min(limit,keys.size());i++){
    String k=keys.get(i),key=(tag?"#":"/")+k,name=tag?k:folderName(k);
    LinearLayout card=col(),head=row(),track=row();pad(card,12,12);card.setBackground(a.bg(a.WHITE,16));
    add(head,icon(tag?"hash":"folder",a.RED,null,null),26,34);a.spaceHorizontal(head,6);
    TextView title=text(name,15,a.BLACK,true);ell(title,3);add(head,title,0,WRAP_CONTENT);
    a.spaceHorizontal(head,6);add(head,label(items.get(k)+" 篇"),WRAP_CONTENT,34);
    put(card,head);a.space(card,8);track.setBackground(a.bg(a.BG,12));pad(track,3,3);
    levels(track,key,name);put(card,track);put(list,card);a.space(list,10);
   }
   if(keys.size()>limit)add(list,act("显示更多",14,a.RED,()->{limit+=16;render();}),MATCH_PARENT,48);
  }
  void levels(LinearLayout track,String key,String name){
   track.removeAllViews();
   String[] names={"更少","较少","默认","较多","更多"};
   for(int j=0;j<5;j++){
    int level=j;boolean on=rules.getOrDefault(key,2)==j;
    TextView v=act(names[j],14,on?a.RED:a.GRAY,()->{
     if(level==2)rules.remove(key);else rules.put(key,level);
     save();levels(track,key,name);
    });
    v.setSelected(on);v.setContentDescription(name+"，"+names[j]+"，"+Interests.WEIGHTS[j]+" 倍");
    if(on)v.setBackground(a.bg(a.WHITE,10));
    add(track,v,0,44);
   }
  }
 }
 void topicSwitch(LinearLayout box,Store db,int source,String symbol,String name,String hint){
  if(box.getChildCount()>0)settingDivider(box);
  LinearLayout item=row(),copy=col();pad(item,14,9);
  add(item,tintIcon(symbol),24,32);a.spaceHorizontal(item,ROW_GAP);
  put(copy,text(name,15,a.BLACK,false));a.space(copy,4);put(copy,label(hint));
  add(item,copy,0,WRAP_CONTENT);a.spaceHorizontal(item,8);
  Switch toggle=a.toggle("话题来源 · "+name,(db.topicSources()&source)!=0);
  add(item,toggle,WRAP_CONTENT,48);item.setOnClickListener(v->toggle.toggle());put(box,item);
  LinearLayout level=col();
  LinearLayout entry=option(level,null,name+"最小层级","第 "+db.minDepth(source)+" 层起",()->depthPicker(db,source,name));
  entry.setTag("depth-"+source);
  int n=db.rankDepth(source);
  String exact=source==Store.TAGS?"完整标签":"完整路径";
  option(level,null,"榜单"+name+"层级",n==0?"自动":n<0?exact:"第 "+n+" 层",()->rankPicker(db,source,name));
  toggle.setTag("topic-"+source);
  toggle.setOnCheckedChangeListener((btn,on)->{
   int current=db.topicSources(),next=on?current|source:current&~source;
   if(next==0){btn.setChecked(true);a.toast("请至少保留一种话题来源");return;}
   level.setVisibility(on?View.VISIBLE:View.GONE);
   db.setTopicSources(next);a.clearTopics();a.topicSearch="";a.hotExpanded=false;
  });
  level.setVisibility(toggle.isChecked()?View.VISIBLE:View.GONE);put(box,level);
 }
 void heatPicker(Store db){
  LinearLayout body=sheet("热门话题灵敏度");
  put(body,label("仅影响当前库的 7 天榜和 30 天榜，标签和文件夹共用。"));
  a.space(body,12);
  for(Store.Heat h:Store.Heat.values()){
   boolean selected=h==db.heat();
   LinearLayout item=row(),copy=col();pad(item,14,12);
   TextView name=text(h.label+(h==Store.Heat.STANDARD?"（默认）":""),16,selected?a.RED:a.BLACK,true);
   put(copy,name);a.space(copy,4);
   put(copy,label("至少 "+h.minimum+" 篇，比上期多至少 "+h.gain+" 篇"));
   add(item,copy,0,WRAP_CONTENT);a.spaceHorizontal(item,8);
   if(selected){item.setBackground(a.bg(a.soft,14));View mark=icon("check",a.RED,null,null);mark.setSelected(true);add(item,mark,22,30);}
   item.setSelected(selected);item.setTag("heat-"+h.name());
   item.setOnClickListener(v->{
    dismiss();if(db!=a.store||h==db.heat())return;
    db.setHeat(h);a.clearTopics();a.hotExpanded=false;a.topicSearch="";preferences();
   });
   put(body,item);
  }
  a.space(body,10);put(body,label("更新篇数还需达到上期的 1.5 倍。同一篇笔记重复修改只计一次。总榜不受影响。"));
  cancel(body);present(body,false);
 }
 final class DepthControl {
  final LinearLayout bar=row();
  final TextView shown=a.txt("",15,a.BLACK,true);
  final View minus=step(-1),plus=step(1);
  int level;
  DepthControl(int depth){
   bar.setGravity(Gravity.CENTER);pad(bar,0,8);
   add(bar,minus,48,48);add(bar,shown,114,52);add(bar,plus,48,48);set(depth);
  }
  View step(int delta){
   TextView button=act(delta<0?"−":"＋",20,a.RED,()->set(level+delta));
   button.setContentDescription(delta<0?"减少层级":"增加层级");
   button.setBackground(a.bg(a.soft,14));
   button.setOnLongClickListener(v->{
    new Runnable(){
     public void run(){
      if(v.isPressed()&&v.isEnabled()&&v.isShown()&&v.isAttachedToWindow()){
       set(level+delta);v.postDelayed(this,85);
      }
     }
    }.run();
    return true;
   });
   return button;
  }
  void set(int n){
   level=Math.max(1,Math.min(Store.MAX_DEPTH,n));shown.setText("第 "+level+" 层");
   minus.setEnabled(level>1);plus.setEnabled(level<Store.MAX_DEPTH);
   minus.setAlpha(minus.isEnabled()?1f:.38f);plus.setAlpha(plus.isEnabled()?1f:.38f);
  }
 }
 void rankPicker(Store db,int source,String name){
  boolean folder=source==Store.FOLDERS;
  LinearLayout body=sheet("榜单"+name+"层级");
  int depth=db.rankDepth(source);
  put(body,label(folder?"仅影响热门话题榜。文件夹关注仍包含子文件夹。":"仅影响热门话题榜。每篇笔记在同一话题下只计一次。"));
  a.space(body,12);
  LinearLayout[] choices=new LinearLayout[3];
  DepthControl picker=new DepthControl(depth);LinearLayout center=picker.bar;
  int[] mode={Integer.compare(depth,0)};
  String[] names={"自动","固定层级",folder?"完整路径":"完整标签"};
  String[] hints=folder?new String[]{"优先显示达标的子文件夹。子文件夹都未达标时，再看父文件夹。","把更深的文件夹汇总到所选层，跳过较浅的文件夹。根目录算第 1 层。","各文件夹只统计直属笔记，不重复计入子文件夹的笔记。"}:new String[]{"优先显示达标的子标签。子标签都未达标时，合并到父级再判断。","按所选层级合并更深的标签，跳过较浅的标签。","按笔记中的完整标签分别统计，不合并。"};
  Runnable paint=()->{
   for(int i=0;i<3;i++){
    boolean selected=mode[0]==(i==2?-1:i);
    LinearLayout line=choices[i];
    ((TextView)line.getChildAt(0)).setTextColor(selected?a.RED:a.BLACK);
    line.getChildAt(1).setSelected(selected);line.getChildAt(1).setVisibility(selected?View.VISIBLE:View.INVISIBLE);line.setSelected(selected);
   }
   center.setVisibility(mode[0]==1?View.VISIBLE:View.GONE);
  };
  for(int i=0;i<3;i++){
   int m=i==2?-1:i;LinearLayout line=row();pad(line,0,10);
   TextView t=text(names[i],15,a.BLACK,true);add(line,t,0,30);
   add(line,icon("check",a.RED,null,null),22,30);
   line.setOnClickListener(v->{mode[0]=m;paint.run();});choices[i]=line;
  }
  for(int i=0;i<3;i++){
   LinearLayout line=choices[i];
   put(body,line);put(body,label(hints[i]));
   if(i==1)put(body,center);
  }
  paint.run();a.space(body,16);
  add(body,button("确定",()->{
   dismiss();if(a.store!=db)return;
   db.setRankDepth(source,mode[0]==1?picker.level:mode[0]);
   a.clearTopics();a.topicSearch="";a.hotExpanded=false;preferences();
  }),MATCH_PARENT,48);present(body,false);
 }
 void depthPicker(Store db,int source,String name){
  LinearLayout body=sheet(name+"最小层级");
  put(body,label("仅影响精选、全部话题和话题搜索，不影响热门榜。\n"+(source==Store.TAGS?"只显示所选层级及更深的标签。#旅行 是第 1 层，#旅行/山野 是第 2 层。":"只显示所选层级及更深的文件夹。旅行是第 1 层，旅行/山野是第 2 层。根目录仅在选第 1 层时显示。")));
  DepthControl picker=new DepthControl(db.minDepth(source));
  a.space(body,12);put(body,picker.bar);a.space(body,12);
  LinearLayout buttons=row();
  add(buttons,act("重置为第 1 层",14,a.GRAY,()->picker.set(1)),0,48);
  add(buttons,button("确定",()->{
   if(a.store!=db){dismiss();return;}
   int n=picker.level;dismiss();
   if(n==db.minDepth(source))return;
   db.setDepth(source,n);a.clearTopics();a.topicSearch="";a.hotExpanded=false;preferences();
  }),0,48);put(body,buttons);present(body,false);
 }
 static final int ROOT=0,LIBRARY=1,TOPICS=2,LINKS=3;
 int section,rootY;
 void section(int target){
  if(section==ROOT&&settingsScroll!=null)rootY=settingsScroll.getScrollY();
  settingsScroll=null;section=target;preferences();
  if(target==ROOT){ScrollView sc=settingsScroll;int y=rootY;sc.post(()->sc.scrollTo(0,y));}
 }
 void choices(String title,String[] names,int selected,java.util.function.IntConsumer done,java.util.function.Consumer<LinearLayout> extra){
  LinearLayout b=sheet(title);
  for(int i=0;i<names.length;i++){
   int pick=i;boolean on=i==selected;
   LinearLayout item=row();pad(item,14,0);item.setSelected(on);
   if(on)item.setBackground(a.bg(a.soft,14));
   add(item,text(names[i],15,on?a.RED:a.BLACK,on),0,50);
   if(on){View mark=icon("check",a.RED,null,null);mark.setSelected(true);add(item,mark,22,48);}
   item.setOnClickListener(v->{dismiss();done.accept(pick);});put(b,item);
  }
  if(extra!=null)extra.accept(b);
  cancel(b);present(b,false);
 }
 void reminder(Store owner){
  choices("关注提醒",new String[]{"红点","消息数字","关闭"},!owner.dotsEnabled()?2:owner.numberMode()?1:0,i->{
   if(i==2){
    if(owner.dotsEnabled())new ViAlert(a).setTitle("关闭关注提醒？").setMessage("会清空所有笔记库的现有提醒，关注对象仍然保留。")
     .setNegativeButton("取消",null).setPositiveButton("关闭",(d,j)->{
      if(a.store!=owner)return;
      a.prefs.edit().putBoolean("followDots",false).putLong("dotsEpoch",a.prefs.getLong("dotsEpoch",0)+1).apply();
      a.io.execute(owner::clearDots);a.refreshDots();preferences();
     }).show();
   }else{
    a.prefs.edit().putBoolean("followDots",true).putBoolean("followNumbers",i==1).apply();a.refreshDots();preferences();
   }
  },null);
 }
 void preferences(){
  String[] titles={"设置","笔记库管理","话题设置","Obsidian 联动"};
  Store owner=a.store;
  int y=settingsScroll==null?0:settingsScroll.getScrollY();
  LinearLayout page=col(),bar=row(),body=col();page.setBackgroundColor(a.BG);
  add(bar,icon("back",a.BLACK,"返回",a::onBackPressed),52,52);add(bar,a.txt(titles[section],18,a.BLACK,true),0,52);a.spaceHorizontal(bar,52);put(page,bar);
  ScrollView sc=settingsScroll=new ScrollView(a);sc.setVerticalScrollBarEnabled(false);sc.addView(body);add(page,sc,MATCH_PARENT,0);pad(body,15,5);
  if(section==ROOT){
  LinearLayout look=group(body,"阅读与外观");Vault v=a.store.vault;
  String style=a.preference()==0?" · "+(v.missing?(v.cached?"已缓存":"配置不可用"):v.style.isEmpty()?"默认":v.style):"";
  option(look,"theme","主题",a.themes[a.preference()]+style,a::themeDialog);
  String family=FontPage.name(a.covers,FontPage.reading(a));
  option(look,"note","笔记字体与字号",Notes.cut(family,8)+" · "+(a.noteSize()==0?"跟随系统":a.noteSize()),()->new FontPage(a,null).show());
  option(look,"art","文字封面",a.covers.unified?"统一 · "+Covers.rangeText(a.covers.minLines,a.covers.maxLines):a.covers.active.size()+" 套已启用",a.covers::list);
  LinearLayout discovery=group(body,"发现与关注");
  option(discovery,"sort","推荐偏好","满 "+Interests.threshold(owner)+" 篇",()->new InterestPage().open());
  int src=owner.topicSources();
  option(discovery,"hash","话题设置",src==Store.BOTH?"标签和文件夹":src==Store.TAGS?"标签":"文件夹",()->section(TOPICS));
  option(discovery,"chat","关注提醒",!owner.dotsEnabled()?"关闭":owner.numberMode()?"消息数字":"红点",()->reminder(owner));
  LinearLayout data=group(body,"笔记库与联动");
  option(data,"folder","笔记库管理",a.libraries.name(owner.tree),()->section(LIBRARY));
  option(data,"clock","足迹保留",owner.trails.summary(),()->new TrailPage(a,false).open());
  option(data,"link","Obsidian 联动",!a.external()?"未开启":a.jotFirst()?"随手记":"打开 Obsidian",()->section(LINKS));
  option(data,"download","数据迁移","导出与导入",()->new Migration(a).menu());
  try{
   android.content.pm.PackageInfo pkg=a.getPackageManager().getPackageInfo(a.getPackageName(),0);
   a.space(body,16);LinearLayout about=col();about.setBackground(a.bg(a.WHITE,16));about.setClipToOutline(true);
   option(about,"logo","关于 kukuO",pkg.versionName,()->about(pkg));put(body,about);a.space(body,24);
  }catch(android.content.pm.PackageManager.NameNotFoundException impossible){throw new IllegalStateException(impossible);}
  }else if(section==LIBRARY){
  LinearLayout library=group(body,"当前笔记库");
  LinearLayout vault=row();pad(vault,15,12);
  TextView n=text(a.libraries.name(a.store.tree),16,a.BLACK,true);ell(n,2);
  TextView count=label("只读访问"),change=act("切换笔记库",14,a.RED,()->a.libraries.show(false));
  count.setPadding(0,0,dp(FIELD_GAP),0);
  int column=dp(a.getResources().getConfiguration().screenWidthDp-60-92-FIELD_GAP);
  if(Math.max(n.getPaint().measureText(n.getText().toString()),count.getPaint().measureText("9999 篇笔记 · 只读"))>column){
   vault.setOrientation(LinearLayout.VERTICAL);put(vault,n);
   LinearLayout actions=row();add(actions,a.fitLabel(count,13),0,48);add(actions,a.fitLabel(change,14),92,48);put(vault,actions);
  }else{
   LinearLayout title=col();put(title,n);a.space(title,3);put(title,count);add(vault,title,0,WRAP_CONTENT);
   add(vault,a.fitLabel(change,14),92,48);
  }
  put(library,vault);
  option(library,"book","管理笔记库",Math.max(1,a.libraries.entries.size())+" 个库",()->a.libraries.show(true));
  option(library,"plus","添加笔记库","",()->a.libraries.pick(null));
  LinearLayout current=group(body,"索引与范围");
  option(current,"folder","排除文件夹",a.store.excluded.isEmpty()?"未排除":a.store.excluded.size()+" 个",a::openExclusions);
  String stamp=a.store.last==0?"":new SimpleDateFormat("MM-dd HH:mm",Locale.ROOT).format(new Date(a.store.last));
  option(current,"sync","重新扫描笔记库",a.scanning?"扫描中…":stamp.isEmpty()?"":"上次 "+stamp,()->{
   if(a.scanning){a.toast("正在扫描笔记库");return;}
   new ViAlert(a).setTitle("重新扫描笔记库？").setMessage("会重新读取笔记并更新本地索引。大型笔记库可能需要一些时间。").setNegativeButton("取消",null).setPositiveButton("开始扫描",(d,i)->{a.scan(true);preferences();}).show();
  });
  LinearLayout lost=group(body,"失效记录");
  LinearLayout relink=option(lost,"link","重新链接笔记","",this::openRecovery);
  TextView info=label("只更新 kukuO 的本地记录，不修改原笔记。");pad(info,10,12);put(body,info);
  a.io.execute(()->{
   long total=owner.count(),missing=owner.missingCount();
   a.runOnUiThread(()->{
    if(a.root!=page||a.store!=owner)return;
    count.setText(total+" 篇笔记 · 只读");
    if(missing>0){TextView t=(TextView)relink.getChildAt(relink.getChildCount()-2);t.setText(missing+" 篇待处理");t.setTextColor(a.RED);}
   });
  });
  }else if(section==TOPICS){
  LinearLayout sources=group(body,"话题来源");
  topicSwitch(sources,a.store,Store.TAGS,"hash","标签","将笔记标签作为话题");
  topicSwitch(sources,a.store,Store.FOLDERS,"folder","文件夹","同时包含子文件夹中的笔记");
  option(sources,"sort","热门话题灵敏度",a.store.heat().label,()->heatPicker(a.store));
  }else{
  LinearLayout links=group(body,"当前笔记库");
  LinearLayout destination=row();pad(destination,14,12);
  add(destination,tintIcon("folder"),24,32);a.spaceHorizontal(destination,ROW_GAP);
  settingText(destination,text("目标库名",15,a.BLACK,false),text(a.targetVault(),15,a.BLACK,true),12,0);
  put(links,destination);settingDivider(links);
  LinearLayout access=row(),copy=col();pad(access,14,12);
  add(access,tintIcon("link"),24,32);a.spaceHorizontal(access,ROW_GAP);
  put(copy,text("允许跳转到 Obsidian",15,a.BLACK,true));a.space(copy,4);
  TextView description=label(a.external()?"仅对当前库生效，支持新建与打开原文":"已关闭，仍可预先设置新建方式");
  description.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_BALANCED);put(copy,description);
  add(access,copy,0,WRAP_CONTENT);a.spaceHorizontal(access,8);
  Switch gate=a.toggle("跳转到 Obsidian",a.external());gate.setClickable(false);gate.setFocusable(false);gate.setEnabled(false);
  gate.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  add(access,gate,WRAP_CONTENT,48);
  access.setContentDescription("跳转到 Obsidian，"+(a.external()?"已开启":"已关闭"));
  access.setOnClickListener(vv->{
   boolean enable=!a.external();
   new ViAlert(a).setTitle(enable?"允许跳转到 Obsidian？":"关闭 Obsidian 联动？")
    .setMessage(enable?"仅对当前库生效。打开原文可能更新工作区。底部「＋」可直接由 Obsidian 打开或新建笔记。":"关闭后，底部「＋」与打开原文将停用。批注仍可复制，已选方式会保留。")
    .setNegativeButton("取消",null).setPositiveButton(enable?"允许":"关闭",(d,i)->{
     if(a.store!=owner)return;
     a.prefs.edit().putBoolean(a.key+"-external",enable).apply();preferences();
    }).show();
  });
  put(links,access);
  LinearLayout launch=group(body,"打开与新建");
  option(launch,"plus","轻点「＋」",a.jotFirst()?"随手记":"打开 Obsidian",()->quickGuide(true));
  option(launch,MODE_ICONS[a.quickMode()],"新建方式",Main.QUICK_NAMES[a.quickMode()],this::quickOptions);
  TextView protection=label(Main.READ_ONLY);pad(protection,8,12);put(body,protection);
  }
  a.show(page,3);sc.post(()->sc.scrollTo(0,y));
 }
 void about(android.content.pm.PackageInfo pkg){
  dismiss();
  Dialog d=dialog=new Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout card=col(),body=col(),header=row(),info=col(),actions=row();
  card.setBackground(a.bg(a.WHITE,24));card.setClipToOutline(true);
  ScrollView scroll=new ScrollView(a);scroll.addView(body);scroll.setVerticalScrollBarEnabled(false);
  card.addView(scroll,new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT,1));
  pad(body,20,22);header.setGravity(Gravity.CENTER_VERTICAL);
  add(header,logoView(),64,64);a.spaceHorizontal(header,13);
  put(info,text("关于 kukuO",20,a.BLACK,true));a.space(info,4);
  put(info,label("作者　Universal Acid · @kukuO"));a.space(info,3);
  put(info,label("版本　"+pkg.versionName+" · 构建 "+pkg.versionCode));
  add(header,info,0,WRAP_CONTENT);put(body,header);a.space(body,20);line(body);
  paragraph(body,"感谢使用 kukuO ♡",true);
  paragraph(body,"kukuO 的目标用户为作者本人，作者本人网瘾很大，我们网瘾很大的人是这样刷笔记的（逃走）",false);
  paragraph(body,"如果还有其他人愿意使用，谢谢你为这个世界减少了一点 token 浪费。",false);
  paragraph(body,"关于软件名",true);
  paragraph(body,"kukuO＝库obsidian＝kukuO",false);
  paragraph(body,"关于你的笔记",true);
  paragraph(body,"kukuO 只读访问你的笔记库，所有索引、批注、喜欢和收藏均保存在本地。\n你的笔记始终属于你。",false);
  a.space(body,10);paragraph(body,"分享应用时请保留作者署名。",false);
  a.space(body,16);put(body,label("@kukuO，一个网瘾很大的 markdown 笔记库 APP。"));
  line(card);pad(actions,6,4);
  add(actions,act("开源许可",13,a.GRAY,this::licenses),0,52);
  add(actions,act("GitHub 主页 ↗",13,a.RED,()->{
   try{a.startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/lyooooo")));}
   catch(ActivityNotFoundException|SecurityException ex){a.toast("无法打开 GitHub 主页");}
  }),0,52);
  add(actions,act("知道了",14,a.RED,this::dismiss),0,52);put(card,actions);
  d.setContentView(card);Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
  d.setOnDismissListener(ignored->{if(dialog==d)dialog=null;});d.setCanceledOnTouchOutside(true);
  d.show();w.setLayout(Math.min(dp(432),a.getResources().getDisplayMetrics().widthPixels-dp(32)),WRAP_CONTENT);
 }
 void paragraph(LinearLayout b,String value,boolean heading){
  a.space(b,heading?18:7);
  TextView t=text(value,heading?16:15,heading?a.RED:a.BLACK,heading);
  t.setLineSpacing(dp(3),1.08f);put(b,t);
 }
 void licenses(){
  String[] names={"kukuO · MITNC-1.0","Markdown-it","Mermaid","KaTeX","ZXing","Resource Han Rounded","Nunito","KukuExcerpt · Noto Serif","SnakeYAML 2.3"};
  String[] files={"kukuO-LICENSE.txt","markdown-it-LICENSE.txt","mermaid-LICENSE.txt","katex-LICENSE.txt","zxing-notice.txt zxing-license.txt","vi/LICENSE.md vi/OFL-License.txt","vi/nunito-OFL.txt","vi/Serif-OFL.txt","snakeyaml-license.txt"};
  new ViAlert(a).setTitle("开源许可").setItems(names,(picker,i)->{
   StringBuilder value=new StringBuilder();
   for(String path:files[i].split(" ")){
    try(BufferedReader in=new BufferedReader(new InputStreamReader(a.getAssets().open(path),"UTF-8"))){
     String line;while((line=in.readLine())!=null)value.append(line).append('\n');
    }catch(IOException ex){a.toast("无法读取许可文件");return;}
   }
   new ViAlert(a).setTitle(names[i]).setMessage(value).setPositiveButton("知道了",null).show();
  }).setNegativeButton("返回",null).show();
 }
 Runnable saveJot;
 void quickGuide(boolean settings){
  Store owner=a.store;
  boolean enable=!settings&&!a.external();
  LinearLayout b=sheet("轻点「＋」时");ModePicker picker=new ModePicker();
  class Guide {
   boolean jot=a.jotFirst();
   int mode=a.quickMode();
   final LinearLayout choices=col(),target=col();
   final TextView submit=button("",this::apply);
   void apply(){
    if(owner!=a.store)return;
    SharedPreferences.Editor e=a.prefs.edit().putBoolean(a.key+"-jot-first",jot).putInt(a.key+"-quick-mode",mode);
    if(enable)e.putBoolean(a.key+"-external",true);
    e.apply();dismiss();
    if(settings)preferences();
    else {
     a.toast(jot?"长按「＋」打开 Obsidian":"长按「＋」写随手记");
     a.quick();
    }
   }
   void choose(boolean write){
    choiceRow(choices,write?"edit":"link",write?"写随手记":"打开 Obsidian",
     write?"长按打开 Obsidian":"长按写随手记",jot==write,false,()->{if(jot!=write){jot=write;draw();}});
    a.space(choices,8);
   }
   void draw(){
    choices.removeAllViews();choose(false);choose(true);
    target.removeAllViews();
    LinearLayout trigger=option(target,MODE_ICONS[mode],"新建方式",Main.QUICK_NAMES[mode],picker::toggle);
    picker.bind(target,trigger.getChildAt(trigger.getChildCount()-1),()->mode,m->{mode=m;draw();});
    submit.setText(!enable?"确定":jot?"开启并写随手记":"开启并打开 Obsidian");
   }
  }
  Guide guide=new Guide();guide.draw();put(b,guide.choices);put(b,guide.target);
  if(enable){
   TextView info=label("开启联动后，Obsidian 可在「"+a.targetVault()+"」中打开或新建笔记。kukuO 仍只读访问笔记库。");
   pad(info,6,8);put(b,info);
  }
  a.space(b,8);
  LinearLayout actions=row();
  if(enable){add(actions,act("取消",15,a.GRAY,this::dismiss),72,48);a.spaceHorizontal(actions,8);}
  add(actions,guide.submit,0,48);put(b,actions);present(b,false);dialog.setOnKeyListener(picker);
 }
 static final String[] MODE_ICONS={"clock","note","link"};
 void choiceRow(LinearLayout parent,String symbol,String name,String hint,boolean on,boolean edit,Runnable select){
  boolean unavailable=select==null;
  int warn=a.dark?0xffff95af:0xffbd284c;
  LinearLayout item=row(),copy=col();pad(item,14,10);
  item.setMinimumHeight(dp(52));item.setSelected(on);
  item.setBackground(a.bg(on?a.soft:a.BG,14));
  add(item,icon(symbol,unavailable?warn:on?a.RED:a.GRAY,null,null),24,30);a.spaceHorizontal(item,ROW_GAP);
  put(copy,text(name,15,unavailable?warn:on?a.RED:a.BLACK,true));
  if(!hint.isEmpty()){a.space(copy,3);put(copy,text(hint,13,unavailable?warn:a.GRAY,false));}
  add(item,copy,0,WRAP_CONTENT);a.spaceHorizontal(item,8);
  View mark=icon(edit||unavailable?"arrow":"check",unavailable?warn:on?a.RED:a.GRAY,null,null);
  mark.setSelected(on);add(item,mark,22,26);
  item.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x207c3aed),null,a.bg(-1,14)));
  item.setOnClickListener(v->{if(unavailable)configureUrl();else select.run();});
  put(parent,item);
 }
 void configureUrl(){
  if(saveJot!=null)saveJot.run();
  dismiss();
  if(a.screen!=3||section!=LINKS){
   settingsMe=a.screen==ME;
   if(settingsMe)profileY=profileScroll.getScrollY();
   section=LINKS;settingsScroll=null;rootY=0;preferences();
  }
  unlockUrl();
 }
 void modeRows(LinearLayout box,int selected,boolean settings,java.util.function.IntConsumer pick){
  boolean configured=a.safeTemplate(a.prefs.getString(a.key+"url",""));
  for(int m=0;m<Main.QUICK_NAMES.length;m++){
   int mode=m;
   boolean edit=settings&&mode==Main.CUSTOM;
   boolean enabled=settings||mode!=Main.CUSTOM||configured;
   String hint=mode==Main.STAMP?"按当前时间生成 17 位文件名":
    mode==Main.DAILY?"打开今日日记，需启用日记插件":
    edit?(selected==mode?"使用中 · 修改前需确认解锁":"修改前需确认解锁"):
    !configured?"暂不可用，请前往设置":a.carries(mode)?"随手记内容会带入新笔记":"使用当前库已配置的地址";
   a.space(box,6);
   choiceRow(box,MODE_ICONS[m],Main.QUICK_NAMES[m],hint,enabled&&selected==m,edit,enabled?()->pick.accept(mode):null);
  }
 }
 // Keep the host dialog, its draft and the editor selection alive while choosing.
 final class ModePicker implements DialogInterface.OnKeyListener {
  final LinearLayout options=col();
  View arrow;
  java.util.function.IntSupplier current;
  java.util.function.IntConsumer pick;
  void bind(LinearLayout parent,View icon,java.util.function.IntSupplier get,java.util.function.IntConsumer select){
   arrow=icon;current=get;pick=select;
   collapse();put(parent,options);
  }
  void collapse(){
   options.removeAllViews();options.setVisibility(View.GONE);arrow.setRotation(90);
  }
  void toggle(){
   if(options.getVisibility()==View.VISIBLE){collapse();return;}
   options.setVisibility(View.VISIBLE);arrow.setRotation(-90);
   modeRows(options,current.getAsInt(),false,m->{collapse();pick.accept(m);});
   options.post(()->{if(options.isShown())options.requestRectangleOnScreen(new Rect(0,0,options.getWidth(),options.getHeight()));});
  }
  public boolean onKey(DialogInterface d,int key,KeyEvent e){
   if(key!=KeyEvent.KEYCODE_BACK||options.getVisibility()!=View.VISIBLE)return false;
   if(e.getAction()==KeyEvent.ACTION_UP)collapse();
   return true;
  }
 }
 void jot(int initial){
  Store owner=a.store;String draft=a.key+"-jot-draft";
  int[] mode={initial};boolean[] sent={false};
  LinearLayout b=sheet(""),head=row();
  add(head,text("随手记",17,a.BLACK,true),0,48);
  ModePicker picker=new ModePicker();
  TextView target=act("",14,a.RED,picker::toggle);
  View arrow=icon("arrow",a.RED,null,picker::toggle);
  arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  add(head,target,WRAP_CONTENT,48);add(head,arrow,24,48);put(b,head);
  EditText input=new EditText(a);input.setHint("记下此刻的想法…");input.setTypeface(a.regular);input.setTextSize(16);input.setTextColor(a.BLACK);input.setHintTextColor(a.GRAY);
  input.setBackground(a.bg(a.soft,14));input.setGravity(Gravity.TOP|Gravity.START);pad(input,14,12);
  input.setMinLines(3);input.setMaxLines(6);input.setText(a.prefs.getString(draft,""));input.setSelection(input.length());
  TextView hint=label("");pad(hint,4,9);
  TextView done=button("",()->{
   if(a.store!=owner)return;
   String value=input.getText().toString();
   if(!a.launchQuick(mode[0],value))return;
   sent[0]=true;a.prefs.edit().remove(draft).apply();dismiss();
  });
  Runnable update=()->{
   target.setText(Main.QUICK_NAMES[mode[0]]);
   boolean empty=input.length()==0,carry=a.carries(mode[0]);
   hint.setText(empty?"":carry?"内容将写入新笔记，无需粘贴。":"打开后，在 Obsidian 中粘贴。");
   inline(done,empty||carry?"link":"forward",17);
   done.setText(empty?"打开 Obsidian":carry?"在 Obsidian 中新建":"复制并打开 Obsidian");
  };
  picker.bind(b,arrow,()->mode[0],m->{mode[0]=m;update.run();});
  a.space(b,8);put(b,input);put(b,hint);
  input.addTextChangedListener(new Watch(){public void afterTextChanged(Editable e){if(e.length()<=1||hint.getText().length()==0)update.run();}});
  update.run();add(b,done,MATCH_PARENT,48);present(b,true);
  Dialog d=dialog;d.setOnKeyListener(picker);
  Runnable save=()->{
   if(sent[0])return;
   if(input.length()==0)a.prefs.edit().remove(draft).apply();
   else a.prefs.edit().putString(draft,input.getText().toString()).apply();
  };
  saveJot=save;
  d.setOnDismissListener(ignored->{save.run();if(saveJot==save)saveJot=null;if(dialog==d)dialog=null;});
  input.requestFocus();
 }
 void quickOptions(){
  LinearLayout b=sheet("新建方式");
  TextView info=label("当前库 · "+a.targetVault()+(a.external()?"":"　跳转已关闭"));ell(info,2);pad(info,6,6);put(b,info);
  Store owner=a.store;
  modeRows(b,a.quickMode(),true,mode->{
   if(a.store!=owner)return;
   if(mode==Main.CUSTOM){unlockUrl();return;}
   a.prefs.edit().putInt(a.key+"-quick-mode",mode).apply();dismiss();preferences();
  });
  a.space(b,12);cancel(b);present(b,false);
 }
 void unlockUrl(){
  Store owner=a.store;
  new ViAlert(a).setTitle("解锁自定义 URL？").setMessage(Main.URL_WARNING)
   .setNegativeButton("取消",null).setPositiveButton("确认解锁",(d,i)->{
    if(owner==a.store&&a.screen==3)customEditor(owner);
   }).show();
 }
 private void customEditor(Store owner){
  LinearLayout b=sheet("自定义 URL");
  put(b,label("本次编辑有效，退出后自动锁定。保存后底部「＋」将使用此地址。"));a.space(b,12);
  EditText input=new EditText(a);input.setTypeface(a.regular);input.setTextSize(15);input.setTextColor(a.BLACK);input.setBackground(a.bg(a.BG,12));pad(input,12,12);
  input.setMinLines(2);input.setMaxLines(5);input.setContentDescription("自定义 URL 模板");
  input.addTextChangedListener(new Watch(){
   public void afterTextChanged(Editable value){if(input.getError()!=null)input.setError(null);}
  });
  input.setText(a.prefs.getString(a.key+"url",Main.DEFAULT));input.setSelection(input.length());put(b,input);
  a.space(b,12);put(b,label("{vault} 当前库名　{time} 17 位时间戳\n{date} 当天日期，例如 2026-06-03"));
  a.space(b,8);put(b,label("支持 new 新建或 open 打开。新建文件名需含 {time}，不支持覆盖和追加。"));
  LinearLayout presets=row();
  add(presets,act("时间戳示例",13,a.RED,()->input.setText(Main.DEFAULT)),0,44);
  add(presets,act("文件夹示例",13,a.RED,()->input.setText("obsidian://new?vault={vault}&file=收件箱/{time}")),0,44);
  put(b,presets);
  put(b,label("新建时可用 {text} 带入随手记内容。留空时不传入正文。"));
  add(b,act("插入随手记内容",14,a.RED,()->{
   String url=input.getText().toString().trim();
   if(!url.startsWith("obsidian://new?")){input.setError("仅新建笔记支持带入内容");return;}
   if(!url.contains("&content={text}"))input.setText(url+"&content={text}");
   input.setSelection(input.length());
  }),MATCH_PARENT,42);
  LinearLayout actions=row();
  add(actions,act("取消",15,a.GRAY,this::dismiss),86,48);
  add(actions,button("保存并启用",()->{
   if(a.store!=owner){dismiss();return;}
   String url=input.getText().toString().trim();
   if(!a.safeTemplate(url)){input.setError("请使用示例格式，保留 vault={vault}。新建时文件名需含 {time}");return;}
   a.prefs.edit().putString(a.key+"url",url).putInt(a.key+"-quick-mode",Main.CUSTOM).apply();
   dismiss();preferences();
  }),0,48);put(b,actions);present(b,true);input.requestFocus();
 }
 void editNickname(){
  String def="我";
  LinearLayout b=sheet("昵称");
  put(b,label("显示在个人主页和批注里，仅用于当前库。"));a.space(b,14);
  EditText input=new EditText(a);input.setTextColor(a.BLACK);input.setTextSize(16);input.setBackground(a.bg(a.BG,12));pad(input,12,12);
  input.setSingleLine();
  input.setText(nickname());input.setSelection(input.length());put(b,input);a.space(b,15);
  LinearLayout actions=row();add(actions,act("恢复默认",14,a.GRAY,()->input.setText(def)),0,48);
  add(actions,button("保存",()->{
   String s=input.getText().toString().trim();if(s.isEmpty())s=def;
   if(s.codePointCount(0,s.length())>24){input.setError("昵称最多 24 个字");return;}
   a.prefs.edit().putString(a.key+"nick",s).apply();dismiss();redrawProfile();editProfile();
  }),0,46);put(b,actions);present(b,true);input.requestFocus();
 }
 void redrawProfile(){if(a.screen==3)preferences();else if(a.screen==ME){profileY=profileScroll.getScrollY();profile(tab,false);}}
 void editProfile(){
  LinearLayout b=sheet("编辑个人资料");
  LinearLayout header=row();pad(header,14,12);add(header,avatar(),50,50);a.spaceHorizontal(header,12);
  TextView shown=text(nickname(),18,-1,true);ell(shown,1);add(header,shown,0,WRAP_CONTENT);
  FrameLayout sample=banner(header);round(sample,16);put(b,sample);a.space(b,8);
  option(b,"me","昵称",nickname(),this::editNickname);
  for(boolean face:new boolean[]{true,false}){
   String title=face?"头像":"主页背景";
   option(b,face?"art":"theme","更换"+title,"",()->{
    try{a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),face?20:21);dismiss();}
    catch(ActivityNotFoundException e){a.toast("没有可用的图片选择器");}
   });
   if(Portrait.file(a,a.key,face).isFile())option(b,"sync","恢复默认"+title,"",()->{
    new ViAlert(a).setTitle("恢复默认"+title+"？").setNegativeButton("取消",null).setPositiveButton("恢复",(d,i)->savePortrait(face,null)).show();
   });
  }
  a.space(b,12);add(b,button("完成",this::dismiss),MATCH_PARENT,46);present(b,false);
 }
 void pickResult(android.net.Uri uri,boolean face){
  Store owner=a.store;
  a.images.execute(()->{
   Bitmap img=Portrait.decode(a,uri,face);
   a.runOnUiThread(()->{
    if(a.store!=owner||a.ux!=this)return;
    if(img==null){editProfile();a.toast("无法读取图片，请换一张试试");return;}
    LinearLayout b=sheet(face?"调整头像":"调整主页背景");
    Portrait crop=new Portrait(a,img,face);put(b,crop);a.space(b,12);
    put(b,label("拖动图片调整位置，滑动下方滑块缩放"));
    SeekBar zoom=a.slider();zoom.setMax(300);zoom.setContentDescription("缩放图片");
    zoom.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
     public void onStartTrackingTouch(SeekBar s){}
     public void onStopTrackingTouch(SeekBar s){}
     public void onProgressChanged(SeekBar s,int n,boolean user){crop.zoom(1+n/100f);}
    });add(b,zoom,MATCH_PARENT,50);
    LinearLayout row=row();add(row,act("取消",15,a.GRAY,this::editProfile),0,48);
    add(row,button("保存",()->{if(crop.getWidth()>0)savePortrait(face,crop.result());}),0,46);put(b,row);present(b,false);
   });
  });
 }
 void savePortrait(boolean face,Bitmap image){
  dismiss();String key=a.key;
  a.io.execute(()->{
   boolean saved=Portrait.save(a,key,face,image);
   a.runOnUiThread(()->{
    if(a.ux!=this)return;
    if(!saved){editProfile();a.toast("保存失败，原图片已保留");return;}
    if(face)avatar=image;else land=image;
    redrawProfile();if(a.screen==3||a.screen==ME)editProfile();a.toast(image==null?"已恢复默认":"已保存");
   });
  });
 }
 String folderName(String path){return path.equals("/")?"根目录":path;}
 void manageFollows(){
  Store s=a.store;View owner=a.root;
  a.io.execute(()->{
   Map<String,Integer> dirs=s.followChoices(),tags=s.tagCounts(false);
   Set<String> oldTags=s.tagCounts(true).keySet(),chosenTags=new HashSet<>(oldTags);
   Set<String> was=s.follows().keySet(),selected=new HashSet<>(was);
   a.runOnUiThread(()->{
    if(a.store!=s||owner!=a.root)return;
    LinearLayout b=sheet("管理关注");
    put(b,label("按最新修改合并显示，重复笔记只显示一次。文件夹包含下级目录，子标签需单独选择。"));
    if(dirs.isEmpty()&&tags.isEmpty()){add(b,label("当前库没有可关注的笔记或话题"),MATCH_PARENT,72);cancel(b);present(b,false);return;}
    ArrayList<String> keys=new ArrayList<>(dirs.keySet());keys.sort(Comparator.comparing(k->!was.contains(k)));
    ArrayList<String> tagKeys=new ArrayList<>(tags.keySet());tagKeys.sort(Comparator.comparing(k->!oldTags.contains(k)));
    LinearLayout scopes=row();put(b,scopes);
    EditText query=new EditText(a);query.setHint("搜索文件夹");query.setHintTextColor(a.GRAY);query.setSingleLine();query.setTextColor(a.BLACK);query.setTextSize(15);round(query,12);pad(query,12,4);a.space(b,14);add(b,query,MATCH_PARENT,44);
    LinearLayout list=col();
    ScrollView choicesPane=new ScrollView(a){
     protected void onMeasure(int width,int height){super.onMeasure(width,MeasureSpec.makeMeasureSpec(dp(300),MeasureSpec.AT_MOST));}
    };
    choicesPane.addView(list);choicesPane.setOnTouchListener((v,e)->{if(e.getActionMasked()==MotionEvent.ACTION_DOWN)v.getParent().requestDisallowInterceptTouchEvent(true);return false;});put(b,choicesPane);
    TextView done=button("完成 · "+(selected.size()+chosenTags.size()),()->{
     dismiss();
     a.io.execute(()->{
      s.db.beginTransaction();
      try{for(String k:dirs.keySet())if(was.contains(k)!=selected.contains(k))s.setFollow(k,selected.contains(k));for(String tag:tags.keySet())if(oldTags.contains(tag)!=chosenTags.contains(tag))s.setFollowTag(tag,chosenTags.contains(tag));s.db.setTransactionSuccessful();}
      finally{s.db.endTransaction();}
      a.runOnUiThread(()->{
       if(a.store!=s||a.root!=owner)return;
       if(a.screen==FOLLOWING)following();else if(a.screen==ME)redrawProfile();else if(a.mode==0)a.feed(0,true);else a.toast("已更新关注");
      });
     });
    });
    class Choices extends Watch {
     int limit=24;boolean topic;
     void select(boolean next){
      topic=next;scopes.removeAllViews();
      put(scopes,tabs(new String[]{"文件夹","话题"},topic?1:0,i->select(i==1)));
      query.setHint(topic?"搜索话题":"搜索文件夹");query.setText("");
     }
     public void afterTextChanged(Editable e){limit=24;choicesPane.scrollTo(0,0);render();}
     void render(){
      list.removeAllViews();String q=query.getText().toString().trim().toLowerCase(Locale.ROOT);
      Set<String> current=topic?chosenTags:selected;
      if(topic&&q.startsWith("#"))q=q.substring(1);
      for(String k:topic?tagKeys:keys){
       String label=topic?k:folderName(k);
       if(!label.toLowerCase(Locale.ROOT).contains(q))continue;
       if(list.getChildCount()>=limit){add(list,act("显示更多",14,a.RED,()->{limit+=24;render();}),MATCH_PARENT,48);break;}
       LinearLayout item=row();add(item,icon(topic?"hash":"folder",a.GRAY,null,null),36,50);
       TextView name=text(label,15,a.BLACK,false);ell(name,3);add(item,name,0,WRAP_CONTENT);
       add(item,label((topic?tags:dirs).get(k)+" 篇"),WRAP_CONTENT,48);
       CheckBox check=new CheckBox(a);check.setButtonTintList(android.content.res.ColorStateList.valueOf(a.RED));check.setChecked(current.contains(k));check.setClickable(false);check.setFocusable(false);add(item,check,42,50);
       item.setOnClickListener(v->{if(!current.add(k))current.remove(k);check.setChecked(current.contains(k));check.jumpDrawablesToCurrentState();done.setText("完成 · "+(selected.size()+chosenTags.size()));});put(list,item);
      }
      if(list.getChildCount()==0)add(list,label("没有匹配的文件夹"),MATCH_PARENT,64);
     }
    }
    Choices choices=new Choices();query.addTextChangedListener(choices);choices.select(false);a.space(b,12);add(b,done,MATCH_PARENT,46);present(b,false);
   });
  });
 }
 static final int FOLLOWING=11,CHANNEL=12;
 int followingFrom,channelFrom,filter,channelY,channelLimit,channelTab,first,offset;
 String findSource="";
 Runnable updateListDots;
 Source source;
 ScrollView channelScroll;
 class Source {
  final String key,name;
  boolean unread,branch;int unreadCount;
  final boolean tag;
  final int count;
  Source(Map.Entry<String,Integer> e,boolean topic){
   tag=topic;key=e.getKey();count=e.getValue();
   name=tag?key:folderName(key).substring(folderName(key).lastIndexOf('/')+1);
  }
  String type(){return tag?"话题":"文件夹";}
  String subtitle(){return type()+" · "+count+" 篇笔记"+(!tag&&key.lastIndexOf('/')>0?" · "+key:"");}
  boolean followed(Store s){return tag?s.followsTag(key):s.followed(key);}
  void change(Store s,boolean on){if(tag)s.setFollowTag(key,on,branch);else s.setFollow(key,on);}
 }
 List<Source> sources(Store s){
  List<Source> list=new ArrayList<>();
  for(Map.Entry<String,Integer> e:s.follows().entrySet())list.add(new Source(e,false));
  for(Map.Entry<String,Integer> e:s.tagCounts(true).entrySet())list.add(new Source(e,true));
  Map<String,Integer> updates=s.updateCounts();
  for(Source src:list){
   src.unreadCount=updates.getOrDefault((src.tag?"1":"0")+src.key,0);
   src.unread=src.unreadCount>0;
  }
  Collections.sort(list,(l,r)->Boolean.compare(r.unread,l.unread));
  return list;
 }
 View portrait(Source src,int size){
  int i=Math.floorMod(src.key.hashCode()+(src.tag?2:0),6);
  int[] tones={0xffac6936,0xff42739a,0xff397969,0xffbb5761,0xff8159aa,0xff966254};
  String initial=src.name.isEmpty()?"·":src.name.substring(0,src.name.offsetByCodePoints(0,1));
  TextView v=a.txt((src.tag?"#":"")+initial,src.tag?size/3:size*2/5,tones[i],true);
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a.colors[i],Color.rgb((Color.red(tones[i])+510)/3,(Color.green(tones[i])+510)/3,(Color.blue(tones[i])+510)/3)});
  g.setShape(GradientDrawable.OVAL);v.setBackground(g);
  if(!src.unread||size==68||!a.store.dotsEnabled())return v;
  FrameLayout frame=new FrameLayout(a);frame.addView(v,MATCH_PARENT,MATCH_PARENT);
  frame.setContentDescription(src.name+unreadHint(src.unreadCount));
  if(a.store.numberMode()){
   frame.addView(badge(src.unreadCount),new FrameLayout.LayoutParams(dp(badgeWidth(src.unreadCount)),dp(16),Gravity.TOP|Gravity.END));
   return frame;
  }
  View dot=new View(a);GradientDrawable mark=a.bg(0xffff2442,8);mark.setStroke(dp(2),a.WHITE);dot.setBackground(mark);
  frame.addView(dot,new FrameLayout.LayoutParams(dp(13),dp(13),Gravity.TOP|Gravity.END));
  return frame;
 }
 void followStrip(LinearLayout page,Main.Wall wall,Store store){
  LinearLayout rail=row();HorizontalScrollView strip=new HorizontalScrollView(a);strip.setHorizontalScrollBarEnabled(false);
  LinearLayout items=row();strip.addView(items);add(rail,strip,0,80);
  LinearLayout all=col();all.setGravity(Gravity.CENTER);View follow=tintIcon("follow");follow.setBackground(a.bg(a.soft,22));
  add(all,follow,44,44);a.space(all,NAV_GAP);
  add(all,a.fitLabel(a.txt("全部关注",12,a.RED,true),12),72,24);all.setOnClickListener(v->openFollowing());add(rail,all,72,80);
  page.addView(rail,1,new LinearLayout.LayoutParams(MATCH_PARENT,dp(82)));
  wall.filters=()->a.io.execute(()->{
   List<Source> list=sources(store);
   a.runOnUiThread(()->{
    if(a.wall!=wall)return;
    items.removeAllViews();
    for(Source src:list.subList(0,Math.min(list.size(),16))){
     LinearLayout cell=col();cell.setGravity(Gravity.CENTER);add(cell,portrait(src,44),44,44);
     TextView label=a.txt(src.name,12,a.BLACK,false);ell(label,1);a.space(cell,NAV_GAP);add(cell,a.fitLabel(label,12),62,24);
     cell.setOnClickListener(v->openChannel(src));add(items,cell,68,80);
    }
    if(list.isEmpty())add(items,act("＋ 关注文件夹或话题",15,a.RED,this::manageFollows),192,70);
   });
  });wall.filters.run();
 }
 void openFollowing(){
  followingFrom=a.screen;if(a.screen==ME)profileY=profileScroll.getScrollY();
  filter=first=offset=0;findSource="";following();
 }
 void leaveFollowing(){
  if(followingFrom==ME)profile(tab,false);else a.feed(a.mode,false);
 }
 void following(){
  Store s=a.store;LinearLayout page=col(),bar=row();add(bar,icon("back",a.BLACK,"返回",a::onBackPressed),54,52);
  TextView title=a.txt("我的关注",18,a.BLACK,true);ell(title,1);add(bar,title,0,52);
  add(bar,act("管理",15,a.RED,this::manageFollows),54,52);put(page,bar);
  LinearLayout wrap=col();pad(wrap,16,5);
  EditText field=new EditText(a);field.setHint("搜索已关注的文件夹或话题");field.setTextColor(a.BLACK);field.setHintTextColor(a.GRAY);
  field.setSingleLine();field.setTextSize(14);round(field,22);pad(field,15,4);field.setText(findSource);add(wrap,field,MATCH_PARENT,42);put(page,wrap);
  put(page,tabs(new String[]{"全部","文件夹","话题"},filter,i->{filter=i;first=offset=0;hideKeyboard();following();}));line(page);
  ListView rows=new ListView(a);rows.setDivider(null);add(page,rows,MATCH_PARENT,0);
  TextView empty=act("＋ 关注文件夹或话题",16,a.RED,this::manageFollows);add(page,empty,MATCH_PARENT,0);rows.setEmptyView(empty);
  a.show(page,FOLLOWING);
  a.io.execute(()->{
   List<Source> list=sources(s);
   a.runOnUiThread(()->{
    if(a.root!=page)return;
    title.setText("我的关注 ("+list.size()+")");
    class People extends BaseAdapter {
     List<Source> visible=new ArrayList<>();
     void apply(){
      visible.clear();String q=findSource.trim().replaceFirst("^#","").toLowerCase(Locale.ROOT);
      for(Source src:list)if((filter==0||filter==(src.tag?2:1))&&(src.key.toLowerCase(Locale.ROOT).contains(q)||src.name.toLowerCase(Locale.ROOT).contains(q)))visible.add(src);
      empty.setText(findSource.isEmpty()?"＋ 关注文件夹或话题":"未找到，去管理关注");notifyDataSetChanged();
     }
     public int getCount(){return visible.size();}
     public Source getItem(int i){return visible.get(i);}
     public long getItemId(int i){return i;}
     public View getView(int i,View recycled,ViewGroup parent){
      Source src=getItem(i);LinearLayout item=row();pad(item,16,13);add(item,portrait(src,52),52,52);a.spaceHorizontal(item,12);
      LinearLayout words=col();TextView n=text(src.name,16,a.BLACK,true);ell(n,1);put(words,n);a.space(words,4);
      TextView desc=label(src.subtitle());ell(desc,2);put(words,desc);add(item,words,0,WRAP_CONTENT);a.spaceHorizontal(item,6);
      TextView pill=a.txt("已关注",13,a.GRAY,true);round(pill,18);add(item,pill,76,34);
      pill.setOnClickListener(v->new ViAlert(a).setTitle("取消关注「"+src.name+"」？").setMessage("仅移除本地关注，笔记和标签保持不变。").setNegativeButton("取消",null).setPositiveButton("取消关注",(d,k)->{
       a.io.execute(()->src.change(s,false));list.remove(src);apply();title.setText("我的关注 ("+list.size()+")");
      }).show());
      item.setOnClickListener(v->{first=rows.getFirstVisiblePosition();offset=rows.getChildCount()==0?0:rows.getChildAt(0).getTop();hideKeyboard();openChannel(src);});
      return item;
     }
    }
    People people=new People();
    updateListDots=()->a.io.execute(()->{
     List<Source> next=sources(s);
     a.runOnUiThread(()->{
      if(a.root!=page)return;
      list.clear();list.addAll(next);title.setText("我的关注 ("+list.size()+")");people.apply();
     });
    });
    rows.setAdapter(people);findSource=field.getText().toString();people.apply();rows.setSelectionFromTop(first,offset);
    field.addTextChangedListener(new Watch(){public void afterTextChanged(Editable e){findSource=e.toString();people.apply();}});
   });
  });
 }
 void openChannel(Source src){
  Store owner=a.store;
  a.io.execute(()->owner.readSource(src.tag,src.key));
  src.unread=false;src.unreadCount=0;
  source=src;channelFrom=a.screen;if(channelFrom==ME)profileY=profileScroll.getScrollY();
  channelTab=0;channel(true);
 }
 void leaveChannel(){
  if(channelFrom==FOLLOWING)following();else if(channelFrom==ME)profile(tab,false);else a.feed(a.mode,false);
 }
 void channel(boolean reset){
  if(reset){channelY=0;channelLimit=24;}
  Source src=source;Store s=a.store;int count=channelLimit;boolean likes=channelTab==1;
  LinearLayout page=col(),body=col(),head=col(),bar=row();ScrollView scroll=channelScroll=new ScrollView(a);scroll.addView(body);add(page,scroll,MATCH_PARENT,0);
  add(bar,icon("back",-1,"返回",a::onBackPressed),52,50);add(bar,a.txt(src.type()+"主页",16,-1,true),0,50);a.spaceHorizontal(bar,52);put(head,bar);
  LinearLayout identity=row();pad(identity,18,8);add(identity,portrait(src,68),68,68);a.spaceHorizontal(identity,13);
  LinearLayout name=col();TextView nick=text((src.tag?"# ":"")+src.name,22,-1,true);ell(nick,2);put(name,nick);a.space(name,4);
  TextView path=text(src.tag?"话题 · "+s.name:folderName(src.key),13,0xffeeeeee,false);ell(path,2);put(name,path);add(identity,name,0,WRAP_CONTENT);put(head,identity);
  LinearLayout actions=row();pad(actions,18,16);add(actions,text(src.count+" 篇笔记",16,-1,true),0,42);
  TextView toggle=a.txt("已关注",14,-1,true);toggle.setEnabled(false);add(actions,toggle,108,38);put(head,actions);
  put(body,banner(head));put(body,tabs(new String[]{"笔记","喜欢"},channelTab,i->{channelTab=i;channel(true);}));line(body);
  LinearLayout list=col();pad(list,8,9);put(body,list);a.show(page,CHANNEL);
  a.io.execute(()->{
   boolean on=src.followed(s);
   boolean loose=!src.tag&&src.key.equals("/");
   boolean branch=src.tag&&s.followsBranch(src.key);
   String where=(branch?Store.TAG_TREE:src.tag?"id IN (SELECT note FROM note_tag WHERE tag=?)":loose?Store.FOLDER_KEY+"=?":Store.DIR_MATCH)+(likes?" AND liked=1":"")+" ORDER BY mtime DESC,id DESC LIMIT "+(count+1);
   List<Row> found=s.query(where,branch?new String[]{src.key,src.key,src.key}:src.tag||loose?new String[]{src.key}:new String[]{src.key,src.key});a.covers.prepare(s,new ExcerptPicker(),found,a.pivot);
   a.runOnUiThread(()->{
    if(a.root!=page)return;
    src.branch=branch;
    Runnable style=()->{boolean active=toggle.isSelected();toggle.setText(active?"已关注":"＋ 关注");toggle.setTextColor(active?-1:a.WHITE);GradientDrawable g=a.bg(active?0x40000000:a.RED,22);if(active)g.setStroke(dp(1),0x99ffffff);toggle.setBackground(g);};
    toggle.setEnabled(true);toggle.setSelected(on);style.run();
    toggle.setOnClickListener(v->{boolean next=!v.isSelected();v.setSelected(next);style.run();a.io.execute(()->src.change(s,next));});
    cards(list,found.subList(0,Math.min(count,found.size())));
    if(found.isEmpty())add(list,a.txt(likes?"还没有喜欢的笔记":"暂无可见笔记",15,a.GRAY,false),MATCH_PARENT,140);
    if(found.size()>count)add(list,act("查看更多",15,a.GRAY,()->{channelY=scroll.getScrollY();channelLimit+=24;channel(false);}),MATCH_PARENT,54);
    scroll.post(()->scroll.scrollTo(0,channelY));
   });
  });
 }
}
