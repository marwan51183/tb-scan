package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RiskLevel
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.TbScanColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LungScanVectorIcon(
    modifier: Modifier = Modifier,
    tint: Color = TbScanColors.current.primary,
    lensFill: Color = TbScanColors.current.secondarySoft
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.075f

        // Trachea & bronchi
        val tracheaPath = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.50f, h * 0.36f)
            moveTo(w * 0.50f, h * 0.34f)
            lineTo(w * 0.36f, h * 0.45f)
            moveTo(w * 0.50f, h * 0.34f)
            lineTo(w * 0.64f, h * 0.45f)
        }
        drawPath(
            path = tracheaPath,
            color = tint,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Left lung outline
        val leftLung = Path().apply {
            moveTo(w * 0.42f, h * 0.32f)
            cubicTo(w * 0.25f, h * 0.28f, w * 0.13f, h * 0.52f, w * 0.15f, h * 0.74f)
            cubicTo(w * 0.17f, h * 0.85f, w * 0.31f, h * 0.84f, w * 0.41f, h * 0.75f)
            cubicTo(w * 0.44f, h * 0.70f, w * 0.44f, h * 0.42f, w * 0.42f, h * 0.32f)
            close()
        }
        drawPath(
            path = leftLung,
            color = tint,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Right lung outline
        val rightLung = Path().apply {
            moveTo(w * 0.58f, h * 0.32f)
            cubicTo(w * 0.75f, h * 0.28f, w * 0.87f, h * 0.52f, w * 0.85f, h * 0.74f)
            cubicTo(w * 0.83f, h * 0.85f, w * 0.69f, h * 0.84f, w * 0.59f, h * 0.75f)
            cubicTo(w * 0.56f, h * 0.70f, w * 0.56f, h * 0.42f, w * 0.58f, h * 0.32f)
            close()
        }
        drawPath(
            path = rightLung,
            color = tint,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Diagnostic magnifying lens over lower right lung
        val lensCenter = Offset(w * 0.68f, h * 0.64f)
        val lensRadius = w * 0.16f
        drawCircle(
            color = lensFill,
            radius = lensRadius,
            center = lensCenter
        )
        drawCircle(
            color = tint,
            radius = lensRadius,
            center = lensCenter,
            style = Stroke(width = strokeWidth * 0.9f)
        )
        drawLine(
            color = tint,
            start = Offset(
                lensCenter.x + lensRadius * 0.72f,
                lensCenter.y + lensRadius * 0.72f
            ),
            end = Offset(w * 0.90f, h * 0.88f),
            strokeWidth = strokeWidth * 1.1f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun RiskBadge(
    riskLevel: RiskLevel,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val colors = TbScanColors.current
    val (bg, fg, label) = when (riskLevel) {
        RiskLevel.LOW -> Triple(colors.statusLowBg, colors.statusLowText, strings.riskLowLabel)
        RiskLevel.MODERATE -> Triple(colors.statusMediumBg, colors.statusMediumText, strings.riskModerateLabel)
        RiskLevel.HIGH -> Triple(colors.statusHighBg, colors.statusHighText, strings.riskHighLabel)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun FixedMedicalNoticeCard(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colors = TbScanColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.statusMediumBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.HealthAndSafety,
                    contentDescription = null,
                    tint = colors.statusMediumText,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                ),
                color = colors.textSecondary
            )
        }
    }
}

@Composable
fun UserAvatar(
    userName: String,
    photoPath: String,
    previewUri: Uri? = null,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val colors = TbScanColors.current
    val context = LocalContext.current

    val bitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = photoPath,
        key2 = previewUri
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                when {
                    previewUri != null -> {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        context.contentResolver.openInputStream(previewUri)?.use { stream ->
                            BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                        }
                    }
                    photoPath.isNotBlank() && File(photoPath).exists() -> {
                        BitmapFactory.decodeFile(photoPath)?.asImageBitmap()
                    }
                    else -> null
                }
            }.getOrNull()
        }
    }

    val initial = userName.trim().firstOrNull()?.uppercaseChar()?.toString()

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(colors.primary.copy(alpha = 0.22f), colors.secondarySoft)
                )
            )
            .border(1.5.dp, colors.primary.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = userName.ifBlank { "Profile" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!initial.isNullOrBlank()) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (size.value * 0.42f).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.primary
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}

