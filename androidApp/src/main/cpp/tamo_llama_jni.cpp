#include <jni.h>
#include <android/log.h>
#include <string>
#include <vector>
#include <mutex>
#include <atomic>
#include <algorithm>
#include "llama.h"

#define LOG_TAG "TaMoLlama"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {
    std::mutex g_mutex;
    llama_model* g_model = nullptr;
    llama_context* g_ctx = nullptr;
    std::string g_loaded_path;
    bool g_backend_initialized = false;
    std::atomic<jlong> g_cancelled_up_to{0};

    void ensure_backend() {
        if (!g_backend_initialized) {
            llama_backend_init();
            g_backend_initialized = true;
        }
    }

    void unload_locked() {
        if (g_ctx) {
            llama_free(g_ctx);
            g_ctx = nullptr;
        }
        if (g_model) {
            llama_model_free(g_model);
            g_model = nullptr;
        }
        g_loaded_path.clear();
    }

    bool load_locked(const std::string& path, int n_threads) {
        if (g_model && g_ctx && g_loaded_path == path) {
            return true;
        }
        unload_locked();
        ensure_backend();

        llama_model_params mparams = llama_model_default_params();
        mparams.n_gpu_layers = 0;

        g_model = llama_model_load_from_file(path.c_str(), mparams);
        if (!g_model) {
            LOGE("Failed to load GGUF model: %s", path.c_str());
            return false;
        }

        llama_context_params cparams = llama_context_default_params();
        cparams.n_ctx = 1024;
        cparams.n_batch = 256;
        cparams.n_threads = std::max(1, n_threads);
        cparams.n_threads_batch = std::max(1, n_threads);

        g_ctx = llama_init_from_model(g_model, cparams);
        if (!g_ctx) {
            LOGE("Failed to create llama_context");
            unload_locked();
            return false;
        }

        g_loaded_path = path;
        LOGI("Loaded GGUF model: %s (threads=%d)", path.c_str(), n_threads);
        return true;
    }

    std::string format_prompt_messages(
        const llama_model* model,
        const std::vector<std::string>& roles,
        const std::vector<std::string>& contents
    ) {
        const char* tmpl = llama_model_chat_template(model, nullptr);
        std::vector<llama_chat_message> msgs;
        msgs.reserve(roles.size());
        for (size_t i = 0; i < roles.size() && i < contents.size(); ++i) {
            msgs.push_back({roles[i].c_str(), contents[i].c_str()});
        }
        if (!msgs.empty() && tmpl && tmpl[0] != '\0') {
            int32_t needed = llama_chat_apply_template(tmpl, msgs.data(), msgs.size(), true, nullptr, 0);
            if (needed > 0) {
                std::string buf(needed + 1, '\0');
                int32_t written = llama_chat_apply_template(tmpl, msgs.data(), msgs.size(), true, &buf[0], (int32_t)buf.size());
                if (written > 0) {
                    buf.resize(written);
                    return buf;
                }
            }
        }
        std::string fallback;
        for (size_t i = 0; i < roles.size() && i < contents.size(); ++i) {
            fallback += "<|im_start|>" + roles[i] + "\n" + contents[i] + "<|im_end|>\n";
        }
        fallback += "<|im_start|>assistant\n";
        return fallback;
    }

    std::string format_prompt(const llama_model* model, const std::string& sys, const std::string& usr) {
        return format_prompt_messages(model, {"system", "user"}, {sys, usr});
    }

    bool is_cancelled(jlong request_id) {
        return request_id > 0 && g_cancelled_up_to.load(std::memory_order_relaxed) >= request_id;
    }

    std::string jstring_to_std(JNIEnv* env, jstring jstr) {
        if (!jstr) return "";
        const char* cstr = env->GetStringUTFChars(jstr, nullptr);
        std::string out = cstr ? cstr : "";
        if (cstr) env->ReleaseStringUTFChars(jstr, cstr);
        return out;
    }

    void emit_chunk(JNIEnv* env, jobject callback, jmethodID onChunkMethod, const std::string& bytes) {
        if (!callback || !onChunkMethod || bytes.empty()) return;
        jbyteArray arr = env->NewByteArray((jsize)bytes.size());
        if (!arr) return;
        env->SetByteArrayRegion(arr, 0, (jsize)bytes.size(), reinterpret_cast<const jbyte*>(bytes.data()));
        env->CallVoidMethod(callback, onChunkMethod, arr);
        env->DeleteLocalRef(arr);
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
        }
    }
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_example_tamo_ai_AndroidLlamaGgufBridge_nativeLoadModel(
    JNIEnv* env, jobject, jstring jpath, jint nThreads
) {
    const char* cpath = env->GetStringUTFChars(jpath, nullptr);
    std::string path = cpath ? cpath : "";
    if (cpath) env->ReleaseStringUTFChars(jpath, cpath);

    std::lock_guard<std::mutex> lock(g_mutex);
    return load_locked(path, nThreads) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_tamo_ai_AndroidLlamaGgufBridge_nativeGenerate(
    JNIEnv* env, jobject, jstring jpath, jstring jsystem, jstring juser, jint maxTokens, jint nThreads
) {
    const char* cpath = env->GetStringUTFChars(jpath, nullptr);
    const char* csys = env->GetStringUTFChars(jsystem, nullptr);
    const char* cusr = env->GetStringUTFChars(juser, nullptr);
    std::string path = cpath ? cpath : "";
    std::string sys = csys ? csys : "";
    std::string usr = cusr ? cusr : "";
    if (cpath) env->ReleaseStringUTFChars(jpath, cpath);
    if (csys) env->ReleaseStringUTFChars(jsystem, csys);
    if (cusr) env->ReleaseStringUTFChars(juser, cusr);

    std::lock_guard<std::mutex> lock(g_mutex);
    if (!load_locked(path, nThreads)) {
        return nullptr;
    }

    llama_memory_clear(llama_get_memory(g_ctx), true);
    const llama_vocab* vocab = llama_model_get_vocab(g_model);
    std::string prompt = format_prompt(g_model, sys, usr);

    int32_t n_prompt = -llama_tokenize(vocab, prompt.c_str(), (int32_t)prompt.size(), nullptr, 0, true, true);
    if (n_prompt <= 0) {
        return nullptr;
    }
    std::vector<llama_token> tokens(n_prompt);
    if (llama_tokenize(vocab, prompt.c_str(), (int32_t)prompt.size(), tokens.data(), (int32_t)tokens.size(), true, true) < 0) {
        return nullptr;
    }

    // Truncate if prompt exceeds context budget
    const int32_t n_ctx = (int32_t)llama_n_ctx(g_ctx);
    if ((int32_t)tokens.size() > n_ctx - 64) {
        tokens.resize(n_ctx - 64);
    }

    const int32_t n_batch = 256;
    for (int32_t i = 0; i < (int32_t)tokens.size(); i += n_batch) {
        int32_t chunk = std::min(n_batch, (int32_t)tokens.size() - i);
        llama_batch batch = llama_batch_get_one(tokens.data() + i, chunk);
        if (llama_decode(g_ctx, batch) != 0) {
            LOGE("llama_decode failed on prompt");
            return nullptr;
        }
    }

    llama_sampler_chain_params sparams = llama_sampler_chain_default_params();
    llama_sampler* smpl = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(smpl, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(smpl, llama_sampler_init_penalties(llama_vocab_n_tokens(vocab), 64, 1.06f, 0.0f, 0.0f));
    llama_sampler_chain_add(smpl, llama_sampler_init_min_p(0.05f, 1));
    llama_sampler_chain_add(smpl, llama_sampler_init_temp(0.6f));
    llama_sampler_chain_add(smpl, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    std::string output;
    int32_t generated = 0;
    const int32_t limit = std::min((int32_t)maxTokens, n_ctx - (int32_t)tokens.size() - 4);

    while (generated < limit) {
        llama_token tok = llama_sampler_sample(smpl, g_ctx, -1);
        if (llama_vocab_is_eog(vocab, tok)) {
            break;
        }
        char buf[128];
        int32_t n = llama_token_to_piece(vocab, tok, buf, sizeof(buf), 0, true);
        if (n > 0) {
            output.append(buf, n);
        }
        llama_batch next = llama_batch_get_one(&tok, 1);
        if (llama_decode(g_ctx, next) != 0) {
            break;
        }
        generated++;
    }

    llama_sampler_free(smpl);
    return env->NewStringUTF(output.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_tamo_ai_AndroidLlamaGgufBridge_nativeCancel(
    JNIEnv*, jobject, jlong requestId
) {
    jlong prev = g_cancelled_up_to.load(std::memory_order_relaxed);
    while (prev < requestId && !g_cancelled_up_to.compare_exchange_weak(prev, requestId, std::memory_order_relaxed)) {
    }
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_tamo_ai_AndroidLlamaGgufBridge_nativeGenerateStream(
    JNIEnv* env,
    jobject,
    jstring jpath,
    jobjectArray jroles,
    jobjectArray jcontents,
    jint maxTokens,
    jint nThreads,
    jlong requestId,
    jobject callback
) {
    std::string path = jstring_to_std(env, jpath);
    std::vector<std::string> roles;
    std::vector<std::string> contents;
    jsize roleCount = jroles ? env->GetArrayLength(jroles) : 0;
    jsize contentCount = jcontents ? env->GetArrayLength(jcontents) : 0;
    jsize count = std::min(roleCount, contentCount);
    for (jsize i = 0; i < count; ++i) {
        jstring jr = (jstring)env->GetObjectArrayElement(jroles, i);
        jstring jc = (jstring)env->GetObjectArrayElement(jcontents, i);
        roles.push_back(jstring_to_std(env, jr));
        contents.push_back(jstring_to_std(env, jc));
        if (jr) env->DeleteLocalRef(jr);
        if (jc) env->DeleteLocalRef(jc);
    }

    if (roles.empty() || is_cancelled(requestId)) {
        return nullptr;
    }

    jmethodID onChunkMethod = nullptr;
    if (callback) {
        jclass cls = env->GetObjectClass(callback);
        if (cls) {
            onChunkMethod = env->GetMethodID(cls, "onChunk", "([B)V");
            env->DeleteLocalRef(cls);
        }
    }

    std::lock_guard<std::mutex> lock(g_mutex);
    if (is_cancelled(requestId)) {
        return nullptr;
    }
    if (!load_locked(path, nThreads)) {
        return nullptr;
    }
    if (is_cancelled(requestId)) {
        return nullptr;
    }

    llama_memory_clear(llama_get_memory(g_ctx), true);
    const llama_vocab* vocab = llama_model_get_vocab(g_model);
    const int32_t n_ctx = (int32_t)llama_n_ctx(g_ctx);
    const int32_t reserved_reply = std::max(64, std::min((int32_t)maxTokens, n_ctx / 2));
    const int32_t prompt_budget = std::max(128, n_ctx - reserved_reply - 16);

    std::string prompt;
    std::vector<llama_token> tokens;
    while (true) {
        prompt = format_prompt_messages(g_model, roles, contents);
        int32_t n_prompt = -llama_tokenize(vocab, prompt.c_str(), (int32_t)prompt.size(), nullptr, 0, true, true);
        if (n_prompt <= 0) {
            return nullptr;
        }
        tokens.resize(n_prompt);
        if (llama_tokenize(vocab, prompt.c_str(), (int32_t)prompt.size(), tokens.data(), (int32_t)tokens.size(), true, true) < 0) {
            return nullptr;
        }
        if ((int32_t)tokens.size() <= prompt_budget) {
            break;
        }
        // Keep index 0 (system) and at least the last message (latest user turn).
        if (roles.size() > 3) {
            roles.erase(roles.begin() + 1, roles.begin() + 3);
            contents.erase(contents.begin() + 1, contents.begin() + 3);
        } else if (roles.size() > 2) {
            roles.erase(roles.begin() + 1);
            contents.erase(contents.begin() + 1);
        } else {
            tokens.resize(prompt_budget);
            break;
        }
    }

    const int32_t n_batch = 256;
    for (int32_t i = 0; i < (int32_t)tokens.size(); i += n_batch) {
        if (is_cancelled(requestId)) {
            return nullptr;
        }
        int32_t chunk = std::min(n_batch, (int32_t)tokens.size() - i);
        llama_batch batch = llama_batch_get_one(tokens.data() + i, chunk);
        if (llama_decode(g_ctx, batch) != 0) {
            LOGE("llama_decode failed on prompt");
            return nullptr;
        }
    }

    llama_sampler_chain_params sparams = llama_sampler_chain_default_params();
    llama_sampler* smpl = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(smpl, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(smpl, llama_sampler_init_penalties(llama_vocab_n_tokens(vocab), 64, 1.06f, 0.0f, 0.0f));
    llama_sampler_chain_add(smpl, llama_sampler_init_min_p(0.05f, 1));
    llama_sampler_chain_add(smpl, llama_sampler_init_temp(0.6f));
    llama_sampler_chain_add(smpl, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    std::string output;
    std::string pending_chunk;
    int32_t generated = 0;
    const int32_t limit = std::min((int32_t)maxTokens, std::max(0, n_ctx - (int32_t)tokens.size() - 4));

    while (generated < limit) {
        if (is_cancelled(requestId)) {
            break;
        }
        llama_token tok = llama_sampler_sample(smpl, g_ctx, -1);
        if (llama_vocab_is_eog(vocab, tok)) {
            break;
        }
        char buf[128];
        int32_t n = llama_token_to_piece(vocab, tok, buf, sizeof(buf), 0, true);
        if (n > 0) {
            std::string piece(buf, n);
            output.append(piece);
            pending_chunk.append(piece);
            if (pending_chunk.size() >= 16) {
                emit_chunk(env, callback, onChunkMethod, pending_chunk);
                pending_chunk.clear();
            }
        }
        if (is_cancelled(requestId)) {
            break;
        }
        llama_batch next = llama_batch_get_one(&tok, 1);
        if (llama_decode(g_ctx, next) != 0) {
            break;
        }
        generated++;
    }

    if (!pending_chunk.empty()) {
        emit_chunk(env, callback, onChunkMethod, pending_chunk);
    }

    llama_sampler_free(smpl);
    return env->NewStringUTF(output.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_tamo_ai_AndroidLlamaGgufBridge_nativeUnload(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex);
    unload_locked();
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_tamo_ai_AndroidLlamaGgufBridge_nativeUnloadIfIdle(JNIEnv*, jobject) {
    std::unique_lock<std::mutex> lock(g_mutex, std::try_to_lock);
    if (lock.owns_lock()) {
        unload_locked();
    }
}
