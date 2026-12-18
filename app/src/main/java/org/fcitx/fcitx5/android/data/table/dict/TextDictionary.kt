/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.table.dict

import org.fcitx.fcitx5.android.data.table.TableManager
import java.io.File

class TextDictionary(file: File) : Dictionary(file) {
    override val type: Type = Type.Text

    init {
        ensureTextFile()
    }

    override fun newTextDictionary(dest: File): TextDictionary = TextDictionary(dest)

    override fun toLibIMEDictionary(dest: File): LibIMEDictionary {
        ensureBin(dest)
        TableManager.tableDictConv(
            file.absolutePath,
            dest.absolutePath,
            TableManager.MODE_TXT_TO_BIN
        )
        return LibIMEDictionary(dest)
    }
}
