/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main.settings.theme

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.os.Parcelable
import android.webkit.MimeTypeMap
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.parcelize.Parcelize
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeFilesManager
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.data.theme.ThemePreset
import org.fcitx.fcitx5.android.ui.main.CropImageActivity.CropContract
import org.fcitx.fcitx5.android.ui.main.CropImageActivity.CropOption
import org.fcitx.fcitx5.android.ui.main.CropImageActivity.CropResult
import org.fcitx.fcitx5.android.utils.DarkenColorFilter
import org.fcitx.fcitx5.android.utils.parcelable
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import java.io.File

/**
 * 自定义主题编辑页宿主：Compose 内容见 [CustomThemeEditorContent]。
 *
 * Activity 只保留背景裁剪（[CropContract]）、位图读写与结果回传；编辑完成后经 [ThemeManager.saveTheme] 落盘。
 */
class CustomThemeActivity : AppCompatActivity() {

    sealed interface BackgroundResult : Parcelable {
        @Parcelize
        data class Updated(val theme: Theme.Custom) : BackgroundResult

        @Parcelize
        data class Created(val theme: Theme.Custom) : BackgroundResult

        @Parcelize
        data class Deleted(val name: String) : BackgroundResult
    }

    class Contract : ActivityResultContract<Theme.Custom?, BackgroundResult?>() {
        override fun createIntent(context: Context, input: Theme.Custom?): Intent =
            Intent(context, CustomThemeActivity::class.java).apply {
                putExtra(ORIGIN_THEME, input)
            }

        override fun parseResult(resultCode: Int, intent: Intent?): BackgroundResult? =
            intent?.parcelable(RESULT)
    }

    private var newCreated = true
    private var theme: Theme.Custom? = null

    private var cropLauncher: ActivityResultLauncher<CropOption>? = null
    private var cropRect: Rect? = null
    private var cropRotation: Int = 0
    private var croppedBitmap: Bitmap? = null
    private var srcImageBuffer: ByteArray? = null
    private var srcImageExtension: String? = null
    private lateinit var croppedImageFile: File
    private lateinit var srcImageFile: File

