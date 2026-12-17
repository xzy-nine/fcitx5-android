/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.testutil

import org.fcitx.fcitx5.android.sync.webdav.DictMerger
import java.io.File

/** 测试用临时目录与工作子目录的共享构造。 */
object TestFixtures {

    /** 创建独立的临时目录，调用方负责用 [cleanup] 删除。 */
    fun tempDir(prefix: String = "merge", suffix: String = "test"): File =
        File.createTempFile(prefix, suffix).apply {
            delete()
            mkdirs()
        }

    /** 删除临时目录及其内容。 */
    fun cleanup(root: File) {
        root.deleteRecursively()
    }

    /** 在给定目录下创建工作子目录。 */
    fun workDir(root: File, name: String = "work"): File =
        File(root, name).apply { mkdirs() }

    /** 在给定目录下创建 data 子目录。 */
    fun dataDir(root: File, name: String = "data"): File =
        File(root, name).apply { mkdirs() }

    /** 在给定目录下创建 staging 子目录。 */
    fun stagingDir(root: File, name: String = "stage"): File =
        File(root, name).apply { mkdirs() }

    /** 拼音二进制叠加测试的文件布局。 */
    data class PinyinFiles(
        val root: File,
        val work: File,
        val remote: File,
        val local: File,
    )

    /** 构造拼音二进制叠加测试的文件。 */
    fun pinyinFiles(): PinyinFiles {
        val root = tempDir()
        return PinyinFiles(
            root = root,
            work = workDir(root),
            remote = File(root, "remote.dict").apply { writeText("remote 1\n") },
            local = File(root, "local.dict").apply { writeText("local 2\n") },
        )
    }

    /** applyPending 测试的文件布局。 */
    data class PendingFiles(
        val root: File,
        val dataRoot: File,
        val staging: File,
        val work: File,
        val rel: String,
        val local: File?,
        val staged: File,
    )

    /** 构造 applyPending 测试的文件；withLocal=false 时不创建本地词库。 */
    fun pendingFiles(withLocal: Boolean = true): PendingFiles {
        val root = tempDir()
        val dataRoot = dataDir(root)
        val staging = stagingDir(root)
        val work = workDir(root)
        val rel = "pinyin/user.dict"
        val local = if (withLocal) File(dataRoot, rel).apply {
            parentFile?.mkdirs()
            writeText("local 2\n")
        } else null
        val staged = File(staging, "pinyin_user.dict").apply { writeText("remote 1\n") }
        return PendingFiles(root, dataRoot, staging, work, rel, local, staged)
    }

    /** 按测试布局执行一次拼音合并。 */
    fun mergePinyin(f: PinyinFiles, converter: DictMerger.PinyinTextConverter) =
        DictMerger.merge(f.remote, f.local, DictMerger.Strategy.MERGE_PINYIN, f.work, converter)

    /** 按测试布局执行一次 pending 合并。 */
    fun applyPending(f: PendingFiles, converter: DictMerger.PinyinTextConverter) =
        DictMerger.applyPending(
            pending = mapOf(f.rel to f.staged),
            dataRoot = f.dataRoot,
            stagingDir = f.staging,
            workDir = f.work,
            converter = converter
        )

    /** 文本转换器：把“二进制”当文本处理，仅验证叠加流程本身。 */
    val textConverter = object : DictMerger.PinyinTextConverter {
        override fun toText(binary: File, text: File) {
            text.writeText(binary.readText())
        }

        override fun toBinary(text: File, binary: File) {
            binary.writeText(text.readText())
        }
    }
}
