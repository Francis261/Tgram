package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.model.TdLibAuthState
import com.example.ui.navigation.TygramRoutes
import com.example.ui.navigation.TygramTopLevelTabs
import com.example.ui.screens.auth.AppLockScreen
import com.example.ui.screens.auth.AuthFlowScreen
import com.example.ui.screens.auth.OnboardingScreen
import com.example.ui.screens.auth.SplashScreen
import com.example.ui.screens.chats.ChatsListScreen
import com.example.ui.screens.chats.ContactsScreen
import com.example.ui.screens.chats.ConversationScreen
import com.example.ui.screens.feed.DiscoverChannelsScreen
import com.example.ui.screens.feed.SocialFeedScreen
import com.example.ui.screens.library.BookmarksScreen
import com.example.ui.screens.library.DownloadsScreen
import com.example.ui.screens.productivity.AiAssistantScreen
import com.example.ui.screens.productivity.AutomationScreen
import com.example.ui.screens.productivity.GlobalSearchScreen
import com.example.ui.screens.productivity.NotificationsScreen
import com.example.ui.screens.settings.AccountsScreen
import com.example.ui.screens.settings.PrivacySecurityScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.SmartFoldersScreen
import com.example.ui.screens.settings.TdLibDiagnosticsScreen
import com.example.ui.theme.TygramTheme
import com.example.ui.viewmodel.TygramViewModel

