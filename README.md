# 倒数日

记下公历纪念日、农历生日和每周的约定。首页按下一次发生的日期排序，桌面小组件可以只显示标星的日子。所有记录保存在手机里，无需账号，也不需要联网。

**[下载 APK · v1.0.1](https://github.com/DarkDarkdDarkWine/android-countdown/releases/download/v1.0.1/countdown-1.0.1.apk)** · **Android 9 及以上** · [发行说明](https://github.com/DarkDarkdDarkWine/android-countdown/releases/tag/v1.0.1) · [SHA-256](https://github.com/DarkDarkdDarkWine/android-countdown/releases/download/v1.0.1/SHA256SUMS.txt)

[记一个日子](#记一个日子) · [重复规则](#重复规则) · [备份与换机](#备份与换机) · [从源码构建](#从源码构建) · [许可](#许可)

<p align="center">
  <img src="docs/screenshots/list.png" width="31%" alt="倒数日首页，最近的日子、接下来和已过去的活动">
  <img src="docs/screenshots/lunar.png" width="31%" alt="选择农历八月十五，下面显示对应的公历日期">
  <img src="docs/screenshots/widget.png" width="31%" alt="桌面小组件预览和仅显示标星的日子选项">
</p>

**安装与更新**　用安卓手机打开下载的 `.apk` 文件。同一签名的旧版可以直接覆盖安装。如需卸载，请先[导出本地备份](#备份与换机)，以免丢失记录。

## 记一个日子

1. 点右上角「＋」，写下标题，例如「中秋团圆」。
2. 点「日期」，切到「农历」，选择八月十五。滚轮下方会显示对应的公历日期。切换公历和农历时，选中的实际日期保持不变。
3. 将「重复」设为「每年」。如果想让它出现在只看星标的小组件里，勾选「标为重要」。
4. 核对下方的「下一次」和剩余天数，点「保存」。以后点这条记录就能修改或删除。

首页大卡显示最近的一项。「接下来」按日期从近到远排列，**只有日期相同时，标星的日子才会靠前**。已经结束且不再重复的记录会移到「已过去」，显示过去了多少天。

## 重复规则

可以选择不重复、每年、每月、每周或每天。计算从原始日期开始，遇到不存在的日期就跳过那个周期。

| 记录方式 | 实际效果 |
| --- | --- |
| 公历 2 月 29 日，每年 | 只在有 2 月 29 日的年份出现。 |
| 公历 1 月 31 日，每月 | 跳过 2 月，下一次是 3 月 31 日。 |
| 农历八月十五，每年 | 每年按农历八月十五计算，对应的公历日期会改变。 |
| 农历三十，每月 | 只有当月存在三十才会出现。农历每月重复也会计算闰月。 |
| 农历闰月生日，每年 | 只匹配同一个闰月。若希望普通月份也过生日，可另建一条普通月份的记录。 |

「今天」取手机当地日期，农历换算使用上海时区。跨时区旅行时，可以在编辑页核对下一次对应的公历日期。

## 放到桌面

打开首页的「小组件」预览 4 × 2 布局，点「添加到桌面」。如果桌面不支持直接添加，长按桌面空白处，从小部件列表选择「倒数日」。

- 只展示今天及未来的日子。默认预览 3 条，缩小后可显示 2 条，拉高后最多显示 4 条。
- 「仅显示标星的日子」对所有倒数日小组件生效。列表空白时，先检查星标和日期。
- 点击组件可打开应用。当前版本只显示倒计时，**不会在到期当天发送通知**。

## 备份与换机

**卸载或清除应用数据前，请先导出。** 应用没有联网权限，也未启用系统自动备份。导出的 JSON 文件可以直接阅读，里面包含标题和日期，请存放在只有你能访问的位置。

1. 旧手机上，滑到列表底部，点「本地备份 → 导出倒数日文件」。
2. 将保存的 `倒数日-日期.json` 复制到新手机。
3. 新手机上，点「本地备份 → 从倒数日文件导入」，选中备份，核对新增和跳过的数量，再点「导入」。

导入会**合并记录并保留已有内容**。记录 ID 相同，或者标题、原始日期、历法、闰月标志和重复方式都相同，就会跳过该项。只改了星标再导入，也不会覆盖旧记录。已导入过整份文件时，会提示「没有新的日子」。

想先试试导入效果，可以下载[截图里的 6 条虚构记录](docs/example.json)，保存原始 JSON 后按第 3 步导入。确认前可以取消。倒数天数会按你的手机日期重新计算。

<details>
<summary>文件限制与导入排查</summary>

- 最多保存 500 条记录，合并后的总数也要在上限内。标题不能为空，输入框上限为 80 个字符，原始年份范围为 1900 至 2200。
- 导入文件和合并后的保存内容各不能超过 1 MiB。文件格式为 UTF-8 JSON，顶层字段为 `format`、`version` 和 `events`。
- 导入文件内部出现重复 ID、无效日期或不支持的格式时，整份文件会被拒绝。建议保留原始导出文件，避免用表格软件重新保存。
- 星标会随记录导出。小组件的筛选偏好需要在新手机上重新设置。

</details>

## 从源码构建

应用 ID 为 `cn.local.daysnote`。项目使用原生 Java、Android 系统自带的农历日历和 [build.sh](build.sh)，无需 Gradle。仓库不包含发布签名私钥。

以下步骤适用于 macOS。准备 JDK 17、Android SDK Platform 35、Build Tools 37.0.0 和系统工具 `openssl`、`zip`、`shasum`。将 `JAVA_HOME` 和 `ANDROID_SDK_ROOT` 分别指向 JDK 与 SDK 的安装目录，确认项目的上级目录可写。

**第一次构建**　在空目录中执行。工具链接和签名文件保存在仓库外的 `.daysnote-build` 目录。

```sh
git clone https://github.com/DarkDarkdDarkWine/android-countdown.git
cd android-countdown
mkdir -p ../.daysnote-build/tools/jdk/Contents
mkdir -m 700 -p ../.daysnote-build/keys
ln -s "$JAVA_HOME" ../.daysnote-build/tools/jdk/Contents/Home
ln -s "$ANDROID_SDK_ROOT/build-tools/37.0.0" ../.daysnote-build/tools/android-37.0
ln -s "$ANDROID_SDK_ROOT/platforms/android-35/android.jar" ../.daysnote-build/tools/android.jar
bash build.sh --init-key
bash build.sh
```

**后续构建**　在项目根目录执行 `bash build.sh`。安装包位于 `../.daysnote-build/倒数日.apk`。请妥善保管 `../.daysnote-build/keys/`。如果手机上的版本使用其他签名，无法直接覆盖安装，换版本前先导出记录。

<details>
<summary>代码入口</summary>

| 功能 | 源码 |
| --- | --- |
| 首页、编辑和备份入口 | [MainActivity.java](src/cn/local/daysnote/MainActivity.java) |
| 农历转换、日期滚轮和重复计算 | [Event.java](src/cn/local/daysnote/Event.java)、[DateWheel.java](src/cn/local/daysnote/DateWheel.java) |
| 本地存储、校验、去重和排序 | [Store.java](src/cn/local/daysnote/Store.java) |
| 小组件布局与跨日更新 | [DaysWidget.java](src/cn/local/daysnote/DaysWidget.java) |

</details>

## 许可

项目作者拥有版权的代码、文档和素材采用 [MIT + NO CLAUDE 1.0](LICENSE)（`LicenseRef-MITNC-1.0`）。APK 内附完整许可文本，位于 `assets/LICENSE`。

- **使用与分发**　符合许可条件的用户可以使用、修改和分发本项目。分发副本或实质性部分时须保留版权声明、许可声明及第 2 条。衍生作品也须遵守第 2 条。
- **排除范围**　第 2 条不向 Anthropic、其关联方、代表它们行事的人员及为其利益运行的 Claude 等系统授权。独立用户为自己使用项目时仍可自行选择工具，但不能借此授权 Anthropic 留存或训练，详见第 2(c) 条。

由于限制了授权对象，[MITNC-1.0](https://github.com/the-shop/mitnc/blob/main/versions/MITNC-1.0/LICENSE)属于源码可用许可，不符合 [OSI 的开源定义](https://opensource.org/osd)。

农历换算使用 Android 系统接口。仓库中的[示例备份](docs/example.json)使用虚构记录。你在手机中创建的记录和导出的备份不属于项目许可范围。

---

同系列 Android 应用 · [壁纸](https://github.com/DarkDarkdDarkWine/android-wallpaper) · [天气](https://github.com/DarkDarkdDarkWine/android-weather)
