plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android { namespace="ai.vanilla.assistant"; compileSdk=36; defaultConfig { applicationId="ai.vanilla.assistant"; minSdk=28; targetSdk=36; versionCode=2; versionName="0.2.0"; testInstrumentationRunner="androidx.test.runner.AndroidJUnitRunner" }; buildFeatures { compose=true } }
dependencies {
 implementation(platform("androidx.compose:compose-bom:2026.12.00"))
 implementation("androidx.activity:activity-compose:1.13.0")
 implementation("androidx.compose.ui:ui"); implementation("androidx.compose.ui:ui-tooling-preview")
 implementation("androidx.compose.material3:material3"); implementation("androidx.compose.material:material-icons-extended")
 implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0"); implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
 implementation("com.google.mlkit:translate:17.0.3"); implementation("com.google.mlkit:language-id:17.0.6"); implementation("com.google.mlkit:image-labeling:17.0.9")
 implementation("com.microsoft.onnxruntime:onnxruntime-android:1.20.0")
 implementation("ai.djl.huggingface:tokenizers:0.30.0")
 debugImplementation("androidx.compose.ui:ui-tooling"); testImplementation("junit:junit:4.13.2")
}