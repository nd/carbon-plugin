import org.jetbrains.changelog.Changelog
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.tasks.aware.SplitModeAware

plugins {
    application
    id("org.jetbrains.intellij.platform")
    id("org.jetbrains.kotlin.jvm")
    id("rpc") apply false
    id("org.jetbrains.kotlin.plugin.serialization") apply false
    id("org.jetbrains.changelog") version "2.2.1"
}

subprojects {
    apply(plugin = "org.jetbrains.intellij.platform.module")
    apply(plugin = "rpc")
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jetbrains.kotlin.plugin.serialization")
}

// Read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html
dependencies {
    intellijPlatform {
        intellijIdea("2026.3")

        pluginModule(implementation(project(":shared")))
        pluginModule(implementation(project(":frontend")))
        pluginModule(implementation(project(":frontend.split")))
        pluginModule(implementation(project(":backend")))

        testFramework(TestFrameworkType.Platform)
    }
}

// prepareSandbox_runIde syncs the sandbox plugins directory, deleting plugins installed in the IDE
// started by runIde (e.g. a keymap). Keep them; only our own plugin's directory is synced.
tasks.named<Sync>("prepareSandbox_runIde") {
    preserve {
        include("*/**")
        exclude("${project.name}/**")
        exclude("frontend") // created empty by the task for split mode
    }
}

changelog {
    groups.empty()
    // Versions are MAJOR.MINOR (e.g. 0.5), not full SemVer.
    headerParserRegex.set("""(\d+\.\d+(?:\.\d+)?)""".toRegex())
    // Release headers are just the version, without a date.
    //header.set(version)
}

intellijPlatform {
    splitMode = true
    pluginInstallationTarget = SplitModeAware.PluginInstallationTarget.BOTH

    pluginConfiguration {
        changeNotes = provider {
            changelog.renderItem(
                changelog.getOrNull(project.version.toString()) ?: changelog.getUnreleased(),
                Changelog.OutputType.HTML
            )
        }
    }
}
