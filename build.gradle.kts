plugins {
    id("com.android.application") version "9.1.1" apply false
    id("com.android.library") version "9.1.1" apply false
    id("org.jetbrains.kotlin.android") version "2.4.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20" apply false
}

tasks.register<Exec>("bootstrapLlamaNative") {
    group = "build setup"
    description = "Initializes llama.kt submodules, vendors native sources and builds the OpenCL loader."
    commandLine(
        "bash", "-lc",
        "git submodule update --init --recursive && " +
            "bash libs/llama.kt/scripts/bootstrap.sh && " +
            "bash libs/llama.kt/scripts/build-opencl.sh"
    )
}

tasks.register<Exec>("patchLlamaMultimodal") {
    group = "build setup"
    description = "Exposes the pinned llama.kt mtmd image pipeline through its Kotlin/JNI API."
    dependsOn(tasks.named("bootstrapLlamaNative"))
    commandLine("python3", rootProject.file("scripts/patch_llama_multimodal.py").absolutePath)
}

subprojects {
    tasks.matching { it.name == "preBuild" }.configureEach {
        dependsOn(rootProject.tasks.named("patchLlamaMultimodal"))
    }
}
