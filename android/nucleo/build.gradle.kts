plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.serialization)
}

kotlin { jvmToolchain(21) }

tasks.processResources { from("../../app/ui/sons") { into("sons") } }

dependencies {
    api(libs.serialization.json)
    testImplementation(libs.junit)
}
