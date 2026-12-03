/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SpectrumClient implements ClientModInitializer {
    public static final String MOD_ID = "spectrum";
    private static final String MOD_VERSION = FabricLoader.getInstance()
            .getModContainer(SpectrumClient.MOD_ID).orElseThrow().getMetadata().getVersion().getFriendlyString();
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        long startTimeMillis = System.currentTimeMillis();
        SpectrumInitializer.init();
        LOGGER.info("{} Client {} initialized in {}ms.",
                Character.toUpperCase(MOD_ID.charAt(0)) + MOD_ID.substring(1),
                MOD_VERSION,
                System.currentTimeMillis() - startTimeMillis
        );
    }
}