@Composable
fun TygramApp(
    viewModel: TygramViewModel,
    biometricAvailable: Boolean,
    onRequestBiometric: (onSuccess: () -> Unit) -> Unit,
    deepLinkChatId: String?,
    onDeepLinkConsumed: () -> Unit,
) {
    val isAppReady by viewModel.isAppReady.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var showOnboarding by remember { mutableStateOf(true) }
    var aiInitialPrompt by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    TygramTheme(darkTheme = settings.darkTheme) {
        if (!isAppReady) {
            SplashScreen()
            return@TygramTheme
        }

        if (!settings.isAuthenticated && authState !is TdLibAuthState.Ready) {
            if (!settings.onboardingCompleted && showOnboarding) {
                OnboardingScreen(
                    onGetStarted = { showOnboarding = false },
                    onSkipToWorkspace = { viewModel.skipToWorkspace() },
                )
            } else {
                AuthFlowScreen(
                    authState = authState,
                    authError = authError,
                    onSubmitPhone = viewModel::submitPhone,
                    onSubmitCode = viewModel::submitCode,
                    onSubmitTwoFactor = viewModel::submitTwoFactor,
                    onFinishSetup = viewModel::finishSetup,
                    onBackToPhone = viewModel::resetAuthToPhone,
                    onSkipToWorkspace = viewModel::skipToWorkspace,
                    onClearError = viewModel::clearAuthError,
                )
            }
            return@TygramTheme
        }

        if (settings.appLockEnabled && !isUnlocked) {
            AppLockScreen(
                biometricAvailable = biometricAvailable && settings.biometricEnabled,
                onUnlockPin = viewModel::unlockWithPin,
                onTriggerBiometric = {
                    onRequestBiometric { viewModel.markUnlocked() }
                },
            )
            return@TygramTheme
        }

        val accounts by viewModel.accounts.collectAsStateWithLifecycle()
        val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
        val visibleChats by viewModel.visibleChats.collectAsStateWithLifecycle()
        val allChats by viewModel.allChats.collectAsStateWithLifecycle()
        val recentMessages by viewModel.recentMessages.collectAsStateWithLifecycle()
        val contacts by viewModel.contacts.collectAsStateWithLifecycle()
        val feedPosts by viewModel.feedPosts.collectAsStateWithLifecycle()
        val discoverChannels by viewModel.discoverChannels.collectAsStateWithLifecycle()
        val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
        val folders by viewModel.folders.collectAsStateWithLifecycle()
        val automationRules by viewModel.automationRules.collectAsStateWithLifecycle()
        val automationLogs by viewModel.automationLogs.collectAsStateWithLifecycle()
        val downloads by viewModel.downloads.collectAsStateWithLifecycle()
        val notifications by viewModel.notifications.collectAsStateWithLifecycle()
        val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
        val aiState by viewModel.aiState.collectAsStateWithLifecycle()

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val isTopLevel = currentRoute in TygramTopLevelTabs.map { it.route }

        LaunchedEffect(deepLinkChatId) {
            if (!deepLinkChatId.isNullOrBlank()) {
                navController.navigate(TygramRoutes.conversation(deepLinkChatId))
                onDeepLinkConsumed()
            }
        }

        fun navigateTopLevel(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (isTopLevel && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            TygramTopLevelTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = TygramTheme.colors.accentBlue.copy(alpha = 0.16f),
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isTopLevel && useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.background,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                        ) {
                            TygramTopLevelTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = TygramRoutes.CHATS,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (isTopLevel) Modifier.windowInsetsPadding(WindowInsets.statusBars)
                                else Modifier
                            ),
                    ) {
                        composable(TygramRoutes.CHATS) {
                            ChatsListScreen(
                                chats = visibleChats,
                                folders = folders,
                                accounts = accounts,
                                activeAccount = activeAccount,
                                compactMode = settings.compactChatList,
                                unifiedInbox = settings.unifiedInbox,
                                hideSensitivePreviews = settings.hideSensitivePreviews,
                                onOpenChat = { id ->
                                    viewModel.markChatRead(id)
                                    navController.navigate(TygramRoutes.conversation(id))
                                },
                                onOpenSearch = { navController.navigate(TygramRoutes.SEARCH) },
                                onOpenFolders = { navController.navigate(TygramRoutes.FOLDERS) },
                                onOpenBookmarks = { navController.navigate(TygramRoutes.BOOKMARKS) },
                                onOpenDiscover = { navController.navigate(TygramRoutes.DISCOVER) },
                                onSwitchAccount = viewModel::switchAccount,
                                onCreateChat = { title, kind ->
                                    viewModel.createChat(title, kind) { id ->
                                        navController.navigate(TygramRoutes.conversation(id))
                                    }
                                },
                                onTogglePin = viewModel::togglePinChat,
                                onToggleMute = viewModel::toggleMuteChat,
                                onToggleArchive = viewModel::toggleArchiveChat,
                                onToggleFolder = viewModel::toggleChatFolder,
                                onDeleteChat = viewModel::deleteChat,
                            )
                        }

                        composable(TygramRoutes.CONTACTS) {
                            ContactsScreen(
                                contacts = contacts,
                                onOpenChat = { id -> navController.navigate(TygramRoutes.conversation(id)) },
                                onOpenDiscover = { navController.navigate(TygramRoutes.DISCOVER) },
                                onAddContact = { name, phone, user ->
                                    viewModel.addContact(name, phone, user) { id ->
                                        navController.navigate(TygramRoutes.conversation(id))
                                    }
                                },
                            )
                        }

                        composable(TygramRoutes.FEED) {
                            SocialFeedScreen(
                                posts = feedPosts,
                                settings = settings,
                                onToggleLike = viewModel::togglePostLike,
                                onToggleRepost = viewModel::togglePostRepost,
                                onToggleBookmark = viewModel::togglePostBookmark,
                                onHidePost = viewModel::hidePost,
                                onHideChannel = viewModel::hideChannel,
                                onUnhideChannel = viewModel::unhideChannel,
                                onOpenChannel = { chatId -> navController.navigate(TygramRoutes.conversation(chatId)) },
                                onOpenDiscover = { navController.navigate(TygramRoutes.DISCOVER) },
                                onOpenSearch = { navController.navigate(TygramRoutes.SEARCH) },
                                onSetSortMode = viewModel::setFeedSortMode,
                                onSetExcludeMuted = viewModel::setFeedExcludeMuted,
                                onToggleMutedKeyword = viewModel::toggleMutedKeyword,
                                onPublishLocalPost = viewModel::publishLocalPost,
                                onQueueDownload = viewModel::startDownload,
                                onNotify = viewModel::showMessage,
                            )
                        }

                        composable(TygramRoutes.NOTIFICATIONS) {
                            NotificationsScreen(
                                notifications = notifications,
                                activeProfile = settings.notificationProfile,
                                onMarkRead = viewModel::markNotificationRead,
                                onMarkAllRead = viewModel::markAllNotificationsRead,
                                onOpenTarget = { type, id ->
                                    when (type) {
                                        "CHAT" -> navController.navigate(TygramRoutes.conversation(id))
                                        "FEED" -> navigateTopLevel(TygramRoutes.FEED)
                                        "AUTOMATION" -> navController.navigate(TygramRoutes.AUTOMATION)
                                    }
                                },
                            )
                        }

                        composable(TygramRoutes.SETTINGS) {
                            SettingsScreen(
                                activeAccount = activeAccount,
                                accountCount = accounts.size,
                                settings = settings,
                                onOpenAccounts = { navController.navigate(TygramRoutes.ACCOUNTS) },
                                onOpenPrivacy = { navController.navigate(TygramRoutes.PRIVACY) },
                                onOpenDownloads = { navController.navigate(TygramRoutes.DOWNLOADS) },
                                onOpenBookmarks = { navController.navigate(TygramRoutes.BOOKMARKS) },
                                onOpenFolders = { navController.navigate(TygramRoutes.FOLDERS) },
                                onOpenAutomation = { navController.navigate(TygramRoutes.AUTOMATION) },
                                onOpenAiAssistant = {
                                    aiInitialPrompt = ""
                                    viewModel.resetAiState()
                                    navController.navigate(TygramRoutes.AI_ASSISTANT)
                                },
                                onOpenDiagnostics = { navController.navigate(TygramRoutes.TDLIB_DIAGNOSTICS) },
                                onOpenSearch = { navController.navigate(TygramRoutes.SEARCH) },
                                onToggleDarkTheme = viewModel::setDarkTheme,
                                onToggleCompactMode = viewModel::setCompactChatList,
                                onCycleLanguage = {
                                    val langs = listOf("English", "Spanish", "French", "German", "Japanese")
                                    val next = langs[(langs.indexOf(settings.languageLabel) + 1) % langs.size]
                                    viewModel.setLanguageLabel(next)
                                },
                                onCycleNotificationProfile = {
                                    val profiles = listOf("Balanced", "All Alerts", "Focus", "Silent")
                                    val next = profiles[(profiles.indexOf(settings.notificationProfile) + 1) % profiles.size]
                                    viewModel.setNotificationProfile(next)
                                },
                                onLogout = viewModel::logout,
                            )
                        }

                        composable(
                            route = TygramRoutes.CONVERSATION,
                            arguments = listOf(navArgument("chatId") { type = NavType.StringType }),
                        ) { entry ->
                            val chatId = entry.arguments?.getString("chatId") ?: return@composable
                            val chat by viewModel.observeChat(chatId).collectAsStateWithLifecycle(initialValue = null)
                            val messages by viewModel.observeMessages(chatId).collectAsStateWithLifecycle(initialValue = emptyList())
                            ConversationScreen(
                                chat = chat,
                                messages = messages,
                                allChats = allChats,
                                onBack = { navController.popBackStack() },
                                onSendMessage = { text, kind, replyId, replyPreview, uri, label, dur, sched ->
                                    viewModel.sendMessage(chatId, text, kind, replyId, replyPreview, uri, label, dur, sched)
                                },
                                onSaveDraft = { draft -> viewModel.saveDraft(chatId, draft) },
                                onEditMessage = viewModel::editMessage,
                                onDeleteMessage = viewModel::deleteMessage,
                                onSendScheduledNow = viewModel::sendScheduledNow,
                                onTogglePin = viewModel::toggleMessagePin,
                                onToggleBookmark = viewModel::toggleMessageBookmark,
                                onToggleReaction = viewModel::toggleReaction,
                                onVotePoll = viewModel::votePoll,
                                onForwardMessage = viewModel::forwardMessage,
                                onTranslateMessage = viewModel::translateMessagePreview,
                                onQueueDownload = viewModel::startDownload,
                                onOpenAiSummarize = { excerpt ->
                                    aiInitialPrompt = excerpt
                                    viewModel.resetAiState()
                                    navController.navigate(TygramRoutes.AI_ASSISTANT)
                                },
                                onUpdateNotificationProfile = { profile ->
                                    viewModel.updateChatNotificationProfile(chatId, profile)
                                },
                                onNotify = viewModel::showMessage,
                            )
                        }

                        composable(TygramRoutes.DISCOVER) {
                            DiscoverChannelsScreen(
                                channels = discoverChannels,
                                onBack = { navController.popBackStack() },
                                onToggleJoin = viewModel::toggleJoinChannel,
                                onToggleSave = viewModel::toggleSaveChannel,
                            )
                        }

                        composable(TygramRoutes.SEARCH) {
                            GlobalSearchScreen(
                                chats = allChats,
                                messages = recentMessages,
                                contacts = contacts,
                                feedPosts = feedPosts,
                                channels = discoverChannels,
                                bookmarks = bookmarks,
                                downloads = downloads,
                                history = searchHistory,
                                onBack = { navController.popBackStack() },
                                onRecordSearch = viewModel::recordSearch,
                                onDeleteHistory = viewModel::deleteSearchHistory,
                                onClearHistory = viewModel::clearSearchHistory,
                                onOpenChat = { id -> navController.navigate(TygramRoutes.conversation(id)) },
                                onOpenDiscover = { navController.navigate(TygramRoutes.DISCOVER) },
                                onOpenBookmarks = { navController.navigate(TygramRoutes.BOOKMARKS) },
                                onOpenDownloads = { navController.navigate(TygramRoutes.DOWNLOADS) },
                                onOpenFeed = { navigateTopLevel(TygramRoutes.FEED) },
                            )
                        }

                        composable(TygramRoutes.BOOKMARKS) {
                            BookmarksScreen(
                                bookmarks = bookmarks,
                                onBack = { navController.popBackStack() },
                                onAddBookmark = viewModel::addBookmark,
                                onDeleteBookmark = viewModel::deleteBookmark,
                            )
                        }

                        composable(TygramRoutes.DOWNLOADS) {
                            DownloadsScreen(
                                downloads = downloads,
                                onBack = { navController.popBackStack() },
                                onTogglePauseResume = viewModel::toggleDownloadPauseResume,
                                onDelete = viewModel::deleteDownload,
                            )
                        }

                        composable(TygramRoutes.AUTOMATION) {
                            AutomationScreen(
                                rules = automationRules,
                                logs = automationLogs,
                                onBack = { navController.popBackStack() },
                                onSaveRule = viewModel::saveAutomationRule,
                                onToggleRule = viewModel::toggleAutomationRule,
                                onDeleteRule = viewModel::deleteAutomationRule,
                                onClearLogs = viewModel::clearAutomationLogs,
                            )
                        }

                        composable(TygramRoutes.AI_ASSISTANT) {
                            AiAssistantScreen(
                                initialPrompt = aiInitialPrompt,
                                aiEnabled = settings.aiEnabled,
                                consentGranted = settings.aiConsentGranted,
                                aiState = aiState,
                                onBack = { navController.popBackStack() },
                                onSetAiEnabled = viewModel::setAiEnabled,
                                onSetConsentGranted = viewModel::setAiConsentGranted,
                                onRunTool = viewModel::runAiTool,
                                onCancelGeneration = viewModel::cancelAiGeneration,
                                onNotify = viewModel::showMessage,
                            )
                        }

                        composable(TygramRoutes.ACCOUNTS) {
                            AccountsScreen(
                                accounts = accounts,
                                activeAccountId = settings.activeAccountId,
                                unifiedInbox = settings.unifiedInbox,
                                onBack = { navController.popBackStack() },
                                onSwitchAccount = viewModel::switchAccount,
                                onAddAccount = viewModel::addAccount,
                                onRemoveAccount = viewModel::removeAccount,
                                onToggleUnifiedInbox = viewModel::setUnifiedInbox,
                            )
                        }

                        composable(TygramRoutes.PRIVACY) {
                            PrivacySecurityScreen(
                                settings = settings,
                                biometricAvailable = biometricAvailable,
                                onBack = { navController.popBackStack() },
                                onEnablePin = viewModel::enablePinLock,
                                onDisablePin = viewModel::disablePinLock,
                                onToggleBiometric = viewModel::setBiometricEnabled,
                                onToggleScreenshotProtection = viewModel::setScreenshotProtection,
                                onToggleHidePreviews = viewModel::setHideSensitivePreviews,
                                onClearLocalData = viewModel::clearLocalDataAndReset,
                            )
                        }

                        composable(TygramRoutes.FOLDERS) {
                            SmartFoldersScreen(
                                folders = folders,
                                onBack = { navController.popBackStack() },
                                onAddFolder = viewModel::addFolder,
                                onDeleteFolder = viewModel::deleteFolder,
                            )
                        }

                        composable(TygramRoutes.TDLIB_DIAGNOSTICS) {
                            TdLibDiagnosticsScreen(
                                diagnostics = viewModel.tdLibDiagnostics,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}
