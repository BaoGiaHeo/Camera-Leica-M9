pluginManagement {
    repositories {
        // Resolve the Kotlin Compose compiler through its published Gradle plugin marker.
        // The previous resolutionStrategy.useModule() bypassed the marker and forced a
        // direct implementation lookup, which failed on the CI runner despite the plugin
        // version being published on the Gradle Plugin Portal.
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "FujiFilmMode"
include(":app")
