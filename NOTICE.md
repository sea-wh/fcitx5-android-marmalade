# Third-party notices / 第三方授权说明

本项目是独立的 Fcitx5 Android 与 Marmalade STT 整合项目，不是任一上游项目的官方发行版。各组件沿用其原有许可，不能以一个许可证替代全部组件的授权。

| 组件 | 来源 | 许可证与声明 |
|---|---|---|
| Fcitx5 Android | [上游基线](https://github.com/fcitx5-android/fcitx5-android/tree/0f4ef1d597e399f72e6e1e7a684e990259eded60) | [原始 LICENSE](LICENSE)，源码中的 SPDX 与版权声明 |
| Fcitx5、LibIME、中文输入法等 | `lib/` 与 `plugin/` Git 子模块 | 固定子模块中的原始许可；本项目改动见 `patches/` |
| Marmalade STT | [上游基线](https://github.com/maxwhipw/marmalade-stt-android/tree/c51648c0fe7cca8f92a7300809efd1c0a51261ce) | [MIT 原始许可](marmalade/LICENSE)、[上游 NOTICE 原文](marmalade/NOTICE.upstream.md) |
| Marmalade UI | `marmalade-ui/`、`marmalade/third_party/marmalade-ui-android/` | [MIT](marmalade-ui/LICENSE)、[上游 NOTICE](marmalade-ui/NOTICE.upstream.md)、字体 OFL 许可 |
| Zinnia、Tegaki 中文手写 | [来源、校验和授权](docs/HANDWRITING.md) | 原始 BSD 和 LGPL 许可证 |
| 语音原生依赖、字体和模型 | `marmalade/third_party/`、`marmalade-stt/src/main/assets/` | 各组件原始许可与应用内许可证目录；详细来源见 Marmalade 上游 NOTICE |

Marmalade 的上游 NOTICE 保持原文，内部部分路径与本整合版的目录结构不同。随 APK 打包的三个 ONNX 辅助模型（Granite formatter、Silero VAD、Smart Turn）的校验值与上游 NOTICE 一致；主语音模型按需下载。

对外分发源码或 APK 时，应根据每个组件的许可履行版权保留、署名及相应源码提供义务，并另外确认字体、模型和训练数据相关的适用要求。本文件是来源索引，并非完整法律或发行合规审计。
