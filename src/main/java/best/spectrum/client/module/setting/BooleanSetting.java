/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

public final class BooleanSetting extends Setting<Boolean> {
    private BooleanSetting(Builder builder) {
        super(builder);
    }

    public static Builder builder(String key) {
        return new Builder(key);
    }

    public static final class Builder extends Setting.Builder<Boolean, Builder> {
        private Builder(String key) {
            super(key, false);
        }

        @Override
        Builder self() {
            return this;
        }

        public BooleanSetting build() {
            return new BooleanSetting(this);
        }
    }
}
