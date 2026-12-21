# REPO_MAP — QTranslate (ahatem/QTranslate)

## Stack
- Kotlin 2.4 (JVM), toolchain JDK 21, bytecode target JVM 11 (`buildSrc/src/main/kotlin/kotlin-jvm.gradle.kts`)
- Gradle Kotlin DSL + wrapper, version catalog `gradle/libs.versions.toml`, dependency locking (`gradle.lockfile`)
- UI: Swing + FlatLaf + MigLayout; coroutines-swing; Ktor client (HTTP); kotlin-result
- Global input: QInput + JNA (thay JNativeHook)
- Modules: `api` (plugin API) · `core` (logic/MVI) · `ui-swing` · `app` · `plugins/*`

## Core paths
- Entry point: `app/src/main/kotlin/com/github/ahatem/qtranslate/app/Main.kt`
- Global hotkey: `ui-swing/.../ui/swing/main/MainGlobalKeyListener.kt`, `ui-swing/.../main/input/QInputBackend.kt`
- Hotkey model: `core/.../core/settings/data/HotkeyBinding.kt`, `HotkeyPresets.kt`
- Clipboard/selection: `ui-swing/.../shared/clipboard/SelectionCapture.kt`, `SystemClipboard.kt`, `main/input/CopyInjector.kt`
- Popup: `ui-swing/.../quicktranslate/QuickTranslateDialog.kt`, `main/PopupDismissalPolicy.kt`
- Tray: `ui-swing/.../main/TrayIconBinding.kt`; main window: `main/MainAppFrame.kt`
- Config: `core/.../settings/data/SettingsRepository.kt`, `Configuration.kt`, `ConfigMigrator.kt`
- History: `core/.../core/history/` (HistoryRepository → DataStore `history.preferences_pb`, JSON, max 1000; `removeHistoryEntry` in HistoryNavigation.kt); intents `ClearHistory`/`DeleteHistoryEntry` in MainStore; dialog + search `ui-swing/.../history/HistoryDialog.kt`; 🕘 button `main/history/TranslationHistoryBar.kt`
- Glossary: `core/.../core/glossary/` (GlossaryTerm + protect/restore placeholders, GlossaryRepository → `glossary.preferences_pb`, `Translator.translateWithGlossary`); hooked in `core/workspace/translation/TranslateTextUseCase.kt` + `ParallelComparisonUseCase.kt` via `glossaryTerms` lambda (wired in `app/AppDependencies.kt`); editor `ui-swing/.../glossary/GlossaryDialog.kt` (Options menu)
- Plugin loading: `core/.../core/plugin/PluginLoader.kt`, `PluginManager.kt`, `PluginManifest.kt`
(`...` = `src/main/kotlin/com/github/ahatem/qtranslate`)

## Plugin API (`api/src/main/kotlin/com/github/ahatem/qtranslate/api/`)
- Base: `plugin/Plugin.kt` — `Plugin<S : PluginSettings>`: initialize(ctx), getServices(), getSettings(), onSettingsChanged()
- Context/HTTP: `plugin/PluginContext.kt`, `plugin/HttpClient.kt`, `plugin/ServiceError.kt`
- Service types: `translator/Translator.kt`, `ocr/OCR.kt`, `tts/TextToSpeech.kt`, `spellchecker/`, `dictionary/`, `rewriter/`, `summarizer/`
- Public API dump: `api/api/api.api` (ABI check)
- Manifest per plugin: `plugins/<x>/src/main/resources/plugin.json`
- Shared helpers: `plugins/common/` (HttpJson, ApiConfig, LanguageMapper, test fixtures FakePluginContext)

## Mẫu để bắt chước
- Translator đơn giản: `plugins/libretranslate-services/` (LibreTranslatePlugin.kt + LibreTranslateService.kt + Models)
- Translator LLM (gần Ollama nhất): `plugins/ai-services/` (AIPlugin.kt, AITranslatorService.kt)
- OCR: `plugins/google-lens-services/` (GoogleLensOCRService.kt); `plugins/system-services/SystemOcrService.kt`
- TTS: `plugins/system-services/SystemTtsService.kt` (+ `tts/` backends theo OS)

## Build nhanh
- 1 plugin: `./gradlew :plugins:libretranslate-services:build` (test: `:plugins:<x>:test`)
- Chạy app + plugin: `./gradlew runWithPlugins`; chỉ app: `./gradlew :app:run`
- Đổi API public → `./gradlew :api:updateKotlinAbi`; đổi dependency → `:<module>:dependencies --write-locks`
- Docs nội bộ: `AGENTS.md`/`CLAUDE.md` mỗi module, `wiki/Creating-a-Plugin.md`
