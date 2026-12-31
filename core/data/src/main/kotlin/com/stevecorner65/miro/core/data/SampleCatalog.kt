package com.stevecorner65.miro.core.data

import com.stevecorner65.miro.core.model.ChapterUnit
import com.stevecorner65.miro.core.model.ContentStatus
import com.stevecorner65.miro.core.model.EpisodeUnit
import com.stevecorner65.miro.core.model.ExtensionInfo
import com.stevecorner65.miro.core.model.ExtensionRepo
import com.stevecorner65.miro.core.model.ExtensionType
import com.stevecorner65.miro.core.model.LibraryStatus
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.MediaType
import com.stevecorner65.miro.core.model.SourceIdentity
import com.stevecorner65.miro.core.model.TrackerLink
import com.stevecorner65.miro.core.model.TrackerService

object SampleCatalog {
    val items: List<MediaItem> = listOf(
        MediaItem(
            id = "manga_01",
            canonicalKey = "chronicles_of_dawn",
            titleAr = "سجلات الفجر",
            titleEn = "Chronicles of Dawn",
            titleOriginal = "暁の年代記",
            type = MediaType.MANGA,
            status = ContentStatus.ONGOING,
            genres = listOf("Fantasy", "Action", "Adventure"),
            synopsisAr = "رحلة مقاتل شاب لاستعادة ذاكرة مملكة منسية وسط بوابات الزمن.",
            synopsisEn = "A young warrior journeys to recover the memory of a forgotten kingdom amid shifting time gates.",
            totalUnits = 148,
            completedUnits = 64,
            lastPageIndex = 12,
            rating = 9.1,
            isFavorite = true,
            libraryStatus = LibraryStatus.READING_WATCHING,
            customLists = listOf("المفضلة", "قراءة ليلية"),
            accentColorHex = 0xFF7C3AED,
            sources = listOf(
                SourceIdentity("mihon_demo_1", "MIRO Local Sample", "cod-01"),
                SourceIdentity("mihon_ext_2", "External Source Slot", "cod-ext-1"),
            ),
            preferredSourceId = "mihon_demo_1",
            trackerLinks = listOf(
                TrackerLink(TrackerService.ANILIST, "1001", progress = 64, score = 9.0, updatedAtEpochMs = 1_700_000_000_000L),
                TrackerLink(TrackerService.MYANIMELIST, "2001", progress = 62, score = 9.0, updatedAtEpochMs = 1_699_000_000_000L),
            ),
            linkedAdaptationId = "anime_01",
            updatedAtEpochMs = 1_700_000_000_000L,
        ),
        MediaItem(
            id = "manhwa_01",
            canonicalKey = "shadow_architect",
            titleAr = "مهندس الظلال",
            titleEn = "Shadow Architect",
            titleOriginal = "그림자 건축가",
            type = MediaType.MANHWA,
            status = ContentStatus.ONGOING,
            genres = listOf("Action", "Supernatural", "Mystery"),
            synopsisAr = "طالب هندسة يكتشف قدرة بناء غرف مخفية تحمي مدينته من الظواهر الغريبة.",
            synopsisEn = "An architecture student discovers the power to construct hidden chambers protecting his city.",
            totalUnits = 96,
            completedUnits = 41,
            lastPageIndex = 5,
            rating = 8.9,
            isFavorite = true,
            libraryStatus = LibraryStatus.READING_WATCHING,
            customLists = listOf("مانهوا مميزة"),
            accentColorHex = 0xFF0EA5E9,
            sources = listOf(SourceIdentity("mihon_demo_1", "MIRO Local Sample", "sa-01")),
            trackerLinks = listOf(
                TrackerLink(TrackerService.MANGABAKA, "3001", progress = 41, score = 8.8, updatedAtEpochMs = 1_700_000_100_000L),
            ),
            updatedAtEpochMs = 1_700_000_100_000L,
        ),
        MediaItem(
            id = "webtoon_01",
            canonicalKey = "glass_horizon",
            titleAr = "أفق الزجاج",
            titleEn = "Glass Horizon",
            titleOriginal = "유리 지평선",
            type = MediaType.WEBTOON,
            status = ContentStatus.ONGOING,
            genres = listOf("Sci-Fi", "Drama"),
            synopsisAr = "في مدينة معلّقة فوق الغيوم، تحاول مصورة فك لغز اختفاء شقيقها.",
            synopsisEn = "In a city suspended above the clouds, a photographer tries to solve her brother's disappearance.",
            totalUnits = 72,
            completedUnits = 28,
            lastPageIndex = 2,
            rating = 8.7,
            isFavorite = false,
            libraryStatus = LibraryStatus.READING_WATCHING,
            accentColorHex = 0xFF14B8A6,
            sources = listOf(SourceIdentity("mihon_demo_1", "MIRO Local Sample", "gh-01")),
            updatedAtEpochMs = 1_700_000_050_000L,
        ),
        MediaItem(
            id = "anime_01",
            canonicalKey = "chronicles_of_dawn_anime",
            titleAr = "سجلات الفجر (أنمي)",
            titleEn = "Chronicles of Dawn (Anime)",
            titleOriginal = "暁の年代記 アニメ",
            type = MediaType.ANIME,
            status = ContentStatus.ONGOING,
            genres = listOf("Fantasy", "Action", "Adventure"),
            synopsisAr = "الاقتباس التلفزيوني لمانغا سجلات الفجر مع دعم الترجمة العربية وتعدد الجودة.",
            synopsisEn = "The anime adaptation of Chronicles of Dawn with Arabic subtitle and quality selection support.",
            totalUnits = 24,
            completedUnits = 9,
            lastPlaybackPositionMs = 420_000L,
            rating = 9.2,
            isFavorite = true,
            libraryStatus = LibraryStatus.READING_WATCHING,
            customLists = listOf("المفضلة"),
            accentColorHex = 0xFFE11D48,
            sources = listOf(SourceIdentity("aniyomi_demo_1", "MIRO Player Demo", "cod-tv-01")),
            trackerLinks = listOf(
                TrackerLink(TrackerService.ANILIST, "9001", progress = 9, score = 9.2, updatedAtEpochMs = 1_700_000_200_000L),
            ),
            linkedAdaptationId = "manga_01",
            updatedAtEpochMs = 1_700_000_200_000L,
        ),
        MediaItem(
            id = "ln_01",
            canonicalKey = "library_of_ash",
            titleAr = "مكتبة الرماد",
            titleEn = "Library of Ash",
            titleOriginal = "灰の図書館",
            type = MediaType.LIGHT_NOVEL,
            status = ContentStatus.COMPLETED,
            genres = listOf("Mystery", "Fantasy"),
            synopsisAr = "رواية خفيفة عن أمين مكتبة يحتفظ بكتب لا تُقرأ إلا في ليالي الخسوف.",
            synopsisEn = "A light novel about a librarian guarding books readable only during lunar eclipses.",
            totalUnits = 12,
            completedUnits = 12,
            rating = 8.8,
            isFavorite = true,
            libraryStatus = LibraryStatus.COMPLETED,
            accentColorHex = 0xFFF59E0B,
            sources = listOf(SourceIdentity("lnreader_demo_1", "MIRO Novel Demo", "loa-01")),
            updatedAtEpochMs = 1_699_500_000_000L,
        ),
        MediaItem(
            id = "anime_02",
            canonicalKey = "stellar_relay",
            titleAr = "موجة النجوم",
            titleEn = "Stellar Relay",
            titleOriginal = "ステラ・リレー",
            type = MediaType.ANIME,
            status = ContentStatus.UPCOMING,
            genres = listOf("Sci-Fi", "Mecha"),
            synopsisAr = "إشارة غامضة من مدار زحل تجمع طاقم اتصالات شاب في مهمة استكشافية.",
            synopsisEn = "A mysterious signal from Saturn's orbit unites a young communications crew on an expedition.",
            totalUnits = 12,
            completedUnits = 0,
            rating = 8.4,
            isFavorite = false,
            libraryStatus = LibraryStatus.PLAN_TO_CONSUME,
            accentColorHex = 0xFF6366F1,
            sources = listOf(SourceIdentity("aniyomi_demo_1", "MIRO Player Demo", "sr-tv-01")),
            updatedAtEpochMs = 1_699_900_000_000L,
        ),
    )

