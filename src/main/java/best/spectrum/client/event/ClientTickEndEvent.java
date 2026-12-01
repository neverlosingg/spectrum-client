/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.event;

import net.minecraft.client.player.LocalPlayer;

public final class ClientTickEndEvent implements ICancellable {
    private final LocalPlayer player;
    private boolean cancelled;

    public ClientTickEndEvent(LocalPlayer player) {
        this.player = player;
    }

    public LocalPlayer player() {
        return player;
    }

    @Override
    public void cancel() {
        cancelled = true;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }
}
