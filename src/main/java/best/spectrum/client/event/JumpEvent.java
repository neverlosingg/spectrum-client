/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.event;

import net.minecraft.client.player.LocalPlayer;

public sealed interface JumpEvent {
    LocalPlayer player();

    final class PRE implements JumpEvent, ICancellable {
        private final LocalPlayer player;
        private boolean cancelled;

        public PRE(LocalPlayer player) {
            this.player = player;
        }

        @Override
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

    record POST(LocalPlayer player) implements JumpEvent {
    }
}
