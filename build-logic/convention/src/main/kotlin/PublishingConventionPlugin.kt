/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtraPropertiesExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register

/** 供 lib 模块共用的 GitHub Packages 仓库、版本与 LGPL 许可发布配置。 */
@Suppress("unused")
class PublishingConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        val extra = target.extensions.getByType(ExtraPropertiesExtension::class.java)
        val gitVersion = extra["gitVersion"] as groovy.lang.Closure<*>
        target.version = gitVersion.call()

        target.extensions.configure<PublishingExtension> {
            repositories {
                maven {
                    name = "GitHubPackages"
                    url = target.uri("https://maven.pkg.github.com/fcitx5-android/fcitx5-android")
                    credentials {
                        username = System.getenv("GITHUB_ACTOR")
                        password = System.getenv("GITHUB_TOKEN")
                    }
                }
            }
        }
    }

    companion object {
        fun configurePublication(
            target: Project,
            name: String,
            artifactId: String,
            component: String,
        ) {
            target.extensions.configure<PublishingExtension> {
                publications {
                    register<MavenPublication>(name) {
                        groupId = "org.fcitx.fcitx5.android.lib"
                        this.artifactId = artifactId
                        pom {
                            licenses {
                                license {
                                    this.name.set("LGPL-2.1")
                                    this.url.set("https://spdx.org/licenses/LGPL-2.1.html")
                                }
                            }
                        }
                        target.afterEvaluate {
                            from(components.getByName(component))
                        }
                    }
                }
            }
        }
    }
}
