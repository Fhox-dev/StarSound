@file:Suppress("UnstableApiUsage")

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

val fastIdeBuild = providers.gradleProperty("android.injected.invoked.from.ide")
    .map(String::toBoolean).getOrElse(false) &&
    providers.gradleProperty("iride.fastIdeBuild").map(String::toBoolean).getOrElse(true)
if (fastIdeBuild) {
    buildCache {
        local { isEnabled = false }
    }
    // Model-only sync does not register lint tasks, so exclusions cannot resolve there.
    if (gradle.startParameter.taskNames.isNotEmpty()) {
        gradle.startParameter.setExcludedTaskNames(
            gradle.startParameter.excludedTaskNames + listOf(
                ":app:lintVitalFossPerformance",
                ":app:lintVitalGmsPerformance",
                ":app:lintVitalIzzyPerformance",
            ),
        )
    }
    logger.lifecycle("Iride: fast Android Studio build enabled (incremental outputs, performance lint excluded).")
}

dependencyResolutionManagement {
    // Kotlin/Wasm's toolchain plugin adds its own Node.js repository to a project.
    // Prefer this settings list so the scoped Ivy repositories below serve those artifacts.
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)

    repositories {
        google()
        mavenCentral()
        maven { setUrl("https://jitpack.io") }
        maven { setUrl("https://maven.aliyun.com/repository/public") }

        // Kotlin/Wasm downloads its Node.js and Binaryen toolchains through Ivy.
        // Keep these tool repositories centralized under FAIL_ON_PROJECT_REPOS.
        exclusiveContent {
            forRepository {
                ivy("https://nodejs.org/dist") {
                    name = "Kotlin Node.js distributions"
                    patternLayout {
                        artifact("v[revision]/[artifact](-v[revision]-[classifier]).[ext]")
                    }
                    metadataSources { artifact() }
                }
            }
            filter { includeModule("org.nodejs", "node") }
        }
        exclusiveContent {
            forRepository {
                ivy("https://github.com/yarnpkg/yarn/releases/download") {
                    name = "Kotlin Yarn distributions"
                    patternLayout {
                        artifact("v[revision]/[artifact](-v[revision]).[ext]")
                    }
                    metadataSources { artifact() }
                }
            }
            filter { includeModule("com.yarnpkg", "yarn") }
        }
        exclusiveContent {
            forRepository {
                ivy("https://github.com/WebAssembly/binaryen/releases/download") {
                    name = "Kotlin Binaryen distributions"
                    patternLayout {
                        artifact("version_[revision]/[module]-version_[revision]-[classifier].[ext]")
                    }
                    metadataSources { artifact() }
                }
            }
            filter { includeModule("com.github.webassembly", "binaryen") }
        }
    }
}


rootProject.name = "Iride"
include(":app")
include(":innertube")
include(":kugou")
include(":lrclib")
include(":kizzy")
include(":lastfm")
include(":betterlyrics")
include(":shazamkit")
include(":paxsenix")
include(":sharedLogic")
include(":sharedUi")
include(":sharedUiCore")
include(":desktopApp")
include(":webApp")
include(":sqliteWasmWorker")

