// Shared rules for the pure-Kotlin core modules (ADR 0002): no Android APIs allowed.
val verifyNoAndroid =
    tasks.register("verifyNoAndroid") {
        val sources = fileTree("src") { include("**/*.kt", "**/*.java") }
        inputs.files(sources)
        doLast {
            val offenders =
                sources.files.flatMap { file ->
                    file.readLines().withIndex()
                        .filter { (_, line) -> Regex("""^\s*import\s+(android|androidx)\.""").containsMatchIn(line) }
                        .map { (i, line) -> "${file.relativeTo(projectDir)}:${i + 1}: ${line.trim()}" }
                }
            check(offenders.isEmpty()) {
                "Android imports are not allowed in ${project.path}:\n" + offenders.joinToString("\n")
            }
        }
    }
tasks.named("check") { dependsOn(verifyNoAndroid) }
