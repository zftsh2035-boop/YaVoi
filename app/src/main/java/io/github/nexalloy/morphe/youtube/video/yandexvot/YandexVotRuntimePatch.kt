/*
 * Standalone runtime adapter for YaVoT v1.1.4.
 *
 * Copyright (C) 2026 YT VoT contributors.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.nexalloy.morphe.youtube.video.yandexvot

import android.media.AudioTrack
import app.morphe.extension.shared.Logger
import app.morphe.extension.shared.Utils
import app.morphe.extension.youtube.patches.VideoInformation
import app.morphe.extension.youtube.patches.yandexvot.YandexVoiceOverTranslationPatch
import app.morphe.extension.youtube.patches.yandexvot.YandexVotOriginalVolumePatch
import app.morphe.extension.youtube.settings.YandexVotSettings
import app.morphe.extension.youtube.shared.VideoState
import app.morphe.extension.youtube.videoplayer.YandexVotButton
import io.github.nexalloy.hookMethod
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.youtube.layout.player.buttons.addPlayerBottomButton
import io.github.nexalloy.morphe.youtube.layout.player.buttons.playerOverlayButtonsHook
import io.github.nexalloy.morphe.youtube.shared.SpeedLimiterFingerprint
import io.github.nexalloy.morphe.youtube.video.information.PlayerInitFingerprint
import io.github.nexalloy.morphe.youtube.video.information.VideoLengthFingerprint
import io.github.nexalloy.morphe.youtube.video.information.getVideoTime
import io.github.nexalloy.morphe.youtube.video.information.timeMethod
import io.github.nexalloy.morphe.youtube.video.information.videoLengthField
import io.github.nexalloy.morphe.youtube.video.information.videoLengthHolderField
import io.github.nexalloy.morphe.youtube.video.videoid.VideoId
import io.github.nexalloy.morphe.youtube.video.videoid.videoIdHooks
import io.github.nexalloy.patch
import java.lang.ref.WeakReference
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicReference

private val audioTrackSetVolumeCaller = findMethodDirect {
    findMethod {
        matcher {
            returnType = "void"
            paramTypes()
            addInvoke {
                descriptor = "Landroid/media/AudioTrack;->setVolume(F)I"
            }
        }
    }.single()
}

private class TimeOnlyPlaybackController(
    player: Any,
    private val getTimeMethod: Method,
) : VideoInformation.PlaybackController {
    private val playerRef = WeakReference(player)

    override fun patch_getVideoTime(): Long {
        val player = playerRef.get() ?: return -1L
        return runCatching { getTimeMethod.invoke(player) as Long }.getOrDefault(-1L)
    }

    override fun patch_seekTo(videoTime: Long): Boolean = false

    override fun patch_seekToRelative(videoTimeOffset: Long) = Unit
}

private val currentVideoId = AtomicReference("")
private val lastDeliveredVideo = AtomicReference("")

private fun deliverVideo(videoId: String, allowZeroLength: Boolean) {
    Utils.runOnMainThread {
        if (videoId.isBlank() || currentVideoId.get() != videoId) return@runOnMainThread

        val videoLength = VideoInformation.getVideoLength()
        if (!allowZeroLength && videoLength <= 0L) return@runOnMainThread

        val deliveryKey = "$videoId:$videoLength"
        if (lastDeliveredVideo.getAndSet(deliveryKey) == deliveryKey) return@runOnMainThread

        YandexVoiceOverTranslationPatch.onVideoIdChanged(videoId)
    }
}

private fun onVideoIdChanged(videoId: String) {
    if (videoId.isBlank()) return

    currentVideoId.set(videoId)
    lastDeliveredVideo.set("")
    Utils.runOnMainThread {
        VideoInformation.setVideoId(videoId)
        YandexVoiceOverTranslationPatch.onNewVideoStarted()
    }

    // Video length and ID are produced by different YouTube callbacks. Try immediately when
    // length is already known, then retry; the last attempt intentionally allows a zero length
    // so live streams are reported as unsupported instead of leaving stale state behind.
    deliverVideo(videoId, allowZeroLength = false)
    Utils.runOnMainThreadDelayed({ deliverVideo(videoId, allowZeroLength = false) }, 400L)
    Utils.runOnMainThreadDelayed({ deliverVideo(videoId, allowZeroLength = false) }, 1_200L)
    Utils.runOnMainThreadDelayed({ deliverVideo(videoId, allowZeroLength = true) }, 2_500L)
}

private fun stackContains(member: Method): Boolean {
    val className = member.declaringClass.name
    val methodName = member.name
    return Thread.currentThread().stackTrace.any {
        it.className == className && it.methodName == methodName
    }
}

val YandexVotRuntime = patch(
    name = "Yandex voice-over translation",
    description = "Adds Yandex voice-over translation to the stock YouTube player.",
) {
    dependsOn(
        VideoId,
        playerOverlayButtonsHook,
    )

    // Force initialization after the YouTube context and module resources are ready.
    YandexVotSettings.YANDEX_VOT_ENABLED.get()
    addPlayerBottomButton(YandexVotButton::initializeButton)
    videoIdHooks.add(::onVideoIdChanged)

    PlayerInitFingerprint.hookMethod {
        val getTime = ::getVideoTime.method
        after { param ->
            VideoInformation.initialize(TimeOnlyPlaybackController(param.thisObject, getTime))
            VideoState.setFromString("NEW")
        }
    }

    VideoLengthFingerprint.hookMethod {
        val lengthField = ::videoLengthField.field
        val holderField = ::videoLengthHolderField.field

        after { param ->
            val length = param.thisObject
                .let(holderField::get)
                .let(lengthField::getLong)
            VideoInformation.setVideoLength(length)
            currentVideoId.get().takeIf(String::isNotBlank)?.let {
                deliverVideo(it, allowZeroLength = false)
            }
        }
    }

    ::timeMethod.hookMethod {
        before { param ->
            val videoTime = param.args[0] as Long
            // YaVoT already detects a pause when these callbacks stop. Marking PLAYING here is
            // enough for immediate start/resume without another version-sensitive state hook.
            VideoState.setFromString("PLAYING")
            YandexVoiceOverTranslationPatch.setVideoTime(videoTime)
        }
    }

    // Playback speed is optional. Translation remains usable at 1x if this fingerprint changes.
    runCatching {
        SpeedLimiterFingerprint.hookMethod {
            before { param ->
                (param.args.firstOrNull() as? Float)?.let(VideoInformation::videoSpeedChanged)
            }
        }
    }.onFailure {
        Logger.printException({ "YT VoT could not observe playback speed" }, it)
    }

    // Hook AudioTrack only when it was called from YouTube's resolved audio-volume wrapper.
    // This avoids lowering the volume of YaVoT's own MediaPlayer audio track.
    runCatching {
        val volumeCaller = ::audioTrackSetVolumeCaller.method
        AudioTrack::class.java.getMethod(
            "setVolume",
            Float::class.javaPrimitiveType,
        ).hookMethod {
            before { param ->
                if (!stackContains(volumeCaller)) return@before
                val audioTrack = param.thisObject as AudioTrack
                val requestedVolume = param.args[0] as Float
                param.args[0] = YandexVotOriginalVolumePatch.applyVolumeMultiplier(
                    audioTrack,
                    requestedVolume,
                )
            }
        }
    }.onFailure {
        Logger.printException({ "YT VoT could not hook original audio volume" }, it)
    }
}
