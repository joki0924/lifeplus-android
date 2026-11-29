plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}
android {
    namespace = "com.health.lifeplus.core.designsystem"
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    defaultConfig { minSdk = 23 }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    api(platform(libs.compose.bom))
    api(libs.compose.foundation)
    api(libs.compose.material)
    implementation(libs.compose.animation)
    implementation(libs.haze) {
        // Haze declares both adapters. This module supplies Compose through AndroidX.
        exclude(group = "org.jetbrains.compose.ui")
        exclude(group = "org.jetbrains.compose.foundation")
    }
    api(libs.window)
    implementation(libs.adaptive)
    coreLibraryDesugaring(libs.desugar)
    testImplementation(libs.junit)
}
