# 北极狐

小狐狸输入法的 LSPosed 动效框架。原生键帽用关键帧形变，透明前景或背景用 HTML、Canvas 和 JavaScript 绘制。模块不附带主题。

[挂载点与开发指南](module/src/main/assets/API.md) · [花信示例](examples/bloom) · [极夜背景](examples/nebula)

使用 JDK 17、Android SDK 36、Build Tools 36.1.0、Gradle 9.6.1 运行 `gradle :module:assembleRelease`，自行签名。作用域仅勾选小狐狸，重启小狐狸。在 examples/bloom 目录内把文件直接压成 ZIP，在「北极狐」导入，允许位置反馈后试打。示例使用本地资源，应用前请审查第三方脚本。

适配基线为 0.0.1-947-g1e581047。当前为开发预览版。
