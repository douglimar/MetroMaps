pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "WorldMetroMaps"

include(":app")
include(":core:ui")
include(":domain")
include(":database")
include(":catalog")
include(":data")
include(":maps")
include(":ads")
include(":feature:home")
include(":feature:explore")
include(":feature:favorites")
include(":feature:settings")
include(":feature:city")
include(":feature:viewer")
