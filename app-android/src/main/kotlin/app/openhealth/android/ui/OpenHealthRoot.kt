@file:Suppress("TooManyFunctions")

package app.openhealth.android.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.openhealth.R
import app.openhealth.android.AppContainer
import app.openhealth.android.nutrition.BarcodeCameraPreview
import app.openhealth.android.preferences.ThemeMode
import app.openhealth.core.observation.ObservationType
import app.openhealth.core.preferences.HealthModule
import app.openhealth.ui.R as UiR
import app.openhealth.ui.components.OhTabItem
import app.openhealth.ui.components.OhToast
import app.openhealth.ui.icons.OhIcons
import app.openhealth.ui.screens.activity.ActivityDetailScreen
import app.openhealth.ui.screens.activity.ActivityListScreen
import app.openhealth.ui.screens.activity.CardioLogScreen
import app.openhealth.ui.screens.activity.GpsRecordScreen
import app.openhealth.ui.screens.activity.MapPacksScreen
import app.openhealth.ui.screens.activity.YogaFinishScreen
import app.openhealth.ui.screens.activity.YogaLibraryScreen
import app.openhealth.ui.screens.activity.YogaPlayerScreen
import app.openhealth.ui.screens.clinical.ClinicalEditorScreen
import app.openhealth.ui.screens.clinical.ClinicalScreen
import app.openhealth.ui.screens.clinical.ClinicalSectionKind
import app.openhealth.ui.screens.clinical.ReportFormat
import app.openhealth.ui.screens.clinical.ReportsScreen
import app.openhealth.ui.screens.clinical.SleepScreen
import app.openhealth.ui.screens.clinical.WeeklyReviewScreen
import app.openhealth.ui.screens.devices.DevicesScreen
import app.openhealth.ui.screens.lock.LockScreen
import app.openhealth.ui.screens.nutrition.BarcodeScanScreen
import app.openhealth.ui.screens.nutrition.BarcodeState
import app.openhealth.ui.screens.nutrition.EntrySheet
import app.openhealth.ui.screens.nutrition.FastingSheet
import app.openhealth.ui.screens.nutrition.FoodEditorScreen
import app.openhealth.ui.screens.nutrition.FoodSearchSheet
import app.openhealth.ui.screens.nutrition.MicrosScreen
import app.openhealth.ui.screens.nutrition.NutritionRootScreen
import app.openhealth.ui.screens.nutrition.PortionSheet
import app.openhealth.ui.screens.nutrition.QuickCaloriesSheet
import app.openhealth.ui.screens.nutrition.TargetsSheet
import app.openhealth.ui.screens.nutrition.WaterSheet
import app.openhealth.ui.screens.onboarding.OnboardingScreen
import app.openhealth.ui.screens.quickadd.QuickAddSheet
import app.openhealth.ui.screens.review.ReviewScreen
import app.openhealth.ui.screens.settings.SettingsScreen
import app.openhealth.ui.screens.settings.TrashScreen
import app.openhealth.ui.screens.shell.OhRootShell
import app.openhealth.ui.screens.sync.SyncScreen
import app.openhealth.ui.screens.timeline.TimelineScreen
import app.openhealth.ui.screens.today.QuickAction
import app.openhealth.ui.screens.today.TodayScreen
import app.openhealth.ui.screens.train.ExerciseHistoryScreen
import app.openhealth.ui.screens.train.LiveSessionScreen
import app.openhealth.ui.screens.train.ProgrammesScreen
import app.openhealth.ui.screens.train.RoutineDetailScreen
import app.openhealth.ui.screens.train.RoutineEditorScreen
import app.openhealth.ui.screens.train.SessionSummaryScreen
import app.openhealth.ui.screens.train.TrainRootScreen
import app.openhealth.ui.screens.vitals.AddReadingSheet
import app.openhealth.ui.screens.vitals.PhotoCompareSheet
import app.openhealth.ui.screens.vitals.VitalDetailScreen
import app.openhealth.ui.theme.OhMotion
import app.openhealth.ui.theme.OhTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private fun app.openhealth.ui.screens.clinical.ClinicalKind.section(): ClinicalSectionKind? =
    when (this) {
        app.openhealth.ui.screens.clinical.ClinicalKind.MEDICATION ->
            ClinicalSectionKind.MEDICATIONS
        app.openhealth.ui.screens.clinical.ClinicalKind.EPISODE -> ClinicalSectionKind.SYMPTOMS
        app.openhealth.ui.screens.clinical.ClinicalKind.LAB -> ClinicalSectionKind.LABS
        app.openhealth.ui.screens.clinical.ClinicalKind.ALLERGY -> ClinicalSectionKind.ALLERGIES
        app.openhealth.ui.screens.clinical.ClinicalKind.CONDITION -> ClinicalSectionKind.CONDITIONS
        app.openhealth.ui.screens.clinical.ClinicalKind.VACCINATION ->
            ClinicalSectionKind.VACCINATIONS
        else -> null
    }

/**
 * The app tree: theme, lock, onboarding, the shell and the global layers. It is the
 * only place that knows about both the state holder and the navigation graph.
 */
