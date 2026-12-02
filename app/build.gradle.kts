import java.time.Duration
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ktlint)
}

// version.txt (repo root) is the SINGLE source of the app version — the
// tag Obtainium compares against, the APK's own versionName, and the
// versionCode Android uses to accept an update all derive from it.
// Duplicating the number in this file is how a device ends up refusing
// its own update (a same-or-lower versionCode is silently not an update),
// so it is read here, never retyped.
val versionFile = rootProject.file("version.txt")
check(versionFile.isFile) {
    "version.txt is missing at the repo root. It holds the release version " +
        "(a MAJOR.MINOR.PATCH line, e.g. 0.2.0); restore it before building."
}
val versionNameValue = versionFile.readText().trim().removePrefix("v")
val versionParts = versionNameValue.split(".")
check(versionParts.size == 3 && versionParts.all { it.toIntOrNull() != null }) {
    "version.txt must hold a MAJOR.MINOR.PATCH version, found '$versionNameValue'."
}
val (versionMajor, versionMinor, versionPatch) = versionParts.map { it.toInt() }
check(versionPatch < 100 && versionMinor < 100 && versionMajor < 2_000_000) {
    "version.txt '$versionNameValue' overflows the versionCode layout " +
        "(major*10000 + minor*100 + patch)."
}
// Readable and monotonic per release: 0.2.0 -> 200, 0.2.7 -> 207.
val computedVersionCode = versionMajor * 10_000 + versionMinor * 100 + versionPatch

// Release signing: the key material lives OUTSIDE the repository, in
// ~/.config/webphone-android/ — a keystore committed to a repo is a
// keystore whose password is committed too. When the properties file is
// absent (CI, or a fresh checkout) the release build stays UNSIGNED
// exactly as before, so nothing that builds today starts failing.
// `scripts/release.sh --init-key` writes both files once.
val releasePropertiesFile =
    file(
        System.getenv("WEBPHONE_RELEASE_PROPERTIES")
            ?: "${System.getProperty("user.home")}/.config/webphone-android/release.properties",
    )
val releaseProperties =
    Properties().apply {
        if (releasePropertiesFile.isFile) {
            releasePropertiesFile.inputStream().use { load(it) }
        }
    }
val releaseKeystore = releaseProperties.getProperty("storeFile")?.let { file(it) }
val releaseSigningReady = releaseKeystore?.isFile == true
if (releasePropertiesFile.isFile && !releaseSigningReady) {
    error(
        "Release signing is half-configured: ${releasePropertiesFile.path} exists but its " +
            "storeFile ('${releaseProperties.getProperty("storeFile") ?: "<unset>"}') is not a " +
            "readable file. Fix the path or delete the file (an unsigned release still builds).",
    )
}

// Opt-in ABI restriction (`-Pwebphone.abi=arm64-v8a`), for a smaller
// artifact than the universal one every release ships. The default is
// NO filter: the release contract stays one universal APK, and
// scripts/abi-check.py still demands all four ABIs unless its caller
// states which ABIs it expects. A typo here would produce an APK with
// no matching natives (the app then dies at first WebRTC use), so the
// accepted set is fixed and anything else fails the configuration.
val requiredAbis = listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
val selectedAbis: List<String> =
    providers
        .gradleProperty("webphone.abi")
        .orNull
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?: emptyList()
check(selectedAbis.all { it in requiredAbis }) {
    "-Pwebphone.abi must name known ABIs from ${requiredAbis.joinToString()}, " +
        "found '$selectedAbis'."
}

// ktlint-gradle 14.x no longer ties the ruleset ENGINE to the plugin
// version: left alone it runs whatever engine the plugin was released
// with (1.5.0 for 14.2.0), so three minors of rules landed without ever
// reaching this repo. The engine is a dependency like any other and is
// pinned in the version catalog; bump it there, then run `ktlintFormat`
// and review the diff.
ktlint {
    version.set(libs.versions.ktlintEngine.get())
}

