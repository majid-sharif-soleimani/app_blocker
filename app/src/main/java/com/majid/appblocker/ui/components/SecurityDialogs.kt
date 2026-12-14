package com.majid.appblocker.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majid.appblocker.ui.theme.AppColors

@Composable
fun ConfirmArmDialog(
    isCoreProtectionReady: Boolean,
    onConfirmArm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Activate Armed Mode Permanently?",
                color = AppColors.ArmedAccent,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column {
                Text(
                    text = "This action is strictly ONE-WAY and IRREVERSIBLE. Once Armed Mode is active, you will not be able to return to Preparation Mode or uninstall App Blocker.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!isCoreProtectionReady) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Tip: Enable Accessibility Protection and Device Administrator first for maximum enforcement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.StatusWarning,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmArm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.ArmedDangerButton,
                    contentColor = Color.White,
                ),
            ) {
                Text("Yes, Arm Permanently")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun DeviceOwnerInfoDialog(
    adbCommand: String,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Optional OS-Level Lock (Device Owner)") },
        text = {
            Column {
                Text(
                    text = "App Blocker works out of the box with Accessibility & Device Admin. For true OS-level uninstall lock and system app suspension (even in Safe Mode), run this command once via ADB from a computer:",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = adbCommand,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                if (copied) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Command copied to clipboard.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.StatusActive,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    clipboard.setText(AnnotatedString(adbCommand))
                    copied = true
                },
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(" Copy Command")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
