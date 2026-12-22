# TokiMusic 测试包发布规范

- **版本号：** `Test.1`、`Test.2`、`Test.3`……按 TokiMusic 自己的顺序递增，数字按数值比较。Android 和 Windows 可独立验收，不要求同时打包；其他 Toki 应用独立编号。每次发布前先确认编号，不变更常规版。
- **新 Android 测试线（Test.21 起）：** 包名固定为 `com.tokimusic.test.next`，沿用 Test.21 的签名；`versionCode` 必须严格递增。GitHub tag 为 `preview-Test.N`、标题 `Test.N`、APK 为 `TokiMusicTest.N.apk`，标记为 **Pre-release**，不设为 **Latest**。
- **旧测试线与常规版：** 旧 `com.tokimusic.test` 包与新线并存，签名、包身份和应用内更新渠道独立。常规版本保持现有包名、签名和命名方式，绝不接收 Test 更新。不得让新旧测试线相互覆盖，不使用 Debug/临时签名；保留旧 Test.20 直到作者明确决定。Windows 按其独立安装身份和既有规则验收，本轮 Android 发包不涉及 Windows。
- **发布说明：** 「测试版安装包，可能包含恶性Bug。请谨慎下载体验，还是建议安装常规更新版本哦。」
- **发包验收：** 先在 Test 分支运行对应平台测试并构建，APK 必须验证签名、包名、版本号与文件名。上传后重新下载、核对 SHA-256，再公开为预发布。发布成功、资产复验及更新渠道确认后，才按用户要求撤下被取代的同一测试线旧 Release；不移动或删除历史 Git tag，不影响旧线或正式 release。
- **渠道隔离：** 新线仅检查 `preview-Test.N` 预发布及匹配 APK；旧线仅检查其历史标签与兼容文件名。草稿、未上传完成、其他平台产物不得挡住可用更新。
- **README 与截图：** 正式次版本升级（例如 0.1.x → 0.2.0）时，复核 README 的功能、真实截图、兼容性与使用、开发与许可，并使用最新已验收正式版实际运行截图。补丁版本、Beta 和 Test 不要求每次重新截图或重写 README；不把预览示意图或旧图冒充正式版截图。
