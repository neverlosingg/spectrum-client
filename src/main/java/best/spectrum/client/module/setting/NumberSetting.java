/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

public abstract sealed class NumberSetting<T extends Number & Comparable<T>> extends Setting<T>
        permits IntSetting, LongSetting, FloatSetting, DoubleSetting {
    private final T min;
    private final T max;

    NumberSetting(Builder<T, ?> builder) {
        T min = builder.min;
        T max = builder.max;
        requireFinite(min);
        requireFinite(max);
        if (min.compareTo(max) > 0) {
            throw new IllegalArgumentException("Minimum exceeds maximum: " + min + " > " + max);
        }
        requireWithinBounds(builder.defaultValue, min, max);
        super(builder, value -> requireWithinBounds(value, min, max));
        this.min = min;
        this.max = max;
    }

    public final T min() {
        return min;
    }

    public final T max() {
        return max;
    }

    private static <T extends Number & Comparable<T>> T requireWithinBounds(T value, T min, T max) {
        requireFinite(value);
        if (value.compareTo(min) < 0 || value.compareTo(max) > 0) {
            throw new IllegalArgumentException("Value outside [" + min + ", " + max + "]: " + value);
        }
        return value;
    }

    private static void requireFinite(Number value) {
        if (value == null || !Double.isFinite(value.doubleValue())) {
            throw new IllegalArgumentException("Expected a finite number: " + value);
        }
    }

    public abstract static class Builder<T extends Number & Comparable<T>, B extends Builder<T, B>>
            extends Setting.Builder<T, B> {
        private T min;
        private T max;

        Builder(String key, T defaultValue, T min, T max) {
            super(key, defaultValue);
            this.min = min;
            this.max = max;
        }

        public final B bounds(T min, T max) {
            this.min = min;
            this.max = max;
            return self();
        }
    }
}
