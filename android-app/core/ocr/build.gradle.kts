import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "th.family.slipledger.core.ocr"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig { minSdk = 31 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(project(":core:model"))
    api(libs.kotlinx.coroutines.android)
    implementation(libs.onnxruntime.android)
    implementation(libs.opencv)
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

tasks.named("preBuild") { dependsOn(verifyOcr) }
