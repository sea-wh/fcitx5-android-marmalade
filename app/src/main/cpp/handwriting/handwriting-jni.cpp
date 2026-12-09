/* SPDX-License-Identifier: LGPL-2.1-or-later */
#include <jni.h>
#include <memory>
#include <vector>
#include <cstdint>
#include "zinnia.h"

namespace {
void fail(JNIEnv *env, const char *message) {
    jclass cls = env->FindClass("java/lang/IllegalStateException");
    if (cls) env->ThrowNew(cls, message);
}

// JNI NewStringUTF requires modified UTF-8. Decode the model's UTF-8 instead.
jstring utf8(JNIEnv *env, const char *str) {
    std::vector<jchar> chars;
    auto *p = reinterpret_cast<const unsigned char *>(str);
    while (*p) {
        uint32_t code = *p++;
        int count = 0;
        if ((code & 0x80) == 0) {
            count = 0;
        } else if ((code & 0xe0) == 0xc0) {
            count = 1; code &= 0x1f;
        } else if ((code & 0xf0) == 0xe0) {
            count = 2; code &= 0x0f;
        } else if ((code & 0xf8) == 0xf0) {
            count = 3; code &= 0x07;
        } else return nullptr;
        for (int i = 0; i < count; ++i) {
            if ((*p & 0xc0) != 0x80) return nullptr;
            code = (code << 6) | (*p++ & 0x3f);
        }
        if (code <= 0xffff && !(code >= 0xd800 && code <= 0xdfff)) {
            chars.push_back(static_cast<jchar>(code));
        } else if (code >= 0x10000 && code <= 0x10ffff) {
            code -= 0x10000;
            chars.push_back(static_cast<jchar>(0xd800 | (code >> 10)));
            chars.push_back(static_cast<jchar>(0xdc00 | (code & 0x3ff)));
        } else return nullptr;
    }
    return env->NewString(chars.data(), static_cast<jsize>(chars.size()));
}
}

extern "C" JNIEXPORT jobjectArray JNICALL
Java_org_fcitx_fcitx5_android_input_handwriting_HandwritingRecognizer_recognizeNative(
        JNIEnv *env, jobject, jstring model, jintArray points) {
    if (!model || !points) { fail(env, "Missing handwriting input"); return nullptr; }
    const jsize size = env->GetArrayLength(points);
    if (size <= 0 || size % 3 != 0 || size > 4096 * 3) {
        fail(env, "Invalid handwriting input"); return nullptr;
    }
    std::vector<jint> data(size);
    env->GetIntArrayRegion(points, 0, size, data.data());
    if (env->ExceptionCheck()) return nullptr;
    std::unique_ptr<zinnia::Character> character(zinnia::Character::create());
    std::unique_ptr<zinnia::Recognizer> recognizer(zinnia::Recognizer::create());
    character->set_width(1000);
    character->set_height(1000);
    int last = -1;
    for (jsize i = 0; i < size; i += 3) {
        int stroke = data[i], x = data[i + 1], y = data[i + 2];
        if (stroke < 0 || stroke > 127 || stroke < last || stroke > last + 1 ||
            x < 0 || x > 1000 || y < 0 || y > 1000 ||
            !character->add(static_cast<size_t>(stroke), x, y)) {
            fail(env, "Invalid stroke coordinates"); return nullptr;
        }
        last = stroke;
    }
    const char *path = env->GetStringUTFChars(model, nullptr);
    if (!path) return nullptr;
    const bool opened = recognizer->open(path);
    env->ReleaseStringUTFChars(model, path);
    if (!opened) { fail(env, "Handwriting model could not be opened"); return nullptr; }
    std::unique_ptr<zinnia::Result> result(recognizer->classify(*character, 12));
    if (!result) { fail(env, "Handwriting recognition failed"); return nullptr; }
    jclass stringClass = env->FindClass("java/lang/String");
    if (!stringClass) return nullptr;
    auto array = env->NewObjectArray(static_cast<jsize>(result->size()), stringClass, nullptr);
    if (!array) return nullptr;
    for (size_t i = 0; i < result->size(); ++i) {
        jstring value = utf8(env, result->value(i));
        if (!value) { if (!env->ExceptionCheck()) fail(env, "Invalid model character"); return nullptr; }
        env->SetObjectArrayElement(array, static_cast<jsize>(i), value);
        env->DeleteLocalRef(value);
        if (env->ExceptionCheck()) return nullptr;
    }
    return array;
}
