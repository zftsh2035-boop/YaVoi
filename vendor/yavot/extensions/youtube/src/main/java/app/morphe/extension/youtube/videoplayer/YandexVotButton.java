/*
 * Copyright (C) 2026 anddea and YaVoT maintainers (sashade8-ship-it)
 *
 * Standalone Xposed adaptation for YT VoT, 2026-08-30.
 * Based on the YaVoT v1.1.4 player button.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package app.morphe.extension.youtube.videoplayer;

import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.Nullable;

import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicBoolean;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.shared.Utils;
import app.morphe.extension.youtube.patches.yandexvot.YandexVoiceOverTranslationBottomSheet;
import app.morphe.extension.youtube.patches.yandexvot.YandexVoiceOverTranslationPatch;
import app.morphe.extension.youtube.settings.YandexVotSettings;

/**
 * Lightweight overlay button for the standalone runtime module.
 *
 * The add-on version uses Morphe's AddOnApi and a custom countdown ImageView. A runtime Xposed
 * module already owns the hook, so it can register this regular overlay button directly.
 */
@SuppressWarnings("unused")
public final class YandexVotButton {
    private static final AtomicBoolean callbackRegistered = new AtomicBoolean(false);
    private static final Runnable STATE_REFRESH_CALLBACK = YandexVotButton::refreshActivatedState;

    @Nullable
    private static WeakReference<ImageView> buttonRef;

    @Nullable
    private static WeakReference<View> sourceRef;

    public static void initializeButton(View sourceButton) {
        try {
            if (!YandexVotSettings.YANDEX_VOT_ENABLED.get()) return;

            if (callbackRegistered.compareAndSet(false, true)) {
                YandexVoiceOverTranslationPatch.addOnTranslationStateChangeCallback(
                        STATE_REFRESH_CALLBACK);
            }

            sourceButton.post(() -> addButton(sourceButton));
        } catch (Exception ex) {
            Logger.printException(() -> "YT VoT button initialization failed", ex);
        }
    }

    private static void addButton(View sourceButton) {
        try {
            ImageView currentButton = get(buttonRef);
            View currentSource = get(sourceRef);
            if (currentButton != null
                    && currentButton.getParent() != null
                    && currentSource == sourceButton) {
                currentButton.post(STATE_REFRESH_CALLBACK);
                return;
            }

            if (currentButton != null && currentButton.getParent() instanceof ViewGroup parent) {
                parent.removeView(currentButton);
            }

            ImageView button = PlayerOverlayButton.addButton(
                    sourceButton,
                    "morphe_yt_yandex_vot_bold",
                    view -> {
                        YandexVoiceOverTranslationPatch.toggleTranslation();
                        refreshActivatedState();
                    },
                    view -> {
                        YandexVoiceOverTranslationBottomSheet.show(view.getContext());
                        return true;
                    }
            );

            buttonRef = button == null ? null : new WeakReference<>(button);
            sourceRef = button == null ? null : new WeakReference<>(sourceButton);
            refreshActivatedState();
        } catch (Exception ex) {
            Logger.printException(() -> "YT VoT button creation failed", ex);
        }
    }

    private static void refreshActivatedState() {
        Utils.runOnMainThread(() -> {
            ImageView button = get(buttonRef);
            if (button == null) return;

            final boolean active = YandexVoiceOverTranslationPatch.isTranslationActive();
            final boolean waiting = YandexVoiceOverTranslationPatch.translationStarting;
            button.setImageAlpha(active ? 255 : (waiting ? 210 : 145));
            button.setActivated(active || waiting);
        });
    }

    @Nullable
    private static <T> T get(@Nullable WeakReference<T> reference) {
        return reference == null ? null : reference.get();
    }

    private YandexVotButton() { }
}
