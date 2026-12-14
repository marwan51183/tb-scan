package com.example.data.ai

import android.util.Log
import com.example.data.model.AudioQualityStatus
import com.example.data.model.GenderOption
import com.example.data.model.RiskLevel
import com.example.data.model.ScreeningInput
import com.example.data.model.ScreeningResult
import com.example.data.model.SymptomsInput
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private const val TAG = "VeriCoughAiRepo"

data class ApiHealthResult(
    val isOnline: Boolean,
    val modelName: String,
    val errorMessage: String? = null
)

interface AiRepository {
    suspend fun analyzeScreening(
        input: ScreeningInput,
        baseUrl: String,
        onStepProgress: (stepIndex: Int) -> Unit
    ): ScreeningResult

    suspend fun checkHealth(baseUrl: String): ApiHealthResult
}

/**
 * Live integration with VeriCough V6 FastAPI endpoint:
 * - GET / -> {"status":"online","model":"VeriCough V6"}
 * - POST /predict (multipart/form-data: audio file + symptoms JSON string)
 *   -> {"prediction_label": "...", "probability_score": 0.1183, "recommendation": "..."}
 */
class VeriCoughApiRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()
) : AiRepository {

    override suspend fun checkHealth(baseUrl: String): ApiHealthResult = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        try {
            val request = Request.Builder()
                .url("$cleanUrl/")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext ApiHealthResult(
                        isOnline = false,
                        modelName = "",
                        errorMessage = "HTTP ${response.code}: ${response.message}"
                    )
                }
                val json = JSONObject(bodyStr)
                val status = json.optString("status", "")
                val model = json.optString("model", "VeriCough V6")
                ApiHealthResult(
                    isOnline = status.equals("online", ignoreCase = true) || response.isSuccessful,
                    modelName = model
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Health check failed", e)
            ApiHealthResult(
                isOnline = false,
                modelName = "",
                errorMessage = e.localizedMessage ?: "Connection failed"
            )
        }
    }

    override suspend fun analyzeScreening(
        input: ScreeningInput,
        baseUrl: String,
        onStepProgress: (stepIndex: Int) -> Unit
    ): ScreeningResult {
        val audio = input.audioMetrics
        val audioPath = audio?.filePath
            ?: throw IllegalStateException("Cough audio recording is required for VeriCough V6 analysis.")
        val audioFile = File(audioPath)
        if (!audioFile.exists() || audioFile.length() <= 44L) {
            throw IllegalStateException("Recorded cough audio file is missing or empty.")
        }

        val symptoms = input.symptoms
        val cleanUrl = baseUrl.trim().trimEnd('/')

        // Step 0: Local audio clarity & file preparation
        onStepProgress(0)
        delay(350L)

        // Step 1: Sending audio & clinical symptoms to VeriCough V6 model
        onStepProgress(1)

        val symptomsJson = buildSymptomsJson(symptoms)
        val responseJson = withTimeout(45_000L) {
            withContext(Dispatchers.IO) {
                val multipartBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart(
                        name = "audio",
                        filename = audioFile.name,
                        body = audioFile.asRequestBody("audio/wav".toMediaType())
                    )
                    .addFormDataPart("symptoms", symptomsJson)
                    .build()

                val request = Request.Builder()
                    .url("$cleanUrl/predict")
                    .post(multipartBody)
                    .build()

                client.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        Log.e(TAG, "VeriCough /predict failed (${response.code}): $rawBody")
                        throw IOException("API Error (${response.code}): ${rawBody.ifBlank { response.message }}")
                    }
                    if (rawBody.isBlank()) {
                        throw IOException("Empty response received from VeriCough API.")
                    }
                    JSONObject(rawBody)
                }
            }
        }

        // Step 2: Combining clinical symptom summary & formatting result
        onStepProgress(2)
        delay(350L)

        return parsePredictResponse(
            json = responseJson,
            audioPath = audioPath,
            durationSeconds = audio.durationSeconds,
            qualityStatus = audio.qualityStatus,
            symptoms = symptoms
        )
    }

    companion object {
        fun buildSymptomsJson(symptoms: SymptomsInput): String {
            return JSONObject().apply {
                put("cough_over_two_weeks", symptoms.coughOverTwoWeeks)
                put("fever", symptoms.fever)
                put("night_sweats", symptoms.nightSweats)
                put("weight_loss", symptoms.weightLoss)
                put("tb_contact", symptoms.tbContact)
                symptoms.parsedAge?.let { put("age", it) }
                if (symptoms.gender != GenderOption.UNSPECIFIED) {
                    put("gender", symptoms.gender.key.lowercase())
                }
            }.toString()
        }

        fun parsePredictResponse(
            json: JSONObject,
            audioPath: String,
            durationSeconds: Float,
            qualityStatus: AudioQualityStatus,
            symptoms: SymptomsInput
        ): ScreeningResult {
            return parsePredictFields(
                rawLabel = json.optString("prediction_label", "Low Risk"),
                rawScore = json.optDouble("probability_score", 0.0),
                apiRecommendation = json.optString("recommendation", "").trim(),
                audioPath = audioPath,
                durationSeconds = durationSeconds,
                qualityStatus = qualityStatus,
                symptoms = symptoms
            )
        }

        fun parsePredictFields(
            rawLabel: String,
            rawScore: Double,
            apiRecommendation: String,
            audioPath: String,
            durationSeconds: Float,
            qualityStatus: AudioQualityStatus,
            symptoms: SymptomsInput
        ): ScreeningResult {
            val normalizedPercent = if (rawScore <= 1.0) {
                (rawScore * 100.0).roundToInt()
            } else {
                rawScore.roundToInt()
            }.coerceIn(0, 100)

            val riskLevel = mapPredictionLabel(rawLabel, normalizedPercent)
            val cleanRec = apiRecommendation.trim()

            val recAr = cleanRec.ifBlank {
                when (riskLevel) {
                    RiskLevel.LOW -> "النتيجة مطمئنة حالياً؛ استمر في متابعة حالتك وراجع الطبيب إذا استمرت الأعراض."
                    RiskLevel.MODERATE -> "يُوصى باستشارة طبيب أمراض صدرية لتقييم الأعراض وإجراء الفحوصات اللازمة."
                    RiskLevel.HIGH -> "يُنصح بمراجعة طبيب أمراض صدرية أو مركز صحي معتمد في أقرب وقت."
                }
            }

            val recEn = when {
                cleanRec.isNotBlank() && cleanRec.none { it in '\u0600'..'\u06FF' } -> cleanRec
                riskLevel == RiskLevel.LOW -> "Preliminary model output is reassuring. Continue monitoring symptoms and consult a physician if a cough persists."
                riskLevel == RiskLevel.MODERATE -> "Model indicators suggest moderate follow-up. Please consult a physician for clinical evaluation."
                else -> "Elevated screening probability detected by VeriCough V6. Please visit a pulmonologist or certified respiratory clinic promptly."
            } + if (cleanRec.isNotBlank() && cleanRec.any { it in '\u0600'..'\u06FF' }) {
                "\n($cleanRec)"
            } else {
                ""
            }

            val expAr = buildArabicExplanation(rawLabel, normalizedPercent, durationSeconds, qualityStatus, symptoms)
            val expEn = buildEnglishExplanation(rawLabel, normalizedPercent, durationSeconds, qualityStatus, symptoms)

            return ScreeningResult(
                timestampMillis = System.currentTimeMillis(),
                coughRecorded = true,
                audioFilePath = audioPath,
                audioDurationSeconds = durationSeconds,
                audioQualityStatus = qualityStatus,
                symptoms = symptoms,
                riskLevel = riskLevel,
                probabilityScore = normalizedPercent,
                explanationAr = expAr,
                explanationEn = expEn,
                recommendationAr = recAr,
                recommendationEn = recEn,
                isPlaceholderAi = false
            )
        }

        private fun mapPredictionLabel(label: String, percent: Int): RiskLevel {
            val lower = label.lowercase()
            return when {
                "high" in lower || "positive" in lower || "مرتفع" in lower -> RiskLevel.HIGH
                "moderate" in lower || "medium" in lower || "متوسط" in lower -> RiskLevel.MODERATE
                "low" in lower || "negative" in lower || "منخفض" in lower -> RiskLevel.LOW
                percent >= 60 -> RiskLevel.HIGH
                percent >= 32 -> RiskLevel.MODERATE
                else -> RiskLevel.LOW
            }
        }

        private fun buildArabicExplanation(
            rawLabel: String,
            percent: Int,
            durationSeconds: Float,
            qualityStatus: AudioQualityStatus,
            symptoms: SymptomsInput
        ): String {
            val parts = mutableListOf<String>()
            parts.add("تصنيف موديل VeriCough V6: $rawLabel (نسبة التقدير: $percent%) بناءً على تحليل تسجيل كحة مدته ${"%.1f".format(durationSeconds)} ثانية.")
            if (qualityStatus != AudioQualityStatus.GOOD && qualityStatus != AudioQualityStatus.NONE) {
                parts.add("ملاحظة جودة الصوت: يُفضّل التسجيل لمدة 5 إلى 10 ثوانٍ في مكان هادئ للحصول على أدق قراءة ممكنة.")
            }
            val activeSymptoms = mutableListOf<String>()
            if (symptoms.coughOverTwoWeeks) activeSymptoms.add("كحة مستمرة لأكثر من أسبوعين")
            if (symptoms.fever) activeSymptoms.add("حمى أو ارتفاع الحرارة")
            if (symptoms.nightSweats) activeSymptoms.add("تعرق ليلي غزير")
            if (symptoms.weightLoss) activeSymptoms.add("فقدان غير مبرر للوزن أو الشهية")
            if (symptoms.tbContact) activeSymptoms.add("مخالطة حالة سل")
            if (activeSymptoms.isNotEmpty()) {
                parts.add("الأعراض المُرسلة مع الفحص: ${activeSymptoms.joinToString("، ")}.")
            } else {
                parts.add("لم يتم تحديد أعراض سريرية إضافية في الاستبيان.")
            }
            return parts.joinToString("\n\n")
        }

        private fun buildEnglishExplanation(
            rawLabel: String,
            percent: Int,
            durationSeconds: Float,
            qualityStatus: AudioQualityStatus,
            symptoms: SymptomsInput
        ): String {
            val parts = mutableListOf<String>()
            parts.add("VeriCough V6 classification: $rawLabel ($percent% probability) from a ${"%.1f".format(durationSeconds)}s cough audio sample.")
            if (qualityStatus != AudioQualityStatus.GOOD && qualityStatus != AudioQualityStatus.NONE) {
                parts.add("Audio quality note: recording 5–10 seconds in a quiet room improves acoustic clarity.")
            }
            val activeSymptoms = mutableListOf<String>()
            if (symptoms.coughOverTwoWeeks) activeSymptoms.add("persistent cough > 2 weeks")
            if (symptoms.fever) activeSymptoms.add("fever")
            if (symptoms.nightSweats) activeSymptoms.add("night sweats")
            if (symptoms.weightLoss) activeSymptoms.add("unexplained weight/appetite loss")
            if (symptoms.tbContact) activeSymptoms.add("TB contact")
            if (activeSymptoms.isNotEmpty()) {
                parts.add("Clinical symptoms submitted: ${activeSymptoms.joinToString(", ")}.")
            } else {
                parts.add("No additional clinical symptoms were selected in the questionnaire.")
            }
            return parts.joinToString("\n\n")
        }
    }
}

