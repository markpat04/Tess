import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "th.family.slipledger"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "th.family.slipledger"
        minSdk = 31
        targetSdk = 37
        versionCode = 12
        versionName = "1.1.0"
        testInstrumentationRunner = if (providers.gradleProperty("tessMotionEvidence").orNull == "true")
            "th.family.slipledger.MotionEvidenceInstrumentation" else "androidx.test.runner.AndroidJUnitRunner"
    }
    val signingPath = System.getenv("FAMILY_SLIP_SIGNING_FILE")
    if (signingPath != null) {
        val signing = groovy.json.JsonSlurper().parse(file(signingPath)) as Map<*, *>
        signingConfigs.create("localRelease") {
            storeFile = file(signing["storeFile"] as String)
            storePassword = signing["storePassword"] as String
            keyAlias = signing["keyAlias"] as String
            keyPassword = signing["keyPassword"] as String
        }
    }
    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.findByName("localRelease")
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Same R8 full-mode shrinking as release, debug-signed so CI can run the
        // instrumentation suite against the minified app (-PtessTestMinified=true).
        create("minified") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            proguardFiles("proguard-test-keep.pro")
            testProguardFiles("proguard-androidtest.pro")
        }
    }
    if (providers.gradleProperty("tessTestMinified").orNull == "true") testBuildType = "minified"
    buildFeatures { compose = true }
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "x86_64")
            isUniversalApk = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                it.systemProperty("user.timezone", "UTC")
                it.systemProperty("file.encoding", "UTF-8")
                it.maxHeapSize = "3g"
            }
        }
    }
    packaging {
        resources.excludes += setOf("META-INF/DEPENDENCIES", "META-INF/AL2.0", "META-INF/LGPL2.1")
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.work.runtime.ktx)
    implementation(libs.exifinterface)
    implementation(libs.onnxruntime.android)
    implementation(libs.opencv)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    debugImplementation(platform(libs.compose.bom))
    debugImplementation(libs.compose.ui.test.manifest)
    "minifiedImplementation"(platform(libs.compose.bom))
    "minifiedImplementation"(libs.compose.ui.test.manifest)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

val verifyOcr =
    tasks.register("verifyOcr") {
        doLast {
            val lock =
                groovy.json.JsonSlurper().parse(rootProject.file("model-lock.json")) as Map<*, *>
            (lock["files"] as Map<*, *>).forEach { (name, expected) ->
                val bytes = file("src/main/assets/ocr/$name").readBytes()
                val actual =
                    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
                        "%02x".format(it)
                    }
                check(actual == expected) { "OCR asset checksum mismatch: $name" }
            }
        }
    }

tasks.named("preBuild") {
    dependsOn(verifyOcr)
}

val verifyFonts = tasks.register("verifyFonts") {
    doLast {
        val lock = groovy.json.JsonSlurper().parse(rootProject.file("font-lock.json")) as Map<*, *>
        (lock["files"] as Map<*, *>).forEach { (name, expected) ->
            val actual = MessageDigest.getInstance("SHA-256")
                .digest(file("src/main/res/font/$name").readBytes())
                .joinToString("") { "%02x".format(it) }
            check(actual == expected) { "Reference font checksum mismatch: $name" }
        }
    }
}
tasks.named("preBuild") { dependsOn(verifyFonts) }
