<p align="center"><img src="https://raw.githubusercontent.com/EggFine/XGO/main/docs/images/en/banner-light.webp" alt="XGO for Android" width="100%"></p>

XGO is an LSPosed module for customizing X (Twitter) on Android. Customize the Home feed, choose which tabs to keep, move search to the top of Home, and put shortcuts to your favorite menus on your profile.

[Source code](https://github.com/EggFine/XGO) &emsp; [User guide](https://github.com/EggFine/XGO#readme) &emsp; [Report an issue](https://github.com/EggFine/XGO/issues)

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
- **Sidebar** Hide individual menu items or choose **Essentials** to keep just the most common ones.
- **Search** Keep the bottom tab or move search to the Home header. Choose **Explore** for trends, **Search history** for recent searches, or **Direct search** for an empty field.
- **Me** Add a tab that opens your profile. Place shortcuts below your profile details, even for items hidden in the sidebar.

<p align="center"><img src="https://raw.githubusercontent.com/EggFine/XGO/main/docs/images/en/app-light.webp" alt="XGO feature categories, bottom bar preview, and search settings" width="100%"></p>

## Compatibility

- Android 13 or later
- LSPosed with libxposed API 102 and remote preferences
- X for Android **12.54.2-prod.01** (build `312542001`) is the reference version.

Starting with Canary 0.2.0, XGO checks features individually on other X builds and skips any that cannot be matched reliably. Earlier builds require the reference version. Your settings are preserved.

## Getting started

1. Install the XGO APK and enable XGO in the LSPosed manager.
2. Select only **X** (`com.twitter.android`) in the module scope.
3. Reopen XGO and choose your settings under **Features**. If you see **Preview only**, check your X build and framework connection. You can save profiles locally in preview mode. Applying them changes only the preview.
4. Force stop X and reopen it to apply your changes. If X becomes unstable, disable XGO in LSPosed and restart X.

## Updating

Canary releases are preview builds. If you previously installed a debug build, note your settings before uninstalling it. The release APK uses a different signing key.

XGO is an independent project, unaffiliated with X.
