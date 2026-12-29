#include <jni.h>
#include <cstdint>
#include <cstring>
#include <thread>
#include <vector>
#include <atomic>
#include <algorithm>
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
    char* out=tinytranslate_translate_options(s->tr,n ? reinterpret_cast<const char*>(bytes) : "",n,html ? 1 : 0,beam,static_cast<uint16_t>(controls),penalty,static_cast<size_t>(maxTokens),&len);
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

static void fail(JNIEnv* env,const char* msg) {
    if (!env->ExceptionCheck()) {
        jclass ex=env->FindClass("java/lang/IllegalStateException");
        if(ex) env->ThrowNew(ex,msg);
    }
}
extern "C" JNIEXPORT jlong JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_coreNative(JNIEnv* env,jclass,jstring path) {
    if(!path) return 0;
    const char* p=env->GetStringUTFChars(path,nullptr);
    if(!p) return 0;
    char err[512]={};
    auto* core=tinytranslate_core_load_file(p,err,sizeof(err));
    env->ReleaseStringUTFChars(path,p);
    if(!core) fail(env,err[0]?err:"Could not load core");
    return reinterpret_cast<jlong>(core);
}
extern "C" JNIEXPORT void JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_freeCoreNative(JNIEnv*,jclass,jlong core) {
    tinytranslate_core_free(reinterpret_cast<tinytranslate_core*>(core));
}
extern "C" JNIEXPORT jlong JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_openSharedNative(JNIEnv* env,jclass,jlong core,jstring src,jstring srcIn,jstring dst,jstring dstOut) {
    jstring args[]={src,srcIn,dst,dstOut};
    const char* paths[4]={};
    for(int i=0;i<4;i++) {
        if(!args[i]) break;
        paths[i]=env->GetStringUTFChars(args[i],nullptr);
        if(!paths[i]) break;
    }
    char err[512]={};
    tinytranslate_translator* tr=nullptr;
    if(core && paths[3]) tr=tinytranslate_load_file(reinterpret_cast<tinytranslate_core*>(core),paths[0],paths[1],paths[2],paths[3],err,sizeof(err));
    for(int i=0;i<4;i++) if(paths[i]) env->ReleaseStringUTFChars(args[i],paths[i]);
    if(!tr) { fail(env,err[0]?err:"Could not load translator"); return 0; }
    return reinterpret_cast<jlong>(new Session{tr});
}
extern "C" JNIEXPORT void JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_threadsNative(JNIEnv*,jclass,jlong handle,jint threads) {
    auto* s=reinterpret_cast<Session*>(handle);
    if(s) tinytranslate_set_threads(s->tr,static_cast<uint32_t>(threads));
}
extern "C" JNIEXPORT jlong JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_streamNative(JNIEnv* env,jclass,jlong handle,jbyteArray input,jint beam,jint controls,jboolean html,jfloat penalty,jint maxTokens) {
    auto* s=reinterpret_cast<Session*>(handle);
    if(!s || !input) return 0;
    jsize n=env->GetArrayLength(input);
    jbyte* bytes=env->GetByteArrayElements(input,nullptr);
    if(!bytes) return 0;
    auto* stream=tinytranslate_stream_new_options(s->tr,n ? reinterpret_cast<const char*>(bytes) : "",n,html?1:0,beam,static_cast<uint16_t>(controls),penalty,static_cast<size_t>(maxTokens));
    env->ReleaseByteArrayElements(input,bytes,JNI_ABORT);
    return reinterpret_cast<jlong>(stream);
}
extern "C" JNIEXPORT jbyteArray JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_nextNative(JNIEnv* env,jclass,jlong handle) {
    auto* s=reinterpret_cast<tinytranslate_stream*>(handle);
    if(!s) return nullptr;
    const char* text=tinytranslate_stream_next(s);
    if(!text) return nullptr;
    size_t n=std::strlen(text);
    if(n>INT32_MAX) { fail(env,"Stream result too large"); return nullptr; }
    jbyteArray out=env->NewByteArray(static_cast<jsize>(n));
    if(out) env->SetByteArrayRegion(out,0,static_cast<jsize>(n),reinterpret_cast<const jbyte*>(text));
    return out;
}
extern "C" JNIEXPORT void JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_freeStreamNative(JNIEnv*,jclass,jlong handle) {
    tinytranslate_stream_free(reinterpret_cast<tinytranslate_stream*>(handle));
}

extern "C" JNIEXPORT jlong JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_tokenCountNative(JNIEnv*,jclass,jlong stream) {
    return static_cast<jlong>(tinytranslate_stream_token_count(reinterpret_cast<tinytranslate_stream*>(stream)));
}
extern "C" JNIEXPORT jint JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_versionNative(JNIEnv*,jclass) {
    return static_cast<jint>(tinytranslate_version());
}

// Optional host-native parallel-for scheduler. All tasks finish before return.
static void parallelFor(void* user, size_t n, tinytranslate_task task, void* ctx) {
    const size_t count=std::min(n, static_cast<size_t>(reinterpret_cast<uintptr_t>(user)));
    if(count<=1) { for(size_t i=0;i<n;i++) task(ctx,i); return; }
    std::atomic<size_t> next{0};
    auto work=[&]() { for(;;) { size_t i=next.fetch_add(1); if(i>=n) break; task(ctx,i); } };
    std::vector<std::thread> workers;
    for(size_t i=1;i<count;i++) workers.emplace_back(work);
    work();
    for(auto& t:workers) t.join();
}
extern "C" JNIEXPORT void JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_parallelNative(JNIEnv*,jclass,jlong handle,jint threads) {
    auto* s=reinterpret_cast<Session*>(handle);
    if(s) tinytranslate_set_parallel_for(s->tr,parallelFor,reinterpret_cast<void*>(static_cast<uintptr_t>(threads)),static_cast<uint32_t>(threads));
}

extern "C" JNIEXPORT jintArray JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_idsNative(JNIEnv* env,jclass,jlong handle,jintArray input,jint beam,jint maxTokens,jint controls) {
    auto* s=reinterpret_cast<Session*>(handle);
    if(!s || !input) return nullptr;
    jsize n=env->GetArrayLength(input);
    if(n==0) return nullptr;
    jint* data=env->GetIntArrayElements(input,nullptr);
    if(!data) return nullptr;
    size_t len=0;
    uint32_t* out=tinytranslate_ids(s->tr,reinterpret_cast<const uint32_t*>(data),n,beam,maxTokens,static_cast<uint16_t>(controls),&len);
    env->ReleaseIntArrayElements(input,data,JNI_ABORT);
    if(!out) return nullptr;
    jintArray result=nullptr;
    if(len<=INT32_MAX) {
        result=env->NewIntArray(static_cast<jsize>(len));
        if(result) env->SetIntArrayRegion(result,0,static_cast<jsize>(len),reinterpret_cast<const jint*>(out));
    }
    tinytranslate_ids_free(out,len);
    return result;
}
extern "C" JNIEXPORT jstring JNICALL
Java_org_soebb_tinytranslate_TinyTranslate_langNative(JNIEnv* env,jclass,jlong handle,jboolean target) {
    auto* s=reinterpret_cast<Session*>(handle);
    if(!s) return nullptr;
    char lang[64]={};
    size_t n=tinytranslate_lang(s->tr,target?1:0,lang,sizeof(lang));
    if(n>=sizeof(lang)) return nullptr;
    return env->NewStringUTF(lang);
}