    fun chaptersFor(mediaId: String): List<ChapterUnit> = (1..8).map { num ->
        ChapterUnit(
            id = "${mediaId}_ch_$num",
            mediaId = mediaId,
            number = num.toDouble(),
            titleAr = "الفصل $num",
            titleEn = "Chapter $num",
            pageCount = 16,
            isDownloaded = num <= 2,
        )
    }

    fun episodesFor(mediaId: String): List<EpisodeUnit> = (1..6).map { num ->
        EpisodeUnit(
            id = "${mediaId}_ep_$num",
            mediaId = mediaId,
            number = num,
            titleAr = "الحلقة $num",
            titleEn = "Episode $num",
            durationMs = 24 * 60 * 1000L,
            streamUrl = "",
            introStartMs = 60_000L,
            introEndMs = 145_000L,
            isDownloaded = num == 1,
        )
    }

    val defaultRepos: List<ExtensionRepo> = listOf(
        ExtensionRepo("repo_mihon_compat", "Mihon / Tachiyomi Compatible", "https://example.invalid/mihon-index.min.json", ExtensionType.MIHON, enabled = false),
        ExtensionRepo("repo_aniyomi_compat", "Aniyomi Compatible", "https://example.invalid/aniyomi-index.min.json", ExtensionType.ANIYOMI, enabled = false),
        ExtensionRepo("repo_lnreader_js", "LNReader JS Plugins", "https://example.invalid/lnreader-plugins.json", ExtensionType.LNREADER_JS, enabled = false),
    )

    val sampleExtensions: List<ExtensionInfo> = listOf(
        ExtensionInfo(
            id = "ext_mihon_ar_sample",
            name = "Arabic Manga Bridge (Adapter Spec)",
            version = "0.1.0",
            type = ExtensionType.MIHON,
            repoId = "repo_mihon_compat",
            language = "ar",
            installed = false,
            enabled = false,
            compatibilityNote = "يتطلب تفعيل محمل الإضافات المعزول والتحقق من التوقيع.",
            signatureVerified = false,
        ),
        ExtensionInfo(
            id = "ext_aniyomi_sample",
            name = "Aniyomi Stream Bridge (Adapter Spec)",
            version = "0.1.0",
            type = ExtensionType.ANIYOMI,
            repoId = "repo_aniyomi_compat",
            language = "ar/en",
            installed = false,
            enabled = false,
            compatibilityNote = "واجهة التوافق جاهزة؛ الربط الديناميكي مع APK خارجي متبقٍ.",
            signatureVerified = false,
        ),
        ExtensionInfo(
            id = "ext_lnreader_sample",
            name = "LNReader JS Sandbox (Adapter Spec)",
            version = "0.1.0",
            type = ExtensionType.LNREADER_JS,
            repoId = "repo_lnreader_js",
            language = "en/ar",
            installed = false,
            enabled = false,
            compatibilityNote = "يتطلب محرك JavaScript معزول (QuickJS/WebView sandbox).",
            signatureVerified = false,
        ),
    )
}