@Composable
fun OpenHealthRoot(container: AppContainer, injected: AppViewModel? = null) {
    val viewModel: AppViewModel = injected ?: viewModel(factory = AppViewModelFactory(container))
    val state by viewModel.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.onAppBackgrounded()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val dark = when (state.preferences.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    OhTheme(
        dark = dark,
        accent = state.preferences.accent,
        motion = app.openhealth.ui.theme.rememberOhMotion(state.preferences.reducedMotion),
        highContrast = state.preferences.highContrast,
        reduceTransparency = state.preferences.reduceTransparency,
    ) {
        SystemBars(dark = dark)
        Box(modifier = Modifier.fillMaxSize().background(OhTheme.colors.bg)) {
            when {
                state.fatal -> StartupErrorScreen(onRetry = viewModel::retry)
                !state.loaded -> Loading()
                state.locked -> {
                    val activity = LocalContext.current.findActivity()
                    LockScreen(
                        message = state.lockMessage,
                        onUnlock = { activity?.let(viewModel::unlock) },
                        onDisableLock = { activity?.let(viewModel::disableAppLock) },
                    )
                }
                !state.onboardingComplete -> {
                    BackHandler(
                        enabled = state.onboarding.ageBlocked ||
                            state.onboarding.step != app.openhealth.ui.screens.onboarding
                                .OnboardingStep.Welcome,
                        onBack = viewModel::onOnboardingBack,
                    )
                    OnboardingScreen(
                        step = state.onboarding.step,
                        answers = state.onboarding.answers,
                        issue = state.onboarding.issue,
                        ageBlocked = state.onboarding.ageBlocked,
                        weightLossAllowed = state.onboarding.weightLossAllowed,
                        saving = state.onboarding.saving,
                        onChange = viewModel::onOnboardingChange,
                        onBack = viewModel::onOnboardingBack,
                        onNext = viewModel::onOnboardingNext,
                        onSkip = viewModel::onOnboardingSkip,
                    )
                }
                else -> AppShell(state, viewModel)
            }
            state.sessionUndo?.let { undo ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(bottom = OhTheme.dims.screenBottomReserve),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    OhToast(
                        message = stringResource(undo.messageRes),
                        actionLabel = stringResource(UiR.string.action_undo),
                        onAction = viewModel::undoLast,
                        onDismiss = viewModel::dismissSessionUndo,
                    )
                }
            }
            state.toast?.let { toast ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(bottom = OhTheme.dims.toastLift),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    OhToast(
                        message = when {
                            toast.argument != null && toast.second != null -> stringResource(
                                toast.messageRes,
                                toast.argument,
                                toast.second,
                            )

                            toast.argument != null -> stringResource(
                                toast.messageRes,
                                toast.argument,
                            )

                            else -> stringResource(toast.messageRes)
                        },
                        actionLabel = if (toast.undo) {
                            stringResource(UiR.string.action_undo)
                        } else {
                            null
                        },
                        onAction = if (toast.undo) viewModel::undoLast else null,
                        onDismiss = viewModel::dismissToast,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppShell(state: AppState, viewModel: AppViewModel) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val date = state.today?.today
        ?: kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val goTab: (Int) -> Unit = { index ->
        nav.navigate(TAB_ROUTES[index]) {
            popUpTo(nav.graph.findStartDestination().id) { inclusive = true }
            launchSingleTop = true
        }
    }
    // Every quick-add entry point (top bar sheet, Today's inline tiles) goes through the
    // same routing: Set starts a live session, everything else opens its own form.
    val quickAction: (QuickAction?) -> Unit = { action ->
        if (action == QuickAction.SET) {
            viewModel.closeQuickAdd()
            viewModel.startFreestyle()
            nav.navigate(LiveSessionRoute())
        } else {
            viewModel.openQuickAdd(action)
        }
    }
    val motion = OhTheme.motion
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
        androidx.compose.ui.unit.LayoutDirection.Rtl
    val transitions = remember(motion, rtl) { PageTransitions(motion, rtl) }
    NavHost(
        navController = nav,
        startDestination = TodayRoute,
        enterTransition = { transitions.enter(initialState, targetState) },
        exitTransition = { transitions.exit(initialState, targetState) },
        popEnterTransition = { transitions.popEnter(initialState, targetState) },
        popExitTransition = { transitions.popExit(initialState, targetState) },
    ) {
        page<TodayRoute> {
            RootFrame(
                index = 0,
                date = date,
                nav = nav,
                onSelectTab = goTab,
                onQuickAdd = { viewModel.openQuickAdd(null) },
                onSettings = { nav.navigate(SettingsRoute) },
                onDateClick = { nav.navigate(TimelineRoute) },
            ) {
                val today = state.today
                if (today == null) {
                    Loading()
                } else {
                    TodayScreen(
                        model = today,
                        displayPolicy = state.preferences.displayPolicy,
                        onQuickAdd = quickAction,
                        onOpenTimeline = { nav.navigate(TimelineRoute) },
                        onOpenTrain = { goTab(2) },
                        onOpenNutrition = { viewModel.openQuickAdd(QuickAction.FOOD) },
                        onStartPlan = { id ->
                            if (id == null) {
                                goTab(2)
                            } else {
                                viewModel.startTodayPlan(id)
                                nav.navigate(LiveSessionRoute())
                            }
                        },
                        onSaveGoalTarget = viewModel::saveGoalTarget,
                        onSaveStepGoal = viewModel::saveStepGoal,
                        onOpenVitals = { goTab(1) },
                    )
                }
            }
        }
        page<VitalsRoute> {
            RootFrame(
                index = 1,
                date = date,
                nav = nav,
                onSelectTab = goTab,
                onQuickAdd = { viewModel.openQuickAdd(null) },
            ) {
                val model = state.vitals
                if (model == null) {
                    Loading()
                } else {
                    VitalsRouteContent(
                        model = model,
                        onLogWeight = { viewModel.openQuickAdd(QuickAction.WEIGHT) },
                        onOpenDetail = { type ->
                            viewModel.openVital(type)
                            nav.navigate(VitalDetailRoute(type.name))
                        },
                        onSaveReading = viewModel::saveVitalReading,
                        onSaveMeasurement = { type, value, method ->
                            viewModel.saveMeasurement(type, value, method)
                        },
                        onAddPhoto = { bytes -> viewModel.addPhoto(bytes, null) },
                        onOpenPhoto = viewModel::openPhotoCompare,
                        onDeletePhoto = viewModel::deletePhoto,
                        onPhotosHidden = viewModel::setPhotosHidden,
                        onPhotosInExport = viewModel::setPhotosInExport,
                        onExportCsv = viewModel::exportVitalsCsv,
                        onImportCsv = viewModel::importVitalsCsv,
                        onOpenSettings = { nav.navigate(SettingsRoute) },
                    )
                }
            }
        }
        page<VitalDetailRoute> { entry ->
            val type = runCatching {
                ObservationType.valueOf(entry.toRoute<VitalDetailRoute>().type)
            }.getOrNull()
            LaunchedEffect(type) {
                if (type != null && state.vitalDetail == null) viewModel.openVital(type)
            }
            val detail = state.vitalDetail
            if (type == null || detail == null) {
                Loading()
            } else {
                VitalDetailScreen(
                    model = detail,
                    imperial = state.profile?.units == "imperial",
                    onBack = {
                        viewModel.closeVital()
                        nav.popBackStack()
                    },
                    onSaveReading = viewModel::saveVitalReading,
                    onDeleteReading = viewModel::deleteVitalReading,
                    onSelectContext = viewModel::selectVitalContext,
                    onStartProtocol = viewModel::startBpProtocol,
                )
            }
        }
        page<TrainRoute> {
            RootFrame(
                index = 2,
                date = date,
                nav = nav,
                onSelectTab = goTab,
                onQuickAdd = { viewModel.openQuickAdd(null) },
            ) {
                val train = state.train
                if (train == null) {
                    Loading()
                } else {
                    TrainRootScreen(
                        model = train,
                        onStartPlan = { routineId ->
                            viewModel.startSession(routineId)
                            nav.navigate(LiveSessionRoute())
                        },
                        onStartFreestyle = {
                            viewModel.startFreestyle()
                            nav.navigate(LiveSessionRoute())
                        },
                        onStartPast = { date ->
                            viewModel.startPastSession(date)
                            nav.navigate(LiveSessionRoute())
                        },
                        onResume = { id -> nav.navigate(LiveSessionRoute(id)) },
                        onOpenRoutine = { id -> nav.navigate(RoutineRoute(id)) },
                        onNewRoutine = { nav.navigate(RoutineEditorRoute(null)) },
                        onOpenProgrammes = {
                            viewModel.openProgrammes()
                            nav.navigate(ProgrammesRoute)
                        },
                        onOpenSession = { id -> nav.navigate(SessionSummaryRoute(id)) },
                        onOpenSettings = { nav.navigate(SettingsRoute) },
                        moduleOff = HealthModule.TRAINING !in state.preferences.modules &&
                            HealthModule.YOGA !in state.preferences.modules,
                        strengthOff = HealthModule.TRAINING !in state.preferences.modules,
                        movement = state.movement,
                        onMovement = { key ->
                            when (key) {
                                app.openhealth.android.activity.ActivityLogPresenter.KEY_GPS ->
                                    nav.navigate(GpsRecordRoute)
                                app.openhealth.android.activity.ActivityLogPresenter.KEY_CARDIO ->
                                    viewModel.openCardio().also { nav.navigate(CardioLogRoute) }
                                app.openhealth.android.activity.ActivityLogPresenter.KEY_YOGA ->
                                    viewModel.openYogaLibrary().also {
                                        nav.navigate(YogaLibraryRoute)
                                    }
                                else -> nav.navigate(ActivityListRoute)
                            }
                        },
                    )
                }
            }
        }
        page<NutritionRoute> {
            RootFrame(
                index = 3,
                date = date,
                nav = nav,
                onSelectTab = goTab,
                onQuickAdd = { viewModel.openQuickAdd(null) },
            ) {
                val model = state.nutrition
                if (model != null) {
                    NutritionRootScreen(
                        model = model,
                        onSelectDay = viewModel::selectNutritionDay,
                        onScan = {
                            viewModel.startBarcode()
                            nav.navigate(BarcodeRoute)
                        },
                        onTargets = viewModel::openTargets,
                        onMicros = {
                            viewModel.openMicros()
                            nav.navigate(MicrosRoute(model.selectedDate.toString()))
                        },
                        onAddFood = viewModel::openFoodSearch,
                        onOpenEntry = viewModel::openEntry,
                        onDeleteEntry = viewModel::deleteEntry,
                        onAddMeal = viewModel::addCustomMeal,
                        onWater = viewModel::openWater,
                        onLogWater = viewModel::logWaterContainer,
                        onFasting = viewModel::openFasting,
                        onCopyMeal = viewModel::copyMeal,
                        onSaveTemplate = viewModel::saveMealTemplate,
                        onCopyDay = viewModel::copyDay,
                        onOpenSettings = { nav.navigate(SettingsRoute) },
                        moduleOff = HealthModule.NUTRITION !in state.preferences.modules,
                    )
                }
            }
        }
        page<BarcodeRoute> {
            LaunchedEffect(Unit) {
                if (state.barcode == null) viewModel.startBarcode()
            }
            BarcodeScanScreen(
                model = state.barcode ?: app.openhealth.ui.screens.nutrition.BarcodeModel(
                    state = BarcodeState.DISCLOSURE,
                    barcode = null,
                    product = null,
                    disclosureAccepted = false,
                ),
                showKcal = state.preferences.displayPolicy.shows(
                    app.openhealth.core.preferences.SensitiveMetric.CALORIES,
                ),
                cameraPreview = { onBarcode -> BarcodeCameraPreview(onBarcode = onBarcode) },
                onBack = {
                    viewModel.closeBarcode()
                    nav.popBackStack()
                },
                onAcceptDisclosure = viewModel::acceptBarcodeDisclosure,
                onScanAgain = viewModel::barcodeScanAgain,
                onManual = viewModel::barcodeManual,
                onLookup = viewModel::barcodeLookup,
                onLog = {
                    viewModel.logBarcodeProduct(it)
                    nav.popBackStack()
                },
                onCreateFood = { barcode ->
                    viewModel.closeBarcode()
                    nav.popBackStack()
                    nav.navigate(FoodEditorRoute(barcode = barcode))
                },
            )
        }
        page<FoodEditorRoute> { entry ->
            val route = entry.toRoute<FoodEditorRoute>()
            LaunchedEffect(route.foodId, route.recipe, route.barcode) {
                if (state.foodEditor == null) {
                    if (route.recipe) {
                        viewModel.openRecipeEditor(route.foodId)
                    } else {
                        viewModel.openFoodEditor(route.foodId, route.barcode)
                    }
                }
            }
            val editor = state.foodEditor
            val context = LocalContext.current
            if (editor != null) {
                FoodEditorScreen(
                    model = editor,
                    showKcal = state.preferences.displayPolicy.shows(
                        app.openhealth.core.preferences.SensitiveMetric.CALORIES,
                    ),
                    onBack = {
                        viewModel.closeFoodEditor()
                        nav.popBackStack()
                    },
                    onSave = {
                        viewModel.saveFoodEditor(it)
                        nav.popBackStack()
                    },
                    onAddIngredient = viewModel::openIngredientSearch,
                    onIngredientGrams = viewModel::setIngredientGrams,
                    onRemoveIngredient = viewModel::removeIngredient,
                    onDuplicate = viewModel::duplicateRecipe,
                    onShare = { text ->
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(android.content.Intent.EXTRA_TEXT, text)
                        context.startActivity(
                            android.content.Intent.createChooser(send, null)
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    onLog = { id ->
                        viewModel.openRecipePortion(id)
                        nav.popBackStack()
                    },
                )
            } else {
                Loading()
            }
        }
        page<MicrosRoute> { entry ->
            val route = entry.toRoute<MicrosRoute>()
            LaunchedEffect(route.date) { viewModel.openMicros(LocalDate.parse(route.date)) }
            val micros = state.micros
            if (micros != null) {
                MicrosScreen(
                    model = micros,
                    onBack = {
                        viewModel.closeMicros()
                        nav.popBackStack()
                    },
                )
            } else {
                Loading()
            }
        }
        page<StatsRoute> {
            RootFrame(
                index = 4,
                date = date,
                nav = nav,
                onSelectTab = goTab,
                onQuickAdd = { viewModel.openQuickAdd(null) },
            ) {
                val stats = state.stats
                if (stats == null) {
                    Loading()
                } else {
                    app.openhealth.ui.screens.stats.StatsScreen(
                        model = stats,
                        onSelectSegment = viewModel::selectStatsSegment,
                    )
                }
            }
        }
        page<RoutineRoute> { entry ->
            val id = entry.toRoute<RoutineRoute>().id
            LaunchedEffect(id) { viewModel.openRoutine(id) }
            val routine = state.routine
            if (routine == null) {
                Loading()
            } else {
                RoutineDetailScreen(
                    model = routine,
                    onBack = {
                        viewModel.closeRoutine()
                        nav.popBackStack()
                    },
                    onStart = { routineId ->
                        viewModel.startSession(routineId)
                        nav.navigate(LiveSessionRoute())
                    },
                    onEdit = { routineId -> nav.navigate(RoutineEditorRoute(routineId)) },
                    onFavourite = { routineId, _ -> viewModel.toggleFavourite(routineId) },
                    onArchive = { routineId ->
                        viewModel.archiveRoutine(routineId)
                        nav.popBackStack()
                    },
                    onExercise = { exerciseId -> nav.navigate(ExerciseHistoryRoute(exerciseId)) },
                )
            }
        }
        page<RoutineEditorRoute> { entry ->
            val id = entry.toRoute<RoutineEditorRoute>().id
            LaunchedEffect(id) { viewModel.openEditor(id) }
            val editor = state.editor
            if (editor == null) {
                Loading()
            } else {
                RoutineEditorScreen(
                    model = editor,
                    onBack = {
                        viewModel.closeEditor()
                        nav.popBackStack()
                    },
                    onSave = { draft ->
                        viewModel.saveRoutine(draft)
                        nav.popBackStack()
                    },
                    onCreateCustom = viewModel::createCustomExercise,
                    onUpdateCustom = viewModel::updateCustomExercise,
                    onDeleteCustom = viewModel::deleteCustomExercise,
                )
            }
        }
        page<LiveSessionRoute> { entry ->
            val id = entry.toRoute<LiveSessionRoute>().sessionId
            AskNotificationPermission()
            LaunchedEffect(id) {
                if (id != null) viewModel.openLive(id) else viewModel.openOpenSession()
            }
            val live = state.live
            if (live == null) {
                if (state.liveMissing) {
                    SessionEnded(onBack = {
                        viewModel.closeLive()
                        nav.popBackStack()
                    })
                } else {
                    Loading()
                }
            } else {
                LiveSessionScreen(
                    model = live,
                    now = System.currentTimeMillis(),
                    onBack = {
                        viewModel.closeLive()
                        nav.popBackStack()
                    },
                    onFinish = { sessionId ->
                        viewModel.finishLive(sessionId)
                        nav.navigate(SessionSummaryRoute(sessionId)) {
                            popUpTo<LiveSessionRoute> { inclusive = true }
                        }
                    },
                    onLogSet = { logged -> viewModel.logSet(live.sessionId, logged) },
                    onUpdateSet = { setId, edit ->
                        viewModel.updateLiveSet(live.sessionId, setId, edit)
                    },
                    onDeleteSet = { setId -> viewModel.deleteLiveSet(live.sessionId, setId) },
                    onAddExercise = { exerciseId ->
                        viewModel.addLiveExercise(live.sessionId, exerciseId)
                    },
                    onExerciseNotes = { exerciseId, notes ->
                        viewModel.setLiveExerciseNotes(live.sessionId, exerciseId, notes)
                    },
                    onSessionNote = viewModel::setLiveNote,
                    onSuperset = { exerciseId, withNext ->
                        viewModel.superset(live.sessionId, exerciseId, withNext)
                    },
                    onSaveEquipment = viewModel::saveEquipment,
                    onRestMinus = viewModel::restMinus,
                    onRestPlus = viewModel::restPlus,
                    onRestPause = viewModel::restPause,
                    onRestSkip = viewModel::restSkip,
                )
            }
        }
        page<SessionSummaryRoute> { entry ->
            val id = entry.toRoute<SessionSummaryRoute>().sessionId
            LaunchedEffect(id) { viewModel.openSummary(id) }
            val summary = state.summary
            if (summary == null) {
                Loading()
            } else {
                SessionSummaryScreen(
                    model = summary,
                    onBack = {
                        viewModel.closeSummary()
                        nav.popBackStack()
                    },
                    onEdit = { sessionId -> nav.navigate(LiveSessionRoute(sessionId)) },
                    onMove = { sessionId, date -> viewModel.moveSession(sessionId, date) },
                    onDelete = { sessionId ->
                        viewModel.deleteSession(sessionId)
                        nav.popBackStack()
                    },
                    onSaveNote = { feeling, note ->
                        viewModel.saveSummary(summary.sessionId, feeling, note)
                    },
                )
            }
        }
        page<ExerciseHistoryRoute> { entry ->
            val id = entry.toRoute<ExerciseHistoryRoute>().exerciseId
            LaunchedEffect(id) { viewModel.openExerciseHistory(id) }
            val history = state.exerciseHistory
            if (history == null) {
                Loading()
            } else {
                ExerciseHistoryScreen(
                    model = history,
                    onBack = {
                        viewModel.closeExerciseHistory()
                        nav.popBackStack()
                    },
                )
            }
        }

        page<ActivityListRoute> {
            val openImport = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri -> if (uri != null) viewModel.importActivities(uri) }
            ActivityListScreen(
                model = state.activities ?: return@page Loading(),
                onBack = { nav.popBackStack() },
                onOpen = { id ->
                    viewModel.openActivityDetail(id)
                    nav.navigate(ActivityDetailRoute(id))
                },
                onImport = { openImport.launch(arrayOf("*/*")) },
            )
        }
        page<ActivityDetailRoute> { entry ->
            val id = entry.toRoute<ActivityDetailRoute>().id
            LaunchedEffect(id) { viewModel.openActivityDetail(id) }
            val detail = state.activityDetail
            if (detail == null || detail.id != id) {
                Loading()
            } else {
                val export = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/gpx+xml"),
                ) { uri -> if (uri != null) viewModel.exportActivity(uri) }
                val exportTcx = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/vnd.garmin.tcx+xml"),
                ) { uri -> if (uri != null) viewModel.exportActivityTcx(uri) }
                ActivityDetailScreen(
                    model = detail,
                    onBack = {
                        viewModel.closeActivityDetail()
                        nav.popBackStack()
                    },
                    onExport = { export.launch("openHealth-activity.gpx") },
                    onExportTcx = { exportTcx.launch("openHealth-activity.tcx") },
                    onDelete = { activityId ->
                        viewModel.deleteActivity(activityId)
                        nav.popBackStack()
                    },
                    onOpenMapPacks = { nav.navigate(MapPacksRoute) },
                    mapContent = {
                        app.openhealth.android.activity.ActivityRouteMap(
                            points = detail.route,
                            packPath = viewModel.mapPackForRoute(detail.route),
                        )
                    },
                )
            }
        }
        page<CardioLogRoute> {
            CardioLogScreen(
                date = state.cardioDate ?: java.time.LocalDate.now().let {
                    kotlinx.datetime.LocalDate(it.year, it.monthValue, it.dayOfMonth)
                },
                onBack = { nav.popBackStack() },
                onSave = { entry ->
                    viewModel.saveCardio(entry)
                    nav.popBackStack()
                },
                showEnergy = !state.preferences.weightNeutral,
            )
        }
        page<GpsRecordRoute> {
            val context = LocalContext.current
            var pendingGpsType by remember {
                mutableStateOf(app.openhealth.core.activity.ActivityType.RUN)
            }
            val requestLocation = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                if (granted) viewModel.startGps(pendingGpsType) else viewModel.gpsPermissionDenied()
            }
            GpsRecordScreen(
                recording = state.gps,
                onBack = { nav.popBackStack() },
                onStart = { type ->
                    pendingGpsType = type
                    if (ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        viewModel.startGps(type)
                    } else {
                        requestLocation.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                },
                onPause = viewModel::pauseGps,
                onResume = viewModel::resumeGps,
                onFinish = {
                    viewModel.finishGps()
                    nav.navigate(ActivityListRoute)
                },
            )
        }
        page<YogaLibraryRoute> {
            YogaLibraryScreen(
                model = state.yogaLibrary ?: return@page Loading(),
                onBack = { nav.popBackStack() },
                onStart = { flowId ->
                    viewModel.startYoga(flowId)
                    nav.navigate(YogaPlayerRoute(flowId))
                },
                onFavourite = viewModel::toggleYogaFavourite,
            )
        }
        page<YogaPlayerRoute> { entry ->
            val flowId = entry.toRoute<YogaPlayerRoute>().flowId
            AskNotificationPermission()
            val player = state.yogaPlayer
            val finish = state.yogaFinish
            BackHandler(enabled = finish != null) {
                viewModel.closeYogaFinish()
                nav.popBackStack()
            }
            if (finish != null) {
                YogaFinishScreen(
                    flowName = finish.flowName,
                    minutes = finish.minutes,
                    posesHeld = finish.posesHeld,
                    muscleLabels = finish.muscleLabels,
                    onDone = {
                        viewModel.closeYogaFinish()
                        nav.popBackStack()
                    },
                )
            } else if (player == null || player.flow.id != flowId) {
                Loading()
            } else {
                YogaPlayerScreen(
                    flow = player.flow,
                    state = player.state,
                    breath = player.breath,
                    voiceOn = player.voiceOn,
                    onPause = {
                        if (player.state.paused) viewModel.resumeYoga() else viewModel.pauseYoga()
                    },
                    onSkip = viewModel::skipYoga,
                    onPrevious = viewModel::previousYoga,
                    onRepeat = viewModel::repeatYoga,
                    onFinish = viewModel::finishYoga,
                    onVoice = { viewModel.toggleYogaVoice(it) },
                )
            }
        }
        page<MapPacksRoute> {
            LaunchedEffect(Unit) { viewModel.openMapPacks() }
            MapPacksScreen(
                model = state.mapPacks ?: return@page Loading(),
                onBack = { nav.popBackStack() },
                onDownload = viewModel::downloadMapPack,
                onDelete = viewModel::deleteMapPack,
            )
        }
        page<SettingsRoute> {
            val settings = state.settings
            if (settings != null) {
                SettingsScreen(
                    state = settings,
                    onBack = { nav.popBackStack() },
                    onSaveProfile = viewModel::saveProfile,
                    onToggleModule = viewModel::toggleModule,
                    onPreset = viewModel::setPreset,
                    onNotifications = viewModel::setNotifications,
                    onWeightNeutral = viewModel::setWeightNeutral,
                    onTheme = viewModel::setTheme,
                    onAccent = viewModel::setAccent,
                    onHighContrast = viewModel::setHighContrast,
                    onReduceTransparency = viewModel::setReduceTransparency,
                    onReducedMotion = viewModel::setReducedMotion,
                    onAppLock = { enabled ->
                        if (enabled) {
                            viewModel.setAppLock(true)
                        } else {
                            viewModel.disableAppLock(context.findActivity())
                        }
                    },
                    onExport = viewModel::export,
                    onRestore = viewModel::restore,
                    onVerifyBackup = viewModel::verifyBackup,
                    onOpenDevices = { nav.navigate(DevicesRoute) },
                    onOpenSync = { nav.navigate(SyncRoute) },
                    onOpenCoach = { nav.navigate(CoachRoute) },
                    onOpenMcp = { nav.navigate(McpRoute) },
                    onCompactRaw = viewModel::compactRawPayloads,
                    onEraseAllData = viewModel::eraseAllData,
                    onOpenTimeline = { nav.navigate(TimelineRoute) },
                    onOpenTrash = { nav.navigate(TrashRoute) },
                    onOpenReview = { nav.navigate(ReviewRoute) },
                    onOpenSleep = { nav.navigate(SleepRoute) },
                    onOpenClinical = { nav.navigate(ClinicalRoute) },
                    onOpenReports = { nav.navigate(ReportsRoute) },
                    onOpenWeeklyReview = { nav.navigate(WeeklyReviewRoute) },
                    onExternalActivity = viewModel::suppressLockForExternalActivity,
                    onDeleteAllNotes = viewModel::deleteAllNotes,
                    onEmptyTrash = viewModel::emptyTrash,
                    onUndoRestore = viewModel::undoLastRestore,
                )
            }
        }
        page<SyncRoute> {
            LaunchedEffect(Unit) { viewModel.openSync() }
            SyncScreen(
                state = state.sync ?: return@page Loading(),
                onBack = { nav.popBackStack() },
                onPair = viewModel::pairSync,
                onSyncNow = viewModel::syncNow,
                onDisconnect = viewModel::disconnectSync,
                onKeep = viewModel::keepSyncConflict,
            )
        }
        page<CoachRoute> {
            LaunchedEffect(Unit) {
                if (HealthModule.COACH in state.preferences.modules) {
                    viewModel.openCoach()
                } else {
                    nav.popBackStack()
                }
            }
            app.openhealth.ui.screens.coach.CoachScreen(
                model = state.coach ?: return@page Loading(),
                onBack = { nav.popBackStack() },
                onToggle = viewModel::setCoachEnabled,
                onCategory = viewModel::setCoachCategory,
                onHealthConnect = viewModel::setCoachHealthConnect,
                onProvider = viewModel::saveCoachSetup,
                onClearKey = viewModel::clearCoachKey,
                onAcceptDisclosure = viewModel::acceptCoachDisclosure,
                onSend = viewModel::sendCoach,
                onAccept = viewModel::acceptCoachProposal,
                onDiscard = viewModel::discardCoachProposal,
                onUndo = viewModel::undoCoachProposal,
            )
        }
        page<McpRoute> {
            LaunchedEffect(Unit) { viewModel.openMcp() }
            app.openhealth.ui.screens.mcp.McpScreen(
                model = state.mcp ?: return@page Loading(),
                onBack = { nav.popBackStack() },
                onToggle = viewModel::setMcpEnabled,
                onCreate = viewModel::createMcpToken,
                onRevoke = viewModel::revokeMcpToken,
            )
        }
        page<SleepRoute> {
            LaunchedEffect(Unit) {
                if (HealthModule.SLEEP in state.preferences.modules) {
                    viewModel.openSleep()
                } else {
                    nav.popBackStack()
                }
            }
            SleepScreen(
                model = state.sleep ?: return@page Loading(),
                onBack = { nav.popBackStack() },
                onRateQuality = viewModel::logSleepQuality,
            )
        }
        page<ClinicalRoute> {
            LaunchedEffect(Unit) {
                if (HealthModule.VITALS in state.preferences.modules) {
                    viewModel.openClinical()
                } else {
                    nav.popBackStack()
                }
            }
            val importLabs = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri -> if (uri != null) viewModel.importLabsCsv(uri) }
            ClinicalScreen(
                model = state.clinical ?: return@page Loading(),
                onImportLabs = { importLabs.launch(arrayOf("text/*", "*/*")) },
                onBack = { nav.popBackStack() },
                onAdd = { section ->
                    viewModel.openClinicalEditor(section)
                    nav.navigate(ClinicalEditorRoute(section.name))
                },
                onOpen = { row ->
                    val section = row.kind.section()
                    if (section != null) {
                        viewModel.openClinicalEditor(section, row.id)
                        nav.navigate(ClinicalEditorRoute(section.name, row.id))
                    }
                },
            )
        }
        page<ClinicalEditorRoute> { entry ->
            val route = entry.toRoute<ClinicalEditorRoute>()
            val section = runCatching { ClinicalSectionKind.valueOf(route.section) }
                .getOrNull()
            if (section == null) {
                LaunchedEffect(Unit) { nav.popBackStack() }
            } else {
                LaunchedEffect(route.id) { viewModel.openClinicalEditor(section, route.id) }
                val notifications = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission(),
                ) { }
                LaunchedEffect(route.section) {
                    if (section == ClinicalSectionKind.MEDICATIONS &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                ClinicalEditorScreen(
                    model = state.clinicalEditor ?: return@page Loading(),
                    onBack = {
                        viewModel.closeClinicalEditor()
                        nav.popBackStack()
                    },
                    onSave = viewModel::saveClinical,
                    onDelete = if (state.clinicalEditorId != null) {
                        { viewModel.deleteClinical() }
                    } else {
                        null
                    },
                    onLogDose = { skipped -> viewModel.logDose(skipped) },
                )
            }
        }
        page<ReportsRoute> {
            LaunchedEffect(Unit) { viewModel.openReports() }
            val pdfSaver = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/pdf"),
            ) { uri -> if (uri != null) viewModel.exportReport(uri, ReportFormat.PDF) }
            val csvSaver = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("text/csv"),
            ) { uri -> if (uri != null) viewModel.exportReport(uri, ReportFormat.CSV) }
            val fhirSaver = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/fhir+json"),
            ) { uri -> if (uri != null) viewModel.exportReport(uri, ReportFormat.FHIR) }
            val omhSaver = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json"),
            ) { uri -> if (uri != null) viewModel.exportReport(uri, ReportFormat.MHEALTH) }
            ReportsScreen(
                model = state.reports ?: return@page Loading(),
                onBack = { nav.popBackStack() },
                onSelectRange = viewModel::selectReportRange,
                onExport = { format ->
                    when (format) {
                        ReportFormat.PDF -> pdfSaver.launch("openHealth-report.pdf")
                        ReportFormat.CSV -> csvSaver.launch("openHealth-report.csv")
                        ReportFormat.FHIR -> fhirSaver.launch("openHealth-fhir.json")
                        ReportFormat.MHEALTH -> omhSaver.launch("openHealth-omh.json")
                    }
                },
            )
        }
        page<WeeklyReviewRoute> {
            LaunchedEffect(Unit) { viewModel.openWeeklyReview() }
            WeeklyReviewScreen(
                model = state.weeklyReview ?: return@page Loading(),
                onBack = { nav.popBackStack() },
            )
        }
        page<DevicesRoute> {
            LaunchedEffect(Unit) { viewModel.openDevices() }
            val activityPermission = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted -> viewModel.onActivityRecognitionResult(granted) }
            val bluetoothPermissions = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions(),
            ) { results -> viewModel.onBluetoothResult(results.values.any { it }) }
            val healthPermissions = rememberLauncherForActivityResult(
                contract = androidx.health.connect.client.PermissionController
                    .createRequestPermissionResultContract(),
            ) { granted -> viewModel.onHealthPermissionResult(granted) }
            LaunchedEffect(state.pendingPermission) {
                when (state.pendingPermission) {
                    app.openhealth.ui.screens.devices.DevicePermissionRequest
                        .ACTIVITY_RECOGNITION,
                    ->
                        if (android.os.Build.VERSION.SDK_INT <
                            android.os.Build.VERSION_CODES.Q
                        ) {
                            viewModel.onActivityRecognitionResult(true)
                        } else {
                            activityPermission.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        }

                    app.openhealth.ui.screens.devices.DevicePermissionRequest.BLUETOOTH -> {
                        val permissions = if (android.os.Build.VERSION.SDK_INT >=
                            android.os.Build.VERSION_CODES.S
                        ) {
                            arrayOf(
                                Manifest.permission.BLUETOOTH_SCAN,
                                Manifest.permission.BLUETOOTH_CONNECT,
                                Manifest.permission.BLUETOOTH_ADVERTISE,
                            )
                        } else {
                            arrayOf(Manifest.permission.BLUETOOTH)
                        }
                        bluetoothPermissions.launch(permissions)
                    }

                    app.openhealth.ui.screens.devices.DevicePermissionRequest.HEALTH_CONNECT ->
                        healthPermissions.launch(
                            app.openhealth.android.activity.AndroidHealthBus.readPermissions(),
                        )

                    app.openhealth.ui.screens.devices.DevicePermissionRequest
                        .HEALTH_CONNECT_HISTORY,
                    ->
                        healthPermissions.launch(
                            app.openhealth.android.activity.AndroidHealthBus
                                .readPermissionsWithHistory(),
                        )

                    null -> Unit
                }
            }
            val openFit = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) {
                    viewModel.suppressLockForExternalActivity()
                    viewModel.importFit(uri)
                }
            }
            val model = state.devices
            if (model == null) {
                Loading()
            } else {
                DevicesScreen(
                    model = model,
                    onBack = {
                        viewModel.closeDevices()
                        nav.popBackStack()
                    },
                    onToggleSteps = viewModel::toggleStepTracking,
                    onCorrectSteps = viewModel::correctTodaySteps,
                    onExcludeToday = viewModel::excludeTodayFromSteps,
                    onRequestHealthConnect = viewModel::onHealthConnectRequested,
                    onSyncHealthConnect = { backfill -> viewModel.syncHealthConnect(backfill) },
                    onImportGarmin = { openFit.launch(arrayOf("*/*")) },
                    onScan = viewModel::scanForDevices,
                    onStopScan = viewModel::stopScanForDevices,
                    onPair = viewModel::pairDevice,
                    onUnpair = viewModel::unpairDevice,
                    onConnect = viewModel::connectDevice,
                    onMovePriority = viewModel::moveSourcePriority,
                    onSelectPriorityType = viewModel::selectPriorityType,
                    onToggleWatchLink = viewModel::toggleWatchLink,
                )
            }
        }
        page<TimelineRoute> {
            val timeline = state.timeline
            if (timeline != null) {
                TimelineScreen(
                    model = timeline,
                    onBack = { nav.popBackStack() },
                    onFilter = viewModel::setTimelineFilter,
                    onDelete = viewModel::deleteTimelineRow,
                    onExclude = viewModel::excludeFromTrends,
                    onLogNote = { viewModel.openQuickAdd(QuickAction.NOTE) },
                    onLoadMore = viewModel::loadMoreTimeline,
                )
            }
        }
        page<ReviewRoute> {
            LaunchedEffect(Unit) { viewModel.openReview() }
            val review = state.review
            if (review == null) {
                Loading()
            } else {
                ReviewScreen(
                    model = review,
                    onBack = {
                        viewModel.closeReview()
                        nav.popBackStack()
                    },
                    onAction = { row, action ->
                        if (action.action ==
                            app.openhealth.ui.screens.review.ReviewAction.EDIT
                        ) {
                            viewModel.closeReview()
                            nav.navigate(TimelineRoute)
                        } else {
                            viewModel.answerReview(row, action)
                        }
                    },
                )
            }
        }
        page<ProgrammesRoute> {
            ProgrammesScreen(
                model = state.programmes ?: return@page Loading(),
                onBack = {
                    viewModel.closeProgrammes()
                    nav.popBackStack()
                },
                onEdit = viewModel::editProgramme,
                onCloseEditor = viewModel::closeProgrammeEditor,
                onSave = viewModel::saveProgramme,
                onActivate = viewModel::activateProgramme,
                onArchive = viewModel::archiveProgramme,
            )
        }
        page<TrashRoute> {
            TrashScreen(
                items = state.trash,
                onBack = { nav.popBackStack() },
                onRestore = viewModel::restoreTombstone,
                onPurge = viewModel::purgeTombstone,
            )
        }
    }
    QuickAddSheet(
        visible = state.quickAdd.visible,
        mode = state.quickAdd.mode,
        modules = state.preferences.modules,
        allowWeight = state.preferences.displayPolicy.shows(
            app.openhealth.core.preferences.SensitiveMetric.WEIGHT,
        ),
        recent = state.recent,
        note = state.quickAdd.note,
        waterMl = state.quickAdd.waterMl,
        weight = state.quickAdd.weight,
        whenDate = state.quickAdd.whenDate,
        whenHour = state.quickAdd.whenHour,
        saving = state.quickAdd.saving,
        canSave = state.quickAdd.canSave,
        invalid = state.quickAdd.invalid,
        weightUnit = stringResource(
            if (state.profile?.units == "imperial") {
                UiR.string.unit_pounds
            } else {
                UiR.string.unit_kg
            },
        ),
        onDismiss = viewModel::closeQuickAdd,
        onSelect = quickAction,
        onBack = viewModel::quickAddBack,
        onNoteChange = viewModel::onQuickAddNote,
        onWaterChange = viewModel::onQuickAddWater,
        onWeightChange = viewModel::onQuickAddWeight,
        onWhenDate = { viewModel.onQuickAddWhen(it, state.quickAdd.whenHour) },
        onWhenHour = { viewModel.onQuickAddWhen(state.quickAdd.whenDate, it) },
        onSave = viewModel::saveQuickAdd,
        onRepeat = viewModel::repeat,
    )
    if (state.quickVital) {
        AddReadingSheet(
            visible = true,
            initialType = null,
            imperial = state.profile?.units == "imperial",
            homeSlot = null,
            onDismiss = viewModel::closeQuickVital,
            onSave = { draft ->
                viewModel.closeQuickVital()
                viewModel.saveVitalReading(draft)
            },
        )
    }
    val showKcal = state.preferences.displayPolicy.shows(
        app.openhealth.core.preferences.SensitiveMetric.CALORIES,
    )
    state.foodSearch?.let { search ->
        FoodSearchSheet(
            model = search,
            showKcal = showKcal,
            onDismiss = viewModel::closeNutritionSheets,
            onQuery = viewModel::searchFoods,
            onSelect = viewModel::selectFood,
            onTemplate = viewModel::logTemplate,
            onRenameTemplate = viewModel::renameMealTemplate,
            onSearchOnline = viewModel::searchFoodsOnline,
            onDeleteTemplate = viewModel::deleteMealTemplate,
            onMeal = viewModel::selectFoodMeal,
            onScan = {
                viewModel.closeNutritionSheets()
                viewModel.startBarcode()
                nav.navigate(BarcodeRoute)
            },
            onCreateFood = {
                viewModel.closeNutritionSheets()
                viewModel.openFoodEditor(null)
                nav.navigate(FoodEditorRoute())
            },
            onCreateRecipe = {
                viewModel.closeNutritionSheets()
                viewModel.openRecipeEditor(null)
                nav.navigate(FoodEditorRoute(recipe = true))
            },
            onQuickCalories = viewModel::openQuickCalories,
        )
    }
    state.portion?.let { portion ->
        PortionSheet(
            model = portion,
            showKcal = showKcal,
            onDismiss = viewModel::closeNutritionSheets,
            onMeal = viewModel::selectFoodMeal,
            onLog = viewModel::logPortion,
            onEditRecipe = {
                val id = portion.food.id
                viewModel.closeNutritionSheets()
                viewModel.openRecipeEditor(id)
                nav.navigate(FoodEditorRoute(id, recipe = true))
            },
        )
    }
    state.entryDetail?.let { entry ->
        EntrySheet(
            model = entry,
            showKcal = showKcal,
            onDismiss = viewModel::closeNutritionSheets,
            onEdit = viewModel::editEntry,
            onDelete = { viewModel.deleteEntry(entry.id) },
        )
    }
    state.waterSheet?.let { water ->
        WaterSheet(
            model = water,
            onDismiss = viewModel::closeNutritionSheets,
            onLog = viewModel::logWater,
            onAdd = viewModel::addWaterContainer,
            onDelete = viewModel::deleteWaterContainer,
        )
    }
    state.targetsSheet?.let { targets ->
        TargetsSheet(
            model = targets,
            onDismiss = viewModel::closeNutritionSheets,
            onSave = viewModel::saveTargets,
        )
    }
    state.fastingSheet?.let { fasting ->
        FastingSheet(
            model = fasting,
            onDismiss = viewModel::closeNutritionSheets,
            onToggle = viewModel::setFastingEnabled,
            onHours = viewModel::setFastingHours,
            onStart = viewModel::startFast,
            onEnd = viewModel::endFast,
        )
    }
    if (state.quickCalories) {
        QuickCaloriesSheet(
            showKcal = showKcal,
            onDismiss = viewModel::closeNutritionSheets,
            onSave = viewModel::saveQuickCalories,
        )
    }
    state.photoCompare?.let { compare ->
        PhotoCompareSheet(model = compare, onDismiss = viewModel::closePhotoCompare)
    }
}

