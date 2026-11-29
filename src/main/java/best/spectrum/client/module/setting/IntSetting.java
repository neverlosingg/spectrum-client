/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

public final class IntSetting extends NumberSetting<Integer> {
    private IntSetting(Builder builder) {
        super(builder);
    }

    public static Builder builder(String key) {
        return new Builder(key);
    }

    public static final class Builder extends NumberSetting.Builder<Integer, Builder> {
        private Builder(String key) {
            super(key, 0, Integer.MIN_VALUE, Integer.MAX_VALUE);
        }

        @Override
        Builder self() {
            return this;
        }

        public IntSetting build() {
            return new IntSetting(this);
        }
    }
}
