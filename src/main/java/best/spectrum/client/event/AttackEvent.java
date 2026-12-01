/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.event;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;

public sealed interface AttackEvent {
    LocalPlayer player();

    Entity target();

    final class PRE implements AttackEvent, ICancellable {
        private final LocalPlayer player;
        private final Entity target;
        private boolean cancelled;

        public PRE(LocalPlayer player, Entity target) {
            this.player = player;
            this.target = target;
        }

        @Override
        public LocalPlayer player() {
            return player;
        }

        @Override
        public Entity target() {
            return target;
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

    record POST(LocalPlayer player, Entity target) implements AttackEvent {
    }
}