@Composable
private fun RootFrame(
    index: Int,
    date: LocalDate,
    nav: NavHostController,
    onSelectTab: (Int) -> Unit,
    onQuickAdd: () -> Unit,
    onSettings: () -> Unit = { nav.navigate(SettingsRoute) },
    onDateClick: () -> Unit = { nav.navigate(TimelineRoute) },
    content: @Composable () -> Unit,
) {
    OhRootShell(
        appName = stringResource(R.string.app_name),
        dateLabel = app.openhealth.ui.screens.common.mediumDate(date),
        quickAddLabel = stringResource(UiR.string.quick_title),
        settingsLabel = stringResource(UiR.string.settings_title),
        tabs = tabs(),
        selectedIndex = index,
        onSelect = onSelectTab,
        onQuickAdd = onQuickAdd,
        onSettings = onSettings,
        onDateClick = onDateClick,
        dateActionLabel = stringResource(UiR.string.timeline_title),
    ) {
        content()
    }
}

@Composable
private fun tabs(): List<OhTabItem> = listOf(
    OhTabItem(stringResource(UiR.string.nav_today), OhIcons.today),
    OhTabItem(stringResource(UiR.string.nav_vitals), OhIcons.vitals),
    OhTabItem(stringResource(UiR.string.nav_train), OhIcons.train, raised = true),
    OhTabItem(stringResource(UiR.string.nav_nutrition), OhIcons.nutrition),
    OhTabItem(stringResource(UiR.string.nav_stats), OhIcons.stats),
)

