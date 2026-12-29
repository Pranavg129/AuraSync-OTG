package com.pranavgoyal.aurasyncotg

import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pranavgoyal.aurasyncotg.core.usb.UsbDeviceMonitor
import com.pranavgoyal.aurasyncotg.core.usb.UsbOtgReceiver
import com.pranavgoyal.aurasyncotg.core.util.PermissionHelper
import com.pranavgoyal.aurasyncotg.ui.components.AboutDialog
import com.pranavgoyal.aurasyncotg.ui.components.AuraMeshBackground
import com.pranavgoyal.aurasyncotg.ui.components.SafeDeleteBottomSheet
import com.pranavgoyal.aurasyncotg.ui.components.SplashOverlay
import com.pranavgoyal.aurasyncotg.ui.screens.FoldersRulesScreen
import com.pranavgoyal.aurasyncotg.ui.screens.HistoryLogsScreen
import com.pranavgoyal.aurasyncotg.ui.screens.HomeScreen
import com.pranavgoyal.aurasyncotg.ui.theme.AuraSyncOTGTheme
import com.pranavgoyal.aurasyncotg.ui.theme.GlassBorder
import com.pranavgoyal.aurasyncotg.ui.theme.GlassShadowSpot
import com.pranavgoyal.aurasyncotg.ui.theme.IosAmber
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlue
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlueSoft
import com.pranavgoyal.aurasyncotg.ui.theme.TextSecondary
import com.pranavgoyal.aurasyncotg.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

