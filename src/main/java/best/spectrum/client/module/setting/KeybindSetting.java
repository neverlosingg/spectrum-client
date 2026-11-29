/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

import best.spectrum.client.module.input.Keybind;

public final class KeybindSetting extends Setting<Keybind> {
    private KeybindSetting(Builder builder) {
        super(builder);
    }

    public static Builder builder(String key) {
        return new Builder(key);
    }

    public static final class Builder extends Setting.Builder<Keybind, Builder> {
        private Builder(String key) {
            super(key, Keybind.UNBOUND);
        }

        @Override
        Builder self() {
            return this;
        }

        public KeybindSetting build() {
            return new KeybindSetting(this);
        }
    }
}
