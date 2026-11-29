/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

public final class TextSetting extends Setting<String> {
    private TextSetting(Builder builder) {
        super(builder);
    }

    public static Builder builder(String key) {
        return new Builder(key);
    }

    public static final class Builder extends Setting.Builder<String, Builder> {
        private Builder(String key) {
            super(key, "");
        }

        @Override
        Builder self() {
            return this;
        }

        public TextSetting build() {
            return new TextSetting(this);
        }
    }
}
