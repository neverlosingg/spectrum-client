/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.event;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

public record EntityDamageEvent(Entity target, DamageSource source) {
}
