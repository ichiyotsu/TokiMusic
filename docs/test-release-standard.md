# TokiMusic 测试包发布规范

- **版本号和 Git 标签：** `Test.1`、`Test.2`、`Test.3`……按 TokiMusic 自己的顺序递增，数字按数值比较。`Test.10` 晚于 `Test.9`。Android 和 Windows 如同批发包，共用本次编号；不要求同时打包。其他 Toki 应用独立编号。
- **GitHub：** 标题 `TokiMusicTest Test.N`，标记为 **Pre-release**，不设为 **Latest**。在 `Test` 分支验收，按实际可交付平台上传 `TokiMusicTest-Test.N.apk` 和/或 `TokiMusicTest-Test.N.exe`；没有确认可用的产物就不上传。说明保留「测试版安装包，可能包含恶性Bug。请谨慎下载体验，还是建议安装常规更新版本哦。」
- **升级兼容：** Android 显示版本可改为 `Test.N`，但 `versionCode` 必须高于最后一个同包名测试包。不更换 `com.tokimusic.test` 或测试签名，也不使用临时 Debug 签名。Windows 应用内显示 `Test.N`，MSI 的数字产品版本仍独立递增，保留测试安装身份。已下载的旧数字版客户端不会发现新标签，由用户从 Releases 手动覆盖安装一次后才会自动发现后续新版本。
- **发包验收：** 先运行对应平台测试，检查下载资产、版本、包名及签名；重新下载核对可用后，才按 TokiMusic 现有规则撤下被取代的旧 Test Release。如果没发某个平台，不撤下仍唯一提供该平台当前可用包的旧 Test Release。不移动或重命名历史 Git 标签，不影响常规版。勿用旧日期编号的专用工作流切换新版本。
- **渠道隔离：** 常规版本继续采用现有版本命名和发布方式。新的 Test 客户端可识别 `Test.N` 和现有 `test-数字` 历史预发布；有对应平台成品时，新编号优先于日期编号。草稿、未上传完成和其他平台产物不挡住可用更新。
