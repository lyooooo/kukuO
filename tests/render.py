from playwright.sync_api import sync_playwright
from pathlib import Path
import base64,json
src="""# 图表
|名称|数值|
|---|---:|
|笔记|42|

![[图 片.png|180]]\n\n![test](./a%20b.jpg)\n\n[[日记|今天]] ==高亮== **粗体** ~~删除~~ <script>alert(1)</script>

> [!note]+ 说明
> 阅读

- [x] 任务

$E=mc^2$

```mermaid
flowchart LR
 A[笔记] --> B[回顾]
 class A,B internal-link;
```

```mermaid
sequenceDiagram
 Alice->>Bob: Hello
```
"""
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path='/usr/bin/chromium',args=['--disable-gpu'])
 p=b.new_page(viewport={'width':360,'height':760})
 p.on('console',lambda msg:print(msg.type,msg.text[:220]))
 p.on('pageerror',lambda e:print(e))
 import http.server,threading
 server=http.server.ThreadingHTTPServer(('127.0.0.1',0),http.server.SimpleHTTPRequestHandler)
 threading.Thread(target=server.serve_forever,daemon=True).start()
 p.goto('http://127.0.0.1:%s/assets/reader.html'%server.server_port)
 p.evaluate("arg=>displayNote(arg[0],{names:arg[1],paper:'#fff',ink:'#222',panel:'#eee',accent:'#f34',font:17})",[base64.b64encode(src.encode()).decode(),base64.b64encode(json.dumps(["图 片.png","./a%20b.jpg"]).encode()).decode()])
 p.evaluate("data=>{attachmentReady(0,data);attachmentReady(1,data)}",base64.b64encode(Path("assets/cover/pet1.png").read_bytes()).decode())
 p.wait_for_function("Array.from(document.querySelectorAll('img')).every(e=>e.naturalWidth>0)")
 width,blocks=p.evaluate("exportBlocks()")
 assert width>0 and all(0<=a<b for a,b,name,plain,*extra in blocks),blocks
 assert [r[2] for r in blocks].count("图表")>=2 and "表格" in [r[2] for r in blocks],blocks
 print("export",blocks)
 print(p.locator('main').inner_text()[:250])
 for k,n in [('details.callout[open]',1),('img.attachment',2),('.diagram [data-note]',2),('table td',2),('.diagram svg',2),('mark',1),('.task',1),('.katex',1),('main script',0),('a[href^="https://note.invalid"]',1)]:
  print(k,p.locator(k).count())
  assert p.locator(k).count()==n
 sample="""# 体重管理
## 2026-06-03

> [!note] 芙蓉蛋
> 姓名: 芙蓉蛋
> 体重: 10 kg
> RER: 394 kcal
> 目标: 减肥
> 目标摄入: 314 kcal

> [!note] 鲤鱼
> 姓名: 鲤鱼
> 体重: 3.63 kg
> RER: 184 kcal
> 目标: 增肥
> 目标摄入: 331 kcal"""
 def enc(x):return base64.b64encode(x.encode()).decode()
 def preview(text,css='',dark=False):
  p.evaluate("args=>displayNote(...args)",[enc(text),dict(paper='#fff',ink='#171717',panel='#eee',accent='#916b9f',font=16,title=enc('体重管理'),css=enc(css),dark=dark)])
  assert p.locator('h1').count()==1
 def color(selector,prop):return p.locator(selector).first.evaluate('(el,prop)=>getComputedStyle(el)[prop]',prop)
 preview(sample,'.theme-light{--h1-color:#771177}.markdown-preview-view h2{background-color:#aa88bb}.callout[data-callout="note"]{--callout-color:120,60,130}')
 assert color('h1','color')=='rgb(119, 17, 119)'
 assert color('h2','backgroundColor')=='rgb(170, 136, 187)'
 assert color('.callout-title','color')=='rgb(120, 60, 130)'
 preview('## 今日','.theme-dark .inline-title{color:#fafafa}',dark=True)
 assert color('h1','color')=='rgb(250, 250, 250)'
 p.evaluate("args=>displayNote(...args)",[enc("# 另一节\n\n正文一\n正文二"),dict(paper='#fff',ink='#171717',panel='#eee',accent='#916b9f',font=16,title=enc('体重管理'))])
 assert p.locator('h1').all_text_contents()==['体重管理','另一节']
 print("segments",p.evaluate("exportBlocks()"))
 assert [row[3] for row in p.evaluate("exportBlocks()")[1]]==['体重管理','另一节','正文一','正文二']
 exported=p.evaluate("exportBlocks()")[1]
 assert len(exported[0])==4 and exported[1][4]==1
 outline="## 早晨\n\n正文\n\n### 地点\n\n> ### 引用标题\n\n```md\n## 示例代码\n```\n\n###### 夜晚\n\n结束"
 p.evaluate("args=>displayNote(...args)",[enc(outline),dict(paper='#fff',ink='#171717',panel='#eee',accent='#916b9f',font=16)])
 assert [r[4] for r in p.evaluate("exportBlocks()")[1] if len(r)>4 and isinstance(r[4],int)]==[2,3,6]
 print('PASS: exported heading levels exclude the inline title, nested quotes and sample code')
 def render_mobile(text,css=''):
  p.evaluate("args=>displayNote(...args)",[enc(text),dict(paper='#fff',ink='#171717',panel='#eee',accent='#916b9f',font=16,follow=True,css=enc(css))])
 vault_css='''h1{background:var(--accent) padding-box}h2{background:#ac88ba}
 strong:not(.callout-title),a.internal-link,.tag{color:var(--accent)}
 th{border-top:2px solid}tbody tr:last-child td{border-bottom:2px solid}
 td:not(:last-child){border-right:1px solid}td:last-child{border-right:none}'''
 render_mobile(sample,vault_css)
 assert p.locator('.callout-icon svg').count()==2
 assert color('h1','backgroundColor')=='rgb(145, 107, 159)'
 print('PASS: theme selectors, inline title, duplicate suppression and vault callouts')
 print('accent',color('h1','backgroundColor'),color('h2','backgroundColor'),color('.callout','backgroundColor'),color('.callout-title','color'))
 assert color('h2','backgroundColor') not in ['rgba(0, 0, 0, 0)',color('h1','backgroundColor')]
 assert color('h1','backgroundClip')=='padding-box'
 assert color('.callout-title','color')=='rgb(145, 107, 159)'
 assert color('.callout','backgroundColor')=='rgba(145, 107, 159, 0.11)'
 p.locator('body').screenshot(path='/tmp/vault8.png')
 render_mobile("""# 阅读样式
## 今日记录
### 训练与饮食
**本周目标**  [[训练计划]]  #日常

> [!tip] 小提示
> 每周记录一次变化。

| 日期 | 体重 | 备注 |
|---|---:|---|
| 06-01 | 10 kg | 记录 |
| 06-03 | 9.9 kg | 复查 |
| 06-05 | 9.8 kg | 观察 |""",vault_css)
 for key in ['strong','.internal-link','.tag','.callout-title']:
  print(key,color(key,'color'))
  assert color(key,'color')!='rgb(23, 23, 23)'
 assert color('th','borderTopWidth')=='2px'
 assert color('tbody tr:last-child td','borderBottomWidth')=='2px'
 assert color('td','borderRightWidth')=='1px'
 assert color('td:last-child','borderRightWidth')=='0px'
 p.locator('body').screenshot(path='/tmp/components8.png')
 p.evaluate("args=>displayNote(...args)",[enc(sample),dict(paper="#fff",ink="#171717",panel="#eee",accent="#175577",font=16,follow=True,css=enc(vault_css))])
 assert color("h1","backgroundColor")==color(".callout-title","color")=="rgb(23, 85, 119)"
 assert color(".callout","backgroundColor")=="rgba(23, 85, 119, 0.11)"
 print('PASS: custom HSL colors, heading clips, full-color callout, links, tags and table borders')
 p.set_viewport_size(dict(width=390,height=740))
 render_mobile(sample,'.theme-light h1{background-color:#916b9f;color:white}.theme-light h2{background-color:#ac88ba;color:white}.is-mobile{--p-spacing:18px}')
 assert color('.callout-title','color')=='rgb(145, 107, 159)'
 assert color('.callout','backgroundColor')=='rgba(145, 107, 159, 0.11)'
 p.screenshot(path='/tmp/follow7.png',full_page=True)
 render_mobile('> [!note|abc] **目标**\n> 第一行\n> 第二行','.theme-light{--callout-note:125,85,155;--callout-padding:25px;--callout-title-gap:7px;--line-height-normal:1.5}')
 assert color('.callout','paddingTop')=='25px'
 assert color('.callout-title','color')=='rgb(125, 85, 155)'
 assert p.locator('.callout-title-inner strong').inner_text()=='目标'
 assert p.locator('.callout-content').inner_text().startswith('第一行')
 timeline="""```mermaid
timeline
    title 旅行计划
    06-01 : 整理行李
    06-02 : 乘车出发
          : 入住民宿
    06-03 : 山间徒步
    06-04 : 返程
```"""
 render_mobile(timeline)
 width,blocks=p.evaluate("exportBlocks()")
 assert width>0 and all(0<=a<b for a,b,name,plain,*extra in blocks),blocks
 assert blocks[0][2]=="图表",blocks
 print("export",blocks)
 print(p.locator('main').inner_text()[:250])
 assert p.locator('.vertical-timeline svg').count()==1
 assert p.locator('details code').text_content().startswith('timeline\n')
 def coords():
  return [p.get_by_text('06-0'+str(i),exact=True).first.bounding_box() for i in range(1,5)]
 pos=coords()
 print(pos)
 assert all(a['y']<b['y'] for a,b in zip(pos,pos[1:]))
 assert p.locator('.vertical-timeline').evaluate('el=>el.scrollWidth<=el.clientWidth+1')
 p.screenshot(path='/tmp/timeline7.png',full_page=True)
 render_mobile(timeline.replace('timeline','timeline LR'))
 pos=coords()
 assert all(a['x']<b['x'] for a,b in zip(pos,pos[1:]))
 assert p.evaluate("mobileDiagram('%% note\\ntimeline\\n')")=='%% note\ntimeline TD\n'
 print('PASS: mobile callout tokens and vertical timeline geometry, explicit LR')
 ref="""```mermaid
timeline
    title 芙蓉蛋减肥（失败）史
    起点 : 9.3kg
    section nulo trout & duck recipe 3428kcal/kg<br>【0.8RER 92g/day】
    2026-06-03 : ~10kg
               : 45g/day
    section nulo turkey & cod recipe 3953 kcal/kg<br>【0.8RER 80g/day】
    2026-08-01 : ~10kg
               : 65g/day 爱吃贪吃
    section diamond care 减肥猫粮 3080 kcal/kg<br>【0.8RER 101g/day】
    2026-09-27 : ~10kg
               : 55g/day
    2026-10-12 : ~9.1kg
               : 55g/day → 75g/day
    2026-11-24 : ~9.3kg
               : 75g/day → 65g/day
```"""
 render_mobile(ref,vault_css)
 Path('/tmp/ref9.svg').write_text(p.locator('.vertical-timeline').inner_html())
 p.locator('.vertical-timeline').screenshot(path='/tmp/ref9.png')
 assert p.locator('.vertical-timeline circle').count()==6
 assert p.locator('.vertical-timeline .arrowhead').count()==0
 assert p.locator('.timeline-title tspan').get_attribute('x')=='303'
 assert [p.locator(f'[data-id="per:{i}"] rect').get_attribute('fill') for i in range(1,7)]==['#5c5c5c','#6998c9','#d6ae86','#76cf94','#76cf94','#76cf94']
 assert p.locator('.vertical-timeline [data-id^="ev:"]').count()==11
 p.set_viewport_size(dict(width=550,height=640))
 custom=sample[sample.index('>'):].replace('[!note] 芙蓉蛋','[!芙蓉蛋]').replace('[!note] 鲤鱼','[!鲤鱼]')
 render_mobile(custom,vault_css)
 assert p.locator('.callout-title-inner').all_text_contents()==['芙蓉蛋','鲤鱼']
 assert p.locator('.callout.note-style').count()==2
 assert p.locator('.callout-icon path').first.get_attribute('d').startswith('M3 21')
 assert color('.callout-title','color')=='rgb(145, 107, 159)'
 assert color('.callout','backgroundColor')=='rgba(145, 107, 159, 0.11)'
 assert '姓名: 芙蓉蛋' in p.locator('.callout-content').first.inner_text()
 p.locator('body').screenshot(path='/tmp/call9.png')
 render_mobile(custom,vault_css+'.callout[data-callout="芙蓉蛋"]{--callout-color:44,55,66}')
 assert color('.callout-title','color')=='rgb(44, 55, 66)'
 print('PASS: custom named callouts, color override, grouped timeline, nested events')
 quote="""# CPA《会计》已学章节重点、教材例题与解题思路汇总

> **整理说明**：本文件基于您过往的学习记录与思考过程梳理而成，严格按教材章节归类去重，并**补充了《2026年CPA会计》教材原书例题（保留原书例题标号）**，每道例题下方均附有**详细解析与账务处理**，方便您对照教材查阅复习。

---

## 第一章 总论

### 一、知识点重点

1. **财务报告目标与基本假设**
   - **四大基本假设**：会计主体、持续经营、会计分期、货币计量。
   - **会计基础（权责发生制与收付实现制）**：企业应当以权责发生制为基础进行会计确认、计量和报告。

> 第一行
>
> 第二段
> > 内层引用

## 第二章
"""
 for width in [320,390,430]:
  p.set_viewport_size(dict(width=width,height=760))
  p.evaluate("args=>displayNote(...args)",[enc(quote),dict(paper='#fff',ink='#302644',panel='#f8f7fc',accent='#7c3aed',font=16,shell=True)])
  assert p.evaluate("""()=>{const q=document.querySelector('blockquote'),p=q.querySelector('p'),hr=document.querySelector('hr'),h=document.querySelector('h2'),b=x=>x.getBoundingClientRect();return b(q).top<=b(p).top&&b(q).bottom>=b(p).bottom&&b(q).bottom<b(hr).top&&b(hr).bottom<b(h).top&&getComputedStyle(q).backgroundImage.includes('linear-gradient')&&document.querySelectorAll('blockquote').length===3}""")
  blocks=p.evaluate("exportBlocks()")[1]
  assert "<strong>整理说明</strong>" in blocks[1][4] and blocks[2][4]=="" and len(blocks[-2])==4
  if width==390:p.screenshot(path='/tmp/quote232.png',full_page=True)
 print('PASS: wrapped, bold, nested Markdown quotes separated from hr and heading at 320/390/430')
 page=b.new_page(viewport=dict(width=390,height=760),device_scale_factor=3)
 page.goto('http://127.0.0.1:%s/assets/reader.html'%server.server_port)
 page.evaluate("args=>displayNote(...args)",[enc(quote),dict(paper='#fff',ink='#302644',panel='#f8f7fc',accent='#7c3aed',font=16,shell=True)])
 data=page.evaluate("exportBlocks()")
 Path('/tmp/original233.json').write_text(json.dumps(data))
 page.screenshot(path='/tmp/original233.png',full_page=True)
 print("PASS: original mode fixture, first six blocks", [r[:2] for r in data[1][:6]])
 page.evaluate("window.scrollTo(0,120)")
 info=page.evaluate("prepareExportRules(42)")
 assert len(info[1])==4,info
 assert page.evaluate("exportBlocks()")==data
 assert page.evaluate("getComputedStyle(document.querySelector('blockquote')).backgroundImage")=="none"
 assert page.evaluate("getComputedStyle(document.querySelector('hr')).backgroundColor")=="rgba(0, 0, 0, 0)"
 Path('/tmp/rules234.json').write_text(json.dumps(info))
 page.screenshot(path='/tmp/plain234.png',full_page=True)
 page.evaluate("restoreExportRules(42)")
 assert page.evaluate("exportBlocks()")==data
 assert page.evaluate("getComputedStyle(document.querySelector('blockquote')).backgroundImage").startswith("linear-gradient")
 print('PASS: rules hidden, geometry unchanged, restored',info)
 article="""# 山间徒步

![[road.jpg]]

![[sun.jpg]]

## 途中记录

1. 沿着小路穿过树林。
2. 到山顶看日落。

> [!note] 下次出发
> 带一盏头灯，留意返程时间。

![[road.jpg]]
"""
 opts=dict(paper='#fff',ink='#302644',panel='#f8f7fc',accent='#7c3aed',font=16,shell=True,title=enc('山间徒步'),names=enc(json.dumps(['road.jpg','sun.jpg'])))
 for multi in [True,False]:
  page.evaluate("args=>displayNote(...args)",[enc(article if multi else article.replace('![[sun.jpg]]','').rsplit('![[road.jpg]]',1)[0]),opts])
  for i,name in enumerate(['road.jpg','sun.jpg']):
   page.evaluate("args=>attachmentReady(...args)",[i,base64.b64encode(Path("assets/cover/"+name).read_bytes()).decode()])
  page.wait_for_function("Array.from(document.querySelectorAll('img')).every(e=>e.naturalWidth>0)")
  assert page.locator("main h1").count()==1
  assert page.locator(".photo-group").count()==(2 if multi else 1)
  assert page.locator(".photo-slide").count()==(3 if multi else 1)
  assert page.locator(".photo-open").first.get_attribute("href")=="https://image.invalid/0"
  assert page.locator(".photo-counter").count()==int(multi)
  assert page.evaluate("document.documentElement.scrollWidth===390 && exportBlocks()[1][1][3]===null")
  page.evaluate("scrollTo(0,0)")
  page.add_style_tag(content="body{padding:10px 16px}")
  page.screenshot(path="/tmp/"+("multi235" if multi else "single235")+".png")
  if multi:
   assert page.locator(".photo-counter").inner_text()=="1 / 2"
   assert page.evaluate("""()=>{const t=document.querySelector('.photo-track');return t.scrollWidth===t.clientWidth*2&&Math.abs(t.clientHeight-Math.max(...[...t.querySelectorAll('img')].map(img=>img.height)))<=1}""")
   page.locator(".photo-dots button").nth(1).click()
   page.get_by_text("2 / 2",exact=True).wait_for(timeout=3500)
   assert page.evaluate("document.querySelector('.photo-group + h2')!==null")
 page.evaluate("""async ([src,opts,data])=>{
  const sheet=document.getElementById('shell-theme');
  Object.defineProperty(sheet,'sheet',{configurable:true,value:null});
  const ready=displayNote(src,opts);
  attachmentReady(0,data);
  delete sheet.sheet;sheet.onload();
  await ready;
  await document.querySelector('.photo-open img').decode();
 }""",[enc('![[road.jpg]]'),opts,base64.b64encode(Path("assets/cover/road.jpg").read_bytes()).decode()])
 print('PASS: attachment arriving before theme')
 print('PASS: single inline photo, adjacent gallery, independent later image, title, caption order and paging')
 p.evaluate("args=>displayNote(...args)",[enc("3. **清单**\n   - [x] 已完成\n   - [ ] 待办\n4. 结尾"),dict(paper='#fff',ink='#302644',panel='#f8f7fc',accent='#7c3aed',font=16,shell=True)])
 p.wait_for_function("document.querySelector('main').dataset.ready==='true'")
 before=p.locator('main').inner_html()
 items=p.evaluate('exportBlocks()')[1][0][4]
 assert [(i[0],i[1]) for i in items]==[(0,'3.'),(1,'☑'),(1,'☐'),(0,'4.')],items
 assert '<strong>' in items[0][2] and p.locator('main').inner_html()==before
 print('PASS: ordered list start, nested tasks and bold export without changing reader')
 empty="##### To-Do:\n1. \n\n\n##### Not-to-Do 开关：\n1. "
 for width,font in [(320,13),(390,17),(430,24)]:
  p.set_viewport_size(dict(width=width,height=480))
  for shell in [True,False]:
   for dark in [False,True]:
    theme=dict(paper='#211b30' if dark else '#fff',ink='#f8f5ff' if dark else '#302644',panel='#eee',accent='#7c3aed',font=font,shell=shell,dark=dark)
    p.evaluate("args=>displayNote(...args)",[enc(empty+"\n\n---\n\n## END"),theme])
    p.evaluate('document.fonts.ready')
    data=p.evaluate("""()=>Array.from(document.querySelectorAll('main>ol>li'),li=>{
     const r=li.getBoundingClientRect(),ol=li.parentElement,box=ol.getBoundingClientRect(),style=getComputedStyle(li,'::before');
     return [r.height,box.height,ol.nextElementSibling.getBoundingClientRect().top-r.top,(parseFloat(style.top)||0)+(parseFloat(style.height)||0)];
    })""")
    assert len(data)==2 and all(h>=badge and h>0 and oh>=h and gap>=h for h,oh,gap,badge in data),data
    blocks=p.evaluate("exportBlocks()")[1]
    assert [r[2] for r in blocks[:4]]==['To-Do:','1.','Not-to-Do 开关：','1.'],blocks
    assert all(blocks[i][4]==[[0,'1.','']] for i in [1,3])
    assert all(blocks[i][1]<=blocks[i+1][0] for i in range(4))
 p.evaluate("args=>displayNote(...args)",[enc(empty.strip()),theme])
 assert p.evaluate("exportBlocks()")[1][-1][4]==[[0,'1.','']]
 p.evaluate("args=>displayNote(...args)",[enc("1.\n2. 正文\n3."),theme])
 assert p.evaluate("exportBlocks()")[1][0][4]==[[0,'1.',''],[0,'2.','正文'],[0,'3.','']]
 print('PASS: empty marker geometry and export at three sizes, both themes, light and dark')
 for scale in [1,3]:
  q=b.new_page(viewport={'width':360,'height':760},device_scale_factor=scale)
  q.goto(p.url)
  q.evaluate("args=>displayNote(...args)",[enc("# 阅读测试\n\n一行正文\n\n[[示例]]\n\n|列|\n|---|\n|内容|"),theme])
  q.wait_for_selector("main[data-ready=true]")
  hits=q.evaluate("""()=>{
    function test(el,space=false){
     const r=document.querySelector(el).getBoundingClientRect();
     return readerBlank((space?310:r.left+6)*devicePixelRatio,(r.top+r.height/2)*devicePixelRatio);
    }
    const result=[test('main h1'),test('main p'),test('main p',true),test('main a'),test('main td')];
    getSelection().selectAllChildren(document.querySelector('main p'));
    result.push(test('main p',true));return result;
  }""")
  assert hits==[False,False,True,False,False,False],hits
  q.close()
 print('PASS: blank hit, selection, text, table and link at 1x and 3x')
 p.route('https://font.invalid/selected',lambda route:route.fulfill(body=Path('assets/vi/Nunito.ttf').read_bytes(),content_type='font/ttf',headers={'Access-Control-Allow-Origin':'*'}))
 for face,expected in [('local','KukuLocal'),('round','KukuRound'),('2','monospace'),('','Round')]:
  p.evaluate("args=>displayNote(...args)",[enc("Sample 字体测试 123 \n\n`abc`"),dict(paper='#fff',ink='#302644',panel='#f8f7fc',accent='#7c3aed',font=16,shell=True,face=face)])
  assert p.eval_on_selector('main p','el=>getComputedStyle(el).fontFamily').startswith(expected)
  assert 'monospace' in p.eval_on_selector('code','el=>getComputedStyle(el).fontFamily')
  if face=='local':assert p.evaluate("document.fonts.check('16px KukuLocal')")
 print('PASS: custom font stream, round, monospace, theme reset and code style')
 mixed="""# A

> [!note] Callout
> **Text** `inline`

|One|Two|Three|Four|Five|Six|Seven|Eight|
|---|---|---|---|---|---|---|---|
|A|B|C|D|E|F|G|H|

```html
<p>Code & text</p>
```
"""
 p.set_viewport_size(dict(width=320,height=640))
 p.evaluate("args=>displayNote(...args)",[enc(mixed),dict(paper='#211b30',ink='#f8f5ff',panel='#171323',accent='#bfa4ff',font=16,dark=True,shell=True)])
 p.evaluate('document.fonts.ready')
 data=p.evaluate('exportBlocks()')
 assert data[1][-1][4]==dict(code='<p>Code & text</p>')
 assert p.eval_on_selector('.table-wrapper','x=>x.scrollWidth>x.clientWidth')
 p.eval_on_selector('.table-wrapper','x=>x.scrollLeft=30')
 for token,palette,bg in [(31,1,'rgb(255, 255, 255)'),(32,2,'rgb(33, 27, 48)'),(33,1,'rgb(255, 255, 255)')]:
  p.evaluate('a=>prepareExportRules(...a)',[token,palette])
  p.evaluate('restoreExportRules(30)')
  assert color('body','backgroundColor')==bg
  assert p.evaluate('exportBlocks()')==data
  assert p.eval_on_selector('.table-wrapper','x=>x.scrollLeft===0&&x.firstElementChild.getBoundingClientRect().width<=x.clientWidth')
  if palette==1:
   assert color('code','backgroundColor')=='rgb(248, 247, 252)'
   assert color('.callout','backgroundColor')=='rgb(241, 235, 255)'
 p.evaluate('restoreExportRules(33)')
 assert p.eval_on_selector('.table-wrapper','x=>x.scrollLeft===30')
 assert color('body','backgroundColor')=='rgb(33, 27, 48)'
 assert p.evaluate('exportBlocks()')==data
 print('PASS: independent share palettes, wide tables, literal fenced code and reader restoration')
 charts=[
  'flowchart TD\n A[Start] --> B{Ready?}\n B -->|Yes| C[Work]\n B -->|No| D[Retry]',
  'sequenceDiagram\n Alice->>Bob: Hello',
  'classDiagram\n Vehicle <|-- Bicycle',
  'stateDiagram-v2\n [*] --> Pending\n Pending --> Completed\n Pending --> Failed',
  'gantt\n title Plan\n dateFormat YYYY-MM-DD\n section Phase\n Draft :2026-01-01, 7d\n Work :2026-01-08, 12d',
  'pie\n "First" : 41\n "Second" : 59',
  'mindmap\n  root((Book))\n    Story\n      Chapter\n    Appendix'
 ]
 note='> Quote\n\n---\n\n'+'\n\n'.join('```mermaid\n'+c+'\n```' for c in charts)
 day=dict(paper='#ffffff',panel='#f8f7fc',accent='#7c3aed',muted='#71687f',ink='#302644',soft='#f1ebff',line='#e3dfee',quote='#c5aeff')
 night=dict(paper='#211b30',panel='#171323',accent='#bfa4ff',muted='#beb4d0',ink='#f8f5ff',soft='#382b55',line='#473c60',quote='#bfa4ff')
 p.evaluate("args=>displayNote(...args)",[enc(note),dict(night,dark=True,font=16,shell=True)])
 assert p.locator('.diagram svg.mermaid').count()==7
 assert p.locator('link[href="diagrams.css"]').count()==1
 before=p.evaluate('exportBlocks()')
 svg='main .diagram>svg'
 def colors():
  return p.eval_on_selector_all(svg,"els=>els.map(svg=>[...svg.querySelectorAll('rect,circle,path,polygon,text')].map(el=>getComputedStyle(el).fill))")
 original=colors()
 p.evaluate("""()=>{window.diagrams=[...document.querySelectorAll('main .diagram>svg')];
  window.countRenders=0;window.oldRender=mermaid.render;
  mermaid.render=()=>{countRenders++;throw Error('Unexpected second Mermaid layout')}}""")
 for mode,paints in [(1,day),(2,night),(1,day)]:
  w,rules=p.evaluate('args=>prepareExportRules(...args)',[44,mode,paints])
  assert w>0 and len(rules)==2
  for rule,slot in zip(rules,['quote','line']): assert (rule[4]&0xffffff)==int(paints[slot][1:],16)
  assert p.evaluate('exportBlocks()')==before
  assert p.eval_on_selector_all(svg,'els=>els.every((el,i)=>el===diagrams[i]&&getComputedStyle(el).filter==="none")')
  values=colors()
  if mode==1:
   assert all(x!=y for x,y in zip(values,original))
   assert color('.mermaid-flowchart [data-id="B"] polygon','fill')=='rgb(255, 241, 216)'
   assert color('.mermaid-sequence .participant .actor','fill')=='rgb(241, 235, 255)'
   assert color('.mermaid-state [data-id="Failed"] rect','fill')=='rgb(255, 232, 239)'
   assert color('.mermaid-pie .pieCircle','fill')=='rgb(186, 161, 250)'
  else:assert values==original
  ticks=p.eval_on_selector_all('.mermaid-gantt .tick text','els=>els.filter(e=>getComputedStyle(e).display!=="none").map(e=>e.getBoundingClientRect())')
  assert len(ticks)>=2 and all(a['right']<=b['left'] for a,b in zip(ticks,ticks[1:]))
 assert p.evaluate('countRenders')==0
 p.evaluate('()=>{restoreExportRules(44);mermaid.render=oldRender}')
 assert colors()==original and p.evaluate('exportBlocks()')==before
 assert p.evaluate("document.documentElement.style.getPropertyValue('--sc-ink')")==''
 custom=dict(day,paper='#fff6dd',panel='#f6edce',ink='#381803',accent='#00765e',soft='#e6eede')
 p.evaluate("args=>displayNote(...args)",[enc('```mermaid\n'+charts[0]+'\n```\n\n`code`'),dict(night,follow=True,dark=True,font=16)])
 p.evaluate('args=>prepareExportRules(...args)',[45,1,custom])
 assert color('body','backgroundColor')=='rgb(255, 246, 221)'
 assert color('.mermaid-flowchart .node rect','stroke')=='rgb(0, 118, 94)'
 assert color('main>p code','backgroundColor')=='rgb(246, 237, 206)'
 p.evaluate('prepareExportRules(45,0)')
 assert color('body','backgroundColor')=='rgb(33, 27, 48)'
 p.evaluate('restoreExportRules(45)')
 print('PASS: seven Mermaid palettes, no redraw, chart bounds, rules, custom accent and original restoration')
 # Mixed inline elements should flow with the heading. A long tag must fit even on a narrow phone.
 p.set_viewport_size(dict(width=320,height=568))
 edge='## 春天的 **散步** 和 [[花园]]\n\n#生活/'+('MorningWalkAndCoffee'*4)+'\n\n> [!芙蓉蛋]- 体重记录\n> 每周记一次\n\n0. 出发\n1. 回家\n\n![[road.jpg]]'
 for dark,palette in [(False,day),(True,night)]:
  p.evaluate("args=>displayNote(...args)",[enc(edge),dict(palette,shell=True,font=20,dark=dark,names=opts['names'])])
  assert p.evaluate('document.documentElement.scrollWidth<=innerWidth')
  assert p.locator('h2').inner_text()=='春天的 散步 和 花园'
  assert p.locator('h2').evaluate('el=>el.offsetHeight<=Math.ceil(parseFloat(getComputedStyle(el).lineHeight))')
  assert p.evaluate('exportList(document.querySelector("ol")).map(row=>row[1])')==['0.','1.']
  def indicator():
   return p.locator('summary').evaluate("el=>getComputedStyle(el,'::after').transform")
  collapsed=indicator()
  p.locator('summary').click()
  assert indicator()!=collapsed and p.locator('.callout-content').is_visible()
  p.evaluate('()=>{attachmentReady(0,null);attachmentReady(0,null)}')
  assert p.locator('.photo-open').get_attribute('href')==None
  assert p.locator('.attachment').get_attribute('alt')=='图片不可用 · road.jpg'
  p.evaluate('data=>attachmentReady(0,data)',base64.b64encode(Path("assets/cover/road.jpg").read_bytes()).decode())
  p.evaluate('document.querySelector(".attachment").decode()')
  assert p.locator('.photo-open:not(.missing)').get_attribute('href')=='https://image.invalid/0'
  assert p.locator('.attachment').get_attribute('alt')=='road.jpg'
  p.screenshot(path='/tmp/reader96-'+('night' if dark else 'day')+'.png')
 print('PASS: narrow heading, tag wrapping, collapsible custom callout, zero list and image recovery')
 # All locations share the same zoom target. Keep the gallery, embedded widths
 # and links authored in Markdown intact when applying and restoring export paint.
 scattered="""![[road.jpg]]

![[sun.jpg]]

## 途中记录

天色渐暗。
![[road.jpg|164]]
太阳下山了。

> [!note] 途中记下
> ![街景](sun.jpg)

- 回程
  ![[road.jpg|120]]

[![有链接的图](sun.jpg)](日记.md)
"""
 payloads=[base64.b64encode(Path("assets/cover/"+name).read_bytes()).decode() for name in ['road.jpg','sun.jpg']]
 # A full-page Chromium screenshot resizes the viewport and resets scroll-snap.
 # Capture the whole fixture at a constant width/height, like WebView.draw().
 p.set_viewport_size(dict(width=320,height=1400))
 for dark,palette in [(False,day),(True,night)]:
  p.evaluate("args=>displayNote(...args)",[enc(scattered),dict(palette,shell=True,font=16,dark=dark,names=opts['names'])])
  p.evaluate('data=>data.forEach((value,i)=>attachmentReady(i,value))',payloads)
  p.evaluate('Promise.all([...document.images].map(img=>img.decode()))')
  assert p.locator('.photo-group').count()==1
  assert p.locator('.photo-slide').count()==2
  links=p.locator('.photo-open')
  assert links.evaluate_all("els=>els.map(el=>el.getAttribute('href'))")==['https://image.invalid/'+str(i) for i in [0,1,0,1,0]]
  assert p.locator('a a').count()==0 and p.locator('a[href^="https://note.invalid/"] img').count()==1
  assert p.locator('main>p .photo-open img').evaluate('el=>el.width')==164
  assert p.locator('li .photo-open img').evaluate('el=>el.width')==120
  assert p.locator('.callout .photo-open img').count()==1
  # The zoom icon sits over the image, including a width-constrained embed.
  assert links.evaluate_all("""els=>els.every(el=>{
   const a=el.getBoundingClientRect(),b=el.firstChild.getBoundingClientRect();
   return Math.abs(a.right-b.right)<1 && Math.abs(a.bottom-b.bottom)<1;
  })""")
  p.locator('.photo-dots button').nth(1).click()
  p.wait_for_function("()=>{const t=document.querySelector('.photo-track');return t.scrollLeft===t.clientWidth}")
  p.get_by_text("2 / 2",exact=True).wait_for(timeout=3500)
  def zoom_state():
   return p.evaluate("""()=>[
    [...document.querySelectorAll('.photo-open')].filter(el=>getComputedStyle(el,'::after').content!=='none').length,
    ...['.photo-counter','.photo-dots'].map(q=>Number(getComputedStyle(document.querySelector(q)).opacity))
   ]""")
  assert zoom_state()==[5,1,1]
  positions=p.evaluate('exportBlocks()')
  assert p.evaluate('document.documentElement.scrollHeight<=innerHeight')
  reading=p.screenshot()
  for mode,paint in [(0,None),(1,day),(2,night),(0,None)]:
   p.evaluate('args=>prepareExportRules(...args)',[97,mode,paint])
   assert zoom_state()==[0,0,0]
   assert p.evaluate('exportBlocks()')==positions
   assert p.evaluate("""()=>{const t=document.querySelector('.photo-track');return t.scrollLeft===t.clientWidth &&
    [...document.images].every(img=>img.naturalWidth>0 && getComputedStyle(img).visibility==='visible')}""")
  p.evaluate('restoreExportRules(96)')
  assert zoom_state()==[0,0,0]
  p.evaluate('restoreExportRules(97)')
  assert zoom_state()==[5,1,1] and p.screenshot()==reading
 print('PASS: zoom on scattered images, gallery state, clean original and card captures, exact restoration')
 b.close()
