package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.AudioQualityStatus
import com.example.data.model.GenderOption
import com.example.data.model.SymptomsInput
import com.example.ui.components.LiveRecordingWaveform
import com.example.ui.components.PlaceholderAiNoticeBanner
import com.example.ui.components.formatSecondsTimer
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TbScanColors
import com.example.ui.viewmodel.RecordingUiState

@Composable
fun DataInputScreen(
    strings: AppStrings,
    recordingState: RecordingUiState,
    symptomsState: SymptomsInput,
    canStartAnalysis: Boolean,
    isSimulationMode: Boolean,
    focusSymptomsOnOpen: Boolean,
    onBack: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onTogglePlayback: () -> Unit,
    onDeleteRecording: () -> Unit,
    onUpdateSymptoms: ((SymptomsInput) -> SymptomsInput) -> Unit,
    onUpdateGender: (GenderOption) -> Unit,
    onStartAnalysis: () -> Unit
) {
    val colors = TbScanColors.current
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedExplicitly by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            permissionDeniedExplicitly = false
            onStartRecording()
        } else {
            permissionDeniedExplicitly = true
        }
    }

    var genderExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .imePadding()
            .testTag("data_input_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            // 1. Top AppBar (56dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("data_input_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.cancel,
                        tint = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = strings.dataInputTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary
                )
            }

            // Scrollable Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isSimulationMode) {
                    PlaceholderAiNoticeBanner(text = strings.simulationInputBanner)
                }

                // 2. Cough Audio Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.coughSectionTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.secondarySoft
                    ) {
                        Text(
                            text = strings.essentialBadge,
                            color = colors.primary,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (recordingState.isRecording) {
                                strings.recordingInProgress
                            } else if (recordingState.audioMetrics != null) {
                                strings.recordingCompleted
                            } else {
                                strings.coughHelperText
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        if (recordingState.isRecording) {
                            LiveRecordingWaveform(
                                bars = recordingState.waveformBars,
                                activeColor = colors.statusHighText
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // Centered 64x64 red circular record / stop button
                        Surface(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (recordingState.isRecording) {
                                        onStopRecording()
                                    } else {
                                        if (hasMicPermission) {
                                            onStartRecording()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                }
                                .testTag("record_cough_button"),
                            shape = CircleShape,
                            color = colors.statusHighText
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (recordingState.isRecording) {
                                        Icons.Filled.Stop
                                    } else {
                                        Icons.Filled.Mic
                                    },
                                    contentDescription = if (recordingState.isRecording) {
                                        strings.recordStopDesc
                                    } else {
                                        strings.recordStartDesc
                                    },
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = formatSecondsTimer(recordingState.elapsedMs),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textPrimary
                        )

                        if (permissionDeniedExplicitly && !hasMicPermission) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.statusMediumBg
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = strings.micPermissionRequired,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    ) {
                                        Text(strings.micPermissionButton)
                                    }
                                }
                            }
                        }

                        recordingState.errorMessage?.let { err ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.statusHighText,
                                textAlign = TextAlign.Center
                            )
                        }

                        // Playback, Re-record, Delete & Automatic Quality Check
                        val metrics = recordingState.audioMetrics
                        AnimatedVisibility(visible = metrics != null && !recordingState.isRecording) {
                            if (metrics != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val (qBg, qFg, qMsg) = when (metrics.qualityStatus) {
                                        AudioQualityStatus.GOOD -> Triple(colors.statusLowBg, colors.statusLowText, strings.qualityGood)
                                        AudioQualityStatus.TOO_SHORT -> Triple(colors.statusMediumBg, colors.statusMediumText, strings.qualityTooShort)
                                        AudioQualityStatus.TOO_WEAK -> Triple(colors.statusMediumBg, colors.statusMediumText, strings.qualityTooWeak)
                                        AudioQualityStatus.HIGH_NOISE -> Triple(colors.statusMediumBg, colors.statusMediumText, strings.qualityHighNoise)
                                        AudioQualityStatus.NONE -> Triple(colors.secondarySoft, colors.primary, "")
                                    }

                                    if (qMsg.isNotEmpty()) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            color = qBg
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (metrics.qualityStatus == AudioQualityStatus.GOOD) {
                                                        Icons.Filled.CheckCircle
                                                    } else {
                                                        Icons.Filled.WarningAmber
                                                    },
                                                    contentDescription = null,
                                                    tint = qFg,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = qMsg,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textPrimary
                                                )
                                            }
                                        }
                                    }

                                    if (recordingState.isPlaying) {
                                        LinearProgressIndicator(
                                            progress = { recordingState.playbackProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = colors.primary,
                                            trackColor = colors.secondarySoft
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onTogglePlayback,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("play_cough_button"),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, colors.primary)
                                        ) {
                                            Icon(
                                                imageVector = if (recordingState.isPlaying) {
                                                    Icons.Filled.Pause
                                                } else {
                                                    Icons.Filled.PlayArrow
                                                },
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (recordingState.isPlaying) strings.pauseAudio else strings.playAudio,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.primary
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                if (hasMicPermission) {
                                                    onStartRecording()
                                                } else {
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("rerecord_cough_button"),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, colors.borderSubtle)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Refresh,
                                                contentDescription = null,
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = strings.reRecord,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textPrimary
                                            )
                                        }

                                        IconButton(
                                            onClick = onDeleteRecording,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.statusHighBg)
                                                .testTag("delete_cough_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = strings.deleteAudio,
                                                tint = colors.statusHighText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Clinical Symptoms Section
                Text(
                    text = strings.symptomsSectionTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textPrimary
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(
                        width = if (focusSymptomsOnOpen) 1.5.dp else 1.dp,
                        color = if (focusSymptomsOnOpen) colors.primary.copy(alpha = 0.5f) else colors.borderSubtle
                    )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        SymptomToggleRow(
                            question = strings.symptomQ1,
                            checked = symptomsState.coughOverTwoWeeks,
                            onCheckedChange = { checked ->
                                onUpdateSymptoms { it.copy(coughOverTwoWeeks = checked) }
                            },
                            testTag = "symptom_q1_switch"
                        )
                        HorizontalDivider(color = colors.borderSubtle)
                        SymptomToggleRow(
                            question = strings.symptomQ2,
                            checked = symptomsState.fever,
                            onCheckedChange = { checked ->
                                onUpdateSymptoms { it.copy(fever = checked) }
                            },
                            testTag = "symptom_q2_switch"
                        )
                        HorizontalDivider(color = colors.borderSubtle)
                        SymptomToggleRow(
                            question = strings.symptomQ3,
                            checked = symptomsState.nightSweats,
                            onCheckedChange = { checked ->
                                onUpdateSymptoms { it.copy(nightSweats = checked) }
                            },
                            testTag = "symptom_q3_switch"
                        )
                        HorizontalDivider(color = colors.borderSubtle)
                        SymptomToggleRow(
                            question = strings.symptomQ4,
                            checked = symptomsState.weightLoss,
                            onCheckedChange = { checked ->
                                onUpdateSymptoms { it.copy(weightLoss = checked) }
                            },
                            testTag = "symptom_q4_switch"
                        )
                        HorizontalDivider(color = colors.borderSubtle)
                        SymptomToggleRow(
                            question = strings.symptomQ5,
                            checked = symptomsState.tbContact,
                            onCheckedChange = { checked ->
                                onUpdateSymptoms { it.copy(tbContact = checked) }
                            },
                            testTag = "symptom_q5_switch"
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Two optional inputs in a row: Age and Gender
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = symptomsState.ageText,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(3)
                                    onUpdateSymptoms { it.copy(ageText = digits) }
                                },
                                placeholder = {
                                    Text(
                                        text = strings.ageHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.primary,
                                    unfocusedBorderColor = colors.borderSubtle,
                                    focusedContainerColor = colors.surfaceElevated,
                                    unfocusedContainerColor = colors.surfaceElevated,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("age_optional_input")
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .clickable { genderExpanded = true }
                                        .testTag("gender_selector_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(1.dp, colors.borderSubtle)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val genderLabel = when (symptomsState.gender) {
                                            GenderOption.MALE -> strings.genderMale
                                            GenderOption.FEMALE -> strings.genderFemale
                                            GenderOption.UNSPECIFIED -> strings.genderHint
                                        }
                                        Text(
                                            text = genderLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (symptomsState.gender == GenderOption.UNSPECIFIED) {
                                                colors.textSecondary
                                            } else {
                                                colors.textPrimary
                                            }
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowDown,
                                            contentDescription = strings.genderHint,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = genderExpanded,
                                    onDismissRequest = { genderExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(strings.genderMale) },
                                        onClick = {
                                            onUpdateGender(GenderOption.MALE)
                                            genderExpanded = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.genderFemale) },
                                        onClick = {
                                            onUpdateGender(GenderOption.FEMALE)
                                            genderExpanded = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.genderUnspecified) },
                                        onClick = {
                                            onUpdateGender(GenderOption.UNSPECIFIED)
                                            genderExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Preliminary Symptom Risk Indicator
                AnimatedVisibility(visible = symptomsState.hasAnySymptom) {
                    val isHighSymptomTier = symptomsState.activeCount >= 3 ||
                        (symptomsState.coughOverTwoWeeks && symptomsState.tbContact)
                    val isModerateSymptomTier = !isHighSymptomTier &&
                        (symptomsState.coughOverTwoWeeks || symptomsState.activeCount >= 2)

                    val (riskBg, riskFg, riskSummary) = when {
                        isHighSymptomTier ->
                            Triple(colors.statusHighBg, colors.statusHighText, strings.symptomRiskHigh)
                        isModerateSymptomTier ->
                            Triple(colors.statusMediumBg, colors.statusMediumText, strings.symptomRiskModerate)
                        else ->
                            Triple(colors.secondarySoft, colors.primary, strings.symptomRiskLow)
                    }
                    val statusIcon = when {
                        isHighSymptomTier -> Icons.Filled.WarningAmber
                        isModerateSymptomTier -> Icons.Filled.MonitorHeart
                        else -> Icons.Filled.Info
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("symptom_risk_indicator_card"),
                        shape = RoundedCornerShape(14.dp),
                        color = riskBg,
                        border = BorderStroke(1.dp, riskFg.copy(alpha = 0.42f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(riskFg.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = statusIcon,
                                            contentDescription = null,
                                            tint = riskFg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = strings.symptomRiskSummaryTitle,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = riskSummary,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = riskFg
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = riskFg.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "${symptomsState.activeCount} / 5",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = riskFg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (symptomsState.coughOverTwoWeeks) {
                                HorizontalDivider(color = riskFg.copy(alpha = 0.2f))
                                Text(
                                    text = strings.twoWeekCoughHighlight,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }

                if (!canStartAnalysis) {
                    Text(
                        text = strings.dataInputRequirementHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (isSimulationMode) {
                    Text(
                        text = strings.simulationDataInputHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // 4. Pinned Bottom Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = onStartAnalysis,
                        enabled = canStartAnalysis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("start_analysis_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                            disabledContainerColor = colors.disabledSlate,
                            disabledContentColor = colors.onPrimary
                        )
                    ) {
                        Text(
                            text = strings.startAnalysisButton,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SymptomToggleRow(
    question: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = TbScanColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = question,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.5.sp),
            color = colors.textPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.onPrimary,
                uncheckedTrackColor = colors.disabledSlate,
                uncheckedBorderColor = colors.borderSubtle
            )
        )
    }
}
