/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.sync.webdav

import org.fcitx.fcitx5.android.sync.webdav.DictMerger.Strategy
import org.fcitx.fcitx5.android.testutil.TestFixtures
import org.fcitx.fcitx5.android.testutil.TestFixtures.PinyinFiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DictMergerTest {

    private fun assertUnchangedLocal(f: PinyinFiles) =
        assertEquals("失败时绝不能改动本地词库", "local 2\n", f.local.readText())

    // ---- strategyFor：只有有可靠文本格式的词库才叠加 ----

    @Test
    fun strategyMergesOnlyTextRepresentableDicts() {
        assertEquals(Strategy.MERGE_PINYIN, DictMerger.strategyFor("pinyin/user.dict"))
        assertEquals(
            Strategy.MERGE_PINYIN,
            DictMerger.strategyFor("pinyin/dictionaries/my.dict")
        )
        assertEquals(Strategy.MERGE_TEXT, DictMerger.strategyFor("pinyin/customphrase"))
        assertEquals(
            Strategy.MERGE_TEXT,
            DictMerger.strategyFor("data/quickphrase.d/email.mb")
        )
    }

    @Test
    fun strategyOverwritesNonMergeableFiles() {
        // 只有二进制格式，无法并集
        assertEquals(Strategy.OVERWRITE, DictMerger.strategyFor("pinyin/user.history"))
        // 分段结构 + 命中计数不可比
        assertEquals(Strategy.OVERWRITE, DictMerger.strategyFor("table/wubi.main.dict"))
        assertEquals(Strategy.OVERWRITE, DictMerger.strategyFor("table/wubi.user.dict"))
        // 定义文件必须整体替换
        assertEquals(Strategy.OVERWRITE, DictMerger.strategyFor("inputmethod/wubi.conf"))
        // 未知路径保守覆盖
        assertEquals(Strategy.OVERWRITE, DictMerger.strategyFor("something/else.bin"))
    }

    // ---- mergeLines：并集语义 ----

    @Test
    fun mergeLinesIsUnionKeepingBothSides() {
        val merged = DictMerger.mergeLines(
            remote = listOf("a 1", "b 2"),
            local = listOf("c 3")
        )
        assertEquals(listOf("a 1", "b 2", "c 3"), merged)
    }

    @Test
    fun mergeLinesDeduplicatesIdenticalLines() {
        val merged = DictMerger.mergeLines(
            remote = listOf("a 1", "shared 9"),
            local = listOf("shared 9", "b 2")
        )
        assertEquals(listOf("a 1", "shared 9", "b 2"), merged)
    }

    @Test
    fun mergeLinesKeepsLocalLastSoLocalWinsOnKeyConflict() {
        // 同一拼音不同成本：本地在后 → 本地值覆盖远端
        val merged = DictMerger.mergeLines(
            remote = listOf("词 pin 1.0"),
            local = listOf("词 pin 2.0")
        )
        assertEquals(listOf("词 pin 1.0", "词 pin 2.0"), merged)
        assertEquals("本地值必须在最后（后者覆盖前者）", "词 pin 2.0", merged.last())
    }

    @Test
    fun mergeLinesIgnoresBlankLines() {
        val merged = DictMerger.mergeLines(
            remote = listOf("", "a 1", "   "),
            local = listOf("", "b 2")
        )
        assertEquals(listOf("a 1", "b 2"), merged)
    }

    @Test
    fun mergeLinesWithEmptySideYieldsOtherSide() {
        assertEquals(listOf("a 1"), DictMerger.mergeLines(emptyList(), listOf("a 1")))
        assertEquals(listOf("a 1"), DictMerger.mergeLines(listOf("a 1"), emptyList()))
        assertTrue(DictMerger.mergeLines(emptyList(), emptyList()).isEmpty())
    }

    // ---- merge：文本类实际落盘 ----

    @Test
    fun mergeTextWritesUnionToLocalFile() {
        val root = TestFixtures.tempDir()
        try {
            val work = TestFixtures.workDir(root)
            val remote = File(root, "remote").apply { writeText("a 1\nb 2\n") }
            val local = File(root, "local").apply { writeText("c 3\n") }

            assertTrue(
                DictMerger.merge(remote, local, Strategy.MERGE_TEXT, work)
            )
            val lines = local.readLines().filter { it.isNotBlank() }
            assertEquals(listOf("a 1", "b 2", "c 3"), lines)
        } finally {
            TestFixtures.cleanup(root)
        }
    }

    @Test
    fun mergeTextPreservesLocalOnlyEntries() {
        val root = TestFixtures.tempDir()
        try {
            val work = TestFixtures.workDir(root)
            val remote = File(root, "remote").apply { writeText("remote_only 1\n") }
            val local = File(root, "local").apply { writeText("local_only 2\n") }

            DictMerger.merge(remote, local, Strategy.MERGE_TEXT, work)

            val text = local.readText()
            assertTrue("远端独有条目必须保留", text.contains("remote_only 1"))
            assertTrue("本地独有条目必须保留（不能丢本地数据）", text.contains("local_only 2"))
        } finally {
            TestFixtures.cleanup(root)
        }
    }

    @Test
    fun overwriteStrategyIsRejectedByMerge() {
        val root = TestFixtures.tempDir()
        try {
            val work = TestFixtures.workDir(root)
            val remote = File(root, "remote").apply { writeText("remote\n") }
            val local = File(root, "local").apply { writeText("local\n") }

            // OVERWRITE 不走叠加路径：返回 false 让调用方走原覆盖逻辑
            assertFalse(DictMerger.merge(remote, local, Strategy.OVERWRITE, work))
            assertEquals("local\n", local.readText())
        } finally {
            TestFixtures.cleanup(root)
        }
    }

    // ---- merge：拼音二进制走转换器 ----

    @Test
    fun mergePinyinUsesConverterAndKeepsBothSides() {
        val f = TestFixtures.pinyinFiles()
        try {
            val calls = mutableListOf<String>()
            val converter = object : DictMerger.PinyinTextConverter {
                override fun toText(binary: File, text: File) {
                    calls += "toText:${binary.name}"
                    text.writeText(binary.readText())
                }

                override fun toBinary(text: File, binary: File) {
                    calls += "toBinary:${text.name}"
                    binary.writeText(text.readText())
                }
            }

            assertTrue(
                DictMerger.merge(f.remote, f.local, Strategy.MERGE_PINYIN, f.work, converter)
            )
            assertTrue("必须先把远端转文本", calls.any { it == "toText:remote.dict" })
            assertTrue("必须先把本地转文本", calls.any { it == "toText:local.dict" })
            assertTrue("必须把并集转回二进制", calls.any { it.startsWith("toBinary:") })
            val out = f.local.readText()
            assertTrue("远端条目必须保留", out.contains("remote 1"))
            assertTrue("本地条目必须保留", out.contains("local 2"))
        } finally {
            TestFixtures.cleanup(f.root)
        }
    }

    @Test
    fun mergePinyinFailsWithoutTouchingLocalWhenConversionFails() {
        val f = TestFixtures.pinyinFiles()
        try {
            val converter = object : DictMerger.PinyinTextConverter {
                override fun toText(binary: File, text: File) = Unit // 不产出文件，模拟转换失败
                override fun toBinary(text: File, binary: File) = Unit
            }

            assertFalse(
                "转换失败必须返回 false，交由调用方回滚/重试",
                TestFixtures.mergePinyin(f, converter)
            )
            assertUnchangedLocal(f)
        } finally {
            TestFixtures.cleanup(f.root)
        }
    }

    @Test
    fun mergePinyinFailsWhenBinaryConversionProducesNothing() {
        val f = TestFixtures.pinyinFiles()
        try {
            val converter = object : DictMerger.PinyinTextConverter {
                override fun toText(binary: File, text: File) {
                    text.writeText(binary.readText())
                }

                override fun toBinary(text: File, binary: File) = Unit // 不产出二进制
            }

            assertFalse(TestFixtures.mergePinyin(f, converter))
            assertUnchangedLocal(f)
        } finally {
            TestFixtures.cleanup(f.root)
        }
    }

    @Test
    fun mergeLeavesNoTemporaryFilesBehindOnSuccess() {
        val root = TestFixtures.tempDir()
        try {
            val work = TestFixtures.workDir(root)
            val remote = File(root, "remote").apply { writeText("a 1\n") }
            val local = File(root, "local").apply { writeText("b 2\n") }

            DictMerger.merge(remote, local, Strategy.MERGE_TEXT, work)

            assertTrue(
                "叠加过程不应在 workDir 留下临时文件",
                work.listFiles().orEmpty().none { it.name.startsWith("merge_") }
            )
        } finally {
            TestFixtures.cleanup(root)
        }
    }

    // ---- 引擎自持词库：不能在运行时就地叠加 ----

    @Test
    fun onlyUserDictIsEngineOwned() {
        // user.dict 由引擎读入内存并在保存时整体覆写磁盘，运行时叠加会被抹掉
        assertTrue(DictMerger.isEngineOwned("pinyin/user.dict"))
        // 其余可叠加词库不归引擎所有，可就地叠加
        assertFalse(DictMerger.isEngineOwned("pinyin/dictionaries/my.dict"))
        assertFalse(DictMerger.isEngineOwned("pinyin/customphrase"))
        assertFalse(DictMerger.isEngineOwned("data/quickphrase.d/email.mb"))
        assertFalse(DictMerger.isEngineOwned("table/wubi.main.dict"))
    }

    @Test
    fun pendingFileNameIsSingleSegment() {
        val name = DictMerger.pendingFileNameFor("pinyin/user.dict")
        assertFalse("暂存副本名不能含路径分隔符", name.contains('/'))
        assertEquals("pinyin_user.dict", name)
    }

    // ---- applyPending：引擎停机后的延后叠加 ----

    @Test
    fun applyPendingMergesAndDeletesStagedCopy() {
        val f = TestFixtures.pendingFiles()
        try {
            val done = TestFixtures.applyPending(f, TestFixtures.textConverter)

            assertEquals(setOf(f.rel), done)
            val out = f.local!!.readText()
            assertTrue("远端条目必须并入", out.contains("remote 1"))
            assertTrue("本地条目必须保留", out.contains("local 2"))
            assertFalse("处理成功后应删除暂存副本", f.staged.exists())
        } finally {
            TestFixtures.cleanup(f.root)
        }
    }

    @Test
    fun applyPendingKeepsStagedCopyWhenMergeFails() {
        val f = TestFixtures.pendingFiles()
        try {
            val failing = object : DictMerger.PinyinTextConverter {
                override fun toText(binary: File, text: File) = Unit
                override fun toBinary(text: File, binary: File) = Unit
            }

            val done = TestFixtures.applyPending(f, failing)

            assertTrue("失败时不应报告成功", done.isEmpty())
            assertEquals("失败时绝不能改动本地词库", "local 2\n", f.local!!.readText())
            assertTrue("失败时应保留暂存副本以便重试", f.staged.exists())
        } finally {
            TestFixtures.cleanup(f.root)
        }
    }

    @Test
    fun applyPendingAdoptsCloudCopyWhenLocalMissing() {
        val f = TestFixtures.pendingFiles(withLocal = false)
        try {
            val done = TestFixtures.applyPending(f, TestFixtures.textConverter)

            assertEquals(setOf(f.rel), done)
            assertEquals(
                "本地缺失时应直接采用云端副本",
                "remote 1\n",
                File(f.dataRoot, f.rel).readText()
            )
        } finally {
            TestFixtures.cleanup(f.root)
        }
    }

}
