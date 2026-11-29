/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.input;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.Objects;

import static com.mojang.blaze3d.platform.InputConstants.MOD_ALT;
import static com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL;
import static com.mojang.blaze3d.platform.InputConstants.MOD_SHIFT;
import static com.mojang.blaze3d.platform.InputConstants.MOD_SUPER;

/** A Spectrum bind using Minecraft's Ctrl, Alt, Shift and Super modifier masks. */
public record Keybind(InputConstants.Key key, int modifiers) {
    private static final int MODIFIER_MASK = MOD_CONTROL | MOD_ALT | MOD_SHIFT | MOD_SUPER;
    public static final Keybind UNBOUND = new Keybind(InputConstants.UNKNOWN, 0);

    public Keybind {
        Objects.requireNonNull(key);
        if ((modifiers & ~MODIFIER_MASK) != 0) {
            throw new IllegalArgumentException("Unsupported keybind modifiers: " + modifiers);
        }
        if (InputConstants.UNKNOWN.equals(key) && modifiers != 0) {
            throw new IllegalArgumentException("An unbound key cannot have modifiers");
        }
        modifiers = normalize(modifiers, MOD_CONTROL) | normalize(modifiers, MOD_ALT)
                | normalize(modifiers, MOD_SHIFT) | normalize(modifiers, MOD_SUPER);
    }

    public boolean isBound() {
        return !InputConstants.UNKNOWN.equals(key);
    }

    static Keybind fromInput(InputConstants.Key key, int modifiers) {
        return InputConstants.UNKNOWN.equals(key) ? UNBOUND : new Keybind(key, modifiers & MODIFIER_MASK);
    }

    private static int normalize(int modifiers, int mask) {
        return (modifiers & mask) == 0 ? 0 : mask;
    }
}
