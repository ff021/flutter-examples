# Call Language Coach (Android)

一个用于**打电话时练外语**的安卓助手：通话开免提，App 从麦克风收音，
把对方说的话实时转写 + 翻译成你的母语（练听力），并根据对话上下文
生成几条回复建议供你照着念（练口语）。

## 为什么是「原生安卓 + 免提采集」

- **iOS 做不了真实通话场景**：苹果禁止第三方 App 访问系统通话音频，通话
  会独占音频通道。所以核心功能只能在 **Android** 上实现。
- **免提外放 + 麦克风采集**：Android 上第三方 App 同样拿不到通话音频流，
  但通话开免提后，对方声音从扬声器播出，普通麦克风就能收到。代价是有回声/
  噪音，需在较安静环境使用。
- 既然只做 Android、且要处理通话时的麦克风、前台服务、悬浮球、音量键停录
  等底层能力，**原生 Kotlin 控制力最好**，跨平台框架在这里没有收益。

## 当前进度

第一步只做 **LLM 接入**（先接你的 NewAPI），验证「翻译 + 回复建议」这条
产品逻辑，音频/ASR 还没接。当前 App 启动后是一个 LLM 测试页。

```
[已完成] LLM 抽象层 + OpenAI 兼容(NewAPI) 流式客户端 + 设置存储 + 测试UI
[待做]   麦克风流式采集 → VAD 分段 → 云端流式 ASR → 实时字幕
[待做]   前台服务 + 悬浮球/音量键「一键停录」
[待做]   TTS 把翻译读给你听、历史记录/复习
```

## 架构

```
UI (Compose)
  └─ LlmTestViewModel
       └─ ConversationCoach        ← 产品逻辑：translate / suggestReplies（含 prompt）
            └─ LlmProvider (接口)   ← 可替换的「用哪个大模型」
                 └─ OpenAiCompatibleProvider  ← NewAPI / OpenAI / Deepseek / 本地…
SettingsRepository (DataStore)      ← Base URL / API Key / Model / 语言
```

- `LlmProvider` 是「设置里选用哪个大模型」的关键接缝：换实现即可换供应商。
- `ConversationCoach` 只依赖接口，产品逻辑与传输解耦。
- NewAPI 是 OpenAI 兼容网关，一个 `OpenAiCompatibleProvider` 就能覆盖它
  聚合的所有模型。

## 构建与运行

1. 用 **Android Studio** 打开 `call_language_coach/` 目录（推荐，IDE 会自动
   配置 Gradle wrapper）。
   - 或命令行：先 `gradle wrapper --gradle-version 8.9` 生成 wrapper，再
     `./gradlew :app:installDebug`。
2. 跑到手机/模拟器后，在顶部「LLM 设置」里填：
   - **Base URL**：你的 NewAPI 地址，带版本段，如 `https://your-newapi.com/v1`
   - **API Key**：NewAPI 生成的令牌
   - **Model**：NewAPI 里配好的模型名，如 `gpt-4o-mini`
   - **对方语言 / 我的语言**：如 English / Chinese
3. 点「保存设置」，再点「翻译」和「给回复建议」验证 NewAPI 通不通。

## 已知事项 / TODO

- API Key 目前用 DataStore 明文存储，发布前需改用 EncryptedSharedPreferences
  / Jetpack Security 加密。
- Gradle wrapper 的 `gradle-wrapper.jar` 未随仓库提交，首次构建由 Android
  Studio 或 `gradle wrapper` 生成。
