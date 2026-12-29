# 北极狐

小狐狸输入法的 LSPosed 动效框架。原生键帽用关键帧形变，透明前景或背景用 HTML、Canvas 和 JavaScript 绘制。模块不附带主题。

[挂载点与开发指南](module/src/main/assets/API.md) · [花信示例](examples/bloom) · [极夜背景](examples/nebula)

使用 JDK 17、Android SDK 36、Build Tools 36.1.0、Gradle 9.6.1 运行 `gradle :module:assembleRelease`，自行签名。作用域仅勾选小狐狸，重启小狐狸。在 examples/bloom 目录内把文件直接压成 ZIP，在「北极狐」导入，允许位置反馈后试打。示例使用本地资源，应用前请审查第三方脚本。

适配基线为 0.0.1-947-g1e581047。当前为开发预览版。

## 分层动效与独立设置

从桌面或 LSPosed 打开 **北极狐**，选择图层即可进入小狐狸内的包管理页。也可从小狐狸设置 → 北极狐进入。每个示例目录分别打 ZIP，目录本身不入包。导入后预览并应用，同层替换，跨层叠加。各层可分别停用。

| 示例 | 实际效果 | 开启方式 |
| --- | --- | --- |
| [薄荷晨雾](examples/mint) | 基层浅绿光斑 | 无需事件授权，实心键帽可能遮住背景 |
| [瓷面 · 轻叩](examples/porcelain) | 键面立体描边、原生按压形变、原创短音 | 位置授权后绘制真实键面轮廓，音效另开。预览使用虚拟键位，不播放音效 |
| [蓝滴](examples/droplet) | 上层蓝色触点和波纹 | 只给节奏时在中心显示，允许位置后跟随按键中心 |

**北极狐 → 长按菜单 → 药丸背景** 默认跟随工具栏。关闭后设置六位 RGB 底色和 0–32 dp 圆角，可撤销上次保存或恢复默认。保存后重启小狐狸输入法进程。与动效包分开保存，停用图层不会重置药丸。

[创作者清单规范](docs/wallpaper.schema.json) · [离线检查](tools/check_examples.py) · [原创音效生成源码](tools/samples.py)。在仓库根目录运行 `python3 -B tools/check_examples.py`，需要 Python 3 和 Node.js。检查不运行网页或 Android 应用。

[通用主题 · 与伏羲互通](docs/PORTABLE.md)
