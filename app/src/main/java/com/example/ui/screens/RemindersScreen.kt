package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.ReminderItem
import com.example.data.model.ReminderRepeat
import com.example.data.model.ReminderType
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TbScanColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun RemindersScreen(
    strings: AppStrings,
    reminders: List<ReminderItem>,
    initialQuickType: ReminderType? = null,
    onAddReminder: (
        title: String,
        notes: String,
        type: ReminderType,
        repeat: ReminderRepeat,
        hourOfDay: Int,
        minute: Int,
        daysOffset: Int
    ) -> Unit,
    onToggleEnabled: (ReminderItem, Boolean) -> Unit,
    onDeleteReminder: (ReminderItem) -> Unit,
    onSendTestNotification: () -> Unit,
    onBack: () -> Unit
) {
    val colors = TbScanColors.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    var showCreateDialog by remember { mutableStateOf(initialQuickType != null) }
    var draftType by remember { mutableStateOf(initialQuickType ?: ReminderType.COUGH_RESCREEN) }

    fun defaultTitleFor(type: ReminderType): String = when (type) {
        ReminderType.COUGH_RESCREEN -> strings.reminderDefaultRescreenTitle
        ReminderType.MEDICATION -> strings.reminderDefaultMedTitle
        ReminderType.DOCTOR_VISIT -> strings.reminderDefaultDoctorTitle
    }

    fun defaultRepeatFor(type: ReminderType): ReminderRepeat = when (type) {
        ReminderType.COUGH_RESCREEN -> ReminderRepeat.EVERY_3_DAYS
        ReminderType.MEDICATION -> ReminderRepeat.DAILY
        ReminderType.DOCTOR_VISIT -> ReminderRepeat.ONCE
    }

    fun defaultDaysOffsetFor(type: ReminderType): Int = when (type) {
        ReminderType.COUGH_RESCREEN -> 3
        ReminderType.MEDICATION -> 0
        ReminderType.DOCTOR_VISIT -> 1
    }

    var draftTitle by remember(draftType, showCreateDialog) { mutableStateOf(defaultTitleFor(draftType)) }
    var draftNotes by remember(showCreateDialog) { mutableStateOf("") }
    var draftRepeat by remember(draftType, showCreateDialog) { mutableStateOf(defaultRepeatFor(draftType)) }
    var draftDaysOffset by remember(draftType, showCreateDialog) { mutableIntStateOf(defaultDaysOffsetFor(draftType)) }
    var draftHour by remember(showCreateDialog) { mutableIntStateOf(9) }
    var draftMinute by remember(showCreateDialog) { mutableIntStateOf(0) }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textPrimary,
            title = {
                Text(
                    text = strings.reminderDialogTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.reminderTypeLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReminderType.entries.forEach { typeOption ->
                            val label = when (typeOption) {
                                ReminderType.COUGH_RESCREEN -> strings.reminderTypeRescreen
                                ReminderType.MEDICATION -> strings.reminderTypeMedication
                                ReminderType.DOCTOR_VISIT -> strings.reminderTypeDoctor
                            }
                            FilterChip(
                                selected = draftType == typeOption,
                                onClick = {
                                    draftType = typeOption
                                    draftTitle = defaultTitleFor(typeOption)
                                    draftRepeat = defaultRepeatFor(typeOption)
                                    draftDaysOffset = defaultDaysOffsetFor(typeOption)
                                },
                                label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primary,
                                    selectedLabelColor = colors.onPrimary,
                                    containerColor = colors.surfaceElevated,
                                    labelColor = colors.textPrimary
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text(strings.reminderTitleLabel) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = draftNotes,
                        onValueChange = { draftNotes = it },
                        label = { Text(strings.reminderNotesLabel) },
                        maxLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = strings.reminderDateLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0 to strings.reminderDayToday,
                            1 to strings.reminderDayTomorrow,
                            3 to strings.reminderDayIn3Days,
                            7 to strings.reminderDayIn7Days
                        ).forEach { (offset, label) ->
                            FilterChip(
                                selected = draftDaysOffset == offset,
                                onClick = { draftDaysOffset = offset },
                                label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primary,
                                    selectedLabelColor = colors.onPrimary,
                                    containerColor = colors.surfaceElevated,
                                    labelColor = colors.textPrimary
                                )
                            )
                        }
                    }

                    Text(
                        text = strings.reminderTimeLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary
                    )
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, selectedHour, selectedMinute ->
                                    draftHour = selectedHour
                                    draftMinute = selectedMinute
                                },
                                draftHour,
                                draftMinute,
                                false
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${formatHourMinute(draftHour, draftMinute, strings.isArabic)} • ${strings.reminderPickTime}",
                            color = colors.textPrimary
                        )
                    }

                    Text(
                        text = strings.reminderRepeatLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReminderRepeat.entries.forEach { repeatOpt ->
                            val label = repeatLabel(strings, repeatOpt)
                            FilterChip(
                                selected = draftRepeat == repeatOpt,
                                onClick = { draftRepeat = repeatOpt },
                                label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primary,
                                    selectedLabelColor = colors.onPrimary,
                                    containerColor = colors.surfaceElevated,
                                    labelColor = colors.textPrimary
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        val finalTitle = draftTitle.trim().ifBlank { defaultTitleFor(draftType) }
                        onAddReminder(
                            finalTitle,
                            draftNotes.trim(),
                            draftType,
                            draftRepeat,
                            draftHour,
                            draftMinute,
                            draftDaysOffset
                        )
                        showCreateDialog = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(strings.reminderSavedMsg)
                        }
                    }
                ) {
                    Text(strings.saveButton, color = colors.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("reminders_screen"),
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    draftType = ReminderType.COUGH_RESCREEN
                    showCreateDialog = true
                },
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_reminder_fab")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = strings.reminderAddButton
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reminders_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backHomeButton,
                            tint = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.remindersTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TextButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onSendTestNotification()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(strings.reminderTestSentMsg)
                            }
                        }
                    },
                    modifier = Modifier.testTag("test_reminder_notification_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.reminderTestNotifButton,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Notification Permission Card on Android 13+ if denied
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.statusMediumBg,
                            border = BorderStroke(1.dp, colors.statusMediumText.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsOff,
                                        contentDescription = null,
                                        tint = colors.statusMediumText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.reminderPermBanner,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Button(
                                    onClick = {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primary,
                                        contentColor = colors.onPrimary
                                    )
                                ) {
                                    Text(strings.reminderPermButton)
                                }
                            }
                        }
                    }
                }

                // Quick Preset Chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickPresetChip(
                            label = strings.reminderTypeRescreen,
                            icon = Icons.Filled.Mic,
                            onClick = {
                                draftType = ReminderType.COUGH_RESCREEN
                                showCreateDialog = true
                            }
                        )
                        QuickPresetChip(
                            label = strings.reminderTypeMedication,
                            icon = Icons.Filled.Medication,
                            onClick = {
                                draftType = ReminderType.MEDICATION
                                showCreateDialog = true
                            }
                        )
                        QuickPresetChip(
                            label = strings.reminderTypeDoctor,
                            icon = Icons.Filled.MedicalServices,
                            onClick = {
                                draftType = ReminderType.DOCTOR_VISIT
                                showCreateDialog = true
                            }
                        )
                    }
                }

                if (reminders.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(colors.secondarySoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Alarm,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = strings.remindersEmptyTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.remindersEmptySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(reminders, key = { it.id }) { item ->
                        ReminderItemCard(
                            strings = strings,
                            item = item,
                            onToggle = { enabled -> onToggleEnabled(item, enabled) },
                            onDelete = { onDeleteReminder(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPresetChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val colors = TbScanColors.current
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primary
            )
        }
    }
}

@Composable
private fun ReminderItemCard(
    strings: AppStrings,
    item: ReminderItem,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val colors = TbScanColors.current
    val (typeIcon, typeLabel, typeBg, typeFg) = when (item.type) {
        ReminderType.COUGH_RESCREEN -> Quad(
            Icons.Filled.Mic,
            strings.reminderTypeRescreen,
            colors.secondarySoft,
            colors.primary
        )
        ReminderType.MEDICATION -> Quad(
            Icons.Filled.Medication,
            strings.reminderTypeMedication,
            colors.statusLowBg,
            colors.statusLowText
        )
        ReminderType.DOCTOR_VISIT -> Quad(
            Icons.Filled.MedicalServices,
            strings.reminderTypeDoctor,
            colors.statusMediumBg,
            colors.statusMediumText
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_card_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(
            1.dp,
            if (item.isEnabled) colors.primary.copy(alpha = 0.35f) else colors.borderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(typeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = typeIcon,
                    contentDescription = typeLabel,
                    tint = typeFg,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = typeBg
                    ) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = typeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.surfaceElevated
                    ) {
                        Text(
                            text = repeatLabel(strings, item.repeatInterval),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (item.isEnabled) colors.textPrimary else colors.textSecondary
                )

                if (item.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = formatTimestamp(item.nextTriggerAtMillis, strings.isArabic),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Switch(
                    checked = item.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onPrimary,
                        checkedTrackColor = colors.primary,
                        uncheckedThumbColor = colors.onPrimary,
                        uncheckedTrackColor = colors.disabledSlate,
                        uncheckedBorderColor = colors.borderSubtle
                    )
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = strings.deleteItemDesc,
                        tint = colors.statusHighText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun repeatLabel(strings: AppStrings, repeat: ReminderRepeat): String = when (repeat) {
    ReminderRepeat.ONCE -> strings.reminderRepeatOnce
    ReminderRepeat.DAILY -> strings.reminderRepeatDaily
    ReminderRepeat.EVERY_3_DAYS -> strings.reminderRepeatEvery3Days
    ReminderRepeat.WEEKLY -> strings.reminderRepeatWeekly
}

private fun formatHourMinute(hour: Int, minute: Int, isArabic: Boolean): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }
    val locale = if (isArabic) Locale.forLanguageTag("ar") else Locale.ENGLISH
    return SimpleDateFormat("hh:mm a", locale).format(cal.time)
}
