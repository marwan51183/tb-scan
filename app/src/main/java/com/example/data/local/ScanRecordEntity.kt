package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AudioQualityStatus
import com.example.data.model.GenderOption
import com.example.data.model.RiskLevel
import com.example.data.model.ScreeningResult
import com.example.data.model.SymptomsInput

@Entity(tableName = "scan_records")
data class ScanRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val coughRecorded: Boolean,
    val audioFilePath: String?,
    val audioDurationSeconds: Float,
    val audioQualityStatus: String,
    val coughOverTwoWeeks: Boolean,
    val fever: Boolean,
    val nightSweats: Boolean,
    val weightLoss: Boolean,
    val tbContact: Boolean,
    val age: Int?,
    val gender: String?,
    val riskLevel: String,
    val probabilityScore: Int,
    val explanationAr: String,
    val explanationEn: String,
    val recommendationAr: String,
    val recommendationEn: String,
    val isPlaceholderAi: Boolean = true
) {
    fun toDomain(): ScreeningResult = ScreeningResult(
        id = id,
        timestampMillis = timestampMillis,
        coughRecorded = coughRecorded,
        audioFilePath = audioFilePath,
        audioDurationSeconds = audioDurationSeconds,
        audioQualityStatus = AudioQualityStatus.fromKey(audioQualityStatus),
        symptoms = SymptomsInput(
            coughOverTwoWeeks = coughOverTwoWeeks,
            fever = fever,
            nightSweats = nightSweats,
            weightLoss = weightLoss,
            tbContact = tbContact,
            ageText = age?.toString().orEmpty(),
            gender = GenderOption.fromKey(gender)
        ),
        riskLevel = RiskLevel.fromKey(riskLevel),
        probabilityScore = probabilityScore,
        explanationAr = explanationAr,
        explanationEn = explanationEn,
        recommendationAr = recommendationAr,
        recommendationEn = recommendationEn,
        isPlaceholderAi = isPlaceholderAi
    )

    companion object {
        fun fromDomain(result: ScreeningResult): ScanRecordEntity = ScanRecordEntity(
            id = result.id,
            timestampMillis = result.timestampMillis,
            coughRecorded = result.coughRecorded,
            audioFilePath = result.audioFilePath,
            audioDurationSeconds = result.audioDurationSeconds,
            audioQualityStatus = result.audioQualityStatus.key,
            coughOverTwoWeeks = result.symptoms.coughOverTwoWeeks,
            fever = result.symptoms.fever,
            nightSweats = result.symptoms.nightSweats,
            weightLoss = result.symptoms.weightLoss,
            tbContact = result.symptoms.tbContact,
            age = result.symptoms.parsedAge,
            gender = result.symptoms.gender.key,
            riskLevel = result.riskLevel.key,
            probabilityScore = result.probabilityScore,
            explanationAr = result.explanationAr,
            explanationEn = result.explanationEn,
            recommendationAr = result.recommendationAr,
            recommendationEn = result.recommendationEn,
            isPlaceholderAi = result.isPlaceholderAi
        )
    }
}
