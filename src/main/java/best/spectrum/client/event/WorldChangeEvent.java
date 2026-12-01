/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.event;

import net.minecraft.client.multiplayer.ClientLevel;

/** Emitted immediately after the level field changes. Either level may be null. */
public record WorldChangeEvent(ClientLevel previous, ClientLevel current) {
}
