#include <jni.h>
#include <cstdint>
#include <cstring>
#include "tinytranslate.h"

struct Session { tinytranslate_translator *tr; };
extern "C" JNIEXPORT jlong JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_openNative(JNIEnv* env, jclass, jstring core, jstring src, jstring srcIn, jstring dst, jstring dstOut) {
    jstring args[] = {core, src, srcIn, dst, dstOut};
    const char* paths[5] = {};
    for (int i=0;i<5;i++) {
        if (!args[i]) break;
        paths[i]=env->GetStringUTFChars(args[i],nullptr);
        if (!paths[i]) break;
    }
    tinytranslate_core* c=nullptr;
    tinytranslate_translator* tr=nullptr;
    char err[512]={};
    if (paths[4]) {
        c=tinytranslate_core_load_file(paths[0],err,sizeof(err));
        if(c) tr=tinytranslate_load_file(c,paths[1],paths[2],paths[3],paths[4],err,sizeof(err));
    }
    if(c) tinytranslate_core_free(c);
    for(int i=0;i<5;i++) if(paths[i]) env->ReleaseStringUTFChars(args[i],paths[i]);
    if(!tr) {
        if(!env->ExceptionCheck()) {
            jclass ex=env->FindClass("java/lang/IllegalStateException");
            if(ex) env->ThrowNew(ex,err[0]?err:"Could not load translation model");
        }
        return 0;
    }
    return reinterpret_cast<jlong>(new Session{tr});
}
extern "C" JNIEXPORT jbyteArray JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_translateNative(JNIEnv* env,jclass,jlong handle,jbyteArray input,jint beam,jint controls,jboolean html,jfloat penalty,jint maxTokens) {
    auto* s=reinterpret_cast<Session*>(handle);
    if(!s || !input) return nullptr;
    jsize n=env->GetArrayLength(input);
    jbyte* bytes=env->GetByteArrayElements(input,nullptr);
    if(!bytes) return nullptr;
    size_t len=0;
    char* out=tinytranslate_translate_options(s->tr,reinterpret_cast<const char*>(bytes),n,html ? 1 : 0,beam,static_cast<uint16_t>(controls),penalty,static_cast<size_t>(maxTokens),&len);
    env->ReleaseByteArrayElements(input,bytes,JNI_ABORT);
    if(!out) return nullptr;
    jbyteArray result=nullptr;
    if(len<=INT32_MAX) {
        result=env->NewByteArray(static_cast<jsize>(len));
        if(result) env->SetByteArrayRegion(result,0,static_cast<jsize>(len),reinterpret_cast<jbyte*>(out));
    }
    tinytranslate_string_free(out);
    return result;
}
extern "C" JNIEXPORT void JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_closeNative(JNIEnv*,jclass,jlong handle) {
    auto* s=reinterpret_cast<Session*>(handle);
    if(s) { tinytranslate_free(s->tr); delete s; }
}
