# 中文手写输入

## 交互与边界

顶部键盘按钮可选择拼音九键、拼音26键、英文26键、数字九键、中文手写。手写是独立模式；返回键盘后保留原先的中文/英文与九键/26键偏好。手写当前只识别单个汉字，停笔后列出候选，用户点击才提交。撤笔、清空、空格、删除和返回键盘可用。切换输入焦点或关闭键盘清除未提交笔画，识别不使用网络、不保存笔画。它不等同于原生拼音词频学习。

## 来源及许可

- Zinnia 0.06：上游 https://github.com/taku910/zinnia ，源码归档 https://deb.debian.org/debian/pool/main/z/zinnia/zinnia_0.06.orig.tar.gz ，SHA-256 `ece3af93f937282971634fd81d3e997f848e8cfa958220e26a4564ca064ac20b`。识别所需源码与原始 BSD 许可保存在 `app/src/main/cpp/handwriting/zinnia/`，未复制训练工具、其他语言绑定和上游编译缓存。
- Tegaki 简体中文 0.3：上游 https://tegaki.github.io/ ，原始源码与模型归档 https://deb.debian.org/debian/pool/main/t/tegaki-zinnia-simplified-chinese/tegaki-zinnia-simplified-chinese_0.3.orig.tar.gz ，SHA-256 `63f29e7d7c7a71e94ab003353924304ab2a870a8e220a77800cf984c0620d41f`。归档含训练用 XML、模型、README 和 LGPL-2.1 许可证。
- 模型文件 `handwriting-zh_CN.model`，26,834,816 字节，SHA-256 `e16153d1ff267cd479aea260d6f71a3edda8b4ba06db2d121513adda65a4449e`。APK 资产中保留原始模型与引擎许可证。
- 对外分发 APK 时须履行各组件许可证的源码提供等义务；模型的相应源码归档应随发布提供或按许可证要求提供获取途径。本说明不是完整的发行合规审查。

## 构建与验证

运行 `python scripts/prepare-handwriting.py` 取得经 SHA-256 校验的模型；已有模型会跳过下载。模型不纳入 Git，构建 APK 时打包进 assets，首次识别时拷贝到应用私有缓存并校验，不依赖联网。C++ 识别器由 Android NDK 构建，通过 JNI 接收笔画三元组，不会把文字提交给远端服务。

构建命令：`./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest`。通过 Android instrumentation 测试真实模型识别“中”字，另须手工验证连续单字输入、撤笔、候选点击和返回布局。
