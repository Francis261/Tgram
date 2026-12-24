package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.database.AccountEntity
import com.example.core.database.FolderEntity
import com.example.core.preferences.TygramSettings
import com.example.data.telegram.TdLibDiagnostics
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TygramAvatar
import com.example.ui.theme.TygramNoticeBanner
import com.example.ui.theme.TygramPrimaryButton
import com.example.ui.theme.TygramTheme

@Composable
fun SettingsScreen(
    activeAccount: AccountEntity?,
    accountCount: Int,
    settings: TygramSettings,
    onOpenAccounts: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenAutomation: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleCompactMode: (Boolean) -> Unit,
    onCycleLanguage: () -> Unit,
    onCycleNotificationProfile: () -> Unit,
    onLogout: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Settings", style = MaterialTheme.typography.displayMedium)
            IconButton(onClick = onOpenSearch) {
                Icon(Icons.Outlined.Search, contentDescription = "Search settings and app")
            }
        }

        // Profile Row (matches mockup)
        if (activeAccount != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAccounts() }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TygramAvatar(name = activeAccount.displayName, size = 56.dp, accentHex = activeAccount.accentHex)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(activeAccount.displayName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        activeAccount.phoneNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "@${activeAccount.username}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TygramTheme.colors.accentBlue,
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Group 1: Core Preferences (matches mockup clean rounded charcoal card)
        SettingsGroupCard {
            SettingsRowItem(Icons.Outlined.ManageAccounts, "Accounts", "$accountCount account${if (accountCount == 1) "" else "s"}", onOpenAccounts)
            SettingsDivider()
            SettingsRowItem(Icons.Outlined.Lock, "Privacy & Security", if (settings.appLockEnabled) "Locked" else "Off", onOpenPrivacy)
            SettingsDivider()
            SettingsRowItem(Icons.Outlined.NotificationsNone, "Notifications & Sounds", settings.notificationProfile, onCycleNotificationProfile)
            SettingsDivider()
            SettingsRowItem(Icons.Outlined.Download, "Data & Downloads", "Manage cache", onOpenDownloads)
            SettingsDivider()
            SettingsRowItem(Icons.Outlined.Language, "Language", settings.languageLabel, onCycleLanguage)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Group 2: Appearance
        SettingsGroupCard {
            SettingsSwitchRow(Icons.Outlined.DarkMode, "OLED Dark Theme", settings.darkTheme, onToggleDarkTheme)
            SettingsDivider()
            SettingsSwitchRow(Icons.Outlined.Folder, "Compact Chat List", settings.compactChatList, onToggleCompactMode)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Group 3: Tygram Advanced Features
        SettingsGroupCard {
            SettingsRowItem(Icons.Outlined.Folder, "Smart Folders", "Organize chats", onOpenFolders)
            SettingsDivider()
            SettingsRowItem(Icons.Outlined.BookmarkBorder, "Bookmarks Library", "Local vault", onOpenBookmarks)
            SettingsDivider()
            SettingsRowItem(Icons.Outlined.AutoMode, "Automation Engine", "Local rules", onOpenAutomation)
            SettingsDivider()
            SettingsRowItem(Icons.Outlined.AutoAwesome, "Optional AI Assistant", if (settings.aiEnabled) "Gemini AI" else "Disabled", onOpenAiAssistant)
            SettingsDivider()
            SettingsRowItem(Icons.Outlined.Terminal, "TDLib Connection Info", "Diagnostics", onOpenDiagnostics)
        }

        Spacer(modifier = Modifier.height(14.dp))

        SettingsGroupCard {
            SettingsRowItem(
                icon = Icons.AutoMirrored.Outlined.Logout,
                title = "Log Out",
                trailing = "",
                tint = TygramTheme.colors.accentRed,
                onClick = onLogout,
            )
        }

        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(content = { content() })
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = TygramTheme.colors.divider,
        thickness = 0.6.dp,
        modifier = Modifier.padding(start = 52.dp),
    )
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    trailing: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onBackground,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = tint, modifier = Modifier.weight(1f))
        if (trailing.isNotBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    accounts: List<AccountEntity>,
    activeAccountId: String,
    unifiedInbox: Boolean,
    onBack: () -> Unit,
    onSwitchAccount: (String) -> Unit,
    onAddAccount: (String, String, String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onToggleUnifiedInbox: (Boolean) -> Unit,
) {
    var showAddSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("Accounts", style = MaterialTheme.typography.headlineMedium)
            }
            IconButton(onClick = { showAddSheet = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add account")
            }
        }

        SettingsGroupCard {
            SettingsSwitchRow(Icons.Outlined.ManageAccounts, "Unified Inbox (all accounts)", unifiedInbox, onToggleUnifiedInbox)
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(accounts, key = { it.id }) { acc ->
                val isActive = acc.id == activeAccountId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onSwitchAccount(acc.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TygramAvatar(acc.displayName, size = 46.dp, accentHex = acc.accentHex)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(acc.phoneNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (isActive) {
                                Text("Active account", style = MaterialTheme.typography.labelSmall, color = TygramTheme.colors.accentBlue)
                            }
                        }
                        if (accounts.size > 1 && !acc.isPrimary) {
                            IconButton(onClick = { onRemoveAccount(acc.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Remove account", tint = TygramTheme.colors.accentRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("+1 ") }
        var username by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Add Isolated Account", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, prefix = { Text("@") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                TygramPrimaryButton(
                    text = "Add Account",
                    enabled = name.trim().length >= 2,
                    onClick = {
                        showAddSheet = false
                        onAddAccount(name, phone, username)
                    },
                )
            }
        }
    }
}

@Composable
fun PrivacySecurityScreen(
    settings: TygramSettings,
    biometricAvailable: Boolean,
    onBack: () -> Unit,
    onEnablePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleScreenshotProtection: (Boolean) -> Unit,
    onToggleHidePreviews: (Boolean) -> Unit,
    onClearLocalData: () -> Unit,
) {
    var showPinDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Privacy & Security", style = MaterialTheme.typography.headlineMedium)
        }

        TygramNoticeBanner(
            text = "Ordinary Telegram cloud chats are client-server encrypted for multi-device sync, NOT end-to-end encrypted. Only Secret Chats provide E2E protection.",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )

        Spacer(modifier = Modifier.height(8.dp))
        SettingsGroupCard {
            SettingsSwitchRow(
                icon = Icons.Outlined.Lock,
                title = "4-Digit PIN App Lock",
                checked = settings.appLockEnabled,
                onCheckedChange = { enable ->
                    if (enable) showPinDialog = true else onDisablePin()
                },
            )
            SettingsDivider()
            SettingsSwitchRow(
                icon = Icons.Outlined.Lock,
                title = if (biometricAvailable) "Biometric Unlock" else "Biometric Unlock (unavailable)",
                checked = settings.biometricEnabled && settings.appLockEnabled,
                onCheckedChange = { if (biometricAvailable && settings.appLockEnabled) onToggleBiometric(it) },
            )
            SettingsDivider()
            SettingsSwitchRow(
                icon = Icons.Outlined.Lock,
                title = "Block Screenshots (FLAG_SECURE)",
                checked = settings.screenshotProtection,
                onCheckedChange = onToggleScreenshotProtection,
            )
            SettingsDivider()
            SettingsSwitchRow(
                icon = Icons.Outlined.Lock,
                title = "Hide Chat List Previews",
                checked = settings.hideSensitivePreviews,
                onCheckedChange = onToggleHidePreviews,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        SettingsGroupCard {
            SettingsRowItem(
                icon = Icons.Outlined.Delete,
                title = "Clear All Local Data & Reset",
                trailing = "",
                tint = TygramTheme.colors.accentRed,
                onClick = { showClearDialog = true },
            )
        }
    }

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set 4-Digit PIN") },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pinInput = it },
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = pinInput.length == 4,
                    onClick = {
                        onEnablePin(pinInput)
                        showPinDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Local Data?") },
            text = { Text("This deletes your local database, bookmarks, rules, and resets preferences.") },
            confirmButton = {
                TextButton(onClick = { showClearDialog = false; onClearLocalData() }) {
                    Text("Clear", color = TygramTheme.colors.accentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun SmartFoldersScreen(
    folders: List<FolderEntity>,
    onBack: () -> Unit,
    onAddFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Smart Folders", style = MaterialTheme.typography.headlineMedium)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("New folder name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(
                enabled = name.trim().isNotBlank(),
                onClick = {
                    onAddFolder(name, "CUSTOM")
                    name = ""
                },
            ) { Text("Create") }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            items(folders, key = { it.id }) { folder ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Folder, null, tint = TygramTheme.colors.accentBlue)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(folder.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Long-press any chat to assign this folder",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDeleteFolder(folder.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete folder")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TdLibDiagnosticsScreen(
    diagnostics: TdLibDiagnostics,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("TDLib Diagnostics", style = MaterialTheme.typography.headlineMedium)
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TygramNoticeBanner(text = diagnostics.modeDescription)

            DiagCard("Native libtdjson.so Loaded", if (diagnostics.isNativeLibraryLoaded) "Yes" else "No (not compiled in cloud build)")
            DiagCard("Target Interface", diagnostics.tdLibTargetVersion)
            DiagCard(
                "API Credentials (AI Studio Secrets)",
                when {
                    diagnostics.apiCredentialsConfigured -> "Configured via BuildConfig (values masked)"
                    diagnostics.apiIdPresent || diagnostics.apiHashPresent ->
                        "Partially configured (ID: ${if (diagnostics.apiIdPresent) "set" else "missing"}, Hash: ${if (diagnostics.apiHashPresent) "set" else "missing"})"
                    else -> "Unset — add TELEGRAM_API_ID & TELEGRAM_API_HASH in Secrets"
                },
            )
            DiagCard("Supported Device ABIs", diagnostics.supportedAbis.joinToString(", "))
            DiagCard("Encryption Model", diagnostics.encryptionNote)
            DiagCard(
                "Cross-Platform Status",
                "This environment builds native Android APKs (Kotlin / Jetpack Compose). An iOS / Xcode target requires macOS and native TDLib xcframework packaging."
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DiagCard(label: String, value: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily))
        }
    }
}
