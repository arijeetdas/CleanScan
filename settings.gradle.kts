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

rootProject.name = "CleanScan"

include(":app")
include(":feature:onboarding")
include(":feature:scanner")
include(":feature:pdf-studio")
include(":core:designsystem")
include(":core:domain")
include(":core:tasks")
include(":core:data")
include(":core:engine-media")
include(":core:engine-pdf")
include(":core:engine-native")
