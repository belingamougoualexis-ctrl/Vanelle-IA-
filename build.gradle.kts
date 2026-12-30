plugins {
    id("com.android.application") version "9.1.1" apply false
    id("com.android.library") version "9.1.1" apply false
    id("org.jetbrains.kotlin.android") version "2.4.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20" apply false
}

tasks.register<Exec>("bootstrapLlamaNative") {
    group = "build setup"
    description = "Initializes llama.kt submodules and generates its pinned native llama.cpp sources."
    commandLine("bash", "-lc", "git submodule update --init --recursive && bash libs/llama.kt/scripts/bootstrap.sh")
}

subprojects {
    tasks.matching { it.name == "preBuild" }.configureEach {
        dependsOn(rootProject.tasks.named("bootstrapLlamaNative"))
    }
}
