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
JNIEXPORT jboolean JNICALL Java_ir_parsvoice_ime_NativeAsr_setParagraphModel(JNIEnv *env,jclass cls,jlong handle,jstring path) {
    (void)cls;
    if(!handle)return JNI_FALSE;
    char err[512]={0};
    tinyasr_models *model=(tinyasr_models*)(intptr_t)handle;
    if(!path)return tinyasr_set_para(model,NULL,0,err,sizeof(err))?JNI_TRUE:JNI_FALSE;
    const char *p=(*env)->GetStringUTFChars(env,path,NULL);if(!p)return JNI_FALSE;
    int ok=tinyasr_set_para_file(model,p,err,sizeof(err));
    (*env)->ReleaseStringUTFChars(env,path,p);
    return ok?JNI_TRUE:JNI_FALSE;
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

/* Optional language detection is scoped to one locally buffered utterance. */
#include "tinylid.h"
JNIEXPORT jlong JNICALL Java_ir_parsvoice_ime_NativeAsr_loadLid(JNIEnv *env,jclass cls,jbyteArray model,jbyteArray vad){
    (void)cls;
    if(!model||!vad)return 0;
    jbyte *m=(*env)->GetByteArrayElements(env,model,NULL);
    if(!m)return 0;
    TinylidModel *lid=tinylid_load((const uint8_t*)m,(size_t)(*env)->GetArrayLength(env,model));
    (*env)->ReleaseByteArrayElements(env,model,m,JNI_ABORT);
    if(!lid)return 0;
    jbyte *v=(*env)->GetByteArrayElements(env,vad,NULL);
    if(!v){tinylid_free(lid);return 0;}
    int ok=tinylid_set_vad(lid,(const uint8_t*)v,(size_t)(*env)->GetArrayLength(env,vad));
    (*env)->ReleaseByteArrayElements(env,vad,v,JNI_ABORT);
    if(ok!=0){tinylid_free(lid);return 0;}
    tinylid_set_threads(lid,2);
    return (jlong)(intptr_t)lid;
}
JNIEXPORT jstring JNICALL Java_ir_parsvoice_ime_NativeAsr_detectLanguage(JNIEnv *env,jclass cls,jlong handle,jshortArray audio,jstring fallback){
    (void)cls;
    if(!handle||!audio||!fallback)return (*env)->NewStringUTF(env,"");
    jsize n=(*env)->GetArrayLength(env,audio);
    if(n<=0||n>160000)return (*env)->NewStringUTF(env,"");
    float *pcm=malloc((size_t)n*sizeof(float));if(!pcm)return fallback;
    jshort *samples=(*env)->GetShortArrayElements(env,audio,NULL);
    if(!samples){free(pcm);return fallback;}
    for(jsize i=0;i<n;i++)pcm[i]=samples[i]/32768.0f;
    (*env)->ReleaseShortArrayElements(env,audio,samples,JNI_ABORT);
    char lang[32]={0};float probability=0.0f;
    int ok=tinylid_detect((TinylidModel*)(intptr_t)handle,pcm,(size_t)n,"fa,en",lang,sizeof(lang),&probability);
    memset(pcm,0,(size_t)n*sizeof(float));free(pcm);
    if(ok==0)return (*env)->NewStringUTF(env,"");
    if(ok!=1||probability<0.80f||(strcmp(lang,"fa")&&strcmp(lang,"en")))return fallback;
    return (*env)->NewStringUTF(env,lang);
}
JNIEXPORT void JNICALL Java_ir_parsvoice_ime_NativeAsr_freeLid(JNIEnv *env,jclass cls,jlong handle){
    (void)env;(void)cls;if(handle)tinylid_free((TinylidModel*)(intptr_t)handle);
}
