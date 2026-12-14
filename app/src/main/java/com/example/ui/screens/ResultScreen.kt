package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GenderOption
import com.example.data.model.ReminderType
import com.example.data.model.RiskLevel
import com.example.data.model.ScreeningResult
import com.example.ui.components.FixedMedicalNoticeCard
import com.example.ui.components.PlaceholderAiNoticeBanner
import com.example.ui.components.RiskBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TbScanColors

@Composable
fun ResultScreen(
    strings: AppStrings,
    result: ScreeningResult?,
    onBack: () -> Unit,
    onNewScan: () -> Unit,
    onOpenDoctorConsult: (ScreeningResult) -> Unit,
    onScheduleFollowUp: (ReminderType) -> Unit,
    onOpenChestCenters: () -> Unit
) {
    val colors = TbScanColors.current
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("result_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp)
        ) {
            // Top AppBar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("result_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.backHomeButton,
                        tint = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = strings.resultTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary
                )
            }

            if (result == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Button(onClick = onNewScan) {
                        Text(strings.newScanButton)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (result.isPlaceholderAi) {
                        PlaceholderAiNoticeBanner(text = strings.aiPlaceholderNotice)
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = colors.secondarySoft,
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = strings.liveModelBadge,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    val (accentBg, accentFg) = when (result.riskLevel) {
                        RiskLevel.LOW -> colors.statusLowBg to colors.statusLowText
                        RiskLevel.MODERATE -> colors.statusMediumBg to colors.statusMediumText
                        RiskLevel.HIGH -> colors.statusHighBg to colors.statusHighText
                    }

                    // Probability Classification Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RiskBadge(riskLevel = result.riskLevel, strings = strings)
                                Text(
                                    text = formatTimestamp(result.timestampMillis, strings.isArabic),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = accentBg
                                ) {
                                    Text(
                                        text = "${result.probabilityScore}%",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = accentFg,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = strings.probabilityLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (result.coughRecorded) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = colors.secondarySoft
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Mic,
                                                        contentDescription = null,
                                                        tint = colors.primary,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = strings.audioIncludedTag,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.primary
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = colors.surfaceElevated
                                        ) {
                                            Text(
                                                text = "${strings.symptomsCountTag}: ${result.symptoms.activeCount}/5",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Structured Preliminary Screening Report Card
                    StructuredScreeningReportCard(strings = strings, result = result)

                    // Simplified Explanation Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = strings.explanationTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (strings.isArabic) result.explanationAr else result.explanationEn,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary
                            )
                        }
                    }

                    // Next-Step Recommendation Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.secondarySoft.copy(alpha = if (colors.isDark) 0.9f else 0.55f),
                        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MedicalServices,
                                    contentDescription = null,
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.recommendationTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (strings.isArabic) result.recommendationAr else result.recommendationEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }

                    // Contextual Follow-up Reminder Shortcut
                    OutlinedButton(
                        onClick = {
                            val recommendedType = if (result.riskLevel == RiskLevel.HIGH) {
                                ReminderType.DOCTOR_VISIT
                            } else {
                                ReminderType.COUGH_RESCREEN
                            }
                            onScheduleFollowUp(recommendedType)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("result_schedule_reminder_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.statusLowText.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.statusLowBg.copy(alpha = if (colors.isDark) 0.6f else 0.45f),
                            contentColor = colors.statusLowText
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AlarmAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.reminderScheduleFromResult,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenChestCenters,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("result_chest_centers_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.statusHighText.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.statusHighBg.copy(alpha = if (colors.isDark) 0.55f else 0.45f),
                            contentColor = colors.statusHighText
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalHospital,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.chestCentersResultButton,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    FixedMedicalNoticeCard(text = strings.fixedMedicalNotice)

                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Bottom Actions: Doctor Consultation, Share Summary & New Scan
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onOpenDoctorConsult(result) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("result_doctor_consult_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.secondarySoft,
                            contentColor = colors.primary
                        ),
                        border = BorderStroke(1.dp, colors.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MedicalServices,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.doctorConsultAction,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val summary = buildShareText(strings, result)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, strings.resultTitle)
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, strings.shareSummaryButton)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_summary_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, colors.primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.surface,
                            contentColor = colors.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.shareSummaryButton,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                        )
                    }

                    Button(
                        onClick = onNewScan,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("new_scan_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.newScanButton,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StructuredScreeningReportCard(
    strings: AppStrings,
    result: ScreeningResult
) {
    val colors = TbScanColors.current
    val reportCode = rememberReportCode(result)
    val sourceText = if (result.isPlaceholderAi) strings.reportSourceSim else strings.reportSourceLive
    val audioText = if (result.coughRecorded) {
        "${"%.1f".format(result.audioDurationSeconds)}s • ${result.audioQualityStatus.key}"
    } else {
        strings.reportAudioNotRecorded
    }
    val activeSymptoms = buildActiveSymptomsList(strings, result)
    val symptomsText = if (activeSymptoms.isNotEmpty()) {
        activeSymptoms.joinToString(if (strings.isArabic) "، " else ", ")
    } else {
        strings.reportNoSymptomsText
    }
    val patientInfo = buildPatientInfoSummary(strings, result)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("structured_report_card"),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.secondarySoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Assignment,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = strings.reportCardTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary
                )
            }

            HorizontalDivider(color = colors.borderSubtle)

            ReportRow(label = strings.reportRefLabel, value = reportCode)
            ReportRow(label = strings.reportSourceLabel, value = sourceText)
            ReportRow(label = strings.reportAudioLabel, value = audioText)
            ReportRow(label = strings.reportSymptomsLabel, value = symptomsText)
            if (patientInfo != null) {
                ReportRow(label = strings.reportPatientInfoLabel, value = patientInfo)
            }
        }
    }
}

