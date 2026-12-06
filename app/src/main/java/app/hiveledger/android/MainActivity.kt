package app.hiveledger.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Hive
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Hive
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.hiveledger.android.ui.screens.ApiaryDetailScreen
import app.hiveledger.android.ui.screens.ApiaryListScreen
import app.hiveledger.android.ui.screens.CameraCaptureScreen
import app.hiveledger.android.ui.screens.CareMode
import app.hiveledger.android.ui.screens.FeedingTreatmentScreen
import app.hiveledger.android.ui.screens.GloveInspectionScreen
import app.hiveledger.android.ui.screens.HarvestLogScreen
import app.hiveledger.android.ui.screens.HiveDetailScreen
import app.hiveledger.android.ui.screens.InsightsScreen
import app.hiveledger.android.ui.screens.RecordsSettingsScreen
import app.hiveledger.android.ui.screens.TasksScreen
import app.hiveledger.android.ui.screens.VarroaLogScreen
import app.hiveledger.android.ui.theme.HiveLedgerTheme
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.theme.SpaceGroteskFamily
import app.hiveledger.android.ui.viewmodel.HiveLedgerViewModel

object Routes {
    const val APIARIES = "apiaries"
    const val TASKS = "tasks"
    const val INSIGHTS = "insights"
    const val RECORDS = "records"

    const val APIARY_DETAIL = "apiary/{apiaryId}"
    const val HIVE_DETAIL = "hive/{hiveId}"
    const val INSPECT = "inspect/{hiveId}"
    const val VARROA = "varroa/{hiveId}?inspectionId={inspectionId}"
    const val CARE = "care/{mode}?hiveId={hiveId}&apiaryId={apiaryId}"
    const val HARVEST = "harvest?hiveId={hiveId}&apiaryId={apiaryId}"
    const val CAMERA = "camera/{hiveId}?inspectionId={inspectionId}"

