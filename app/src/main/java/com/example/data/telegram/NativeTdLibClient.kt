package com.example.data.telegram

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.domain.model.TdLibAuthState
import com.example.domain.model.TdLibConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

private const val TAG = "NativeTdLibClient"

/**
 * Production TDLib JSON client wired to [TdLibNativeBridge] (`libtdjson.so`).
 * Automatically activates when `libtdjson.so` is packaged for the device ABI and
 * `TELEGRAM_API_ID` / `TELEGRAM_API_HASH` are provided via AI Studio Secrets / BuildConfig.
 *
 * Never logs authentication codes, 2FA passwords, or API hashes.
 */
class NativeTdLibClient(
    private val context: Context,
) : TdLibClient {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var clientId: Long = 0L
    private var receiveJob: Job? = null
    private var pendingPhone: String = ""

    private val _authState = MutableStateFlow<TdLibAuthState>(TdLibAuthState.Uninitialized)
    override val authState: StateFlow<TdLibAuthState> = _authState.asStateFlow()

    private val _connectionState = MutableStateFlow(TdLibConnectionState.CONNECTING)
    override val connectionState: StateFlow<TdLibConnectionState> = _connectionState.asStateFlow()

    override val diagnostics: TdLibDiagnostics = TdLibDiagnostics(
        isNativeLibraryLoaded = TdLibNativeBridge.isLoaded,
        apiCredentialsConfigured = TelegramApiConfig.isConfigured,
        apiIdPresent = TelegramApiConfig.apiId != null,
        apiHashPresent = TelegramApiConfig.hasValidApiHash,
        supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty(),
        modeDescription = "Live native TDLib MTProto client active via libtdjson.so.",
    )

    override suspend fun initialize(activeAccountId: String, alreadyAuthenticated: Boolean) {
        if (clientId != 0L) return
        clientId = TdLibNativeBridge.tdJsonClientCreate()
        receiveJob = scope.launch {
            while (isActive && clientId != 0L) {
                val raw = TdLibNativeBridge.tdJsonClientReceive(clientId, 1.0)
                if (!raw.isNullOrBlank()) {
                    handleUpdateJson(raw, activeAccountId)
                }
            }
        }
        sendJson(
            JSONObject()
                .put("@type", "setLogVerbosityLevel")
                .put("new_verbosity_level", 1)
        )
        sendTdlibParameters(activeAccountId)
    }

    private fun sendTdlibParameters(accountId: String) {
        val apiId = TelegramApiConfig.apiId ?: return
        val apiHash = BuildConfig.TELEGRAM_API_HASH.trim()
        val safeAccountDir = accountId.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "default" }
        val dbDir = File(context.noBackupFilesDir, "tdlib/$safeAccountDir/db").apply { mkdirs() }
        val filesDir = File(context.filesDir, "tdlib/$safeAccountDir/files").apply { mkdirs() }

        sendJson(
            JSONObject()
                .put("@type", "setTdlibParameters")
                .put("use_test_dc", false)
                .put("database_directory", dbDir.absolutePath)
                .put("files_directory", filesDir.absolutePath)
                .put("use_file_database", true)
                .put("use_chat_info_database", true)
                .put("use_message_database", true)
                .put("use_secret_chats", true)
                .put("api_id", apiId)
                .put("api_hash", apiHash)
                .put("system_language_code", java.util.Locale.getDefault().language.ifBlank { "en" })
                .put("device_model", "${Build.MANUFACTURER} ${Build.MODEL}")
                .put("system_version", "Android ${Build.VERSION.RELEASE}")
                .put("application_version", BuildConfig.VERSION_NAME)
        )
    }

    private fun handleUpdateJson(raw: String, activeAccountId: String) {
        try {
            val json = JSONObject(raw)
            when (json.optString("@type")) {
                "updateAuthorizationState" -> {
                    val state = json.optJSONObject("authorization_state") ?: return
                    when (state.optString("@type")) {
                        "authorizationStateWaitTdlibParameters" -> sendTdlibParameters(activeAccountId)
                        "authorizationStateWaitPhoneNumber" -> _authState.value = TdLibAuthState.WaitPhoneNumber
                        "authorizationStateWaitCode" -> {
                            val codeInfo = state.optJSONObject("code_info")
                            val type = codeInfo?.optJSONObject("type")
                            val len = type?.optInt("length", 5) ?: 5
                            _authState.value = TdLibAuthState.WaitCode(pendingPhone, len)
                        }
                        "authorizationStateWaitPassword" -> {
                            val hint = state.optString("password_hint", "Enter your two-step verification password")
                            _authState.value = TdLibAuthState.WaitPassword(pendingPhone, hint)
                        }
                        "authorizationStateWaitRegistration" -> {
                            _authState.value = TdLibAuthState.AccountSetup(pendingPhone)
                        }
                        "authorizationStateReady" -> {
                            _authState.value = TdLibAuthState.Ready(activeAccountId)
                        }
                    }
                }
                "updateConnectionState" -> {
                    val conn = json.optJSONObject("state")?.optString("@type").orEmpty()
                    _connectionState.value = when (conn) {
                        "connectionStateReady" -> TdLibConnectionState.READY_LIVE
                        "connectionStateWaitingForNetwork" -> TdLibConnectionState.WAITING_FOR_NETWORK
                        else -> TdLibConnectionState.CONNECTING
                    }
                }
                "error" -> {
                    val code = json.optInt("code", -1)
                    val msg = json.optString("message", "TDLib error ($code)")
                    Log.w(TAG, "TDLib error code=$code")
                    _authState.value = TdLibAuthState.Error(msg, recoverable = true)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse TDLib JSON update", e)
        }
    }

    override suspend fun submitPhoneNumber(phoneNumber: String): Result<Unit> {
        pendingPhone = phoneNumber.trim()
        sendJson(
            JSONObject()
                .put("@type", "setAuthenticationPhoneNumber")
                .put("phone_number", pendingPhone)
        )
        return Result.success(Unit)
    }

    override suspend fun submitAuthCode(code: String): Result<Unit> {
        sendJson(
            JSONObject()
                .put("@type", "checkAuthenticationCode")
                .put("code", code.trim())
        )
        return Result.success(Unit)
    }

    override suspend fun submitTwoFactorPassword(password: String): Result<Unit> {
        sendJson(
            JSONObject()
                .put("@type", "checkAuthenticationPassword")
                .put("password", password)
        )
        return Result.success(Unit)
    }

    override suspend fun completeAccountSetup(
        displayName: String,
        username: String,
        accountId: String,
    ): Result<Unit> {
        val parts = displayName.trim().split(" ", limit = 2)
        sendJson(
            JSONObject()
                .put("@type", "registerUser")
                .put("first_name", parts.firstOrNull().orEmpty())
                .put("last_name", parts.getOrNull(1).orEmpty())
        )
        return Result.success(Unit)
    }

    override suspend fun switchAccount(accountId: String) {
        shutdown()
        initialize(accountId, alreadyAuthenticated = false)
    }

    override suspend fun logout() {
        sendJson(JSONObject().put("@type", "logOut"))
        pendingPhone = ""
    }

    override fun resetToPhoneEntry() {
        _authState.value = TdLibAuthState.WaitPhoneNumber
    }

    private fun sendJson(payload: JSONObject) {
        if (clientId == 0L) return
        TdLibNativeBridge.tdJsonClientSend(clientId, payload.toString())
    }

    fun shutdown() {
        receiveJob?.cancel()
        receiveJob = null
        if (clientId != 0L) {
            TdLibNativeBridge.tdJsonClientDestroy(clientId)
            clientId = 0L
        }
    }

    fun close() {
        shutdown()
        scope.cancel()
    }
}
