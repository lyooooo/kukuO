package app.weizhuang.biji;

import android.app.*;
import android.graphics.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
import java.io.*;
import static android.view.ViewGroup.LayoutParams.*;
import static app.weizhuang.biji.Store.Row;

final class CoverEditor {
 final Covers covers;
 final Main a;
 final Experience ux;
 final Store db;
 final Row original;
 final View page;
 Row row;
 long seed,key;
 Style style;
 FrameLayout preview;
 TextView message,change,toggle,save;
 EditText field;
 Dialog dialog;
 Selection selection;
 SeekBar seek;
 LinearLayout range;
 CoverBook book;
 String section="";
 int base=-1,from=-1,to=-1,first=-1;volatile int revision;
 boolean internal,auto,custom,busy;
 volatile boolean closed;
 final ArrayList<String> suggestions=new ArrayList<>();
 int dp(int n){return a.dp(n);}
 CoverEditor(Covers c,Row note){
  covers=c;a=c.a;ux=a.ux;db=a.store;original=note;page=a.root;
 }
 void open(){
  a.io.execute(()->{
   List<Row> rows=db.query("id=?",Long.toString(original.id));
   if(rows.isEmpty()||rows.get(0).cover!=null)return;
   covers.prepare(db,new ExcerptPicker(),rows,a.pivot);
   row=rows.get(0);seed=row.coverSeed;key=Style.mix(row.id,seed);
   Map<String,String> opts=ExcerptPicker.candidates(row);
   Set<Integer> common=db.repeated(opts.keySet());
   for(Map.Entry<String,String> item:opts.entrySet())if(!common.contains(item.getKey().hashCode()))suggestions.add(item.getValue());
   a.runOnUiThread(()->{
    if(a.store!=db||page!=a.root||a.isFinishing())return;
    style=covers.resolve(row,key);show();readBook();
   });
  });
 }
 void readBook(){
  a.images.execute(()->{
   CoverBook source=new CoverBook(row.excerpt);
   boolean cached=false;
   try{source.read(db.cr.openInputStream(db.uri(row.doc)),()->closed);}
   catch(IOException|RuntimeException ex){
    cached=true;source=new CoverBook(row.excerpt);
    try{
     if(row.samples!=null)source.append(row.samples.replace((char)0x2028,'\n'));
     if(source.length==0)source.append(row.excerpt);source.finish();
    }catch(IOException ignored){return;}
   }
   CoverBook ready=source;boolean fallback=cached;
   a.runOnUiThread(()->{
    if(closed)return;
    book=ready;seek.setMax(Math.max(1,ready.length-1));seek.setEnabled(ready.length>0);
    selection.hint=fallback?"原文不可用 · 缓存摘录":ready.length==0?"正文暂无可选文字":"拖动两端调范围 · 点句子选取";
    int pos=row.start>=0&&row.end<=ready.length?row.start:Math.max(0,ready.match);
    if(!custom&&!auto)jump(pos,false);selection.invalidate();
   });
  });
 }
 void show(){
  LinearLayout b=ux.sheet("");
  LinearLayout title=ux.row();
  ux.add(title,ux.act("取消",15,a.GRAY,ux::dismiss),56,48);
  ux.add(title,a.txt("编辑封面",17,a.BLACK,true),0,48);
  ux.add(title,ux.act("自动生成",13,a.RED,this::restore),76,48);ux.put(b,title);
  preview=new FrameLayout(a);preview.setBackground(a.bg(a.BG,18));
  int height=Math.max(150,Math.min(245,(int)(a.getResources().getDisplayMetrics().heightPixels*.30f/a.getResources().getDisplayMetrics().density)));
  ux.add(b,preview,MATCH_PARENT,height);
  GestureDetector gestures=new GestureDetector(a,new GestureDetector.SimpleOnGestureListener(){
   public boolean onDown(MotionEvent e){return true;}
   public boolean onDoubleTap(MotionEvent e){next();return true;}
  });
  preview.setOnTouchListener(new View.OnTouchListener(){
   float x,y;int axis;
   public boolean onTouch(View v,MotionEvent e){
    gestures.onTouchEvent(e);
    if(e.getActionMasked()==0){x=e.getX();y=e.getY();axis=0;v.getParent().requestDisallowInterceptTouchEvent(true);}
    if(e.getActionMasked()==2){
     float dx=e.getX()-x,dy=e.getY()-y;
     if(axis==0&&Math.max(Math.abs(dx),Math.abs(dy))>dp(12))axis=Math.abs(dx)>Math.abs(dy)?1:2;
     if(axis==2&&Math.abs(dy)>dp(28)){step(dy<0?1:-1);y=e.getY();}
     if(axis==1&&Math.abs(dx)>dp(50)){
      int i=0;for(int j=0;j<covers.styles.size();j++)if(covers.styles.get(j).uid.equals(style.uid))i=j;
      choose(covers.styles.get(Math.floorMod(i+(dx<0?1:-1),covers.styles.size())));x=e.getX();
     }
    }
    return true;
   }
  });
  message=a.txt("",12,a.GRAY,false);ux.add(b,message,MATCH_PARENT,32);
  LinearLayout tools=ux.row();
  ux.add(tools,ux.act("换一句",14,a.RED,this::next),0,46);
  change=ux.act("封面样式",14,a.RED,()->styles(!picking));
  ux.ell(change,1);ux.add(tools,change,0,46);
  toggle=ux.act("自定义",14,a.RED,()->custom(!custom));ux.add(tools,toggle,0,46);ux.put(b,tools);
  field=new EditText(a);field.setTypeface(a.regular);field.setTextColor(a.BLACK);field.setTextSize(16);field.setHint("输入封面文字");
  field.setHintTextColor(a.GRAY);field.setMinLines(3);field.setMaxLines(5);field.setBackground(a.bg(a.BG,14));ux.pad(field,12,10);
  field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(180)});field.setText(row.excerpt);
  field.addTextChangedListener(new Experience.Watch(){
   public void afterTextChanged(Editable t){if(!internal){revision++;auto=false;from=to=-1;render();}}
  });
  ux.put(b,field);field.setVisibility(View.GONE);
  range=ux.col();selection=new Selection();selection.setBackground(a.bg(a.BG,16));
  ux.add(range,selection,MATCH_PARENT,172);
  seek=a.slider();seek.setEnabled(false);seek.setContentDescription("全文位置");
  seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){jump(s.getProgress(),true);}
   public void onProgressChanged(SeekBar s,int n,boolean user){if(user)jump(n,true);}
  });
  ux.add(range,seek,MATCH_PARENT,40);ux.put(b,range);
  tray=ux.col();LinearLayout summary=ux.row();
  ux.add(summary,ux.text("选择样式",15,a.BLACK,true),0,44);
  current=ux.act("",13,a.RED,()->covers.positionMenu(style,this::movePet));current.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);ux.ell(current,1);
  ux.add(summary,current,0,44);ux.put(tray,summary);
  strip=new HorizontalScrollView(a);choices=ux.row();strip.addView(choices);
  ux.add(tray,strip,MATCH_PARENT,160);ux.add(b,tray,MATCH_PARENT,212);tray.setVisibility(View.GONE);
  a.space(b,8);
  LinearLayout actions=ux.row();
  TextView share=ux.inline(ux.act("分享",15,a.RED,this::share),"share",18);
  share.setBackground(a.bg(a.soft,25));share.setContentDescription("分享当前封面图片，不更改封面");
  a.add(actions,share,0,48,2);a.spaceHorizontal(actions,12);
  save=ux.button("设为封面",this::save);a.add(actions,save,0,48,3);ux.put(b,actions);
  ux.present(b,false);dialog=ux.dialog;
  dialog.setOnDismissListener(d->{closed=true;if(ux.dialog==dialog)ux.dialog=null;});
  dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  render();
 }
 LinearLayout tray,choices;
 HorizontalScrollView strip;
 TextView current;
 boolean picking;
 void styles(boolean open){
  picking=open;
  message.setText(open?"左右滑动浏览 · 点选预览 · 设为封面后生效":"上下滑选文字 · 左右滑换样式 · 双击换一句");
  field.setVisibility(!open&&custom?View.VISIBLE:View.GONE);
  range.setVisibility(!open&&!custom?View.VISIBLE:View.GONE);
  tray.setVisibility(open?View.VISIBLE:View.GONE);
  change.setText(open?"选择文字":"封面样式");
  change.setBackground(open?a.bg(a.soft,14):null);
  if(open){
   ((InputMethodManager)a.getSystemService(Main.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(field.getWindowToken(),0);
   choices.removeAllViews();
   String sample=field.getText().toString().trim();
   if(sample.isEmpty())sample="慢慢来";
   for(Style item:covers.styles){
    LinearLayout tile=ux.col();tile.setGravity(Gravity.CENTER);tile.setContentDescription(item.name);
    Covers.Art art=covers.new Art(covers.effective(item),sample,key);ux.round(art,10);
    ux.add(tile,art,92,112);a.space(tile,4);
    TextView name=a.txt(item.name,12,a.BLACK,true);ux.ell(name,1);ux.add(tile,name,92,22);
    tile.setOnClickListener(v->choose(item));ux.add(choices,tile,104,150);a.spaceHorizontal(choices,8);
   }
   updateTray();
  }else{
   choices.removeAllViews();
   if(custom)field.requestFocus();
  }
 }
 void updateTray(){
  if(!picking)return;
  current.setText(style.pet==0?style.name:"图案位置 · "+Covers.POSITIONS[style.position+1]+" ›");
  for(int i=0;i<covers.styles.size();i++){
   LinearLayout tile=(LinearLayout)choices.getChildAt(i*2);
   Style item=covers.styles.get(i);boolean on=item.uid.equals(style.uid);
   tile.setSelected(on);
   android.graphics.drawable.GradientDrawable bg=a.bg(on?a.soft:a.BG,14);
   if(on)bg.setStroke(dp(2),a.RED);
   tile.setBackground(bg);
   TextView name=(TextView)tile.getChildAt(2);
   name.setText((on?"✓ ":"")+item.name);name.setTextColor(on?a.RED:a.BLACK);
   if(on)strip.post(()->{if(!closed&&picking&&tile.isSelected())strip.smoothScrollTo(tile.getLeft()-(strip.getWidth()-tile.getWidth())/2,0);});
  }
 }
 void custom(boolean on){
  if(picking)styles(false);
  custom=on;field.setVisibility(on?View.VISIBLE:View.GONE);range.setVisibility(on?View.GONE:View.VISIBLE);
  toggle.setText(on?"从原文选取":"自定义");
  InputMethodManager keyboard=(InputMethodManager)a.getSystemService(Main.INPUT_METHOD_SERVICE);
  if(on){field.requestFocus();field.setSelection(field.length());field.post(()->{if(!closed)keyboard.showSoftInput(field,0);});}
  else{keyboard.hideSoftInputFromWindow(field.getWindowToken(),0);jump(Math.max(0,base+Math.max(0,from)),false);}
 }
 void choose(Style s){revision++;style=covers.effective(s);auto=false;render();}
 void set(String t){internal=true;field.setText(t);internal=false;render();}
 final Runnable draw=()->drawPreview();
 boolean pending,sharing;
 void render(){
  pending=true;
  preview.removeCallbacks(draw);preview.postOnAnimation(draw);
 }
 void movePet(int pos){
  style=new Style(style.json());style.position=pos;auto=false;revision++;render();
 }
 void drawPreview(){
  if(closed)return;
  String text=field.getText().toString().trim();
  pending=false;preview.removeAllViews();
  Covers.Art art=covers.new Art(style,text,key);
  covers.fit(art,Math.max(110,Math.round((preview.getLayoutParams().height-dp(14))/a.getResources().getDisplayMetrics().density)));preview.addView(art);
  covers.enableDrag(art,this::movePet);
  updateTray();
  message.setText(picking?"左右滑动浏览 · 点选预览 · 设为封面后生效":auto?"自动生成 · 设为封面后生效":"上下滑选文字 · 左右滑换样式 · 双击换一句");
  art.post(()->{
   if(art.getParent()!=preview||text.isEmpty()||closed)return;
   if(!String.join("",art.lines).replaceAll("\\s","").equals(text.replaceAll("\\s","")))
    message.setText("文字有点多，试试缩短选段或换个样式");
  });
 }
 void next(){
  if(picking)styles(false);
  if(custom)custom(false);
  if(suggestions.isEmpty()){step(1);return;}
  List<String> options=new ArrayList<>(suggestions);
  int cap=style.count(key)*(style.bg>=7?7:8);
  options.sort((x,y)->Long.compare(ExcerptPicker.rank(y,cap,key),ExcerptPicker.rank(x,cap,key)));
  int i=options.indexOf(field.getText().toString());
  if(options.size()==1&&i==0){step(1);return;}
  String text=options.get((i+1)%options.size());
  auto=false;revision++;from=to=-1;
  int p=section.indexOf(text);if(p>=0){from=p;to=p+text.length();seek.setProgress(base+p);}
  set(text);selection.center();
 }
 void restore(){
  if(picking)styles(false);
  if(custom)custom(false);
  int request=++revision;long fresh=new Random().nextLong()&Long.MAX_VALUE;
  a.io.execute(()->{
   List<Row> rows=db.query("id=?",Long.toString(row.id));if(rows.isEmpty())return;
   // Recompute only on explicit reset. Older indexes did not retain list boundaries.
   try{
    String body=Notes.body(db.raw(row.doc,131072));
    Vault current=db.vault;
    if(!body.isEmpty())rows.get(0).samples=Notes.excerptsBody(body,new Random(fresh),current==null||current.isTemplate(row.path)?null:current.templates);
   }catch(IOException|RuntimeException ignored){}
   new ExcerptPicker().select(db,rows,fresh,covers.choices,covers.glyphs);
   Row r=rows.get(0);
   a.runOnUiThread(()->{
    if(closed||request!=revision||r.excerpt==null)return;
    seed=fresh;key=Style.mix(r.id,fresh);style=covers.style(key);auto=true;
    from=to=-1;set(r.excerpt);selection.center();
   });
  });
 }
 void jump(int absolute,boolean select){
  if(book==null||book.length==0)return;
  int pos=Math.max(0,Math.min(book.length-1,absolute));
  int block=Math.max(0,pos/CoverBook.BLOCK-1);
  // Locating existing text after the read must not cancel an explicit auto-generation.
  int request=select?++revision:revision;
  if(block==first){locate(pos,select);return;}
  a.images.execute(()->{
   if(closed||revision!=request)return;
   try{
    String chunk=book.window(block);
    a.runOnUiThread(()->{
     if(closed||revision!=request)return;
     section=chunk;first=block;base=block*CoverBook.BLOCK;from=to=-1;
     selection.layoutText();locate(pos,select);
    });
   }catch(IOException ignored){}
  });
 }
 void locate(int pos,boolean select){
  int i=pos-base;
  if(select){sentence(i);return;}
  String text=field.getText().toString();
  int at=section.startsWith(text,i)?i:section.indexOf(text);
  if(at>=0){from=at;to=at+text.length();}
  seek.setProgress(at<0?pos:base+at);selection.center();
 }
 boolean boundary(int i){
  return i<=0||i>=section.length()||"。！？!?；;\n".indexOf(section.charAt(i-1))>=0||
   section.charAt(i-1)=='.'&&Character.isWhitespace(section.charAt(i))&&(i<2||!Character.isDigit(section.charAt(i-2)));
 }
 void sentence(int i){
  if(section.isEmpty())return;
  i=Math.max(0,Math.min(i,section.length()-1));
  while(i<section.length()-1&&Character.isWhitespace(section.charAt(i)))i++;
  int l=i,r=i+1;
  while(l>0&&!boundary(l)&&i-l<76)l--;
  while(r<section.length()&&!boundary(r)&&r-l<180)r++;
  select(l,r,true);selection.center();
 }
 void step(int direction){
  if(picking)styles(false);
  if(section.isEmpty()||custom)return;
  int i=from<0?0:direction>0?to:from-1;
  if(direction<0)while(i>=0&&Character.isWhitespace(section.charAt(i)))i--;
  if(direction>0)while(i<section.length()&&Character.isWhitespace(section.charAt(i)))i++;
  jump(base+i,true);
 }
 int snap(int p,boolean right){
  p=Math.max(0,Math.min(section.length(),p));
  while(p>0&&p<section.length()&&(Character.isLowSurrogate(section.charAt(p))||
   Covers.latin(section.charAt(p-1))&&Covers.latin(section.charAt(p))||Covers.numericJoin(section,p)))p+=right?1:-1;
  if(p>0&&p<section.length()){
   int left=Math.max(0,p-10),rightBound=Math.min(section.length(),p+10);
   String local=section.substring(left,rightBound);
   java.util.regex.Matcher m=PROTECTED.matcher(local);
   while(m.find())if(m.start()<p-left&&m.end()>p-left){p=left+(right?m.end():m.start());break;}
  }
  return p;
 }
 static final java.util.regex.Pattern PROTECTED=java.util.regex.Pattern.compile("[0-9]{4}[-./年][0-9]{1,2}[-./月][0-9]{1,2}日?|[0-9]+(?:[.:][0-9]+)+(?:[ ]?[A-Za-z%]+)?|[0-9]+[ ]?(?:kg|km|cm|mm|mg|ml|kcal|g|%|℃|公斤|千克)");
 void select(int l,int r,boolean movingEnd){
  l=snap(l,false);r=snap(r,true);
  while(l<r&&Character.isWhitespace(section.charAt(l)))l++;
  while(r>l&&Character.isWhitespace(section.charAt(r-1)))r--;
  if(r-l>180){if(movingEnd)r=snap(l+180,false);else l=snap(r-180,true);}
  if(l>=r)return;
  from=l;to=r;auto=false;seek.setProgress(base+l);
  set(section.substring(l,r));selection.invalidate();
 }
 void share(){
  if(sharing||busy||closed)return;
  if(field.getText().toString().trim().isEmpty()){custom(true);field.setError("请填写封面文字");return;}
  Covers.Art art=(Covers.Art)preview.getChildAt(0);
  if(pending||art==null||art.loading||art.getWidth()==0||art.getHeight()==0){
   a.toast("封面正在生成，请稍后再试");return;
  }
  // Draw the same laid-out view without the preview frame or editor controls.
  Bitmap png;
  try{
   float scale=1080f/art.getWidth();
   png=Bitmap.createBitmap(1080,Math.round(art.getHeight()*scale),Bitmap.Config.ARGB_8888);
   Canvas canvas=new Canvas(png);canvas.scale(scale,scale);art.draw(canvas);
  }catch(RuntimeException|OutOfMemoryError e){a.toast("无法生成封面，请稍后重试");return;}
  sharing=true;
  a.io.execute(()->{
   try{
    android.net.Uri uri=SharedImages.create(a,png);
    a.runOnUiThread(()->{
     if(closed||ux.dialog!=dialog||a.store!=db||a.isFinishing()||a.isDestroyed())return;
     try{a.startActivity(android.content.Intent.createChooser(ImageExport.send(uri),"分享封面"));}
     catch(RuntimeException e){a.toast("无法打开系统分享");}
    });
   }catch(Exception|OutOfMemoryError e){a.runOnUiThread(()->{if(!closed)a.toast("分享失败，请检查可用空间");});}
   finally{png.recycle();a.runOnUiThread(()->sharing=false);}
  });
 }
 void save(){
  String text=field.getText().toString().trim();
  if(text.isEmpty()){custom(true);field.setError("请填写封面文字");return;}
  if(busy)return;busy=true;save.setEnabled(false);
  boolean manual=!auto;int l=from<0?-1:base+from,r=to<0?-1:base+to;
  long fixed=seed;String json=style.json().toString();
  a.io.execute(()->{
   try{db.saveCover(row.id,json,text,fixed,manual,l,r);}
   catch(RuntimeException e){a.runOnUiThread(()->{busy=false;save.setEnabled(true);a.toast("保存失败，请重试");});return;}
   a.runOnUiThread(()->{
    if(a.store!=db)return;
    List<Row> rows=new ArrayList<>();rows.add(original);if(a.wall!=null)rows.addAll(a.wall.rows);
    for(Row item:rows)if(item.id==row.id){
     item.lockedStyle=json;item.excerpt=text;item.coverSeed=fixed;item.manual=manual;item.start=l;item.end=r;
    }
    if(page!=a.root)return;
    if(ux.dialog==dialog)ux.dismiss();
    if(a.screen==1&&a.wall!=null)a.wall.redraw();
    else if(a.screen==Experience.ME)ux.redrawProfile();
    else if(a.screen==Experience.SEARCH){ux.searchY=ux.searchScroll.getScrollY();ux.searchPage(false);}
    else if(a.screen==Experience.CHANNEL){ux.channelY=ux.channelScroll.getScrollY();ux.channel(false);}
    a.toast(manual?"已设为封面":"已恢复自动生成");
   });
  });
 }
 final class Selection extends View {
  final TextPaint paint=new TextPaint(3);
  final Paint brush=new Paint(3);
  final Path highlight=new Path();
  StaticLayout layout;
  int scroll,mode;
  float x0,y0,leftX,leftY,rightX,rightY;
  String hint="正在读取原文…";
  Selection(){
   super(CoverEditor.this.a);
   paint.setTextSize(dp(16));paint.setTypeface(a.regular);paint.setColor(a.BLACK);
   setContentDescription("点按选句，拖动紫色圆点调整起止位置");
  }
  protected void onSizeChanged(int w,int h,int ow,int oh){layoutText();center();}
  void layoutText(){
   if(getWidth()<=dp(36))return;
   layout=StaticLayout.Builder.obtain(section,0,section.length(),paint,getWidth()-dp(36))
     .setIncludePad(false).setLineSpacing(dp(7),1).setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE).build();
  }
  void center(){
   if(layout==null)return;
   int line=layout.getLineForOffset(Math.max(0,from));
   scroll=layout.getLineTop(line)-dp(40);
   if(to>from&&to>=0){
    int bottom=layout.getLineBottom(layout.getLineForOffset(to-1));
    scroll=Math.min(layout.getLineTop(line)-dp(10),Math.max(scroll,bottom-dp(130)));
   }
   invalidate();
  }
  void handle(Canvas c,float x,float y,boolean start){
   brush.setColor(a.RED);float h=start?-dp(6):dp(6);
   c.drawRoundRect(x-dp(1),y-dp(11),x+dp(1),y+dp(11),dp(1),dp(1),brush);
   c.drawCircle(x,y+h,dp(6),brush);
  }
  protected void onDraw(Canvas c){
   brush.setColor(a.GRAY);brush.setTextSize(dp(12));brush.setTypeface(a.medium);
   c.drawText(hint,dp(14),dp(21),brush);
   if(book!=null&&book.length>0){
    String pct=Math.round(seek.getProgress()*100f/book.length)+"%";
    c.drawText(pct,getWidth()-dp(14)-brush.measureText(pct),dp(21),brush);
   }
   if(layout==null||section.isEmpty())return;
   c.save();c.clipRect(0,dp(28),getWidth(),getHeight()-dp(4));c.translate(dp(18),dp(30)-scroll);
   if(from>=0){
    highlight.reset();layout.getSelectionPath(from,to,highlight);
    brush.setColor(a.soft);c.drawPath(highlight,brush);
    leftX=layout.getPrimaryHorizontal(from);leftY=layout.getLineTop(layout.getLineForOffset(from))+dp(4);
    int line=layout.getLineForOffset(to-1);
    rightX=layout.getLineForOffset(to)==line?layout.getPrimaryHorizontal(to):layout.getLineRight(line);
    rightY=layout.getLineBottom(line)-dp(7);
   }
   layout.draw(c);
   if(from>=0){handle(c,leftX,leftY,true);handle(c,rightX,rightY,false);}
   c.restore();
  }
  public boolean onTouchEvent(MotionEvent e){
   if(layout==null||section.isEmpty())return true;
   float x=e.getX()-dp(18),y=e.getY()-dp(30)+scroll;
   int action=e.getActionMasked();
   if(action==0){
    getParent().requestDisallowInterceptTouchEvent(true);x0=e.getX();y0=e.getY();mode=0;
    if(from>=0){
     double l=Math.hypot(x-leftX,y-leftY+dp(6)),r=Math.hypot(x-rightX,y-rightY-dp(6));
     if(Math.min(l,r)<dp(20))mode=l<r?1:2;
    }
    return true;
   }
   if(action==MotionEvent.ACTION_CANCEL)return true;
   int line=layout.getLineForVertical((int)y);
   int pos=layout.getOffsetForHorizontal(line,x);
   if(mode==1||mode==2){
    if(mode==1)select(Math.min(pos,to-1),to,false);else select(from,Math.max(pos,from+1),true);
    if(e.getY()<dp(40))scroll=Math.max(-dp(32),scroll-dp(6));
    if(e.getY()>getHeight()-dp(15))scroll=Math.min(layout.getHeight()-dp(45),scroll+dp(6));
    invalidate();return true;
   }
   if(action==MotionEvent.ACTION_MOVE&&Math.abs(e.getY()-y0)>dp(8)){
    mode=3;scroll=Math.max(-dp(50),Math.min(layout.getHeight()-dp(20),scroll+Math.round(y0-e.getY())));y0=e.getY();
    int index=layout.getLineStart(layout.getLineForVertical(scroll+dp(46)));
    if(index!=from)select(index,Math.min(section.length(),index+Math.max(8,style.count(key)*7)),true);
    invalidate();
   }
   if(action==MotionEvent.ACTION_UP){
    if(mode==0)sentence(pos);
    if(mode==3&&from>=0)jump(base+from,true);
   }
   return true;
  }
 }
}
