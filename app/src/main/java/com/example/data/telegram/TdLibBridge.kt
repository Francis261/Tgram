package com.example.data.telegram

import com.example.BuildConfig
import com.example.domain.model.TdLibAuthState
import com.example.domain.model.TdLibConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Configuration contract for real TDLib MTProto builds.
 * Supply real values obtained from https://my.telegram.org via AI Studio Secrets
 * and package native libtdjson.so binaries for arm64-v8a / armeabi-v7a / x86_64.
 */
object TelegramApiConfig {
    val apiId: Int?
        get() = BuildConfig.TELEGRAM_API_ID.trim().toIntOrNull()?.takeIf { it > 0 }

    val hasValidApiHash: Boolean
        get() {
            val hash = BuildConfig.TELEGRAM_API_HASH.trim()
            return hash.length >= 16 && !hash.startsWith("YOUR_")
        }

    val isConfigured: Boolean
        get() = apiId != null && hasValidApiHash
}

data class TdLibDiagnostics(
    val isNativeLibraryLoaded: Boolean,
    val apiCredentialsConfigured: Boolean,
    val apiIdPresent: Boolean,
    val apiHashPresent: Boolean,
    val supportedAbis: List<String>,
    val tdLibTargetVersion: String = "1.8.x (tdjson C++ interface)",
    val encryptionNote: String = "Cloud chats use MTProto client-server encryption. Only Secret Chats are E2E encrypted.",
    val modeDescription: String,
)

/**
 * JNI bridge contract for native TDLib (`libtdjson.so` + `libtygram_tdjson_jni.so`).
 * Safely detects absence of the native C++ binaries without crashing.
 */
object TdLibNativeBridge {
    val isCoreLoaded: Boolean = try {
        System.loadLibrary("tdjson")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    } catch (_: SecurityException) {
        false
    }

    val isLoaded: Boolean = if (isCoreLoaded) {
        try {
            System.loadLibrary("tygram_tdjson_jni")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        } catch (_: SecurityException) {
            false
        }
    } else {
        false
    }

    external fun tdJsonClientCreate(): Long
    external fun tdJsonClientSend(clientId: Long, requestJson: String)
    external fun tdJsonClientReceive(clientId: Long, timeoutSeconds: Double): String?
    external fun tdJsonClientDestroy(clientId: Long)
}

/**
 * Clean abstraction decoupling the entire Tygram application from native TDLib internals.
 */
interface TdLibClient {
    val authState: StateFlow<TdLibAuthState>
    val connectionState: StateFlow<TdLibConnectionState>
    val diagnostics: TdLibDiagnostics

    suspend fun initialize(activeAccountId: String, alreadyAuthenticated: Boolean)
    suspend fun submitPhoneNumber(phoneNumber: String): Result<Unit>
    suspend fun submitAuthCode(code: String): Result<Unit>
    suspend fun submitTwoFactorPassword(password: String): Result<Unit>
    suspend fun completeAccountSetup(displayName: String, username: String, accountId: String): Result<Unit>
    suspend fun switchAccount(accountId: String)
    suspend fun logout()
    fun resetToPhoneEntry()
}

/**
 * Local persistent session implementation used when native libtdjson.so is not compiled
 * into the APK (such as this cloud Android build environment without NDK/CMake).
 * Explicitly surfaces LOCAL_WORKSPACE connection status so live MTProto traffic is never faked.
 */
class LocalTdLibClient : TdLibClient {

    private val _authState = MutableStateFlow<TdLibAuthState>(TdLibAuthState.Uninitialized)
    override val authState: StateFlow<TdLibAuthState> = _authState.asStateFlow()

    private val _connectionState = MutableStateFlow(TdLibConnectionState.LOCAL_WORKSPACE)
    override val connectionState: StateFlow<TdLibConnectionState> = _connectionState.asStateFlow()

    private var pendingPhone: String = ""

