package app.weizhuang.biji;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.util.Base64;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.webkit.*;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.json.*;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;

// A single local stage, owned by the dialog. Only bounded plain text and small
// thumbnails cross into the page. No content URIs, paths to attachments or bridge.
final class YearStage {
 static final String URL="file:///android_asset/year/stage.html";
 final YearPages pages;
 final Main a;
 WebView web;
 boolean ready,visible,loaded,fetching;
 int serial,installed=-1;
 YearStage(YearPages pages){this.pages=pages;a=pages.a;}
 @SuppressWarnings("deprecation")
 void load(){
  if(web!=null)return;
  AccessibilityManager access=(AccessibilityManager)a.getSystemService(Context.ACCESSIBILITY_SERVICE);
  if(!ValueAnimator.areAnimatorsEnabled()||access!=null&&access.isTouchExplorationEnabled())return;
  try{
   web=new WebView(a);
   web.setVisibility(View.INVISIBLE);web.setAlpha(0);web.setVerticalScrollBarEnabled(false);web.setHorizontalScrollBarEnabled(false);
   web.setBackgroundColor(0xff141b47);
   web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   WebSettings w=web.getSettings();
   w.setAllowFileAccess(false);w.setAllowContentAccess(false);
   w.setAllowUniversalAccessFromFileURLs(false);w.setAllowFileAccessFromFileURLs(false);
   w.setBlockNetworkLoads(true);w.setDomStorageEnabled(false);w.setJavaScriptEnabled(true);
   web.setWebViewClient(new WebViewClient(){
    public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
    public void onPageFinished(WebView v,String url){
     if(v!=web||!URL.equals(url))return;
     ready=true;installed=-1;
     if(pages.loading)loading();
     else if(pages.book!=null&&!pages.details)show(pages.story(pages.kind()),pages.label(pages.kind()),pages.page);
    }
    public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){
     if(v==web)destroy();return true;
    }
   });
   pages.host.addView(web,MATCH_PARENT,MATCH_PARENT);web.loadUrl(URL);
  }catch(RuntimeException unavailable){destroy();}
 }
 void loading(){
  if(!ready||web==null||!pages.loading||!pages.opening)return;
  final int token=++serial;
  web.setVisibility(View.VISIBLE);
  web.evaluateJavascript("beginOpening()",result->{
   if(web==null||serial!=token||!pages.loading||!pages.opening)return;
   if(!"true".equals(result)){destroy();return;}
   visible=true;web.setAlpha(1);pages.scroll.setVisibility(View.INVISIBLE);
  });
 }
 void hide(){
  serial++;visible=false;
  pages.scroll.setVisibility(View.VISIBLE);
  if(web!=null){
   web.setVisibility(View.INVISIBLE);
   if(ready)web.evaluateJavascript("window.pauseScene && pauseScene(true)",null);
  }
 }
 void focus(boolean active){
  if(web==null)return;
  if(active)web.onResume();
  if(ready&&visible)web.evaluateJavascript("pauseScene("+!active+")",null);
  if(!active)web.onPause();
 }
 void destroy(){
  serial++;ready=visible=false;installed=-1;
  pages.scroll.setVisibility(View.VISIBLE);
  if(web==null)return;
  WebView old=web;web=null;pages.host.removeView(old);old.destroy();
  if(pages.dialog.isShowing()){pages.staticPage();pages.pageShown();}
 }
 static String encoded(JSONObject data){
  return Base64.encodeToString(data.toString().getBytes(StandardCharsets.UTF_8),Base64.NO_WRAP);
 }
 static int id(YearBook b,Store.Row note){
  if(note!=null)for(int i=0;i<b.covers.size();i++)if(b.covers.get(i).id==note.id)return i;
  return -1;
 }
 static JSONObject data(YearBook b)throws JSONException{
  JSONArray notes=new JSONArray(),featured=new JSONArray();
  for(Store.Row r:b.covers){
   int i=notes.length();
   notes.put(new JSONObject().put("title",YearBook.shortText(r.cardTitle(),90)).put("style",b.score(r.id)%12));
   if(b.featured.contains(r.id))featured.put(new JSONObject().put("id",i));
  }
  JSONArray spread=new JSONArray(),hearts=new JSONArray();
  for(Store.Row r:b.hearts)hearts.put(id(b,r));
  for(Store.Row r:b.spread)spread.put(id(b,r));
  return new JSONObject().put("spread",spread).put("hearts",hearts).put("updated",b.updated).put("n",b.total).put("folders",b.folderCount).put("cols",b.columns())
    .put("year",b.year).put("notes",notes).put("stories",featured)
    .put("created",b.hasCreation()?b.displayed():JSONObject.NULL).put("observed",b.observedYear)
    .put("addition",b.additionLabel()).put("greeting",b.greeting());
 }
 static JSONObject page(YearBook b,YearBook.Story s,String label,int index)throws JSONException{
  boolean night=s.effect.equals("night");
  return new JSONObject().put("id",id(b,s.note)).put("effect",s.effect).put("label",label).put("page",index)
    .put("head",s.head).put("main",s.main).put("title",YearBook.shortText(s.title,100)).put("quote",night?"":s.quote)
    .put("clock",night?b.nightClock():"").put("stamp",night?b.nightLabel():"");
 }
 void show(YearBook.Story s,String label,int index){
  if(web==null||!ready)return;
  YearBook b=pages.book;
  final int token=++serial,ticket=pages.generation;
  String setup="";
  try{
   if(installed!=ticket){
    fetching=loaded=false;setup="installShelf('"+encoded(data(b))+"');";installed=ticket;
   }
   boolean night=pages.kind()==YearPages.NIGHT;
   boolean still=night&&pages.stillNight;
   String js=setup+"turnPage('"+encoded(page(b,s,label,index))+"',"+pages.opening+","+still+")";
   pages.opening=false;
   web.setVisibility(View.VISIBLE);
   web.evaluateJavascript(js,result->{
    if(web==null||serial!=token||ticket!=pages.generation)return;
    if(!"true".equals(result)){destroy();return;}
    visible=true;web.setAlpha(1);pages.scroll.setVisibility(View.INVISIBLE);pages.scroll.removeAllViews();
    if(pages.finished)pages.pageShown();
    else checkPage(token);
   });
   if(!still)ensureCovers();
  }catch(JSONException|RuntimeException error){destroy();}
 }
 void ensureCovers(){
  if(!fetching&&installed==pages.generation&&pages.book!=null&&web!=null){
   fetching=true;thumbnail(pages.book,0);
  }
 }
 // The renderer owns the animation clock. Delays only schedule checks.
 void checkPage(int token){
  if(web==null||token!=serial||!visible||pages.pageReady)return;
  web.evaluateJavascript("pageRemaining()",value->{
   if(web==null||token!=serial||!visible||pages.pageReady)return;
   int remaining;
   try{remaining=Integer.parseInt(value);}catch(NumberFormatException e){destroy();return;}
   if(remaining<=0)pages.pageShown();
   else web.postDelayed(()->checkPage(token),Math.max(50,remaining));
  });
 }
 boolean valid(YearBook b){return web!=null&&pages.book==b&&a.store==pages.owner;}
 // At most one decode or encode in flight. Snapshot mode cannot pin a cover.
 void thumbnail(YearBook b,int i){
  int extra=i-b.covers.size();
  if(!valid(b))return;
  if(extra>=b.photoNames.size()){loaded=true;return;}
  Store.Row r=extra<0?b.covers.get(i):b.photoNote;
  // The closing book always wears its illustrated night jacket. Unless this
  // note is also an opening cover or a letter, it needs no real thumbnail.
  if(extra<0&&i>=b.front.length&&b.nightNote!=null&&r.id==b.nightNote.id&&r!=b.letter.note&&!b.spread.contains(r)&&!b.hearts.contains(r)){
   thumbnail(b,i+1);return;
  }
  String path=extra<0?r.cover:b.photoNames.get(extra);
  Covers.Art art=path==null?(Covers.Art)a.covers.card(r,true):null;
  a.images.execute(()->{
   if(b.cancel.getAsBoolean())return;
   Bitmap photo=null,paper=null,badge=null;Typeface font=null;
   try{
    if(art==null)photo=a.localImage(pages.owner,r.dir(),path,360);
    else{
     Style s=art.s;
     String src=!s.photo.isEmpty()?s.photo:s.bg==2?"asset:sun.jpg":s.bg==6?"asset:road.jpg":"";
     if(!src.isEmpty())paper=a.covers.loadPicture(src);
     if(s.pet>0)badge=s.icon.isEmpty()?a.covers.loadPicture("asset:pet"+s.pet+".png"):a.covers.loadLocal(s.icon,384);
     if(FontPage.imported(s.face))font=a.covers.font(s.face);
    }
   }catch(Exception missing){}
   final Bitmap bg=paper,icon=badge,pic=photo;final Typeface face=font;
   a.runOnUiThread(()->{
    if(!valid(b))return;
    if(pic==null&&art==null){thumbnail(b,i+1);return;}
    Bitmap out=Bitmap.createBitmap(240,360,Bitmap.Config.ARGB_8888);
    Canvas c=new Canvas(out);c.drawColor(0xfffff3dd);
    if(art!=null){
     art.image=bg;art.sticker=icon;if(face!=null)art.face=face;
     int w=a.dp(160),h=w*3/2;art.layout(0,0,w,h);
     c.scale(240f/w,360f/h);art.draw(c);
    }else{
     float k=Math.max(240f/pic.getWidth(),360f/pic.getHeight());
     c.translate(120-k*pic.getWidth()/2,180-k*pic.getHeight()/2);
     c.scale(k,k);c.drawBitmap(pic,0,0,new Paint(Paint.FILTER_BITMAP_FLAG));
    }
    a.images.execute(()->{
     if(b.cancel.getAsBoolean())return;
     ByteArrayOutputStream bytes=new ByteArrayOutputStream();
     out.compress(Bitmap.CompressFormat.JPEG,84,bytes);out.recycle();
     String content=Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP);
     a.runOnUiThread(()->{
      if(!valid(b))return;
      web.evaluateJavascript("coverReady("+i+",'"+content+"')",null);
      thumbnail(b,i+1);
     });
    });
   });
  });
 }
}
