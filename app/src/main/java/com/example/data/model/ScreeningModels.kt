package com.example.data.model

enum class RiskLevel(val key: String) {
    LOW("LOW"),
    MODERATE("MODERATE"),
    HIGH("HIGH");

    companion object {
        fun fromKey(key: String): RiskLevel =
            entries.firstOrNull { it.key == key } ?: LOW
    }
}

enum class AudioQualityStatus(val key: String) {
    NONE("NONE"),
    GOOD("GOOD"),
    TOO_SHORT("TOO_SHORT"),
    TOO_WEAK("TOO_WEAK"),
    HIGH_NOISE("HIGH_NOISE");

    companion object {
        fun fromKey(key: String): AudioQualityStatus =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class SubscriptionPlan(val key: String) {
    NONE("NONE"),
    TRIAL("TRIAL"),
    MONTHLY("MONTHLY"),
    ANNUAL("ANNUAL");

    companion object {
        fun fromKey(key: String): SubscriptionPlan =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class BillingOption(val key: String) {
    MONTHLY("MONTHLY"),
    ANNUAL("ANNUAL")
}

enum class GenderOption(val key: String) {
    UNSPECIFIED("UNSPECIFIED"),
    MALE("MALE"),
    FEMALE("FEMALE");

    companion object {
        fun fromKey(key: String?): GenderOption =
            entries.firstOrNull { it.key == key } ?: UNSPECIFIED
    }
}

data class AudioAnalysisMetrics(
    val filePath: String? = null,
    val durationSeconds: Float = 0f,
    val rmsDb: Double = -60.0,
    val peakRatio: Float = 0f,
    val noiseFloorRatio: Float = 0f,
    val qualityStatus: AudioQualityStatus = AudioQualityStatus.NONE
)

data class SymptomsInput(
    val coughOverTwoWeeks: Boolean = false,
    val fever: Boolean = false,
    val nightSweats: Boolean = false,
    val weightLoss: Boolean = false,
    val tbContact: Boolean = false,
    val ageText: String = "",
    val gender: GenderOption = GenderOption.UNSPECIFIED
) {
    val activeCount: Int
        get() = listOf(coughOverTwoWeeks, fever, nightSweats, weightLoss, tbContact).count { it }

    val hasAnySymptom: Boolean
        get() = activeCount > 0

    val parsedAge: Int?
        get() = ageText.trim().toIntOrNull()?.takeIf { it in 1..120 }
}

data class ScreeningInput(
    val audioMetrics: AudioAnalysisMetrics?,
    val symptoms: SymptomsInput
)

data class ScreeningResult(
    val id: Long = 0L,
    val timestampMillis: Long = System.currentTimeMillis(),
    val coughRecorded: Boolean,
    val audioFilePath: String?,
    val audioDurationSeconds: Float,
    val audioQualityStatus: AudioQualityStatus,
    val symptoms: SymptomsInput,
    val riskLevel: RiskLevel,
    val probabilityScore: Int,
    val explanationAr: String,
    val explanationEn: String,
    val recommendationAr: String,
    val recommendationEn: String,
    val isPlaceholderAi: Boolean = true
)

enum class ThemeMode(val key: String) {
    AUTO("AUTO"),
    LIGHT("LIGHT"),
    DARK("DARK");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class ReminderType(val key: String) {
    COUGH_RESCREEN("COUGH_RESCREEN"),
    MEDICATION("MEDICATION"),
    DOCTOR_VISIT("DOCTOR_VISIT");

    companion object {
        fun fromKey(key: String?): ReminderType =
            entries.firstOrNull { it.key == key } ?: COUGH_RESCREEN
    }
}

enum class ReminderRepeat(val key: String, val intervalDays: Long?) {
    ONCE("ONCE", null),
    DAILY("DAILY", 1L),
    EVERY_3_DAYS("EVERY_3_DAYS", 3L),
    WEEKLY("WEEKLY", 7L);

    companion object {
        fun fromKey(key: String?): ReminderRepeat =
            entries.firstOrNull { it.key == key } ?: ONCE
    }
}

data class ReminderItem(
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val type: ReminderType,
    val repeatInterval: ReminderRepeat,
    val hourOfDay: Int,
    val minute: Int,
    val nextTriggerAtMillis: Long,
    val isEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)
