package com.majid.appblocker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majid.appblocker.domain.model.BlockedApp
import com.majid.appblocker.domain.model.InstalledAppInfo
import com.majid.appblocker.ui.components.AddCustomAppDialog
import com.majid.appblocker.ui.components.ConfirmArmDialog
import com.majid.appblocker.ui.components.DeviceOwnerInfoDialog
import com.majid.appblocker.ui.components.InstalledAppsPickerDialog
import com.majid.appblocker.ui.components.ModeStatusCard
import com.majid.appblocker.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: MainUiState,
    onAddPresetApp: (BlockedApp) -> Unit,
    onLoadInstalledApps: () -> Unit,
    onAddInstalledApp: (InstalledAppInfo) -> Unit,
    onAddCustomApp: (displayName: String, packageName: String, onSuccess: () -> Unit) -> Unit,
    onClearCustomAppError: () -> Unit,
    onArmPermanently: () -> Unit,
    onClearStatusBanner: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showInstalledPicker by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var showArmConfirmDialog by remember { mutableStateOf(false) }
    var showDeviceOwnerDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusBannerMessage) {
        val message = state.statusBannerMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            onClearStatusBanner()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "App Blocker",
                            fontWeight = FontWeight.Bold,
                        )
                        if (state.appVersionLabel.isNotBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = state.appVersionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "mode_status_card") {
                ModeStatusCard(
                    status = state.protectionStatus,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onRequestDeviceAdmin = onRequestDeviceAdmin,
                    onOpenOverlaySettings = onOpenOverlaySettings,
                    onShowDeviceOwnerHelp = { showDeviceOwnerDialog = true },
                    onRequestArmPermanently = { showArmConfirmDialog = true },
                )
            }

            item(key = "quick_add_header") {
                Column {
                    Text(
                        text = "Popular Social Apps",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Select any app below to permanently block installing or opening it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(state.presetApps, key = { it.id }) { preset ->
                val isBlocked = state.isAppBlocked(preset)
                PresetAppRow(
                    app = preset,
                    isBlocked = isBlocked,
                    onAdd = { onAddPresetApp(preset) },
                )
            }

            item(key = "add_other_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onLoadInstalledApps()
                            showInstalledPicker = true
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Installed Apps")
                    }

                    OutlinedButton(
                        onClick = {
                            onClearCustomAppError()
                            showManualDialog = true
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Manually")
                    }
                }
            }

            item(key = "blocked_list_header") {
                Column {
                    Text(
                        text = "Permanently Blocked Apps (${state.blockedApps.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Apps in this list cannot be removed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (state.blockedApps.isEmpty()) {
                item(key = "empty_blocked_state") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ) {
                        Text(
                            text = "No apps blocked yet. Select from Popular Social Apps above or add any app manually.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(state.blockedApps, key = { "blocked_${it.id}" }) { blocked ->
                    BlockedAppItemCard(app = blocked)
                }
            }

            item(key = "bottom_spacer") {
                if (state.appVersionLabel.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "App Blocker • ${state.appVersionLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showInstalledPicker) {
        InstalledAppsPickerDialog(
            installedApps = state.installedApps,
            isLoading = state.isLoadingInstalledApps,
            isPackageBlocked = state::isPackageBlocked,
            onSelectApp = onAddInstalledApp,
            onDismiss = { showInstalledPicker = false },
        )
    }

    if (showManualDialog) {
        AddCustomAppDialog(
            errorMessage = state.customAppError,
            onClearError = onClearCustomAppError,
            onAdd = { name, pkg ->
                onAddCustomApp(name, pkg) {
                    showManualDialog = false
                }
            },
            onDismiss = {
                onClearCustomAppError()
                showManualDialog = false
            },
        )
    }

    if (showArmConfirmDialog) {
        ConfirmArmDialog(
            isCoreProtectionReady = state.protectionStatus.isCoreProtectionReady,
            onConfirmArm = {
                showArmConfirmDialog = false
                onArmPermanently()
            },
            onDismiss = { showArmConfirmDialog = false },
        )
    }

    if (showDeviceOwnerDialog) {
        DeviceOwnerInfoDialog(
            adbCommand = state.deviceOwnerAdbCommand,
            onDismiss = { showDeviceOwnerDialog = false },
        )
    }
}

@Composable
private fun PresetAppRow(
    app: BlockedApp,
    isBlocked: Boolean,
    onAdd: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = app.packageNames.firstOrNull().orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isBlocked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = AppColors.ArmedAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Blocked (Locked)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.ArmedAccent,
                    )
                }
            } else {
                Button(onClick = onAdd) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Block")
                }
            }
        }
    }
}

@Composable
private fun BlockedAppItemCard(app: BlockedApp) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.ArmedSurface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.ArmedTextPrimary,
                )
                val subtitle = if (app.packageNames.isNotEmpty()) {
                    app.packageNames.joinToString(", ")
                } else {
                    "Matched by app name"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.ArmedTextSecondary,
                )
            }
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Permanently locked",
                tint = AppColors.ArmedAccent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
