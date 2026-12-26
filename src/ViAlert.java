package app.weizhuang.biji;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.view.*;
import android.widget.*;

// Keep native list, button and IME behavior. The reader palette can differ
// from Android's system night mode, so choose the theme per presentation.
final class ViAlert extends AlertDialog.Builder {
 private final Main a;
 ViAlert(Main a){
  super(a,a.dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert);
  this.a=a;
 }
 @Override public AlertDialog show(){
  AlertDialog d=super.show();
  Window w=d.getWindow();
  w.setDimAmount(.38f);
  w.setBackgroundDrawable(a.bg(a.WHITE,22));
  w.getDecorView().setClipToOutline(true);
  styleFields(w.getDecorView());
  w.setLayout(Math.min(a.dp(440),Math.round(a.getResources().getDisplayMetrics().widthPixels*.90f)),WindowManager.LayoutParams.WRAP_CONTENT);
  TextView msg=d.findViewById(android.R.id.message);
  if(msg!=null){msg.setTextColor(a.BLACK);msg.setTypeface(a.regular);msg.setTextSize(15);msg.setLineSpacing(0,1.22f);}
  int id=a.getResources().getIdentifier("alertTitle","id","android");
  if(id!=0){
   TextView title=d.findViewById(id);
   if(title!=null){title.setTypeface(a.strong);title.setTextColor(a.BLACK);title.setTextSize(18);}
  }
  for(int button:new int[]{-1,-2,-3}){
   Button b=d.getButton(button);if(b==null||b.getVisibility()!=View.VISIBLE)continue;
   boolean positive=button==-1;
   boolean destructive=b.getText().toString().matches("^(删除|清空|移除|清除|重置).*");
   int ink=destructive?(a.dark?0xffff95af:0xffbd284c):positive?a.RED:a.GRAY;
   int fill=destructive?(a.dark?0xff482636:0xffffedf2):positive?a.soft:0;
   b.setAllCaps(false);b.setTextSize(14);b.setTypeface(positive?a.strong:a.regular);b.setTextColor(ink);
   b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x207c3aed),a.bg(fill,18),a.bg(-1,18)));
   b.setPadding(a.dp(14),a.dp(8),a.dp(14),a.dp(8));b.setMinimumHeight(a.dp(44));
  }
  ListView list=d.getListView();
  if(list!=null){
   list.setSelector(new RippleDrawable(ColorStateList.valueOf(0x207c3aed),null,a.bg(-1,14)));
   list.setDivider(null);
   list.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener(){
    public void onChildViewAdded(View parent,View child){styleRow(child);}
    public void onChildViewRemoved(View parent,View child){}
   });
   for(int i=0;i<list.getChildCount();i++)styleRow(list.getChildAt(i));
  }
  return d;
 }
 private void styleFields(View v){
  if(v instanceof EditText){
   EditText input=(EditText)v;
   input.setTypeface(a.regular);input.setTextColor(a.BLACK);input.setHintTextColor(a.GRAY);
   input.setBackgroundTintList(ColorStateList.valueOf(a.RED));
  }else if(v instanceof ViewGroup&&!(v instanceof ListView)){
   ViewGroup group=(ViewGroup)v;
   for(int i=0;i<group.getChildCount();i++)styleFields(group.getChildAt(i));
  }
 }
 private void styleRow(View v){
  if(!(v instanceof TextView))return;
  TextView t=(TextView)v;t.setTextSize(15);t.setTypeface(a.regular);t.setTextColor(a.BLACK);
  t.setMinHeight(a.dp(48));
  if(v instanceof CheckedTextView){
   int[][] states={{android.R.attr.state_checked},{}};
   t.setTextColor(new ColorStateList(states,new int[]{a.RED,a.BLACK}));
   ((CheckedTextView)v).setCheckMarkTintList(new ColorStateList(states,new int[]{a.RED,a.GRAY}));
  }
 }
}
