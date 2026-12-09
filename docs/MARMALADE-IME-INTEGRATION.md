# Fcitx5 + Marmalade 统一输入法整合方案

> 本文保留整合过程中的架构决策与阶段性验证记录。下文的历史测试数据不代表当前版本状态；最新功能和待验收项见 [CHANGELOG.md](CHANGELOG.md)，实际构建方法见 [RELEASE-PREPARATION.md](RELEASE-PREPARATION.md)。


## 目标与验收标准

- 最终交付一个 Android APK。
- Fcitx5 保留拼音、双拼、候选词、键盘布局和原有输入体验。
- Marmalade 提供本地中文语音识别引擎与模型。
- Fcitx5 键盘工具栏保留一个小麦克风按钮。
- 点击麦克风开始录音与识别；再次点击停止。
- 只把最终识别结果直接提交到当前应用的 InputConnection。
- 首版不显示独立语音键盘、语音文字输入框或大面板；不做实时 Partial 预览。
- 密码输入框不显示麦克风按钮。
- 键盘隐藏、输入焦点结束或服务销毁时，必须停止录音并释放本次会话资源。

## 架构决策

- 以 Fcitx5 Android 作为宿主工程，保留其唯一可见的输入法键盘。
- 将 Marmalade 的 SpeechEngineManager、模型安装、设置、TextPipeline 和 sherpa-onnx/ONNX Runtime 作为内部 Android library 能力接入。
- 不通过 Android InputMethodManager 切换到第二个语音输入法。
- 不在最终 Manifest 中注册 Marmalade 的 VoiceInputService；它的语音键盘 UI 不参与日常输入。
- FcitxInputMethodService 直接持有语音控制器；控制器调用 SpeechEngineManager.listen(ListenSurface.KEYBOARD)。
- 复用 Marmalade 的 ImeTextWriter 与 LivePipeline；首版忽略 Partial，只在 Final 时写入当前输入连接。
- FcitxApplication 作为唯一 Application/Hilt 根；不合并 MarmaladeSttApplication 的 @HiltAndroidApp 注解。
- 保留 Marmalade MainActivity/SettingsActivity 作为内部语音设置入口，用于模型下载、引擎选择和设置；正常输入时不显示该界面。
- 首次麦克风权限通过轻量透明 Activity 请求；授权后自动继续本次语音输入。
- 未安装模型时打开内部语音设置页，引导下载模型。

## 语音控制器行为

1. 点击麦克风：检查录音权限。
2. 没有权限：打开系统权限弹窗；授权后自动开始识别。
3. 检查当前 Marmalade 引擎模型是否已安装；未安装则打开语音设置页。
4. 启动 KEYBOARD 会话；模型由 SpeechEngineManager 按需加载，不在键盘整个显示期间额外持有 EngineHold。
5. 忽略 SttEvent.Partial；收到 SttEvent.Final 后经 TextPipeline 清理并提交到当前输入框。
6. 再次点击麦克风调用 SpeechEngineManager.stop()；等待 Final/Flow 结束后复位按钮。
7. 输入结束或键盘隐藏时取消会话，不把未完成内容误写到新输入框；会话结束后由 EngineHolds 根据 keepLoaded、设备内存与内存压力策略释放或短暂 warm-hold。

## 2026-12-08 维护优化记录

- Fcitx 小麦克风路径移除键盘可见期间的长期 EngineHold；语音会话按需加载，结束后沿用 EngineHolds 既有策略：低内存设备及时释放，高内存设备按 warm-hold 策略短暂保温，并尊重 keepLoaded 设置。
- KawaiiBar 的语音 StateFlow 订阅绑定到输入栏 View 的 attach/detach 生命周期；输入视图重建或主题切换时取消旧 collector，避免 service lifecycleScope 长期保留旧 View。
- ModelDownloads 使用 LAZY Job：先登记 running 状态，再请求前台下载服务，最后启动实际 installer 网络任务；isRunning 同步识别尚未启动的保留任务，cancelAll 使用任务快照避免取消回调同步移除任务时修改遍历集合。
- Kotlin/C++ 边界审查：语音 Final 通过当前 Android InputConnection 直接回填，不经过 Fcitx C++ JNI；键盘按键仍由 Fcitx 原有单次事件通道处理。没有发现可安全合并的重复语音跨语言传输，因此不为追求统一而引入 Rust 或重写 JNI。
- 九键已实现为独立 T9 拼音布局：数字 1–9 通过虚拟按键状态进入 Fcitx 拼音引擎，保留 26 键英文布局；拼音预编辑与候选事件已在模拟器验证。
- 验证：app Debug Kotlin 编译、Debug APK 构建通过；单元测试 11/11 通过（StringEscapeTest 2、T9KeyboardLayoutTest 4、T9PreeditPolicyTest 2、ThemeSerializationTest 3）。模拟器实际验证了中文九键、英文 26 键、数字九键切换与拼音候选事件。
- 当前 ADB 连接的是 emulator-5554（x86_64）；尚未连接实体手机。麦克风入口已验证能打开 Marmalade STT 设置，但实体机录音、模型加载与完整语音回填仍待真机验收。

