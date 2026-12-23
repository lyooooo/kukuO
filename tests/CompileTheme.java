package app.weizhuang.biji;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
public class CompileTheme {
 public static void main(String[] args)throws Exception{
  Vault v=new Vault(null);
  v.css=new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8).replaceAll("(?s)/\\*.*?\\*/","");
  v.prepare();
  String css=new String(Base64.getDecoder().decode(v.readerCSS),StandardCharsets.UTF_8);
  if(css.contains("url(")||css.contains("position:")||css.contains("@import"))throw new AssertionError();
  Files.write(Paths.get(args[1]),css.replace("}","}\n").getBytes(StandardCharsets.UTF_8));
 }
}
