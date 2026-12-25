# XGO

面向 Android 版 X 的独立 LSPosed 模块，也是 [shadow-ui](https://github.com/EggFine/shadow-ui) 的首个接入应用。

XGO 0.5.0 使用 shadow-ui 0.3.1。「功能」按改动位置分为底栏、侧栏、搜索和「我」，卡片预览随设置变化。可以直接搜索设置、跳转并高亮目标，也能从「已修改」查看变更，逐页或一次恢复默认。

| 入口 | 功能 |
| --- | --- |
| 底栏 | 分别显示或隐藏首页、搜索、Grok、通知、私信、社群和空间。支持发帖按钮居中，保留 X 原有的标签顺序。 |
| 侧栏 | 按项精简侧栏，也可直接选择只留常用、全部显示、全部隐藏。常用项包含个人资料、历史、列表、设置和隐私、帮助中心、主题外观。 |
| 搜索 | 选择搜索框的位置，以及点击后进入热点、历史记录或直接搜索。 |
| 我 | 在底栏末尾增加个人主页入口。选择快捷菜单后，会启用「我」，并在本人资料下方加入一行横向滚动的快捷入口。 |

### 把隐藏的侧栏项目放到「我」

1. 在「功能 → 侧栏」关闭想隐藏的菜单。可以先点「只留常用」。
2. 进入「功能 → 我」，点击「导入侧栏隐藏项」，或直接选需要的快捷入口。
3. 完全重启 X，点击底栏的「我」。侧栏隐藏和主页显示独立保存，导入是一次性合并，保留已有选择。

仅展示 X 为当前账号提供的菜单。XGO 不读取其他用户的主页内容来生成快捷入口。配置页的侧栏「历史」与搜索历史是两个不同的入口。

### 搜索方式

- **热点**是新安装的默认设置，进入 X 的探索页。
- **历史记录**打开 X 自己的搜索输入页，最近的搜索由 X 提供。优先使用 X 的搜索标签长按回调，手势不可用时经标签页控制器的内部路由打开。若跳转失败会提示重试，并在框架日志记录 `history_unavailable`，不会切换成直接输入。
- **直接搜索**只显示空白输入框。顶部可直接输入，底栏会弹出输入框。提交后由 X 展示结果。此选项不会清空 X 的历史，也不会阻止 X 自身记录搜索。

开启顶部搜索会暂时收起底栏的搜索入口。升级时，旧版开启过「隐藏热搜」的用户会按原有行为迁移，顶部入口沿用直接搜索，底栏入口沿用历史记录。以后切换搜索位置不改变所选模式。

<p>
  <img src="docs/features.png" width="30%" alt="功能分类">
  <img src="docs/drawer.png" width="30%" alt="侧栏设置">
  <img src="docs/me.png" width="30%" alt="个人主页快捷菜单设置">
</p>

以上为 Android 16 模拟器中的 XGO 配置页。另见[深色功能页](docs/features-dark.png)、[搜索设置](docs/search.png)、[已修改](docs/changes.png)、[亮色首页](docs/home-light.png)、[暗色首页](docs/home-dark.png)和[关于 XGO](docs/about-dark.png)。

### 语言

在「首页 → 外观 → [语言](docs/language.png)」选择跟随系统、简体中文、英语、日语、韩语、德语、法语或阿拉伯语。Android 会记住选择，也可在系统的应用语言设置中更改。语言选择只影响 XGO，显示在 X 内的快捷菜单和提示跟随 X 的语言。

### 赞助支持

「关于 → 赞助支持」沿用 HyperGO 的收款方式。微信和支付宝收款码可保存到相册的 `Pictures/XGO`，USDT 可复制币安 ID。点击对应的打开按钮才会跳转到外部应用，XGO 不发起转账。

## 使用

1. 在 Android 13 或更高版本上安装 XGO。框架需要支持 libxposed API 102。缺少框架时可以查看界面，远程设置不可用。
2. 在 LSPosed 中启用 XGO，作用域只勾选 X（`com.twitter.android`）。重新打开 XGO。
3. 打开「功能」，选择需要的改动。出现「仅预览」说明缺少框架连接、远程配置能力或兼容的 X 版本，预览不会写入设置。
4. 保存后完全停止并重新打开 X。检查底栏和首页标题，点击加号只应进入编辑器。恢复时打开所需的原生标签，关闭额外功能并重启 X。如遇异常，在 LSPosed 中禁用 XGO 并重启 X。
5. 如需测量，在首页开启「初始化计时」后重启 X。按 `XGO` 过滤框架日志，查找 `event=application_created duration_us=…`。单位为微秒，仅覆盖 `XApplication.onCreate()` 调用链。

「已加载」仅表示框架报告 XGO 已载入 X 主进程。开关关闭、当前 X 版本入口不匹配或框架不支持远程配置时，都不会产生计时日志。启动时读取的远程偏好组为 `diagnostics`，计时键为 `time_application_on_create`。导航选项与菜单配置见 [Navigation.kt](app/src/main/java/com/eggfine/xgo/Navigation.kt) 和 [ModuleSettings.kt](app/src/main/java/com/eggfine/xgo/ModuleSettings.kt)。

## 兼容性

- 设置应用包名为 `com.eggfine.xgo`。模块入口是 `com.eggfine.xgo.hook.XgoModule`，使用 `io.github.libxposed:api:102.0.0`（compileOnly）和 `io.github.libxposed:service:102.0.0`。
- 作用域、入口及框架参数位于 [META-INF/xposed](app/src/main/resources/META-INF/xposed)。仅接受 X 主进程的首个包。没有系统级 Hook。
- 已静态核对 X `12.54.2-prod.01`（312542001）的清单和 DEX，目标为 `com.x.android.XApplication.onCreate(): void`。新路由已核对方法签名，侧栏过滤、本人资料页快捷菜单及原生搜索行为仍需在登录 X 的真机上验证。
- 导航仅在上述 X 构建中启用。隐藏标签只影响显示，不删除 X 的底层目的地。普通布局用 X 的原生控件。加入发帖、「我」、直接搜索或原生选中项不可用时，XGO 将透明按钮行放入原容器。重绘的按钮行保留未读提示和普通标签的点击、长按回调，不提供原底栏的滑动选择或悬浮按钮扩展菜单。
- [DrawerHooks](app/src/main/java/com/eggfine/xgo/hook/DrawerHooks.kt) 过滤侧栏显示列表的副本。个人主页根据 X 自己的本人标记决定是否加入快捷菜单。点击时从当前账号的原始菜单解析目标，避免保留旧账号的菜单对象。
- 模块不记录搜索词或读取历史列表。直接搜索仅在提交时把搜索词交给 X。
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

单元测试覆盖主进程筛选、2,048 种底栏配置、三种搜索模式、旧配置迁移、菜单过滤与导入、保存与重置，以及七种语言的资源完整性、格式参数和功能搜索。个人主页和原生搜索输入页的调用使用测试替身验证。