    private var brightnessState = mutableStateOf(70)
    private var previewDrawableState = mutableStateOf<Drawable?>(null)
    private var previewBitmapState = mutableStateOf<Bitmap?>(null)
    private var savingState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val originTheme = intent?.parcelable<Theme.Custom>(ORIGIN_THEME)
        if (originTheme != null) {
            newCreated = false
            theme = originTheme
            originTheme.backgroundImage?.let { bg ->
                croppedImageFile = File(bg.croppedFilePath)
                srcImageFile = File(bg.srcFilePath)
                cropRect = bg.cropRect
                cropRotation = bg.cropRotation
                val bmp = BitmapFactory.decodeFile(bg.croppedFilePath)
                croppedBitmap = bmp
                previewBitmapState.value = bmp
                previewDrawableState.value = bmp?.let { BitmapDrawable(resources, it).apply {
                    colorFilter = DarkenColorFilter(100 - bg.brightness)
                } }
                brightnessState.value = bg.brightness
            }
        } else {
            val (n, c, s) = ThemeFilesManager.newCustomBackgroundImages()
            croppedImageFile = c
            srcImageFile = s
            theme = ThemePreset.TransparentDark.deriveCustomBackground(n, c.path, s.path)
        }
        enableEdgeToEdge()
        cropLauncher = registerForActivityResult(CropContract()) { result ->
            when (result) {
                CropResult.Fail -> {
                    if (newCreated) cancel()
                }
                is CropResult.Success -> {
                    if (newCreated) {
                        srcImageExtension = MimeTypeMap.getSingleton()
                            .getExtensionFromMimeType(contentResolver.getType(result.srcUri))
                        srcImageBuffer = contentResolver.openInputStream(result.srcUri)!!
                            .use { x -> x.readBytes() }
                    }
                    cropRect = result.rect
                    cropRotation = result.rotation
                    croppedBitmap = result.bitmap
                    previewBitmapState.value = result.bitmap
                    previewDrawableState.value = BitmapDrawable(resources, result.bitmap).apply {
                        colorFilter = DarkenColorFilter(100 - brightnessState.value)
                    }
                }
            }
        }
        setContent {
            val current = theme
            if (current != null) {
                var editorTheme by remember { mutableStateOf(current) }
                val controller = remember { ThemeController(ColorSchemeMode.System) }
                MiuixTheme(controller = controller) {
                    CustomThemeEditorContent(
                        theme = editorTheme,
                        previewDrawable = previewDrawableState.value,
                        previewBitmap = previewBitmapState.value,
                        newCreated = newCreated,
                        saving = savingState.value,
                        onThemeChange = { updated ->
                            editorTheme = updated
                            theme = updated
                        },
                        onBrightnessChange = { value ->
                            brightnessState.value = value
                            theme = theme?.let { t ->
                                val bg = t.backgroundImage ?: return@let t
                                t.copy(backgroundImage = bg.copy(brightness = value))
                            }
                            previewDrawableState.value = croppedBitmap?.let { bmp ->
                                BitmapDrawable(resources, bmp).apply {
                                    colorFilter = DarkenColorFilter(100 - value)
                                }
                            }
                        },
                        onDarkKeysChange = { checked ->
                            val t = theme ?: return@CustomThemeEditorContent
                            val bg = t.backgroundImage ?: return@CustomThemeEditorContent
                            val template = if (checked) ThemePreset.TransparentLight else ThemePreset.TransparentDark
                            val updated = template.deriveCustomBackground(
                                t.name,
                                bg.croppedFilePath,
                                bg.srcFilePath,
                                brightnessState.value,
                                bg.cropRect,
                                bg.cropRotation,
                            )
                            theme = updated.copy(colors = editorTheme.colors)
                            editorTheme = theme!!
                        },
                        onRecrop = {
                            val t = theme ?: return@CustomThemeEditorContent
                            if (newCreated) {
                                cropLauncher?.launch(CropOption.New(previewBitmapState.value?.width ?: 1080, previewBitmapState.value?.height ?: 600))
                            } else {
                                val bg = t.backgroundImage ?: return@CustomThemeEditorContent
                                cropLauncher?.launch(
                                    CropOption.Edit(
                                        width = previewBitmapState.value?.width ?: 1080,
                                        height = previewBitmapState.value?.height ?: 600,
                                        sourceUri = Uri.fromFile(srcImageFile),
                                        initialRect = cropRect,
                                        initialRotation = cropRotation,
                                    )
                                )
                            }
                        },
                        onCancel = { cancel() },
                        onSave = { done() },
                        onDelete = { delete() },
                    )
                }
            }
        }
    }

    private fun cancel() {
        setResult(RESULT_CANCELED, Intent().apply { putExtra(RESULT, null as BackgroundResult?) })
        finish()
    }

    private fun done() {
        val t = theme ?: return
        savingState.value = true
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                t.backgroundImage?.let { bg ->
                    val cropped = croppedBitmap
                    if (cropped != null) {
                        croppedImageFile.outputStream().use { out ->
                            cropped.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                    }
                    if (newCreated) {
                        srcImageExtension?.let { ext ->
                            srcImageFile = File("${srcImageFile.absolutePath}.$ext")
                        }
                        srcImageBuffer?.let { srcImageFile.writeBytes(it) }
                    }
                }
                var newTheme = t
                t.backgroundImage?.let { bg ->
                    newTheme = t.copy(
                        backgroundImage = bg.copy(
                            brightness = brightnessState.value,
                            cropRect = cropRect,
                            cropRotation = cropRotation,
                            srcFilePath = srcImageFile.absolutePath,
                        )
                    )
                }
                ThemeManager.saveTheme(newTheme)
                newTheme
            }
            savingState.value = false
            setResult(
                RESULT_OK,
                Intent().apply {
                    putExtra(
                        RESULT,
                        if (newCreated) BackgroundResult.Created(saved) else BackgroundResult.Updated(saved)
                    )
                },
            )
            finish()
        }
    }

    private fun delete() {
        setResult(
            RESULT_OK,
            Intent().apply { putExtra(RESULT, BackgroundResult.Deleted(theme?.name ?: "")) },
        )
        finish()
    }

    companion object {
        const val RESULT = "result"
        const val ORIGIN_THEME = "origin_theme"
    }
}
