'use strict';
// Android supplies WebView-local pixels. Use the viewport's CSS coordinates.
function readerBlank(px,py){
 const x=px/devicePixelRatio,y=py/devicePixelRatio;
 const el=document.elementFromPoint(x,y);
 if(!el||!getSelection().isCollapsed||!document.querySelector('main[data-ready=true]'))return false;
 if(el.closest('a,button,input,textarea,select,summary,img,video,canvas,svg,table,pre,code,hr,.diagram,.katex,.tag,[data-note],[contenteditable]'))return false;
 if(!document.caretRangeFromPoint)return false;
 const caret=document.caretRangeFromPoint(x,y);
 if(!caret)return false;
 const node=caret.startContainer,offset=caret.startOffset;
 if(node.nodeType===Node.TEXT_NODE){
  caret.setStart(node,Math.max(0,offset-2));
  caret.setEnd(node,Math.min(node.length,offset+2));
  for(const r of caret.getClientRects()){
   if(x>=r.left-3&&x<=r.right+3&&y>=r.top-2&&y<=r.bottom+2)return false;
  }
 }else if(el.textContent.trim())return false;
 return true;
}
function lib(name) {
 return new Promise((ok,fail)=>{const s=document.createElement('script');s.src=name+'.min.js';s.onload=ok;s.onerror=fail;document.head.appendChild(s)});
}
// Override only a bare timeline header, after leading comments. Keep source intact.
function mobileDiagram(code){
 return code.replace(/^((?:\s*%%[^\n]*\n)*\s*)timeline(?=[ \t]*(?:%%[^\n]*)?\r?(?:\n|$))/i,'$1timeline TD');
}
// Obsidian supplies these component variables even when the theme only specifies --color-accent.
function setAccent(hex){
 const parts=hex.slice(1).match(hex.length===4?/./g:/../g).map(v=>parseInt(v.length===1?v+v:v,16));
 const [r,g,b]=parts.map(v=>v/255),max=Math.max(r,g,b),min=Math.min(r,g,b);
 const d=max-min,l=(max+min)/2;
 const h=!d?0:((max===r?(g-b)/d:max===g?(b-r)/d+2:(r-g)/d+4)*60+360)%360;
 const s=d?d/(1-Math.abs(2*l-1)):0;
 for(const [key,value] of Object.entries({'accent-h':h,'accent-s':s*100+'%','accent-l':l*100+'%','accent-rgb':parts.join(','),'text-on-accent':'white','text-on-accent-inverted':'black'}))
  document.documentElement.style.setProperty('--'+key,value);
}
// Accept both comma-separated channels and resolved CSS colors such as hsl(...) and #rrggbb.
function calloutColors(main){
 const normalized=new Map(),ctx=document.createElement('canvas').getContext('2d');
 if(!ctx)return;
 const changes=[];
 for(const box of main.querySelectorAll('.callout')){
  const style=getComputedStyle(box);
  const value=(style.getPropertyValue('--callout-color')||style.getPropertyValue('--default-tone')).trim();
  if(!value||/^\d+\s*,/.test(value))continue;
  if(!normalized.has(value)){
   if(!CSS.supports('color',value))continue;
   ctx.fillStyle=value;
   const hex=ctx.fillStyle;
   if(/^#[a-f0-9]{6}$/i.test(hex))normalized.set(value,hex.slice(1).match(/../g).map(x=>parseInt(x,16)).join(','));
  }
  if(normalized.has(value))changes.push([box,normalized.get(value)]);
 }
 for(const [box,channels] of changes)box.style.setProperty('--tone-rgb',channels);
}
// Classify once, on the detached Mermaid 13 SVG. Only CSS paints change when
// exporting, so switching palettes cannot move nodes or rerun layout.
function diagramRoles(svg){
 const series=['violet','mint','amber','rose','blue'];
 const mark=(el,tone)=>{if(tone)el.dataset.tone=tone};
 function semantic(el){
  const text=el.textContent.trim();
  if(/^(yes|true|ok|done|success|completed?|passed|是|通过|成功|执行|完成|已完成|确认)$/i.test(text))return 'mint';
  if(/^(no|false|failed|failure|error|rejected|retry|否|失败|返回|拒绝|错误|驳回|重试)$/i.test(text))return 'rose';
  if(/^(pending|waiting|queued|待处理|等待|判断|待办|待确认)$/i.test(text))return 'amber';
 }
 const type=svg.classList;
 if(type.contains('mermaid-flowchart')||type.contains('mermaid-state')){
  const labels=new Map(),targets=new Map(),nodes=new Map();
  for(const label of svg.querySelectorAll('.edgeLabel')){
   const tone=semantic(label);
   if(tone){labels.set(label.dataset.id,tone);mark(label,tone)}
  }
  for(const link of svg.querySelectorAll('.flowchart-link,.transition')){
   const tone=labels.get(link.dataset.id);
   if(!tone)continue;
   mark(link,tone);
   const target=(link.dataset.ast||'').split('>')[1];
   if(target)targets.set(target,targets.has(target)?null:tone);
  }
  for(const node of svg.querySelectorAll('g.node')){
   const tone=semantic(node)||(node.querySelector('polygon[points]')?'amber':targets.get(node.dataset.id));
   mark(node,tone);nodes.set(node.dataset.id,tone);
  }
  for(const link of svg.querySelectorAll('.transition')){
   const [source,target]=(link.dataset.ast||'').slice(2).split('>');
   if(nodes.get(source)==='rose'||nodes.get(target)==='rose')mark(link,'rose');
   else if(nodes.get(target)==='mint')mark(link,'mint');
  }
 }else if(type.contains('mermaid-sequence')||type.contains('mermaid-class')){
  const actors=new Map();
  svg.querySelectorAll('g.participant,g.node').forEach((node,i)=>{
   const tone=series[i%series.length];mark(node,tone);actors.set(node.dataset.id,tone);
  });
  for(const msg of svg.querySelectorAll('g.message'))mark(msg,actors.get((msg.dataset.ast||'').slice(2).split('>')[0]));
 }else if(type.contains('mermaid-gantt')||type.contains('mermaid-mindmap')){
  if(type.contains('mermaid-gantt'))spaceDateLabels(svg);
  for(const item of svg.querySelectorAll('.task,.sectionTitle,.mindmap-node,.edge')){
   const match=/\b(section-(?:edge-)?|task|sectionTitle)(\d+)\b/.exec(item.getAttribute('class'));
   if(match)mark(item,series[(Number(match[2])+(match[1].startsWith('section-')?1:0))%series.length]);
  }
 }
}
// Keep the time scale and grid intact. Thin only colliding date labels,
// reserving room for both endpoints. No live DOM measurements.
function spaceDateLabels(svg){
 const ticks=Array.from(svg.querySelectorAll('.tick text'));
 if(ticks.length<2||ticks.some(el=>!el.hasAttribute('x')||el.children.length))return;
 const ctx=document.createElement('canvas').getContext('2d');
 if(!ctx)return;
 ctx.font='15px sans-serif';
 const label=t=>({el:t,x:Number(t.getAttribute('x')),half:ctx.measureText(t.textContent).width/2+6});
 const first=label(ticks[0]),last=label(ticks[ticks.length-1]);
 const width=svg.viewBox.baseVal.width;
 if(!width||first.x+first.half>=last.x-last.half)return;
 let right=first.x+first.half;
 const limit=Math.min(last.x,width-last.half)-last.half;
 if(last.x+last.half>width)last.el.setAttribute('x',width-last.half);
 for(let i=1;i+1<ticks.length;i++){
  const tick=label(ticks[i]);
  if(tick.x-tick.half<right||tick.x+tick.half>limit)tick.el.setAttribute('display','none');
  else right=tick.x+tick.half;
 }
 for(const tick of ticks)tick.setAttribute('font-size','15');
}
let chartStyle;
function loadChartStyle(){
 if(!chartStyle)chartStyle=new Promise(resolve=>{
  const link=document.createElement('link');
  link.rel='stylesheet';link.href='diagrams.css';
  link.onload=link.onerror=resolve;document.head.appendChild(link);
 });
 return chartStyle;
}
// Mermaid 13 provides text wrapping, section bounds and stable IDs. Restyle only
// the recognized TD structure, keeping the original SVG for other versions.
function layoutTimeline(graph,dark){
 const nodes=Array.from(graph.querySelectorAll('g.timeline-node'));
 if(!nodes.length||graph.querySelector('.internal-link'))return;
 const rows=[],events=new Map(),ns=graph.namespaceURI;
 const make=(tag,attrs,parent)=>{
  const el=document.createElementNS(ns,tag);
  for(const [name,value] of Object.entries(attrs))el.setAttribute(name,value);
  parent.appendChild(el);return el;
 };
 for(const node of nodes){
  const id=node.dataset.id||'',match=/^(sec|per|ev):(\d+)(?:\.(\d+))?$/.exec(id);
  const line=node.querySelector('line'),text=node.querySelector('text');
  if(!match||!text||!line||!line.hasAttribute('y1'))return;
  const lines=Array.from(text.querySelectorAll('tspan'),s=>s.textContent);
  if(!lines.length)lines.push(text.textContent);
  const item={id,lines,num:match[2],section:match[1]==='sec',y:+line.getAttribute('y1')};
  if(match[1]==='ev'){
   if(!events.has(item.num))events.set(item.num,[]);
   events.get(item.num).push(item);
  }else rows.push(item);
 }
 if(!rows.length)return;
 rows.sort((a,b)=>a.y-b.y);
 const title=graph.querySelector('.timeline-title');
 const svg=graph.cloneNode(false);
 for(const label of graph.querySelectorAll('title,desc'))svg.appendChild(label.cloneNode(true));
 const hasSections=rows.some(r=>r.section);
 const shades=['#6998c9','#d6ae86','#76cf94','#b58ecd','#d97e89','#62b9b1'];
 const rule='var(--mm-rule)';
 let y=0,group=-1;
 const label=(parent,lines,x,cy,weight,color)=>{
  const text=make('text',{x,'text-anchor':'middle','font-weight':weight,'font-size':21,fill:color},parent);
  lines.forEach((value,i)=>make('tspan',{x,y:cy+7+(i-(lines.length-1)/2)*29},text).textContent=value);
 };
 if(title){
  const names=Array.from(title.querySelectorAll('tspan'),n=>n.textContent);
  if(!names.length)names.push(title.textContent);
  const ctx=document.createElement('canvas').getContext('2d');
  ctx.font='700 21px sans-serif';
  const lines=[];
  for(const name of names){
   let part='';
   for(const ch of name){
    if(ctx.measureText(part+ch).width>558){lines.push(part);part='';}
    part+=ch;
   }
   lines.push(part);
  }
  const header=make('g',{class:'timeline-title'},svg);
  label(header,lines,303,18+(lines.length-1)*14.5,700,'var(--mm-ink)');
  y=56+(lines.length-1)*29;
 }
 const axis=make('line',{x1:243,x2:243,y1:y,y2:y,stroke:'var(--mm-edge)','stroke-width':1.3},svg);
 const box=(item,x,top,width,height,base,faint)=>{
  const g=make('g',{class:'timeline-node','data-id':item.id},svg);
  make('rect',{x,y:top,width,height,rx:5,fill:base,'fill-opacity':faint?(dark ? .28 : .16):1},g);
  label(g,item.lines,x+width/2,top+height/2,item.section?700:400,faint?'var(--mm-ink)':base==='#5c5c5c'?'#fff':'#231930');
 };
 for(const row of rows){
  if(row.section||!hasSections)group++;
  const base=group<0?'#5c5c5c':shades[group%shades.length];
  if(row.section){
   const h=22+29*row.lines.length;
   box(row,8,y,590,h,base,false);y+=h+17;continue;
  }
  const children=events.get(row.num)||[];
  events.delete(row.num);
  const height=Math.max(55,22+29*row.lines.length);
  const mid=y+height/2;
  let next=y;
  const path=['M215 '+mid+' H262'];
  for(const [i,event] of children.entries()){
   const h=Math.max(52,22+29*event.lines.length);
   const center=i?next+h/2:Math.max(mid,y+h/2);
   path.push('M262 '+mid+' V'+center+' H282');
   box(event,282,center-h/2,316,h,base,true);
   next=center+h/2+11;
  }
  make('path',{d:path.join(' '),fill:'none',stroke:rule,'stroke-width':1.15},svg);
  make('circle',{cx:243,cy:mid,r:5.2,fill:base,stroke:'var(--mm-bg)','stroke-width':2},svg);
  box(row,8,y,207,height,base,false);
  y=Math.max(y+height,next-11)+28;
 }
 if(events.size)return;
 axis.setAttribute('y2',y-14);
 graph.replaceChildren(...Array.from(svg.childNodes));
 graph.setAttribute('viewBox','0 0 606 '+(y-12));
 graph.style.maxWidth='606px';
}
let pendingPhotos=null;
async function displayNote(base,theme){
 pendingPhotos=new Map();
 const src=new TextDecoder().decode(Uint8Array.from(atob(base),c=>c.charCodeAt(0)));
 const main=document.querySelector('main');
 for(const k of ['paper','panel','accent','ink'])document.body.style.setProperty('--'+k,theme[k]);
 setAccent(theme.accent);
 const shell=document.getElementById('shell-theme');
 shell.media=theme.shell?'all':'not all';
 if(theme.shell&&!shell.sheet)await new Promise(resolve=>{shell.onload=shell.onerror=resolve;setTimeout(resolve,800)});
 document.body.style.fontSize=theme.font+'px';
 const decode=value=>new TextDecoder().decode(Uint8Array.from(atob(value),c=>c.charCodeAt(0)));
 document.body.className='is-mobile is-phone mod-android is-android '+(theme.follow?'follow ':'')+(theme.dark?'theme-dark':'theme-light');
 if(theme.classes)for(const token of theme.classes.split(' '))if(/^[a-zA-Z_][\w-]*$/.test(token))document.body.classList.add(token);
 document.getElementById('vault-theme').textContent=theme.css?decode(theme.css):'';
 const family=new Map([['0','serif'],['1','sans-serif'],['2','monospace'],['3','cursive'],['round','KukuRound,sans-serif'],['local','KukuLocal,sans-serif']]).get(theme.face);
 for(const prop of ['font-family','--font-text']){
  if(family)main.style.setProperty(prop,family,'important');
  else main.style.removeProperty(prop);
 }
 main.textContent=src;
 const md=window.markdownit({html:false,breaks:true,linkify:false,typographer:false});
 const names=theme.names?JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(theme.names),c=>c.charCodeAt(0)))):[];
 function keyOf(path){
  try{return decodeURIComponent(path.trim().split(/[?#]/)[0]).replace(/\\/g,'/')}catch(e){return path}
 }
 function image(path,alt){
  const key=keyOf(path),index=names.findIndex(n=>keyOf(n)===key);
  if(index<0)return '<small>未加载图片</small>';
  const size=/^(\d+)(?:x\d+)?$/.exec((alt||'').trim());
  const width=size?' width="'+Math.min(+size[1],4096)+'"':'';
  return '<img class="attachment" data-img="'+index+'" alt="'+md.utils.escapeHtml(key.split('/').pop())+'"'+width+'>';
 }
 md.renderer.rules.image=(tokens,i)=>image(tokens[i].attrGet('src')||'',tokens[i].content);

 md.renderer.rules.link_open=(tokens,i)=>{
  const href=tokens[i].attrGet('href')||'';
  if(!href||/^(?:[a-z]+:|\/\/|#)/i.test(href))return '<a class="external-link">';
  try{return '<a href="https://note.invalid/'+encodeURIComponent(decodeURIComponent(href.split('#')[0]))+'">'}catch(e){return '<a>'}
 };
 const escape=md.utils.escapeHtml;
 md.inline.ruler.before('escape','obsidian',(state,silent)=>{
  const at=state.pos;
  if(!'[=!%$'.includes(state.src[at]))return false;
  if(state.src.startsWith('![',at)&&!state.src.startsWith('![[',at)){
   const img=/^!\[([^\]\n]*)\]\(((?:[^()\n]|\([^()\n]*\))+)\)/.exec(state.src.slice(at));
   if(img){
    const path=img[2].trim().replace(/\s+["'][^"']*["']\s*$/,'').replace(/^<|>$/g,'');
    if(!silent)state.push('html_inline','',0).content=image(path,img[1].split('|').pop());
    state.pos+=img[0].length;return true;
   }
  }
  const m=/^(?:!?\[\[([^\]\n]+)\]\]|==([^\n]+?)==|%%([\s\S]*?)%%|(\$\$[\s\S]+?\$\$|\$[^$\n]+?\$))/.exec(state.src.slice(at));
  if(!m)return false;
  if(!silent){
   let html='';
   if(m[1]){
    const [dest,alias]=m[1].split('|'),path=dest.split('#')[0];
    if(m[0].startsWith('!')&&/\.(?:png|jpe?g|gif|webp|bmp|heic)$/i.test(path))html=image(path,alias);
    else if(!/^!.*\.(?:png|jpe?g|gif|webp|bmp|heic)$/i.test('!'+path))
     html='<a href="https://note.invalid/'+encodeURIComponent(path)+'">'+escape(alias||dest)+'</a>';
   }else if(m[2])html='<mark>'+escape(m[2])+'</mark>';
   else if(m[4])html=escape(m[4]);
   state.push('html_inline','',0).content=html;
  }
  state.pos+=m[0].length;return true;
 });
 // Decorate tags in prose only, leaving code, URLs and link labels untouched.
 const textRule=md.renderer.rules.text;
 md.renderer.rules.text=(tokens,i,...args)=>{
  const text=textRule(tokens,i,...args);
  if(!text.includes('#'))return text;
  return text.replace(/(^|\s)(#[\p{L}\p{M}\p{N}_/-]+)/gu,(m,space,tag)=>/^#\d+$/.test(tag)?m:space+'<span class="tag">'+tag+'</span>');
 };
 main.innerHTML=md.render(src);
 const title=theme.title?decode(theme.title):'';
 let first=main.firstElementChild;
 // An image-only lead can precede the same H1 as the note title.
 let lead=first;
 while(lead&&lead.tagName==='P'&&lead.querySelector('img.attachment')&&!lead.textContent.trim())lead=lead.nextElementSibling;
 if(title&&lead&&lead!==first&&lead.tagName==='H1'&&lead.textContent.trim()===title.trim()){
  main.prepend(lead);first=lead;
 }
 if(first&&first.tagName==='H1'&&!first.textContent.trim()&&title)first.textContent=title;
 if(title&&(!first||first.tagName!=='H1'||first.textContent.trim()!==title.trim())){
  const h=document.createElement('h1');h.className='inline-title';h.textContent=title;main.prepend(h);
 }
 for(const t of main.querySelectorAll('table')){
  const w=document.createElement('div');w.className='wide table-wrapper';t.replaceWith(w);w.appendChild(t);
 }
 for(const p of main.querySelectorAll('blockquote > p:first-child')){
  const node=p.firstChild;
  if(!node||node.nodeType!==3)continue;
  const m=/^\[!([^\]]*)\]([+-]?)\s*(.*)/.exec(node.data);
  if(!m)continue;
  const box=p.parentElement,[raw,meta]=m[1].split('|',2);
  const kind=raw.trim().toLowerCase()||'note';
  const note=!/^(abstract|summary|tldr|info|todo|tip|hint|important|success|check|done|question|help|faq|warning|caution|attention|failure|fail|missing|danger|error|bug|example|quote|cite)$/.test(kind);
  const head=document.createElement(m[2]?'summary':'strong');
  const heading=document.createElement('span');
  if(m[3])heading.textContent=m[3];
  node.remove();
  while(p.firstChild&&p.firstChild.nodeName!=='BR')heading.appendChild(p.firstChild);
  if(!heading.textContent.trim())heading.textContent=note&&kind!=='note'&&kind!=='default'?raw.trim():kind.charAt(0).toUpperCase()+kind.slice(1);
  if(p.firstChild?.nodeName==='BR')p.firstChild.remove();
  const panel=document.createElement(m[2]?'details':'aside');
  panel.className='callout';
  if(m[2]==='+')panel.open=true;
  panel.dataset.callout=kind;
  if(note)panel.classList.add('note-style');
  panel.dataset.calloutMetadata=meta||'';
  panel.dataset.calloutFold=m[2];
  if(m[2])panel.classList.add('is-collapsible');
  const tones={tip:'22,160,133',success:'25,135,84',warning:'202,130,16',danger:'223,71,89',bug:'223,71,89',example:'148,98,218',quote:'137,146,156'};
  const fallback=Object.hasOwnProperty.call(tones,kind)?tones[kind]:note?'var(--callout-default,var(--note-tone,var(--accent-rgb)))':'72,129,218';
  const token=/^[a-z0-9-]+$/.test(kind)?'var(--callout-'+kind+','+fallback+')':fallback;
  panel.style.setProperty('--default-tone',token);
  head.className='callout-title';
  const inner=heading;inner.className='callout-title-inner';
  const icon=document.createElement('span');icon.className='callout-icon';icon.setAttribute('aria-hidden','true');
  const shape=note?'M3 21l1-5L17 3Q19 1 21 3L22 4Q23 6 21 8L8 20Z M15 5l5 5':'M12 7v6 M12 17v.2 M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0';
  icon.innerHTML='<svg width="1.23em" height="1.23em" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="'+shape+'"/></svg>';
  head.textContent='';head.append(icon,inner);
  const content=document.createElement('div');content.className='callout-content';
  content.append(...Array.from(box.childNodes));panel.append(head,content);box.replaceWith(panel);
 }
 // Some vaults theme headings but rely on Obsidian's built-in note palette.
 main.style.removeProperty('--note-tone');
 if(theme.follow){
  const h=main.querySelector('h1,h2');
  const tone=h&&getComputedStyle(h).backgroundColor.match(/^rgb\((\d+),\s*(\d+),\s*(\d+)\)$/);
  if(tone){
   const rgb=tone.slice(1).map(Number);
   if(Math.max(...rgb)-Math.min(...rgb)>16)main.style.setProperty('--note-tone',rgb.join(','));
  }
 }
 calloutColors(main);
 for(const link of main.querySelectorAll('a[href]'))link.classList.add('internal-link');
 for(const li of main.querySelectorAll('li')){
  const t=li.firstChild;if(t&&t.nodeType===3&&/^\[[ xX]\] /.test(t.data)){
   li.className='task task-list-item';t.data=t.data.replace(/^\[([ xX])\] /,(_,x)=>x===' '?'☐  ':'☑  ');
  }
 }
 inlinePhotos(main);
 const waiting=pendingPhotos;pendingPhotos=null;
 waiting.forEach((data,i)=>attachmentReady(i,data));
 if(src.includes('$')){
  try{
   const css=document.createElement('link');css.rel='stylesheet';css.href='katex.min.css';document.head.appendChild(css);
   await lib('katex');await lib('auto-render');
   renderMathInElement(main,{trust:false,throwOnError:false,maxExpand:500,maxSize:10,delimiters:[{left:'$$',right:'$$',display:true},{left:'$',right:'$',display:false}]});
  }catch(e){/* Plain TeX remains readable. */}
 }
 const charts=Array.from(main.querySelectorAll('pre>code.language-mermaid'));
 if(charts.length){
  try{
   await Promise.all([loadChartStyle(),window.mermaid||lib('mermaid')]);
   mermaid.initialize({startOnLoad:false,securityLevel:'strict',theme:'base',themeVariables:{darkMode:!!theme.dark,background:theme.paper,primaryColor:theme.panel,primaryTextColor:theme.ink,primaryBorderColor:theme.accent,lineColor:theme.ink,textColor:theme.ink,fontFamily:'sans-serif'},maxTextSize:32000,maxEdges:350,flowchart:{htmlLabels:false},
    gantt:{useWidth:620,leftPadding:124,rightPadding:46,barHeight:32,barGap:8,fontSize:16,sectionFontSize:15},
    sequence:{width:119,actorMargin:32,diagramMarginX:12,diagramMarginY:12}});
   for(const [i,block] of charts.entries()){
    if(i>=12||block.textContent.length>32000)continue;
    try{
     const code=block.textContent;
     const safe=code.replace(/^\s*---\s*\n[\s\S]*?\n---\s*\n/,'').replace(/%%\s*\{[\s\S]*?\}%%/g,'');
     const mobile=mobileDiagram(safe);
     const vertical=/^\s*timeline\s+TD\b/im.test(mobile);
     // Screen-sized text and less empty space for the native top-down layout.
     const chart=vertical?'%%{init: {"timeline":{"padding":8,"leftMargin":16},"themeVariables":{"fontSize":"21px"}}}%%\n'+mobile:mobile;
     const {svg}=await mermaid.render('graph'+i,chart);
     const wrap=document.createElement('div');wrap.className='wide diagram';wrap.innerHTML=svg;
     const graph=wrap.querySelector('svg');
     for(const node of graph.querySelectorAll('.internal-link')){
      const name=(node.querySelector('.label')||node).textContent.trim();
      if(!name)continue;
      node.setAttribute('role','link');node.setAttribute('tabindex','0');
      node.dataset.note=name;
      const follow=()=>location.href='https://note.invalid/'+encodeURIComponent(name);
      node.addEventListener('click',follow);
      node.addEventListener('keydown',e=>{if(e.key==='Enter')follow()});
     }
     diagramRoles(graph);
     const vb=graph.viewBox.baseVal;
     if(vertical){
      try{layoutTimeline(graph,theme.dark)}catch(e){/* preserve native SVG */}
      wrap.classList.add('vertical-timeline');
      graph.style.width='100%';graph.style.height='auto';
     }else if(vb.width>0)graph.style.width=Math.min(vb.width,Math.max(main.clientWidth*1.6,360))+'px';
     const pre=block.parentElement,details=document.createElement('details');
     details.innerHTML='<summary>查看图表源码</summary>';pre.replaceWith(wrap,details);details.appendChild(pre);
    }catch(e){const error=document.getElementById('dgraph'+i);if(error)error.remove()}
   }
  }catch(e){/* Keep source on unsupported WebView versions. */}
 }
 if((theme.shell||family)&&document.fonts){
  main.getBoundingClientRect();
  await Promise.race([document.fonts.ready,new Promise(resolve=>setTimeout(resolve,600))]);
 }
 main.dataset.ready='true';
}
function attachmentReady(i,data){
 if(pendingPhotos){pendingPhotos.set(i,data);return;}
 for(const el of document.querySelectorAll('img[data-img="'+Number(i)+'"]')){
  const link=el.closest('.photo-open');
  if(data){
   if(el.hasAttribute('data-original-alt')){
    el.alt=el.dataset.originalAlt;delete el.dataset.originalAlt;
   }
   el.src='data:image/webp;base64,'+data;
   if(link){link.href='https://image.invalid/'+el.dataset.img;link.classList.remove('missing');link.setAttribute('aria-label','放大图片 '+el.alt);}
  }else if(!el.hasAttribute('src')&&!el.hasAttribute('data-original-alt')){
   el.dataset.originalAlt=el.alt;el.alt='图片不可用 · '+el.alt;
   if(link){link.removeAttribute('href');link.classList.add('missing');link.setAttribute('aria-label',el.alt);}
  }
 }
}

// Layout coordinates only. Nothing is injected into the note or saved to the vault.
// Export structured list rows without changing the reader DOM or its theme.
function exportList(list){
 if(list.querySelector('img,svg,canvas,table,pre,blockquote,.katex,.callout,details'))return null;
 const rows=[];
 function visit(group,depth){
  let n=group.tagName==='OL'?group.start:1;
  for(const li of group.children){
   if(li.tagName!=='LI')continue;
   if(li.hasAttribute('value'))n=li.value;
   let marker=group.tagName==='OL'?(n++)+'.':depth%2?'○':'•';
   const part=document.createElement('div');
   function flush(){
    if(!part.textContent.trim()){
     // Empty Markdown items still own a marker, including parents of nested lists.
     if(marker)rows.push([depth,marker,'']);
     marker='';part.replaceChildren();return;
    }
    const first=part.querySelector('p')||part;
    const t=first.firstChild;
    if(t&&t.nodeType===3)t.data=t.data.replace(/^\s*(☐|☑|\[[ xX]\])\s+/,(_,m)=>{
     marker=m==='☑'||/x/i.test(m)?'☑':'☐';return '';
    });
    rows.push([depth,marker,part.innerHTML.trim()]);
    marker='';part.replaceChildren();
   }
   for(const node of li.childNodes){
    if(node.nodeName==='OL'||node.nodeName==='UL'){flush();visit(node,depth+1);}
    else part.appendChild(node.cloneNode(true));
   }
   flush();
  }
 }
 visit(list,0);
 return rows.length?rows:null;
}
function exportBlocks(){
 const main=document.querySelector('main');
 if(main.dataset.ready!=='true'||document.fonts?.status==='loading'||[...main.querySelectorAll('img[src]')].some(i=>!i.complete))return null;
 const rows=[];
 function push(rect,name,plain=null){
  if(rect.height<=0)return;
  rows.push([rect.top+scrollY,rect.bottom+scrollY,name.trim().replace(/\s+/g,' ').slice(0,55)||'图片或分隔线',plain===null?null:plain.trim()]);
 }
 for(const el of main.children){
  if(el.tagName==='P' && el.querySelector('br') && !el.querySelector('img,svg,.katex')){
   const range=document.createRange();range.setStart(el,0);
   for(const br of el.querySelectorAll('br')){
    range.setEndBefore(br);push(range.getBoundingClientRect(),range.toString(),range.toString());range.setStartAfter(br);
   }
   range.setEnd(el,el.childNodes.length);push(range.getBoundingClientRect(),range.toString(),range.toString());
  }else{
   const kind=el.classList.contains('diagram')?'图表':el.classList.contains('table-wrapper')?'表格':el.innerText||'';
   const plain=/^(P|H[1-6])$/.test(el.tagName)&&!el.querySelector('img,svg,.katex,code,del')?el.innerText:null;
   const rect=el.getBoundingClientRect();
   if(rect.height<=0)continue;
   push(rect,kind,plain);
   // Plain quotes can reflow on the card. Capture complex embeds intact.
   if(/^H[1-6]$/.test(el.tagName)&&!el.classList.contains('inline-title')){
    rows[rows.length-1].push(Number(el.tagName[1]));
   }else if(el.tagName==='BLOCKQUOTE'&&kind.trim()&&
      !el.querySelector('*:not(p,br,strong,b,em,i,a,del,s)')){
    rows[rows.length-1].push(el.innerHTML);
   }else if(el.tagName==='PRE'&&el.firstElementChild?.tagName==='CODE'){
    // A saved card cannot scroll sideways. Give the card unescaped source
    // for native line wrapping. Original mode still uses the reader pixels.
    rows[rows.length-1].push({code:el.textContent.replace(/\n$/,'')});
   }else if(el.tagName==='HR')rows[rows.length-1].push('');
   else if(el.tagName==='OL'||el.tagName==='UL'){
    const items=exportList(el);
    if(items){
     const row=rows[rows.length-1];
     if(!kind.trim())row[2]=items.map(item=>item[1]).join(' ').slice(0,55);
     row.push(items);
    }
   }
  }
 }
 return [document.documentElement.getBoundingClientRect().width,rows];
}

// Export only: keep the original layout boxes, but remove their painted rules
// from WebView. Android paints them once in page coordinates after rasterization.
let exportLayer=null;
function restoreExportRules(token){
 if(!exportLayer||exportLayer.token!==token)return;
 for(const [el,key,value,priority] of exportLayer.saved){
  if(value)el.style.setProperty(key,value,priority);else el.style.removeProperty(key);
 }
 for(const [box,left] of exportLayer.scroll)box.scrollLeft=left;
 document.documentElement.removeAttribute('data-share');
 document.documentElement.removeAttribute('data-export');
 exportLayer=null;
}
const sharePaints=['paper','ink','panel','muted','accent','line','soft','quote'];
function prepareExportRules(token,palette=0,colors=null){
 const root=document.documentElement,paints=[];
 const supplied=palette&&colors&&sharePaints.every(k=>/^#[0-9a-f]{6}$/i.test(colors[k]));
 const reuse=supplied&&exportLayer?.token===token&&exportLayer.supplied;
 if(exportLayer&&!reuse)restoreExportRules(exportLayer.token);
 // Original mode has no palette override, but also captures the live reader.
 if(!reuse)root.setAttribute('data-export','');
 // Only change paint. Keep the same paragraph rectangles and folds as
 // exportBlocks(), including when switching back to the original layout.
 if(palette){
  root.dataset.share=palette===2?'night':'light';
  if(colors)for(const name of sharePaints){
   if(!/^#[0-9a-f]{6}$/i.test(colors[name]))continue;
   const key='--sc-'+name;
   if(!reuse)paints.push([root,key,root.style.getPropertyValue(key),root.style.getPropertyPriority(key)]);
   root.style.setProperty(key,colors[name]);
  }
 }
 // Same live editor, same measured page. Keep the fitted charts, scroll
 // positions and separator bounds, and refresh just the native paint values.
 if(reuse){
  const {width,rules,roles}=exportLayer;
  for(let i=0;i<rules.length;i++)rules[i][4]=0xff000000|parseInt(colors[roles[i]].slice(1),16);
  return [width,rules];
 }
 const shell=document.getElementById('shell-theme').media==='all';
 const rules=[],changes=[],roles=[];
 function add(el,key,left,top,width,height,color){
  if(!(width>0&&height>0))return;
  const rgba=color.match(/^rgba?\((\d+),\s*(\d+),\s*(\d+)(?:,\s*([\d.]+))?\)$/);
  if(!rgba)return;
  const alpha=rgba[4]===undefined?255:Math.round(Number(rgba[4])*255);
  if(!alpha)return;
  rules.push([left+scrollX,top+scrollY,width,height,(alpha<<24)|(rgba[1]<<16)|(rgba[2]<<8)|Number(rgba[3])]);
  roles.push(el.tagName==='HR'?'line':shell?'quote':'accent');
  changes.push([el,key,el.style.getPropertyValue(key),el.style.getPropertyPriority(key)]);
 }
 for(const el of document.querySelectorAll('main blockquote,main hr')){
  const r=el.getBoundingClientRect(),s=getComputedStyle(el);
  if(!r.height||!r.width||s.visibility==='hidden')continue;
  if(el.tagName==='BLOCKQUOTE'){
   if(shell)add(el,'background-image',r.left,r.top,3,r.height,palette===2?'rgb(191, 164, 255)':'rgb(197, 174, 255)');
   else if(s.borderLeftStyle==='solid')add(el,'border-left-color',r.left,r.top,parseFloat(s.borderLeftWidth),r.height,s.borderLeftColor);
  }else if(shell)add(el,'background-color',r.left,r.top,r.width,r.height,s.backgroundColor);
  else if(s.borderTopStyle==='solid')add(el,'border-top-color',r.left,r.top,r.width,parseFloat(s.borderTopWidth),s.borderTopColor);
 }
 // Scale only the child, leaving the measured outer box and all following
 // block coordinates unchanged. Restore any horizontal reader position.
 const scroll=[],fits=[];
 if(palette)for(const box of document.querySelectorAll('main .table-wrapper,main .diagram')){
  const child=box.firstElementChild,w=box.clientWidth;
  if(!child||!w||box.scrollWidth<=w)continue;
  const width=child.getBoundingClientRect().width;
  if(width>w)fits.push([box,child,(w-1)/width,box.scrollLeft]);
 }
 const width=root.getBoundingClientRect().width;
 exportLayer={token,saved:changes,scroll,width,rules,roles,supplied};
 for(const [el,key] of changes)el.style.setProperty(key,key==='background-image'?'none':'transparent','important');
 changes.push(...paints);
 for(const [box,el,factor,left] of fits){
  scroll.push([box,left]);box.scrollLeft=0;
  for(const [key,value] of [['transform-origin','left center'],['transform','scale('+factor+')']]){
   changes.push([el,key,el.style.getPropertyValue(key),el.style.getPropertyPriority(key)]);
   el.style.setProperty(key,value,'important');
  }
 }
 return [width,rules];
}

// Keep media anchored to the paragraph where it occurs. Never move an image
// across a caption, heading, list, callout, or other intervening content.
function inlinePhotos(main){
 const standalone=p=>p&&p.tagName==='P'&&p.querySelector('img.attachment')&&
  [...p.childNodes].every(n=>n.nodeType===3?!n.textContent.trim():n.matches('br,img.attachment'));
 for(const p of [...main.children]){
  if(!p.isConnected||!standalone(p))continue;
  const group=document.createElement('div'),track=document.createElement('div');
  group.className='photo-group';track.className='photo-track';group.append(track);
  p.before(group);
  while(standalone(group.nextElementSibling)){
   const row=group.nextElementSibling;
   for(const img of row.querySelectorAll('img.attachment')){
    const slide=document.createElement('div');
    slide.className='photo-slide';slide.append(img);track.append(slide);
   }
   row.remove();
  }
  const n=track.children.length;
  if(n<2)continue;
  const badge=document.createElement('span'),dots=document.createElement('div');
  badge.className='photo-counter';dots.className='photo-dots';group.append(badge,dots);
  for(let i=0;i<n;i++){
   const dot=document.createElement('button');dot.type='button';
   dot.setAttribute('aria-label','第 '+(i+1)+' 张');
   dot.onclick=()=>track.scrollTo({left:i*track.clientWidth,behavior:'smooth'});
   dots.append(dot);
  }
  let current=-1;
  function show(i){
   if(current===i)return;
   current=i;badge.textContent=(i+1)+' / '+n;
   const start=Math.min(Math.max(0,i-3),Math.max(0,n-7));
   [...dots.children].forEach((el,k)=>{el.hidden=k<start||k>=start+7;el.setAttribute('aria-current',String(i===k))});
  }
  show(0);
  track.addEventListener('scroll',()=>show(Math.max(0,Math.min(n-1,Math.round(track.scrollLeft/(track.clientWidth||1))))),{passive:true});
 }
 // Give every unlinked image the same zoom target, even inside prose,
 // lists and callouts. Preserve author-supplied links and image widths.
 for(const img of main.querySelectorAll('img.attachment')){
  if(img.closest('a'))continue;
  const link=document.createElement('a');
  link.className='photo-open';
  img.replaceWith(link);link.append(img);
 }
}
