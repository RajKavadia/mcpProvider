pluginManagement {
    repositories {
        google()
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

rootProject.name = "appmcp"

include(
    ":appmcp-core",
    ":appmcp-annotations",
    ":appmcp-ksp",
    ":appmcp-permissions",
    ":appmcp-service",
    ":appmcp-ipc",
    ":appmcp-debug",
    ":appmcp-testing",
    ":sample-app"
)
 