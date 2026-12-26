<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/zh-Hans/banner-dark.webp">
  <img src="../images/zh-Hans/banner-light.webp" alt="XGO，Android 版 X 客制化模块" width="100%">
</picture>

[English](../../README.md) &ensp; **简体中文** &ensp; [日本語](README.ja.md) &ensp; [한국어](README.ko.md) &ensp; [Deutsch](README.de.md) &ensp; [Français](README.fr.md) &ensp; [العربية](README.ar.md)

<a href="https://github.com/EggFine/XGO/releases"><img src="../images/xgo.svg" alt="XGO Canary 0.6.0"></a>
<img src="../images/android.svg" alt="Android 13+">
<img src="../images/api.svg" alt="libxposed API 102">
<img src="../images/x.svg" alt="X 12.54.2-prod.01">

XGO 是面向 Android 版 X（Twitter）的 LSPosed 客制化模块。你可以更换首页信息流布局、精简底栏和侧栏、调整搜索方式，也能在个人主页添加快捷入口。

**[安装](#安装)** &emsp; [功能](#功能) &emsp; [常见问题](#常见问题) &emsp; [从源码构建](#从源码构建) &emsp; [反馈](https://github.com/EggFine/XGO/issues/new)

</div>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/zh-Hans/app-dark.webp">
  <img src="../images/zh-Hans/app-light.webp" alt="XGO 功能分类、底栏预览和三种搜索方式" width="100%">
</picture>

<sub>图中是 XGO 的设置预览。X 实际提供哪些标签和菜单，取决于当前账号。</sub>

## 功能

- **首页信息流** 可选双列浏览、卡片阅读和沉浸翻页。沉浸模式下，上下翻帖，左右切图。左上角箭头控制顶栏，视频右上角按钮隐藏或恢复文案和互动栏，黑色底栏常驻。X 已显示译文的帖子可切换原文。
- **信息流过滤** 「为你推荐」和「正在关注」可分别设置，原版布局也能用。按推广标记、转发、引用、回复、链接和媒体类型筛选，也可编辑关键词、账号、域名和例外名单。切换方案保留名单，暂停和重置只影响当前栏。
- **帖子交互** 沉浸翻页支持调整互动按钮的顺序和显隐，单独控制数字、回复框和头像。常用设置页可置顶到「功能」。
- **媒体保存** 在首页符合条件的公开帖子中点下载图标，可选单张、整组图片或 X 允许下载的 MP4。文件由系统下载到 `Download/XGO`，跳过受保护和受限制的媒体。
- **兼容性诊断** 按需开启，查看本次 X 运行期间的功能匹配、过滤命中和布局回退。报告只有状态和计数，X 进程结束后清空。
- **方案库** 在「功能」右上角保存最多 12 个本机方案，包含过滤名单。切换前可核对差异，按分类应用，继续编辑前可撤销上次切换。预览模式也能保存本机方案，试用不会写入 X 的设置。
- **常用开关** 在功能页顶部添加、移除和排序常用开关，也可以直接在搜索结果里切换。
- **阅读排版** 在三种自定义布局中预览字号和行距。左手模式把沉浸页的互动按钮移到左侧。X 原版布局不受影响。
- **方案迁移** 通过系统文件选择器导出当前设置或多个方案。JSON 文件以明文保存，默认不含过滤名单。导入只添加副本，不会自动应用。应用不含名单的方案时会保留本机名单。
- **试算过滤规则** 输入示例正文、作者账号、网址或帖子类型，同时查看两个首页分栏的显示结果和原因。试算内容只在内存中使用。
- **底栏** 单独隐藏或调整首页、搜索、Grok、通知、私信、社群、空间和「我」的顺序。发帖按钮可固定居中。未读角标可跟随 X、仅显示圆点或完全隐藏。
- **侧栏** 逐项开关菜单，或一键选择「只留常用」「全部显示」「全部隐藏」。
- **我** 在底栏末尾加一个个人主页入口。资料下方可以放一排横向滚动的快捷菜单，隐藏的侧栏项目也能放进来。
- **搜索** 放在底栏，或移到首页顶部。点击后打开什么页面，由你选择。

### 点击搜索后会看到什么？

| 模式 | 打开的内容 |
| :--- | :--- |
| **热点** | 进入 X 的探索页，显示热门话题。新安装时默认选中。 |
| **历史记录** | 打开 X 原生搜索页，显示 X 提供的最近搜索。 |
| **直接搜索** | 从空白输入框开始，不显示热点和历史。提交后由 X 展示结果。 |

搜索框移到顶部后，底栏的搜索入口会暂时收起。切回底栏时恢复之前的显示设置，搜索模式保持不变。直接搜索不会清空历史，X 仍可能记录新的搜索。

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/zh-Hans/more-dark.webp">
  <img src="../images/zh-Hans/more-light.webp" alt="侧栏菜单、个人主页的快捷入口和已修改的设置" width="100%">
</picture>

### 把隐藏的侧栏菜单放到「我」

1. 进入「功能 → 侧栏」，关闭想隐藏的菜单。
2. 打开「功能 → 我」，点「导入侧栏隐藏项」，也可以单独勾选。添加快捷入口会自动启用「我」。
3. 完全停止并重新打开 X，点击底栏的「我」。导入只合并一次，保留已有选择，之后两边可以独立调整。

## 安装

需要 **Android 13 或更高版本**，以及支持 **libxposed API 102 和远程偏好设置的 LSPosed**。基准版本为 **X `12.54.2-prod.01`**（`312542001`）。

从 Canary 0.2.0 起，遇到其他版本时，XGO 默认逐项尝试适配。找不到入口或存在多个候选时，跳过对应功能，保留原有设置。已用 `12.54.3-prod.01`（`312543001`）的 APK 做离线匹配，具体行为仍需真机验证。

1. 从 [Releases](https://github.com/EggFine/XGO/releases) 或 [LSPosed 模块仓库](https://github.com/Xposed-Modules-Repo/com.eggfine.xgo/releases) 下载安装发行版 APK。若已安装[调试版](#从源码构建)，请先记下设置并卸载旧包，两者签名不同。
2. 启用 XGO，作用域只勾选 X（`com.twitter.android`），再重新打开 XGO。
3. 在「功能」中选择想改的项目。连接正常时会自动保存，强行停止 X 再重新打开即可生效。

> [!TIP]
> 在「功能」里搜索设置名称，点结果可以直接跳到对应开关。「已修改」会列出所有改动。在分类页点「恢复默认」只重置本页，在「已修改」里点则重置全部功能设置。

## 常见问题

<details>
<summary><b>设置改了，为什么 X 没变化？</b></summary>

「仅预览」下可以试用控件，设置不会写入。请核对 X 的版本号、作用域、框架连接和远程配置支持。「已加载」只表示模块进入了 X 主进程。遇到闪退，可以在 LSPosed 中停用 XGO，再重启 X。

</details>

<details>
<summary><b>为什么点搜索只看到空白输入框？</b></summary>

在「功能 → 搜索」选择「历史记录」并重启 X。侧栏的「历史」是另一个入口。原生搜索页打开失败时，XGO 会提示重试并记录 `history_unavailable`。模块不读取历史列表，也不记录搜索词。

如果旧版开启了「隐藏热搜」，升级时会沿用原有行为。顶部搜索框默认进入「直接搜索」，底栏入口默认进入「历史记录」。之后可以单独调整搜索模式。

</details>

<details>
<summary><b>怎么切换语言？</b></summary>

打开「首页 → 外观 → 语言」，可选七种语言或「跟随系统」。X 内的快捷菜单和提示跟随 X 的语言。

</details>

<details>
<summary><b>改完底栏后，哪些手势还能用？</b></summary>

当布局需要由 XGO 绘制按钮时，会保留未读提示和普通标签的点击、长按操作。这种布局暂不支持滑动选择和悬浮发帖按钮的展开菜单。

</details>

## 从源码构建

准备 Android SDK Platform 37.2 和兼容 Gradle Wrapper 的 JDK。Windows 下将 `./gradlew` 换成 `gradlew.bat`。

```sh
git clone --recurse-submodules https://github.com/EggFine/XGO.git
cd XGO
./gradlew -PshadowUiPath=vendor/shadow-ui :app:assembleDebug :app:testDebugUnitTest
```

安装包在 `app/build/outputs/apk/debug/app-debug.apk`。已有仓库可运行 `git submodule update --init --recursive` 补齐子模块。上面的命令指定了项目锁定的 shadow-ui 版本，省略参数时 Gradle 优先使用同级目录的 `../shadow-ui`。

<details>
<summary><b>适配与排查</b></summary>

已静态核对上述 X 版本的清单和方法签名，侧栏、主页快捷菜单和原生搜索仍需在登录 X 的真机上确认。[模块配置](../../app/src/main/resources/META-INF/xposed)将作用域限定为 X，XGO 设置应用没有申请联网权限。

[XNavigation](../../app/src/main/java/com/eggfine/xgo/hook/XNavigation.kt) 注册完成后会记录 `navigation_installed`。`classic_rendered` 和 `glass_rendered` 分别对应普通底栏和玻璃底栏，`title_rendered` 对应顶部搜索框。[DrawerHooks](../../app/src/main/java/com/eggfine/xgo/hook/DrawerHooks.kt) 只过滤侧栏列表的副本。

在 LSPosed 日志里搜索 `compatibility_matched` 可查看重新定位的入口，`feature_skipped` 会列出跳过的功能和原因。

在首页打开「初始化计时」后重启 X。按 `XGO` 过滤框架日志，`event=application_created duration_us=…` 仅统计 `XApplication.onCreate()` 调用链耗时，单位为微秒。

选项定义见[底栏导航](../../app/src/main/java/com/eggfine/xgo/Navigation.kt)和[菜单配置](../../app/src/main/java/com/eggfine/xgo/ModuleSettings.kt)。单元测试使用测试替身验证个人主页和搜索页面的调用。

</details>

## 项目与赞助

XGO 是独立项目，与 X 官方无关。使用 [shadow-ui](https://github.com/EggFine/shadow-ui)、[Jetpack Compose](https://github.com/androidx/androidx) 和 [libxposed](https://github.com/libxposed) 开发。

在「关于 → 赞助支持」可选微信支付、支付宝和 USDT。收款码可保存到 `Pictures/XGO`，币安 ID 可一键复制。XGO 不发起转账。
