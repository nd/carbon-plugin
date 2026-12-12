dependencies {
    intellijPlatform {
        bundledModule("intellij.rd.client")
        bundledModule("intellij.rd.ide.model.generated")
        bundledModule("intellij.libraries.rd.core")
        bundledModule("intellij.libraries.rd.framework")
    }

    implementation(project(":shared"))
}
