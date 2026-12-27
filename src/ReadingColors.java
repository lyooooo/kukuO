package app.weizhuang.biji;

import android.graphics.Color;

// One immutable set of paint values per appearance. Only consult the vault's
// already parsed colors, never its files, on the reader/export UI thread.
final class ReadingColors {
 static final int LIGHT=0xffffffff,DARK=0xff211b30;
 static final ReadingColors DAY=new ReadingColors(false,null),NIGHT=new ReadingColors(true,null);
 static ReadingColors builtIn(boolean dark){return dark?NIGHT:DAY;}
 static ReadingColors resolve(boolean dark,Vault custom){
  return custom==null||custom.palette.isEmpty()?builtIn(dark):new ReadingColors(dark,custom);
 }
 final int paper,panel,ink,muted,accent,soft,line,quote;

 static boolean isDark(int theme,String obsidian,boolean system){
  if(theme==1)return false;
  if(theme==2)return true;
  if(theme==0){
   if("obsidian".equals(obsidian)||"dark".equals(obsidian))return true;
   if("moonstone".equals(obsidian)||"light".equals(obsidian))return false;
  }
  return system;
 }
 static int mix(int from,int to,int percent){
  int rest=100-percent;
  return Color.rgb((Color.red(from)*rest+Color.red(to)*percent+50)/100,
                   (Color.green(from)*rest+Color.green(to)*percent+50)/100,
                   (Color.blue(from)*rest+Color.blue(to)*percent+50)/100);
 }
 static float contrast(int a,int b){
  float x=Color.luminance(a)+.05f,y=Color.luminance(b)+.05f;
  return Math.max(x,y)/Math.min(x,y);
 }
 static int legible(int value,int bg,int fallback){
  if(contrast(value,bg)>=4.5f)return value;
  for(int i=20;i<100;i+=20){
   int c=mix(value,fallback,i);
   if(contrast(c,bg)>=4.5f)return c;
  }
  return fallback;
 }
 private ReadingColors(boolean dark,Vault custom){
  int base=dark?DARK:LIGHT,fg=dark?0xfff8f5ff:0xff302644;
  int primary=dark?0xffbfa4ff:0xff7c3aed;
  if(custom==null){
   paper=base;ink=fg;accent=primary;
   panel=dark?0xff171323:0xfff8f7fc;
   muted=dark?0xffbeb4d0:0xff71687f;
   soft=dark?0xff382b55:0xfff1ebff;
   line=dark?0xff473c60:0xffe3dfee;
   quote=dark?accent:0xffc5aeff;
   return;
  }
  int bg=custom.color("background-primary",dark,base);
  paper=(Color.luminance(bg)<.18f)==dark?bg:base;
  ink=legible(custom.color("text-normal",dark,fg),paper,dark?Color.WHITE:Color.BLACK);
  accent=legible(custom.color("interactive-accent",dark,primary),paper,ink);
  muted=legible(custom.color("text-muted",dark,mix(paper,ink,70)),paper,ink);
  int secondary=custom.color("background-secondary",dark,mix(paper,accent,6));
  panel=contrast(secondary,ink)>=4.5f?secondary:paper;
  int tint=mix(paper,accent,dark?19:9);
  soft=contrast(tint,ink)>=4.5f?tint:paper;
  line=mix(paper,ink,18);quote=mix(paper,accent,dark?90:55);
 }
 String web(Main a){
  return "{paper:'"+a.rgb(paper)+"',panel:'"+a.rgb(panel)+"',ink:'"+a.rgb(ink)+
   "',muted:'"+a.rgb(muted)+"',accent:'"+a.rgb(accent)+"',soft:'"+a.rgb(soft)+
   "',line:'"+a.rgb(line)+"',quote:'"+a.rgb(quote)+"'}";
 }
}
