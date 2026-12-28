# 北极狐动效包 API 1

在小狐狸设置 → 北极狐导入 ZIP。先点预览区域，再按需允许位置反馈，应用后用「试打」检查真实按键。用「使用原外观设置」停用。位置与节奏可能推断输入，只启用可信包。试打框仍使用小狐狸原输入流程。

## 最小包

ZIP 根目录直接放 wallpaper.json 和 index.html，不套外层文件夹。UTF-8，文件名用英文字母、数字、下划线或连字符。最多 128 项，压缩前后各不超过 16 MiB，清单最多 8192 字节，单个 HTML 最多 512 KiB。JS、CSS、PNG、WebP、GIF、JPEG、SVG、WOFF 和 WOFF2 使用相对路径。

```json
{"api":1,"name":"弹跳","layer":"overlay","motion":{
 "down":[{"ms":70,"sx":1.12,"sy":0.8}],
 "up":[{"ms":90,"sx":0.9,"sy":1.15}],"reset":120
}}
```

index.html 可以只写 <body></body>。overlay 是透明前景，能跨越按键绘制，勿铺满不透明底色。background 是默认背景层，原主题的实心键帽会遮挡它。一次启用一个包。两层任选其一，都可以搭配原生形变。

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
- 实键事件需用户按包授权。标准密码、非文本和禁止个性化学习的输入框不发事件。原生形变独立运行。
- ready 含 preview。resize 给出物理像素 width、height。visibility 的 visible 为 false 时停止动画。使用 CSS 像素绘图时参考 innerWidth 和 innerHeight。
- 在清单 options 中声明最多 18 个选项。例如 [{"id":"life","label":"时长","default":480,"min":240,"max":900}]。布尔 default 生成开关，数字需要 min/max。settings 事件给出当前值对象。预览调节实时发送，应用后按包保存。

## 小狐狸挂载点

针对 com.fxliang.foxy 0.0.1-947-g1e581047。混淆名会随版本变化。迁移时逐项检查签名。

- SkyHook 按包过滤。Home 使用 SettingsHomeFragment 父类 X(PreferenceScreen) 和 Preference.s(View) 添加设置入口。
- WallMenu 在 jb.onActivityResult(int,int,Intent) 接收文件选择结果，识别请求码 0x5F21。
- Polar 在 RimeInputMethodService.onCreateInputView 后弱引用服务。e31.n() 后把 WallLayer 挂在键区 FrameLayout 的第一个子节点，前景用 translationZ 提升。
- n01.onTouchEvent(MotionEvent) 前读取事件和 A 字段，交给 KeyMotion 和 WallLayer.feedback，不拦截原事件。
- WallLayer 通过受限 WebView 本地加载，退出时销毁页面。WallSettings 生成配置项。没有候选排序、剪贴板同步或布局替换。
