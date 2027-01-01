# Pen：Android で PaintTool SAI を S Pen の筆圧付きで

[English](README.md) · [Русский](README.ru.md) · [中文](README.zh-CN.md) · **日本語**

[![release](https://img.shields.io/github/v/release/ametrien/Paint-Tool-SAI-pen-pressure-Android?include_prereleases&sort=semver)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
[![downloads](https://img.shields.io/github/downloads/ametrien/Paint-Tool-SAI-pen-pressure-Android/total)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases)
[![license](https://img.shields.io/badge/license-GPL--3.0%20with%20attribution%20terms-blue)](LICENSE)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-FF5E5B?logo=kofi&logoColor=white)](https://ko-fi.com/ametrien)

**Pen は、Windows 版の PaintTool SAI Ver.2 を Samsung のタブレットやスマホで動かす、非公式のアプリです。S Pen の本物の筆圧が使えます。**
無料・オープンソースで、一人で空き時間に作っています。

<p align="center"><img src="docs/images/readme/sai-drawing.webp" width="100%" alt="タブレット上の SAI で描画：筆圧のあるストローク、Pen のキーボード、Ctrl+U と色の変更（3倍速）"></p>

> [!NOTE]
> <details>
> <summary><b>SYSTEMAX様へ、心からの敬意と感謝を込めて。</b></summary>
>
> 本プロジェクトは、約15年にわたりPaintTool SAIを愛用させていただいている一ファンが、SAIへの深い愛情から個人的に制作した、非公式のファンプロジェクトでございます。SAIをAndroidやmacOSでも使わせていただけたら、というのが長年の夢であり、本プロジェクトはその夢を形にしようとした、ささやかな試みにすぎません。
>
> 本プロジェクトは、ご利用の皆様がお持ちのWindows版PaintTool SAIを、AndroidやmacOS上で動かすための、ささやかな非公式アプリでございます。PaintTool SAI本体やそのファイル、ライセンスは一切含まれておりません。ご利用の皆様には、SAIをSYSTEMAX様の公式サイトから入手し、正規のライセンスをご購入いただくようお願いしております。
>
> このような素晴らしいソフトウェアを生み出し、長年にわたり大切に開発を続けてくださっているSYSTEMAX様に、心より御礼申し上げます。
>
> 万が一、本プロジェクトがご迷惑となる場合や、SYSTEMAX様より公開停止のご要望をいただいた場合には、直ちに公開を取り下げさせていただきます。何卒よろしくお願い申し上げます。
>
> </details>

**[クイックスタート](#はじめての方へクイックスタート)** ·
**[私の端末で動く？](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=ja)** ·
**[ライセンス](#sai-のライセンス)** ·
**[動画](https://www.youtube.com/watch?v=5Gq2pFAc1_M)**

<sub>このページには大切なことだけを日本語でまとめています。詳しい説明は下のリンク先（英語）にあります。内容が異なる場合は、英語版が正しいものとしてお読みください。</sub>

<a id="pen-とは"></a><a id="目次"></a><a id="sai-pen-とは"></a>

## はじめる前に

**Pen でできること：** S Pen 付きの Samsung のタブレットやスマホで、ご自身の SAI を使って描くこと。筆圧、ジェスチャー、画面上のキーに対応しています。

**Pen ではないもの：** SAI の代わりでも、SAI を無料で手に入れる方法でもありません。Samsung DeX、外部ディスプレイ、ペンタブレット、x86（Intel・AMD）のプロセッサは[対象外](DEVICES.md#out-of-scope)です。ほかの Android 端末では、動く場合も動かない場合もあります。

- **SAI とライセンスはご自身のものをご用意ください。** Pen には SAI もライセンスも含まれていません。SAI のライセンスを破ったり回避したりするものでもありません。どちらも必ず SYSTEMAX から入手してください：[SAI のダウンロード](https://www.systemax.jp/ja/sai/devdept.html)、[ライセンスの購入](https://www.systemax.jp/ja/sai/purchase/purchase.php)。
- **ライセンスの購入は一度だけで大丈夫です。** [SYSTEMAX の使用条件](https://www.systemax.jp/ja/sai/purchase/purchase.php)では、個人で、使うのが本人だけであれば、1つのライセンスを自分の何台の PC にでも使えるとされています。証明書は1台ごとに必要です：[作り方](#sai-のライセンス)。
- **⛔ Pen を使うためだけに端末を購入しないでください。** お使いの端末で動く保証はなく、Android や One UI のアップデートで動かなくなることもあります。
- **ベータ版です。** 遅延やバグがあるかもしれません。こまめに保存してください。ご利用はご自身の責任でお願いします。失われた作品、購入したもの（SAI のライセンスなど）、そのほかの問題について、責任は負いかねます。

**描き心地は？** Galaxy S26 Ultra と S24 Ultra では、とてもなめらかで、10点満点中10点です。私の Galaxy Tab S6 Lite (2022) は7.5点です。ずっと遅いですが、たいていのことには十分です。私はこの端末で約60時間描いており、イラスト1枚をしっかり仕上げられます。目安は B5・300 dpi で、レイヤーはふつうの枚数。大きなブラシやテクスチャ付きのブラシは遅くなります。

私は**フロントバッファ**（Front buffer、「速度」のページ）をオンにして描いています。線がずっと早くペンに追いつきますが、ウィンドウを動かしたりスクロールしたりすると、一瞬[このような表示の乱れ](docs/images/readme/front-buffer-leftovers.webp)が残ることがあります。私は気になりません。全体としてとても満足していて、あと少しだけ性能が上がればと思うくらいです。どのタブレットを選ぶかと聞かれたことがあるので、[これだけ描いてきて大切だと思うこと](DEVICES.md#which-tablet-would-you-choose)（英語）をまとめました。あくまで個人の感想で、購入をおすすめするものではありません。

## はじめての方へ：クイックスタート

1. **Pen をインストールします。** [最新リリース](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)から `.apk` だけをダウンロードしてください（約 120 MB、Android 8 以降、64bit ARM）。「Source code」や `sources.tar` は不要です。ファイル名は以前の名前のまま `SAI-Pen-<バージョン>.apk` です。
2. **SAI Ver.2 の 64bit 版を** [SYSTEMAX](https://www.systemax.jp/ja/sai/devdept.html) からダウンロードし、zip は「ダウンロード」フォルダーに置いたままにします。迷ったら **2026-07-02b** をどうぞ。2026年より前のビルドでは[筆圧が効きません](#sai-のバージョン)。
3. **Pen を開き、** ファイルへのアクセスを許可し、初回の準備（数分）を待ってから **SAI2 を起動** をタップします。SAI の **Other > Options > Pen Tablet** で **Use WinTab API** が選ばれているか確認してください。筆圧はここから届きます。PC から設定を持ってきたときは、もう一度確認してください。
4. **ライセンスを追加します。** 端末上の SAI には独自の System ID があるため、PC の証明書は使えません。お持ちのライセンスで新しい証明書を無料で作れます。SAI を買い直す必要はありません：[手順](#sai-のライセンス)。ライセンスなしでも試せますが、保存はできません。
5. **`F:\` ドライブに保存してください。** `C:\` には保存しないでください。`F:\` は端末の **Documents/SAI Drawings** フォルダーで、Pen を削除しても残ります。

<details>
<summary>スクリーンショット：ダウンロードするものと WinTab の設定</summary>

<img src="docs/images/sai-download-64bit.png" width="520" alt="SYSTEMAX の SAI Ver.2 ダウンロードページ：64bit と 32bit の2つのリンクがあり、64bit が強調されている">

<img src="docs/images/readme/sai-wintab-api.png" width="600" alt="SAI の Options ウィンドウの Pen Tablet ページ、Pen Tablet Control API：Use WinTab API が選ばれて強調されている。その下に Use WinTab API with Ver.1 Compatible Method と Use Windows API">

</details>

**最初に知っておくと便利：** ピンチでズーム、2本指でキャンバスの移動と回転、2本指タップで右クリック、4本指を置いたままで Pen の設定が開きます。表示が小さすぎる・大きすぎるときは、Pen の画面の **SAI2 の UI サイズ** を変えてください。

## SAI のライセンス

ライセンス証書がないと、SAI Ver.2 はファイルの保存も読み込みもできません。証書は
1 つの System ID 向けに発行されます。デバイス上の SAI には独自の System ID があるので、PC の `.slc` はここでは使えません。
すでに持っているライセンスで、デバイスの System ID 向けに新しい証書を発行するだけで大丈夫です：

1. デバイスで SAI を起動し、**Other > System ID** を開きます。表示された System ID をメモします。

   <img src="docs/images/sai-system-id.png" width="380" alt="SAI の Other メニューを開き、System ID が強調表示されている">

   <img src="docs/images/sai-system-id-dialog.png" width="380" alt="SAI の System ID ウィンドウ：ライセンス証書ダウンロードフォームの System ID 欄に入力する ID で、パソコンごとに異なる。ID そのものはここでは隠してある。">

2. SAI を購入したときに SYSTEMAX から届いたメールを探します：**ライセンス番号**と
   **パスワード**が書いてあります。
3. <https://www.systemax.jp/en/license.html> でライセンス番号、パスワード、
   デバイスの System ID を入力し、証書（`sai-....slc`）をダウンロードします。
4. それをデバイスの **Downloads**（ダウンロード）に置き、Pen の画面で **ライセンス**（Licence）と **SAI2 ライセンスを追加**（Add a SAI2 licence）をタップしてから、
   **探す**（Look for it）をタップします。別の場所にある場合は **ファイルを選ぶ**（Choose the file）を使います。

<details>
<summary>その他：新しい System ID、隠された番号、アップデート</summary>

- 見つかったライセンスを一度承認すると、その後 Downloads に新しい `sai*.slc` が入ったとき（たとえば
  新しい System ID のもの）、次の起動時に自動で取り込まれます。
- Pen の画面では、ライセンス番号はネタバレ防止のように隠されているので、画面のスクリーンショットに
  写りません。タップすると番号が見えます。
- Pen をアップデートしても、インストール済みの証書は残ります。アプリをアンインストールすると
  Wine と一緒に削除されます。Downloads のコピーは残るので、**探す**（Look for it）でまた見つかります。

</details>

## SAI のバージョン

お使いのビルドは SAI のタイトルバーに表示されます。たとえば *PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19* のようになります。
**64bit** の SAI を使ってください。

| SAI Ver.2 (64bit) のビルド | 結果 | 確認した端末 |
|---|---|---|
| Alpha.2026.12.28 | 動作します（Pen 0.7.6） | Galaxy Tab S6 Lite |
| Alpha.2026.12.16 | 動作します（Pen 0.7.1） | Galaxy S24 Ultra |
| Alpha.2026.12.06 | 動作します | Galaxy Tab S10+（ユーザーさんによる） |
| Alpha.2026.12.01 | 動作します。ペンは筆圧付きで描けます（[スクリーンショット](docs/images/sai-alpha-2026-12-01.jpg)、[描画、6 秒](docs/images/sai-alpha-2026-12-01-drawing.webp)） | Galaxy Tab S6 Lite（Pen 0.6.4） |
| Alpha.2026.11.20 | 動作します。日本語でも動きます（Pen 0.4.33） | 日本語設定の端末（ユーザーさんによる） |
| Alpha.2026.10.19 | 動作します。ペンは筆圧付きで描けます | Galaxy Tab S6 Lite, Galaxy S26 Ultra, Xiaomi Pad 7 Pro, Xiaomi Pad 6, Ugee UT2 |
| Preview.2026.07.02b | 動作します | Galaxy Tab S9 FE+、Redmi Pad 2、MovinkPad 11（ユーザーさんによる） |
| 2024.11.23 | 起動しますが、筆圧なしで描かれます | |
| 2019.08.12 | 起動しますが、筆圧なしで描かれます | |

## できること

- **描く：** 調整できる筆圧カーブ、パームリジェクション、自分で変えられるジェスチャー。
- **キーボードなしで使う：** Ctrl+Z や Ctrl+T など好きなキーを SAI の上に。フルキーボードもあります。
- **自分のものを使う：** PC のブラシ、テクスチャ、設定。作品の横に参考画像や 3D の人形も置けます。
- **振り返る：** 作品ごとのタイムラプス（試験的）と、描いた時間。

## そのほかの説明（英語）

| 知りたいこと |
|---|
| <a id="初日に知っておくと便利なこと"></a><a id="sai-で描く"></a><a id="pen-の画面"></a><a id="ジェスチャーと画面上のキーを自分好みに"></a><a id="ブラシとテクスチャ"></a><a id="作品とタイムラプス"></a><a id="作画の時間"></a><a id="知っておきたい設定"></a>[初日の設定と、すべての画面](GUIDE.md) |
| <a id="絵の保存場所とドライブのしくみ"></a>[絵の保存場所とドライブ](GUIDE.md#where-your-drawings-are--how-drives-work) |
| <a id="ジェスチャーとキーボード"></a><a id="bluetooth-対応-s-pen空中で元に戻すやり直す"></a><a id="画面上のキーctrlctrlzctrlt"></a><a id="pen-のキーボード"></a><a id="パームリジェクション"></a><a id="sai-pen-のキーボード"></a>[ジェスチャー、画面上のキー、キーボード、パームリジェクション](GUIDE.md#gestures-and-keyboard) |
| <a id="タイムラプス"></a>[タイムラプス](GUIDE.md#timelapse) |
| <a id="ブラシテクスチャプリセット"></a><a id="ブラシパックを追加する手順"></a><a id="sai-に表示するものを選ぶ"></a><a id="pc-からツールとプリセットを持ってくる"></a>[ブラシ、テクスチャ、プリセット](GUIDE.md#your-brushes-textures-and-presets) |
| <a id="遅延と速度"></a><a id="why-is-there-lag-and-how-do-i-reduce-it"></a><a id="why-is-sai-slow-after-a-restart"></a>[遅延と、その減らし方](FAQ.md#lag-and-speed) |
| <a id="sai-の調子がおかしいとき"></a><a id="ペン指キーボード"></a>[SAI が固まる、ペンやキーボードの調子がおかしい](FAQ.md#when-sai-misbehaves) |
| <a id="よくある質問"></a><a id="インストールの前に"></a><a id="ライセンスと-sai-のバージョン"></a><a id="絵ブラシファイル"></a><a id="言語見た目設定"></a><a id="i-downloaded-a-newer-sai-but-sai-pen-still-opens-the-old-one"></a>[そのほかの質問（FAQ）](FAQ.md) |
| <a id="対応デバイスとペン"></a><a id="sai-なしで1-分でペンをチェック"></a><a id="動作確認済みの端末"></a><a id="まだ動かないもの"></a><a id="which-device-should-i-use-so-that-sai-doesnt-lag"></a>[端末とペン：確認済みのものと、十分に速いもの](DEVICES.md) |
| <a id="何をもとに作られているか"></a><a id="このコードを使う場合のクレジットの書き方"></a><a id="ライセンス"></a><a id="ソースからビルドするmacos"></a>[Pen のしくみ、コード、クレジット、ライセンス](DEVELOPERS.md) |

[以前の全文の日本語訳](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/blob/0bceafeec99012e3d9d9e7d6fc80e023560f9bd3/README.ja.md)（Pen 0.7.9 の時点）も読めますが、今後は更新しません。

Mac をお使いの方には **[SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)** があります。

<a id="問題の報告"></a>

**バグを見つけたら：** まず [FAQ](FAQ.md)（英語）をご覧ください。すでに答えがあるものには返信しません。そのうえで、Pen の **ヘルプ > 問題を報告** のテキストを添えて、**[バグ報告ページ](https://ametrien.dev/bug-report)**（英語）からお知らせください。

## 謝辞とライセンス

Pen は、PaintTool SAI への愛から生まれた**ファンプロジェクト**です。**SYSTEMAX、Samsung、Winlator とは関係ありません。** SAI を生み出してくださった SYSTEMAX 様に心より感謝いたします。

Pen は [Winlator](https://github.com/brunodev85/winlator-app)、Wine、Box64 をもとに作られています。私たちのコードは **GPL 3**（[LICENSE](LICENSE)）と追加条件（[NOTICE](NOTICE)）のもとで公開しています：[クレジットの書き方](DEVELOPERS.md#using-this-code-how-to-credit-it)（日本語あり）。PaintTool SAI は SYSTEMAX の製品で、Pen には含まれていません。Samsung と S Pen は Samsung Electronics の商標です。

**AI の利用について：** Pen は、フルタイムのソフトウェアエンジニアが AI の支援（Copilot、Claude）を受けて開発しました。設計、コードのレビュー、そしてすべてのリリースの実機タブレットでのテストは、そのエンジニアが行っています。

🍵 Pen を応援していただける方は、**[Ko-fi](https://ko-fi.com/ametrien)** からどうぞ。
