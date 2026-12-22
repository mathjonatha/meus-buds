plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.serialization)
}

kotlin { jvmToolchain(21) }

dependencies {
    api(libs.serialization.json)
    testImplementation(libs.junit)
}
