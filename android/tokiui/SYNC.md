# TokiUI 快照

这个目录是 [TokiUI](https://github.com/ichiyotsu/TokiUI) 的只读快照，给公开仓库的 CI 用。TokiMusic 不能在 CI 里用 `../TokiUI` 这种兄弟路径，因为 TokiUI 是私有仓库。

- 来源标签：`v0.1.4`
- 来源提交：`0edda3289be65e0ddd531515352d309a72f5089e`（正式版 Android TokiStudio 0.1.4；语义 token 版本仍是 `0.2.0-b1`）
- 包含：`src/main/kotlin/com/tokiui/semantic/`（官方解析器，不改逻辑）和 `tokens/*.json`（官方语义 token 与场景清单）
- 不包含：TokiStudio 的界面代码。TokiMusic 自己的界面只调用 `SemanticTokens.parse`，不把色值抄进 Kotlin。
- 字体（Inter、PingFang SC、Noto Sans JP/KR）不在这个目录里，直接放在 `android/app/src/main/res/font/`，同样是提交进仓库的。

刷新：从 TokiUI 标签 `v0.1.4`（或更新的正式标签）原样覆盖上面两类文件，并改本说明里的标签和提交号。不要手改解析器或 JSON，也不要在应用源码里另写一套色板。


## Test.40 · Codesign Gaussian Dock

独立新版 Codesign tokens 取自 [2026-12-29.2](https://github.com/ichiyotsu/Codesign/blob/5a5a40425783363258f5a4fbd99a12eec010e98a/tokens/codesign.gaussian-dock.tokens.json)。Android Test 实现对应于共享 DockGeometry、GlassVisualization、OverlayTitleHeader。TokiUI 旧语义 parser 和其他平台无需迁移。测试包沿用 Android 16+ 和原 Test-next 签名，正式版不变。


## 2026-12-30 · Codesign icon-only and neutral rim candidate

独立新版 Tokens 同步至 [2026-12-30.1](https://github.com/ichiyotsu/Codesign/blob/686302044f6d086351a58e7d9ce2d71da0765263/tokens/codesign.gaussian-dock.tokens.json)。悬浮导航保持 56/48/4dp 几何，24dp 图标居中，所有手机与 Pad 浮动底栏仅图标，语言名称留给无障碍语义。顶栏、筛选、底栏、MiniPlayer、详情及弹窗复用同一中性色 0.5dp 边缘和 1.5/1dp 阴影，不增加高光、双线，保留 16/32/48dp 渐进真高斯和 100% 纯色。此分支仅构建验证，版本、签名及现有 Release 不变。


Codesign 2026-12-30.2（token blob 6521741ef883f90a29b6ab6e1a7269ba60ed5739）：主标题保持 64dp 行、56dp 胶囊，实际名称放在下一行单独 48dp 小标题胶囊（24dp 外边距/14sp）。不存在副标题时不占空间；包含真实名称且自然单行省略，统一量测状态栏、主行、小标题总高度，悬浮分类使用实测 topPadding。


Codesign [2026-12-30.3](https://github.com/ichiyotsu/Codesign/blob/8146bea248e820422dfa5eed8b66a783c3a7b0bd/tokens/codesign.gaussian-dock.tokens.json)：恢复正式版实际导航几何，72dp 外壳、56dp 选中块、8dp 四边内距、64dp 名义项宽，独立搜索56dp/8dp；按压拉伸不改变量测和触控区域（X≤1.10/Y≤1.08，减少动效无装饰动画）。主/副标题、探索/搜索实际分类及显示中的歌手悬浮分类报告实测最末边，顶部/底部 Gaussian mask 满强度至该边，再24dp平滑渐隐；艺术封面独立处理。详情副标题仅真实溢出才缓慢 marquee，显示区域淡边和减少动效静态，完整文本不变。候选 CI，仅构建验证，不发布。


## Canvas Test.11 · contextual detail and scroll motion candidate

依据 [Codesign 2026-12-30.7](https://github.com/ichiyotsu/Codesign/blob/894d989c13f0e8b58c57636d369363816505e699/tokens/codesign.gaussian-dock.tokens.json)（原样快照）与 TokiCanvas Test.11 概念（作者组合组、真实溢出方向渐隐和区段标题自动切换）作音乐场景原生适配：歌手简介与已取得专辑预览组合，深一层专辑容器与全部入口复用现有专辑页流程，不新增数据请求；专辑段进入悬浮列表时副标题切换，反向滚动恢复歌手名，180/120ms 淡入淡出，减弱动效时关闭动画。作品型横滑列表共享 16dp、最多22%宽度的双向渐隐，仅在有真实隐藏内容时启用，RTL镜像；不改拖拽排序和播放功能。探索筛选仅实际纵向位移期间淡出，160ms后恢复，减少动效时常驻。已有72/56/8dp导航、底部随键盘搜索、四档高斯保留。不发版。


## Canvas Test.11 · shared recorded-native Gaussian renderer

Source: [Codesign shared runtime](https://github.com/ichiyotsu/Codesign/tree/0c56896edb5f2ba19916813e377e4d5a85834a01/android/compose-gaussian); byte-identical adapter plus Apache-2.0 renderer subtree originally recorded from Canvas Test.11 tag 2d4694c3c14af9abd57c4458e30f54ac847e4c93 (renderer tree a31a096679eb41cf4b990f09839ec650ec6d0854). License and README preserved in renderer. Native top uses NexioUI 0.2.2; direct SoftGlass 0.1.12 module substituted by exact source composite. Main body, local Explore, Search, phone artist section use real recorded layers; root dock, mini-player, title capsules and bottom progressive use shared single Gaussian plus one veil; top uses native COUI progressive, not full-strength plateau/24dp Haze alpha-mask approximation. Legacy modal/artwork Haze stays isolated. Four visualization presets preserved (100 no backdrop recording). Debug-only synthetic stripes activity validates actual renderer; not included in signed release.

## Canvas Test.11 · direct shared icon dock and clear surroundings

Canonical Codesign runtime snapshot [23165cc7ea92495cad0f6694754c2587ce23b22a](https://github.com/ichiyotsu/Codesign/tree/23165cc7ea92495cad0f6694754c2587ce23b22a/android/compose-gaussian): byte-identical `CodesignIconDock.kt` and unit tests. The product-neutral dock consumes Music routes, localized labels, clipped shape, 72/56/8dp geometry and existing 56dp adjacent search; neutral #19191D/#F7F7F8 veil, inactive icon .72, single drag/selection pill (.12/.16 active ink), Canvas spring and release bridge. Root chrome no longer draws a broad bottom progressive layer; only actual dock/search/MiniPlayer capsules sample. The same native top remains unchanged, with top-only routing to prevent inadvertent bottom reintroduction. Existing artwork/detail list decorative color fades remain separate. Debug fixture tests clear sharp surroundings beside actual dock, not a full-width bottom wash. No release or signing changes.

## Canvas Test.11 · shared settings layout

Canonical Codesign [e8e901153322550d4e9969df27317c9bb302ec56](https://github.com/ichiyotsu/Codesign/tree/e8e901153322550d4e9969df27317c9bb302ec56/android/compose-gaussian) snapshot: exact `CodesignSettings.kt` and tests. Product routes are Music-owned: Mine retains editable account, existing category navigation, account/source/testing locks and preferences. Actual Canvas geometry: 16dp page inset, 8dp group/inner spacing, G2 20dp group, 12/8dp rows, 56dp minimum, 12/10dp inset, 24dp icon, neutral .8 surfaceContainerHighest, 17/14sp text. Root settings uses measured independent floating title and same native top Gaussian over recorded page, safe IME/nav, clear lower region; no persistent dock. Existing subpage scroll positions and reduced motion retained. Existing Mix cover hero uses 20dp real-cover card, full pill if no artwork. No release.

## Test.45 · Music-native settings and Android 12+

Settings and nested preference pages return to the Test.43 Music-native segmented `detailListRowShape`/surface styling shared with playlist details, rather than the Canvas settings-specific geometry. The general Codesign renderer, floating headers, icon dock, search, and existing Mix cover radius remain unchanged. Test minSdk is now 31. 31–32 uses the recorded RenderEffect Gaussian + progressive mask because Nexio COUI requires RuntimeShader; runtime shaders and predictive-back progress remain platform-gated, and the local audio permission uses READ_EXTERNAL_STORAGE through 32 and READ_MEDIA_AUDIO from 33. Retain the same Test identity and signing lineage.

## Canvas Test.12 · shared Todesign pull-to-refresh

Canonical Todesign source snapshot [71bd2a6da7000ece370d31789c47ee33b92ad101](https://github.com/ichiyotsu/Todesign/tree/71bd2a6da7000ece370d31789c47ee33b92ad101/android/compose-gaussian): `CodesignPullToRefresh.kt` and its unit tests. Directly wraps Apache-2.0 Miuix `miuix-ui-android:0.9.5-beta03`, as used by verified Canvas Test.12 source 836b12201e9d66e1d042a59fd776f72f1e95a314 (Miuix upstream [v0.9.5-beta03 license](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-beta03/LICENSE)). No AGPL app source or Miuix theme imported. Music owns four localized captions and neutral text color; ring 20dp, bold caption 14sp, actual drag threshold haptic, refresh/completion animation. The measured chrome bottom plus 12dp tail and real scrolling content top determine the indicator position. Explore chrome remains a sibling of the moving scrolling content, not under the pull container. Home/local source and Explore music use existing refresh jobs; Explore memory recalculates local ranking only and tracks the completed generation. Music retains its current theme/MaterialKolor dependency; the Miuix dynamic-palette integration is not used. The offline debug compatibility fixture verifies gesture/refresh/completion and chrome placement without online content.
