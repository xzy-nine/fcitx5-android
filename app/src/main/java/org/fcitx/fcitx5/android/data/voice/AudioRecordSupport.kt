/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.voice

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import timber.log.Timber

/**
 * 创建已初始化的 [AudioRecord]；创建异常或状态未初始化时上报 [onError] 并返回 null。
 *
 * 调用方负责在成功时启动录音并在结束时释放返回的实例。
 */
internal fun createInitializedAudioRecord(
    sampleRate: Int,
    bufferBytes: Int,
    tag: String,
    onError: (String) -> Unit,
): AudioRecord? {
    val recorder = try {
        AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferBytes,
        )
    } catch (e: Exception) {
        Timber.e(e, "$tag: AudioRecord create failed")
        onError("无法初始化录音设备")
        return null
    }
    if (recorder.state != AudioRecord.STATE_INITIALIZED) {
        recorder.release()
        onError("录音设备不可用")
        return null
    }
    return recorder
}
