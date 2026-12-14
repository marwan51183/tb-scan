package com.example.ui.navigation

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.ReminderType
import com.example.data.model.SubscriptionPlan
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.screens.ChestCentersScreen
import com.example.ui.screens.DataInputScreen
import com.example.ui.screens.DoctorChatScreen
import com.example.ui.screens.HistorySettingsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MedicalDisclaimerScreen
import com.example.ui.screens.ProcessingScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.theme.TbScanTheme
import com.example.ui.theme.resolveIsDarkTheme
import com.example.ui.viewmodel.TbScanViewModel

object Routes {
    const val SPLASH = "splash"
    const val DISCLAIMER = "disclaimer?fromSettings={fromSettings}"
    const val SUBSCRIPTION = "subscription?fromOnboarding={fromOnboarding}"
    const val HOME = "home"
    const val DATA_INPUT = "data_input?focusSymptoms={focusSymptoms}"
    const val PROCESSING = "processing"
    const val RESULT = "result"
    const val HISTORY_SETTINGS = "history_settings"
    const val DOCTOR_CHAT = "doctor_chat"
    const val REMINDERS = "reminders?quickType={quickType}"
    const val CHEST_CENTERS = "chest_centers"

    fun disclaimer(fromSettings: Boolean = false) = "disclaimer?fromSettings=$fromSettings"
    fun subscription(fromOnboarding: Boolean = false) = "subscription?fromOnboarding=$fromOnboarding"
    fun dataInput(focusSymptoms: Boolean = false) = "data_input?focusSymptoms=$focusSymptoms"
    fun reminders(quickType: ReminderType? = null) = "reminders?quickType=${quickType?.key.orEmpty()}"
}

