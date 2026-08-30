package app.morphe.extension.youtube.videoplayer;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.Test;

public class YandexVotButtonModeSourceTest {
    @Test
    public void legacyModeDoesNotBlockTheCountdownButton() throws IOException {
        String source = readSource();
        String initializeButton = between(
                source,
                "public static void initializeButton(View controlsView)",
                "private static void addOverlayButton(View controlsView)"
        );

        assertFalse(initializeButton.contains("RESTORE_OLD_PLAYER_BUTTONS"));
        assertTrue(initializeButton.contains("controlsView.post(() -> addOverlayButton(controlsView))"));
        assertTrue(source.contains("new YandexCountdownButton(controlsView.getContext())"));
        assertTrue(source.contains("\"morphe_yt_yandex_vot_bold\""));
    }

    @Test
    public void plainLegacyButtonIsOnlyADelayedFallback() throws IOException {
        String source = readSource();
        String initializeLegacyButton = between(
                source,
                "public static void initializeLegacyButton(View controlsView)",
                "private static void createLegacyFallback(@Nullable View controlsView)"
        );
        String createLegacyFallback = between(
                source,
                "private static void createLegacyFallback(@Nullable View controlsView)",
                "private static boolean hasAttachedOverlayButton()"
        );

        assertTrue(initializeLegacyButton.contains("controlsView.postDelayed("));
        assertTrue(initializeLegacyButton.contains("LEGACY_FALLBACK_DELAY_MS"));
        assertFalse(initializeLegacyButton.contains("AddOnApi.createLegacyButton("));
        assertTrue(createLegacyFallback.contains("hasAttachedOverlayButton()"));
        assertTrue(createLegacyFallback.contains("AddOnApi.createLegacyButton("));
    }

    @Test
    public void recreatedControlsCannotReuseThePreviousFallback() throws IOException {
        String source = readSource();

        assertTrue(source.contains("if (previousControlsView != controlsView)"));
        assertTrue(source.contains("legacy = null;"));
        assertTrue(source.contains("controlsView != get(legacyControlsViewRef)"));
        assertTrue(source.contains("currentSource == controlsView"));
        assertTrue(source.contains("parent.removeView(currentButton)"));
        assertTrue(source.contains("button.isAttachedToWindow()"));
    }

    private static String readSource() throws IOException {
        Path current = Paths.get("").toAbsolutePath();
        while (current != null) {
            Path candidate = current.resolve(Paths.get(
                    "extensions", "youtube", "src", "main", "java", "app", "morphe",
                    "extension", "youtube", "videoplayer", "YandexVotButton.java"
            ));
            if (Files.isRegularFile(candidate)) {
                return new String(Files.readAllBytes(candidate), StandardCharsets.UTF_8);
            }
            current = current.getParent();
        }
        throw new AssertionError("Could not locate YandexVotButton.java");
    }

    private static String between(String source, String start, String end) {
        int startIndex = source.indexOf(start);
        int endIndex = source.indexOf(end, startIndex);
        assertTrue("Missing source marker: " + start, startIndex >= 0);
        assertTrue("Missing source marker: " + end, endIndex > startIndex);
        return source.substring(startIndex, endIndex);
    }
}
