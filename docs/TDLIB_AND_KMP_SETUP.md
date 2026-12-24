# Tygram — Native TDLib, Kotlin Multiplatform & Release Guide

This guide documents how to take Tygram from this cloud-built Android app to a full live Telegram MTProto release on Android and iOS.

## 1. Secrets Configuration (Android)

Open the **Secrets panel in AI Studio** (or set in a gitignored `.env` file locally — never commit real keys) and configure:

```properties
TELEGRAM_API_ID=<your numeric app_id from https://my.telegram.org>
TELEGRAM_API_HASH=<your api_hash from https://my.telegram.org>
```

`TelegramApiConfig` reads both via `BuildConfig.TELEGRAM_API_ID` and `BuildConfig.TELEGRAM_API_HASH`. Neither value is ever logged or displayed in the UI.

## 2. Enabling Live Android TDLib (`libtdjson.so` + `libtygram_tdjson_jni.so`)

`AppContainer` automatically switches from `LocalTdLibClient` to `NativeTdLibClient` when:
1. Both `libtdjson.so` and `libtygram_tdjson_jni.so` load via `TdLibNativeBridge`, and
2. `TelegramApiConfig.isConfigured` is `true`.

### Automated build via GitHub Actions (recommended)
1. Push this repository to GitHub.
2. Open **Actions → Build TDLib Android (libtdjson.so) → Run workflow**.
   - Optionally check **Commit compiled `.so` files into `app/src/main/jniLibs/`** to have the workflow commit the binaries straight back to your repo.
   - Or leave it unchecked and download the **`tygram-tdlib-jnilibs`** artifact when the run finishes (or fetch it via `gh run download <run-id> -n tygram-tdlib-jnilibs -D app/src/main/jniLibs`).
3. The workflow runs TDLib's host code generation (`prepare_cross_compiling`), cross-compiles OpenSSL and `libtdjson.so` with **16 KB ELF page alignment** for `arm64-v8a`, `armeabi-v7a`, and `x86_64`, and builds `libtygram_tdjson_jni.so` from `native/android/`.

### Expected `jniLibs` layout
- `app/src/main/jniLibs/arm64-v8a/{libtdjson.so,libtygram_tdjson_jni.so}`
- `app/src/main/jniLibs/armeabi-v7a/{libtdjson.so,libtygram_tdjson_jni.so}`
- `app/src/main/jniLibs/x86_64/{libtdjson.so,libtygram_tdjson_jni.so}`

The C++ JNI wrapper in `native/android/tdjson_jni_wrapper.cpp` exports:
- `Java_com_example_data_telegram_TdLibNativeBridge_tdJsonClientCreate`
- `Java_com_example_data_telegram_TdLibNativeBridge_tdJsonClientSend`
- `Java_com_example_data_telegram_TdLibNativeBridge_tdJsonClientReceive`
- `Java_com_example_data_telegram_TdLibNativeBridge_tdJsonClientDestroy`

Verify in **Settings → TDLib Connection Info** that `Native libtdjson.so Loaded` reports **Yes** and `API Credentials` reports **Configured via BuildConfig**.

## 3. Kotlin Multiplatform & iOS Target (Requires macOS + Xcode)

Because cloud Linux environments cannot run Xcode or build Apple XCFrameworks:
1. Extract platform-independent packages into a KMP `shared` module:
   - `domain/model/TygramModels.kt`
   - `data/telegram/TdLibBridge.kt` (`TdLibClient` interface + state contracts)
   - `data/ai/AiRepository.kt`
2. Replace `android.os.Build` and `java.util.Calendar` helpers with `expect`/`actual` or `kotlinx-datetime`.
3. Migrate Room entities to Room KMP or SQLDelight for shared Android + iOS SQLite storage.
4. Link `TDLibFramework.xcframework` into the iOS Swift target via Objective-C++/Swift interop and conform to `TdLibClient`.
5. Map Android-only features to iOS natives:
   - `BiometricPrompt` → `LAContext` (Face ID / Touch ID)
   - `FLAG_SECURE` → screen-capture notification overlay
   - `PickVisualMedia` → `PHPickerViewController`
   - Android Keystore/DataStore → iOS Keychain + `UserDefaults`

## 4. Security & Release Checklist

- Rotate any `api_hash` ever pasted into chat or logs at https://my.telegram.org.
- Enable R8 minification (`isMinifyEnabled = true`) and keep JNI method signatures in `proguard-rules.pro`.
- Remember: ordinary Telegram cloud chats use MTProto client-server encryption (NOT E2E). Only Secret Chats provide end-to-end encryption.
- Never bundle `api_hash` in publicly distributed APKs without acknowledging decompilation risk or proxying custom services.
