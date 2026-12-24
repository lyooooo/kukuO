package app.weizhuang.biji;

import android.graphics.Paint;
import android.graphics.Typeface;
import android.icu.text.BreakIterator;
import android.util.LruCache;
import java.util.Locale;

// Called by the excerpt picker on the worker thread. Use Android's actual
// typeface and fallback chain, including installed emoji fonts.
final class CoverGlyphs {
 private final LruCache<Typeface,Probe> probes=new LruCache<>(8);
 private final Covers covers;
 CoverGlyphs(Covers owner){covers=owner;}
 void clear(){probes.evictAll();}
 Probe probe(Style style){
  Typeface font=null;
  if(!style.face.isEmpty()){
   font=covers.faces.get(style.face);
   if(font==null)try{
    font=new Typeface.Builder(covers.file(style.face)).build();
    if(font!=null)covers.faces.put(style.face,font);
   }catch(RuntimeException ignored){}
  }
  if(font==null)font=Covers.builtin(style);
  Probe p=probes.get(font);
  if(p==null){p=new Probe(font);probes.put(font,p);}
  return p;
 }
 static final class Probe {
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  final LruCache<String,Boolean> cache=new LruCache<>(768);
  final BreakIterator breaks=BreakIterator.getCharacterInstance(Locale.ROOT);
  Probe(Typeface face){paint.setTypeface(face);paint.setTextSize(32);}
  synchronized boolean supports(String text){
   if(text==null||text.isEmpty())return false;
   breaks.setText(text);
   boolean visible=false;
   for(int l=breaks.first(),r;(r=breaks.next())!=BreakIterator.DONE;l=r){
    int cp=text.codePointAt(l);
    if(Character.isWhitespace(cp)||Character.isSpaceChar(cp))continue;
    if(cp==0xfffd||cp==0xfffc||Character.isISOControl(cp)||cp>=0xd800&&cp<=0xdfff)return false;
    String cluster=text.substring(l,r);
    Boolean found=cache.get(cluster);
    if(found==null){
     found=paint.hasGlyph(cluster);
     cache.put(cluster,found);
    }
    if(!found)return false;
    visible=true;
   }
   return visible;
  }
 }
}
