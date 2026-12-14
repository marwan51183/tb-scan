package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RiskLevel
import com.example.data.model.ScreeningResult
import com.example.data.model.SubscriptionPlan
import com.example.data.model.ThemeMode
import com.example.data.preferences.DEFAULT_VERICOUGH_BASE_URL
import com.example.data.preferences.UserPreferences
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.RiskBadge
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatTimestamp
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TbScanColors
import com.example.ui.viewmodel.ApiConnectionUiState

@Composable
fun HistorySettingsScreen(
    strings: AppStrings,
    preferences: UserPreferences,
    apiConnectionState: ApiConnectionUiState,
    scans: List<ScreeningResult>,
    activeReminderCount: Int,
    activeFilter: RiskLevel?,
    onSelectFilter: (RiskLevel?) -> Unit,
    onOpenScanDetail: (ScreeningResult) -> Unit,
    onDeleteScan: (ScreeningResult) -> Unit,
    onClearAllScans: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSaveProfile: (name: String, pendingPhotoUri: Uri?, removePhoto: Boolean) -> Unit,
    onToggleSimulationMode: (Boolean) -> Unit,
    onTestApiConnection: () -> Unit,
    onUpdateApiUrl: (String) -> Unit,
    onOpenReminders: () -> Unit,
    onOpenChestCenters: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenDisclaimer: () -> Unit,
    onBack: () -> Unit
) {
    val colors = TbScanColors.current
    var showClearDialog by remember { mutableStateOf(false) }
    var showEditApiDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editedUrl by remember(preferences.apiBaseUrl) { mutableStateOf(preferences.apiBaseUrl) }

    val filteredScans = remember(scans, activeFilter) {
        if (activeFilter == null) scans else scans.filter { it.riskLevel == activeFilter }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            strings = strings,
            currentName = preferences.userName,
            currentPhotoPath = preferences.profilePhotoPath,
            onDismiss = { showEditProfileDialog = false },
            onSave = onSaveProfile
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text(strings.clearAllConfirmTitle) },
            text = { Text(strings.clearAllConfirmMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllScans()
                    }
                ) {
                    Text(strings.confirmDelete, color = colors.statusHighText)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            }
        )
    }

    if (showEditApiDialog) {
        AlertDialog(
            onDismissRequest = { showEditApiDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textPrimary,
            title = { Text(strings.editApiDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editedUrl,
                        onValueChange = { editedUrl = it },
                        label = { Text(strings.editApiFieldLabel) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = { editedUrl = DEFAULT_VERICOUGH_BASE_URL }
                    ) {
                        Text(strings.resetDefaultUrl, color = colors.primary)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateApiUrl(editedUrl)
                        showEditApiDialog = false
                    }
                ) {
                    Text(strings.saveButton, color = colors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditApiDialog = false }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("history_settings_screen")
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("history_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backHomeButton,
                            tint = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.historySettingsTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary
                    )
                }

                if (scans.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_all_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = strings.clearAllHistory,
                            tint = colors.statusHighText
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Settings Section
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.settingsSectionTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary
                    )
                }

                item {
                    val planSummary = when (preferences.subscriptionPlan) {
                        SubscriptionPlan.NONE -> strings.planNone
                        SubscriptionPlan.TRIAL -> "${strings.planTrial} (${preferences.remainingTrialScans})"
                        SubscriptionPlan.MONTHLY -> strings.planMonthly
                        SubscriptionPlan.ANNUAL -> strings.planAnnual
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // User Profile Card (Name + Avatar)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showEditProfileDialog = true }
                                .testTag("settings_profile_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    userName = preferences.userName,
                                    photoPath = preferences.profilePhotoPath,
                                    size = 48.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preferences.userName.ifBlank { strings.profileTapToSet },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = strings.profileSectionTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.secondarySoft
                                ) {
                                    Text(
                                        text = strings.profileEditButton,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Appearance & Dark Mode Card (Auto / Light / Dark)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_theme_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(colors.secondarySoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when (preferences.themeMode) {
                                                ThemeMode.AUTO -> Icons.Filled.BrightnessAuto
                                                ThemeMode.LIGHT -> Icons.Filled.LightMode
                                                ThemeMode.DARK -> Icons.Filled.DarkMode
                                            },
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.themeSettingTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = strings.themeSettingSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeOptionChip(
                                        label = strings.themeAutoLabel,
                                        icon = Icons.Filled.BrightnessAuto,
                                        selected = preferences.themeMode == ThemeMode.AUTO,
                                        onClick = { onSelectThemeMode(ThemeMode.AUTO) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_mode_auto")
                                    )
                                    ThemeOptionChip(
                                        label = strings.themeLightLabel,
                                        icon = Icons.Filled.LightMode,
                                        selected = preferences.themeMode == ThemeMode.LIGHT,
                                        onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_mode_light")
                                    )
                                    ThemeOptionChip(
                                        label = strings.themeDarkLabel,
                                        icon = Icons.Filled.DarkMode,
                                        selected = preferences.themeMode == ThemeMode.DARK,
                                        onClick = { onSelectThemeMode(ThemeMode.DARK) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_mode_dark")
                                    )
                                }
                            }
                        }

                        // Follow-up & Medication Reminders Card
                        SettingsActionCard(
                            icon = Icons.Filled.Alarm,
                            title = strings.remindersTitle,
                            subtitle = strings.remindersSubtitle,
                            trailingBadge = if (activeReminderCount > 0) activeReminderCount.toString() else null,
                            onClick = onOpenReminders,
                            testTag = "settings_reminders_card"
                        )

                        // Chest Centers & Emergency Card
                        SettingsActionCard(
                            icon = Icons.Filled.LocalHospital,
                            title = strings.chestCentersTitle,
                            subtitle = strings.chestCentersHomeSubtitle,
                            trailingBadge = null,
                            onClick = onOpenChestCenters,
                            testTag = "settings_chest_centers_card"
                        )

                        // Temporary Simulation Mode Switch Card
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleSimulationMode(!preferences.simulationMode) }
                                .testTag("settings_simulation_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surface,
                            border = BorderStroke(
                                1.dp,
                                if (preferences.simulationMode) colors.primary.copy(alpha = 0.45f) else colors.borderSubtle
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
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(colors.secondarySoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Science,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.simulationSettingTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = strings.simulationSettingSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = preferences.simulationMode,
                                    onCheckedChange = onToggleSimulationMode,
                                    modifier = Modifier.testTag("settings_simulation_switch"),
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

                        // Model API Endpoint Card
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_api_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(colors.secondarySoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CloudDone,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.apiEndpointTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = preferences.apiBaseUrl,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                val health = apiConnectionState.lastResult
                                if (apiConnectionState.isChecking || health != null) {
                                    val statusBg = when {
                                        apiConnectionState.isChecking -> colors.secondarySoft
                                        health?.isOnline == true -> colors.statusLowBg
                                        else -> colors.statusHighBg
                                    }
                                    val statusFg = when {
                                        apiConnectionState.isChecking -> colors.primary
                                        health?.isOnline == true -> colors.statusLowText
                                        else -> colors.statusHighText
                                    }
                                    val statusText = when {
                                        apiConnectionState.isChecking -> strings.apiTestingStatus
                                        health?.isOnline == true -> "${strings.apiOnlineStatus} • ${health.modelName}"
                                        else -> "${strings.apiOfflineStatus}: ${health?.errorMessage.orEmpty()}"
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = statusBg
                                    ) {
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = statusFg,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onTestApiConnection,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .testTag("test_api_connection_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, colors.primary)
                                    ) {
                                        Text(
                                            text = strings.testConnectionButton,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.primary
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            editedUrl = preferences.apiBaseUrl
                                            showEditApiDialog = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .testTag("edit_api_url_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, colors.borderSubtle)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.editUrlButton,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        SettingsActionCard(
                            icon = Icons.Filled.Language,
                            title = strings.languageSettingTitle,
                            subtitle = strings.languageSettingSubtitle,
                            trailingBadge = strings.langToggleLabel,
                            onClick = onToggleLanguage,
                            testTag = "settings_language_card"
                        )

                        SettingsActionCard(
                            icon = Icons.Filled.WorkspacePremium,
                            title = strings.subscriptionSettingTitle,
                            subtitle = "${strings.activePlanLabel}: $planSummary",
                            trailingBadge = null,
                            onClick = onOpenSubscription,
                            testTag = "settings_subscription_card"
                        )

                        SettingsActionCard(
                            icon = Icons.Filled.VerifiedUser,
                            title = strings.reopenDisclaimerTitle,
                            subtitle = strings.reopenDisclaimerSubtitle,
                            trailingBadge = null,
                            onClick = onOpenDisclaimer,
                            testTag = "settings_disclaimer_card"
                        )
                    }
                }

                // History Section Header + Filters
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.historyTabTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HistoryFilterChip(
                            label = strings.filterAll,
                            selected = activeFilter == null,
                            onClick = { onSelectFilter(null) }
                        )
                        HistoryFilterChip(
                            label = strings.filterLow,
                            selected = activeFilter == RiskLevel.LOW,
                            onClick = { onSelectFilter(RiskLevel.LOW) }
                        )
                        HistoryFilterChip(
                            label = strings.filterModerate,
                            selected = activeFilter == RiskLevel.MODERATE,
                            onClick = { onSelectFilter(RiskLevel.MODERATE) }
                        )
                        HistoryFilterChip(
                            label = strings.filterHigh,
                            selected = activeFilter == RiskLevel.HIGH,
                            onClick = { onSelectFilter(RiskLevel.HIGH) }
                        )
                    }
                }

                if (filteredScans.isEmpty()) {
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
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(colors.secondarySoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.History,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.emptyHistoryTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.emptyHistorySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(filteredScans, key = { it.id }) { scan ->
                        HistoryScanItemCard(
                            strings = strings,
                            scan = scan,
                            onClick = { onOpenScanDetail(scan) },
                            onDelete = { onDeleteScan(scan) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun ThemeOptionChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TbScanColors.current
    Surface(
        modifier = modifier
            .height(42.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.primary else colors.surfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.primary else colors.borderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.onPrimary else colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) colors.onPrimary else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingBadge: String?,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = TbScanColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.secondarySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            if (trailingBadge != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.secondarySoft
                ) {
                    Text(
                        text = trailingBadge,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = TbScanColors.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        shape = RoundedCornerShape(999.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = colors.primary,
            selectedLabelColor = colors.onPrimary,
            containerColor = colors.surface,
            labelColor = colors.textSecondary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.borderSubtle,
            selectedBorderColor = colors.primary
        )
    )
}

@Composable
private fun HistoryScanItemCard(
    strings: AppStrings,
    scan: ScreeningResult,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = TbScanColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("history_item_${scan.id}"),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RiskBadge(riskLevel = scan.riskLevel, strings = strings)
                    Text(
                        text = "${scan.probabilityScore}%",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatTimestamp(scan.timestampMillis, strings.isArabic),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (strings.isArabic) scan.explanationAr else scan.explanationEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.statusHighBg)
                    .testTag("delete_history_item_${scan.id}")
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