@Composable
private fun Loading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(UiR.string.action_loading),
            style = OhTheme.type.footnote,
            color = OhTheme.colors.label2,
        )
    }
}

/**
 * The startup error. It stands on its own (the activity shows it before the container
 * exists), so it brings its own theme, and that theme follows the system rather than
 * pinning dark over a light device (`DESIGN.md` §12).
 */
@Composable
fun StartupErrorScreen(onRetry: () -> Unit = {}) {
    OhTheme(dark = isSystemInDarkTheme()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OhTheme.colors.bg)
                .padding(OhTheme.space.s7),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.startup_error_title),
                    style = OhTheme.type.title3,
                    color = OhTheme.colors.label,
                )
                Spacer(Modifier.height(OhTheme.space.s3))
                Text(
                    text = stringResource(R.string.startup_error_body),
                    style = OhTheme.type.footnote,
                    color = OhTheme.colors.label2,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Spacer(Modifier.height(OhTheme.space.s7))
                app.openhealth.ui.components.OhButton(
                    text = stringResource(R.string.startup_error_retry),
                    onClick = onRetry,
                )
            }
        }
    }
}

@Composable
private fun SystemBars(dark: Boolean) {
    val view = LocalView.current
    val context = LocalContext.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = context.findActivity() ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
}

