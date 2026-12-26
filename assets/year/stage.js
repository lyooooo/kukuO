(function(scope){
"use strict";
const W=420,H=800,{PI,cos,sin,abs,floor,min,max,pow,sqrt}=Math,T=2*PI;
const clamp=n=>max(0,min(1,n)),mix=(a,b,t)=>a+(b-a)*t;
const N=(a,b,u)=>clamp((u-a)/(b-a)),E=(a,b,u)=>{let v=N(a,b,u);return v*v*(3-2*v)},pop=(a,b,u)=>{let v=N(a,b,u)-1;return 1+2.6*v*v*v+1.6*v*v},arc=u=>4*u*(1-u);
const D='#262240',P='#743ad7',B='#543186',Y='#ffbb47',ivory='#fffbef',M='#756786',pink='#fc9aaf',light='#f7efff';
const num=n=>n.toLocaleString('en-US');
const colors=[
 ['#e4f0cf','#25553e',3],['#37455e','#fce8b7',5],['#ffebc9','#743f31',1],
 ['#cfe4fa','#274b75',2],['#f9e7cd','#77432b',3],['#ffcdd3','#863e58',4],
 ['#d4e5ba','#3c5f36',0],['#f9d3cd','#793e3b',0],['#fce5a2','#5b402e',0],
 ['#cedfeb','#375873',0],['#faf1de','#604530',0],['#e1d3fb','#613f95',0]
];
function layout(report){
 const {n,stories}=report,cols=report.cols,rows=Math.max(1,Math.ceil(n/cols));
 const bay=cols===5?139:cols===7?108:81,base=rows===1?333:rows===2?405:rows<=4?414:481,count=n;
 const tall=rows>5,step=tall?.116:0;
 const ascent=rows>9?Math.min(23,Math.ceil((rows-7)*.62)):0;
 const cam=ascent,top=base-(rows*bay)/(1+step*rows);
 const placed=new Set(),positions=new Map(),byIndex=new Map(),cell=new Map();
 function place(id,p){
  if(id<0||placed.size>=n||positions.has(id))return;
  let k=Math.max(0,Math.min(count-1,p));
  while(placed.has(k))k=(k+1)%count;
  placed.add(k);positions.set(id,k);byIndex.set(k,id)
 }
 const order=[.69,.17,.54,.36,.94,.28,.78];
 for(const [i,item] of stories.entries()){
  const goal=cam*cols+Math.floor(Math.min(4*cols,n-cam*cols)*order[i%order.length]);
  place(item.id,goal)
 }
 for(let j=0;j<Math.min(9,n,report.notes.length);j++)place(j,j);
 function forRow(r){
  if(r<0||r>=rows)return [];
  if(cell.has(r))return cell.get(r);
  const m=Math.min(cols,n-r*cols),slots=[],cw=330/cols;
  const f=Array.from({length:m},(_,j)=>(m===cols?.98:.88)+.152*Math.sin(435.167*(r*cols+j+7)+4.7*r)+.092*Math.cos(j*47.03+r*27.7));
  const wunit=m===cols?330/f.reduce((a,b)=>a+b,0):cw;
  let x=45;
  for(let j=0;j<m;j++){
   let id=r*cols+j,w=wunit*f[j],h=(bay-12)*(.73+.24*(.5+.5*Math.sin((id+17)*2.17+r*22.71))),a=0;
   if(m===1){
    a=-PI/2;h=(bay-12)*.88;w=Math.min(wunit*.75,.31*h);x=54+h;
   }else if(j===m-1&&m<cols){
    h=Math.min(h,slots[j-1].h*.965);
    a=-Math.asin(Math.min(.50,Math.max(0,375-x-w-1)/h));x+=Math.sin(-a)*h
   }
   const noteId=byIndex.get(id);
   const style=noteId!==undefined?report.notes[noteId].style:Math.floor(Math.abs(Math.sin(id*761.92+27)*438.39)%12);
   slots.push({x,b:base-r*bay,w,h,a,id,style,noteId,depth:r,count:1});x+=w;
  }
  if(cell.size>96)cell.delete(cell.keys().next().value);cell.set(r,slots);
  return slots
 }
 function pick(id){const idx=positions.get(id);return forRow(Math.floor(idx/cols))[idx%cols]}
 const slots=[...positions.values()].map(idx=>forRow(Math.floor(idx/cols))[idx%cols]);
 return {rows,cols,bay,base,top,left:45,right:375,slots,count,pick,forRow,ascent,cam,tall,step};
}

function create(canvas,make,assets,report){
 let c=canvas.getContext('2d'),S=canvas.width/W;
 const shelf=layout(report),{slots,pick,base,top,rows,cols,bay,count}=shelf;
 const {n,notes}=report,fronts=Array.from({length:min(3,n,report.notes.length)},(_,i)=>i);
 const countInIntro=min(9,n,notes.length);
 const landing=new Map();
 const cache=new Map();
 function save(x=0,y=0,a=0,k=1,ky=k){c.save();c.translate(x,y);if(a)c.rotate(a);if(k!==1||ky!==1)c.scale(k,ky)}
 const restore=()=>c.restore();
 function opacity(t,fn){if(t<=0)return; c.save();c.globalAlpha*=clamp(t);fn();restore()}
 function paint(fill,stroke,w=1){
  if(fill){c.fillStyle=fill;c.fill()}
  if(stroke){c.lineWidth=w;c.strokeStyle=stroke;c.lineJoin=c.lineCap='round';c.stroke()}
 }
 function path(d,fill,stroke,w=1){
  const p=new Path2D(d);if(fill){c.fillStyle=fill;c.fill(p)}
  if(stroke){c.lineJoin=c.lineCap='round';c.lineWidth=w;c.strokeStyle=stroke;c.stroke(p)}
 }
 function oval(x,y,w,h,f,s,l){if(w<=0||h<=0)return;c.beginPath();c.ellipse(x,y,w,h,0,0,T);paint(f,s,l)}
 function rect(x,y,w,h,r,f,s,l){
  if(w<=0||h<=0)return;c.beginPath();if(r&&c.roundRect)c.roundRect(x,y,w,h,r);else c.rect(x,y,w,h);paint(f,s,l)
 }
 function line(x,y,x2,y2,col,l=1){c.beginPath();c.moveTo(x,y);c.lineTo(x2,y2);paint(null,col,l)}
 function grad(x,y,u,v,...stops){let g=c.createLinearGradient(x,y,u,v);stops.forEach((a,i)=>Array.isArray(a)?g.addColorStop(...a):g.addColorStop(i/(stops.length-1),a));return g}
 function glow(x,y,r,color){const g=c.createRadialGradient(x,y,0,x,y,r);g.addColorStop(0,color);g.addColorStop(1,'rgba(255,240,214,0)');return g}
 function shade(col,blur,y=0,x=0){c.shadowColor=col;c.shadowBlur=blur*S;c.shadowOffsetX=x*S;c.shadowOffsetY=y*S}
 function unshade(){c.shadowColor='transparent';c.shadowBlur=c.shadowOffsetX=c.shadowOffsetY=0}
 function img(a,x,y,w,h){if(a&&w>0&&h>0)c.drawImage(a,x,y,w,h)}
 function font(size,f){return size+'px "'+f+'", "Noto Sans CJK SC", "PingFang SC", sans-serif'}
 function txt(t,x,y,size,col=D,face='Strong',width=380,align='center'){
  if(!t)return;
  c.font=font(size,face);c.textAlign=align;c.textBaseline="middle";c.fillStyle=col;
  if(t.length>95)t=Array.from(t).slice(0,70).join('')+'…';
  const len=c.measureText(t).width;
  if(len>width){let ratio=width/len;if(ratio<.78){t=Array.from(t);while(t.length>1&&c.measureText(t.join('')+'…').width>width/.78)t.pop();t=t.join('')+'…';ratio=width/c.measureText(t).width}c.font=font(size*min(ratio,1),face)}
  c.fillText(t,x,y)
 }
 function star(x,y,r,color=Y,rot=0){save(x,y,rot,r/10);path('M0 -12Q1 -2 10 0Q1 2 0 12Q-1 2 -10 0Q-1 -2 0 -12Z',color);restore()}
 function shine(x,y,r,col,t){star(x,y,r*(1+.17*sin(t*4+x)),col,.15*sin(t*3+y))}
 function moon(x,y,r){save(x,y,-.35,r/25);path("M8 -24A25 25 0 1 0 22 13Q-8 10 8 -24Z",'#ffdf8b');restore()}
 function cached(key,w,h,render,scale=S){
  if(cache.has(key))return cache.get(key);
  const o=make(Math.ceil(w*scale),Math.ceil(h*scale)),old=c,ss=S;
  c=o.getContext('2d');S=scale;c.scale(scale,scale);render();c=old;S=ss;cache.set(key,o);return o;
 }
 const ink='#fff7e7',sun='#ffce86',ash='#c5c5e1',shadow='#111733';
 const {forRow,ascent,cam,tall,step}=shelf;
 function sky(t,night){
  const plate=cached('twilight',W,H,()=>{
   rect(0,0,W,H,0,grad(70,0,154,800,[0,'#141b47'],[.21,'#455697'],[.365,'#9485c5'],[.497,'#e19fb4'],[.585,'#ffbf8d'],[.66,'#9273b3'],[.8,'#2c2c59'],[1,'#101632']));
   oval(287,376,342,342,glow(285,377,342,'#ffd18c90'));
   for(let j=0;j<210;j++){
    let x=abs(sin(j*799.48)*1956.12)%420,y=abs(sin(j*.905+10)*1256)%398;
    let r=abs(cos(j*712))*(j%13?.81:1.4);
    oval(x,y,r,r,'#fff3d8'+['62','9c','ce','50'][j%4])
   }
   for(let j=0;j<160;j++){
    let x=abs(cos(j*789.12))*720%440-40,y=abs(cos(j*453.81))*186+255;
    line(x,y,x+3+(j%21)*1.2,y-.67,'#ffdeaf29',.64)
   }
  });img(plate,0,0,W,H);
  opacity(night,()=>rect(0,0,W,H,0,grad(0,0,0,568,'#0f14333a','#0a174b9a','#433a73c9','#65518bc0')));
  for(let i=0;i<8;i++){
   const x=[57,358,91,397,18,384,38,305][i],y=[174,117,82,246,230,333,348,101][i];
   shine(x,y,1.45+(i%3),i%2?'#ffe7b0':'#ffefdecc',t*.58)
  }
 }
 function cloud(x,y,w,h,a,type=0,flip=0){
  const shapes=[
   'M-200 79 C-202 57 -183 38 -155 36 C-155 4 -126 -24 -89 -16 C-85 -47 -54 -70 -20 -66 C-3 -64 12 -55 21 -40 C47 -62 96 -38 95 -7 Q124 -12 140 17 C167 12 185 29 181 48 Q205 55 200 78 Q181 107 -7 106 Q-175 105 -200 79Z',
   'M-198 58 Q-200 26 -152 26 Q-151 -10 -103 1 C-93 -30 -68 -37 -42 -26 C-24 -79 54 -83 65 -19 Q114 -34 132 14 Q159 10 168 36 Q201 34 199 64 Q192 94 35 92 Q-181 98 -198 58Z',
   'M-200 67 Q-199 43 -154 41 Q-153 21 -129 21 Q-122 0 -86 0 C-84 -48 -41 -64 -5 -39 C35 -90 114 -39 108 -1 Q147 -4 151 24 Q189 27 198 61 Q174 101 27 94 Q-188 97 -200 67Z'
  ];
  const id=type===1?1:(flip?2:0),color=type===1?1:0;
  const tex=cached('puff'+id,410,190,()=>{
   save(205,83);
   const tone=color?['#ffe7bc','#ffc39c','#d892a1','#9685c2','#675d9e']:['#fff4d6','#ffdec2','#fcb7ad','#c795bc','#8c80bf'];
   const shape=shapes[id];
   path(shape,grad(0,-65,0,86,...tone));
   c.save();c.clip(new Path2D(shape));
   path('M-226 94Q-197 22 -126 40 Q-95 5 -52 19 Q-31 -23 19 8Q57 -22 99 20 Q183 8 201 67 L220 126 L-217 124Z',grad(0,2,0,88,'#fff3d4bb','#f5b8a24a','#66539b44'));
   path('M-202 89Q-179 26 -119 72 Q-95 30 -58 39 C-32 2 27 36 11 62 C30 38 71 33 94 55 Q161 2 203 66 L206 132H-201Z',grad(0,29,0,106,'#ffeacf84','#ce8fa52b','#845c9e5c'));
   path(shape,null,'#fff7ceac',5);
   restore();
   if(id===0){
    path('M-78 -19 C-66 -60 -15 -75 12 -42',null,'#fffbe3ad',3);
    path('M29 -32 Q63 -53 84 -16',null,'#fff3d8cc',2);
   }else if(id===1)path('M-35 -29 C-20 -65 35 -76 55 -25',null,'#fff1ddaa',3.5);
   restore()
  },1.45);
  opacity(a,()=>{save(x,y,0,flip?-1:1,1);img(tex,-w*.51,-h*.52,w*1.02,h*1.04);restore()})
 }

 function vista(t,night,alt,moonlit=false){
  const dx=sin(t*.32)*8;
  sky(t,night);
  save(0,32*alt);
  opacity(.87-.39*night,()=>{
   cloud(7+dx,289,244,74,.31,0);cloud(412+dx,221,191,70,.24,0);
   cloud(371-dx,352,314,141,.84,0,true);
   cloud(39+dx,390,338,182,.98,0);
   cloud(130+dx,427,410,130,1,0,1);
   cloud(330-dx,422,290,130,.9,1)
  });restore();
  if(!moonlit&&night>.001)opacity(night,()=>{
   glowLight(325,125,69,'#ffb77144');moon(325,125,22)
  });
 }
 function glowLight(x,y,r,col){oval(x,y,r,r,glow(x,y,r,col))}
 function foreground(t,night,rise){
  let x=sin(t*.29)*7;
  opacity(1-.39*night,()=>{
   cloud(-12+x,447-10*rise,309,163,1,0,1);
   cloud(422-x,435+6*rise,279,181,1,0);
   cloud(337+x,481,381,164,1,1,1);
   cloud(62-x,495,383,130,1,1)
  });
  rect(0,368,W,432,0,grad(0,368,0,800,[0,'#1a1c3e00'],[.18,'#24204636'],[.34,'#242043f7'],[.5,'#191939'],[1,'#10122a']));
  glowLight(343,602,151,'#9c6cac3a');
  for(let i=0;i<22;i++){
   let u=(t*.064+i*.32)%1;
   const x=15+abs(sin((i+4)*377.9))*390;
   let y=540-u*173;
   opacity(sin(PI*u)*.85,()=>{oval(x,y,.55+(i%3)*.38,.55+(i%3)*.38,'#ffe390')})
  }
 }
 function ground(x,y,s,a=1){opacity(a,()=>{oval(x,y,s*1.06,s*.143,'#57378a0b');oval(x,y,s*.9,s*.121,'#57378a12');oval(x,y,s*.62,s*.072,'#57378a19')})}


 function cover(id){
  if(id===-1)return jacketAtNight();
  const r=notes[id]||notes[0];if(!r)return;
  if(assets[id]){cache.delete("note"+id);return assets[id]}
  return cached('note'+id,180,270,()=>{
   const [col,ink,pet]=colors[r.style];rect(0,0,180,270,0,col);
   for(let k=0;k<13;k++)line(0,k*23,180,k*23,ink+'19',.42);
   star(91,54,12,Y);
   let title=Array.from(r.title);let lines=[];
   while(title.length&&lines.length<5)lines.push(title.splice(0,7).join(''));
   if(title.length)lines[4]=Array.from(lines[4]).slice(0,6).join('')+'…';
   lines.forEach((s,i)=>txt(s,90,143+(i-(lines.length-1)/2)*25,18,ink,'Strong',152))
  },2)
 }
 function face(id,x,y,w,a=0,shadow=true){
  if(w<.1)return;
  const h=w*1.5;save(x,y,a);const l=-w/2,r=-h/2;
  if(shadow)shade('#30134046',w*.095,w*.075,w*.018);
  rect(l,r+2,w,h,w*.026,'#68474c');unshade();rect(l+.6,r+1,w-1,h,w*.028,'#f7eddf');
  rect(l,r,w,h,w*.025,'#f9ebdc');c.clip();
  img(cover(id),l,r,w,h);
  rect(l,r,w,h,0,grad(l,0,l+w,0,[0,'#0003'],[.01,'#0000'],[.03,'#0002'],[.05,'#fff2'],[.09,'#fff0'],[.99,'#fff0'],[1,'#241c3518']));
  restore()
 }
 function bookPose(id,x,y,w,h,a,flip,style,spineW){
  save(x,y,a);
  const full=max(.05,w*cos(flip*PI/2)),side=spineW*sin(flip*PI/2),left=-(full+side)/2;
  if(full>.4){save(left+side+full/2,0,0,full/w,h/(1.5*w));face(id,0,0,w,0,false);restore()}
  if(side>.12){save(left,h/2);spine(style,side,h,id);restore()}
  restore()
 }
 function spine(style,w,h,id){
  const [col,ink,pet]=colors[style];let r=min(2.2,w*.12);
  rect(0,-h,w,h,r,col);
  if(w>4){
   const x=w*.5;
   {line(w*.17,-h*.86,w*.83,-h*.86,ink+'b5',.75);line(w*.17,-h*.81,w*.83,-h*.81,ink+'7a',.42)}
   let a=min(w*.155,h*.05);
   if(id!==undefined&&id>=0&&w>=11){
     const title=Array.from(notes[id].title).slice(0,5),f=min(w*.57,h*.094);
     title.forEach((v,i)=>txt(v,x,-h*.452+(i-(title.length-1)*.5)*f*1.02,f,ink,'Strong',w*.86));
   }else if(w>9)for(let j=0;j<3+style%2;j++){
     rect(x-a*.76,-h*.635+j*a*1.42,a*1.52,a*.96,.45,ink+'b3');
   }
   line(w*.2,-h*.17,w*.8,-h*.17,ink+'aa',.76);
   if(w>18)txt('kukuO',x,-h*.09,w*.21,ink,'Strong',w*.8);
   else oval(x,-h*.09,w*.085,w*.07,ink+'ad')
  }
  rect(0,-h,w,h,r,grad(0,0,w,0,[0,'#32140956'],[.17,'#fff8e960'],[.55,'#ffffff00'],[.91,'#2007121a'],[1,'#20071768']),'#30133624',.5)
 }
 const jacket=['#23566a','#393f72','#b85e54','#c18c4d','#485975','#994a61','#537274','#af745a','#7a4663','#2b4269','#d2a06c','#765d7f'];
 function realSpine(it){
  const {style,w,h,noteId:id}=it;
  const col=id!==undefined?colors[style][0]:jacket[style];
  const tone=id!==undefined?colors[style][1]:'#ffe3ad';
  rect(0,-h,w,h,1.25,col,'#140d26',.92);
  rect(.42,-h+1,w-.84,h-2,1,grad(0,0,w,0,[0,'#0b112c7a'],[.11,'#fff2bb3f'],[.42,'#fff8d114'],[.82,'#120d3033'],[1,'#1e112d99']));
  const x=w*.5;
  line(w*.12,-h+4,w*.88,-h+4,tone+'cc',.85);
  line(w*.12,-h-1+8,w*.88,-h-1+8,tone+'b3',.52);
  line(w*.16,-h*.125,w*.84,-h*.125,tone+'c0',1.1);
  let size=min(w*.47,h*.103);
  if(id!==undefined){
   let title=Array.from(notes[id].title).slice(0,5);
   title.forEach((v,i)=>txt(v,x,-h*.547+(i-(title.length-1)*.5)*size*1.07,size,tone,'Strong',w*.84));
  }else{
   if(it.id%3===1)rect(w*.215,-h*.8,w*.57,h*.53,1,null,tone+'86',.58);
   if(it.id%3===2){star(x,-h*.679,min(w*.22,h*.071),tone+'d7');line(x,-h*.54,x,-h*.26,tone+'99',.69)}
   else{
    const n=3+it.id%3;
    let scale=h*.058;
    for(let j=0;j<n;j++){
     let y=-h*.525+(j-(n-1)*.5)*scale*1.56;
     line(x-scale*.47,y,x+scale*.41,y,tone+'b9',.77);
     line(x,y-scale*.5,x,y+scale*.6,tone+'d3',.76);
     line(x-scale*.49,y+scale*.4,x+scale*.49,y+scale*.4,tone+'98',.5)
    }
   }
  }
  if(it.id%3===0)star(x,-h*.205,min(2.35,w*.118),tone);
  line(1,-h+.5,w-1,-h+.5,'#ffe49a6e',1)
 }
 function spineAt(it,a=it.a){save(it.x,0,a);realSpine(it);restore()}
 const texCache=new Map();
 function rowTex(row,omit=false,empty=false){
  const key=row+' '+(omit?omit.id:'!')+empty;
  if(texCache.has(key))return texCache.get(key);
  const s=1.28,tex=make(Math.ceil(370*s),Math.ceil((bay+1)*s)),old=c;
  c=tex.getContext('2d');c.scale(s,s);c.translate(-25,bay);
  rect(25,-bay,370,bay+1,0,grad(0,-bay,0,0,'#100f27','#281832','#643747','#29192f'));
  rect(25,-bay,370,bay,0,grad(25,0,395,0,'#1e142a8c','#a7755905','#110f2c95'));
  if(!empty)for(const b of forRow(row))if(!omit||b.id!==omit.id)spineAt(b);
  rect(25,-bay,370,bay,0,grad(0,-bay,0,0,[0,'#03071efc'],[.21,'#12091e65'],[.53,'#200c2100'],[.83,'#e59a3b00'],[1,'#28122673']));
  for(const x of [25,375]){
   rect(x,-bay,20,bay+1,0,grad(x,0,x+20,0,[0,'#262034'],[.12,'#986052'],[.25,'#4b2532'],[.49,'#a56549'],[.69,'#643847'],[1,'#18142b']));
   line(x+4,-bay,x+4,1,'#ffd07a',.9);line(x+12,-bay,x+12,0,'#dc9859',1.25);
   rect(x+1,-bay+2,17,9,1,'#9b623d','#eeb975',.66);
   star(x+9,-bay+6,3,'#f9db93')
  }
  rect(42,-bay,336,8,0,grad(0,-bay,0,-bay+8,'#fcc379','#a8603e','#65374a','#251528'));
  line(40,-bay+2,378,-bay+2,'#ecb976',.75);
  c=old;
  if(texCache.size>=28)texCache.delete(texCache.keys().next().value);
  texCache.set(key,tex);return tex
 }
 function project(r,offset,depth){
   const z=r-offset,v=1/max(.55,1+z*depth);
   return {k:v,y:base-bay*z*v}
 }
 function locate(b,offset=cam,depth=step){
   const z=b.depth+((b.h*cos(b.a)-b.w*sin(b.a))*.5)/bay;
   const p=project(z,offset,depth),x=210+(b.x+(b.w*cos(b.a)+b.h*sin(b.a))/2-210)*p.k;
   return {x,y:p.y,a:b.a-.0011*(x-210)*depth/.13,w:b.w*p.k,h:b.h*p.k*p.k,style:b.style}
 }
 function towerDraw(offset,depth,omit,empty){
  const end=min(rows,Math.ceil(offset)+47),first=max(0,floor(offset)-2);
  for(let row=end-1;row>=first;row--){
    const bottom=project(row,offset,depth),roof=project(row+1,offset,depth);
    if(bottom.y<0||roof.y>540)continue;
    const tex=rowTex(row,omit&&omit.depth===row?omit:null,empty),h=bottom.y-roof.y;
    const splits=depth?max(1,Math.ceil(27*abs(roof.k-bottom.k)*4)):1;
    for(let j=0;j<splits;j++){
     let frac=j/splits,sc=mix(roof.k,bottom.k,(j+.5)/splits),yy=roof.y+frac*h;
     c.drawImage(tex,0,tex.height*frac,tex.width,tex.height/splits,210-185*sc,yy,370*sc,h/splits+.65)
    }
    if(row===rows-1){
      save(210,roof.y,0,roof.k);rect(-191,-14,382,16,3,grad(0,-14,0,2,'#edb979','#623441','#3a2336','#b46e43'));
      line(-184,-9,184,-9,'#fab970',1.05);
      rect(-179,-19,358,6,2,'#854543','#ffd999',.89);
      star(0,-8,7,'#ffd890');restore()
    }
  }
  if(offset<.22){
   const p=project(0,offset,depth);
   save(210,p.y,0,p.k);
   rect(-190,-1,380,15,2,grad(0,0,0,14,'#ffda86','#844735','#39213a','#2c233e'));
   line(-182,3,182,3,'#f7b76e',1.1);
   restore()
  }
  if(depth>0&&rows>=9){
   const v=project(0,offset,depth),topW=185*(1-depth*base/bay);
   opacity(min(1,depth*9),()=>{
    c.save();c.beginPath();c.moveTo(210-topW-1,0);c.lineTo(210+topW+1,0);c.lineTo(398,base);c.lineTo(22,base);c.closePath();c.clip();
    rect(0,0,W,420,0,grad(0,0,0,384,[0,'#161d48'],[.13,'#394a88fe'],[.35,'#756da6cd'],[.56,'#f0a8816a'],[.76,'#ffc49018'],[1,'#f4c98100']));
    restore()
   })
  }
 }
 function tower(offset,depth,omit,empty){
  const k=omit?'lib'+omit.id:'lib';
  if(offset===cam&&depth===step&&!empty){
   if(!cache.has(k)&&omit)for(let key of cache.keys())if(key.startsWith('lib')&&key.length>3)cache.delete(key);
   img(cached(k,W,536,()=>towerDraw(offset,depth,omit,empty)),0,0,W,536)
  }else towerDraw(offset,depth,omit,empty)
 }
 function veil(t,alt,travel){
  if(!tall)return;
  if(n>=10000)for(let j=0;j<19;j++)shine(11+399*((j*.177)%1),87+123*((j*.317)%1),2+j%3,sun,t);
  const x=sin(t*.29)*11;
  opacity(alt,()=>{
   cloud(129+x,90,248,79,.72,1);
   cloud(346-x,132,239,104,.96,0,true);
   cloud(13-x,222,223,102,.96,0);
   cloud(393+x,292,183,93,.99,1);
  });
  if(travel>0&&travel<1){
   for(let j=0;j<6;j++){
    let v=N(0,.51,travel-.093*j);
    if(v>0&&v<1){
     const a=sin(v*PI);
     cloud((j%2?48:368)+(j%2?-1:1)*83*v, v*661-62,443,206,a*.89,(j+1)%2,j%2)
    }
   }
  }
 }

 function burst(x,y,t,r=40){
  if(t<=0||t>1)return;
  opacity(sin(PI*t),()=>{for(let i=0;i<8;i++){
   let a=i*PI/4+.22,w=r*(.56+t*.7);star(x+w*cos(a),y+w*sin(a),3+2.3*(i%2),[Y,'#fb8bad','#a177f1','#6bceb3'][i%4],t*1.8)
  }})
 }
 // A hardback opens around its hinge. The flyleaf turns across the gutter.
 function openBook(u,t){
  let x=210,y=339,w=102,h=151;
  if(u<=0||u>=1)return;
  const k=1,spread=E(.18,.66,u);
  save(x,y,0,k);ground(0,h/2+18,114,.6);
  const hinge=-w/2*(1-spread);
  rect(hinge,-h/2,w,h,4,'#815bca');
  rect(hinge+2,-h/2+4,w-7,h-10,3,'#fff3d7');
  let f=cos(PI*spread);

  for(let j=0;j<3;j++){
   let z=E(.23+j*.067,.67+j*.067,u),b=cos(z*PI);
   if(j===0&&f<0)rect(hinge+f*w,-h/2,-f*w,h,5,'#815bca');
   let page=b*w*.94;
   if(z>0&&abs(page)>1){
    save(hinge,0,0,b,1);
    path('M0 -68 Q27 -77 95 -71 L95 67 Q32 60 0 72Z',grad(0,0,95,0,'#dbc3a8','#fff6db','#fffbf2'),'#c69f7f',.6);
    for(let j=0;j<6;j++)line(16,-29+j*13,79-(j%3)*6,-32+j*13,'#d9b794',1.5);
    star(44,-46,7,Y);restore()
   }
  }
  if(f>0){
   save(hinge,0,0,f,1);
   rect(0,-h/2,w,h,4,grad(0,0,w,0,[0,'#614998'],[.07,'#baa1f6'],[.13,'#9374d3'],[1,'#7556bb']));
   rect(13,-h/2+7,w-20,h-14,3,null,'#ffdea993',1);
   star(54,-7,14,'#ffe2a1');star(68,-21,4,ivory);star(38,5,4,ivory);
   restore()
  }
  if(t>1.18){
   const q=((t-1.18)%1.54)/1.54;
   opacity(E(0,.15,q)*(1-E(.8,1,q)),()=>{
    save(0,0,0,cos(PI*E(.05,.95,q)),1);
    path('M0 -68Q37 -84 95 -71L95 66Q32 59 0 72Z',grad(0,0,95,0,'#dec7a1','#fff7db','#fffdf2'));
    for(let i=0;i<5;i++)line(16,i*13-28,77,i*13-31,'#dfc299',1.4);
    star(44,-46,7,Y);restore()
   })
  }
  if(u>.56)burst(0,-20,N(.56,.804,u),111);
  restore()
 }
 
 const text=(s,y,size,col=ink,f='Strong',wid=199)=>txt(s,24,y,size,col,f,wid,'left');
 function lines(s,n=13,maxLines=2){
  const raw=Array.from(s),out=[];
  while(raw.length>0&&out.length<maxLines){
   let m=n;
   if(raw.length>n){
    const ix=raw.findIndex((a,j)=>j>=4&&j<n&&'。！？，、'.includes(a));
    if(ix!==-1&&raw.length-ix<=n+2)m=ix+1;
    if('。！？，》」'.includes(raw[m]))m++
   }
   out.push(raw.splice(0,m).join(''));
  }
  if(raw.length&&out.length)out[out.length-1]=Array.from(out[out.length-1]).slice(0,-1).join('')+'…';
  return out
 }
 function copy(label,big,title,body,alpha=1){
  opacity(alpha,()=>{
   save(0,11*(1-alpha));
   text(label,530,15,'#e0d9ed','Body');
   text(big,571,36,sun,'Strong',195);
   let dy=0;
   if(title){
     let t=lines(title,12);
     t.forEach((q,j)=>text(q,616+j*22,16,ink,'Strong',195));
     dy=22*(t.length-1)
   }
   const l=Array.isArray(body)?body:lines(body,13);
   l.forEach((q,i)=>text(q,(title?655+dy:625)+i*23,14.5,'#e2e0ed','Body',189));
   restore()
  })
 }
 function streak(t,phase,shineColor='#ffde8a'){
   const y=phase*8+sin(t)*2;
   for(let i=0;i<43;i++){
    const v=(t*.12+i*.4128)%1;
    let x=21+v*379,z=369+sin(PI*(v*1.5+phase))*(40+3*phase)+sin(i*31)*21+y;
    opacity(.9*sin(PI*v),()=>{if(i%7===0)star(x,z,3,shineColor);else oval(x,z,1,1,shineColor)})
   }
   opacity(.56,()=>{save(0,y);path('M-4 386Q133 449 266 359T446 339',null,'#ffdc93',.75);restore()})
 }
 function arrangement(i){
  const len=fronts.length,offset=i-(len-1)/2;
  return {x:210+120*offset,y:266+abs(offset)*13,w:len===1?158:len===2?134:i===1?136:104,a:offset*.118}
 }
 let puppet,rocker;
 function chair(t,mode={}){
  if(!puppet){puppet=make(384,384);rocker=Rocker.create(puppet,make)}
  // Accelerate into the cushion, then let it absorb the landing.
  const fall=N(.04,.61,t),contact=max(0,t-.61);
  const u=mode.enter?1-fall*fall*(1.65-.65*fall):0;
  const settle=mode.enter&&contact<.55?15*sin(13*contact)*Math.exp(-5.4*contact)*(1-E(.38,.55,contact)):0;
  rocker.paint(t,{flight:mode.flight,jump:u,settle,look:mode.look||0,sleep:mode.sleep||0,smile:mode.smile||0,
    hold:mode.hold==null?1:mode.hold,image:mode.image});
  const height=232*puppet.height/puppet.width;
  img(puppet,198,709-height,232,height);

  if(mode.sleep>.7)opacity(mode.sleep,()=>{
   for(let j=0;j<3;j++)txt('z',352+j*14,535-14*j+4*sin(t*2+j),15+j*3,sun)
  })
 }
 // Reveal both statistics independently. A missing creation count never
 // rolls up from zero, which would falsely imply there were no new notes.
 function firstCopy(t){
  opacity(E(0,.6,t),()=>{
   text('不知不觉，书架上已有',515,15,ash,'Body');
   text(num(report.n)+' 篇笔记',551,30,ink,'Strong',207);
  });
  opacity(E(.41,1.05,t),()=>{
   const value=num(report.created==null?(report.observed||report.updated):report.created)+' 篇';
   const label=report.addition;
   const size=label.length>6?14:16;
   c.font=font(size,'Body');
   const start=24+c.measureText(label).width+9;
   text(label,599,size,ink,'Body');
   txt(value,start,597,report.created==null?20:25,sun,'Strong',229-start,'left')
  });
  opacity(E(.85,1.54,t),()=>report.greeting.split('\n').forEach((q,i)=>text(q,642+i*23,15,ink,'Body',194)))
 }
 function dusk(){
  rect(0,60,W,680,0,grad(0,60,0,740,'#141b47','#28234e','#10122a'));
  glowLight(210,361,197,'#ab83ea53')
 }
 function binding(age,reveal){
  opacity(1-reveal,()=>{
   save(210,364,0,1.22);c.translate(-210,-339);
   openBook(.18+.624*N(1.5,3,age),1.18)
   restore()
  })
 }
 let scenePlate,bookPlate,flightCover;
 function intro(age,drag=0){
  const t=age-8;
  if(age<=3){dusk();binding(age,0);return}
  const main=c, reveal=E(3,5.5,age);
  if(age<7&&!bookPlate){
   flightCover=make(480,400);scenePlate=make(canvas.width,canvas.height);
   bookPlate=make(canvas.width,canvas.height);
   c=bookPlate.getContext('2d');save(0,-60*S,0,S);
   binding(3,0);restore();c=main
  }
  if(reveal===1)scenePlate=null;
  if(reveal<1){c=scenePlate.getContext('2d');c.clearRect(0,0,canvas.width,canvas.height);
  save(0,-60*S,0,S)}
  vista(age,0,0);glowLight(214,244,212,'#ffda999e');foreground(age,0,0);
  const f=age<7&&{ctx:flightCover.getContext('2d'),reach:E(5.35,6.42,age)*(1-E(6.8,7.0,age)),grip:E(6.81,6.83,age)};
  const pose={flight:f,look:E(3.2,5.4,age)*(1-E(6.2,7,age))+E(7.35,8.68,age)*(1-E(9.55,11.09,age))};
  chair(age-3,pose);
  if(reveal<1){
    restore();c=main;dusk();
    opacity(reveal,()=>img(scenePlate,0,60,W,680));
  }
  if(age<7){
    const v=E(5.5,7,age),roll=E(5.72,6.48,age);
    const x=mix(210,f.x,v)-76*sin(PI*v)*(1-E(6.32,6.91,age)),y=mix(364,f.y,v)+37*sin(PI*v)*(1-E(6.32,6.91,age));
    save(x,y,mix(0,f.a,v)-.13*sin(PI*v));
    const k=mix(1,.277,v),slope=cos(PI*roll);
    if(slope>0){
      save(0,0,0,k,k*slope);img(bookPlate,-210,-304,W,680);restore()
    }else{
      const scale=mix(1.31,232/640,E(5.5,6.84,age));
      save(0,0,0,scale,-scale*slope);img(flightCover,-120,-100,240,200);restore()
    }
    if(abs(slope)<.22)rect(-123*k,-2*k,246*k,4*k,2*k,'#ffd599');
    restore();
    if(f.grip){f.front=true;chair(age-3,pose)}
  }
  if(!printing&&age>=7)scenePlate=bookPlate=flightCover=null;
  if(t<=0)return;
  if(n){
    const fan=E(.38,1.74,t);
    // One bounded pass. Retain the visible poses for the flight to the shelf.
    // Ease only at the two ends of the run. A slight slowdown at each
    // centre keeps the book legible without stopping the whole row.
    const steps=max(0,countInIntro-3),duration=1.19*steps+.56;
    const run=printing?0:Math.min(duration,max(0,t-2.64));
    const ramp=x=>x<.56?x*x/1.12:x-.28;
    const distance=run<duration/2?ramp(run):duration-.56-ramp(duration-run);
    const phase=steps?distance/1.19:0;
    const shift=min(steps,max(0,phase-.31*sin(T*phase)/T));
    const poses=[];
    for(let i=max(0,floor(shift));i<min(countInIntro,Math.ceil(shift)+3);i++){
     const offset=i-shift-1,d=abs(offset);
     const slot=countInIntro<4?arrangement(i):{x:210+123*offset,y:266+14*d*d,w:104+32*(1-E(0,1,d)),a:offset*.112};
     const side=(slot.x-210)/123,u=abs(side)<.01?E(0,.93,t):fan;
     const x=mix(210+side*54,slot.x,u)+drag;
     const y=mix(282,slot.y,u)-7*abs(side)*sin(PI*u)+sin(t*1.35+i)*1.6*u;
     poses.push({id:i,x,y,w:mix(96,slot.w,u),a:mix(.03*side,slot.a,u),d,alpha:(abs(side)<.01?E(0,1.05,t):E(.54,1.55,t))*(1-E(1.32,2,d))})
    }
    if(!printing){
     landing.clear();
     for(const p of poses)if(p.alpha>.05)landing.set(p.id,p);
    }
    for(const p of poses.sort((a,b)=>b.d-a.d))opacity(p.alpha,()=>face(p.id,p.x,p.y,p.w,p.a));
    opacity(.43*E(.77,1.58,t),()=>streak(t,1));
  }else{tower(0,0,null,true)}
  save(0,6*(1-E(.76,1.55,t)));
  firstCopy(t-1.04);
  restore()
 }
 function libraryText(t){
  const z=ascent?E(.7,5.08,t):E(.62,2.45,t);
  const layers=max(1,floor(rows*z));
  copy('现在的书架  ·  '+num(n)+' 本',num(layers)+' 层',null,
   [report.folders?num(report.folders)+' 个文件夹里的笔记。':'笔记都在根目录。',
    n>108?'再往上，就到云里了。':n===1?'躺着，正舒服。':n%cols===0?'刚好摆满。':'靠一靠，站稳啦。'],E(.91,1.73,t))
 }
 function arrange(t,drag=0){
  const start=E(0,.47,t),z=ascent?E(1.55,5.28,t):0;
  const pitch=E(1.25,ascent?3.6:2.9,t),dep=step*pitch;
  const offset=z*ascent;
  vista(t+4.72,0,z);
  if(!tall&&rows<=3){
    moon(317,116,24);glowLight(317,116,84,'#ffdf8626');
    shine(101,139,4,'#fff2be',t);shine(67,169,3,'#ffda91',t)
  }
  const fill=t<1.77;
  opacity(start,()=>{
   save(0,136*(1-start));
   tower(offset,dep,null,fill);
   restore()
  });
  if(fill){
    const moving=[];
    for(let r=0;r<min(rows,8);r++){
     for(const b of forRow(r)){
      const id=landing.has(b.noteId)?b.noteId:-1;
      const q=id>=0?(t-.09-.085*(id%3))/.94:(t-.28-.62*b.id/min(96,count))/.53;
      if(q<0&&id<0)continue;
      if(q<1){moving.push([b,id,max(0,q)]);continue}
      const p=project(r,offset,dep),p2=project(r+1,offset,dep),turn=E(1,1.33,q);
      save(210,p.y,0,p.k,(p.y-p2.y)/bay);c.translate(-210,0);spineAt(b,b.a*turn);restore()
     }
    }
    for(const [id,from] of landing){
      const b=pick(id);if(b.depth<8)continue;
      let q=N(.08+.11*(id%3),1.47+.12*(id%3),t);
      if(q===1)continue;
      const v=E(.06,.98,q),y=mix(from.y,-65,v),x=mix(from.x,161+(id%3)*68,v)+arc(v)*19;
      const h=mix(from.w*1.5,62,v);
      bookPose(id,x,y,h/1.5,h,from.a*(1-v)-.22*sin(v*T),E(.21,.86,q),b.style,b.w)
    }
    for(const [b,id,q] of moving){
      const from=id>=0?landing.get(id):{x:b.id%2?-40:462,y:429+(b.id%3)*20,w:42,a:b.id%2?.61:-.61};
      const p=project(b.depth,offset,dep);
      const u=E(0,1,q),x=mix(from.x+drag,210+(b.x+b.w/2-210)*p.k,u)+arc(u)*(id===-1?14:-28);
      const h=mix(from.w*1.5,b.h*p.k*p.k,u),y=mix(from.y,p.y-.5*h,u)-arc(u)*90;
      const a=from.a*(1-u)+sin(T*u)*.23;
      if(id>=0)bookPose(id,x,y,h/1.5,h,a,E(.12,.95,q),b.style,b.w);
      else{save(x,y,a,mix(1.43,1,u),h/b.h);save(-b.w*.5,b.h*.5);realSpine(b);restore();restore()}
    }
  }
  veil(t,pitch,z);
  foreground(t+4.72,0,z);
  opacity(1-start,()=>firstCopy(4));
  libraryText(t);
  chair(t+4.72,{look:.88,smile:E(3.1,4.6,t)});
 }
 function slip(raw,y,a,angle){
  opacity(a,()=>{
   const parts=raw.split('\n'),stamp=parts.length>1?parts.shift():'';
   const items=lines(parts.join(' '),19,3);
   save(210,y+18*(1-a),angle);
   shade('#130f3377',13,8);rect(-161,-61,322,122,6,'#fff6df');unshade();
   rect(-23,-68,46,15,2,'#efc581cd');
   if(stamp)txt(stamp,-140,-38,13,'#84552c','Strong',280,'left');
   items.forEach((q,i)=>txt(q,-140,(stamp?-11:-24)+i*23,15,D,'Body',280,'left'));
   restore()
  })
 }
 function showDetail(s,t){
  const u=E(1.35,1.98,t),tags=s.effect==='tags';
  if(tags){
   s.main.split('   ').slice(0,3).forEach((tag,j)=>{
    const v=E(j*.32,.5+.32*j,t);
    opacity(v,()=>{
     const x=210+(j-1)*122;
     rect(x-59,110-v*12,118,36,18,['#ffdb98','#d8ccff','#c6ebdd'][j]);
     txt(tag,x,128-v*12,15,D,'Strong',104)
    })
   })
  }
  const cards=s.effect==='heart'?report.hearts:s.effect==='saved'?report.spread:null;
  if(cards&&cards.length){
   const k=cards.length;
   opacity(u,()=>{
    glowLight(210,249,182,'#ffb85b80');
    for(let i=k-1;i>=0;i--){
     const side=k===1?0:k===2?(i?1:-1):[0,-1,1][i];
     const v=E(1.48,2.38,t);
     face(cards[i],210+side*(k===2?81:128)*v,246+(k===1&&s.effect==='heart'?22:0)+Math.abs(side)*13*v+sin(t*1.6+i)*2,
       k===1?178:k===2?155:i?121:134,side*.11*v);
    }
    if(s.effect==='heart'){
     // Keep the heart clear of the book edges throughout the fan-out.
     const pop=E(1.86,2.38,t),pulse=1+.09*sin(pop*3.14)+.025*sin(t*2.7);
     opacity(pop,()=>{
      save(210,100+2*sin(t*1.7),0,.87*pulse);
      shade('#87325688',9,4);
      path('M0 21C-8 16 -24 6 -24 -7C-24 -20 -10 -26 0 -14C10 -26 24 -20 24 -7C24 6 8 16 0 21Z',
       grad(0,-20,0,20,'#ff94b5','#ff487f'),'#fff1f4',2.4);
      unshade();path('M-17 -7Q-16 -14 -10 -13',null,'#ffecf6',3);
      restore();
      shine(175,96,5,sun,t);shine(243,105,4,ink,t);shine(237,88,2.6,sun,t)
     });
    }
   });
  }else if(s.effect==='letter' &&s.quote){
   const parts=s.quote.split('\n\n');
   parts.forEach((q,i)=>slip(q,(parts.length===1?257:184)+i*144,E(.97+i*.63,1.61+i*.63,t),i?.035:-.032));
  }else if(s.id>=0){
   const v=tags?E(1.75,2.4,t):u,sz=tags?151:169;
   opacity(v,()=>{
    const y=tags?283:256;
    glowLight(210,y,181,'#ffb85b80');
    if(s.effect==='photos'){
     for(const side of [-1,1]){
      const print=assets[notes.length+(side<0?0:1)];
      if(!print)continue;
      save(210+side*80*v,y+16,side*.26);
      rect(-65,-100,130,200,2,'#fff5df');img(print,-59,-94,118,177);restore()
     }
    }
    face(s.id,210,y+sin(t*1.72)*2,sz,-.06*(1-v));
   })
  }else{
   opacity(E(.2,.86,t),()=>{
    glowLight(210,240,166,'#ffc47199');moon(210,237,50);
    for(let i=0;i<7;i++)shine(117+i*32,243+sin(i+1)*70,5,sun,t)
   })
  }
 }
 // A bound jacket, completely independent of thumbnails, including while
 // the book turns edge-on and settles in the rocking chair.
 function jacketAtNight(){
  return cached('midnight',180,270,()=>{
   rect(0,0,180,270,0,grad(0,0,161,270,'#434682','#222956','#151733'));
   rect(10,9,161,252,4,null,'#f9d895',2);
   moon(90,127,41);
   for(const [x,y,r] of [[118,94,10],[48,183,6],[82,61,4],[115,206,5],[131,146,3]])star(x,y,r,sun)
  },1.2)
 }
 function midnight(s,t){
  const a=E(.75,2.1,t),timed=!!s.clock;
  opacity(a,()=>{
   save(210,249+12*(1-a));
   glowLight(0,-37,177,'#9391ec38');
   const turn=E(.74,2.27,t);
   for(let j=0;j<60*turn;j++){
    let rad=(j-15)*T/60;
    const r=125+(j%5===0?8:3);
    line(cos(rad)*125,sin(rad)*125,cos(rad)*r,sin(rad)*r,j%5===0?'#ffe9b680':'#fff5d651',j%5===0?1.9:1);
   }
   for(let j=0;j<4;j++)shine(133*cos(j*PI/2),133*sin(j*PI/2),j%2?4:6,'#ffe7aa',t);
   const y=timed?-71:-22;
   glowLight(0,y,64,'#ffb24c5a');moon(-2,y+sin(t*1.52)*2,timed?21:40);
   shine(15,y-13,5,sun,t);shine(31,y-4,2.5,ink,t);
   if(timed){
    txt(s.clock,0,-1,62,ink,'Strong',200);
    txt(s.stamp,0,55,14.5,'#ffdc9b','Body',209)
   }else if(s.stamp)txt(s.stamp,0,56,15,'#ffdc9b','Body',199);
   else txt('晚 安',0,57,23,'#ffe2a8');
   restore()
  })
 }
 // Balance at most three lines. Measure only when the title or font changes.
 function nameLines(title){
  const label=title.startsWith('“')&&title.endsWith('”')?title:'“'+title+'”';
  const w=195;
  c.font=font(18,'Strong');
  const natural=c.measureText(label).width;
  if(natural<=w*18/16)return {size:min(18,18*w/natural),lines:[label]};
  const parts=typeof Intl!=='undefined'&&Intl.Segmenter?
    Array.from(new Intl.Segmenter('zh',{granularity:'grapheme'}).segment(label),v=>v.segment):Array.from(label);
  const close='，。！？；：、…）》】〉」』〕］｝”’.,:;!?)]}%',open='《（【〈「『〔［｛“‘([{';
  const latin=q=>q&&/[0-9a-zA-Z]/.test(q);
  for(const size of [18,16]){
   c.font=font(size,'Strong');
   const span=[0];
   for(const q of parts)span.push(span[span.length-1]+c.measureText(q).width);
   // Dynamic programming penalizes uneven rows and cuts through Latin words.
   let prior=[{cost:0,lines:[]}];
   for(let row=1;row<=3;row++){
    const next=[];
    for(let i=0;i<parts.length;i++){
     if(!prior[i]||close.includes(parts[i]))continue;
     for(let j=i+1;j<=parts.length;j++){
      const len=span[j]-span[i];
      if(len>w+2)break;
      if(open.includes(parts[j-1])||(j<parts.length&&close.includes(parts[j])))continue;
      const penalty=latin(parts[j-1])&&latin(parts[j])?4500:0;
      const cost=prior[i].cost+(w-len)**2+penalty;
      if(!next[j]||cost<next[j].cost)next[j]={cost,lines:prior[i].lines.concat(parts.slice(i,j).join('').trim())}
     }
    }
    if(next[parts.length])return {size,lines:next[parts.length].lines};
    if(row===3&&size===16){
     for(let j=next.length-1;j>0;j--){
      if(!next[j])continue;
      const rows=next[j].lines,last=rows[2];
      if(c.measureText(last+'…”').width<=w)return {size,lines:[rows[0],rows[1],last+'…”']};
     }
    }
    prior=next
   }
  }
  return {size:16,lines:[label]};
 }
 let lastTitle='',lastFont='',measured=[];
 function lower(s,t){
  const tags=s.effect==='tags',night=s.effect==='night';
  const a=tags?E(1.92,2.45,t):E(.24,.89,t);
  const titleAlpha=tags?a:E(1.3,1.92,t);
  text(s.label,512,14,ash,'Body');
  let y=546;
  const heading=s.head.split('\n');
  for(const q of heading){
   opacity(a,()=>text(q,y,22.5,sun,'Strong',204));y+=29
  }
  if(s.title){
   const f=document.fonts?document.fonts.status:'';
   if(s.title!==lastTitle||f!==lastFont){
    lastFont=f;lastTitle=s.title;measured=nameLines(s.title)
   }
   y+=6;
   for(const line of measured.lines){
    opacity(titleAlpha,()=>txt(line,line.startsWith('“')?16:24,y,measured.size,ink,'Strong',195,'left'));y+=23
   }
  }
  y+=9;
  opacity(night?E(2.2,3.15,t):titleAlpha,()=>{
   const body=tags?['三枚标签，','碰巧挤在同一页。']:s.main.split('\n');
   for(const q of body){
    if(y>712)break;
    const rows=q.length>16?lines(q,14,2):[q];
    for(const row of rows){
     if(y>712)break;
     text(row,y,15.2,'#efeaf9','Body',196);y+=22
    }
   }
   if(y<709&&s.quote&&['deep','saved'].includes(s.effect))
    text(s.quote,y+2,12.5,ash,'Body',197)
  })
 }
 function reading(s,t){
  const night=s.effect==='night',dark=night?1:min(.88,.16+s.page*.083);
  const item=s.id<0?null:pick(s.id);
  vista(t,dark,1,night);
  opacity(night?1-E(.08,1.42,t):1,()=>{tower(cam,step,t>.15?item:null,false);veil(t,.73,0)});
  if(night)rect(0,60,W,440,0,grad(0,60,0,500,'#11163999','#161947c7','#34265c8a'));
  foreground(t,dark,1);
  rect(0,57,W,447,0,grad(0,57,0,504,'#11143922','#1215348e','#12122c00'));
  if(night)midnight(s,t);
  const q=E(.15,1.54,t),arrived=E(1.24,1.65,t);
  chair(t,{hold:item?arrived:1,look:item?1-arrived:.35,
   smile:s.effect==='photos'?E(1.64,2.18,t)*(1-E(3.47,4.12,t)):0,
   image:item&&arrived>.74?(night?jacketAtNight():cover(s.id)):null,sleep:night?E(5.1,7.23,t):0});
  if(item&&q>0&&q<1){
   const p=locate(item),h=mix(p.h,54,q)+arc(q)*110;
   opacity(1-E(.91,1,q),()=>bookPose(night?-1:s.id,mix(p.x,283,q)-arc(q)*36,mix(p.y,589,q)-arc(q)*71,
     h/1.5,h,p.a*(1-q)+.19*sin(T*q),1-E(0,.61,q),p.style,p.w));
  }
  if(item)burst(283,584,N(1.39,1.97,t),32);
  if(!night)showDetail(s,t);
  lower(s,t)
 }
 function draw(s,t){
  if(!printing&&s.effect!=='open'){scenePlate=bookPlate=flightCover=null;if(s.effect!=="shelf")landing.clear()}

  save(0,-60*S,0,S);
  if(s.effect==='loading'){
   dusk();binding(t,0);
   txt('正在读取笔记库…',210,507,15,'#ded6f5','Body');
  }
  else if(s.effect==='open')intro(t);
  else if(s.effect==='shelf')arrange(t);
  else reading(s,t);
  // Blend the illustrated sky into the native toolbar and footer.
  rect(0,60,W,36,0,grad(0,60,0,96,'#141b47','#141b4700'));
  rect(0,713,W,27,0,grad(0,713,0,740,'#10122a00','#10122a'));
  restore()
 }
 // End of the last finite reveal. Idle rocking, stars and clouds keep moving.
 function duration(effect){
  switch(effect){
   case 'open':return countInIntro>3?10.64+1.19*(countInIntro-3)+.56:10.58;
   case 'shelf':return ascent?5.28:4.6;
   case 'night':return 7.23;
   case 'tags':return 2.45;
   case 'heart':case 'saved':return 2.38;
   case 'letter':return 2.24;
   default:return 1.98;
  }
 }
 return {draw,duration}
}

const canvas=document.querySelector('canvas');
canvas.width=840;canvas.height=1360;
function make(w,h){const node=document.createElement('canvas');node.width=w;node.height=h;return node}
function decode(data){return JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(data),x=>x.charCodeAt(0))))}
let printing=false,pending=0,still=false,carry=null;
let assets,stage,card,frame=0,last=0,elapsed=0,paused=true;
function tick(now){
 frame=0;
 if(paused||still||!card||document.hidden)return;
 const opening=card.effect==="loading"||card.effect==="open";
 const activeIntro=opening&&elapsed<18;
 if(opening&&elapsed<1.5&&now-last<Math.min(150,(1.5-elapsed)*1000)){frame=requestAnimationFrame(tick);return}
 if(now-last>=(activeIntro?15:elapsed>8?78:32)){
  elapsed+=Math.min(.25,(now-last)/1000);last=now;
  if(card.effect==="loading"&&elapsed>=3){elapsed=3;stage.draw(card,elapsed);return}
  if(!opening||elapsed>=1.5)stage.draw(card,elapsed)
 }
 frame=requestAnimationFrame(tick)
}
scope.pauseScene=function(value){
 paused=value;
 cancelAnimationFrame(frame);frame=0;
 if(!paused&&!still&&!document.hidden&&card){last=performance.now();frame=requestAnimationFrame(tick)}
};
scope.beginOpening=function(){
 scope.pauseScene(true);still=false;elapsed=0;carry=null;assets=[];pending=0;
 stage=create(canvas,make,assets,{notes:[],n:0,cols:5,stories:[]});
 card={effect:"loading"};stage.draw(card,0);scope.pauseScene(false);return true
};
scope.installShelf=function(data){
 carry=card&&card.effect==="loading"?elapsed:0;
 scope.pauseScene(true);card=null;assets=[];pending=0;
 stage=create(canvas,make,assets,decode(data))
};
scope.coverReady=function(id,data){
 const img=new Image(),current=assets;
 pending++;
 img.onload=()=>{if(current===assets){current[id]=img;pending--}};
 img.onerror=()=>{if(current===assets)pending--};
 img.src='data:image/jpeg;base64,'+data
};
scope.yearPhoto=function(data){
 if(pending)return '';
 printing=true;
 try{
  const photo=decode(data);stage.draw(photo,photo.effect==="open"?11:9);
  return canvas.toDataURL('image/jpeg',.95).split(',')[1]
 }finally{printing=false;if(card)stage.draw(card,elapsed)}
};
scope.pageRemaining=()=>Math.max(0,Math.ceil(1000*(stage.duration(card.effect)-elapsed)));
scope.turnPage=function(data,opening=true,freeze=false){
 const next=decode(data);
 const resume=!opening&&!freeze&&card&&card.page===next.page&&card.effect===next.effect;
 card=next;still=freeze;
 if(!resume){
  elapsed=freeze?9:0;
  if(card.effect==="open")elapsed=opening?Math.min(3,carry||0):11;
 }
 carry=null;
 stage.draw(card,elapsed);scope.pauseScene(false);return true
};
document.addEventListener('visibilitychange',()=>scope.pauseScene(paused));
})(window);
