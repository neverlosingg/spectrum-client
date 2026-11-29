/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client;

import best.spectrum.client.module.ModuleManager;

public final class SpectrumInitializer {
    private SpectrumInitializer() {
    }

    public static void init() {
        ModuleManager.init();
    }
}
