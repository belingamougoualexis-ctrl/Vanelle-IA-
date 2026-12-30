#!/usr/bin/env python3
"""Apply the small multimodal JNI bridge patch to the pinned llama.kt submodule.

The upstream submodule already builds mtmd and contains the native media pipeline;
this patch exposes its existing initMultimodal/processMedia path to Kotlin.
It is intentionally idempotent and fails closed if the pinned source drifts.
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SUB = ROOT / "libs" / "llama.kt"
KOTLIN = SUB / "llama-kt/src/main/java/com/tensai/llamakt/LlamaEngine.kt"
FLOW = SUB / "llama-kt/src/main/java/com/tensai/llamakt/LlamaEngineFlow.kt"
JNI = SUB / "llama-kt/src/main/cpp/tensai_jni.cpp"

def patch(path: Path, old: str, new: str, label: str, count: int = 1) -> None:
    data = path.read_text(encoding="utf-8")
    found = data.count(old)
    if found < count:
        if new in data:
            return
        raise SystemExit(f"{label}: expected {count} source anchor(s), found {found} in {path}")
    path.write_text(data.replace(old, new, count), encoding="utf-8")

# Kotlin API: enable mtmd after loading the matching vision language model.
patch(KOTLIN,
"""    fun tokenize(text: String): IntArray = nativeTokenize(handle, text)""",
"""    fun enableVision(mmprojPath: String): Boolean = nativeEnableVision(handle, mmprojPath)

    fun tokenize(text: String): IntArray = nativeTokenize(handle, text)""",
"public vision initializer")
patch(KOTLIN,
"""        chatParseCallback: ChatParseCallback? = null,
    ) = nativeCompletion(""",
"""        chatParseCallback: ChatParseCallback? = null,
        mediaPaths: List<String> = emptyList(),
    ) = nativeCompletion(""",
"completion media argument")
patch(KOTLIN,
"""        callback,
        chatParseCallback,
    )""",
"""        callback,
        chatParseCallback,
        mediaPaths.toTypedArray(),
    )""",
"completion JNI media forwarding")
patch(KOTLIN,
"""        cb: TokenCallback,
        cbChat: ChatParseCallback?,
    ): Int""",
"""        cb: TokenCallback,
        cbChat: ChatParseCallback?,
        mediaPaths: Array<String>,
    ): Int""",
"native completion declaration")
patch(KOTLIN,
"""    private external fun nativeFree(h: Long)""",
"""    private external fun nativeFree(h: Long)
    private external fun nativeEnableVision(h: Long, mmprojPath: String): Boolean""",
"native vision declaration")

# Flow helpers retain the existing cancellation/interrupt behavior for image turns.
patch(FLOW,
"""fun LlamaEngine.decode(
    prompt: String,
    params: SamplingParams = SamplingParams(),
): Flow<String> = interruptibleCompletion(""",
"""fun LlamaEngine.decode(
    prompt: String,
    params: SamplingParams = SamplingParams(),
    mediaPaths: List<String> = emptyList(),
): Flow<String> = interruptibleCompletion(""",
"decode media argument")
patch(FLOW,
"""    interrupt = ::interrupt,
) { callback -> completion(prompt, params, callback) }""",
"""    interrupt = ::interrupt,
) { callback -> completion(prompt, params, callback, mediaPaths = mediaPaths) }""",
"decode media forwarding")
patch(FLOW,
"""fun LlamaEngine.chat(
    messages: List<ChatMessage>,
    params: SamplingParams = SamplingParams(),
    enableThinking: Boolean = true,
): Flow<String> {
    val prompt = formatChat(messages, enableThinking)
    return decode(prompt, params)
}""",
"""fun LlamaEngine.chat(
    messages: List<ChatMessage>,
    params: SamplingParams = SamplingParams(),
    enableThinking: Boolean = true,
    mediaPaths: List<String> = emptyList(),
): Flow<String> {
    val prompt = formatChat(messages, enableThinking)
    return decode(prompt, params, mediaPaths)
}""",
"chat media forwarding")

# JNI bridge: initialize the model-matched mmproj and pass file paths to the
# already implemented llama_rn_context_completion::loadPrompt/processMedia path.
patch(JNI,
"""        jobject cb,
        jobject cbChat)
{""",
"""        jobject cb,
        jobject cbChat,
        jobjectArray mediaPaths)
{""",
"completion implementation media argument")
patch(JNI,
"""    comp->loadPrompt({});""",
"""    std::vector<std::string> media_paths;
    if (mediaPaths != nullptr) {
        const jsize media_count = env->GetArrayLength(mediaPaths);
        media_paths.reserve(static_cast<size_t>(media_count));
        for (jsize i = 0; i < media_count; ++i) {
            auto item = static_cast<jstring>(env->GetObjectArrayElement(mediaPaths, i));
            media_paths.push_back(jstring_to_std(env, item));
            env->DeleteLocalRef(item);
        }
    }
    comp->loadPrompt(media_paths);""",
"native media prompt ingestion")
patch(JNI,
"""        jobject cb,
        jobject cbChat)
{
    // -1, not the 0 the early exits above use.""",
"""        jobject cb,
        jobject cbChat,
        jobjectArray mediaPaths)
{
    // -1, not the 0 the early exits above use.""",
"JNI completion media argument")
patch(JNI,
"""                                                constrainToolCalls, cb, cbChat);""",
"""                                                constrainToolCalls, cb, cbChat, mediaPaths);""",
"JNI completion media forwarding")

patch(JNI,
"""// ---------------------------------------------------------------------------
// nativeFree
// ---------------------------------------------------------------------------""",
"""// ---------------------------------------------------------------------------
// nativeEnableVision: initialize llama.cpp's mtmd projector for this model.
// ---------------------------------------------------------------------------

extern "C" JNIEXPORT jboolean JNICALL
Java_com_tensai_llamakt_LlamaEngine_nativeEnableVision(
        JNIEnv* env,
        jobject /* thiz */,
        jlong h,
        jstring mmprojPath)
{
    return jni_guard("nativeEnableVision",
                     [&] {
                         if (h == 0L) return static_cast<jboolean>(JNI_FALSE);
                         auto* rnctx = to_ctx(h);
                         const bool initialized = rnctx->initMultimodal(
                             jstring_to_std(env, mmprojPath), false);
                         const bool vision = initialized && rnctx->isMultimodalSupportVision();
                         if (!vision) rnctx->releaseMultimodal();
                         return static_cast<jboolean>(vision ? JNI_TRUE : JNI_FALSE);
                     },
                     [] { return static_cast<jboolean>(JNI_FALSE); });
}

// ---------------------------------------------------------------------------
// nativeFree
// ---------------------------------------------------------------------------""",
"native vision JNI initializer")

print("Applied llama.kt multimodal JNI bridge patch.")
