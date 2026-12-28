package com.example.domain

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val nativeLabel: String) {
    BANGLA("bn", "বাংলা"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BANGLA
    }
}

data class CoreNavStrings(
    val isBangla: Boolean,
    val appTitleUpper: String,
    val appSubtitle: String,
    val versionTag: String,
    val sideRangeTag: String,
    val developerName: String,
    val developerButtonText: String,
    val developerExternalHint: String,
    val skipIntro: String,
    val introTagline: String,
    val navHome: String,
    val navCentering: String,
    val navConeToBag: String,
    val navProdHistory: String,
    val navCenteringHistory: String,
    val navCenteringReports: String,
    val navProdReports: String,
    val navReportsShort: String,
    val navHistoryShort: String,
    val navLibrary: String,
    val navSettings: String,
    val navAbout: String,
    val save: String,
    val cancel: String,
    val delete: String,
    val edit: String,
    val close: String,
    val clear: String,
    val share: String,
    val back: String,
    val undo: String,
    val redo: String,
    val add: String,
    val manage: String,
    val resetFilters: String,
    val search: String,
    val notes: String,
    val done: String,
    val reopen: String,
    val completed: String,
    val inProgress: String
)

data class HomeInspectStrings(
    val heroTagline: String,
    val startCenteringTitle: String,
    val machineNumberLabel: String,
    val machineNumberPlaceholder: String,
    val recentLabel: String,
    val startCenteringBtn: String,
    val resumeActiveHint: String,
    val coneToBagBannerTitle: String,
    val coneToBagBannerSub: String,
    val centeringStatsHeader: String,
    val productionStatsHeader: String,
    val statMachines: String,
    val statSessions: String,
    val statProblems: String,
    val statEntries: String,
    val statTotalCones: String,
    val statCombinedBags: String,
    val modulesHeader: String,
    val tileConeToBagSub: String,
    val tileProdHistorySub: String,
    val tileLibrarySub: String,
    val tileProdReportsSub: String,
    val tileCenteringReportsSub: String,
    val tileCenteringHistorySub: String,
    val tileSettingsSub: String,
    val tileAboutSub: String,
    val sideALabel: String,
    val sideBLabel: String,
    val totalSpindlesLabel: String,
    val normalLabel: String,
    val problemLabel: String,
    val confirmClearTitle: String,
    val confirmClearBody: String,
    val rotateHint: String,
    val machineNotFound: String,
    val viewReport: String
)

data class ProductionUiStrings(
    val coneScreenTitle: String,
    val coneRuleCaption: String,
    val todayCombinedLabel: String,
    val step1Profile: String,
    val noProfilesTitle: String,
    val noProfilesBody: String,
    val createFirstProfileBtn: String,
    val step2Cones: String,
    val totalConesInputLabel: String,
    val conesInputPlaceholder: String,
    val kpiTotalCones: String,
    val kpiWholeConesSub: String,
    val kpiCompleteBags: String,
    val kpiBagsSub: String,
    val kpiRemaining: String,
    val kpiRemainingSub: String,
    val optionalNoteLabel: String,
    val saveProductionBtn: String,
    val keepProfileTip: String,
    val latestEntriesHeader: String,
    val prodHistoryTitle: String,
    val prodHistorySearchHint: String,
    val noProdEntries: String,
    val noProdFilterMatch: String,
    val editEntryTitle: String,
    val deleteEntryTitle: String,
    val deleteEntryBody: String,
    val saveChanges: String,
    val liveCalcPrefix: String,
    val completeBagsWord: String,
    val remainingWord: String,
    val prodReportsTitle: String,
    val filterLabel: String,
    val allRecordsLabel: String,
    val combinedTotalConesLabel: String,
    val bagMethodABadge: String,
    val bagMethodANote: String,
    val bagMethodBBadge: String,
    val bagMethodBNote: String,
    val exportSuiteHeader: String,
    val exportExcelBtn: String,
    val exportPdfBtn: String,
    val exportPngBtn: String,
    val tabSummary: String,
    val tabCount: String,
    val tabLot: String,
    val tabColor: String,
    val tabDate: String,
    val bagsUnit: String,
    val conesUnit: String,
    val noGroupRecords: String
)

data class CenteringReportStrings(
    val centeringHistoryTitle: String,
    val centeringReportsTitle: String,
    val searchMachineHint: String,
    val emptyHistoryTitle: String,
    val emptyHistoryBody: String,
    val emptyReportsTitle: String,
    val emptyReportsBody: String,
    val generateImageBtn: String,
    val editSpindlesBtn: String,
    val markDoneBtn: String,
    val deleteReportBtn: String,
    val deleteReportTitle: String,
    val deleteReportBody: String,
    val inspectionNotesHeader: String,
    val inspectionNotesHint: String,
    val saveNotesBtn: String,
    val timestampsHeader: String,
    val inspectionDate: String,
    val startTime: String,
    val lastUpdated: String,
    val completionTime: String,
    val notCompletedYet: String,
    val sideAProbHeader: String,
    val sideBProbHeader: String,
    val allSpindlesNormal: String,
    val savePngBtn: String,
    val renderingImage: String
)

data class LibraryUiStrings(
    val libraryTitle: String,
    val tabProfiles: String,
    val tabCounts: String,
    val tabLots: String,
    val tabColors: String,
    val emptyProfilesLib: String,
    val emptyCountsLib: String,
    val emptyLotsLib: String,
    val singleColorsHeader: String,
    val savedCombosHeader: String,
    val newComboBtn: String,
    val newProfileTitle: String,
    val editProfileTitle: String,
    val countFieldLabel: String,
    val lotFieldLabel: String,
    val quickApplyCombo: String,
    val colorSeqHeader: String,
    val addCountTitle: String,
    val editCountTitle: String,
    val addLotTitle: String,
    val editLotTitle: String,
    val addColorTitle: String,
    val editColorTitle: String,
    val colorNameLabel: String,
    val hexCodeLabel: String,
    val quickSwatchesLabel: String,
    val saveColorBtn: String,
    val saveProfileBtn: String,
    val saveComboBtn: String,
    val createComboTitle: String,
    val editComboTitle: String,
    val comboNameLabel: String,
    val autoNamedHint: String,
    val noneSelected: String,
    val deleteSnapshotWarning: String
)

data class SettingsAboutMessageStrings(
    val settingsTitle: String,
    val langSectionHeader: String,
    val langSettingTitle: String,
    val langSettingSub: String,
    val introSettingTitle: String,
    val introSettingSub: String,
    val replayIntroBtn: String,
    val feedbackHeader: String,
    val soundSettingTitle: String,
    val soundSettingSub: String,
    val testSoundBtn: String,
    val vibrationSettingTitle: String,
    val vibrationSettingSub: String,
    val testVibrationBtn: String,
    val workspaceHeader: String,
    val autoLandscapeTitle: String,
    val autoLandscapeSub: String,
    val confirmClearSettingTitle: String,
    val confirmClearSettingSub: String,
    val keyDensityTitle: String,
    val keyDensitySub: String,
    val backupHeader: String,
    val offlineDbTitle: String,
    val exportScopeLabel: String,
    val exportJsonBtn: String,
    val restoreJsonBtn: String,
    val backupHint: String,
    val restoreDialogTitle: String,
    val restoreDialogBody: String,
    val restoreMergeBtn: String,
    val restoreOverwriteBtn: String,
    val scopeFull: String,
    val scopeCentering: String,
    val scopeProduction: String,
    val scopeProfiles: String,
    val scopeLibraries: String,
    val aboutVersionLine: String,
    val aboutDescription: String,
    val industrialSpecHeader: String,
    val specMachineTitle: String,
    val specMachineValue: String,
    val specConeTitle: String,
    val specConeValue: String,
    val specTouchTitle: String,
    val specTouchValue: String,
    val specOfflineTitle: String,
    val specOfflineValue: String,
    val msgEnterMachineFirst: String,
    val msgNotesSaved: String,
    val msgReportDeleted: String,
    val msgMarkedCompleted: String,
    val msgSessionReopened: String,
    val msgCreateProfileFirst: String,
    val msgInvalidWholeCones: String,
    val msgNothingToUndo: String,
    val msgNothingToRedo: String,
    val msgEntryDeletedUndo: String,
    val msgBackupExported: String,
    val msgBackupReadError: String
)

