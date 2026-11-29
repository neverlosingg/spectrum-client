/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

public final class DoubleSetting extends NumberSetting<Double> {
    private DoubleSetting(Builder builder) {
        super(builder);
    }

    public static Builder builder(String key) {
        return new Builder(key);
    }

    public static final class Builder extends NumberSetting.Builder<Double, Builder> {
        private Builder(String key) {
            super(key, 0D, -Double.MAX_VALUE, Double.MAX_VALUE);
        }

        @Override
        Builder self() {
            return this;
        }

        public DoubleSetting build() {
            return new DoubleSetting(this);
        }
    }
}
