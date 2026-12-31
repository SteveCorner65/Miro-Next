package com.stevecorner65.miro

import com.stevecorner65.miro.core.model.AppLanguage
import com.stevecorner65.miro.core.model.ContentStatus
import com.stevecorner65.miro.core.model.MediaItem
import com.stevecorner65.miro.core.model.MediaType
import com.stevecorner65.miro.core.model.UiProfile

/**
 * Runtime bilingual string table enabling instant Arabic (RTL) <-> English (LTR)
 * switching inside MIRO without restarting the application process.
 */
data class MiroStrings(
    val isArabic: Boolean,
    val navHome: String,
    val navLibrary: String,
    val navSearch: String,
    val navExtensions: String,
    val navSettings: String,
    val continueTitle: String,
    val featuredTitle: String,
    val statsTitle: String,
    val trackersTitle: String,
    val libraryTitle: String,
    val favoritesOnly: String,
    val allItems: String,
    val searchHint: String,
    val noResults: String,
    val settingsTitle: String,
    val profileTitle: String,
    val profileSubtitle: String,
    val languageTitle: String,
    val translationTitle: String,
    val backupTitle: String,
    val exportBackup: String,
    val verifyBackup: String,
    val extensionsTitle: String,
    val addRepo: String,
    val readerTitle: String,
    val playerTitle: String,
    val openReader: String,
    val openPlayer: String,
    val originalView: String,
    val translatedView: String,
    val queueTranslate: String,
    val cloudConsent: String,
    val skipIntro: String,
    val nextEpisode: String,
    val qualityLabel: String,
    val subtitleLabel: String,
    val audioLabel: String,
    val speedLabel: String,
    val progressSaved: String,
) {
    fun titleOf(item: MediaItem): String = if (isArabic) item.titleAr else item.titleEn
    fun synopsisOf(item: MediaItem): String = if (isArabic) item.synopsisAr else item.synopsisEn

    fun mediaTypeLabel(type: MediaType): String = when (type) {
        MediaType.MANGA -> if (isArabic) "مانغا" else "Manga"
        MediaType.MANHWA -> if (isArabic) "مانهوا" else "Manhwa"
        MediaType.WEBTOON -> if (isArabic) "ويبتون" else "Webtoon"
        MediaType.ANIME -> if (isArabic) "أنمي" else "Anime"
        MediaType.LIGHT_NOVEL -> if (isArabic) "رواية خفيفة" else "Light Novel"
    }

    fun statusLabel(status: ContentStatus): String = when (status) {
        ContentStatus.ONGOING -> if (isArabic) "مستمر" else "Ongoing"
        ContentStatus.COMPLETED -> if (isArabic) "مكتمل" else "Completed"
        ContentStatus.HIATUS -> if (isArabic) "متوقف" else "Hiatus"
        ContentStatus.UPCOMING -> if (isArabic) "قريباً" else "Upcoming"
    }

    fun profileLabel(profile: UiProfile): String = when (profile) {
        UiProfile.DARTOTSU -> if (isArabic) "Dartotsu — تتبّع وإحصائيات" else "Dartotsu — Tracking & Stats"
        UiProfile.YUGEN -> if (isArabic) "Yugen — أندرويد أصلي M3" else "Yugen — Native Material 3"
        UiProfile.YORUMI -> if (isArabic) "Yorumi — استعراض بصري" else "Yorumi — Visual Discovery"
    }

    companion object {
        fun forLanguage(language: AppLanguage): MiroStrings = if (language == AppLanguage.ARABIC) {
            MiroStrings(
                isArabic = true,
                navHome = "الرئيسية",
                navLibrary = "المكتبة",
                navSearch = "البحث",
                navExtensions = "الإضافات",
                navSettings = "الإعدادات",
                continueTitle = "متابعة القراءة والمشاهدة",
                featuredTitle = "مختارات مميزة الآن",
                statsTitle = "ملخص الإحصائيات والتقدّم",
                trackersTitle = "خدمات التتبّع المتصلة",
                libraryTitle = "المكتبة الموحدة",
                favoritesOnly = "المفضلة فقط",
                allItems = "الكل",
                searchHint = "ابحث بالعربية أو الإنجليزية أو اليابانية...",
                noResults = "لا توجد نتائج مطابقة",
                settingsTitle = "إعدادات MIRO",
                profileTitle = "نمط الواجهة (3 تخطيطات مستقلة)",
                profileSubtitle = "يتم حفظ بياناتك وتقدّمك بالكامل عند التبديل الفوري",
                languageTitle = "لغة الواجهة والاتجاه (RTL / LTR)",
                translationTitle = "محرك الترجمة المدمج (Yakuyomi)",
                backupTitle = "النسخ الاحتياطي المحلي (SHA-256)",
                exportBackup = "إنشاء نسخة احتياطية",
                verifyBackup = "التحقق من السلامة",
                extensionsTitle = "منظومة الإضافات الخارجية",
                addRepo = "إضافة مستودع",
                readerTitle = "القارئ الموحد",
                playerTitle = "مشغل الأنمي الموحد",
                openReader = "فتح القارئ",
                openPlayer = "تشغيل الأنمي",
                originalView = "الأصلية",
                translatedView = "المترجمة",
                queueTranslate = "إضافة لصف الترجمة",
                cloudConsent = "أوافق على إرسال الصفحة لمزود الترجمة السحابي",
                skipIntro = "تخطي المقدمة",
                nextEpisode = "الحلقة التالية",
                qualityLabel = "الجودة",
                subtitleLabel = "الترجمة",
                audioLabel = "الصوت",
                speedLabel = "السرعة",
                progressSaved = "تم حفظ التقدّم تلقائياً",
            )
        } else {
            MiroStrings(
                isArabic = false,
                navHome = "Home",
                navLibrary = "Library",
                navSearch = "Search",
                navExtensions = "Extensions",
                navSettings = "Settings",
                continueTitle = "Continue Reading & Watching",
                featuredTitle = "Featured Now",
                statsTitle = "Tracking & Statistics",
                trackersTitle = "Connected Trackers",
                libraryTitle = "Unified Library",
                favoritesOnly = "Favorites Only",
                allItems = "All",
                searchHint = "Search Arabic, English, or original titles...",
                noResults = "No matching results",
                settingsTitle = "MIRO Settings",
                profileTitle = "UI Profile (3 Independent Layouts)",
                profileSubtitle = "Your data and progress persist seamlessly on instant switch",
                languageTitle = "Interface Language & Direction (RTL / LTR)",
                translationTitle = "Translation Engine (Yakuyomi)",
                backupTitle = "Local Backup & Integrity (SHA-256)",
                exportBackup = "Create Backup",
                verifyBackup = "Verify Integrity",
                extensionsTitle = "External Extensions Ecosystem",
                addRepo = "Add Repository",
                readerTitle = "Unified Reader",
                playerTitle = "Unified Anime Player",
                openReader = "Open Reader",
                openPlayer = "Play Anime",
                originalView = "Original",
                translatedView = "Translated",
                queueTranslate = "Queue Translation",
                cloudConsent = "I consent to sending pages to the configured cloud provider",
                skipIntro = "Skip Intro",
                nextEpisode = "Next Episode",
                qualityLabel = "Quality",
                subtitleLabel = "Subtitles",
                audioLabel = "Audio",
                speedLabel = "Speed",
                progressSaved = "Progress saved automatically",
            )
        }
    }
}
