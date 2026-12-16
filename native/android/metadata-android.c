#include <jni.h>
#include "metadata.h"

static jclass find_metadata(JNIEnv *env, jobject activity) {
    if (!activity) return NULL;
    jclass owner = (*env)->GetObjectClass(env, activity);
    jmethodID getter = (*env)->GetMethodID(env, owner, "getClassLoader", "()Ljava/lang/ClassLoader;");
    jobject loader = getter ? (*env)->CallObjectMethod(env, activity, getter) : NULL;
    if (!loader) return NULL;
    jclass cls = (*env)->GetObjectClass(env, loader);
    jmethodID load = (*env)->GetMethodID(env, cls, "loadClass", "(Ljava/lang/String;)Ljava/lang/Class;");
    jstring name = (*env)->NewStringUTF(env, "org.moi.metadata.Metadata");
    return load && name ? (*env)->CallObjectMethod(env, loader, load, name) : NULL;
}

static double finish(JNIEnv *env, double value, double fallback) {
    if ((*env)->ExceptionCheck(env)) {
        (*env)->ExceptionClear(env);
        value = fallback;
    }
    (*env)->PopLocalFrame(env, NULL);
    return value;
}

// Worker threads use local references only, independent of the playback bridge.
static int metadata(void *buffer, int length, int capacity, int side) {
    JNIEnv *env = SDL_GetAndroidJNIEnv();
    if (!env || (*env)->PushLocalFrame(env, 16) < 0) return 0;
    jobject activity = SDL_GetAndroidActivity();
    jclass player = find_metadata(env, activity);
    jmethodID lookup = player ? (*env)->GetStaticMethodID(env, player, "metadata",
        "(Landroid/app/Activity;[BI)[B") : NULL;
    jbyteArray uri = lookup ? (*env)->NewByteArray(env, length) : NULL;
    if (!uri) return (int)finish(env, 0, 0);
    (*env)->SetByteArrayRegion(env, uri, 0, length, buffer);
    jbyteArray result = (*env)->CallStaticObjectMethod(env, player, lookup, activity, uri, side);
    int size = result ? (*env)->GetArrayLength(env, result) : 0;
    if (size > capacity || (side > 0 && size != capacity)) size = 0;
    if (size) (*env)->GetByteArrayRegion(env, result, 0, size, buffer);
    return (int)finish(env, size, 0);
}

int moi_player_directory(void *buffer, int length, int capacity, int versioned) {
    return metadata(buffer, length, capacity, versioned ? -9 : -6);
}

int moi_player_tags(void *buffer, int length, int capacity) {
    return metadata(buffer, length, capacity, -7);
}

int moi_player_name(void *buffer, int length, int capacity) {
    return metadata(buffer, length, capacity, 0);
}

int moi_player_cover(void *buffer, int length, int side) {
    if (side < 1 || side > 1024) return 0;
    return metadata(buffer, length, side * side * 4, side) > 0;
}
