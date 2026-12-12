import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "th.family.slipledger.designsystem"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig { minSdk = 31 }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(platform(libs.compose.bom))
    api(libs.compose.material3)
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
