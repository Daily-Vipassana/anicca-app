// Code shared by the Android app and the iPhone app: the screens (ui), the rules (domain), the timed sitting
// (player) and the cloud and phone storage (data). Android-only parts live in app/.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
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
        // The screens' text and pictures (composeResources/) and the Inter font (androidMain/res/font/).
        androidResources.enable = true
        withHostTest {}
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    // The iPhone app links the shared code as one framework, Shared.framework.
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    // Google's sign-in sheet on the iPhone. The Firebase iOS SDK comes in with the GitLive libraries.
    swiftPMDependencies {
        swiftPackage(
            url = url("https://github.com/google/GoogleSignIn-iOS.git"),
            version = from("10.1.0"),
            products = listOf(product("GoogleSignIn")),
        )
    }

    compilerOptions {
        allWarningsAsErrors.set(true)
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.datetime)
            api(libs.datastore.preferences.core)
            api(libs.gitlive.firebase.firestore)
            api(libs.compose.mp.runtime)
            api(libs.compose.mp.foundation)
            api(libs.compose.mp.material3)
            api(libs.compose.mp.ui)
            api(libs.compose.mp.resources)
            api(libs.jetbrains.navigation.compose)
            api(libs.jetbrains.lifecycle.runtime.compose)
            implementation(libs.jetbrains.navigationevent.compose)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
        }
        androidMain.dependencies {
            // Asking for the notification permission, the share sheet's FileProvider and the status bar icons.
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.gitlive.firebase.auth)
            implementation(libs.gitlive.firebase.analytics)
            implementation(libs.gitlive.firebase.crashlytics)
        }
        iosTest.dependencies {
            implementation(kotlin("test"))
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

compose.resources {
    // app/'s tests read the screens' text too.
    publicResClass = true
    packageOfResClass = "com.dalmia.anicca.shared.resources"
    generateResClass = always
    // Android reads Inter as an Android font (R.font.inter); the iPhone reads the same file as a Compose resource.
    customDirectory(
        sourceSetName = "iosMain",
        directoryProvider = provider { layout.projectDirectory.dir("src/androidMain/res") },
    )
}

// Coverage is counted in app/'s gate (:app:koverVerifyLogic), which takes in this "logic" set.
kover {
    currentProject {
        createVariant("logic") {
            add("android")
        }
    }
}
