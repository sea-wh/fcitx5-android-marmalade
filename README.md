# Fcitx5 Android + Marmalade STT

一个面向 Android 的第三方开源输入法整合项目：基于 Fcitx5 Android 与 LibIME，加入中文九键、离线手写和 Marmalade 本地语音识别。非 Fcitx、Marmalade 或搜狗官方发行版。

## 下载安装

[GitHub Releases](https://github.com/sea-wh/fcitx5-android-marmalade/releases) 提供 Android ARM64 预发布 APK 与 SHA-256 校验文件。无需自行编译；首次使用语音仍需下载模型。测试包沿用本地升级签名，与不同签名的同包名应用不兼容，请先备份个人数据。

## 主要功能

- 中文九键/26键、英文26键、独立数字九键，支持快捷切换并记忆中文布局。
- 九键字母居中、数字右上角，左侧可滑动切换标点，紧凑键帽间距。
- 本地拼音解码、候选词、个人词库与词频学习；九键支持逐音节锁定及撤销。
- 开发版九键新增后台系统词典简拼索引（2–6 位）、本地上下文排序以及保守的单次按键错误备选；原生首选保留，不自动替换输入。性能和准确率需实测。
- 可选[离线日常与办公短语词库](dictionaries/README.md)，通过拼音词库管理导入。
- 离线单字手写识别（Zinnia + Tegaki）。
- 九键空格仅在拼音组合中短按确认第一候选词，不额外插入空格；没有组合时输入普通空格，不误选联想词。26键短按保持原有逻辑。长按约300毫秒开始语音，松手停止录音并识别，上滑取消；开启光标移动设置时，录音开始前明显横滑可移动光标。九键麦克风图标仅显示录音状态。（最新变更待完整交互验证。）
- 候选栏按变化位置刷新，减少重复布局及拼音栏重绘。
- 复用 Marmalade 离线模型与管理功能，支持 Qwen3-ASR 等模型；首次使用需下载相应模型。

## 当前状态

已在开发环境完成 Debug 与非调试 Release 构建，已验证版本的应用单元测试为 31/31 通过。非调试本地升级包已安装到 Android 真机；逐音节锁定及撤销已通过模拟器引擎测试。基线40组词语测试确认原有个性化学习可提升候选排序。独立简拼短码索引已通过模拟器引擎回归（有限测试集的8组简拼均进入前五，3组实际选词提交成功）；长句纠错、扩展词库实际解码、完整真机回归、公开发行签名及新环境构建仍待验收，不宣称已达到商业输入法的准确率。

最新 UI 与语音手势修复（beta.2）：31项单元测试、2项 Android 触摸及候选刷新测试、1项引擎回归（40组词语均进入前五）通过。2026-12-10 11:18:44 已签名覆盖安装至开发真机，用户反馈操作明显改善。真实录音端到端测试及帧耗时尚未全面测量。

## 项目结构

| 目录 | 内容 |
|---|---|
| `app/` | Android 输入法、键盘、候选词、手写、语音集成及测试 |
| `lib/`、`plugin/` | Fcitx5、LibIME 和其他输入引擎及其 Git 子模块 |
| `marmalade-stt/`、`marmalade-ui/` | 本地语音识别、模型管理及界面 |
| `marmalade/` | 文本处理、第三方源码及授权说明 |
| `patches/`、`scripts/` | 原生九键补丁、依赖准备与发布前检查 |
| `docs/` | 构建、集成、变更记录及发布说明 |

## 从源码构建

需要 JDK 17、Android SDK API 37（targetSdk 36）、Build Tools 36.1.0、NDK 28.0.13004108、CMake 3.31.6、Git、Python 3、ECM、GNU gettext 和 patch。最低 Android 版本为 API 28（Android 9）。

在项目根目录运行：

```sh
git submodule update --init --recursive
python scripts/apply-native-patches.py
python scripts/prepare-handwriting.py
./gradlew :app:testDebugUnitTest :app:assembleDebug -PbuildABI=arm64-v8a
```

Windows 使用 `gradlew.bat`，x86_64 模拟器改为 `-PbuildABI=x86_64`。九键 C++ 补丁必须应用后再构建。APK 位于 `app/build/outputs/apk/debug/`。完整说明见 [构建与发布](docs/RELEASE-PREPARATION.md)、[变更记录](docs/CHANGELOG.md)及[手写模块](docs/HANDWRITING.md)。

## 来源与许可

- Fcitx5 Android：[上游仓库](https://github.com/fcitx5-android/fcitx5-android)，[LGPL-2.1 原许可证](LICENSE)。
- Marmalade STT：[上游仓库](https://github.com/maxwhipw/marmalade-stt-android)，[MIT 原许可证](marmalade/LICENSE)，[上游 NOTICE](marmalade/NOTICE.upstream.md)。
- Marmalade UI 的 MIT 许可及字体授权保留在对应模块与第三方目录；各原生依赖继续适用各自的许可。
- 手写识别引擎与模型：[手写模块来源、构建与许可证](docs/HANDWRITING.md)。
- 不能用单一 MIT 或 LGPL 声明替代所有第三方许可证。

## 上游 README（历史参考）

下面保留 Fcitx5 Android 原始说明。其中的下载链接、版本、签名和服务均指上游，不代表本整合版已经发布。


[Fcitx5](https://github.com/fcitx/fcitx5) input method framework and engines ported to Android.

## Download

[<img src="https://github.com/rubenpgrady/get-it-on-github/raw/refs/heads/main/get-it-on-github.png" alt="Git it on GitHub" width="207" height="80">](https://github.com/fcitx5-android/fcitx5-android/releases/latest)
[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" width="207" height="80">](https://f-droid.org/packages/org.fcitx.fcitx5.android)
[<img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" width="207" height="80">](https://play.google.com/store/apps/details?id=org.fcitx.fcitx5.android)

You can also download the **latest CI build** on our Jeninks server: [![build status](https://img.shields.io/jenkins/build.svg?jobUrl=https://jenkins.fcitx-im.org/job/android/job/fcitx5-android/)](https://jenkins.fcitx-im.org/job/android/job/fcitx5-android/)

> [!NOTE]
> APKs downloaded from GitHub Release/F-Droid/Jenkins have the same signature, which means they're compatible when upgrading, but Google Play's do not.
> <details>
> <summary>(click here for detailed signature info)</summary>
> <ul>
> <li>Package Name: <code>org.fcitx.fcitx5.android</code></li>
> <li>Certificate SHA-256 fingerprint:</li>
> <ul>
> <li>GitHub Release/Jenkins/F-Droid</li>
> <code>E4:DB:1E:9E:DF:F1:36:29:D0:7D:E4:BB:F8:16:5F:E9:BD:85:57:AB:55:09:26:72:DA:8E:40:DB:E4:84:EC:D7</code>
> <li>Google Play</li>
> <code>06:53:6F:F6:E8:76:C0:14:E1:4B:44:6F:61:FA:2B:80:9E:06:67:39:A1:D1:17:0D:0A:7A:89:88:4C:48:00:33</code>
> </ul>
> </ul>
> </details>

In case you want Fcitx5 on other platforms: [macOS](https://github.com/fcitx-contrib/fcitx5-macos), [iOS](https://github.com/fcitx-contrib/fcitx5-ios), [HarmonyOS](https://github.com/fcitx-contrib/fcitx5-harmony), [ChromeOS](https://github.com/fcitx-contrib/fcitx5-chrome), [Windows](https://github.com/fcitx-contrib/fcitx5-windows); or [try Fcitx5 in the browser](https://fcitx-contrib.github.io/online/index.html)

## Project status

### Supported Languages

- English (with spell check)
- Chinese
  - Pinyin, Shuangpin, Wubi, Cangjie and custom tables (built-in, powered by [fcitx5-chinese-addons](https://github.com/fcitx/fcitx5-chinese-addons))
  - Zhuyin/Bopomofo (via [Chewing Plugin](./plugin/chewing))
  - Jyutping (via [Jyutping Plugin](./plugin/jyutping/), powered by [libime-jyutping](https://github.com/fcitx/libime-jyutping))
- Vietnamese (via [UniKey Plugin](./plugin/unikey), supports Telex, VNI and VIQR)
- Japanese (via [Anthy Plugin](./plugin/anthy))
- Korean (via [Hangul Plugin](./plugin/hangul))
- Sinhala (via [Sayura Plugin](./plugin/sayura))
- Thai (via [Thai Plugin](./plugin/thai))
- Generic (via [RIME Plugin](./plugin/rime), supports importing custom schemas)

### Implemented Features

- Virtual Keyboard (layout not customizable yet)
- Expandable candidate view
- Clipboard management (plain text only)
- Theming (custom color scheme, background image and dynamic color aka monet color after Android 12)
- Popup preview on key press
- Long press popup keyboard for convenient symbol input
- Symbol and Emoji picker
- Plugin System for loading addons from other installed apk
- Floating candidates panel when using physical keyboard

### Planned Features

- Customizable keyboard layout
- More input methods (via plugin)

## Screenshots

|拼音, Material Light theme, key border enabled|自然码双拼, Pixel Dark theme, key border disabled|
|:-:|:-:|
|<img src="https://github.com/fcitx5-android/fcitx5-android/assets/13914967/bd429247-62d9-4c78-bab8-70ef3ce47588" width="360px">|<img src="https://github.com/fcitx5-android/fcitx5-android/assets/13914967/3ae969c1-7ed0-4f92-a5df-19dc8c90a8c3" width="360px">|

|Emoji picker, Pixel Light theme, key border enabled|Symbol picker, Material Dark theme, key border disabled|
|:-:|:-:|
|<img src="https://user-images.githubusercontent.com/13914967/202181845-6a5f6bb2-a877-468c-851a-fd7e66e64ed4.png" width="360px">|<img src="https://user-images.githubusercontent.com/13914967/202181861-dd253439-1d5e-4f5f-9535-934f28796a6b.png" width="360px">|

## Get involved

Trello kanban: https://trello.com/b/gftk6ZdV/kanban

Matrix Room: https://matrix.to/#/#fcitx5-android:mozilla.org

Discuss on Telegram: [@fcitx5_android_group](https://t.me/fcitx5_android_group) ([@fcitx5_android](https://t.me/fcitx5_android) originally)

## Build

### Dependencies

- Android SDK Platform & Build-Tools 35.
- Android NDK (Side by side) 25 & CMake 3.22.1, they can be installed using SDK Manager in Android Studio or `sdkmanager` command line.
- [KDE/extra-cmake-modules](https://github.com/KDE/extra-cmake-modules)
- GNU Gettext >= 0.20 (for `msgfmt` binary; or install `appstream` if you really have to use gettext <= 0.19.)

### How to set up development environment

<details>
<summary>Prerequisites for Windows</summary>

- Enable [Developer Mode](https://learn.microsoft.com/en-us/windows/apps/get-started/enable-your-device-for-development) so that symlinks can be created without administrator privilege.

- Enable symlink support for `git`:

    ```shell
    git config --global core.symlinks true
    ```

</details>

First, clone this repository and fetch all submodules:

```shell
git clone git@github.com:fcitx5-android/fcitx5-android.git
git submodule update --init --recursive
```

Install `extra-cmake-modules` and `gettext` with your system package manager:

```shell
# For Arch Linux (Arch has gettext in it's base meta package)
sudo pacman -S extra-cmake-modules

# For Debian/Ubuntu
sudo apt install extra-cmake-modules gettext

# For macOS
brew install extra-cmake-modules gettext

# For Windows, install MSYS2 and execute in its shell (UCRT64)
pacman -S mingw-w64-ucrt-x86_64-extra-cmake-modules mingw-w64-ucrt-x86_64-gettext
# then add C:\msys64\ucrt64\bin to PATH
```

Install Android SDK Platform, Android SDK Build-Tools, Android NDK and cmake via SDK Manager in Android Studio:

<details>
<summary>Detailed steps (screenshots)</summary>

**Note:** These screenshots are for references and the versions in them may be out of date.
The current recommended versions are recorded in [Versions.kt](build-logic/convention/src/main/kotlin/Versions.kt) file.

![Open SDK Manager](https://user-images.githubusercontent.com/13914967/202184493-3ee1546b-0a83-4cc9-9e41-d20b0904a0cf.png)

![Install SDK Platform](https://user-images.githubusercontent.com/13914967/202184534-340a9e7c-7c42-49bd-9cf5-1ec9dcafcf32.png)

![Install SDK Build-Tools](https://user-images.githubusercontent.com/13914967/202185945-0c7a9f39-1fcc-4018-9c81-b3d2bf1c2d3f.png)

![Install NDK](https://user-images.githubusercontent.com/13914967/202185601-0cf877ea-e148-4b88-bd2f-70533189b3d4.png)

![Install CMake](https://user-images.githubusercontent.com/13914967/202184655-3c1ab47c-432f-4bd7-a508-92096482de50.png)

</details>

### Trouble-shooting

- Android Studio indexing takes forever to complete and cosumes a lot of memory.

    Switch to "Project" view in the "Project" tool window (namely the file tree side bar), right click `lib/fcitx5/src/main/cpp/prebuilt` directory, then select "Mark Directory as > Excluded". You may also need to restart the IDE to interrupt ongoing indexing process.

- Gradle error: "No variants found for ':app'. Check build files to ensure at least one variant exists." or "[CXX1210] <whatever>/CMakeLists.txt debug|arm64-v8a : No compatible library found"

    Examine if there are environment variables set such as `_JAVA_OPTIONS` or `JAVA_TOOL_OPTIONS`. You might want to clear them (maybe in the startup script `studio.sh` of Android Studio), as some gradle plugin treats anything in stderr as errors and aborts.

## Nix

Appropriate Android SDK with NDK is available in the development shell.  The `gradlew` should work out-of-the-box, so you can install the app to your phone with `./gradlew installDebug` after applying the patch mentioned above. For development, you may want to install the unstable version of Android Studio, and point the project SDK path to `$ANDROID_SDK_ROOT` defined in the shell. Notice that Android Studio may generate wrong `local.properties` which sets the SDK location to `~/Android/SDK` (installed by SDK Manager). In such case, you need specify `sdk.dir` as the project SDK in that file manually, in case Android Studio sticks to the wrong global SDK.
