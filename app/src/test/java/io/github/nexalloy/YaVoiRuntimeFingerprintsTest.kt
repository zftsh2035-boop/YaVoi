package io.github.nexalloy

import io.github.nexalloy.morphe.youtube.layout.player.buttons.ExploderUIFullscreenButtonFingerprint
import io.github.nexalloy.morphe.youtube.video.information.PlayerInitFingerprint
import io.github.nexalloy.morphe.youtube.video.information.VideoLengthFingerprint
import io.github.nexalloy.morphe.youtube.video.information.getVideoTime
import io.github.nexalloy.morphe.youtube.video.information.timeMethod
import io.github.nexalloy.morphe.youtube.video.information.videoLengthField
import io.github.nexalloy.morphe.youtube.video.information.videoLengthHolderField
import io.github.nexalloy.morphe.youtube.video.videoid.PlayerResponseModel_getVideoId
import io.github.nexalloy.morphe.youtube.video.videoid.videoIdFingerprint
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

/**
 * Resolves only the fingerprints required by the standalone YaVoi runtime.
 *
 * Run with:
 * ./gradlew :app:testDebugUnitTest --tests io.github.nexalloy.YaVoiRuntimeFingerprintsTest \
 *   -Dyavoi.youtubeApk=/path/to/com.google.android.youtube.apk
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class YaVoiRuntimeFingerprintsTest {
    private lateinit var context: ApkContext

    @BeforeAll
    fun loadApk() {
        val apkPath = System.getProperty("yavoi.youtubeApk")
            ?: System.getenv("YAVOI_YOUTUBE_APK")
            ?: error("Set -Dyavoi.youtubeApk or YAVOI_YOUTUBE_APK to a stock YouTube APK")
        context = ApkContext(apkPath)
    }

    @BeforeEach
    fun installResourceResolver() = context.setupCurrentThread()

    @Test
    fun `resolves current video id`() = with(context.dexkit) {
        videoIdFingerprint()
        PlayerResponseModel_getVideoId()
    }

    @Test
    fun `resolves player overlay button anchor`() = with(context.dexkit) {
        ExploderUIFullscreenButtonFingerprint.run()
    }

    @Test
    fun `resolves player clock and duration`() = with(context.dexkit) {
        PlayerInitFingerprint.run()
        getVideoTime()
        VideoLengthFingerprint.run()
        videoLengthField()
        videoLengthHolderField()
        timeMethod()
    }
}
