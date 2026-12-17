/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** 插件应用模块的 app_name 资源与 jniLibs 打包排除配置。 */
@Suppress("unused")
class PluginAppResourcesConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.extensions.configure<ApplicationExtension> {
            buildFeatures {
                resValues = true
            }
            buildTypes {
                release {
                    resValue("string", "app_name", "@string/app_name_release")
                    proguardFile("proguard-rules.pro")
                }
                debug {
                    resValue("string", "app_name", "@string/app_name_debug")
                }
            }
            packaging {
                jniLibs {
                    excludes += setOf(
                        "**/libc++_shared.so",
                        "**/libFcitx5*"
                    )
                }
            }
        }
    }
}

