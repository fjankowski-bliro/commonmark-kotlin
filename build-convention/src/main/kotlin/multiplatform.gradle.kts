import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    `kotlin-multiplatform`
    com.android.kotlin.multiplatform.library
}

kotlin {
    // Keeps the public API in each module's api folder. After an intended change, run ./gradlew updateKotlinAbi
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()

    androidLibrary {
        compileSdk = 36
        minSdk = 23

        // Runs the common tests with the Android code, on the JVM
        withHostTest {}

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
            freeCompilerArgs.add("-Xjdk-release=11")
        }
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    macosX64()
    macosArm64()

    watchosArm32()
    watchosArm64()
    watchosDeviceArm64()
    watchosSimulatorArm64()
    watchosX64()

    tvosArm64()
    tvosSimulatorArm64()
    tvosX64()

    mingwX64()

    linuxX64()
    linuxArm64()

    js {
        nodejs {
            testTask {
                // The default of 2 seconds is too short for the speed tests on a busy machine
                useMocha { timeout = "20s" }
            }
        }
        browser()
    }

    @Suppress("OPT_IN_USAGE")
    wasmJs {
        nodejs()
    }

    applyDefaultHierarchyTemplate()

    sourceSets.commonTest.dependencies {
        implementation(kotlin("test"))
    }
}