// Every compiler warning is a build failure, in main AND test sources:
// a warning that is allowed to stay is a warning everyone learns to
// skip. A justified warning is suppressed at its site, with the reason,
// where a reviewer can disagree with it.
kotlin {
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

android {
    namespace = "software.larsartmann.webphone"
    compileSdk = 37
    // build-tools 36: AGP 9's floor; its zipalign carries -P 16 — the
    // packaging step must produce 16 KB page-aligned uncompressed .so
    // files (the Android 16 constraint; verified per release in CI).
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "software.larsartmann.webphone"
        minSdk = 31
        targetSdk = 36
        versionCode = computedVersionCode
        versionName = versionNameValue
        if (selectedAbis.isNotEmpty()) {
            ndk {
                // The restricted build has no x86_64 (ChromeOS) support on
                // purpose: it exists for arm64 phones, and the universal
                // artifact — the one a Chromebook installs — is built with
                // no filter at all.
                //noinspection ChromeOsAbiSupport
                abiFilters += selectedAbis
            }
        }
    }

    // Android Lint was never part of any gate until 2026-11-25, and in
    // its first gated pass it found two real defects (an API-34-only
    // call in the ring path, an outbound call declared with the wrong
    // direction constant). A warning is a defect that has not shipped
    // yet, so warnings fail exactly like errors. A deliberate exception
    // is written here, next to its reason, never silenced elsewhere.
    lint {
        warningsAsErrors = true
        // Version drift is a REPORT, not a failure: a new upstream
        // release says nothing about whether the bump is safe, and a
        // red gate on someone else's release day blocks unrelated work
        // (Dependabot cannot carry this signal: the Forgejo-to-GitHub
        // push mirror deletes its branches). The gate prints every hint
        // of these checks as its version-lag report instead
        // (scripts/lint-lag-report.py).
        informational +=
            setOf(
                "GradleDependency",
                "AndroidGradlePluginVersion",
                "NewerVersionAvailable",
                // targetSdk stays 36 on purpose until an API 37 train has
                // run (TODO_LIST); the hint keeps that decision visible.
                "OldTargetApi",
            )
    }

    signingConfigs {
        if (releaseSigningReady) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = releaseProperties.getProperty("storePassword")
                keyAlias = releaseProperties.getProperty("keyAlias")
                keyPassword = releaseProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // The signature is what makes an Obtainium update possible at
            // all: Android refuses an APK whose signing key differs from
            // the installed one (the update would demand an uninstall,
            // losing the session cookie + settings).
            if (releaseSigningReady) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    // Android 16 (API 36): every bundled native library must be 16 KB
    // page-aligned (Play blocks unaligned apps targeting API 35+ from
    // 2027-02; sideload shows the compat dialog). stream-webrtc-android
    // ships the aligned libwebrtc since 1.3.10 — verify per release
    // with `zipalign -c -P 16` on the merged APK (decision doc,
    // docs/planning/2026-10-23_16-13 in the webphone repo).
    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // The old `kotlinOptions { jvmTarget }` block is GONE under AGP 9
    // built-in Kotlin: jvmTarget follows compileOptions.targetCompatibility
    // (17). Compiler options would move to a top-level `kotlin {}` block
    // if this project ever needs non-defaults.
    // JVM unit tests ride the host JVM: android.jar method stubs must
    // not throw, and Robolectric (T15's smoke tests) needs resources.
    testOptions {
        unitTests {
            isReturnDefaultValues = true
            isIncludeAndroidResources = true
            all { test ->
                // A silent suite is how a wedge hid for hours: every
                // test must print its outcome as it finishes.
                test.testLogging {
                    events("passed", "failed", "skipped")
                }
                // J05 wedge-proof fence: a hung suite must FAIL the
                // build, not hide. The task timeout aborts a wedged run
                // after 20 minutes; forkEvery = 1 gives every class a
                // fresh JVM so cross-class static leakage (an engine
                // scope left running, a stale dispatcher) cannot poison
                // the next class.
                test.timeout = Duration.ofMinutes(20)
                test.forkEvery = 1
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.okhttp)
    implementation(libs.coroutines)
    implementation(libs.webrtc)
    implementation(libs.firebase.messaging)
    // androidx.webkit is the opt-in switch for WebAuthn INSIDE the
    // WebView (WebViewFeature.WEB_AUTHENTICATION): without it the shell's
    // login at the passkey-only IdP can never complete (see WebSurface).
    implementation(libs.androidx.webkit)
    // androidx.browser is the sign-in handoff's transport: Chrome Custom
    // Tabs put the stack's OIDC dance in the SYSTEM browser (the only
    // place a passkey-only IdP can complete it — Pocket ID rejects the
    // WebView's app origin), while staying in the shell's task so Back
    // returns to the app. See shell/SignInHandoff.kt.
    implementation(libs.androidx.browser)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.mockwebserver)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
