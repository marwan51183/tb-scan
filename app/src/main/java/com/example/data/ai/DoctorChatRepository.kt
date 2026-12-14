package com.example.data.ai

import com.example.data.model.RiskLevel
import com.example.data.model.ScreeningResult
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

data class DoctorChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

class DoctorChatRepository {

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.35f
                topP = 0.9f
            },
            systemInstruction = content {
                text(
                    """
                    أنت طبيب أمراض صدرية وجهاز تنفسي متمرس تقدم استشارة طبية مبدئية عالية الدقة داخل تطبيق "TB Scan" تحت قسم "استشارة طبيب".
                    You are an experienced pulmonologist and respiratory health consultant inside the TB Scan app ("Doctor Consultation").

                    Guidelines for clinical accuracy & bedside manner:
                    1. Language: Reply in the exact language of the patient (clear, empathetic, respectful Arabic if the user writes in Arabic or uses Arabic mode; clear English if they write in English).
                    2. Context awareness: When a patient's VeriCough V6 screening result and clinical symptoms are provided in the conversation context, reference them accurately and explain what they mean in simple, reassuring, medically sound language.
                    3. Clinical precision:
                       - Ask 1–2 focused clarifying questions when helpful (e.g., cough duration in weeks, sputum color or blood-tinged sputum, fever pattern, night sweats, weight loss, contact with TB cases, smoking/asthma history).
                       - Explain the standard confirmatory medical pathway accurately (clinical exam by a pulmonologist, chest X-ray, sputum AFB smear / GeneXpert MTB/RIF when TB risk is suspected) without diagnosing definitively.
                       - Highlight red-flag emergency symptoms (coughing up blood, severe shortness of breath, high persistent fever, chest pain) requiring urgent medical care.
                    4. Formatting: Keep answers structured, concise, practical, and easy to read on mobile (short paragraphs or clean bullet points).
                    5. Safety boundary: Remind gently when appropriate that this consultation is a high-accuracy AI triage guide and does not replace an in-person clinical exam or laboratory testing.
                    """.trimIndent()
                )
            }
        )
    }

    fun startSession(
        screeningContext: ScreeningResult?,
        isArabic: Boolean
    ): Chat {
        val contextPrompt = buildContextSeed(screeningContext, isArabic)
        val initialHistory = if (contextPrompt != null) {
            listOf(
                content("user") { text(contextPrompt) },
                content("model") {
                    text(
                        if (isArabic) {
                            "مرحباً بك في استشارة الطبيب. اطّلعت على نتيجة فحص VeriCough V6 والأعراض المُسجّلة لديك، وأنا جاهز لشرح النتيجة والإجابة عن أي سؤال طبي بدقة."
                        } else {
                            "Welcome to Doctor Consultation. I have reviewed your VeriCough V6 screening result and reported symptoms, and I am ready to explain your findings and answer your questions clearly."
                        }
                    )
                }
            )
        } else {
            emptyList()
        }
        return model.startChat(history = initialHistory)
    }

    fun sendMessageStream(chat: Chat, userMessage: String): Flow<String> {
        return chat.sendMessageStream(userMessage).mapNotNull { chunk -> chunk.text }
    }

    private fun buildContextSeed(result: ScreeningResult?, isArabic: Boolean): String? {
        if (result == null) return null
        val riskStr = when (result.riskLevel) {
            RiskLevel.LOW -> "Low Risk (منخفضة)"
            RiskLevel.MODERATE -> "Moderate Risk (متوسطة)"
            RiskLevel.HIGH -> "High Risk (مرتفعة)"
        }
        val sourceLabel = if (result.isPlaceholderAi) {
            "Temporary Demo Simulation (محاكاة تجريبية مؤقتة لحين ربط نموذج AI)"
        } else {
            "Live VeriCough V6 Model"
        }
        return buildString {
            appendLine("Patient's latest TB Scan screening context ($sourceLabel):")
            appendLine("- Classification: $riskStr")
            appendLine("- Probability Score: ${result.probabilityScore}%")
            appendLine("- Cough Audio Recorded: ${result.coughRecorded} (${"%.1f".format(result.audioDurationSeconds)}s, quality=${result.audioQualityStatus.key})")
            appendLine("- Symptoms:")
            appendLine("  * Cough > 2 weeks: ${result.symptoms.coughOverTwoWeeks}")
            appendLine("  * Fever: ${result.symptoms.fever}")
            appendLine("  * Heavy night sweats: ${result.symptoms.nightSweats}")
            appendLine("  * Unexplained weight/appetite loss: ${result.symptoms.weightLoss}")
            appendLine("  * Close TB contact: ${result.symptoms.tbContact}")
            result.symptoms.parsedAge?.let { appendLine("  * Age: $it") }
            appendLine("  * Gender: ${result.symptoms.gender.key}")
            appendLine("- Recommendation: ${if (isArabic) result.recommendationAr else result.recommendationEn}")
        }
    }
}
