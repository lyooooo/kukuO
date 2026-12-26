# 发布前检查

## 首次建立 GitHub 仓库

- 建议名称为 kukuO，简介为「一个网瘾很大的 Markdown 笔记库 APP。用信息流重读你的 Obsidian 笔记。」可选 Topics 为 android、obsidian、markdown、local-first、sqlite。
- 只使用此目录作为仓库根目录。创建空仓库，不勾选自动生成 README 或许可。保留 [MITNC-1.0](../LICENSE) 全文，避免选用标准 MIT 模板。自定义许可在 GitHub 上可能显示为 Other。
- 检查 [第三方声明](../THIRD_PARTY.md) 和 tests 里的示例内容，确认有权公开源码、插图、字体和样例。发布前检查暂存文件、历史提交及截图，避免包含真实笔记、路径、联系方式或签名材料。
- 建议先用私有仓库预览排版，核实链接、署名、仓库所有者和许可后再公开。公开仓库本身不会阻止抓取。许可第 2 条是权利限制，不是技术封锁。

## 构建和验收

基础构建见 [README](../README.md)。指定 Android SDK 平台 android-35、Build Tools 35.0.0 和 NDK r27d（ANDROID_NDK_HOME）。构建时生成四种架构的只读时间模块。Linux 主机可运行 `bash tests/filebirth.sh` 验证 JNI 文件时间读取，其他版本的工具路径可用 BUILD_TOOLS 覆盖。build.sh 会把 LICENSE 放入 APK 的 assets/kukuO-LICENSE.txt。

- 基础测试使用 Bash、Python 3 和 JDK。运行 bash test.sh 前可设置 ANDROID_JAR 指向 android.jar，JSON_JAR 指向 org.json:json:20250517，缺少二者会跳过 VaultTest。另运行 python3 tests/fts.py 检查 SQLite 全文检索。
- Android 模拟测试需要预置离线依赖。在 Linux 上用 ROBO_JARS 指向包含 Robolectric 4.14.1、JUnit 4.13.2、依赖和 Android 14/15 instrumented JAR 的目录，设置 ANDROID_JAR 后执行 bash tests/robo.sh。仓库不附带这套测试环境。
- 阅读器测试需要 Python Playwright 与 /usr/bin/chromium。执行 python3 tests/render.py，测试会在回环地址启动临时 HTTP 服务。
- 真机抽查授权、切库、排除目录引用附件、分享、返回、深浅色、断网和旋转屏幕。用测试库验证索引前后文件未被写入。对比升级前后批注、喜欢、收藏和自定义封面。

## 签名与发布

开发测试默认为一次性签名。不要上传临时签名包、未签名包、密钥库、密码文件或调试日志。

1. 发布前在 AndroidManifest.xml 中递增 versionCode，确定 versionName。若已向用户分发旧 APK，先确定签名延续方案。同包名配不同签名无法直接覆盖。不要为测试卸载有本地数据的旧包。
2. 长期签名密钥放在仓库外并离线备份。在可信终端设置 KEYSTORE 为绝对路径，通过受保护的环境变量传入 KS_PASS，可选 KEY_ALIAS、KEY_PASS。运行 bash build.sh。不要把密码写入命令历史或 CI 日志。
3. 使用 apksigner verify --verbose --print-certs build/kukuO.apk 核对签名指纹，使用 aapt dump permissions build/kukuO.apk 检查权限。用 unzip -p build/kukuO.apk assets/kukuO-LICENSE.txt | cmp - LICENSE 确认授权文本一致。
4. 将发布包复制为带版本名的 APK，生成 SHA-256。Git 标签、版本号和所用源码应一致。GitHub Release 附签名 APK、校验值、版本变化和升级注意事项。不要把应用包提交到源码分支。

## 构建 71 的体积与提取性能检查

- build.sh 使用 Build Tools 35.0.0 自带的 lib/d8.jar 运行 R8。shrink.pro 保留应用类和成员，关闭混淆与代码优化，只移除未引用的依赖代码。测试发布包时检查笔记 YAML 属性和分享二维码。
- 用 JDK 17 或 21 在仓库根目录执行以下命令，复测标签、首图、封面节选的纯 Java 提取耗时。测试生成 1,000 篇模拟笔记，预热 5 次，取 9 次中位数。比较同一设备和 JDK 上的输出校验值与耗时，不包含文件访问、SQLite 和 UI。

```bash
out=$(mktemp -d)
java com.sun.tools.javac.Main -encoding UTF-8 -d "$out" src/Notes.java tests/ScanBench.java
java -Xms192m -Xmx192m -cp "$out" app.weizhuang.biji.ScanBench
```
