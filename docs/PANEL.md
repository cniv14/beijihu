# 浅海 · PolarUI 1

在主题页导入 [tidepanel.zip](collection/tidepanel.zip)，选择主题 → 配置 → 通用媒体 → H5 外观接管。预览使用真实网页和三行虚拟几何，首帧就绪后确认，北极狐还需保存。重新展开键盘。关掉同一开关恢复扩展模式，也可以选择系统主题。北极狐首页另有恢复按钮。947 的设置首页在下次创建时将外观行改指北极狐；不移除原 Activity，不修改宿主配置。

[源码](examples/tidepanel/panel1.html) 使用 API 2 的 media.version=1，base 保留名 panel1.html。仅这个位置、完整 SHA-256 匹配 PolarPanel 才会运行 JS。改动后须审查 HTML 和运行库、同步双端摘要及测试，未匹配仅保存。授权仅存在本机。Android 8+。整页接管限定为键区底板和键帽底图，模板不使用通用透明度；不替换工具栏、候选、原生字形、触控、无障碍和手势。伏羲已有整页位图优先，编辑和搜索不接管；北极狐限定 947 n01，原有上层装饰可叠加。密码等敏感字段禁用接管。超时或渲染进程退出恢复原生绘制。

* PolarUI.version、capabilities() 和 subscribe((type,data)=>...)，订阅返回取消函数。layout 为 {w,h,boxes}，每项 [x,y,width,height]，仅物理几何。visibility 为文档可见布尔值。action('tint','#42dacc') 修改局部高光，其他动作返回 {error:'UNSUPPORTED'}。没有输入、候选、命令、联网、设置写入或通用原生桥。
* PolarLive2D.load(canvas, moc3Base64, pngDataURL) 使用本地 WebGL。仅小型 Cubism 3 v1 单个无蒙版网格、单轴线性形变，须自备获授权模型和贴图并随模板审核。返回 setParameter(v)、setExpression(v)（同一轴数值，范围 ±1）、playMotion(target,ms)（线性过渡）、transform(xPercent,yPercent,scale)、resize(w,h)、hide/show、pause/resume。没有 motion3、表情文件、物理或完整 SDK。示例不包含角色模型。旧北极狐分层页仍可使用 PolarLive2D.open。

## PolarUI 2 · 鸢尾

[导入鸢尾 ZIP](collection/irisdeck.zip) → 选择主题 → 配置 → H5 外观接管。伏羲可选择预览页，使用与键盘相同的 KeyboardGrid 排版，展示静态键名；北极狐预览为虚拟格，实用时匹配宿主。升级旧版本后请重新确认，授权与页面完整 SHA-256 绑定。

[HTML 源码](examples/irisdeck/panel2.html) 保持至 `// AUTHOR` 换行结束的部分逐字节不变，尾部保留换行和 `</script>`。允许自己编写 1–24 行下列 JS 调用，UTF-8、LF、无缩进或空行：

```js
PolarUI.action("deck","#324577");
PolarUI.style("north","#bceefa",12);
PolarUI.style("wide","#aaddff",20);
```

deck 修改底板，style 依次匹配 all、north（顶部 22%）、middle、south（下缘超过 85%）、edge、wide（大于中位宽度 1.35 倍）、night。后写覆盖先写，圆角整数 0–24。layout 消息新增 night。visibility 和 subscribe 保留，v2 以 deck 替换 tint。越界参数、额外表达式、改动运行库、外链或任意脚本拒绝运行。没有向第三方开放通用 JS 解释器或实时按键流。

[布局定义](examples/irisdeck/pack.json) 采用伏羲 pages，full、minimal26、minimal9、numbers 四页，行数 1–7，每行 1–14 键，weight 0.5–3、inset 0–3，键 width 0.5–8、before 0–4。tap/up/down/hold 和 wheel（2–16 项）经 ResourcePacks.action 校验，再由真实手势操作。示例顶行上滑数字、逗号轮盘、宽空格。原生候选、工具栏与弹层不传给 JS。北极狐保存含 pages 的原包，使用 947 实际布局，管理中取回原包，不导入伏羲引擎动作。两端均不提供代码提交文本或读取编辑器的 API。

### 本地单网格角色

自备有权使用的 MOC3 v1 小模型与对应 PNG。运行 `python3 iris-model.py own.moc3 texture.png own.zip`，导入新 ZIP 并预览。脚本只检查头、尺寸及预算，不承诺模型兼容。新模板允许在 AUTHOR 区写一次 `PolarUI.model("模型Base64","PNGBase64");` 及其后一次 `PolarUI.motion(0.8,1200);`。不含 data URI 前缀。整页含资源最多 32768 字节，PNG 最长边 1024，建议小于 256。运行时验证索引、关键帧和顶点范围。模型用独立低透明度画布，在右上角播放一次，不监听触摸；失败时保留键盘。没有附带角色、SDK 或真实模型测试结果。离线测试 `node irisdeck-test.cjs` 用合成缓冲和模拟 WebGL 校验插值及错误处理。

### 原生区域与命令边界

