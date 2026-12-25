# XGO

面向 Android 版 X 的独立 LSPosed 模块，也是 [shadow-ui](https://github.com/EggFine/shadow-ui) 的首个接入应用。

0.3.0 支持逐项精简 X 的底栏。打开 XGO 的「功能」页即可预览，改动在完全重启 X 后生效。升级时沿用之前的 Grok、发帖和顶部搜索设置。

| 设置 | 效果 |
| --- | --- |
| 底栏项目 | 首页、搜索、Grok、通知、私信、社群和空间可分别关闭。保留 X 原有的项目顺序，社群和空间仅在 X 提供时出现。 |
| 我 | 默认关闭。开启后在底栏末尾增加个人主页入口，调用 X 当前账号的个人资料命令。切换账号后由 X 解析新的主页。 |
| 发帖按钮居中 | 把首页悬浮按钮移到底栏正中。关闭后恢复悬浮按钮。 |
| 顶部搜索框 | 用搜索框替换首页标志，自动收起底栏搜索。关闭后恢复底栏搜索原先的显示设置。 |
| 隐藏热搜 | 默认关闭，点击搜索进入 X 原生探索页查看热搜。开启后，顶部搜索框支持直接输入，底栏搜索会打开 X 的关键词输入页。 |

启用「隐藏热搜」会跳过搜索入口处的探索页。热搜是否有内容由 X 提供。所有底栏项目均可关闭，若希望保留返回首页的直接入口，请保持「首页」开启。

<p>
  <img src="docs/home-light.png" width="30%" alt="浅色首页">
  <img src="docs/home-dark.png" width="30%" alt="深色首页">
  <img src="docs/features.png" width="30%" alt="功能页布局预览">
</p>

以上是 XGO 在 Android 16 模拟器上的截图。功能页使用示例导航数据展示开关效果。另见[搜索设置](docs/search.png)和[关于 XGO](docs/about-dark.png)。

## 使用

1. 在 Android 13 或更高版本上安装 XGO。框架需要支持 libxposed API 102。缺少框架时可以查看界面，远程设置不可用。
2. 在 LSPosed 中启用 XGO，作用域只勾选 X（`com.twitter.android`）。重新打开 XGO。
3. 打开「功能」，选择需要的改动。出现「仅预览」说明缺少框架连接、远程配置能力或兼容的 X 版本，预览不会写入设置。
4. 保存后完全停止并重新打开 X。检查底栏和首页标题，点击加号只应进入编辑器。恢复时打开所需的原生标签，关闭额外功能并重启 X。如遇异常，在 LSPosed 中禁用 XGO 并重启 X。
5. 如需测量，在首页开启「初始化计时」后重启 X。按 `XGO` 过滤框架日志，查找 `event=application_created duration_us=…`。单位为微秒，仅覆盖 `XApplication.onCreate()` 调用链。

「已加载」仅表示框架报告 XGO 已载入 X 主进程。开关关闭、当前 X 版本入口不匹配或框架不支持远程配置时，都不会产生计时日志。启动时读取的远程偏好组为 `diagnostics`，计时键为 `time_application_on_create`。导航选项的键名见 [Navigation.kt](app/src/main/java/com/eggfine/xgo/Navigation.kt)。

## 兼容性

- 设置应用包名为 `com.eggfine.xgo`。模块入口是 `com.eggfine.xgo.hook.XgoModule`，使用 `io.github.libxposed:api:102.0.0`（compileOnly）和 `io.github.libxposed:service:102.0.0`。
- 作用域、入口及框架参数位于 [META-INF/xposed](app/src/main/resources/META-INF/xposed)。仅接受 X 主进程的首个包。没有系统级 Hook。
- 已静态核对 X `12.54.2-prod.01`（312542001）的清单和 DEX，目标为 `com.x.android.XApplication.onCreate(): void`。新路由已核对方法签名，个人主页与热搜内容仍需在登录 X 的真机上验证。
- 导航仅在上述 X 构建中启用。隐藏标签只影响显示，不删除 X 的底层目的地。普通布局用 X 的原生控件。加入发帖、「我」、直接搜索或原生选中项不可用时，XGO 将透明按钮行放入原容器。重绘的按钮行保留未读提示和普通标签的点击、长按回调，不提供原底栏的滑动选择或悬浮按钮扩展菜单。
- 默认搜索通过 X 的探索标签回调打开。顶部直接输入时仅向 X 主 Activity 提交用户主动搜索的关键词。模块不保存或记录输入内容，也不会把个人资料复制到 XGO。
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

单元测试覆盖主进程筛选、状态判断、2,048 种导航配置及居中布局。个人主页和直接搜索的调用已用测试替身验证。发布前还要检查压缩后的模块入口、两种外观、框架断连与开关在 X 重启后的实际行为。
