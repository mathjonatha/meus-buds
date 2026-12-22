pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MeusBuds"
include(":nucleo", ":app")

gradle.beforeProject {
    layout.buildDirectory = file("N:/buds4pro/android/${if (this == rootProject) "raiz" else name}")
}
