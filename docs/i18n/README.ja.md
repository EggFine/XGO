<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/ja/banner-dark.webp">
  <img src="../images/ja/banner-light.webp" alt="XGO | Android 版 X をカスタマイズ" width="100%">
</picture>

[English](../../README.md) &ensp; [简体中文](README.zh-Hans.md) &ensp; **日本語** &ensp; [한국어](README.ko.md) &ensp; [Deutsch](README.de.md) &ensp; [Français](README.fr.md) &ensp; [العربية](README.ar.md)

<a href="https://github.com/EggFine/XGO/releases"><img src="../images/xgo.svg" alt="XGO Canary 0.6.0"></a>
<img src="../images/android.svg" alt="Android 13+">
<img src="../images/api.svg" alt="libxposed API 102">
<img src="../images/x.svg" alt="X 12.54.2-prod.01">

XGO は Android 版 X（Twitter）をカスタマイズする LSPosed モジュールです。ホームの表示、下部バー、サイドバー、検索の動作、プロフィールのショートカットを変更できます。

**[インストール](#インストール)** &emsp; [主な機能](#主な機能) &emsp; [よくある質問](#よくある質問) &emsp; [ソースからビルド](#ソースからビルド) &emsp; [フィードバック](https://github.com/EggFine/XGO/issues/new)

</div>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/ja/app-dark.webp">
  <img src="../images/ja/app-light.webp" alt="XGO の機能一覧、下部バーのプレビュー、検索画面の設定" width="100%">
</picture>

<sub>画像は XGO の設定プレビューです。X で利用できるタブやメニューはアカウントによって異なります。</sub>

## 主な機能

- **ホームの表示** 2 列表示、カード表示、1 件ずつ表示から選べます。1 件ずつ表示では上下でポスト、左右で写真を切り替えます。左上の矢印は上部バー、動画右上のボタンは本文と操作ボタンの表示を切り替えます。黒い下部バーは固定されます。X が翻訳したポストは原文に戻せます。
- **フィードの絞り込み** 標準表示でも「おすすめ」と「フォロー中」を別々に設定できます。広告表示のある投稿、リポスト、引用、返信、リンク、メディアの種類で絞り込めます。プリセットを変えてもキーワード、アカウント、ドメイン、例外のリストは残ります。一時停止とリセットは現在のフィードだけに適用されます。
- **ポストの操作** 1 件ずつ表示する場合にボタンの順序や表示を変更できます。件数、返信欄、アイコンも個別に設定できます。よく使う設定ページを上部に固定できます。
- **メディアの保存** ホームの対象となる公開ポストで保存アイコンを押すと、写真 1 枚、全写真、またはダウンロードが許可された MP4 を選べます。Android が `Download/XGO` に保存します。保護または制限されたメディアは対象外です。
- **互換性の診断** 必要に応じて、認識した機能、フィルターの一致回数、標準表示に戻った回数を確認できます。状態と回数のみを含むレポートは X のプロセス終了時に消えます。
- **プロファイル** 機能画面からフィルターリストを含む設定を端末に 12 件まで保存できます。差分を確認して項目ごとに適用し、次の編集を行う前なら元に戻せます。プレビュー中でも X の設定を変更せずに保存できます。
- **よく使う設定** 機能画面の上部にスイッチを追加して並べ替えられます。検索結果からも直接切り替えられます。
- **読みやすさ** カスタム表示の文字サイズと行間をプレビューできます。左手モードでは全画面表示の操作ボタンが左側に移動します。X の標準表示には影響しません。
- **設定の移行** 現在の設定や保存済みプロファイルを暗号化されていない JSON ファイルに書き出します。リストは既定で除外されます。読み込み時はコピーが追加され、自動適用されません。リストを含まない場合、適用先のリストは保持されます。
- **絞り込みを試す** 本文、投稿者、URL、投稿の種類を指定して、両フィードで表示されるかどうかとその理由を確認できます。入力内容はメモリ内のみで使用します。
- **下部バー** Grok など利用できるタブを非表示にしたり、並べ替えたりできます。投稿ボタンは中央に固定できます。未読表示は X と同じ、ドットのみ、非表示から選べます。
- **サイドバー** 項目を個別に選ぶか、「主な項目」でよく使うものだけを残せます。一括で表示したり隠したりすることもできます。
- **自分** 下部バーの最後に自分のプロフィールを開くタブを追加します。サイドバーで隠した項目も、プロフィールの下にショートカットとして並べられます。
- **検索** 下部バーに残すか、ホーム上部に移動できます。タップしたときに開く画面も選べます。

### 検索をタップすると何が開きますか？

| モード | 表示される内容 |
| :--- | :--- |
| **トレンド** | 話題のトピックが並ぶ X の探索画面です。初回インストール時の設定です。 |
| **検索履歴** | X 標準の検索画面を開きます。最近の検索があれば表示されます。 |
| **直接検索** | トレンドや履歴を表示せず、空の入力欄を開きます。送信すると検索語が X に渡ります。 |

検索欄を上部に移すと、下部の検索タブは一時的に非表示になります。元の位置に戻してもモードは変わりません。直接検索でも過去の履歴は残り、X が新しい検索を記録する場合があります。

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../images/ja/more-dark.webp">
  <img src="../images/ja/more-light.webp" alt="サイドバーの表示設定、プロフィールのショートカット、変更済みの設定" width="100%">
</picture>

### 隠したメニューを「自分」に追加する

1. 「機能 → サイドバー」で非表示にしたい項目をオフにします。
2. 「機能 → 自分」で「非表示の項目を追加」をタップするか、個別に選びます。ショートカットを追加すると「自分」が有効になります。
3. X を完全に終了して開き直し、「自分」をタップします。追加は一度だけ行われ、既存のショートカットは残ります。その後は両方の一覧を別々に編集できます。

## インストール

**Android 13 以降**と、**libxposed API 102 およびリモート設定に対応した LSPosed** が必要です。基準バージョンは **X `12.54.2-prod.01`**（`312542001`）です。

Canary 0.2.0 以降では、他のバージョンでも機能ごとに互換性を自動確認します。対象が見つからない場合や候補が複数ある場合は、設定を維持したまま該当機能をスキップします。`12.54.3-prod.01`（`312543001`）の APK で照合を行いました。実機での動作確認は別途必要です。

1. [Releases](https://github.com/EggFine/XGO/releases) または [LSPosed モジュールリポジトリ](https://github.com/Xposed-Modules-Repo/com.eggfine.xgo/releases) から署名済み APK を入手します。[デバッグ版](#ソースからビルド)とは署名が異なるため、設定を控えてから旧版をアンインストールしてください。
2. XGO を有効にし、スコープで X（`com.twitter.android`）だけを選択してから、XGO を開き直します。
3. 「機能」で設定を変更します。接続中は自動保存されます。X を強制停止してから開き直すと反映されます。

> [!TIP]
> 「機能」で名前を検索して設定に移動できます。「変更済み」で変更箇所を確認できます。「初期化」は各カテゴリではそのページだけに、「変更済み」ではすべての機能設定に適用されます。

## よくある質問

<details>
<summary><b>設定が反映されません</b></summary>

プレビュー中は変更が保存されません。X のビルド番号、スコープ、フレームワークとの接続、リモート設定への対応を確認してください。「読み込み済み」は X のメインプロセスにモジュールが読み込まれたことを示します。X が不安定な場合は LSPosed で XGO を無効にし、X を再起動してください。

</details>

<details>
<summary><b>検索欄が空のままです</b></summary>

「機能 → 検索」で「検索履歴」を選び、X を再起動してください。サイドバーの「履歴」とは別の項目です。X の検索画面を開けない場合は再試行を促し、`history_unavailable` をログに残します。XGO は履歴の一覧を読み取らず、検索語も記録しません。

旧版でトレンドを隠していた場合、更新後も以前の動作を引き継ぎます。上部の検索欄は「直接検索」、下部のタブは「検索履歴」になります。その後は位置とは別にモードを変更できます。

</details>

<details>
<summary><b>言語はどこで変更できますか？</b></summary>

「ホーム → 外観 → 言語」で 7 言語から選ぶか、「システムに従う」を指定します。X 内のショートカットやメッセージには X の表示言語が使われます。

</details>

<details>
<summary><b>下部バーの操作はどう変わりますか？</b></summary>

XGO がボタンを描画する構成でも、未読表示と通常のタブのタップ、長押しが使えます。この構成ではスワイプによる選択とフローティングボタンの展開メニューは使えません。

</details>

## ソースからビルド

Android SDK Platform 37.2 と Gradle Wrapper に対応する JDK を用意します。Windows では `./gradlew` を `gradlew.bat` に置き換えてください。

```sh
git clone --recurse-submodules https://github.com/EggFine/XGO.git
cd XGO
./gradlew -PshadowUiPath=vendor/shadow-ui :app:assembleDebug :app:testDebugUnitTest
```

出力先は `app/build/outputs/apk/debug/app-debug.apk` です。すでにクローンしている場合は `git submodule update --init --recursive` でサブモジュールを取得できます。上記のコマンドはリポジトリで指定した shadow-ui を使用します。オプションを省略すると、同じ親ディレクトリの `../shadow-ui` が優先されます。

<details>
<summary><b>互換性と診断</b></summary>

対象の X のマニフェストとメソッドのシグネチャを静的に確認しています。サイドバー、ショートカット、標準検索の動作はログイン済みの実機での確認が必要です。[モジュールの設定](../../app/src/main/resources/META-INF/xposed)で対象を X に限定しています。XGO の設定アプリはインターネット権限を要求しません。

[XNavigation](../../app/src/main/java/com/eggfine/xgo/hook/XNavigation.kt) はフックの登録時に `navigation_installed` を記録します。下部バーの描画は `classic_rendered` または `glass_rendered`、上部の検索欄は `title_rendered` で確認できます。[DrawerHooks](../../app/src/main/java/com/eggfine/xgo/hook/DrawerHooks.kt) はサイドバーの一覧をコピーしてから絞り込みます。

LSPosed のログで `compatibility_matched` は検出した移動先を、`feature_skipped` はスキップした機能と理由を示します。

ホームで「初期化時間を計測」を有効にし、X を再起動します。LSPosed ログを `XGO` で絞り込むと、`event=application_created duration_us=…` に `XApplication.onCreate()` の処理時間だけがマイクロ秒単位で表示されます。

設定の定義は[ナビゲーション](../../app/src/main/java/com/eggfine/xgo/Navigation.kt)と[メニュー設定](../../app/src/main/java/com/eggfine/xgo/ModuleSettings.kt)を参照してください。単体テストではプロフィールと検索画面にテストダブルを使います。

</details>

## プロジェクトと支援

XGO は X 公式とは関係のない独立したプロジェクトです。[shadow-ui](https://github.com/EggFine/shadow-ui)、[Jetpack Compose](https://github.com/androidx/androidx)、[libxposed](https://github.com/libxposed) を使用しています。

「情報 → XGOを支援」で WeChat Pay、Alipay、USDT を選べます。QR コードを `Pictures/XGO` に保存するか、Binance ID をコピーできます。XGO が送金を実行することはありません。
