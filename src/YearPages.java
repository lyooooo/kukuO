package app.weizhuang.biji;

import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.Locale;
import java.util.ArrayList;

import static android.view.ViewGroup.LayoutParams.*;

// The deck and its length belong to this dialog only.
final class YearPages {
 static final int COUNT=9;
 static int season(LocalDate date){
  return date.getMonthValue()==12&&date.getDayOfMonth()>=25?date.getYear():0;
 }
 static Bitmap illustration(Main a,String name,int sample){
  BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=sample;
  try(java.io.InputStream in=a.getAssets().open("year/"+name+".webp")){
   return BitmapFactory.decodeStream(in,null,opts);
  }catch(java.io.IOException e){return null;}
 }
 static View invitation(Main a,int year){
  Experience x=a.ux;
  LinearLayout tile=x.col();tile.setGravity(Gravity.CENTER_HORIZONTAL);x.pad(tile,8,14);
  GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
   new int[]{0xff382856,0xff614295,0xff432976});
  bg.setCornerRadius(a.dp(16));tile.setBackground(bg);
  TextView date=a.txt(""+year,15,0xffffda8b,true);date.setLetterSpacing(.15f);
  x.put(tile,date);a.space(tile,2);
  TextView title=a.txt("年度回顾",20,-1,true);title.setMaxLines(1);
  title.setAutoSizeTextTypeUniformWithConfiguration(a.dp(14),a.dp(21),1,0);
  x.add(tile,title,MATCH_PARENT,32);
  ImageView pic=new ImageView(a);pic.setScaleType(ImageView.ScaleType.FIT_CENTER);
  pic.setImageBitmap(illustration(a,"tucked",a.dp(176)>360?1:2));x.add(tile,pic,MATCH_PARENT,0);
  TextView go=a.txt("翻开看看  ›",13,-1,true);go.setBackground(a.bg(0x24ffffff,18));
  x.add(tile,go,100,34);
  tile.setContentDescription(year+" 年度回顾，翻开看看");
  tile.setOnClickListener(v->{
   if(season(a.calendar.get())==year)new YearPages(a).open();
   else if(a.wall!=null)a.wall.syncYear(a.calendar.get());
  });
  return tile;
 }
 static final int OPEN=0,SURPRISE=1,LETTER=2,NIGHT=3,FIRST_EXTRA=4;
 static final String[] LABELS={"翻开书架","书页间的巧合","时间的回信","最后"};
 static final String[] ART={"folder","surprise","lamp","tucked"};
 final ArrayList<Integer> deck=new ArrayList<>();
 YearExport export;

 final Main a;
 final Experience x;
 final Store owner;
 final Dialog dialog;
 final LinearLayout shell,progress,header,footer;
 final ScrollView scroll;
 final Pages host;
 final YearStage stage;
 boolean finished,opening,stillNight,pageReady;
 TurnHint swipeHint;
 // Keep the text centered on the rocker; the chevrons occupy only the left gutter.
 final class TurnHint extends TextView{
  final Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);
  final Path arrow=new Path();
  android.animation.ValueAnimator reveal;
  float shift;
  TurnHint(){
   super(YearPages.this.a);
   a.formatLabel(this,"滑动翻页",13,0xffded6f5,false);
   setContentDescription("向左滑动查看下一页");
   setMaxLines(1);setPadding(dp(27),0,dp(27),0);
   setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
   stroke.setColor(0xffbfa4ff);stroke.setStyle(Paint.Style.STROKE);
   stroke.setStrokeWidth(1.85f);stroke.setStrokeCap(Paint.Cap.ROUND);stroke.setStrokeJoin(Paint.Join.ROUND);
   arrow.moveTo(7.4f,3.8f);arrow.lineTo(3.2f,8);arrow.lineTo(7.4f,12.2f);
   setVisibility(INVISIBLE);
  }
  @Override protected void onDraw(Canvas canvas){
   float unit=getResources().getDisplayMetrics().density;
   float label=getPaint().measureText(getText().toString());
   canvas.save();
   canvas.translate(getScrollX()+(getWidth()-label)/2-(22+shift)*unit,getScrollY()+getHeight()/2f-8*unit);
   canvas.scale(unit,unit);
   stroke.setAlpha(255);canvas.drawPath(arrow,stroke);
   canvas.translate(5.6f,0);stroke.setAlpha(107);canvas.drawPath(arrow,stroke);
   canvas.restore();
   super.onDraw(canvas);
  }
  void ready(boolean visible){
   if(visible==(getVisibility()==VISIBLE))return;
   resetHint();setVisibility(visible?VISIBLE:INVISIBLE);
   if(!visible||stage.web==null||!android.animation.ValueAnimator.areAnimatorsEnabled())return;
   setAlpha(0f);
   reveal=android.animation.ValueAnimator.ofFloat(0,900);
   reveal.setDuration(900);reveal.setInterpolator(null);
   reveal.addUpdateListener(anim->{
    float ms=(float)anim.getAnimatedValue();
    float fade=Math.min(1,ms/240);
    setAlpha(fade*(2-fade));
    double t=Math.max(0,(ms-220)/680);
    shift=(float)(2-2*Math.cos(2*Math.PI*t));
    invalidate();
   });
   reveal.start();
  }
  void resetHint(){
   if(reveal!=null){reveal.cancel();reveal=null;}
   shift=0;setAlpha(1f);
  }
  @Override protected void onDetachedFromWindow(){resetHint();super.onDetachedFromWindow();}
 }
 boolean canTurn(int target){
  if(book==null||target<0||target>=deck.size())return false;
  return finished||target==page||pageReady&&target<=page+1;
 }
 void updateNavigation(){
  for(int i=0;i<progress.getChildCount();i++){
   View hit=progress.getChildAt(i);
   boolean allowed=canTurn(i)&&(details||page!=i);
   hit.setEnabled(allowed);hit.setClickable(allowed);
  }
  if(swipeHint!=null)swipeHint.ready(!details&&pageReady&&page+1<deck.size());
 }
 void pageShown(){
  if(book==null||details||!dialog.isShowing()||a.store!=owner)return;
  pageReady=true;
  if(kind()==NIGHT)finishNight();
  updateNavigation();
 }
 String finishedKey(){return a.key+"-annual-complete-"+year;}
 void finishNight(){
  if(book==null||details||kind()!=NIGHT||!dialog.isShowing()||a.store!=owner)return;
  if(!finished){finished=true;a.prefs.edit().putBoolean(finishedKey(),true).apply();}
  stillNight=true;
  if(replay!=null)replay.setVisibility(View.VISIBLE);
 }
 TextView replay;
 final int current;
 int year,page,ink,muted,accent,surface;
 volatile int generation;
 boolean details,loading;
 YearBook book;
 YearPages(Main a){
  this.a=a;current=year=a.calendar.get().getYear();x=a.ux;owner=a.store;
  dialog=new Dialog(a);shell=x.col();header=x.row();progress=x.row();footer=x.row();
  scroll=new ScrollView(a);host=new Pages();host.addView(scroll,MATCH_PARENT,MATCH_PARENT);
  stage=new YearStage(this);
 }
 int dp(int n){return a.dp(n);}
 void open(){
  if(owner==null||season(a.calendar.get())!=current)return;
  x.dismiss();x.dialog=dialog;a.activeReview=this;
  dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  dialog.setContentView(shell);
  dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
  dialog.setOnDismissListener(ignored->{
   generation++;stage.destroy();book=null;cancelExport();scroll.removeAllViews();
   if(a.activeReview==this)a.activeReview=null;
   if(x.dialog==dialog)x.dialog=null;
  });
  dialog.setOnKeyListener((v,key,event)->{
   if(key!=KeyEvent.KEYCODE_BACK||(!details&&page==0))return false;
   if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled())back();
   return true;
  });
  shell.setPadding(0,0,0,dp(14));
  x.pad(progress,18,0);x.pad(header,16,0);x.pad(footer,12,0);x.pad(scroll,14,0);
  x.add(shell,progress,MATCH_PARENT,36);x.add(shell,header,MATCH_PARENT,48);
  scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
  x.add(shell,host,MATCH_PARENT,0);
  a.space(shell,4);x.add(shell,footer,MATCH_PARENT,52);
  dialog.show();dialog.getWindow().setLayout(MATCH_PARENT,MATCH_PARENT);
  load(year);
 }
 void load(int chosen){
  if(chosen<Migration.firstYear(a,current)||chosen>current)return;
  final int ticket=++generation;
  stage.hide();year=chosen;book=null;page=0;details=false;deck.clear();
  finished=a.prefs.getBoolean(finishedKey(),false);
  pageReady=false;stillNight=finished;opening=!stillNight;
  loading=true;frame();
  if(opening)loadingCover();else message("正在翻到最后一页…","");
  a.index.execute(()->{
   if(generation!=ticket||a.store!=owner)return;
   YearBook next=new YearBook(owner,chosen,ZoneId.systemDefault(),System.currentTimeMillis(),
    ()->generation!=ticket||a.store!=owner);
   boolean ok=true;
   try{next.read();}catch(java.util.concurrent.CancellationException e){return;}
   catch(RuntimeException unavailable){ok=false;}
   boolean complete=ok;
   a.runOnUiThread(()->{
    if(generation!=ticket||a.store!=owner||x.dialog!=dialog||!dialog.isShowing())return;
    loading=false;
    if(opening&&scroll.getChildCount()>0){
     View cover=scroll.getChildAt(0);cover.setContentDescription(null);cover.invalidate();
    }
    if(!complete||next.total==0)stage.hide();
    if(!complete){message("暂时没能翻开书架","这次没有读完本地记录。请稍后再试。");return;}
    if(next.total==0){message("这格书架还空着","暂时没有能展示的笔记。等索引完成，再来翻翻吧。");return;}
    book=next;arrange();if(stillNight)page=deck.size()-1;show(0);
   });
  });
  stage.load();
  if(stage.ready)stage.loading();
 }
 // Match the canvas before WebView is ready, including when a fast query
 // finishes before the first frame. Keep the status readable by TalkBack.
 void loadingCover(){
  x.pad(scroll,0,0);
  scroll.removeAllViews();scroll.scrollTo(0,0);
  View cover=new View(a){
   final Bitmap first=illustration(a,"opening",1);
   final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
   final RectF bounds=new RectF();
   protected void onDraw(Canvas canvas){
    float scale=Math.min(getWidth()/420f,getHeight()/680f);
    float cx=getWidth()/2f,cy=getHeight()/2f;
    bounds.set(cx-210*scale,cy-340*scale,cx+210*scale,cy+340*scale);
    if(first!=null)canvas.drawBitmap(first,null,bounds,paint);
    if(loading){
     paint.setTextAlign(Paint.Align.CENTER);paint.setColor(0xffded6f5);
     paint.setTextSize(15*scale);
     canvas.drawText("正在读取笔记库…",cx,cy+107*scale-(paint.ascent()+paint.descent())/2,paint);
    }
   }
  };
  cover.setContentDescription("正在读取笔记库…");
  scroll.addView(cover,MATCH_PARENT,MATCH_PARENT);
 }
 void message(String title,String subtitle){
  LinearLayout b=body();head(b,title);if(!subtitle.isEmpty())caption(b,subtitle);
 }
 LinearLayout body(){
  x.pad(scroll,14,0);
  scroll.removeAllViews();scroll.scrollTo(0,0);
  LinearLayout b=x.col();b.setGravity(Gravity.CENTER);x.pad(b,6,10);
  scroll.addView(b,MATCH_PARENT,WRAP_CONTENT);
  return b;
 }
 int kind(){return deck.isEmpty()?OPEN:deck.get(page);}
 String label(int id){return id==LETTER&&book.letter.effect.equals("saved")?"收藏夹":id<FIRST_EXTRA?LABELS[id]:book.extras.get(id-FIRST_EXTRA).label;}
 String artwork(int id){return id<FIRST_EXTRA?ART[id]:book.extras.get(id-FIRST_EXTRA).art;}
 void arrange(){
  int old=kind();
  deck.clear();deck.add(OPEN);
  for(int i=0;i<COUNT-FIRST_EXTRA;i++){
   if(i==3)deck.add(SURPRISE);
   deck.add(FIRST_EXTRA+i);
  }
  deck.add(LETTER);deck.add(NIGHT);
  page=Math.max(0,deck.indexOf(old));
 }
 void frame(){
  ink=0xfffffaff;muted=0xffd7d7f0;accent=0xffffd18b;surface=0xff33385c;
  int[] shades={0xff141b47,0xff10122a};
  shell.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,shades));
  progress.removeAllViews();header.removeAllViews();footer.removeAllViews();
  for(int i=0;i<deck.size();i++){
   final int target=i;
   FrameLayout hit=new FrameLayout(a);
   hit.setContentDescription("第 "+(i+1)+" 页，"+label(deck.get(i)));
   hit.setSelected(!details&&i==page);
   hit.setOnClickListener(v->{if(canTurn(target)&&(details||target!=page))show(target-page);});
   View bar=new View(a);bar.setBackground(a.bg(i<=page?accent:0x44ffffff,3));
   FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(MATCH_PARENT,dp(3),Gravity.CENTER);
   lp.setMargins(dp(2),0,dp(2),0);hit.addView(bar,lp);x.add(progress,hit,0,36);
  }
  progress.setContentDescription(deck.isEmpty()?"年度回顾":"年度回顾，第 "+(page+1)+" 页，共 "+deck.size()+" 页");
  x.add(header,x.logoView(),25,25);a.spaceHorizontal(header,5);
  TextView logo=a.txt("kukuO",17,ink,true);logo.setTypeface(a.latin);x.add(header,logo,WRAP_CONTENT,42);
  TextView title=x.act(year+" 年度回顾",13,muted,this::about);
  title.setContentDescription(year+" 年度回顾，切换年份和查看统计说明");
  title.setEnabled(book!=null);title.setMaxLines(1);
  title.setAutoSizeTextTypeUniformWithConfiguration(dp(10),dp(15),1,0);
  x.add(header,title,0,44);
  if(swipeHint!=null&&swipeHint.getParent()==host)host.removeView(swipeHint);
  swipeHint=null;
  if(book!=null&&!details&&page+1<deck.size()){
   swipeHint=new TurnHint();
   host.addView(swipeHint,dp(118),dp(26));
  }
  updateNavigation();
  if(book!=null)x.add(header,x.icon("info",muted,"回顾说明",this::about),44,44);
  x.add(header,x.icon("close",ink,"关闭年度回顾",dialog::dismiss),44,44);
 }
 void about(){
  if(book==null)return;
  if(details){show(0);return;}
  stage.hide();details=true;frame();LinearLayout b=body();
  head(b,"笔记的这一年");
  caption(b,"选择想翻看的年份");
  LinearLayout years=x.row();
  int span=Math.min(2,current-Migration.firstYear(a,current));
  for(int i=span;i>=0;i--){
   int y=current-i;
   TextView chip=x.act(""+y,16,y==year?a.WHITE:ink,()->load(y));
   chip.setSelected(y==year);chip.setBackground(a.bg(y==year?a.RED:surface,16));
   if(i!=span)a.spaceHorizontal(years,8);x.add(years,chip,0,48);
  }
  a.space(b,16);x.put(b,years);a.space(b,18);
  paper(b,"这一年的时间档案","笔记属性里的创建日期　"+book.created+" 篇\n本机创建时间　"+book.localYear+" 篇\n\n新增只统计以上两项，每篇只计一次。搬家可能改变本机创建时间。\n\n缺少创建日期的笔记中，有 "+book.observedYear+" 篇在这一年和 kukuO 初次见面。首次扫描只建立基准。另有 "+book.estimated+" 篇文件名带有这一年的时间戳，仅供参考。");
  a.space(b,12);
  paper(b,"这几页怎么算的？","书架只计当前库内可见的 Markdown 笔记和白板，共 "+book.total+" 篇，其中白板 "+book.boards+" 张。附件不计入。每篇一本，每层放 5、7 或 12 本。\n\n"+
   "有 "+book.updated+" 篇笔记的最后修改时间落在这一年。缺少创建和初次见面记录时，首页会显示这个数字。后来又改过的笔记只计入最后一次修改所在的年份。"+
   "\n\n小怪书从少量候选中挑选。正文里有至少五张不同的本地图片时，可能会翻到一本相册。"+
   "\n\n夜里最晚的一页按本机时间从 22:00 排到次日 04:59，越靠近清晨越晚。只比较所选年份内留存的文件最后修改时间，跳过集中变动。缺少文件时间时，会看已确认的夜间改动或批注。文件时间不能证明写作时间。"+
   "\n\n回顾在本机生成，不会改动原笔记。");
  x.add(footer,x.act("继续翻阅",16,ink,()->show(0)),MATCH_PARENT,48);
 }
 void back(){if(details)show(0);else dialog.dismiss();}
 void restart(){
  if(book==null||details||!finished)return;
  finished=false;stillNight=false;opening=true;page=0;show(0);
 }
 void move(int delta){if(!details&&delta!=0)show(delta);}
 void show(int delta){
  if(!canTurn(page+delta))return;
  pageReady=finished;
  cancelExport();page+=delta;details=false;frame();
  int pageType=kind();String label=label(pageType);
  YearBook.Story s=story(pageType);
  if(!stage.ready&&(stage.web==null||pageType!=OPEN))staticPage();
  replay=null;
  if(pageType!=OPEN)opening=false;
  if(pageType==NIGHT){
   replay=x.act("重新播放",15,ink,this::restart);
   replay.setVisibility(finished?View.VISIBLE:View.INVISIBLE);
   x.add(footer,replay,100,48);
  }
  TextView share=x.inline(x.act("分享",14,ink,this::share),"share",16);
  x.add(footer,share,0,48);
  if(pageType==NIGHT){
   TextView close=x.act("合上书  ♡",16,0xff342349,dialog::dismiss);
   close.setBackground(a.bg(0xffeee3ff,24));x.add(footer,close,100,48);
  }
  stage.show(s,label,page);
  if(stage.web==null)pageShown();
  if(delta!=0&&stage.web==null&&android.animation.ValueAnimator.areAnimatorsEnabled()){
   scroll.animate().cancel();scroll.setTranslationX(dp(14)*Integer.signum(delta));
   scroll.animate().translationX(0).setDuration(155).start();
  }
  shell.announceForAccessibility("第 "+(page+1)+" 页，"+label);
 }
 void staticPage(){
  if(book==null||details)return;
  LinearLayout b=body();
  render(b,kind());
  if(stage.web==null&&swipeHint!=null){
   host.removeView(swipeHint);
   a.space(b,12);x.add(b,swipeHint,MATCH_PARENT,26);
  }
 }
 void render(LinearLayout b,int pageType){
  String label=label(pageType);
  TextView eyebrow=a.txt(label,14,accent,true);eyebrow.setLetterSpacing(.12f);
  x.put(b,eyebrow);a.space(b,14);
  YearBook.Story s=story(pageType);
  if(pageType==NIGHT){goodnight(b,s);return;}
  ArrayList<Store.Row> group=s.effect.equals("heart")?book.hearts:book.spread;
  if((s.effect.equals("saved")||s.effect.equals("heart"))&&!group.isEmpty()){
   if(s.effect.equals("heart")){
    ImageView heart=new ImageView(a);
    heart.setImageDrawable(new Glyph("heart",0xffff658d,a.dark));heart.setSelected(true);
    heart.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    x.add(b,heart,32,32);
   }
   FrameLayout pile=new FrameLayout(a);
   int n=group.size(),width=Math.min(dp(112),a.getResources().getDisplayMetrics().widthPixels/4);
   for(int i=n-1;i>=0;i--){
    View cover=a.covers.card(group.get(i),true);
    int side=n==1?0:n==2?(i==0?-1:1):i==0?0:i==1?-1:1;
    cover.setRotation(side*6f);cover.setTranslationX(side*width*(n==2?.51f:.98f));
    cover.setElevation(dp(2));
    pile.addView(cover,new FrameLayout.LayoutParams(width,width*3/2,Gravity.CENTER));
   }
   x.add(b,pile,MATCH_PARENT,204);
  }else art(b,artwork(pageType),s.title.isEmpty()?206:156);
  head(b,s.head);
  if(!s.title.isEmpty())filename(b,s.title);
  if(!s.main.isEmpty()){a.space(b,9);caption(b,s.main);}
  if(!s.quote.isEmpty()){
   a.space(b,10);TextView excerpt=x.text(s.quote,14,muted,false);
   excerpt.setLineSpacing(dp(4),1);x.put(b,excerpt);
  }
 }
 void filename(LinearLayout b,String title){
  TextView t=x.text(title.startsWith("“")&&title.endsWith("”")?title:"“"+title+"”",19,ink,true);
  t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_BALANCED);t.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
  t.setLineSpacing(dp(3),1);a.space(b,8);x.put(b,t);
 }
 void cancelExport(){if(export!=null){export.close();export=null;}}
 void share(){
  if(book==null||details)return;
  stage.hide();details=true;frame();
  export=new YearExport(this);export.open();
 }
 void head(LinearLayout b,String words){
  TextView t=a.txt("",a.getResources().getConfiguration().screenWidthDp<350?23:26,ink,true);
  t.setTypeface(a.strong);t.setGravity(Gravity.START);t.setLineSpacing(dp(4),1);
  SpannableString line=new SpannableString(words);
  java.util.regex.Matcher n=java.util.regex.Pattern.compile("[0-9][0-9,]*(?::[0-9]{2})?").matcher(words);
  while(n.find())line.setSpan(new ForegroundColorSpan(accent),n.start(),n.end(),0);
  t.setText(line);x.put(b,t);
 }
 void caption(LinearLayout b,String words){
  TextView t=x.text(words,16,ink,false);t.setGravity(Gravity.START);t.setLineSpacing(dp(6),1);x.put(b,t);
 }
 LinearLayout paper(LinearLayout b,String title,String words){
  LinearLayout note=x.col();note.setBackground(a.bg(surface,18));x.pad(note,17,16);
  TextView t=x.text(title,16,accent,true);x.ell(t,3);x.put(note,t);
  if(!words.isEmpty()){
   a.space(note,10);TextView v=x.text(words,15,ink,false);v.setLineSpacing(dp(4),1);x.put(note,v);
  }
  x.put(b,note);return note;
 }
 void art(LinearLayout b,String name,int h){
  ImageView pic=new ImageView(a);
  pic.setScaleType(ImageView.ScaleType.FIT_CENTER);
  pic.setImageBitmap(x.asset("year/"+name+".webp"));
  pic.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  a.space(b,12);x.add(b,pic,MATCH_PARENT,h);a.space(b,14);
 }
 YearBook.Story story(int id){
  switch(id){
   case OPEN:return book.openingStory();
   case SURPRISE:return book.surprise;
   case LETTER:return book.letter;
   case NIGHT:return ending();
   default:return book.extras.get(id-FIRST_EXTRA).story;
  }
 }
 YearBook.Story ending(){
  String[] wishes={"月亮替我夹住这一页。\n晚安，明天再翻。","书页可以等到明天。\n晚安，做个软乎乎的梦。","这页读完，灯就关啦。\n晚安，祝你好梦。","我把星星夹进书里啦。\n晚安，明天见。"};
  boolean found=book.nightNote!=null;
  String head=!found?"合上这一年的书。":book.nightFile!=0?"夜里最晚的一页":
    book.nightTime==0?"有一页，在夜里改过。":"夜里最晚的批注";
  return new YearBook.Story(head,wishes[book.cycle(wishes.length,510)],
    found?book.nightNote.cardTitle():"","").scene("night",book.nightNote);
 }
 void goodnight(LinearLayout b,YearBook.Story s){
  boolean found=s.note!=null;
  art(b,"tucked",found?146:204);
  if(!book.nightClock().isEmpty()){
   TextView clock=a.txt(book.nightClock(),45,accent,true);
   clock.setTypeface(a.latin);x.put(b,clock);
  }
  if(found){x.put(b,a.txt(book.nightLabel(),14,muted,false));a.space(b,21);}
  head(b,s.head);
  if(found)filename(b,s.title);
  a.space(b,12);caption(b,s.main);
 }
 final class Pages extends FrameLayout{
  float downX,downY;boolean horizontal,locked,canSwipe;
  final int slop;
  Pages(){super(a);slop=ViewConfiguration.get(a).getScaledTouchSlop();}
  @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
   super.onLayout(changed,left,top,right,bottom);
   if(swipeHint==null||swipeHint.getParent()!=this)return;
   // Match the centered 420 × 680 stage. A2 optical anchor at (312,705).
   float scale=Math.min(getWidth()/420f,getHeight()/680f);
   int w=swipeHint.getMeasuredWidth(),h=swipeHint.getMeasuredHeight();
   int x=Math.round((getWidth()-w)/2f+102*scale);
   int y=Math.round((getHeight()-h)/2f+305*scale);
   x=Math.max(0,Math.min(x,getWidth()-w));y=Math.max(0,Math.min(y,getHeight()-h));
   swipeHint.layout(x,y,x+w,y+h);
  }
  public void onWindowFocusChanged(boolean focused){
   super.onWindowFocusChanged(focused);
   if(focused&&season(a.calendar.get())!=current){dialog.dismiss();return;}
   stage.focus(focused);
  }
  public boolean dispatchTouchEvent(MotionEvent e){
   int type=e.getActionMasked();
   if(type==MotionEvent.ACTION_DOWN){canSwipe=pageReady&&!details;horizontal=locked=false;downX=e.getX();downY=e.getY();}
   float dx=e.getX()-downX,dy=e.getY()-downY;
   if(type==MotionEvent.ACTION_MOVE&&!locked&&Math.max(Math.abs(dx),Math.abs(dy))>slop){
    locked=true;horizontal=!details&&Math.abs(dx)>Math.abs(dy)*1.4f;
    if(horizontal){
     MotionEvent c=MotionEvent.obtain(e);c.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(c);c.recycle();
    }
   }
   if(!horizontal)return super.dispatchTouchEvent(e);
   if(canSwipe&&type==MotionEvent.ACTION_UP&&Math.abs(dx)>dp(42))move(dx<0?1:-1);
   return true;
  }
 }
}
