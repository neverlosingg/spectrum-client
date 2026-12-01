/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.event;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.jspecify.annotations.Nullable;

public sealed interface SendMovementPacketsEvent {
    final class Pre implements SendMovementPacketsEvent, ICancellable {
        private final LocalPlayer player;
        private boolean cancelled;
        private ServerboundMovePlayerPacket.@Nullable PosRot replacement;

        public Pre(LocalPlayer player) {
            this.player = player;
        }

        public LocalPlayer player() {
            return player;
        }

        public ServerboundMovePlayerPacket.@Nullable PosRot replacement() {
            return replacement;
        }

        public void replaceWith(ServerboundMovePlayerPacket.PosRot replacement) {
            this.replacement = replacement;
            cancelled = true;
        }
        @Override
        public void cancel() {
            replacement = null;
            cancelled = true;
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }
    }

    record Post(LocalPlayer player) implements SendMovementPacketsEvent {
    }
}