enum class AuraTab(val label: String, val icon: ImageVector) {
    HOME("Dashboard", Icons.Rounded.Home),
    FOLDERS("Folders", Icons.Rounded.FolderCopy),
    HISTORY("History", Icons.Rounded.History)
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val dynamicUsbReceiver = UsbOtgReceiver()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(UsbDeviceMonitor.ACTION_USB_PERMISSION)
        }
        ContextCompat.registerReceiver(
            this,
            dynamicUsbReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        setContent {
            AuraSyncOTGTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                var currentTab by remember { mutableStateOf(AuraTab.HOME) }
                var showSplashOverlay by remember { mutableStateOf(true) }
                val snackbarHostState = remember { SnackbarHostState() }

                // Brief glassmorphic splash displaying "Developed by Pranav Goyal"
                LaunchedEffect(Unit) {
                    delay(1250L)
                    showSplashOverlay = false
                }

                // Runtime permission launcher (Notifications + Media)
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    viewModel.refreshSystemStatus()
                }

                LaunchedEffect(Unit) {
                    val missing = PermissionHelper.requiredRuntimePermissions()
                    permissionLauncher.launch(missing)
                }

                // SAF destination folder picker (exFAT / FAT32 / OS-mounted NTFS)
                val destinationPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    if (uri != null) viewModel.onDestinationTreePicked(uri)
                }

                // SAF custom source folder picker
                val customFolderPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    if (uri != null) viewModel.onCustomFolderPicked(uri)
                }

                // MANAGE_EXTERNAL_STORAGE launcher
                val allFilesLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    viewModel.refreshSystemStatus()
                }

                // Surface status messages smoothly
                LaunchedEffect(state.userBannerMessage) {
                    val msg = state.userBannerMessage
                    if (!msg.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(msg)
                        viewModel.dismissBanner()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    AuraMeshBackground {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        ) {
                            Crossfade(targetState = currentTab, label = "tabCrossfade") { tab ->
                                when (tab) {
                                    AuraTab.HOME -> HomeScreen(
                                        state = state,
                                        onStartBackup = { viewModel.onStartBackupTapped() },
                                        onCancelBackup = { viewModel.cancelBackup() },
                                        onFreeUpSpace = { viewModel.onSafeDeleteTapped() },
                                        onToggleAutoBackup = { viewModel.setAutoBackupOnConnect(it) },
                                        onPickDestination = { destinationPicker.launch(null) },
                                        onRefreshDrive = { viewModel.requestUsbHostPermissionIfNeeded() },
                                        onDismissSafeEject = { viewModel.dismissSafeEjectReminder() },
                                        onOpenAbout = { viewModel.openAboutDialog() }
                                    )
                                    AuraTab.FOLDERS -> FoldersRulesScreen(
                                        state = state,
                                        onToggleDefaultFolder = { id, enabled ->
                                            viewModel.toggleDefaultFolder(id, enabled)
                                        },
                                        onAddCustomFolder = { customFolderPicker.launch(null) },
                                        onRemoveCustomFolder = { viewModel.removeCustomFolder(it) },
                                        onPickDestination = { destinationPicker.launch(null) },
                                        onClearDestination = { viewModel.clearDestinationFolder() },
                                        onToggleAutoDelete = { viewModel.setAutoDeleteAfterVerify(it) },
                                        onToggleLowBatteryWarn = { viewModel.setWarnOnLowBattery(it) },
                                        onSelectDuplicatePolicy = { viewModel.setDuplicatePolicy(it) },
                                        onOpenAllFilesPermission = {
                                            allFilesLauncher.launch(PermissionHelper.buildManageAllFilesIntent(this@MainActivity))
                                        },
                                        onOpenAbout = { viewModel.openAboutDialog() }
                                    )
                                    AuraTab.HISTORY -> HistoryLogsScreen(
                                        state = state,
                                        onToggleSession = { viewModel.toggleSessionExpanded(it) },
                                        onClearHistory = { viewModel.clearHistory() },
                                        onOpenAbout = { viewModel.openAboutDialog() }
                                    )
                                }
                            }

                            // Snackbar above floating glass nav bar
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 20.dp, vertical = 92.dp)
                            ) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    shape = RoundedCornerShape(16.dp),
                                    containerColor = Color(0xFF0F172A).copy(alpha = 0.90f),
                                    contentColor = Color.White
                                )
                            }

                            // Floating Frosted Bottom Navigation Pill
                            FloatingGlassNavBar(
                                selectedTab = currentTab,
                                onSelectTab = { currentTab = it },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 24.dp, vertical = 16.dp)
                            )
                        }
                    }

                    // Safe Delete Confirmation Bottom Sheet
                    if (state.showSafeDeleteSheet) {
                        SafeDeleteBottomSheet(
                            summary = state.safeDeleteSummary,
                            driveName = state.connectedDrive?.displayName ?: "OTG Drive",
                            isDeleting = state.isDeletingSources,
                            onConfirmDelete = { viewModel.confirmSafeDelete() },
                            onDismiss = { viewModel.dismissSafeDeleteSheet() }
                        )
                    }

                    // Low Battery Warning Dialog (< 15%)
                    if (state.showLowBatteryDialog) {
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissLowBatteryDialog() },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.BatteryAlert,
                                    contentDescription = null,
                                    tint = IosAmber
                                )
                            },
                            title = { Text("Low Battery Warning (${state.battery.levelPercent}%)") },
                            text = {
                                Text(
                                    "Mechanical HDDs and high-speed SSDs draw extra power over USB OTG. " +
                                        "Starting below 15% may cause power drops mid-transfer. Plug into a charger or continue anyway?"
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = { viewModel.proceedDespiteLowBattery() }) {
                                    Text("Start Anyway", color = IosAmber, fontWeight = FontWeight.SemiBold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { viewModel.dismissLowBatteryDialog() }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }

                    // About Dialog ("Developed by Pranav Goyal")
                    if (state.showAboutDialog) {
                        AboutDialog(onDismiss = { viewModel.dismissAboutDialog() })
                    }

                    // Glassmorphic Splash Overlay
                    SplashOverlay(visible = showSplashOverlay)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStatus()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(dynamicUsbReceiver) }
        super.onDestroy()
    }
}

@Composable
private fun FloatingGlassNavBar(
    selectedTab: AuraTab,
    onSelectTab: (AuraTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 20.dp,
                shape = CircleShape,
                ambientColor = GlassShadowSpot,
                spotColor = GlassShadowSpot
            ),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.78f),
        border = BorderStroke(1.2.dp, GlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.85f),
                            Color.White.copy(alpha = 0.65f)
                        )
                    )
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuraTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) IosBlueSoft else Color.Transparent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(tab) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) IosBlue else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (selected) IosBlue else TextSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}