在新版鸢尾 AUTHOR 区可以另写一行 `// toolbar=theme,Layouts,language,Emoji,Edit`。这行由伏羲直接解析，仅在接管首帧就绪、允许个性化且常规工具栏可见时应用。允许 1–6 项，取值 theme、Layouts、language、Emoji、Edit、width、punct，自动去重并保留输入法选择、设置、收起。每个入口由原生按钮展示和处理，网页不能代点。候选区通过 pack.json 的 appearance.candidate_top 和 candidate_bottom（0–16）控制留白，文字和点选始终由原生处理。947 不替换工具栏和候选控件。

| 接口 | 伏羲 | 北极狐 947 |
|---|---|---|
| PolarUI.layout / visibility | 只发送矩形、大小、夜间状态和文档可见性 | 同左，几何来自 n01 |
| 触摸、候选内容、光标、剪贴板、编辑器命令 | 不提供给接管网页 | 不提供给接管网页 |
| pages、wheel 按键弹层、工具栏 | 原生映射 | 仅保存原包 |
| 旧版独立动效事件 | 不映射 | 保留原权限，不转发给接管模板 |
| 未知接口、未审核页面、其他宿主版本 | 不执行未知调用 | 不接管 |

## 北极狐 947 原生分区

[冰湖 ZIP](collection/glacier.zip) / [清单](examples/glacier/pack.json)。导入并选择，配置 → 原生分区，点按对应按钮切换色阶，保存并重新展开。扩展与接管均可用，无须开启网页。主题通过 controls 注册四项独立 enum，依次为宿主原样、调色板索引 4、6、8（从 0 起）。每项必须有四个选项，无 visibleIf。已注册项更新 default 并随通用 ZIP 导出，未注册项只存本机。伏羲保留参数但不绘制 947 宿主区域。原有药丸独立背景设置仍优先决定底图。

| ID | 947 实测静态路径 | 能力 |
|---|---|---|
| polar_bar | dj0.I0 → up.n → io0，getShowingCandidateList 为假 | 工具栏轮廓、轻染 |
| polar_candidates | 上述同一容器，布尔值为真 | 候选区域独立配色 |
| polar_grid | dj0.u → e31，必须与挂载父对象相同 | 键区边框与轻染 |
| polar_popup | dj0.y → fd1.k，fd1.m 创建的直接 FrameLayout 子项 | 长按弹层边框与轻染 |

依据 0.0.1-947-g1e581047 APK 的 classes.dex。dj0.setToolbarTools 同样检查 io0 的上述布尔值，getter 只返回 R 布尔字段。未订阅 setCandidateState、setCandidates、setTools 或任何项目文本。样式只挂在本机 ViewOverlay，无可点击控件。切换敏感编辑器、失去可见性、类型不符或关闭主题时移除。悬浮候选、系统窗口和其他弹层没有稳定的同一挂载点，不接管。点击、长按、候选选择和系统入口只走宿主原动作，页面无法派发宿主消息。接管设置页仅替换首页指定外观入口，原 Activity 保留。

## 创作者本机的 model3 驱动协议 1

[Node 适配工具](../tools/model3-local.cjs) 和 [可运行的模拟驱动](../tools/test_model3.cjs) 用于独立、断网的创作环境。工具没有内置 SDK，不是 Android 插件，不会把第三方运行库加载到小狐狸。使用者须确认本地驱动及资产许可，驱动必须来自可信的开发环境，绝不从主题加载。Node 进程本身并非安全沙箱，离线和文件权限由开发环境限制。

1. 将根目录 model3.json 与其引用的文件作为 Map（相对路径 → Uint8Array）交给 inspect(files, entry)。仅接受 Version 3，包含 Moc、Textures，可选 Motions、Expressions。禁止额外文件、外链、音轨引用、物理和姿势扩展。最多 64 个文件、总计 24 MiB、单个 8 MiB、JSON 单个 1 MiB、最多四张 2048×2048 PNG、总像素不超过 8388608。此步骤检查引用和元数据，完整二进制、曲线和纹理解码仍由驱动负责。
2. 调用 await mount(files, entry, driver)。driver.version 为 1，mocVersions 为支持的 MOC3 头版本字节数组。open(assets, entry) 使用内存映射，返回自己的渲染对象，禁止对未知资源回退到网络或磁盘。驱动自行管理渲染画布和 SDK 生命周期。
3. capabilities() 返回驱动支持的方法。playMotion(group,index)、setExpression(name) 映射到已声明路径后调用驱动同名方法；setParameter(name,value) 受驱动 ranges 映射的 [min,max] 限制。transform(x,y,scale) 仅接受 ±1 位置和 0.1–4 缩放。pause、resume、close 交给驱动；关闭后拒绝调用。错误码包含 RUNTIME_VERSION、UNKNOWN_MOTION、UNKNOWN_EXPRESSION、RANGE、UNSUPPORTED、CLOSED。运行 node tools/test_model3.cjs 检查协议。

没有获得授权的真实驱动或模型，未验证第三方 SDK 的解码、渲染及设备性能。手机端继续使用上文的单轴单网格接口。
