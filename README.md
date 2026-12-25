# XGO

面向 Android 版 X 的独立 LSPosed 模块，也是 [shadow-ui](https://github.com/EggFine/shadow-ui) 的首个接入应用。

0.2.2 在首页、功能、关于之间使用可拖动的折射底栏。浅色模式下的烟色玻璃选区和卡片共用圆角与边距。按住选区横向拖动，松手切换页面。功能页提供三个独立开关，默认全部关闭。

| 功能 | 效果 |
| --- | --- |
| 隐藏 Grok | 从底栏移除 Grok，保留其他位置的入口 |
| 发帖按钮居中 | 在底栏中央放置加号，调用 X 的发帖回调，隐藏首页悬浮发帖按钮 |
| 顶部搜索框 | 在首页顶部标志的位置输入关键词，用键盘搜索键在 X 内打开搜索结果，移除底栏搜索入口 |

<p>
  <img src="docs/home-light.png" width="30%" alt="浅色首页">
  <img src="docs/home-dark.png" width="30%" alt="深色首页">
  <img src="docs/features.png" width="30%" alt="功能页布局预览">
</p>

以上是 XGO 在 Android 16 模拟器上的截图。功能页使用示例导航数据展示开关效果。另见[关于 XGO](docs/about-dark.png)。

## 使用

1. 在 Android 13 或更高版本上安装 XGO。框架需要支持 libxposed API 102。缺少框架时可以查看界面，远程设置不可用。
2. 在 LSPosed 中启用 XGO，作用域只勾选 X（`com.twitter.android`）。重新打开 XGO。
3. 打开「功能」，选择需要的改动。出现「仅预览」说明缺少框架连接、远程配置能力或兼容的 X 版本，预览不会写入设置。
4. 保存后完全停止并重新打开 X。检查底栏和首页标题，点击加号只应进入编辑器。关闭开关并重启 X 即可恢复。如遇异常，在 LSPosed 中禁用 XGO 并重启 X。
5. 如需测量，在首页开启「初始化计时」后重启 X。按 `XGO` 过滤框架日志，查找 `event=application_created duration_us=…`。单位为微秒，仅覆盖 `XApplication.onCreate()` 调用链。

「已加载」仅表示框架报告 XGO 已载入 X 主进程。开关关闭、当前 X 版本入口不匹配或框架不支持远程配置时，都不会产生计时日志。启动时读取的远程偏好组为 `diagnostics`，计时键为 `time_application_on_create`。导航选项使用 `navigation_hide_grok`、`navigation_center_post` 和 `navigation_top_search`。

## 兼容性

- 设置应用包名为 `com.eggfine.xgo`。模块入口是 `com.eggfine.xgo.hook.XgoModule`，使用 `io.github.libxposed:api:102.0.0`（compileOnly）和 `io.github.libxposed:service:102.0.0`。
- 作用域、入口及框架参数位于 [META-INF/xposed](app/src/main/resources/META-INF/xposed)。仅接受 X 主进程的首个包。没有系统级 Hook。
- 已静态核对 X `12.54.2-prod.01`（312542001）的清单和 DEX，目标为 `com.x.android.XApplication.onCreate(): void`。尚未在启用 LSPosed 的真机上验证回调。
- 导航仅在上述 X 构建中启用。隐藏入口通过过滤传给视图的副本实现。开启居中发帖时，XGO 保留 X 负责磨砂背景的容器，仅替换其中的按钮行。该行背景透明，点击、长按与发帖复用 X 的回调。XGO 设置页的拖动手势仅用于模块内切页。X 原底栏的滑动选择动效和悬浮按钮的扩展菜单不在重绘范围内。
- 搜索框仅在提交时构造指向 X 主 Activity 的站内搜索链接，模块不保存或记录输入内容。
- 框架日志中的 `navigation_installed` 表示已注册导航 Hook，`classic_rendered`、`glass_rendered` 和 `title_rendered` 可用于定位实际走到的布局分支。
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

单元测试覆盖主进程筛选、状态判断、八种开关组合及居中布局。发布前还要检查压缩后的模块入口、两种外观、框架断连与开关在 X 重启后的实际行为。
