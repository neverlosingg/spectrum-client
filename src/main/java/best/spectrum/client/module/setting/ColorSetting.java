/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

import best.spectrum.client.util.color.Rgba;

public final class ColorSetting extends Setting<Rgba> {
    private ColorSetting(Builder builder) {
        super(builder);
    }

    public static Builder builder(String key) {
        return new Builder(key);
    }

    public static final class Builder extends Setting.Builder<Rgba, Builder> {
        private Builder(String key) {
            super(key, new Rgba(255, 255, 255, 255));
        }

        @Override
        Builder self() {
            return this;
        }

        public ColorSetting build() {
            return new ColorSetting(this);
        }
    }
}