data class V3UiStrings(
    val navJoyShort: String,
    val joyTitle: String,
    val joySubtitle: String,
    val joyOfflineBadge: String,
    val joyWelcomeTitle: String,
    val joyWelcomeBody: String,
    val joyInputHint: String,
    val joySendBtn: String,
    val joyClearBtn: String,
    val joyClearConfirmTitle: String,
    val joyClearConfirmBody: String,
    val joyViewReportBtn: String,
    val joyVerifiedBadge: String,
    val joyWarningBadge: String,
    val joyQuickPrompts: List<String>,
    val tabBagWise: String,
    val bagWiseTitle: String,
    val bagWiseRuleBanner: String,
    val strictGroupsLabel: String,
    val strictFullBagsLabel: String,
    val strictRemainingLabel: String,
    val dateRangeAll: String,
    val dateRangeToday: String,
    val dateRange7Days: String,
    val dateRangeThisMonth: String,
    val dateRangeLastMonth: String,
    val verifyPassedText: String,
    val verifyWarningPrefix: String,
    val verifyNowBtn: String,
    val repairBtn: String,
    val deleteAllBtn: String,
    val selectiveDeleteBtn: String,
    val deleteAllStep1Title: String,
    val deleteAllStep1BodyProd: String,
    val deleteAllStep1BodyCentering: String,
    val deleteAllStep2Title: String,
    val deleteAllStep2BodyProd: String,
    val deleteAllStep2BodyCentering: String,
    val deleteAllBackupFirstBtn: String,
    val deleteAllConfirmFinalBtn: String,
    val deleteAllContinueBtn: String,
    val selectiveDeleteTitle: String,
    val selectiveDeleteHint: String,
    val selectiveDeleteConfirmBtn: String,
    val tileJoySub: String,
    val dateRangeLabel: String,
    val noFullBagTag: String
)

/**
 * Centralized translation dictionary split into compact section models to stay well
 * within JVM/ART constructor parameter limits while exposing flat properties.
 * Default language: বাংলা (Bangla).
 */