## 2026-12-08 搜狗九键视觉对齐

- 对照搜狗官方九键皮肤结构：左侧四个快捷标点、中间 1–9 三列数字键、右侧删除/重输/0，底部为符号/123/空格麦克风/中英/回车。
- 当前实现已按该结构重排；四个快捷标点独立成左侧窄栏，麦克风图标嵌入空格键，空格键其余区域仍可输入空格。
- 键帽边框默认开启，数字键采用白色独立键帽；工具栏默认展开，保留 Fcitx 工具箱、表情、输入法切换、编辑和剪贴板功能。
- 与搜狗仍有差异：顶部工具栏使用 Fcitx 自身功能图标，不复制搜狗品牌 Logo/专有搜索入口；当前完成的是布局与键帽视觉对齐，不是逐像素复刻搜狗皮肤。
- 当时的验证截图为本地生成产物，不随源码发布。

## 2026-12-08 九键拼音提示修复

- 原因：T9 模式曾直接显示候选列表第一项的拼音；九键数字存在多义性，第一候选的拼音不一定与用户实际输入的数字序列完全一致，导致输入 `64426` 时可能显示误导性的 `min gan`。
- 修复：遍历当前候选的完整拼音，将拼音字母反向映射为 T9 数字；只有反向结果与当前数字序列完全相等时才显示拼音提示。没有精确匹配时清空提示，不再拿其他候选的拼音冒充当前输入。
- 回归：模拟器清空 Chrome 输入框后实际点击输入 `6-4-4-2-6`；日志最终显示 `preedit=64 426, auxUp=ni hao`，候选首项为“你好”；点击候选后输入框实际得到“你好”。
- 构建：`:app:testDebugUnitTest :app:assembleDebug` 成功，Kotlin 单元测试 11/11 通过；新 APK 已安装到 emulator-5554。
- 当时的回归截图为本地生成产物，不随源码发布。


## 构建与兼容性约束

- Fcitx5 当前构建基线：AGP 9.5.3、Kotlin 2.4.21、Gradle 9.9.3。
- Marmalade 原工程：AGP 8.9.3、Kotlin 2.1.0、Gradle 8.11.1。
- 整合时以 Fcitx5 根工程的 Gradle/AGP/Kotlin 版本为准；Marmalade library 模块需要验证兼容性。
- Fcitx5 构建脚本要求 NDK 28.0.13004108；Marmalade 原工程使用 NDK 26.3.11579264。整合构建统一使用 NDK 28，并验证 sherpa-onnx CMake 构建。
- Marmalade 原模型存储在应用私有目录。更换 APK applicationId 后，旧模型不能直接被新包读取；若旧安装为 debuggable 包，可在手机连接后通过 adb/run-as 迁移模型与 DataStore，否则需要重新下载。
- 原始仓库必须保持不变；所有整合修改只进入独立 worktree。
- Marmalade 的隐私约束必须保留：语音在设备本地识别，音频只在内存处理；网络只用于下载模型。
- 保留 Fcitx LGPL-2.1 与 Marmalade MIT 版权/许可声明，并检查随包第三方原生库许可。

## 实施阶段

- [x] P0：Fcitx5 Debug 基线构建通过（含 arm64-v8a）。
- [x] P1：建立 Marmalade Android library 模块并接入语音引擎与原生依赖。
- [x] P2：实现 Fcitx 内部语音控制器、权限流程、模型未安装引导与生命周期清理。
- [x] P3：集成键盘麦克风入口与语音设置入口。
- [x] P4：构建单 APK，完成 Manifest 与 ABI 构建检查。
- [ ] P5：实体 Android 手机验收授权、模型加载、开始/停止、文字回填、密码框隐藏及键盘隐藏时停止。

## 源码发布

本项目保留上游源码与许可证，九键原生引擎修改以补丁形式随主仓库发布。历史本地测试截图、旧安装包和个人路径不纳入源码仓库。参见 [构建与发布说明](RELEASE-PREPARATION.md)。