@Composable
fun TbScanApp(viewModel: TbScanViewModel) {
    val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val scanHistory by viewModel.scanHistory.collectAsStateWithLifecycle()
    val latestScan by viewModel.latestScan.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()
    val symptomsState by viewModel.symptomsState.collectAsStateWithLifecycle()
    val processingState by viewModel.processingState.collectAsStateWithLifecycle()
    val activeResult by viewModel.activeResult.collectAsStateWithLifecycle()
    val selectedBillingOption by viewModel.selectedBillingOption.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val apiConnectionState by viewModel.apiConnectionState.collectAsStateWithLifecycle()
    val doctorChatState by viewModel.doctorChatState.collectAsStateWithLifecycle()

    val strings = if (preferences.isArabic) ArabicStrings else EnglishStrings
    val navController = rememberNavController()
    val isDarkTheme = resolveIsDarkTheme(preferences.themeMode)
    val context = LocalContext.current

    DisposableEffect(context, isDarkTheme) {
        val activity = context as? ComponentActivity
        if (activity != null) {
            val barStyle = if (isDarkTheme) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            }
            activity.enableEdgeToEdge(
                statusBarStyle = barStyle,
                navigationBarStyle = barStyle
            )
        }
        onDispose {}
    }

    val nextActiveReminder = reminders.firstOrNull { it.isEnabled }
    val activeReminderCount = reminders.count { it.isEnabled }

    TbScanTheme(
        isArabic = preferences.isArabic,
        themeMode = preferences.themeMode
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    strings = strings,
                    onTimeoutFinished = {
                        val nextRoute = if (!preferences.disclaimerAccepted) {
                            Routes.disclaimer(fromSettings = false)
                        } else {
                            Routes.HOME
                        }
                        navController.navigate(nextRoute) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Routes.DISCLAIMER,
                arguments = listOf(
                    navArgument("fromSettings") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { backStackEntry ->
                val fromSettings = backStackEntry.arguments?.getBoolean("fromSettings") ?: false
                MedicalDisclaimerScreen(
                    strings = strings,
                    initialAccepted = preferences.disclaimerAccepted,
                    onAgreeAndContinue = {
                        viewModel.acceptDisclaimer()
                        if (fromSettings) {
                            navController.popBackStack()
                        } else if (preferences.subscriptionPlan == SubscriptionPlan.NONE) {
                            navController.navigate(Routes.subscription(fromOnboarding = true)) {
                                popUpTo(Routes.DISCLAIMER) { inclusive = true }
                            }
                        } else {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.DISCLAIMER) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(
                route = Routes.SUBSCRIPTION,
                arguments = listOf(
                    navArgument("fromOnboarding") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { backStackEntry ->
                val fromOnboarding = backStackEntry.arguments?.getBoolean("fromOnboarding") ?: false
                SubscriptionScreen(
                    strings = strings,
                    selectedPlan = selectedBillingOption,
                    onSelectPlan = viewModel::selectBillingOption,
                    onStartFreeTrial = {
                        viewModel.startFreeTrial()
                        if (fromOnboarding) {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.SUBSCRIPTION) { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    },
                    onSubscribeSelected = {
                        viewModel.subscribeSelectedPlan()
                        if (fromOnboarding) {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.SUBSCRIPTION) { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    },
                    onBack = {
                        if (fromOnboarding) {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.SUBSCRIPTION) { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    strings = strings,
                    preferences = preferences,
                    latestScan = latestScan,
                    nextActiveReminder = nextActiveReminder,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onCycleThemeMode = viewModel::cycleThemeMode,
                    onSaveProfile = viewModel::saveUserProfile,
                    onOpenSettingsHistory = {
                        navController.navigate(Routes.HISTORY_SETTINGS)
                    },
                    onOpenDisclaimer = {
                        navController.navigate(Routes.disclaimer(fromSettings = true))
                    },
                    onStartNewScan = {
                        if (preferences.canRunScan) {
                            viewModel.resetInputForm()
                            navController.navigate(Routes.dataInput(focusSymptoms = false))
                        } else {
                            navController.navigate(Routes.subscription(fromOnboarding = false))
                        }
                    },
                    onQuickActionCough = {
                        if (preferences.canRunScan) {
                            viewModel.resetInputForm()
                            navController.navigate(Routes.dataInput(focusSymptoms = false))
                        } else {
                            navController.navigate(Routes.subscription(fromOnboarding = false))
                        }
                    },
                    onQuickActionSymptoms = {
                        if (preferences.canRunScan) {
                            viewModel.resetInputForm()
                            navController.navigate(Routes.dataInput(focusSymptoms = true))
                        } else {
                            navController.navigate(Routes.subscription(fromOnboarding = false))
                        }
                    },
                    onOpenLastScanResult = { scan ->
                        viewModel.openSavedResult(scan)
                        navController.navigate(Routes.RESULT)
                    },
                    onOpenSubscription = {
                        navController.navigate(Routes.subscription(fromOnboarding = false))
                    },
                    onOpenDoctorConsult = {
                        viewModel.openDoctorConsultation(latestScan)
                        navController.navigate(Routes.DOCTOR_CHAT)
                    },
                    onOpenReminders = {
                        navController.navigate(Routes.reminders())
                    },
                    onOpenChestCenters = {
                        navController.navigate(Routes.CHEST_CENTERS)
                    }
                )
            }

            composable(
                route = Routes.DATA_INPUT,
                arguments = listOf(
                    navArgument("focusSymptoms") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { backStackEntry ->
                val focusSymptoms = backStackEntry.arguments?.getBoolean("focusSymptoms") ?: false
                DataInputScreen(
                    strings = strings,
                    recordingState = recordingState,
                    symptomsState = symptomsState,
                    canStartAnalysis = viewModel.canStartAnalysis(),
                    isSimulationMode = preferences.simulationMode,
                    focusSymptomsOnOpen = focusSymptoms,
                    onBack = {
                        viewModel.stopPlayback()
                        viewModel.stopCoughRecording()
                        navController.popBackStack()
                    },
                    onStartRecording = viewModel::startCoughRecording,
                    onStopRecording = viewModel::stopCoughRecording,
                    onTogglePlayback = viewModel::togglePlayback,
                    onDeleteRecording = viewModel::deleteRecordedAudio,
                    onUpdateSymptoms = viewModel::updateSymptoms,
                    onUpdateGender = viewModel::updateGender,
                    onStartAnalysis = {
                        navController.navigate(Routes.PROCESSING)
                        viewModel.startScreeningAnalysis(
                            onCompleted = {
                                navController.navigate(Routes.RESULT) {
                                    popUpTo(Routes.PROCESSING) { inclusive = true }
                                }
                            },
                            onError = {
                                // ProcessingScreen surfaces error and Retry/Cancel actions
                            }
                        )
                    }
                )
            }

            composable(Routes.PROCESSING) {
                ProcessingScreen(
                    strings = strings,
                    processingState = processingState,
                    onRetry = {
                        viewModel.startScreeningAnalysis(
                            onCompleted = {
                                navController.navigate(Routes.RESULT) {
                                    popUpTo(Routes.PROCESSING) { inclusive = true }
                                }
                            },
                            onError = {}
                        )
                    },
                    onCancel = {
                        viewModel.cancelAnalysis()
                        navController.popBackStack()
                    }
                )
            }

            composable(Routes.RESULT) {
                ResultScreen(
                    strings = strings,
                    result = activeResult,
                    onBack = {
                        navController.popBackStack()
                    },
                    onNewScan = {
                        if (preferences.canRunScan) {
                            viewModel.resetInputForm()
                            navController.navigate(Routes.dataInput(focusSymptoms = false)) {
                                popUpTo(Routes.HOME) { inclusive = false }
                            }
                        } else {
                            navController.navigate(Routes.subscription(fromOnboarding = false))
                        }
                    },
                    onOpenDoctorConsult = { scan ->
                        viewModel.openDoctorConsultation(scan)
                        navController.navigate(Routes.DOCTOR_CHAT)
                    },
                    onScheduleFollowUp = { recommendedType ->
                        navController.navigate(Routes.reminders(recommendedType))
                    },
                    onOpenChestCenters = {
                        navController.navigate(Routes.CHEST_CENTERS)
                    }
                )
            }

            composable(Routes.DOCTOR_CHAT) {
                DoctorChatScreen(
                    strings = strings,
                    chatState = doctorChatState,
                    linkedScan = doctorChatState.linkedScan,
                    onSendMessage = viewModel::sendDoctorMessage,
                    onRetryLastMessage = viewModel::retryLastDoctorMessage,
                    onResetChat = { viewModel.resetDoctorConsultation() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.REMINDERS,
                arguments = listOf(
                    navArgument("quickType") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val rawType = backStackEntry.arguments?.getString("quickType").orEmpty()
                val quickType = if (rawType.isNotBlank()) ReminderType.fromKey(rawType) else null
                RemindersScreen(
                    strings = strings,
                    reminders = reminders,
                    initialQuickType = quickType,
                    onAddReminder = viewModel::addReminder,
                    onToggleEnabled = viewModel::toggleReminderEnabled,
                    onDeleteReminder = viewModel::deleteReminder,
                    onSendTestNotification = viewModel::sendTestReminderNotification,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.HISTORY_SETTINGS) {
                HistorySettingsScreen(
                    strings = strings,
                    preferences = preferences,
                    apiConnectionState = apiConnectionState,
                    scans = scanHistory,
                    activeReminderCount = activeReminderCount,
                    activeFilter = historyFilter,
                    onSelectFilter = viewModel::setHistoryFilter,
                    onOpenScanDetail = { scan ->
                        viewModel.openSavedResult(scan)
                        navController.navigate(Routes.RESULT)
                    },
                    onDeleteScan = viewModel::deleteHistoryItem,
                    onClearAllScans = viewModel::clearAllHistory,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onSaveProfile = viewModel::saveUserProfile,
                    onToggleSimulationMode = viewModel::setSimulationMode,
                    onTestApiConnection = viewModel::testApiConnection,
                    onUpdateApiUrl = viewModel::updateApiBaseUrl,
                    onOpenReminders = {
                        navController.navigate(Routes.reminders())
                    },
                    onOpenChestCenters = {
                        navController.navigate(Routes.CHEST_CENTERS)
                    },
                    onOpenSubscription = {
                        navController.navigate(Routes.subscription(fromOnboarding = false))
                    },
                    onOpenDisclaimer = {
                        navController.navigate(Routes.disclaimer(fromSettings = true))
                    },
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Routes.CHEST_CENTERS) {
                ChestCentersScreen(
                    strings = strings,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
