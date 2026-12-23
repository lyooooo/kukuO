package app.weizhuang.biji;
import org.json.*;
public class VaultTest {
 public static void main(String[] args)throws Exception{
  Vault v=new Vault(null);
  v.parse(new JSONArray("[{type:'group',items:[{type:'group',items:[{type:'file',path:'旅行/日记.md',subpath:'#风景'}]},{type:'folder',path:'阅读/'},{type:'search',query:'test'}]}]"),0);
  assert v.files.size()==1&&v.files.contains("旅行/日记.md");
  assert v.folders.size()==1&&v.folders.contains("阅读");
  v.css="body{--text-normal:#333;} .theme-dark{--text-normal:#FFFFFF;--background-primary:#242425;} .theme-light {--text-normal: #18181b;--interactive-accent:#ac1;}";
  v.accent="#123456";v.prepare();
  assert v.color("text-normal",false,0)==0xff18181b;
  assert v.color("text-normal",true,0)==0xffffffff;
  assert v.color("background-primary",true,0)==0xff242425;
  assert v.color("interactive-accent",false,0)==0xff123456;
  assert Vault.readingRules(".callout[data-callout=示例]{--callout-color:44,55,66}").contains("44,55,66");
  String filtered=Vault.readingRules(".theme-light{--h1-color:#771177;--callout-color:124,78,95} .markdown-preview-view h2{background-color:#aa88bb;position:fixed;display:none} .callout[data-callout=note]{padding:1em;background:url(bad)}");
  assert filtered.contains("--h1-color:#771177")&&filtered.contains("--callout-color:124,78,95")&&filtered.contains("background-color:#aa88bb")&&filtered.contains("padding:1em"):filtered;
  assert !filtered.contains("position")&&!filtered.contains("display")&&!filtered.contains("url");
  String theme="/* @settings\nname: Spring\nid: flowers\nsettings:\n*/\n.is-mobile{--callout-padding:12px}.theme-light{--h1-color:#111}.pink .callout{--callout-color:128,90,150}";
  String overrides=v.overrides(theme,new JSONObject("{'flowers@@pink':true,'flowers@@h1-color-light':'#785589','flowers@@callout-padding':'14px','other@@h1-color':'#bad','flowers@@fake':'url(bad)'}"));
  assert v.classes.equals("pink");
  String reader=Vault.readingRules(theme.substring(theme.indexOf("*/")+2)+overrides);
  assert reader.contains(".is-mobile{--callout-padding:12px;")&&reader.contains("body.theme-light{--h1-color:#785589;")&&reader.contains("body{--callout-padding:14px;"):reader;
  assert !reader.contains("#bad")&&!reader.contains("url(");
  Vault fallback=new Vault(null);
  fallback.css=":root{--text-title-1-b:white;}h2{color:hsl(var(--accent-h),40%,50%);}";fallback.prepare();
  assert fallback.color("interactive-accent",false,0)==0xff916b9f;
  fallback.accent="#175577";fallback.prepare();
  assert fallback.color("interactive-accent",false,0)==0xff175577;
  System.out.println("PASS: mobile selectors and scoped Style Settings");
  assert Notes.title(null,"旅行/海边.md").equals("海边");
  assert Notes.title("　​","旅行/海边.md").equals("海边");
  System.out.println("PASS: reader CSS rules, unsafe property filtering, title fallback");
  System.out.println("PASS: grouped bookmarks, light/dark theme variables, accent override");
 }
}