private fun Context.findActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}

/**
 * Page transitions (`DESIGN.md` §6.9, §11.5). Going deeper, the new page slides in from
 * the inline end (380 ms) while the page beneath drifts back 28 % and dims; going back
 * reverses it (340 ms) and the page you leave slides off the end. Switching between
 * the five peer tabs is a plain cross-fade, never a slide, because they are not a
 * hierarchy. Only transform and opacity animate; reduced motion makes every duration
 * zero.
 */
private class PageTransitions(private val motion: OhMotion, private val rtl: Boolean) {
    private val sign = if (rtl) -1 else 1

    private fun <T> spec(ms: Int) = tween<T>(motion.duration(ms), easing = motion.pageEase)

    private fun isTab(entry: NavBackStackEntry): Boolean = TAB_ROUTES.any {
        entry.destination.hasRoute(it::class)
    }

    private fun peers(from: NavBackStackEntry, to: NavBackStackEntry) = isTab(from) && isTab(to)

    fun enter(from: NavBackStackEntry, to: NavBackStackEntry): EnterTransition =
        if (peers(from, to)) {
            fadeIn(spec(motion.med))
        } else {
            slideInHorizontally(spec(motion.pagePush)) { it * sign }
        }

    fun exit(from: NavBackStackEntry, to: NavBackStackEntry): ExitTransition =
        if (peers(from, to)) {
            fadeOut(spec(motion.med))
        } else {
            slideOutHorizontally(spec(motion.pagePush)) { -it * UNDER_SHIFT_PERCENT / PERCENT * sign } +
                fadeOut(spec(motion.pagePush), targetAlpha = UNDER_DIM)
        }

