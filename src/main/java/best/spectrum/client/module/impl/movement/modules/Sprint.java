/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.impl.movement.modules;

import best.spectrum.client.event.Subscribe;
import best.spectrum.client.event.TickEvent;
import best.spectrum.client.module.Module;
import net.minecraft.client.player.LocalPlayer;

public final class Sprint extends Module {
    private LocalPlayer requestedPlayer;

    public Sprint() {
        super("Sprint", "Automatically sprint");
    }

    @Subscribe
    private void onPreTick(TickEvent.Pre event) {
        requestedPlayer = event.minecraft().player;
    }

    @Subscribe
    private void onPostTick(TickEvent.Post event) {
        requestedPlayer = null;
    }

    @Override
    protected void onDisable() {
        requestedPlayer = null;
    }

    public boolean requestsSprint(LocalPlayer player) {
        return requestedPlayer != null && requestedPlayer == player;
    }
}
