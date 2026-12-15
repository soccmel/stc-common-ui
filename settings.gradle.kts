pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    resolutionStrategy {
        eachPlugin {
            val parentDir = gradle.parent?.startParameter?.let { it.projectDir ?: it.currentDir }
            val parentPropsFile = parentDir?.resolve("gradle.properties")?.takeIf { it.isFile }
            fun parentProp(key: String): String? =
                providers.gradleProperty(key).orNull
                    ?: parentPropsFile?.readLines()
                        ?.firstOrNull { it.trimStart().startsWith("$key=") }
                        ?.substringAfter("=")?.trim()

            if (requested.id.id == "com.android.library") {
                parentProp("stcCommonAgpVersion")?.takeIf { it.isNotBlank() }?.let { useVersion(it) }
            }
            if (requested.id.id == "org.jetbrains.kotlin.android" || requested.id.id == "org.jetbrains.kotlin.plugin.compose") {
                parentProp("stcCommonKotlinVersion")?.takeIf { it.isNotBlank() }?.let { useVersion(it) }
            }
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "stc-common-ui"
include(":stc-common-ui")
