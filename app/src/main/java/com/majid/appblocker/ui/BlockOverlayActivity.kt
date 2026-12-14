package com.majid.appblocker.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.majid.appblocker.ui.theme.AppBlockerTheme
import com.majid.appblocker.ui.theme.AppColors

/**
 * Full-screen high-visibility blocking screen displayed whenever a blocked app launch,
 * blocked app installation, or Armed-Mode tampering attempt is intercepted.
 */
class BlockOverlayActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    navigateToHome()
                }
            },
        )

        renderIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        renderIntent(intent)
    }

    private fun renderIntent(intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Access Blocked"
        val message = intent.getStringExtra(EXTRA_MESSAGE)
            ?: "This action is blocked by App Blocker."
        val targetName = intent.getStringExtra(EXTRA_TARGET_NAME).orEmpty()

        setContent {
            AppBlockerTheme {
                BlockOverlayContent(
                    title = title,
                    message = message,
                    targetName = targetName,
                    onGoHome = ::navigateToHome,
                )
            }
        }
    }

    private fun navigateToHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        const val EXTRA_TITLE = "extra_block_title"
        const val EXTRA_MESSAGE = "extra_block_message"
        const val EXTRA_TARGET_NAME = "extra_block_target"
    }
}

@Composable
private fun BlockOverlayContent(
    title: String,
    message: String,
    targetName: String,
    onGoHome: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AppColors.OverlayBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.OverlayBackground)
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Default.Block,
                contentDescription = "Blocked",
                tint = Color.White,
                modifier = Modifier.size(88.dp),
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            if (targetName.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = targetName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.OverlayTargetAccent,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(36.dp))
            Button(
                onClick = onGoHome,
                modifier = Modifier.fillMaxWidth(0.75f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = AppColors.OverlayBackground,
                ),
            ) {
                Text(
                    text = "Return to Home Screen",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
