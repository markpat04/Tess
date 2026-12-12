plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }

dependencies {
    api(project(":core:model"))
    testImplementation(libs.orgjson)
    testImplementation(libs.junit)
}

tasks.test { systemProperty("file.encoding", "UTF-8") }

apply(from = rootProject.file("gradle/core/pure-kotlin.gradle.kts"))
