# Architecture — Miro-Next

```
:app (com.stevecorner65.miro / com.stevecorner65.miro.preview)
 ├── HomeProfiles.kt           (Profile A Dartotsu, Profile B Yugen, Profile C Yorumi)
 ├── UnifiedReaderAndPlayer.kt (Shared Manga Reader + Media3-ready Anime Player)
 ├── FeatureScreens.kt         (Library, Search, Extensions, Settings & Backup)
 ├── MiroStrings.kt            (Instant Arabic RTL / English LTR switching)
 ├── MiroViewModel.kt          (StateFlow + SharedPreferences JSON persistence)
 └── MainActivity.kt           (Compose root navigation)
       │
       ├── :core:designsystem  (MiroTheme, 3 profile color schemes/shapes, reusable UI)
       ├── :core:data          (SampleCatalog, CrossSourceMatcher, BackupManager, TranslationQueueController)
       └── :core:model         (Pure Kotlin @Serializable domain models)
```

## Planned Future Modules

- `:core:database` (Room DB replacing SharedPreferences for chapters, episodes, downloads, history, queue)
- `:core:network` (OkHttp + Coil + AniList GraphQL / MAL PKCE / MangaBaka)
- `:core:extensions` (Isolated extension loader, signature check, QuickJS sandbox for LNReader)
- `:core:downloads` (WorkManager offline chapter/episode download queue)
- `:feature:translation-engine` (NCNN JNI bindings for `yakuyomi-engine` + Cloud LLM client + Arabic bubble typesetting)
