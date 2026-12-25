# LSPosed reads the entry name from META-INF/xposed/java_init.list.
-keep public class com.eggfine.xgo.hook.XgoModule { public <init>(); public *; }
-keep class * implements io.github.libxposed.api.XposedInterface$Hooker { *; }
-dontwarn io.github.libxposed.annotation.**