@Composable
fun EditProfileDialog(
    strings: AppStrings,
    currentName: String,
    currentPhotoPath: String,
    onDismiss: () -> Unit,
    onSave: (name: String, pendingPhotoUri: Uri?, removePhoto: Boolean) -> Unit
) {
    val colors = TbScanColors.current
    var nameDraft by remember(currentName) { mutableStateOf(currentName) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var removePhoto by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingPhotoUri = uri
            removePhoto = false
        }
    }

    val hasAnyPhoto = (!removePhoto && currentPhotoPath.isNotBlank()) || pendingPhotoUri != null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        title = {
            Text(
                text = strings.profileEditTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("profile_dialog_avatar_picker"),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    UserAvatar(
                        userName = nameDraft,
                        photoPath = if (removePhoto) "" else currentPhotoPath,
                        previewUri = pendingPhotoUri,
                        size = 84.dp
                    )
                    Surface(
                        shape = CircleShape,
                        color = colors.primary,
                        border = BorderStroke(2.dp, colors.surface),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = strings.profileChoosePhoto,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.primary),
                        modifier = Modifier.testTag("profile_choose_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.profileChoosePhoto,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary
                        )
                    }

                    if (hasAnyPhoto) {
                        OutlinedButton(
                            onClick = {
                                pendingPhotoUri = null
                                removePhoto = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.statusHighText.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("profile_remove_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = strings.profileRemovePhoto,
                                tint = colors.statusHighText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { if (it.length <= 40) nameDraft = it },
                    label = { Text(strings.profileNameLabel) },
                    placeholder = { Text(strings.profileNamePlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.borderSubtle,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedLabelColor = colors.primary,
                        unfocusedLabelColor = colors.textSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(nameDraft, pendingPhotoUri, removePhoto)
                    onDismiss()
                },
                modifier = Modifier.testTag("profile_save_button")
            ) {
                Text(
                    text = strings.saveButton,
                    color = colors.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = colors.textSecondary)
            }
        }
    )
}

@Composable
fun PlaceholderAiNoticeBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = TbScanColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.secondarySoft,
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
fun LiveRecordingWaveform(
    bars: List<Float>,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        if (bars.isEmpty()) return@Canvas
        val count = bars.size
        val step = size.width / count
        val barWidth = (step * 0.56f).coerceAtLeast(3.dp.toPx())
        val centerY = size.height / 2f

        bars.forEachIndexed { idx, amp ->
            val clamped = amp.coerceIn(0.08f, 1f)
            val barHeight = size.height * clamped
            val x = idx * step + (step - barWidth) / 2f
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun CalmAudioWaves(
    modifier: Modifier = Modifier,
    color: Color = PrimaryBlue
) {
    val transition = rememberInfiniteTransition(label = "calm_waves")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        val barCount = 24
        val step = size.width / barCount
        val barWidth = step * 0.45f
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val wave = kotlin.math.sin(phase + i * 0.45f)
            val norm = ((wave + 1f) / 2f) * 0.68f + 0.18f
            val barH = size.height * norm
            val x = i * step + (step - barWidth) / 2f
            drawRoundRect(
                color = color.copy(alpha = 0.28f + norm * 0.65f),
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

fun formatTimestamp(millis: Long, isArabic: Boolean): String {
    val locale = if (isArabic) Locale.forLanguageTag("ar") else Locale.ENGLISH
    val formatter = SimpleDateFormat("dd MMM yyyy • hh:mm a", locale)
    return formatter.format(Date(millis))
}

fun formatSecondsTimer(elapsedMs: Long, maxSeconds: Int = 10): String {
    val secs = (elapsedMs / 1000L).toInt().coerceIn(0, maxSeconds)
    return String.format(Locale.US, "00:%02d / 00:%02d", secs, maxSeconds)
}
