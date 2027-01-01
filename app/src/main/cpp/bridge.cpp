#include <jni.h>
#include <llama.h>
#include <ggml-backend.h>
#ifdef KIVRIM_OPENCL
ggml_backend_dev_t kivrim_gpu();
#endif
#ifdef KIVRIM_HEXAGON
#include <ggml-hexagon.h>
static ggml_backend_dev_t kivrim_htp() {
    static auto device=[]() -> ggml_backend_dev_t {
        auto reg=ggml_backend_hexagon_reg();
        if (!reg || !ggml_backend_reg_dev_count(reg)) return nullptr;
        auto dev=ggml_backend_reg_dev_get(reg,0);
        if (dev) ggml_backend_register(reg);
        return dev;
    }();
    return device;
}
#endif
#include <algorithm>
#include <memory>
#include <mutex>
#include <string>
#include <stdexcept>
#include "reuse.h"
#include "chat_format.h"

namespace {
using Tokens = std::vector<llama_token>;


struct Session {
    ggml_backend_dev_t devices[3]{};
    bool gpu=false, npu=false;
    std::vector<float> split;
    int context=4096, batch=256;
    llama_model *model = nullptr;
    llama_context *ctx = nullptr;
    llama_sampler *sampler = nullptr;
    Tokens cache, prompt;
    kivrim::ChatFormat formatter;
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
static std::unique_ptr<Session> createSession(const std::string &path, int threads, int context,
                                               ggml_backend_dev_t gpu, ggml_backend_dev_t npu=nullptr) {
    auto s = std::make_unique<Session>();
    s->gpu=gpu!=nullptr;
    s->npu=npu!=nullptr;
    s->devices[0]=npu ? npu : gpu;
    if (npu) s->devices[1]=gpu;
    s->context=context;
    s->batch=context<=2048 ? 128 : 256;
    auto mp = llama_model_default_params();
    // Explicit empty list for CPU, even after a driver was probed earlier.
    mp.devices=s->devices;
    mp.n_gpu_layers=npu ? (gpu ? 16 : 8) : (gpu ? 8 : 0);
    if (gpu && npu) {
        s->split.resize(llama_max_devices(),0.0f);
        if (s->split.size()<2) throw std::runtime_error("devices");
        s->split[0]=s->split[1]=1.0f;
        mp.split_mode=LLAMA_SPLIT_MODE_LAYER;
        mp.tensor_split=s->split.data();
    }
    // The pinned llama.cpp has no use_mmap field. Its default load_mode (AUTO)
    // maps the file unless the selected device cannot use a mapping.
    s->model=llama_model_load_from_file(path.c_str(),mp);
    if (!s->model) throw std::runtime_error("model");
    s->formatter.init(s->model);
    auto cp=llama_context_default_params();
    cp.n_ctx=context;
    cp.n_batch=cp.n_ubatch=s->batch;
    cp.n_threads=cp.n_threads_batch=std::clamp(threads,1,8);
    cp.offload_kqv=cp.op_offload=s->gpu || s->npu;
    s->ctx=llama_init_from_model(s->model,cp);
    if (!s->ctx || !llama_get_memory(s->ctx) || llama_n_ctx(s->ctx)<uint32_t(context))
        throw std::runtime_error("memory");
    s->cache.reserve(context);
    return s;
}

extern "C" JNIEXPORT jlong JNICALL ENTRY(open)(JNIEnv *e, jobject, jbyteArray path, jint threads,
                                                jint context, jboolean tryGpu, jboolean tryNpu) {
    try {
        static std::once_flag once;
        std::call_once(once, []{llama_backend_init();});
        if (context!=2048 && context!=4096 && context!=8192) throw std::runtime_error("context");
        auto file=bytes(e,path);
        ggml_backend_dev_t gpu=nullptr;
        ggml_backend_dev_t npu=nullptr;
#ifdef KIVRIM_HEXAGON
        if (tryNpu) try { npu=kivrim_htp(); } catch (...) {}
#else
        (void)tryNpu;
#endif
#ifdef KIVRIM_OPENCL
        if (tryGpu) try { gpu=kivrim_gpu(); } catch (...) {}
#else
        (void)tryGpu;
#endif
        if (npu && gpu) try {
            return reinterpret_cast<jlong>(createSession(file,threads,context,gpu,npu).release());
        } catch (const std::exception &) {}
        if (npu) try {
            return reinterpret_cast<jlong>(createSession(file,threads,context,nullptr,npu).release());
        } catch (const std::exception &) {}
        if (gpu) try {
            return reinterpret_cast<jlong>(createSession(file,threads,context,gpu).release());
        } catch (const std::exception &) {}
        return reinterpret_cast<jlong>(createSession(file,threads,context,nullptr).release());
    } catch (...) { fail(e,"load"); return 0; }
}

extern "C" JNIEXPORT jboolean JNICALL ENTRY(gpuActive)(JNIEnv *e,jobject,jlong h) {
    try { return get(h).gpu; }
    catch (...) { fail(e,"device"); return false; }
}

extern "C" JNIEXPORT jboolean JNICALL ENTRY(npuActive)(JNIEnv *e,jobject,jlong h) {
    try { return get(h).npu; }
    catch (...) { fail(e,"device"); return false; }
}

// Input alternates user / assistant and always ends with a user message.
extern "C" JNIEXPORT jint JNICALL ENTRY(prepare)(JNIEnv *e,jobject,jlong h,jobjectArray a, jint thinking, jbyteArray preset, jboolean retry, jbyteArray instruction) {
    try {
        auto& s = get(h);
        const int context=s.context;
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
        const auto choice=bytes(e,preset);
        const auto system=bytes(e,instruction);
        if (thinking && s.formatter.useModeDirective(choice)) {
            text.back() += thinking>0 ? "\n/think" : "\n/no_think";
            chat.back().content=text.back().c_str();
        }
        if (s.sampler) { llama_sampler_free(s.sampler); s.sampler=nullptr; }
        if (retry) {
            s.sampler=llama_sampler_chain_init(llama_sampler_chain_default_params());
            if (!s.sampler) throw std::runtime_error("sampler");
            llama_sampler_chain_add(s.sampler,llama_sampler_init_top_k(40));
            llama_sampler_chain_add(s.sampler,llama_sampler_init_top_p(0.92f,1));
            llama_sampler_chain_add(s.sampler,llama_sampler_init_temp(0.7f));
            llama_sampler_chain_add(s.sampler,llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
        } else s.sampler=llama_sampler_init_greedy();
        if (!s.sampler) throw std::runtime_error("sampler");
        auto vocab = llama_model_get_vocab(s.model);
        for (int first=0; first<n; first+=2) {
            const auto formatted=s.formatter.format(chat.data()+first,n-first,thinking,choice,system);
            s.thinkPrefix = kivrim::endsWith(formatted,"<think>") ||
                kivrim::endsWith(formatted,"<|channel>thought");
            s.prompt.resize(context);
            // A Jinja template may already supply BOS. Avoid duplicate BOS and trailing EOS.
            int count=llama_tokenize(vocab,formatted.data(),formatted.size(),s.prompt.data(),context,false,true);
            if (count>0 && count<context && llama_vocab_get_add_bos(vocab) &&
                    llama_vocab_bos(vocab)!=LLAMA_TOKEN_NULL && s.prompt.front()!=llama_vocab_bos(vocab)) {
                std::move_backward(s.prompt.begin(),s.prompt.begin()+count,s.prompt.begin()+count+1);
                s.prompt[0]=llama_vocab_bos(vocab);
                ++count;
            }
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

extern "C" JNIEXPORT jstring JNICALL ENTRY(templateName)(JNIEnv *e,jobject,jlong h) {
    try { return e->NewStringUTF(get(h).formatter.used.c_str()); }
    catch (...) { fail(e,"templateName"); return nullptr; }
}

extern "C" JNIEXPORT jboolean JNICALL ENTRY(thinkingPrefix)(JNIEnv *e,jobject,jlong h) {
    try { return get(h).thinkPrefix; }
    catch (...) { fail(e,"prefix"); return false; }
}

extern "C" JNIEXPORT jboolean JNICALL ENTRY(gemmaPrefix)(JNIEnv *e,jobject,jlong h) {
    try { return get(h).formatter.gemmaChannel; }
    catch (...) { fail(e,"prefix"); return false; }
}

// Feed the boundary back into the decoder as well as the visible parser. Never
// truncate a thought by dropping text from the UI while the model keeps generating it.
extern "C" JNIEXPORT jint JNICALL ENTRY(endThought)(JNIEnv *e,jobject,jlong h,jboolean gemma) {
    try {
        auto &s=get(h);
        const std::string marker=gemma ? "\n<channel|>" : "\n</think>\n\n";
        llama_token tokens[32];
        int n=llama_tokenize(llama_model_get_vocab(s.model),marker.data(),marker.size(),tokens,32,false,true);
        if (n<=0 || s.cache.size()+n>=size_t(s.context)) throw std::runtime_error("boundary");
        s.decode(tokens,n);
        return n;
    } catch (...) { fail(e,"boundary"); return 0; }
}

extern "C" JNIEXPORT jboolean JNICALL ENTRY(prefill)(JNIEnv *e,jobject,jlong h) {
    try {
        auto& s=get(h);
        int size=std::min<int>(s.batch,int(s.prompt.size())-int(s.cache.size()));
        if (size>0) s.decode(s.prompt.data()+s.cache.size(),size);
        return s.cache.size()<s.prompt.size();
    } catch (...) {fail(e,"prefill"); return false;}
}

extern "C" JNIEXPORT jbyteArray JNICALL ENTRY(next)(JNIEnv *e,jobject,jlong h) {
    try {
        auto& s=get(h);
        if (s.cache.size() >= size_t(s.context)) throw std::runtime_error("full");
        auto token=llama_sampler_sample(s.sampler,s.ctx,-1);
        auto vocab=llama_model_get_vocab(s.model);
        if (llama_vocab_is_eog(vocab,token)) return nullptr;
        char out[8192];
        int len=llama_token_to_piece(vocab,token,out,sizeof(out),0,false);
        if (len==0) {
            // A few vocabularies mark these delimiters as special tokens.
            const int n=llama_token_to_piece(vocab,token,out,sizeof(out),0,true);
            if (n>0) {
                const std::string piece(out,n);
                if (piece=="<turn|>" || piece=="<|turn>") return nullptr;
                if (piece=="<think>" || piece=="</think>" || piece=="<|channel>" ||
                    piece=="<channel|>" || piece=="<|channel>thought") len=n;
            }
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
