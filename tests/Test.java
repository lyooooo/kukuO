package app.weizhuang.biji;
import java.util.*;
public class Test {
 public static void main(String[] args) {
  assert Notes.images("![[小猫 (1).png|300]] ![说明](../图片/ABC%20(1).jpg \"标题\") ![](<图片/我的 照片.png>)").equals(Arrays.asList("小猫 (1).png","../图片/ABC%20(1).jpg","图片/我的 照片.png"));
  String test=Notes.excerpts("---\ntags: [skip]\n---\n# 标题\n- [ ] 待办事项\n%%\n隐私注释\n%%\n|表格|内容|\n~~~mermaid\nA[图表]\n~~~\n我在[[旅行/海边|海岸]]看见一只白色的小猫。 #日常\n![封面](a.jpg)",new Random(10));
  assert test.contains("☐ 待办事项")&&test.contains("我在海岸看见一只白色的小猫。")&&!test.contains("隐私注释"):test;
  System.out.println("PASS: images with spaces, title and dimensions; clean excerpts");
  Set<String> tags=Notes.tags("---\ntags: [日常, 阅读/方法, Work]\n---\n# 标题\n#日常 #work #2024 #写作/随笔 \u0060#代码\u0060 [[笔记#标题]]\n~~~\n#不计入\n~~~\n%% #注释 %%");
  assert tags.equals(new TreeSet<>(Arrays.asList("日常","阅读/方法","work","写作/随笔"))):tags;
  assert Notes.tags("---\ntags:\n - 第一\n - 第二\n---\n#第三").size()==3;
  System.out.println("PASS: body tags, YAML tags, nested labels, comments and fences");
  String body=Notes.body("---\ntags: secret\n---\n# 标题\n![[照片.png|300]]\n![](../a.webp)\n![](https://example.com/a.png)\n[[书|链接]]");
  assert body.startsWith("# 标题");
  assert Notes.images(body).equals(Arrays.asList("照片.png","../a.webp"));
  assert Notes.resolve("日记","../附件/a.png").equals("附件/a.png");
  assert Notes.resolve("日记","../../file")==null;
  assert Notes.resolve("", "https://example.com")==null;
  java.util.regex.Matcher m=Notes.LINK.matcher(body);
  assert m.find()&&m.group(1).equals("书")&&!m.find();
  assert Notes.hex("#abc",0)==0xffaabbcc;
  assert Notes.hex("url(file)",7)==7;
  StringBuilder note=new StringBuilder("# 标题\n```mermaid\ngraph LR\n```\n");
  for(int i=0;i<1000;i++)note.append("正文段落"+i+"\n");
  String snippets=Notes.excerpts(note.toString(),new Random(20));
  assert snippets.split("\n").length==10 && !snippets.contains("graph");
  assert !snippets.equals(Notes.excerpts(note.toString(),new Random(1)));
  System.out.println(snippets);
  TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
  String time=Notes.timestamp(new Date(123));
  assert time.equals("19700101000000123");
  String vault="%E7%AC%94%E8%AE%B0%20A";
  String url=Notes.quick(MainTemplate.VALUE,vault,time);
  assert url.equals("obsidian://new?vault="+vault+"&name=19700101000000123");
  System.out.println("PASS: body, local embeds, wiki links, timestamp URI template");
 }
}
