/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.data.voice

import org.fcitx.fcitx5.android.testutil.OnnxTestProto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class OnnxMetadataTest {

    @Test
    fun `reads metadata props and skips unknown fields`() {
        // 字段 1（ir_version, varint）+ 字段 8（graph，应被整体跳过）+ 字段 14（metadata_props）
        val bytes = OnnxTestProto.tag(1, 0) + OnnxTestProto.varint(7L) +
                OnnxTestProto.lenDelimited(8, ByteArray(5000) { 0x42 }) +
                OnnxTestProto.lenDelimited(14, OnnxTestProto.entry("decode_chunk_len", "32")) +
                OnnxTestProto.lenDelimited(14, OnnxTestProto.entry("model_type", "zipformer2"))
        val meta = OnnxMetadata.read(ByteArrayInputStream(bytes))
        assertEquals("32", meta["decode_chunk_len"])
        assertEquals("zipformer2", meta["model_type"])
    }

    @Test
    fun `skips fixed width fields`() {
        val bytes = OnnxTestProto.tag(3, 5) + ByteArray(4) +           // fixed32
                OnnxTestProto.tag(4, 1) + ByteArray(8) +               // fixed64
                OnnxTestProto.lenDelimited(14, OnnxTestProto.entry("n_mels", "80"))
        val meta = OnnxMetadata.read(ByteArrayInputStream(bytes))
        assertEquals("80", meta["n_mels"])
    }

    @Test
    fun `empty and garbage input yield empty map`() {
        assertTrue(OnnxMetadata.read(ByteArrayInputStream(ByteArray(0))).isEmpty())
        // 截断的长度前缀不应抛异常
        val truncated = OnnxTestProto.tag(14, 2) + OnnxTestProto.varint(999L) + byteArrayOf(1, 2, 3)
        assertTrue(OnnxMetadata.read(ByteArrayInputStream(truncated)).isEmpty())
    }

    @Test
    fun `entry without key is ignored`() {
        val bytes = OnnxTestProto.lenDelimited(14, OnnxTestProto.lenDelimited(2, "orphan".toByteArray()))
        assertTrue(OnnxMetadata.read(ByteArrayInputStream(bytes)).isEmpty())
    }

    @Test
    fun `unicode values survive`() {
        val bytes = OnnxTestProto.lenDelimited(14, OnnxTestProto.entry("comment", "流式 zipformer2"))
        assertEquals("流式 zipformer2", OnnxMetadata.read(ByteArrayInputStream(bytes))["comment"])
    }

    @Test
    fun `null-ish lookups behave`() {
        val meta = OnnxMetadata.read(ByteArrayInputStream(OnnxTestProto.lenDelimited(14, OnnxTestProto.entry("a", ""))))
        assertEquals("", meta["a"])
        assertNull(meta["missing"])
    }
}
