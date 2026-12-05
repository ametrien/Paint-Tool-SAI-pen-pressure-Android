# SAI Pen for Android：S Pen の筆圧に対応した PaintTool SAI

[English](README.md) · [Русский](README.ru.md) · [中文](README.zh-CN.md) · **日本語**

[![release](https://img.shields.io/github/v/release/ametrien/Paint-Tool-SAI-pen-pressure-Android?include_prereleases&sort=semver)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
[![license](https://img.shields.io/badge/license-GPL--3.0%20with%20attribution%20terms-blue)](LICENSE)

**PaintTool SAI Ver.2** を Android で。Samsung S Pen などのペンを備えた Samsung の Android タブレットや
スマートフォン向けのアプリで、**本物の筆圧**を SAI に伝えます。**タッチジェスチャー**にも対応しており、
2本指でピンチするとズーム、動かすとスクロール、ひねるとキャンバスを回転できます。実験的な
**キャンバスのタイムラプス**機能も付いています。無料・オープンソースです。

> [!TIP]
> **お使いのタブレット・スマホ・ペンで動きますか？** [1分で確認できます](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=ja)：
> 端末を選ぶだけで答えがわかります。

<p align="center"><img src="docs/images/readme/sai-drawing.webp" width="100%" alt="タブレット上の SAI で描画：筆圧のあるストローク、SAI Pen のキーボード、Ctrl+U と色の変更（3倍速）"></p>

<p align="center"><img src="docs/images/readme/start-menu.png" width="420" alt="SAI Pen のスタート画面：Good to draw と 12 個のボタン（Drawings、Brushes、Timelapse、Stats、Licence、Pen、Palm、Speed、Keys、Gestures、Language、More）"></p>

> [!NOTE]
> このページは日本語の簡易版（翻訳）です。よくある質問を含む詳しい説明は、現在英語版のみとなります：
> [README](README.md)。内容に違いがある場合は、英語版が正しいものとしてお読みください。
> SAI Pen の画面は現在英語のため、以下のボタン名などは英語のまま記載しています。

macOS で SAI v2 をお使いですか？同じようなプロジェクトも作っています：
**[SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)**。

▶ **[YouTube のデモ動画](https://www.youtube.com/watch?v=5Gq2pFAc1_M)**（英語）。

> [!WARNING]
> **非公式であり、動作の保証はありません。** SAI Pen は SYSTEMAX（SAI の開発元）および Samsung とは
> 一切関係ありません。SAI が大好きな一人のファンが個人で作ったプロジェクトのため、不具合もあり、
> 端末によっては動作が遅れることもあります。ご利用は自己責任でお願いいたします。
> SYSTEMAX 様からご要望があった場合は、すぐに公開を取り下げます。

## このプロジェクトについて

2011年か2012年ごろから、ずっと PaintTool SAI を愛用してきました。今では Windows を使わなくなりましたが、
それでも SAI を使い続けたいというのが私の夢でした。ただ、SAI のためだけに仮想マシンへ Windows を丸ごと
入れても、ペンの筆圧はうまく伝わりませんでした。そこで、自分で動くようにしてみようと思い立ち、まずは
自分のために作りました。せっかくなので皆さんにも共有したところ、思いがけず温かく迎えていただき、
とても驚くと同時に、心から感謝しています。

SAI を生み出してくださった SYSTEMAX 様には、深い敬意を抱いております。もし本プロジェクトがご迷惑を
おかけしている場合は、心よりお詫び申し上げます。公開停止のご要望をいただいた際には、直ちに取り下げ
させていただきます。

## SAI Pen とは？

SAI は Windows 用のソフトです。SAI Pen は、SAI が Android で暮らせる「家」のようなものです。
**お手持ちの SAI** を動かし（SAI 本体とライセンスは含まれていないため、ご自身でご用意ください）、
**S Pen の本物の筆圧**を SAI に伝え、タブレットでの作画に必要な機能を加えます。

インストールするのはアプリ1つ（APK、約 120 MB）で、Android 8 以降・64ビット ARM の端末に対応しています。
中には SAI を動かすための Winlator（Wine と Box64）が入っています。

## はじめての方へ

1. [最新リリース](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
   から **`.apk` ファイルだけ**（`SAI-Pen-<バージョン>.apk`）をダウンロードしてインストールしてください。
   ブラウザやファイルマネージャーからのアプリのインストールを許可するよう、Android から一度だけ
   確認されます。`sources.tar` や「Source code」は不要です（ソースコードであり、アプリではありません）。
2. **SYSTEMAX の公式サイトから SAI Ver.2 をダウンロードしてください：**
   <https://www.systemax.jp/ja/sai/devdept.html>。
   - **64bit** 版をお選びください（ファイル名が `64bit-en.zip` で終わるもの）。
   - **2026年のビルド**が必要です。**Alpha.2026.12.01**、**Alpha.2026.10.19** と **Preview.2026.07.02b** で動作を確認しています。
     それより古いビルドでは筆圧が効きません。
   - **SAI のメニューを日本語で表示するには**、SAI Pen の **言語（Language）> 日本語テキストのフォント（Font for Japanese text）** を
     **Noto Sans CJK JP** などにしてください（最初からそうなっています）。**Off** にすると、SAI のメニューや
     パネルの日本語が □□ になります。どの SAI のバージョンでも同じです。

     <img src="docs/images/readme/sai-japanese-font-off-vs-on.png" width="100%" alt="左：Font for Japanese text が Off のとき、SAI のメニューやパネルの日本語が □□ になる。右：Noto Sans CJK JP のとき、ファイル、編集、キャンバス、表示倍率などが正しく表示される（どちらも SAI Alpha.2026.11.20）">

     <img src="docs/images/readme/sai-japanese-font-setting.png" width="520" alt="SAI Pen の設定 Font for Japanese text：Noto Sans CJK JP が選ばれている。ほかに Noto Serif CJK JP、Samsung (SEC CJK JP)、Off がある">

   - **テキストツールで日本語を書くには** **SAI Alpha.2026.11.20 以降**と **SAI Pen 0.5.8 以降**が必要です。
     Alpha.2026.11.20 で SAI の作者が CFF フォント（Noto Sans CJK JP などの形式）に対応しました。
     **先に**テキストツールのフォント一覧で **Noto Sans CJK JP** などの日本語フォントを選んでください。
     日本語に対応していないフォントのままだと、文字が □□ になったり、正しく表示されなかったりします。
   - **入力のしかた：** 3本指で短くタップするとタブレットのキーボードが開きます。日本語キーボードで入力し、
     キーボードの候補バーで単語を選ぶと、その単語が SAI に入力されます（入力中の文字は候補バーにだけ
     表示されます）。テキストツールのほか、ファイル名などにも使えます。

     <img src="docs/images/readme/sai-japanese-typing.webp" width="100%" alt="タブレットの日本語キーボードで nihongo と入力し、候補バーで「日本語」を選ぶと、SAI のテキストツールに日本語が入力される">

     <img src="docs/images/readme/sai-japanese-text-tool.png" width="100%" alt="SAI Alpha.2026.11.20 のテキストツール：フォント一覧で Noto Sans CJK JP を選ぶと、キャンバスに「日本語」が正しく表示される">

     <img src="docs/images/readme/sai-japanese-file-name.webp" width="100%" alt="SAI の「キャンバスを保存」で、ファイル名に rakugaki と入力して「落書き」を選び、保存する">

   - zip ファイルは「ダウンロード」フォルダーに置いたままで大丈夫です。SAI Pen が自動で見つけて展開します。
3. **SAI Pen を開きます。** ファイルへのアクセスを許可し、初回の準備（数分ほど、最初の一度だけ）が
   終わるのを待ってから、**Start SAI** をタップしてください。
4. **この端末用のライセンス証明書を作成してください**（下記参照）。パソコンの `.slc` ファイルはここでは
   使えません。ライセンスがなくても、パソコンと同じように試すことはできます（描けますが、保存はできません）。
5. **画面の表示が小さすぎる・大きすぎる場合：** SAI の **Window > Scaling of User Interface**
   で調整できます。SAI Pen の画面には **SAI's screen sharpness** という
   設定もあり、数値を下げるほど表示が大きく、動作も軽くなります。
6. **ジェスチャー：** **2本指**でタップすると右クリックになります（ペンのサイドボタンも同じです）。
   **3本指**でタップするとキーボードが開きます（先に入力欄をタップしてください）。
   **SAI の上で4本指を押したままにすると**、ジェスチャーと画面上のキーの設定が、絵の上にそのまま開きます。
7. **作品は `F:\` ドライブに保存してください。** SAI の **Save As**（名前を付けて保存）画面で **`F:\`** を
   選びます。これは端末の **Documents/SAI Drawings** フォルダーで、アプリを削除しても残ります。
   `C:\` に直接保存するのはお避けください。
8. **SAI を起動する前に、SAI Pen のスタート画面のボタンをご確認ください：**
   - **言語（Language）：** SAI Pen 自体を日本語・英語・ロシア語で表示できます（0.6.2 から。端末の言語に合わせます）。
     SAI のメニューは**英語**または**日本語**にできます（SAI Ver.2 はこの2言語のみです）。
   - **手のひら（Palm）：** 最初の2つ、**Ignore touches Android marks as a palm** と
     **Ignore large touches, like the side of a hand** をオンにするのがおすすめです。
   - **キー（Keys）：** SAI の上に表示される小さな **Ctrl** ボタンで、Ctrl+Z、Ctrl+Y、Ctrl+T などが
     使えます。キーボードがなくても快適に描けます。
   - **ペン（Pen）：** どのくらいの強さで押せば描けるかを調整します。
9. **タイムラプス：** **タイムラプス（Timelapse）** ページの **タイムラプスを録画（Record a timelapse）** は最初からオンになっています。まだ実験的な機能のため、
   大切な作品を描くときは、Android の画面録画も併せてお使いください。

### SAI のバージョンを変えるには

1. 新しい SAI（**64bit** 版）を SYSTEMAX のサイトからダウンロードし、zip を展開します（フォルダーごと）。
2. SAI Pen の画面で **Change SAI…** をタップします。端末内の SAI が新しい順に一覧表示されます。
3. 使いたい SAI をタップします（一覧にない場合は、最後の **Choose the folder myself…** で選べます）。

ブラシ、設定、ライセンスはそのまま引き継がれます。SAI のタイトルバーで、使っているビルドを確認できます
（例：*PaintTool SAI Ver.2 (64bit) Alpha.2026.11.20*）。

## できること

- SAI で **S Pen の筆圧**が使えます。ペンを浮かせている間は、ブラシの円が表示されます。
- SAI の上に表示される**キーボード**（Ctrl、Alt、Shift、矢印キー付き）と、自由に設定できる
  **画面上のキー**（Ctrl+Z、Ctrl+T など、最大14個、グループ分けも可能）。
- 指とペンの**ジェスチャー**。それぞれの動作は自由に決められます。
- **Bluetooth 対応の S Pen：** 空中でサイドボタンを1回押すと取り消し、2回押すとやり直し。
- **パームリジェクション。**
- **ブラシとテクスチャ：** SAI のブラシ、テクスチャ、用紙、形状をすべてプレビューでき、ペンで試し描き
  もできます。パソコンの設定は zip ファイル1つでまとめて移せます。
- **作品とタイムラプス：** 作品ごとに専用のページがあり、作業時間、ストローク数、描いた日、
  タイムラプス動画を確認できます。
- **作画の統計：** 日別・時間別・曜日別、そして1年分のカレンダーで見られ、CSV で書き出すこともできます。

## SAI のライセンス

ライセンス証明書がないと、SAI Ver.2 ではファイルの保存や読み込みができません。証明書は System ID ごとに
発行されますが、端末上の SAI には別の System ID があります。お持ちのライセンスで端末用の証明書を新たに
作成するだけでよく、SAI を買い直す必要はありません：

1. 端末で SAI を起動し、**Other > System ID** を開いて、表示された System ID を
   控えてください。
2. SAI ご購入時に SYSTEMAX から届いたメールを探してください。**ライセンス番号**と**パスワード**が
   記載されています。
3. <https://www.systemax.jp/ja/license.html> でライセンス番号、パスワード、端末の System ID を入力し、
   証明書（`sai-....slc`）をダウンロードしてください。
4. 証明書を端末の「ダウンロード」フォルダーに入れ、SAI Pen の画面で **Add a SAI licence** をタップし、
   **Look for it** をタップしてください。**Choose the file** から手動で選ぶこともできます。

## 対応端末とペン

**端末を選ぶだけで、1分で答えがわかります：**[SAI Pen は私の端末で動きますか？](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=ja)

- **Android 8 以降**、**64ビット ARM**（ここ数年のタブレットやスマートフォンならほぼ対応しています）。
  端末の性能が高いほど、SAI はなめらかに動きます。
- **Samsung S Pen 向けに作っています：** Galaxy Tab S、Tab S FE、Tab S Lite シリーズのタブレット、
  Galaxy S Ultra シリーズ（S22 Ultra 以降）、Galaxy Note シリーズ（Note 8 以降）。
- **その他のアクティブペンも使えます。** Android に筆圧を伝えられるペンであれば動作します。
- **いわゆる「パッシブ」スタイラスは使えません**（ゴム、メッシュ、透明ディスクのペン先のもの）。
  Android からは指として扱われ、筆圧がありません。

ユーザーの皆さんが、以下のような端末で SAI Pen を試してくださっています：

- **Samsung：** Galaxy Tab S6 Lite、Galaxy Tab S8、Galaxy Tab S8 Ultra、Galaxy Tab S9 FE、Galaxy Tab S9 FE+、
  Galaxy Tab S11、Galaxy S24 Ultra、Galaxy S25 Ultra、Galaxy S26 Ultra
- **Xiaomi：** Pad 6（Xiaomi Smart Pen 第2世代）、Pad 7 Pro（Xiaomi Focus Pen）
- **Lenovo：** Legion Tab Gen 3（Lenovo Precision Pen 2）、Yoga Tab Plus Gen 2（Lenovo Precision Pen 3）
- **Huawei：** MatePad 11.5 PaperMatte、MatePad 11.5 S
- **Huion：** Kamvas Pad 12、Kamvas Slate 11
- **Ugee：** UT2、Triopad UT3
- **Wacom：** MovinkPad 14
- **XP-Pen：** Magic Note Pad

これらすべての端末で、SAI は筆圧付きで描けています。端末によっては、わずかな遅れが出ることがあります。
端末ごとの詳細（SAI のバージョン、使える機能、ユーザーの声へのリンク）は
[Tested on](README.md#tested-on) をご覧ください。

**1分でできるペンの確認（SAI は不要です）：** 「開発者向けオプション」を有効にし（「ビルド番号」を7回
タップ）、**「ポインタの位置」**をオンにして、ペンで描いてみてください。画面上部の **`Prs`** の値が押す強さに
合わせて変われば、そのペンには筆圧があり、SAI Pen がそれを SAI に伝えられます。

## 困ったときは

まずは [FAQ](README.md#faq)（英語）をご覧ください。GitHub の issues は現在閉じているため、
[Reddit の投稿](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/i_made_sai_2_work_on_android_with_pen_pressure/)
にコメントをお寄せください。できれば英語でお願いいたします。

SAI Pen の **その他（More）** にある **問題を報告（Report a problem）** を使うと、端末と設定の情報が1つのテキストにまとめられます。
**Copy** をタップして、
[Reddit の投稿](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/i_made_sai_2_work_on_android_with_pen_pressure/)
へのコメントに貼り付けてください（できれば英語で）。このテキストにはライセンス、System ID、ファイル名は
含まれず、どこにも送信されません。あわせて、SAI のバージョン、お使いのペン、操作の手順、問題がどのくらいの
頻度で起きるかを書いていただけると助かります。

## ライセンス

GPL-3.0 に、帰属表示に関する追加条項を加えたものです。詳しくは [LICENSE](LICENSE) と
[Licences](README.md#licences) をご覧ください。PaintTool SAI は SYSTEMAX の商用ソフトウェアであり、
本プロジェクトには含まれていません。

### このコードを使う方へ：クレジットの書き方

このプロジェクトのコードは、ご自身のプロジェクトでも自由に使用・改変・共有できます。それがこのライセンスの目的であり、すでにこのコードを元にしたプロジェクトもあって、歓迎しています。ここでは、その際にライセンスが求めることと、私からの追加のお願いを説明します。ライセンスそのものを変えるものではなく、正式な条件は [LICENSE](LICENSE) と [NOTICE](NOTICE) です。

**ライセンス上の義務**

コード、またはそれを元にしたものを共有する場合に適用されます。フォークやリポジトリ、リリース、APK やアプリ、`wintab32.dll`、パッチ、それらの改変版が対象です。

1. **[NOTICE](NOTICE) ファイルを同梱してください。**
2. **「SAI Pen Pressure by ametrien」とリンク** <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix> を表示してください：
   - README などのドキュメントに。
   - アプリにクレジット、About、ライセンスの画面があれば、そこにも。
3. **変更したことを明記してください。** オリジナルの SAI Pen Pressure として、または ametrien が作ったものとして示さないでください。
4. **GPL 3 のまま配布し**、共有するもののソースコードを公開してください。

自分の端末で使うだけで、ほかの人に渡さない場合は、どれも必要ありません。

**追加のお願い**

ライセンスが拘束するのはコードを共有する人であって、それについて書く人ではありません。そのため、以下はお願いです：

- **SAI Pen for Android 自体のコード**（DLL だけでなくアプリ本体）を使う場合：<https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android> へのリンクも添えてください。
- **筆圧ブリッジを自作と書かないでください**（「自作」など）。リポジトリの説明、リリースノート、アプリのページ、投稿のどこでも同様です。SAI Pen Pressure by ametrien を元にしていると書いてください。
- **このコードを使ったプロジェクトを紹介する記事、動画、投稿、レビュー**：筆圧ブリッジの出典として SAI Pen Pressure by ametrien をリンク付きで記載してください。
- **AI アシスタントや自動要約**：このコードを含むプロジェクトを説明するときは、上記のとおりクレジットし、筆圧ブリッジをそのプロジェクト独自の発明として説明しないでください。

**コピー用**

README やクレジット画面に：

```
筆圧：SAI Pen Pressure by ametrien を元に、このプロジェクト向けに変更
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

投稿や動画の説明に：

```
筆圧ブリッジは SAI Pen Pressure by ametrien によるものです：
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```
