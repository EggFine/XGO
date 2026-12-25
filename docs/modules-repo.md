<p align="center"><img src="https://raw.githubusercontent.com/EggFine/XGO/main/docs/images/zh-Hans/banner-light.webp" alt="XGO，Android 版 X 客制化模块" width="100%"></p>

XGO 是面向 Android 版 X（Twitter）的 LSPosed 客制化模块，当前支持调整底栏、侧栏、搜索方式和个人主页快捷入口。

[源码](https://github.com/EggFine/XGO) &emsp; [使用说明](https://github.com/EggFine/XGO/blob/main/docs/i18n/README.zh-Hans.md) &emsp; [反馈](https://github.com/EggFine/XGO/issues) &emsp; [English](https://github.com/EggFine/XGO#readme)

## 功能

- **底栏**　分别显示或隐藏各个标签，把发帖按钮放在中间。
- **侧栏**　按需隐藏菜单，也可以一键只留常用项。
- **搜索**　保留底部入口或移到首页顶部，选择热点、历史记录或直接搜索。
- **我**　在底栏打开自己的个人主页，将常用菜单和侧栏隐藏项添加到资料下方。

<p align="center"><img src="https://raw.githubusercontent.com/EggFine/XGO/main/docs/images/zh-Hans/app-light.webp" alt="XGO 的功能、底栏和搜索设置预览" width="100%"></p>

## 使用

需要 Android 13 及以上、支持 libxposed API 102 和远程偏好设置的 LSPosed。当前导航适配 **X 12.54.2-prod.01**（`312542001`）。

1. 安装 XGO，在 LSPosed 中启用模块，作用域只勾选 X（`com.twitter.android`）。
2. 重新打开 XGO，在「功能」中修改设置。显示「仅预览」时不会保存，请检查框架连接和 X 版本。
3. 强行停止并重新打开 X。出现异常时，在 LSPosed 中停用 XGO 后重启 X。

Canary 是预览版。旧调试包与发行包的签名不同，请先记下设置，再卸载旧调试包并安装发行包。

## English

XGO is an LSPosed customization module for X (Twitter) on Android. Choose which tabs and sidebar items to show, move search to the top, or add profile shortcuts.

Use Android 13+, LSPosed with libxposed API 102 and remote preferences, and X 12.54.2-prod.01 (312542001). Enable XGO for `com.twitter.android` only. Reopen XGO, change your settings, then force stop and reopen X. If X becomes unstable, disable XGO and restart X.

XGO is an independent project, unaffiliated with X.
