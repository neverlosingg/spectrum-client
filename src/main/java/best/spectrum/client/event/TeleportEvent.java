/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.event;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public record TeleportEvent(LocalPlayer player, Vec3 previous, Vec3 current) {
}
