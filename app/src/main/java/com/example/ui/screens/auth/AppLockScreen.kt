package com.example.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TygramLogoMark
import com.example.ui.theme.TygramTheme

@Composable
fun AppLockScreen(
    biometricAvailable: Boolean,
    onUnlockPin: (String) -> Boolean,
    onTriggerBiometric: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 420.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(36.dp))
            TygramLogoMark(size = 44.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Tygram Locked",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Enter your 4-digit PIN to continue",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { i ->
                    val filled = i < pin.length
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) MaterialTheme.colorScheme.onBackground
                                else MaterialTheme.colorScheme.background
                            )
                            .border(
                                1.5.dp,
                                if (error != null) TygramTheme.colors.accentRed
                                else MaterialTheme.colorScheme.outline,
                                CircleShape,
                            )
                    )
                }
            }
            if (error != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = error.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = TygramTheme.colors.accentRed,
                )
            }
            if (biometricAvailable) {
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = onTriggerBiometric) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = "Unlock with biometrics",
                        tint = TygramTheme.colors.accentBlue,
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Use Biometrics",
                        color = TygramTheme.colors.accentBlue,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            DarkNumericKeypad(
                onDigit = { d ->
                    error = null
                    if (pin.length < 4) {
                        val next = pin + d
                        pin = next
                        if (next.length == 4) {
                            if (!onUnlockPin(next)) {
                                error = "Incorrect PIN. Try again."
                                pin = ""
                            }
                        }
                    }
                },
                onBackspace = {
                    error = null
                    if (pin.isNotEmpty()) pin = pin.dropLast(1)
                },
            )
        }
    }
}
