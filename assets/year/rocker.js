/* kukuO  ·  motion study 02
 * Local coordinates: 640 × 640. One 12 second loop, four slow oscillations.
 * No external textures or font dependencies.
 */
(function(root){
'use strict';
const {sin,cos,PI,abs,sqrt,exp,max,min,asin}=Math,TAU=PI*2,T=12,mid=320,ground=569,R=474,cy=ground-R;
const mix=(a,b,u)=>a+(b-a)*u,sat=x=>min(1,max(0,x)),ease=x=>.5-.5*cos(PI*sat(x)),blend=(a,b,t)=>ease((t-a)/(b-a)),peak=(t,a,b,c,d)=>blend(a,b,t)*(1-blend(c,d,t)),g=(t,c,h)=>exp(-((t-c)**2)/(h*h));
const W=TAU/3;
const angle=t=>.098*sin(W*t-.78)*(.92+.12*cos(t*TAU/T*2+.97))+.009*sin(t*TAU/T*2+1.93)-.012*g(t,4.27,.32)+.009*g(t,4.97,.41);
function seatedPoint(a,x,y){return [mid+R*a+(x-mid)*cos(a)-(y-cy)*sin(a),ground-R+(x-mid)*sin(a)+(y-cy)*cos(a)]}
// A soft knee returns to a natural bend. The ankle follows the swinging calf.
// Pre-roll four full cycles so any frame can be sampled without history.
const hz=240,lengths=[67,68],joint=[[158,350],[239,365]],samples=[];
for(let side=0;side<2;side++){
 const [x,y]=joint[side],track=[],dt=1/hz,len=lengths[side];
 let phi=.26,dPhi=0,foot=.16,dFoot=0;
 const at=t=>seatedPoint(angle((t+T*9)%T),x,y);
 for(let i=-hz*T*4;i<hz*T;i++){
   let t=i*dt,[px,py]=at(t),[ox,oy]=at(t-dt),[nx,ny]=at(t+dt);
   const ax=(nx+ox-2*px)/(dt*dt),ay=(ny+oy-2*py)/(dt*dt);
   t=(t+T*8)%T;
   const a=angle(t),dA=(angle(t+dt)-angle(t-dt))/(dt*2);
   const lift=.185*g(t,1.41+side*.157,.405)+.055*g(t,4.05+side*.12,.3)-.045*g(t,8.52,.98);
   const rest=.355+side*.018+lift;
   const gravity=(1550-ay)/len;
   const angularAcc=50*(rest+a-phi)-5.1*(dPhi-.62*dA)-gravity*sin(phi)+ax*cos(phi)/len;
   const footAcc=87*(-.157+1.08*(phi-.24)+side*.03+lift*1.33-foot)-10.8*dFoot;
   if(i>=0)track.push([phi,foot]);
   dPhi+=dt*angularAcc;phi+=dt*dPhi;dFoot+=dt*footAcc;foot+=dt*dFoot
 }
 samples.push(track)
}
function state(t){
 t=(T+t%T)%T;
 const a=angle(t),p=t*hz,i=Math.floor(p),j=(i+1)%(T*hz);
 const legs=samples.map((r,s)=>{
   const q=mix(r[i][0],r[j][0],p-i)-a,b=mix(r[i][1],r[j][1],p-i)-a,L=lengths[s];
   const [x,y]=joint[s];return {x,y,q,b,ax:x-L*sin(q),ay:y+L*cos(q)}
 });
 const page=blend(3.43,4.64,t),nod=peak(t,6.34,8.93,9.37,10.76);
 const smile=peak(t,.97,1.53,2.1,2.69),look=peak(t,.62,1.37,2.19,2.94)+.36*peak(t,9.56,10.3,10.93,11.67);
 const blink=max(peak(t,.53,.618,.646,.742),peak(t,4.82,4.925,4.97,5.08),peak(t,7.44,7.74,9.44,9.81),peak(t,10.08,10.147,10.17,10.266));
 const breath=2.4*sin(TAU*t/4-.42);
 return {t,a,legs,page,nod,smile,look,blink,breath}
}
function create(canvas,makeCanvas=(w,h)=>{const a=document.createElement('canvas');a.width=w;a.height=h;return a}){
 const c=canvas.getContext('2d'),U=canvas.width/640;
 let pen=c;
 const save=(x=0,y=0,q=0,sx=1,sy=sx)=>{pen.save();if(x||y)pen.translate(x,y);if(q)pen.rotate(q);if(sx!==1||sy!==1)pen.scale(sx,sy)},end=()=>pen.restore();
 const opacity=(k,f)=>{if(k<=0)return;save();pen.globalAlpha*=sat(k);f();end()};
 const brush=(g,colors)=>{colors.forEach((v,i)=>Array.isArray(v)?g.addColorStop(v[0],v[1]):g.addColorStop(i/(colors.length-1),v));return g};
 const grad=(x,y,u,v,...z)=>brush(pen.createLinearGradient(x,y,u,v),z),rad=(x,y,r,...z)=>brush(pen.createRadialGradient(x,y,0,x,y,r),z);
 const p=(d,f,s,w=1)=>{const a=typeof d==='string'?new Path2D(d):d;if(f){pen.fillStyle=f;pen.fill(a)}if(s){pen.strokeStyle=s;pen.lineWidth=w;pen.stroke(a)}};
 const ln=(d,s,w=1)=>p(d,null,s,w);
 const clip=d=>pen.clip(new Path2D(d));
 function oval(x,y,w,h,f,s,l){const v=new Path2D();v.ellipse(x,y,w,h,0,0,TAU);p(v,f,s,l)}
 function rect(x,y,w,h,r,col){pen.beginPath();pen.fillStyle=col;if(pen.roundRect)pen.roundRect(x,y,w,h,r);else pen.rect(x,y,w,h);pen.fill()}
 function glow(x,y,w,h,col){save(x,y,0,1,h/w);oval(0,0,w,w,rad(0,0,w,col,col.slice(0,7)+'00'));end()}
 function spark(x,y,r,f,angle=0){save(x,y,angle,r/10);p('M0 -12Q1 -2.4 9 0Q1 2.4 0 12Q-1 2.4 -9 0Q-1 -2.4 0 -12Z',f);end()}
 function setup(){pen.lineJoin='round';pen.lineCap='round';pen.imageSmoothingEnabled=true}
 function memo(fn,scale){
  let tex;
  return ()=>{if(!tex){
    const l=Math.ceil(640*(scale||U));
    tex=makeCanvas(l,l);const cur=pen;pen=tex.getContext('2d');setup();pen.scale(l/640,l/640);fn();pen=cur
  }
  pen.drawImage(tex,0,0,640,640)}
 }
 const plum='#49304f',walnut='#602f3c',violet='#513766',cream='#fff0c1',nut='#b45c3f',coal='#33233f';
 function metal(x,y,r){
  oval(x,y+.9,r+1.8,r+1.7,'#723441b8');
  oval(x,y,r,r,grad(x,y-r,x+.5*r,y+r,'#fff7bf','#ffd577','#e19042','#b45637'),'#ae5837',.96);
  oval(x-r*.29,y-r*.35,r*.26,r*.23,'#fff3c3')
 }
 function bar(d,w,shades){
    ln(d,walnut,w+4);ln(d,shades||'#aa533d',w);save(-1.3,-1.7);ln(d,'#fcb16e',w*.26);end()
 }
 function runner(x,y,width,r,thick,far){
  const half=width/2,start=asin(half/r),d=new Path2D();
  d.arc(x,y-r,r-thick/2,PI/2+start,PI/2-start,true);
  ln(d,far?'#442439':walnut,thick);
  ln(d,far?'#8f4650':grad(x,y-48,x,y,'#b65b39','#e0874b','#c05d3a','#944042'),thick-4.2);
  const a=new Path2D();a.arc(x,y-r,r-thick*.76,PI/2+start+.001,PI/2-start-.001,true);
  ln(a,far?'#c16b58':'#ffc17b',far?2.5:5.7);
  const b=new Path2D();b.arc(x,y-r,r-thick*.80,PI/2+start-.07,PI/2-.095,true);ln(b,far?'#dc906a':'#ffe6a1',1.35);
  if(!far){
   const q=new Path2D();q.arc(x,y-r,r-thick*.38,PI/2+start-.03,PI/2-start+.08,true);
   ln(q,'#80334099',1.1);
   for(const a of [-.196,.306])metal(x+sin(a)*(r-14),y-r+cos(a)*(r-14),4)
  }
 }
 function frame(){
  runner(305,515,375,445,18,true);
  bar('M206 385L176 485M404 389L433 486',13,'#854253');
  ln('M194 407L175 484M408 409L430 488','#6930478a',14);
  bar('M209 445 Q311 472 414 442',12,'#974347');
  const stain=grad(243,396,269,559,'#763039','#cc7348','#a95441','#cf7844');
  p('M255 406Q252 457 218 541Q224 554 239 541 Q275 467 290 412Z',stain,walnut,3.8);
  p('M417 394 Q438 483 454 530Q464 538 476 524Q455 453 452 385Z',stain,walnut,3.8);
  ln('M264 421Q253 479 225 538M428 409Q439 464 462 523','#f8ae6b',4.2);
  ln('M272 438L251 509 M441 431L456 495','#79313b',1.25);
  bar('M259 475 C302 493 384 491 444 470',14,grad(274,473,380,495,'#9b4b42','#ca754a','#803841'));
  for(const [x,y] of [[248,480],[446,478]]){metal(x,y,4.6)}
  runner(mid,ground,472,R,23,false)
 }
 const fixed=memo(()=>{
  frame();
  const back='M283 351 C292 253 286 138 352 92 C390 64 478 53 509 91 C547 137 512 264 488 321 Q474 371 437 387Z';
  p(back,grad(474,69,533,337,'#ffc16e','#d78751','#b15840','#843445'),walnut,4.2);
  ln('M359 94 C407 65 481 65 505 96 Q537 135 501 249','#ffd28f',5.7);
  ln('M506 116Q527 144 496 262','#8e4046',1.4);
  const upholstery='M268 339 Q271 181 304 111 C331 62 401 53 455 75 C511 98 505 173 477 252L445 346Z';
  p(upholstery,grad(354,61,420,346,'#e3ceff','#b599eb','#7762b4','#594b85','#4a315c'),plum,4.6);
  ln('M292 160 C303 87 357 58 432 75 Q506 88 488 186','#f6e2fc',3.3);
  ln('M283 218C298 121 304 91 369 82C450 69 496 108 478 186 L460 246','#a27bd1',2.4);
  ln('M286 218C300 124 308 95 370 86C449 74 494 109 476 184 L456 246','#fcdeee89',1.1);
  save();clip(upholstery);
  for(const [x,y] of [[448,147],[469,211],[410,228],[377,130]]){
    glow(x,y,41,38,'#4e31735e');
    ln('M'+(x-14)+' '+(y-14)+'l28 28m1-28l-29 28','#69458745',3);
    oval(x,y+2,7,6,'#ffe9ed87');
    oval(x,y,7,6,grad(x,y-7,x,y+6,'#5d377f','#a07acb'),'#6a4996',1.6);
    oval(x-2,y-2,2.5,1.6,'#e7d0f09e')
  }
  glow(308,253,169,150,'#392346c2');end();
  bar('M156 354L131 292Q123 278 148 274L207 267',16,'#ba6b42');
  p('M144 317Q146 295 192 291L442 301Q497 301 486 353Q484 388 455 391Q274 427 156 369Q127 359 144 317Z',grad(309,314,313,414,'#a584d1','#c4a0f1','#9778be','#684980'),plum,4.1);
  ln('M144 353Q164 390 323 389Q472 385 478 351','#e4c4fc',2.3);
  const seat='M150 358Q278 415 467 371Q485 368 481 388Q480 399 461 405Q310 447 162 391Q143 383 150 358Z';
  p(seat,grad(285,367,279,426,'#ffb465','#c16138','#884142'),walnut,4.32);
  ln('M287 397 Q379 403 471 380','#ffcd88',4);
  ln('M350 412 Q444 399 467 388','#863442',1.4);metal(447,394,5)
 },U*1.1);
 function elbow(){
  p('M382 377Q419 302 421 266 Q466 239 495 239 Q498 275 470 365C451 390 395 394 382 377Z',grad(437,255,424,373,'#783345','#b56340','#f3a650'),walnut,3.8);
  ln('M444 298L422 373','#ffcd87',5.4);ln('M459 307L442 369','#813943',1.7);
  const d='M371 341C343 321 348 283 372 273 Q446 249 469 226 C486 207 527 215 529 244 C534 265 504 285 478 303L408 344Z';
  p(d,grad(408,248,446,315,'#dfc3ff','#ad94e1','#9874cb','#59477f'),plum,4.3);
  ln('M383 278Q454 249 474 232Q501 212 521 236','#ffecf6',3.4);
  p('M386 339Q453 303 487 280 Q516 262 524 246 Q536 241 534 259 Q529 294 431 341 Q396 368 386 339Z',grad(475,248,483,325,'#ffd28c','#dc8048','#974140'),walnut,3.9);
  ln('M425 328Q517 275 526 255','#ffd294',3);
  oval(394,311,42,41,grad(377,272,402,351,'#ffd07f','#e29457','#bc6445'),walnut,4.2);
  oval(394,309,33,32,grad(377,275,408,332,'#d7b4ff','#a687dc','#7855ac'),plum,3.2);
  ln('M367 307Q371 283 393 282','#f8d8ff',2.3);
  oval(395,310,14.4,14,'#75529a');metal(395,310,12.4);
  spark(392,306,4,'#fff8ce')
 }
 function sock(leg,side){
  const {x,y,q,ax,ay,b}=leg;
  save(x,y,q);
  const L=lengths[side],r=side?16.8:15.8;
  const d='M-'+r+' -7 Q-'+(r+1)+' 30 -'+(r-2)+' '+(L+4)+' l'+(r*2-2)+' -1 Q'+(r-1)+' 20 '+(r+2)+' -4Z';
  p(d,grad(-r,0,r,2,'#ffded3','#fff6eb','#eccce4'),plum,3.8);
  save();clip(d);rect(-22,-7,44,55,0,grad(0,8,0,48,'#71385499','#99465c00'));end();
  end();
  save(ax,ay,b,side?.84:.77,side?.94:.89);
  // A softly upturned toe, shaped heel and contrasting flexible sole.
  const base='M-14 -24 Q-19 -15 -29 -16 C-51 -19 -61 -5 -57 10 C-54 24 -37 28 -20 27 L6 24 Q22 22 22 7 L18 -22 Q0 -29 -14 -24Z';
  p(base,grad(-8,-24,1,25,'#8e66c5','#6b4ca9','#503879'),plum,4);
  const top='M-16 -23 Q-21 -12 -32 -15 C-48 -18 -60 -5 -56 7 Q-51 21 -34 21 L2 19 Q24 18 21 3 L18 -22Z';
  p(top,grad(-22,-18,-13,23,'#d7bbff','#ad94f9','#9777dc','#8265c3'),violet,2.1);
  ln('M-51 -4 Q-46 -14 -31 -11','#efe0ff',3.3);
  ln('M-53 10Q-49 20 -33 20L6 18Q16 17 20 9','#ffdeac',2.45);
  ln('M-30 -14Q-41 0 -31 17','#7150ad',1.65);
  ln('M-27 -12 Q-35 3 -27 16','#e6ceff',1.3);
  save(-7,1,-.28);
  const star='M0 -10 L3 -4 L10 -3 Q12 -3 10 -1L5 3L6 9Q6 11 4 10L0 7L-6 10Q-8 10 -7 8L-6 3L-10 -2Q-11 -4 -9 -4L-4 -5L-1 -10Z';
  p(star,grad(0,-10,0,12,'#fffada','#ffce71'),'#98658c',1.1);end();
  end();
  save(ax,ay,(.75*q+.25*b),side?.91:.84,side?.94:.90);
  p('M-23 -27 C-23 -34 21 -34 23 -27 Q27 -16 19 -15 Q-4 -10 -21 -16Q-26 -21 -23 -29Z',grad(0,-35,-1,-11,'#ffdccf','#fff9ec','#f5d6e0'),plum,3.25);
  for(let i=-16;i<18;i+=6)ln('M'+i+' -27l-.8 9','#deb7c7',1.7);
  end()
 }
 function blanket(S){
  const {legs}=S;
  const hem1=373-legs[0].q*13,hem2=388-legs[1].q*11;
  
  const lift=2.8*sin(W*S.t-.2);
  const border='M121 '+(hem1-13)+' Q139 '+(hem1+5)+' 166 '+(hem1+1)+' Q185 '+(hem1-1)+' 199 '+(hem1+7)+' Q216 '+(hem2+2)+' 240 '+hem2+' C255 '+hem2+' 271 382 287 391 Q330 414 373 '+(415+lift)+' Q392 411 397 394';
  const d=border+' Q400 344 367 316 Q338 291 267 295 C183 283 130 293 119 333 Q117 349 121 '+(hem1-13)+'Z';
  save();pathShadow(d,'#230f3298',5,4);
  p(d,grad(227,296,216,414,'#ffe6b8','#ffcb88','#ffbb79','#ec896b','#b5575f'),walnut,3.8);
  save();clip(d);
  for(let i=-1;i<12;i++){
   const x=126+i*29;
   const path='M'+x+' 294q-17 36 -11 56t9 76';
   ln(path,'#ae475e44',10.2);
   save(8,0);ln(path,'#fff2bbab',3.2);end()
  }
  for(let i=-1;i<5;i++){
   save(0,i*26);
   const pth='M92 311 Q144 313 171 314 T235 325 C281 337 319 324 405 305';
   ln(pth,'#b44b524c',9.4);save(0,8);ln(pth,'#ffefb48c',2.1);end();end()
  }
  p('M192 396 Q196 336 210 330 Q198 362 225 399','#ad545144');
  p('M315 324Q300 357 329 409L287 401Q305 368 299 337Z','#97365029');
  glow(253,340,122,52,'#8a354992');end();
  save(0,-4);ln(border,'#ffdea4',5);end();
  for(let x=306;x<381;x+=9){
    let u=(x-306)/74,y=402+u*13+2*sin(PI*u)+lift*u;
    const dx=3.2*sin(W*S.t-.84)+2*u;
    ln('M'+x+' '+y+'q1 7 '+dx+' 12','#8d4854',5.9);
    ln('M'+x+' '+y+'q1 7 '+dx+' 12','#ffe3aa',4.2)
  }
  end()
 }
 function pathShadow(d,col,blur,h){
  save();pen.shadowColor=col;pen.shadowBlur=blur*U;pen.shadowOffsetY=h*U;p(d,'#693550');end()
 }
 function face(S){
  const {t,look,nod,blink,smile,breath,page}=S;
  const lean=sin(W*t-1.6),lift=sin(PI*page);
  save(284+lean*2-4*nod,217+breath+12*nod-look*5+lift*3,-.069+.053*nod-.046*look-.022*lean,1+.005*breath,1-.009*breath);
  const d='M-141 21 C-141 -48 -124 -112 -64 -112 Q-36 -113 -13 -105 Q-1 -101 13 -105 Q45 -115 65 -112 C129 -108 141 -45 141 21 Q141 70 106 70 Q42 70 12 86 Q0 93 -14 86 Q-46 70 -106 70 Q-141 71 -141 21Z';
  save(0,16);pathShadow(d,'#471c576b',9,8);p(d,grad(-10,36,0,94,'#c7aeff','#a88ae3','#785eae'),plum,4.7);end();
  save(0,9);p(d,grad(-7,44,3,95,'#eee0fc','#d2bef7'),'#77579b',3);end();
  p(d,grad(-51,-104,38,92,'#fffcf6','#fffaf6','#fff7f2','#f4e3f9'),plum,4.9);
  save();clip(d);
  glow(-72,84,190,115,'#ffe4a59e');glow(140,-14,75,174,'#e5c4ff94');
  glow(-108,-80,70,100,'#fffffdcc');end();
  ln('M-127 -29Q-115 -102 -62 -102','#ffffff',5.5);
  ln('M18 -97Q47 -106 73 -101','#fff',3.3);
  const ox=-19-8*look+3.1*sin(t*PI/2)+8*lift,oy=-1-16*look+9*nod;
  for(let s of [-1,1]){
    save(ox+51*s,oy);
    glow(s*22,22,34,21,'#ff9ea58f');
    oval(s*22,23,21.5,10.5,'#ffadb2');
    for(let i of [-1,0,1])ln('M'+(s*22+i*8-2)+' 20l-2 6','#ffdbd3',2.78);
    const open=1-max(blink,smile);
    if(open>.01){
      save(0,-5,0,1,open);
      oval(0,0,11.8,16.9,grad(1,-14,1,18,'#2d213e','#41304c','#694565'));
      oval(-3.7,-6.8,4.5,5,'#fffcf0');oval(4.5,5,2.05,2,'#ffe4d1');end()
    }
    opacity(1-open,()=>ln('M-13 -2 Q0 '+(smile>.25?-24:14)+' 13 -2',coal,8));
    end()
  }
  save(ox,oy+9);
  if(smile>.045){
   save(0,0,0,1,.22+.78*smile);
   const moo='M-16 -3Q0 3 16 -3 Q15 19 0 19Q-15 19 -16 -3Z';
   p(moo,coal,coal,3);clip(moo);oval(2,17,11,7,'#ff9997');end()
  }else if(nod>.64){const f=blend(.64,.8,nod);oval(0,6,6.1,3.8+.55*f*sin(t*PI),coal)}
  else{ln('M-12 0C-8 15 8 15 12 0',coal,7.2)}
  end();end()
 }
 function volume(S){
  const {t,page,look,breath,nod}=S;
  const u=sin(PI*page),k=cos(page*PI),h=-5*u+breath*.36+nod*8+look*6;
  save(229+2.6*sin(t*W-.3),307+h,-.044+.025*sin(t*W)+look*.036);
  pen.scale(.67+.33*S.hold,.33+.67*S.hold);
  let context=pen;
  if(S.flight){
    const m=pen.getTransform();
    const d=S.flight;
    d.x=198+m.e*232/384;d.y=477+m.f*232/384;d.a=Math.atan2(m.b,m.a);
    pen=d.ctx;pen.clearRect(0,0,480,400);save(240,200,0,2);setup()
  }
  const cover='M-87 -49 Q-35 -49 -2 -22 Q41 -48 102 -42 L100 45 Q46 39 2 62Q-28 40 -87 41Z';
  pathShadow(cover,'#52253b92',6,8);
  p('M-82 -58Q-41 -61 0 -29 Q33 -55 98 -53L96 26L0 57L-82 29Z',grad(0,-62,0,-12,'#fff8df','#ffd28f','#df935f'),walnut,3.8);
  ln('M-77 -53Q-33 -54 -1 -26Q34 -50 94 -48','#bd7a54',1.72);
  if(u>.02){
   const x=89*k;
   const d='M1 -26 C'+(16*k-14*u)+' '+(-51-21*u)+' '+(50*k-31*u)+' '+(-57-13*u)+' '+x+' '+(-54-11*u)+' Q'+(x*.7+12*u)+' '+(-27-15*u)+' '+(x+6)+' 3L0 32Z';
   p(d,grad(0,-28,x,-45,'#ffd991','#fffbe7','#fff2c7'),'#ab6e50',2.1);
  }
  p(cover,grad(-42,-39,20,61,'#304d87','#253868','#28316b','#1b2150'),coal,4.4);
  p('M-81 -43 Q-38 -43 -8 -21 L-7 50 Q-37 33 -81 34Z',null,'#f4c985',1.6);
  p('M8 -19 Q44 -40 95 -35 L94 38 Q51 32 9 52Z',null,'#f7cd8b',1.7);
  ln('M0 -21 Q-2 14 2 60','#101836',11);ln('M-1 -21L1 58','#696497',6);
  ln('M-4 -14L3 -14M-4 -9L3 -9M-2 46L5 46M-2 50L5 50','#f4be72',1.8);
  save(-45,-2,-.37);
  p('M5 -20 A20 20 0 1 0 19 9Q-6 10 5 -20Z',grad(1,-23,10,19,'#fff4c2','#f4ad52'));
  spark(13,-9,6,'#ffe9a4');end();
  spark(52,0,9,'#ffde8d');spark(67,-11,3.8,cream);
  for(const [x,y,r] of [[-72,-31,2],[-61,-22,1.5],[-68,14,2.4],[-31,27,1.8],[-17,3,1.9],[27,-19,1.55],[31,8,2.1],[73,22,1.7],[64,14,1.45],[82,-27,1.54]])oval(x,y,r,r,'#ffe4a3');
  if(S.image){
   save();clip('M8 -19 Q44 -40 95 -35 L94 38 Q51 32 9 52Z');
   pen.drawImage(S.image,7,-42,89,99);end();
  }
  save(25,49,-S.a*.76+.15*sin(W*t-.6));
  p('M-5 -2L5 -5L6 25L0 19L-5 27Z','#f1a64a','#8e493d',1.65);end();
  if(S.flight){
   end();pen=context;
   if(!S.flight.front && S.flight.grip===1){end();return}
   if(S.flight.front && !S.flight.grip){end();return}
   pen.globalAlpha*=S.flight.front?S.flight.grip:1-S.flight.grip;
  }
  for(let side of [-1,1]){
    const reach=S.flight?S.flight.reach:0;
    if(reach>0.001 && side<0){save(-87,-2);pen.scale(reach,reach);p("M-39 9 Q-5 -19 6 1 Q15 22 -27 30Z", "#f7e6f4",plum,3.8);end()}
    save((side<0?-87:100)+side*reach*35,(side<0?-2:3-6*u)+reach*16,side*(.26+reach*.4));
    oval(-side*4,2,20,24,'#17163560');
    const hand='M-19 -3C-18 -21 -7 -28 6 -23C23 -18 25 6 13 19C-2 33 -21 16 -19 -3Z';
    p(hand,grad(2,-23,-5,20,'#fff9ee','#fff6f1','#f3d9f5'),plum,4.1);
    ln('M-10 -10Q-3 -21 5 -17','#fff',3.5);
    end()
  }end()
 }
 function paint(t,mode){
  // The airborne reader extends above the seated sprite. Keep that area
  // transparent and anchored to the chair, then release it on landing.
  const top=mode.jump>0?Math.ceil(400*U):0;
  if(canvas.height!==canvas.width+top)canvas.height=canvas.width+top;
  const S=state(t);pen=c;setup();pen.clearRect(0,0,canvas.width,canvas.height);
  save(0,top,0,U);
  S.nod=mode.sleep;
  S.blink=max(mode.sleep,S.t>7.4&&S.t<10?0:S.blink);
  S.smile=mode.sleep?0:max(mode.smile,S.smile);
  S.look=max(S.look,mode.look)*(1-mode.sleep);
  S.flight=mode.flight;S.image=mode.image;S.hold=mode.hold;
  const tx=mid+R*S.a;
  if(!mode.flight?.front){glow(mid+22*S.a,ground,262,25,'#0e071ea9');
  glow(tx,ground,107,9,'#08051ad6');}
  save(tx,cy,S.a);pen.translate(-mid,-cy);
  if(!mode.flight?.front)fixed();
  save(-45*mode.jump,-340*mode.jump+(mode.settle||0),-.065*mode.jump);
  if(!mode.flight?.front){glow(204,389,103,30,'#4018344a');
  sock(S.legs[0],0);sock(S.legs[1],1);
  blanket(S);face(S);elbow();}volume(S);end();
  end();end()
 }
 return {paint};
}
root.Rocker={create,state,duration:T,R,mid,ground,point:seatedPoint}
})(globalThis);
