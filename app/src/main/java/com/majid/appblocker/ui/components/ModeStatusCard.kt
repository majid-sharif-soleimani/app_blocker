package com.majid.appblocker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.ProtectionStatus
import com.majid.appblocker.ui.theme.AppColors

@Composable
fun ModeStatusCard(
    status: ProtectionStatus,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onShowDeviceOwnerHelp: () -> Unit,
    onDisarm: () -> Unit,
    onDeactivateDeviceAdmin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isArmed = status.mode == AppMode.ARMED
    val containerColor = if (isArmed) AppColors.ArmedSurface else AppColors.PreparationSurface
    val accentColor = if (isArmed) AppColors.ArmedAccent else AppColors.PreparationAccent

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = if (isArmed) Icons.Default.Lock else Icons.Default.Shield,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArmed) "ARMED MODE (ACTIVE)" else "DISARMED — PREPARATION MODE",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                    )
                    Text(
                        text = if (isArmed) {
                            "Disarm Utility Build (v9.9.9): Tap below to exit Armed Mode and clear lock restrictions."
                        } else {
                            "Disarm Utility Build (v9.9.9): Armed Mode has been deactivated. App Blocker can now be reconfigured or uninstalled."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            PermissionStatusRow(
                title = "Accessibility Protection",
                subtitle = "Blocks opening/installing listed apps & tamper attempts",
                isActive = status.isAccessibilityEnabled,
                actionLabel = "Enable",
                onAction = onOpenAccessibilitySettings,
            )

            Spacer(modifier = Modifier.height(8.dp))

            PermissionStatusRow(
                title = "Device Administrator",
                subtitle = "Prevents direct app uninstallation",
                isActive = status.isDeviceAdminActive,
                actionLabel = "Activate",
                onAction = onRequestDeviceAdmin,
            )

            Spacer(modifier = Modifier.height(8.dp))

            PermissionStatusRow(
                title = "Display Over Other Apps",
                subtitle = "Shows immediate full-screen blocking screen",
                isActive = status.isOverlayPermissionGranted,
                actionLabel = "Allow",
                onAction = onOpenOverlaySettings,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (status.isDeviceOwner) Icons.Default.CheckCircle else Icons.Default.Info,
                        contentDescription = null,
                        tint = if (status.isDeviceOwner) AppColors.StatusActive else AppColors.StatusNeutral,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (status.isDeviceOwner) {
                                "Device Owner: Active (OS-Level Lock)"
                            } else {
                                "Device Owner: Optional (ADB)"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = if (status.isDeviceOwner) {
                                "System-level uninstall lock & app suspension enabled."
                            } else {
                                "Enables OS-level uninstall lock & app suspension via ADB."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!status.isDeviceOwner) {
                    TextButton(onClick = onShowDeviceOwnerHelp) {
                        Text("ADB Setup")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onDisarm,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.PreparationAccent,
                    contentColor = Color.White,
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.LockOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isArmed) {
                        "Disarm — Exit Armed Mode"
                    } else {
                        "Re-verify Disarm & Clear Restrictions"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }

            if (status.isDeviceAdminActive && !status.isDeviceOwner) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onDeactivateDeviceAdmin,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Deactivate Device Administrator",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    subtitle: String,
    isActive: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = if (isActive) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isActive) AppColors.StatusActive else AppColors.StatusWarning,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (isActive) {
            Text(
                text = "Active",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.StatusActive,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        } else {
            OutlinedButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
