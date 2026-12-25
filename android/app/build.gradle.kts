plugins {
    alias(libs.plugins.android)
    alias(libs.plugins.compose)
    alias(libs.plugins.serialization)
}

android {
    namespace = "br.meusbuds"
    compileSdk = 37

    defaultConfig {
        applicationId = "br.meusbuds"
        minSdk = 31
        targetSdk = 36
        versionCode = 111
        versionName = "0.1.11"
        ndk { abiFilters += "arm64-v8a" }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    buildFeatures { compose = true }
    sourceSets["main"].assets.srcDir("../../app/ui/idiomas")
    sourceSets["main"].assets.srcDir("../../web/sons")
    androidResources { noCompress += "glb" }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(project(":nucleo"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.service)
    implementation(libs.datastore)
    implementation(libs.filament)
    implementation(libs.filament.gltf)
    implementation(libs.glance)
    implementation(libs.work)
    testImplementation(libs.junit)
    debugImplementation(libs.junit)
    debugImplementation(libs.test.runner)
    debugImplementation(libs.uiautomator)
}
