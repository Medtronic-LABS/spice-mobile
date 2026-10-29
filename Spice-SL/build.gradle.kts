import org.jlleitschuh.gradle.ktlint.KtlintExtension
import org.jlleitschuh.gradle.ktlint.reporter.ReporterType

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    // AGP 9.2.1 required for API 37; AGP 8.13 cannot officially compile/target SDK 37.
    id("com.android.application") version "9.2.1" apply false
    id("com.android.library") version "9.2.1" apply false
    // kotlin-android removed: AGP 9 built-in Kotlin — re-adding it fails configure.
    // Compose + Parcelize still need explicit plugins (Kotlin 2.4.10).
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.10" apply false
    id("org.jetbrains.kotlin.plugin.parcelize") version "2.4.10" apply false
    // Type-safe Navigation Compose routes (@Serializable destinations).
    id("org.jetbrains.kotlin.plugin.serialization") version "2.4.10" apply false
    // Hilt 2.60.1 required for AGP 9; ≤2.58 fails with "Android BaseExtension not found".
    id("com.google.dagger.hilt.android") version "2.60.1" apply false
    id("com.google.gms.google-services") version "4.4.2" apply false
    id("com.google.firebase.crashlytics") version "3.0.2" apply false
    // KSP 2.3.11 required for Kotlin 2.4 / AGP 9; old 2.0.21-1.0.x KSP will not work.
    id("com.google.devtools.ksp") version "2.3.11" apply false
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0"
}

ktlint {
    version = "1.8.0"
    android = true
    ignoreFailures = false

    reporters {
        reporter(ReporterType.PLAIN)
        reporter(ReporterType.HTML)
    }
}

subprojects {
    pluginManager.withPlugin("org.jlleitschuh.gradle.ktlint") {
        extensions.configure<KtlintExtension> {
            version = "1.8.0"
            android = true
            ignoreFailures = false
            reporters {
                reporter(ReporterType.PLAIN)
                reporter(ReporterType.HTML)
            }
        }
    }
}

// 1. Find the Git Root dynamically
val gitRootPath = providers
    .exec {
        workingDir(rootDir)
        commandLine("git", "rev-parse", "--show-toplevel")
        isIgnoreExitValue = true
    }.standardOutput.asText
    .map { it.trim() }

// Define the task at the root level
tasks.register<Copy>("installGitHooks") {
    description = "Copies git hooks from /scripts to .git/hooks"
    group = "git hooks"

    from(layout.projectDirectory.dir("scripts/pre-commit"))
    into(gitRootPath.map { if (it.isNotBlank()) file("$it/.git/hooks") else file("${rootDir.parentFile}/.git/hooks") })

    // Modern way to set executable permissions (rwxr-xr-x)
    eachFile {
        permissions {
            unix(0b111101101) // 755
        }
    }

    outputs.upToDateWhen { false }
}

project(":app") {
    afterEvaluate {
        tasks.named("preBuild") {
            dependsOn(rootProject.tasks.named("installGitHooks"))
        }
    }
}
