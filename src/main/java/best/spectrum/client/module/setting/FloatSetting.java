/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

public final class FloatSetting extends NumberSetting<Float> {
    private FloatSetting(Builder builder) {
        super(builder);
    }

    public static Builder builder(String key) {
        return new Builder(key);
    }

    public static final class Builder extends NumberSetting.Builder<Float, Builder> {
        private Builder(String key) {
            super(key, 0F, -Float.MAX_VALUE, Float.MAX_VALUE);
        }

        @Override
        Builder self() {
            return this;
        }

        public FloatSetting build() {
            return new FloatSetting(this);
        }
    }
}
