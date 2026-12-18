/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.pinyin.dict

import org.fcitx.fcitx5.android.data.dict.DictionaryBase
import java.io.File

abstract class PinyinDictionary(file: File) : DictionaryBase<TextDictionary, LibIMEDictionary>(file) {

    enum class Type(val ext: String) {
        LibIME("dict"), Sougou("scel"), Text("txt");

        companion object {
            fun fromFileName(name: String): Type? =
                when {
                    name.endsWith(".dict.disable") -> LibIME
                    name.endsWith(".dict") -> LibIME
                    name.endsWith(".scel") -> Sougou
                    name.endsWith(".txt") -> Text
                    else -> null
                }
        }
    }

    abstract val type: Type

    companion object {
        fun new(it: File): PinyinDictionary? = when (Type.fromFileName(it.name)) {
            Type.LibIME -> LibIMEDictionary(it)
            Type.Sougou -> SougouDictionary(it)
            Type.Text -> TextDictionary(it)
            null -> null
        }
    }
}
