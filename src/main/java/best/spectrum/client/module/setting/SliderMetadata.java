/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.module.setting;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

public record SliderMetadata<T extends Number & Comparable<T>>(
        Optional<Bounds<T>> bounds, Optional<T> step, OptionalInt precision, Optional<String> unit) {
    public SliderMetadata {
        Objects.requireNonNull(bounds, "bounds");
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(precision, "precision");
        Objects.requireNonNull(unit, "unit");
        step.ifPresent(value -> {
            double number = value.doubleValue();
            if (!Double.isFinite(number) || number <= 0) {
                throw new IllegalArgumentException("Slider step must be positive and finite");
            }
        });
        if (precision.isPresent() && precision.getAsInt() < 0) {
            throw new IllegalArgumentException("Slider precision must be nonnegative");
        }
    }

    static <T extends Number & Comparable<T>> SliderMetadata<T> of(
            Bounds<T> bounds, T step, Integer precision, String unit) {
        return new SliderMetadata<>(Optional.ofNullable(bounds), Optional.ofNullable(step),
                precision == null ? OptionalInt.empty() : OptionalInt.of(precision),
                Optional.ofNullable(unit));
    }

    public record Bounds<T extends Number & Comparable<T>>(T min, T max) {
        public Bounds {
            if (min == null || max == null || !Double.isFinite(min.doubleValue()) || !Double.isFinite(max.doubleValue())
                    || min.compareTo(max) > 0) {
                throw new IllegalArgumentException("Expected ordered, finite slider bounds");
            }
        }
    }
}
