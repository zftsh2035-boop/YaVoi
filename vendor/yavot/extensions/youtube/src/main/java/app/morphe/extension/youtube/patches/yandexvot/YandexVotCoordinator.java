/*
 * Copyright (C) 2026 YaVoT maintainers (sashade8-ship-it)
 *
 * This file is part of YaVoT, an independent GPLv3 add-on compatible with
 * Morphe Patches.
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Mutual-exclusion glue between the Yandex VoT add-on and Morphe's built-in
 * voice-over translation. This file deliberately uses only the public host API.
 */

package app.morphe.extension.youtube.patches.yandexvot;

/**
 * Standalone compatibility shim.
 *
 * <p>YaVoi does not install Morphe's built-in translator hooks, so there is no second translated
 * audio session to coordinate with. Keeping this shim avoids coupling the module to private host
 * APIs whose names change between Morphe releases.</p>
 */
@SuppressWarnings("unused")
public final class YandexVotCoordinator {
    /** No-op in the standalone module. */
    public static void register() {
    }

    /** No-op in the standalone module. */
    static void deactivateOfficialBeforeStarting() {
    }

    private YandexVotCoordinator() {
    }
}
