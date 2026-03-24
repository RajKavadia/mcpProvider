plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "dev.appmcp.sample"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.appmcp.sample"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}

dependencies {
    implementation(project(":appmcp-service"))
    implementation(project(":appmcp-permissions"))
    implementation(project(":appmcp-annotations"))
    ksp(project(":appmcp-ksp"))
    debugImplementation(project(":appmcp-debug"))
}
