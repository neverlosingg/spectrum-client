/*
 * Copyright (c) 2026 Spectrum Development
 *
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.ui.component;

import best.spectrum.client.module.setting.SliderMetadata;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

final class NumericScale<T extends Number & Comparable<T>> {
    private final T min;
    private final T max;
    private final T trackMin;
    private final T trackMax;
    private final BigDecimal left;
    private final BigDecimal span;
    private final BigDecimal step;
    private final boolean explicitStep;
    private final int precision;
    private final String unit;

    NumericScale(T min, T max, SliderMetadata<T> metadata) {
        this.min = min;
        this.max = max;
        trackMin = metadata.bounds().map(SliderMetadata.Bounds::min).orElse(min);
        trackMax = metadata.bounds().map(SliderMetadata.Bounds::max).orElse(max);
        left = decimal(trackMin);
        span = decimal(trackMax).subtract(left);
        // Finer decimal steps cannot change a value in the underlying floating type.
        int fallbackPrecision = switch (min) {
            case Float ignored -> Math.min(45, metadata.precision().orElse(1));
            case Double ignored -> Math.min(324, metadata.precision().orElse(1));
            default -> 0;
        };
        explicitStep = metadata.step().isPresent();
        step = metadata.step().map(NumericScale::decimal)
                .orElseGet(() -> BigDecimal.ONE.scaleByPowerOfTen(-fallbackPrecision));
        int stepPrecision = Math.max(0, step.stripTrailingZeros().scale());
        precision = explicitStep && metadata.precision().isPresent()
                ? Math.max(fallbackPrecision, stepPrecision) : stepPrecision;
        unit = metadata.unit().orElse("");
    }

    float fraction(T value) {
        if (span.signum() == 0 || value.compareTo(trackMin) <= 0) return 0;
        if (value.compareTo(trackMax) >= 0) return 1;
        return decimal(value).subtract(left).divide(span, MathContext.DECIMAL64).floatValue();
    }

    T atFraction(double fraction) {
        if (!(fraction > 0) || span.signum() == 0) return trackMin;
        if (fraction >= 1) return trackMax;
        BigDecimal offset = span.multiply(BigDecimal.valueOf(fraction));
        BigDecimal value = explicitStep
                ? left.add(offset.divide(step, 0, RoundingMode.HALF_UP).multiply(step))
                : left.add(offset).setScale(precision, RoundingMode.HALF_UP);
        return clamp(value, trackMin, trackMax);
    }

    T adjust(T value, int direction) {
        BigDecimal increment = direction < 0 ? step.negate() : step;
        BigDecimal adjusted = decimal(value).add(increment).setScale(precision, RoundingMode.HALF_UP);
        return clamp(adjusted, trackMin, trackMax);
    }

    T parse(String text) {
        String input = text.strip();
        BigDecimal decimal = new BigDecimal(input);
        if (decimal.compareTo(decimal(min)) < 0 || decimal.compareTo(decimal(max)) > 0) {
            throw new IllegalArgumentException("Number outside setting bounds");
        }
        T value;
        try {
            value = convert(decimal, input.startsWith("-"));
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Expected a whole number", exception);
        }
        if (value.compareTo(min) < 0 || value.compareTo(max) > 0) {
            throw new IllegalArgumentException("Number outside setting bounds");
        }
        return value;
    }

    String caption(T value) {
        return entryText(value) + unit;
    }

    String entryText(T value) {
        String text = value.toString();
        if (text.endsWith(".0") && !text.equals("-0.0")) return text.substring(0, text.length() - 2);
        return text;
    }

    private T clamp(BigDecimal value, T low, T high) {
        if (value.compareTo(decimal(low)) <= 0) return low;
        if (value.compareTo(decimal(high)) >= 0) return high;
        return convert(value, value.signum() < 0);
    }

    @SuppressWarnings("unchecked")
    private T convert(BigDecimal value, boolean negative) {
        boolean negativeZero = negative && value.signum() == 0;
        Number converted = switch (min) {
            case Integer ignored -> whole(value).intValueExact();
            case Long ignored -> whole(value).longValueExact();
            case Float ignored -> negativeZero ? -0F : value.floatValue();
            case Double ignored -> negativeZero ? -0D : value.doubleValue();
            default -> throw new IllegalStateException("Unsupported numeric setting type: " + min.getClass());
        };
        return (T) converted;
    }

    private static BigDecimal whole(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() > 0) {
            throw new ArithmeticException("Fractional number");
        }
        return stripped;
    }

    private static BigDecimal decimal(Number number) {
        return new BigDecimal(number.toString());
    }
}
