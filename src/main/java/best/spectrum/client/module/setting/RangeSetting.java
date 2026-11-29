/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

public final class RangeSetting extends Setting<NumericRange> {
    private final NumericRange bounds;

    private RangeSetting(Builder builder) {
        NumericRange bounds = new NumericRange(builder.min, builder.max);
        requireWithinBounds(builder.defaultValue, bounds);
        super(builder, value -> requireWithinBounds(value, bounds));
        this.bounds = bounds;
    }

    public static Builder builder(String key) {
        return new Builder(key);
    }

    public double min() {
        return bounds.min();
    }

    public double max() {
        return bounds.max();
    }

    private static NumericRange requireWithinBounds(NumericRange value, NumericRange bounds) {
        if (value == null || value.min() < bounds.min() || value.max() > bounds.max()) {
            throw new IllegalArgumentException("Range outside [" + bounds.min() + ", " + bounds.max() + "]: " + value);
        }
        return value;
    }

    public static final class Builder extends Setting.Builder<NumericRange, Builder> {
        private double min = -Double.MAX_VALUE;
        private double max = Double.MAX_VALUE;

        private Builder(String key) {
            super(key, new NumericRange(0, 0));
        }

        public Builder bounds(double min, double max) {
            this.min = min;
            this.max = max;
            return this;
        }

        @Override
        Builder self() {
            return this;
        }

        public RangeSetting build() {
            return new RangeSetting(this);
        }
    }
}
