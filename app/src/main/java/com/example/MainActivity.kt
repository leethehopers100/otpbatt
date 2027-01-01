package com.example

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.BangiSeedData
import com.example.data.BattOpsRepository
import com.example.data.BranchSettings
import com.example.data.DailyJob
import com.example.data.DemoDataSeeder
import com.example.data.JobType
import com.example.data.LocalBattOpsDatabase
import com.example.data.LocalBattOpsRepository
import com.example.data.ReportFormatter
import com.example.data.RiderCumulativeSummary
import com.example.data.RiderDailySales
import com.example.data.RiderProfile
import com.example.data.ScrapItem
import com.example.data.SecondHandItem
import com.example.data.StockItem
import com.example.data.StockSubTab
import com.example.data.UiState
import com.example.data.AppThemeMode
import com.example.data.WarrantyClaim
import com.example.data.WarrantyClaimStatus
import com.example.ui.AiSupportViewModel
import com.example.ui.BattOpsViewModel
import com.example.ui.components.ActiveDateBar
import com.example.ui.components.ApkPasswordDialog
import com.example.ui.components.AppLockedScreen
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.BranchManagerDialog
import com.example.ui.components.BuyDialog
import com.example.ui.components.CompleteWarrantyClaimDialog
import com.example.ui.components.CustomerWarrantyLookupDialog
import com.example.ui.components.DevelopControlDialog
import com.example.ui.components.DeveloperLockedBanner
import com.example.ui.components.ElectricBatteryIntroOverlay
import com.example.ui.components.ElectricTabIconFrame
import com.example.ui.components.TabIconMotion
import com.example.ui.components.EmployerAuthDialog
import com.example.ui.components.buildCompletedWarrantyJobNote
import com.example.ui.components.JobEntryDialog
import com.example.ui.components.ManageRidersDialog
import com.example.ui.components.MonthlyReportDialog
import com.example.ui.components.PastJobReportDialog
import com.example.ui.components.ReceiptReadyDialog
import com.example.ui.components.RiderDialog
import com.example.ui.components.ScrapDialog
import com.example.ui.components.SecondHandDialog
import com.example.ui.components.ShareReportDialog
import com.example.ui.components.SimpleListImportDialog
import com.example.ui.components.StockImportDialog
import com.example.ui.components.StockMovementDialog
import com.example.ui.components.StockSkuDialog
import com.example.ui.components.StyledBottomNavBar
import com.example.ui.components.WarrantyImportDialog
import com.example.ui.screens.AiSupportScreen
import com.example.ui.screens.AppTutorialScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EmployerScreen
import com.example.ui.screens.JobsScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.RidersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StockScreen
import com.example.ui.screens.WarrantyClaimDialog
import com.example.ui.screens.WarrantyScreen
import com.example.ui.theme.AppTemplate
import com.example.ui.theme.BattOpsTheme
import com.example.ui.theme.CautionAmber600
import com.example.ui.theme.ChargeEmerald600
import com.example.ui.theme.DashboardLayoutStyle
import com.example.ui.theme.NavBarStyle
import com.example.ui.theme.ReceiptPaperSize
import com.example.ui.theme.ReceiptTemplate
import com.example.ui.theme.ScrapCrimson600
import com.example.util.ApkShareHelper
import com.example.util.AppLockManager
import com.example.util.AppUpdateInfo
import com.example.util.BuyTransactionRecord
import com.example.util.BuyTransactionStore
import com.example.util.BuyTransactionType
import com.example.util.ExcelExportHelper
import com.example.util.ScrapClearStore
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null,
    val selectedDrawableRes: Int? = null,
    val unselectedDrawableRes: Int? = null
) {
    OVERVIEW(R.string.nav_overview, Icons.Filled.Assessment, Icons.Outlined.Assessment),
    JOBS(
        R.string.nav_jobs,
        selectedDrawableRes = R.drawable.ic_jobs_crossed_wrench,
        unselectedDrawableRes = R.drawable.ic_jobs_crossed_wrench_outlined
    ),
    STOCK(R.string.nav_stock, Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    WARRANTY(R.string.nav_warranty, Icons.Filled.VerifiedUser, Icons.Outlined.VerifiedUser),
    RIDERS(R.string.nav_riders, Icons.Filled.People, Icons.Outlined.People)
}

@Composable
private fun AppTabIcon(tab: AppTab, selected: Boolean) {
    val phaseOffset = remember(tab) { tab.ordinal * 0.25f }
    val motion = remember(tab) {
        when (tab) {
            AppTab.OVERVIEW -> TabIconMotion.OVERVIEW
            AppTab.JOBS -> TabIconMotion.JOBS
            AppTab.STOCK -> TabIconMotion.STOCK
            AppTab.WARRANTY -> TabIconMotion.WARRANTY
            AppTab.RIDERS -> TabIconMotion.RIDERS
        }
    }
    val drawableRes = if (selected) tab.selectedDrawableRes else tab.unselectedDrawableRes
    ElectricTabIconFrame(
        selected = selected,
        motion = motion,
        phaseOffset = phaseOffset
    ) {
        if (drawableRes != null) {
            Icon(
                painter = painterResource(id = drawableRes),
                contentDescription = stringResource(id = tab.labelRes),
                modifier = Modifier.size(24.dp)
            )
        } else {
            val vector = if (selected) tab.selectedIcon else tab.unselectedIcon
            if (vector != null) {
                Icon(
                    imageVector = vector,
                    contentDescription = stringResource(id = tab.labelRes)
                )
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefs = remember(context) {
                context.getSharedPreferences(SESSION_PREFS_NAME, Context.MODE_PRIVATE)
            }
            var themeMode by remember {
                mutableStateOf(AppThemeMode.fromRaw(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)))
            }
            var appTemplate by remember {
                mutableStateOf(AppTemplate.fromRaw(prefs.getString(KEY_APP_TEMPLATE, AppTemplate.NEURAL_CYAN.name)))
            }
            var dashboardStyle by remember {
                mutableStateOf(DashboardLayoutStyle.fromRaw(prefs.getString(KEY_DASHBOARD_STYLE, DashboardLayoutStyle.NEURAL_DONUT.name)))
            }
            var navBarStyle by remember {
                mutableStateOf(NavBarStyle.fromRaw(prefs.getString(KEY_NAV_BAR_STYLE, NavBarStyle.FLOATING_PILL.name)))
            }
            var receiptTemplate by remember {
                mutableStateOf(ReceiptTemplate.fromRaw(prefs.getString(KEY_RECEIPT_TEMPLATE, ReceiptTemplate.CLASSIC_GRADIENT.name)))
            }
            var receiptPaperSize by remember {
                mutableStateOf(ReceiptPaperSize.fromRaw(prefs.getString(KEY_RECEIPT_PAPER_SIZE, ReceiptPaperSize.COMPACT.name)))
            }
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            var showElectricIntro by remember { mutableStateOf(true) }
            BattOpsTheme(darkTheme = darkTheme, template = appTemplate) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AppContent(
                        themeMode = themeMode,
                        appTemplate = appTemplate,
                        dashboardStyle = dashboardStyle,
                        navBarStyle = navBarStyle,
                        receiptTemplate = receiptTemplate,
                        receiptPaperSize = receiptPaperSize,
                        onSelectThemeMode = { mode ->
                            themeMode = mode
                            prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
                        },
                        onSelectAppTemplate = { tpl ->
                            appTemplate = tpl
                            prefs.edit().putString(KEY_APP_TEMPLATE, tpl.name).apply()
                        },
                        onSelectDashboardStyle = { style ->
                            dashboardStyle = style
                            prefs.edit().putString(KEY_DASHBOARD_STYLE, style.name).apply()
                        },
                        onSelectNavBarStyle = { style ->
                            navBarStyle = style
                            prefs.edit().putString(KEY_NAV_BAR_STYLE, style.name).apply()
                        },
                        onSelectReceiptTemplate = { tpl ->
                            receiptTemplate = tpl
                            prefs.edit().putString(KEY_RECEIPT_TEMPLATE, tpl.name).apply()
                        },
                        onSelectReceiptPaperSize = { size ->
                            receiptPaperSize = size
                            prefs.edit().putString(KEY_RECEIPT_PAPER_SIZE, size.name).apply()
                        }
                    )
                    AnimatedVisibility(
                        visible = showElectricIntro,
                        exit = fadeOut(animationSpec = tween(420)) + scaleOut(
                            targetScale = 1.06f,
                            animationSpec = tween(420)
                        )
                    ) {
                        ElectricBatteryIntroOverlay(
                            onFinished = { showElectricIntro = false }
                        )
                    }
                }
            }
        }
    }
}

