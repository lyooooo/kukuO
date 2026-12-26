# Keep application entry points and callbacks intact. Only trim unreferenced
# dependency code: the app uses QR encoding and the YAML event parser.
-dontoptimize
-dontobfuscate
-keep class app.weizhuang.biji.** { *; }
