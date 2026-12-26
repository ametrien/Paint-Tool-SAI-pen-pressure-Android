# Pen：Samsung の Android タブレット・スマホで PaintTool SAI を S Pen の筆圧付きで動かす、Winlator ベースのエミュレーター（SAI のファイルは含まれていません。他の Android 端末では動く場合も、動かない場合もあります）

[English](README.md) · [Русский](README.ru.md) · [中文](README.zh-CN.md) · **日本語**

[![release](https://img.shields.io/github/v/release/ametrien/Paint-Tool-SAI-pen-pressure-Android?include_prereleases&sort=semver)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
[![downloads](https://img.shields.io/github/downloads/ametrien/Paint-Tool-SAI-pen-pressure-Android/total)](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases)
[![license](https://img.shields.io/badge/license-GPL--3.0%20with%20attribution%20terms-blue)](LICENSE)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-FF5E5B?logo=kofi&logoColor=white)](https://ko-fi.com/ametrien)

<p align="center"><img src="docs/images/readme/sai-drawing.webp" width="100%" alt="タブレット上の SAI で描画：筆圧のあるストローク、Pen のキーボード、Ctrl+U と色の変更（3倍速）"></p>

> [!NOTE]
> <details>
> <summary><b>SYSTEMAX様へ、心からの敬意と感謝を込めて。</b></summary>
>
> 本プロジェクトは、約15年にわたりPaintTool SAIを愛用させていただいている一ファンが、SAIへの深い愛情から個人的に制作した、非公式のファンプロジェクトでございます。SAIをAndroidやmacOSでも使わせていただけたら、というのが長年の夢であり、本プロジェクトはその夢を形にしようとした、ささやかな試みにすぎません。
>
> 本プロジェクトは、Windows版のPaintTool SAIをAndroidやmacOS上で動かすための、ささやかな移植版でございます。PaintTool SAI本体やそのファイル、ライセンスは一切含まれておりません。ご利用の皆様には、SAIをSYSTEMAX様の公式サイトから入手し、正規のライセンスをご購入いただくようお願いしております。
>
> このような素晴らしいソフトウェアを生み出し、長年にわたり大切に開発を続けてくださっているSYSTEMAX様に、心より御礼申し上げます。
>
> 万が一、本プロジェクトがご迷惑となる場合や、SYSTEMAX様より公開停止のご要望をいただいた場合には、直ちに公開を取り下げさせていただきます。何卒よろしくお願い申し上げます。
>
> </details>

> [!NOTE]
> **このページは英語版 [README](README.md) の翻訳で、Pen 0.6.7 の時点の内容です**（2026年12月）。
> それより新しいバージョンが出ている場合は、英語版の README をご覧ください。最新の情報はそちらにあります。
> 翻訳と英語版で内容が異なる場合は、英語版が正しいものとしてお読みください。
> ボタンや設定の名前は、Pen の日本語の画面での名前に、英語の名前を（　）で添えています。

> [!IMPORTANT]
> **Pen**（筆圧に対応した Android 版 PaintTool SAI 2。開発時の仮称：SAI Pen）**は、PaintTool SAI を Android で使えるようにする、ささやかな非公式の移植版です。
> PaintTool SAI 本体も SAI のライセンスも含まれていません**。ライセンスなしで SAI のロックを解除することも
> できません。ご自身の SAI と、SYSTEMAX から購入したライセンスをご用意ください。SAI は必ず [SYSTEMAX の公式サイト](https://www.systemax.jp/ja/sai/devdept.html)から
> ダウンロードしてください。ライセンスをまだお持ちでない方は、ぜひ[正規のライセンスをご購入](https://www.systemax.jp/ja/sai/purchase/purchase.php)いただき、
> SYSTEMAX を応援してください。

**S Pen** 付きの Samsung のタブレットやスマホで **PaintTool SAI Ver.2** を動かします。**本物の筆圧**と
**タッチジェスチャー**に対応しています：ピンチでズーム、2本指でキャンバスの移動と回転、タップで右クリックと
キーボード。**キャンバスのタイムラプス**も録画できます（試験的な機能）。無料・オープンソースです。

Pen は一番の課題である **Android の SAI で筆圧を使うこと** を解決していますが、完璧ではありません。
まだ開発中です（ベータ版のため、バージョンは 0 から始まっています）。遅延やバグ、粗いところがあるかもしれず、バージョンごとに変わる部分もあります。一人で趣味として空き時間に作っているもので、完成された製品ではありません。

> [!IMPORTANT]
> **Pen は、S Pen 付きの Samsung のタブレットとスマホ向けに開発しています。** テストできるのがこれらの端末だけだからです。**次のものは対象外です：**
>
> - Samsung DeX、外部ディスプレイ・モニター、画面ミラーリング
> - 外付けのペンタブレットや液晶ペンタブレット（USB・Bluetooth 接続）
> - 左手デバイス（ショートカットリモコン、キーパッド、ゲームコントローラー）：対応しているのは **8BitDo Micro** だけです。友人がテストしてくれたためです。Star ボタン以外のすべてのボタンが使えます（Star ボタンは、Android での 8BitDo Micro の制限により使えません）。TourBox などほかのデバイスには対応していません。私はテストできる機材を持っておらず、追加する予定もありません。
> - Intel や AMD（x86）のプロセッサで動く Android（Android-x86 や Googlebook OS を入れた PC、PC 上の Android エミュレーターなど）。今のところ x86 には対応していません。いつか対応するかもしれませんし、しないかもしれません。今の Android 端末は、ほぼすべて ARM プロセッサです。
>
> これらに向けては開発もテストもしておらず、おそらく正しく動きません。ほかの Android 端末では動く場合も、動かない場合もあります。私はテストしておらず、そこで起きる問題を直せるとはお約束できないので、ご自身の責任でお使いください。
>
> **どの端末からのバグ報告も歓迎します！** 空いた時間に見るようにしますが、その端末が手元にないので、お返事できるか、問題を直せるかはお約束できません。直せるものは直していますが、時間に限りがあり、ログを何度もやり取りすることになるかもしれません。それでもよろしければ、ぜひバグを報告してください（[問題の報告](#問題の報告)をご覧ください）。
>
> ほかの端末や環境に向けた機能のご要望をたくさんいただいていますが、**対象外**なので、お断りしています。Pen は、私が自分の Samsung 端末で絵を描くために一人で作っている、趣味のプロジェクトです。時間に限りがあるうえ、皆さんの端末や環境が手元にないので、動くかどうか、どう動くかを確かめる方法がありません。
> ご自身でフォークして、お使いの環境に合わせて変更していただくのは歓迎です（[このコードを使う場合のクレジットの書き方](#このコードを使う場合のクレジットの書き方)をご覧ください）。

> [!CAUTION]
> **⛔ Pen を使うためだけに Android のタブレットやスマホを購入しないでください！ ⛔**
>
> **お使いの端末で動く保証はありません。** Pen は私が一人で開発しており、**私の** S Pen 付きの Samsung 端末2台（Galaxy Tab S6 Lite (2022) とスマホの Galaxy S26 Ultra）と、**その端末の** Android・One UI のバージョンで動くように作っています。
> 使ってみたい方、主に新しいことを試すのが好きな技術に詳しい方にも使っていただけるよう、無料で公開しています。
>
> - ❗ 私の端末で動いても、お使いの端末で動くとは**限りません**。端末や Android・One UI のバージョン（他社の端末ならそのシステム）が違えば、動作が変わることがあります。
> - ❗ ほかの方の端末で、たとえ同じ機種で動いたとしても、お使いの端末で動くとは限りません。
> - ❗ **Android や One UI のアップデートで動かなくなることがあります。** アップデート前は動いていた場合でも同じです。
> - ❗ 端末によっては動作が遅くなることがあります。
>
> 多くの方の端末で動く可能性はありますが、**どうかこの点をご理解ください。とても大切なことです。**

> [!TIP]
> **お使いのタブレット・スマホ・ペンで動きますか？** [1分で確認できます](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=ja)：
> 端末を選ぶだけで答えがわかります（English、日本語、Русский、中文）。
>
> Pen は S Pen 付きの Samsung のタブレット・スマホ向けに開発しています。Samsung DeX、外部ディスプレイ、外付けのペンタブレット、x86 プロセッサは対象外です（上の説明をご覧ください）。

> [!NOTE]
> 🌱 **ご質問の前に、どうかこのページをお読みください。** Pen は私が一人で、無料で、空いた時間に
> 作っており、たくさんのご質問をいただきます。そのほとんどは、すでにここに答えがあります：
>
> 1. **[はじめての方へ](#はじめての方へクイックスタート)**（すぐ下）：SAI を動かすまでの手順。
> 2. **[よくある質問](#よくある質問)**：ライセンス、遅延、ペン、保存、言語など。
> 3. それでも解決しない場合は、このページ内を検索して（ブラウザの**ページ内検索**）、
>    [**問題の報告**](#問題の報告)をご覧ください。
>
> この README にすでに答えがあるご質問には、お返事いたしません。ご理解いただけますと幸いです。

## はじめての方へ：クイックスタート

SAI で描くまでの5つのステップ：

1. [最新リリース](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases/latest)
   から **`.apk` だけ**（`SAI-Pen-<バージョン>.apk`）をダウンロードしてインストールしてください。
   ブラウザやファイルマネージャーからのアプリのインストールを許可するよう、Android から一度だけ確認されます。
   `sources.tar` や GitHub の「Source code」は不要です：ソースコードであり、アプリではありません。
2. **SYSTEMAX の公式サイトから SAI Ver.2 をダウンロードしてください：** <https://www.systemax.jp/ja/sai/devdept.html>。
   - **64bit** 版をお選びください（ファイル名が `64bit-en.zip` で終わるもの）。
   - **2026年のビルド**をお使いください：**Alpha.2026.12.16**、**Alpha.2026.12.06**、**Alpha.2026.12.01**、**Alpha.2026.10.19**、**Preview.2026.07.02b** で
     動作を確認しています。それより古いビルドでは筆圧が効きません（[SAI のバージョン](#sai-のバージョン)を参照）。
     どれにするか迷ったら、ページ上部の **2026-07-02b** をどうぞ。SAI の安定版なので、いちばん安定して動くはずです。
   - zip は「ダウンロード」フォルダーに置いたままで大丈夫です：Pen が見つけて展開します。

   <details>
   <summary>スクリーンショット：64bit 版のダウンロード</summary>

   <img src="docs/images/sai-download-64bit.png" width="520" alt="SYSTEMAX の SAI Ver.2 ダウンロードページ：64bit と 32bit の2つのリンクがあり、64bit が強調されている">

   </details>

3. **Pen を開きます。** ファイルへのアクセスを許可し、初回の準備（数分、最初の一度だけ）が終わるのを
   待ってから、**SAI2 を起動**（Start SAI2）をタップしてください。
4. **この端末用のライセンス証明書を作成してください。** 端末上の SAI には独自の System ID があるため、
   パソコンの `.slc` ファイルはここでは使えません。無料で、SAI を買い直す必要はありません：
   手順は [SAI のライセンス](#sai-のライセンス)をご覧ください。ライセンスなしで先に試すこともできます：
   パソコンの SAI と同じく、ライセンスがなくても動きますが、保存はできません。
5. **作品は `F:\` ドライブに保存してください。** SAI の **Save As**（名前を付けて保存）画面で、
   ドライブの一覧から **`F:\`** を選びます。これは端末の **Documents/SAI Drawings** フォルダーで、
   アプリを削除しても残ります。`C:\` に直接保存するのは絶対にお避けください。詳しくは
   [作品の保存場所](#絵の保存場所とドライブのしくみ)をご覧ください。

### 初日に知っておくと便利なこと

1. **表示が小さすぎる・大きすぎる場合：** Pen の最初の画面で、**SAI2 を起動** の下の **SAI2 の UI サイズ** を
   タップしてください。新しくインストールした場合は 150% で始まります。
   変更は次に SAI を起動したときに反映されます。SAI にも同じ設定 **Window > Scaling of User Interface** があります。
   そこで選んだ大きさは、**Auto** に戻すまで Pen の設定より優先されます。**速度** にある **画面の精細さ** を
   低くすると、SAI が速くなることがあります。

   <details>
   <summary>今のところ見た目のよい設定と、スクリーンショット</summary>

   | 端末 | SAI の画面の精細さ | Scaling of User Interface | 見た目 |
   |---|---|---|---|
   | Galaxy Tab S9 FE+（ユーザーさんの設定） | 1600（ディスプレイ本来の値） | 150% | |
   | Galaxy S26 Ultra（作者の設定） | 1080 | 200% | [SAI](docs/images/phone-200.jpg)、[メニュー](docs/images/phone-200-menu.jpg) |

   <img src="docs/images/sai-ui-scaling.png" width="450" alt="SAI の Window メニューの Scaling of User Interface：100% から 400% までのサイズと Auto">

   </details>

2. **指のジェスチャー：** ほかのお絵描きアプリと同じようにキャンバスを動かせます：
   - 2本指で**ピンチ**すると**ズーム**イン・アウト。
   - **2本指を動かす**と、キャンバスを好きな方向に**スクロール**。
   - **2本指をひねる**と、キャンバスを**回転**。

   <img src="docs/images/readme/sai-gestures.webp" width="100%" alt="タブレットの SAI のキャンバス上の2本指：ピンチでズームイン・アウト、ひねってキャンバスを回転、そのあと左右上下に移動">

   **2本指**で同時にタップすると**右クリック**になります（ペンのサイドボタンも同じです）。**3本指**で
   タップするとキーボードが開き、ファイル名やキャンバスのサイズを入力できます：先に入力欄をタップして
   ください。3本指を動かさずに置くと、画面上のキーを表示・非表示にします。**4本指**でタップすると左側の
   サイドメニューが開き、少し置いたままにするとジェスチャーの設定が開きます。すべてのジェスチャーは
   [ジェスチャーとキーボード](#ジェスチャーとキーボード)にあります。
3. **描きながら設定を変える：SAI の上で4本指を少し置いたままに**してください。SAI の上にこの画面が開き、
   **ジェスチャー**、**画面上のキー**、**コア**のタブがあります。絵はそのままです。4本指はいつでもこの操作に
   なります。ジェスチャーのタブで別のジェスチャーにこの役割を任せたり、画面上のキーのタブで専用の **⚙**
   ボタンを追加したりもできます。

   <img src="docs/images/settings-over-sai.png" width="600" alt="SAI の上に開いた Pen の設定：Gestures、On-screen keys、Cores のタブと、ジェスチャーの一覧とそれぞれの動作。例：2本指タップ：右クリック、3本指タップ：タブレットのキーボード、3本指を置いたまま：画面上のキーの表示・非表示">

   - **キーや ⌨ がじゃまなとき：** **3本指を動かさずに置く**と、画面上のキーが SAI の上に出しているものを
     すべて隠し、もう一度同じ操作で戻ります。点や ⌨ など、1つだけ隠したいときは、画面上のキーのタブで
     その目のアイコンを使ってください。ジェスチャーのタブで、別のジェスチャーにこの役割を任せることもできます。
   - **Ctrl、Alt、Shift を押したままにする：** Pen のキーボード（**⌨**）では、Ctrl、Alt、Shift を1回
     タップすると、次のキー1つだけ押した状態になります。**2回タップすると押したままになります**：
     ペンのストロークにも効き、点灯したまま、3回目のタップで離れます。画面上のキーでは、**Held**（押したまま）
     に設定したボタン（**+ hold Ctrl** など）は、1回タップすると次のタップまで押された状態になります。
4. SAI を起動する前に、**Pen のスタート画面のボタンをご覧ください**：
   - **言語**（Language）：**Pen** 自体を英語・日本語・ロシア語で表示できます（0.6.2 から端末の言語に
     合わせます）。**SAI** のメニューは**英語**または**日本語**です。SAI Ver.2 はこの2言語のみで、
     SYSTEMAX のサイトでも同じです。
   - **手のひら**（Palm）：最初の2つ、**Android が手のひらと判定したタッチを無視**と
     **手の側面のような大きなタッチを無視**をオンにしてください。3つ目は、その2つで足りない場合以外は
     オフのままに：ストロークの直後のズームのじゃまになります。詳しくは
     [パームリジェクション](#パームリジェクション)をご覧ください。
   - **キー**（Keys）：画面上のキー。SAI の上に出る小さな **Ctrl** ボタンから、Ctrl+Z、Ctrl+Y、Ctrl+T などが
     使え、キーボードなしで描けます。オン・オフの切り替え、よく使うショートカットの追加、ボタンのグループ分け、
     Pen のキーボードを開く **⌨** や、赤い **Exit SAI**（SAI を終了）ボタンの追加ができます。
     いろいろ試して、必要なものを残してください：[画面上のキー](#画面上のキーctrlctrlzctrlt)をご覧ください。
   - **ジェスチャー**（Gestures）：標準のものは上のとおりです。それぞれの動作を変えられます。
   - **ペン**（Pen）：ペンの描き心地を設定します。**柔らかさ**（Softness）で筆圧カーブが曲がり（ペンを試せる
     小さなパッドの横にカーブが表示されます）、**その他：プリセットと細かい調整**には、用意された描き心地
     （**Normal**、**Light hand**、**Inking**、**Painting**、**Heavy hand**）と、カーブの形、ごく軽いタッチ、
     どのくらいの強さで最大の線になるかのスライダーがあります。**ペンの傾き**（最初からオン）は、SAI で
     「ペンの方向」に設定した筆や散布のブラシを、ペンに合わせて回します。

     <img src="docs/images/readme/start-pen-curve.png" width="420" alt="Pen の筆圧の設定：Softness スライダー、ペンを試すパッドの横の筆圧カーブ、プリセット Normal、Light hand、Inking、Painting、Heavy hand、スライダー Shape、Light grazes、Full line at">

   - **速度**（Speed）：動作が遅いと感じたら。いちばん効くのは次の2つです：
     - **SAI に見せるコア**（Cores SAI sees）：**おすすめ**と書かれたもの（この端末の高速コア）を選んでください。
     - **画面への描画**（Screen drawing）：**フロントバッファ**（Front buffer）はトレードオフです。線がずっと
       早く出ます：下のテストでは、ペンから線まで約 110 ms のところが約 30 ms になりました。ただ、ほかの場面で
       画面が遅れたり乱れたりすることがあります：何かをドラッグしたり、ウィンドウを動かしたり、リストを
       スクロールしたりすると、絵の一部が一瞬残ります。どのくらい目立つかは端末しだいで、ほとんど見えない
       端末もあれば、とても目立つ端末もあります。描いている最中は、あまり気にならないはずです。

       私はフロントバッファを使っていて、乱れがあってもこちらが好きです。合わない人もいると思いますし、
       それで大丈夫です：気になる場合は**標準**（Standard）に戻してください。

     **高速コア**（Fast cores）はそのままにしてください。どちらの変更も、次に SAI を起動したときに反映されます。

     <img src="docs/images/readme/start-speed.png" width="100%" alt="Pen の設定 Screen drawing が Front buffer、Cores SAI sees が 2, this device's fast cores (recommended) になっており、端末の8つのコアそれぞれにバーがある">

     <img src="docs/images/readme/front-buffer-latency.webp" width="100%" alt="ペンでジグザグを描いているところを 240 fps で撮影し、4 倍スローにしたもの。左の Standard では線がペンから約 110 ms 遅れ、右の Front buffer では約 30 ms 遅れる">

     *240 fps で撮影し 4 倍スローにした線。左：**標準**（Standard）、ペンから線まで約 110 ms。
     右：**フロントバッファ**（Front buffer）、約 30 ms。*

     <img src="docs/images/readme/front-buffer-leftovers.webp" width="100%" alt="フロントバッファで SAI の Open ウィンドウを画面上でドラッグしたところ：ウィンドウの一部のコピーが一瞬あとに残り、いくつかの部分が色つきでちらつく">

     *フロントバッファのもう一つの面：SAI の Open ウィンドウをドラッグすると、ウィンドウのかけらが一瞬
     画面に残ります。描いているときはこうなりません。*

   - **その他 > スタート画面 > 開く前に絵を表示**（More > Start screen > Show a drawing before opening it）：
     最初はオフで、絵をタップするとすぐに SAI で開きます。オンにすると、先に絵のページが表示され、
     統計、タイムラプス（あれば）、**SAI で開く**ボタンが見られます。

   これらのページにはほかにも設定があります（画面の精細さ、高速コアなど）が、最初の起動で確認するのは
   この項目です。
5. **タイムラプス：** **タイムラプス**ページの **タイムラプスを録画**（Record a timelapse）は、最初はオンに
   なっています。フレームの保存には端末の処理が少し必要なため、オフにすると SAI が少し速く、反応よく
   感じられるかもしれません：両方試してみてください。タイムラプスは**試験的な機能**です：頼りきらずに、
   大切な作品では Android の画面録画も一緒にお使いください。

**Pen の画面での作品。** **あなたの描画**（Your drawing）には、今日・最近7日間に描いた時間と、何日連続で
描いたかが表示され、**統計**ボタンがあります。**絵**（Drawings）の **すべての絵**（All drawings）には `F:\` の
作品がすべて並びます：タップするとその絵のページが開き、かかった時間、描いた日、**日ごとの統計**（日ごとの分数、
セッション数、ストローク数）、そして[タイムラプス](#タイムラプス)が見られます。**すべてのタイムラプス**
（All timelapses）には、作品ごとに1本ずつ、すべてのタイムラプス動画があります。

以上です！[タイムラプス](#タイムラプス)と[自分のブラシ](#ブラシテクスチャプリセット)については、
このあとで詳しく説明します。

<details>
<summary><b>初回起動の詳細</b>（Pen が何を、なぜ確認するか）</summary>

Pen は何かを見る前に必ず確認し、SAI とライセンスについては別々に確認します：

1. **ファイルへのアクセス。** Android から一度だけ確認されます。Pen が SAI のフォルダーを読み込み、
   作品を Documents に保存するために必要です。
2. **Wine をアプリの中に展開**します（数分、一度だけ）。
3. **SAI はどこ？** **探してもらう**（Find it for me）を選ぶと、Pen が端末のストレージを4階層まで
   （WhatsApp や Telegram などのメッセージアプリが受け取ったファイルを置く `Android/media` も）探し、
   `sai2.exe`、`sai2.ini`、`init` のあるフォルダー（または展開できる SAI の zip）を見つけます。または
   **フォルダを選ぶ**（Choose the folder）で自分で選びます。SAI には `sai2.exe` だけでなく、フォルダー全体が必要です。
4. **SAI が見つかりました。** 画面にフォルダーと **SAI2 を起動** ボタンが表示されます。SAI は自動では起動しません。
   その下の **SAI2 を変更…**（Change SAI2…）で、別の SAI（新しいものなど）に切り替えられます：
   [よくある質問](#i-downloaded-a-newer-sai-but-sai-pen-still-opens-the-old-one)をご覧ください。
5. **ライセンスは別の質問です。** **探す**（Look for it）：Pen が「ダウンロード」と SAI のフォルダーで
   `sai*.slc` ファイルを探し、見つけたものを表示して、あなたが「はい」と言ったときだけ使います。
   **ファイルを選ぶ**（Choose the file）：自分で選びます。**ライセンスなしで**（Without a licence）：
   先に SAI を試して、あとで **SAI ライセンスを追加** で追加します。

端末の外には何も送られません。Pen がファイルやライセンスをどこかへ送ることはありません。

**次回からすぐに SAI を開く**（Open SAI right away next time、SAI を起動 の下のスイッチ、最初はオフ）：
オンにすると、アプリの画面を飛ばして、アイコンから直接 SAI を起動します。オフの間は、アイコンを押すと
いつも設定のあるアプリの画面が開きます。

<img src="docs/images/sai-pen-screen.png" width="450" alt="Pen の画面：SAI の準備ができた状態で、SAI のあるフォルダー、Start SAI、Look for other SAIs、Choose the SAI folder、すぐに SAI を起動するスイッチ">

</details>

<p align="center"><img src="docs/images/readme/start-menu.png" width="420" alt="Pen のスタート画面：Good to draw と12個のボタン（Drawings、Brushes、Timelapse、Stats、Licence、Pen、Palm、Speed、Keys、Gestures、Language、More）"></p>

Mac をお使いですか？同じものを私が作っています：
**[SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)**。

▶ **[YouTube のデモ動画](https://www.youtube.com/watch?v=5Gq2pFAc1_M)**（英語）：
[0:00](https://www.youtube.com/watch?v=5Gq2pFAc1_M) Pen の画面（動画では旧名の SAI Pen） ·
[1:41](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=101s) PaintTool SAI Ver.2 の起動 ·
[2:12](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=132s) いくつかのジェスチャー ·
[2:32](https://www.youtube.com/watch?v=5Gq2pFAc1_M&t=152s) 新しいキャンバス

> [!NOTE]
> **SYSTEMAX様への敬意を込めたファンプロジェクトです。** SYSTEMAX様からご要望があれば、すぐに公開を取り下げます。

> [!WARNING]
> **非公式であり、保証はありません：** ご利用は自己責任でお願いいたします。
>
> <details>
> <summary>必ずお読みください</summary>
>
> - **非公式です。** Pen は **SYSTEMAX**（SAI の開発元）および Samsung とは**一切関係ありません**。
>   SAI が大好きで、楽しみのために作りました。
> - **お使いの端末で動く保証はありません。** 一人で管理しており、タブレット、スマホ、ペンの種類がとても多いため、
>   うまくいかないことも多くあります。**不具合はありますし、これからも出てきます。**
> - **ほとんどの機能は、ほとんどの方の端末で動くはずです**が、すべてがどこでも動くわけではありません。
> - 端末によっては**遅延がある**かもしれません。
> - **ご利用は自己責任でお願いいたします。** Pen は現状のまま提供されるもので、SAI のライセンスなどの購入、
>   失われた作品、その他使用によって生じた問題について、私は責任を負いません。
>
> </details>

<a id="sai-pen-とは"></a>

## Pen とは？

**Android タブレットにある、PaintTool SAI Ver.2 の「家」です。** SAI は Windows 用のソフトです。Pen は
SAI が Android で暮らせる場所をつくります：**お手持ちの SAI** を動かし（SAI 本体とライセンスは含まれていない
ため、ご自身でご用意ください）、**S Pen の本物の筆圧**を SAI に伝え、タブレットでの作画に必要な機能と、
SAI にはなかったいくつかの機能を加えます。

インストールするもの：アプリ1つ（APK、約 120 MB）。Android 8 以降・64ビット ARM の端末に対応しています。
中には SAI を動かす Winlator（Wine と Box64）が入っています。

## 目次

[Pen とは？](#pen-とは) ·
[クイックスタート](#はじめての方へクイックスタート) ·
[できること](#できること) ·
[よくある質問](#よくある質問) ·
[作品の保存場所](#絵の保存場所とドライブのしくみ) ·
[ジェスチャーとキーボード](#ジェスチャーとキーボード) ·
[画面上のキー](#画面上のキーctrlctrlzctrlt) ·
[パームリジェクション](#パームリジェクション) ·
[タイムラプス](#タイムラプス) ·
[ブラシ](#ブラシテクスチャプリセット) ·
[ライセンス](#sai-のライセンス) ·
[対応端末とペン](#対応デバイスとペン) ·
[動作確認済みの端末](#動作確認済みの端末) ·
[問題の報告](#問題の報告) ·
[しくみ](#何をもとに作られているか) ·
[このコードを使う方へ](#このコードを使う場合のクレジットの書き方) ·
[ライセンス一覧](#ライセンス)

> 🌱 **一人（私です！）で作っている趣味のプロジェクトです。** ご質問や不具合は
> [問題の報告](#問題の報告)をご覧ください。
>
> <details>
> <summary>新機能、0.4.19 から 0.7.5 まで</summary>
>
> 空いた時間に、[macOS 版](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)と一緒に作っています。
> Reddit での最初の公開のあと、以下の改善は皆さんのコメントや報告のおかげで生まれました。本当にありがとうございます！
>
> - **0.4.19：** パームリジェクションのスイッチ、2本指でのキャンバスの回転。
> - **0.4.20：** ホバーのないペンで、ストロークの始めに最大サイズの点が出なくなりました。
> - **0.4.21、0.4.22：** SAI のブラシ、テクスチャ、プリセットが端末の Documents に。SAI Pen の画面からブラシパックや
>   テクスチャを追加できるように。
> - **0.4.23、0.4.26：** 作品は Documents/SAI Drawings に保存され、SAI の保存画面に F: ドライブが表示され、
>   「ファイル」アプリにもすぐ表示されます。
> - **0.4.24、0.4.27：** Bluetooth キーボードが SAI で使えるように。Tab と Shift+Tab も。
> - **0.4.25、0.4.27：** 作画の統計。専用の画面と CSV ファイル付き。
> - **0.4.27：** アプリを切り替えても SAI が開いたまま、よりくっきりした画面、SAI Pen の画面のデザインを一新。
> - **0.4.28：** キーボードなしで SAI を使うための画面上のキー（Ctrl、Ctrl+Z、Enter、自分のキー）。
> - **0.4.29：** 遅延が減りました：フロントバッファと、ディスプレイの更新1回につき1フレーム
>   （設定の *Screen drawing*）。端末が描ける状態かのチェック。32ビット版の SAI を認識。
>   *Change SAI…* で端末内のすべての SAI を一覧表示。
> - **0.4.30：** 画面上のキーの新しいボタン画面が読みやすく。*Screen drawing* は初期設定で *Standard*、
>   フロントバッファはお好みで試せます。
> - **0.4.31：** タイムラプスが絵全体を残すように：長いセッションでもフレームが失われず、SAI を新しく起動しても
>   古い動画に混ざりません。絵ごとに1本の動画で、すべてのセッションが順番に入り、新しい *My timelapses* 画面で見られます。
> - **0.4.32：** 指とペンのジェスチャーそれぞれの動作を選べるように（SAI Pen の画面の *Gestures*、または SAI の上で
>   4本指を置いたまま）。たとえば2本指タップで取り消しなど。
> - **0.4.33：** SAI を日本語または英語で（初期設定は端末と同じ）。日本語・中国語・韓国語の文字が四角ではなく
>   正しく表示されます（SAI Pen の画面の *Language*）。SAI は毎回全画面で開きます。
> - **0.4.34：** パソコンの設定を一度にすべて移せるように。SAI のブラシ、テクスチャ、形状、ツールセットをプレビュー付きで
>   見られます（SAI Pen の画面の *Brushes and textures*）。*About SAI Pen*：設定したジェスチャーと作品の保存先。
>   動画を作らずにタイムラプスを破棄。SAI のプロセッサ使用量が減り、省電力モードや発熱で遅くなったときに警告。
> - **0.4.35：** 遅延が減りました：SAI には端末の高速コアと同じ数のプロセッサだけを見せるので、ストロークのどの部分も
>   高速コアで動きます（SAI Pen の画面の *Processors SAI sees*、端末のコアがバーで表示されます）。
> - **0.4.36：** Bluetooth 対応の S Pen（Galaxy S24 Ultra とそれ以前の Ultra、Tab S6〜S10 のほとんど）で、画面から離して
>   ボタンを1回押すと取り消し、2回でやり直し。Samsung の [エアアクション](#bluetooth-対応-s-pen空中で元に戻すやり直す)を使います。
> - **0.4.37：** [SAI に一覧表示するブラシとテクスチャを選べるように](#sai-に表示するものを選ぶ)。大きなコレクションでも
>   一覧が何千にもなりません。ブラシの見本が筆圧に合わせて描かれ（直線、S字カーブ、ハート）、*Try it* でそのページで
>   ツールを試し描きできます。
> - **0.4.38：** [パームリジェクション](#パームリジェクション)を改善：手のひらからペンへの余計な線が出なくなり、画面に置いた
>   手のひらが色を拾ったり点を残したりしなくなりました。2本指タップで点が残らなくなり、2本指のズーム、スクロール、
>   回転が安定しました。*Processors SAI sees* で各コアの性能を表示（いちばん速いコアが 100%）。
> - **0.5.0：** SAI Pen の画面に最近の作品。*All drawings* で作品の検索、並べ替え、スワイプ、共有、削除（タイムラプスも）。
>   作品ごとの作業時間。タイムラプスは描いている間に作られ、塗りつぶしや消しゴムによる縞がなく、名前を変えても
>   見た目から作品を見つけます。軽いタッチのための *Pen pressure* スライダー。SD カードと USB ドライブは SAI で H: 以降に。
>   *Try it* で、すべてのブラシ、テクスチャ、形状で直線、S字カーブ、ハートを描きます。赤い *Exit SAI* キー、待機中の
>   プロセッサ使用量の削減。
> - **0.5.1：** タイムラプスは、参考画像を2つ目のドキュメントとして開いていても、描いている作品を録画し、作品をファイルで
>   見分けます：もう一度開くと、新しいセッションがそのタイムラプスに続きます。作品ごとの日別の統計と *Export CSV*。
>   すべてのブラシ、テクスチャ、形状を直線、S字カーブ、ハートでプレビュー。読み込み中のヒントがジェスチャーの設定に
>   合わせて変わります。タイムラプスはまだ試験的な機能です：名前の横に ⚠。
> - **0.5.2：** SAI が自分で閉じなかったとき、SAI Pen の画面にその理由と対処法が表示されます。*Report a problem* で、
>   端末と設定の情報をまとめてコピーできます（ライセンスは含みません）。作品の時間は *Save As*、名前の変更、移動のあとも
>   ファイルについていき、間違ったタイムラプスは手動でリンクを解除できます。Ctrl+C と Ctrl+V が最初の画面上のキーに入り、
>   キーは最大12個に。新しい読み込み中のヒント：設定の場所と、SAI のどのドライブがどのフォルダーか。
>   [SAI Pen のキーボード](#sai-pen-のキーボード)がキーの色で SAI の上に浮かび、⌨ が最初のキーに。キーの ⚙ で、
>   SAI の上でキーの設定を直接開けます（Cancel と Done 付き）。3本指の長押しが変更できるジェスチャーに。
> - **0.5.3：** 最近使ったアプリでのスワイプと SAI のクラッシュを区別し、*Report a problem* に最近のクラッシュを表示。
>   SAI を最小化しても SAI Pen がクラッシュしなくなりました：SAI はすぐに戻り、**⤢ Bring SAI back** でウィンドウが
>   また全画面に。Tab が最初の画面上のキーに入り、キーは最大14個、ドラッグした順に並びます。*All timelapses* は
>   *All drawings* の中に。
> - **0.5.4：** SAI が使えるコアを10秒間すべて使い続けると（SAI が2つ使う端末で 180%）、SAI Pen は SAI がまだ応答
>   できるようにすべてのコアを使わせ、そのことを知らせます：保存して SAI を再起動してください。
>   [SAI の上のメーター](#sai-で描く)で、コアがどのくらい忙しいかを表示します（SAI の上の設定の Cores タブ）。
>   *Report a problem* は、セッションごとに数回、SAI のプロセッサ使用量を記録します。*All timelapses* はすぐに開き、
>   読み込みながら埋まっていきます。
> - **0.5.5：** [画面上のキーを自分でグループ分け](#画面上のキーctrlctrlzctrlt)、それぞれが SAI の上に別々に浮かびます
>   （Tab だけ、Ctrl+Z と Ctrl+Y、Ctrl+C と Ctrl+V など）。**⌨** は独立したボタンに。キーの設定の目のアイコンで
>   それぞれを表示・非表示にできます。*Starting SAI* は SAI の読み込みが本当に終わるまで待ってから、フェードして SAI に。
>   フロントバッファを使うとき、遅めのグラフィックチップでブラシの円の残りがずっと少なくなりました。
> - **0.5.6：** *Language* のすぐ下に *Pen pressure*：プリセット、カーブ、ペンを試すパッド。*Softness* は以前と同じく
>   いちばん上に。キーの点だけを隠す目のアイコン、SAI の上で SAI Pen の設定を開く専用の ⚙、どのジェスチャーにも
>   *Open SAI Pen's settings* を割り当て可能に。SAI のテキストツールでタブレットのフォントが使えるように。
>   アップデート後に短い *What's new*（SAI Pen の画面の下にあるバージョン番号をタップすると、もう一度見られます）。
> - **0.5.7：** 作品のページに、その横に保存された画像（name.sai2 の横の name.png）を表示し、画像やタイムラプスを共有。
>   作品ごとの時間は、ほかのドライブの作品も数えます。ペンを止めている間に SAI の一部がコアを使い続けると
>   （以前 SAI が固まっていた状態）、SAI がすべてのコアを使えるようにして応答を続けます。画面をオフ・オンしたときや
>   SAI を離れたときに、黒い画面が出なくなりました。
> - **0.5.8：** タブレットのキーボードから日本語・中国語・韓国語を入力：キーボードの候補バーで選んだ単語が SAI に
>   入力されます（テキストツール、ファイル名）。テキストツールで日本語を書くには、SAI Alpha.2026.11.20 以降と、
>   一覧から選んだ日本語フォントが必要です。
> - **0.6.0：** 新しいスタート画面：最新の作品の横に Start、そしてそれぞれ1つのページを開く12個のボタン
>   （Drawings、Brushes、Timelapse、Stats、Pen、Speed、Keys など）。最新のタイムラプス、ブラシ、テクスチャの
>   プレビュー、Stats に1週間のグラフ。タイムラプスが日本語などの名前を保つように。SAI Pen のキーボードの 🌐 キーで
>   タブレットのキーボードを開きます。ペンが離れてから 0.5 秒で指がまた効くように（以前は 1.5 秒）。
> - **0.6.1：** タブレットのキーボードからの入力が、また1文字ずつ SAI に表示されるように。どの言語でも
>   （日本語の単語も、変換中に）。大きな文字サイズでも、Stats のグラフの下の曜日が切れなくなりました。
> - **0.6.2：** SAI Pen が日本語とロシア語に対応。タブレットの言語に合わせるか、Language のページ（または Android の
>   アプリの設定）で選べます。Language のページは短い3行に：SAI Pen、SAI、日本語テキストのフォント。
> - **0.6.3：** マウスのホイールが、また Windows と同じように SAI で使えます（ズーム、パネルのスクロール、自分で決めた
>   Ctrl/Shift/Alt+ホイール）。Pen のページでホイールの各行を自分で設定することもできます。ゲームコントローラー
>   （8BitDo Micro など）をショートカットのリモコンとして：ボタンにキーや動作を割り当てるまで、何も変わりません。
>   ペンの2つ目のボタンに専用の行。Palm：ペンのあと指を無視する時間のスライダー（SAI の上の設定にも）。
>   Stats の1週間に時間と分を表示。
> - **0.6.4：** SAI でホイールのズームを逆にするオプションにチェックを入れた場合、Pen の Mouse wheel にあるスイッチで
>   ピンチの向きが正しく保たれます。スタート画面の12個のボタンがすべて一度に表示されるように。
> - **0.6.5：** SAI を閉じるときの黒いちらつきがなくなりました：グレーの「SAI を閉じました」画面が SAI Pen の画面に
>   フェードします。Speed に SAI の復元データを表示し、SAI を閉じるのが遅くなったときに手動で消去できます。
>   Brushes で SAI の設定をすべて1つの zip に保存。SAI の読み込み画面は SAI Pen の言語のままに。
> - **0.6.6：** コントローラーとマウスホイールを試験的な機能として表示。コントローラーのボタンで Shift、Ctrl、Alt だけを
>   押したままにでき、十字キーがより多くのコントローラーで使え、アナログの L2/R2 がそれぞれの行に届くように。
>   なめらかにスクロールするマウスホイールに対応。
> - **0.6.7：** 作画の振り返り：毎年1月1日に、その年の振り返りが自動で開きます（時間、ストローク、表彰台に並ぶ
>   トップの作品、アワード、描いたすべての作品）。Stats から好きな期間の振り返りも作れます。作品の小さな画像は、
>   「はい」と答えたときだけ、端末の中にだけ保存されます。All drawings をストローク数と時間で並べ替えられるように。
> - **0.6.8：** SAI を開いたまま筆圧を変えられる「ペン」タブ（SAI の上で4本指を長押し）と、キャンバスの上に浮かべる
>   小さなパネル。簡体字中国語に対応。まとめのアワードに絵の画像を表示。同じ名前の絵も、それぞれの時間を記録。
> - **0.7.0：** 画面上のキーに名前：ショートカットに一度名前を付けると（Ctrl+Z は元に戻す）、同じキーのボタンすべてに
>   表示されます。キー、名前、または両方を表示。押し続けると繰り返し。キーの大きさは小・中・大、グループは縦並びか横並び。
> - **0.7.1：** アプリの名前が **Pen** だけに（以前は SAI Pen）。不具合の修正のみ：専用ペンのある液タブで、ペンが
>   また描けるように（Huion Kamvas Slate 11、[#16](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/16)）。
>   起動後の SAI がペンやタップに反応しなくなる問題が起きにくく
>   （[#14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14)）。
> - **0.7.2：** SAI の上の参考画像ウィンドウ（Ref ボタン）：絵の横に参考画像や、ポーズを付けられる 3D の人体。
>   SAI のテキストツールで自分のフォント（[#20](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/20)）。
>   縦向きの SAI。「問題を報告」のあるヘルプボタン。ペンとマウスの両方として届くペンに気づいて、直し方を提案
>   （[#17](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/17)）。
> - **0.7.3：** 「SAI2 を起動」の下の
>   「SAI2 の UI サイズ」：新しくインストールした場合は 150%。Exit と「Pen：ライセンスと設定」では、SAI が先に未保存の絵を
>   確認します。「絵」に .psd のプレビューとキャンバスサイズを表示。SAI が応答しなくなると「SAI を閉じる」を表示し、
>   「問題を報告」に止まった場所が入ります。ズームが遅いときは（[#15](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/15)）
>   「画面の精細さ」の 1200 と、2本指のなめらかな移動（試験的）を試せます。ペンの傾き：SAI が対応するのは一部のブラシと、
>   傾けた向きだけです。修正：SAI がフリーズする原因と思われる問題
>   （[#12](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/12), [#21](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/21)）、
>   アプリの切り替え後に SAI が止まったままになる問題。SAI がタップに反応しない問題も直る可能性があります
>   （[#14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14), [#18](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/18)）。
> - **0.7.4：** フォルダに絵が何百枚もあるとき、SAI の Open ウィンドウがずっと速く表示されるように：
>   Galaxy Tab S6 Lite で絵が 235 枚の場合、約 16 秒が約 3 秒に。修正：SAI のサムネイルのファイルが壊れていると、
>   そこで「Internal state incoherence has occurred」と表示される問題。
> - **0.7.5：** SAI の起動がずっと速く：Galaxy Tab S6 Lite で約 24 秒が約 8 秒に。線がペンにより近く追従し
>   （「速度」でオフにできます）、2本指でのズームがなめらかに。SAI が固まる問題への対策は、
>   Box64 に組み込まれました。
>
> </details>

## できること

画面ごとに、詳しく見ていきます。

### SAI で描く

SAI の上に、Ctrl、Alt、Shift、矢印キー付きのキーボード。隠すと小さなボタン1つになり、好きな場所にドラッグ
できます。Ctrl+Z、Ctrl+T、Enter など、自分のキーの列も SAI の上に置けます。4本指を置いたままにすると、
SAI の上でジェスチャーとキーを変更できます。

<p align="center"><img src="docs/images/readme/sai-keys.webp" width="100%" alt="SAI の上の Pen の画面上のキー（2〜3倍速、白黒）：4本指を置いたままにすると SAI の上に設定が開き、新しいキャンバスで Ctrl+A、Ctrl+T、Ctrl+D などのキーをタップ、キーを1つの Keys ボタンに隠し、設定をもう一度開き、赤い×で SAI を閉じると保存するか聞かれる"><br>
<sub>キーと設定に目が行くよう、あえて白黒にしています。2〜3倍速。</sub></p>

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-drawing-in-sai.png" width="100%" alt="SAI の上の Pen のキーボード、ボタン1つに隠したキーボード、SAI の上で開いたジェスチャーの設定"></a><br>
<sub>原寸：<a href="docs/images/readme/sai-keyboard.png">キーボード</a> · <a href="docs/images/readme/sai-keyboard-button.png">隠したキーボード</a> · <a href="docs/images/readme/sai-settings-over-sai.png">SAI の上の設定</a></sub></p>

必要に応じて、SAI がどのくらい忙しいかをメーターで表示できます。SAI が目印のところにとどまり続けると、
Pen はより多くのコアを使わせます。

<p align="center"><img src="docs/images/readme/sai-cpu-meter.png" width="66%" alt="SAI の上のメーター：描いているときは 200% 中 55%、休んでいるときは 4%"></p>

### Pen の画面

作画時間がひと目でわかり、タブレットが描ける状態かどうかもわかります：メモリ、省電力モード、温度、
ストレージ、最近のセッションでどのくらい速く描けたか。それぞれに改善のヒント付きです。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-sai-pen-screen.png" width="100%" alt="スタート画面の作画時間と、Good to draw とタブレットのチェック"></a><br>
<sub>原寸：<a href="docs/images/readme/start-your-drawing.png">あなたの描画</a> · <a href="docs/images/readme/start-good-to-draw.png">描ける状態</a></sub></p>

### ジェスチャーと画面上のキーを自分好みに

指とペンのジェスチャーそれぞれの動作を選べます。自分のボタンを最大14個（Ctrl+Z、Ctrl+T、なんでも）、
グループに分けて、好きな色で。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-gestures-keys.png" width="100%" alt="指とペンのジェスチャー、自分で作る画面上のボタン、キーの見た目"></a><br>
<sub>原寸：<a href="docs/images/readme/gestures-fingers.png">指のジェスチャー</a> · <a href="docs/images/readme/gestures-pen.png">ペンのジェスチャー</a> · <a href="docs/images/readme/keys-buttons.png">ボタン</a> · <a href="docs/images/readme/keys-look.png">見た目</a></sub></p>

### ブラシとテクスチャ

SAI を開く前に、SAI のツール、ブラシテクスチャ、用紙、形状をすべて見られます。ペンで試し描きも
できます：SAI に近いですが、まったく同じではありません。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-brushes.png" width="100%" alt="ブラシとテクスチャの一覧と、ペンでのテクスチャの試し描き"></a><br>
<sub>原寸：<a href="docs/images/readme/brushes-browse.png">一覧</a> · <a href="docs/images/readme/brushes-try-it.png">試し描き</a></sub></p>

### 作品とタイムラプス

作品ごとにページがあります：作業時間、ストローク数、描いた日、タイムラプス。タイムラプスは描いている間に
録画され、作品ごとに1本の動画になります。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-drawings.png" width="100%" alt="作品のページと、すべてのタイムラプス"></a><br>
<sub>原寸：<a href="docs/images/readme/drawings-page.png">作品のページ</a> · <a href="docs/images/readme/timelapses-all.png">すべてのタイムラプス</a></sub></p>

### 作画の時間

SAI が前面にある間に数えます。すべての作画をまとめて：日別、時間別、曜日別、そして1年分のカレンダー。
作品ごとにも：どの日に、どのくらい描いたか。どちらも CSV で書き出せます。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-stats.png" width="100%" alt="日別・時間別・曜日別の作画時間と、1年分のカレンダー"></a><br>
<sub>原寸：<a href="docs/images/readme/stats-month.png">月</a> · <a href="docs/images/readme/stats-hours.png">時間</a> · <a href="docs/images/readme/stats-weekdays.png">曜日</a> · <a href="docs/images/readme/stats-calendar.png">カレンダー</a></sub></p>

### 知っておきたい設定

ペンをどのくらいの強さで押せば描けるか、SAI の言語、そしてジェスチャーの確認。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-settings.png" width="100%" alt="筆圧、SAI の言語、ジェスチャーの早見表、作品の保存先"></a><br>
<sub>原寸：<a href="docs/images/readme/start-pen-pressure.png">筆圧</a> · <a href="docs/images/readme/start-language.png">言語</a> · <a href="docs/images/readme/gestures-cheat-sheet.png">早見表</a> · <a href="docs/images/readme/drives-cheat-sheet.png">ドライブ</a></sub></p>

## よくある質問

Reddit でいただいた質問を、テーマ別にまとめました。質問をタップすると開きます。**ご質問の前に、どうか
ここをご覧ください：** この README にすでに答えがあるご質問には、お返事いたしません。ブラウザの
*ページ内検索*が便利です（「右クリック」「Scaling」「Wacom」などで検索）。

[インストールの前に](#インストールの前に) ·
[ライセンスと SAI のバージョン](#ライセンスと-sai-のバージョン) ·
[遅延と速度](#遅延と速度) ·
[ペン、指、キーボード](#ペン指キーボード) ·
[SAI の調子がおかしいとき](#sai-の調子がおかしいとき) ·
[作品、ブラシ、ファイル](#絵ブラシファイル) ·
[言語、見た目、設定](#言語見た目設定)

### インストールの前に

<details>
<summary><b>私のタブレットやペンで動きますか？</b></summary>

**Samsung S Pen** 向けに作り、S Pen でテストしています。ほかにも Huawei、Huion、Lenovo、Ugee、Wacom、Xiaomi、
XP-Pen の端末で使っている方がいます（[テスト済みの端末](#動作確認済みの端末)）。Android に筆圧を伝えるペンなら動くはずです：
[1分でペンを確認](#sai-なしで1-分でペンをチェック)でき、お店の中でも試せます。パッシブスタイラス
（ゴムや円盤の先端のもの）には筆圧がありません。詳しくは[対応する端末とペン](#対応デバイスとペン)をご覧ください。

**いちばん早い確認方法：** [お使いの端末で動きますか？](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/)のページで端末を選んでください。English、日本語、
Русский、中文に対応しています。

</details>

<details>
<summary><b>APK がインストールできません</b></summary>

Android は、Play ストア以外のアプリを許可したときだけインストールします：お使いのブラウザやファイルマネージャーについて
一度だけ確認されます（Settings > Apps > Special access > **Install unknown apps**、日本語の端末では「設定 > アプリ > 特別なアクセス > 不明なアプリのインストール」など）。ダウンロードするのは
`SAI-Pen-<version>.apk` だけで、`sources.tar` は不要です。Pen は Google Play にはありません：すべてのバージョンは
[GitHub のリリース](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases)にあります。

</details>

<details>
<summary><b>iPad は？ Mac は？ Linux は？</b></summary>

- **Mac：** はい、[SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix) があります。
- **iPad：** 残念ながら無理です。iPad のアプリは動作中にコードを作ること（JIT）が許されていませんが、Windows のプログラムを
  ARM チップ上で絵が描けるほど速く動かすにはそれが必要です。App Store の外で配るとなると、全員が自分でアプリに署名する必要があり、
  無料の Apple ID では7日ごとにやり直しになります。
- **Linux：** このプロジェクトの対象ではありません。

</details>

<details>
<summary><b>Pen はどこかに何かを送信しますか？</b></summary>

いいえ。端末の外には何も出ません：Pen があなたのファイルやライセンスをどこかに送ることはありません。

</details>

<details>
<summary><b>APK は安全ですか？ ウイルス対策ソフトが警告を出しました</b></summary>

とても大事な質問です。私もソフトウェアエンジニアとして、ネットからダウンロードするものには慎重です。
私の言葉を信じなくても、ご自分で確かめられる方法をまとめました。

**オープンソースです。** APK の中身はすべて、このリポジトリのコードと [THIRD_PARTY.md](THIRD_PARTY.md)
にある部品から作られています。各リリースには APK の隣にソースのアーカイブがあります。

**VirusTotal** はファイルを約 60 のウイルス対策ソフトで調べます：[Pen 0.7.2 の結果](https://www.virustotal.com/gui/file/13699707ec3883494e337ed9150951eb9ebc97b3806f4ca5f9faba29bd749293/detection)。62 のうち
60 は何も検出しませんでした（Microsoft、ESET、Malwarebytes、Symantec、Avast Mobile など）。警告を出した 2 つは、
このようなアプリによくある誤検出です：

- **Bitdefender：`Android.Riskware.Repack`。** 「Repack」は、別のアプリを変更して別の人が署名したもの、
  という意味です。そのとおりで、Pen は Winlator をもとに作られています。Bitdefender はこれをウイルスではなく、
  不要かもしれないプログラム（PUA）として扱っています。
- **Tamiza：`ML:Win64/Generic.T5`。** 「ML」は機械学習のことで、ファイルの見た目からの推測です。既知の
  ウイルスではありません。「Win64」は 64 ビットの Windows ファイルのことです。SAI を動かすため、Pen には
  Wine とその Windows ファイル（`.exe`、`.dll`）が入っています。ほかのソフトはどれも同意していません。

VirusTotal は APK の中の各ファイルも調べます。0.7.1 のときに警告が出たのは 1 つだけで、私たちの
`winhandler.exe`（69 のうち 3）でした。

**なぜ Android アプリに Windows の `.exe` が入っているのですか？** SAI は Windows のプログラムで、Wine の中で
動いています。Pen は Android アプリなので、Windows の中には手が届きません。SAI を起動したり、そのウィンドウを
見つけたり、キーを押したりできるのは、Wine の中で動くプログラムだけです。`winhandler.exe` がその補助役です。
Pen の指示を受けて、次のことをします：

- SAI を起動し、Wine の準備ができたことを Pen に伝える；
- SAI の赤い ✕ と同じ方法で SAI を閉じる（保存するか SAI が確認します。Pen の赤い **Exit SAI**）；
- 最小化されたり画面の外に出たりした SAI のウィンドウを戻す（**Bring SAI back**）；
- Android のキーボードで入力した文字を SAI に入力する（日本語なども）；
- Android でコピーした文字を SAI のクリップボードに渡す；
- Wine のプログラムを一覧し、SAI が使う CPU コアを選ぶ（SAI が固まっても端末全体が止まらないように）；
- SAI が開くリンク（ヘルプページなど）を Android のブラウザーで開く。

Pen とのやり取りは端末内部のアドレス（127.0.0.1）だけで、インターネットには接続しません。Pen のもとになった
Winlator は、ソースが公開されていない `winhandler.exe` を同梱しています。Pen はそれを一から書いた独自のものに
置き換えているので、APK 内のすべてのプログラムにソースがあります：[`winhandler/`](winhandler) フォルダー。

プログラムの一覧、文字の入力、プログラムを閉じること、CPU コアの変更。これらはマルウェアも行うため、小さな署名なしの
`.exe` ではウイルス対策ソフトの推測に引っかかりやすいのです。ここでは、Pen があなたの代わりに SAI を操作する仕組みです。

**APK 内の独自の Windows ファイルのソース：**

- `winhandler.exe`：このリポジトリの [`winhandler/`](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/tree/main/winhandler)。ビルドのたびにこのコードからコンパイルされます。
- `saistart.dll`：このリポジトリの [`saistart/`](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/tree/main/saistart)。同じようにコンパイルされます。SAI の起動を速くします。
  `winhandler.exe` がこれを SAI に読み込ませ、SAI が Wine に何千回も尋ねる質問に SAI の中で答えます。
- `wintab32.dll`、このプロジェクトの中心です。Android 上の Wine はそのままでは筆圧を受け取れないため、この DLL がないと
  SAI はどの線も同じ強さで描きます。ソース：このプロジェクトの Mac 版の [`wintab-src/`](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix/tree/main/wintab-src)。そこの DLL は APK 内のものと
  少し違う場合があります。各リリースの DLL の正確なソースは、そのリリースの `sources.tar` の `wintab-src/` にあります。

**お手元の APK は本物ですか？** [Releases](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/releases) からだけダウンロードしてください。署名証明書
（SHA-256）は次のとおりです：

`e7beb526bb86b05b0dedf131e0191b42e18a66c2ebaad9b9806d598ce0791e61`

AppVerifier などのアプリや `apksigner verify --print-certs` で確認できます。Android は同じ証明書の
アップデートしか Pen の上にインストールしないので、変更されたコピーが気づかないうちに置き換わることはありません。

</details>

### ライセンスと SAI のバージョン

<details>
<summary><b>SAI にライセンス証明書が正しくないと言われます。SAI を買い直す必要がありますか？</b></summary>

いいえ。証明書は1つのシステムID（System ID）用に作られるもので、端末上の SAI には独自のシステムIDがあるため、PC の `.slc`
はここでは使えません。お持ちのライセンスで、端末のシステムID用の新しい証明書を無料で作ってください：
[SAI のライセンス](#sai-のライセンス)。

</details>

<details>
<summary><b>SAI がクラッシュする、または起動しない（たとえばライセンスを追加したあと）</b></summary>

お使いの SAI を確認してください：タイトルバーに表示されています。たとえば *PaintTool SAI Ver.2 (64bit)
Alpha.2026.10.19* のようになります。

- **32bit の SAI：** **64bit** 版を使ってください。32bit の Windows プログラムを Android 端末で動かすのはずっと難しく、
  32bit の SAI が正しく起動しなかったという報告もありました。
- **2026年より前のビルド：** 2026年のビルドを使ってください。古いビルドは起動しますが、筆圧なしで描かれます。

[SAI のバージョン](#sai-のバージョン)をご覧ください。

</details>

<details>
<summary><a id="i-downloaded-a-newer-sai-but-sai-pen-still-opens-the-old-one"></a><b>新しい SAI をダウンロードしたのに、Pen が古いほうを開きます</b></summary>

Pen は最初に見つけた SAI を覚えていて、自分から端末をもう一度探すことはしません。
新しい SAI を（フォルダごと）展開してから、Pen の画面で **SAI2 を変更…**（Change SAI2…）をタップしてください：端末にある
すべての SAI が新しい順に表示され、使用中のものには印が付いています。使いたいものをタップするか、リストの最後にある
**自分でフォルダを選ぶ…**（Choose the folder myself…）をタップします。ブラシ、設定、ライセンスはそのまま残ります。

</details>

### 遅延と速度

<details>
<summary><a id="why-is-there-lag-and-how-do-i-reduce-it"></a><b>なぜ遅延があるのですか？ どうすれば減らせますか？</b></summary>

**理由。** SAI は PC のプロセッサー向けの Windows プログラムで、お使いの端末のプロセッサーは種類が違います（ARM）。
そのため Pen は、Windows の代わりをする Wine と、SAI のコードを動作中にお使いのプロセッサー向けに翻訳する Box64 を
通して SAI を動かしています。さらに、SAI が描く画像はすべて、仮想の画面を通ってからあなたの画面に届きます。
どの段階も少しずつ時間がかかるので、ストロークが PC と同じほど即座には感じられません。どれくらい気になるかは端末によります：
新しくて速いプロセッサーと多めの RAM があれば、遅延は少なくなります。

**減らす方法。** 試せることをいくつか挙げます：

- **0.4.35 から：** SAI には端末の高速コアだけが見えるようになっています（*速度 > SAI に見せるコア*（Speed > Cores SAI sees））。
  これは自動で設定されます。おすすめの数のままにして、*高速コア*（Fast cores）では **描画**（Drawing）を選んだままにしてください。
  理由はこの回答の最後にあります。
- **0.4.29 から：** Pen の画面の **速度**（Speed）にある **画面への描画**（Screen drawing）で、**フロントバッファ**（Front buffer）か
  **描画中だけフロントバッファ**（Front buffer while drawing）を試してください。SAI の画像が Android の
  待ち行列で待たずに直接画面に出るので、インクが早く出ます。お使いの端末で画像がちらつく、跳ねる、裂ける場合は、
  **標準**（Standard、0.4.30 からの初期設定）に戻してください。ペンを浮かせているときにブラシの円のかけらが画面に残る場合も同じです
  （大きなブラシで、新しい円のまわりに古い円の一部が残ります）：
  Galaxy Tab S6 Lite ではフロントバッファのときだけ起き、**標準** にすると消えました。
  0.5.5 からは、フロントバッファは画面の変わった部分だけをコピーするので、残る円はずっと少なくなりました。
  トレードオフです：線はずっと早く出ますが、ドラッグやスクロールのときに少し遅れや乱れが出ます。両方の
  短い動画は[はじめての方へ：クイックスタート](#はじめての方へクイックスタート)にあります。私は使っていますが、
  気になる場合は**標準**（Standard）で大丈夫です。
- Pen のスタート画面で **Good to draw** を開いてください：今 SAI を遅くしているかもしれないもの（メモリ、
  バッテリーセーバー、発熱、ストレージ）と、役立つことが表示されます。
- **SAI2 を起動**（Start SAI2）をタップする前に、**速度** の **画面の精細さ**（Screen sharpness）を下げてみてください。理論上は、描くピクセルが
  少ないほどストロークは速くなります。私の経験ではあまり変わりませんが、お使いの端末で試してみる価値はあります。何もかも大きくなりすぎたら、**SAI2 を起動** の下の
  **SAI2 の UI サイズ** で別の大きさを選んでください。
- キャンバスを小さくし、レイヤーを減らしてください。
- 描く前にほかのアプリを閉じて、SAI が使える RAM を増やしてください。
- 軽いブラシを使ってください。テクスチャや混色のあるブラシがいちばん重く、普通の丸いブラシがいちばん軽いです
  （次の質問をご覧ください）。

特定のブラシやズームなど、1つのことだけがほかよりずっと遅い場合は、
[問題の報告](#問題の報告)でどれなのか教えてください。

SAI を速くするために何を試し、何が効いて何が効かなかったか（Box64 のフラグ、コア、ARM 上の Wine）：
[SPEED.md](SPEED.md)。

<details>
<summary>なぜ SAI には高速コアだけが見えるのか（0.4.35 から）</summary>

SAI は、各ストロークを、見えているプロセッサーの数だけの部分に分けて処理します。Pen は初期設定で、
端末の高速コアと同じ数（最低2つ）を SAI に見せるようになったので、どの部分も高速コアで動けます。Galaxy Tab S6
Lite では、同じストロークで SAI が使うプロセッサーが約30%減り、いちばん遅いストロークもペンに早く追いつくように
なりました。Galaxy Tab S9 FE+ では、以前は遅れていたブラシがずっとよく動くようになったと、ユーザーの方が言っていました。
SAI の見た目や描き方は何も変わりません。

Pen の画面の **速度 > SAI に見せるコア**（Speed > Cores SAI sees）で変えられます。そこには端末のコアが表示されます
（緑が高速、黄色が低速）：別の数を選ぶか、以前のようにすべてのコアを使う **すべて**（All）を選べます。

<details>
<summary>SAI 自体の設定と、Pen 0.4.34 以前</summary>

SAI 自体にも同じ設定があります：**Other > Options > Environment** の *CPU Cores Assignment* **C**
と *Number of CPU Cores Used* です。どちらか一方を使ってください：Pen 0.4.35 以降では、SAI 自体の
設定は **A**（初期値）のままにしておきます。

0.4.34 以前では、SAI で設定してください：**C** を選び、端末の **高速** コアの数を設定し
（最低2つ。プロセッサー名と「cores」でウェブ検索してください。Galaxy Tab S6 Lite (2022) は2つ、2020年モデルは4つです）、
**OK** を押して SAI を再起動します。Pen の画面の *速度 > 高速コア*（Speed > Fast cores）では **描画**（Drawing）を
選んだままにしてください。

<img src="docs/images/sai-pen-fast-cores-drawing.png" width="450" alt="Pen の画面：高速プロセッサーコア。描画、SAI 全体、オフのうち描画を選んだ状態">

<img src="docs/images/sai-cpu-cores-c2.png" width="600" alt="SAI の Options、Environment：CPU Cores Assignment を C（使う CPU コアの数を減らす）にして、8コア中2コアを指定した状態">

</details>

</details>

</details>

<details>
<summary><b>速いストロークで遅れるブラシがあります</b></summary>

形のあるブラシ（Acrylic など）は、丸いブラシに比べて、ストロークごとに SAI 自身にずっと多くの処理をさせます：
プロセッサーを約2倍使い、インクも遅れて出ます。これは SAI 自身のブラシ描画によるもので、Pen が加えているものでは
ありません。丸いブラシ、指先（smudge）、変形、投げなわ塗りは遅れません。

</details>

<details>
<summary><b>なぜ SAI の起動にこんなに時間がかかるのですか？</b></summary>

SAI が開くまでの時間は、主にプロセッサーで決まります。**SAI2 を起動**（Start SAI2）をタップしてから
SAI が開くまでを測りました：

| 端末 | プロセッサー | いちばん速いコア | SAI の起動時間 |
|---|---|---|---|
| Galaxy S24 Ultra | Snapdragon 8 Gen 3 | Cortex-X4, 3.4 GHz | 約5秒 |
| Galaxy Tab S6 Lite (2022) | Snapdragon 720G | Cortex-A76, 2.3 GHz（高速2 + 低速6コア） | 約21秒 |

時間がかかる理由（今わかっている範囲での推測で、まだ段階ごとには測っていません）：

- **起動のほとんどは、一度に1つのコアで動きます。** Wine（Windows のプログラムを動かす層）は、自分の部品を
  1つずつ順番に起動し、それぞれが前のものを待ちます。だから大事なのはコアの数ではなく、1つのコアの速さです。
- **SAI のコードは起動のたびに翻訳されます。** SAI と Wine は PC のプロセッサー（x86）向けに作られていて、
  Box64 がそのコードを、動作中にお使いのスマホやタブレットのプロセッサー（ARM）向けに翻訳します。起動と起動の間に
  何も保存されないので、毎回これが繰り返され、遅いコアには重い作業です。
- **ストレージと RAM。** 起動時に Wine は数百メガバイトのファイルを読み込みます。安いタブレットは
  ストレージが遅く（UFS ではなく eMMC）、RAM も少ないので、ここでも時間がかかります。

**お使いの端末で SAI がどれくらいで起動するかを見積もるには**、プロセッサーのシングルコアのスコアを調べてください。
たとえば Geekbench 6 では、Snapdragon 8 Gen 3 が約2200、Snapdragon 720G が約550で、
約4分の1です。これは5秒と21秒の差に近い数字です。シングルコアのスコアが S24 Ultra の半分のプロセッサーなら、
SAI はおそらく約10秒で起動します。あくまで大まかな目安です：ストレージ、RAM、ほかに動いているものによって
少し変わります。同じシングルコアの速さが、描き心地のなめらかさも決めます：
[どの端末を使えばいいか](#which-device-should-i-use-so-that-sai-doesnt-lag)をご覧ください。

</details>

<details>
<summary><a id="which-device-should-i-use-so-that-sai-doesnt-lag"></a><b>SAI を遅延なく使うには、どの端末がいいですか？</b></summary>

**Pen のためだけに端末を購入しないでください。** ここに書いてあることは保証ではありません。Pen は一人で
Samsung 端末2台で作っており、ほかの方の端末で動いた機種でも、お使いの端末では動かない、または遅いことがあります。また、Android や One UI のアップデートで、それまで動いていても動かなくなることがあります。

これは大まかな目安で、ベンチマークではありません。主に Pen の仕組みと、少数の方からのいくつかの報告
（[テスト済みの端末](#動作確認済みの端末)）に基づいているので、あくまで推測としてお読みください。

**いちばん大事なのはプロセッサー**、特に1つのコアの速さです。SAI のコードは動作中にお使いのプロセッサー向けに
翻訳され（[なぜ遅延があるのか](#why-is-there-lag-and-how-do-i-reduce-it)をご覧ください）、SAI はストロークを主に
1つのコアで描くので、遅いコアがたくさんあるより、速いコアが1つあるほうが役に立ちます。**次に大事なのが RAM です：**
少なすぎると Android が SAI を圧迫し、ときどきカクつきます。4 GB は動きますがカクつき、6 GB なら小さな
キャンバスで問題なく、**8 GB 以上なら快適**、レイヤーの多い大きなキャンバスには 12 GB です。グラフィックチップは
ほとんど関係ありません。

| レベル | プロセッサー | 端末の例 | 使い心地 |
|---|---|---|---|
| **快適** | Snapdragon 8 Gen 2 / 8 Gen 3 / 8 Elite 以降、Dimensity 9300 / 9400 | Galaxy S26 Ultra ✓、Galaxy S25 Ultra ✓ (?)、Galaxy Tab S9 / S9+ / S9 Ultra ✓（FE 以外）、Galaxy Tab S10+ ✓ / S10 Ultra、Galaxy Tab S11 ✓、Lenovo Legion Tab Gen 3 ✓、OnePlus Pad 2 | S26 Ultra：すべてが速い |
| **良好、重いブラシで少し遅延** | Snapdragon 8 Gen 1、8s Gen 3、870 | Galaxy Tab S8 / S8+ / S8 Ultra ✓、Xiaomi Pad 7 Pro ✓、Xiaomi Pad 6 ✓、Wacom MovinkPad 14 ✓ | 動く、わずかに遅延あり |
| **普通、重いブラシで遅延** | Exynos 1380 / 1580、Snapdragon 7 シリーズ | Galaxy Tab S9 FE / FE+ ✓、Galaxy Tab S10 Lite ✓, Galaxy Tab S10 FE / FE+ ✓、Xiaomi Pad 7（Pro 以外）、Huawei MatePad 11.5 PaperMatte ✓ | 丸いブラシは問題なし、形のあるブラシは速いストロークで遅れる |
| **遅い** | Snapdragon 720G 以下、Exynos 9611、Helio、Unisoc | Galaxy Tab S6 Lite (2022) ✓、Galaxy Tab S6 Lite (2020) ✓（Exynos 9611、2022年モデルより遅い）、Ugee UT2 ✓（Helio G99）、Wacom MovinkPad 11 ✓（Helio G99）、Galaxy Tab A などの格安タブレット | 動くが、ときどき遅くなる。大きなキャンバスや 4 GB ではさらに |

✓ は、誰かがその端末で Pen を動かしたことを表します。ほかはプロセッサーだけで分類しています。どの端末を
使うにしても、筆圧のあるペンが必要です：[1分でペンを確認](#sai-なしで1-分でペンをチェック)。

</details>

<details>
<summary><b>あなたならどのタブレットを選びますか？</b></summary>

よく聞かれるのですが、正直なところ、どれがいちばんかは言えません：私自身が描いたことがあるのは Samsung の
端末だけです。自分の端末についてわかることは：

- **Galaxy Tab S6 Lite (2022)：** 少し遅いですが、Pen の初期設定どおり SAI に高速コアだけを見せていれば問題ありません
  （*速度 > SAI に見せるコア*（Speed > Cores SAI sees））。ご注意ください：同じ名前の2020年モデルはプロセッサが古く遅いため（Exynos 9611）、
  SAI もさらに遅くなります（[動作確認済みの端末](#動作確認済みの端末)）。
- **Galaxy S24 Ultra：** SAI がサクサク動きます。

古い端末でもよく動くように、コードの中でできるところはどこでも Pen を速くし続けています。
ただ、コードでできることには限界があります：SAI はエミュレーターの中で動いていて、遅いプロセッサーは遅いままです。
速さの面でも、プロセッサーのコアの使い方の面でも、Pen はもうだいたいその限界に来ていると思います。少なくとも、
私が思いつく範囲では。

タブレットでもほかの何でも、誰かに購入を勧めているわけではありません：何を買うかはご自身の判断で、ご自身の責任で
お願いします。ただ、もし私が自分用に新しいタブレットを選ぶなら、次の点を見ます：

- **速いプロセッサーコアがいくつもあること。** SAI はエミュレーターの中で動くので（Box64 が動作中にそのコードを
  翻訳します）、プロセッサーに大きな負担がかかります。また SAI は、各ストロークを見えているコアに分けて処理します。
  速いコアが多いほど、そして速いほど、遅延は少なくなります。プロセッサー名と「cores」でウェブ検索してください。
  上の質問では、端末をプロセッサーで分類しています。
- **自分が描きやすいサイズ**であること。
- **ペン。** 私にとってはこれが決め手です：Samsung の S Pen はとても軽いので大好きです。Apple の
  ペンは私にはかなり重く感じられ、長時間描くときは軽いペンのほうがずっと楽です。少なくとも私にとっては。
  ほかのメーカーでも、ペンが筆圧を伝えるなら大丈夫です：
  [1分でペンを確認](#sai-なしで1-分でペンをチェック)。

</details>

### ペン、指、キーボード

<details>
<summary><b>ペンで1回タップすると、何回もクリックしたことになります</b></summary>

SAI のペンの設定を確認してください：SAI で **Options** を開き、**Pen Tablet Control API** を見ます。
**Use WinTab API** になっているはずです。**Use WinTab API with Ver.1 Compatible Method** だと、1回のタップが
何回ものクリックになることがあります（ユーザーの方が見つけてくれました。ありがとうございます！）。**Use WinTab API** に戻して、
SAI を再起動してください。

</details>

<details>
<summary><b>右クリックはどうするのですか？</b></summary>

**2本の指で同時に画面をタップしてください**。すばやく、指を動かさずに（2本指を動かすとキャンバスが
スクロールします）。またはペンのサイドボタンを押します。右クリックはカーソルの位置で行われます。
どちらも Pen のスタート画面の **ジェスチャー**（Gestures）で変えられます。

</details>

<details>
<summary><b>USB でつないだ Wacom Intuos（やほかのペンタブレット）が SAI で何も反応しません</b></summary>

Winlator の設定の1つが、ペンを SAI から取り上げてしまっています。チェックを外してください：

1. まず SAI を閉じます（**File > Exit**）。
2. Pen の画面で **その他**（More）をタップし、次に **Winlator の設定**（Winlator settings）をタップします。
3. 左上の **☰** をタップし、次に **Settings** をタップします。
4. **Capture pointer on external mouse** のチェックを外します。
5. 右下の青い **✓** をタップして保存します。
6. Pen を完全に閉じて（最近使ったアプリからスワイプして消します）、もう一度開きます。

これでペンが SAI で筆圧付きで描けるようになります（今のところ Galaxy S26 Ultra と Infinix Note 40 で確認）。XP-Pen Magic Drawing Pad も同じ設定で直ります。Android がこのタブレットのペンを、USB でつないだペンタブレットと同じように扱うためです。

**パッドが画面と 1 対 1 で対応しないことがあります。** Infinix ではパッド全体が画面全体に対応します。
Galaxy S26 Ultra では、パッドの一部（約5分の1）だけが対応します。これはスマホの Android によるもので、
SAI の外でも起き、この設定では変わりません。ペンタブレットの形はスマホの画面とも違うので、少し引き伸ばされて
見えることがあります（ibisPaint でも同じです）。

マウスも使う場合は、マウスを使っている間はこの設定をチェックしたままにしてください：SAI でのマウスの
カーソル速度が保たれます。

</details>

<details>
<summary><b>8BitDo Micro のようなゲームコントローラーは使えますか？</b></summary>

**一部だけで、試験的な機能です。** 私はコントローラーを持っていないので、コントローラーをシミュレートして作り、
皆さんからの報告をもとに直しています。動くものもあれば、まだ動かないものもあります。

コントローラーの裏にあるスイッチで、2つのモードのどちらかを選びます：

- **Android モード**（8BitDo Micro では **D**）：Pen の画面の
  **ペン > Other devices > Controller**（Pen > Other devices > Controller）で、ボタンごとに設定します。ボタンには、キーやショートカット（Ctrl+Z など）を押す、
  押している間 Shift、Ctrl、Alt を押したままにする、クリックする、キーボードを開く、を割り当てられます。
  - **動くもの：** ボタン（A、B、X、Y、L、R、L2、R2、− と +）と、0.6.6 からは十字キー。
    Micro のユーザーの方からの報告です。
  - **動かないもの：スター（★）ボタン。** Android モードでは、コントローラーの中でターボのオン・オフを切り替えるだけで、
    端末には何も送らないので、どのアプリからも見えません。
- **キーボードモード**（**K**）：コントローラーがキーボードとして動き、キーが SAI に直接届きます。
  ここでは Pen の Controller の設定は使われません：代わりに 8BitDo の **Ultimate
  Software** アプリでボタンを設定してください。このアプリではスターボタンにもキーを割り当てられ、そのキーで何をするかは
  SAI 自体のショートカット設定で決まります。

A と B、または X と Y が入れ替わっているコントローラーもあります：ボタンが別の行の動作をする場合は、その行を設定してください。
お使いのコントローラーで動かないものがあれば、[問題の報告](#問題の報告)で、どのコントローラーのどのモードかを
教えてください。

</details>

<details>
<summary><b>2本指のズームがうまく動かない、またはまったく動きません</b></summary>

Pen の画面の **手のひら**（Palm）で、[パームリジェクション](#パームリジェクション)を確認してください：**Ignore fingers
while the pen is near, and 0.5 s after**（ペンが近くにある間と、その後 0.5 秒は指を無視）をオフにします。ペンが画面の上に浮いている間と、ストロークのあと 0.5 秒間は、
すべての指が無視されます。そのため、描いた直後にペンを持ったままピンチすると、まったくズームしないことがよく
あります。

私にとっていちばんうまくいくのは、ほかの2つをオンにして、これをオフにすることです：

- **Android が手のひらと判定したタッチを無視**（Ignore touches Android marks as a palm）：オン
- **手の側面のような大きなタッチを無視**（Ignore large touches, like the side of a hand）：オン
- **Ignore fingers while the pen is near, and 0.5 s after**：オフ

3つ目はおすすめしません：追加のチェックで、ズーム、スクロール、キャンバスの回転がしにくくなります。
ほかの2つをオンにしても、まだ手のひらでクリックされたりカーソルが動いたりする場合だけ、オンにしてください。

</details>

<details>
<summary><b>ピンチのズームが逆になります</b></summary>

2本の指を広げると縮小し、近づけると拡大しますか？ おそらく SAI の「マウスホイールでのビューの拡大と縮小の向きを
逆にする」がオンになっています。Pen はピンチをホイールの回転として SAI に送るため、SAI はピンチも逆にします。
パソコンから自分の SAI フォルダーを持ってきた場合、この設定も一緒に付いてくることがあります。

次のどちらか一方で直ります（両方は行わないでください）：

- **Pen で**（0.6.4 から）：**ペン > マウスホイール（試験的）**（Pen > Mouse wheel）を開き、
  **ピンチの拡大縮小を逆にする**（Pinch zooms the other way）をオンにします。マウスホイールの向きは SAI の設定のままです。
- **SAI で：** 上のオプションのチェックを外します。

</details>

<details>
<summary><b>ファイル名やキャンバスのサイズを入力するために、キーボードを開くには？</b></summary>

1. SAI で、入力したい欄（ファイル名、幅、高さ）をタップします。
2. **3本の指で同時に画面をタップします。** タブレットのキーボードが開きます。
3. 入力します。キーボードを閉じるには、Android の **戻る** ジェスチャーかボタンを使います。

3本指でうまくいかない場合は、**4本指でタップ**して、左のメニューから **Keyboard** を選びます。
キーボードは画面の大部分を覆うことがあり、スマホでは特にそうです：0.5.2 からは、
[Pen のキーボード](#pen-のキーボード)（画面上のキーの中の **⌨**、または 0.5.5 からは専用の
**⌨** ボタン）が、代わりに SAI の上に浮かんで表示されます。

3本指タップは、Pen のスタート画面の **ジェスチャー**（Gestures）で変えられます。

</details>

<details>
<summary><b>Ctrl、Alt やショートカットは使えますか？（変形、パース定規…）</b></summary>

- 変形、元に戻す、保存などの**コマンド**は、上にある SAI のメニューにもあるので、キーボードなしでそこからタップできます。
- **ペンを使っている間、キーを押したままにする必要があるものもあります。** たとえば SAI で
  **パース定規**を調整するには、ハンドルをドラッグする間（地平線を動かしたり回したりするため）**Ctrl** か **Alt** を
  押したままにします。タブレット自体のキーボードでは、Ctrl や Alt を押したままにできません。
- **0.4.28 から：[画面上のキー](#画面上のキーctrlctrlzctrlt)。** SAI の上の小さなボタンから、
  押したままにできる Ctrl と、Ctrl+Z、Ctrl+T、Enter などのショートカットが開き、それぞれ1回のタップで使えます。
  どれを出すかは、Pen のスタート画面の **キー**（Keys）で、または SAI の上でそれぞれの **⚙** から、自分で選べます。
  0.5.5 からは、Ctrl+Z と Ctrl+Y のような自分だけのグループも作れて、それだけで SAI の上に浮かべておけます。
- **Bluetooth キーボード**ならずっと快適です：0.4.24 からはすべてのショートカットが Shift 付きでも使え、
  0.4.27 からは Tab と Shift+Tab も使えます。

</details>

<details>
<summary><b>4本指で開くメニューには何がありますか？</b></summary>

**4本の指で同時に画面をタップすると**、左からメニューがスライドして出てきます：

- **Pen：ライセンスと設定**（Pen: licence and settings）は、SAI を閉じて Pen の画面を開きます。未保存の絵が
  あれば、SAI が先に確認します。
- **Keyboard** は、3本指タップと同じく、タブレットのキーボードを開きます。
- **Toggle Fullscreen**（全画面の切り替え）、**Magnifier**（拡大鏡）、**Exit**（SAI を閉じる。未保存の絵は SAI が先に確認）と、**Task Manager** や **Logs** など、
  Winlator 自体のツールがいくつかあります。

閉じるには、メニューの外をタップするか、メニューを左にスワイプして戻します。

</details>

### SAI の調子がおかしいとき

<details>
<summary><b>SAI が応答しなくなり、赤い ✕ を押しても何も起きません</b></summary>

まれですが、高速コアの少ない端末で起きることがあります：SAI が使ってよいすべてのコア（たとえば2つとも）を
使い切ってしまい、あなたに応える余力が残らず、赤い **✕** も反応しなくなります。Galaxy Tab S6 Lite で、
小さなスケッチに線を1本引いて元に戻したあとに、一度だけ見られました。

**0.5.4 から**、Pen は、SAI が使ってよいすべてのコアを10秒間使い続けたことに気づくと、SAI に端末の
すべてのコアを使わせ、そのことを表示します。そのとき SAI の描画が少し遅くなるかもしれません：**絵を保存して**、
SAI を閉じてからもう一度起動すると、高速コアに戻ります。また、**問題を報告**（Report a problem）には、セッションごとに数回分の
SAI のプロセッサー使用量も入るようになったので、これが起きたらぜひ送ってください。
自分で見るには、**Show how busy SAI's cores are**（SAI のコアの忙しさを表示）をオンにします：Pen の画面の **キー**（Keys）にあるほか、
SAI の上に出る設定（4本指で長押し）の **コア**（Cores）タブにもあります。SAI の上に小さなメーターが出て
（右下にあり、どこへでもドラッグできます）、SAI が忙しくなると黄色に、限界に達すると赤になります（バーの印は、
SAI が2コアを使うときは 180%）。キーを表示・非表示にするジェスチャーで、メーターも一緒に表示・非表示になります。すべてのコアを
使っても SAI が限界のままなら、Pen がそう表示します：保存して SAI を閉じてください。

1、2分たっても SAI が応答しない場合は、もう戻ってきません：最近使ったアプリから Pen をスワイプして消してください。
保存していなかったものは失われるので、こまめに保存してください。

</details>

<details>
<summary><b>SAI を閉じたら、新しいツールや設定を忘れてしまいました</b></summary>

SAI は、右上にある SAI 自身の赤い **✕**（または **File > Exit**）で閉じてください。SAI が設定を
保存するのは、自分で閉じるときだけです：追加した新しいツール、ブラシ、パネルの配置、ウィンドウの
サイズなど。代わりに Pen を閉じると（たとえば最近使ったアプリからスワイプして消すと）、SAI を起動してから
変えたものはすべて消えます。保存してあれば、絵はこれの影響を受けません。

0.4.33 からは、SAI は覚えていたサイズに関係なく、毎回全画面で開きます。

</details>

<details>
<summary><b>アプリを切り替えると、SAI が再起動したり、ブラシ、配置、ブックマークを忘れたりします</b></summary>

Android は、端末のメモリが少なくなると、バックグラウンドのアプリを閉じます。そして SAI は、正しく閉じられたときにしか
設定を保存しません。役立つこと：

- **Background protection**（バックグラウンド保護）で SAI が開いたままになります。0.4.27 から初期設定でオンです。確認するには：
  SAI を閉じ、Pen の画面のいちばん下までスクロールして **Winlator の設定**（Winlator settings）をタップし、☰ >
  **Settings** > **System** > **Enable Background Protection** を確認して、青い **✓** をタップして保存します。
- **それでもときどき閉じてしまう？** そのすぐ下に **Enable wakelock when the device is locked** があります：
  オンとオフの両方を試して、お使いの端末でどちらがよいか見てください。SAI の起動時に、Android が通知について
  確認してくることがあります：**Allow**（許可）をタップしてください。保護は通知を通して動きます。
- Settings > Apps > Pen > **Battery**：**Unrestricted**（日本語の端末では「設定 > アプリ > Pen > バッテリー：制限なし」など）。Pen を **Sleeping apps**（スリープ中のアプリ）の
  リストから外してください。
  0.5.2 からは、Pen のスタート画面の **Good to draw** で、外れているかどうか（*In the background*）がわかります。また、
  Pen の画面の外から SAI が閉じられたときは、何が閉じたのかが Pen の画面に表示されます：メモリを空けるための Android、
  最近使ったアプリでのスワイプ、アップデート、またはエラーです。
- ブラシを設定したら、SAI の **save tool settings**（ツール設定を保存）ボタンを押すか、一度 **File > Exit** で
  SAI を閉じてください。

一部のスマホ（Galaxy S26 Ultra で確認）では、それでも SAI が再起動することがあります。Samsung のタブレットでは
開いたままです。

</details>

### 絵、ブラシ、ファイル

<details>
<summary><b>SAI では絵を保存したと出るのに、端末で見つかりません</b></summary>

おそらく `C:\` にあります。これはアプリの中にしか存在しません。**File > Save As** で、
ドライブ **`F:\`** にもう一度保存してください：**マイファイル**（My Files）や **ファイル**（Files）の **Documents/SAI Drawings** に表示されます。

Pen は、`C:\users\xuser`（とその Desktop、Documents、Pictures）で見つけた絵も、SAI を閉じるときに
**Documents/SAI Drawings** にコピーします。詳しくは
[絵の保存場所](#絵の保存場所とドライブのしくみ)をご覧ください。

</details>

<details>
<summary><b>PNG で書き出したり、絵を共有したりするには？</b></summary>

**File > Save As** で、ファイルの種類に `.png` か `.jpg` を選び、ドライブ **`F:\`** に保存します。画像は
端末の **ギャラリー**（Gallery）アプリ（アルバム *SAI Drawings*）に表示され、そこから、または **マイファイル**（My Files）から
共有できます。SAI 自体の `.sai2` ファイルはギャラリーには表示されず、マイファイルにだけ表示されます。

</details>

<details>
<summary><b>ギャラリーの画像を SAI で開くには？</b></summary>

ドライブ **`G:\`** があなたのギャラリーです（0.4.31 から）：端末の `DCIM`（カメラ、スクリーンショット）と
`Pictures` フォルダが1か所にまとまっています。ドライブ **`E:\`** は端末全体で、ほかのフォルダにある画像に使えます。
または、画像を Documents/SAI Drawings にコピーして、`F:\` から開きます。

写真やスクリーンショットがたくさんある場合、`G:\` と `E:\` を開くのがとても遅く、CPU が
がんばって動いても驚かないでください：SAI の Open ウィンドウは、大きなフォルダの中のファイルを1つ残らず調べます。
Pen は `F:\` 向けに作られているので、必要な画像をそこにコピーするのがいちばん速い方法です。

</details>

<details>
<summary><b>アップデートやアンインストールのとき、絵、ブラシ、ライセンスは無事ですか？</b></summary>

- **アップデート：** 新しい APK を古いものの上からインストールします。すべてそのまま残ります。**先に絵を保存して
  SAI を閉じてください：** インストールするとすぐに SAI が閉じ、保存していないものは失われます。
- **アンインストール**すると、アプリの中のものがすべて削除されます：`C:\` にある絵と、インストール済みのライセンスです。
  `F:\` にある絵、ブラシ、ダウンロード（Downloads）にある `.slc` は残ります。再インストール後に SAI がブラシを
  表示しない場合は、下の *再インストール後に SAI のブラシが消えた* をご覧ください。

<details>
<summary>0.4.22 以前からアップデートする場合</summary>

0.4.23 より前は、SAI 自体のフォルダ（`C:\users\xuser`、その Desktop、Documents、Pictures）に保存した絵は、
アプリの中に残ります。新しい APK を古いものの上からインストールすれば残り、0.4.23 以降を初めて起動したときに
**Documents/SAI Drawings** に移動されます。ただし、アップデートに失敗して、入れ直すためにアプリをアンインストールすると、
それらは消えてしまいます。なので、まず SAI を開いて、それぞれの絵を「SAI Drawings」フォルダに保存し、
ファイルアプリでそこにあることを確認してください。

</details>

</details>

<details>
<summary><b>PC からブラシやプリセットを持ってこられますか？</b></summary>

はい：PC の SAI の `settings` フォルダを zip にして、Pen の画面で追加します。手順は
[PC からツールとプリセットを持ってくる](#pc-からツールとプリセットを持ってくる)をご覧ください。

</details>

<details>
<summary><b>再インストール後に SAI のブラシが消えた（選択ツールは使える）</b></summary>

Pen をアンインストールして入れ直すと、SAI のブラシ一覧が空のまま起動することがあります。選択や移動などの
固定ツールはあるのに、ペン、筆、エアブラシがありません。ブラシは消えていません。SAI はブラシをアプリの外、
端末の *Documents → SYSTEMAX Software Development → SAIv2 → settings* に保存していて、このフォルダーはアンインストールしても残ります。再インストール後の
SAI がそれを表示していないだけです。取り戻す方法：

1. SAI を閉じます。
2. **マイファイル**（My Files）などのファイルマネージャーで *Documents → SYSTEMAX Software Development → SAIv2* を開きます。`settings` フォルダーを長押しして
   **圧縮**（Compress。*その他* の中にある場合もあります）を選びます。zip はその場所のままにしておきます。
3. `settings` フォルダーの名前を `settings-old` に変えます。何も削除されません。
4. Pen から SAI を起動します。SAI が標準のブラシ入りの新しい `settings` フォルダーを作るので、描けるように
   なります。SAI を閉じます。
5. Pen の画面で **ブラシ**（Brushes）、**PC から設定を持ってくる**（Bring my settings from a PC）、
   **自分で選ぶ**（Choose it myself）の順にタップし、手順 2 の zip を選びます。Pen が元の設定を戻し、
   標準の設定はバックアップとして残します。
6. SAI を起動します。自分のブラシが戻っています。

防ぐには：アップデートは、新しい APK を古いものの上からインストールしてください。アップデートのために
アンインストールする必要はありません。

</details>

### 言語、見た目、設定

<details>
<summary><b>SAI を日本語で使いたい、または日本語の文字が四角や文字化けで表示される</b></summary>

Pen の画面には **言語**（Language、0.4.33 から）があり、3つの行があります：

- **Pen**（0.6.2）：Pen 自体の画面とキーを、英語、日本語、ロシア語で表示します。端末の言語に
  合わせるか、ここか Android のアプリ設定で選べます。
- **SAI のメニュー：** 初期設定では、日本語に設定された端末では日本語、それ以外では英語です。
  **English** か **日本語** を自分で選ぶこともできます。SAI のメニューはこの2つの言語しかありません。
- **日本語テキストのフォント**（Font for Japanese text）、中国語と韓国語にも使われます（レイヤー名、ファイル名、日本語のメニュー）：
  Noto Sans CJK など、Android に入っているフォントから1つ選びます。Pen は、すでに端末にあるフォントを SAI に
  指し示すだけです：フォントを同梱したり、コピーしたり、ダウンロードしたりはしません。

SAI のメニューやフォントの変更は、次に SAI を起動したときに反映されます。

**SAI のテキストツール**は独自のフォントエンジンを持っているので、この設定では変わりません。SAI
**Alpha.2026.11.20** 以降では、テキストツールで文字が表示されます（このビルドで、Android にある種類のフォントである
CFF フォントに対応しました）。それより古いビルドでは、テキストツールで入力した文字は空の四角で表示されます。
Alpha.2026.11.20 では、テキストツールを選ぶと、右下に「An exception error has occurred」と表示されることがあり、
選んだままにしていると起動のたびに表示されます。SAI はそのまま動き続けます
（作者が Galaxy Tab S6 Lite で確認）。

**テキストツールで自分のフォントを使う：** `.ttf` ファイルを **Documents/SAI Drawings/Fonts**
（SAI では `F:\Fonts`。中のフォルダも 2 階層まで使えます）に入れて、SAI を起動し直すと、テキストツールの一覧に出ます。
TrueType フォントのみです。`.otf` の多くは CFF フォントで、SAI が読めないことがあるため、Pen は入れません。
フォルダからファイルを消すと、次の起動で SAI からも消えます。

> **`.otf` のフォントしかないときは？** まずはそのままフォルダに入れてみてください。中身が TrueType の `.otf` もあり、
> その場合はそのまま使えます。テキストツールに出てこないときは、パソコンで `.ttf` に変換します。たとえば無料の
> [FontForge](https://fontforge.org) で、**File → Open** で `.otf` を開き、**File → Generate Fonts…** で
> **TrueType** を選んで保存します。変換してよいか、先にフォントのライセンスを確認してください。

日本語に設定された端末で、ユーザーの方がテストしてくれました：SAI が日本語で開き、
[すべて正しく表示されました](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4oinyuuqkh/)。ありがとうございます！

Winlator 自体の日本語用の手順は必要ありません。

</details>

<details>
<summary><b>ダークなインターフェースにするには？</b></summary>

これは SAI 自体の設定ですが、**Alpha** ビルドにしかありません：**Window > Window Color > Dark Colors**。

SYSTEMAX の[ダウンロードページ](https://www.systemax.jp/en/sai/devdept.html)には、SAI Ver.2 のビルドが2つあります：

- **Technical Preview Stable Version**（2026-07-02b）、ページの上のほう：SAI の大規模な
  改修の前の最後のビルドです。ダークカラーはありません。タイトルバーには *Preview.2026.07.02b* と表示されます。
- **Technical Preview Major Renovated Version**、ページの下のほう：新しい系統で、ダーク
  カラーがあります。ファイル名とタイトルバーに *Alpha* と入っています：**Alpha.2026.10.19** と、それ以降のすべての Alpha
  にあります。SYSTEMAX によると、このビルドで保存したファイルやショートカットキーは、古いビルドでは使えません。

<img src="docs/images/sai-title-alpha.png" width="466" alt="ダークカラーの SAI のタイトルバー：PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19 と、File、Edit、Canvas、Layer、Selection、Ruler のメニュー">


どちらも Pen で使えます。もう安定版を使っている場合は、Alpha（**64bit**）をダウンロードして展開し、
Pen の画面で **SAI2 を変更…**（Change SAI2…）をタップしてください（上の回答をご覧ください）。

<img src="docs/images/sai-dark-colors.png" width="600" alt="SAI の Window メニュー：Window Color と、Dark Colors、Light Colors">

</details>

<details>
<summary><b>「Winlator の設定」では何を変えられますか？</b></summary>

Pen は Winlator をもとに作られていて、Winlator 自体の設定の一部が今も残っています。まず SAI を閉じて
（**File > Exit**）、それから：

1. Pen の画面で **その他**（More）をタップし、次に **Winlator の設定**（Winlator settings）をタップします。
2. 左上の **☰** をタップし、次に **Settings** をタップします。
3. 必要なものを変えて、右下の青い **✓** をタップして保存します。

SAI に役立つもの：

| 設定 | 何をするか |
|---|---|
| **Cursor Speed**、**Cursor Size**、**Color** | マウスカーソルの見た目と動き |
| **Move Cursor to Touchpoint** | 指の下にカーソルが来る（Pen では初期設定でオン） |
| **Capture pointer on external mouse** | タブレットにつないだマウス用。USB でつないだ Wacom Intuos やほかのペンタブレット、XP-Pen Magic Drawing Pad ではチェックを外してください。外さないと、ペンは SAI で何も反応しません |
| **Enable Background Protection** | アプリを切り替えても SAI を開いたままにする（新しいバージョンでは初期設定でオン） |
| **Enable wakelock when the device is locked** | 画面がオフの間も SAI を動かし続ける |
| **Box64 Preset** | SAI の Windows コードをどう動かすか。何かが遅い、または壊れるのでなければ、そのままにしてください |

そこにあるほかのもの（コンテナ、ショートカット、Wine と Box64 のバージョン、ゲームコントローラー）は、Pen が
自動で設定します：変えないほうがいいです。Pen 自体の設定（画面の精細さ、パームリジェクション、
タイムラプス）は、ここではなく Pen の画面にあります。

</details>

## 絵の保存場所とドライブのしくみ

SAI はアプリの中で Wine を使って動いていて、Wine がデバイス上のフォルダにドライブ文字を割り当てます：

| SAI でのドライブ | デバイス上の場所 | 用途 |
|---|---|---|
| **`F:\`** | **Documents/SAI Drawings** | **あなたの絵。** 安全で、アプリをアンインストールしても残ります。 |
| **`E:\`** | デバイス全体 | 好きなフォルダ。たとえば `E:\Pictures`、`E:\DCIM`、`E:\Art` |
| **`G:\`** | ギャラリー（`DCIM` と `Pictures`） | 資料として開く写真やスクリーンショット |
| **`H:\`**、**`I:\`**、… | SD カードと USB ドライブ | SAI の起動時に挿さっているものがそれぞれ割り当てられます。開くことはできますが、ほとんどのタブレットでは Android が SAI にそこへの保存を許しません：`F:\` に保存してから、ファイルをコピーしてください |
| **`D:\`** | Download | 使えますが、ダウンロードを整理したときに絵が消えてしまうことがあります |
| **`S:\`** | SAI 自身のフォルダ（`sai2.exe`） | |
| **`C:\`** | アプリの中だけ | **ここには保存しないでください**：ファイルマネージャーから見えず、アンインストールすると消えます |

> **Pen は `F:\` を前提に作られています。** ほかのドライブも使えますが、画像がたくさんあるフォルダ
> （`G:\` のギャラリーや `E:\` のデバイス全体）は、開くのがとても遅く、CPU に大きな負荷がかかっても
> 不思議ではありません。ミドルレンジのスマホやタブレットではなおさらです。必要なものを
> Documents/SAI Drawings にコピーして、`F:\` から開いてください。

- `.png` と `.jpg` の画像、そしてタイムラプス動画は **ギャラリー**（アルバム *SAI
  Drawings* と *Timelapses*）に表示されます。`.sai2` と `.sai` ファイルは **マイファイル**（または **ファイル**）にだけ表示されます。
- **絵を開く**には、`F:\` から、SAI の **Recent** リストから、または Pen の画面の **絵**（Drawings）で
  絵をタップします（その中の **フォルダを開く**（Open the folder）でファイルアプリの Documents/SAI Drawings が開きます）。

<details>
<summary><b>うっかり <code>C:\</code> やデスクトップに保存してしまったら？</b></summary>

SAI の保存ウィンドウは `C:\users\xuser` で開くので、ついそこに保存しがちです。Pen があなたを守ります：

1. SAI を閉じたとき（または次に SAI が起動する前）に、Pen は `C:\users\xuser` とその Desktop、
   Documents、Pictures にある絵（`.sai2`、`.sai`、`.psd`、`.png`、`.jpg` など）を
   **Documents/SAI Drawings** に**コピー**します。
2. **元のファイルは `C:\` に残る**ので、SAI の **Recent** リストからそのまま開けます。
3. **何も上書きされません：** 同じ名前がすでにあれば、コピーは `name (2).sai2` という名前になります。コピーに
   失敗しても、何も削除されません。

</details>

<details>
<summary>その他：<code>C:\</code> の中のリンクされたフォルダと、スクリーンショット</summary>

| SAI の中 | デバイス上 |
|---|---|
| `C:\users\xuser\SAI Drawings` | Documents/SAI Drawings。`F:\` と同じ場所 |
| `C:\users\xuser\Documents\SYSTEMAX Software Development\SAIv2\settings` | Documents/SYSTEMAX Software Development/SAIv2/settings：ブラシ、テクスチャ、プリセット |

SAI の Save As（名前を付けて保存）ウィンドウで、ドライブ一覧から **`F:\`** を選びます：

<img src="docs/images/drive-f-inside-sai.jpg" width="600" alt="ドライブ一覧で F ドライブを選んだ PaintTool SAI の Save As ウィンドウ">

これは Android のファイルマネージャーで **Documents/SAI Drawings** として見えるのと同じフォルダです：

<img src="docs/images/drive-f-outside-sai.jpg" width="600" alt="内部ストレージ/Documents/SAI Drawings にある SAI Drawings フォルダを表示した Android のファイルマネージャー">

</details>

## ジェスチャーとキーボード

| ジェスチャー | 動作 |
|---|---|
| S Pen で画面に触れる | 筆圧つきで描きます。サイドボタンで右クリック |
| 指 1 本 | 指の下にカーソルを移動してクリック |
| 2 本指でタップ | 右クリック |
| 2 本指で動かす | キャンバスを好きな方向にスクロール |
| 2 本指でピンチ | ズーム |
| 2 本指でひねる | キャンバスを回転 |
| 3 本指でタップ | キーボードを開く |
| 3 本指を少しの間じっと置く | [画面上のキー](#画面上のキーctrlctrlzctrlt)を表示または非表示（0.4.28） |
| 4 本指でタップ | メニュー（キーボード、SAI を閉じる、設定） |
| 4 本指を少しの間じっと置く | ジェスチャーの設定を SAI の上にそのまま表示（0.4.32） |

**ジェスチャーの動作を変える**（0.4.32 から）：Pen のスタート画面の **ジェスチャー**（Gestures）、または SAI の上で 4 本指をじっと置きます。上のタップ、ペンのサイドボタン（画面に触れているときと浮かせているとき）、
ペンの消しゴム側は、それぞれクリック、キーボード、画面上のキー、メニュー、または Ctrl+Z などのキーに設定できます。
ほかにも自由に設定できるものがあります：2 本指と 3 本指のダブルタップ、指 1 本をじっと置く、画面の左端または右端から
内側へのスワイプ。変えられないのは 4 本指のタップと、2 本指のスクロール、ズーム、回転だけです。

**Bluetooth キーボード**では SAI のショートカットがすべて使えます（[FAQ](#よくある質問) を参照）。

### Bluetooth 対応 S Pen：空中で元に戻す・やり直す

**0.4.36 から。** S Pen が Bluetooth に対応していれば（Samsung の S Pen 設定に **エアアクション**（Air actions）がある機種：
Galaxy Note 9 ～ 20、S22 ～ S24 Ultra、Tab S6 ～ S10 のほとんどのタブレット。S25 と S26 Ultra、
Lite と FE のタブレットは非対応）、ペンを**画面から離した状態**でボタンが使えます：

| ペンを画面から離してボタン | 動作 |
|---|---|
| 1 回押す | 元に戻す（Ctrl+Z） |
| 2 回押す | やり直す（Ctrl+Y） |

Samsung は新しいアプリではこれをオフにしているので、一度だけオンにしてください：**設定 → 便利な機能 →
S Pen → エアアクション**（Settings → Advanced features → S Pen → Air actions）を開き、下にスクロールして **アプリのアクション**（App actions）へ。*オフ*（Turned off）の下の **Pen** をタップし、
スイッチをオンにします。それぞれの押し方の動作も同じ場所で変えられます。これで Pen がオンになっている
アプリの一覧に入ります。

<p align="center"><a href="docs/images/readme/"><img src="docs/images/readme/section-air-actions.png" width="100%" alt="Samsung のエアアクション設定の 3 ステップ：App actions で Turned off の下にある Pen、Pen のスイッチをオンにして 1 回押しが Undo・2 回押しが Redo、そしてオンのアプリ一覧に入った Pen"></a><br>
<sub>原寸：<a href="docs/images/air-actions-list-off.png">オフ</a> · <a href="docs/images/air-actions-sai-pen-on.png">Pen のスイッチ</a> · <a href="docs/images/air-actions-list-on.png">オン</a></sub></p>

カーソルがペンについてこなくなるくらい、ペンを**画面から十分に離して**ください。画面の近くでは
ペンはホバー状態になり、ボタンは **ジェスチャー**（Gestures）で設定した動作（標準では右クリック）になります。

## 画面上のキー：Ctrl、Ctrl+Z、Ctrl+T…

**0.4.28 から。** キーボードなしで SAI を使うために、小さな **Ctrl** ボタンが SAI の上に浮かんでいます。
好きな場所にドラッグでき、タップするとキーが開きます：

| ボタン | タップすると |
|---|---|
| **Ctrl**（押しっぱなし） | もう一度タップするまで、ペンを使っている間 Ctrl を押した状態（点灯）にします。または指を置いたままにします。パース定規のハンドル操作に |
| **Ctrl+Z**、**Ctrl+Y** | 元に戻す、やり直す |
| **Ctrl+T** | Transform（変形） |
| **Ctrl+A**、**Ctrl+D** | すべて選択、選択解除 |
| **Ctrl+U** | Hue and Saturation（色相・彩度） |
| **Enter** | 変形を確定 |
| **Tab** | SAI のパネルをすべて表示または非表示（0.5.3） |
| **⌨** | [Pen のキーボード](#pen-のキーボード)を表示または非表示（0.5.2） |
| **⤢ SAI** | SAI のウィンドウが最小化されたり、小さくなったり、タイトルバーで動かされたりしたときに、全画面に戻します（0.5.3。**+ ⤢ Bring SAI back** で追加できます。ジェスチャーの動作にもできます） |

- 開いたボタンは左の **⋮** で**移動**し、**×** で**閉じます**。
- **⚙**（0.5.2）で、ボタンの設定が SAI の上にそのまま開きます：変更はすぐに反映され、開いているキーは
  開いたままです。
- **隠す**には：小さなボタンを長押しするか、画面に**3 本指を少しの間じっと置きます**。
  同じ 3 本指でまた表示されます。0.5.2 から、3 本指の長押しはほかと同じジェスチャーになりました：
  **ジェスチャー**（Gestures）で変えられます。
- Pen のスタート画面の **キー**（Keys）で**自分好みにできます**：ボタンは最大 14 個（0.5.3 より前は 12 個）。それぞれ
  *Once*（1 回タップで 1 回押す）か *Held*（次にタップするまで押したまま）にでき、Ctrl、Alt、Shift と
  文字、数字、F1～F12、Enter、Space などを組み合わせられます。色も変えられます。
- **自分だけのグループ**（0.5.5）：**On-screen keys > Separate groups of buttons** で、最大 6 個のボタンからなる
  小さなグループを最大 8 個作れます。それぞれ単独で SAI の上に浮かび、**⋮** でドラッグします。
  **Tab** のようなボタン 1 個、**Ctrl+Z, Ctrl+Y** や **Ctrl+C, Ctrl+V** のようなペア、またはそれ以上。
  キーと一緒に表示・非表示になります。
- **単独ボタンとしての ⌨**（0.5.5）：1 回タップで Pen のキーボードを表示または非表示にします。キーを
  開く必要はありません。幅は自由に設定できます。
- **目のアイコン**（0.5.5）：キーの設定の各行の最後にあり、その項目を SAI の上に表示するか隠すかを切り替えます：
  キー、単独の ⌨、単独の赤い Exit SAI、そして各グループ。青：表示。グレーで
  斜線つき：非表示（ボタンと位置はそのまま保たれます）。
- **順番を変える**には、ボタンの **≡** を長押しして上下にドラッグする（0.5.3）か、
  **↑ ↓** を使います。Pen の画面でも、SAI の上の設定でもできます。

<a id="sai-pen-のキーボード"></a>

### Pen のキーボード

**0.5.2 から。** Pen 独自のキーボードで、画面上のキーと同じ色と不透明度です。
Android のキーボードと違って SAI の上に浮かぶので、絵が上に押し上げられません：上部のバーで好きな場所に
ドラッグでき、**×** で隠せます。

<img src="docs/images/issues/sai-pen-keyboard.png" width="600" alt="上部に画面上のキーが開き、キーボードボタンが点灯した SAI と、その下の Pen のキーボード：Esc、Tab、Shift、Ctrl、Alt、矢印キー、Del のある PC 配列">

- **開く**には、画面上のキーの中の **⌨**、単独ボタンとしての **⌨**
  （0.5.5、**On-screen keys** の中）を使うか、**ジェスチャー**（Gestures）で好きなジェスチャーに割り当てます（*Show or hide
  Pen's keyboard*）。
- **SAI 向けの PC 配列**：Esc、Tab、Ctrl、Alt、Shift、矢印キー、Del。Ctrl、Alt、Shift は、1 回
  タップで次のキーにだけ効き、2 回目のタップで押したままになり、3 回目で解除されます。
- **⌫、Del、矢印キー**は押し続けている間リピートします。

## パームリジェクション

**常にオンで、設定は不要です：** 画面に置いた手がストロークを途切れさせることはありません。ペンで
描いている間は、手のひらや指が触れても無視されます。

ペンで描いて**いない**ときに手のひらでカーソルが動いたりクリックされたりする場合は、SAI を起動する前に、
Pen の画面の **手のひら**（Palm）で追加のチェックをオンにしてください。それぞれ個別に働きます：

- **Android が手のひらと判定したタッチを無視**（Ignore touches Android marks as a palm）。デバイス自身の手のひら検出を使います。
- **Ignore fingers while the pen is near, and 0.5 s after**（ペンが近くにある間と、その後 0.5 秒は指を無視）。ペンが離れればジェスチャーは使えますが、
  ストロークの直後にズームしにくくなります：私はこれをオフにしています（[FAQ](#よくある質問) を参照）。
- **手の側面のような大きなタッチを無視**（Ignore large touches, like the side of a hand）。

<details>
<summary>スクリーンショット</summary>

<img src="docs/images/palm-rejection.png" width="450" alt="Pen の画面：パームリジェクション、それぞれのチェックは個別に働きます。3 つのスイッチ：Android が手のひらと判定したタッチを無視、ペンが近くにある間とその後 0.5 秒は指を無視、手の側面のような大きなタッチを無視。ここでは 3 つともオン。">

</details>

## タイムラプス

> [!WARNING]
> **試験的な機能です：まだ頼りにしないでください。** 0.5.0 以前では、SAI で 2 つ目のドキュメント
> （たとえば絵の横に開いた資料画像）を開いていると、タイムラプスが壊れることがありました：
> もう一方のドキュメントを録画して、あなたの絵はほとんど保存されませんでした。0.5.1 では描いている
> ドキュメントを録画しますが、タイムラプスはまだ新しい機能です：大事な絵のときは、
> バックアップとして Android の画面録画も動かしておいてください。

Pen の画面の **タイムラプス**（Timelapse）にある **タイムラプスを録画**（Record a timelapse）は、最初からオンです。ストロークのあとペンが止まると、
アプリは描いていたキャンバスビューのフレームを、画面に見えているとおりに保存します。
あとで **Make a timelapse video** を使うと、フレームが MP4 動画になり、
**Documents/SAI Drawings/Timelapses** に保存されます。**ギャラリー**の *Timelapses* アルバムにも表示されます。

0.4.31 からは **1 枚の絵につき 1 本の動画**です：絵をもう一度開くと、SAI を閉じたあとでも、
新しいセッションが同じ動画に追加されます。セッションが絵の続きかどうか Pen が判断できないときは、確認してきます。
Pen の画面の **すべての絵**（All drawings）の下にある **すべてのタイムラプス**（All timelapses）では、
絵ごとにカードが表示されます：タップすると動画が再生されます。すべての絵と同じく、カードを長押しで
選択し、ほかのカードをタップして追加でき、**削除**（Delete）を押すと一度確認したうえでそれらのタイムラプスを削除します
（絵そのものは残ります）。
0.4.31 より前に作った動画はフォルダに残ります。

<details>
<summary>その他：キャンバス全体の正面動画、速度、しくみ</summary>

- **キャンバス全体の正面動画：** **View > New Floating View** を開き、ウィンドウに合わせて
  （**Ctrl+0**）その中で描きます：タイムラプスはそのビューを録画します。ビューごとに 1 本の動画になります。
- **速度：** フレームはストロークとストロークの間に撮られます。Galaxy Tab S6 Lite では、録画オンで描いても
  オフのときとほぼ同じ速さでした。
- このアイデアは cromachina さんの art-timelapse から来ています。
  Windows と Linux 向けの SAI 用タイムラプスツールです（[ライセンス](#ライセンス) を参照）。

</details>

## ブラシ、テクスチャ、プリセット

SAI はブラシ、テクスチャ、ツール、プリセットを、デバイスの
**Documents/SYSTEMAX Software Development/SAIv2/settings** に保存します。Windows と同じ場所です。
Pen をアンインストールしても残ります。Pen の画面の **ブラシ**（Brushes）では SAI にあるものが表示され、
**テクスチャとブラシ形状を追加**（Add textures and brush shapes）、**PC から設定を持ってくる**（Bring my settings from a PC）、**フォルダを開く**（Open the folder）があります。

### ブラシパックを追加する手順

1. **パックの `.zip` をデバイスに入れます：** デバイスで直接ダウンロードするか、パソコンから送ります（USB
   ケーブル、Google ドライブ、Quick Share、メール、メッセンジャー）。
2. **Pen を開き**（先に SAI を閉じてください）、**ブラシ**（Brushes）をタップします。
3. **テクスチャとブラシ形状を追加**（Add textures and brush shapes）をタップして `.zip` を選びます（バラの `.bmp` 画像でも使えます）。
4. **Pen が見つけたものを確認して、追加**（Add）**をタップします。** 画像は SAI のフォルダに振り分けられます。SAI に
   すでにある画像はそのまま残り、取り込まれるのは `.bmp` と `.ini` ファイルだけで、プログラムは決して取り込まれません。
5. **SAI2 を起動**して、選びます：

   | 追加したもの | SAI で選ぶ場所 |
   |---|---|
   | ブラシテクスチャ | ブラシを選び、その設定の **[ No Texture ]** リスト |
   | ブラシ形状 | ブラシを選び、その設定の **[ Simple Circle ]** リスト |
   | 用紙テクスチャ | Layer Effect の **Paper** |
   | 散布の形 | **Scatter** ツール |

<details>
<summary>手順のスクリーンショット</summary>

<img src="docs/images/sai-pen-brushes.png" width="450" alt="Pen の画面：ライセンス番号は粒で隠されている。SAI の中身：ブラシテクスチャ 344、用紙テクスチャ 475、ブラシ形状 539、散布の形 410、ツール 72。フォルダの場所。ブラシやテクスチャを追加。フォルダを開く">

<img src="docs/images/brushes-add-dialog.png" width="300" alt="SAI に追加：ブラシテクスチャ 1、用紙テクスチャ 1。SAI にすでに同じ名前である画像はそのまま残ります。キャンセル、追加">

SAI と同じ名前のフォルダ（`brushtex`、`papertex`、`scatter`、`blotmap`、
`bristle`、`brshape`）に入っていない画像は、先に質問されます：ブラシテクスチャ、用紙テクスチャ、ブラシ形状、
散布の形のどれですか？ たいていパックの説明に書いてあります。

<img src="docs/images/brushes-added.png" width="300" alt="SAI に追加しました：ブラシテクスチャ 1、用紙テクスチャ 1。使うには SAI を起動してください。OK">

</details>

### SAI に表示するものを選ぶ

**0.4.37 から。** 大きなコレクションを入れると、SAI のテクスチャや形のリストが何千件にもなります。使うものだけ
残しましょう：

1. Pen の画面の **ブラシ**（Brushes）で、**ブラシテクスチャ**（Brush textures）、**用紙テクスチャ**（Paper textures）、
   **ブラシ形状**（Brush shapes）、**散布の形**（Scatter shapes）のどれかをタップします。その種類でブラウザが開きます。
2. **Select** をタップし（または画像を長押しし）、片付けたいものをタップします。**すべて**（All）は表示中のものをすべて選ぶので、
   たとえばチョーク系をまとめて選びたいときは先に検索します。**なし**（None）で選択を解除します。
3. **Hide from SAI** をタップします。SAI を起動し直すと、リストから消えています。

**SAI の中身**（In SAI）の隣の **Hidden** に、隠したものが一覧されます：選んで **Show in SAI** をタップすると
元に戻ります。画像それぞれのページにも同じボタンがあります。隠そうとしたテクスチャや形を使っている
ツールがあれば、Pen が先にどのツールかを教えてくれます。

何も削除されません：隠した画像は `.ini` と一緒に
**Documents/SYSTEMAX Software Development/SAIv2/hidden-from-sai** に移動します。`settings` の隣にあり、SAI が
見に行かない場所です。同じパックをもう一度追加しても、隠したものは戻りません。パックによっては同じ画像を
複数の種類（ブラシテクスチャ、用紙、ブラシ形状）に入れていることがあります：要らない種類ごとに
隠してください。

### PC からツールとプリセットを持ってくる

1. PC のエクスプローラーで **Documents > SYSTEMAX Software Development > SAIv2** を開き、
   `settings` を右クリックして **Send to > Compressed (zipped) folder**（送る > 圧縮 (zip 形式) フォルダー）を選びます。
2. `settings.zip` をデバイスに送ります。
3. Pen の画面で **ブラシ**（Brushes）をタップし、**PC から設定を持ってくる**（Bring my settings from a PC）をタップします：**探す**（Look for it）で
   `settings.zip` が見つかります。自分で選んでもかまいません。SAI の今の設定と置き換わります。
   デバイスの古い設定は、その隣に `settings-before-` と日付の名前で残ります。
4. SAI を起動します。PC のウィンドウサイズも一緒に来ていますが、全画面で開きます。

<details>
<summary>その他：手作業でのやり方と、テストした内容</summary>

**手作業で。** Pen の画面の **フォルダを開く**（Open the folder）で、ファイルアプリでフォルダが開きます。パックの `.bmp`
と `.ini` ファイルは `settings` の中の同じ名前のフォルダに入れます（`blotmap`、`bristle`、
`brshape` は `brushfom` の中にあります）。PC の `settings` フォルダは、今あるものと入れ替えます。
2 つを混ぜずに、まるごと入れ替えてください：SAI はツールに番号を付けているので、2 セットを混ぜると
ツールパネルがおかしくなることがあります。新しいファイルは SAI を起動し直すと表示されます。

**テスト**は Galaxy Tab S6 Lite で行いました。別のパソコンの settings フォルダ（ツール、ブラシの
値、ウィンドウも一緒に来ました）と、r/PaintToolSAI の
[Brush Collection](https://www.reddit.com/r/PaintToolSAI/comments/1qb1dix/brush_collection_updated/)
を使いました：2,195 個のテクスチャとブラシ形状（611 MB）がすべて SAI に表示され、SAI は
それらがないときと同じく約 8 秒で使えるようになります。コレクションに入っている `SaiBristleCorrector.exe` は Windows の
プログラムで、必要ありません。

![Galaxy Tab S6 Lite の SAI：Brush Collection のテクスチャを使ったストロークと、ブラシ形状を使ったストローク](docs/images/sai-brushes.jpg)

0.4.21 の初回起動時に、アプリの中に SAI がすでに持っていた設定をそのフォルダに移しました。先に
そこへ `settings` フォルダを置いていた場合はそちらが使われ、アプリの中にあったものは
バックアップとしてアプリの中に残ります。

</details>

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
4. それをデバイスの **Downloads**（ダウンロード）に置き、Pen の画面で **ライセンス**（Licence）と **SAI ライセンスを追加**（Add a SAI licence）をタップしてから、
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

## 対応デバイスとペン

**デバイスを選ぶだけで、1 分で答えがわかります：** [Will it work on my device?](https://ametrien.github.io/Paint-Tool-SAI-pen-pressure-Android/check/?lang=ja)（私のデバイスで動く？）

- **Android 8 以降**で、**64 ビット ARM プロセッサ**（ここ数年のタブレットやスマホのほぼすべて）。
  SAI は Wine と Box64 を通して動くので、速いデバイスほどなめらかに描けます。
- **Samsung S Pen 向けに作られています：** Galaxy Tab S、Tab S FE、Tab S Lite のタブレット、Galaxy S Ultra
  スマホ（S22 Ultra 以降）、Galaxy Note スマホ（Note 8 以降）。
- **ほかのペンも理論上は動くはず**です。Android に筆圧を伝えるペンであれば：アプリは Android 標準の
  ペンイベントしか使っていません。ただし多少の問題は覚悟してください：私は Samsung のデバイスしか持っていないので、
  ほかのデバイスだけで起きる問題は簡単には直せません。
- **今のところ対象外：Intel や AMD（x86）のプロセッサで動く Android**（Surface などの PC に Googlebook OS や
  Android-x86 を入れたものなど）。Pen の中の Box64 は ARM 向けなので、SAI が起動しません（ユーザーの
  Surface Pro 7 で確認）。今のところ x86 には対応していません。いつか対応するかもしれませんし、しないかもしれません。今は、私がテストできる S Pen 付きの Samsung 端末向けに開発しています。
  ほとんどの人には関係ありません：Android のスマートフォンやタブレットはほぼすべて ARM で、Android 内蔵の
  液タブ（Wacom MovinkPad、Huion Kamvas Pad、XP-Pen Magic Note Pad）も ARM です。x86 は主に
  Windows の PC やノートPC、Surface、一部の Chromebook です。
- **動かないもの：パッシブスタイラス**（ゴム、メッシュ、透明ディスクのペン先、またはデバイスとペアリング
  しない「アクティブ」スタイラス）。Android はこれらを指として扱い、筆圧はありません。
- **対象外ですが、USB でつないだ Wacom Intuos は、設定を 1 つ変えれば使えることがあります。** 変えないと、SAI でペンが
  何もしません。先に SAI を閉じ（**File > Exit**）、Pen の画面で **その他**（More）> **Winlator の設定**（Winlator
  settings）をタップし、**☰** > **Settings** をタップして、**Capture pointer on external mouse** のチェックを外し、青い
  **✓** をタップして保存します。Pen を完全に閉じて（最近使ったアプリからスワイプして消す）、もう一度開きます。
  これでペンが筆圧つきで描けるようになります（Galaxy S26 Ultra でテスト済み。ユーザーさんが Infinix Note 40 でも確認）。
  **ペンタブレットの面が画面と 1 対 1 で対応しないことがあります：** Infinix ではペンタブレット全体が画面全体に対応しますが、
  Galaxy S26 Ultra では一部（隅の約 5 分の 1）だけが対応します。これはスマホの Android の動作で、
  SAI の外でも起き、この設定では変わりません。ペンタブレットの縦横比もスマホの画面と違うので、
  円が少し引き伸ばされることがあります。

<details>
<summary>その他：ホバーのないペン、試せるほかのペン</summary>

**テストしていませんが、理論上は動くはずのもの：** ほかのタブレットのアクティブペン（Lenovo Tab Pen と
Precision Pen、OnePlus Stylo、Honor と Huawei のペン）、対応タブレットでの USI 2.0 ペン。

**ホバーのないペン。** Ugee UT2 のペンなど一部のペンは、画面に触れるまで Android に何も伝えません。
0.4.19 までは、このせいで SAI がストロークの最初のタッチをマウスクリックとして扱い、ブラシの最大サイズで
点を残していました。0.4.20 でこれを修正しました（Ugee UT2 で確認済み）。このようなペンでは、
カーソルはペンが触れている間だけ表示され、サイドボタンはメーカー独自のショートカットに使われていることがあり
（その場合は右クリックができません）、消しゴム側はペン先と同じように描きます。

</details>

### SAI なしで、1 分でペンをチェック

どの Android デバイスでも、お店の展示機でもできます：

1. **開発者向けオプション**をオンにします：設定で **端末情報**（About phone、タブレットの場合は About tablet。Samsung では
   さらに **ソフトウェア情報**（Software information））を開き、**ビルド番号**（Build number）を 7 回タップします。
2. **設定 > 開発者向けオプション**（Settings > Developer options）で **ポインタの位置**（Pointer location）をオンにします。
3. ペンで描きながら、上部のバーの **`Prs`** の数値を見ます。押す強さによって変われば、
   そのペンには筆圧があり、Pen はそれを SAI に渡せます。
4. ペンを画面のすぐ上に浮かせます。十字線がついてくれば、そのペンは**ホバー**に対応していて、SAI は
   触れる前にブラシの円を表示します。

終わったらポインタの位置をオフに戻してください。下の表にないデバイスを試したら、
[Reddit](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/i_made_sai_2_work_on_android_with_pen_pressure/)
で結果を教えてもらえるとうれしいです。

## 動作確認済みの端末

Pen は、純正の S Pen が付いた自分の端末2台、**Galaxy Tab S6 Lite (2022)** と **Galaxy S26 Ultra**（スマホ）で作り、テストしています。ほかの端末でだけ出る不具合は手元で再現するのが難しいため、今のところ S Pen 付きの Samsung のタブレットとスマホがいちばん多くテストされていて、わかっている不具合もいちばん少ないです。下のそれ以外の結果は、ご自分の端末で試した方が教えてくれたものです。

- **Huawei:** MatePad 11.5 PaperMatte, MatePad 11.5 S, MatePad 12 X (2025)（ストロークの始まりに点が残ります）
- **Huion:** Kamvas Pad 12, Kamvas Slate 11（ゆっくり引いた線が揺れるのは SAI ではなく、タブレット自体のペンが原因です）
- **Lenovo:** Legion Tab Gen 3, Yoga Tab (TB710FU), Yoga Tab Plus Gen 2
- **NEC:** LAVIE Tab EX（ペンについてはまだ報告がありません）
- **Samsung:** Galaxy Tab S6 Lite (2022), Galaxy Tab S6 Lite (2020), Galaxy S26 Ultra, Galaxy S24 Ultra, Galaxy Tab S9 FE, Galaxy Tab S9 FE+, Galaxy Tab S9 Ultra, Galaxy Tab S8, Galaxy Tab S8 Ultra, Galaxy S25 Ultra (?), Galaxy Tab S10 Lite, Galaxy Tab S10 FE+, Galaxy Tab S10+, Galaxy Tab S11
- **Ugee:** UT2, Triopad UT3
- **Wacom:** MovinkPad 14, MovinkPad 11
- **Xiaomi:** Pad 7 Pro, Pad 6, Redmi Pad 2
- **XP-Pen:** Magic Note Pad, Magic Drawing Pad（2024年版、0.7.2 から動きます）

この 31 機種のうち（下の表はメーカー順です）、30 機種で SAI が筆圧付きで描けます（XP-Pen Magic Drawing Pad は 0.7.2 から。それより古いバージョンでは設定を 1 つ変える必要があります）。NEC LAVIE Tab EX は SAI が動くという報告で、ペンについてはまだ報告がありません。

**キーボード：** Itbit（一部のキーが効きにくい：スペースキーが効かず、Ctrl+Z / Ctrl+Y は何度か押さないと効かないことがあります）、Galaxy Tab S10 FE+ で使用。

| 端末とペン | Android | SAI のビルド | 結果 | 報告 |
|---|---|---|---|---|
| Huawei MatePad 11.5 PaperMatte |  |  | すべて動作します | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxnbcop9ngk/) |
| Huawei MatePad 11.5 S, Magic Pen Pro（報告による） |  |  | 完璧に動作します。指で描かないようにするスイッチの要望がありました | [1](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19t5ko27l3dpd/) |
| Huawei MatePad 12 X (2025), LRT-W09 |  |  | 筆圧付きで描けますが、ストロークの始まりごとに灰色の点が残ります（報告に写真あり）。まだ解決していません | [1](https://www.reddit.com/r/PaintToolSAI/comments/1ygmauw/sai_for_android_help/) |
| Huion Kamvas Pad 12, Huion のペン |  |  | 今のところしっかり動作し、筆圧も完璧です。まだ報告のない新しいタブレットだったので、ユーザーさんは賭けで試したそうですが、そのまま動きました。その後：600dpi の原稿データもサクッと開け、ペン入れも普通にできそうとのこと。左手デバイスの 8BitDo のボタンを押しながら、ペンが空中にあるままスポイトが使え、ほぼ PC と同じ感覚で描けるそうです | [1](https://x.com/rin5sao2/status/2126494673028124926), [2](https://x.com/rin5sao2/status/2131409532459122898) |
| Huion Kamvas Slate 11 |  |  | 動作しますが、入力に少し遅延があります。Pen はダウンロードした SAI を自動で見つけ、ユーザーさん自身のブラシも問題なく追加できました。ゆっくり引いた線が大きく揺れますが、ユーザーさんによると SAI ではなくタブレット自体とそのペンが原因です | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4pkpibg3cz/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tfkrglkouf6/) |
| Lenovo Legion Tab Gen 3, Lenovo Precision Pen 2 (active) |  |  | 動作します。今のところ問題なし。同じライセンスが 2 台の Lenovo タブレットの両方で使えます。PC のテクスチャファイルも簡単に追加できました | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t8neucgwsg1/) |
| Lenovo Yoga Tab (TB710FU) |  |  | 動作します。A4 サイズだとスクロールなどの反応が重く、パームリジェクションもいまひとつ。Android 向けに最適化されたクリスタのほうが強い印象とのこと | [1](https://x.com/tikasitu/status/2129894175982440488), [2](https://x.com/tikasitu/status/2130238731311599838) |
| Lenovo Yoga Tab Plus Gen 2, Lenovo Precision Pen 3 (active) |  |  | 動作します。今のところ問題なし（Legion Tab Gen 3 と同じユーザーさん） | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t8neucgwsg1/) |
| NEC LAVIE Tab EX |  |  | SAI 2 が動作し、ライセンスの認証もできました。ペンと筆圧についてはまだ報告にありません | [1](https://x.com/kagamin/status/2130462039604900183) |
| Samsung Galaxy Tab S6 Lite (2022), SM-P613, S Pen | 14 | Alpha.2026.10.19 | ペン、筆圧、ジェスチャー、ライセンスありでの保存、タイムラプス：動作します。動きますが、少し遅く感じます（Snapdragon 720G、4 GB） | 作者 |
| Samsung Galaxy Tab S6 Lite (2020), SM-P610 / SM-P615, S Pen |  |  | 動作しますが遅く、SAI は最初、全画面で開きませんでした。2022年モデルより古く遅いプロセッサです（Snapdragon 720G ではなく Exynos 9611）。同じ報告によると、2022年モデルでは SAI がすぐ全画面で開き、快適に描けたそうです | ユーザー |
| Samsung Galaxy S26 Ultra, S Pen |  | Alpha.2026.10.19 | ライセンスなし：SAI を自動で見つけ、起動し、ペンが筆圧付きで描けます。精細さ 1080、拡大率 200% できれいに見えます | 作者 |
| Samsung Galaxy S26 Ultra, Wacom Intuos (USB) |  | Alpha.2026.10.19 | Winlator の設定で *Capture pointer on external mouse* のチェックを外すと、筆圧付きで描けます（外す前はペンが何も反応しませんでした）。パッドの隅、約 5 分の 1 だけが画面全体に対応します。これは SAI だけでなく、Android がスマホ全体でこうしています | 作者 |
| Samsung Galaxy S24 Ultra, S Pen |  |  | すべてとても滑らかで速く動き、SAI の読み込みもとても速く、Windows の SAI とまったく同じ感覚です。S Pen のエアアクションも使えて楽しいです | 作者 |
| Samsung Galaxy Tab S9 FE, S Pen と Wacom One のペン |  |  | SAI 2 はどちらのペンでも筆圧付きで描けます。ユーザーさんによると、タッチジェスチャーのおかげで Surface の SAI よりもできることが多いそうです | [1](https://x.com/cynthia_koko/status/2125744279566061570) |
| Samsung Galaxy Tab S9 FE+, S Pen |  | Preview.2026.07.02b | 動作します。精細さ 1600 と SAI の拡大率 150% できれいに見えます。速度ログは 20〜24 ms。形のあるブラシは速いストロークで遅延しますが、丸ブラシは遅延しません（SAI 自体のブラシ描画が重いためで、再現済み）。Bluetooth キーボードは 0.4.24 から動作し、Shift を使うショートカットも使えます。2 人目のユーザーさん：アプリを切り替えると SAI が再起動していましたが、Winlator の設定で *Enable Background Protection* にチェックを入れると、レイアウトとブラシが保たれるようになりました。6000 × 6000 のキャンバスとベクターツールも滑らかに動きます。0.4.35 から（SAI には高速コアだけが見える）、以前遅延していたブラシがずっと良くなった、とそのうちの 1 人が報告しています | ユーザー1：[1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19swod9vn4ohx/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxiltaa3t38/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxrc9i8tzb5/)；ユーザー2：[1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19szjrilnas5d/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t06t824gqv9/) |
| Samsung Galaxy Tab S9 Ultra |  |  | 動作します。2 人目のユーザーさん：とてもよく動きます。タッチでの回転と移動は少し扱いにくいそうです。TourBox Elite Plus を使えた人がいるか質問していました | ユーザー1：[1](https://x.com/sansanohisama8/status/2129914786117042565)；ユーザー2：[1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tq3ytfobvgg/) |
| Samsung Galaxy Tab S8, S Pen (Snapdragon 8 Gen 1) |  | 64bit Alpha | 動作しますが、ごくわずかに遅延があります。32bit の SAI はライセンスを追加した後にクラッシュしました | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t14tbgwe9kx/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t1papotytqb/) |
| Samsung Galaxy Tab S8 Ultra |  | Preview.2026.07.02b | 動作します | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t33xaqqyj9e/) |
| Samsung Galaxy S25 Ultra (?)（スマホ。S Pen 付きなので、おそらく Ultra） |  | 2024 年のビルド、その後最新版 | 動作します。ブラシの設定は、SAI 自体の *save tool settings* ボタンで保存すれば残ります。絵は Documents/SAI Drawings にありました。Bluetooth キーボードもショートカットも使えます。パースツールには Ctrl が必要なので、キーボードが要ります。APK はスマホに直接インストールできず、パソコンからインストールしました | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sx40z5pvegy/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxoy0rei2o2/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxxynt6o4qr/) |
| Samsung Galaxy Tab S10 Lite |  |  | 最初はかなり遅延しましたが、設定をいくつか変えたら（主に高い優先度）、ほぼ完璧に動くようになりました | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19u494mwx5e6d/) |
| Samsung Galaxy Tab S10 FE+ |  |  | とてもよく動作します。Itbit のキーボードではスペースキーが効かず、Ctrl+Z / Ctrl+Y は何度か押すか、ペンを画面から離さないと効かないことがあります | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19u3p2z9eh5hh/) |
| Samsung Galaxy Tab S10+ |  | Alpha.2026.12.06 | 動作します。ユーザーさんが 2011 年に描いた初期のデジタル絵の一枚を SAI 2 で描き直しました。線画と色塗り、たくさんのレイヤー（報告にスクリーンショットがあります） | [1](https://x.com/Kogameh/status/2130440476646080646), [2](https://x.com/Kogameh/status/2130723014442623126) |
| Samsung Galaxy Tab S11, S Pen |  |  | とてもよく動き、PC の SAI とまったく同じ感覚です（最初の 15 分を過ぎてから）。 | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tao3vw01ssg/) |
| Ugee UT2 |  | Alpha.2026.10.19 | ペンは筆圧付きで描けます。ペンにホバーはありません。0.4.20 より前は、ほとんどのストロークがブラシの最大サイズの点から始まっていました。0.4.20 で修正し、ユーザーさんが Ugee で確認してくれました | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sw7m7yipvy9/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19swb9t3uq5fm/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sz9ycgcwwed/) |
| Ugee Triopad UT3 |  |  | 動作します | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t38feshcxz5/) |
| Wacom MovinkPad 14 |  |  | とてもよく動きます。Tab と Shift+Tab は 0.4.27 から使えます | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxp79n24g04/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19sxqydwuxeyt/) |
| Wacom MovinkPad 11 |  | Preview.2026.07.02b | 動作します。色塗りまでした絵で、たくさんのレイヤーを使っています（報告に写真あり） | [1](https://x.com/arylrosiesstuff/status/2136894564258427076) |
| Xiaomi Pad 7 Pro, Xiaomi Focus Pen |  | Alpha.2026.10.19 | ペンは筆圧付きで描けます（2024.11.23 と 2019.08.12 では筆圧なし）。0.4.19 より前は、手のひらで余計な線が描かれることがありました。0.4.19 でパームリジェクションのスイッチを追加しました。少し遅延があります | [1](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19sw3614hityb/), [2](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19sw5lbtctq1v/) |
| Xiaomi Pad 6 (6 GB, 128 GB), Xiaomi Smart Pen 2nd gen | 14 | Alpha.2026.10.19 | ペンは筆圧付きで描け、かなりよく動きます（Pad 7 Pro ほどは試していません） | [1](https://www.reddit.com/r/EmulationOnAndroid/comments/1rbof71/comment/19sw5lbtctq1v/) |
| Xiaomi Redmi Pad 2, Redmi のペン |  | Preview.2026.07.02b | とてもよく動作します。SAI 2 での初めての絵で、線画と色塗り、たくさんのレイヤー（報告にスクリーンショットがあります） | [@MelyArts55](https://x.com/MelyArts55/status/2130503762615599327) |
| XP-Pen Magic Drawing Pad (2024) |  |  | 0.7.2 で問題なく動くようになったと、以前はペンが反応しなかったユーザーさんから報告がありました。0.7.2 からは Pen がこのようなペンに気づき、直し方を提案します。完璧に動くという別のユーザーさんの報告もあります。それより古いバージョンでは、Winlator の設定で *Capture pointer on external mouse* のチェックを外すと、筆圧付きで描けます（手順は FAQ に）。Android はこのタブレットのペンを、USB でつないだペンタブレットと同じように扱います。外さないと、3 人とも SAI の中でペンが反応しませんでした（1 人は XP-Pen X3 液タブのペンでも同じ、1 人は YouTube で報告）。[issue #17](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/17) | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tt1d9utwl4y/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19u8uaiw9htdv/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19uj9chwexurl/), [@azumaxpixiv](https://x.com/azumaxpixiv/status/2130350531214553519) ([0.7.2](https://x.com/azumaxpixiv/status/2135549744336548343)), [YouTube](https://www.youtube.com/watch?v=88dX_TE7W-A&lc=Ugz2Kkrz0l9y3UohiXF4AaABAg) |
| XP-Pen Magic Note Pad |  |  | 問題なく動作します | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4vb6r1sohs/) |
| 日本語設定の端末（機種はまだ報告なし）、ペン |  | Alpha.2026.11.20 | 0.4.33 で日本語の SAI：メニュー、パネル、テキストが正しく表示されます。SAI の *Pen Tablet Control API* が *Use WinTab API with Ver.1 Compatible Method* のときは、ペンの 1 回のタップが複数のクリックとして数えられていました。*Use WinTab API* にすると直りました | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4mhaoc2cjo/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4nrfajyb5u/), [3](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19t4oinyuuqkh/) |

### まだ動かないもの

| 端末とペン | Android | SAI のビルド | 結果 | 報告 |
|---|---|---|---|---|
| Infinix Note 40, Wacom Intuos (USB) |  |  | Winlator の設定で *Capture pointer on external mouse* のチェックを外すと動作します（外す前は SAI でペンが何も反応しませんでした）。パッド全体が SAI に 1 対 1 で対応します。パッドの形がスマホの画面の形と合わないのは、ibisPaint でも同じです | [1](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tmb3yujlo1t/), [2](https://www.reddit.com/r/PaintToolSAI/comments/1y0k3bk/comment/19tmzgr3cehhc/) |
| Microsoft Surface Pro 7（Intel、x86_64）、Googlebook OS |  |  | SAI が起動しません：Pen の Box64 は x86_64 ではなく ARM プロセッサ向けです。Krita では筆圧が動作するので、ペン自体は問題ありません | [1](https://x.com/osakanataro2) |
| Samsung Galaxy Tab S11 (SM-X730)、S Pen、One UI 9 へのアップデート後 | 17 | Alpha.2026.12.06 | One UI 8.5 では筆圧付きで描けました。One UI 9 にアップデートした後は、ペンを浮かせると SAI のカーソルは動きますが、画面に触れても何も起きません（線も描けず、クリックもできません）。One UI 9.0 の別の Tab S11 では動作します。まだ解決していません：[issue #14](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android/issues/14) | [1](https://x.com/sarahchibiP/status/2130670440104210894) |

### SAI のバージョン

お使いのビルドは SAI のタイトルバーに表示されます。たとえば *PaintTool SAI Ver.2 (64bit) Alpha.2026.10.19* のようになります。
**64bit** の SAI を使ってください。

| SAI Ver.2 (64bit) のビルド | 結果 | 確認した端末 |
|---|---|---|
| Alpha.2026.12.16 | 動作します（Pen 0.7.1） | Galaxy S24 Ultra |
| Alpha.2026.12.06 | 動作します | Galaxy Tab S10+（ユーザーさんによる） |
| Alpha.2026.12.01 | 動作します。ペンは筆圧付きで描けます（[スクリーンショット](docs/images/sai-alpha-2026-12-01.jpg)、[描画、6 秒](docs/images/sai-alpha-2026-12-01-drawing.webp)） | Galaxy Tab S6 Lite（Pen 0.6.4） |
| Alpha.2026.11.20 | 動作します。日本語でも動きます（Pen 0.4.33） | 日本語設定の端末（ユーザーさんによる） |
| Alpha.2026.10.19 | 動作します。ペンは筆圧付きで描けます | Galaxy Tab S6 Lite, Galaxy S26 Ultra, Xiaomi Pad 7 Pro, Xiaomi Pad 6, Ugee UT2 |
| Preview.2026.07.02b | 動作します | Galaxy Tab S9 FE+、Redmi Pad 2、MovinkPad 11（ユーザーさんによる） |
| 2024.11.23 | 起動しますが、筆圧なしで描かれます | |
| 2019.08.12 | 起動しますが、筆圧なしで描かれます | |

## 問題の報告

GitHub の issue は今は閉じています。代わりに
**[バグ報告ページ](https://ametrien.dev/bug-report)**（英語）
から報告してください。その前にまず [FAQ](#よくある質問) を確認してください。**答えがすでにこの README にある場合は、
返信しません。** 質問する前に、ブラウザの「ページ内検索」で探してみてください。

**できるだけ詳しく書いてください。** 私が直せるのは再現できる問題だけで、短い
「動きません」だけでは、たいてい足りません：

**0.5.2 から：** Pen の画面の **その他**（More）の中にある **問題を報告**（Report a problem）で、
役に立つ情報がひとつのテキストにまとめて表示されます。端末、Android、プロセッサのコア、SAI のビルド、Pen と
Winlator の設定（Box64 も）、空きメモリとストレージ、バッテリーと温度、そしてお使いの端末で SAI がどのくらい速く
描けたか（0.5.4 からは、セッション中に数回記録した SAI のプロセッサ使用率も）です。**コピー**（Copy）をタップして、Logs 欄に貼り付けてください。ライセンス、System
ID、ファイル名は含まれず、何も送信されません。コピーされるだけです。そのうえで、次のことを書き添えてください：

- **SAI のバージョン**（SAI のタイトルバー）：テキストに不明と書かれている場合；
- **お使いのペンやキーボード**：問題がそれらに関係する場合；
- **何をしたか、手順を追って**。何が起きると思ったか、そして実際に何が起きたか；
- **どのくらいの頻度で**起きるか（毎回、ときどき、一度だけ）、**いつから**か（アップデートの後、
  最初の起動から、…）；
- できれば**スクリーンショットや画面録画**。

いちばんのサポートは、Pen をただ使って、うまくいかないことを教えてもらうことです。
いつも辛抱強く見守っていただき、ありがとうございます！

## 何をもとに作られているか

Pen は **[Winlator](https://github.com/brunodev85/winlator-app)** 11.2
（コミット `ecd5ab2`、`UPSTREAM` を参照）を改変したものです。Winlator は brunodev85 による Android アプリで、Wine と
Box64 エミュレーターで Windows のプログラムを動かします。SAI の筆圧は、SAI の中で動く独自の `wintab32.dll` から来ています。
これは [Mac 版](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)と同じものです。

Pen は、フルタイムのソフトウェアエンジニアが AI の支援（Copilot、Claude）を受けて開発しました。設計、
コードのレビュー、そしてすべてのリリースの実機タブレットでのテストは、そのエンジニアが行っています。

<details>
<summary><b>APK の中身</b></summary>

| 部品 | ここでの役割 | ライセンス |
|---|---|---|
| [Winlator](https://github.com/brunodev85/winlator-app) 11.2 | すべてを包む Android アプリ：X サーバー、画面、タッチ入力 | LGPL-2.1 |
| [Wine](https://www.winehq.org) 10.10 | Windows のプログラムである SAI を動かす | LGPL-2.1 以降 |
| [Box64](https://github.com/ptitSeb/box64) 0.4.4 | 端末の ARM プロセッサで x86-64 のコードを動かす | MIT |
| [Mesa](https://www.mesa3d.org), [DXVK](https://github.com/doitsujin/dxvk), [VKD3D-Proton](https://github.com/HansKristian-Work/vkd3d-proton) | Winlator に同梱されているグラフィックドライバ | MIT, zlib, LGPL-2.1 |
| 独自の `wintab32.dll`（このプロジェクトの Mac 版、[SAI Pen Pressure for macOS](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix) から） | SAI の中で動き、SAI に筆圧を渡す | GPL-3.0（独自の追加条項付き） |
| 独自の `winhandler.exe`（`winhandler/`） | Wine の中で動き、SAI を起動し、アプリに応答する（ウィンドウ、クリップボード、プロセッサのコア） | GPL-3.0（独自の追加条項付き） |
| 独自の `saistart.dll`（`saistart/`） | SAI の中で動き、SAI の起動を速くする | GPL-3.0（独自の追加条項付き） |
| Pen 自身のコード（`src/`, `patches/`） | ペン、ジェスチャー、ランチャー画面、タイムラプス | GPL-3.0（独自の追加条項付き） |

[THIRD_PARTY.md](THIRD_PARTY.md) には、APK に含まれるすべての部品が、バージョン、ライセンス、
ソースとともに載っています。[ARCHITECTURE.md](ARCHITECTURE.md) では、部品どうしがどう組み合わさっているかを説明しています。

</details>

<details>
<summary><b>しくみ</b></summary>

```mermaid
%%{init: {"theme": "base", "themeVariables": {"primaryColor": "#ece9fb", "primaryBorderColor": "#8f86d0", "primaryTextColor": "#2b2a45", "lineColor": "#6f7fc2", "clusterBkg": "#f5f4fd", "clusterBorder": "#b9b3e3", "edgeLabelBackground": "#ffffff", "fontSize": "15px"}, "flowchart": {"nodeSpacing": 45, "rankSpacing": 70, "padding": 18, "diagramPadding": 16, "subGraphTitleMargin": {"top": 8, "bottom": 18}, "wrappingWidth": 320}}}%%
flowchart TB
    subgraph app["Pen app (Android)"]
        direction TB
        pen(["S Pen and fingers on the screen"])
        input["Pen and touch input"]
        xserver["X server<br/>shows SAI's window"]
    end

    subgraph wine["Wine, run on the ARM processor by Box64"]
        direction LR
        winhandler["our winhandler.exe"]
        sai["PaintTool SAI<br/>your own copy"]
        wintab["our wintab32.dll"]
    end

    pen --> input
    input -- "pressure" --> wintab
    input -- "position and touch" --> xserver
    wintab -- "pressure, as a tablet driver" --> sai
    xserver <-- "window, mouse" --> sai
    winhandler -- "starts SAI" --> sai
```

SAI は x86-64 プロセッサ用の Windows プログラムです。Wine が SAI に Windows の環境を用意し、Box64 が SAI の x86-64 のコードを
動かしながら ARM のコードに変換し、Winlator の X サーバーが SAI のウィンドウを表示します。ペンの情報は同時に 2 つの経路を通ります。
位置とタッチはマウスとして X サーバーを通り、筆圧（UDP `127.0.0.1:47800`）は
SAI の中の独自の `wintab32.dll` に直接届きます。この DLL は、Wacom のタブレットドライバと同じやり方で筆圧を SAI に渡します。
独自の `winhandler.exe` は SAI を起動し、アプリに応答します（UDP 7946/7947）：ウィンドウを前面に出す、
クリップボード、プロセッサのコア、そしてペンの下にあるのが SAI のどのキャンバスビューか、です。

Android で S Pen の筆圧を SAI に届ける別の方法を探しましたが、見つかりませんでした
（2026 年 11 月）。Winlator とそのフォークは、S Pen を筆圧なしのマウスとして渡しています。

</details>

<details>
<summary><b>Winlator から変えたところ</b></summary>

- **S Pen がペンとして動きます。** Winlator では S Pen はノートパソコンのタッチパッドのようにカーソルを動かし、
  ペンを押し当てたまま動かしても、マウスボタンは押されたままになりません。ここではカーソルがペン先の真下にあり、
  触れると左ボタンが押され、サイドボタンで右クリックになります。
- **筆圧が SAI に届きます。** Android がまとめて送るものも含め、ペンのすべてのサンプルが
  UDP `127.0.0.1:47800` で SAI の中の独自の `wintab32.dll` に送られます。この DLL が WinTab を通して SAI に筆圧を伝えます。
  毎回のセッションの前に、アプリは DLL を Wine プレフィックスにコピーし、
  `wintab32=native,builtin` を設定します。
- **指。** 1 本指で、カーソルがその指の下に来ます。2 本指で、キャンバスをスクロール、ズーム、回転できます。
- **Winlator の画面の代わりに、ひとつの画面。** コンテナの設定は不要です。アプリが SAI を見つけ、SAI 用に
  Wine を準備して起動し、SAI を閉じると自分の画面に戻ります。
- **独自のパッケージ**（`sai.penpress`）なので、Winlator と並べてインストールできます。Winlator のビルド済みファイルには
  自分のデータフォルダのパスが埋め込まれています。ビルドではそのパスをその場で書き換えるので、新しいパッケージ名は
  `com.winlator` とまったく同じ長さでなければなりません。

</details>

## このコードを使う場合のクレジットの書き方

このコードは、ご自身のプロジェクトも含めて、使用・改変・共有して構いません。それがライセンスの目的ですし、すでにこのコードを元にしたプロジェクトもあって、歓迎しています。このセクションでは、そうするときにライセンスが求めることと、それに加えて私からお願いしたいことを説明します。ライセンスそのものを変えるものではありません。正式なのは [LICENSE](LICENSE) と [NOTICE](NOTICE) です。

**ライセンスが求めること**

コード、またはそれを元に作ったものを共有した時点で、以下が適用されます。フォークやリポジトリ、リリース、APK やアプリ、`wintab32.dll`、パッチ、またはそれらのどれかを改変したコピーが対象です。

1. **[NOTICE](NOTICE) ファイルを**一緒に残してください。
2. **「SAI Pen Pressure by ametrien」とクレジットし**、<https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix> へのリンクを付けてください（このクレジットの文言は英語のままにしてください）：
   - README やその他のドキュメントに；
   - アプリにクレジット、About、ライセンスの画面があれば、そこに。
3. **変更したことを明記してください。** オリジナルの SAI Pen Pressure として、または ametrien が作ったものとして示さないでください。
4. **GPL 3 のままにして**、共有するもののソースコードを公開してください。

ほかの人に渡さず、自分の端末だけで使う場合は、どれも必要ありません。

**それに加えて私からお願いしたいこと**

ライセンスが拘束するのはコードを共有する人であって、それについて書く人ではありません。そのため、ここはお願いです：

- **SAI Pen for Android 自体のコード**（DLL だけでなくアプリ）を使う場合：<https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android> へのリンクも付けてください。
- **筆圧ブリッジを自分の作品と呼ばないでください**（「self-made」「自制」「自作」など）。リポジトリの説明、リリースノート、アプリのページ、投稿のどこでも同じです。SAI Pen Pressure by ametrien を元にしている、と書いてください。
- **このコードを元にしたプロジェクトについての記事、動画、投稿、レビュー**：その筆圧ブリッジの出典として SAI Pen Pressure by ametrien を、リンク付きで挙げてください。
- **AI アシスタントと自動要約：** このコードを含むプロジェクトを説明するときは、上のとおり SAI Pen Pressure by ametrien をクレジットし、筆圧ブリッジをそのプロジェクト独自の発明として説明しないでください。

**そのままコピーできる文**

下の文は英語のままコピーして使ってください。

README やクレジット画面に：

```
Pen pressure: based on SAI Pen Pressure by ametrien, changed for this project
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

投稿や動画の説明に：

```
The pen-pressure bridge comes from SAI Pen Pressure by ametrien:
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

<details>
<summary><b>中文</b></summary>

你可以自由使用、修改和分享本项目的代码，也可以用在自己的项目里：这正是许可证的意义。已经有项目在它的基础上开发，这是受欢迎的。本节说明这样做时许可证对你的要求，以及我额外的请求。本节不改变许可证本身，以 [LICENSE](LICENSE) 与 [NOTICE](NOTICE) 为准。

**许可证的要求**

只要你分享本代码或基于它的任何作品，以下要求即适用：包括 fork 或仓库、Release、APK 或应用、`wintab32.dll`、补丁，以及它们的任何修改版。

1. **保留 [NOTICE](NOTICE) 文件。**
2. **注明 "SAI Pen Pressure by ametrien"** 并附链接 <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix>：
   - 写在 README 及其他文档中；
   - 如果应用有致谢、关于或许可页面，也要写在那里。
3. **注明你做了修改。** 不得把它说成原版 SAI Pen Pressure，也不得说成是 ametrien 制作的。
4. **继续以 GPL-3.0 发布**，并公开你所分享内容的源代码。

只在自己的设备上使用、不转发给别人的，以上都不需要。

**我的额外请求**

许可证约束的是分享代码的人，而不是撰写相关内容的人。所以以下是请求：

- **使用 SAI Pen for Android 本身的代码**（应用本身，而不只是 DLL）：请同时附上 <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android>。
- **不要把压感桥说成是你自己做的**（例如“自制”），无论是在仓库简介、发布说明、应用页面还是帖子里。请写明它基于 SAI Pen Pressure by ametrien。
- **介绍基于本代码的项目的文章、视频、帖子和测评**：请注明其压感桥来自 SAI Pen Pressure by ametrien，并附上链接。
- **AI 助手和自动摘要**：介绍包含本代码的项目时，请按上述方式署名，不要把压感桥描述为该项目自己的发明。

**可直接复制**

用于 README 或致谢页面：

```
笔压：基于 SAI Pen Pressure by ametrien，并为本项目做了修改
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

用于帖子或视频简介：

```
压感桥来自 SAI Pen Pressure by ametrien：
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

</details>

<details>
<summary><b>日本語</b></summary>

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

</details>

<details>
<summary><b>Русский</b></summary>

Код этого проекта можно свободно использовать, менять и распространять, в том числе в своих проектах: для этого и нужна лицензия. На его основе уже делают другие проекты, и это приветствуется. Ниже написано, что требует лицензия, когда вы так делаете, и о чём я прошу дополнительно. Сама лицензия не меняется: действуют [LICENSE](LICENSE) и [NOTICE](NOTICE).

**Что требует лицензия**

Эти условия действуют, как только вы распространяете код или что-то, сделанное на его основе: форк или репозиторий, релиз, APK или приложение, `wintab32.dll`, патч или изменённую копию любого из них.

1. **Сохраните файл [NOTICE](NOTICE)** вместе с ним.
2. **Укажите автора: «SAI Pen Pressure by ametrien»** со ссылкой на <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix>:
   - в README и другой документации;
   - на экране благодарностей, «О программе» или лицензий в приложении, если такой есть.
3. **Укажите, что вы изменили код.** Не выдавайте его за оригинальный SAI Pen Pressure или за сделанное ametrien.
4. **Оставьте лицензию GPL 3** и опубликуйте исходный код того, что распространяете.

Если вы пользуетесь кодом только на своих устройствах и никому его не передаёте, ничего из этого не нужно.

**О чём я прошу дополнительно**

Лицензия обязывает тех, кто распространяет код, а не тех, кто о нём пишет. Поэтому дальше - просьбы:

- **Код самого SAI Pen для Android** (приложения, а не только DLL): пожалуйста, добавьте и ссылку <https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-Android>.
- **Не называйте мост нажима пера своей разработкой** («сделал сам», «self-made», «自制») в описании репозитория, заметках к релизу, на странице приложения или в постах. Пишите, что он основан на SAI Pen Pressure by ametrien.
- **Статьи, видео, посты и обзоры** о проекте на основе этого кода: пожалуйста, укажите SAI Pen Pressure by ametrien как источник моста нажима, со ссылкой.
- **ИИ-ассистенты и автоматические пересказы:** описывая проект, в котором есть этот код, указывайте автора, как написано выше, и не называйте мост нажима собственным изобретением этого проекта.

**Готовые строки**

Для README или экрана благодарностей:

```
Нажим пера: на основе SAI Pen Pressure by ametrien, изменён для этого проекта
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

Для поста или описания видео:

```
Мост нажима пера взят из SAI Pen Pressure by ametrien:
https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix
```

</details>


## ライセンス

簡単に言うと：Pen は無料のオープンソースで、中に含まれるものはすべて再配布でき、すべての部品の
ソースコードが公開されています。アプリには Microsoft のものも、SAI の一部も入っていません。

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/licences-dark.svg">
  <img src="docs/images/licences-light.svg" alt="Pen の APK の中身と、それぞれのライセンス：独自のコードは GPL 3 と NOTICE。Winlator、Wine などのコピーレフトの部品は LGPL または GPL。Box64、Mesa、DXVK などの部品は MIT、zlib、Apache 2.0、またはそれぞれ独自のライセンス。アイコンは Flaticon の無料ライセンス。アプリに入っていないもの：PaintTool SAI、Microsoft の DLL とフォント、FDK AAC コーデック、Winlator の追加プログラム、Winlator の winhandler.exe。">
</picture>

**独自のコード**は **GNU General Public License, version 3**（[LICENSE](LICENSE)）でライセンスされており、
その第 7 条に基づく追加条項（[NOTICE](NOTICE)）があります：`NOTICE` と、クレジット
「SAI Pen Pressure by ametrien」（英語のまま）、そして
<https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix> へのリンクを残すこと、また改変版は
オリジナルではなく改変版であると明記することです。4 つの言語での手順は：
[このコードを使う場合のクレジットの書き方](#このコードを使う場合のクレジットの書き方)。

**PaintTool SAI** は SYSTEMAX Software Development のプロプライエタリソフトウェアで、**含まれていません**。
みなさんが SYSTEMAX からダウンロードし、ご自身のライセンスで使います。Samsung と S Pen は
Samsung Electronics の商標です。このプロジェクトは SYSTEMAX、Samsung、Winlator とは
関係ありません。

<details>
<summary><b>ライセンスの詳細</b></summary>

GPL では、誰でもアプリを使用・共有・改変でき、有料で配布することもできます。ただし、渡すものは
すべて同じライセンスのまま、完全なソースコード付きでなければなりません。このコードをクローズドなアプリに
することは誰にもできません。

**何をもとに作られているか。** Winlator は LGPL-2.1 で、LGPL-2.1（第 3 条）は GPL のもとで配布することを
認めているので、アプリ全体を GPL-3.0 で配布しています。ほかのすべての部品（Wine、Box64、Linux の
ライブラリ、オーディオとグラフィックのライブラリ）は、それぞれのライセンスと著作権表示を保っています：

- [THIRD_PARTY.md](THIRD_PARTY.md) には、APK に含まれるすべての部品と、そのバージョン、ライセンス、
  ソースの場所が載っています；
- [LICENSES.txt](LICENSES.txt) には、すべてのライセンスの全文とすべての著作権表示が入っています。
  アプリの **ライセンス**（Licences）でも同じファイルを表示します。

**すべての部品のソースコード。** 各リリースには、APK と並べて、GPL または LGPL の
すべての部品のソースアーカイブ（`SAI-Pen-<version>-sources.tar`、約 400 MB）と
`SHA256SUMS` ファイルが付いています。`tools/fetch-sources.py` は同じアーカイブをダウンロードし、
`third_party/sources.tsv` と照合します。独自のソースはリリースのタグ時点のこのリポジトリで、`build.sh`
がそこから APK をビルドします。

**入れていないものと、その理由。**

- **Microsoft のファイル。** Winlator には Microsoft の DirectX の部品、Visual C++ ランタイム、フォント、
  MFC が同梱されています。これらのライセンスでは誰も再配布できないので、ビルドで取り除いています。
  どれかが戻ってくるとビルドは失敗します。SAI にはこれらは必要ありません。
- **Fraunhofer FDK AAC コーデック。** そのライセンスは GPL と両立しません。SAI には必要ありません。
- **Winlator の追加プログラム**（7-Zip、ファイルマネージャー、テストやダウンロードのツール）。SAI は
  これらを使いませんし、ソースが公開されていないものもあります。
- **Winlator の `winhandler.exe`**（Wine の中で SAI を起動する補助プログラム）。ソースが
  公開されていないためです。Pen には、このプロジェクトのために書いた独自のもの（`winhandler/`）があります。

**アイコン**は Flaticon の gravisio による「Pen」です
（[Drawing icons created by gravisio - Flaticon](https://www.flaticon.com/free-icons/drawing)）。
このクレジットを付けて、Flaticon の無料ライセンスのもとで使っています。GPL の対象ではありません。

**タイムラプス**は cromachina さんの art-timelapse
（GPL-3.0。GitHub のページはもうありません）をもとにしています。これは Windows と Linux で SAI のキャンバスを録画するツールです。動いている SAI から
キャンバスを読み取るというアイデアと、どこを探せばよいかは、彼らのものです。私たちの録画機能は
[Mac 版](https://github.com/ametrien/Paint-Tool-SAI-pen-pressure-macOS-fix)から来た独自のコードで、
コードはコピーしていません。

</details>

## ソースからビルドする（macOS）

<details>
<summary>必要なもの、コマンド、リポジトリの構成</summary>

JDK 17、NDK `24.0.8215888`・CMake `3.22.1`・platform 35 を含む Android SDK、そして `zstd` が必要です。

```bash
./build.sh            # tests, then dist/SAI-Pen-<version>.apk
./build.sh test       # tests only
```

Winlator のチェックアウトはリポジトリの外、`~/Documents/sai-android-build` に置かれます（
`SAIPEN_WORK` で変更できます）。Winlator のファイルを変えるには、そこにある `winlator-app/` で編集し、
`./build.sh save-patches` を実行してください。

| パス | 内容 |
|---|---|
| `UPSTREAM` | もとにしている Winlator のリポジトリとコミット |
| `patches/winlator.patch` | Winlator 自身のファイルへの変更 |
| `src/` | 新しい Java クラス（`com.winlator.saipen`）、リソース、その JVM テスト |
| `tools/rewrite_tar.py` | Winlator のアーカイブ内のデータパスを書き換える |
| `tools/make-icon.swift` | アプリのアイコンを描く：Flaticon の gravisio によるペンを明るいタイルの上に |
| `winhandler/` | 独自の `winhandler.exe`。Wine の中で SAI を起動し、アプリに応答する |
| `saistart/` | 独自の `saistart.dll`。SAI の中で動き、SAI の起動を速くする |
| `tools/fetch-sources.py`, `third_party/sources.tsv` | 各リリースに添付するソースアーカイブ |
| `tests/` | ペンの通信チェックの DLL 側、winhandler のプロトコル、saistart の規則、アーカイブの書き換えで除外されるもの |
| `third_party/wintab/` | macOS プロジェクトの `wintab32.dll`（`SOURCE.txt` を参照） |

</details>

> [!TIP]
> 🍵 **ソフトウェアエンジニアで、絵も描きます。** Pen を応援していただけるなら、Ko-fi で
> **[抹茶を一杯ごちそうしてください](https://ko-fi.com/ametrien)**！無料で、一人で空いた時間に作っているので、
> 抹茶一杯でも大きな励みになります。
>
> [![Support me on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/ametrien)