data class AppStrings(
    val core: CoreNavStrings,
    val home: HomeInspectStrings,
    val prod: ProductionUiStrings,
    val reports: CenteringReportStrings,
    val lib: LibraryUiStrings,
    val prefs: SettingsAboutMessageStrings,
    val v3: V3UiStrings
) {
    val isBangla get() = core.isBangla
    val appTitleUpper get() = core.appTitleUpper
    val appSubtitle get() = core.appSubtitle
    val versionTag get() = core.versionTag
    val sideRangeTag get() = core.sideRangeTag
    val developerName get() = core.developerName
    val developerButtonText get() = core.developerButtonText
    val developerExternalHint get() = core.developerExternalHint
    val skipIntro get() = core.skipIntro
    val introTagline get() = core.introTagline
    val navHome get() = core.navHome
    val navCentering get() = core.navCentering
    val navConeToBag get() = core.navConeToBag
    val navProdHistory get() = core.navProdHistory
    val navCenteringHistory get() = core.navCenteringHistory
    val navCenteringReports get() = core.navCenteringReports
    val navProdReports get() = core.navProdReports
    val navReportsShort get() = core.navReportsShort
    val navHistoryShort get() = core.navHistoryShort
    val navLibrary get() = core.navLibrary
    val navSettings get() = core.navSettings
    val navAbout get() = core.navAbout
    val save get() = core.save
    val cancel get() = core.cancel
    val delete get() = core.delete
    val edit get() = core.edit
    val close get() = core.close
    val clear get() = core.clear
    val share get() = core.share
    val back get() = core.back
    val undo get() = core.undo
    val redo get() = core.redo
    val add get() = core.add
    val manage get() = core.manage
    val resetFilters get() = core.resetFilters
    val search get() = core.search
    val notes get() = core.notes
    val done get() = core.done
    val reopen get() = core.reopen
    val completed get() = core.completed
    val inProgress get() = core.inProgress

    val heroTagline get() = home.heroTagline
    val startCenteringTitle get() = home.startCenteringTitle
    val machineNumberLabel get() = home.machineNumberLabel
    val machineNumberPlaceholder get() = home.machineNumberPlaceholder
    val recentLabel get() = home.recentLabel
    val startCenteringBtn get() = home.startCenteringBtn
    val resumeActiveHint get() = home.resumeActiveHint
    val coneToBagBannerTitle get() = home.coneToBagBannerTitle
    val coneToBagBannerSub get() = home.coneToBagBannerSub
    val centeringStatsHeader get() = home.centeringStatsHeader
    val productionStatsHeader get() = home.productionStatsHeader
    val statMachines get() = home.statMachines
    val statSessions get() = home.statSessions
    val statProblems get() = home.statProblems
    val statEntries get() = home.statEntries
    val statTotalCones get() = home.statTotalCones
    val statCombinedBags get() = home.statCombinedBags
    val modulesHeader get() = home.modulesHeader
    val tileConeToBagSub get() = home.tileConeToBagSub
    val tileProdHistorySub get() = home.tileProdHistorySub
    val tileLibrarySub get() = home.tileLibrarySub
    val tileProdReportsSub get() = home.tileProdReportsSub
    val tileCenteringReportsSub get() = home.tileCenteringReportsSub
    val tileCenteringHistorySub get() = home.tileCenteringHistorySub
    val tileSettingsSub get() = home.tileSettingsSub
    val tileAboutSub get() = home.tileAboutSub
    val sideALabel get() = home.sideALabel
    val sideBLabel get() = home.sideBLabel
    val totalSpindlesLabel get() = home.totalSpindlesLabel
    val normalLabel get() = home.normalLabel
    val problemLabel get() = home.problemLabel
    val confirmClearTitle get() = home.confirmClearTitle
    val confirmClearBody get() = home.confirmClearBody
    val rotateHint get() = home.rotateHint
    val machineNotFound get() = home.machineNotFound
    val viewReport get() = home.viewReport

    val coneScreenTitle get() = prod.coneScreenTitle
    val coneRuleCaption get() = prod.coneRuleCaption
    val todayCombinedLabel get() = prod.todayCombinedLabel
    val step1Profile get() = prod.step1Profile
    val noProfilesTitle get() = prod.noProfilesTitle
    val noProfilesBody get() = prod.noProfilesBody
    val createFirstProfileBtn get() = prod.createFirstProfileBtn
    val step2Cones get() = prod.step2Cones
    val totalConesInputLabel get() = prod.totalConesInputLabel
    val conesInputPlaceholder get() = prod.conesInputPlaceholder
    val kpiTotalCones get() = prod.kpiTotalCones
    val kpiWholeConesSub get() = prod.kpiWholeConesSub
    val kpiCompleteBags get() = prod.kpiCompleteBags
    val kpiBagsSub get() = prod.kpiBagsSub
    val kpiRemaining get() = prod.kpiRemaining
    val kpiRemainingSub get() = prod.kpiRemainingSub
    val optionalNoteLabel get() = prod.optionalNoteLabel
    val saveProductionBtn get() = prod.saveProductionBtn
    val keepProfileTip get() = prod.keepProfileTip
    val latestEntriesHeader get() = prod.latestEntriesHeader
    val prodHistoryTitle get() = prod.prodHistoryTitle
    val prodHistorySearchHint get() = prod.prodHistorySearchHint
    val noProdEntries get() = prod.noProdEntries
    val noProdFilterMatch get() = prod.noProdFilterMatch
    val editEntryTitle get() = prod.editEntryTitle
    val deleteEntryTitle get() = prod.deleteEntryTitle
    val deleteEntryBody get() = prod.deleteEntryBody
    val saveChanges get() = prod.saveChanges
    val liveCalcPrefix get() = prod.liveCalcPrefix
    val completeBagsWord get() = prod.completeBagsWord
    val remainingWord get() = prod.remainingWord
    val prodReportsTitle get() = prod.prodReportsTitle
    val filterLabel get() = prod.filterLabel
    val allRecordsLabel get() = prod.allRecordsLabel
    val combinedTotalConesLabel get() = prod.combinedTotalConesLabel
    val bagMethodABadge get() = prod.bagMethodABadge
    val bagMethodANote get() = prod.bagMethodANote
    val bagMethodBBadge get() = prod.bagMethodBBadge
    val bagMethodBNote get() = prod.bagMethodBNote
    val exportSuiteHeader get() = prod.exportSuiteHeader
    val exportExcelBtn get() = prod.exportExcelBtn
    val exportPdfBtn get() = prod.exportPdfBtn
    val exportPngBtn get() = prod.exportPngBtn
    val tabSummary get() = prod.tabSummary
    val tabCount get() = prod.tabCount
    val tabLot get() = prod.tabLot
    val tabColor get() = prod.tabColor
    val tabDate get() = prod.tabDate
    val bagsUnit get() = prod.bagsUnit
    val conesUnit get() = prod.conesUnit
    val noGroupRecords get() = prod.noGroupRecords

    val centeringHistoryTitle get() = reports.centeringHistoryTitle
    val centeringReportsTitle get() = reports.centeringReportsTitle
    val searchMachineHint get() = reports.searchMachineHint
    val emptyHistoryTitle get() = reports.emptyHistoryTitle
    val emptyHistoryBody get() = reports.emptyHistoryBody
    val emptyReportsTitle get() = reports.emptyReportsTitle
    val emptyReportsBody get() = reports.emptyReportsBody
    val generateImageBtn get() = reports.generateImageBtn
    val editSpindlesBtn get() = reports.editSpindlesBtn
    val markDoneBtn get() = reports.markDoneBtn
    val deleteReportBtn get() = reports.deleteReportBtn
    val deleteReportTitle get() = reports.deleteReportTitle
    val deleteReportBody get() = reports.deleteReportBody
    val inspectionNotesHeader get() = reports.inspectionNotesHeader
    val inspectionNotesHint get() = reports.inspectionNotesHint
    val saveNotesBtn get() = reports.saveNotesBtn
    val timestampsHeader get() = reports.timestampsHeader
    val inspectionDate get() = reports.inspectionDate
    val startTime get() = reports.startTime
    val lastUpdated get() = reports.lastUpdated
    val completionTime get() = reports.completionTime
    val notCompletedYet get() = reports.notCompletedYet
    val sideAProbHeader get() = reports.sideAProbHeader
    val sideBProbHeader get() = reports.sideBProbHeader
    val allSpindlesNormal get() = reports.allSpindlesNormal
    val savePngBtn get() = reports.savePngBtn
    val renderingImage get() = reports.renderingImage

    val libraryTitle get() = lib.libraryTitle
    val tabProfiles get() = lib.tabProfiles
    val tabCounts get() = lib.tabCounts
    val tabLots get() = lib.tabLots
    val tabColors get() = lib.tabColors
    val emptyProfilesLib get() = lib.emptyProfilesLib
    val emptyCountsLib get() = lib.emptyCountsLib
    val emptyLotsLib get() = lib.emptyLotsLib
    val singleColorsHeader get() = lib.singleColorsHeader
    val savedCombosHeader get() = lib.savedCombosHeader
    val newComboBtn get() = lib.newComboBtn
    val newProfileTitle get() = lib.newProfileTitle
    val editProfileTitle get() = lib.editProfileTitle
    val countFieldLabel get() = lib.countFieldLabel
    val lotFieldLabel get() = lib.lotFieldLabel
    val quickApplyCombo get() = lib.quickApplyCombo
    val colorSeqHeader get() = lib.colorSeqHeader
    val addCountTitle get() = lib.addCountTitle
    val editCountTitle get() = lib.editCountTitle
    val addLotTitle get() = lib.addLotTitle
    val editLotTitle get() = lib.editLotTitle
    val addColorTitle get() = lib.addColorTitle
    val editColorTitle get() = lib.editColorTitle
    val colorNameLabel get() = lib.colorNameLabel
    val hexCodeLabel get() = lib.hexCodeLabel
    val quickSwatchesLabel get() = lib.quickSwatchesLabel
    val saveColorBtn get() = lib.saveColorBtn
    val saveProfileBtn get() = lib.saveProfileBtn
    val saveComboBtn get() = lib.saveComboBtn
    val createComboTitle get() = lib.createComboTitle
    val editComboTitle get() = lib.editComboTitle
    val comboNameLabel get() = lib.comboNameLabel
    val autoNamedHint get() = lib.autoNamedHint
    val noneSelected get() = lib.noneSelected
    val deleteSnapshotWarning get() = lib.deleteSnapshotWarning

    val settingsTitle get() = prefs.settingsTitle
    val langSectionHeader get() = prefs.langSectionHeader
    val langSettingTitle get() = prefs.langSettingTitle
    val langSettingSub get() = prefs.langSettingSub
    val introSettingTitle get() = prefs.introSettingTitle
    val introSettingSub get() = prefs.introSettingSub
    val replayIntroBtn get() = prefs.replayIntroBtn
    val feedbackHeader get() = prefs.feedbackHeader
    val soundSettingTitle get() = prefs.soundSettingTitle
    val soundSettingSub get() = prefs.soundSettingSub
    val testSoundBtn get() = prefs.testSoundBtn
    val vibrationSettingTitle get() = prefs.vibrationSettingTitle
    val vibrationSettingSub get() = prefs.vibrationSettingSub
    val testVibrationBtn get() = prefs.testVibrationBtn
    val workspaceHeader get() = prefs.workspaceHeader
    val autoLandscapeTitle get() = prefs.autoLandscapeTitle
    val autoLandscapeSub get() = prefs.autoLandscapeSub
    val confirmClearSettingTitle get() = prefs.confirmClearSettingTitle
    val confirmClearSettingSub get() = prefs.confirmClearSettingSub
    val keyDensityTitle get() = prefs.keyDensityTitle
    val keyDensitySub get() = prefs.keyDensitySub
    val backupHeader get() = prefs.backupHeader
    val offlineDbTitle get() = prefs.offlineDbTitle
    val exportScopeLabel get() = prefs.exportScopeLabel
    val exportJsonBtn get() = prefs.exportJsonBtn
    val restoreJsonBtn get() = prefs.restoreJsonBtn
    val backupHint get() = prefs.backupHint
    val restoreDialogTitle get() = prefs.restoreDialogTitle
    val restoreDialogBody get() = prefs.restoreDialogBody
    val restoreMergeBtn get() = prefs.restoreMergeBtn
    val restoreOverwriteBtn get() = prefs.restoreOverwriteBtn
    val scopeFull get() = prefs.scopeFull
    val scopeCentering get() = prefs.scopeCentering
    val scopeProduction get() = prefs.scopeProduction
    val scopeProfiles get() = prefs.scopeProfiles
    val scopeLibraries get() = prefs.scopeLibraries
    val aboutVersionLine get() = prefs.aboutVersionLine
    val aboutDescription get() = prefs.aboutDescription
    val industrialSpecHeader get() = prefs.industrialSpecHeader
    val specMachineTitle get() = prefs.specMachineTitle
    val specMachineValue get() = prefs.specMachineValue
    val specConeTitle get() = prefs.specConeTitle
    val specConeValue get() = prefs.specConeValue
    val specTouchTitle get() = prefs.specTouchTitle
    val specTouchValue get() = prefs.specTouchValue
    val specOfflineTitle get() = prefs.specOfflineTitle
    val specOfflineValue get() = prefs.specOfflineValue
    val msgEnterMachineFirst get() = prefs.msgEnterMachineFirst
    val msgNotesSaved get() = prefs.msgNotesSaved
    val msgReportDeleted get() = prefs.msgReportDeleted
    val msgMarkedCompleted get() = prefs.msgMarkedCompleted
    val msgSessionReopened get() = prefs.msgSessionReopened
    val msgCreateProfileFirst get() = prefs.msgCreateProfileFirst
    val msgInvalidWholeCones get() = prefs.msgInvalidWholeCones
    val msgNothingToUndo get() = prefs.msgNothingToUndo
    val msgNothingToRedo get() = prefs.msgNothingToRedo
    val msgEntryDeletedUndo get() = prefs.msgEntryDeletedUndo
    val msgBackupExported get() = prefs.msgBackupExported
    val msgBackupReadError get() = prefs.msgBackupReadError
}

