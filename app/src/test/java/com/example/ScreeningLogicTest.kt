package com.example

import com.example.data.ai.SimulatedAiRepository
import com.example.data.ai.VeriCoughApiRepository
import com.example.data.centers.CenterRegion
import com.example.data.centers.ChestCentersCatalog
import com.example.data.local.ReminderEntity
import com.example.data.local.ScanRecordEntity
import com.example.data.model.AudioQualityStatus
import com.example.data.model.GenderOption
import com.example.data.model.ReminderItem
import com.example.data.model.ReminderRepeat
import com.example.data.model.ReminderType
import com.example.data.model.RiskLevel
import com.example.data.model.ScreeningInput
import com.example.data.model.SymptomsInput
import com.example.data.model.ThemeMode
import com.example.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ScreeningLogicTest {

    @Test
    fun parsePredictFieldsHandlesVeriCoughLowRiskPayload() {
        val result = VeriCoughApiRepository.parsePredictFields(
            rawLabel = "Low Risk",
            rawScore = 0.1183,
            apiRecommendation = "المستوى الأخضر: النتيجة مطمئنة حالياً؛ ارتَح واشرب سوائل دافئة.",
            audioPath = "/tmp/cough.wav",
            durationSeconds = 6.0f,
            qualityStatus = AudioQualityStatus.GOOD,
            symptoms = SymptomsInput(coughOverTwoWeeks = false)
        )

        assertEquals(RiskLevel.LOW, result.riskLevel)
        assertEquals(12, result.probabilityScore)
        assertFalse(result.isPlaceholderAi)
        assertTrue(result.recommendationAr.contains("المستوى الأخضر"))
    }

    @Test
    fun parsePredictFieldsHandlesHighRiskPayload() {
        val result = VeriCoughApiRepository.parsePredictFields(
            rawLabel = "High Risk",
            rawScore = 0.842,
            apiRecommendation = "يرجى مراجعة طبيب الصدرية.",
            audioPath = "/tmp/cough.wav",
            durationSeconds = 7.5f,
            qualityStatus = AudioQualityStatus.GOOD,
            symptoms = SymptomsInput(coughOverTwoWeeks = true, fever = true)
        )

        assertEquals(RiskLevel.HIGH, result.riskLevel)
        assertEquals(84, result.probabilityScore)
        assertFalse(result.isPlaceholderAi)
        assertTrue(result.explanationAr.contains("أسبوعين"))
    }

    @Test
    fun roomEntityRoundTripPreservesClinicalFields() {
        val original = VeriCoughApiRepository.parsePredictFields(
            rawLabel = "Moderate Risk",
            rawScore = 0.48,
            apiRecommendation = "متابعة طبية",
            audioPath = "/tmp/cough.wav",
            durationSeconds = 5.4f,
            qualityStatus = AudioQualityStatus.GOOD,
            symptoms = SymptomsInput(
                coughOverTwoWeeks = true,
                fever = false,
                nightSweats = true,
                weightLoss = false,
                tbContact = false,
                ageText = "34",
                gender = GenderOption.MALE
            )
        )

        val entity = ScanRecordEntity.fromDomain(original)
        val restored = entity.toDomain()

        assertEquals(RiskLevel.MODERATE, restored.riskLevel)
        assertEquals(48, restored.probabilityScore)
        assertEquals("34", restored.symptoms.ageText)
        assertEquals(GenderOption.MALE, restored.symptoms.gender)
        assertTrue(restored.symptoms.coughOverTwoWeeks)
        assertTrue(restored.symptoms.nightSweats)
    }

    @Test
    fun simulatedRepositoryGeneratesTemporaryScoreAndReport() {
        val lowInput = ScreeningInput(
            audioMetrics = null,
            symptoms = SymptomsInput()
        )
        val lowResult = SimulatedAiRepository.buildSimulatedResult(lowInput, nowMillis = 1_700_000_000_000L)
        assertTrue(lowResult.isPlaceholderAi)
        assertEquals(RiskLevel.LOW, lowResult.riskLevel)
        assertTrue(lowResult.probabilityScore in 9..31)
        assertTrue(lowResult.explanationAr.contains("SIM-"))

        val highInput = ScreeningInput(
            audioMetrics = null,
            symptoms = SymptomsInput(
                coughOverTwoWeeks = true,
                fever = true,
                nightSweats = true,
                tbContact = true,
                ageText = "42",
                gender = GenderOption.MALE
            )
        )
        val highResult = SimulatedAiRepository.buildSimulatedResult(highInput, nowMillis = 1_700_000_003_000L)
        assertTrue(highResult.isPlaceholderAi)
        assertEquals(RiskLevel.HIGH, highResult.riskLevel)
        assertTrue(highResult.probabilityScore >= 60)
        assertTrue(highResult.explanationAr.contains("42"))
        assertTrue(highResult.recommendationAr.contains("%"))
    }

    @Test
    fun themeModeFromKeyParsesValuesWithAutoFallback() {
        assertEquals(ThemeMode.AUTO, ThemeMode.fromKey("AUTO"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("DARK"))
        assertEquals(ThemeMode.AUTO, ThemeMode.fromKey(null))
        assertEquals(ThemeMode.AUTO, ThemeMode.fromKey("UNKNOWN_MODE"))
    }

    @Test
    fun reminderEntityRoundTripPreservesFields() {
        val original = ReminderItem(
            id = 42L,
            title = "جرعة الدواء الصباحية",
            notes = "بعد الإفطار",
            type = ReminderType.MEDICATION,
            repeatInterval = ReminderRepeat.DAILY,
            hourOfDay = 9,
            minute = 30,
            nextTriggerAtMillis = 1_750_000_000_000L,
            isEnabled = true,
            createdAtMillis = 1_749_990_000_000L
        )

        val restored = ReminderEntity.fromDomain(original).toDomain()

        assertEquals(42L, restored.id)
        assertEquals("جرعة الدواء الصباحية", restored.title)
        assertEquals("بعد الإفطار", restored.notes)
        assertEquals(ReminderType.MEDICATION, restored.type)
        assertEquals(ReminderRepeat.DAILY, restored.repeatInterval)
        assertEquals(9, restored.hourOfDay)
        assertEquals(30, restored.minute)
        assertEquals(1_750_000_000_000L, restored.nextTriggerAtMillis)
        assertTrue(restored.isEnabled)
        assertEquals(1_749_990_000_000L, restored.createdAtMillis)
    }

    @Test
    fun reminderSchedulerComputesInitialAndRecurringTriggers() {
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 10, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMillis = baseCal.timeInMillis

        // Future time on same day stays on same day
        val sameDayTrigger = ReminderScheduler.computeInitialTriggerMillis(
            hourOfDay = 18,
            minute = 15,
            daysOffset = 0,
            nowMillis = nowMillis
        )
        val sameDayCal = Calendar.getInstance().apply { timeInMillis = sameDayTrigger }
        assertEquals(10, sameDayCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(18, sameDayCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(15, sameDayCal.get(Calendar.MINUTE))

        // Past time today rolls over to next day
        val nextDayTrigger = ReminderScheduler.computeInitialTriggerMillis(
            hourOfDay = 9,
            minute = 0,
            daysOffset = 0,
            nowMillis = nowMillis
        )
        val nextDayCal = Calendar.getInstance().apply { timeInMillis = nextDayTrigger }
        assertEquals(11, nextDayCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, nextDayCal.get(Calendar.HOUR_OF_DAY))

        // Recurring calculations
        assertNull(
            ReminderScheduler.computeNextRecurringTrigger(
                currentTriggerMillis = nowMillis,
                repeat = ReminderRepeat.ONCE,
                nowMillis = nowMillis
            )
        )

        val dailyNext = ReminderScheduler.computeNextRecurringTrigger(
            currentTriggerMillis = nowMillis,
            repeat = ReminderRepeat.DAILY,
            nowMillis = nowMillis + 1_000L
        )
        assertEquals(nowMillis + 24L * 60L * 60L * 1000L, dailyNext)

        val threeDaysNext = ReminderScheduler.computeNextRecurringTrigger(
            currentTriggerMillis = nowMillis,
            repeat = ReminderRepeat.EVERY_3_DAYS,
            nowMillis = nowMillis + 1_000L
        )
        assertEquals(nowMillis + 3L * 24L * 60L * 60L * 1000L, threeDaysNext)

        val weeklyNext = ReminderScheduler.computeNextRecurringTrigger(
            currentTriggerMillis = nowMillis,
            repeat = ReminderRepeat.WEEKLY,
            nowMillis = nowMillis + 1_000L
        )
        assertEquals(nowMillis + 7L * 24L * 60L * 60L * 1000L, weeklyNext)
    }

    @Test
    fun chestCentersCatalogFiltersAndBuildsQueriesProperly() {
        assertTrue(ChestCentersCatalog.emergencyContacts.any { it.number == "123" && it.isUrgent })
        assertTrue(ChestCentersCatalog.emergencyContacts.any { it.number == "105" })

        val allCenters = ChestCentersCatalog.filterCenters(CenterRegion.ALL, "")
        assertTrue(allCenters.size >= 6)

        val gizaCenters = ChestCentersCatalog.filterCenters(CenterRegion.GIZA, "")
        assertTrue(gizaCenters.isNotEmpty())
        assertTrue(gizaCenters.all { it.region == CenterRegion.GIZA })

        val queryMatched = ChestCentersCatalog.filterCenters(CenterRegion.ALL, "العباسية")
        assertEquals(1, queryMatched.size)
        assertEquals("abbassia_chest", queryMatched.first().id)

        val arQuery = ChestCentersCatalog.buildMapsSearchQuery("طنطا", isArabic = true)
        assertTrue(arQuery.contains("طنطا"))
        val enQuery = ChestCentersCatalog.buildMapsSearchQuery("", isArabic = false)
        assertTrue(enQuery.contains("chest hospital"))
    }
}
