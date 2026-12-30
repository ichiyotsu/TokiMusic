pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories {
    google(); mavenCentral()
    maven("https://jitpack.io") {
        content { includeGroupByRegex("com\\.github\\.HaoZai000.*") }
    }
} }
rootProject.name = "TokiMusic"
include(":app")

includeBuild("tokiui/renderer") {
    dependencySubstitution {
        substitute(module("com.github.HaoZai000.SoftGlass:softglass")).using(project(":"))
    }
}
