plugins {
    id("org.fcitx.fcitx5.android.lib-convention")
    `maven-publish`
    alias(libs.plugins.gitVersion)
    id("org.fcitx.fcitx5.android.publishing-convention")
}

android {
    namespace = "org.fcitx.fcitx5.android.lib.plugin_base"

    publishing {
        // :lib:plugin_base contains different AndroidManifest.xml for debug and release variant
        multipleVariants { allVariants() }
    }
}

dependencies {
    api(project(":lib:common"))
    implementation(libs.aboutlibraries.core)
}

PublishingConventionPlugin.configurePublication(project, "default", "plugin_base", "default")
