#include <jni.h>
#include <string>
#include <vector>
#include "whisper.h"
extern "C" JNIEXPORT jstring JNICALL
Java_com_jarvis_glasses_whisper_WhisperEngine_nativeTranscribe(JNIEnv *env, jobject, jstring model_path, jfloatArray pcm_array, jstring language) {
    const char *path = env->GetStringUTFChars(model_path, nullptr);
    const char *lang = env->GetStringUTFChars(language, nullptr);
    const jsize count = env->GetArrayLength(pcm_array);
    if (count <= 0) {
        env->ReleaseStringUTFChars(model_path, path); env->ReleaseStringUTFChars(language, lang);
        return env->NewStringUTF("Audio vide.");
    }
    whisper_context_params cp = whisper_context_default_params(); cp.use_gpu = false;
    whisper_context *ctx = whisper_init_from_file_with_params(path, cp);
    env->ReleaseStringUTFChars(model_path, path);
    if (!ctx) { env->ReleaseStringUTFChars(language, lang); return env->NewStringUTF("Impossible de charger Whisper."); }
    std::vector<float> samples((size_t)count);
    env->GetFloatArrayRegion(pcm_array, 0, count, samples.data());
    whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    params.n_threads = 4; params.language = lang; params.translate = false;
    params.no_context = true; params.no_timestamps = true;
    params.print_progress = false; params.print_realtime = false; params.print_timestamps = false;
    std::string transcript;
    if (whisper_full(ctx, params, samples.data(), (int)samples.size()) == 0) {
        const int segments = whisper_full_n_segments(ctx);
        for (int i = 0; i < segments; ++i) {
            const char *part = whisper_full_get_segment_text(ctx, i);
            if (part) transcript += part;
        }
    } else transcript = "La transcription Whisper a échoué.";
    whisper_free(ctx); env->ReleaseStringUTFChars(language, lang);
    if (transcript.empty()) transcript = "Aucune parole détectée.";
    return env->NewStringUTF(transcript.c_str());
}