@Composable
private fun ReportRow(
    label: String,
    value: String
) {
    val colors = TbScanColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary
        )
    }
}

private fun rememberReportCode(result: ScreeningResult): String {
    val prefix = if (result.isPlaceholderAi) "SIM" else "VC6"
    val suffix = (result.timestampMillis % 100000L).toString().padStart(5, '0')
    return "$prefix-$suffix"
}

private fun buildActiveSymptomsList(strings: AppStrings, result: ScreeningResult): List<String> {
    val list = mutableListOf<String>()
    if (result.symptoms.coughOverTwoWeeks) {
        list.add(if (strings.isArabic) "كحة > أسبوعين" else "Cough > 2 weeks")
    }
    if (result.symptoms.fever) {
        list.add(if (strings.isArabic) "حمى" else "Fever")
    }
    if (result.symptoms.nightSweats) {
        list.add(if (strings.isArabic) "تعرق ليلي" else "Night sweats")
    }
    if (result.symptoms.weightLoss) {
        list.add(if (strings.isArabic) "فقدان وزن أو شهية" else "Weight/appetite loss")
    }
    if (result.symptoms.tbContact) {
        list.add(if (strings.isArabic) "مخالطة حالة سل" else "TB contact")
    }
    return list
}

private fun buildPatientInfoSummary(strings: AppStrings, result: ScreeningResult): String? {
    val parts = mutableListOf<String>()
    result.symptoms.parsedAge?.let { age ->
        parts.add(if (strings.isArabic) "العمر: $age" else "Age: $age")
    }
    if (result.symptoms.gender != GenderOption.UNSPECIFIED) {
        val g = when (result.symptoms.gender) {
            GenderOption.MALE -> strings.genderMale
            GenderOption.FEMALE -> strings.genderFemale
            GenderOption.UNSPECIFIED -> strings.genderUnspecified
        }
        parts.add("${strings.genderHint}: $g")
    }
    return if (parts.isEmpty()) null else parts.joinToString(" • ")
}

private fun buildShareText(strings: AppStrings, result: ScreeningResult): String {
    val riskText = when (result.riskLevel) {
        RiskLevel.LOW -> strings.riskLowLabel
        RiskLevel.MODERATE -> strings.riskModerateLabel
        RiskLevel.HIGH -> strings.riskHighLabel
    }
    val reportCode = rememberReportCode(result)
    val sourceText = if (result.isPlaceholderAi) strings.reportSourceSim else strings.reportSourceLive
    val activeSymptoms = buildActiveSymptomsList(strings, result)
    val symptomsText = if (activeSymptoms.isNotEmpty()) {
        activeSymptoms.joinToString(if (strings.isArabic) "، " else ", ")
    } else {
        strings.reportNoSymptomsText
    }
    val explanation = if (strings.isArabic) result.explanationAr else result.explanationEn
    val recommendation = if (strings.isArabic) result.recommendationAr else result.recommendationEn
    return buildString {
        appendLine("${strings.appName} — ${strings.reportCardTitle} ($reportCode)")
        appendLine(formatTimestamp(result.timestampMillis, strings.isArabic))
        appendLine("${strings.reportSourceLabel}: $sourceText")
        appendLine("${strings.probabilityLabel}: ${result.probabilityScore}% ($riskText)")
        appendLine("${strings.reportSymptomsLabel}: $symptomsText")
        appendLine()
        appendLine("${strings.explanationTitle}:")
        appendLine(explanation)
        appendLine()
        appendLine("${strings.recommendationTitle}:")
        appendLine(recommendation)
        appendLine()
        appendLine(strings.fixedMedicalNotice)
    }
}
