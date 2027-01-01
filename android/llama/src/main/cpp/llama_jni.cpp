#include <jni.h>
#include <android/log.h>
#include <algorithm>
#include <cstring>
#include <mutex>
#include <thread>
#include <string>
#include <vector>
#include "llama.h"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "JarvisLlama", __VA_ARGS__)
static std::mutex g_mutex;
static llama_model *g_model = nullptr;
static llama_context *g_context = nullptr;
static const llama_vocab *g_vocab = nullptr;
static bool g_backend_ready = false;
static void unload_locked() {
    if (g_context) { llama_free(g_context); g_context = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
    g_vocab = nullptr;
}
extern "C" JNIEXPORT jboolean JNICALL
Java_com_jarvis_glasses_nativeai_LocalLlm_nativeLoad(JNIEnv *env, jobject, jstring path) {
    const char *p = env->GetStringUTFChars(path, nullptr);
    std::lock_guard<std::mutex> lock(g_mutex);
    unload_locked();
    if (!g_backend_ready) { llama_backend_init(); g_backend_ready = true; }
    llama_model_params mp = llama_model_default_params();
    mp.n_gpu_layers = 0;
    g_model = llama_model_load_from_file(p, mp);
    env->ReleaseStringUTFChars(path, p);
    if (!g_model) { LOGE("GGUF model load failed"); return JNI_FALSE; }
    llama_context_params cp = llama_context_default_params();
    cp.n_ctx = 2048;
    cp.n_batch = 256;
    const int cores = std::max(1, (int)std::thread::hardware_concurrency());
    cp.n_threads = std::max(2, std::min(4, cores - 1));
    cp.n_threads_batch = cp.n_threads;
    g_context = llama_init_from_model(g_model, cp);
    if (!g_context) { unload_locked(); LOGE("Context init failed"); return JNI_FALSE; }
    g_vocab = llama_model_get_vocab(g_model);
    return JNI_TRUE;
}
extern "C" JNIEXPORT jstring JNICALL
Java_com_jarvis_glasses_nativeai_LocalLlm_nativeGenerate(JNIEnv *env, jobject, jstring prompt, jint max_tokens) {
    const char *input = env->GetStringUTFChars(prompt, nullptr);
    std::string output;
    std::lock_guard<std::mutex> lock(g_mutex);
    if (!g_model || !g_context || !g_vocab) {
        env->ReleaseStringUTFChars(prompt, input);
        return env->NewStringUTF("Le modèle Qwen n'est pas chargé.");
    }
    llama_memory_clear(llama_get_memory(g_context), true);
    std::vector<llama_token> tokens(4096);
    int32_t n = llama_tokenize(g_vocab, input, (int32_t)strlen(input), tokens.data(), (int32_t)tokens.size(), true, true);
    if (n < 0) {
        tokens.resize((size_t)-n);
        n = llama_tokenize(g_vocab, input, (int32_t)strlen(input), tokens.data(), (int32_t)tokens.size(), true, true);
    }
    env->ReleaseStringUTFChars(prompt, input);
    if (n <= 0) return env->NewStringUTF("Impossible de préparer le prompt.");
    if (n > 512) return env->NewStringUTF("Question trop longue : limite actuelle de 512 tokens.");
    tokens.resize((size_t)n);
    llama_batch batch = llama_batch_get_one(tokens.data(), (int32_t)tokens.size());
    if (llama_decode(g_context, batch) != 0) return env->NewStringUTF("Erreur pendant l'analyse du prompt.");
    llama_sampler *sampler = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(30));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.82f, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp_ext(0.25f, 0.0f, 1.0f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(42));
    char piece[512];
    const int limit = std::max(1, std::min((int)max_tokens, 192));
    for (int i = 0; i < limit; ++i) {
        llama_token token = llama_sampler_sample(sampler, g_context, -1);
        llama_sampler_accept(sampler, token);
        if (llama_vocab_is_eog(g_vocab, token)) break;
        int count = llama_token_to_piece(g_vocab, token, piece, sizeof(piece), 0, true);
        if (count > 0) output.append(piece, (size_t)count);
        else if (count < 0) {
            std::vector<char> larger((size_t)-count + 1);
            count = llama_token_to_piece(g_vocab, token, larger.data(), (int32_t)larger.size(), 0, true);
            if (count > 0) output.append(larger.data(), (size_t)count);
        }
        llama_batch next = llama_batch_get_one(&token, 1);
        if (llama_decode(g_context, next) != 0) break;
    }
    llama_sampler_free(sampler);
    if (output.empty()) output = "Je n'ai pas pu générer de réponse.";
    return env->NewStringUTF(output.c_str());
}
extern "C" JNIEXPORT void JNICALL
Java_com_jarvis_glasses_nativeai_LocalLlm_nativeUnload(JNIEnv *, jobject) {
    std::lock_guard<std::mutex> lock(g_mutex); unload_locked();
}