val BanglaStrings = AppStrings(
    core = CoreNavStrings(
        isBangla = true,
        appTitleUpper = "ল্যাকরা সেন্টারিং প্রো",
        appSubtitle = "৫২৮-স্পিন্ডল সেন্টারিং ও কোন প্রোডাকশন ম্যানেজমেন্ট",
        versionTag = "সংস্করণ ০৩",
        sideRangeTag = "সাইড A: ১–২৬২  |  সাইড B: ২৬৩–৫২৮",
        developerName = "Inaya's Home Software",
        developerButtonText = "ডেভেলপার: Inaya's Home Software",
        developerExternalHint = "সংরক্ষিত কোনো তথ্য পরিবর্তন না করে বাহ্যিক লিংকে খুলবে।",
        skipIntro = "স্কিপ করুন",
        introTagline = "সঠিক উৎপাদন • স্মার্ট হিসাব • বুদ্ধিমান সহায়তা",
        navHome = "হোম",
        navCentering = "সেন্টারিং চেক",
        navConeToBag = "কোন টু ব্যাগ",
        navProdHistory = "প্রোডাকশন হিস্টোরি",
        navCenteringHistory = "সেন্টারিং হিস্টোরি",
        navCenteringReports = "সেন্টারিং রিপোর্ট",
        navProdReports = "প্রোডাকশন রিপোর্ট",
        navReportsShort = "রিপোর্ট",
        navHistoryShort = "হিস্টোরি",
        navLibrary = "লাইব্রেরি",
        navSettings = "সেটিংস",
        navAbout = "ডেভেলপার",
        save = "সংরক্ষণ",
        cancel = "বাতিল",
        delete = "মুছে ফেলুন",
        edit = "সম্পাদনা",
        close = "বন্ধ করুন",
        clear = "পরিষ্কার",
        share = "শেয়ার",
        back = "ফিরুন",
        undo = "পূর্বাবস্থায়",
        redo = "পুনরায়",
        add = "যোগ করুন",
        manage = "ব্যবস্থাপনা",
        resetFilters = "ফিল্টার রিসেট",
        search = "অনুসন্ধান",
        notes = "মন্তব্য",
        done = "সম্পন্ন",
        reopen = "পুনরায় খুলুন",
        completed = "সম্পন্ন",
        inProgress = "চলমান"
    ),
    home = HomeInspectStrings(
        heroTagline = "রিং স্পিনিং সেন্টারিং ও কোন প্রোডাকশন ম্যানেজমেন্ট সিস্টেম",
        startCenteringTitle = "নতুন সেন্টারিং চেক শুরু করুন",
        machineNumberLabel = "মেশিন নম্বর লিখুন",
        machineNumberPlaceholder = "যেমন: 01, 14, RM-22",
        recentLabel = "সাম্প্রতিক:",
        startCenteringBtn = "সেন্টারিং চেক শুরু করুন",
        resumeActiveHint = "চলমান সেন্টারিং চেক চালু করুন",
        coneToBagBannerTitle = "কোন টু ব্যাগ প্রোডাকশন",
        coneToBagBannerSub = "২৪ কোন = ১ ব্যাগ • দ্রুত হিসাব ও সংরক্ষণ",
        centeringStatsHeader = "সেন্টারিং পরিসংখ্যান",
        productionStatsHeader = "প্রোডাকশন পরিসংখ্যান",
        statMachines = "মোট মেশিন",
        statSessions = "মোট সেশন",
        statProblems = "সমস্যাযুক্ত স্পিন্ডল",
        statEntries = "প্রোডাকশন এন্ট্রি",
        statTotalCones = "মোট কোন",
        statCombinedBags = "মোট পূর্ণ ব্যাগ",
        modulesHeader = "প্রধান মডিউল ও রিপোর্ট",
        tileConeToBagSub = "হিসাব ও এন্ট্রি",
        tileProdHistorySub = "সংরক্ষিত এন্ট্রি",
        tileLibrarySub = "কাউন্ট, লট ও কালার",
        tileProdReportsSub = "Excel, PDF ও PNG",
        tileCenteringReportsSub = "স্পিন্ডল রিপোর্ট",
        tileCenteringHistorySub = "মেশিন অনুযায়ী",
        tileSettingsSub = "ভাষা, শব্দ ও ব্যাকআপ",
        tileAboutSub = "Inaya's Home Software",
        sideALabel = "সাইড A (১–২৬২)",
        sideBLabel = "সাইড B (২৬৩–৫২৮)",
        totalSpindlesLabel = "মোট",
        normalLabel = "স্বাভাবিক",
        problemLabel = "সমস্যা",
        confirmClearTitle = "লাল চিহ্ন সরাবেন?",
        confirmClearBody = "স্পিন্ডল নম্বর নিশ্চিতভাবে স্বাভাবিক করবেন?",
        rotateHint = "সবচেয়ে ভালো দেখার জন্য ফোন আড়াআড়ি (Landscape) করুন",
        machineNotFound = "সেশনটি পাওয়া যায়নি।",
        viewReport = "রিপোর্ট দেখুন"
    ),
    prod = ProductionUiStrings(
        coneScreenTitle = "কোন টু ব্যাগ এন্ট্রি",
        coneRuleCaption = "সর্বজনীন নিয়ম: ২৪ কোন = ১ পূর্ণ ব্যাগ",
        todayCombinedLabel = "আজকের মোট প্রোডাকশন",
        step1Profile = "১. প্রোডাকশন প্রোফাইল নির্বাচন করুন",
        noProfilesTitle = "কোনো প্রোডাকশন প্রোফাইল নেই",
        noProfilesBody = "প্রোডাকশন হিসাব শুরু করতে কাউন্ট, লট এবং কোন টিপ কালার দিয়ে একটি প্রোফাইল তৈরি করুন।",
        createFirstProfileBtn = "প্রথম প্রোফাইল তৈরি করুন",
        step2Cones = "২. উৎপাদিত কোন সংখ্যা লিখুন",
        totalConesInputLabel = "মোট কোন (পূর্ণ সংখ্যা)",
        conesInputPlaceholder = "যেমন: 24, 50, 72, 100, 250",
        kpiTotalCones = "মোট কোন",
        kpiWholeConesSub = "পূর্ণ সংখ্যা",
        kpiCompleteBags = "পূর্ণ ব্যাগ",
        kpiBagsSub = "২৪ কোন = ১ ব্যাগ",
        kpiRemaining = "অবশিষ্ট কোন",
        kpiRemainingSub = "খুচরা কোন",
        optionalNoteLabel = "ঐচ্ছিক মন্তব্য (শিফট, অপারেটর, নোট)",
        saveProductionBtn = "প্রোডাকশন সংরক্ষণ করুন",
        keepProfileTip = "সংরক্ষণের পর প্রোফাইলটি নির্বাচিত থাকবে, যাতে দ্রুত একাধিক ব্যাচ যোগ করা যায়।",
        latestEntriesHeader = "সর্বশেষ সংরক্ষিত এন্ট্রি",
        prodHistoryTitle = "প্রোডাকশন হিস্টোরি",
        prodHistorySearchHint = "কাউন্ট, লট, কালার বা মন্তব্য দিয়ে খুঁজুন…",
        noProdEntries = "এখনও কোনো প্রোডাকশন এন্ট্রি সংরক্ষণ করা হয়নি।",
        noProdFilterMatch = "এই ফিল্টারের সাথে কোনো এন্ট্রি মেলেনি।",
        editEntryTitle = "প্রোডাকশন এন্ট্রি সম্পাদনা",
        deleteEntryTitle = "এন্ট্রি মুছে ফেলবেন?",
        deleteEntryBody = "এই এন্ট্রিটি মুছে ফেলতে চান? পরে পূর্বাবস্থায় (Undo) ফেরানো যাবে।",
        saveChanges = "পরিবর্তন সংরক্ষণ",
        liveCalcPrefix = "হিসাব:",
        completeBagsWord = "ব্যাগ",
        remainingWord = "অবশিষ্ট",
        prodReportsTitle = "প্রোডাকশন রিপোর্ট",
        filterLabel = "ফিল্টার:",
        allRecordsLabel = "সব রেকর্ড",
        combinedTotalConesLabel = "সর্বমোট কোন",
        bagMethodABadge = "ক. প্রতিটি এন্ট্রির যোগফল",
        bagMethodANote = "আলাদা আলাদা ব্যাগের যোগফল",
        bagMethodBBadge = "খ. সম্মিলিত মোট ব্যাগ",
        bagMethodBNote = "মোট কোন ÷ ২৪",
        exportSuiteHeader = "অফলাইন রিপোর্ট এক্সপোর্ট ও শেয়ার",
        exportExcelBtn = "Excel এক্সপোর্ট (.xlsx)",
        exportPdfBtn = "PDF এক্সপোর্ট (.pdf)",
        exportPngBtn = "রিপোর্ট ছবি (.png)",
        tabSummary = "সারসংক্ষেপ",
        tabCount = "কাউন্ট",
        tabLot = "লট",
        tabColor = "কালার",
        tabDate = "তারিখ",
        bagsUnit = "ব্যাগ",
        conesUnit = "কোন",
        noGroupRecords = "এই বিভাগে কোনো তথ্য নেই।"
    ),
    reports = CenteringReportStrings(
        centeringHistoryTitle = "সেন্টারিং হিস্টোরি",
        centeringReportsTitle = "সেন্টারিং রিপোর্ট",
        searchMachineHint = "মেশিন নম্বর দিয়ে খুঁজুন…",
        emptyHistoryTitle = "এখনও কোনো সেন্টারিং চেক নেই",
        emptyHistoryBody = "প্রথম ৫২৮-স্পিন্ডল সেন্টারিং চেক শুরু করতে হোমে মেশিন নম্বর লিখুন।",
        emptyReportsTitle = "কোনো রিপোর্ট পাওয়া যায়নি",
        emptyReportsBody = "প্রতিটি সেন্টারিং সেশনের জন্য রিপোর্ট স্বয়ংক্রিয়ভাবে তৈরি হয়।",
        generateImageBtn = "রিপোর্ট ছবি তৈরি (.png)",
        editSpindlesBtn = "স্পিন্ডল সম্পাদনা",
        markDoneBtn = "সম্পন্ন চিহ্নিত",
        deleteReportBtn = "রিপোর্ট মুছে ফেলুন",
        deleteReportTitle = "রিপোর্ট মুছে ফেলবেন?",
        deleteReportBody = "এই মেশিনের রিপোর্ট মুছে ফেলতে চান? এটি আর ফিরিয়ে আনা যাবে না।",
        inspectionNotesHeader = "পরিদর্শন মন্তব্য",
        inspectionNotesHint = "রক্ষণাবেক্ষণ সংক্রান্ত মন্তব্য লিখুন…",
        saveNotesBtn = "মন্তব্য সংরক্ষণ",
        timestampsHeader = "সময়সূচি (স্বয়ংক্রিয়)",
        inspectionDate = "তারিখ",
        startTime = "শুরুর সময়",
        lastUpdated = "সর্বশেষ হালনাগাদ",
        completionTime = "সমাপ্তির সময়",
        notCompletedYet = "এখনও সম্পন্ন হয়নি",
        sideAProbHeader = "সাইড A সমস্যাযুক্ত স্পিন্ডল",
        sideBProbHeader = "সাইড B সমস্যাযুক্ত স্পিন্ডল",
        allSpindlesNormal = "কোনো সমস্যা নেই — সব স্পিন্ডল স্বাভাবিক।",
        savePngBtn = "ছবি সংরক্ষণ",
        renderingImage = "উচ্চমানের রিপোর্ট ছবি তৈরি হচ্ছে…"
    ),
    lib = LibraryUiStrings(
        libraryTitle = "কাউন্ট / লট / কালার লাইব্রেরি",
        tabProfiles = "প্রোফাইল",
        tabCounts = "কাউন্ট",
        tabLots = "লট",
        tabColors = "কালার",
        emptyProfilesLib = "কোনো প্রোফাইল নেই। কাউন্ট, লট ও কোন টিপ কালার যোগ করতে + বোতামে চাপুন।",
        emptyCountsLib = "কোনো কাউন্ট যোগ করা হয়নি। যেমন: 30s, 40s, 60s যোগ করুন।",
        emptyLotsLib = "কোনো লট নম্বর যোগ করা হয়নি। যেমন: L-101 যোগ করুন।",
        singleColorsHeader = "একক কোন টিপ কালার",
        savedCombosHeader = "সংরক্ষিত মাল্টি-কালার কম্বো",
        newComboBtn = "নতুন মাল্টি-কালার",
        newProfileTitle = "নতুন প্রোডাকশন প্রোফাইল",
        editProfileTitle = "প্রোফাইল সম্পাদনা",
        countFieldLabel = "কাউন্ট",
        lotFieldLabel = "লট নম্বর",
        quickApplyCombo = "সংরক্ষিত কম্বো ব্যবহার করুন:",
        colorSeqHeader = "কোন টিপ কালার (সমান ভাগ — ক্রমানুসারে চাপুন)",
        addCountTitle = "নতুন কাউন্ট যোগ",
        editCountTitle = "কাউন্ট সম্পাদনা",
        addLotTitle = "নতুন লট নম্বর যোগ",
        editLotTitle = "লট নম্বর সম্পাদনা",
        addColorTitle = "নতুন কোন টিপ কালার",
        editColorTitle = "কালার সম্পাদনা",
        colorNameLabel = "কালারের নাম",
        hexCodeLabel = "HEX কোড",
        quickSwatchesLabel = "দ্রুত কালার নির্বাচন",
        saveColorBtn = "কালার সংরক্ষণ",
        saveProfileBtn = "প্রোফাইল সংরক্ষণ",
        saveComboBtn = "কম্বো সংরক্ষণ",
        createComboTitle = "মাল্টি-কালার কম্বো তৈরি",
        editComboTitle = "মাল্টি-কালার কম্বো সম্পাদনা",
        comboNameLabel = "কম্বোর নাম (ঐচ্ছিক)",
        autoNamedHint = "খালি রাখলে স্বয়ংক্রিয় নাম হবে",
        noneSelected = "কিছু নির্বাচিত হয়নি",
        deleteSnapshotWarning = "পূর্ববর্তী সংরক্ষিত এন্ট্রির তথ্য অপরিবর্তিত থাকবে।"
    ),
    prefs = SettingsAboutMessageStrings(
        settingsTitle = "সেটিংস ও ব্যাকআপ",
        langSectionHeader = "ভাষা ও ওপেনিং অ্যানিমেশন",
        langSettingTitle = "অ্যাপ্লিকেশনের ভাষা",
        langSettingSub = "যে কোনো সময় বাংলা ও English পরিবর্তন করুন",
        introSettingTitle = "ল্যাকরা হুইল ওপেনিং অ্যানিমেশন",
        introSettingSub = "অ্যাপ চালুর সময় সিনেমাটিক টর্চলাইট ইন্ট্রো দেখান",
        replayIntroBtn = "ইন্ট্রো পুনরায় দেখুন",
        feedbackHeader = "সাউন্ড ও ভাইব্রেশন",
        soundSettingTitle = "মেকানিক্যাল টাইপরাইটার সাউন্ড",
        soundSettingSub = "প্রতিটি স্পিন্ডল চাপে স্পষ্ট ক্লিক শব্দ হবে",
        testSoundBtn = "সাউন্ড পরীক্ষা করুন",
        vibrationSettingTitle = "ভাইব্রেশন ফিডব্যাক",
        vibrationSettingSub = "প্রতিটি চাপে হালকা কম্পন অনুভূত হবে",
        testVibrationBtn = "ভাইব্রেশন পরীক্ষা করুন",
        workspaceHeader = "সেন্টারিং ওয়ার্কস্পেস",
        autoLandscapeTitle = "অটো ল্যান্ডস্কেপ মোড",
        autoLandscapeSub = "সেন্টারিং চেকের সময় স্বয়ংক্রিয়ভাবে আড়াআড়ি হবে",
        confirmClearSettingTitle = "লাল কী সরানোর আগে নিশ্চিতকরণ",
        confirmClearSettingSub = "বন্ধ রাখলে এক চাপে পরিবর্তন ও Undo করা যাবে",
        keyDensityTitle = "স্পিন্ডল কী আকার",
        keyDensitySub = "কম্প্যাক্ট মোডে একসাথে বেশি স্পিন্ডল দেখা যায়",
        backupHeader = "ব্যাকআপ ও রিস্টোর (v1 + v2)",
        offlineDbTitle = "অফলাইন লোকাল ডাটাবেজ চালু আছে",
        exportScopeLabel = "এক্সপোর্টের পরিধি:",
        exportJsonBtn = "JSON এক্সপোর্ট",
        restoreJsonBtn = "JSON রিস্টোর",
        backupHint = "সংস্করণ ০১ ও ০২ উভয় ব্যাকআপ সমর্থিত। রিস্টোরের আগে Merge বা Overwrite নির্বাচন করতে পারবেন।",
        restoreDialogTitle = "রিস্টোর পদ্ধতি নির্বাচন করুন",
        restoreDialogBody = "• নিরাপদ Merge (প্রস্তাবিত): বিদ্যমান তথ্য অক্ষুণ্ণ রেখে শুধু নতুন রেকর্ড যোগ করবে।\n• Overwrite: মিল থাকা রেকর্ডগুলো ব্যাকআপের তথ্য দিয়ে হালনাগাদ করবে।",
        restoreMergeBtn = "নিরাপদ Merge",
        restoreOverwriteBtn = "Overwrite",
        scopeFull = "সব তথ্য (v1 + v2)",
        scopeCentering = "শুধু সেন্টারিং",
        scopeProduction = "শুধু প্রোডাকশন",
        scopeProfiles = "শুধু প্রোফাইল",
        scopeLibraries = "শুধু লাইব্রেরি",
        aboutVersionLine = "সংস্করণ ০৩ • সঠিক উৎপাদন, স্মার্ট হিসাব ও বুদ্ধিমান সহায়তা",
        aboutDescription = "বাংলাদেশের টেক্সটাইল স্পিনিং ফ্যাক্টরির জন্য বিশেষভাবে তৈরি। ৫২৮-স্পিন্ডল ল্যাকরা রিং মেশিনের দ্রুত সেন্টারিং চেক এবং কাউন্ট, লট ও মাল্টি-কালার কোন টিপসহ দৈনিক কোন টু ব্যাগ প্রোডাকশন হিসাবের নির্ভরযোগ্য অফলাইন সফটওয়্যার।",
        industrialSpecHeader = "প্রযুক্তিগত বৈশিষ্ট্য",
        specMachineTitle = "মেশিন বিন্যাস",
        specMachineValue = "৫২৮ স্পিন্ডল (সাইড A: ১–২৬২ | সাইড B: ২৬৩–৫২৮)",
        specConeTitle = "কোন প্রোডাকশন ও রিপোর্ট",
        specConeValue = "২৪ কোন = ১ পূর্ণ ব্যাগ • সমান-ভাগ মাল্টি-কালার • Excel, PDF ও PNG এক্সপোর্ট",
        specTouchTitle = "এক-টাচ মেকানিক্যাল কন্ট্রোল",
        specTouchValue = "চৌকো ও চ্যামফার্ড ইন্ডাস্ট্রিয়াল কী, সাউন্ড, ভাইব্রেশন ও Undo/Redo",
        specOfflineTitle = "সম্পূর্ণ অফলাইন নিরাপত্তা",
        specOfflineValue = "Room SQLite v2 ডাটাবেজ ও নিরাপদ JSON ব্যাকআপ/রিস্টোর",
        msgEnterMachineFirst = "প্রথমে একটি মেশিন নম্বর লিখুন।",
        msgNotesSaved = "মন্তব্য সংরক্ষণ করা হয়েছে।",
        msgReportDeleted = "রিপোর্ট মুছে ফেলা হয়েছে।",
        msgMarkedCompleted = "পরিদর্শন সম্পন্ন হিসেবে চিহ্নিত হয়েছে।",
        msgSessionReopened = "পরিদর্শন পুনরায় খোলা হয়েছে।",
        msgCreateProfileFirst = "প্রথমে একটি প্রোডাকশন প্রোফাইল তৈরি করুন।",
        msgInvalidWholeCones = "সঠিক পূর্ণ সংখ্যা (০ বা তার বেশি) লিখুন।",
        msgNothingToUndo = "পূর্বাবস্থায় ফেরানোর মতো কিছু নেই।",
        msgNothingToRedo = "পুনরায় করার মতো কিছু নেই।",
        msgEntryDeletedUndo = "এন্ট্রি মুছে ফেলা হয়েছে (Undo দিয়ে ফিরিয়ে আনুন)।",
        msgBackupExported = "ব্যাকআপ সফলভাবে এক্সপোর্ট হয়েছে।",
        msgBackupReadError = "ব্যাকআপ ফাইলটি পড়া যায়নি।"
    ),
    v3 = V3UiStrings(
        navJoyShort = "জয় AI",
        joyTitle = "জয় (JOY) AI সহকারী",
        joySubtitle = "১০০% অফলাইন প্রোডাকশন ও সেন্টারিং বিশ্লেষণ সহকারী",
        joyOfflineBadge = "অফলাইন • যাচাইকৃত",
        joyWelcomeTitle = "আসসালামু আলাইকুম! আমি জয় (JOY)।",
        joyWelcomeBody = "আমি শুধুমাত্র আপনার সংরক্ষিত প্রোডাকশন ও সেন্টারিং ইন্সপেকশন রেকর্ড থেকে যাচাইকৃত উত্তর দিই (২৪ কোন = ১ ব্যাগ, এবং ৫২৮ স্পিন্ডল: সাইড A ১–২৬২, সাইড B ২৬৩–৫২৮)। কোনো তথ্য বানিয়ে বলি না।",
        joyInputHint = "প্রোডাকশন বা সেন্টারিং প্রশ্ন লিখুন…",
        joySendBtn = "পাঠান",
        joyClearBtn = "চ্যাট মুছুন",
        joyClearConfirmTitle = "কথোপকথন মুছে ফেলবেন?",
        joyClearConfirmBody = "জয় (JOY)-এর চ্যাট ইতিহাস মুছে যাবে। আপনার সংরক্ষিত প্রোডাকশন বা সেন্টারিং রেকর্ড অক্ষুণ্ণ থাকবে।",
        joyViewReportBtn = "রিপোর্ট দেখুন",
        joyVerifiedBadge = "যাচাইকৃত তথ্য",
        joyWarningBadge = "অমিল সতর্কতা",
        joyQuickPrompts = listOf(
            "কোন Spindle-এ সবচেয়ে বেশি সমস্যা হয়েছে?",
            "কোন Machine-এ সবচেয়ে বেশি Problem?",
            "Side A না Side B-তে বেশি Problem?",
            "Repeat Problem Spindle দেখাও",
            "আজ মোট কত ব্যাগ হয়েছে?",
            "গত ৭ দিনের প্রোডাকশন রিপোর্ট দেখাও"
        ),
        tabBagWise = "ব্যাগভিত্তিক",
        bagWiseTitle = "ব্যাগভিত্তিক উৎপাদন রিপোর্ট",
        bagWiseRuleBanner = "কঠোর নিয়ম: শুধুমাত্র একই কাউন্ট + একই লট + একই কালার কম্বিনেশন একত্রে যোগ হবে।",
        strictGroupsLabel = "আলাদা গ্রুপ",
        strictFullBagsLabel = "পূর্ণ ব্যাগ",
        strictRemainingLabel = "অবশিষ্ট কোন",
        dateRangeAll = "সব",
        dateRangeToday = "আজ",
        dateRange7Days = "গত ৭ দিন",
        dateRangeThisMonth = "এই মাস",
        dateRangeLastMonth = "গত মাস",
        verifyPassedText = "হিসাব যাচাই সম্পন্ন — কোনো অমিল নেই।",
        verifyWarningPrefix = "সতর্কতা: হিসাব যাচাইয়ে অমিল পাওয়া গেছে —",
        verifyNowBtn = "যাচাই করুন",
        repairBtn = "ঠিক করুন",
        deleteAllBtn = "সব মুছে ফেলুন",
        selectiveDeleteBtn = "ফিল্টারকৃত মুছুন",
        deleteAllStep1Title = "প্রোডাকশন হিস্টোরি মুছে ফেলবেন?",
        deleteAllStep1BodyProd = "আপনি কি নিশ্চিতভাবে সব সংরক্ষিত প্রোডাকশন এন্ট্রি মুছে ফেলতে চান? কাউন্ট, লট, কালার, প্রোফাইল এবং সেন্টারিং হিস্টোরি অক্ষুণ্ণ থাকবে।",
        deleteAllStep1BodyCentering = "আপনি কি নিশ্চিতভাবে সব সেন্টারিং হিস্টোরি সেশন মুছে ফেলতে চান? প্রোডাকশন রেকর্ড ও লাইব্রেরি অক্ষুণ্ণ থাকবে।",
        deleteAllStep2Title = "চূড়ান্ত নিশ্চিতকরণ",
        deleteAllStep2BodyProd = "এই কাজটি ফিরিয়ে আনা যাবে না। প্রয়োজনে আগে ব্যাকআপ নিয়ে নিন।",
        deleteAllStep2BodyCentering = "এই কাজটি ফিরিয়ে আনা যাবে না। সব সেন্টারিং সেশন স্থায়ীভাবে মুছে যাবে।",
        deleteAllBackupFirstBtn = "আগে ব্যাকআপ নিন",
        deleteAllConfirmFinalBtn = "হ্যাঁ, সব মুছুন",
        deleteAllContinueBtn = "এগিয়ে যান",
        selectiveDeleteTitle = "নির্বাচিত রেকর্ড মুছে ফেলুন",
        selectiveDeleteHint = "বর্তমান ফিল্টার অনুযায়ী মিলে যাওয়া প্রোডাকশন এন্ট্রিগুলো মুছে ফেলা হবে। লাইব্রেরি ও সেন্টারিং রেকর্ড অক্ষুণ্ণ থাকবে।",
        selectiveDeleteConfirmBtn = "নির্বাচিতগুলো মুছুন",
        tileJoySub = "অফলাইন AI সহকারী",
        dateRangeLabel = "তারিখ সীমা",
        noFullBagTag = "অসমাপ্ত"
    )
)

