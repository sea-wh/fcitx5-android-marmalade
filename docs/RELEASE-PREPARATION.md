# 开源发布与构建说明

## 1. 获取源码

本项目包含固定上游 Git 子模块和本仓库维护的九键补丁。克隆主仓库后执行：

```sh
git submodule update --init --recursive
python scripts/apply-native-patches.py
python scripts/prepare-handwriting.py
```

`apply-native-patches.py --check` 只检查补丁状态，不覆盖冲突的本地修改。手写模型由脚本下载并校验 SHA-256，不提交生成的模型文件。详见 [HANDWRITING.md](HANDWRITING.md)。

## 2. 构建环境与命令

- JDK 17、Gradle Wrapper 9.9.3、Android SDK API 37、targetSdk 36、minSdk 28。
- Android Build Tools 36.1.0、NDK 28.0.13004108、CMake 3.31.6。
- Git、Python 3、ECM（extra-cmake-modules）、GNU gettext、GNU patch。
- 配置 `JAVA_HOME`、`ANDROID_HOME` 和 PATH。若 ECM 未在系统查找路径中，按实际安装目录设置 `ECM_DIR`。Windows 可使用 Git 的 GNU patch 和独立安装的 gettext。

在项目根目录执行：

```sh
# 真机 arm64 Debug
./gradlew :app:testDebugUnitTest :app:assembleDebug -PbuildABI=arm64-v8a
# 同时构建真机与模拟器
./gradlew :app:testDebugUnitTest :app:assembleDebug -PbuildABI=arm64-v8a,x86_64
# 常规 Release（需另行配置正式签名）
./gradlew :app:assembleRelease -PbuildABI=arm64-v8a
```

Windows 使用 `gradlew.bat`。APK 位于 `app/build/outputs/apk/debug/` 或 `release/`，以实际输出为准。指定 ABI 以保证语音模块与宿主一致。首次构建需要下载 Gradle、Android 和原生依赖。

### 本地覆盖升级与公开发布的区别

开发阶段已有 Debug 安装时，可用 `-PlocalUpgrade=true` 构建非调试 Release；该选项保留原 `.debug` 包名及 Debug 签名，便于同一签名的旧安装覆盖升级，不是公开发行签名。不要公开分发此本地升级 APK。常规 Release 需使用自己的长期签名证书，并在正式分发前规划与上游不同的应用标识、版本及数据迁移方案。签名和密码由外部环境提供，不提交 Git。

最近一次本地 Release 因 Google Maven TLS 连接失败，使用 `--offline -x :app:lintVitalRelease` 完成；应用单元测试 28/28 通过，但发布 Lint 尚未通过完整在线验证。该绕行仅用于本地试用，不能作为公开发布验收。

## 3. 开源与隐私

- Fcitx5 Android 基线：`0f4ef1d597e399f72e6e1e7a684e990259eded60`（LGPL）。Marmalade STT 上游提交：`c51648c0fe7cca8f92a7300809efd1c0a51261ce`（MIT）。
- 保留各组件原始许可证、版权和 NOTICE。见根目录 `LICENSE`、`marmalade/LICENSE`、`marmalade/NOTICE.upstream.md`、`marmalade-ui/LICENSE`、各第三方目录及 APK 许可证资产。
- 已内置的 Granite formatter、Smart Turn 与 Silero VAD 模型保留其来源和许可；Qwen3-ASR 等主要语音模型按需下载，不提交个人下载的模型缓存。公开再分发前应核对模型、训练数据归属说明、字体及所有第三方资产许可，并履行相应源码提供义务。
- 拼音解码、手写和本地语音识别在设备端运行；网络用于模型下载及用户主动启用的联网功能。保留上游隐私相关设置，不将个人词库、设备备份、录音、截图或日志提交仓库。

## 4. GitHub 上传前检查

```sh
python scripts/check-source-release.py
python scripts/apply-native-patches.py --check
git diff --check
git status --short
```

检查脚本是基础文件范围和补丁一致性检查，不能替代全面的历史密钥扫描、许可审计和新环境构建。上游 GitHub Actions 已保留为 `.disabled` 文件，不会自动调用上游发布任务。

当前开发仓库从上游浅克隆而来。如果 `git rev-parse --is-shallow-repository` 输出 `true`，正式推送前先获取完整历史（`git fetch --unshallow origin`，前提是 origin 仍为原上游），或明确采用保留来源记录的独立源码快照。不要直接向上游仓库推送。

创建自己的空 GitHub 仓库，确认审核后的文件范围后提交，再添加独立远端（例如 `git remote add github <你的仓库URL>`），使用 `git push -u github HEAD:main`。此操作需要自己的 GitHub 仓库地址和权限。不要把签名、个人模型、生成 APK 或本地配置提交源码库。

## 5. 公开发行验收清单

- [ ] 在全新目录克隆所有子模块，应用补丁、准备模型，完成 Debug 和 Release 构建。
- [ ] 完成发布 Lint、许可证与隐私审查、全量秘密扫描。
- [ ] 完成九键学习/排序、手写、语音回填、密码场景和长期稳定性测试。
- [ ] 确定独立包名、版本号、正式签名及升级策略。
- [ ] 在新仓库配置独立 CI，审核后再启用自动发布。
