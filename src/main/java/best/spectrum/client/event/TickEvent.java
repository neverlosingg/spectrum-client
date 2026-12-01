/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.event;

import net.minecraft.client.Minecraft;

/** A client tick phase, also emitted on screens without a loaded world. */
public sealed interface TickEvent {
    Minecraft minecraft();

    record Pre(Minecraft minecraft) implements TickEvent {
    }

    record Post(Minecraft minecraft) implements TickEvent {
    }
}
