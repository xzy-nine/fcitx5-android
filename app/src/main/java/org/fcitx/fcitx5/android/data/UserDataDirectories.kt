/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data

import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.broadcast.BroadcastBackupFilter
import org.fcitx.fcitx5.android.utils.appContext
import org.fcitx.fcitx5.android.utils.errorRuntime
import org.fcitx.fcitx5.android.utils.extract
import org.fcitx.fcitx5.android.utils.withTempDir
import java.io.InputStream
import java.util.zip.ZipInputStream
import timber.log.Timber
import java.io.File

/** 用户数据 zip 的分区目录与复制约定，供导入路径共用。 */
object UserDataDirectories {
    val sharedPrefs = File(appContext.applicationInfo.dataDir, "shared_prefs")
    val databases = File(appContext.applicationInfo.dataDir, "databases")
    val external: File = appContext.getExternalFilesDir(null)!!
    val recentlyUsed = appContext.filesDir.resolve(RecentlyUsed.DIR_NAME)

    /**
     * 解包 zip、按 [decode] 读取 metadata、按 [verifyPackage] 校验包名，再复制四个分区。
     * [beforeCopy] 在复制 shared_prefs 前执行，供兼容层迁移历史包名。
     */
    fun <T> importZip(
        src: InputStream,
        decode: (String) -> T,
        verify: (T) -> Boolean,
        beforeCopy: ((File) -> Unit)? = null,
    ): T = ZipInputStream(src).use { zipStream ->
        withTempDir { tempDir ->
            val topLevel = zipStream.extract(tempDir)
            val importRoot = if (topLevel.size == 1 && topLevel[0].isDirectory) topLevel[0] else tempDir
            val metadataFile = File(importRoot, "metadata.json")
            if (!metadataFile.exists())
                errorRuntime(R.string.exception_user_data_metadata)
            val metadata = decode(metadataFile.readText())
            if (!verify(metadata))
                errorRuntime(R.string.exception_user_data_package_name_mismatch)
            importPartitions(importRoot, beforeCopy)
            metadata
        }
    }


    /** 复制解包目录下的四个分区；广播“已配对应用”库不解入（配对密钥在本机 Keystore）。 */
    fun importPartitions(tempDir: File, beforeSharedPrefs: ((File) -> Unit)? = null) {
        beforeSharedPrefs?.invoke(tempDir)
        copy(File(tempDir, "shared_prefs"), sharedPrefs)
        val tempDatabases = File(tempDir, "databases")
        BroadcastBackupFilter.deleteBroadcastDatabaseFiles(tempDatabases)
        copy(tempDatabases, databases)
        copy(File(tempDir, "external"), external)
        copy(File(tempDir, "recently_used"), recentlyUsed)
    }

    /** 复制一个分区；分区缺失时记录并跳过，保持部分备份可恢复。 */
    private fun copy(source: File, target: File) {
        val exists = source.exists()
        val isDir = source.isDirectory
        if (exists && isDir) {
            source.copyRecursively(target, overwrite = true)
        } else {
            Timber.w("Cannot import user data: path='${source.path}', exists=$exists, isDir=$isDir")
        }
    }
}