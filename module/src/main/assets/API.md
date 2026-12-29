# 北极狐动效包 API 1 和 2

在小狐狸设置 → 北极狐导入 ZIP。先点预览区域，再按需允许位置反馈，应用后用「试打」检查真实按键。用「使用原外观设置」停用。位置与节奏可能推断输入，只启用可信包。试打框仍使用小狐狸原输入流程。

## 最小包

ZIP 根目录直接放 wallpaper.json 和 index.html，不套外层文件夹。UTF-8，文件名用英文字母、数字、下划线或连字符。最多 128 项，压缩前后各不超过 16 MiB，清单最多 8192 字节，单个 HTML 最多 512 KiB。JS、CSS、PNG、WebP、GIF、JPEG、SVG、WOFF 和 WOFF2 使用相对路径。

```json
{"api":1,"name":"弹跳","layer":"overlay","motion":{
 "down":[{"ms":70,"sx":1.12,"sy":0.8}],
 "up":[{"ms":90,"sx":0.9,"sy":1.15}],"reset":120
}}
```

index.html 可以只写 <body></body>。overlay 是透明前景，能跨越按键绘制，勿铺满不透明底色。background 是默认背景层，原主题的实心键帽会遮挡它。surface 在原生按键上方、overlay 下方。每层各选一个包，三层独立 WebView，不更改键区布局。可为每包设置 0–100% 视觉不透明度，透明不等于停用。旧版单包依照 layer 继续显示，首次替换或关闭该层后以新选择为准。多层定义 motion 时只取第一份有效配置，依次为 surface、overlay、background。

## 原生键帽

motion.down、hold、up、cancel 均为数组，各最多 32 帧。每帧 ms 是这一步用时，8 至 1200 毫秒。ease 可选 linear、in、out（默认）、smooth。未写属性沿用上一帧。松开与取消从当前姿态衔接，最后用 reset 毫秒复原，默认 75。按下序列结束后等待 delay 毫秒，默认 160，然后往返播放 hold。

- sx、sy 为横纵比例，范围 0.2 到 2。
- dx、dy 为按键宽高的倍数，范围 -1 到 1，右下为正。
- rotate 为角度 ±360，skewX、skewY 是斜切角度 ±55，alpha 为 0 到 1。
- motion.pivotX 和 pivotY 为相对原点，0 到 1，默认中心。
- motion.keys.g 可以完整替换 G 键的动效定义。按键当前显示标题在本机转小写匹配，不向网页发送标题。见 examples/bloom/wallpaper.json。
- 这些是整体仿射变换，不会改变触摸热区。任意轮廓和逐点形变可在透明 Canvas 里绘制。

## JavaScript

页面启动时读取 Polar.api 和 Polar.settings。Polar.on(name, callback) 返回取消订阅函数。页面不能调用原生上屏或读取编辑框。资源仅从包内加载，不要依赖外网。

```js
Polar.on('key', e => {
  if (e.phase !== 'down') return
  const x = e.x * innerWidth
  const y = e.y * innerHeight
  const size = Math.min(e.width * innerWidth, e.height * innerHeight)
  // 从 x,y 启动一个独立粒子系统
})
```

- key 包含 phase（down/up/move/cancel）、pointer、归一化键中心 x/y 和宽高 width/height。左上角为零，move 最快约 32 毫秒一次。预览使用触点和模拟大小。
- touch 是兼容事件，仅含 phase、x、y。beat 每次按下触发一次。
- 实键事件需用户按包授权。标准密码、非文本和禁止个性化学习的输入框不发事件。敏感输入也停用模块按键形变与音效。
- ready 含 preview。resize 给出物理像素 width、height。visibility 的 visible 为 false 时停止动画。使用 CSS 像素绘图时参考 innerWidth 和 innerHeight。
- 在清单 options 中声明最多 18 个选项。例如 [{"id":"life","label":"时长","default":480,"min":240,"max":900}]。布尔 default 生成开关，数字需要 min/max。settings 事件给出当前值对象。预览调节实时发送，应用后按包保存。

## 事件与声音扩展

