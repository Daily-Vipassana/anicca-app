// Code shared by the Android app and the iPhone app: the rules (domain), the timed sitting
// (player) and the cloud and phone storage (data). Android-only parts live in app/.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kover)
}

kotlin {
    android {
        namespace = "com.dalmia.anicca.shared"
        compileSdk {
            version =
                release(37) {
                    minorApiLevel = 1
                }
        }
        minSdk = 26
        // The text, pictures and font move here next, for the iPhone app.
        androidResources.enable = true
        withHostTest {}
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    iosArm64()
    iosSimulatorArm64()

    compilerOptions {
        allWarningsAsErrors.set(true)
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.datetime)
            api(libs.datastore.preferences.core)
            api(libs.gitlive.firebase.firestore)
        }
        getByName("androidHostTest") {
            // The fakes are also used by app/'s tests (see app/build.gradle.kts).
            kotlin.srcDir("src/fakes/kotlin")
            dependencies {
                implementation(libs.junit)
                implementation(libs.truth)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.turbine)
            }
        }
    }
}

// Coverage is counted in app/'s gate (:app:koverVerifyLogic), which takes in this "logic" set.
kover {
    currentProject {
        createVariant("logic") {
            add("android")
        }
    }
}
