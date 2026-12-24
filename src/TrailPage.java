package app.weizhuang.biji;
import android.widget.*;
import android.view.*;
import static android.view.ViewGroup.LayoutParams.*;
import static app.weizhuang.biji.Trails.value;

final class TrailPage {
 static void offer(Main a,Store s){
  new ViAlert(a).setTitle("设置足迹保留范围？").setMessage("已有足迹超出默认范围。查看预计清除数量并确认前，将继续保留全部足迹。")
   .setNegativeButton("保留全部",null).setPositiveButton("查看设置",(d,i)->{if(a.store==s)new TrailPage(a,true).open();}).show();
 }
 static final int SCREEN=15;
  final Store s;final Trails t;
  final Main a;final Experience x;
  final LinearLayout page,body;
  LinearLayout options,notice;
  TextView info,done;
  boolean on;int count,age,revision;
  TrailPage(Main main,boolean upgrade){
   s=main.store;t=s.trails;on=t.enabled();count=t.max();age=t.days();
   a=main;x=a.ux;page=x.col();body=x.col();
   if(upgrade){count=300;age=30;}
  }
  void open(){
   page.setBackgroundColor(a.BG);
   LinearLayout bar=x.row();x.add(bar,x.icon("back",a.BLACK,"返回",a::onBackPressed),64,52);
   x.add(bar,a.txt("足迹设置",18,a.BLACK,true),0,52);
   done=x.act("完成",15,a.RED,()->preview(true));x.add(bar,done,64,52);x.put(page,bar);
   ScrollView sc=new ScrollView(a);sc.addView(body);x.add(page,sc,MATCH_PARENT,0);x.pad(body,16,14);
   LinearLayout first=x.row();first.setBackground(a.bg(a.WHITE,16));x.pad(first,16,5);
   x.add(first,x.tintIcon("clock"),24,30);a.spaceHorizontal(first,12);
   x.add(first,x.text("记录足迹",15,a.BLACK,false),0,48);
   Switch toggle=new Switch(a);toggle.setChecked(on);
   toggle.setThumbTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{a.RED,a.GRAY}));
   toggle.setTrackTintList(android.content.res.ColorStateList.valueOf((a.RED&0xffffff)|0x44000000));toggle.setContentDescription("记录足迹");
   toggle.setOnCheckedChangeListener((b,v)->{on=v;preview(false);});x.add(first,toggle,56,48);x.put(body,first);
   options=x.group(body,"保留上限");a.space(body,12);info=x.label("");x.put(body,info);
   a.space(body,12);notice=x.col();notice.setVisibility(View.GONE);x.pad(notice,16,14);notice.setBackground(a.bg(a.soft,14));x.put(body,notice);
   a.space(body,16);TextView clear=x.act("清空足迹",15,a.dark?0xffff95af:0xffbd284c,()->new ViAlert(a).setTitle("清空当前库的足迹？")
    .setMessage("只清空浏览记录，不影响喜欢、收藏、批注、封面和笔记原文。此操作无法撤销。").setNegativeButton("取消",null)
    .setPositiveButton("清空",(d,i)->run(()->s.db.execSQL("UPDATE item SET review=0 WHERE review>0"),false)).show());
   clear.setBackground(a.bg(a.WHITE,16));x.add(body,clear,MATCH_PARENT,52);
   a.show(page,SCREEN);preview(false);
  }
  void choose(boolean time){
   int[] nums=time?new int[]{7,30,90,180,0}:new int[]{100,300,500,1000,0};
   String unit=time?"天":"条",title=time?"保留时间":"最多保留";
   String[] names=new String[nums.length+1];int pos=nums.length;
   for(int i=0;i<nums.length;i++){names[i]=value(nums[i],unit);if(nums[i]==(time?age:count))pos=i;}
   names[nums.length]="自定义";
   new ViAlert(a).setTitle(title).setSingleChoiceItems(names,pos,(d,i)->{
    d.dismiss();
    if(i<nums.length){change(time,nums[i]);return;}
    EditText field=new EditText(a);field.setInputType(2);field.setHint("输入正整数");
    field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(7)});
    android.app.AlertDialog dialog=new ViAlert(a).setTitle(title+"（"+unit+"）").setView(field).setPositiveButton("确定",null).setNegativeButton("取消",null).show();
    dialog.getButton(-1).setOnClickListener(v->{try{
     int n=Integer.parseInt(field.getText().toString());if(n>0){dialog.dismiss();change(time,n);return;}
    }catch(NumberFormatException ignored){}field.setError("请输入正整数");});
   }).show();
  }
  void change(boolean time,int n){if(time)age=n;else count=n;preview(false);}
  void preview(boolean apply){
   int ticket=++revision,n=count,t=age;boolean recording=on;
   options.removeAllViews();
   x.option(options,"sort","最多保留",value(n,"条"),()->choose(false));
   x.option(options,"clock","保留时间",value(t,"天"),()->choose(true));
   info.setText(!on?"暂停记录和自动清理，已有足迹会保留。":n==0&&t==0?"保留全部足迹。":"只保留"+(t==0?"":" "+t+" 天内")+(n==0?"":"最近的 "+n+" 条")+"足迹。重复阅读会更新位置。");
   boolean changed=on&&(n!=this.t.max()||t!=this.t.days()||!this.t.enabled());
   if(!changed&&!apply){display(0,0);return;}
   a.io.execute(()->{
    if(a.store!=s)return;
    long total=this.t.total(),lost=changed?this.t.excess(total,n,t):0;
    a.runOnUiThread(()->{
     if(a.root!=page||ticket!=revision)return;
     display(total,lost);
     if(!apply)return;
     Runnable commit=()->run(()->this.t.save(recording,n,t),true);
     if(lost==0)commit.run();
     else new ViAlert(a).setTitle("清除 "+lost+" 条足迹？").setMessage("仅移除超出范围的浏览记录，清除后无法恢复。")
      .setNegativeButton("取消",null).setPositiveButton("保存并清除",(d,i)->commit.run()).show();
    });
   });
  }
  void display(long total,long lost){
   if(notice.getVisibility()==View.GONE&&lost==0)return;
   android.transition.TransitionManager.beginDelayedTransition(body,new android.transition.AutoTransition().setDuration(65));
   notice.removeAllViews();notice.setVisibility(lost>0?View.VISIBLE:View.GONE);
   if(lost>0){
    x.put(notice,x.text("当前 "+total+" 条",15,a.BLACK,true));a.space(notice,7);
    x.put(notice,x.text("预计清除 "+lost+" 条",15,a.dark?0xffff95af:0xffbc3154,true));a.space(notice,8);
    x.put(notice,x.label("喜欢、收藏、批注、封面和原文都会保留。"));
   }
  }
  void run(Runnable task,boolean exit){
   done.setEnabled(false);a.io.execute(()->{
    if(a.store!=s)return;
    try{task.run();}catch(RuntimeException err){a.runOnUiThread(()->{done.setEnabled(true);a.toast("足迹更新失败");});return;}
    a.runOnUiThread(()->{if(a.root!=page)return;done.setEnabled(true);if(exit)a.prefsPage();else{a.toast("已清空足迹");preview(false);}});
   });
  }
 }
