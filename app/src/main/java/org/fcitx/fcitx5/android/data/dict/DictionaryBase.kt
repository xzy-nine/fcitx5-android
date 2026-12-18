/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.dict

import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.utils.errorArg
import java.io.File

/**
 * 词库文件公共实现：持有文件与格式扩展名，提供文本/LibIME 转换入口及公共校验。
 *
 * @param T 文本词库类型
 * @param L LibIME 词库类型
 */
abstract class DictionaryBase<T, L>(
    file: File,
    private val textExt: String = "txt",
    private val libimeExt: String = "dict",
) {
    var file: File = file
        protected set

    open val name: String
        get() = file.nameWithoutExtension

    fun toTextDictionary(): T = toTextDictionary(file.resolveSibling(name + ".$textExt"))

    fun toLibIMEDictionary(): L = toLibIMEDictionary(file.resolveSibling(name + ".$libimeExt"))

    /** 创建指向 [dest] 的文本词库实例；需要转换的格式覆盖 [toTextDictionary] 而非本方法。 */
    protected open fun newTextDictionary(dest: File): T =
        throw UnsupportedOperationException("${javaClass.simpleName} does not create text dictionaries")

    /** 文本词库默认把源文件复制到 [dest]；其他格式覆盖为转换实现。 */
    open fun toTextDictionary(dest: File): T {
        copyTextTo(dest)
        return newTextDictionary(dest)
    }

    abstract fun toLibIMEDictionary(dest: File): L

    protected fun ensureFileExists() {
        if (!file.exists())
            throw IllegalStateException("File ${file.absolutePath} does not exist")
    }

    /** 校验当前文件是已存在的文本词库。 */
    protected fun ensureTextFile() {
        ensureFileExists()
        if (file.extension != textExt)
            errorArg(R.string.exception_text_dict_filename, file.name)
    }

    /** 校验目标扩展名并删除旧目标后，把当前文本词库复制到 [dest]。 */
    protected fun copyTextTo(dest: File) {
        ensureTxt(dest)
        file.copyTo(dest)
    }

    protected fun ensureTxt(dest: File) {
        if (dest.extension != textExt)
            throw IllegalArgumentException("Dest file name must end with .$textExt")
        dest.delete()
    }

    protected fun ensureBin(dest: File) {
        if (dest.extension != libimeExt)
            throw IllegalArgumentException("Dest file name must end with .$libimeExt")
        dest.delete()
    }

    override fun toString(): String = "${javaClass.simpleName}[$name -> ${file.path}]"
}
