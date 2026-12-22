plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kover)
    // Reads app/google-services.json (never committed; see scripts/google-services.sh).
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Release signing comes from CI secrets (the release job fails without them). A local
// release build has no secrets, so it is signed with the debug key.
val releaseKeystore: String? = System.getenv("RELEASE_KEYSTORE_PATH")

android {
    namespace = "com.dalmia.anicca"
    // Compose 2026.12 needs Android API 37.1 to compile against.
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 1
            }
    }

    defaultConfig {
        applicationId = "com.dalmia.anicca"
        minSdk = 26
        targetSdk = 36
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("VERSION_NAME") ?: "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // Debug build installs next to the real app and never touches its data.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            resValue("string", "app_name", "Anicca Debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            resValue("string", "app_name", "Anicca")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        resValues = true
    }

    // Lists the app's languages for the phone's per-app language setting. Default strings are English.
    androidResources {
        generateLocaleConfig = true
    }

    // The language is picked inside the app, so every install from Play needs every language, not just the phone's.
    bundle {
        language {
            enableSplit = false
        }
    }

    sourceSets {
        // Fakes of the shared rules and storage, also used by shared/'s own tests.
        getByName("test").kotlin.srcDir("../shared/src/fakes/kotlin")
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        checkDependencies = true
        // Version bumps are handled by Dependabot, not by failing every PR.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
        sarifReport = true
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

// Coverage gate: logic packages (domain + data) must stay at or above 80% line coverage.
// Most of domain and data is in shared/, so its tests and coverage are counted here too.
// UI is covered by Compose UI tests and end-to-end flows instead.
kover {
    currentProject {
        // The debug tests here plus shared/'s tests, in one gate: ./gradlew :app:koverVerifyLogic.
        createVariant("logic") {
            add("debug")
        }
    }
    reports {
        filters {
            includes {
                packages("com.dalmia.anicca.domain", "com.dalmia.anicca.data")
            }
        }
        variant("logic") {
            verify {
                rule("Logic line coverage") {
                    minBound(80)
                }
            }
        }
    }
}

dependencies {
    implementation(project(":shared"))
    kover(project(":shared"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    // The in-app language: AppCompatDelegate.setApplicationLocales, kept on Android 12 and older too.
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.datastore.preferences)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    // Dates and times that also build for iPhone, so the rules in domain can move to a shared module.
    implementation(libs.kotlinx.datetime)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    // Compose best-practice rules, enforced by Android lint.
    lintChecks(libs.compose.lint.checks)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
}
