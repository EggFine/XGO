# XGO

面向 Android 版 X 的独立 LSPosed 模块，也是 [shadow-ui](https://github.com/EggFine/shadow-ui) 的首个接入应用。

0.1.0 提供模块状态页和一个默认关闭的初始化计时开关。状态页分别从系统读取 X 客户端版本，从框架读取作用域与主进程加载状态。界面支持跟随系统、浅色、深色三种外观。

<p>
  <img src="docs/home-dark.png" width="30%" alt="深色首页">
  <img src="docs/home-light.png" width="30%" alt="浅色首页">
  <img src="docs/about-dark.png" width="30%" alt="关于 XGO">
</p>

以上截图来自未安装 X 和 LSPosed 的 Android 16 模拟器。玻璃标记由 shadow-ui 的 AGSL 着色器绘制。

## 使用

1. 在 Android 13 或更高版本上安装 XGO。框架需要支持 libxposed API 102。缺少框架时可以查看界面，远程设置不可用。
2. 在 LSPosed 中启用 XGO，作用域只勾选 X（`com.twitter.android`）。重新打开 XGO。
3. 如需测量，在 XGO 中开启「初始化计时」，完全停止并重启 X。切回 XGO 或点右上角刷新。
4. 在框架日志中按 `XGO` 过滤，查找 `event=application_created duration_us=…`。这项指标只覆盖 `XApplication.onCreate()` 的调用链，单位为微秒，不包含完整冷启动和首帧时间。
5. 关闭计时后重启 X，下次进程启动时不再注册计时 Hook。需要停用整个模块时，在 LSPosed 中禁用 XGO，再重启 X。

「已加载」仅表示框架报告 XGO 已载入 X 主进程。开关关闭、当前 X 版本入口不匹配或框架不支持远程配置时，都不会产生计时日志。启动时读取的远程偏好组为 `diagnostics`，键为 `time_application_on_create`。

## 兼容性

- 设置应用包名为 `com.eggfine.xgo`。模块入口是 `com.eggfine.xgo.hook.XgoModule`，使用 `io.github.libxposed:api:102.0.0`（compileOnly）和 `io.github.libxposed:service:102.0.0`。
- 作用域、入口及框架参数位于 [META-INF/xposed](app/src/main/resources/META-INF/xposed)。仅接受 X 主进程的首个包。没有系统级 Hook。
- 已静态核对 X `12.54.2-prod.01`（312542001）的清单和 DEX，目标为 `com.x.android.XApplication.onCreate(): void`。尚未在启用 LSPosed 的真机上验证回调。
- 计时功能不采集账号、帖子、消息或参数，不添加联网权限。仓库不包含 X 的安装包、反编译文件或签名密钥。

## 从源码构建

安装 Android SDK Platform 37.2，配置 Android SDK 路径和 Gradle 支持的 JDK。使用仓库自带的 Wrapper。Windows 将 `./gradlew` 换成 `gradlew.bat`。

```sh
git clone --recurse-submodules https://github.com/EggFine/XGO.git
cd XGO
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

调试安装包在 `app/build/outputs/apk/debug/app-debug.apk`。已克隆的仓库可执行 `git submodule update --init --recursive` 补齐组件库。

## 与 shadow-ui 联调

Gradle 默认优先使用同级目录中的 `../shadow-ui`。没有同级工程时使用 `vendor/shadow-ui` 子模块。可显式指定组件库目录，在同时开发两个工程时核对锁定版本。

```sh
./gradlew -PshadowUiPath=vendor/shadow-ui :app:assembleDebug :app:testDebugUnitTest
```

单元测试覆盖主进程筛选和状态判断。发布前还要检查压缩后的模块入口、两种外观、框架断连与开关在 X 重启后的实际行为。
