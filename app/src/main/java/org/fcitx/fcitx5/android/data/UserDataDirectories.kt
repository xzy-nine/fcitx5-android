/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data

import org.fcitx.fcitx5.android.utils.appContext
import timber.log.Timber
import java.io.File

/** 用户数据 zip 的分区目录与复制约定，供导入路径共用。 */
object UserDataDirectories {
    val sharedPrefs = File(appContext.applicationInfo.dataDir, "shared_prefs")
    val databases = File(appContext.applicationInfo.dataDir, "databases")
    val external: File = appContext.getExternalFilesDir(null)!!
    val recentlyUsed = appContext.filesDir.resolve(RecentlyUsed.DIR_NAME)

    /** 复制一个分区；分区缺失时记录并跳过，保持部分备份可恢复。 */
    fun copy(source: File, target: File) {
        val exists = source.exists()
        val isDir = source.isDirectory
        if (exists && isDir) {
            source.copyRecursively(target, overwrite = true)
        } else {
            Timber.w("Cannot import user data: path='${source.path}', exists=$exists, isDir=$isDir")
        }
    }
}