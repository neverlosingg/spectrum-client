/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.event;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;

public final class IncomingVelocityEvent {
    private final LocalPlayer player;
    private final boolean additive;
    private Vec3 velocity;

    public IncomingVelocityEvent(LocalPlayer player, Vec3 velocity, boolean additive) {
        this.player = Objects.requireNonNull(player);
        this.velocity = Objects.requireNonNull(velocity);
        this.additive = additive;
    }

    public LocalPlayer player() {
        return player;
    }

    public boolean additive() {
        return additive;
    }

    public Vec3 velocity() {
        return velocity;
    }

    public void setVelocity(Vec3 velocity) {
        this.velocity = Objects.requireNonNull(velocity);
    }
}