private const val SESSION_PREFS_NAME = "battops_session"
private const val KEY_IS_TRIAL_MODE = "is_trial_mode"
private const val KEY_THEME_MODE = "app_theme_mode"
private const val KEY_APP_TEMPLATE = "app_style_template"
private const val KEY_DASHBOARD_STYLE = "dashboard_layout_style"
private const val KEY_NAV_BAR_STYLE = "nav_bar_style"
private const val KEY_RECEIPT_TEMPLATE = "pdf_receipt_template"
private const val KEY_RECEIPT_PAPER_SIZE = "pdf_receipt_paper_size"
private const val KEY_TUTORIAL_SEEN = "app_tutorial_seen_v1"
private const val TRIAL_USER_ID = "local_trial"

@Composable
private fun AppContent(
    themeMode: AppThemeMode,
    appTemplate: AppTemplate,
    dashboardStyle: DashboardLayoutStyle,
    navBarStyle: NavBarStyle,
    receiptTemplate: ReceiptTemplate,
    receiptPaperSize: ReceiptPaperSize,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAppTemplate: (AppTemplate) -> Unit,
    onSelectDashboardStyle: (DashboardLayoutStyle) -> Unit,
    onSelectNavBarStyle: (NavBarStyle) -> Unit,
    onSelectReceiptTemplate: (ReceiptTemplate) -> Unit,
    onSelectReceiptPaperSize: (ReceiptPaperSize) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefs = remember(context) {
        context.getSharedPreferences(SESSION_PREFS_NAME, Context.MODE_PRIVATE)
    }
    val db = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }
    val cachedLockState = remember(context) { AppLockManager.loadCached(context) }
    val lockState by remember(context, db) {
        AppLockManager.observeLockState(context, db)
    }.collectAsStateWithLifecycle(initialValue = cachedLockState)

    var isTrialMode by remember { mutableStateOf(prefs.getBoolean(KEY_IS_TRIAL_MODE, false)) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isSigningInDeveloper by remember { mutableStateOf(false) }
    var lockAuthError by remember { mutableStateOf<String?>(null) }
    var showGlobalDevelopDialog by remember { mutableStateOf(false) }
    var showAppUpdateDialog by remember { mutableStateOf(false) }
    var isUpdatingLock by remember { mutableStateOf(false) }
    var isPublishingUpdate by remember { mutableStateOf(false) }
    var isSharingApk by remember { mutableStateOf(false) }

    val isDeveloper = AppLockManager.isDeveloperUser(currentUser)

    val localDb = remember(context) { LocalBattOpsDatabase.getInstance(context) }

    fun setTrial(enabled: Boolean) {
        isTrialMode = enabled
        prefs.edit().putBoolean(KEY_IS_TRIAL_MODE, enabled).apply()
    }

    LaunchedEffect(Unit) {
        if (isTrialMode && currentUser == null) {
            DemoDataSeeder.ensureDemoReady(context, localDb, TRIAL_USER_ID)
        }
    }

    val triggerShareApk: () -> Unit = {
        if (!isSharingApk) {
            isSharingApk = true
            scope.launch {
                val result = ApkShareHelper.shareAppApk(context)
                isSharingApk = false
                result.onSuccess { info ->
                    if (info.hasSplitApks) {
                        Toast.makeText(
                            context,
                            "Shared base APK (${ApkShareHelper.formatFileSize(info.fileSizeBytes)}).",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "Unable to share app APK.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null && isTrialMode) {
                setTrial(false)
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (lockState.isLocked && !isDeveloper) {
        AppLockedScreen(
            lockState = lockState,
            signedInEmail = currentUser?.email,
            isSigningIn = isSigningInDeveloper,
            errorMessage = lockAuthError,
            onDeveloperSignIn = {
                isSigningInDeveloper = true
                lockAuthError = null
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onAuthSuccess = {
                        isSigningInDeveloper = false
                        val signedIn = Firebase.auth.currentUser
                        currentUser = signedIn
                        if (!AppLockManager.isDeveloperUser(signedIn)) {
                            lockAuthError = "Access denied. Only the Developer Google account can unlock."
                        } else {
                            lockAuthError = null
                            setTrial(false)
                        }
                    },
                    onAuthError = { err ->
                        isSigningInDeveloper = false
                        lockAuthError = err
                    },
                    onAuthCancelled = {
                        isSigningInDeveloper = false
                    }
                )
            },
            onSignOut = {
                lockAuthError = null
                setTrial(false)
                signOutUser(credentialManager, scope)
            }
        )
        return
    }

    val user = currentUser
    val showDeveloperBanner = lockState.isLocked && isDeveloper

    Column(modifier = Modifier.fillMaxSize()) {
        if (showDeveloperBanner) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ScrapCrimson600)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                DeveloperLockedBanner(
                    onClick = { showGlobalDevelopDialog = true }
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (showDeveloperBanner) {
                        Modifier.consumeWindowInsets(WindowInsets.statusBars)
                    } else {
                        Modifier
                    }
                )
        ) {
            when {
                user != null -> {
                    key(user.uid) {
                        AuthenticatedApp(
                            currentUserId = user.uid,
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName ?: "Manager",
                            isTrialMode = false,
                            themeMode = themeMode,
                            appTemplate = appTemplate,
                            dashboardStyle = dashboardStyle,
                            navBarStyle = navBarStyle,
                            receiptTemplate = receiptTemplate,
                            receiptPaperSize = receiptPaperSize,
                            isSharingApk = isSharingApk,
                            isAppLocked = lockState.isLocked,
                            latestUpdateInfo = lockState.updateInfo,
                            onCheckForUpdates = { showAppUpdateDialog = true },
                            onOpenDevelopControls = { showGlobalDevelopDialog = true },
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectAppTemplate = onSelectAppTemplate,
                            onSelectDashboardStyle = onSelectDashboardStyle,
                            onSelectNavBarStyle = onSelectNavBarStyle,
                            onSelectReceiptTemplate = onSelectReceiptTemplate,
                            onSelectReceiptPaperSize = onSelectReceiptPaperSize,
                            onExitTrial = {}
                        )
                    }
                }
                isTrialMode -> {
                    key(TRIAL_USER_ID) {
                        AuthenticatedApp(
                            currentUserId = TRIAL_USER_ID,
                            userEmail = "Demo Mode • resets on exit",
                            userDisplayName = "Demo",
                            isTrialMode = true,
                            themeMode = themeMode,
                            appTemplate = appTemplate,
                            dashboardStyle = dashboardStyle,
                            navBarStyle = navBarStyle,
                            receiptTemplate = receiptTemplate,
                            receiptPaperSize = receiptPaperSize,
                            isSharingApk = isSharingApk,
                            isAppLocked = lockState.isLocked,
                            latestUpdateInfo = lockState.updateInfo,
                            onCheckForUpdates = { showAppUpdateDialog = true },
                            onOpenDevelopControls = { showGlobalDevelopDialog = true },
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectAppTemplate = onSelectAppTemplate,
                            onSelectDashboardStyle = onSelectDashboardStyle,
                            onSelectNavBarStyle = onSelectNavBarStyle,
                            onSelectReceiptTemplate = onSelectReceiptTemplate,
                            onSelectReceiptPaperSize = onSelectReceiptPaperSize,
                            onExitTrial = {
                                scope.launch {
                                    DemoDataSeeder.wipeAllDemoRows(context, localDb, TRIAL_USER_ID)
                                    setTrial(false)
                                }
                            }
                        )
                    }
                }
                else -> {
                    AuthScreen(
                        onAuthSuccess = {
                            scope.launch {
                                DemoDataSeeder.wipeAllDemoRows(context, localDb, TRIAL_USER_ID)
                            }
                            setTrial(false)
                            currentUser = Firebase.auth.currentUser
                        },
                        onStartTrial = {
                            scope.launch {
                                DemoDataSeeder.seedFreshDemo(context, localDb, TRIAL_USER_ID)
                                setTrial(true)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showGlobalDevelopDialog) {
        DevelopControlDialog(
            lockState = lockState,
            isDeveloper = isDeveloper,
            isUpdatingLock = isUpdatingLock,
            isPublishingUpdate = isPublishingUpdate,
            onDismiss = { showGlobalDevelopDialog = false },
            onToggleLock = { lock, message ->
                if (!isUpdatingLock) {
                    isUpdatingLock = true
                    scope.launch {
                        val result = AppLockManager.setAppLocked(
                            context = context,
                            db = db,
                            isLocked = lock,
                            lockMessage = message
                        )
                        isUpdatingLock = false
                        result.onSuccess {
                            showGlobalDevelopDialog = false
                            Toast.makeText(
                                context,
                                if (lock) "All devices locked immediately." else "All devices unlocked.",
                                Toast.LENGTH_LONG
                            ).show()
                        }.onFailure { err ->
                            Toast.makeText(
                                context,
                                err.message ?: "Failed to update app lock status.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            },
            onPublishUpdate = { versionCode, versionName, notes, url ->
                if (!isPublishingUpdate) {
                    isPublishingUpdate = true
                    scope.launch {
                        val result = AppLockManager.publishUpdateInfo(
                            context = context,
                            db = db,
                            currentLockState = lockState,
                            latestVersionCode = versionCode,
                            latestVersionName = versionName,
                            updateNotes = notes,
                            updateUrl = url
                        )
                        isPublishingUpdate = false
                        result.onSuccess { saved ->
                            Toast.makeText(
                                context,
                                "Update notice published (v${saved.latestVersionName} • Build ${saved.latestVersionCode}).",
                                Toast.LENGTH_LONG
                            ).show()
                        }.onFailure { err ->
                            Toast.makeText(
                                context,
                                err.message ?: "Failed to publish update notice.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        )
    }

    if (showAppUpdateDialog) {
        AppUpdateDialog(
            onFetchUpdateInfo = { AppLockManager.fetchUpdateInfo(context, db) },
            initialUpdateInfo = lockState.updateInfo,
            onDismiss = { showAppUpdateDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String,
    isTrialMode: Boolean,
    themeMode: AppThemeMode,
    appTemplate: AppTemplate,
    dashboardStyle: DashboardLayoutStyle,
    navBarStyle: NavBarStyle,
    receiptTemplate: ReceiptTemplate,
    receiptPaperSize: ReceiptPaperSize,
    isSharingApk: Boolean,
    isAppLocked: Boolean,
    latestUpdateInfo: AppUpdateInfo,
    onCheckForUpdates: () -> Unit,
    onOpenDevelopControls: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAppTemplate: (AppTemplate) -> Unit,
    onSelectDashboardStyle: (DashboardLayoutStyle) -> Unit,
    onSelectNavBarStyle: (NavBarStyle) -> Unit,
    onSelectReceiptTemplate: (ReceiptTemplate) -> Unit,
    onSelectReceiptPaperSize: (ReceiptPaperSize) -> Unit,
    onExitTrial: () -> Unit
) {
    val vm: BattOpsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "Missing APPLICATION_KEY" }
                val dataSource = if (isTrialMode) {
                    LocalBattOpsRepository(LocalBattOpsDatabase.getInstance(app))
                } else {
                    val dbId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(dbId)
                    BattOpsRepository(db)
                }
                BattOpsViewModel(dataSource, currentUserId)
            }
        }
    )
    val aiSupportVm: AiSupportViewModel = viewModel(
        key = "${currentUserId}_ai_support"
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val branchesState by vm.branchesState.collectAsStateWithLifecycle()
    val jobsState by vm.jobsState.collectAsStateWithLifecycle()
    val stockState by vm.stockState.collectAsStateWithLifecycle()
    val movementsState by vm.movementsState.collectAsStateWithLifecycle()
    val secondHandState by vm.secondHandState.collectAsStateWithLifecycle()
    val scrapState by vm.scrapState.collectAsStateWithLifecycle()
    val riderProfilesState by vm.riderProfilesState.collectAsStateWithLifecycle()
    val ridersState by vm.ridersState.collectAsStateWithLifecycle()
    val warrantyClaimsState by vm.warrantyClaimsState.collectAsStateWithLifecycle()
    val activeBranchId by vm.activeBranchId.collectAsStateWithLifecycle()
    val activeDate by vm.activeDate.collectAsStateWithLifecycle()

    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentTab by remember { mutableStateOf(AppTab.OVERVIEW) }
    var stockSubTab by remember { mutableStateOf(StockSubTab.NEW_STOCK) }

    // Modal state
    var showBranchDialog by remember { mutableStateOf(false) }
    var showManageRidersDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showTutorialScreen by remember {
        val prefsLocal = context.getSharedPreferences(SESSION_PREFS_NAME, Context.MODE_PRIVATE)
        mutableStateOf(!prefsLocal.getBoolean(KEY_TUTORIAL_SEEN, false))
    }
    var showAiSupportScreen by remember { mutableStateOf(false) }
    var showEmployerAuthDialog by remember { mutableStateOf(false) }
    var showEmployerScreen by remember { mutableStateOf(false) }
    var showMonthlyDialog by remember { mutableStateOf(false) }
    var editingJob by remember { mutableStateOf<DailyJob?>(null) }
    var jobDialogIsOtherMode by remember { mutableStateOf(false) }
    var preselectedServiceType by remember { mutableStateOf(JobType.TROUBLESHOOT) }
    var showJobDialog by remember { mutableStateOf(false) }
    var showPastReportDialog by remember { mutableStateOf(false) }
    var showBuyDialog by remember { mutableStateOf(false) }
    var showCustomerLookupDialog by remember { mutableStateOf(false) }
    var fabMenuExpanded by remember { mutableStateOf(false) }
    var editingStock by remember { mutableStateOf<StockItem?>(null) }
    var presetStockGroupName by remember { mutableStateOf<String?>(null) }
    var presetStockGroupOrder by remember { mutableStateOf<Long?>(null) }
    var showStockSkuDialog by remember { mutableStateOf(false) }
    var showImportStockDialog by remember { mutableStateOf(false) }
    var preselectedMovementStock by remember { mutableStateOf<StockItem?>(null) }
    var showMovementDialog by remember { mutableStateOf(false) }
    var editingSecondHand by remember { mutableStateOf<SecondHandItem?>(null) }
    var showSecondHandDialog by remember { mutableStateOf(false) }
    var showImportSecondHandDialog by remember { mutableStateOf(false) }
    var editingScrap by remember { mutableStateOf<ScrapItem?>(null) }
    var showScrapDialog by remember { mutableStateOf(false) }
    var showImportScrapDialog by remember { mutableStateOf(false) }
    var editingRiderSummary by remember { mutableStateOf<RiderCumulativeSummary?>(null) }
    var showRiderDialog by remember { mutableStateOf(false) }
    var editingWarrantyClaim by remember { mutableStateOf<WarrantyClaim?>(null) }
    var showWarrantyDialog by remember { mutableStateOf(false) }
    var pendingCompleteClaim by remember { mutableStateOf<WarrantyClaim?>(null) }
    var pendingCompleteClaimExistingId by remember { mutableStateOf<String?>(null) }
    var showImportWarrantyDialog by remember { mutableStateOf(false) }
    var showDevelopPasswordDialog by remember { mutableStateOf(false) }
    var logoTapCount by remember { mutableIntStateOf(0) }
    var lastLogoTapMs by remember { mutableLongStateOf(0L) }

    val pagerState = rememberPagerState(
        initialPage = AppTab.entries.indexOf(currentTab).coerceAtLeast(0),
        pageCount = { AppTab.entries.size }
    )
    LaunchedEffect(pagerState.currentPage) {
        val targetTab = AppTab.entries.getOrNull(pagerState.currentPage) ?: AppTab.OVERVIEW
        if (currentTab != targetTab) {
            fabMenuExpanded = false
            currentTab = targetTab
        }
    }
    val navigateToTab: (AppTab) -> Unit = { tab ->
        fabMenuExpanded = false
        currentTab = tab
        scope.launch {
            pagerState.animateScrollToPage(
                page = tab.ordinal,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    var receiptJobToShare by remember { mutableStateOf<DailyJob?>(null) }
    var receiptPreviewIsNew by remember { mutableStateOf(false) }

    BackHandler(enabled = fabMenuExpanded) {
        fabMenuExpanded = false
    }
    BackHandler(enabled = !fabMenuExpanded && currentTab != AppTab.OVERVIEW) {
        navigateToTab(AppTab.OVERVIEW)
    }

    val isLoading = branchesState is UiState.Loading && jobsState is UiState.Loading && stockState is UiState.Loading
    val rawBranches = (branchesState as? UiState.Success)?.data.orEmpty()
    val branches = remember(rawBranches, activeDate) {
        rawBranches.ifEmpty {
            listOf(
                BranchSettings(
                    id = BangiSeedData.DEFAULT_BRANCH_ID,
                    branchName = "MAIN BRANCH",
                    reportDate = activeDate,
                    reportMonthLabel = ReportFormatter.isoDateToMonthLabel(activeDate)
                )
            )
        }
    }
    val activeBranch = remember(branches, activeBranchId) {
        branches.firstOrNull { it.id == activeBranchId } ?: branches.first()
    }
    val activeBranchExists = remember(rawBranches, activeBranch.id) {
        rawBranches.any { it.id == activeBranch.id }
    }

    fun belongsToActiveBranch(branchId: String): Boolean =
        branchId == activeBranch.id ||
            (branchId.isEmpty() && activeBranch.id == BangiSeedData.DEFAULT_BRANCH_ID)

    val allJobs = (jobsState as? UiState.Success)?.data.orEmpty()
    val allStockItems = (stockState as? UiState.Success)?.data.orEmpty()
    val allMovements = (movementsState as? UiState.Success)?.data.orEmpty()
    val allSecondHandItems = (secondHandState as? UiState.Success)?.data.orEmpty()
    val allScrapItems = (scrapState as? UiState.Success)?.data.orEmpty()
    val allRiderProfiles = (riderProfilesState as? UiState.Success)?.data.orEmpty()
    val allRiders = (ridersState as? UiState.Success)?.data.orEmpty()
    val allWarrantyClaims = (warrantyClaimsState as? UiState.Success)?.data.orEmpty()

    val branchJobs = remember(allJobs, activeBranch.id) { allJobs.filter { belongsToActiveBranch(it.branchId) } }
    val effectiveBranchForMonth = remember(activeBranch, activeDate, branchJobs) {
        ReportFormatter.resolveBranchForMonth(activeBranch, activeDate, branchJobs)
    }
    val branchStockItems = remember(allStockItems, activeBranch.id) { allStockItems.filter { belongsToActiveBranch(it.branchId) } }
    val branchMovements = remember(allMovements, activeBranch.id) { allMovements.filter { belongsToActiveBranch(it.branchId) } }
    val branchSecondHand = remember(allSecondHandItems, activeBranch.id) { allSecondHandItems.filter { belongsToActiveBranch(it.branchId) } }
    val branchScrap = remember(allScrapItems, activeBranch.id) { allScrapItems.filter { belongsToActiveBranch(it.branchId) } }
    val branchRiderProfiles = remember(allRiderProfiles, activeBranch.id) { allRiderProfiles.filter { belongsToActiveBranch(it.branchId) } }
    val workingRiderProfiles = remember(branchRiderProfiles) { branchRiderProfiles.filter { it.isWorking } }
    val branchRiders = remember(allRiders, activeBranch.id) { allRiders.filter { belongsToActiveBranch(it.branchId) } }
    val branchWarrantyClaims = remember(allWarrantyClaims, activeBranch.id) { allWarrantyClaims.filter { belongsToActiveBranch(it.branchId) } }

    val dailyJobs = remember(branchJobs, activeDate) { branchJobs.filter { it.date == activeDate } }
    val riderSummaries = remember(activeBranch.id, branchRiders, branchRiderProfiles, activeDate) {
        ReportFormatter.computeRiderSummaries(
            branchId = activeBranch.id,
            branchRiders = branchRiders,
            branchProfiles = branchRiderProfiles,
            activeDate = activeDate
        )
    }

    val isWorkspaceEmpty = !isLoading && branchJobs.isEmpty() && branchStockItems.isEmpty() && branchRiders.isEmpty() && branchRiderProfiles.isEmpty()

    val isJobSpeedDialTab = currentTab == AppTab.OVERVIEW || currentTab == AppTab.JOBS
    val fabRotation by animateFloatAsState(
        targetValue = if (isJobSpeedDialTab && fabMenuExpanded) 45f else 0f,
        label = "fab_rotation"
    )

    val fabAction: Pair<String, () -> Unit> = when (currentTab) {
        AppTab.OVERVIEW, AppTab.JOBS -> "Add Job or Service" to {
            fabMenuExpanded = !fabMenuExpanded
        }
        AppTab.STOCK -> when (stockSubTab) {
            StockSubTab.NEW_STOCK -> "Add SKU" to {
                editingStock = null
                presetStockGroupName = null
                presetStockGroupOrder = null
                showStockSkuDialog = true
            }
            StockSubTab.MOVEMENTS -> "Stock In" to {
                preselectedMovementStock = branchStockItems.firstOrNull()
                showMovementDialog = true
            }
            StockSubTab.SECOND_HAND -> "Add Size" to {
                editingSecondHand = null
                showSecondHandDialog = true
            }
            StockSubTab.SCRAP -> "Add Scrap" to {
                editingScrap = null
                showScrapDialog = true
            }
        }
        AppTab.RIDERS -> "Log Rider" to {
            editingRiderSummary = null
            showRiderDialog = true
        }
        AppTab.WARRANTY -> "Add Claim" to {
            editingWarrantyClaim = null
            showWarrantyDialog = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        val now = System.currentTimeMillis()
                                        logoTapCount = if (now - lastLogoTapMs > 3000L) 1 else logoTapCount + 1
                                        lastLogoTapMs = now
                                        if (logoTapCount >= 10) {
                                            logoTapCount = 0
                                            showDevelopPasswordDialog = true
                                        }
                                    }
                                    .testTag("top_bar_logo_secret_button")
                            ) {
                                Surface(
                                    color = Color(0xFF0D1323),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_pb_logo),
                                        contentDescription = stringResource(id = R.string.cd_app_logo),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showBranchDialog = true }
                                    .testTag("branch_switcher_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Store,
                                        contentDescription = "Switch branch",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = activeBranch.branchName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDropDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (isTrialMode) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = CautionAmber600.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, CautionAmber600.copy(alpha = 0.45f)),
                                    modifier = Modifier.testTag("trial_local_badge")
                                ) {
                                    Text(
                                        text = "DEMO",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CautionAmber600,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showSettingsScreen = true },
                            modifier = Modifier.testTag("topbar_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    StyledBottomNavBar(
                        style = navBarStyle,
                        items = AppTab.entries,
                        selectedItem = currentTab,
                        itemLabel = { tab -> stringResource(id = tab.labelRes) },
                        itemTag = { tab -> "nav_${tab.name.lowercase()}" },
                        itemIcon = { tab, selected -> AppTabIcon(tab = tab, selected = selected) },
                        onSelect = { tab -> navigateToTab(tab) }
                    )
                }
            },
            floatingActionButton = {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedVisibility(
                        visible = isJobSpeedDialTab && fabMenuExpanded,
                        enter = fadeIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + slideOutVertically { it / 2 }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(16.dp),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        fabMenuExpanded = false
                                        showBuyDialog = true
                                    }
                                    .testTag("fab_option_buy")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShoppingCart,
                                        contentDescription = null,
                                        tint = ChargeEmerald600,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Buy",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(16.dp),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        fabMenuExpanded = false
                                        showPastReportDialog = true
                                    }
                                    .testTag("fab_option_add_report")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Add Report",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(16.dp),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        fabMenuExpanded = false
                                        editingJob = null
                                        preselectedServiceType = JobType.TROUBLESHOOT
                                        jobDialogIsOtherMode = true
                                        showJobDialog = true
                                    }
                                    .testTag("fab_option_add_service")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Build,
                                        contentDescription = null,
                                        tint = CautionAmber600,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Add Service",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(16.dp),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        fabMenuExpanded = false
                                        editingJob = null
                                        jobDialogIsOtherMode = false
                                        showJobDialog = true
                                    }
                                    .testTag("fab_option_add_job")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BatteryChargingFull,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Add Job",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                    FloatingActionButton(
                        onClick = fabAction.second,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("primary_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = fabAction.first,
                            modifier = Modifier.rotate(fabRotation)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navigateToTab(tab)
                                    },
                                    icon = {
                                        AppTabIcon(tab = tab, selected = selected)
                                    },
                                    label = { Text(stringResource(id = tab.labelRes)) }
                                )
                            }
                        }
                    }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    AnimatedVisibility(
                        visible = currentTab != AppTab.STOCK,
                        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            ActiveDateBar(
                                activeDate = activeDate,
                                onPreviousDay = { vm.shiftDate(-1) },
                                onNextDay = { vm.shiftDate(1) },
                                onSelectDate = { vm.selectDate(it) }
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        if (isLoading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 0,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("main_tab_pager")
                            ) { page ->
                                val pageTab = AppTab.entries[page]
                                Box(modifier = Modifier.fillMaxSize()) {
                                    when (pageTab) {
                                        AppTab.OVERVIEW -> OverviewScreen(
                                            settings = effectiveBranchForMonth,
                                            activeDate = activeDate,
                                            jobs = dailyJobs,
                                            allBranchJobs = branchJobs,
                                            stockItems = branchStockItems,
                                            secondHandItems = branchSecondHand,
                                            scrapItems = branchScrap,
                                            riderSummaries = riderSummaries,
                                            isWorkspaceEmpty = isWorkspaceEmpty,
                                            dashboardStyle = dashboardStyle,
                                            onOpenNewJob = {
                                                editingJob = null
                                                jobDialogIsOtherMode = false
                                                showJobDialog = true
                                            },
                                            onOpenOtherJob = {
                                                editingJob = null
                                                preselectedServiceType = JobType.TROUBLESHOOT
                                                jobDialogIsOtherMode = true
                                                showJobDialog = true
                                            },
                                            onOpenServiceType = { serviceType ->
                                                editingJob = null
                                                preselectedServiceType = serviceType
                                                jobDialogIsOtherMode = true
                                                showJobDialog = true
                                            },
                                            onOpenStockIn = {
                                                preselectedMovementStock = branchStockItems.firstOrNull()
                                                showMovementDialog = true
                                            },
                                            onOpenShareReport = { showShareDialog = true },
                                            onEditMonthlyReport = { showMonthlyDialog = true },
                                            onGoToJobs = { navigateToTab(AppTab.JOBS) },
                                            onGoToStock = { navigateToTab(AppTab.STOCK) },
                                            onGoToRiders = { navigateToTab(AppTab.RIDERS) },
                                            onPreviewReceipt = { job ->
                                                receiptPreviewIsNew = false
                                                receiptJobToShare = job
                                            },
                                            onOpenCustomerLookup = {
                                                showCustomerLookupDialog = true
                                            }
                                        )
                                        AppTab.JOBS -> JobsScreen(
                                            jobs = branchJobs,
                                            activeDate = activeDate,
                                            branchName = activeBranch.branchName,
                                            onAddJob = {
                                                editingJob = null
                                                jobDialogIsOtherMode = false
                                                showJobDialog = true
                                            },
                                            onAddService = { serviceType ->
                                                editingJob = null
                                                preselectedServiceType = serviceType
                                                jobDialogIsOtherMode = true
                                                showJobDialog = true
                                            },
                                            onAddReport = {
                                                showPastReportDialog = true
                                            },
                                            onEditJob = { job ->
                                                editingJob = job
                                                jobDialogIsOtherMode = job.parsedJobType != JobType.BATTERY && job.parsedJobType != JobType.SECOND_HAND
                                                if (job.parsedJobType.isService) {
                                                    preselectedServiceType = job.parsedJobType
                                                }
                                                showJobDialog = true
                                            },
                                            onDeleteJob = { job ->
                                                vm.deleteJobSynced(activeBranch, job, branchRiders)
                                            },
                                            onPreviewReceipt = { job ->
                                                receiptPreviewIsNew = false
                                                receiptJobToShare = job
                                            }
                                        )
                                AppTab.STOCK -> StockScreen(
                                    selectedTab = stockSubTab,
                                    onSelectTab = { stockSubTab = it },
                                    stockItems = branchStockItems,
                                    movements = branchMovements,
                                    secondHandItems = branchSecondHand,
                                    scrapItems = branchScrap,
                                    monthLabel = effectiveBranchForMonth.reportMonthLabel,
                                    branchName = activeBranch.branchName,
                                    branchId = activeBranch.id,
                                    activeDate = activeDate,
                                    warrantyClaims = branchWarrantyClaims,
                                    onOpenImportStock = { showImportStockDialog = true },
                                    onAdjustStock = { item, delta -> vm.adjustStock(activeBranch.id, item, delta) },
                                    onStockInItem = { item ->
                                        preselectedMovementStock = item
                                        showMovementDialog = true
                                    },
                                    onEditStockItem = { item ->
                                        editingStock = item
                                        presetStockGroupName = null
                                        presetStockGroupOrder = null
                                        showStockSkuDialog = true
                                    },
                                    onRenameStockItem = { item, newName ->
                                        vm.renameStockItem(activeBranch.id, item, newName)
                                    },
                                    onRenameStockGroup = { oldName, newName ->
                                        vm.renameStockGroup(activeBranch.id, oldName, newName, branchStockItems)
                                    },
                                    onAutoSplitSlashItems = {
                                        vm.autoSplitSlashStockItems(activeBranch.id, branchStockItems)
                                    },
                                    onAddBrandToGroup = { groupName, groupOrder ->
                                        editingStock = null
                                        presetStockGroupName = groupName
                                        presetStockGroupOrder = groupOrder
                                        showStockSkuDialog = true
                                    },
                                    onDeleteStockItem = { item ->
                                        vm.deleteStockItem(item)
                                    },
                                    onMoveStockItem = { item, direction ->
                                        vm.moveStockItem(branchStockItems, item, direction)
                                    },
                                    onMoveStockGroup = { groupName, direction ->
                                        vm.moveStockGroup(branchStockItems, groupName, direction)
                                    },
                                    onAdjustSecondHand = { item, delta -> vm.adjustSecondHand(item, delta) },
                                    onAdjustSecondHandFloating = { item, delta -> vm.adjustSecondHandFloating(activeBranch.id, item, delta) },
                                    onEditSecondHand = { item ->
                                        editingSecondHand = item
                                        showSecondHandDialog = true
                                    },
                                    onOpenImportSecondHand = { showImportSecondHandDialog = true },
                                    onAdjustScrap = { item, delta -> vm.adjustScrap(item, delta) },
                                    onEditScrap = { item ->
                                        editingScrap = item
                                        showScrapDialog = true
                                    },
                                    onOpenImportScrap = { showImportScrapDialog = true },
                                    onClearScrap = { items, dateLabel -> vm.clearBranchScrap(activeBranch.id, items, dateLabel) }
                                )
                                AppTab.RIDERS -> RidersScreen(
                                    riderSummaries = riderSummaries,
                                    activeDate = activeDate,
                                    totalBatterySalesNote = activeBranch.totalBatterySalesNote,
                                    onManageRiders = { showManageRidersDialog = true },
                                    onAddRider = {
                                        editingRiderSummary = null
                                        showRiderDialog = true
                                    },
                                    onEditRider = { summary ->
                                        editingRiderSummary = summary
                                        showRiderDialog = true
                                    },
                                    onDeleteRider = { rider -> vm.deleteRiderDaily(rider.id) },
                                    onToggleWorking = { summary, isWorking ->
                                        val profile = branchRiderProfiles.firstOrNull {
                                            it.id == summary.riderProfileId ||
                                                it.name.equals(summary.riderName, ignoreCase = true)
                                        }
                                        if (profile != null) {
                                            vm.setRiderWorking(activeBranch.id, profile, isWorking)
                                        }
                                    },
                                    jobs = branchJobs,
                                    branchId = activeBranch.id
                                )
                                AppTab.WARRANTY -> WarrantyScreen(
                                    claims = branchWarrantyClaims,
                                    branchName = activeBranch.branchName,
                                    activeDate = activeDate,
                                    onAddClaim = {
                                        editingWarrantyClaim = null
                                        showWarrantyDialog = true
                                    },
                                    onOpenImportWarranty = { showImportWarrantyDialog = true },
                                    onEditClaim = { claim ->
                                        editingWarrantyClaim = claim
                                        showWarrantyDialog = true
                                    },
                                    onUpdateStatus = { claim, newStatus ->
                                        if (newStatus.isCompleted && !claim.parsedStatus.isCompleted) {
                                            pendingCompleteClaim = claim
                                            pendingCompleteClaimExistingId = claim.id
                                        } else {
                                            vm.saveWarrantyClaim(
                                                branchId = activeBranch.id,
                                                claim = claim.copy(status = newStatus.name),
                                                existingId = claim.id
                                            )
                                        }
                                    },
                                    onUpdateClaimType = { claim, newType ->
                                        val nextStockId = if (newType.deductsStock && claim.parsedStatus.isCompleted) {
                                            claim.deductedStockId.ifBlank {
                                                branchStockItems.firstOrNull {
                                                    it.groupName.equals(claim.batterySize, ignoreCase = true) &&
                                                        it.variantName.equals(claim.brandModel, ignoreCase = true)
                                                }?.id.orEmpty()
                                            }
                                        } else {
                                            ""
                                        }
                                        vm.saveWarrantyClaim(
                                            branchId = activeBranch.id,
                                            claim = claim.copy(
                                                claimType = newType.name,
                                                deductedStockId = nextStockId
                                            ),
                                            existingId = claim.id
                                        )
                                    },
                                    onDeleteClaim = { claim -> vm.deleteWarrantyClaim(claim.id) }
                                )
                                    }
                                }
                            }
                        }
                    }
                }
                }
                if (isJobSpeedDialTab && fabMenuExpanded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { fabMenuExpanded = false }
                    )
                }
            }
        }
    }

    // Dialogs
    if (showBranchDialog) {
        BranchManagerDialog(
            branches = branches,
            activeBranchId = activeBranch.id,
            activeDate = activeDate,
            onDismiss = { showBranchDialog = false },
            onSelectBranch = { vm.selectBranch(it) },
            onAddBranch = { name ->
                vm.saveBranch(
                    BranchSettings(
                        branchName = name,
                        reportDate = activeDate,
                        reportMonthLabel = ReportFormatter.isoDateToMonthLabel(activeDate)
                    ),
                    existingId = null,
                    switchToNew = true
                )
            },
            onRenameBranch = { target, newName ->
                val targetExists = rawBranches.any { it.id == target.id }
                vm.saveBranch(
                    target.copy(branchName = newName),
                    existingId = target.id.takeIf { targetExists },
                    switchToNew = false
                )
            },
            onDeleteBranch = { target ->
                val fallback = branches.firstOrNull { it.id != target.id }?.id ?: BangiSeedData.DEFAULT_BRANCH_ID
                vm.deleteBranch(target.id, fallback)
            }
        )
    }

    if (showManageRidersDialog) {
        ManageRidersDialog(
            profiles = branchRiderProfiles,
            branchName = activeBranch.branchName,
            onDismiss = { showManageRidersDialog = false },
            onAddRider = { name -> vm.saveRiderProfile(activeBranch.id, name, null) },
            onRenameRider = { profile, newName -> vm.saveRiderProfile(activeBranch.id, newName, profile.id) },
            onDeleteRider = { profile -> vm.deleteRiderProfile(profile.id, profile.name, activeBranch.id) }
        )
    }

    if (showShareDialog) {
        val scrapClearVersion by ScrapClearStore.version.collectAsStateWithLifecycle()
        val buyTxVersion by BuyTransactionStore.version.collectAsStateWithLifecycle()
        val latestScrapClear = remember(scrapClearVersion, activeBranch.id) {
            ScrapClearStore.getLatestForBranch(context, activeBranch.id)
        }
        val todayBuyTx = remember(buyTxVersion, activeBranch.id, activeDate) {
            BuyTransactionStore.getForBranch(context, activeBranch.id)
                .filter { it.date == activeDate }
        }
        val text = remember(effectiveBranchForMonth, activeDate, dailyJobs, branchStockItems, branchSecondHand, branchScrap, riderSummaries, branchWarrantyClaims, latestScrapClear, todayBuyTx) {
            ReportFormatter.buildWhatsAppReport(
                settings = effectiveBranchForMonth,
                activeDate = activeDate,
                jobs = dailyJobs,
                stockItems = branchStockItems,
                secondHandItems = branchSecondHand,
                scrapItems = branchScrap,
                riderSummaries = riderSummaries,
                warrantyClaims = branchWarrantyClaims,
                lastScrapClearDate = latestScrapClear?.date.orEmpty(),
                lastScrapClearUnits = latestScrapClear?.totalUnits ?: 0L,
                buyTransactions = todayBuyTx
            )
        }
        ShareReportDialog(
            reportText = text,
            onDismiss = { showShareDialog = false },
            onCopied = {
                showShareDialog = false
                scope.launch { snackbarHostState.showSnackbar("Report copied to clipboard") }
            },
            isSharingApk = isSharingApk,
            onShareApk = null,
            onExportExcel = {
                ExcelExportHelper.shareDailyReportCsv(
                    context = context,
                    branchName = activeBranch.branchName,
                    activeDate = activeDate,
                    jobs = dailyJobs,
                    stockItems = branchStockItems,
                    secondHandItems = branchSecondHand,
                    scrapItems = branchScrap,
                    riderSummaries = riderSummaries,
                    warrantyClaims = branchWarrantyClaims,
                    lastScrapClearDate = latestScrapClear?.date.orEmpty(),
                    lastScrapClearUnits = latestScrapClear?.totalUnits ?: 0L,
                    buyTransactions = todayBuyTx
                )
            }
        )
    }

    if (showPastReportDialog) {
        PastJobReportDialog(
            initialDate = activeDate,
            branchName = activeBranch.branchName,
            riderProfiles = branchRiderProfiles,
            onDismiss = { showPastReportDialog = false },
            onSaveReport = { reportDate, riderName, riderProfileId, rows, syncStockAndScrap, syncToRider, updateMonthly ->
                showPastReportDialog = false
                vm.importPastJobsBatch(
                    branch = activeBranch,
                    branchExists = activeBranchExists,
                    reportDate = reportDate,
                    riderName = riderName,
                    riderProfileId = riderProfileId,
                    rows = rows,
                    stockItems = branchStockItems,
                    currentRidersForBranch = branchRiders,
                    riderProfiles = branchRiderProfiles,
                    syncStockAndScrap = syncStockAndScrap,
                    syncToRider = syncToRider,
                    updateMonthlyCounters = updateMonthly
                )
            }
        )
    }

    if (showBuyDialog) {
        BuyDialog(
            initialDate = activeDate,
            branchName = activeBranch.branchName,
            stockItems = branchStockItems,
            scrapItems = branchScrap,
            riderProfiles = branchRiderProfiles,
            onDismiss = { showBuyDialog = false },
            onSaveScrapBuy = { category, qty, amountRm, method, date, custName, custPlate, custPhone, note, deductRider, warrantyMonths ->
                showBuyDialog = false
                vm.recordScrapBuy(
                    branch = activeBranch,
                    scrapItems = branchScrap,
                    categoryName = category,
                    quantity = qty,
                    amountRm = amountRm,
                    paymentMethod = method,
                    date = date,
                    customerName = custName,
                    customerPlate = custPlate,
                    customerPhone = custPhone,
                    note = note,
                    deductRider = deductRider,
                    currentRidersForBranch = branchRiders,
                    onSuccess = { deductedName, deductedAmountRm ->
                        BuyTransactionStore.add(
                            context,
                            BuyTransactionRecord(
                                branchId = activeBranch.id,
                                date = date,
                                type = BuyTransactionType.BUY_SCRAP,
                                itemLabel = category.trim().uppercase(),
                                quantity = qty,
                                amountRm = amountRm,
                                paymentMethod = method,
                                destinationLabel = "Scrap List",
                                customerName = custName,
                                customerPlate = custPlate,
                                customerPhone = custPhone,
                                note = note,
                                deductedRiderName = deductedName,
                                deductedAmountRm = deductedAmountRm,
                                warrantyMonths = warrantyMonths
                            )
                        )
                    }
                )
            },
            onSaveRefund = { dest, stockItem, scrapCat, qty, amountRm, method, date, custName, custPlate, custPhone, note, deductRider, deductRiderJobQty, warrantyMonths ->
                showBuyDialog = false
                val itemLabel = when {
                    dest == com.example.ui.components.RefundDestination.ADD_TO_SCRAP -> scrapCat.trim().uppercase()
                    stockItem != null -> "${stockItem.groupName} ${stockItem.variantName}".trim()
                    else -> "Battery"
                }
                vm.recordCustomerRefund(
                    branch = activeBranch,
                    scrapItems = branchScrap,
                    destination = dest,
                    stockItem = stockItem,
                    scrapCategory = scrapCat,
                    quantity = qty,
                    refundAmountRm = amountRm,
                    paymentMethod = method,
                    date = date,
                    customerName = custName,
                    customerPlate = custPlate,
                    customerPhone = custPhone,
                    note = note,
                    deductRider = deductRider,
                    deductRiderJobQty = deductRiderJobQty,
                    currentRidersForBranch = branchRiders,
                    onSuccess = { deductedName, deductedAmountRm, deductedJobs ->
                        BuyTransactionStore.add(
                            context,
                            BuyTransactionRecord(
                                branchId = activeBranch.id,
                                date = date,
                                type = BuyTransactionType.REFUND,
                                itemLabel = itemLabel,
                                quantity = qty,
                                amountRm = amountRm,
                                paymentMethod = method,
                                destinationLabel = dest.label,
                                customerName = custName,
                                customerPlate = custPlate,
                                customerPhone = custPhone,
                                note = note,
                                deductedRiderName = deductedName,
                                deductedAmountRm = deductedAmountRm,
                                deductedJobs = deductedJobs,
                                warrantyMonths = warrantyMonths
                            )
                        )
                    }
                )
            },
            onSaveExpense = { category, description, amountRm, method, date, deductRider ->
                showBuyDialog = false
                vm.recordShopExpense(
                    branch = activeBranch,
                    category = category,
                    description = description,
                    amountRm = amountRm,
                    paymentMethod = method,
                    date = date,
                    deductRider = deductRider,
                    currentRidersForBranch = branchRiders,
                    onSuccess = { deductedName, deductedAmountRm ->
                        BuyTransactionStore.add(
                            context,
                            BuyTransactionRecord(
                                branchId = activeBranch.id,
                                date = date,
                                type = BuyTransactionType.EXPENSE,
                                itemLabel = category.trim(),
                                quantity = 1L,
                                amountRm = amountRm,
                                paymentMethod = method,
                                destinationLabel = "Shop Expense",
                                note = description,
                                deductedRiderName = deductedName,
                                deductedAmountRm = deductedAmountRm
                            )
                        )
                    }
                )
            }
        )
    }

    if (showCustomerLookupDialog) {
        CustomerWarrantyLookupDialog(
            branchName = activeBranch.branchName,
            jobs = branchJobs,
            claims = branchWarrantyClaims,
            onDismiss = { showCustomerLookupDialog = false }
        )
    }

    if (showMonthlyDialog) {
        MonthlyReportDialog(
            current = effectiveBranchForMonth,
            onDismiss = { showMonthlyDialog = false },
            onSave = { updated ->
                vm.saveBranch(
                    branch = updated,
                    existingId = activeBranch.id.takeIf { it.isNotBlank() && activeBranchExists },
                    switchToNew = false
                )
            }
        )
    }

    val sharedSupplierSuggestions = remember(allWarrantyClaims, allMovements) {
        (allWarrantyClaims.map { it.supplier } + allMovements.map { it.supplier })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    if (showJobDialog) {
        val fallbackNames = remember(branchRiders) {
            branchRiders.map { it.riderName }.distinct()
        }
        JobEntryDialog(
            existing = editingJob,
            isOtherMode = jobDialogIsOtherMode,
            initialServiceType = preselectedServiceType,
            defaultDate = activeDate,
            stockItems = branchStockItems,
            secondHandItems = branchSecondHand,
            scrapItems = branchScrap,
            riderProfiles = branchRiderProfiles,
            fallbackRiderNames = fallbackNames,
            workingRiders = workingRiderProfiles,
            supplierSuggestions = sharedSupplierSuggestions,
            onDismiss = { showJobDialog = false },
            onDeductSecondHand = { sh, qty -> vm.adjustSecondHand(sh, -qty) },
            onAutoCreateWarrantyClaim = { claim ->
                vm.saveWarrantyClaim(activeBranch.id, claim, null)
            },
            onSave = { job, existingJob, deductItem, syncToRider, syncMonthly ->
                val finalJob = if (
                    existingJob == null &&
                    (job.riderName.isBlank() || job.riderName.equals("WALK-IN", ignoreCase = true)) &&
                    workingRiderProfiles.size == 1
                ) {
                    val onlyRider = workingRiderProfiles.first()
                    job.copy(riderName = onlyRider.name.uppercase(), riderProfileId = onlyRider.id)
                } else {
                    job
                }
                val existingHasNamedRider = existingJob != null &&
                    existingJob.riderName.isNotBlank() &&
                    !existingJob.riderName.equals("WALK-IN", ignoreCase = true)
                val finalSyncToRider = (
                    (finalJob.riderName.isNotBlank() && !finalJob.riderName.equals("WALK-IN", ignoreCase = true)) ||
                        existingHasNamedRider
                    ) && syncToRider
                vm.saveJobSynced(
                    branch = activeBranch,
                    job = finalJob,
                    existingJob = existingJob,
                    deductStockItem = deductItem,
                    syncToRider = finalSyncToRider,
                    syncMonthly = syncMonthly,
                    currentRidersForBranch = branchRiders
                )
                if (existingJob == null) {
                    receiptPreviewIsNew = true
                    receiptJobToShare = finalJob
                }
            }
        )
    }

    receiptJobToShare?.let { savedJob ->
        ReceiptReadyDialog(
            branchName = activeBranch.branchName,
            branchAddress = activeBranch.branchAddress,
            branchPhone = activeBranch.branchPhone,
            job = savedJob,
            isNewJob = receiptPreviewIsNew,
            receiptTemplate = receiptTemplate,
            receiptPaperSize = receiptPaperSize,
            appTemplate = appTemplate,
            onSelectReceiptTemplate = onSelectReceiptTemplate,
            onSelectPaperSize = onSelectReceiptPaperSize,
            onDismiss = { receiptJobToShare = null }
        )
    }

    if (showStockSkuDialog) {
        StockSkuDialog(
            existing = editingStock,
            defaultGroupOrder = presetStockGroupOrder ?: ((branchStockItems.maxOfOrNull { it.groupOrder } ?: 0L) + 1L),
            presetGroupName = presetStockGroupName,
            onDismiss = {
                showStockSkuDialog = false
                presetStockGroupName = null
                presetStockGroupOrder = null
            },
            onSave = { item, existing -> vm.saveStockItem(activeBranch.id, item, existing) },
            onDelete = { item -> vm.deleteStockItem(item) }
        )
    }

    if (showImportStockDialog) {
        StockImportDialog(
            branchName = activeBranch.branchName,
            activeDate = activeDate,
            onDismiss = { showImportStockDialog = false },
            onConfirmImport = { rows, mode, sourceLabel ->
                vm.importStockBatch(
                    branchId = activeBranch.id,
                    rows = rows,
                    existingBranchStock = branchStockItems,
                    mode = mode,
                    sourceLabel = sourceLabel
                )
            }
        )
    }


    if (showMovementDialog) {
        StockMovementDialog(
            preselected = preselectedMovementStock,
            allStockItems = branchStockItems,
            defaultDate = activeDate,
            supplierSuggestions = sharedSupplierSuggestions,
            onDismiss = { showMovementDialog = false },
            onSubmit = { item, type, qty, supplier, refNo, note, date ->
                vm.recordStockMovement(activeBranch.id, item, type, qty, supplier, refNo, note, date)
            }
        )
    }

    if (showSecondHandDialog) {
        SecondHandDialog(
            existing = editingSecondHand,
            defaultOrder = (branchSecondHand.maxOfOrNull { it.groupOrder } ?: 0L) + 1L,
            onDismiss = { showSecondHandDialog = false },
            onSave = { item, existingId -> vm.saveSecondHand(activeBranch.id, item, existingId) }
        )
    }

    if (showScrapDialog) {
        ScrapDialog(
            existing = editingScrap,
            monthLabel = effectiveBranchForMonth.reportMonthLabel,
            defaultOrder = (branchScrap.maxOfOrNull { it.groupOrder } ?: 0L) + 1L,
            onDismiss = { showScrapDialog = false },
            onSave = { item, existingId -> vm.saveScrap(activeBranch.id, item, existingId) }
        )
    }

    if (showImportSecondHandDialog) {
        SimpleListImportDialog(
            title = "Import 2nd-Hand List",
            placeholderHint = "NS40ZL : 2\nNS60L : 3 (Floating: 1)\nDIN55 : 1",
            isSecondHand = true,
            onDismiss = { showImportSecondHandDialog = false },
            onConfirmSecondHand = { rows ->
                vm.importSecondHandBatch(
                    branchId = activeBranch.id,
                    rows = rows,
                    existing = branchSecondHand
                )
            }
        )
    }

    if (showImportScrapDialog) {
        SimpleListImportDialog(
            title = "Import Scrap List",
            placeholderHint = "S : 12\nM : 8\nL : 5\nXL : 2",
            isSecondHand = false,
            onDismiss = { showImportScrapDialog = false },
            onConfirmScrap = { rows ->
                vm.importScrapBatch(
                    branchId = activeBranch.id,
                    monthLabel = effectiveBranchForMonth.reportMonthLabel,
                    rows = rows,
                    existing = branchScrap
                )
            }
        )
    }

    if (showRiderDialog) {
        RiderDialog(
            existingSummary = editingRiderSummary,
            defaultDate = activeDate,
            onDismiss = { showRiderDialog = false },
            onSave = { rider, existingId -> vm.saveRiderDaily(activeBranch.id, rider, existingId) }
        )
    }

    if (showWarrantyDialog) {
        WarrantyClaimDialog(
            existing = editingWarrantyClaim,
            defaultDate = activeDate,
            stockItems = branchStockItems,
            supplierSuggestions = sharedSupplierSuggestions,
            onDismiss = { showWarrantyDialog = false },
            onSave = { claim, existingId ->
                val wasCompleted = editingWarrantyClaim?.parsedStatus?.isCompleted == true
                if (claim.parsedStatus.isCompleted && !wasCompleted) {
                    pendingCompleteClaim = claim
                    pendingCompleteClaimExistingId = existingId
                } else {
                    vm.saveWarrantyClaim(activeBranch.id, claim, existingId)
                }
            }
        )
    }

    pendingCompleteClaim?.let { targetClaim ->
        CompleteWarrantyClaimDialog(
            claim = targetClaim,
            defaultDate = activeDate,
            stockItems = branchStockItems,
            workingRiders = workingRiderProfiles,
            onDismiss = {
                pendingCompleteClaim = null
                pendingCompleteClaimExistingId = null
            },
            onConfirm = { result ->
                val completedStockId = result.stockToDeduct?.id ?: targetClaim.deductedStockId
                val updatedClaim = targetClaim.copy(
                    status = WarrantyClaimStatus.REPLACED.name,
                    deductedStockId = completedStockId
                )
                vm.saveWarrantyClaim(
                    branchId = activeBranch.id,
                    claim = updatedClaim,
                    existingId = pendingCompleteClaimExistingId
                )

                val rider = result.selectedRider
                if (result.logToReport) {
                    val jobNote = buildCompletedWarrantyJobNote(updatedClaim, result.reportJobType)
                    val completedJob = DailyJob(
                        date = result.completionDate,
                        batterySize = updatedClaim.batterySize.trim().uppercase().ifEmpty { "WARRANTY" },
                        brandModel = updatedClaim.brandModel.trim().uppercase().ifEmpty { result.reportJobType.label.uppercase() },
                        jobType = result.reportJobType.name,
                        quantity = 1L,
                        riderName = rider?.name?.trim()?.uppercase() ?: "WALK-IN",
                        riderProfileId = rider?.id.orEmpty(),
                        amountRm = 0.0,
                        extraRm = if (rider != null) result.riderExtraRm else 0.0,
                        customerPlate = updatedClaim.customerPlate,
                        customerName = "",
                        customerPhone = updatedClaim.customerPhone,
                        note = jobNote
                    )
                    vm.saveJobSynced(
                        branch = activeBranch,
                        job = completedJob,
                        existingJob = null,
                        // Stock deduction is already performed atomically inside saveWarrantyClaim
                        deductStockItem = null,
                        syncToRider = rider != null,
                        syncMonthly = true,
                        currentRidersForBranch = branchRiders
                    )
                } else if (rider != null && result.riderExtraRm > 0.0) {
                    val existingRecord = branchRiders.firstOrNull { r ->
                        r.reportDate == result.completionDate && (
                            (rider.id.isNotBlank() && r.riderProfileId == rider.id) ||
                                r.riderName.equals(rider.name, ignoreCase = true)
                            )
                    }
                    val updatedRider = existingRecord?.copy(
                        extraRm = existingRecord.extraRm + result.riderExtraRm
                    ) ?: RiderDailySales(
                        branchId = activeBranch.id,
                        riderProfileId = rider.id,
                        riderName = rider.name.trim().uppercase(),
                        reportDate = result.completionDate,
                        extraRm = result.riderExtraRm,
                        monthlyPeriodLabel = ReportFormatter.monthPeriodLabel(result.completionDate)
                    )
                    vm.saveRiderDaily(activeBranch.id, updatedRider, existingRecord?.id)
                }

                pendingCompleteClaim = null
                pendingCompleteClaimExistingId = null
            }
        )
    }

    if (showImportWarrantyDialog) {
        WarrantyImportDialog(
            defaultDate = activeDate,
            onDismiss = { showImportWarrantyDialog = false },
            onConfirmImport = { rows ->
                vm.importWarrantyClaimsBatch(activeBranch.id, rows)
            }
        )
    }

    if (showDevelopPasswordDialog) {
        ApkPasswordDialog(
            onDismiss = { showDevelopPasswordDialog = false },
            onVerified = {
                showDevelopPasswordDialog = false
                onOpenDevelopControls()
            }
        )
    }

    if (showEmployerAuthDialog) {
        EmployerAuthDialog(
            branchName = activeBranch.branchName,
            onDismiss = { showEmployerAuthDialog = false },
            onUnlocked = {
                showEmployerAuthDialog = false
                showEmployerScreen = true
            }
        )
    }

    if (showSettingsScreen) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            SettingsScreen(
                userDisplayName = userDisplayName,
                userEmail = userEmail,
                branchName = activeBranch.branchName,
                branchAddress = activeBranch.branchAddress,
                branchPhone = activeBranch.branchPhone,
                isTrialMode = isTrialMode,
                themeMode = themeMode,
                appTemplate = appTemplate,
                dashboardStyle = dashboardStyle,
                navBarStyle = navBarStyle,
                receiptTemplate = receiptTemplate,
                receiptPaperSize = receiptPaperSize,
                isSharingApk = isSharingApk,
                latestUpdateInfo = latestUpdateInfo,
                onSelectThemeMode = onSelectThemeMode,
                onSelectAppTemplate = onSelectAppTemplate,
                onSelectDashboardStyle = onSelectDashboardStyle,
                onSelectNavBarStyle = onSelectNavBarStyle,
                onSelectReceiptTemplate = onSelectReceiptTemplate,
                onSelectReceiptPaperSize = onSelectReceiptPaperSize,
                onSaveBranchProfile = { name, addr, phone ->
                    vm.saveBranch(
                        branch = activeBranch.copy(
                            branchName = name,
                            branchAddress = addr,
                            branchPhone = phone
                        ),
                        existingId = activeBranch.id.takeIf { it.isNotBlank() && activeBranchExists },
                        switchToNew = false
                    )
                },
                onOpenShareReport = {
                    showSettingsScreen = false
                    showShareDialog = true
                },
                onOpenEmployer = {
                    showSettingsScreen = false
                    showEmployerAuthDialog = true
                },
                onOpenAiSupport = {
                    showSettingsScreen = false
                    showAiSupportScreen = true
                },
                onOpenTutorial = {
                    showSettingsScreen = false
                    showTutorialScreen = true
                },
                onCheckForUpdates = onCheckForUpdates,
                onSignOut = {
                    showSettingsScreen = false
                    if (isTrialMode) {
                        onExitTrial()
                    } else {
                        signOutUser(credentialManager, scope)
                    }
                },
                onBack = { showSettingsScreen = false }
            )
        }
    }

    if (showAiSupportScreen) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            AiSupportScreen(
                viewModel = aiSupportVm,
                branch = activeBranch,
                activeDate = activeDate,
                branchJobs = branchJobs,
                stockItems = branchStockItems,
                warrantyClaims = branchWarrantyClaims,
                isAppLocked = isAppLocked,
                onRepairMonthlyCounters = { updated ->
                    vm.saveBranch(
                        branch = updated,
                        existingId = activeBranch.id.takeIf { it.isNotBlank() && activeBranchExists },
                        switchToNew = false
                    )
                },
                onRepairBlankDates = { brokenJobs ->
                    brokenJobs.forEach { job ->
                        vm.saveJobSynced(
                            branch = activeBranch,
                            job = job.copy(date = activeDate),
                            existingJob = job,
                            deductStockItem = null,
                            syncToRider = false,
                            syncMonthly = false,
                            currentRidersForBranch = branchRiders
                        )
                    }
                },
                onBack = { showAiSupportScreen = false }
            )
        }
    }

    if (showEmployerScreen) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            EmployerScreen(
                branch = activeBranch,
                activeDate = activeDate,
                jobs = branchJobs,
                stockItems = branchStockItems,
                scrapItems = branchScrap,
                riderRecords = branchRiders,
                warrantyClaims = branchWarrantyClaims,
                riderProfiles = branchRiderProfiles,
                onBack = { showEmployerScreen = false },
                onLock = {
                    showEmployerScreen = false
                    showEmployerAuthDialog = true
                },
                onSaveMonthly = { updated ->
                    vm.saveBranch(
                        branch = updated,
                        existingId = activeBranch.id.takeIf { it.isNotBlank() && activeBranchExists },
                        switchToNew = false
                    )
                },
                onEditJob = { job ->
                    editingJob = job
                    jobDialogIsOtherMode = job.parsedJobType != JobType.BATTERY && job.parsedJobType != JobType.SECOND_HAND
                    if (job.parsedJobType.isService) {
                        preselectedServiceType = job.parsedJobType
                    }
                    showJobDialog = true
                },
                onDeleteJob = { job ->
                    vm.deleteJobSynced(activeBranch, job, branchRiders)
                },
                onSaveRiderDaily = { rider, existingId ->
                    vm.saveRiderDaily(activeBranch.id, rider, existingId)
                },
                onDeleteRiderDaily = { rider ->
                    vm.deleteRiderDaily(rider.id)
                },
                onResetClosing = { vm.resetBranchClosingData(activeBranch.id) },
                onResetStock = { vm.resetBranchStockData(activeBranch.id) },
                onResetRiders = { vm.resetBranchRidersData(activeBranch.id) },
                onResetWarranty = { vm.resetBranchWarrantyData(activeBranch.id) },
                onResetAll = { vm.resetAllDataToZero() }
            )
        }
    }

    if (showTutorialScreen) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            AppTutorialScreen(
                onClose = {
                    context.getSharedPreferences(SESSION_PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_TUTORIAL_SEEN, true)
                        .apply()
                    showTutorialScreen = false
                }
            )
        }
    }
}
