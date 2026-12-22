<p align="center">
  <img src="docs/readme-assets/hero.gif" width="100%" alt="TokiMusic">
</p>

<p align="center">
  <a href="https://github.com/ichiyotsu/TokiMusic/releases/latest"><img src="https://img.shields.io/github/v/release/ichiyotsu/TokiMusic?label=APK&amp;labelColor=555555&amp;color=6366f1&amp;display_name=tag&amp;sort=date&amp;style=flat" alt="APK"></a>
  <a href="https://github.com/ichiyotsu/TokiMusic/releases/tag/0.2.1"><img src="https://img.shields.io/badge/Last%20update-2026--12--16-4cba49?labelColor=555555&amp;style=flat" alt="Last update: 2026-12-16"></a>
  <a href="https://ichiyotsu.github.io/tokipage/software/tokimusic/"><img src="https://img.shields.io/badge/Website-TokiPage-3b82f6?labelColor=555555&amp;style=flat" alt="Website: TokiPage"></a>
</p>

## 特性

- 支持网易云音乐、QQ 音乐与本地音乐，按需启用音源。
- 每日推荐、音乐搜索、歌手与歌单详情，集中管理收藏与播放记录。
- 全屏播放器、播放列表、同步歌词，支持逐字歌词与罗马音。
- 随专辑封面变化的主题配色，适配浅色和深色界面。

## 截图

Android 正式版 0.2.1 的实际运行界面（Android 16 / API 36 模拟器，按 Pixel 10 屏幕规格 1080×2424、420 dpi 配置）。

<p align="center"><img src="screenshots/0.2.1/explore.jpg" width="23%" alt="音乐探索"> <img src="screenshots/0.2.1/playlist.jpg" width="23%" alt="歌单详情"> <img src="screenshots/0.2.1/artist.jpg" width="23%" alt="歌手详情"> <img src="screenshots/0.2.1/player.jpg" width="23%" alt="全屏播放器"></p>

## 兼容性与使用

- Android 16 及以上。从 [Releases](https://github.com/ichiyotsu/TokiMusic/releases/latest) 下载 APK，通过系统安装器安装。
- 0.2.1 更换了正式包名，与较早版本并存；旧版数据不会自动迁移，建议暂时保留旧版。
- 0.2.1 的本地媒体扫描存在已知权限声明问题，等待后续修复。
- 当前优先开发 Android 手机端，其次适配 Android Pad。

## 开发与许可

Android 基于 Kotlin、Jetpack Compose、Material 3 与 Media3，需要 JDK 17 和 Android SDK 37。

```bash
cd android
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

项目尚未声明整体开源许可证，第三方组件按各自许可使用。TokiMusic 是第三方客户端，与各音乐服务官方无关。

次版本更新（如 0.1.x → 0.2.0）时复核本页和正式版截图；补丁、Beta 与 Test 的变更见 Releases。
