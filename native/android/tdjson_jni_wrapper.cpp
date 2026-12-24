#include <jni.h>
#include <td/telegram/td_json_client.h>

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_example_data_telegram_TdLibNativeBridge_tdJsonClientCreate(
    JNIEnv * /*env*/,
    jobject /*thiz*/
) {
    void *client = td_json_client_create();
    return reinterpret_cast<jlong>(client);
}

JNIEXPORT void JNICALL
Java_com_example_data_telegram_TdLibNativeBridge_tdJsonClientSend(
    JNIEnv *env,
    jobject /*thiz*/,
    jlong client_id,
    jstring request_json
) {
    if (client_id == 0 || request_json == nullptr) {
        return;
    }
    const char *req = env->GetStringUTFChars(request_json, nullptr);
    if (req == nullptr) {
        return;
    }
    td_json_client_send(reinterpret_cast<void *>(client_id), req);
    env->ReleaseStringUTFChars(request_json, req);
}

JNIEXPORT jstring JNICALL
Java_com_example_data_telegram_TdLibNativeBridge_tdJsonClientReceive(
    JNIEnv *env,
    jobject /*thiz*/,
    jlong client_id,
    jdouble timeout_seconds
) {
    if (client_id == 0) {
        return nullptr;
    }
    const char *response = td_json_client_receive(
        reinterpret_cast<void *>(client_id),
        static_cast<double>(timeout_seconds)
    );
    if (response == nullptr) {
        return nullptr;
    }
    return env->NewStringUTF(response);
}

JNIEXPORT void JNICALL
Java_com_example_data_telegram_TdLibNativeBridge_tdJsonClientDestroy(
    JNIEnv * /*env*/,
    jobject /*thiz*/,
    jlong client_id
) {
    if (client_id == 0) {
        return;
    }
    td_json_client_destroy(reinterpret_cast<void *>(client_id));
}

} // extern "C"