- ready 还提供 layer。layout.landscape 是系统横屏标志，theme.dark 是系统深色模式，不代表宿主配色。就绪、视图尺寸或系统配置变化时发送。隐藏时暂停页面，切包或卸载视图销毁页面并释放音池。
- 新包默认不发送实键事件。开启节奏后可监听 beat 和 gesture，后者的 action 为 down、cancel、up 或释放时识别的 click、long、left、right、upward、downward。滑动阈值为两倍系统触摸容差，长按按系统超时判断，释放先发分类再发 up。属于单触点视觉估计，不代表宿主已提交输入。离线预览始终允许模拟手势。
- 位置授权包含节奏，另发 key、touch。实键仅提供键中心，非屏幕坐标。surface 还可监听 caps，rects 为归一化左上角 x、y 和 w、h，无标签或键码。首次显示时若编辑器尚未就绪，可在首次有效触碰后收到。预览自行使用虚拟网格。坐标、布局与时序可能推断输入，不应记录或发送。只安装自己审查过的包。
- WebView 禁用网络加载、文件、content、DOM 存储、外部跳转及原生脚本桥，使用 sandbox CSP 和包内资源拦截。页面没有原生播放接口，不向页面提供 WAV。受限 WebView 并非独立系统沙箱，无法保证任意恶意代码或有缺陷的系统 WebView 安全。不要运行不可信脚本。
- sounds 映射以上 action 到包内 WAV 相对路径，最多 6 项。每个样本为单声道 16 位小端 PCM，8000–48000 Hz，标准 44 字节头，无附加块，最长 500 ms。示例见 examples/porcelain。音效与网页事件分开授权，默认关闭，开启后默认音量 35%。原生 SoundPool 每层最多 2 流，跨层限频 45 ms，同时触发时先成功播放者优先。系统静音、振动、系统音量为零、加载失败或未就绪时跳过。应用后在普通文本框试打。
- 清单创作规范见 docs/wallpaper.schema.json。运行时保留 API 1 宽容解析，音频映射另做路径引用与 PCM 头、尺寸检查。

## 小狐狸挂载点

针对 com.fxliang.foxy 0.0.1-947-g1e581047。混淆名会随版本变化。迁移时逐项检查签名。

- SkyHook 按包过滤。Home 使用 SettingsHomeFragment 父类 X(PreferenceScreen) 和 Preference.s(View) 添加设置入口。
- WallMenu 在 jb.onActivityResult(int,int,Intent) 接收文件选择结果，识别请求码 0x5F21。
- Polar 在 RimeInputMethodService.onCreateInputView 后弱引用服务。e31.n() 后在键区 FrameLayout 起始位置挂三个 WallLayer，键面和上层通过 translationZ 提升。
- n01.onTouchEvent(MotionEvent) 前读取事件，仅在原生 motion.keys 匹配时读取 A 字段，交给 KeyMotion 和 WallLayer.feedback，不拦截原事件。
- WallLayer 通过受限 WebView 本地加载，退出时销毁页面。WallSettings 生成配置项。没有候选排序、剪贴板同步或布局替换。

- 桌面与 LSPosed 打开 SettingsActivity，显式启动小狐狸 MainActivity。onCreate 和 onNewIntent 只接受固定页面名，不能通过 Intent 导入、授权或应用包。版本不符时关闭分层入口。
- 药丸适配依据为 fxliang/foxy 官方 v0.0.1 发布资产 com.fxliang.foxy-0.0.1-947-g1e581047-arm64-v8a-release.apk，SHA-256 为 ec13aa25209256f085dcdf4fbe1e2fb0430461ba6dab1e2ff9763ffdaac5b507。静态检查显示 fd1.m 与 fd1.g 调用 fd1.k(float,int,os0,View)，分别用于长按菜单外框和普通项。后者工厂在无键图且有工具图时走 c11.x，工具栏 io0.r 也使用 c11.x。仅独立模式替换 fd1.k 返回值，不拦截共用工厂、工具栏、选中分支或普通按键弹泡。
- 模块私有偏好只通过 AppearanceProvider 按调用 UID、唯一包名及固定版本校验后返回三个外观值。创建输入视图后异步读取，不在触摸热路径访问。进程重启前可能有旧 Drawable 缓存。系统包可见性限制、读取失败或签名不匹配时保持宿主绘制。这里的签名指 Java 方法签名。

## API 2 的旧包兼容

在「编辑 → 分层动效」中使用 wallpaper.json。旧包无需升级。api 为整数 1 或 2 时沿用相同的 Polar.api === 1、Polar.settings、Polar.model、Polar.on 和取消订阅机制。三层、动效、触摸授权、WAV 音效及事件同上。每次导入分配独立标识，不继承旧授权。页面不得使用查询串或编码路径请求资源。未按时加载会停用该层。仅运行可信包，脚本没有联网能力。

「导入主题」使用 pack.json。键区接管支持受限 Polar 兼容事件，不能依赖真实坐标、候选或按键消息。可在鸢尾模板 AUTHOR 下单独写一行：

    Polar.on("beat",()=>PolarUI.action("deck","#275482"));

「配置 → 离线网页节奏」默认关闭。每秒最多十次，无键名或位置。还可以订阅 ready、resize、layout、theme、visibility 和 settings。该兼容接口的 settings 是空对象，不传递其他主题或应用配置。

原包带 themes 及 background.type 为 html、paletteHost 为合法域名、assetKind 为 color 的伏羲主题，可以在配置页单独授权手动获取主色。只支持 /.well-known/fuxi-color.txt 路径，HTTPS 443、公网 IPv4、HTTP/1.1 200、text/plain、Content-Length 7，响应为 #RRGGBB。主色只进入本机原生配色，脚本无权发起请求。关闭授权清空缓存，重新展开键盘生效。开关立即保存，不受配置弹窗取消影响。此功能不适用于 wallpaper.json，原生触摸和候选不经网络代理。
