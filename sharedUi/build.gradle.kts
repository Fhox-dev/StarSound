import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        useEsModules()
    }

    android {
        namespace = "com.metrolist.music.shared.ui"
        compileSdk = 37
        minSdk = 26
        androidResources.enable = true
    }

    iosArm64 {
        binaries.framework {
            baseName = "IrideSharedUi"
            isStatic = true
        }
    }

    iosSimulatorArm64 {
        binaries.framework {
            baseName = "IrideSharedUi"
            isStatic = true
        }
    }

    jvm {
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    }

    sourceSets {
        wasmJsMain.dependencies {
            implementation(libs.kotlinx.browser)
        }

        commonMain.dependencies {
            api(project(":sharedUiCore"))
            api(project(":sharedLogic"))
            api(libs.squircle.shape)
            implementation(libs.compose.multiplatform.runtime)
            implementation(libs.compose.multiplatform.animation)
            implementation(libs.compose.multiplatform.foundation)
            implementation(libs.compose.multiplatform.ui)
            implementation(libs.compose.multiplatform.material3)
            implementation(libs.compose.multiplatform.navigation)
            implementation(libs.compose.multiplatform.resources)
            implementation(libs.shimmer)
            implementation(libs.materialKolor)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.metrolist.music.shared.ui.resources"
}