    fun popEnter(from: NavBackStackEntry, to: NavBackStackEntry): EnterTransition =
        if (peers(from, to)) {
            fadeIn(spec(motion.med))
        } else {
            slideInHorizontally(spec(motion.pagePop)) { -it * UNDER_SHIFT_PERCENT / PERCENT * sign } +
                fadeIn(spec(motion.pagePop), initialAlpha = UNDER_DIM)
        }

    fun popExit(from: NavBackStackEntry, to: NavBackStackEntry): ExitTransition =
        if (peers(from, to)) {
            fadeOut(spec(motion.med))
        } else {
            slideOutHorizontally(spec(motion.pagePop)) { it * sign }
        }

    private companion object {
        const val UNDER_SHIFT_PERCENT = 28
        const val PERCENT = 100
        const val UNDER_DIM = 0.7f
    }
}

private val TAB_ROUTES = listOf(
    TodayRoute,
    VitalsRoute,
    TrainRoute,
    NutritionRoute,
    StatsRoute,
)

/** A restored live route with no open session: say so and leave, rather than spin. */
@Composable
private fun SessionEnded(onBack: () -> Unit) {
    app.openhealth.ui.screens.common.OhScreen(
        modifier = Modifier.windowInsetsPadding(
            androidx.compose.foundation.layout.WindowInsets.statusBars,
        ),
    ) {
        app.openhealth.ui.screens.common.OhSectionTitle(
            stringResource(UiR.string.train_no_open_title),
        )
        Text(
            text = stringResource(UiR.string.train_no_open_body),
            style = OhTheme.type.footnote,
            color = OhTheme.colors.label2,
        )
        app.openhealth.ui.components.OhButton(
            text = stringResource(UiR.string.train_no_open_action),
            onClick = onBack,
        )
    }
}

/**
 * `POST_NOTIFICATIONS` at the point of use (`Tech-Stack.md` §8): the rest timer's
 * ongoing notification is the only notification the session needs, and the prompt is
 * asked when the person first opens a live session, never at launch.
 */
@Composable
private fun AskNotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {},
    )
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
