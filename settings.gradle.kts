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

rootProject.name = "Kathirmunai"
include(":app", ":ui", ":security", ":data", ":exam")
project(":ui").projectDir = file("modules/ui")
project(":security").projectDir = file("modules/security")
project(":data").projectDir = file("modules/data")
project(":exam").projectDir = file("modules/exam")
