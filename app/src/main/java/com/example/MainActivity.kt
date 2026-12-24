package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.security.SecurityManager
import com.example.core.security.configureAppCheck
import com.example.ui.TygramApp
import com.example.ui.viewmodel.TygramViewModel

class MainActivity : FragmentActivity() {

    private val viewModel: TygramViewModel by viewModels {
        TygramViewModel.Factory((application as TygramApplication).container.repository)
    }

    private var deepLinkChatId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
        )
        handleIntent(intent)

        val biometricAvailable = SecurityManager.canUseBiometrics(this)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            LaunchedEffect(settings.screenshotProtection) {
                SecurityManager.applyScreenshotProtection(this@MainActivity, settings.screenshotProtection)
            }

            LaunchedEffect(settings.darkTheme) {
                if (settings.darkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
                        navigationBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
                    )
                }
            }

            TygramApp(
                viewModel = viewModel,
                biometricAvailable = biometricAvailable,
                onRequestBiometric = { onSuccess ->
                    SecurityManager.authenticateWithBiometric(
                        activity = this@MainActivity,
                        onSuccess = onSuccess,
                        onError = { msg -> viewModel.showMessage(msg) },
                    )
                },
                deepLinkChatId = deepLinkChatId,
                onDeepLinkConsumed = { deepLinkChatId = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "tygram" && data.host == "chat") {
            val chatId = data.lastPathSegment
            if (!chatId.isNullOrBlank()) deepLinkChatId = chatId
        }
    }
}
