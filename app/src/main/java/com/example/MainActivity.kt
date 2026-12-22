package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainViewModel
import com.example.ui.ScanUiState
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GuideAdbScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.InDriveScreen
import com.example.ui.screens.LocationLabScreen
import com.example.ui.screens.ReportExportScreen
import com.example.ui.theme.HuaweiCompatTheme

private data class NavDestination(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HuaweiCompatTheme {
                HuaweiCompatApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HuaweiCompatApp(
    viewModel: MainViewModel = viewModel()
) {
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val locationState by viewModel.locationState.collectAsStateWithLifecycle()
    val history by viewModel.historyList.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val comparisonSelection by viewModel.comparisonSelection.collectAsStateWithLifecycle()
    val exportSnapshot by viewModel.selectedSnapshotForExport.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showGuideScreen by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Actualiza permisos y estado GPS cuando el usuario regresa de Ajustes de EMUI 12
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.locationLab.refreshSnapshot()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    val destinations = remember {
        listOf(
            NavDestination(0, "Panel", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_panel"),
            NavDestination(1, "inDrive", Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar, "nav_indrive"),
            NavDestination(2, "Ubicación", Icons.Filled.GpsFixed, Icons.Outlined.GpsFixed, "nav_location"),
            NavDestination(3, "Historial", Icons.Filled.History, Icons.Outlined.History, "nav_history")
        )
    }

    if (selectedTab != 0 && !showGuideScreen && exportSnapshot == null) {
        BackHandler { selectedTab = 0 }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        when {
            exportSnapshot != null -> {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    ReportExportScreen(
                        snapshot = exportSnapshot!!,
                        onBack = { viewModel.closeExportPreview() },
                        onNotify = { viewModel.postMessage(it) },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }

            showGuideScreen -> {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    GuideAdbScreen(
                        report = (scanState as? ScanUiState.Ready)?.report,
                        adbCommands = viewModel.adbCommands,
                        onBack = { showGuideScreen = false },
                        onNotify = { viewModel.postMessage(it) },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }

            else -> {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = when (selectedTab) {
                                        0 -> stringResource(R.string.app_name)
                                        1 -> "Diagnóstico inDrive"
                                        2 -> "Laboratorio GPS"
                                        else -> "Historial e informes"
                                    },
                                    style = MaterialTheme.typography.titleLarge
                                )
                            },
                            actions = {
                                IconButton(
                                    onClick = { showGuideScreen = true },
                                    modifier = Modifier.testTag("topbar_guide_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                        contentDescription = stringResource(R.string.cd_open_guide)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.runFullDiagnostic(saveToHistory = true) },
                                    modifier = Modifier.testTag("topbar_refresh_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = stringResource(R.string.cd_refresh_scan)
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                destinations.forEach { dest ->
                                    val selected = selectedTab == dest.index
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { selectedTab = dest.index },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                            ) {
                                destinations.forEach { dest ->
                                    val selected = selectedTab == dest.index
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { selectedTab = dest.index },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (selectedTab) {
                                0 -> DashboardScreen(
                                    scanState = scanState,
                                    onRunScan = { viewModel.runFullDiagnostic(saveToHistory = true) },
                                    onNavigateTab = { tab ->
                                        if (tab == 3) {
                                            showGuideScreen = true
                                        } else {
                                            selectedTab = tab
                                        }
                                    },
                                    onOpenGuide = { showGuideScreen = true },
                                    onExportCurrent = { viewModel.openExportForCurrentReport() }
                                )

                                1 -> InDriveScreen(
                                    scanState = scanState,
                                    onOpenGuide = { showGuideScreen = true },
                                    onNotify = { viewModel.postMessage(it) }
                                )

                                2 -> LocationLabScreen(
                                    locationState = locationState,
                                    onPermissionsUpdated = { viewModel.onPermissionsUpdated() },
                                    onToggleListening = { viewModel.toggleLocationTest() },
                                    onStopListening = { viewModel.locationLab.stopListening() },
                                    onIntervalSelected = { viewModel.setLocationInterval(it) },
                                    onNotify = { viewModel.postMessage(it) }
                                )

                                else -> HistoryScreen(
                                    snapshots = history,
                                    activeFilter = historyFilter,
                                    comparisonSelection = comparisonSelection,
                                    onFilterSelected = { viewModel.setHistoryFilter(it) },
                                    onToggleCompare = { viewModel.toggleComparisonSelection(it) },
                                    onClearCompare = { viewModel.clearComparisonSelection() },
                                    onOpenExport = { viewModel.openExportForSnapshot(it) },
                                    onDelete = { viewModel.deleteSnapshot(it) },
                                    onClearAll = { viewModel.clearAllHistory() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