/**
 * Temporary Simulation Engine:
 * Generates a realistic simulated disease probability percentage and structured clinical report
 * until the live AI backend is connected.
 */
class SimulatedAiRepository : AiRepository {

    override suspend fun checkHealth(baseUrl: String): ApiHealthResult {
        delay(250L)
        return ApiHealthResult(
            isOnline = true,
            modelName = "Temporary Simulation Engine"
        )
    }

    override suspend fun analyzeScreening(
        input: ScreeningInput,
        baseUrl: String,
        onStepProgress: (stepIndex: Int) -> Unit
    ): ScreeningResult {
        onStepProgress(0)
        delay(550L)
        onStepProgress(1)
        delay(650L)
        onStepProgress(2)
        delay(500L)

        return buildSimulatedResult(input)
    }

    companion object {
        fun buildSimulatedResult(
            input: ScreeningInput,
            nowMillis: Long = System.currentTimeMillis()
        ): ScreeningResult {
            val symptoms = input.symptoms
            val audio = input.audioMetrics
            val hasAudio = audio != null && !audio.filePath.isNullOrBlank()

            // Weighted simulated score based on entered clinical indicators + subtle variance
            var score = 12
            if (symptoms.coughOverTwoWeeks) score += 24
            if (symptoms.fever) score += 15
            if (symptoms.nightSweats) score += 16
            if (symptoms.weightLoss) score += 15
            if (symptoms.tbContact) score += 20

            if (hasAudio && audio != null) {
                if (audio.rmsDb > -28.0) score += 4
                if (audio.durationSeconds >= 5f) score += 2
            }

            // Small deterministic jitter (0..5%) so repeated demo tests feel natural without wild swings
            val jitter = ((nowMillis / 1000L) % 6L).toInt()
            val finalPercent = (score + jitter).coerceIn(9, 91)

            val riskLevel = when {
                finalPercent >= 60 -> RiskLevel.HIGH
                finalPercent >= 32 -> RiskLevel.MODERATE
                else -> RiskLevel.LOW
            }

            val recAr = when (riskLevel) {
                RiskLevel.LOW -> "التوصية التجريبية: المؤشرات الأولية ضمن النطاق المنخفض ($finalPercent%). استمر في مراقبة حالتك، واشرب سوائل دافئة، واستشر طبيباً إذا استمرت الكحة أكثر من أسبوعين."
                RiskLevel.MODERATE -> "التوصية التجريبية: نسبة الاشتباه المبدئي متوسطة ($finalPercent%). يُنصح بمراجعة طبيب أمراض صدرية لتقييم الأعراض وإجراء الفحص السريري."
                RiskLevel.HIGH -> "التوصية التجريبية: نسبة الاشتباه المبدئي مرتفعة ($finalPercent%). يُوصى بالتوجه قريباً لطبيب أمراض صدرية أو مركز فحص معتمد لإجراء أشعة الصدر وفحص البلغم."
            }

            val recEn = when (riskLevel) {
                RiskLevel.LOW -> "Simulated Recommendation: Preliminary indicators are in the low range ($finalPercent%). Continue monitoring your symptoms and consult a physician if coughing persists past two weeks."
                RiskLevel.MODERATE -> "Simulated Recommendation: Moderate preliminary risk score ($finalPercent%). Scheduling a clinical evaluation with a pulmonologist is recommended."
                RiskLevel.HIGH -> "Simulated Recommendation: Elevated preliminary risk score ($finalPercent%). Prompt clinical evaluation, chest imaging, and sputum testing are advised."
            }

            val expAr = buildSimulatedReportAr(input, finalPercent, riskLevel, nowMillis)
            val expEn = buildSimulatedReportEn(input, finalPercent, riskLevel, nowMillis)

            return ScreeningResult(
                timestampMillis = nowMillis,
                coughRecorded = hasAudio,
                audioFilePath = audio?.filePath,
                audioDurationSeconds = audio?.durationSeconds ?: 0f,
                audioQualityStatus = audio?.qualityStatus ?: AudioQualityStatus.NONE,
                symptoms = symptoms,
                riskLevel = riskLevel,
                probabilityScore = finalPercent,
                explanationAr = expAr,
                explanationEn = expEn,
                recommendationAr = recAr,
                recommendationEn = recEn,
                isPlaceholderAi = true
            )
        }

        private fun buildSimulatedReportAr(
            input: ScreeningInput,
            percent: Int,
            riskLevel: RiskLevel,
            timestampMillis: Long
        ): String {
            val reportCode = "SIM-${(timestampMillis % 100000L).toString().padStart(5, '0')}"
            val riskText = when (riskLevel) {
                RiskLevel.LOW -> "منخفض"
                RiskLevel.MODERATE -> "متوسط"
                RiskLevel.HIGH -> "مرتفع"
            }
            val audioSummary = if (input.audioMetrics != null && !input.audioMetrics.filePath.isNullOrBlank()) {
                "تم تسجيل عينة صوت كحة (${"%.1f".format(input.audioMetrics.durationSeconds)} ثانية — جودة: ${input.audioMetrics.qualityStatus.key})."
            } else {
                "تم إنشاء التقرير عبر وضع المحاكاة المؤقت بدون عينة صوتية مسجلة."
            }

            val activeSymptoms = mutableListOf<String>()
            if (input.symptoms.coughOverTwoWeeks) activeSymptoms.add("كحة مستمرة > أسبوعين")
            if (input.symptoms.fever) activeSymptoms.add("حمى / ارتفاع حرارة")
            if (input.symptoms.nightSweats) activeSymptoms.add("تعرق ليلي")
            if (input.symptoms.weightLoss) activeSymptoms.add("فقدان وزن أو شهية")
            if (input.symptoms.tbContact) activeSymptoms.add("مخالطة حالة سل")

            val symptomsLine = if (activeSymptoms.isNotEmpty()) {
                "الأعراض المسجلة (${activeSymptoms.size}/5): ${activeSymptoms.joinToString("، ")}."
            } else {
                "الأعراض المسجلة: لا توجد أعراض سريرية محددة في الاستبيان."
            }

            val demoParts = mutableListOf<String>()
            input.symptoms.parsedAge?.let { demoParts.add("العمر: $it سنة") }
            if (input.symptoms.gender != GenderOption.UNSPECIFIED) {
                val g = if (input.symptoms.gender == GenderOption.MALE) "ذكر" else "أنثى"
                demoParts.add("الجنس: $g")
            }

            return buildString {
                appendLine("تقرير فحص مبدئي تجريبي ($reportCode)")
                appendLine("• النسبة التقديرية الوهمية: $percent% (مستوى الاشتباه: $riskText)")
                appendLine("• تقييم العينة الصوتية: $audioSummary")
                appendLine("• $symptomsLine")
                if (demoParts.isNotEmpty()) {
                    appendLine("• بيانات المريض: ${demoParts.joinToString(" • ")}")
                }
                append("• حالة المحرك: وضع محاكاة مؤقت لحين ربط نموذج الذكاء الاصطناعي الفعلي.")
            }
        }

        private fun buildSimulatedReportEn(
            input: ScreeningInput,
            percent: Int,
            riskLevel: RiskLevel,
            timestampMillis: Long
        ): String {
            val reportCode = "SIM-${(timestampMillis % 100000L).toString().padStart(5, '0')}"
            val riskText = when (riskLevel) {
                RiskLevel.LOW -> "Low"
                RiskLevel.MODERATE -> "Moderate"
                RiskLevel.HIGH -> "High"
            }
            val audioSummary = if (input.audioMetrics != null && !input.audioMetrics.filePath.isNullOrBlank()) {
                "Cough audio sample captured (${"%.1f".format(input.audioMetrics.durationSeconds)}s, quality: ${input.audioMetrics.qualityStatus.key})."
            } else {
                "Generated in temporary simulation mode without a recorded audio sample."
            }

            val activeSymptoms = mutableListOf<String>()
            if (input.symptoms.coughOverTwoWeeks) activeSymptoms.add("cough > 2 weeks")
            if (input.symptoms.fever) activeSymptoms.add("fever")
            if (input.symptoms.nightSweats) activeSymptoms.add("night sweats")
            if (input.symptoms.weightLoss) activeSymptoms.add("weight/appetite loss")
            if (input.symptoms.tbContact) activeSymptoms.add("TB contact")

            val symptomsLine = if (activeSymptoms.isNotEmpty()) {
                "Reported symptoms (${activeSymptoms.size}/5): ${activeSymptoms.joinToString(", ")}."
            } else {
                "Reported symptoms: No clinical symptoms selected."
            }

            val demoParts = mutableListOf<String>()
            input.symptoms.parsedAge?.let { demoParts.add("Age: $it") }
            if (input.symptoms.gender != GenderOption.UNSPECIFIED) {
                demoParts.add("Gender: ${input.symptoms.gender.key.lowercase()}")
            }

            return buildString {
                appendLine("Simulated Preliminary Report ($reportCode)")
                appendLine("• Simulated Probability Score: $percent% (Risk Level: $riskText)")
                appendLine("• Acoustic Sample: $audioSummary")
                appendLine("• $symptomsLine")
                if (demoParts.isNotEmpty()) {
                    appendLine("• Patient Info: ${demoParts.joinToString(" • ")}")
                }
                append("• Engine Status: Temporary simulation active until live AI backend is connected.")
            }
        }
    }
}

