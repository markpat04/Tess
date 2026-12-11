import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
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
            isMinifyEnabled = false
            isDebuggable = false
        }
    }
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
    packaging {
        resources.excludes += setOf("META-INF/DEPENDENCIES", "META-INF/AL2.0", "META-INF/LGPL2.1")
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.activity:activity-compose:1.12.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation("androidx.exifinterface:exifinterface:1.4.1")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.23.2")
    implementation("org.opencv:opencv:4.12.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.12.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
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
