/* SPDX-License-Identifier: GPL-3.0-or-later */
#include <jni.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include "tinyasr.h"

static void fail(JNIEnv *env, const char *msg) {
    jclass cls = (*env)->FindClass(env, "java/lang/IllegalStateException");
    if (cls) (*env)->ThrowNew(env, cls, msg && *msg ? msg : "TinyASR failed");
}
static jstring utf8(JNIEnv *env, const char *s) {
    if (!s) { fail(env, "TinyASR returned no result"); return NULL; }
    size_t n = strlen(s);
    jbyteArray b = (*env)->NewByteArray(env, (jsize)n);
    if (!b) return NULL;
    (*env)->SetByteArrayRegion(env, b, 0, (jsize)n, (const jbyte*)s);
    if ((*env)->ExceptionCheck(env)) return NULL;
    jclass c = (*env)->FindClass(env, "java/lang/String");
    if (!c) return NULL;
    jmethodID ctor = (*env)->GetMethodID(env, c, "<init>", "([BLjava/lang/String;)V");
    if (!ctor) return NULL;
    jstring encoding = (*env)->NewStringUTF(env, "UTF-8");
    jstring out = (jstring)(*env)->NewObject(env, c, ctor, b, encoding);
    (*env)->DeleteLocalRef(env, b);
    (*env)->DeleteLocalRef(env, encoding);
    (*env)->DeleteLocalRef(env, c);
    return out;
}
JNIEXPORT jlong JNICALL Java_ir_parsvoice_ime_NativeAsr_load(JNIEnv *env, jclass cls, jstring path, jstring vad, jint threads) {
    (void)cls;
    const char *p = (*env)->GetStringUTFChars(env, path, NULL);
    if (!p) return 0;
    const char *v = (*env)->GetStringUTFChars(env, vad, NULL);
    if (!v) { (*env)->ReleaseStringUTFChars(env,path,p); return 0; }
    char err[512] = {0};
    tinyasr_models *m = tinyasr_load_file(p,v,err,sizeof(err));
    (*env)->ReleaseStringUTFChars(env,path,p);
    (*env)->ReleaseStringUTFChars(env,vad,v);
    if (!m) { fail(env,err); return 0; }
    tinyasr_set_threads(m,(uint32_t)threads);
    return (jlong)(intptr_t)m;
}
JNIEXPORT void JNICALL Java_ir_parsvoice_ime_NativeAsr_freeModel(JNIEnv *env,jclass cls,jlong handle) {
    (void)env; (void)cls; tinyasr_free((tinyasr_models*)(intptr_t)handle);
}
JNIEXPORT jlong JNICALL Java_ir_parsvoice_ime_NativeAsr_start(JNIEnv *env,jclass cls,jlong handle,jstring language) {
    (void)cls;
    const char *lang=(*env)->GetStringUTFChars(env,language,NULL);
    if (!lang) return 0;
    char err[512]={0};
    tinyasr_session *s=tinyasr_session_new((tinyasr_models*)(intptr_t)handle,lang,NULL,4,0,err,sizeof(err));
    (*env)->ReleaseStringUTFChars(env,language,lang);
    if (!s) { fail(env,err); return 0; }
    return (jlong)(intptr_t)s;
}
JNIEXPORT jstring JNICALL Java_ir_parsvoice_ime_NativeAsr_push(JNIEnv *env,jclass cls,jlong handle,jshortArray buffer,jint n) {
    (void)cls;
    if(n<0 || n>4096 || n>(*env)->GetArrayLength(env,buffer)) { fail(env,"Invalid audio count"); return NULL; }
    jshort shorts[4096]; float pcm[4096];
    (*env)->GetShortArrayRegion(env,buffer,0,n,shorts);
    if ((*env)->ExceptionCheck(env)) return NULL;
    for(int i=0;i<n;i++) pcm[i]=shorts[i]/32768.0f;
    return utf8(env,tinyasr_session_push((tinyasr_session*)(intptr_t)handle,pcm,(size_t)n));
}
JNIEXPORT jstring JNICALL Java_ir_parsvoice_ime_NativeAsr_finish(JNIEnv *env,jclass cls,jlong handle) {
    (void)cls; return utf8(env,tinyasr_session_finish((tinyasr_session*)(intptr_t)handle));
}
JNIEXPORT void JNICALL Java_ir_parsvoice_ime_NativeAsr_freeSession(JNIEnv *env,jclass cls,jlong handle) {
    (void)env; (void)cls; tinyasr_session_free((tinyasr_session*)(intptr_t)handle);
}
