/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.testutil

/** protobuf 编码 helper：供测试拼装 ONNX metadata_props 字节。 */
object OnnxTestProto {

    /** 手工拼一个 protobuf 字段：tag = (field << 3) | wire。 */
    fun tag(field: Int, wire: Int) = varint(((field shl 3) or wire).toLong())

    fun varint(value: Long): ByteArray {
        var v = value
        val out = ArrayList<Byte>()
        while (true) {
            val b = (v and 0x7F).toInt()
            v = v ushr 7
            if (v == 0L) {
                out.add(b.toByte())
                break
            }
            out.add((b or 0x80).toByte())
        }
        return out.toByteArray()
    }

    fun lenDelimited(field: Int, payload: ByteArray) =
        tag(field, 2) + varint(payload.size.toLong()) + payload

    fun entry(key: String, value: String) =
        lenDelimited(1, key.toByteArray()) + lenDelimited(2, value.toByteArray())
}
