package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.CountryCodeOption
import com.example.domain.model.DefaultCountryCodes
import com.example.domain.model.TdLibAuthState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TygramBlack
import com.example.ui.theme.TygramLogoMark
import com.example.ui.theme.TygramNoticeBanner
import com.example.ui.theme.TygramPrimaryButton
import com.example.ui.theme.TygramTheme
import com.example.ui.theme.TygramWhite
import kotlinx.coroutines.launch

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TygramBlack),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_tygram_bg_pattern_1798092136530),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.85f,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TygramLogoMark(color = TygramWhite, size = 84.dp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Tygram",
                style = MaterialTheme.typography.displayLarge,
                color = TygramWhite,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Connect • Share • Discover",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF9E9EA8),
                letterSpacing = 0.6.sp,
            )
        }
    }
}

private data class OnboardingPageData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector?,
    val highlightTag: String,
)

@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    onSkipToWorkspace: () -> Unit,
) {
    val pages = remember {
        listOf(
            OnboardingPageData(
                title = "Welcome to Tygram",
                subtitle = "A faster, smarter, and calmer Telegram experience built for OLED clarity.",
                icon = null,
                highlightTag = "CONNECT",
            ),
            OnboardingPageData(
                title = "Your Social Channel Feed",
                subtitle = "Browse Telegram channels in a clean timeline with keyword filters, video & image tabs, and local bookmarks.",
                icon = Icons.Outlined.DynamicFeed,
                highlightTag = "DISCOVER",
            ),
            OnboardingPageData(
                title = "Private & Automated",
                subtitle = "Organize chats with smart folders, run local automation rules, and lock access with PIN or biometrics.",
                icon = Icons.Outlined.Lock,
                highlightTag = "CONTROL",
            ),
        )
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_tygram_bg_pattern_1798092136530),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.4f,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onSkipToWorkspace,
                    modifier = Modifier.testTag("onboarding_skip_button"),
                ) {
                    Text(
                        text = "Skip",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
            ) { index ->
                val page = pages[index]
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    OnboardingArtworkCard(icon = page.icon)
                    Spacer(modifier = Modifier.height(36.dp))
                    Text(
                        text = page.highlightTag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            letterSpacing = 2.sp,
                        ),
                        color = TygramTheme.colors.accentBlue,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = page.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pages.size) { i ->
                    val active = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (active) 22.dp else 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.onBackground
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            TygramPrimaryButton(
                text = if (pagerState.currentPage == pages.lastIndex) "Get Started" else "Next",
                onClick = {
                    if (pagerState.currentPage == pages.lastIndex) {
                        onGetStarted()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                modifier = Modifier.testTag("onboarding_get_started_button"),
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun OnboardingArtworkCard(icon: ImageVector?) {
    Box(
        modifier = Modifier
            .size(220.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Abstract layered geometric message forms inspired by Tygram's visual identity
        Surface(
            modifier = Modifier
                .size(width = 148.dp, height = 74.dp)
                .align(Alignment.TopStart)
                .padding(top = 8.dp, start = 4.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.75f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline)
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.5f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        Surface(
            modifier = Modifier
                .size(width = 152.dp, height = 72.dp)
                .align(Alignment.BottomEnd)
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.8f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline)
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.45f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        Surface(
            modifier = Modifier
                .size(92.dp)
                .align(Alignment.Center)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (icon == null) {
                    TygramLogoMark(color = MaterialTheme.colorScheme.onBackground, size = 48.dp)
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthFlowScreen(
    authState: TdLibAuthState,
    authError: String?,
    onSubmitPhone: (String) -> Unit,
    onSubmitCode: (String) -> Unit,
    onSubmitTwoFactor: (String) -> Unit,
    onFinishSetup: (String, String, String) -> Unit,
    onBackToPhone: () -> Unit,
    onSkipToWorkspace: () -> Unit,
    onClearError: () -> Unit,
) {
    var selectedCountry by remember { mutableStateOf(DefaultCountryCodes[2]) }
    var phoneDigits by remember { mutableStateOf("8123456789") }
    var showCountrySheet by remember { mutableStateOf(false) }

    var codeDigits by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("Francis Udochukwu") }
    var username by remember { mutableStateOf("francis_u") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 500.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (authState is TdLibAuthState.WaitPhoneNumber) {
                    Spacer(modifier = Modifier.size(48.dp))
                } else {
                    IconButton(onClick = onBackToPhone) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                }
                TextButton(onClick = onSkipToWorkspace) {
                    Text(
                        text = "Open Workspace",
                        color = TygramTheme.colors.accentBlue,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when (authState) {
                is TdLibAuthState.WaitPhoneNumber, TdLibAuthState.Uninitialized -> {
                    Text(
                        text = "Your Phone Number",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Enter your number to initialize your TDLib session state.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    TygramNoticeBanner(
                        text = "Local TDLib Workspace active. Native libtdjson.so + Telegram API credentials are needed for live SMS/MTProto sign-in.",
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    // Country Selector
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showCountrySheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = selectedCountry.flag, fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "${selectedCountry.name}  (${selectedCountry.dialCode})",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Select country",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Phone Display Pill
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = selectedCountry.dialCode,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = phoneDigits.ifEmpty { "Phone number" },
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (phoneDigits.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }

                    AuthErrorText(authError)
                    Spacer(modifier = Modifier.height(20.dp))

                    TygramPrimaryButton(
                        text = "Continue",
                        onClick = { onSubmitPhone("${selectedCountry.dialCode} $phoneDigits") },
                        modifier = Modifier.testTag("auth_continue_button"),
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    DarkNumericKeypad(
                        onDigit = { d ->
                            onClearError()
                            if (phoneDigits.length < 13) phoneDigits += d
                        },
                        onBackspace = {
                            onClearError()
                            if (phoneDigits.isNotEmpty()) phoneDigits = phoneDigits.dropLast(1)
                        },
                    )
                }

                is TdLibAuthState.WaitCode -> {
                    Text(
                        text = "Enter Code",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Verification step for ${authState.phoneNumber}. Enter any 5 digits (end in 22 to preview the 2FA password step).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    ) {
                        repeat(authState.codeLength) { i ->
                            val ch = codeDigits.getOrNull(i)?.toString() ?: ""
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .border(
                                        width = if (codeDigits.length == i) 1.5.dp else 1.dp,
                                        color = if (codeDigits.length == i) TygramTheme.colors.accentBlue
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(14.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ch,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }

                    AuthErrorText(authError)
                    Spacer(modifier = Modifier.height(24.dp))
                    TygramPrimaryButton(
                        text = "Verify Code",
                        enabled = codeDigits.length == authState.codeLength,
                        onClick = { onSubmitCode(codeDigits) },
                        modifier = Modifier.testTag("auth_verify_code_button"),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    DarkNumericKeypad(
                        onDigit = { d ->
                            onClearError()
                            if (codeDigits.length < authState.codeLength) codeDigits += d
                        },
                        onBackspace = {
                            onClearError()
                            if (codeDigits.isNotEmpty()) codeDigits = codeDigits.dropLast(1)
                        },
                    )
                }

                is TdLibAuthState.WaitPassword -> {
                    Text(
                        text = "Two-Step Password",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = authState.passwordHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; onClearError() },
                        label = { Text("Cloud Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TygramTheme.colors.accentBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                    AuthErrorText(authError)
                    Spacer(modifier = Modifier.height(24.dp))
                    TygramPrimaryButton(
                        text = "Continue",
                        onClick = { onSubmitTwoFactor(password) },
                    )
                }

                is TdLibAuthState.AccountSetup -> {
                    Text(
                        text = "Set Up Profile",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Personalize your local Tygram account profile.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it; onClearError() },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    AuthErrorText(authError)
                    Spacer(modifier = Modifier.height(24.dp))
                    TygramPrimaryButton(
                        text = "Enter Tygram",
                        onClick = { onFinishSetup(displayName, username, authState.phoneNumber) },
                        modifier = Modifier.testTag("auth_finish_setup_button"),
                    )
                }

                is TdLibAuthState.Error -> {
                    AuthErrorText(authState.message)
                    Spacer(modifier = Modifier.height(16.dp))
                    TygramPrimaryButton(text = "Try Again", onClick = onBackToPhone)
                }

                is TdLibAuthState.Ready -> Unit
            }
        }
    }

    if (showCountrySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCountrySheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Text(
                text = "Choose Country",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            LazyColumn(modifier = Modifier.padding(bottom = 24.dp)) {
                items(DefaultCountryCodes, key = { it.iso }) { option: CountryCodeOption ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedCountry = option
                                showCountrySheet = false
                            }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = option.flag, fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(text = option.name, style = MaterialTheme.typography.bodyLarge)
                        }
                        Text(
                            text = option.dialCode,
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthErrorText(error: String?) {
    AnimatedVisibility(visible = !error.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
        Text(
            text = error.orEmpty(),
            color = TygramTheme.colors.accentRed,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
fun DarkNumericKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = listOf(
        listOf("1" to "", "2" to "ABC", "3" to "DEF"),
        listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
        listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (num, letters) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onDigit(num) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = num,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (letters.isNotEmpty()) {
                                Text(
                                    text = letters,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onDigit("0") },
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onBackspace() },
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                        contentDescription = "Backspace",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}