    fun apiaryDetail(apiaryId: Long) = "apiary/$apiaryId"
    fun hiveDetail(hiveId: Long) = "hive/$hiveId"
    fun inspect(hiveId: Long) = "inspect/$hiveId"
    fun varroa(hiveId: Long, inspectionId: Long? = null) = "varroa/$hiveId?inspectionId=${inspectionId ?: -1L}"
    fun care(mode: CareMode, hiveId: Long? = null, apiaryId: Long? = null) =
        "care/${mode.name}?hiveId=${hiveId ?: -1L}&apiaryId=${apiaryId ?: -1L}"
    fun harvest(hiveId: Long? = null, apiaryId: Long? = null) =
        "harvest?hiveId=${hiveId ?: -1L}&apiaryId=${apiaryId ?: -1L}"
    fun camera(hiveId: Long, inspectionId: Long? = null) = "camera/$hiveId?inspectionId=${inspectionId ?: -1L}"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.APIARIES, "Apiaries", Icons.Filled.Hive, Icons.Outlined.Hive),
    TopLevelDestination(Routes.TASKS, "Tasks", Icons.Filled.TaskAlt, Icons.Outlined.TaskAlt),
    TopLevelDestination(Routes.INSIGHTS, "Insights", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    TopLevelDestination(Routes.RECORDS, "Records", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy)
)

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_HIVE_ID = "extra_open_hive_id"
    }

    private var deepLinkHiveId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkHiveId = intent.getLongExtra(EXTRA_OPEN_HIVE_ID, -1L).takeIf { it > 0L }

        setContent {
            val viewModel: HiveLedgerViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val gpsState by viewModel.gpsState.collectAsStateWithLifecycle()
            val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

            HiveLedgerTheme(
                darkTheme = uiState.preferences.darkModeEnabled,
                gloveMode = uiState.preferences.gloveModeEnabled
            ) {
                HiveLedgerApp(
                    viewModel = viewModel,
                    uiState = uiState,
                    gpsState = gpsState,
                    isBusy = isBusy,
                    deepLinkHiveId = deepLinkHiveId,
                    onConsumeDeepLink = { deepLinkHiveId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getLongExtra(EXTRA_OPEN_HIVE_ID, -1L).takeIf { it > 0L }?.let {
            deepLinkHiveId = it
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HiveLedgerApp(
    viewModel: HiveLedgerViewModel,
    uiState: app.hiveledger.android.ui.viewmodel.HiveLedgerUiState,
    gpsState: app.hiveledger.android.core.gps.GpsCaptureState,
    isBusy: Boolean,
    deepLinkHiveId: Long?,
    onConsumeDeepLink: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val isTopLevel = currentRoute in topLevelDestinations.map { it.route }
    val overdueCount = remember(uiState.tasks) {
        val now = System.currentTimeMillis()
        uiState.tasks.count { !it.isCompleted && it.dueAt < now }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(deepLinkHiveId) {
        if (deepLinkHiveId != null) {
            navController.navigate(Routes.hiveDetail(deepLinkHiveId))
            onConsumeDeepLink()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isTopLevel && useNavRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    topLevelDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(dest.route) {
                                        popUpTo(Routes.APIARIES) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                NavIconWithBadge(dest, selected, overdueCount)
                            },
                            label = { Text(dest.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (isTopLevel) {
                        val hiveColors = LocalHiveColors.current
                        TopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "HiveLedger",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SpaceGroteskFamily)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = hiveColors.successContainer,
                                        border = BorderStroke(1.dp, hiveColors.success)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.CloudOff,
                                                contentDescription = "100% Offline",
                                                tint = hiveColors.onSuccessContainer,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "OFFLINE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = hiveColors.onSuccessContainer
                                            )
                                        }
                                    }
                                }
                            },
                            actions = {
                                // Quick Glove Mode toggle in Top Bar (PRD 4.2)
                                Surface(
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .testTag("topbar_glove_toggle")
                                        .clickable {
                                            viewModel.setGloveMode(!uiState.preferences.gloveModeEnabled)
                                        },
                                    color = if (uiState.preferences.gloveModeEnabled) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (uiState.preferences.gloveModeEnabled) MaterialTheme.colorScheme.primary else hiveColors.cardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.PanTool,
                                            contentDescription = "Toggle Glove Mode",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (uiState.preferences.gloveModeEnabled) "GLOVE" else "STD",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.setDarkMode(!uiState.preferences.darkModeEnabled) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("topbar_theme_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (uiState.preferences.darkModeEnabled) Icons.Filled.WbSunny else Icons.Filled.DarkMode,
                                        contentDescription = if (uiState.preferences.darkModeEnabled) "Switch to Daylight High-Contrast" else "Switch to Night Mode"
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                        )
                    }
                },
                bottomBar = {
                    if (isTopLevel && !useNavRail) {
                        Column {
                            HorizontalDivider(
                                thickness = 0.75.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                windowInsets = WindowInsets.navigationBars,
                                tonalElevation = 0.dp
                            ) {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (!selected) {
                                                navController.navigate(dest.route) {
                                                    popUpTo(Routes.APIARIES) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        },
                                        icon = { NavIconWithBadge(dest, selected, overdueCount) },
                                        label = { Text(dest.label, style = MaterialTheme.typography.labelMedium) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier
                                            .height(68.dp)
                                            .testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isTopLevel) innerPadding else PaddingValues(0.dp)),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = if (useNavRail) Modifier.widthIn(max = 840.dp) else Modifier.fillMaxSize()
                    NavHost(
                        navController = navController,
                        startDestination = Routes.APIARIES,
                        modifier = contentModifier
                    ) {
                        composable(Routes.APIARIES) {
                            ApiaryListScreen(
                                uiState = uiState,
                                gpsState = gpsState,
                                onOpenApiary = { id -> navController.navigate(Routes.apiaryDetail(id)) },
                                onSaveApiary = { viewModel.saveApiary(it) },
                                onToggleArchive = { viewModel.toggleArchiveApiary(it) },
                                onStartGpsCapture = { viewModel.startGpsCapture() },
                                onResetGpsCapture = { viewModel.resetGpsCapture() },
                                onNotifyMessage = { viewModel.emitMessage(it) }
                            )
                        }
                        composable(Routes.TASKS) {
                            TasksScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenHive = { id -> navController.navigate(Routes.hiveDetail(id)) }
                            )
                        }
                        composable(Routes.INSIGHTS) {
                            InsightsScreen(uiState = uiState)
                        }
                        composable(Routes.RECORDS) {
                            RecordsSettingsScreen(
                                uiState = uiState,
                                isBusy = isBusy,
                                viewModel = viewModel
                            )
                        }

                        composable(
                            route = Routes.APIARY_DETAIL,
                            arguments = listOf(navArgument("apiaryId") { type = NavType.LongType })
                        ) { entry ->
                            val apiaryId = entry.arguments?.getLong("apiaryId") ?: 0L
                            ApiaryDetailScreen(
                                apiaryId = apiaryId,
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onOpenHive = { id -> navController.navigate(Routes.hiveDetail(id)) },
                                onLaunchInspect = { id -> navController.navigate(Routes.inspect(id)) },
                                onLaunchVarroa = { id -> navController.navigate(Routes.varroa(id)) },
                                onLaunchFeed = { id -> navController.navigate(Routes.care(CareMode.FEEDING, hiveId = id)) },
                                onLaunchTreat = { id -> navController.navigate(Routes.care(CareMode.TREATMENT, hiveId = id)) },
                                onLaunchHarvest = { id -> navController.navigate(Routes.harvest(hiveId = id)) },
                                onLaunchBulkAction = { apId -> navController.navigate(Routes.care(CareMode.TREATMENT, apiaryId = apId)) },
                                onSaveHive = { hive, queen -> viewModel.saveHive(hive, queen) }
                            )
                        }

                        composable(
                            route = Routes.HIVE_DETAIL,
                            arguments = listOf(navArgument("hiveId") { type = NavType.LongType })
                        ) { entry ->
                            val hiveId = entry.arguments?.getLong("hiveId") ?: 0L
                            HiveDetailScreen(
                                hiveId = hiveId,
                                uiState = uiState,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onLaunchInspect = { id -> navController.navigate(Routes.inspect(id)) },
                                onLaunchVarroa = { id -> navController.navigate(Routes.varroa(id)) },
                                onLaunchFeed = { id -> navController.navigate(Routes.care(CareMode.FEEDING, hiveId = id)) },
                                onLaunchTreat = { id -> navController.navigate(Routes.care(CareMode.TREATMENT, hiveId = id)) },
                                onLaunchHarvest = { id -> navController.navigate(Routes.harvest(hiveId = id)) },
                                onLaunchCamera = { id, inspId -> navController.navigate(Routes.camera(id, inspId)) }
                            )
                        }

                        composable(
                            route = Routes.INSPECT,
                            arguments = listOf(navArgument("hiveId") { type = NavType.LongType })
                        ) { entry ->
                            val hiveId = entry.arguments?.getLong("hiveId") ?: 0L
                            GloveInspectionScreen(
                                hiveId = hiveId,
                                uiState = uiState,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onLaunchInlineVarroa = { hId, inspId -> navController.navigate(Routes.varroa(hId, inspId)) },
                                onLaunchCamera = { hId, inspId -> navController.navigate(Routes.camera(hId, inspId)) }
                            )
                        }

                        composable(
                            route = Routes.VARROA,
                            arguments = listOf(
                                navArgument("hiveId") { type = NavType.LongType },
                                navArgument("inspectionId") { type = NavType.LongType; defaultValue = -1L }
                            )
                        ) { entry ->
                            val hiveId = entry.arguments?.getLong("hiveId") ?: 0L
                            val inspId = entry.arguments?.getLong("inspectionId")?.takeIf { it > 0L }
                            VarroaLogScreen(
                                hiveId = hiveId,
                                inspectionId = inspId,
                                uiState = uiState,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onGoToTreatment = { hId ->
                                    navController.popBackStack()
                                    navController.navigate(Routes.care(CareMode.TREATMENT, hiveId = hId))
                                }
                            )
                        }

                        composable(
                            route = Routes.CARE,
                            arguments = listOf(
                                navArgument("mode") { type = NavType.StringType },
                                navArgument("hiveId") { type = NavType.LongType; defaultValue = -1L },
                                navArgument("apiaryId") { type = NavType.LongType; defaultValue = -1L }
                            )
                        ) { entry ->
                            val mode = runCatching {
                                CareMode.valueOf(entry.arguments?.getString("mode") ?: CareMode.TREATMENT.name)
                            }.getOrDefault(CareMode.TREATMENT)
                            val hiveId = entry.arguments?.getLong("hiveId")?.takeIf { it > 0L }
                            val apiaryId = entry.arguments?.getLong("apiaryId")?.takeIf { it > 0L }
                            FeedingTreatmentScreen(
                                initialMode = mode,
                                singleHiveId = hiveId,
                                bulkApiaryId = apiaryId,
                                uiState = uiState,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onLaunchBulkHarvest = { apId ->
                                    navController.popBackStack()
                                    navController.navigate(Routes.harvest(apiaryId = apId))
                                }
                            )
                        }

                        composable(
                            route = Routes.HARVEST,
                            arguments = listOf(
                                navArgument("hiveId") { type = NavType.LongType; defaultValue = -1L },
                                navArgument("apiaryId") { type = NavType.LongType; defaultValue = -1L }
                            )
                        ) { entry ->
                            val hiveId = entry.arguments?.getLong("hiveId")?.takeIf { it > 0L }
                            val apiaryId = entry.arguments?.getLong("apiaryId")?.takeIf { it > 0L }
                            HarvestLogScreen(
                                singleHiveId = hiveId,
                                bulkApiaryId = apiaryId,
                                uiState = uiState,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = Routes.CAMERA,
                            arguments = listOf(
                                navArgument("hiveId") { type = NavType.LongType },
                                navArgument("inspectionId") { type = NavType.LongType; defaultValue = -1L }
                            )
                        ) { entry ->
                            val hiveId = entry.arguments?.getLong("hiveId") ?: 0L
                            val inspId = entry.arguments?.getLong("inspectionId")?.takeIf { it > 0L }
                            CameraCaptureScreen(
                                hiveId = hiveId,
                                inspectionId = inspId,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavIconWithBadge(
    dest: TopLevelDestination,
    selected: Boolean,
    overdueCount: Int
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest.route == Routes.TASKS && overdueCount > 0) {
        BadgedBox(badge = { Badge { Text(overdueCount.toString()) } }) {
            Icon(icon, contentDescription = dest.label)
        }
    } else {
        Icon(icon, contentDescription = dest.label)
    }
}
