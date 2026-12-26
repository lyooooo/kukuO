package app.weizhuang.biji;

import java.util.ArrayList;
import java.util.List;

// Positions refer to the finished image. Sibling headings repeat within a parent,
// so the first child keeps its parent's introduction and never makes a title-only page.
final class ChapterPages {
 static final class Section {
  final int start;
  int mask,body;
  Section(int y){start=y;}
  int depth(){return Integer.numberOfTrailingZeros(mask);}
 }
 private final ArrayList<Section> sections=new ArrayList<>();
 private Section pending;
 private int siblings;
 int levels;
 void block(int y,int level){
  if(level>0&&level<=6){
   if(pending==null)pending=new Section(y);
   pending.mask|=1<<level;
  }else if(pending!=null){
   Section section=pending;pending=null;
   if(section.start<0||y<section.start)return;
   section.body=y;
   int bit=1<<section.depth();
   int repeated=siblings&section.mask;
   if(repeated!=0&&section.start>0)levels|=Integer.lowestOneBit(repeated);
   siblings=(siblings&(bit-1))|section.mask;
   sections.add(section);
  }
 }
 int level(int preferred){
  return levels==0?0:(levels&(1<<preferred))!=0?preferred:Integer.numberOfTrailingZeros(levels);
 }
 boolean multiple(){return Integer.bitCount(levels)>1;}
 // Filter out block/line cuts between a heading and the first line of content.
 private void protect(ArrayList<Integer> positions){
  int cursor=0,out=0;
  for(int i=0;i<positions.size();i++){
   int y=positions.get(i);
   while(cursor<sections.size()&&sections.get(cursor).body<y)cursor++;
   if(cursor==sections.size()||y<=sections.get(cursor).start)positions.set(out++,y);
  }
  positions.subList(out,positions.size()).clear();
 }
 void protect(ArrayList<Integer> cuts,ArrayList<Integer> lines){
  if(!sections.isEmpty()){protect(cuts);protect(lines);}
 }
 int[] plan(int preferred,int height,List<Integer> cuts,List<Integer> lines){
  int depth=level(preferred),seen=0;
  ArrayList<Integer> ends=new ArrayList<>();ends.add(0);
  if(depth>0)for(Section s:sections){
   int bit=1<<s.depth();
   // Also separate a higher heading after a selection that began inside a child.
   if(s.depth()<=depth&&(seen&~(bit-1))!=0)append(ends,s.start,cuts,lines);
   seen=(seen&(bit-1))|s.mask;
  }
  append(ends,height,cuts,lines);
  int[] result=new int[ends.size()];for(int i=0;i<result.length;i++)result[i]=ends.get(i);
  return result;
 }
 private void append(ArrayList<Integer> ends,int end,List<Integer> cuts,List<Integer> lines){
  int at=ends.get(ends.size()-1);
  while(end-at>ExportPlan.PAGE){
   int remaining=end-at,n=(remaining+ExportPlan.PAGE-1)/ExportPlan.PAGE,target=at+remaining/n;
   int lo=at+Math.max(1,(target-at)/2),hi=Math.min(end-800,at+ExportPlan.PAGE);
   int cut=-1,depth=7;
   for(Section s:sections){
    if(s.start>hi)break;
    if(s.start<lo)continue;
    int d=s.depth();
    if(d<depth||d==depth&&Math.abs(s.start-target)<Math.abs(cut-target)){
     depth=d;cut=s.start;
    }
   }
   if(cut<0)cut=ExportPlan.nearest(cuts,lo,hi,target);
   if(cut<0)cut=ExportPlan.nearest(lines,lo,hi,target);
   // One oversized diagram may have no safe break.
   at=cut<0?target:cut;ends.add(at);
  }
  if(end>at)ends.add(end);
 }
}