val EnglishStrings = AppStrings(
    core = CoreNavStrings(
        isBangla = false,
        appTitleUpper = "LYCRA CENTERING PRO",
        appSubtitle = "528-Spindle Centering & Cone Production System",
        versionTag = "VERSION 03",
        sideRangeTag = "SIDE A: 1–262  |  SIDE B: 263–528",
        developerName = "Inaya's Home Software",
        developerButtonText = "Developed by Inaya's Home Software",
        developerExternalHint = "Opens externally without interrupting saved data.",
        skipIntro = "Skip Intro",
        introTagline = "Accurate Production. Smart Calculation. Intelligent Assistance.",
        navHome = "Home",
        navCentering = "Centering",
        navConeToBag = "Cone→Bag",
        navProdHistory = "Prod. History",
        navCenteringHistory = "Centering Hist.",
        navCenteringReports = "Centering Rep.",
        navProdReports = "Prod. Reports",
        navReportsShort = "Reports",
        navHistoryShort = "History",
        navLibrary = "Library",
        navSettings = "Settings",
        navAbout = "Developer",
        save = "Save",
        cancel = "Cancel",
        delete = "Delete",
        edit = "Edit",
        close = "Close",
        clear = "Clear",
        share = "Share",
        back = "Back",
        undo = "Undo",
        redo = "Redo",
        add = "Add",
        manage = "Manage",
        resetFilters = "Reset Filters",
        search = "Search",
        notes = "Notes",
        done = "Done",
        reopen = "Reopen",
        completed = "Completed",
        inProgress = "In Progress"
    ),
    home = HomeInspectStrings(
        heroTagline = "Ring Spinning Centering & Cone Production Management Suite",
        startCenteringTitle = "Start New Centering Check",
        machineNumberLabel = "ENTER MACHINE NUMBER",
        machineNumberPlaceholder = "e.g. 01, 14, RM-22",
        recentLabel = "Recent:",
        startCenteringBtn = "START CENTERING CHECK",
        resumeActiveHint = "Resume active centering session",
        coneToBagBannerTitle = "CONE TO BAG PRODUCTION",
        coneToBagBannerSub = "24 Cones = 1 Bag • Instant entry & calculation",
        centeringStatsHeader = "Centering Statistics",
        productionStatsHeader = "Production Statistics",
        statMachines = "MACHINES",
        statSessions = "SESSIONS",
        statProblems = "PROBLEMS",
        statEntries = "ENTRIES",
        statTotalCones = "TOTAL CONES",
        statCombinedBags = "COMPLETE BAGS",
        modulesHeader = "Modules & Reports",
        tileConeToBagSub = "Calculate & log",
        tileProdHistorySub = "Saved entries",
        tileLibrarySub = "Count, Lot & Color",
        tileProdReportsSub = "Excel, PDF & PNG",
        tileCenteringReportsSub = "Spindle reports",
        tileCenteringHistorySub = "By machine",
        tileSettingsSub = "Language & backup",
        tileAboutSub = "Inaya's Home Software",
        sideALabel = "SIDE A (1–262)",
        sideBLabel = "SIDE B (263–528)",
        totalSpindlesLabel = "TOTAL",
        normalLabel = "NORMAL",
        problemLabel = "PROBLEM",
        confirmClearTitle = "Clear Red Spindle?",
        confirmClearBody = "Mark this spindle back to normal?",
        rotateHint = "Rotate phone to landscape for widest dual-side spindle view",
        machineNotFound = "Session not found.",
        viewReport = "View Report"
    ),
    prod = ProductionUiStrings(
        coneScreenTitle = "CONE TO BAG ENTRY",
        coneRuleCaption = "Universal rule: 24 cones = 1 complete bag",
        todayCombinedLabel = "TODAY COMBINED TOTAL",
        step1Profile = "1. Active Production Profile",
        noProfilesTitle = "No Production Profiles Yet",
        noProfilesBody = "Create a Count / Lot / Cone Tip Color profile to start logging production.",
        createFirstProfileBtn = "Create First Profile",
        step2Cones = "2. Enter Produced Cones",
        totalConesInputLabel = "TOTAL CONES (WHOLE NUMBER)",
        conesInputPlaceholder = "e.g. 24, 50, 72, 100, 250",
        kpiTotalCones = "TOTAL CONES",
        kpiWholeConesSub = "whole cones",
        kpiCompleteBags = "COMPLETE BAGS",
        kpiBagsSub = "24 cones = 1 bag",
        kpiRemaining = "REMAINING",
        kpiRemainingSub = "loose cones",
        optionalNoteLabel = "Optional Note (shift, operator, remark)",
        saveProductionBtn = "SAVE PRODUCTION",
        keepProfileTip = "Active profile stays selected after saving for rapid batch entry.",
        latestEntriesHeader = "Latest Saved Entries",
        prodHistoryTitle = "PRODUCTION HISTORY",
        prodHistorySearchHint = "Search count, lot, color, or note…",
        noProdEntries = "No production entries saved yet.",
        noProdFilterMatch = "No entries match your filter.",
        editEntryTitle = "Edit Production Entry",
        deleteEntryTitle = "Delete Entry?",
        deleteEntryBody = "Remove this production entry? You can restore it with Undo.",
        saveChanges = "Save Changes",
        liveCalcPrefix = "Live:",
        completeBagsWord = "Bags",
        remainingWord = "Rem.",
        prodReportsTitle = "PRODUCTION REPORTS",
        filterLabel = "Filter:",
        allRecordsLabel = "All Records",
        combinedTotalConesLabel = "COMBINED TOTAL CONES",
        bagMethodABadge = "A. INDIVIDUAL SUM",
        bagMethodANote = "Sum of each saved entry's bags",
        bagMethodBBadge = "B. COMBINED BAGS",
        bagMethodBNote = "Total cones ÷ 24",
        exportSuiteHeader = "Export & Share Offline Reports",
        exportExcelBtn = "EXPORT EXCEL (.xlsx)",
        exportPdfBtn = "EXPORT PDF (.pdf)",
        exportPngBtn = "REPORT IMAGE (.png)",
        tabSummary = "Summary",
        tabCount = "Count",
        tabLot = "Lot",
        tabColor = "Color",
        tabDate = "Date",
        bagsUnit = "Bags",
        conesUnit = "cones",
        noGroupRecords = "No grouped records for this view."
    ),
    reports = CenteringReportStrings(
        centeringHistoryTitle = "CENTERING HISTORY",
        centeringReportsTitle = "CENTERING REPORTS",
        searchMachineHint = "Search machine number…",
        emptyHistoryTitle = "No Inspections Yet",
        emptyHistoryBody = "Enter any machine number on Home to launch a 528-spindle check.",
        emptyReportsTitle = "No Reports Available",
        emptyReportsBody = "Reports are generated automatically for every inspection session.",
        generateImageBtn = "Generate Report Image (.png)",
        editSpindlesBtn = "Edit Spindles",
        markDoneBtn = "Mark Done",
        deleteReportBtn = "Delete Report",
        deleteReportTitle = "Delete Report?",
        deleteReportBody = "Delete this machine report? This cannot be undone.",
        inspectionNotesHeader = "Inspection Notes",
        inspectionNotesHint = "Optional maintenance remarks…",
        saveNotesBtn = "Save Notes",
        timestampsHeader = "Session Timestamps",
        inspectionDate = "Inspection Date",
        startTime = "Start Time",
        lastUpdated = "Last Updated",
        completionTime = "Completion Time",
        notCompletedYet = "Not completed yet",
        sideAProbHeader = "Side A Problem Spindles",
        sideBProbHeader = "Side B Problem Spindles",
        allSpindlesNormal = "None — All spindles centered normally.",
        savePngBtn = "Save PNG",
        renderingImage = "Rendering high-res report image…"
    ),
    lib = LibraryUiStrings(
        libraryTitle = "COUNT / LOT / COLOR LIBRARY",
        tabProfiles = "Profiles",
        tabCounts = "Counts",
        tabLots = "Lots",
        tabColors = "Colors",
        emptyProfilesLib = "No profiles yet. Tap + to link a Count, Lot, and Cone Tip Color.",
        emptyCountsLib = "No custom Counts yet. Add counts like 30s, 40s, or 60s.",
        emptyLotsLib = "No Lot Numbers yet. Add lots like L-101.",
        singleColorsHeader = "Single Cone Tip Colors",
        savedCombosHeader = "Saved Multi-Color Combos",
        newComboBtn = "New Multi-Color",
        newProfileTitle = "New Production Profile",
        editProfileTitle = "Edit Production Profile",
        countFieldLabel = "Count",
        lotFieldLabel = "Lot Number",
        quickApplyCombo = "Quick-Apply Saved Color Combo:",
        colorSeqHeader = "Cone Tip Colors (Equal Split — Tap in Order)",
        addCountTitle = "Add Custom Count",
        editCountTitle = "Edit Count",
        addLotTitle = "Add Lot Number",
        editLotTitle = "Edit Lot Number",
        addColorTitle = "Add Cone Tip Color",
        editColorTitle = "Edit Cone Tip Color",
        colorNameLabel = "Color Name",
        hexCodeLabel = "HEX Code",
        quickSwatchesLabel = "Quick Color Swatches",
        saveColorBtn = "Save Color",
        saveProfileBtn = "Save Profile",
        saveComboBtn = "Save Combo",
        createComboTitle = "Create Multi-Color Combo",
        editComboTitle = "Edit Multi-Color Combo",
        comboNameLabel = "Combo Name (optional)",
        autoNamedHint = "Auto-named if empty",
        noneSelected = "None selected",
        deleteSnapshotWarning = "Historical entries keep their original snapshot."
    ),
    prefs = SettingsAboutMessageStrings(
        settingsTitle = "SETTINGS & BACKUP",
        langSectionHeader = "Language & Opening Animation",
        langSettingTitle = "Application Language",
        langSettingSub = "Switch between Bangla and English anytime",
        introSettingTitle = "Lycra Wheel Opening Intro",
        introSettingSub = "Show cinematic torchlight intro on app launch",
        replayIntroBtn = "Replay Opening Intro",
        feedbackHeader = "Feedback & Controls",
        soundSettingTitle = "Mechanical Typewriter Sound",
        soundSettingSub = "Play crisp click on every spindle tap",
        testSoundBtn = "Test Click Sound",
        vibrationSettingTitle = "Haptic Vibration Feedback",
        vibrationSettingSub = "Short tactile pulse on every spindle tap",
        testVibrationBtn = "Test Vibration",
        workspaceHeader = "Inspection Workspace",
        autoLandscapeTitle = "Auto Landscape Orientation",
        autoLandscapeSub = "Switch to landscape automatically when inspecting",
        confirmClearSettingTitle = "Confirm Before Clearing Red Key",
        confirmClearSettingSub = "Off = instant toggle with quick Undo",
        keyDensityTitle = "Spindle Key Size Density",
        keyDensitySub = "Compact shows the most spindles on phone screens",
        backupHeader = "Scoped Backup & Restore (v1 + v2)",
        offlineDbTitle = "Offline Room SQLite Database v2",
        exportScopeLabel = "Export Scope:",
        exportJsonBtn = "EXPORT JSON",
        restoreJsonBtn = "RESTORE JSON",
        backupHint = "Compatible with Version 01 and Version 02 JSON backups. Choose Merge or Overwrite before restoring.",
        restoreDialogTitle = "Restore Backup Mode",
        restoreDialogBody = "• Safe Merge (Recommended): keeps all existing records and adds only missing ones.\n• Overwrite: updates matching IDs with backup records.",
        restoreMergeBtn = "Safe Merge",
        restoreOverwriteBtn = "Overwrite",
        scopeFull = "All Data (v1 + v2)",
        scopeCentering = "Centering Only",
        scopeProduction = "Production Only",
        scopeProfiles = "Profiles Only",
        scopeLibraries = "Libraries Only",
        aboutVersionLine = "Version 03 • Accurate Production. Smart Calculation. Intelligent Assistance.",
        aboutDescription = "Purpose-built for textile spinning factories to run fast one-touch centering checks on 528-spindle Lycra Ring Machines and manage daily Cone-to-Bag production with custom Count, Lot, and equal-split multi-color Cone Tip tracking.",
        industrialSpecHeader = "Industrial Specifications",
        specMachineTitle = "Machine Configuration",
        specMachineValue = "528 spindles (Side A: 1–262 | Side B: 263–528)",
        specConeTitle = "Cone Production & Reports",
        specConeValue = "24 cones = 1 bag • Equal-split multi-color • Excel, PDF & PNG exports",
        specTouchTitle = "One-Touch Mechanical Control",
        specTouchValue = "Square & chamfered industrial keys, click sound, haptic pulse & Undo/Redo",
        specOfflineTitle = "Offline Reliability",
        specOfflineValue = "Room SQLite v2 database with scoped JSON Backup & Restore",
        msgEnterMachineFirst = "Please enter a machine number first.",
        msgNotesSaved = "Notes saved.",
        msgReportDeleted = "Inspection report deleted.",
        msgMarkedCompleted = "Inspection marked Completed.",
        msgSessionReopened = "Inspection reopened.",
        msgCreateProfileFirst = "Create a Production Profile first.",
        msgInvalidWholeCones = "Enter a valid whole-number cone count (0 or more).",
        msgNothingToUndo = "Nothing to undo.",
        msgNothingToRedo = "Nothing to redo.",
        msgEntryDeletedUndo = "Entry deleted (tap Undo to restore).",
        msgBackupExported = "Backup exported successfully.",
        msgBackupReadError = "Could not read backup file."
    ),
    v3 = V3UiStrings(
        navJoyShort = "JOY AI",
        joyTitle = "JOY AI Assistant",
        joySubtitle = "100% Offline Production & Centering Intelligence Assistant",
        joyOfflineBadge = "OFFLINE • VERIFIED",
        joyWelcomeTitle = "Hello! I am JOY (জয়).",
        joyWelcomeBody = "I answer strictly from your saved Production and Centering Inspection records (24 cones = 1 bag; 528 spindles: Side A 1–262, Side B 263–528). I never invent data or claim a spindle is repaired without evidence.",
        joyInputHint = "Ask about Production or Centering…",
        joySendBtn = "Send",
        joyClearBtn = "Clear Chat",
        joyClearConfirmTitle = "Clear conversation?",
        joyClearConfirmBody = "This clears JOY's chat history only. All saved production and centering records remain untouched.",
        joyViewReportBtn = "View Report",
        joyVerifiedBadge = "Verified Data",
        joyWarningBadge = "Check Warning",
        joyQuickPrompts = listOf(
            "Which spindle has the most problems?",
            "Which machine has the highest problem count?",
            "Compare Side A and Side B",
            "Which spindles have repeated problems?",
            "How many full bags today?",
            "Show last 7 days report"
        ),
        tabBagWise = "Bag-wise",
        bagWiseTitle = "Bag-wise Production Report",
        bagWiseRuleBanner = "Strict rule: Cones combine ONLY when Count + Lot + complete Color Combination match.",
        strictGroupsLabel = "GROUPS",
        strictFullBagsLabel = "FULL BAGS",
        strictRemainingLabel = "REMAINING",
        dateRangeAll = "All",
        dateRangeToday = "Today",
        dateRange7Days = "7 Days",
        dateRangeThisMonth = "This Month",
        dateRangeLastMonth = "Last Month",
        verifyPassedText = "Calculation verification PASSED — no discrepancies.",
        verifyWarningPrefix = "Warning: Verification found discrepancy —",
        verifyNowBtn = "Verify",
        repairBtn = "Repair",
        deleteAllBtn = "Delete All",
        selectiveDeleteBtn = "Delete Filtered",
        deleteAllStep1Title = "Delete all Production History?",
        deleteAllStep1BodyProd = "This removes all saved production entries only. Counts, Lots, Colors, Profiles, and Centering History will stay completely intact.",
        deleteAllStep1BodyCentering = "This removes all saved centering inspection sessions only. Production entries and libraries will stay completely intact.",
        deleteAllStep2Title = "Final Confirmation",
        deleteAllStep2BodyProd = "This action cannot be undone. Consider exporting a JSON backup first.",
        deleteAllStep2BodyCentering = "This action cannot be undone. All centering sessions will be permanently deleted.",
        deleteAllBackupFirstBtn = "Backup First",
        deleteAllConfirmFinalBtn = "Yes, Delete All",
        deleteAllContinueBtn = "Continue",
        selectiveDeleteTitle = "Delete Filtered Entries",
        selectiveDeleteHint = "Only production entries matching your active filters will be deleted. Libraries and centering records remain untouched.",
        selectiveDeleteConfirmBtn = "Delete Selected",
        tileJoySub = "Offline AI assistant",
        dateRangeLabel = "Date range",
        noFullBagTag = "No full bag"
    )
)

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.BANGLA) BanglaStrings else EnglishStrings

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { BanglaStrings }