    private val credsReady = TelegramApiConfig.isConfigured

    override val diagnostics: TdLibDiagnostics = TdLibDiagnostics(
        isNativeLibraryLoaded = TdLibNativeBridge.isLoaded,
        apiCredentialsConfigured = credsReady,
        apiIdPresent = TelegramApiConfig.apiId != null,
        apiHashPresent = TelegramApiConfig.hasValidApiHash,
        supportedAbis = android.os.Build.SUPPORTED_ABIS?.toList().orEmpty(),
        modeDescription = when {
            TdLibNativeBridge.isLoaded && credsReady ->
                "Native libtdjson.so and Telegram API credentials detected. Ready for live MTProto initialization."
            TdLibNativeBridge.isLoaded && !credsReady ->
                "Native libtdjson.so detected; configure TELEGRAM_API_ID & TELEGRAM_API_HASH in AI Studio Secrets for live MTProto."
            !TdLibNativeBridge.isLoaded && credsReady ->
                "Telegram API credentials detected via BuildConfig, but native C++ libtdjson.so is not packaged in this APK (Android NDK required). Running Local TDLib Workspace."
            else ->
                "Running in Local TDLib Workspace (persistent Room SQLite). Add TELEGRAM_API_ID & TELEGRAM_API_HASH in AI Studio Secrets and package libtdjson.so for live MTProto."
        },
    )

    override suspend fun initialize(activeAccountId: String, alreadyAuthenticated: Boolean) {
        _connectionState.value = TdLibConnectionState.LOCAL_WORKSPACE
        _authState.value = if (alreadyAuthenticated) {
            TdLibAuthState.Ready(activeAccountId)
        } else {
            TdLibAuthState.WaitPhoneNumber
        }
    }

    override suspend fun submitPhoneNumber(phoneNumber: String): Result<Unit> {
        val digitsOnly = phoneNumber.filter { it.isDigit() }
        if (digitsOnly.length < 7) {
            return Result.failure(IllegalArgumentException("Enter a valid phone number including country code."))
        }
        pendingPhone = phoneNumber.trim()
        _authState.value = TdLibAuthState.WaitCode(phoneNumber = pendingPhone, codeLength = 5)
        return Result.success(Unit)
    }

    override suspend fun submitAuthCode(code: String): Result<Unit> {
        val clean = code.filter { it.isDigit() }
        if (clean.length < 5) {
            return Result.failure(IllegalArgumentException("Enter the 5-digit verification code."))
        }
        // Entering code ending in "22" demonstrates the 2FA password step honestly inside local auth.
        _authState.value = if (clean.endsWith("22")) {
            TdLibAuthState.WaitPassword(
                phoneNumber = pendingPhone,
                passwordHint = "Local 2FA test step — enter any 4+ character passphrase",
            )
        } else {
            TdLibAuthState.AccountSetup(phoneNumber = pendingPhone)
        }
        return Result.success(Unit)
    }

    override suspend fun submitTwoFactorPassword(password: String): Result<Unit> {
        if (password.length < 4) {
            return Result.failure(IllegalArgumentException("Password must be at least 4 characters."))
        }
        _authState.value = TdLibAuthState.AccountSetup(phoneNumber = pendingPhone)
        return Result.success(Unit)
    }

    override suspend fun completeAccountSetup(
        displayName: String,
        username: String,
        accountId: String,
    ): Result<Unit> {
        if (displayName.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your display name."))
        }
        _authState.value = TdLibAuthState.Ready(accountId)
        return Result.success(Unit)
    }

    override suspend fun switchAccount(accountId: String) {
        _authState.value = TdLibAuthState.Ready(accountId)
    }

    override suspend fun logout() {
        pendingPhone = ""
        _authState.value = TdLibAuthState.WaitPhoneNumber
    }

    override fun resetToPhoneEntry() {
        _authState.value = TdLibAuthState.WaitPhoneNumber
    }
}
