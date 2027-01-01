#include <jni.h>
#include <llama.h>
#include <algorithm>
#include <memory>
#include <mutex>
#include <string>
#include <stdexcept>
#include "reuse.h"

namespace {
using Tokens = std::vector<llama_token>;
constexpr int batch = 256, context = 4096;

struct Session {
    llama_model *model = nullptr;
    llama_context *ctx = nullptr;
    llama_sampler *sampler = nullptr;
    Tokens cache, prompt;
    bool thinkPrefix = false;
    ~Session() {
        if (sampler) llama_sampler_free(sampler);
        if (ctx) llama_free(ctx);
        if (model) llama_model_free(model);
    }
    void reset() {
        llama_memory_clear(llama_get_memory(ctx), true);
        cache.clear();
    }
    void decode(llama_token *p, int n) {
        if (llama_decode(ctx, llama_batch_get_one(p, n)) != 0) {
            reset();
            throw std::runtime_error("decode");
        }
        cache.insert(cache.end(), p, p+n);
    }
};
Session& get(jlong h) {
    if (!h) throw std::runtime_error("closed");
    return *reinterpret_cast<Session*>(h);
}
std::string bytes(JNIEnv *env, jbyteArray b) {
    std::string s(env->GetArrayLength(b), '\0');
    env->GetByteArrayRegion(b,0,s.size(),reinterpret_cast<jbyte*>(s.data()));
    if (env->ExceptionCheck() || s.find('\0') != std::string::npos) throw std::runtime_error("input");
    return s;
}
void fail(JNIEnv *env, const char *msg) {
    if (!env->ExceptionCheck()) env->ThrowNew(env->FindClass("java/lang/IllegalStateException"),msg);
}
}
#define ENTRY(name) Java_me_alideniz_kivrim_Native_##name
extern "C" JNIEXPORT jlong JNICALL ENTRY(open)(JNIEnv *e, jobject, jbyteArray path, jint threads) {
    try {
        static std::once_flag once;
        std::call_once(once, []{llama_backend_init();});
        auto s = std::make_unique<Session>();
        auto mp = llama_model_default_params();
        mp.n_gpu_layers = 0;
        s->model = llama_model_load_from_file(bytes(e,path).c_str(),mp);
        if (!s->model || !llama_model_chat_template(s->model,nullptr)) throw std::runtime_error("model");
        auto cp = llama_context_default_params();
        cp.n_ctx = context;
        cp.n_batch = cp.n_ubatch = batch;
        cp.n_threads = cp.n_threads_batch = std::clamp<int>(threads,1,8);
        s->ctx = llama_init_from_model(s->model,cp);
        s->sampler = llama_sampler_init_greedy();
        if (!s->ctx || !s->sampler || !llama_get_memory(s->ctx)) throw std::runtime_error("memory");
        s->cache.reserve(context);
        return reinterpret_cast<jlong>(s.release());
    } catch (...) { fail(e,"load"); return 0; }
}

// Input alternates user / assistant and always ends with a user message.
extern "C" JNIEXPORT jint JNICALL ENTRY(prepare)(JNIEnv *e,jobject,jlong h,jobjectArray a) {
    try {
        auto& s = get(h);
        const int n = e->GetArrayLength(a);
        if (!n || n % 2 == 0) throw std::runtime_error("turns");
        std::vector<std::string> text(n);
        std::vector<llama_chat_message> chat(n);
        for (int i=0; i<n; ++i) {
            auto b = static_cast<jbyteArray>(e->GetObjectArrayElement(a,i));
            if (!b) throw std::runtime_error("message");
            text[i] = bytes(e,b);
            e->DeleteLocalRef(b);
            chat[i] = {i%2 ? "assistant" : "user", text[i].c_str()};
        }
        auto tmpl = llama_model_chat_template(s.model,nullptr);
        auto vocab = llama_model_get_vocab(s.model);
        std::vector<char> buf(8192);
        for (int first=0; first<n; first+=2) {
            auto format = [&] {
                return llama_chat_apply_template(tmpl,chat.data()+first,n-first,true,buf.data(),buf.size());
            };
            int len = format();
            if (len >= int(buf.size())) { buf.resize(len+1); len = format(); }
            if (len<=0 || len>=int(buf.size())) throw std::runtime_error("template");
            // Some templates start the thinking block before decoding begins.
            const std::string formatted(buf.data(),len);
            auto tail=formatted.find_last_not_of(" \n\t\r");
            s.thinkPrefix = tail!=std::string::npos && tail>=6 &&
                formatted.compare(tail-6,7,"<think>")==0;
            s.prompt.resize(context);
            int count = llama_tokenize(vocab,buf.data(),len,s.prompt.data(),context,true,true);
            if (count < 0 || count > context-512) continue;
            if (!count) throw std::runtime_error("empty");
            s.prompt.resize(count);
            kivrim::align(s.cache,s.prompt,[&](size_t pos){
                return llama_memory_seq_rm(llama_get_memory(s.ctx),0,pos,-1);
            },[&]{s.reset();});
            return count;
        }
        fail(e,"length");
    } catch (...) { fail(e,"format"); }
    return 0;
}

extern "C" JNIEXPORT jboolean JNICALL ENTRY(thinkingPrefix)(JNIEnv *e,jobject,jlong h) {
    try { return get(h).thinkPrefix; }
    catch (...) { fail(e,"prefix"); return false; }
}

extern "C" JNIEXPORT jboolean JNICALL ENTRY(prefill)(JNIEnv *e,jobject,jlong h) {
    try {
        auto& s=get(h);
        int size=std::min<int>(batch,int(s.prompt.size())-int(s.cache.size()));
        if (size>0) s.decode(s.prompt.data()+s.cache.size(),size);
        return s.cache.size()<s.prompt.size();
    } catch (...) {fail(e,"prefill"); return false;}
}

extern "C" JNIEXPORT jbyteArray JNICALL ENTRY(next)(JNIEnv *e,jobject,jlong h) {
    try {
        auto& s=get(h);
        if (s.cache.size() >= context) throw std::runtime_error("full");
        auto token=llama_sampler_sample(s.sampler,s.ctx,-1);
        auto vocab=llama_model_get_vocab(s.model);
        if (llama_vocab_is_eog(vocab,token)) return nullptr;
        char out[8192];
        int len=llama_token_to_piece(vocab,token,out,sizeof(out),0,false);
        if (len==0) {
            // A few vocabularies mark these delimiters as special tokens.
            const int n=llama_token_to_piece(vocab,token,out,sizeof(out),0,true);
            if ((n==7 && std::string(out,n)=="<think>") ||
                (n==8 && std::string(out,n)=="</think>")) len=n;
        }
        if (len<0) throw std::runtime_error("piece");
        s.decode(&token,1);
        auto result=e->NewByteArray(len);
        if (result && len) e->SetByteArrayRegion(result,0,len,reinterpret_cast<jbyte*>(out));
        return result;
    } catch (...) {fail(e,"generate"); return nullptr;}
}
extern "C" JNIEXPORT void JNICALL ENTRY(close)(JNIEnv*, jobject, jlong h) {
    delete reinterpret_cast<Session*>(h);
}

extern "C" JNIEXPORT void JNICALL ENTRY(reset)(JNIEnv *e, jobject, jlong h) {
    try {
        auto& s = get(h);
        s.reset();
        s.prompt.clear();
    } catch (...) { fail(e,"reset"); }
}
