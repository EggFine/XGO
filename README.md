<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/en/banner-dark.webp">
  <img src="docs/images/en/banner-light.webp" alt="XGO | Customize X on Android" width="100%">
</picture>

**English** &ensp; [简体中文](docs/i18n/README.zh-Hans.md) &ensp; [日本語](docs/i18n/README.ja.md) &ensp; [한국어](docs/i18n/README.ko.md) &ensp; [Deutsch](docs/i18n/README.de.md) &ensp; [Français](docs/i18n/README.fr.md) &ensp; [العربية](docs/i18n/README.ar.md)

<a href="https://github.com/EggFine/XGO/releases"><img src="docs/images/xgo.svg" alt="XGO Canary 0.6.0"></a>
<img src="docs/images/android.svg" alt="Android 13+">
<img src="docs/images/api.svg" alt="libxposed API 102">
<img src="docs/images/x.svg" alt="X 12.54.2-prod.01">

XGO is an LSPosed module for customizing X (Twitter) on Android. Customize the Home feed, bottom bar, sidebar, search, and profile shortcuts.

**[Installation](#installation)** &emsp; [Features](#features) &emsp; [FAQ](#faq) &emsp; [Build from source](#build-from-source) &emsp; [Feedback](https://github.com/EggFine/XGO/issues/new)

</div>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/en/app-dark.webp">
  <img src="docs/images/en/app-light.webp" alt="XGO settings showing the four feature groups, the bottom bar preview, and the three search modes" width="100%">
</picture>

<sub>These are XGO settings in preview mode. The tabs and menus available in X depend on your account.</sub>

## Features

- **Home feed** Choose two columns, reading cards or immersive pages. In immersive mode, swipe up for the next post or sideways for photos. The top-left arrow toggles the header. On a video, tap the top-right control to hide the caption and actions. The black bottom bar stays visible. When X has displayed a translation, you can switch back to the original.
- **Feed filters** Set separate rules for For You and Following, including in the original layout. Hide marked promotions, reposts, quotes, replies or links. Choose media types and add keywords, accounts, domains and exceptions. Presets keep your lists. Pause or reset one feed at a time.
- **Post controls** Reorder or hide actions in immersive mode. Toggle counts, the reply field and the avatar separately. Pin frequently used settings pages to the top of Features.
- **Save media** On eligible public Home posts, tap the download icon and choose a photo, all photos or a permitted MP4. Android queues the files in `Download/XGO`. Protected and restricted media are skipped.
- **Compatibility** Optionally check matches, filter hits and fallbacks for the current X process. Reports contain only states and counts. They disappear when X exits.
- **Profiles** Open Features → Profiles to save up to 12 setups on this device, including filter lists. Review changes before applying individual categories. Undo the last switch before making other edits. In preview mode, you can save a local profile without writing X settings.
- **Quick switches** Choose and reorder frequent switches at the top of Features. You can also toggle them directly in search results.
- **Reading** Preview text sizes and line spacing across custom layouts. Left-hand mode moves actions to the left in immersive pages. X’s original layout stays unchanged.
- **Profile transfer** Export current settings or saved profiles to a plain JSON file. Private filter lists are excluded by default. Import adds copies and never applies them automatically. A profile exported without lists preserves your own lists when applied.
- **Test filters** Use sample text, an author, a URL or a post type to compare both Home feeds and see why a post would be shown or hidden. Test input stays in memory.
- **Bottom bar** Hide or reorder available tabs, including Grok. Keep the post button centered. Choose X’s unread badges, dots only or no badges.
- **Sidebar** Hide individual menu items or start with **Essentials**. You can also show or hide all items at once.
- **Me** Add a tab at the end of the bar that opens your profile. Put shortcuts below your profile details, even for items hidden in the sidebar.
- **Search** Leave Search in the bottom bar or move it to the top of Home. Pick what opens when you tap it.

### What opens when I tap Search?

| Mode | What you see |
| :--- | :--- |
| **Explore** | The Explore page with trending topics. This is the default on a fresh install. |
| **Search history** | X’s own search screen with recent searches, when available. |
| **Direct search** | An empty field, with no trends or history. X receives your query when you submit it. |

Moving Search to the top hides the bottom tab until you move it back. Your mode stays the same. Direct search leaves existing history intact and X can still save new searches.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/en/more-dark.webp">
  <img src="docs/images/en/more-light.webp" alt="Sidebar visibility, shortcuts on Me, and a list of changed settings in XGO" width="100%">
</picture>

### Keep a sidebar item on your profile

1. In **Features → Sidebar**, hide the items you want to move.
2. In **Features → Me**, tap **Add hidden sidebar items** or select individual shortcuts. Adding a shortcut enables **Me**.
3. Fully close X, reopen it, and tap **Me**. Importing adds the hidden items once, keeps existing shortcuts, and leaves the two lists independent.

## Installation

Use **Android 13 or later** and **LSPosed with libxposed API 102 and remote preferences**. The reference build is **X `12.54.2-prod.01`** (`312542001`).

Starting with Canary 0.2.0, XGO automatically checks each feature on other builds. It skips a feature if its entry points are missing or ambiguous and keeps your settings. The checks on `12.54.3-prod.01` (`312543001`) used the APK offline. This does not guarantee every feature works on the device.

1. Download the signed APK from [Releases](https://github.com/EggFine/XGO/releases) or the [LSPosed repository](https://github.com/Xposed-Modules-Repo/com.eggfine.xgo/releases). If you have a [debug build](#build-from-source), record your settings before uninstalling it. The release uses a different signing key.
2. Enable **XGO**, select only **X** (`com.twitter.android`) in its scope, then reopen XGO.
3. Pick a setting under **Features**. Changes save automatically when connected. Force stop X and reopen it to apply them.

> [!TIP]
> Search by name in **Features** to jump to a setting. Open **Changes** to review your edits. **Reset** affects the current category, or all feature settings if you use it from **Changes**.

## FAQ

<details>
<summary><b>Why are my changes missing?</b></summary>

In preview mode, you can try the controls without saving. Check the X build, scope, framework connection, and support for remote preferences. **Loaded** only confirms that the module is running in X’s main process. If X becomes unstable, disable XGO in LSPosed and restart X.

</details>

<details>
<summary><b>Why does Search open a blank field?</b></summary>

Choose **Features → Search → Search history** and restart X. **History** in the sidebar is a separate destination. If the native search screen cannot open, XGO prompts you to retry and logs `history_unavailable`. XGO does not read your history or log search terms.

If you previously hid trends, upgrading keeps the old behavior. The top field starts in **Direct search** and the bottom tab starts in **Search history**. You can then change the mode independently of the position.

</details>

<details>
<summary><b>How do I change the language?</b></summary>

Open **Home → Appearance → Language**. Choose one of the seven languages or **Follow system**. Shortcuts and prompts inside X follow X’s language.

</details>

<details>
<summary><b>What changes when I customize the bar?</b></summary>

When XGO needs its own button row, it keeps unread indicators, taps, and long presses on regular tabs. Swipe selection and the expanded floating action menu are unavailable in that layout.

</details>

## Build from source

Use a JDK compatible with the Gradle wrapper and Android SDK Platform 37.2. On Windows, use `gradlew.bat` in place of `./gradlew`.

```sh
git clone --recurse-submodules https://github.com/EggFine/XGO.git
cd XGO
./gradlew -PshadowUiPath=vendor/shadow-ui :app:assembleDebug :app:testDebugUnitTest
```

Find the APK at `app/build/outputs/apk/debug/app-debug.apk`. In an existing clone, run `git submodule update --init --recursive` to fetch the pinned shadow-ui revision. The `-PshadowUiPath` flag selects that checkout. Without it, Gradle prefers a sibling checkout at `../shadow-ui`.

<details>
<summary><b>Compatibility and diagnostics</b></summary>

The manifest and method signatures were checked against this X build. The sidebar, shortcuts, and native search still need confirmation on a signed-in device. [Module metadata](app/src/main/resources/META-INF/xposed) limits the scope to X. The settings app requests no Internet permission.

[XNavigation](app/src/main/java/com/eggfine/xgo/hook/XNavigation.kt) logs `navigation_installed` when the hooks are registered. Look for `classic_rendered` or `glass_rendered` for the bottom bar and `title_rendered` for the top field. [DrawerHooks](app/src/main/java/com/eggfine/xgo/hook/DrawerHooks.kt) filters a copy of the sidebar list.

In LSPosed logs, `compatibility_matched` identifies a relocated entry point. `feature_skipped` gives the feature and reason.

To measure initialization, turn on **Time initialization** on Home and restart X. Filter LSPosed logs by `XGO`. The value in `event=application_created duration_us=…` covers only `XApplication.onCreate()`, in microseconds.

[Navigation](app/src/main/java/com/eggfine/xgo/Navigation.kt) and [menu preferences](app/src/main/java/com/eggfine/xgo/ModuleSettings.kt) define the options. The tests use stand-ins for X’s profile and search screens.

</details>

## Project and support

XGO is an independent project, unaffiliated with X. It uses [shadow-ui](https://github.com/EggFine/shadow-ui), [Jetpack Compose](https://github.com/androidx/androidx), and [libxposed](https://github.com/libxposed).

**About → Support XGO** offers WeChat Pay, Alipay, and USDT. You can save a QR code to `Pictures/XGO` or copy the Binance ID. XGO does not initiate transfers.
