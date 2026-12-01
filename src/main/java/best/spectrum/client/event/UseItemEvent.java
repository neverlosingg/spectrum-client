/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.event;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

public sealed interface UseItemEvent {
    LocalPlayer player();

    InteractionHand hand();

    final class PRE implements UseItemEvent, ICancellable {
        private final LocalPlayer player;
        private final InteractionHand hand;
        private boolean cancelled;

        public PRE(LocalPlayer player, InteractionHand hand) {
            this.player = player;
            this.hand = hand;
        }

        @Override
        public LocalPlayer player() {
            return player;
        }

        @Override
        public InteractionHand hand() {
            return hand;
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

    record POST(LocalPlayer player, InteractionHand hand, InteractionResult result) implements UseItemEvent {
    }
}
